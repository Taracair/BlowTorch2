package com.resurrection.blowtorch2.lib.service.mxp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;

/** One {@code <...>} collected from the stream. */
public final class MxpTag {

	public final String name;
	public final boolean closing;
	public final boolean definition;
	public final boolean empty;
	public final LinkedHashMap<String, String> named;
	public final ArrayList<String> positional;
	public final ArrayList<String> flags;

	private MxpTag(final String name, final boolean closing, final boolean definition,
			final boolean empty, final LinkedHashMap<String, String> named,
			final ArrayList<String> positional, final ArrayList<String> flags) {
		this.name = name;
		this.closing = closing;
		this.definition = definition;
		this.empty = empty;
		this.named = named;
		this.positional = positional;
		this.flags = flags;
	}

	public String attr(final String key) {
		if (key == null) {
			return null;
		}
		String v = named.get(key.toLowerCase(Locale.US));
		if (v != null) {
			return v;
		}
		return null;
	}

	public String attrOrPos(final String key, final int pos) {
		String v = attr(key);
		if (v != null) {
			return v;
		}
		if (pos >= 0 && pos < positional.size()) {
			return positional.get(pos);
		}
		return null;
	}

	public boolean hasFlag(final String flag) {
		String want = flag.toLowerCase(Locale.US);
		for (int i = 0; i < flags.size(); i++) {
			if (flags.get(i).equals(want)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * @param inner text between {@code <} and {@code >}
	 * @return null when the tag does not start with a letter (or {@code /!} then letter)
	 */
	public static MxpTag parse(final String inner) {
		if (inner == null) {
			return null;
		}
		String s = inner.trim();
		if (s.length() == 0) {
			return null;
		}
		boolean closing = false;
		boolean definition = false;
		boolean empty = false;
		if (s.charAt(0) == '/') {
			closing = true;
			s = s.substring(1).trim();
		} else if (s.charAt(0) == '!') {
			definition = true;
			s = s.substring(1).trim();
		}
		if (s.endsWith("/")) {
			empty = true;
			s = s.substring(0, s.length() - 1).trim();
		}
		if (s.length() == 0) {
			return null;
		}
		int i = 0;
		if (!isNameStart(s.charAt(0))) {
			return null;
		}
		i = 1;
		while (i < s.length() && isNameChar(s.charAt(i))) {
			i++;
		}
		String name = s.substring(0, i);
		String rest = s.substring(i).trim();
		if (closing && rest.length() > 0) {
			// Closing tags do not take arguments — malformed.
			return null;
		}
		LinkedHashMap<String, String> named = new LinkedHashMap<String, String>();
		ArrayList<String> positional = new ArrayList<String>();
		ArrayList<String> flags = new ArrayList<String>();
		if (!parseArgs(rest, definition, named, positional, flags)) {
			return null;
		}
		if (flagsContains(flags, "empty")) {
			empty = true;
		}
		return new MxpTag(name, closing, definition, empty, named, positional, flags);
	}

	/** @return true when a {@code >} after this text is still inside a quoted value */
	static boolean quoteOpen(final String inner) {
		if (inner.indexOf('"') < 0 && inner.indexOf('\'') < 0) {
			return false;
		}
		String s = inner.trim();
		int i = 0;
		while (i < s.length() && !isSpace(s.charAt(i)) && s.charAt(i) != '=') {
			i++;
		}
		return !parseArgs(s.substring(i).trim(), s.startsWith("!"),
				new LinkedHashMap<String, String>(),
				new ArrayList<String>(), new ArrayList<String>());
	}

	public String canonical() {
		return name.toLowerCase(Locale.US);
	}

	/** @return false when a quoted value does not end */
	private static boolean parseArgs(final String rest, final boolean definition,
			final LinkedHashMap<String, String> named,
			final ArrayList<String> positional,
			final ArrayList<String> flags) {
		int i = 0;
		final int n = rest.length();
		while (i < n) {
			while (i < n && isSpace(rest.charAt(i))) {
				i++;
			}
			if (i >= n) {
				break;
			}
			char c = rest.charAt(i);
			if (c == '\'' || c == '"') {
				String quoted = readQuoted(rest, i);
				if (quoted != null) {
					positional.add(unquote(quoted));
					i += quoted.length();
				} else if (definition || named.isEmpty()) {
					return false;
				} else {
					// What is left of a value cut at a quote inside it: "EXAMINE "Rock" 'n roll".
					i++;
				}
				continue;
			}
			if (!isNameStart(c)) {
				// Unquoted positional. Discworld sends `<!EN hp 501 publish>`
				// — a number is not a name, but it is a legal ENTITY value.
				int vs = i;
				while (i < n && !isSpace(rest.charAt(i))) {
					i++;
				}
				if (i == vs) {
					return false;
				}
				positional.add(rest.substring(vs, i));
				continue;
			}
			int start = i;
			i++;
			while (i < n && isNameChar(rest.charAt(i))) {
				i++;
			}
			String word = rest.substring(start, i);
			while (i < n && isSpace(rest.charAt(i))) {
				i++;
			}
			if (i < n && rest.charAt(i) == '=') {
				i++;
				while (i < n && isSpace(rest.charAt(i))) {
					i++;
				}
				if (i >= n) {
					named.put(word.toLowerCase(Locale.US), "");
					break;
				}
				String val;
				if (rest.charAt(i) == '\'' || rest.charAt(i) == '"') {
					String quoted = readQuoted(rest, i);
					if (quoted == null) {
						return false;
					}
					val = unquote(quoted);
					i += quoted.length();
				} else {
					int vs = i;
					while (i < n && !isSpace(rest.charAt(i))) {
						i++;
					}
					val = rest.substring(vs, i);
				}
				named.put(word.toLowerCase(Locale.US), val);
			} else if (isBareFlag(word)) {
				flags.add(word.toLowerCase(Locale.US));
			} else {
				// An apostrophe inside a word (JOE'S) does not open a value.
				i = start + word.length();
				while (i < n && !isSpace(rest.charAt(i))) {
					i++;
				}
				positional.add(rest.substring(start, i));
			}
		}
		return true;
	}

	private static boolean isBareFlag(final String word) {
		String w = word.toLowerCase(Locale.US);
		return w.equals("open") || w.equals("empty") || w.equals("delete")
				|| w.equals("private") || w.equals("publish") || w.equals("add")
				|| w.equals("remove") || w.equals("gag") || w.equals("enable")
				|| w.equals("disable") || w.equals("internal") || w.equals("redirect")
				|| w.equals("eof") || w.equals("eol") || w.equals("ismap")
				|| w.equals("prompt");
	}

	private static boolean flagsContains(final ArrayList<String> flags, final String want) {
		for (int i = 0; i < flags.size(); i++) {
			if (flags.get(i).equals(want)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * StickMUD puts names with quotes in them into quoted values as they are:
	 * {@code hint="EXAMINE Bear: "EAT AT JOE'S""}. So the value ends at a quote with
	 * a space, the next attribute, a flag or nothing after it, and at any quote only without one.
	 */
	private static String readQuoted(final String s, final int start) {
		char q = s.charAt(start);
		int first = -1;
		for (int i = start + 1; i < s.length(); i++) {
			if (s.charAt(i) == q) {
				if (endsValue(s, i + 1)) {
					return s.substring(start, i + 1);
				}
				if (first < 0) {
					first = i;
				}
			}
		}
		return first < 0 ? null : s.substring(start, first + 1);
	}

	private static boolean endsValue(final String s, final int after) {
		if (after >= s.length() || isSpace(s.charAt(after))) {
			return true;
		}
		int i = after;
		while (i < s.length() && isNameChar(s.charAt(i))) {
			i++;
		}
		return i > after && (i < s.length() && s.charAt(i) == '='
				|| isBareFlag(s.substring(after, i)));
	}

	private static String unquote(final String quoted) {
		if (quoted.length() >= 2) {
			char a = quoted.charAt(0);
			char b = quoted.charAt(quoted.length() - 1);
			if ((a == '"' || a == '\'') && a == b) {
				return quoted.substring(1, quoted.length() - 1);
			}
		}
		return quoted;
	}

	private static boolean isSpace(final char c) {
		return c == ' ' || c == '\t' || c == '\r';
	}

	private static boolean isNameStart(final char c) {
		return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
	}

	private static boolean isNameChar(final char c) {
		return isNameStart(c) || (c >= '0' && c <= '9') || c == '_' || c == '-'
				|| c == '.' || c == '*';
	}
}
