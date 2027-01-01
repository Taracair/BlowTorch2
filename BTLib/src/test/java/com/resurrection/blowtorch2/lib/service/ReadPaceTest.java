package com.resurrection.blowtorch2.lib.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.Test;

/**
 * Issue #11: a room sent as Room.Info and then text waited about 100 ms for the
 * text. The long wait belongs only to the start of MCCP.
 */
public class ReadPaceTest {

	private static final byte[] START = bytes(0xFF, 0xFA, 0x56, 0xFF, 0xF0);

	private static byte[] bytes(final int... v) {
		byte[] out = new byte[v.length];
		for (int i = 0; i < v.length; i++) {
			out[i] = (byte) v[i];
		}
		return out;
	}

	@Test
	public void roomInfoDoesNotHoldUpTheRoomText() {
		byte[] body = "Room.Info {\"num\":1}".getBytes(StandardCharsets.US_ASCII);
		byte[] packet = new byte[body.length + 5];
		packet[0] = (byte) 0xFF;
		packet[1] = (byte) 0xFA;
		packet[2] = (byte) 0xC9;
		System.arraycopy(body, 0, packet, 3, body.length);
		packet[packet.length - 2] = (byte) 0xFF;
		packet[packet.length - 1] = (byte) 0xF0;
		assertTrue(new ReadPace().afterPlain(packet) <= 10);
	}

	@Test
	public void compressionStartWaitsEvenWithBytesAround() {
		assertEquals(ReadPace.COMPRESS_START_MS, new ReadPace().afterPlain(START));
		assertEquals(ReadPace.COMPRESS_START_MS, new ReadPace().afterPlain(
				bytes(0xFF, 0xFC, 0x46, 0xFF, 0xFA, 0x56, 0xFF, 0xF0, 0x78, 0x9C)));
	}

	@Test
	public void compressionStartIsFoundAtEverySplit() {
		for (int cut = 1; cut < START.length; cut++) {
			ReadPace pace = new ReadPace();
			assertEquals("cut " + cut, 10,
					pace.afterPlain(java.util.Arrays.copyOfRange(START, 0, cut)));
			assertEquals("cut " + cut, ReadPace.COMPRESS_START_MS,
					pace.afterPlain(java.util.Arrays.copyOfRange(START, cut, START.length)));
			assertEquals("cut " + cut, 10, pace.afterPlain(bytes('a')));
		}
	}

	@Test
	public void aFalseStartDoesNotHideTheMarker() {
		assertEquals(ReadPace.COMPRESS_START_MS, new ReadPace().afterPlain(
				bytes(0xFF, 0xFA, 0x56, 0xFF, 0xFA, 0x56, 0xFF, 0xF0)));
		assertEquals(ReadPace.COMPRESS_START_MS, new ReadPace().afterPlain(
				bytes(0xFF, 0xFF, 0xFA, 0x56, 0xFF, 0xF0)));
	}

	@Test
	public void otherOptionsAreNotTheMarker() {
		assertEquals(10, new ReadPace().afterPlain(bytes(0xFF, 0xFB, 0x56)));
		assertEquals(10, new ReadPace().afterPlain(bytes(0xFF, 0xFA, 0xC9, 0x56, 0xFF, 0xF0)));
	}

	@Test
	public void aCompressedReadForgetsAHalfMarker() {
		ReadPace pace = new ReadPace();
		pace.afterPlain(bytes(0xFF, 0xFA, 0x56, 0xFF));
		assertEquals(10, pace.afterCompressed());
		assertEquals(10, pace.afterPlain(bytes(0xF0)));
	}
}
