package com.resurrection.blowtorch2.lib.mapper;

/**
 * Newlines cannot travel inside {@code .map note}. The command matcher is
 * {@code ^.(word) rest} and {@code .} stops at a line end, so a second line
 * never reaches {@code setNotes}. The stand-in is ASCII: the line is sent as
 * bytes in the world's encoding, and a private-use character becomes {@code ?}
 * on ISO-8859-1.
 */
public final class MapNoteText {

	/** ASCII stand-in for a newline on the way through {@code .map note}. */
	public static final String NEWLINE = "{{NL}}";

	private static final java.util.regex.Pattern CHAR =
			java.util.regex.Pattern.compile("\\{\\{u([0-9a-f]{4})\\}\\}");

	private MapNoteText() {
	}

	public static String encode(final String text) {
		if (text == null || text.length() == 0) {
			return "";
		}
		String n = text.replace("\r\n", "\n").replace('\r', '\n');
		StringBuilder b = new StringBuilder(n.replace("\n", NEWLINE));
		// The line goes through the world's encoding, and ISO-8859-1 has no ż.
		for (int i = b.length() - 1; i >= 0; i--) {
			if (b.charAt(i) > '~') {
				b.replace(i, i + 1, String.format(java.util.Locale.US, "{{u%04x}}", (int) b.charAt(i)));
			}
		}
		return b.toString();
	}

	public static String decode(final String text) {
		if (text == null) {
			return "";
		}
		java.util.regex.Matcher m = CHAR.matcher(text.replace(NEWLINE, "\n"));
		StringBuffer b = new StringBuffer();
		while (m.find()) {
			m.appendReplacement(b, java.util.regex.Matcher.quoteReplacement(
					String.valueOf((char) Integer.parseInt(m.group(1), 16))));
		}
		return m.appendTail(b).toString();
	}
}
