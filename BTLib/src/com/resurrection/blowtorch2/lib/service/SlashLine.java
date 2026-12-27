package com.resurrection.blowtorch2.lib.service;

/** What one outbound line does with a leading {@code /}. */
public enum SlashLine {
	/** Not a slash line, or slash Lua is off: goes on like any other line. */
	PLAIN,
	/** {@code //pattern}: the game gets {@code /pattern}. Lua never starts with a slash. */
	LITERAL,
	/** {@code /search 'phrase'}, the button form of {@code .search}. */
	SEARCH,
	/** {@code /code} runs in the settings' Lua state. */
	LUA;

	public static final String OPTION_KEY = "slash_runs_lua";

	/** An alias body is written by the player as a script, so it ignores the option. */
	public static SlashLine of(final String cmd, final boolean optionOn, final boolean fromAlias) {
		if (cmd == null || !cmd.startsWith("/")) {
			return PLAIN;
		}
		if (cmd.startsWith("//")) {
			return LITERAL;
		}
		if (!optionOn && !fromAlias) {
			return PLAIN;
		}
		if (cmd.regionMatches(true, 0, "/search", 0, 7)
				&& (cmd.length() == 7 || Character.isWhitespace(cmd.charAt(7)))) {
			return SEARCH;
		}
		return LUA;
	}

	/** {@code //pattern} to {@code /pattern}; anything else unchanged. */
	public static String unescape(final String cmd) {
		return cmd != null && cmd.startsWith("//") ? cmd.substring(1) : cmd;
	}
}
