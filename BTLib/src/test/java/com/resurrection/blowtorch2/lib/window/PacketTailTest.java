package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;

import org.junit.Test;

/** A character cut in half by a packet comes out whole, whatever the charset. */
public class PacketTailTest {

	private static String shown(final TextTree tree) {
		StringBuilder out = new StringBuilder();
		for (TextTree.Line l : tree.getLines()) {
			StringBuilder one = new StringBuilder();
			for (TextTree.Unit u : l.getData()) {
				if (u instanceof TextTree.Text) {
					one.append(((TextTree.Text) u).getString());
				}
			}
			out.insert(0, one.append('\n'));
		}
		return out.toString();
	}

	private static void everySplit(final String text, final String charset) throws Exception {
		byte[] all = text.getBytes(charset);
		assertEquals(charset + " can encode the sample", text, new String(all, charset));
		for (int cut = 1; cut < all.length; cut++) {
			TextTree tree = new TextTree();
			tree.setEncoding(charset);
			tree.setLinkify(false);
			tree.setLineBreakAt(80);
			tree.addBytesImpl(Arrays.copyOfRange(all, 0, cut));
			tree.addBytesImpl(Arrays.copyOfRange(all, cut, all.length));
			assertEquals(charset + " cut at " + cut, text, shown(tree));
		}
	}

	@Test
	public void simplifiedChinese() throws Exception {
		String s = "你好,世界! look 丂\n欢迎来到\n";
		everySplit(s, "GBK");
		everySplit(s, "GB18030");
		everySplit(s, "UTF-8");
		everySplit("你好,世界\n欢迎\n", "GB2312");
	}

	@Test
	public void fourByteGb18030() throws Exception {
		everySplit("a" + new String(Character.toChars(0x20000)) + "好b\n", "GB18030");
	}

	@Test
	public void traditionalChineseAndKorean() throws Exception {
		everySplit("歡迎來到,遊戲 功 look\n許蓋\n", "Big5");
		everySplit("안녕 세계\n", "EUC-KR");
	}

	@Test
	public void singleByteCharsetsHoldNothing() throws Exception {
		everySplit("привет мир\n", "KOI8-R");
		everySplit("zażółć\n", "ISO-8859-2");
	}
}
