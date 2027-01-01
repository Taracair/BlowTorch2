package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** Chinese beside a button with .width 130 and avoid on. */
public class ButtonTextFlowWideTest {

	private static final int CELL = 17;
	private static final String ROW = "HP 你好世界欢迎来到这个游戏请输入名字 look 你好世界欢迎来到";

	private static String cells(final String s, final char tail) {
		StringBuilder out = new StringBuilder();
		CellWidth.appendCells(out, s, tail, false);
		return out.toString();
	}

	private static List<ButtonTextFlow.Run> runs(final String plain, final int from,
			final boolean between, final boolean words) {
		List<ButtonTextFlow.RectPx> button = Collections.singletonList(
				new ButtonTextFlow.RectPx(205, 0, 300, 40));
		int cols = 40;
		int n = Math.min(cols, plain.length() - from);
		String slice = plain.substring(from, from + n);
		return between
				? ButtonTextFlow.layoutBetween(n, button, 0, 40, CELL, cols, cols * CELL,
						words, !words, slice)
				: ButtonTextFlow.layoutInRow(n, button, 0, 40, CELL, cols, words, !words, slice);
	}

	@Test
	public void oneCharPerColumn() {
		assertEquals("a你.b", cells("a你b", '.'));
		assertEquals("ex.", cells("e\u0301" + new String(Character.toChars(0x20000)), '.'));
		assertEquals(CellWidth.cells(ROW, false), cells(ROW, 'x').length());
	}

	/**
	 * One pixel of pan moves every glyph by one pixel, on both sides of the
	 * hole. Glyphs are placed the way Window.paintAvoidMappedText does it.
	 */
	@Test
	public void panningMovesEveryGlyphWithTheFinger() {
		String plain = cells(ROW, 'x');
		for (boolean between : new boolean[] { false, true }) {
			Map<String, Float> base = new HashMap<String, Float>();
			for (int scroll = 0; scroll < 12 * CELL; scroll++) {
				int from = scroll / CELL;
				for (ButtonTextFlow.Run r : runs(plain, from, between, false)) {
					boolean right = r.destCol > 0;
					int start = CellWidth.indexAtCell(ROW, from + r.srcStart, false);
					int end = CellWidth.indexAfterCell(ROW, from + r.srcEnd - 1, false);
					int cut = from + r.srcStart - CellWidth.cells(ROW, 0, start, false);
					float x = (right
							? ButtonTextFlow.rightPocketViewX(r.destCol, r.destCol, 205, 300,
									CELL, scroll)
							: ButtonTextFlow.panViewX(r.destCol, from, CELL, scroll))
							- cut * CELL;
					for (int i = start; i < end; i++) {
						String glyph = (right ? "right " : "left ") + i;
						Float was = base.put(glyph, x + scroll);
						if (was != null) {
							assertEquals(glyph + " at pan " + scroll, was, x + scroll, 0.01f);
						}
						x += CELL * CellWidth.cells(ROW.charAt(i), false);
					}
				}
			}
			assertTrue(base.size() > 24);
		}
	}

	@Test
	public void withoutPanningNoGlyphIsCutByTheHole() {
		for (int lead = 0; lead < 4; lead++) {
			String plain = cells("abcd".substring(0, lead) + ROW, ButtonTextFlow.WIDE_TAIL);
			for (boolean between : new boolean[] { false, true }) {
				for (boolean words : new boolean[] { false, true }) {
					List<ButtonTextFlow.Run> runs = runs(plain, 0, between, words);
					assertTrue(runs.get(runs.size() - 1).destCol > 0);
					for (ButtonTextFlow.Run r : runs) {
						assertTrue(plain.charAt(r.srcStart) != ButtonTextFlow.WIDE_TAIL);
						assertTrue(r.srcEnd >= Math.min(40, plain.length())
								|| plain.charAt(r.srcEnd) != ButtonTextFlow.WIDE_TAIL);
					}
				}
			}
		}
	}
}
