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
	private volatile Shown shown;
	private final Runnable noAnswer = new Runnable() {
		@Override
		public void run() {
			askedIn = null;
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
		clear();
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
		askedIn = null;
		afterAnswer = null;
		drop("");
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

	/** The game says the player is in this room. */
	void arrived(final String room) {
		if (askedIn != null && !room.equals(askedIn)) {
			askedIn = null;
			host.notLater(noAnswer);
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
			if (walking) {
				end("this is not the room the map has after \"" + route.commands.get(at) + "\"");
			} else {
				drop("");
				host.changed();
			}
			return;
		}
		at += ahead;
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
		drop(walked ? "Arrived" : "");
		if (walked) {
			host.note(there);
		}
		host.changed();
	}

	private void step() {
		askedIn = route.rooms.get(at);
		host.notLater(noAnswer);
		host.send(route.commands.get(at));
		host.later(noAnswer, ANSWER_MS);
		show(at + "/" + route.commands.size() + " → " + route.goal.label());
	}

	private void end(final String why) {
		String text = "Mapper: walk ended after " + at + " of " + route.commands.size()
				+ " steps: " + why + ". .map go " + route.goal.id + " goes on from here.";
		drop("Walk ended: " + why);
		host.note(text);
		host.changed();
	}

	private void drop(final String status) {
		route = null;
		walking = false;
		at = 0;
		show(status);
	}

	private void show(final String status) {
		shown = new Shown(walking, status, route == null ? Collections.<String>emptyList()
				: new ArrayList<String>(route.rooms.subList(at, route.rooms.size())));
	}
}
