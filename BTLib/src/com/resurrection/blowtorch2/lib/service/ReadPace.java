package com.resurrection.blowtorch2.lib.service;

/**
 * How long {@link DataPumper} waits before its next read. What arrives
 * meanwhile goes out as one chunk.
 *
 * <p>Long after {@code IAC SB COMPRESS2 IAC SE}: the Connection thread has to
 * answer with {@code MESSAGE_COMPRESS} before the zlib bytes are read, and that
 * answer ends the wait. With no wait, an emulator failed to inflate the stream
 * (issue #11).
 */
final class ReadPace {

	static final int NORMAL_MS = 10;
	static final int COMPRESS_START_MS = 1000;

	private static final byte[] MARKER = {
		TC.IAC, TC.SB, TC.COMPRESS2, TC.IAC, TC.SE
	};

	/** Marker bytes matched so far; the marker may span reads. */
	private int mMatched;

	/** @param plain bytes that were not compressed on the wire. */
	int afterPlain(final byte[] plain) {
		boolean found = false;
		for (byte b : plain) {
			if (b == MARKER[mMatched]) {
				mMatched++;
				if (mMatched == MARKER.length) {
					found = true;
					mMatched = 0;
				}
			} else if (b == TC.SB && mMatched == 4) {
				mMatched = 2;
			} else {
				mMatched = b == TC.IAC ? 1 : 0;
			}
		}
		return found ? COMPRESS_START_MS : NORMAL_MS;
	}

	int afterCompressed() {
		mMatched = 0;
		return NORMAL_MS;
	}
}
