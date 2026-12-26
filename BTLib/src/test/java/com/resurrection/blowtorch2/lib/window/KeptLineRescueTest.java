package com.resurrection.blowtorch2.lib.window;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class KeptLineRescueTest {

	@Test
	public void wipeTogetherWithEnterStillSends() {
		KeptLineRescue r = new KeptLineRescue();
		r.wiped("n", 1000);
		assertEquals("n", r.take(1004));
		r.wiped("n", 1004);
		assertEquals("n", r.take(1000));
	}

	@Test
	public void playerClearingTheBarSendsBlank() {
		KeptLineRescue r = new KeptLineRescue();
		r.wiped("n", 1000);
		assertNull(r.take(1400));
	}

	@Test
	public void sendsOnlyOnceAndNotAfterNewText() {
		KeptLineRescue r = new KeptLineRescue();
		assertNull(r.take(1000));
		r.wiped("n", 1000);
		r.take(1001);
		assertNull(r.take(1002));
		r.wiped("n", 1000);
		r.forget();
		assertNull(r.take(1001));
	}
}
