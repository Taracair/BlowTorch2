package com.resurrection.blowtorch2.lib.service.mxp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MxpTagTest {

	@Test
	public void sendWithNamedHref() {
		MxpTag t = MxpTag.parse("SEND href=\"look north\"");
		assertEquals("send", t.canonical());
		assertEquals("look north", t.attr("href"));
		assertFalse(t.closing);
	}

	@Test
	public void positionalSend() {
		MxpTag t = MxpTag.parse("SEND \"buy bread\"");
		assertEquals("buy bread", t.attrOrPos("href", 0));
	}

	@Test
	public void elementOpenFlag() {
		MxpTag t = MxpTag.parse("!ELEMENT Auction '<FONT COLOR=red>' TAG=20 OPEN");
		assertTrue(t.definition);
		assertEquals("element", t.canonical());
		assertTrue(t.hasFlag("open"));
		assertEquals("Auction", t.positional.get(0));
		assertEquals("20", t.attr("tag"));
	}

	@Test
	public void closingRejectsArgs() {
		assertNull(MxpTag.parse("/B foo"));
	}

	@Test
	public void promptIsAFlag() {
		MxpTag t = MxpTag.parse("SEND href=\"say hi\" prompt");
		assertTrue(t.hasFlag("prompt"));
		assertEquals("say hi", t.attr("href"));
	}

	@Test
	public void unquotedNumericEntityValueIsPositional() {
		MxpTag t = MxpTag.parse("!EN hp 501 publish");
		assertTrue(t.definition);
		assertEquals("en", t.canonical());
		assertEquals("hp", t.attrOrPos("name", 0));
		assertEquals("501", t.attrOrPos("value", 1));
		assertTrue(t.hasFlag("publish"));
	}

	@Test
	public void aQuotedValueMayHoldQuotes() {
		MxpTag t = MxpTag.parse("send href=\"examine 8c\" hint=\"EXAMINE Bear: \"EAT AT JOE'S\"\"");
		assertEquals("examine 8c", t.attr("href"));
		assertEquals("EXAMINE Bear: \"EAT AT JOE'S\"", t.attr("hint"));
		assertEquals("buy Joe's pie", MxpTag.parse("send href='buy Joe's pie' hint='x'").attr("href"));
		t = MxpTag.parse("send href=\"a\"hint=\"b\"");
		assertEquals("a", t.attr("href"));
		assertEquals("b", t.attr("hint"));
		t = MxpTag.parse("!ELEMENT x \"<b>\"EMPTY");
		assertEquals("<b>", t.positional.get(1));
		assertTrue(t.empty);
	}

	@Test
	public void aValueCutAtAnInnerQuoteKeepsTheLink() {
		String rock = "send href=\"x\" hint=\"EXAMINE \"Rock\" 'n roll poster\"";
		assertFalse(MxpTag.quoteOpen(rock));
		assertEquals("x", MxpTag.parse(rock).attr("href"));
		MxpTag t = MxpTag.parse("send href=\"x\" hint=\"a\"prompt expire=\"z\"");
		assertTrue(t.hasFlag("prompt"));
		assertEquals("z", t.attr("expire"));
		t = MxpTag.parse("!EL rn \"<b>\"OPEN FLAG=\"RoomName\"");
		assertTrue(t.hasFlag("open"));
		assertEquals("RoomName", t.attr("flag"));
	}

	@Test
	public void aTagEndsOutsideItsQuotes() {
		assertTrue(MxpTag.quoteOpen("!ELEMENT Ex \"<send EXPIRE='Exits'"));
		assertFalse(MxpTag.quoteOpen("!ELEMENT Ex \"<send EXPIRE='Exits'>\""));
		assertTrue(MxpTag.quoteOpen("send href=\"say a"));
		assertFalse(MxpTag.quoteOpen("send hint=\"A sign \"a b\" c'd\""));
		assertFalse(MxpTag.quoteOpen("Bob's sword"));
		assertFalse(MxpTag.quoteOpen("/send"));
	}
}
