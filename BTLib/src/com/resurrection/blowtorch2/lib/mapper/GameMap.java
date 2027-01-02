package com.resurrection.blowtorch2.lib.mapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

import org.json.JSONException;

/**
 * The map a game offers through GMCP {@code Client.Map}: asks before the first
 * download, keeps it up to date, and shows the area the player is in.
 * <p>
 * Everything here runs on the mapper's thread except the {@code background} and
 * {@code network} tasks, which touch only what they are handed.
 */
final class GameMap {

	static final String NONE = "";
	static final String OFFERED = "offered";
	static final String OFF = "off";
	static final String ON = "on";

	interface Host extends GameWalk.Host {
		/** Where this world's map is kept, or null when there is no world. */
		File worldDir();

		/** How long a move the player typed may still wait for its room; 0 for none. */
		long moveDue();

		/** The player's notes for this world. */
		GameNotes.Store notes();

		/** The game map is about to replace the player's own. */
		void entering();

		/** Show this area. {@code room} may be missing from it; null keeps the place shown. */
		void show(MudMap area, String room);

		String recall(String key);

		void remember(String key, String value);
	}

	interface Fetcher {
		/** The newly installed version, or null when {@code have} is still current. */
		GameMapStore.Installed fetch(File worldDir, String url, GameMapStore.Installed have)
				throws IOException, JSONException;
	}

	private static final String KEY_ON = "on";
	private static final String KEY_OFFER_SHOWN = "offered";
	private static final String KEY_ROOM = "room";
	private static final int TIMEOUT_MS = 20000;

	private final Host host;
	private final Fetcher fetcher;
	private final Executor background;
	private final Executor network;
	private final Executor main;

	private String url;
	private boolean on;
	private boolean fetching;
	private GameMapStore.Installed installed;
	private String lastRoom;
	/** Only the newest area load may be shown. */
	private volatile int loads;
	/** The area being read and the room to show in it, or null. */
	private File loading;
	private String loadingRoom;
	/** The area on screen. */
	private File shownArea;
	/** What is being downloaded is to be shown when it is here. */
	private boolean showFetched;
	/** An area could not be read, so the next download must not be skipped as unchanged. */
	private boolean damaged;
	private final GameWalk walk;
	/** Read at the first search or route; about 34000 rooms in StickMUD. */
	private volatile GameRoutes routes;
	/** Only the newest route may answer. */
	private int asks;
	private boolean routeAsked;

	GameMap(final Host host, final Fetcher fetcher, final Executor background,
			final Executor network, final Executor main) {
		this.host = host;
		this.fetcher = fetcher;
		this.background = background;
		this.network = network;
		this.main = main;
		walk = new GameWalk(host);
	}

	boolean isOn() {
		return on;
	}

	/** For the Maps list: {@link #NONE}, {@link #OFFERED}, {@link #OFF} or {@link #ON}. */
	String state() {
		if (on) {
			return ON;
		}
		File dir = host.worldDir();
		if (dir != null && new File(dir, "current").isFile()) {
			return OFF;
		}
		return url != null ? OFFERED : NONE;
	}

	/** A world was opened: return to the game map if that is what was shown last. */
	void start() {
		leave();
		installed = null;
		damaged = false;
		if ("1".equals(host.recall(KEY_ON))) {
			openInstalled(false);
		}
	}

	/** GMCP {@code Client.Map}. */
	void offered(final String offer) {
		String u = offer != null ? offer.trim() : "";
		String lower = u.toLowerCase(Locale.US);
		if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
			return;
		}
		url = u;
		if (on) {
			// Without an ETag every connect would download the whole file again.
			if (installed.etag.length() > 0 || !u.equals(installed.url)) {
				fetch(false, on);
			}
		} else if (!"1".equals(host.recall(KEY_ON)) && !u.equals(host.recall(KEY_OFFER_SHOWN))) {
			if (host.note("Mapper: this game has a map of its own. Type .map game to download and"
					+ " show it, now or later. Your own map is kept.")) {
				host.remember(KEY_OFFER_SHOWN, u);
			}
		}
	}

	void turnOn() {
		if (on) {
			host.note("Mapper: the game's map is already on. .map game off goes back to yours.");
			return;
		}
		if (host.worldDir() == null) {
			host.note("Mapper: no world is open.");
			return;
		}
		openInstalled(true);
	}

	/** Leave the game map; the caller opens the player's own. */
	void turnOff() {
		leave();
		host.remember(KEY_ON, "0");
	}

	private void leave() {
		on = false;
		showFetched = false;
		shownArea = null;
		routes = null;
		asks++;
		routeAsked = false;
		walk.clear();
		dropLoad();
		GameMapStore.release(this);
	}

	private void dropLoad() {
		loads++;
		loading = null;
	}

	/** On, or about to be once its download is done. */
	boolean isWanted() {
		return on || showFetched;
	}

	void update() {
		if (url == null && installed == null) {
			host.note("Mapper: this game has not sent the address of a map.");
			return;
		}
		fetch(true, on);
	}

	/** The player is in this room, empty for one without a number, and it is not in the area on screen. */
	void arrived(final String room) {
		boolean moved = !room.equals(lastRoom);
		lastRoom = room;
		walk.arrived(room);
		if (on && installed != null) {
			File area = installed.areaFileOf(room);
			if (area != null) {
				load(area, room);
			} else if (moved) {
				// The overlay offers a way from the player's room, so it has to know it.
				host.changed();
			}
		}
	}

	/** The player is in this room of the area on screen. */
	void at(final String room) {
		lastRoom = room;
		walk.arrived(room);
		if (loading == null) {
			return;
		}
		File area = installed.areaFileOf(room);
		boolean newer = shownArea == null || !installed.dir.equals(shownArea.getParentFile());
		if (newer || area != null && area.equals(loading)) {
			// A newer version, which may lack this room, or a changed note is on its way.
			if (area != null) {
				load(area, room);
			}
		} else {
			// It was asked for from an older room.
			dropLoad();
		}
	}

	/** Show the area of a room the player is not in. */
	boolean view(final String room) {
		File area = on && installed != null ? installed.areaFileOf(room) : null;
		if (area == null) {
			return false;
		}
		load(area, room);
		return true;
	}

	GameWalk walk() {
		return walk;
	}

	boolean hasRoom(final String room) {
		return installed != null && installed.areaFileOf(room) != null;
	}

	/** Where the game says the player is; the map may be showing another room. */
	String playerRoom() {
		return lastRoom;
	}

	/** A new connection, or room numbers turned off: where the player is has to be said anew. */
	void forgetPlayer() {
		lastRoom = null;
		asks++;
		routeAsked = false;
		walk.clear();
		if (on) {
			host.changed();
		}
	}

	/** @return false when there was nothing to stop */
	boolean stopWalk() {
		boolean asked = routeAsked;
		asks++;
		routeAsked = false;
		return walk.stop() || asked;
	}

	private interface Ask {
		/** In the background. @return what to do with the answer */
		Runnable answer(GameRoutes all, String from, GameNotes mine);
	}

	/** Find the way to a room anywhere in the game. @param go walk it, or only show it */
	void route(final String query, final boolean go) {
		if (lastRoom == null) {
			walk.tell("the game has not said which room you are in. Take a step first.");
			return;
		}
		if (lastRoom.length() == 0) {
			walk.tell("the room you are in is not on the game's map.");
			return;
		}
		final int ask = go ? ++asks : asks;
		routeAsked |= go;
		ask(new Ask() {
			@Override
			public Runnable answer(final GameRoutes all, final String from, final GameNotes mine) {
				final boolean known = all.has(from);
				final GameRoutes.Route r = all.route(from, query, mine);
				return new Runnable() {
					@Override
					public void run() {
						if (!go) {
							routed(r, known, from, query, false);
						} else if (ask == asks) {
							routeAsked = false;
							routed(r, known, from, query, true);
						}
					}
				};
			}
		});
	}

	private void routed(final GameRoutes.Route r, final boolean known, final String from,
			final String query, final boolean go) {
		if (r == null) {
			walk.tell("no room or area called \"" + query + "\" on the game's map.");
			return;
		}
		if (go) {
			walk.expect(lastRoom, host.moveDue());
		}
		// A walk has a command out at all times, and its room is the one to start from.
		if (go && walk.whenStill(new Runnable() {
			@Override
			public void run() {
				route(query, true);
			}
		})) {
			return;
		}
		if (!from.equals(lastRoom)) {
			route(query, go);
		} else if (r.goal.steps == 0) {
			walk.tell("you are at " + r.goal.label() + ".");
		} else if (!known) {
			walk.tell("the room you are in is not on the game's map.");
		} else if (r.goal.steps < 0) {
			walk.tell("the game's map has no way from here to " + r.goal.label() + " ("
					+ r.goal.id + ").");
		} else {
			host.note(routeText(r, go));
			if (go || !walk.isWalking()) {
				walk.start(r, go);
			}
		}
	}

	private static String routeText(final GameRoutes.Route r, final boolean go) {
		String head = r.goal.label() + " (" + r.goal.id + "), " + r.commands.size() + " steps";
		if (go) {
			return "Mapper: walking to " + head + ". .map stop ends it.";
		}
		StringBuilder sb = new StringBuilder("Mapper path to ").append(head).append(": ");
		for (int i = 0; i < r.commands.size(); i++) {
			sb.append(i > 0 ? "; " : "").append(r.commands.get(i));
		}
		return sb.toString();
	}

	void find(final String query) {
		ask(new Ask() {
			@Override
			public Runnable answer(final GameRoutes all, final String from, final GameNotes mine) {
				final int most = 20;
				List<GameRoutes.Place> found = all.find(from, query, mine, most + 1);
				final StringBuilder sb = new StringBuilder();
				if (found.isEmpty()) {
					sb.append("Mapper: no room or area called \"").append(query)
							.append("\" on the game's map.");
				} else {
					sb.append("Mapper find \"").append(query).append("\", nearest first:");
				}
				for (int i = 0; i < found.size() && i < most; i++) {
					GameRoutes.Place p = found.get(i);
					sb.append("\n  ").append(p.id).append("  ").append(p.label()).append(", ")
							.append(p.steps < 0 ? "no way known" : p.steps + " steps");
					if (p.note.length() > 0) {
						sb.append(" — ").append(p.note.replace('\n', ' '));
					}
				}
				if (found.size() > most) {
					sb.append("\n  …");
				}
				return new Runnable() {
					@Override
					public void run() {
						host.note(sb.toString());
					}
				};
			}
		});
	}

	private void ask(final Ask question) {
		final File version = installed.dir;
		final String from = lastRoom;
		final File notes = host.notes().file();
		if (!isRead(version)) {
			// 2.8 s for StickMUD's map on a Pixel 9a (debug build).
			host.note("Mapper: reading the whole map, this takes a few seconds the first time…");
		}
		background.execute(new Runnable() {
			@Override
			public void run() {
				Runnable answer = null;
				boolean broken = false;
				try {
					GameRoutes all = routes;
					if (all == null || !version.equals(all.version)) {
						all = GameRoutes.read(version);
						routes = all;
					}
					answer = question.answer(all, from, readNotes(notes));
				} catch (Exception e) {
					broken = true;
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor("GameMap.ask", e);
				} catch (OutOfMemoryError e) {
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor("GameMap.ask", e);
				}
				final Runnable done = answer;
				final boolean unreadable = broken;
				main.execute(new Runnable() {
					@Override
					public void run() {
						if (!on) {
							routes = null;
						} else if (done != null) {
							done.run();
						} else if (unreadable) {
							routeAsked = false;
							damaged = true;
							walk.tell("a part of the game's map cannot be read."
									+ " .map game update downloads it again.");
						} else {
							routeAsked = false;
							walk.tell("not enough memory to search the whole map.");
						}
					}
				});
			}
		});
	}

	/** For showing: a damaged file must not take the map away. Edits do not go on over one. */
	static GameNotes readNotes(final File file) {
		try {
			return GameNotes.read(file);
		} catch (Exception e) {
			com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor("GameMap.readNotes", e);
			return GameNotes.UNREADABLE;
		}
	}

	String notesPath() {
		return host.notes().file().getPath();
	}

	String notesStamp() {
		// From the file: another character in the same game may have changed it.
		return GameNotes.stamp(host.notes().file());
	}

	private interface Change {
		/** In the background. @return {@code mine} itself when there is nothing to save */
		GameNotes make(GameNotes mine, StringBuilder say) throws IOException;
	}

	/** One thread for every world: two characters in one game share the file. */
	private void change(final Change change) {
		final GameNotes.Store store = host.notes();
		background.execute(new Runnable() {
			@Override
			public void run() {
				final StringBuilder say = new StringBuilder();
				boolean saved = false;
				try {
					GameNotes before = GameNotes.read(store.file());
					GameNotes after = change.make(before, say);
					if (after != before) {
						store.write(after.toBytes());
						saved = true;
					}
				} catch (Exception e) {
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor("GameMap.change", e);
					say.setLength(0);
					say.append("your notes could not be changed: ").append(e.getMessage());
				}
				final boolean show = saved;
				main.execute(new Runnable() {
					@Override
					public void run() {
						if (say.length() > 0) {
							walk.tell(say.toString());
						}
						if (on && show) {
							reload();
						}
					}
				});
			}
		});
	}

	private void reload() {
		File area = loading != null ? loading : shownArea;
		String room = loading != null ? loadingRoom : null;
		if (area != null) {
			dropLoad();
			load(area, room);
		}
	}

	/** @return null when the room is not on the map, after saying so */
	private String known(final String room) {
		String id = room != null ? room : lastRoom;
		if (id == null) {
			walk.tell("the game has not said which room you are in. Take a step first.");
		} else if (id.length() == 0) {
			walk.tell("a room without a number is not on the game's map.");
		} else if (installed.areaFileOf(id) == null) {
			walk.tell("room " + id + " is not on the game's map.");
		} else {
			return id;
		}
		return null;
	}

	/** @param room null for the one the player is in. @param text empty to remove the note */
	void note(final String room, final String text) {
		// A room gone from the game's map must not keep its note for ever.
		final String id = room != null && text.length() == 0 ? room : known(room);
		if (id == null) {
			return;
		}
		change(new Change() {
			@Override
			public GameNotes make(final GameNotes mine, final StringBuilder say) {
				String old = mine.notes.get(id);
				if (text.equals(old != null ? old : "")) {
					say.append(old == null ? "room " + id + " has no note." : "the note is as it was.");
					return mine;
				}
				say.append("note ").append(text.length() > 0 ? "saved" : "removed")
						.append(" for room ").append(id).append('.');
				return mine.withNote(id, text);
			}
		});
	}

	/**
	 * A way the game's file lacks or has wrong.
	 *
	 * @param walked found by {@code .map route}, which an alias may send every time: nothing is
	 *        said then about a way already known
	 */
	void addWay(final String from, final String command, final String to, final boolean walked) {
		final String start = known(from);
		final String end = start != null ? known(to) : null;
		if (end == null) {
			return;
		}
		final File here = installed.areaFileOf(start);
		final File there = installed.areaFileOf(end);
		change(new Change() {
			@Override
			public GameNotes make(final GameNotes mine, final StringBuilder say) throws IOException {
				if (walked) {
					for (MapExit exit : GameMapStore.loadArea(here).findTile(start).getExits()) {
						if (end.equals(exit.getToId())) {
							return mine;
						}
					}
					for (GameNotes.Way way : mine.waysFrom(start)) {
						if (way.to.equals(end)) {
							return mine;
						}
					}
				}
				say.append("\"").append(command).append("\" now leads from room ").append(start)
						.append(" to ").append(end).append('.');
				return mine.withWay(new GameNotes.Way(start, command, end,
						here.equals(there) ? "" : GameMapStore.areaName(there)));
			}
		});
	}

	/** @param args {@code <command> [from <id>]} */
	void removeWay(final String args) {
		final String here = lastRoom;
		change(new Change() {
			@Override
			public GameNotes make(final GameNotes mine, final StringBuilder say) {
				int at = args.toLowerCase(Locale.US).lastIndexOf(" from ");
				String start = at > 0 ? args.substring(at + 6).trim() : "";
				String command = at > 0 ? args.substring(0, at).trim() : args;
				GameNotes after = mine.withoutWay(start, command);
				if (after.ways.size() == mine.ways.size() && here != null) {
					// "take boat from pier" is all command.
					start = here;
					command = args;
					after = mine.withoutWay(start, command);
				}
				if (after.ways.size() == mine.ways.size()) {
					say.append("you have added no way \"").append(args)
							.append("\". .map game notes lists yours.");
					return mine;
				}
				say.append("way \"").append(command).append("\" from room ").append(start)
						.append(" removed.");
				return after;
			}
		});
	}

	void listNotes() {
		ask(new Ask() {
			@Override
			public Runnable answer(final GameRoutes all, final String from, final GameNotes mine) {
				final StringBuilder sb = new StringBuilder("Mapper: your notes and ways on the game's map:");
				for (java.util.Map.Entry<String, String> e : mine.notes.entrySet()) {
					sb.append("\n  ").append(label(all, e.getKey())).append(": ")
							.append(e.getValue().replace('\n', ' '));
				}
				for (GameNotes.Way way : mine.ways) {
					sb.append("\n  ").append(label(all, way.from)).append(": \"")
							.append(way.command).append("\" to ").append(label(all, way.to));
				}
				if (mine == GameNotes.UNREADABLE) {
					sb.append(" the file with them is damaged.");
				} else if (mine.notes.isEmpty() && mine.ways.isEmpty()) {
					sb.append(" none.");
				}
				return new Runnable() {
					@Override
					public void run() {
						host.note(sb.toString());
					}
				};
			}
		});
	}

	private static String label(final GameRoutes all, final String room) {
		GameRoutes.Place p = all.place(room);
		return room + " " + (p != null ? p.label() : "(not on the map any more)");
	}

	private boolean isRead(final File version) {
		GameRoutes have = routes;
		return have != null && version.equals(have.version);
	}

	/** @param asked by the player, so download when there is nothing yet */
	private void openInstalled(final boolean asked) {
		final File dir = host.worldDir();
		if (dir == null) {
			return;
		}
		final int started = loads;
		background.execute(new Runnable() {
			@Override
			public void run() {
				GameMapStore.Installed found = null;
				try {
					found = GameMapStore.open(dir);
				} catch (Exception e) {
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor("GameMap.open", e);
				}
				final GameMapStore.Installed result = found;
				main.execute(new Runnable() {
					@Override
					public void run() {
						if (started != loads) {
							return;
						}
						if (result != null) {
							activate(result, asked);
						} else if (asked && url == null) {
							host.note("Mapper: this game has not sent a map (GMCP Client.Map).");
						} else if (asked) {
							fetch(true, true);
						}
					}
				});
			}
		});
	}

	private void activate(final GameMapStore.Installed map, final boolean say) {
		boolean first = !on;
		on = true;
		installed = map;
		damaged = false;
		GameMapStore.hold(this, map.dir);
		host.remember(KEY_ON, "1");
		if (first) {
			host.entering();
		}
		if (say) {
			host.note("Mapper: showing the game's map (" + map.areas + " areas, " + map.rooms()
					+ " rooms). .map note and .map link add to it. .map game off goes back to your own map.");
		}
		String room = lastRoom != null && lastRoom.length() > 0 ? lastRoom : host.recall(KEY_ROOM);
		File area = map.areaFileOf(room);
		load(area != null ? area : map.firstArea(), room);
		if (first && url != null && !url.equals(map.url)) {
			fetch(false, on);
		}
	}

	private void load(final File area, final String room) {
		loadingRoom = room;
		if (area.equals(loading)) {
			return;
		}
		loading = area;
		final int mine = ++loads;
		final File notes = host.notes().file();
		background.execute(new Runnable() {
			@Override
			public void run() {
				if (mine != loads) {
					return;
				}
				MudMap loaded = null;
				try {
					loaded = GameMapStore.loadArea(area);
					readNotes(notes).applyTo(loaded);
				} catch (Exception e) {
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor("GameMap.load", e);
				}
				final MudMap map = loaded;
				main.execute(new Runnable() {
					@Override
					public void run() {
						if (!on || mine != loads) {
							return;
						}
						loading = null;
						if (map == null) {
							damaged = true;
							host.note("Mapper: this part of the game's map cannot be read."
									+ " .map game update downloads it again.");
							return;
						}
						shownArea = area;
						if (loadingRoom != null) {
							host.remember(KEY_ROOM, loadingRoom);
						}
						host.show(map, loadingRoom);
					}
				});
			}
		});
	}

	/** @param asked by the player, so say how it went. @param show it when it is here */
	private void fetch(final boolean asked, final boolean show) {
		final File dir = host.worldDir();
		if (dir == null) {
			return;
		}
		showFetched |= show;
		if (fetching) {
			if (asked) {
				host.note("Mapper: the game's map is still downloading.");
			}
			return;
		}
		fetching = true;
		if (asked) {
			host.note("Mapper: downloading the game's map…");
		}
		final GameMapStore.Installed have = damaged ? null : installed;
		final String from = url != null ? url : installed.url;
		network.execute(new Runnable() {
			@Override
			public void run() {
				GameMapStore.Installed got = null;
				String failed = null;
				try {
					got = fetcher.fetch(dir, from, have);
				} catch (Exception e) {
					failed = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
				} catch (OutOfMemoryError e) {
					failed = "not enough memory for a map this big";
				}
				final GameMapStore.Installed map = got;
				final String error = failed;
				main.execute(new Runnable() {
					@Override
					public void run() {
						fetched(dir, map, error, asked);
					}
				});
			}
		});
	}

	private void fetched(final File dir, final GameMapStore.Installed map, final String error,
			final boolean asked) {
		fetching = false;
		boolean show = showFetched;
		showFetched = false;
		if (!dir.equals(host.worldDir())) {
			return;
		}
		if (error != null) {
			if (asked) {
				host.note("Mapper: the game's map could not be downloaded: " + error + ".");
			}
		} else if (map == null) {
			if (asked) {
				host.note("Mapper: the game's map is up to date.");
			}
		} else if (show || on) {
			activate(map, asked);
		} else if (asked) {
			host.note("Mapper: the game's map is downloaded. .map game shows it.");
		}
	}

	/** Conditional GET; Android unpacks gzip by itself. */
	static final Fetcher HTTP = new Fetcher() {
		@Override
		public GameMapStore.Installed fetch(final File worldDir, final String url,
				final GameMapStore.Installed have) throws IOException, JSONException {
			HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
			try {
				conn.setConnectTimeout(TIMEOUT_MS);
				conn.setReadTimeout(TIMEOUT_MS);
				conn.setUseCaches(false);
				if (have != null && url.equals(have.url) && have.etag.length() > 0) {
					conn.setRequestProperty("If-None-Match", have.etag);
				}
				int status = conn.getResponseCode();
				if (status == HttpURLConnection.HTTP_NOT_MODIFIED) {
					return null;
				}
				if (status != HttpURLConnection.HTTP_OK) {
					throw new IOException("server answered " + status);
				}
				String etag = conn.getHeaderField("ETag");
				InputStream in = conn.getInputStream();
				try {
					return GameMapStore.install(worldDir, in, url, etag != null ? etag : "");
				} finally {
					in.close();
				}
			} finally {
				conn.disconnect();
			}
		}
	};
}
