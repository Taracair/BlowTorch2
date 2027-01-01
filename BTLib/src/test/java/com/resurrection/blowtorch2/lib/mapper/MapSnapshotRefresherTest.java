package com.resurrection.blowtorch2.lib.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.Executor;

import org.junit.Test;

/** Issue #11: five quick rooms must not cost the UI thread five map loads. */
public class MapSnapshotRefresherTest {

	/** Runs what it was given only when told to. */
	private static final class Manual implements Executor {
		final LinkedList<Runnable> queue = new LinkedList<Runnable>();

		@Override
		public void execute(final Runnable r) {
			queue.add(r);
		}

		void runAll() {
			while (!queue.isEmpty()) {
				queue.removeFirst().run();
			}
		}
	}

	private final Manual background = new Manual();
	private final Manual ui = new Manual();
	private final List<String> applied = new ArrayList<String>();
	private int loads;
	private String serviceMap = "room 0";
	private String world = "a";
	private boolean loadFails;

	private final MapSnapshotRefresher<String> refresher = new MapSnapshotRefresher<String>(
			new MapSnapshotRefresher.Source<String>() {
				@Override
				public String load() {
					loads++;
					return loadFails ? null : serviceMap;
				}

				@Override
				public void apply(final String loaded) {
					applied.add(loaded);
				}

				@Override
				public String world() {
					return world;
				}
			}, background, ui);

	private void settle() {
		while (!background.queue.isEmpty() || !ui.queue.isEmpty()) {
			background.runAll();
			ui.runAll();
		}
	}

	@Test
	public void nothingIsLoadedOnTheCallingThread() {
		refresher.request();
		assertEquals(0, loads);
		settle();
		assertEquals(Arrays.asList("room 0"), applied);
	}

	@Test
	public void aBurstOfRoomsSharesLoadsAndEndsOnTheLastRoom() {
		for (int i = 1; i <= 5; i++) {
			serviceMap = "room " + i;
			refresher.request();
			if (i == 1) {
				background.runAll();
			}
		}
		settle();
		assertEquals(2, loads);
		assertEquals(Arrays.asList("room 1", "room 5"), applied);
	}

	@Test
	public void aLoadOlderThanASynchronousPullIsDroppedAndRepeated() {
		refresher.request();
		background.runAll();
		serviceMap = "edited";
		refresher.supersede();
		settle();
		assertEquals(Arrays.asList("edited"), applied);
	}

	@Test
	public void aMapOfTheWorldJustLeftIsNotShown() {
		refresher.request();
		background.runAll();
		world = "b";
		serviceMap = "b room";
		settle();
		assertEquals(Arrays.asList("b room"), applied);
	}

	@Test
	public void aFailedLoadDoesNotBlockTheNextOne() {
		loadFails = true;
		refresher.request();
		settle();
		assertTrue(applied.isEmpty());
		loadFails = false;
		refresher.request();
		settle();
		assertEquals(Arrays.asList("room 0"), applied);
	}

	@Test
	public void aClosedMapIsNotLoadedUnlessAConflictWaits() {
		assertFalse(MapSnapshotRefresher.hintNeedsSnapshot(false, true, false));
		assertTrue(MapSnapshotRefresher.hintNeedsSnapshot(false, true, true));
		assertTrue(MapSnapshotRefresher.hintNeedsSnapshot(true, true, false));
		assertTrue(MapSnapshotRefresher.hintNeedsSnapshot(false, false, false));
	}
}
