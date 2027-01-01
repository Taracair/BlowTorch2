package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Copy takes exactly the highlighted cells, in any script. */
public class TextTreeSelectionTest {

	private static TextTree tree(final String text, final int cols) throws Exception {
		TextTree tree = new TextTree();
		tree.setEncoding("UTF-8");
		tree.setLinkify(false);
		tree.setWordWrap(true);
		tree.setLineBreakAt(cols);
		tree.addBytesImpl(text.getBytes("UTF-8"));
		return tree;
	}

	private static String copy(final TextTree t, final int line, final int col,
			final int line2, final int col2) {
		return t.getTextSection(t.new Selection(t.new SelectionCursor(line, col),
				t.new SelectionCursor(line2, col2)));
	}

	private static String word(final TextTree t, final int line, final int col) {
		return t.getTextSection(t.getSelectionForPoint(line, col));
	}

	@Test
	public void everyCellOfAWordSelectsThatWord() throws Exception {
		for (String w : new String[] { "sword", "zażółć", "привет", "你好世界" }) {
			TextTree t = tree("look " + w + " ok\n", 80);
			for (int c = 5; c < 5 + CellWidth.cells(w, false); c++) {
				assertEquals(w + " at " + c, w, word(t, 0, c));
			}
			assertEquals("the space after a word", w, word(t, 0, 5 + CellWidth.cells(w, false)));
			assertEquals("first word of the line", "look", word(t, 0, 0));
			assertEquals("last word of the line", "ok", word(t, 0, 7 + CellWidth.cells(w, false)));
		}
	}

	@Test
	public void bothEndsInsideOneUnit() throws Exception {
		TextTree t = tree("hello world\n", 80);
		assertEquals("hel", copy(t, 0, 0, 0, 2));
		assertEquals("hel", copy(t, 0, 2, 0, 0));
		assertEquals("lo wo", copy(t, 0, 3, 0, 7));
		t = tree("你好世界\n", 80);
		assertEquals("好世", copy(t, 0, 2, 0, 5));
		assertEquals("half a glyph takes all of it", "好世", copy(t, 0, 3, 0, 4));
	}

	@Test
	public void wrappedHanCopiesWithoutTheSoftBreaks() throws Exception {
		TextTree t = tree("你好世界欢迎来到\n", 8);
		assertEquals("欢迎来到", word(t, 0, 3));
		assertEquals("你好世界", word(t, 1, 3));
		assertEquals("世界欢迎", copy(t, 1, 4, 0, 3));
	}

	@Test
	public void severalLinesKeepTheirNewlines() throws Exception {
		TextTree t = tree("one\n你好世界\nthree\n", 80);
		assertEquals("ne\n你好世界\nthr", copy(t, 2, 1, 0, 2));
		assertEquals("ne\n你好世界\nthr", copy(t, 0, 2, 2, 1));
	}

	@Test
	public void outsideTheTextThereIsNothing() throws Exception {
		TextTree t = tree("one\n\ntwo\n", 80);
		assertNull(t.getSelectionForPoint(1, 0));
		assertNull(t.getSelectionForPoint(9, 0));
		assertNull(t.getSelectionForPoint(0, 40));
		assertNull(copy(t, 9, 0, 0, 0));
	}

	@Test
	public void prefixPickFindsTheWordAfterHan() {
		String row = "你好 sword";
		assertEquals("sword", PrefixPickHit.wordOnLine(row, 0, 5, 0));
		assertEquals("你好", PrefixPickHit.wordOnLine(row, 0, 3, 0));
	}

	@Test
	public void wideFramesCopyWhatIsUnderTheFinger() throws Exception {
		TextTree t = tree("│你好│ sword │\n", 80);
		t.setWideAmbiguous(true);
		assertEquals("你好", copy(t, 0, 2, 0, 5));
		assertEquals("│", copy(t, 0, 6, 0, 7));
		assertEquals("sword", word(t, 0, 9));
	}
}
