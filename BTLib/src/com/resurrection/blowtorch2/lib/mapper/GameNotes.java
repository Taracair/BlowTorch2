package com.resurrection.blowtorch2.lib.mapper;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * What the player added to the game's map: notes on rooms and ways the game's file
 * lacks. Kept apart from that file, so a newer one does not touch them. Immutable.
 */
final class GameNotes {

	/** Where one world's notes are kept. */
	interface Store {
		File file();

		void write(byte[] data) throws IOException;
	}

	static final class Way {
		final String from;
		final String command;
		final String to;
		/** Name of the area {@code to} is in, or empty for the one {@code from} is in. */
		final String toArea;

		Way(final String from, final String command, final String to, final String toArea) {
			this.from = from;
			this.command = command;
			this.to = to;
			this.toArea = toArea;
		}

		/** One way per room and command, as in the game. */
		boolean is(final String room, final String cmd) {
			return from.equals(room) && sameCommand(command, cmd);
		}
	}

	static final GameNotes NONE = new GameNotes(Collections.<String, String>emptyMap(),
			Collections.<Way>emptyList());

	/** Shown as {@link #NONE} when neither the file nor its copy can be read. */
	static final GameNotes UNREADABLE = new GameNotes(NONE.notes, NONE.ways);

	/** Room id to text. */
	final Map<String, String> notes;
	final List<Way> ways;

	private GameNotes(final Map<String, String> notes, final List<Way> ways) {
		this.notes = notes;
		this.ways = ways;
	}

	private static final List<String> SHORT = java.util.Arrays.asList(
			"n", "s", "e", "w", "ne", "nw", "se", "sw", "u", "d");
	private static final List<String> LONG = java.util.Arrays.asList("north", "south", "east",
			"west", "northeast", "northwest", "southeast", "southwest", "up", "down");

	/** Not the mapper's word list, where "climb" is "up": here a tree and a stair are two ways. */
	static boolean sameCommand(final String a, final String b) {
		return longForm(a).equals(longForm(b));
	}

	private static String longForm(final String command) {
		String c = command.trim().toLowerCase(java.util.Locale.US);
		int at = SHORT.indexOf(c);
		return at >= 0 ? LONG.get(at) : c;
	}

	/** From the copy {@code AtomicFiles} made before the last write, when the file is damaged. */
	static GameNotes read(final File file) throws IOException, JSONException {
		if (!file.isFile()) {
			return NONE;
		}
		try {
			return parse(file);
		} catch (JSONException e) {
			File copy = new File(file.getPath() + ".bak");
			if (!copy.isFile()) {
				throw new IOException("the file is damaged", e);
			}
			return parse(copy);
		}
	}

	/** @return false when writing must not copy this file over the copy it was read from */
	static boolean intact(final File file) {
		try {
			parse(file);
			return true;
		} catch (IOException e) {
			return false;
		} catch (JSONException e) {
			return false;
		}
	}

	private static GameNotes parse(final File file) throws IOException, JSONException {
		byte[] data = new byte[(int) file.length()];
		FileInputStream in = new FileInputStream(file);
		try {
			for (int at = 0; at < data.length;) {
				int n = in.read(data, at, data.length - at);
				if (n < 0) {
					throw new IOException("short read of " + file.getName());
				}
				at += n;
			}
		} finally {
			in.close();
		}
		JSONObject root = new JSONObject(new String(data, Charset.forName("UTF-8")));
		Map<String, String> notes = new LinkedHashMap<String, String>();
		JSONArray n = root.getJSONArray("notes");
		for (int i = 0; i < n.length(); i++) {
			notes.put(n.getJSONObject(i).getString("room"), n.getJSONObject(i).getString("text"));
		}
		List<Way> ways = new ArrayList<Way>();
		JSONArray w = root.getJSONArray("ways");
		for (int i = 0; i < w.length(); i++) {
			JSONObject o = w.getJSONObject(i);
			ways.add(new Way(o.getString("from"), o.getString("command"), o.getString("to"),
					o.optString("toArea", "")));
		}
		return new GameNotes(notes, ways);
	}

	byte[] toBytes() throws JSONException {
		JSONArray n = new JSONArray();
		for (Map.Entry<String, String> e : notes.entrySet()) {
			n.put(new JSONObject().put("room", e.getKey()).put("text", e.getValue()));
		}
		JSONArray w = new JSONArray();
		for (Way way : ways) {
			w.put(new JSONObject().put("from", way.from).put("command", way.command)
					.put("to", way.to).put("toArea", way.toArea));
		}
		return new JSONObject().put("version", 1).put("notes", n).put("ways", w).toString(1)
				.getBytes(Charset.forName("UTF-8"));
	}

	/** Changes whenever the file does; for caches in the other process. */
	static String stamp(final File file) {
		return file.lastModified() + "/" + file.length();
	}

	/** @param text empty to remove the note */
	GameNotes withNote(final String room, final String text) {
		Map<String, String> n = new LinkedHashMap<String, String>(notes);
		n.remove(room);
		if (text.length() > 0) {
			n.put(room, text);
		}
		return new GameNotes(n, ways);
	}

	GameNotes withWay(final Way way) {
		List<Way> w = new ArrayList<Way>(withoutWay(way.from, way.command).ways);
		w.add(way);
		return new GameNotes(notes, w);
	}

	GameNotes withoutWay(final String from, final String command) {
		List<Way> w = new ArrayList<Way>();
		for (Way way : ways) {
			if (!way.is(from, command)) {
				w.add(way);
			}
		}
		return new GameNotes(notes, w);
	}

	List<Way> waysFrom(final String room) {
		List<Way> w = new ArrayList<Way>();
		for (Way way : ways) {
			if (way.from.equals(room)) {
				w.add(way);
			}
		}
		return w;
	}

	/** Onto an area just read. The player's way takes the place of the game's exit with that command. */
	void applyTo(final MudMap area) {
		if (notes.isEmpty() && ways.isEmpty()) {
			return;
		}
		Map<String, MapTile> byId = new HashMap<String, MapTile>();
		for (MapTile tile : area.getTiles()) {
			byId.put(tile.getId(), tile);
		}
		for (Map.Entry<String, String> e : notes.entrySet()) {
			MapTile tile = byId.get(e.getKey());
			if (tile != null) {
				tile.setNotes(e.getValue());
			}
		}
		for (Way way : ways) {
			MapTile tile = byId.get(way.from);
			if (tile == null) {
				continue;
			}
			List<MapExit> exits = new ArrayList<MapExit>();
			for (MapExit exit : tile.getExits()) {
				if (!sameCommand(exit.getCommand(), way.command)) {
					exits.add(exit);
				}
			}
			MapExit own = GameMapStore.exit(way.from, way.command, way.to);
			if (!byId.containsKey(way.to)) {
				own.setTargetMap(way.toArea.length() > 0 ? way.toArea : "another area");
			}
			exits.add(own);
			tile.setExits(exits);
		}
	}
}
