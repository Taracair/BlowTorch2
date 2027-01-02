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
		String file = XML;
		int fetches;
		final List<String> sent = new ArrayList<String>();
		Runnable timer;
		long timerMs;
		boolean timePassed;
		int changes;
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
		public long moveDue() {
			return timePassed ? 0 : mapper.typedMoveDue();
		}

		@Override
		public GameNotes.Store notes() {
			final File file = new File(dir, "notes.json");
			return new GameNotes.Store() {
				@Override
				public File file() {
					return file;
				}

				@Override
				public void write(final byte[] data) throws IOException {
					java.io.FileOutputStream out = new java.io.FileOutputStream(file);
					out.write(data);
					out.close();
				}
			};
		}

		@Override
		public void send(final String command) {
			sent.add(command);
		}

		@Override
		public void changed() {
			changes++;
		}

		@Override
		public void later(final Runnable r, final long ms) {
			timer = r;
			timerMs = ms;
		}

		@Override
		public void notLater(final Runnable r) {
			timer = null;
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
			return have != null && !newVersion ? null : GameMapStore.install(worldDir, xml(file), url, "\"1\"");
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

	/** In the academy's office with the game's map on. */
	private World inTheOffice() throws Exception {
		World w = new World();
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58856");
		w.mapper.gameMapCommand("");
		w.here();
		return w;
	}

	private static List<String> list(final String... s) {
		return java.util.Arrays.asList(s);
	}

	@Test
	public void goWalksToAnotherAreaOneConfirmedStepAtATime() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("market square", true);
		w.here();
		assertEquals(list("out"), w.sent);
		// The same room again, as after "look", is no answer.
		w.room("58856");
		assertEquals(list("out"), w.sent);
		w.room("58829");
		assertEquals(list("out", "west"), w.sent);
		w.room("46870");
		assertEquals("46870", w.here());
		assertEquals(list("out", "west"), w.sent);
		assertFalse(w.mapper.gameMap().walk().isWalking());
		assertNull(w.timer);
		assertTrue(w.lastNote(), w.lastNote().contains("you are at Market Square — City of Tristeza"));
	}

	@Test
	public void goStartsFromThePlayerNotFromTheAreaLookedAt() throws Exception {
		World w = inTheOffice();
		assertNull(w.mapper.gameMapCommand("room 46870"));
		assertEquals("46870", w.here());
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertEquals(list("out"), w.sent);
	}

	@Test
	public void noAnswerEndsTheWalk() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.room("58829");
		w.timer.run();
		assertTrue(w.lastNote(), w.lastNote().contains("after 1 of 2 steps"));
		assertTrue(w.lastNote(), w.lastNote().contains(".map go 46870"));
		w.room("46870");
		assertEquals(list("out", "west"), w.sent);
	}

	@Test
	public void anotherRoomOrStopEndsTheWalk() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.room("7");
		w.room("58829");
		w.here();
		assertEquals(list("out"), w.sent);
		w.mapper.gameMapRoute("46870", true);
		w.here();
		assertEquals(list("out", "west"), w.sent);
		assertNull(w.mapper.stopWalk());
		w.room("46870");
		assertFalse(w.mapper.gameMap().walk().isWalking());
		assertNotNull(w.mapper.stopWalk());
	}

	@Test
	public void aNewGoalWaitsForTheStepAlreadySent() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertEquals(list("out"), w.sent);
		w.room("58829");
		w.here();
		assertEquals(list("out", "north"), w.sent);
		// The same after a stop, here with the door closed.
		assertNull(w.mapper.stopWalk());
		w.mapper.gameMapRoute("46870", true);
		w.here();
		assertEquals(2, w.sent.size());
		w.timer.run();
		w.here();
		assertEquals(list("out", "north", "west"), w.sent);
	}

	@Test
	public void stopAlsoEndsALookupAndAWaitingGoal() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		assertEquals("Mapper: walk stopped.", w.mapper.stopWalk());
		w.here();
		assertTrue(w.sent.isEmpty());
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertEquals("Mapper: walk stopped.", w.mapper.stopWalk());
		w.room("58829");
		w.here();
		assertEquals(list("out"), w.sent);
	}

	@Test
	public void pathAndFindLeaveAWalkAlone() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.mapper.gameMapFind("hall");
		w.here();
		w.mapper.gameMapRoute("58830", false);
		w.here();
		assertTrue(w.lastNote(), w.lastNote().endsWith("2 steps: out; north"));
		w.room("58829");
		assertEquals(list("out", "west"), w.sent);
	}

	@Test
	public void aNewConnectionDoesNotGoOnWalking() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.forgetPlayerRoom();
		w.mapper.gameMapRoute("46870", true);
		assertTrue(w.lastNote(), w.lastNote().contains("has not said which room"));
		w.room("58829");
		w.here();
		assertEquals(list("out"), w.sent);
	}

	@Test
	public void withoutGameWindowLinesTheMapSaysWhyNot() throws Exception {
		World w = inTheOffice();
		w.echo = false;
		w.mapper.gameMapRoute("nowhere", true);
		w.here();
		assertTrue(w.mapper.gameMap().walk().shown().status.contains("no way from here"));
	}

	@Test
	public void leavingTheGameMapEndsTheWalk() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.gameMapCommand("off");
		w.room("58829");
		w.here();
		assertEquals(list("out"), w.sent);
		assertNull(w.timer);
	}

	@Test
	public void pathOnlyShowsTheWay() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("city of tristeza", false);
		w.here();
		assertTrue(w.sent.isEmpty());
		assertTrue(w.lastNote(), w.lastNote().endsWith("2 steps: out; west"));
		assertEquals(list("58856", "58829", "46870"), w.mapper.gameMap().walk().shown().ahead);
		w.room("58829");
		assertEquals(list("58829", "46870"), w.mapper.gameMap().walk().shown().ahead);
		w.room("58830");
		assertTrue(w.mapper.gameMap().walk().shown().ahead.isEmpty());
		assertTrue(w.sent.isEmpty());
	}

	@Test
	public void findListsTheNearestFirst() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapFind("r");
		w.here();
		String note = w.lastNote();
		assertTrue(note, note.indexOf("58856") < note.indexOf("58829"));
		assertTrue(note, note.indexOf("58829") < note.indexOf("46870"));
		assertTrue(note, note.contains("46870  Market Square — City of Tristeza, 2 steps"));
		w.mapper.gameMapFind("nowhere");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("no way known"));
		w.mapper.gameMapRoute("nowhere", true);
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("no way from here"));
		w.mapper.gameMapRoute("nothing like it", true);
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("no room or area"));
		assertTrue(w.sent.isEmpty());
	}

	@Test
	public void anExitNameThatWouldRunAClientCommandIsNotAWay() throws Exception {
		for (String name : new String[] { ".disconnect", "west;.disconnect", "/os.exit()" }) {
			GameMapStore.Installed map = GameMapStore.install(tmp.newFolder(), xml(
					XML.replace("direction=\"west\"", "direction=\"" + name + "\"")), URL, "");
			assertEquals(-1, GameRoutes.read(map.dir).route("58829", "46870", GameNotes.NONE).goal.steps);
		}
	}

	@Test
	public void notesStayWhenTheGameSendsANewerMap() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapNote(null, "ask about the key\nlater");
		w.here();
		assertEquals("ask about the key\nlater", w.mapper.currentTile().getNotes());
		w.mapper.gameMapNote("46870", "sell here");
		w.here();
		w.newVersion = true;
		w.mapper.gameMapCommand("update");
		w.here();
		assertEquals("ask about the key\nlater", w.mapper.currentTile().getNotes());
		// A note is found like a title.
		w.mapper.gameMapFind("SELL");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("Tristeza, 2 steps — sell here"));
		w.mapper.gameMapRoute("sell", true);
		w.here();
		assertEquals(list("out"), w.sent);
		w.mapper.gameMapNote(null, "-");
		w.here();
		assertEquals("58856", w.here());
		assertTrue(w.mapper.currentTile().getNotes() == null
				|| w.mapper.currentTile().getNotes().length() == 0);
		w.mapper.gameMapCommand("notes");
		w.here();
		assertFalse(w.lastNote(), w.lastNote().contains("key"));
		assertTrue(w.lastNote(), w.lastNote().contains("46870 Market Square — City of Tristeza: sell here"));
	}

	@Test
	public void goUsesAnAddedWay() throws Exception {
		World w = inTheOffice();
		assertNull(w.mapper.gameMapLink("give ticket to captain from 58829 to 7"));
		w.here();
		w.mapper.gameMapRoute("nowhere", true);
		w.here();
		w.room("58829");
		w.room("7");
		assertEquals("7", w.here());
		assertEquals(list("out", "give ticket to captain"), w.sent);
		w.mapper.gameMapUnlink("give ticket to captain from 58829");
		w.here();
		w.room("58856");
		w.here();
		w.mapper.gameMapRoute("nowhere", true);
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("no way from here"));
	}

	@Test
	public void anAddedWayReplacesTheGamesExitOfThatName() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapLink("w from 58829 to 7");
		w.here();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("no way from here"));
		MapTile pool = w.mapper.getMap().findTile("58829");
		assertNull(exit(pool, "west"));
		assertEquals("Area -1", exit(pool, "w").getTargetMap());
	}

	@Test
	public void mapRouteAddsTheWayItFinds() throws Exception {
		World w = inTheOffice();
		assertNull(w.mapper.declareMove("enter portal"));
		w.mapper.onPlayerCommand("enter portal");
		// The room again before the portal has done its work.
		w.room("58856");
		w.room("7");
		assertEquals("7", w.here());
		GameNotes mine = GameNotes.read(w.notes().file());
		assertEquals(1, mine.ways.size());
		assertEquals("enter portal", mine.ways.get(0).command);
		assertEquals("58856", mine.ways.get(0).from);
		assertEquals("7", mine.ways.get(0).to);
		// A way the game's file has is not added again.
		w.room("58829");
		w.here();
		w.mapper.declareMove("walk west");
		w.mapper.onPlayerCommand("walk west");
		w.room("46870");
		w.here();
		assertEquals(1, GameNotes.read(w.notes().file()).ways.size());
	}

	@Test
	public void aStepRightAfterANoteDoesNotHideIt() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapNote("58829", "x");
		// The note is written, the area is about to be read again.
		w.disk.tasks.remove(0).run();
		w.room("58829");
		assertEquals("58829", w.here());
		assertEquals("x", w.mapper.currentTile().getNotes());
	}

	@Test
	public void mapRouteKeepsTheCommandAsTyped() throws Exception {
		World w = inTheOffice();
		w.mapper.declareMove("go Portal");
		w.mapper.onPlayerCommand("go Portal");
		w.room("7");
		w.here();
		assertEquals("go Portal", GameNotes.read(w.notes().file()).ways.get(0).command);
	}

	@Test
	public void whatIsNoLongerOnTheMapCanStillBeRemoved() throws Exception {
		World w = inTheOffice();
		GameNotes.Way gone = new GameNotes.Way("111", "take boat from pier", "7", "");
		w.notes().write(GameNotes.NONE.withNote("111", "old").withWay(gone).toBytes());
		w.mapper.gameMapCommand("notes");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("111 (not on the map any more): old"));
		w.mapper.gameMapNote("111", "-");
		w.mapper.gameMapUnlink("take boat from pier from 111");
		w.here();
		GameNotes mine = GameNotes.read(w.notes().file());
		assertTrue(mine.notes.isEmpty());
		assertTrue(mine.ways.isEmpty());
		// From here, with a command that has "from" in it.
		w.mapper.gameMapLink("take boat from pier to 7");
		w.here();
		assertEquals("take boat from pier", GameNotes.read(w.notes().file()).ways.get(0).command);
		w.mapper.gameMapUnlink("take boat from pier");
		w.here();
		assertTrue(GameNotes.read(w.notes().file()).ways.isEmpty());
	}

	@Test
	public void aWrongRoomNumberIsNotPartOfTheCommand() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapLink("board ship from 58892 to 46870");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("room 58892 is not on"));
		assertFalse(w.notes().file().exists());
	}

	@Test
	public void aDamagedNotesFileIsNotWrittenOver() throws Exception {
		World w = inTheOffice();
		w.notes().write("{ broken".getBytes("UTF-8"));
		w.mapper.gameMapNote(null, "x");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("could not be changed"));
		assertEquals(8, w.notes().file().length());
		w.room("46870");
		assertEquals("46870", w.here());
	}

	@Test
	public void aNoteKeepsThePlaceLookedAt() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapCommand("room 46870");
		w.here();
		w.mapper.gameMapNote("46870", "x");
		assertEquals("46870", w.here());
		assertEquals("x", w.mapper.currentTile().getNotes());
		w.mapper.gameMapNote("424242", "x");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("not on the game's map"));
	}

	@Test
	public void climbIsNotUp() throws Exception {
		GameMapStore.Installed map = GameMapStore.install(tmp.newFolder(), xml(
				XML.replace("direction=\"west\"", "direction=\"up\"")), URL, "");
		GameRoutes all = GameRoutes.read(map.dir);
		GameNotes mine = GameNotes.NONE.withWay(new GameNotes.Way("58829", "climb", "7", ""));
		assertEquals(1, all.route("58829", "46870", mine).goal.steps);
		mine = mine.withWay(new GameNotes.Way("58829", "U", "7", ""));
		assertEquals(-1, all.route("58829", "46870", mine).goal.steps);
		assertEquals(2, mine.ways.size());
	}

	@Test
	public void aShipMayNameOtherRoomsAndTakeLonger() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapLink("board ship from 58829 to 46870");
		w.mapper.gameMapLink("w from 58829 to 7");
		w.here();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.room("58829");
		assertEquals(GameWalk.ANSWER_MS, w.timerMs);
		w.timer.run();
		assertEquals(GameWalk.BOARD_MS - GameWalk.ANSWER_MS, w.timerMs);
		w.room("424242");
		w.room("424243");
		assertEquals(GameWalk.VOYAGE_MS, w.timerMs);
		assertTrue(w.mapper.gameMap().walk().isWalking());
		w.room("46870");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("you are at Market Square"));
		assertNull(w.timer);
		// A ship that never comes.
		w.room("58829");
		w.here();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.timer.run();
		w.timer.run();
		assertTrue(w.lastNote(), w.lastNote().contains("walk ended"));
	}

	@Test
	public void aDeckWithoutANumberIsARoomToo() throws Exception {
		World w = inTheOffice();
		w.room("58829");
		w.mapper.gameMapLink("board ship from 58829 to 46870");
		w.mapper.gameMapLink("w from 58829 to 7");
		w.here();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.room("\"\"");
		assertEquals(GameWalk.VOYAGE_MS, w.timerMs);
		assertTrue(w.mapper.gameMap().walk().isWalking());
		w.room("46870");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("you are at Market Square"));
		// Nothing starts from the pier while the player is at sea.
		w.room("58829");
		w.room("\"\"");
		w.here();
		w.sent.clear();
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertTrue(w.sent.isEmpty());
		assertTrue(w.lastNote(), w.lastNote().contains("not on the game's map"));
		int ways = GameNotes.read(w.notes().file()).ways.size();
		assertNull(w.mapper.declareMove("disembark"));
		w.mapper.onPlayerCommand("disembark");
		w.room("58830");
		w.here();
		assertEquals(ways, GameNotes.read(w.notes().file()).ways.size());
		// Room.Players and the like carry no number and are no room.
		w.mapper.onGmcpRoomRaw("Room.Players", "{}");
		assertEquals("58830", w.mapper.gameMap().playerRoom());
	}

	@Test
	public void aRefusedStepEndsTheWalkAtOnce() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.onGmcpWrongDir("{\"dir\": \"east\"}");
		assertTrue(w.mapper.gameMap().walk().isWalking());
		w.mapper.onGmcpWrongDir("{\"dir\": \"out\"}");
		assertFalse(w.mapper.gameMap().walk().isWalking());
		assertNull(w.timer);
		assertTrue(w.lastNote(), w.lastNote().contains("did not let you go \"out\""));
		// A goal waiting for that step sets off.
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertEquals(2, w.sent.size());
		w.mapper.onGmcpWrongDir("{\"dir\": \"out\"}");
		w.here();
		assertEquals(list("out", "out", "out"), w.sent);
	}

	@Test
	public void anOwnWayWinsOverAnExitToTheSameRoom() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapLink("climb rope to 58829");
		w.here();
		w.mapper.gameMapRoute("58829", true);
		w.here();
		assertEquals(list("climb rope"), w.sent);
	}

	@Test
	public void ofTwoEqualWaysTheWalkIsTaken() throws Exception {
		World w = new World();
		// 58856 -out-> 58829 -north-> 58830 ; own ship 58856 -> 46870 -up-> 58830
		w.file = XML.replace("<exit direction=\"east\" target=\"58829\"/>",
				"<exit direction=\"east\" target=\"58829\"/><exit direction=\"up\" target=\"58830\"/>");
		w.mapper.onGmcpClientMap(CLIENT_MAP);
		w.room("58856");
		w.mapper.gameMapCommand("");
		w.here();
		w.mapper.gameMapLink("board ship to 46870");
		w.here();
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertEquals(list("out"), w.sent);
	}

	@Test
	public void aMoveOnDeckLeavesTheMarkerAtThePier() throws Exception {
		World w = inTheOffice();
		w.room("58829");
		w.here();
		w.room("\"\"");
		w.mapper.onPlayerCommand("north");
		w.room("\"\"");
		w.mapper.expireFollowAhead(System.currentTimeMillis() + 60000);
		assertEquals("58829", w.here());
	}

	@Test
	public void aShownPathHoldsOnDeck() throws Exception {
		World w = inTheOffice();
		w.room("58829");
		w.mapper.gameMapLink("board ship from 58829 to 46870");
		w.here();
		w.mapper.gameMapRoute("46870", false);
		w.here();
		assertEquals(2, w.mapper.gameMap().walk().shown().ahead.size());
		w.room("\"\"");
		assertEquals(2, w.mapper.gameMap().walk().shown().ahead.size());
	}

	@Test
	public void aNewGoalWaitsForTheShipToo() throws Exception {
		for (int stop = 0; stop < 3; stop++) {
			World w = inTheOffice();
			w.room("58829");
			w.mapper.gameMapLink("board ship from 58829 to 46870");
			w.mapper.gameMapLink("w from 58829 to 7");
			w.here();
			w.mapper.gameMapRoute("46870", true);
			w.here();
			assertEquals(list("board ship"), w.sent);
			if (stop == 1) {
				w.mapper.stopWalk();
			}
			w.timer.run();
			if (stop == 2) {
				w.mapper.stopWalk();
			}
			assertEquals(GameWalk.BOARD_MS - GameWalk.ANSWER_MS, w.timerMs);
			w.mapper.gameMapRoute("58830", true);
			w.here();
			assertEquals(list("board ship"), w.sent);
			assertTrue(w.lastNote(), w.lastNote().contains("board ship"));
			// The ship did not take the player.
			w.timer.run();
			w.here();
			assertEquals(list("board ship", "north"), w.sent);
		}
	}

	@Test
	public void pathKeepsTheAnswerDueAndTheGoalWaiting() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapRoute("46870", true);
		w.here();
		w.mapper.stopWalk();
		w.mapper.gameMapRoute("58830", false);
		w.here();
		w.mapper.gameMapRoute("58830", true);
		w.here();
		w.mapper.gameMapRoute("46870", false);
		w.here();
		assertEquals(list("out"), w.sent);
		w.room("58829");
		w.here();
		assertEquals(list("out", "north"), w.sent);
	}

	@Test
	public void goWaitsForAMoveJustTyped() throws Exception {
		World w = inTheOffice();
		w.room("58829");
		w.here();
		// One exit in the area, one out of it.
		w.mapper.onPlayerCommand("north");
		w.mapper.gameMapRoute("46870", true);
		w.here();
		assertTrue(w.sent.isEmpty());
		w.room("58830");
		w.here();
		assertEquals(list("south"), w.sent);
		w.room("58829");
		w.room("46870");
		w.here();
		w.sent.clear();
		w.mapper.onPlayerCommand("east");
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertTrue(w.sent.isEmpty());
		// The move failed: no room comes, and the goal is not forgotten.
		w.timePassed = true;
		w.timer.run();
		w.here();
		assertEquals(list("east"), w.sent);
	}

	@Test
	public void theMapperOffForgetsTheRoom() throws Exception {
		World w = inTheOffice();
		w.mapper.setEnabled(false);
		w.room("58829");
		w.mapper.gameMapRoute("58830", true);
		assertTrue(w.lastNote(), w.lastNote().contains("the mapper is off"));
		w.mapper.setEnabled(true);
		w.mapper.gameMapRoute("58830", true);
		w.here();
		assertTrue(w.sent.isEmpty());
	}

	@Test
	public void theOverlayHearsOfARoomNotOnTheMap() throws Exception {
		World w = inTheOffice();
		int before = w.changes;
		w.room("424242");
		assertEquals(before + 1, w.changes);
		w.room("424242");
		assertEquals(before + 1, w.changes);
	}

	@Test
	public void aNoteAtALockedDoorDoesNotMoveThePlayer() throws Exception {
		World w = inTheOffice();
		w.room("58829");
		w.here();
		w.mapper.onPlayerCommand("north");
		w.mapper.gameMapNote(null, "door is locked");
		w.here();
		w.mapper.expireFollowAhead(System.currentTimeMillis() + 10000);
		assertEquals("58829", w.here());
	}

	@Test
	public void damagedNotesComeFromTheCopy() throws Exception {
		World w = inTheOffice();
		w.notes().write(new byte[0]);
		w.mapper.gameMapCommand("notes");
		w.here();
		assertTrue(w.lastNote(), w.lastNote().contains("damaged"));
		java.io.FileOutputStream copy = new java.io.FileOutputStream(w.notes().file().getPath() + ".bak");
		copy.write(GameNotes.NONE.withNote("7", "old").toBytes());
		copy.close();
		assertFalse(GameNotes.intact(w.notes().file()));
		w.mapper.gameMapNote(null, "new");
		w.here();
		assertTrue(GameNotes.intact(w.notes().file()));
		assertEquals(2, GameNotes.read(w.notes().file()).notes.size());
	}

	@Test
	public void updateWhileOffLeavesThePlayersMap() throws Exception {
		World w = inTheOffice();
		w.mapper.gameMapCommand("off");
		w.newVersion = true;
		w.mapper.gameMapCommand("update");
		w.here();
		assertFalse(w.mapper.isGameMap());
		assertTrue(w.lastNote(), w.lastNote().contains("is downloaded"));
	}

	@Test
	public void turnedOnWhileUpdatingShowsTheNewVersion() throws Exception {
		World w = inTheOffice();
		File old = w.mapper.getMap().getSourceFile();
		w.mapper.gameMapCommand("off");
		w.newVersion = true;
		w.slowNet = true;
		w.mapper.gameMapCommand("update");
		w.mapper.gameMapCommand("on");
		w.here();
		assertTrue(w.mapper.isGameMap());
		w.net.run();
		w.here();
		assertTrue(w.mapper.isGameMap());
		assertFalse(old.equals(w.mapper.getMap().getSourceFile()));
	}

	@Test
	public void aNewVersionWithoutThePlayersRoomIsShown() throws Exception {
		World w = inTheOffice();
		File old = w.mapper.getMap().getSourceFile();
		w.file = XML.replace("id=\"58856\"", "id=\"58857\"");
		w.newVersion = true;
		w.mapper.gameMapCommand("update");
		w.room("58856");
		w.here();
		assertFalse(old.equals(w.mapper.getMap().getSourceFile()));
	}

	@Test
	public void aKnownWayIsNotReportedAgain() throws Exception {
		World w = inTheOffice();
		w.mapper.declareMove("enter portal");
		w.room("7");
		w.here();
		w.room("58856");
		w.here();
		int notes = w.notes.size();
		w.mapper.declareMove("enter portal");
		w.room("7");
		w.here();
		assertEquals(notes, w.notes.size());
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
		GameRoutes all = GameRoutes.read(map.dir);
		// Counted from the same file by a separate script.
		GameRoutes.Place far = farthest(all.find("46870", "e", GameNotes.NONE, Integer.MAX_VALUE));
		assertEquals(518, far.steps);
		for (String to : new String[] { "58856", far.id }) {
			GameRoutes.Route route = all.route("46870", to, GameNotes.NONE);
			String at = "46870";
			for (int i = 0; i < route.commands.size(); i++) {
				MapTile room = GameMapStore.loadArea(map.areaFileOf(at)).findTile(at);
				at = exit(room, route.commands.get(i)).getToId();
				assertEquals(route.rooms.get(i + 1), at);
			}
			assertEquals(to, at);
		}
	}

	private static GameRoutes.Place farthest(final List<GameRoutes.Place> places) {
		GameRoutes.Place far = places.get(0);
		for (GameRoutes.Place p : places) {
			far = p.steps > far.steps ? p : far;
		}
		return far;
	}
}
