package com.resurrection.blowtorch2.lib.mapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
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

	interface Host {
		/** Where this world's map is kept, or null when there is no world. */
		File worldDir();

		/** @return false when the player has such lines turned off */
		boolean note(String text);

		/** The game map is about to replace the player's own. */
		void entering();

		/** Show this area. {@code room} may be null or missing from it. */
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
	/** Installed version the area on screen is from. */
	private File shownVersion;
	/** What is being downloaded is to be shown when it is here. */
	private boolean showFetched;
	/** An area could not be read, so the next download must not be skipped as unchanged. */
	private boolean damaged;

	GameMap(final Host host, final Fetcher fetcher, final Executor background,
			final Executor network, final Executor main) {
		this.host = host;
		this.fetcher = fetcher;
		this.background = background;
		this.network = network;
		this.main = main;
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
				fetch(false);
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
		shownVersion = null;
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
		fetch(true);
	}

	/** The player is in this room and the area on screen does not have it. */
	void arrived(final String room) {
		lastRoom = room;
		if (on && installed != null) {
			File area = installed.areaFileOf(room);
			if (area != null) {
				load(area, room);
			}
		}
	}

	/** The player is in this room of the area on screen. */
	void at(final String room) {
		lastRoom = room;
		if (loading == null) {
			return;
		}
		File area = installed.areaFileOf(room);
		if (area != null && !installed.dir.equals(shownVersion)) {
			// A newer version is on its way to the screen.
			load(area, room);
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
							fetch(true);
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
					+ " rooms). It cannot be edited. .map game off goes back to your own map.");
		}
		String room = lastRoom != null ? lastRoom : host.recall(KEY_ROOM);
		File area = map.areaFileOf(room);
		load(area != null ? area : map.firstArea(), room);
		if (first && url != null && !url.equals(map.url)) {
			fetch(false);
		}
	}

	private void load(final File area, final String room) {
		loadingRoom = room;
		if (area.equals(loading)) {
			return;
		}
		loading = area;
		final int mine = ++loads;
		background.execute(new Runnable() {
			@Override
			public void run() {
				if (mine != loads) {
					return;
				}
				MudMap loaded = null;
				try {
					loaded = GameMapStore.loadArea(area);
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
						shownVersion = area.getParentFile();
						if (loadingRoom != null) {
							host.remember(KEY_ROOM, loadingRoom);
						}
						host.show(map, loadingRoom);
					}
				});
			}
		});
	}

	/** @param asked by the player, so say how it went */
	private void fetch(final boolean asked) {
		final File dir = host.worldDir();
		if (dir == null) {
			return;
		}
		showFetched |= on || asked;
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
		} else if (show) {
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
