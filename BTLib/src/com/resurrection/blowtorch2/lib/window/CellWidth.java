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
 * ANSI maps. Braille is 1. Everything else is 1 — never measure the Paint.
 *
 * <p>East Asian Ambiguous (frames, Block Elements, □ ★ “ …, Greek, Cyrillic) is
 * 1, or 2 when {@code wide}: Chinese MUDs pad their tables for 2 (issue #10).
 */
public final class CellWidth {

	private CellWidth() {
	}

	public static int cells(final CharSequence s, final boolean wide) {
		if (s == null || s.length() == 0) {
			return 0;
		}
		int n = 0;
		final int len = s.length();
		int i = 0;
		while (i < len) {
			final int cp = Character.codePointAt(s, i);
			n += cells(cp, wide);
			i += Character.charCount(cp);
		}
		return n;
	}

	/** Display cells of {@code s[start, end)} in UTF-16 indices (paint overlays). */
	public static int cells(final CharSequence s, final int start, final int end,
			final boolean wide) {
		if (s == null || start >= end) {
			return 0;
		}
		final int from = start < 0 ? 0 : start;
		final int to = end > s.length() ? s.length() : end;
		int n = 0;
		int i = from;
		while (i < to) {
			final int cp = Character.codePointAt(s, i);
			n += cells(cp, wide);
			i += Character.charCount(cp);
		}
		return n;
	}

	public static int cells(final int cp, final boolean wide) {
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
		if (isWide(cp) || wide && isAmbiguous(cp)) {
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
	static int fit(final String s, final int budget, final boolean force,
			final boolean wide) {
		final int len = s.length();
		int used = 0;
		int i = 0;
		while (i < len) {
			final int cp = s.codePointAt(i);
			final int w = cells(cp, wide);
			if (w > 0 && used + w > budget && !(force && used == 0)) {
				break;
			}
			used += w;
			i += Character.charCount(cp);
		}
		return i;
	}

	/** UTF-16 index of the glyph covering {@code cell}, or the length past the end. */
	static int indexAtCell(final String s, final int cell, final boolean wide) {
		if (cell <= 0) {
			return 0;
		}
		final int len = s.length();
		int used = 0;
		int i = 0;
		while (i < len) {
			final int cp = s.codePointAt(i);
			used += cells(cp, wide);
			if (used > cell) {
				break;
			}
			i += Character.charCount(cp);
		}
		return i;
	}

	/** UTF-16 index just past the glyph covering {@code cell} and its marks. */
	static int indexAfterCell(final String s, final int cell, final boolean wide) {
		if (cell < 0) {
			return 0;
		}
		final int len = s.length();
		int i = indexAtCell(s, cell, wide);
		boolean base = false;
		while (i < len) {
			final int cp = s.codePointAt(i);
			if (cells(cp, wide) > 0) {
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
	static void appendCells(final StringBuilder out, final String s, final char tail,
			final boolean wide) {
		for (int i = 0; i < s.length();) {
			final int cp = s.codePointAt(i);
			final int w = cells(cp, wide);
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
			if (next >= 0 && cells(next, false) > 0 && NOT_FIRST.indexOf(next) < 0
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
		return cp >= 0 && cells(cp, false) == 2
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

	/** Frame lines, blocks, dashes and corner triangles, drawn edge to edge. */
	static boolean joinsNeighbour(final int cp) {
		return cp >= 0x2500 && cp <= 0x259F || cp >= 0x25E2 && cp <= 0x25E5
				|| cp == 0x2014 || cp == 0x2015;
	}

	/** East_Asian_Width=A in Unicode 16, without marks and what {@link #isWide} has. */
	static boolean isAmbiguous(final int cp) {
		if (cp < AMBIGUOUS[0] || cp > 0xFFFF) {
			return false;
		}
		int lo = 0;
		int hi = AMBIGUOUS.length / 2 - 1;
		while (lo <= hi) {
			final int mid = (lo + hi) >>> 1;
			if (cp < AMBIGUOUS[2 * mid]) {
				hi = mid - 1;
			} else if (cp > AMBIGUOUS[2 * mid + 1]) {
				lo = mid + 1;
			} else {
				return true;
			}
		}
		return false;
	}

	/** First and last code point of each range, sorted. */
	private static final char[] AMBIGUOUS = {
		0x00A1, 0x00A1, 0x00A4, 0x00A4, 0x00A7, 0x00A8, 0x00AA, 0x00AA, 0x00AE, 0x00AE,
		0x00B0, 0x00B4, 0x00B6, 0x00BA, 0x00BC, 0x00BF, 0x00C6, 0x00C6, 0x00D0, 0x00D0,
		0x00D7, 0x00D8, 0x00DE, 0x00E1, 0x00E6, 0x00E6, 0x00E8, 0x00EA, 0x00EC, 0x00ED,
		0x00F0, 0x00F0, 0x00F2, 0x00F3, 0x00F7, 0x00FA, 0x00FC, 0x00FC, 0x00FE, 0x00FE,
		0x0101, 0x0101, 0x0111, 0x0111, 0x0113, 0x0113, 0x011B, 0x011B, 0x0126, 0x0127,
		0x012B, 0x012B, 0x0131, 0x0133, 0x0138, 0x0138, 0x013F, 0x0142, 0x0144, 0x0144,
		0x0148, 0x014B, 0x014D, 0x014D, 0x0152, 0x0153, 0x0166, 0x0167, 0x016B, 0x016B,
		0x01CE, 0x01CE, 0x01D0, 0x01D0, 0x01D2, 0x01D2, 0x01D4, 0x01D4, 0x01D6, 0x01D6,
		0x01D8, 0x01D8, 0x01DA, 0x01DA, 0x01DC, 0x01DC, 0x0251, 0x0251, 0x0261, 0x0261,
		0x02C4, 0x02C4, 0x02C7, 0x02C7, 0x02C9, 0x02CB, 0x02CD, 0x02CD, 0x02D0, 0x02D0,
		0x02D8, 0x02DB, 0x02DD, 0x02DD, 0x02DF, 0x02DF, 0x0391, 0x03A1, 0x03A3, 0x03A9,
		0x03B1, 0x03C1, 0x03C3, 0x03C9, 0x0401, 0x0401, 0x0410, 0x044F, 0x0451, 0x0451,
		0x2010, 0x2010, 0x2013, 0x2016, 0x2018, 0x2019, 0x201C, 0x201D, 0x2020, 0x2022,
		0x2024, 0x2027, 0x2030, 0x2030, 0x2032, 0x2033, 0x2035, 0x2035, 0x203B, 0x203B,
		0x203E, 0x203E, 0x2074, 0x2074, 0x207F, 0x207F, 0x2081, 0x2084, 0x20AC, 0x20AC,
		0x2103, 0x2103, 0x2105, 0x2105, 0x2109, 0x2109, 0x2113, 0x2113, 0x2116, 0x2116,
		0x2121, 0x2122, 0x2126, 0x2126, 0x212B, 0x212B, 0x2153, 0x2154, 0x215B, 0x215E,
		0x2160, 0x216B, 0x2170, 0x2179, 0x2189, 0x2189, 0x2190, 0x2199, 0x21B8, 0x21B9,
		0x21D2, 0x21D2, 0x21D4, 0x21D4, 0x21E7, 0x21E7, 0x2200, 0x2200, 0x2202, 0x2203,
		0x2207, 0x2208, 0x220B, 0x220B, 0x220F, 0x220F, 0x2211, 0x2211, 0x2215, 0x2215,
		0x221A, 0x221A, 0x221D, 0x2220, 0x2223, 0x2223, 0x2225, 0x2225, 0x2227, 0x222C,
		0x222E, 0x222E, 0x2234, 0x2237, 0x223C, 0x223D, 0x2248, 0x2248, 0x224C, 0x224C,
		0x2252, 0x2252, 0x2260, 0x2261, 0x2264, 0x2267, 0x226A, 0x226B, 0x226E, 0x226F,
		0x2282, 0x2283, 0x2286, 0x2287, 0x2295, 0x2295, 0x2299, 0x2299, 0x22A5, 0x22A5,
		0x22BF, 0x22BF, 0x2312, 0x2312, 0x2460, 0x24E9, 0x24EB, 0x254B, 0x2550, 0x2573,
		0x2580, 0x258F, 0x2592, 0x2595, 0x25A0, 0x25A1, 0x25A3, 0x25A9, 0x25B2, 0x25B3,
		0x25B6, 0x25B7, 0x25BC, 0x25BD, 0x25C0, 0x25C1, 0x25C6, 0x25C8, 0x25CB, 0x25CB,
		0x25CE, 0x25D1, 0x25E2, 0x25E5, 0x25EF, 0x25EF, 0x2605, 0x2606, 0x2609, 0x2609,
		0x260E, 0x260F, 0x261C, 0x261C, 0x261E, 0x261E, 0x2640, 0x2640, 0x2642, 0x2642,
		0x2660, 0x2661, 0x2663, 0x2665, 0x2667, 0x266A, 0x266C, 0x266D, 0x266F, 0x266F,
		0x269E, 0x269F, 0x26BF, 0x26BF, 0x26C6, 0x26CD, 0x26CF, 0x26D3, 0x26D5, 0x26E1,
		0x26E3, 0x26E3, 0x26E8, 0x26E9, 0x26EB, 0x26F1, 0x26F4, 0x26F4, 0x26F6, 0x26F9,
		0x26FB, 0x26FC, 0x26FE, 0x26FF, 0x273D, 0x273D, 0x2776, 0x277F, 0x2B56, 0x2B59,
		0xE000, 0xF8FF, 0xFFFD, 0xFFFD
	};
}
