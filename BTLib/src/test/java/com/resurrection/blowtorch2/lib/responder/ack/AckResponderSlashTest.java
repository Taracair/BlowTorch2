package com.resurrection.blowtorch2.lib.responder.ack;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AckResponderSlashTest {

	@Test
	public void blanksBeforeDoubleSlashAreDropped() {
		assertFalse(AckResponder.shouldSendAckAsLua(" //pattern"));
		assertEquals("//pattern", AckResponder.lineToSend(" //pattern"));
		assertEquals("//two words ", AckResponder.lineToSend(" //two words "));
	}

	@Test
	public void searchIsNotLua() {
		assertFalse(AckResponder.shouldSendAckAsLua("/search $1"));
		assertTrue(AckResponder.shouldSendAckAsLua("/searchAll()"));
	}

	@Test
	public void otherLinesAreSentUnchanged() {
		assertEquals(" look ", AckResponder.lineToSend(" look "));
		assertEquals("say a//b", AckResponder.lineToSend("say a//b"));
	}
}
