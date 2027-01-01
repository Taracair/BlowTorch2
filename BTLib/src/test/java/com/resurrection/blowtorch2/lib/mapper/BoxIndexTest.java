package com.resurrection.blowtorch2.lib.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.Test;

public class BoxIndexTest {

	@Test
	public void touchingIsNotOverlapping() {
		BoxIndex index = new BoxIndex();
		index.add(0, 0, 128, 20);
		assertFalse(index.overlaps(128, 0, 200, 20));
		assertFalse(index.overlaps(0, 20, 128, 40));
		assertTrue(index.overlaps(127, 19, 200, 40));
		index.clear();
		assertFalse(index.overlaps(10, 10, 20, 20));
	}

	@Test
	public void answersAsComparingWithEveryBoxDoes() {
		Random r = new Random(12);
		for (int round = 0; round < 50; round++) {
			BoxIndex index = new BoxIndex();
			List<float[]> all = new ArrayList<float[]>();
			for (int i = 0; i < 200; i++) {
				float l = r.nextFloat() * 1600 - 300;
				float t = r.nextFloat() * 2400 - 300;
				float[] b = { l, t, l + r.nextFloat() * 300, t + r.nextFloat() * 40 };
				boolean expected = false;
				for (float[] o : all) {
					expected |= o[0] < b[2] && b[0] < o[2] && o[1] < b[3] && b[1] < o[3];
				}
				assertEquals(expected, index.overlaps(b[0], b[1], b[2], b[3]));
				index.add(b[0], b[1], b[2], b[3]);
				all.add(b);
			}
		}
	}
}
