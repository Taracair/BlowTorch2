package com.resurrection.blowtorch2.lib.window;

import java.util.Locale;

/** How much of a packet's last character is still on its way. */
final class PacketTail {

	private PacketTail() {
	}

	/**
	 * Bytes at the end of {@code run} to hold for the next packet, or 0.
	 * {@code run} has to start on a character. UTF-8, GBK, GB2312, GB18030,
	 * Big5 and EUC-KR are known; any other charset holds nothing.
	 */
	static int incompleteLength(final byte[] run, final String encoding) {
		if (run == null || encoding == null) {
			return 0;
		}
		final String e = encoding.toUpperCase(Locale.US);
		if (e.equals("UTF-8") || e.equals("UTF8")) {
			return utf8(run);
		}
		if (e.equals("GB18030")) {
			return doubleByte(run, true);
		}
		if (e.equals("GBK") || e.equals("GB2312") || e.equals("EUC-CN")
				|| e.startsWith("BIG5") || e.equals("EUC-KR")
				|| e.endsWith("WINDOWS-936") || e.endsWith("WINDOWS-949")
				|| e.endsWith("WINDOWS-950")) {
			return doubleByte(run, false);
		}
		return 0;
	}

	/** Forward only: the second byte of a pair can look like a first byte. */
	private static int doubleByte(final byte[] run, final boolean fourByte) {
		int i = 0;
		while (i < run.length) {
			final int lead = run[i] & 0xFF;
			int size = 1;
			if (lead >= 0x81 && lead <= 0xFE) {
				if (i + 1 == run.length) {
					return 1;
				}
				final int second = run[i + 1] & 0xFF;
				if (second >= 0x40) {
					size = 2;
				} else if (fourByte && second >= 0x30 && second <= 0x39) {
					size = 4;
				}
			}
			if (i + size > run.length) {
				return run.length - i;
			}
			i += size;
		}
		return 0;
	}

	/**
	 * Bytes at the end of {@code buf} that form an incomplete UTF-8 sequence, or 0.
	 * Used so multi-byte glyphs (e.g. U+2588 █) are not decoded as � across packet boundaries.
	 */
	private static int utf8(final byte[] buf) {
		if (buf.length == 0) {
			return 0;
		}
		final int len = buf.length;
		int i = len - 1;
		if ((buf[i] & 0x80) == 0) {
			return 0; // trailing ASCII — complete
		}
		while (i > 0 && (buf[i] & 0xC0) == 0x80) {
			i--;
		}
		final int lead = buf[i] & 0xFF;
		final int expected;
		if ((lead & 0xE0) == 0xC0) {
			expected = 2;
		} else if ((lead & 0xF0) == 0xE0) {
			expected = 3;
		} else if ((lead & 0xF8) == 0xF0) {
			expected = 4;
		} else {
			return 0;
		}
		final int have = len - i;
		if (have > 0 && have < expected) {
			return have;
		}
		return 0;
	}
}
