package com.resurrection.blowtorch2.lib.mapper;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * The map a game publishes, kept apart from the player's own maps: one
 * directory per world, one file per area, never written after install.
 *
 * <pre>
 * current            name of the installed version directory
 * v123/meta.json     url, etag, room count
 * v123/rooms.txt     line n: the room ids in area-n
 * v123/area-n.txt.gz  see {@link #areaText}
 * </pre>
 */
final class GameMapStore {

	/** Unpacked. StickMUD's 33674 rooms are 9.7 MB. */
	static final long MAX_BYTES = 64L * 1024 * 1024;
	private static final Charset UTF8 = Charset.forName("UTF-8");

	/** Versions on screen: two characters in one game share the directory. */
	private static final Map<Object, File> HELD = new java.util.WeakHashMap<Object, File>();

	private GameMapStore() {
	}

	static void hold(final Object user, final File version) {
		synchronized (HELD) {
			HELD.put(user, version);
		}
	}

	static void release(final Object user) {
		synchronized (HELD) {
			HELD.remove(user);
		}
	}

	private static boolean isHeld(final File version) {
		synchronized (HELD) {
			return HELD.containsValue(version);
		}
	}

	static final class Installed {
		final File dir;
		final String url;
		final String etag;
		final int areas;
		private final Map<String, Integer> areaOfRoom;

		Installed(final File dir, final String url, final String etag, final int areas,
				final Map<String, Integer> areaOfRoom) {
			this.dir = dir;
			this.url = url;
			this.etag = etag;
			this.areas = areas;
			this.areaOfRoom = areaOfRoom;
		}

		int rooms() {
			return areaOfRoom.size();
		}

		/** File of the area this room is in, or null when the game's map lacks the room. */
		File areaFileOf(final String roomId) {
			Integer n = roomId != null ? areaOfRoom.get(roomId) : null;
			return n != null ? areaFile(dir, n) : null;
		}

		File firstArea() {
			return areaFile(dir, 0);
		}
	}

	static File areaFile(final File dir, final int n) {
		return new File(dir, "area-" + n + ".txt.gz");
	}

	/** Parse and store; the version in use stays until the new one is complete. */
	static Installed install(final File worldDir, final InputStream in, final String url,
			final String etag) throws IOException, JSONException {
		List<MudMap> areas = MmpParser.parse(new CappedStream(in, MAX_BYTES));
		File dir = new File(worldDir, "v" + System.currentTimeMillis());
		for (int i = 1; dir.exists(); i++) {
			dir = new File(worldDir, "v" + System.currentTimeMillis() + "-" + i);
		}
		if (!dir.mkdirs()) {
			throw new IOException("cannot create " + dir);
		}
		boolean done = false;
		try {
			Map<String, Integer> index = new HashMap<String, Integer>();
			StringBuilder rooms = new StringBuilder();
			for (int n = 0; n < areas.size(); n++) {
				MudMap area = areas.get(n);
				write(areaFile(dir, n), areaText(area), true);
				for (MapTile tile : area.getTiles()) {
					index.put(tile.getId(), n);
					rooms.append(tile.getId()).append(' ');
				}
				rooms.append('\n');
			}
			write(new File(dir, "rooms.txt"), rooms.toString(), false);
			JSONObject meta = new JSONObject();
			meta.put("url", url != null ? url : "");
			meta.put("etag", etag != null ? etag : "");
			write(new File(dir, "meta.json"), meta.toString(), false);
			File pointer = new File(worldDir, "current.tmp");
			write(pointer, dir.getName(), false);
			if (!pointer.renameTo(new File(worldDir, "current"))) {
				throw new IOException("cannot switch to the new map");
			}
			done = true;
			return new Installed(dir, url, etag, areas.size(), index);
		} finally {
			dropOthers(worldDir, done ? dir : currentDir(worldDir));
		}
	}

	/** The installed version, or null. */
	static Installed open(final File worldDir) throws IOException, JSONException {
		File dir = currentDir(worldDir);
		if (dir == null) {
			return null;
		}
		JSONObject meta = new JSONObject(read(new File(dir, "meta.json")));
		Map<String, Integer> index = new HashMap<String, Integer>();
		int n = 0;
		BufferedReader r = new BufferedReader(new InputStreamReader(
				new FileInputStream(new File(dir, "rooms.txt")), UTF8));
		try {
			for (String line = r.readLine(); line != null; line = r.readLine()) {
				for (String id : line.split(" ")) {
					if (id.length() > 0) {
						index.put(id, n);
					}
				}
				n++;
			}
		} finally {
			r.close();
		}
		if (n == 0) {
			return null;
		}
		return new Installed(dir, meta.optString("url", ""), meta.optString("etag", ""),
				n, index);
	}

	/**
	 * First line the area's name, then a line per room: id, floor, x, y, title, and
	 * three fields per exit: command, target room, area it leads to (empty: this one).
	 * JSON took 2.1 s to read 5153 rooms on a Pixel 9a.
	 */
	static String areaText(final MudMap area) {
		StringBuilder sb = new StringBuilder(area.getTiles().size() * 120);
		sb.append(area.getName()).append('\n');
		for (MapTile t : area.getTiles()) {
			sb.append(t.getId()).append('\t').append(area.findLevel(t.getLevelId()).getIndex())
					.append('\t').append(t.getGridX()).append('\t').append(t.getGridY())
					.append('\t').append(t.getTitle());
			for (MapExit e : t.getExits()) {
				sb.append('\t').append(e.getCommand()).append('\t').append(e.getToId())
						.append('\t').append(e.getTargetMap() != null ? e.getTargetMap() : "");
			}
			sb.append('\n');
		}
		return sb.toString();
	}

	static BufferedReader areaReader(final File file) throws IOException {
		return new BufferedReader(new InputStreamReader(
				new GZIPInputStream(new FileInputStream(file), 16384), UTF8), 16384);
	}

	static String areaName(final File file) throws IOException {
		BufferedReader r = areaReader(file);
		try {
			return r.readLine();
		} finally {
			r.close();
		}
	}

	/** One area, marked read-only by its source file. */
	static MudMap loadArea(final File file) throws IOException {
		BufferedReader r = areaReader(file);
		try {
			MudMap map = new MudMap("game-area", r.readLine());
			map.setSourceFile(file);
			Map<Integer, MapLevel> floors = new TreeMap<Integer, MapLevel>();
			for (String line = r.readLine(); line != null; line = r.readLine()) {
				String[] f = line.split("\t", -1);
				MapTile tile = new MapTile(f[0], null, Integer.parseInt(f[2]),
						Integer.parseInt(f[3]));
				tile.setExternalId(f[0]);
				tile.setTitle(f[4]);
				tile.setLevelId(floor(floors, Integer.parseInt(f[1])).getId());
				for (int i = 5; i + 2 < f.length; i += 3) {
					MapExit exit = exit(f[0], f[i], f[i + 1]);
					if (f[i + 2].length() > 0) {
						exit.setTargetMap(f[i + 2]);
					}
					tile.addExit(exit);
				}
				map.getTiles().add(tile);
			}
			map.setLevels(new ArrayList<MapLevel>(floors.values()));
			return map;
		} catch (RuntimeException e) {
			throw new IOException("damaged map file " + file.getName(), e);
		} finally {
			r.close();
		}
	}

	static MapLevel floor(final Map<Integer, MapLevel> floors, final int z) {
		MapLevel level = floors.get(z);
		if (level == null) {
			level = new MapLevel("z" + z, Integer.toString(z), z);
			floors.put(z, level);
		}
		return level;
	}

	static MapExit exit(final String from, final String command, final String to) {
		MapExit exit = new MapExit(from, to, command, MapDirections.gridDelta(command) == null,
				null);
		// The game itself says where this exit goes.
		exit.setVerified(true);
		return exit;
	}

	private static File currentDir(final File worldDir) {
		File pointer = new File(worldDir, "current");
		if (!pointer.isFile()) {
			return null;
		}
		try {
			File dir = new File(worldDir, read(pointer).trim());
			return new File(dir, "meta.json").isFile() ? dir : null;
		} catch (IOException e) {
			return null;
		}
	}

	private static void dropOthers(final File worldDir, final File keep) {
		File[] all = worldDir.listFiles();
		if (all == null) {
			return;
		}
		for (File f : all) {
			if (f.isDirectory() && f.getName().startsWith("v") && !f.equals(keep)
					&& !isHeld(f)) {
				File[] inside = f.listFiles();
				if (inside != null) {
					for (File g : inside) {
						g.delete();
					}
				}
				f.delete();
			}
		}
	}

	private static void write(final File file, final String text, final boolean gzip)
			throws IOException {
		FileOutputStream out = new FileOutputStream(file);
		try {
			Writer w = new BufferedWriter(new OutputStreamWriter(
					gzip ? new GZIPOutputStream(out) : out, UTF8));
			w.write(text);
			w.close();
		} finally {
			out.close();
		}
	}

	private static String read(final File file) throws IOException {
		FileInputStream in = new FileInputStream(file);
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[4096];
			for (int n = in.read(buf); n >= 0; n = in.read(buf)) {
				out.write(buf, 0, n);
			}
			return new String(out.toByteArray(), UTF8);
		} finally {
			in.close();
		}
	}

	private static final class CappedStream extends FilterInputStream {
		private long left;

		CappedStream(final InputStream in, final long max) {
			super(in);
			left = max;
		}

		@Override
		public int read() throws IOException {
			int b = super.read();
			if (b >= 0) {
				count(1);
			}
			return b;
		}

		@Override
		public int read(final byte[] b, final int off, final int len) throws IOException {
			int n = super.read(b, off, len);
			if (n > 0) {
				count(n);
			}
			return n;
		}

		private void count(final int n) throws IOException {
			left -= n;
			if (left < 0) {
				throw new IOException("the map file is over " + (MAX_BYTES >> 20) + " MB");
			}
		}
	}
}
