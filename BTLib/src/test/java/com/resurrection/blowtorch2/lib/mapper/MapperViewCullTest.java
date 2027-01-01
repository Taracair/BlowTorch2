package com.resurrection.blowtorch2.lib.mapper;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** What the map may skip drawing in a 700 x 500 view with 50 px of reach. */
public class MapperViewCullTest {

	private static boolean out(final float x1, final float y1, final float x2, final float y2) {
		return MapperView.isOutOfView(x1, y1, x2, y2, 50f, 700, 500);
	}

	@Test
	public void whatIsOnScreenIsDrawn() {
		assertFalse(out(100, 100, 150, 150));
		assertFalse(out(-30, -30, 20, 20));
		assertFalse(out(690, 490, 740, 540));
	}

	@Test
	public void aLinkCrossingTheViewIsDrawnThoughBothRoomsAreOutside() {
		assertFalse(out(-900, 250, 1600, 250));
		assertFalse(out(1600, 250, -900, 250));
		assertFalse(out(350, 2000, 350, -2000));
	}

	@Test
	public void justOutsideIsStillDrawnForWhatHangsOffIt() {
		assertFalse(out(-90, 100, -40, 150));
		assertFalse(out(740, 100, 790, 150));
	}

	@Test
	public void farOutsideIsSkippedOnEverySide() {
		assertTrue(out(-200, 100, -150, 150));
		assertTrue(out(800, 100, 850, 150));
		assertTrue(out(100, -200, 150, -150));
		assertTrue(out(100, 600, 150, 650));
		assertTrue(out(150, 650, 100, 600));
	}
}
