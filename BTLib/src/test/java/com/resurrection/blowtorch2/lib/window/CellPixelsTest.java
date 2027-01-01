package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Advances are from the font files, at 45 px. */
public class CellPixelsTest {

	@Test
	public void chineseHasNoGapInAProportionalFace() {
		// Liberation Serif. Two cells were 86 px for a 45 px character.
		int cell = CellPixels.width(42.47f, 40.01f, 12.51f, 11.25f, 22.5f, 45f);
		assertEquals(23, cell);
	}

	@Test
	public void monospaceKeepsItsOwnAdvance() {
		// DejaVu Sans Mono.
		assertEquals(28, CellPixels.width(27.09f, 27.09f, 27.09f, 27.09f, 27.09f, 45f));
	}

	@Test
	public void wideDigitsStillFit() {
		// Roboto digits are wider than half a Chinese character.
		assertEquals(26, CellPixels.width(39.9f, 39.3f, 10.9f, 11.1f, 25.3f, 45f));
	}

	@Test
	public void condensedFaceIsNotWidened() {
		assertEquals(18, CellPixels.width(18f, 17f, 6f, 6f, 12f, 45f));
	}

	@Test
	public void neverZero() {
		assertEquals(1, CellPixels.width(0f, 0f, 0f, 0f, 0f, 0f));
	}

	@Test
	public void tellsTheTwoKindsApart() {
		assertTrue(CellPixels.proportional(5.6f, 1.7f));
		assertFalse(CellPixels.proportional(12.04f, 12.04f));
	}
}
