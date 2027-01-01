package com.resurrection.blowtorch2.lib.mapper;

import java.util.concurrent.Executor;

/**
 * Runs the map snapshot load off the UI thread, one at a time.
 * {@link #request}, {@link #supersede} and {@link Source#apply} belong to the UI thread.
 */
final class MapSnapshotRefresher<T> {

	interface Source<T> {
		/** Background thread. Null when there is nothing to apply. */
		T load();

		/** UI thread. */
		void apply(T loaded);

		/** UI thread. The world the snapshot is for; may be null. */
		String world();
	}

	private final Source<T> source;
	private final Executor background;
	private final Executor ui;
	private boolean running;
	private boolean again;
	private int generation;

	MapSnapshotRefresher(final Source<T> source, final Executor background, final Executor ui) {
		this.source = source;
		this.background = background;
		this.ui = ui;
	}

	/** True when a "map changed" hint needs the map itself. */
	static boolean hintNeedsSnapshot(final boolean visible, final boolean visibilityRestored,
			final boolean conflictPending) {
		// The conflict question is asked over a closed map too, and a deferred
		// restore may still open it.
		return visible || conflictPending || !visibilityRestored;
	}

	/** Load and apply. Requests made during a load share one further load. */
	void request() {
		if (running) {
			again = true;
			return;
		}
		running = true;
		again = false;
		final int startedAt = generation;
		final String world = source.world();
		background.execute(new Runnable() {
			@Override
			public void run() {
				T loaded = null;
				try {
					loaded = source.load();
				} finally {
					final T result = loaded;
					ui.execute(new Runnable() {
						@Override
						public void run() {
							finish(result, startedAt, world);
						}
					});
				}
			}
		});
	}

	/** A synchronous pull is about to apply: a load already running is older. */
	void supersede() {
		generation++;
	}

	private void finish(final T loaded, final int startedAt, final String world) {
		running = false;
		String now = source.world();
		boolean stale = startedAt != generation
				|| (world == null ? now != null : !world.equals(now));
		try {
			if (!stale && loaded != null) {
				source.apply(loaded);
			}
		} finally {
			if (stale || again) {
				request();
			}
		}
	}
}
