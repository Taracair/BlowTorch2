package com.resurrection.blowtorch2.lib.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** The map a game offers through GMCP Client.Map (issue #12). */
public class GameMapTest {

	private static final String URL = "https://example.org/map.xml";

	/** Rooms 58856 and 58829 as StickMUD's file and its Room.Info have them; the rest is made up. */
	private static final String XML = "<?xml version=\"1.0\"?>\n<map>\n<areas>\n"
			+ "<area id=\"124\" name=\"Adventurers Academy of Tristeza\" x=\"0\" y=\"0\" />\n"
			+ "<area id=\"1\" name=\"City of Tristeza\" />\n</areas>\n<rooms>\n"
			+ "<room id=\"58856\" area=\"124\" title=\"Registrar's Office\" environment=\"9\">"
			+ "<coord x=\"0\" y=\"0\" z=\"-2\" /><exit direction=\"out\" target=\"58829\"/></room>\n"
			+ "<room id=\"58829\" area=\"124\" title=\"Pool room\" environment=\"9\">"
			+ "<coord x=\"0\" y=\"0\" z=\"0\" /><exit direction=\"in\" target=\"58856\"/>"
			+ "<exit direction=\"north\" target=\"58830\" door=\"1\"/>"
			+ "<exit direction=\"west\" target=\"46870\"/></room>\n"
			+ "<room id=\"58830\" area=\"124\" title=\"Hall &amp; stairs\">"
			+ "<coord x=\"0\" y=\"1\" z=\"0\" /><exit direction=\"south\" target=\"58829\"/>"
			+ "<exit direction=\"north\" target=\"99999\"/></room>\n"
			+ "<room id=\"46870\" area=\"1\" title=\"Market Square\">"
			+ "<coord x=\"5\" y=\"-7\" z=\"0\" /><exit direction=\"east\" target=\"58829\"/></room>\n"
			+ "<room id=\"7\" area=\"-1\" title=\"Nowhere\"><coord x=\"0\" y=\"0\" z=\"0\" /></room>\n"
			+ "</rooms>\n</map>";

	@Rule
	public TemporaryFolder tmp = new TemporaryFolder();

	private static ByteArrayInputStream xml(final String s) throws IOException {
		return new ByteArrayInputStream(s.getBytes("UTF-8"));
	}

	private static MapExit exit(final MapTile t, final String command) {
		for (MapExit e : t.getExits()) {
			if (command.equals(e.getCommand())) {
				return e;
			}
		}
		return null;
	}

	@Test
	public void areasFloorsAndExits() throws Exception {
		List<MudMap> areas = MmpParser.parse(xml(XML));
		assertEquals(3, areas.size());
		MudMap academy = areas.get(0);
		assertEquals("Adventurers Academy of Tristeza", academy.getName());
		assertEquals(3, academy.getTiles().size());
		assertEquals(2, academy.getLevels().size());
		assertEquals("-2", academy.getLevels().get(0).getName());
		MapTile pool = academy.findTile("58829");
		MapTile hall = academy.findTile("58830");
		assertEquals("Hall & stairs", hall.getTitle());
		// North is up on screen.
		assertEquals(pool.getGridY() - 1, hall.getGridY());
		assertFalse(pool.getLevelId().equals(academy.findTile("58856").getLevelId()));
		assertNull(exit(pool, "north").getTargetMap());
		assertEquals("City of Tristeza", exit(pool, "west").getTargetMap());
		assertEquals("Area -1", areas.get(2).getName());
	}

	@Test
	public void refusesWhatIsNotAMap() throws Exception {
		String[] bad = { "", "404: Not Found", "<map><rooms></rooms></map>", XML.substring(0, 900),
				XML.replace("<map>", "<!DOCTYPE map [<!ENTITY a \"b\">]><map>") };
		for (String s : bad) {
			try {
				MmpParser.parse(xml(s));
				fail("accepted: " + s);
			} catch (IOException expected) {
				// said in words by the caller
			}
		}
	}

	@Test
	public void aFailedUpdateKeepsTheInstalledMap() throws Exception {
		File world = tmp.newFolder("world");
		GameMapStore.Installed first = GameMapStore.install(world, xml(XML), URL, "\"1\"");
		try {
			GameMapStore.install(world, xml(XML.substring(0, 900)), URL, "\"2\"");
			fail();
		} catch (IOException expected) {
			// the download broke off
		}
		GameMapStore.Installed again = GameMapStore.open(world);
		assertEquals(first.dir, again.dir);
		assertEquals("\"1\"", again.etag);
		assertEquals(5, again.rooms());
		GameMapStore.Installed second = GameMapStore.install(world, xml(XML), URL, "\"2\"");
		assertFalse(first.dir.exists());
		assertEquals(second.dir, GameMapStore.open(world).dir);
		// What is written is what was read from the game's file.
		MudMap parsed = MmpParser.parse(xml(XML.replace("Pool room", "Pool&#9;room&#10;2"))).get(0);
		GameMapStore.Installed third = GameMapStore.install(tmp.newFolder(),
				xml(XML.replace("Pool room", "Pool&#9;room&#10;2")), URL, "");
		MudMap stored = GameMapStore.loadArea(third.areaFileOf("58829"));
		stored.setId(parsed.getId());
		assertEquals("Pool room 2", stored.findTile("58829").getTitle());
		assertEquals(MapStore.toJson(parsed).toString(), MapStore.toJson(stored).toString());
		MudMap city = GameMapStore.loadArea(second.areaFileOf("46870"));
		assertEquals("City of Tristeza", city.getName());
		assertTrue(city.isReadOnly());
		assertNull(second.areaFileOf("99999"));
	}

	private static final class Queue implements Executor {
		final List<Runnable> tasks = new ArrayList<Runnable>();

		@Override
		public void execute(final Runnable r) {
			tasks.add(r);
		}

		void run() {
			while (!tasks.isEmpty()) {
				tasks.remove(0).run();
			}
		}
	}

	private final class World implements GameMap.Host, GameMap.Fetcher {
		final MapperController mapper = new MapperController(new Object());
		final List<String> notes = new ArrayList<String>();
		final Map<String, String> prefs = new HashMap<String, String>();
		final Queue disk = new Queue();
		final Queue net = new Queue();
		final File dir;
		boolean slowNet;
		boolean echo = true;
		boolean newVersion;
		int fetches;
		String failure;

		World() throws IOException {
			this(tmp.newFolder());
		}

		World(final File dir) {
			this.dir = dir;
			connect();
		}

		void connect() {
			Executor now = new Executor() {
				@Override
				public void execute(final Runnable r) {
					r.run();
				}
			};
			mapper.setGameMap(new GameMap(this, this, disk, new Executor() {
				@Override
				public void execute(final Runnable r) {
					if (slowNet) {
						net.execute(r);
					} else {
						r.run();
					}
				}
			}, now));
			mapper.gameMap().start();
		}

		void room(final String num) {
			mapper.onGmcpRoomRaw("Room.Info", "{ \"exits\": { \"out\": 58829 }, \"coords\": \"0,0,-2\","
					+ " \"num\": " + num + ", \"map\": \"\", \"name\": \"x\" }");
		}

		String here() {
			disk.run();
			return mapper.currentTile() != null ? mapper.currentTile().getExternalId() : null;
		}

		String lastNote() {
			return notes.isEmpty() ? "" : notes.get(notes.size() - 1);
		}

		@Override
		public File worldDir() {
			return dir;
		}

		@Override
		public boolean note(final String text) {
			if (echo) {
				notes.add(text);
			}
			return echo;
		}

		@Override
		public void entering() {
			mapper.enterGameMap();
		}

		@Override
		public void show(final MudMap area, final String room) {
			mapper.showGameArea(area, room);
		}

		@Override
		public String recall(final String key) {
			return prefs.get(key);
		}

		@Override
		public void remember(final String key, final String value) {
			prefs.put(key, value);
		}

		@Override
		public GameMapStore.Installed fetch(final File worldDir, final String url,
				final GameMapStore.Installed have) throws IOException, org.json.JSONException {
			fetches++;
			if (failure != null) {
				throw new IOException(failure);
			}
			return have != null && !newVersion ? null : GameMapStore.install(worldDir, xml(XML), url, "\"1\"");
		}
	}

	private static final String CLIENT_MAP = "{ \"url\": \"https:\\/\\/example.org\\/map.xml\" }";

	@Test
	public void nothingIsDownloadedUntilThePlayerAsks() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		assertEquals(0, w.fetches);
		assertEquals(1, w.notes.size());
		assertEquals(GameMap.OFFERED, w.mapper.gameMapState());
		// The next connection does not offer it again.
		w.connect();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		assertEquals(1, w.notes.size());
	}

	@Test
	public void followsTheRoomNumberAcrossAreas() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58856");
		w.mapper.gameMapCommand("");
		assertEquals("58856", w.here());
		assertEquals("Adventurers Academy of Tristeza", w.mapper.getMap().getName());
		w.room("58829");
		assertEquals("58829", w.here());
		w.room("46870");
		assertEquals("46870", w.here());
		assertEquals("City of Tristeza", w.mapper.getMap().getName());
		// A room the file lacks: stay, draw nothing.
		w.room("123456");
		assertEquals("46870", w.here());
		assertEquals(1, w.mapper.getMap().getTiles().size());
	}

	@Test
	public void quickStepsEndInTheLastRoom() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58829");
		w.mapper.gameMapCommand("on");
		w.here();
		w.room("46870");
		w.room("58829");
		w.room("58830");
		assertEquals("58830", w.here());
		w.room("46870");
		w.room("7");
		assertEquals("7", w.here());
	}

	@Test
	public void itCannotBeEditedAndOwnMapComesBackUntouched() throws Exception {
		World w = new World();
		w.mapper.setEditMode(true);
		w.room("58856");
		MudMap own = w.mapper.getMap();
		int ownRooms = own.getTiles().size();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.mapper.gameMapCommand("");
		w.here();
		assertTrue(w.mapper.isGameMap());
		assertFalse(w.mapper.isEditMode());
		w.mapper.setEditMode(true);
		assertFalse(w.mapper.isEditMode());
		assertNotNull(w.mapper.requireEditMode());
		w.room("58830");
		w.room("424242");
		w.here();
		assertEquals(ownRooms, own.getTiles().size());
		w.mapper.gameMapCommand("off");
		assertFalse(w.mapper.isGameMap());
		assertFalse(w.mapper.getMap().isReadOnly());
		w.mapper.setEditMode(true);
		assertTrue(w.mapper.isEditMode());
	}

	@Test
	public void theNextConnectionOpensItAgainInTheLastRoom() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("46870");
		w.mapper.gameMapCommand("");
		w.here();
		int notes = w.notes.size();
		w.connect();
		assertEquals("46870", w.here());
		assertTrue(w.mapper.isGameMap());
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		assertEquals("asks the server whether it changed", 2, w.fetches);
		assertEquals("and says nothing", notes, w.notes.size());
	}

	@Test
	public void aFailedDownloadLeavesThePlayersMap() throws Exception {
		World w = new World();
		w.failure = "server answered 404";
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.mapper.gameMapCommand("");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("404"));
		assertFalse(w.mapper.isGameMap());
		w.failure = null;
		w.mapper.gameMapCommand("");
		w.here();
		assertTrue(w.mapper.isGameMap());
	}

	@Test
	public void theSnapshotNamesTheAreaInsteadOfCarryingIt() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("46870");
		w.mapper.gameMapCommand("");
		w.here();
		JSONObject o = MapStore.snapshotJson(w.mapper.getMap());
		assertFalse(o.has("tiles"));
		assertEquals("46870", o.getString("currentTileId"));
		assertTrue(new File(o.getString("areaFile")).isFile());
	}

	@Test
	public void offDuringADownloadStays() throws Exception {
		World w = new World();
		w.slowNet = true;
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.mapper.gameMapCommand("");
		w.here();
		w.mapper.gameMapCommand("off");
		w.net.run();
		w.here();
		assertFalse(w.mapper.isGameMap());
		// Downloaded all the same, so turning it on needs no network.
		w.mapper.gameMapCommand("on");
		w.here();
		assertTrue(w.mapper.isGameMap());
		assertEquals(1, w.fetches);
		w.newVersion = true;
		w.mapper.gameMapCommand("update");
		w.mapper.openMap("mine");
		w.net.run();
		w.here();
		assertFalse(w.mapper.isGameMap());
		assertEquals("0", w.prefs.get("on"));
	}

	@Test
	public void updateReplacesADamagedArea() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58829");
		w.mapper.gameMapCommand("");
		w.here();
		File city = GameMapStore.open(w.dir).areaFileOf("46870");
		assertTrue(city.delete());
		w.room("46870");
		assertEquals("58829", w.here());
		assertTrue(w.lastNote(), w.lastNote().contains(".map game update"));
		w.mapper.gameMapCommand("update");
		assertEquals("46870", w.here());
	}

	@Test
	public void aStepDoesNotCancelTheNewVersion() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58829");
		w.mapper.gameMapCommand("");
		w.here();
		File before = w.mapper.getMap().getSourceFile();
		w.newVersion = true;
		w.mapper.gameMapCommand("update");
		w.room("58830");
		assertEquals("58830", w.here());
		assertFalse(before.equals(w.mapper.getMap().getSourceFile()));
	}

	@Test
	public void anUpdateLeavesTheVersionAnotherCharacterUses() throws Exception {
		World a = new World();
		a.mapper.onGmcpClientMap(CLIENT_MAP);
		a.room("58829");
		a.mapper.gameMapCommand("");
		a.here();
		World b = new World(a.dir);
		b.room("58829");
		b.mapper.gameMapCommand("");
		b.here();
		a.newVersion = true;
		a.mapper.gameMapCommand("update");
		a.here();
		b.room("46870");
		assertEquals("46870", b.here());
	}

	@Test
	public void stepsWithinAnAreaStillLoadingReadItOnce() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("46870");
		w.mapper.gameMapCommand("");
		w.here();
		w.room("58829");
		w.room("58830");
		assertEquals(1, w.disk.tasks.size());
		assertEquals("58830", w.here());
	}

	@Test
	public void theOfferWaitsUntilItCanBeSeen() throws Exception {
		World w = new World();
		w.echo = false;
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.echo = true;
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		assertEquals(1, w.notes.size());
	}

	@Test
	public void levelSetAddsNothing() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58829");
		w.mapper.gameMapCommand("");
		w.here();
		w.mapper.levelSet("foo");
		assertEquals(2, w.mapper.getMap().getLevels().size());
		assertEquals("58829", w.here());
	}

	/** Runs only with MMP_FILE set to a downloaded map.xml. */
	@Test
	public void aWholeGameMap() throws Exception {
		String path = System.getenv("MMP_FILE");
		org.junit.Assume.assumeTrue(path != null);
		long t0 = System.nanoTime();
		GameMapStore.Installed map = GameMapStore.install(tmp.newFolder(),
				new FileInputStream(path), URL, "");
		long t1 = System.nanoTime();
		long bytes = 0;
		int rooms = 0;
		for (File f : map.dir.listFiles()) {
			bytes += f.length();
			if (f.getName().startsWith("area-")) {
				rooms += GameMapStore.loadArea(f).getTiles().size();
			}
		}
		System.out.println("whole map: areas=" + map.areas + " rooms=" + rooms + " install ms="
				+ (t1 - t0) / 1000000 + " bytes on disk=" + bytes);
		assertEquals(map.rooms(), rooms);
	}
}
