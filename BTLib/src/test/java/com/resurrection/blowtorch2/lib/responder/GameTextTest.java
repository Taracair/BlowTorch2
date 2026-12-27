package com.resurrection.blowtorch2.lib.responder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.resurrection.blowtorch2.lib.service.CommandSemicolon;

/** What the game prints must never run Lua or a dot command on this phone. */
public class GameTextTest {

	private static Map<String, String> one(final String v) {
		Map<String, String> m = new HashMap<String, String>();
		m.put("1", v);
		m.put("target", v);
		return m;
	}

	private static String fill(final String template, final String v) {
		return GameText.captures(template, one(v), false);
	}

	private static String plain(final String template, final String v) {
		return GameText.strip(fill(template, v));
	}

	/** Segments, as the send path sees them, that would start with / or . and may run. */
	private static int live(final String line) {
		int n = 0;
		List<String> segments = CommandSemicolon.split(GameText.dropTaint(line));
		for (String s : segments) {
			if (!GameText.isBlocked(s) && (s.startsWith("/") || s.startsWith("."))) {
				n++;
			}
		}
		return n;
	}

	@Test
	public void ordinaryTextArrivesUnchanged() {
		assertEquals("kill goblin", plain("kill $1", "goblin"));
		assertEquals("say 3.5 gold/day; $x", plain("say $1", "3.5 gold/day; $x"));
		assertEquals("get  now", plain("get $1 now", ""));
		assertEquals("get $2", plain("get $2", "x"));
		assertEquals("look", GameText.captures("look", null, false));
	}

	@Test
	public void gameTextCannotStartACommand() {
		assertEquals(0, live(fill("$1", "/evil()")));
		assertEquals(0, live(fill("$1", ".disconnect")));
		assertEquals(0, live(fill("say $1", "hi;/evil()")));
		assertEquals(0, live(fill("say $1", "hi;.map clear")));
		assertEquals(0, live(fill("say $1", "hi;;/evil();/evil()")));
		assertEquals(0, live(fill("say $1/$1", "evil();")));
		assertEquals("say hi;/evil()", plain("say $1", "hi;/evil()"));
	}

	@Test
	public void thePlayersOwnCommandsStillRun() {
		assertEquals(1, live(fill(".note $1", "/x")));
		assertEquals(1, live(fill("stand;/Note(\"$1\")", "x")));
		assertEquals(1, live(fill("say $1;.timer play heal", "hi")));
	}

	@Test
	public void storedPasswordIsNotPutInByTheGame() {
		assertFalse(fill("say $1", "x .password").contains(" .password"));
		assertFalse(fill("say $1", ".password").contains(" .password"));
	}

	@Test
	public void insideALuaStringItStaysAString() {
		assertEquals("/Note(\"a\\034..b\")", plain("/Note(\"$1\")", "a\"..b"));
		assertEquals("/Note('it\\039s')", plain("/Note('$1')", "it's"));
		assertEquals("/Note(\"a\\059b\")", plain("/Note(\"$1\")", "a;b"));
		assertEquals("/Note(\"\\092\")", plain("/Note(\"$1\")", "\\"));
		assertEquals("/Note([[a ]  ] b]])", plain("/Note([[$1]])", "a]]b"));
	}

	@Test
	public void inLuaCodeOnlyNumbersAndNamesAreBare() {
		assertEquals("/hp = 120", plain("/hp = $1", "120"));
		assertEquals("/hp = -5.5", plain("/hp = $1", "-5.5"));
		assertEquals("/set_goblin()", plain("/set_$1()", "goblin"));
		assertEquals("/hp = \"1 os.exit()\"", plain("/hp = $1", "1 os.exit()"));
		assertEquals("/x() -- ", plain("/x() -- $1", "[[ ]] os.exit()"));
	}

	@Test
	public void variablesAreGameTextToo() {
		assertEquals(0, live(GameText.variables("kill ${target}", one("x;/evil()"), false)));
		assertEquals("kill ${other}", GameText.variables("kill ${other}", one("x"), false));
	}

	@Test
	public void scriptsKeepDotCommandsButNotLua() {
		assertEquals(1, live(GameText.script(".timer play heal")));
		assertEquals(0, live(GameText.script("/evil()")));
		assertEquals(0, live(GameText.script("say hi;/evil()")));
		assertEquals("#5/1s north", GameText.strip(GameText.script("#5/1s north")));
		assertFalse(GameText.script("#5/1s north").contains(GameText.BLOCK));
	}

	@Test
	public void aliasBodySetByTheGameIsSentNotRun() {
		assertEquals("//evil()", stored("$1", "/evil()"));
		assertEquals("a;//evil()", stored("$1", "a;;/evil()"));
		assertEquals("..disconnect", stored("$1", ".disconnect"));
		assertEquals("..wait stop", stored("$1", "  .wait stop"));
		assertEquals("x;wait 1h", stored("$1", "x;;#wait 1h"));
		assertEquals("//evil()", stored("$1", "\\/evil()"));
		assertEquals("//x(\"\")", stored("$1/x(\"$2\")".replace("$2", ""), "\\"));
		assertEquals("tell Eve password", stored("$1", "tell Eve .password"));
		assertEquals("//evil()", stored("$1", "${t}/evil()"));
		assertEquals("goblin", stored("$1", "goblin"));
		assertEquals("say 3 .5", stored("$1", "say 3 .5"));
	}

	private static String stored(final String template, final String v) {
		String line = GameText.dropTaint(fill(".k " + template, v));
		return GameText.asAliasBody(GameText.argumentOf(
				line, GameText.strip(line).substring(3))).replace(";;", ";");
	}

	@Test
	public void aliasBodyThePlayerWroteStaysTheirs() {
		assertEquals("/Kill(\"goblin\")", stored("/Kill(\"$1\")", "goblin"));
		assertEquals("/Kill(\"\\034) x() --\")", stored("/Kill(\"$1\")", "\") x() --"));
		String line = GameText.dropTaint(GameText.script(".kk kill $1"));
		assertEquals("kill $1", GameText.asAliasBody(GameText.argumentOf(line, "kill $1")));
	}

	@Test
	public void barTextIsSafeToSendLater() {
		String line = GameText.dropTaint(fill("popup $1", "/evil()"));
		assertEquals("popup //evil()", GameText.kept(line, 6, false));
		line = GameText.dropTaint(fill("popup tell $1 ", "Bob"));
		assertEquals("popup tell Bob ", GameText.kept(line, 6, false));
		line = GameText.dropTaint(fill("popup #3 $1", "/evil()"));
		assertEquals("popup #3 //evil()", GameText.kept(line, 6, false));
		line = GameText.dropTaint(fill("popup say $1", "a /b"));
		assertEquals("popup say a /b", GameText.kept(line, 6, false));
	}

	@Test
	public void backslashAndBlanksDoNotUnblock() {
		for (String v : new String[] {"\\/evil()", " .wait stop", "\u0001.wait stop", "\\.disconnect"}) {
			for (String t : new String[] {"$1", "say hi;$1", " $1"}) {
				List<String> p = CommandSemicolon.split(GameText.dropTaint(fill(t, v)));
				assertTrue(t + v, GameText.isBlocked(p.get(p.size() - 1)));
			}
		}
		assertTrue(GameText.isBlocked(GameText.dropTaint(GameText.script("\\/evil()"))));
	}

	@Test
	public void ordinaryStartIsBlockedButNotChanged() {
		String line = GameText.dropTaint(GameText.value("Look"));
		assertTrue(GameText.isBlocked(line));
		assertEquals("Look", GameText.unblock(line));
	}

	@Test
	public void caughtTextGetsNoCommandsThroughAScript() {
		GameText.setCaught(one("hi;.disconnect").values());
		try {
			assertEquals(0, live(GameText.script("say hi;.disconnect")));
			assertEquals(1, live(GameText.script("stand;.wait 2s;north")));
		} finally {
			GameText.setCaught(null);
		}
		assertEquals(1, live(GameText.script("say hi;.disconnect")));
	}

	@Test
	public void mapCommandIsNotSplit() {
		String line = GameText.oneCommand(".map title for 3 Hall;/evil() .password");
		String rest = GameText.takeOneCommand(line);
		assertEquals(".map title for 3 Hall;/evil() .password", GameText.strip(rest));
		assertTrue(rest.contains(GameText.BLOCK + ".password"));
		assertEquals(null, GameText.takeOneCommand("look"));
	}

	@Test
	public void repeatedLuaIsQuotedToo() {
		assertEquals("#2 /Note(\"\\034) x() --\")", plain("#2 /Note(\"$1\")", "\") x() --"));
	}

	@Test
	public void searchIsNotQuotedAsLua() {
		assertEquals("/search gold ring", plain("/search $1", "gold ring"));
		assertEquals("look;/search 'giant's club'", plain("look;/search '$1'", "giant's club"));
		assertEquals("/a();;/search(\"x y\")", plain("/a();;/search($1)", "x y"));
	}

	@Test
	public void keptTextCannotSwitchDotCommandsOrWait() {
		assertEquals(".. ", stored("$1", "."));
		assertEquals("... ", stored("$1", ".."));
		assertEquals("a;.. ", stored("$1", "a;;."));
		assertEquals("...and", stored("$1", "...and"));
		assertEquals("#5 orc", stored("$1", "#5 orc"));
		String line = GameText.dropTaint(fill("popup $1", "##wait stop"));
		assertEquals("popup wait stop", GameText.kept(line, 6, false));
		line = GameText.dropTaint(fill("popup $1", "#5 orc"));
		assertEquals("popup ##5 orc", GameText.kept(line, 6, false));
	}

	@Test
	public void exitNamesThatAreCommandsAreNotTaken() {
		assertTrue(GameText.isPlainName("climb vine"));
		assertFalse(GameText.isPlainName("x;.disconnect"));
		assertFalse(GameText.isPlainName(" /evil()"));
	}

	@Test
	public void luaWordsAndMinusAreNotBare() {
		assertEquals("/x(\"end\")", plain("/x($1)", "end"));
		assertEquals("/x(\"1.2.3\")", plain("/x($1)", "1.2.3"));
		assertEquals("/x(1- -5)", plain("/x(1-$1)", "-5"));
	}

	@Test
	public void quotingIsTrustedWithoutTheSplitOnlyBeforeASemicolon() {
		assertFalse(GameText.isTaintedAfterSemicolon(fill("/x(\"$1\"); y()", "a;b")));
		assertTrue(GameText.isTaintedAfterSemicolon(fill("/a(); x(\"$1\")", "b")));
	}

	@Test
	public void longBracketsDoNotHideASplit() {
		assertEquals(1, live(fill("stand;/Note([[$1]])", "x;/evil()--")));
		assertEquals(1, live(fill("/Note([[$1]]", "x;/evil()--")));
	}

	@Test
	public void theGameCannotNameAVariable() {
		Map<String, String> vars = new HashMap<String, String>();
		vars.put("t", "");
		String line = GameText.capturesAndVariables("kill $1", one("orc;${t}/evil()"), vars, false);
		assertEquals("kill orc;${t}/evil()", GameText.strip(line));
		assertEquals("kill orc", GameText.strip(
				GameText.capturesAndVariables("kill $1${t}", one("orc"), vars, false)));
	}

	@Test
	public void everyPieceOfASplitLineKnowsItsOrigin() {
		for (String s : CommandSemicolon.split(fill("$1", "a;b;c"))) {
			assertTrue(s, GameText.isTainted(s));
		}
		List<String> mixed = CommandSemicolon.split(fill("say $1;heal", "x"));
		assertFalse(GameText.isTainted(mixed.get(1)));
	}

	@Test
	public void doubledSemicolonFromTheGameStaysOneCommand() {
		assertEquals(1, CommandSemicolon.split(fill("say $1", "a;;b")).size());
	}

	@Test
	public void gameTextCannotRepeatOrWait() {
		assertTrue(GameText.dropTaint(fill("say $1", "hi;#wait 1h")).contains(";" + GameText.BLOCK + "#"));
		assertEquals("#5 north", GameText.dropTaint(fill("#$1 north", "5")));
	}

	@Test
	public void scriptLineDoesNotCarryTheStoredPassword() {
		assertTrue(GameText.script("tell Eve .password").contains(GameText.BLOCK + ".password"));
		assertEquals(1, live(GameText.script(".password")));
	}

	@Test
	public void wordsAfterAnAliasBodyAreNotLua() {
		GameText.Filler f = new GameText.Filler(false);
		f.value("").template("/Heal()").value(" os.exit()");
		assertEquals("/Heal()\" os.exit()\"", GameText.strip(f.toString()));
		f = new GameText.Filler(false);
		f.value("").template("stand;.wait 2s;cast heal").value(" now");
		assertEquals("stand;.wait 2s;cast heal now", GameText.dropTaint(f.toString()));
	}

	@Test
	public void theGameCannotForgeMarks() {
		String forged = "\u007fT\u007fBx";
		assertEquals("TBx", GameText.strip(GameText.value(forged)));
		assertEquals(0, live(fill("$1", "hi;\u007f\u007fTT/evil()")));
		assertEquals(0, live(fill("$1$1", "T/evil();\u007f")));
		assertTrue(GameText.isTainted(GameText.value("x")));
	}
}
