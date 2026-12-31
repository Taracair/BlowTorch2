package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/** Issue #10: a row of Chinese has to fit the columns it is painted in. */
public class TextTreeWideWrapTest {

	private static final String HAN = "你好世界欢迎来到这个游戏请输入名字";

	private static List<String> rows(final String text, final int cols, final boolean words)
			throws Exception {
		TextTree tree = new TextTree();
		tree.setEncoding("UTF-8");
		tree.setLinkify(false);
		tree.setWordWrap(words);
		tree.setLineBreakAt(cols);
		tree.addBytesImpl((text + "\n").getBytes("UTF-8"));
		return rowsOf(tree.getLines().get(0));
	}

	private static List<String> rowsOf(final TextTree.Line line) {
		List<String> out = new ArrayList<String>();
		StringBuilder row = new StringBuilder();
		for (TextTree.Unit u : line.getData()) {
			if (u instanceof TextTree.Break) {
				out.add(row.toString());
				row.setLength(0);
			} else if (u instanceof TextTree.Text) {
				row.append(((TextTree.Text) u).getString());
			}
		}
		out.add(row.toString());
		return out;
	}

	private static void assertFits(final String text, final int cols, final boolean words)
			throws Exception {
		List<String> rows = rows(text, cols, words);
		StringBuilder all = new StringBuilder();
		for (String r : rows) {
			assertTrue(cols + " cols, words=" + words + ": " + rows,
					CellWidth.cells(words ? r.replaceAll(" +$", "") : r) <= cols);
			all.append(r);
		}
		assertEquals("no character lost", text, all.toString());
	}

	@Test
	public void hanFitsEveryWidth() throws Exception {
		for (int cols = 2; cols <= 40; cols++) {
			assertFits(HAN, cols, true);
			assertFits(HAN, cols, false);
		}
	}

	@Test
	public void mixedTextFitsEveryWidth() throws Exception {
		String s = "HP 你好世界 100/200 欢迎来到ab这个游戏 look 请输入名字";
		for (int cols = 2; cols <= 60; cols++) {
			assertFits(s, cols, false);
			assertFits(s, cols, true);
		}
	}

	@Test
	public void rareHanOutsideBmpIsNotCutInHalf() throws Exception {
		String rare = new String(Character.toChars(0x20000));
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < 12; i++) {
			s.append(rare);
		}
		for (int cols = 2; cols <= 30; cols++) {
			assertFits(s.toString(), cols, true);
		}
	}

	@Test(timeout = 5000)
	public void aGlyphWiderThanTheRowStillTerminates() throws Exception {
		for (boolean words : new boolean[] { false, true }) {
			assertEquals(java.util.Arrays.asList("你", "好", "世"),
					rows("你\u001b[31m好\u001b[0m世", 1, words));
		}
	}

	@Test
	public void hanFillsTheRowInsteadOfGoingBackToTheSpace() throws Exception {
		assertEquals(java.util.Arrays.asList("HP 你好世", "界欢迎来到", "这个"),
				rows("HP 你好世界欢迎来到这个", 10, true));
	}

	@Test
	public void colourInsideHanDoesNotShortenTheRow() throws Exception {
		assertEquals(java.util.Arrays.asList("a 你好世界", "欢迎来到"),
				rows("a 你好世界\u001b[31m欢迎来到", 10, true));
	}

	@Test
	public void closingPunctuationDoesNotStartARow() throws Exception {
		assertEquals(java.util.Arrays.asList("你好世", "界。欢迎"),
				rows("你好世界。欢迎", 8, true));
	}

	@Test
	public void koreanStillWrapsAtSpaces() throws Exception {
		assertEquals(java.util.Arrays.asList("안녕 ", "세계에"),
				rows("안녕 세계에", 8, true));
	}

	@Test
	public void combiningMarkStaysWithItsLetter() throws Exception {
		assertEquals(java.util.Arrays.asList("abe\u0301", "cd"),
				rows("abe\u0301cd", 3, false));
	}

	@Test
	public void hanBreakIsFoundAcrossAColourChange() throws Exception {
		assertEquals(java.util.Arrays.asList("HP 你好世界欢迎", "hello"),
				rows("HP 你好世界欢迎\u001b[31mhello", 17, true));
		assertEquals(java.util.Arrays.asList("HP 你好世界欢", "迎，来到"),
				rows("HP 你好世界欢迎\u001b[31m，来到", 15, true));
		assertEquals(java.util.Arrays.asList("你好世界欢迎", "hello"),
				rows("你好世界欢迎\u001b[31mhello", 14, true));
	}

	/** Turning the phone must give the rows a fresh line of that width would get. */
	@Test
	public void rewrapMatchesAFreshWrap() throws Exception {
		String s = "HP 你好世界欢迎hello 来到，这个。游戏\u001b[31m请输入ab名字 look 完";
		for (int first = 2; first <= 40; first++) {
			for (int then = 2; then <= 40; then++) {
				TextTree tree = new TextTree();
				tree.setEncoding("UTF-8");
				tree.setLinkify(false);
				tree.setLineBreakAt(first);
				tree.addBytesImpl((s + "\n").getBytes("UTF-8"));
				tree.setLineBreakAt(then);
				assertEquals(first + " then " + then, rows(s, then, true),
						rowsOf(tree.getLines().get(0)));
			}
		}
	}

	@Test
	public void splittingALineDoesNotInflateItsBytes() throws Exception {
		TextTree tree = new TextTree();
		tree.setEncoding("UTF-8");
		tree.setLinkify(false);
		tree.setLineBreakAt(6);
		byte[] line = (HAN + "\n").getBytes("UTF-8");
		tree.addBytesImpl(line);
		assertEquals(line.length, tree.getTotalBytes());
	}
}
