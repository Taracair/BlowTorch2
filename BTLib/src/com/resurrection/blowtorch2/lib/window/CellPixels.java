package com.resurrection.blowtorch2.lib.window;

/** Pixel width of one terminal cell, from the advances of the game font. */
final class CellPixels {

	private CellPixels() {
	}

	/** True when {@code W} and {@code i} differ: not a monospace face. */
	static boolean proportional(final float w, final float i) {
		return Math.abs(w - i) > 0.1f * Math.max(w, i);
	}

	/**
	 * A monospace face uses its own advance. In a proportional one {@code W} is
	 * nearly as wide as a Chinese character, so a cell that fits it left a gap
	 * as wide as the character after every one (issue #10). There the cell is a
	 * digit or half a {@code han}; wider glyphs are squeezed into it.
	 */
	static int width(final float w, final float m, final float i, final float space,
			final float zero, final float han) {
		final float widest = Math.max(Math.max(w, m), Math.max(space, zero));
		float cell = widest;
		if (proportional(w, i)) {
			cell = Math.min(widest, Math.max(Math.max(space, zero), han / 2f));
		}
		return Math.max(1, (int) Math.ceil(cell));
	}
}
