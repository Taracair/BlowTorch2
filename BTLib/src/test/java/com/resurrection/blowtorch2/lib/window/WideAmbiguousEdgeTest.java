package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.xmlpull.v1.XmlSerializer;

import com.resurrection.blowtorch2.lib.service.plugin.settings.BooleanOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.ConnectionSetttingsParser;
import com.resurrection.blowtorch2.lib.service.plugin.settings.SettingsGroup;
import com.resurrection.blowtorch2.lib.service.plugin.settings.SettingsOptionXmlTest;

/** "Align tables (Chinese, Japanese, Korean)" turned on, at the edges. */
public class WideAmbiguousEdgeTest {

	private static final String RAT = new String(Character.toChars(0x1F400));
	private static final String RARE = new String(Character.toChars(0x20000));

	/** One glyph per entry, its marks included, and its columns on a Chinese terminal. */
	private static final String[] GLYPHS = { "│", "玩", "a", "★", "e\u0301", "─", " ", RAT, "“",
			"b", "█", " ", RARE, "é", "│", "\u2764\ufe0f", "c", "─", "─", "家", "·", " ", "│" };
	private static final int[] COLUMNS = { 2, 2, 1, 2, 1, 2, 1, 2, 2,
			1, 2, 1, 2, 2, 2, 1, 1, 2, 2, 2, 2, 1, 2 };

	private static String mixed() {
		StringBuilder s = new StringBuilder();
		for (String g : GLYPHS) {
			s.append(g);
		}
		return s.toString();
	}

	private static TextTree tree(final int cols, final boolean words, final boolean wide)
			throws Exception {
		TextTree t = new TextTree();
		t.setEncoding("UTF-8");
		t.setLinkify(false);
		t.setWordWrap(words);
		t.setLineBreakAt(cols);
		t.setWideAmbiguous(wide);
		return t;
	}

	private static TextTree add(final TextTree t, final String text) throws Exception {
		t.addBytesImpl(text.getBytes("UTF-8"));
		return t;
	}

	private static List<String> rows(final TextTree t) {
		List<String> out = new ArrayList<String>();
		for (TextTree.Line l : t.getLines()) {
			out.addAll(PrefixPickHit.visualRows(l));
		}
		return out;
	}

	@Test(timeout = 5000)
	public void oddWidthsLeaveAColumnFreeInsteadOfCuttingAFrame() throws Exception {
		for (boolean words : new boolean[] { false, true }) {
			assertEquals(Arrays.asList("─", "★", "█"), rows(add(tree(1, words, true), "─★█")));
			assertEquals(Arrays.asList("─", "★", "█"), rows(add(tree(3, words, true), "─★█")));
			assertEquals(Arrays.asList("a─", "──", "b"), rows(add(tree(4, words, true), "a───b")));
			assertEquals(Arrays.asList("──", "──"), rows(add(tree(5, words, true),
					"─\u001b[31m─\u001b[32m─\u001b[0m─")));
		}
	}

	@Test(timeout = 5000)
	public void everyWidthHoldsTheGlyphsThatFit() throws Exception {
		for (int cols = 2; cols <= 40; cols++) {
			List<String> want = new ArrayList<String>();
			StringBuilder row = new StringBuilder();
			int used = 0;
			for (int i = 0; i < GLYPHS.length; i++) {
				if (used + COLUMNS[i] > cols) {
					want.add(row.toString());
					row.setLength(0);
					used = 0;
				}
				row.append(GLYPHS[i]);
				used += COLUMNS[i];
			}
			want.add(row.toString());
			assertEquals(cols + " columns", want, rows(add(tree(cols, false, true), mixed())));
		}
	}

	@Test
	public void switchingWithAFullBufferEndsWhereAlwaysOnDoes() throws Exception {
		String text = "┌──玩家 须知──┐ look “sword” …\n│\u001b[31m★★\u001b[0m HP 100/200 欢迎来到│\n"
				+ mixed() + "\n";
		for (boolean words : new boolean[] { false, true }) {
			for (int cols = 3; cols <= 30; cols++) {
				TextTree always = tree(cols, words, true);
				TextTree switched = tree(cols, words, false);
				always.setMaxLines(100);
				switched.setMaxLines(100);
				for (int i = 0; i < 60; i++) {
					add(always, text);
					add(switched, text);
					if (i % 7 == 0) {
						switched.setWideAmbiguous(!switched.isWideAmbiguous());
					}
					int sum = 0;
					for (TextTree.Line l : switched.getLines()) {
						sum += 1 + l.getBreaks();
					}
					assertEquals(sum, switched.getBrokenLineCount());
				}
				switched.setWideAmbiguous(true);
				switched.setWideAmbiguous(false);
				switched.setWideAmbiguous(true);
				assertEquals(100, switched.getLines().size());
				assertEquals(rows(always), rows(switched));
				assertEquals(always.getBrokenLineCount(), switched.getBrokenLineCount());
				assertEquals(always.getTotalBytes(), switched.getTotalBytes());
			}
		}
	}

	@Test
	public void frameCutByAPacketIsStillOneGlyph() throws Exception {
		for (String charset : new String[] { "UTF-8", "GBK" }) {
			byte[] bytes = "│玩家★──│".getBytes(charset);
			for (int at = 1; at < bytes.length; at++) {
				TextTree t = tree(5, false, true);
				t.setEncoding(charset);
				t.addBytesImpl(Arrays.copyOfRange(bytes, 0, at));
				t.addBytesImpl(Arrays.copyOfRange(bytes, at, bytes.length));
				assertEquals(charset + " cut at " + at, Arrays.asList("│玩", "家★", "──", "│"), rows(t));
			}
		}
	}

	@Test
	public void everyColumnCopiesTheGlyphUnderIt() throws Exception {
		TextTree t = add(tree(80, true, true), mixed() + "\n");
		int col = 0;
		for (int i = 0; i < GLYPHS.length; i++) {
			for (int c = col; c < col + COLUMNS[i]; c++) {
				assertEquals("column " + c, GLYPHS[i], t.getTextSection(t.new Selection(
						t.new SelectionCursor(0, c), t.new SelectionCursor(0, c))));
			}
			col += COLUMNS[i];
		}
	}

	@Test
	public void wordPickCountsTheFramesBeforeIt() {
		List<String> rows = Arrays.asList("│★ sword │", "── shield");
		String plain = rows.get(0) + rows.get(1);
		for (int c = 5; c < 10; c++) {
			assertEquals("sword", PrefixPickHit.spanOnRows(plain, rows, 0, c, true).text);
		}
		for (int c = 5; c < 11; c++) {
			assertEquals("shield", PrefixPickHit.spanOnRows(plain, rows, 1, c, true).text);
		}
	}

	/** Glyphs placed the way Window.paintAvoidMappedText does it, .width over 100. */
	@Test
	public void framesBesideAButtonPanWithTheFinger() {
		final int cell = 17;
		final int cols = 40;
		String row = "│★ look ──────“sword”──────│ 玩家须知 ────────★★│ north ──────│";
		StringBuilder cells = new StringBuilder();
		CellWidth.appendCells(cells, row, 'x', true);
		List<ButtonTextFlow.RectPx> button = Collections.singletonList(
				new ButtonTextFlow.RectPx(205, 0, 300, 40));
		for (boolean between : new boolean[] { false, true }) {
			Map<String, Float> base = new HashMap<String, Float>();
			for (int scroll = 0; scroll < 12 * cell; scroll++) {
				int from = scroll / cell;
				int n = Math.min(cols, cells.length() - from);
				String slice = cells.substring(from, from + n);
				for (ButtonTextFlow.Run r : between
						? ButtonTextFlow.layoutBetween(n, button, 0, 40, cell, cols, cols * cell,
								false, true, slice)
						: ButtonTextFlow.layoutInRow(n, button, 0, 40, cell, cols, false, true, slice)) {
					boolean right = r.destCol > 0;
					int start = CellWidth.indexAtCell(row, from + r.srcStart, true);
					int end = CellWidth.indexAfterCell(row, from + r.srcEnd - 1, true);
					int cut = from + r.srcStart - CellWidth.cells(row, 0, start, true);
					float x = (right ? ButtonTextFlow.rightPocketViewX(r.destCol, r.destCol, 205, 300,
							cell, scroll) : ButtonTextFlow.panViewX(r.destCol, from, cell, scroll))
							- cut * cell;
					for (int i = start; i < end; i++) {
						Float was = base.put((right ? "right " : "left ") + i, x + scroll);
						if (was != null) {
							assertEquals("glyph " + i + " at pan " + scroll, was, x + scroll, 0.01f);
						}
						x += row.charAt(i) < 0x80 ? cell : 2 * cell;
					}
				}
			}
			assertTrue(base.size() > 24);
		}
	}

	/** android.sax does not run here: the value goes in the way the parser hands it over. */
	@Test
	public void optionIsWrittenOnlyWhenOnAndReadBack() throws Exception {
		assertTrue(ConnectionSetttingsParser.isConnectionOptionKey("ambiguous_wide"));
		assertFalse(saved(false).contains("ambiguous_wide"));
		assertEquals("<option key=\"ambiguous_wide\">true</option>", saved(true));
		for (String body : new String[] { "true", "false" }) {
			SettingsGroup root = group(!Boolean.parseBoolean(body));
			root.setOption("ambiguous_wide", body);
			assertEquals(Boolean.valueOf(body),
					((BooleanOption) root.findOptionByKey("ambiguous_wide")).getValue());
		}
	}

	private static SettingsGroup group(final boolean value) {
		BooleanOption o = new BooleanOption();
		o.setKey("ambiguous_wide");
		o.setTitle("Align tables (Chinese, Japanese, Korean)");
		o.setDescription("");
		o.setValue(value);
		SettingsGroup service = new SettingsGroup();
		service.setKey("service");
		service.addOption(o);
		SettingsGroup root = new SettingsGroup();
		root.addOption(service);
		return root;
	}

	private static String saved(final boolean value) throws Exception {
		Method dump = ConnectionSetttingsParser.class.getDeclaredMethod("dumpOptions",
				XmlSerializer.class, SettingsGroup.class);
		dump.setAccessible(true);
		SettingsOptionXmlTest.RecordingXmlSerializer out =
				new SettingsOptionXmlTest.RecordingXmlSerializer();
		dump.invoke(null, out, group(value));
		return out.toString();
	}
}
