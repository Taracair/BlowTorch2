package com.resurrection.blowtorch2.lib.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.resurrection.blowtorch2.lib.responder.ack.AckResponder;

/** Issue #9: a pager search such as /pattern has to be able to reach the game. */
public class SlashLineTest {

	@Test
	public void slashRunsLuaByDefault() {
		assertEquals(SlashLine.LUA, SlashLine.of("/x=1233", true, false));
		assertEquals(SlashLine.LUA, SlashLine.of("/pattern", true, false));
		assertEquals(SlashLine.LUA, SlashLine.of("/", true, false));
	}

	@Test
	public void doubleSlashIsLiteralWhateverTheOption() {
		assertEquals(SlashLine.LITERAL, SlashLine.of("//pattern", true, false));
		assertEquals(SlashLine.LITERAL, SlashLine.of("//pattern", false, false));
		assertEquals("/pattern", SlashLine.unescape("//pattern"));
		assertEquals("/", SlashLine.unescape("//"));
		assertEquals("//x", SlashLine.unescape("///x"));
		assertEquals("/a//b", SlashLine.unescape("//a//b"));
		assertEquals("look", SlashLine.unescape("look"));
	}

	@Test
	public void optionOffSendsTypedSlashLines() {
		assertEquals(SlashLine.PLAIN, SlashLine.of("/pattern", false, false));
		assertEquals(SlashLine.PLAIN, SlashLine.of("/search foo", false, false));
	}

	@Test
	public void aliasBodyStaysLuaWithOptionOff() {
		assertEquals(SlashLine.LUA, SlashLine.of("/Note(\"hi\")", false, true));
	}

	@Test
	public void searchIsTheClientCommandOnlyAsAWord() {
		assertEquals(SlashLine.SEARCH, SlashLine.of("/search 'two words'", true, false));
		assertEquals(SlashLine.SEARCH, SlashLine.of("/search", true, false));
		assertEquals(SlashLine.LUA, SlashLine.of("/searchAll()", true, false));
	}

	@Test
	public void otherLinesAreUntouched() {
		assertEquals(SlashLine.PLAIN, SlashLine.of("look", true, false));
		assertEquals(SlashLine.PLAIN, SlashLine.of(" /pattern", true, false));
		assertEquals(SlashLine.PLAIN, SlashLine.of("", true, false));
		assertEquals(SlashLine.PLAIN, SlashLine.of(null, true, false));
	}

	@Test
	public void triggerWithDoubleSlashIsSentNotRun() {
		assertFalse(AckResponder.shouldSendAckAsLua("//pattern"));
		assertTrue(AckResponder.shouldSendAckAsLua("/EnableAlias(\"kk\", true)"));
	}
}
