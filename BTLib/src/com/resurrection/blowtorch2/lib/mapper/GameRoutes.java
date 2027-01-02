package com.resurrection.blowtorch2.lib.mapper;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.resurrection.blowtorch2.lib.responder.GameText;

/** Every room and exit of the game's map at once, for routes and searches across areas. */
final class GameRoutes {

	static final class Place {
		final String id;
		final String title;
		final String area;
		/** From where the player is; -1 when no way is known. */
		final int steps;

		Place(final String id, final String title, final String area, final int steps) {
			this.id = id;
			this.title = title;
			this.area = area;
			this.steps = steps;
		}

		String label() {
			return (title.length() > 0 ? title : "(untitled)") + " — " + area;
		}
	}

	static final class Route {
		final Place goal;
		final List<String> commands;
		/** One more than {@link #commands}: starts with the room the player is in. */
		final List<String> rooms;

		Route(final Place goal, final List<String> commands, final List<String> rooms) {
			this.goal = goal;
			this.commands = commands;
			this.rooms = rooms;
		}
	}

	/** Installed version this was read from. */
	final File version;
	private final List<String> ids = new ArrayList<String>();
	private final List<String> titles = new ArrayList<String>();
	private final List<Integer> areas = new ArrayList<Integer>();
	private final List<String> areaNames = new ArrayList<String>();
	/** In lower case, for searches. */
	private final List<String> titlesLower = new ArrayList<String>();
	private final List<String> areasLower = new ArrayList<String>();
	/** Exit name to itself, or to an empty string when it must not be sent. */
	private final Map<String, String> exitNames = new HashMap<String, String>();
	/** Command and target room id, in turn. */
	private final List<String[]> exits = new ArrayList<String[]>();
	private final Map<String, Integer> index = new HashMap<String, Integer>();
	private int[][] targets;

	private GameRoutes(final File version) {
		this.version = version;
	}

	static GameRoutes read(final File version) throws IOException {
		GameRoutes r = new GameRoutes(version);
		for (int n = 0;; n++) {
			File file = GameMapStore.areaFile(version, n);
			if (!file.isFile()) {
				break;
			}
			r.addArea(file);
		}
		if (r.ids.isEmpty()) {
			throw new IOException("no areas in " + version);
		}
		r.link();
		return r;
	}

	private void addArea(final File file) throws IOException {
		Map<String, String> lower = new HashMap<String, String>();
		List<String> out = new ArrayList<String>();
		BufferedReader in = GameMapStore.areaReader(file);
		try {
			String name = in.readLine();
			areaNames.add(name);
			areasLower.add(name.toLowerCase(Locale.US));
			Integer area = areaNames.size() - 1;
			for (String line = in.readLine(); line != null; line = in.readLine()) {
				// id, floor, x, y, title, then command, target, area for each exit
				int idEnd = line.indexOf('\t');
				int titleAt = idEnd;
				for (int i = 0; i < 3 && titleAt >= 0; i++) {
					titleAt = line.indexOf('\t', titleAt + 1);
				}
				if (titleAt < 0) {
					throw new IOException("damaged map file " + file.getName());
				}
				int at = end(line, titleAt + 1);
				String id = line.substring(0, idEnd);
				String title = line.substring(titleAt + 1, at);
				String low = lower.get(title);
				if (low == null) {
					low = title.toLowerCase(Locale.US);
					lower.put(title, low);
				}
				index.put(id, ids.size());
				ids.add(id);
				titles.add(title);
				titlesLower.add(low);
				areas.add(area);
				out.clear();
				while (at < line.length()) {
					int target = end(line, at + 1);
					int other = end(line, target + 1);
					String command = sendable(line.substring(at + 1, target));
					if (command.length() > 0) {
						out.add(command);
						out.add(line.substring(Math.min(target + 1, other), other));
					}
					at = end(line, other + 1);
				}
				exits.add(out.toArray(new String[0]));
			}
		} finally {
			in.close();
		}
	}

	/** Where the field starting here ends. */
	private static int end(final String line, final int from) {
		int tab = line.indexOf('\t', from);
		return tab >= 0 ? tab : line.length();
	}

	/** The name comes from the network and is about to be sent. */
	private String sendable(final String name) {
		String have = exitNames.get(name);
		if (have == null) {
			have = GameText.isPlainName(name) ? name : "";
			exitNames.put(name, have);
		}
		return have;
	}

	private void link() {
		targets = new int[ids.size()][];
		for (int i = 0; i < targets.length; i++) {
			String[] e = exits.get(i);
			String[] commands = new String[e.length / 2];
			targets[i] = new int[commands.length];
			for (int k = 0; k < commands.length; k++) {
				commands[k] = e[2 * k];
				Integer to = index.get(e[2 * k + 1]);
				targets[i][k] = to != null ? to : -1;
			}
			exits.set(i, commands);
		}
	}

	boolean has(final String room) {
		return room != null && index.containsKey(room);
	}

	/** Breadth-first from one room. */
	private final class Walk {
		final int[] steps = new int[ids.size()];
		final int[] before = new int[ids.size()];
		final String[] by = new String[ids.size()];
		/** Nearest first, then the rooms no way leads to. */
		final int[] order = new int[ids.size()];

		Walk(final String from) {
			Arrays.fill(steps, -1);
			int end = 0;
			Integer start = from != null ? index.get(from) : null;
			if (start != null) {
				steps[start] = 0;
				order[end++] = start;
			}
			for (int at = 0; at < end; at++) {
				int room = order[at];
				for (int k = 0; k < targets[room].length; k++) {
					int to = targets[room][k];
					if (to >= 0 && steps[to] < 0) {
						steps[to] = steps[room] + 1;
						before[to] = room;
						by[to] = exits.get(room)[k];
						order[end++] = to;
					}
				}
			}
			for (int i = 0; i < steps.length; i++) {
				if (steps[i] < 0) {
					order[end++] = i;
				}
			}
		}

		Place place(final int room) {
			return new Place(ids.get(room), titles.get(room), areaNames.get(areas.get(room)),
					steps[room]);
		}
	}

	/** 0 best: title, area name, part of a title, part of an area name; 4 is no match. */
	private int rank(final int room, final String q) {
		String title = titlesLower.get(room);
		String area = areasLower.get(areas.get(room));
		return title.equals(q) ? 0 : area.equals(q) ? 1 : title.contains(q) ? 2
				: area.contains(q) ? 3 : 4;
	}

	/**
	 * To the room with this number, or the nearest one that fits the text best.
	 *
	 * @return null when nothing fits; no commands when no way is known, or when already there
	 */
	Route route(final String from, final String query) {
		Walk walk = new Walk(from);
		int goal = -1;
		Integer exact = index.get(query.trim());
		if (exact != null) {
			goal = exact;
		} else {
			String q = query.trim().toLowerCase(Locale.US);
			int best = 4;
			for (int room : walk.order) {
				if (goal >= 0 && walk.steps[room] < 0 && walk.steps[goal] >= 0) {
					// Whatever fits better from here on cannot be reached.
					break;
				}
				int rank = rank(room, q);
				if (rank < best) {
					best = rank;
					goal = room;
				}
			}
		}
		if (goal < 0) {
			return null;
		}
		List<String> commands = new ArrayList<String>();
		List<String> rooms = new ArrayList<String>();
		rooms.add(ids.get(goal));
		for (int at = goal; walk.steps[at] > 0; at = walk.before[at]) {
			commands.add(walk.by[at]);
			rooms.add(ids.get(walk.before[at]));
		}
		Collections.reverse(commands);
		Collections.reverse(rooms);
		return new Route(walk.place(goal), commands, rooms);
	}

	/** Rooms with this text in the title, nearest first; if none, the nearest room of each area so named. */
	List<Place> find(final String from, final String query, final int limit) {
		List<Place> out = new ArrayList<Place>();
		String q = query.trim().toLowerCase(Locale.US);
		if (q.length() == 0) {
			return out;
		}
		Walk walk = new Walk(from);
		Integer exact = index.get(q);
		if (exact != null) {
			out.add(walk.place(exact));
		}
		for (int i = 0; i < walk.order.length && out.size() < limit; i++) {
			if (titlesLower.get(walk.order[i]).contains(q)) {
				out.add(walk.place(walk.order[i]));
			}
		}
		if (out.isEmpty()) {
			boolean[] seen = new boolean[areaNames.size()];
			for (int i = 0; i < walk.order.length && out.size() < limit; i++) {
				int area = areas.get(walk.order[i]);
				if (!seen[area] && areasLower.get(area).contains(q)) {
					seen[area] = true;
					out.add(walk.place(walk.order[i]));
				}
			}
		}
		return out;
	}
}
