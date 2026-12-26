package com.resurrection.blowtorch2.lib.window;

/**
 * Keep Last: a keyboard can wipe the kept line as part of the same Enter that
 * should resend it (issue #8). A wipe this close to Enter is the keyboard's,
 * not the player's, so the line is sent anyway.
 */
final class KeptLineRescue {

	/** Samsung Keyboard 5.9.45.6: wipe to send took 11-12 ms. Short so Backspace then Enter stays blank. */
	static final long WINDOW_MS = 100;

	private String line;
	private long wipedUp;

	void wiped(final String kept, final long up) {
		line = kept;
		wipedUp = up;
	}

	void forget() {
		line = null;
	}

	/**
	 * The line to send for an Enter pressed at {@code enterUp} on an empty bar,
	 * or null. The wipe may land just after Enter, before Enter is handled.
	 */
	String take(final long enterUp) {
		final String kept = line;
		line = null;
		return kept != null && Math.abs(enterUp - wipedUp) <= WINDOW_MS ? kept : null;
	}
}
