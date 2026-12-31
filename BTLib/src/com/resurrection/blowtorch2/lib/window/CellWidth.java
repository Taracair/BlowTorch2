/*
 * Copyright (C) Dan Block 2013
 */
package com.resurrection.blowtorch2.lib.window;

/**
 * Terminal display width in cells. Painting, wrapping, selection and
 * {@code Text.charcount} all count in these.
 *
 * <p>ASCII (including space) is 1. Controls and combining marks are 0.
 * East-Asian Wide/Fullwidth (Markus Kuhn ranges) and U+1F000–U+1FAFF
 * (emoji/game tiles) are 2. Stop at U+1FAFF so U+1FB00 sextants stay 1 for
 * ANSI maps. Braille and Block Elements are 1. Everything else (Ambiguous)
 * is 1 — never measure the Paint.
 */
public final class CellWidth {

	private CellWidth() {
	}

	public static int cells(final CharSequence s) {
		if (s == null || s.length() == 0) {
			return 0;
		}
		int n = 0;
		final int len = s.length();
		int i = 0;
		while (i < len) {
			final int cp = Character.codePointAt(s, i);
			n += cells(cp);
			i += Character.charCount(cp);
		}
		return n;
	}

	/** Display cells of {@code s[start, end)} in UTF-16 indices (paint overlays). */
	public static int cells(final CharSequence s, final int start, final int end) {
		if (s == null || start >= end) {
			return 0;
		}
		final int from = start < 0 ? 0 : start;
		final int to = end > s.length() ? s.length() : end;
		int n = 0;
		int i = from;
		while (i < to) {
			final int cp = Character.codePointAt(s, i);
			n += cells(cp);
			i += Character.charCount(cp);
		}
		return n;
	}

	public static int cells(final int cp) {
		if (cp < 0) {
			return 1;
		}
		if (cp <= 0x1F || cp == 0x7F) {
			return 0;
		}
		if (cp <= 0x7E) {
			return 1;
		}
		switch (Character.getType(cp)) {
		case Character.NON_SPACING_MARK:
		case Character.ENCLOSING_MARK:
		case Character.COMBINING_SPACING_MARK:
		case Character.FORMAT:
		case Character.CONTROL:
		case Character.SURROGATE:
			return 0;
		default:
			break;
		}
		if (isWide(cp)) {
			return 2;
		}
		return 1;
	}

	/**
	 * UTF-16 index where a row with room for {@code budget} cells has to end.
	 * Never inside a code point; zero-width marks stay with their base.
	 * {@code force} takes one glyph even when it does not fit, so an empty row
	 * always makes progress.
	 */
	static int fit(final String s, final int budget, final boolean force) {
		final int len = s.length();
		int used = 0;
		int i = 0;
		while (i < len) {
			final int cp = s.codePointAt(i);
			final int w = cells(cp);
			if (w > 0 && used + w > budget && !(force && used == 0)) {
				break;
			}
			used += w;
			i += Character.charCount(cp);
		}
		return i;
	}

	/** UTF-16 index of the glyph covering {@code cell}, or the length past the end. */
	static int indexAtCell(final String s, final int cell) {
		if (cell <= 0) {
			return 0;
		}
		final int len = s.length();
		int used = 0;
		int i = 0;
		while (i < len) {
			final int cp = s.codePointAt(i);
			used += cells(cp);
			if (used > cell) {
				break;
			}
			i += Character.charCount(cp);
		}
		return i;
	}

	/** UTF-16 index just past the glyph covering {@code cell} and its marks. */
	static int indexAfterCell(final String s, final int cell) {
		if (cell < 0) {
			return 0;
		}
		final int len = s.length();
		int i = indexAtCell(s, cell);
		boolean base = false;
		while (i < len) {
			final int cp = s.codePointAt(i);
			if (cells(cp) > 0) {
				if (base) {
					break;
				}
				base = true;
			}
			i += Character.charCount(cp);
		}
		return i;
	}

	/**
	 * Append {@code s} as one char per cell, for {@link ButtonTextFlow}, which
	 * counts chars. The second cell of a wide glyph is {@code tail}. Only
	 * spaces keep their meaning there, so other glyphs may be stand-ins.
	 */
	static void appendCells(final StringBuilder out, final String s, final char tail) {
		for (int i = 0; i < s.length();) {
			final int cp = s.codePointAt(i);
			final int w = cells(cp);
			if (w > 0) {
				out.append(cp > 0xFFFF ? 'x' : (char) cp);
			}
			if (w == 2) {
				out.append(tail);
			}
			i += Character.charCount(cp);
		}
	}

	/**
	 * Last index in {@code s(0, max]} where a word-wrapped row may end because
	 * a wide non-Hangul glyph is on either side, or -1. Korean puts spaces
	 * between words, so it keeps wrapping at them. {@code after} is the code
	 * point that follows {@code s}, or -1.
	 */
	static int hanBreak(final String s, final int max, final int after) {
		final int len = s.length();
		int i = max;
		while (i > 0) {
			final int next = i < len ? s.codePointAt(i) : after;
			final int prev = s.codePointBefore(i);
			if (next >= 0 && cells(next) > 0 && NOT_FIRST.indexOf(next) < 0
					&& (breaksAnywhere(next) || breaksAnywhere(prev))) {
				return i;
			}
			i -= Character.charCount(prev);
		}
		return -1;
	}

	/** Closing punctuation that does not start a row of Chinese or Japanese. */
	private static final String NOT_FIRST = "，。、．：；！？）」』】》〉〕］｝”’…—,.:;!?)]}";

	private static boolean breaksAnywhere(final int cp) {
		return cp >= 0 && cells(cp) == 2
				&& !(cp >= 0x1100 && cp <= 0x115F)
				&& !(cp >= 0xA960 && cp <= 0xA97C)
				&& !(cp >= 0xAC00 && cp <= 0xD7A3);
	}

	/**
	 * Kuhn wcwidth Wide/Fullwidth, plus the emoji block that baudtest showed
	 * as half a glyph. 0x303F is the halfwidth exception inside the CJK span.
	 */
	private static boolean isWide(final int cp) {
		if (cp >= 0x1100 && cp <= 0x115F) {
			return true;
		}
		if (cp == 0x2329 || cp == 0x232A) {
			return true;
		}
		if (cp >= 0x2E80 && cp <= 0xA4CF && cp != 0x303F) {
			return true;
		}
		if (cp >= 0xA960 && cp <= 0xA97C) {
			return true;
		}
		if (cp >= 0xAC00 && cp <= 0xD7A3) {
			return true;
		}
		if (cp >= 0xF900 && cp <= 0xFAFF) {
			return true;
		}
		if (cp >= 0xFE10 && cp <= 0xFE19) {
			return true;
		}
		if (cp >= 0xFE30 && cp <= 0xFE6F) {
			return true;
		}
		if (cp >= 0xFF00 && cp <= 0xFF60) {
			return true;
		}
		if (cp >= 0xFFE0 && cp <= 0xFFE6) {
			return true;
		}
		if (cp >= 0x1F000 && cp <= 0x1FAFF) {
			return true;
		}
		if (cp >= 0x20000 && cp <= 0x2FFFD) {
			return true;
		}
		if (cp >= 0x30000 && cp <= 0x3FFFD) {
			return true;
		}
		return false;
	}
}
