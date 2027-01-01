package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Display cells for paint, not wrap. ASCII maps stay 1; emoji in U+1F000–U+1FAFF
 * are 2; U+1FB00 sextants stay 1.
 */
public class CellWidthTest {

	@Test
	public void asciiIncludingSpaceIsOne() {
		assertEquals(1, CellWidth.cells(' ', false));
		assertEquals(1, CellWidth.cells('A', false));
		assertEquals(1, CellWidth.cells(0x7E, false));
		assertEquals(3, CellWidth.cells("abc", false));
	}

	@Test
	public void controlsAreZero() {
		assertEquals(0, CellWidth.cells(0, false));
		assertEquals(0, CellWidth.cells(0x09, false));
		assertEquals(0, CellWidth.cells(0x7F, false));
	}

	@Test
	public void combiningAndFormatAreZero() {
		assertEquals(0, CellWidth.cells(0x0301, false));
		assertEquals(0, CellWidth.cells(0x200D, false));
		assertEquals(0, CellWidth.cells(0xFE0F, false));
		assertEquals(1, CellWidth.cells("e\u0301", false));
	}

	@Test
	public void ratEmojiIsTwoCells() {
		assertEquals(2, CellWidth.cells(0x1F400, false));
		assertEquals(2, CellWidth.cells(new String(Character.toChars(0x1F400)), false));
	}

	@Test
	public void sextantsAndBlockElementsStayOneForMaps() {
		assertEquals(1, CellWidth.cells(0x1FB00, false));
		assertEquals(1, CellWidth.cells(0x2588, false));
		assertEquals(1, CellWidth.cells(0x2591, false));
		assertEquals(1, CellWidth.cells(0x2800, false));
	}

	@Test
	public void cjkAndHangulAreTwo() {
		assertEquals(2, CellWidth.cells(0x4E00, false));
		assertEquals(2, CellWidth.cells(0xAC00, false));
		assertEquals(2, CellWidth.cells(0xFF21, false));
		assertEquals(1, CellWidth.cells(0x303F, false));
	}

	@Test
	public void cjkExtBIsTwo() {
		assertEquals(2, CellWidth.cells(0x20000, false));
	}

	@Test
	public void spanCountsDisplayCellsNotUtf16() {
		assertEquals(2, CellWidth.cells("\u4e00", 0, 1, false));
		final String rat = new String(Character.toChars(0x1F400));
		assertEquals(2, CellWidth.cells(rat, 0, rat.length(), false));
		assertEquals(3, CellWidth.cells("a" + rat, 0, 1 + rat.length(), false));
		assertEquals(0, CellWidth.cells("ab", 2, 2, false));
	}

	@Test
	public void nullAndEmptyAreZero() {
		assertEquals(0, CellWidth.cells((CharSequence) null, false));
		assertEquals(0, CellWidth.cells("", false));
	}

	@Test
	public void ambiguousLatinStayOne() {
		assertEquals(1, CellWidth.cells(0x00A1, false));
		assertEquals(1, CellWidth.cells(0x03B1, false));
	}

	@Test
	public void ambiguousIsTwoOnlyWhenAsked() {
		for (String g : new String[] {"─", "│", "┌", "█", "□", "★", "◢", "“", "…", "·", "é", "ж", "α"}) {
			assertEquals(g, 1, CellWidth.cells(g, false));
			assertEquals(g, 2, CellWidth.cells(g, true));
		}
		for (String g : new String[] {"a", " ", "~", "╴", "⠿", "ż"}) {
			assertEquals(g, CellWidth.cells(g, false), CellWidth.cells(g, true));
		}
		assertEquals(2, CellWidth.cells("你", true));
		assertEquals(0, CellWidth.cells("\u0301", true));
	}
}
