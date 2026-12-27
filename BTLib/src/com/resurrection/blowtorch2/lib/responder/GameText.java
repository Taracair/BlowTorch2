package com.resurrection.blowtorch2.lib.responder;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text the game printed, placed into a command the player wrote.
 *
 * <p>Such text must not start a client command or run Lua: with Ack
 * {@code say $1}, a line ending in {@code ;/os.exit()} would do both. Marks
 * travel with the line and the send path removes them. They are DEL plus a
 * letter: every single-byte encoding carries them and trim() leaves them alone.
 */
public final class GameText {

	/** Somewhere in this line there is game text. */
	static final String TAINT = "\u007fT";
	/** The {@code /} or {@code .} after this came from the game: plain text. */
	static final String BLOCK = "\u007fB";

	/** First in a line only: one command, not split on {@code ;}. */
	private static final String WHOLE = "\u007fW";

	private static final Pattern MARKS = Pattern.compile("\u007f[TBW]");
	/** trim() and #N drop these before looking at the first character. */
	private static final String BLANK = "[\\x00-\\x20]";
	private static final Pattern BLOCKED = Pattern.compile("^" + BLANK + "*\u007fB");
	private static final Pattern LOGIN = Pattern.compile("\\.(?:login|password)(?=\\s|$)");
	private static final Pattern DOTS = Pattern.compile("\\.{1,2}(?=(?:" + "\\$(?:\\d+|\\{\\w+\\})" + ")*(?:;|$))");
	/** {@code /search words} is a client command: no Lua quoting in it. */
	private static final Pattern SEARCH =
			Pattern.compile("(?i)(?:#\\S+)?" + BLANK + "*/search\\s.*", Pattern.DOTALL);
	private static final Pattern WAIT = Pattern.compile("(?i)#+(?=wait(?:\\s|$))");
	/** What may stand before a command that still runs: blanks, {@code \}, {@code #2}. */
	private static final Pattern LEAD =
			Pattern.compile("(?:[\\x00-\\x20\\\\]|#\\S+[\\x00-\\x20]+)*");
	private static final String REFERENCE = "\\$(?:\\d+|\\{\\w+\\})";
	private static final Pattern HIDDEN_START = Pattern.compile("(^|;)(?:[\\x00-\\x20\\\\]|"
			+ REFERENCE + ")*" + REFERENCE + "(?:[\\x00-\\x20\\\\]|" + REFERENCE + ")*(?=[/.#])");
	/** {@code ;;} is one literal character, so a mark must not land inside it. */
	private static final Pattern SEMICOLONS = Pattern.compile(";+");
	private static final Pattern CAPTURE = Pattern.compile("\\$(\\d+)");
	private static final Pattern VARIABLE = Pattern.compile("\\$\\{(\\w+)\\}");
	private static final Pattern EITHER = Pattern.compile("\\$(?:\\d+|\\{\\w+\\})");
	/** Safe to drop into Lua code bare: a number or a name. */
	private static final Pattern BARE =
			Pattern.compile("-?\\d+(?:\\.\\d+)?|[A-Za-z0-9_]*[A-Za-z_][A-Za-z0-9_]*");
	private static final Set<String> LUA_WORDS = new HashSet<String>(Arrays.asList(
			"and", "break", "do", "else", "elseif", "end", "for", "function", "goto", "if",
			"in", "local", "not", "or", "repeat", "return", "then", "until", "while"));

	/** What the trigger running on this thread caught; see {@link #script}. */
	private static final ThreadLocal<Collection<String>> CAUGHT =
			new ThreadLocal<Collection<String>>();

	private GameText() {
	}

	public static String strip(final String s) {
		return s == null || s.indexOf('\u007f') < 0 ? s : MARKS.matcher(s).replaceAll("");
	}

	public static boolean isMarked(final String s) {
		return s != null && s.indexOf('\u007f') >= 0 && MARKS.matcher(s).find();
	}

	public static boolean isTainted(final String s) {
		return s != null && s.contains(TAINT);
	}

	public static String taint(final String s) {
		return s == null || s.length() == 0 ? s : TAINT + s;
	}

	public static String taintBothEnds(final String s) {
		return TAINT + s + TAINT;
	}

	/** A blocked segment without its leading marks; {@link #reblock} puts one back. */
	public static String unblock(final String segment) {
		String s = segment;
		while (s.startsWith(BLOCK)) {
			s = s.substring(BLOCK.length());
		}
		return s;
	}

	public static String reblock(final String segment) {
		return BLOCK + segment;
	}

	public static String dropTaint(final String s) {
		return s == null ? null : s.replace(TAINT, "");
	}

	/** True when this segment opens with text the game supplied. */
	public static boolean isBlocked(final String segment) {
		return segment != null && BLOCKED.matcher(segment).find();
	}

	/** The game must not send marks of its own, whole or in halves. */
	private static String clean(final String raw) {
		return raw == null ? "" : raw.replace("\u007f", "");
	}

	private static boolean blank(final char c) {
		return c <= ' ' || Character.isWhitespace(c);
	}

	/**
	 * Marks the places in {@code v} where a command, a {@code #N} or an inline
	 * login could begin.
	 *
	 * @param game which characters the game printed; null for all of them
	 * @param opensSegment nothing but blanks stands before {@code v}
	 */
	private static String block(final String v, final boolean[] game, final boolean opensSegment) {
		StringBuilder b = new StringBuilder(v.length() + 8);
		int n = v.length();
		for (int p = 0; p < n; p++) {
			char c = v.charAt(p);
			boolean opens = p == 0 ? opensSegment : v.charAt(p - 1) == ';';
			if (c != ';' && (opens || p == 0 || blank(v.charAt(p - 1)))) {
				boolean fromGame = game == null || game[p] || p > 0 && game[p - 1];
				// Lowercase start drops one leading backslash.
				char first = c == '\\' && p + 1 < n ? v.charAt(p + 1) : c;
				if (first == '/' || fromGame && (opens || first == '.' || first == '#')
						|| !opens && LOGIN.matcher(v).region(p, n).lookingAt()) {
					b.append(BLOCK);
				}
			}
			b.append(c);
		}
		// Template text after an open end would otherwise start a segment.
		char last = v.charAt(n - 1);
		if ((game == null || game[n - 1]) && (last == ';' || blank(last))) {
			b.append(BLOCK);
		}
		return b.toString();
	}

	/** Each piece of a split line has to know it is the game's. */
	private static String taintPieces(final String v) {
		return TAINT + SEMICOLONS.matcher(v).replaceAll("$0" + TAINT);
	}

	/** Game text as plain text: no Lua, no dot command, no stored password. */
	public static String value(final String raw) {
		return value(raw, true);
	}

	private static String value(final String raw, final boolean opensSegment) {
		String v = clean(raw);
		return v.length() == 0 ? "" : taintPieces(block(v, null, opensSegment));
	}

	/**
	 * A line a script or the mapper sends: dot commands work, Lua and a login
	 * inside the line do not. Text the running trigger caught gets no commands.
	 */
	public static String script(final String raw) {
		String v = clean(raw);
		if (v.length() == 0) {
			return raw == null ? null : "";
		}
		boolean[] game = new boolean[v.length()];
		Collection<String> caught = CAUGHT.get();
		if (caught != null) {
			for (String one : caught) {
				String t = clean(one);
				// A lone "." would disarm every dot in the line.
				if (t.length() < 2) {
					continue;
				}
				for (int at = v.indexOf(t); at >= 0; at = v.indexOf(t, at + 1)) {
					Arrays.fill(game, at, at + t.length(), true);
				}
			}
		}
		return taintPieces(block(v, game, true));
	}

	/** A name from the game that is safe to send as a command later. */
	public static boolean isPlainName(final String name) {
		String v = clean(name).trim();
		return v.length() > 0 && v.indexOf(';') < 0 && "/.#\\".indexOf(v.charAt(0)) < 0
				&& !LOGIN.matcher(v).find();
	}

	/** Set around a trigger's Lua with what it caught, and back to null after. */
	public static void setCaught(final Collection<String> caught) {
		if (caught == null) {
			CAUGHT.remove();
		} else {
			CAUGHT.set(caught);
		}
	}

	/** A command built by the app with names from the game in it. */
	public static String oneCommand(final String line) {
		String v = clean(line);
		return WHOLE + LOGIN.matcher(v).replaceAll(Matcher.quoteReplacement(BLOCK) + "$0");
	}

	/** The line without the {@link #oneCommand} mark, or null when it has none. */
	public static String takeOneCommand(final String line) {
		return line != null && line.startsWith(WHOLE) ? line.substring(WHOLE.length()) : null;
	}

	/** Lua quoting assumed a split at each {@code ;}; true when that matters. */
	public static boolean isTaintedAfterSemicolon(final String s) {
		int at = s == null ? -1 : s.indexOf(';');
		return at >= 0 && s.indexOf(TAINT, at) >= 0;
	}

	/** The marked end of {@code raw} that reads {@code argument}. */
	public static String argumentOf(final String raw, final String argument) {
		for (int i = 0; i <= raw.length(); i++) {
			String tail = raw.substring(i);
			if (strip(tail).equals(argument)) {
				return tail;
			}
		}
		return value(argument);
	}

	/**
	 * Text kept to be sent later, where marks cannot follow it: a command the game
	 * started gets the doubled form, which is sent as one character.
	 *
	 * @param from where the kept text starts, counted without marks
	 * @param templateLua a {@code /} the player wrote stays Lua; only when
	 *        {@link Filler} quoted what follows it
	 */
	public static String kept(final String marked, final int from, final boolean templateLua) {
		return kept(marked, from, templateLua, true);
	}

	/** @param counts {@code #2} is read when this is sent; not so in an alias body */
	private static String kept(final String marked, final int from, final boolean templateLua,
			final boolean counts) {
		String s = dropTaint(marked);
		StringBuilder b = new StringBuilder(s.length() + 4);
		boolean blocked = false;
		for (int i = 0; i < s.length(); i++) {
			if (s.startsWith(BLOCK, i)) {
				blocked = true;
				i++;
				continue;
			}
			char c = s.charAt(i);
			boolean special = c == '/' || c == '.' || c == '#';
			if (special && b.length() >= from) {
				int segment = Math.max(from, b.lastIndexOf(";") + 1);
				boolean opens = LEAD.matcher(b).region(segment, b.length()).matches();
				String rest = strip(s.substring(i));
				if (opens && (blocked || c == '/' && !templateLua)) {
					// Blanks and backslashes go; the blank after "#2" stays.
					while (b.length() > segment && (b.charAt(b.length() - 1) == '\\'
							|| b.lastIndexOf("#") < segment && blank(b.charAt(b.length() - 1)))) {
						b.setLength(b.length() - 1);
					}
					Matcher dots = DOTS.matcher(rest);
					if (blocked && dots.lookingAt()) {
						// ".." alone is the switch for dot commands.
						b.append(dots.group()).append(". ");
						i = s.indexOf(dots.group(), i) + dots.end() - 1;
						blocked = false;
						continue;
					}
					Matcher wait = WAIT.matcher(rest);
					if (wait.lookingAt()) {
						// "##wait" would become "#wait" on the way out.
						i += wait.end() - 1;
						blocked = false;
						continue;
					}
					if (c == '#' && !counts) {
						b.append(c);
						blocked = false;
						continue;
					}
					if (rest.length() < 2 || rest.charAt(1) != c) {
						b.append(c);
					} else {
						b.append(c);
						i = skipMarks(s, i + 1);
					}
				} else if (blocked && LOGIN.matcher(rest).lookingAt()) {
					blocked = false;
					continue;
				}
			}
			if (!blank(c) && c != '\\') {
				blocked = false;
			}
			b.append(c);
		}
		return b.toString();
	}

	private static int skipMarks(final String s, final int at) {
		int i = at;
		while (s.startsWith(BLOCK, i)) {
			i += BLOCK.length();
		}
		return i;
	}

	/** An alias body set by a line with game text in it. */
	public static String asAliasBody(final String marked) {
		// Quoting did not foresee a split inside the stored body.
		boolean templateLua = marked.indexOf(';') < 0;
		// $1 or ${name} may turn out empty and leave what follows it in front.
		Matcher m = HIDDEN_START.matcher(kept(marked, 0, templateLua, false));
		StringBuffer b = new StringBuffer();
		while (m.find()) {
			m.appendReplacement(b, "$1" + BLOCK);
		}
		m.appendTail(b);
		return kept(b.toString(), 0, templateLua, false)
				.replaceAll("(" + REFERENCE + ")\\.(?=(?:login|password)(?:\\s|$))", "$1");
	}

	/**
	 * {@code $1} from the match. A missing group stays as written.
	 *
	 * @param wholeIsLua the result is run as one Lua chunk, not split on {@code ;}
	 */
	public static String captures(final String template, final Map<String, String> map,
			final boolean wholeIsLua) {
		return fill(template, map, CAPTURE, wholeIsLua);
	}

	/**
	 * {@code $1} and {@code ${name}} together. One pass, so a {@code ${name}} the
	 * game printed is not looked up.
	 */
	public static String capturesAndVariables(final String template,
			final Map<String, String> captures, final Map<String, String> variables,
			final boolean wholeIsLua) {
		Map<String, String> all = new HashMap<String, String>();
		if (variables != null) {
			all.putAll(variables);
		}
		Map<String, String> numbers = captures == null
				? new HashMap<String, String>() : captures;
		return fill(template, numbers, all, EITHER, wholeIsLua);
	}

	/** {@code ${name}}. An unset variable stays as written. */
	public static String variables(final String template, final Map<String, String> map,
			final boolean wholeIsLua) {
		return fill(template, map, VARIABLE, wholeIsLua);
	}

	private static String fill(final String template, final Map<String, String> map,
			final Pattern reference, final boolean wholeIsLua) {
		if (template == null) {
			return "";
		}
		return map == null || map.isEmpty() ? template
				: fill(template, map, map, reference, wholeIsLua);
	}

	private static String fill(final String template, final Map<String, String> captures,
			final Map<String, String> variables, final Pattern reference,
			final boolean wholeIsLua) {
		if (template == null) {
			return "";
		}
		Matcher m = reference.matcher(template);
		Filler out = new Filler(wholeIsLua);
		int at = 0;
		while (m.find()) {
			out.template(template.substring(at, m.start()));
			boolean named = m.group().startsWith("${");
			Map<String, String> map = named ? variables : captures;
			String key = named ? m.group().substring(2, m.group().length() - 1)
					: m.group().substring(1);
			if (map.containsKey(key)) {
				out.value(map.get(key));
			} else {
				out.template(m.group());
			}
			at = m.end();
		}
		return out.template(template.substring(at)).toString();
	}

	/** Builds a command and knows, at each point, whether that point is Lua. */
	public static final class Filler {

		private static final int START = 0;
		private static final int TEXT = 1;
		private static final int SLASH = 2;
		private static final int CODE = 3;
		private static final int STRING = 4;
		private static final int LONG = 5;
		private static final int COMMENT = 6;
		/** {@code #2}: what follows is a line again. */
		private static final int COUNT = 7;
		/** {@code .name}: what follows may be stored as an alias body. */
		private static final int DOT = 8;

		private final StringBuilder out = new StringBuilder();
		private final boolean whole;
		private int state = START;
		private char quote;
		private boolean backslash;
		private boolean dash;
		/** Level of a {@code [==[} or {@code ]==]} being read, or -1. */
		private int bracket = -1;
		private int level;
		private int semicolons;
		/** Only blanks since this segment began. */
		private boolean open = true;
		private int segment;

		public Filler(final boolean wholeIsLua) {
			whole = wholeIsLua;
		}

		public Filler template(final String s) {
			for (int i = 0; i < s.length(); i++) {
				char c = s.charAt(i);
				if (c == '\u007f' && i + 1 < s.length()
						&& (s.charAt(i + 1) == 'T' || s.charAt(i + 1) == 'B')) {
					if (s.charAt(i + 1) == 'B') {
						endSemicolons();
						if (state == START) {
							state = TEXT;
						}
						open = false;
					}
					out.append(c).append(s.charAt(++i));
					continue;
				}
				template(c);
			}
			return this;
		}

		public Filler template(final char c) {
			if (c == ';' && !whole) {
				out.append(c);
				semicolons++;
				return this;
			}
			endSemicolons();
			out.append(c);
			step(c);
			open &= blank(c);
			return this;
		}

		/** One {@code ;} splits the line even inside a Lua string; {@code ;;} does not. */
		private void endSemicolons() {
			if (semicolons == 1) {
				segment = out.length();
				open = true;
				state = START;
				backslash = false;
				dash = false;
				bracket = -1;
			}
			semicolons = 0;
		}

		private void step(final char c) {
			switch (state) {
			case START:
				if (c == '/') {
					state = SLASH;
				} else if (c == '#' && !whole) {
					state = COUNT;
				} else if (c == '.' && open && !whole) {
					state = DOT;
				} else if (!blank(c) && c != '\\') {
					state = TEXT;
				}
				break;
			case COUNT:
				if (blank(c)) {
					state = START;
					open = true;
				}
				break;
			case DOT:
				if (blank(c)) {
					state = START;
					open = true;
				} else if (!Character.isLetterOrDigit(c) && c != '_') {
					state = TEXT;
				}
				break;
			case SLASH:
				if (c == '/') {
					state = TEXT;
				} else {
					state = CODE;
					code(c);
				}
				break;
			case CODE:
				code(c);
				break;
			case STRING:
				if (backslash) {
					backslash = false;
				} else if (c == '\\') {
					backslash = true;
				} else if (c == quote) {
					state = CODE;
				}
				break;
			case LONG:
				if (c == ']') {
					if (bracket == level) {
						state = CODE;
						bracket = -1;
					} else {
						bracket = 0;
					}
				} else if (c == '=' && bracket >= 0) {
					bracket++;
				} else {
					bracket = -1;
				}
				break;
			case COMMENT:
				if (c == '\n') {
					state = CODE;
					bracket = -1;
				} else if (dash) {
					// Right after --: a long bracket here is a block comment.
					if (!openBracket(c)) {
						dash = bracket >= 0;
					}
				}
				break;
			default:
				break;
			}
		}

		private void code(final char c) {
			if (c == '-') {
				if (dash) {
					state = COMMENT;
					bracket = -1;
				}
				dash = true;
				return;
			}
			dash = false;
			if (openBracket(c)) {
				return;
			}
			if (c == '"' || c == '\'') {
				state = STRING;
				quote = c;
				backslash = false;
			}
		}

		private boolean openBracket(final char c) {
			if (c == '[') {
				if (bracket >= 0) {
					state = LONG;
					level = bracket;
					bracket = -1;
					dash = false;
					return true;
				}
				bracket = 0;
			} else if (c == '=' && bracket >= 0) {
				bracket++;
			} else {
				bracket = -1;
			}
			return false;
		}

		public Filler value(final String raw) {
			String v = clean(raw);
			if (v.length() == 0) {
				return this;
			}
			endSemicolons();
			if (!whole && state != START && state != COUNT
					&& SEARCH.matcher(strip(out.substring(segment))).matches()) {
				state = TEXT;
			}
			switch (state) {
			case START:
			case TEXT:
			case DOT:
				state = TEXT;
				out.append(GameText.value(v, open));
				open = false;
				return this;
			case COUNT:
				// "#$1 north": still a count.
				out.append(GameText.value(v, open));
				open = false;
				return this;
			case STRING:
				// "\$1": keep the template's backslash from eating the first escape.
				out.append(TAINT).append(backslash ? "\\" : "").append(escape(v));
				backslash = false;
				return this;
			case LONG:
				// The bracket hides ; from Lua, not from the split.
				out.append(taintPieces(block(v.replace("]", " ] "), null, false)));
				bracket = -1;
				return this;
			case COMMENT:
				return this;
			default:
				state = CODE;
				out.append(TAINT);
				if (dash && v.charAt(0) == '-') {
					// Two of them would be a comment.
					out.append(' ');
				}
				dash = false;
				bracket = -1;
				if (BARE.matcher(v).matches() && !LUA_WORDS.contains(v)) {
					out.append(v);
				} else {
					out.append('"').append(escape(v)).append('"');
				}
				return this;
			}
		}

		/** {@code ;} too, or the send path would split the line there. */
		private static String escape(final String v) {
			StringBuilder b = new StringBuilder(v.length() + 8);
			for (int i = 0; i < v.length(); i++) {
				char c = v.charAt(i);
				if (c == '\\' || c == '"' || c == '\'' || c == ';' || c < 32) {
					b.append('\\').append((char) ('0' + c / 100))
							.append((char) ('0' + c / 10 % 10)).append((char) ('0' + c % 10));
				} else {
					b.append(c);
				}
			}
			return b.toString();
		}

		@Override
		public String toString() {
			return out.toString();
		}
	}
}
