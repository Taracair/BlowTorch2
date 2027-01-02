package com.resurrection.blowtorch2.lib.mapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Walks a route one step at a time: the next command goes out when the game has
 * named the room the last one leads to. Any other answer, or none, ends the walk.
 */
final class GameWalk {

	interface Host {
		void send(String command);

		/** @return false when the player has such lines turned off */
		boolean note(String text);

		/** What the map shows of the route has changed. */
		void changed();

		void later(Runnable r, long ms);

		void notLater(Runnable r);
	}

	/** Not measured against a real server. */
	static final long ANSWER_MS = 8000;
	/** A way of the player's own may be a ship: until it names any room, and then until it lands. */
	static final long BOARD_MS = 60000;
	static final long VOYAGE_MS = 600000;

	/** What the map shows; read from binder threads. */
	static final class Shown {
		final boolean walking;
		/** One line for the map's title, or empty. */
		final String status;
		/** Rooms of the route from where the player is on. */
		final List<String> ahead;

		Shown(final boolean walking, final String status, final List<String> ahead) {
			this.walking = walking;
			this.status = status;
			this.ahead = ahead;
		}
	}

	private final Host host;
	private GameRoutes.Route route;
	private boolean walking;
	/** Index in {@link GameRoutes.Route#rooms} of the room the player is in. */
	private int at;
	/** The room the last command was sent from while its answer is due, or null. */
	private String askedIn;
	private Runnable afterAnswer;
	/** How much longer than {@link #ANSWER_MS} the answer due may take. */
	private long patience;
	/** The command whose answer is due, or null when the player typed it. */
	private String asked;
	/** That is a way of the player's own. */
	private boolean boarding;
	private boolean aboard;
	private volatile Shown shown;
	private final Runnable noAnswer = new Runnable() {
		@Override
		public void run() {
			if (patience > 0) {
				host.later(this, patience);
				patience = 0;
				return;
			}
			settled();
			if (walking) {
				end("no new room after \"" + route.commands.get(at)
						+ "\". Something is in the way, a closed door perhaps");
			}
			answered();
		}
	};

	GameWalk(final Host host) {
		this.host = host;
		show("");
	}

	/** @param go false to only show the route on the map */
	void start(final GameRoutes.Route r, final boolean go) {
		if (go) {
			clear();
		} else {
			// An answer still due, and a goal waiting for it, are not this route's.
			drop("");
		}
		route = r;
		walking = go;
		if (go) {
			step();
		} else {
			show("Path to " + r.goal.label() + ", " + r.commands.size() + " steps");
		}
		host.changed();
	}

	/** Forget everything without a word. */
	void clear() {
		host.notLater(noAnswer);
		settled();
		afterAnswer = null;
		drop("");
	}

	/** No answer is due any more. */
	private void settled() {
		askedIn = null;
		asked = null;
		boarding = false;
		patience = 0;
	}

	/** A move the player typed in this room may still be answered. */
	void expect(final String room, final long ms) {
		if (askedIn == null && !walking && ms > 0) {
			askedIn = room;
			host.notLater(noAnswer);
			host.later(noAnswer, ms);
		}
	}

	/**
	 * Take no further step, and run this once the room the last command leads to is known.
	 *
	 * @return false when no answer is due; nothing is run then
	 */
	boolean whenStill(final Runnable r) {
		if (askedIn == null) {
			return false;
		}
		afterAnswer = r;
		if (boarding) {
			host.note("Mapper: setting off when \"" + asked
					+ "\" has led somewhere, or in a minute at most.");
		}
		if (walking) {
			drop("");
			host.changed();
		}
		return true;
	}

	Shown shown() {
		return shown;
	}

	boolean isWalking() {
		return walking;
	}

	/** @return false when there was nothing to stop */
	boolean stop() {
		boolean waiting = afterAnswer != null;
		afterAnswer = null;
		if (walking) {
			end("stopped");
			return true;
		}
		return waiting;
	}

	/** A line about a route, in the map's title when the game window does not take it. */
	void tell(final String text) {
		if (!host.note("Mapper: " + text)) {
			shown = new Shown(walking, text, shown.ahead);
			host.changed();
		}
	}

	/** The game says this command leads nowhere, GMCP {@code Room.WrongDir}. */
	void refused(final String command) {
		if (asked == null || !GameNotes.sameCommand(asked, command)) {
			return;
		}
		host.notLater(noAnswer);
		settled();
		if (walking) {
			end("the game did not let you go \"" + command + "\", a closed door perhaps");
		}
		answered();
	}

	/** The game says the player is in this room; empty for one that is not on its map. */
	void arrived(final String room) {
		if (askedIn != null && !room.equals(askedIn)) {
			settled();
			if (!walking) {
				host.notLater(noAnswer);
			}
		}
		follow(room);
		answered();
	}

	private void answered() {
		if (askedIn == null && afterAnswer != null) {
			Runnable r = afterAnswer;
			afterAnswer = null;
			r.run();
		}
	}

	private void follow(final String room) {
		if (route == null || room.equals(route.rooms.get(at))) {
			return;
		}
		int ahead = route.rooms.subList(at, route.rooms.size()).indexOf(room);
		if (ahead < 0) {
			if (walking && route.own.contains(at)) {
				if (!aboard) {
					aboard = true;
					host.notLater(noAnswer);
					host.later(noAnswer, VOYAGE_MS);
					host.note("Mapper: on the way by \"" + route.commands.get(at)
							+ "\". The walk goes on from where it leads; .map stop ends it.");
				}
			} else if (!walking && room.length() == 0 && route.own.contains(at)) {
				// Gone aboard by hand: the path shown still holds.
				return;
			} else if (walking) {
				end("this is not the room the map has after \"" + route.commands.get(at) + "\"");
			} else {
				drop("");
				host.changed();
			}
			return;
		}
		at += ahead;
		aboard = false;
		if (at < route.commands.size()) {
			if (walking) {
				step();
			} else {
				show(shown.status);
			}
			return;
		}
		String there = "Mapper: you are at " + route.goal.label() + ".";
		boolean walked = walking;
		if (walked) {
			host.notLater(noAnswer);
		}
		drop(walked ? "Arrived" : "");
		if (walked) {
			host.note(there);
		}
		host.changed();
	}

	private void step() {
		askedIn = route.rooms.get(at);
		host.notLater(noAnswer);
		asked = route.commands.get(at);
		boarding = route.own.contains(at);
		patience = boarding ? BOARD_MS - ANSWER_MS : 0;
		host.send(asked);
		host.later(noAnswer, ANSWER_MS);
		show(at + "/" + route.commands.size() + " → " + route.goal.label());
	}

	private void end(final String why) {
		if (askedIn == null) {
			host.notLater(noAnswer);
		}
		String text = "Mapper: walk ended after " + at + " of " + route.commands.size()
				+ " steps: " + why + ". .map go " + route.goal.id + " goes on from here.";
		drop("Walk ended: " + why);
		host.note(text);
		host.changed();
	}

	private void drop(final String status) {
		route = null;
		walking = false;
		aboard = false;
		at = 0;
		show(status);
	}

	private void show(final String status) {
		shown = new Shown(walking, status, route == null ? Collections.<String>emptyList()
				: new ArrayList<String>(route.rooms.subList(at, route.rooms.size())));
	}
}
