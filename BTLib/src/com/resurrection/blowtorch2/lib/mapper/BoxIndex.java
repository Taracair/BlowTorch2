package com.resurrection.blowtorch2.lib.mapper;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Boxes already drawn this frame, sorted into squares so that asking whether a
 * new one is clear does not compare it with every other.
 */
final class BoxIndex {

	private static final float SQUARE = 128f;

	private static final class Square {
		float[] boxes = new float[16];
		int size;
	}

	private final Map<Long, Square> squares = new HashMap<Long, Square>();

	void clear() {
		squares.clear();
	}

	void add(final float left, final float top, final float right, final float bottom) {
		for (int x = square(left); x <= square(right); x++) {
			for (int y = square(top); y <= square(bottom); y++) {
				Square s = squares.get(key(x, y));
				if (s == null) {
					s = new Square();
					squares.put(key(x, y), s);
				}
				if (s.size + 4 > s.boxes.length) {
					s.boxes = Arrays.copyOf(s.boxes, s.boxes.length * 2);
				}
				s.boxes[s.size++] = left;
				s.boxes[s.size++] = top;
				s.boxes[s.size++] = right;
				s.boxes[s.size++] = bottom;
			}
		}
	}

	/** Same answer as {@code RectF.intersects} with any box added. Touching edges do not count. */
	boolean overlaps(final float left, final float top, final float right, final float bottom) {
		for (int x = square(left); x <= square(right); x++) {
			for (int y = square(top); y <= square(bottom); y++) {
				Square s = squares.get(key(x, y));
				if (s == null) {
					continue;
				}
				float[] b = s.boxes;
				for (int i = 0; i < s.size; i += 4) {
					if (b[i] < right && left < b[i + 2] && b[i + 1] < bottom && top < b[i + 3]) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private static int square(final float v) {
		return (int) Math.floor(v / SQUARE);
	}

	private static long key(final int x, final int y) {
		return ((long) x << 32) | (y & 0xffffffffL);
	}
}
