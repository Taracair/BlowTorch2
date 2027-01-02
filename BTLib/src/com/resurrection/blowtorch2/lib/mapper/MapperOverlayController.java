package com.resurrection.blowtorch2.lib.mapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.resurrection.blowtorch2.lib.R;
import com.resurrection.blowtorch2.lib.window.MainWindow;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Attaches the mapper overlay to {@link MainWindow}'s {@code window_container}
 * (below {@code gameplay_chrome_overlay} so ⋮ stays tappable).
 */
public class MapperOverlayController
		implements MapperUiBridge, MapperController.Listener {

	public interface Host {
		MainWindow getMainWindow();
		/** Host name of the active MUD connection (for per-world map lists). */
		String getConnectionHost();
		String getRecentBufferText(int maxLines);
		void sendMapperPath(List<String> commands);
		/** Insert text into the input bar without sending (e.g. path speedwalk). */
		void insertMapperText(String text);
		/** Pull live map JSON from the :stellar Connection (may be empty). */
		String fetchMapperSnapshotJson();
		/** Run a `.map …` subcommand in the service process (e.g. "record toggle"). */
		void runMapCommand(String args);
	}

	private final Host host;
	private MapperController controller;
	private View overlayRoot;
	private MapperView mapperView;
	private TextView titleView;
	private LinearLayout toolbar;
	private HorizontalScrollView toolbarScroll;
	private TextView toolbarHintLeft;
	private TextView toolbarHintRight;
	private View resizeHandle;
	private View dragHandle;
	private TextView modeFloatBtn;
	private TextView modeFullBtn;
	private TextView modeBrowseBtn;
	private TextView modeEditBtn;
	private MudMap snapshotMap;
	/** Move-effects table from last service snapshot (UI process has no live controller). */
	private String snapshotMoveEffects = "";
	private boolean snapshotRecording;
	/** Bottom tool chrome (radials + Browse/Edit + Float/Full). */
	private View bottomChrome;
	private TextView chromeToggleBtn;
	private boolean chromeVisible = true;
	private View titleBar;
	/** Title bar and resize handle hidden. Window fill and opacity stay. */
	private boolean minimal;
	private boolean minimalRestored;
	/**
	 * Same as ChromeController.LEGACY_INPUT_BAR_ID. MainWindow.assignLegacyChromeIds
	 * remaps {@code R.id.inputbar} to this value, so ABOVE must use id 10 — not
	 * {@code R.id.inputbar} — or the first Full switch leaves bottom chrome under
	 * the input bar.
	 */
	private static final int LEGACY_INPUT_BAR_ID = 10;
	private boolean snapshotFollow = true;
	private int snapshotOpacity = 85;
	private String snapshotToolbar = MapperController.DEFAULT_TOOLBAR;
	private boolean attached;
	private boolean visible;
	private boolean fullscreen;
	private int floatWidth;
	private int floatHeight;
	private int floatX;
	private int floatY;
	/** Last frame written onto overlayRoot. Cleared when that view is replaced. */
	private MapperOverlayGeometry appliedGeometry;
	/** True while OnMapperGeometry is running, so the script cannot re-enter it. */
	private boolean geometryHook;
	/** Last map-holder rules written. Cleared with the overlay view. */
	private MapperMapHolderAnchors appliedMapHolderAnchors;
	private String selectedTileId;
	/** When true: tap FROM tile, then TO tile → pick walk verb to link/unlink. */
	private boolean linkEditMode;
	private String linkFromTileId;
	/** When true: tap empty cell to place tiles; long-press places + sets here. */
	private boolean drawEditMode;
	/** Spread layout for arrows (true) vs packed neighbors (false). */
	private boolean pathsLayout = true;
	/** Exit command labels on arrows (both layouts). */
	private boolean showLinkLabels = true;
	/**
	 * One-shot per overlay open for the first-map intro dialog.
	 * Until onboarding is marked done (prefs), each open shows it again.
	 */
	private boolean mapperIntroShownThisOpen = false;
	/** Sticky one-line status under the title breadcrumb. */
	private String stickyStatus = "";
	private final android.os.Handler stickyHandler = new android.os.Handler(
			android.os.Looper.getMainLooper());
	private final Runnable clearStickyRunnable = new Runnable() {
		@Override
		public void run() {
			stickyStatus = "";
			refreshTitleOnly();
		}
	};

	private static final String PREFS_MAPPER_ONBOARDING = "MAPPER_ONBOARDING";
	private static final String PREF_MAPPER_ONBOARDING_DONE = "done";
	private static final String MAPPER_ISSUES_URL =
			"https://github.com/Taracair/BlowTorch2/issues";
	/**
	 * Session Browse/Edit flag. UI process often has no live MapperController
	 * (service owns it) — keep local copy and sync via {@code .map mode} + snapshot.
	 */
	private boolean sessionEditMode;
	/** Mirrors service {@code mapper_accept_one_way_specials} for Edit radial label. */
	private boolean sessionAcceptOneWaySpecials;
	/** Mirrors service GMCP Room sync / grow flags for More radial labels. */
	private boolean snapshotUseGmcp;
	private boolean snapshotGmcpGrow = true;
	private boolean snapshotEchoWindow = true;
	private boolean snapshotTextCapture;
	private String snapshotGmcpPolicy = MapperController.GMCP_POLICY_SYNC;
	/** Avoid re-showing the same pending GMCP conflict dialog. */
	private String lastShownGmcpConflictKey;

	public MapperOverlayController(Host host) {
		this.host = host;
	}

	public void bind(MapperController controller) {
		if (this.controller != null) {
			this.controller.removeListener(this);
			if (this.controller.getUiBridge() == this) {
				this.controller.setUiBridge(null);
			}
		}
		this.controller = controller;
		if (controller != null) {
			controller.addListener(this);
			controller.setUiBridge(this);
			fullscreen = !controller.isPreferFloat();
			applyOpacity();
			refreshFromController();
		}
	}

	public MapperController getController() {
		return controller;
	}

	public boolean isVisible() {
		return visible;
	}

	public void toggle() {
		if (visible) {
			close();
		} else {
			open();
		}
	}

	/**
	 * Whether the map was on screen when the client was last used. Kept in the
	 * UI process rather than the connection settings: it is a preference about
	 * this screen, and the connection is not up yet when it has to be answered.
	 */
	private static final String UI_PREFS = "MAPPER_UI";
	private static final String KEY_OPEN = "open";
	private boolean visibilityRestored;

	/**
	 * Per-world visibility key from the host, not the map name. The name arrives
	 * only after a snapshot (too late for restore while shut) and changes on
	 * rename/adopt. {@code @} separates these from leftover name-keyed entries;
	 * those are not migrated.
	 */
	private String visibilityKeyForWorld() {
		String mudHost = host != null ? host.getConnectionHost() : null;
		if (mudHost == null || mudHost.trim().length() == 0) {
			return null;
		}
		return KEY_OPEN + "_@" + mudHost.trim();
	}

	/**
	 * Save where the floating map is and how big it is, for this world.
	 *
	 * <p>None of this was saved anywhere, so every launch put the map back at
	 * 12dp/48dp and 280x320dp however you had arranged it. Per world for the
	 * same reason the open flag is: a drawer-sized map on one MUD and a big one
	 * on another is a reasonable thing to want.
	 */
	private void rememberFloatGeometry() {
		MainWindow activity = host != null ? host.getMainWindow() : null;
		String key = visibilityKeyForWorld();
		// Closing a map that was never opened: nothing was placed, nothing to keep.
		if (activity == null || key == null || fullscreen
				|| floatWidth <= 0 || floatHeight <= 0) {
			return;
		}
		activity.getSharedPreferences(UI_PREFS, 0).edit()
				.putInt(key + "_x", floatX)
				.putInt(key + "_y", floatY)
				.putInt(key + "_w", floatWidth)
				.putInt(key + "_h", floatHeight)
				.apply();
	}

	/** True once geometry has been read back, so it is only restored once. */
	private boolean floatGeometryRestored;

	/** Put the floating map back where it was left on this world. */
	private void restoreFloatGeometry() {
		if (floatGeometryRestored) {
			return;
		}
		MainWindow activity = host != null ? host.getMainWindow() : null;
		String key = visibilityKeyForWorld();
		if (activity == null || key == null) {
			// No host yet; try again rather than settling for the defaults.
			return;
		}
		floatGeometryRestored = true;
		restoreMinimal();
		android.content.SharedPreferences p = activity.getSharedPreferences(UI_PREFS, 0);
		int w = p.getInt(key + "_w", 0);
		int h = p.getInt(key + "_h", 0);
		if (w <= 0 || h <= 0) {
			return;
		}
		floatX = p.getInt(key + "_x", floatX);
		floatY = p.getInt(key + "_y", floatY);
		floatWidth = w;
		floatHeight = h;
		applyLayoutMode();
	}

	private void rememberMinimal() {
		MainWindow activity = host != null ? host.getMainWindow() : null;
		String key = visibilityKeyForWorld();
		if (activity == null || key == null) {
			return;
		}
		activity.getSharedPreferences(UI_PREFS, 0).edit()
				.putBoolean(key + "_min", minimal)
				.apply();
	}

	/** Title bar and resize handle, for this world. The window fill is left alone. */
	private void restoreMinimal() {
		if (minimalRestored) {
			return;
		}
		MainWindow activity = host != null ? host.getMainWindow() : null;
		String key = visibilityKeyForWorld();
		if (activity == null || key == null) {
			return;
		}
		minimalRestored = true;
		minimal = activity.getSharedPreferences(UI_PREFS, 0).getBoolean(key + "_min", false);
	}

	private void setMinimal(final boolean on) {
		if (minimal == on) {
			applyWindowChrome();
			return;
		}
		minimal = on;
		if (!on) {
			chromeVisible = true;
		}
		rememberMinimal();
		applyLayoutMode();
		MainWindow activity = host != null ? host.getMainWindow() : null;
		if (activity == null) {
			return;
		}
		boolean full = fullscreen;
		Toast.makeText(activity,
				on ? (full
						? "Minimal. Two-finger tap brings the title and tools back."
						: "Minimal. Two-finger tap brings the bars and handle back.")
						: (full ? "Title and tools back." : "Bars and handle back."),
				on ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
	}

	private void rememberVisibility(boolean open) {
		MainWindow activity = host != null ? host.getMainWindow() : null;
		String key = visibilityKeyForWorld();
		if (activity == null || key == null) {
			return;
		}
		activity.getSharedPreferences(UI_PREFS, 0).edit()
				.putBoolean(key, open).apply();
	}

	/**
	 * Put the map back on screen if that is how it was left. Closing it was
	 * never meant to be a per-session decision the player has to make again
	 * every time they connect.
	 */
	public void restoreVisibility() {
		if (visibilityRestored || visible) {
			return;
		}
		MainWindow activity = host != null ? host.getMainWindow() : null;
		if (activity == null) {
			return;
		}
		String key = visibilityKeyForWorld();
		if (key == null) {
			// No host on the intent yet. Leave the one-shot flag unset so this
			// runs again rather than deciding the map should stay shut.
			return;
		}
		visibilityRestored = true;
		if (activity.getSharedPreferences(UI_PREFS, 0).getBoolean(key, false)) {
			open();
		}
	}

	public void open() {
		ensureAttached();
		if (overlayRoot == null) {
			return;
		}
		final boolean justOpened = !visible;
		visible = true;
		visibilityRestored = true;
		rememberVisibility(true);
		if (justOpened) {
			mapperIntroShownThisOpen = false;
		}
		overlayRoot.setVisibility(View.VISIBLE);
		applyLayoutMode();
		pullSnapshotFromService();
		refreshFromController();
		bringUnderChrome();
		// After layout — AlertDialog during the same frame as attach can fail to
		// appear on some devices (Samsung); also re-check after snapshot settle.
		if (!mapperIntroShownThisOpen) {
			overlayRoot.post(new Runnable() {
				@Override
				public void run() {
					maybeShowMapperIntro();
				}
			});
		}
	}

	public void close() {
		visible = false;
		visibilityRestored = true;
		rememberFloatGeometry();
		rememberVisibility(false);
		stickyHandler.removeCallbacks(clearStickyRunnable);
		stickyStatus = "";
		if (mapperView != null) {
			mapperView.clearPathHighlight();
		}
		if (overlayRoot != null) {
			overlayRoot.setVisibility(View.GONE);
		}
	}

	public void setFullscreen(boolean fullscreen) {
		this.fullscreen = fullscreen;
		if (controller != null) {
			controller.setPreferFloat(!fullscreen);
		} else {
			host.runMapCommand(fullscreen ? "mode fullscreen" : "mode float");
		}
		applyLayoutMode();
		updateDisplayModeToggleUi();
	}

	private void ensureAttached() {
		if (attached && overlayRoot != null && overlayRoot.getParent() != null) {
			return;
		}
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		RelativeLayout container = (RelativeLayout) activity.findViewById(R.id.window_container);
		if (container == null) {
			return;
		}
		if (overlayRoot != null && overlayRoot.getParent() instanceof ViewGroup) {
			((ViewGroup) overlayRoot.getParent()).removeView(overlayRoot);
		}
		LayoutInflater inflater = LayoutInflater.from(activity);
		overlayRoot = inflater.inflate(R.layout.mapper_overlay, container, false);
		// This view is added MATCH_PARENT below. A signature from the previous
		// view would skip the real frame.
		appliedGeometry = null;
		appliedMapHolderAnchors = null;
		mapperView = (MapperView) overlayRoot.findViewById(R.id.mapper_view);
		shownGameFloor = null;
		titleView = (TextView) overlayRoot.findViewById(R.id.mapper_title);
		toolbar = (LinearLayout) overlayRoot.findViewById(R.id.mapper_toolbar);
		toolbarScroll = (HorizontalScrollView) overlayRoot.findViewById(R.id.mapper_toolbar_scroll);
		toolbarHintLeft = (TextView) overlayRoot.findViewById(R.id.mapper_toolbar_hint_left);
		toolbarHintRight = (TextView) overlayRoot.findViewById(R.id.mapper_toolbar_hint_right);
		wireToolbarScrollHints();
		resizeHandle = overlayRoot.findViewById(R.id.mapper_resize_handle);
		titleBar = overlayRoot.findViewById(R.id.mapper_title_bar);
		dragHandle = overlayRoot.findViewById(R.id.mapper_drag_handle);
		modeFloatBtn = (TextView) overlayRoot.findViewById(R.id.mapper_mode_float);
		modeFullBtn = (TextView) overlayRoot.findViewById(R.id.mapper_mode_full);
		modeBrowseBtn = (TextView) overlayRoot.findViewById(R.id.mapper_mode_browse);
		modeEditBtn = (TextView) overlayRoot.findViewById(R.id.mapper_mode_edit);
		ImageButton closeBtn = (ImageButton) overlayRoot.findViewById(R.id.mapper_close_btn);

		float density = activity.getResources().getDisplayMetrics().density;
		floatWidth = (int) (280 * density);
		floatHeight = (int) (320 * density);
		floatX = (int) (12 * density);
		floatY = (int) (48 * density);
		// Defaults first, then whatever this world had saved wins. The overlay is
		// attached more than once in a session, and this block runs every time,
		// so restoring only on the first attach meant the defaults simply
		// overwrote the saved position again afterwards.
		floatGeometryRestored = false;
		minimalRestored = false;
		restoreFloatGeometry();

		if (controller != null) {
			fullscreen = !controller.isPreferFloat();
		}

		closeBtn.setContentDescription("Close map");
		closeBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				close();
			}
		});
		if (modeFloatBtn != null) {
			modeFloatBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setFullscreen(false);
				}
			});
		}
		if (modeFullBtn != null) {
			modeFullBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setFullscreen(true);
				}
			});
		}
		updateDisplayModeToggleUi();
		if (modeBrowseBtn != null) {
			modeBrowseBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setEditModeFromUi(false);
				}
			});
		}
		if (modeEditBtn != null) {
			modeEditBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setEditModeFromUi(true);
				}
			});
		}
		updateEditModeToggleUi();
		wireCategoryChips();
		bottomChrome = overlayRoot.findViewById(R.id.mapper_bottom_chrome);
		chromeToggleBtn = (TextView) overlayRoot.findViewById(R.id.mapper_chrome_toggle);
		if (chromeToggleBtn != null) {
			chromeToggleBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setChromeVisible(!chromeVisible);
				}
			});
		}
		applyChromeVisibility();
		if (titleView != null) {
			titleView.setOnLongClickListener(new View.OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					openFloorsRadial();
					return true;
				}
			});
		}

		mapperView.setTileInteractionListener(new MapperView.TileInteractionListener() {
			@Override
			public void onTileTap(MapTile tile) {
				selectedTileId = tile.getId();
				if (linkEditMode) {
					onLinkEditTap(tile);
					return;
				}
				String title = tile.getTitle() != null && tile.getTitle().length() > 0
						? tile.getTitle() : shortTileLabel(tile);
				setStickyStatus("Selected: " + title);
				if (mapperView != null) {
					mapperView.setSelectedTileId(selectedTileId);
				}
				refreshTitleOnly();
			}

			@Override
			public void onTileLongPress(MapTile tile) {
				selectedTileId = tile.getId();
				showTileContext(tile);
			}

			@Override
			public void onTileDoubleTap(MapTile tile) {
				if (tile == null) {
					return;
				}
				selectedTileId = tile.getId();
				if (linkEditMode) {
					onLinkEditTap(tile);
					return;
				}
				// Browse: select only — avoids accidental Set Here.
				if (!isControllerEditMode()) {
					setStickyStatus("Selected (Edit mode to Set Here)");
					if (mapperView != null) {
						mapperView.setSelectedTileId(selectedTileId);
					}
					refreshTitleOnly();
					return;
				}
				runSetHere(tile.getId());
			}

			@Override
			public void onEmptyTap(int gridX, int gridY) {
				if (drawEditMode) {
					placeTileAt(gridX, gridY, false);
				}
			}

			@Override
			public void onEmptyLongPress(int gridX, int gridY) {
				if (drawEditMode) {
					placeTileAt(gridX, gridY, true);
				} else if (isControllerEditMode()) {
					Toast.makeText(host.getMainWindow(),
							"Turn on Draw (Edit → Draw) to place tiles here",
							Toast.LENGTH_SHORT).show();
				}
			}

			@Override
			public void onTileDragEnd(MapTile tile, int gridX, int gridY) {
				if (tile == null) {
					return;
				}
				if (!isControllerEditMode()) {
					showTileContext(tile);
					return;
				}
				if (tile.getGridX() == gridX && tile.getGridY() == gridY) {
					showTileContext(tile);
					return;
				}
				runMoveTile(tile.getId(), gridX, gridY);
			}

			@Override
			public void onLinkCommandsTap(MapTile from, MapTile to, List<String> commands) {
				showLinkCommandsPopup(from, to, commands);
			}

			@Override
			public void onInterLevelExitTap(MapTile from, MapExit exit, MapTile dest) {
				if (exit != null && exit.getTargetMap() != null
						&& exit.getTargetMap().trim().length() > 0) {
					if (snapshotMap != null && snapshotMap.isReadOnly()) {
						host.runMapCommand("game room " + exit.getToId());
						Toast.makeText(host.getMainWindow(), "→ " + exit.getTargetMap().trim(),
								Toast.LENGTH_SHORT).show();
						return;
					}
					openLinkedMapVisual(exit.getTargetMap().trim(), exit.getCommand());
					return;
				}
				jumpToInterLevelDest(dest);
			}

			@Override
			public void onTwoFingerTap() {
				if (minimal) {
					setMinimal(false);
				}
			}
		});

		wireDragResize();
		if (mapperView != null) {
			mapperView.setTileDragEnabled(isControllerEditMode());
			mapperView.setPathsLayout(pathsLayout);
			mapperView.setShowLinkLabels(showLinkLabels);
		}
		rebuildToolbar();
		applyOpacity();

		RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(
				RelativeLayout.LayoutParams.MATCH_PARENT,
				RelativeLayout.LayoutParams.MATCH_PARENT);
		lp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
		lp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
		View inputbar = findGameplayInputBar(container);
		if (inputbar != null && inputbar.getId() != View.NO_ID) {
			lp.addRule(RelativeLayout.ABOVE, inputbar.getId());
		}
		// addView replaces the params restoreFloatGeometry just wrote.
		appliedGeometry = null;
		container.addView(overlayRoot, lp);
		overlayRoot.setVisibility(View.GONE);
		attached = true;
		bringUnderChrome();
	}

	/**
	 * Resolve the gameplay input bar after {@code assignLegacyChromeIds} remaps
	 * {@code R.id.inputbar} → legacy id 10.
	 */
	private View findGameplayInputBar(ViewGroup container) {
		if (container == null) {
			MainWindow activity = host.getMainWindow();
			if (activity == null) {
				return null;
			}
			container = (ViewGroup) activity.findViewById(R.id.window_container);
		}
		if (container == null) {
			return null;
		}
		View inputbar = container.findViewById(LEGACY_INPUT_BAR_ID);
		if (inputbar == null) {
			inputbar = container.findViewById(R.id.inputbar);
		}
		return inputbar;
	}

	private void bringUnderChrome() {
		if (overlayRoot != null) {
			overlayRoot.bringToFront();
			View titleBar = overlayRoot.findViewById(R.id.mapper_title_bar);
			if (bottomChrome != null) {
				bottomChrome.bringToFront();
			}
			if (titleBar != null) {
				titleBar.bringToFront();
			}
		}
		MainWindow activity = host.getMainWindow();
		if (activity != null) {
			View chrome = activity.findViewById(R.id.gameplay_chrome_overlay);
			if (chrome != null) {
				chrome.bringToFront();
			}
		}
	}

	private void applyLayoutMode() {
		if (overlayRoot == null) {
			return;
		}
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		float density = activity.getResources().getDisplayMetrics().density;
		View inputbar = findGameplayInputBar(null);
		boolean constrainAbove = fullscreen && inputbar != null
				&& inputbar.getId() != View.NO_ID;
		int aboveId = constrainAbove ? inputbar.getId() : 0;
		MapperOverlayGeometry next = MapperOverlayGeometry.capture(
				fullscreen, floatX, floatY, floatWidth, floatHeight, density,
				constrainAbove, aboveId);
		next = adjustFromScript(activity, next, density, constrainAbove, aboveId);
		applyWindowChrome();
		bringUnderChrome();
		updateDisplayModeToggleUi();
		if (next.sameAs(appliedGeometry)) {
			return;
		}
		appliedGeometry = next;
		// Fresh params — mutating removeRule/addRule across Float↔Full left ABOVE
		// stale/wrong on the first Full switch (bottom Browse/Edit + Float/Full hidden).
		RelativeLayout.LayoutParams lp;
		if (next.fullscreen) {
			lp = new RelativeLayout.LayoutParams(
					RelativeLayout.LayoutParams.MATCH_PARENT,
					RelativeLayout.LayoutParams.MATCH_PARENT);
			lp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
			lp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
			lp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
			if (next.constrainAbove) {
				lp.addRule(RelativeLayout.ABOVE, next.aboveViewId);
			}
		} else {
			lp = new RelativeLayout.LayoutParams(next.width, next.height);
			lp.leftMargin = next.x;
			lp.topMargin = next.y;
		}
		// Fullscreen padding keeps MATCH_PARENT off the input chrome.
		overlayRoot.setPadding(next.padLeft, next.padTop, next.padRight, next.padBottom);
		overlayRoot.setLayoutParams(lp);
		overlayRoot.requestLayout();
		notifyGeometryDid(next);
	}

	/**
	 * A window script may replace a float frame before it is written.
	 * Fullscreen stays match-parent; a return value there is ignored.
	 */
	private MapperOverlayGeometry adjustFromScript(MainWindow activity, MapperOverlayGeometry next,
			float density, boolean constrainAbove, int aboveId) {
		if (geometryHook || activity == null || overlayRoot.getParent() == null
				|| next.sameAs(appliedGeometry)) {
			return next;
		}
		geometryHook = true;
		try {
			String answer = activity.windowBroadcastResult("OnMapperGeometry",
					MapperGeometryEvent.message("will", next.fullscreen,
							next.x, next.y, next.width, next.height));
			if (next.fullscreen) {
				return next;
			}
			int[] adj = MapperGeometryEvent.floatAdjustment(answer);
			if (adj == null) {
				return next;
			}
			floatX = adj[0];
			floatY = adj[1];
			floatWidth = adj[2];
			floatHeight = adj[3];
			return MapperOverlayGeometry.capture(false, floatX, floatY, floatWidth, floatHeight,
					density, constrainAbove, aboveId);
		} finally {
			geometryHook = false;
		}
	}

	private void notifyGeometryDid(MapperOverlayGeometry written) {
		if (geometryHook || host == null || overlayRoot == null || overlayRoot.getParent() == null) {
			return;
		}
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		geometryHook = true;
		try {
			activity.windowBroadcastResult("OnMapperGeometry",
					MapperGeometryEvent.message("did", written.fullscreen,
							written.x, written.y, written.width, written.height));
		} finally {
			geometryHook = false;
		}
	}

	/** Title, tools bar, and corner handle. Opacity and the fill stay. */
	private void applyWindowChrome() {
		if (titleBar != null) {
			titleBar.setVisibility(minimal ? View.GONE : View.VISIBLE);
		}
		if (resizeHandle != null) {
			boolean show = !fullscreen && !minimal;
			resizeHandle.setVisibility(show ? View.VISIBLE : View.GONE);
			if (show) {
				resizeHandle.bringToFront();
			}
		}
		applyChromeVisibility();
	}

	private void updateDisplayModeToggleUi() {
		final int active = 0xFFE8C547;
		final int inactive = 0xFF888888;
		final int activeBg = 0x33000000;
		final int clearBg = 0x00000000;
		if (modeFloatBtn != null) {
			modeFloatBtn.setTextColor(fullscreen ? inactive : active);
			modeFloatBtn.setBackgroundColor(fullscreen ? clearBg : activeBg);
			modeFloatBtn.getPaint().setFakeBoldText(!fullscreen);
			modeFloatBtn.invalidate();
		}
		if (modeFullBtn != null) {
			modeFullBtn.setTextColor(fullscreen ? active : inactive);
			modeFullBtn.setBackgroundColor(fullscreen ? activeBg : clearBg);
			modeFullBtn.getPaint().setFakeBoldText(fullscreen);
			modeFullBtn.invalidate();
		}
	}

	private void applyOpacity() {
		if (overlayRoot == null) {
			return;
		}
		int pct = controller != null ? controller.getOpacity() : snapshotOpacity;
		overlayRoot.setAlpha(Math.max(40, Math.min(100, pct)) / 100f);
	}

	private void wireDragResize() {
		if (dragHandle != null) {
			dragHandle.setOnTouchListener(new View.OnTouchListener() {
				float lastX;
				float lastY;
				@Override
				public boolean onTouch(View v, MotionEvent event) {
					if (fullscreen) {
						return false;
					}
					switch (event.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						lastX = event.getRawX();
						lastY = event.getRawY();
						return true;
					case MotionEvent.ACTION_MOVE:
						floatX += (int) (event.getRawX() - lastX);
						floatY += (int) (event.getRawY() - lastY);
						lastX = event.getRawX();
						lastY = event.getRawY();
						applyLayoutMode();
						return true;
					case MotionEvent.ACTION_UP:
					case MotionEvent.ACTION_CANCEL:
						// On release, not on every move: this writes to disk.
						rememberFloatGeometry();
						return true;
					default:
						return false;
					}
				}
			});
		}
		if (resizeHandle != null) {
			resizeHandle.setOnTouchListener(new View.OnTouchListener() {
				float lastX;
				float lastY;
				@Override
				public boolean onTouch(View v, MotionEvent event) {
					if (fullscreen) {
						return false;
					}
					switch (event.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						lastX = event.getRawX();
						lastY = event.getRawY();
						return true;
					case MotionEvent.ACTION_MOVE:
						float density = host.getMainWindow().getResources()
								.getDisplayMetrics().density;
						floatWidth = Math.max((int) (180 * density),
								floatWidth + (int) (event.getRawX() - lastX));
						floatHeight = Math.max((int) (200 * density),
								floatHeight + (int) (event.getRawY() - lastY));
						lastX = event.getRawX();
						lastY = event.getRawY();
						applyLayoutMode();
						return true;
					case MotionEvent.ACTION_UP:
					case MotionEvent.ACTION_CANCEL:
						rememberFloatGeometry();
						return true;
					default:
						return false;
					}
				}
			});
		}
	}

	private void wireToolbarScrollHints() {
		if (toolbarScroll == null) {
			return;
		}
		toolbarScroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
			@Override
			public void onScrollChange(View v, int scrollX, int scrollY,
					int oldScrollX, int oldScrollY) {
				updateToolbarScrollHints();
			}
		});
		if (toolbarHintLeft != null) {
			toolbarHintLeft.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (toolbarScroll != null) {
						toolbarScroll.smoothScrollBy(
								-(int) (80 * host.getMainWindow().getResources()
										.getDisplayMetrics().density), 0);
					}
				}
			});
		}
		if (toolbarHintRight != null) {
			toolbarHintRight.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (toolbarScroll != null) {
						toolbarScroll.smoothScrollBy(
								(int) (80 * host.getMainWindow().getResources()
										.getDisplayMetrics().density), 0);
					}
				}
			});
		}
	}

	private void scheduleToolbarScrollHintUpdate() {
		if (toolbarScroll == null) {
			return;
		}
		toolbarScroll.post(new Runnable() {
			@Override
			public void run() {
				updateToolbarScrollHints();
			}
		});
		toolbarScroll.getViewTreeObserver().addOnGlobalLayoutListener(
				new ViewTreeObserver.OnGlobalLayoutListener() {
					@Override
					public void onGlobalLayout() {
						toolbarScroll.getViewTreeObserver()
								.removeOnGlobalLayoutListener(this);
						updateToolbarScrollHints();
					}
				});
	}

	private void updateToolbarScrollHints() {
		if (toolbarScroll == null || toolbar == null) {
			return;
		}
		int scrollX = toolbarScroll.getScrollX();
		int viewW = toolbarScroll.getWidth();
		int contentW = toolbar.getWidth();
		boolean canScroll = contentW > viewW + 2;
		boolean moreLeft = canScroll && scrollX > 2;
		boolean moreRight = canScroll && scrollX + viewW < contentW - 2;
		if (toolbarHintLeft != null) {
			toolbarHintLeft.setVisibility(moreLeft ? View.VISIBLE : View.GONE);
		}
		if (toolbarHintRight != null) {
			// Always show › when there is overflow to the right, or a static
			// cue when content is wider than the strip at scroll start.
			toolbarHintRight.setVisibility(moreRight || (canScroll && !moreLeft)
					? View.VISIBLE : View.GONE);
		}
	}

	private Button makeToolbarButton(MainWindow activity, float density, String label) {
		Button b = new Button(activity);
		b.setText(label);
		b.setTextSize(12f);
		b.setAllCaps(false);
		b.setMinHeight(0);
		b.setMinWidth(0);
		b.setPadding((int) (8 * density), (int) (4 * density),
				(int) (8 * density), (int) (4 * density));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				(int) (36 * density));
		lp.rightMargin = (int) (4 * density);
		b.setLayoutParams(lp);
		return b;
	}

	private static String actionLabel(String action, boolean recording) {
		String a = action.toLowerCase(Locale.US);
		if ("rec".equals(a) || "record".equals(a)) {
			return recording ? "Stop" : "Record";
		}
		if ("follow".equals(a)) {
			return "Follow";
		}
		if ("l-".equals(a) || "level-".equals(a) || "prev".equals(a)) {
			return "L-";
		}
		if ("l+".equals(a) || "level+".equals(a) || "next".equals(a)) {
			return "L+";
		}
		if ("find".equals(a) || "search".equals(a)) {
			return "Find";
		}
		if ("undo".equals(a)) {
			return "Undo";
		}
		if ("center".equals(a)) {
			return "Center";
		}
		if ("close".equals(a)) {
			return "Close";
		}
		if ("capture".equals(a)) {
			return "Capture";
		}
		if ("links".equals(a) || "link".equals(a)) {
			return "Links";
		}
		if ("save".equals(a) || "export".equals(a)) {
			return "Save";
		}
		return action;
	}

	private void runToolbarAction(String action) {
		String a = action.toLowerCase(Locale.US);
		if ("links".equals(a) || "link".equals(a)) {
			toggleLinkEditMode();
			return;
		}
		if ("save".equals(a) || "export".equals(a)) {
			if (controller != null) {
				toastStatus(controller.save());
			} else {
				host.runMapCommand("save");
			}
			return;
		}
		if (controller == null) {
			if ("rec".equals(a) || "record".equals(a)) {
				if (!requireEditModeToast()) {
					return;
				}
				boolean on = snapshotRecording;
				host.runMapCommand(on ? "record off" : "record on");
			} else if ("follow".equals(a)) {
				host.runMapCommand("follow toggle");
			} else if ("l-".equals(a) || "level-".equals(a) || "prev".equals(a)) {
				host.runMapCommand("level prev");
			} else if ("l+".equals(a) || "level+".equals(a) || "next".equals(a)) {
				host.runMapCommand("level next");
			} else if ("find".equals(a) || "search".equals(a)) {
				openSearch();
				return;
			} else if ("undo".equals(a)) {
				if (!requireEditModeToast()) {
					return;
				}
				host.runMapCommand("undo");
			} else if ("center".equals(a)) {
				centerOnPlayer();
				return;
			} else if ("close".equals(a)) {
				close();
				return;
			} else if ("capture".equals(a)) {
				if (!requireEditModeToast()) {
					return;
				}
				openCapture();
				return;
			} else {
				Toast.makeText(host.getMainWindow(), "Unknown: " + action, Toast.LENGTH_SHORT).show();
				return;
			}
			pullSnapshotFromService();
			return;
		}
		if ("rec".equals(a) || "record".equals(a)) {
			if (!controller.isRecording() && !requireEditModeToast()) {
				return;
			}
			String status = controller.setRecordingStatus(!controller.isRecording());
			Toast.makeText(host.getMainWindow(), status,
					status.length() > 40 ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
		} else if ("follow".equals(a)) {
			controller.setFollow(!controller.isFollowPlayer());
			if (mapperView != null) {
				mapperView.setFollowMode(controller.isFollowPlayer());
			}
		} else if ("l-".equals(a) || "level-".equals(a) || "prev".equals(a)) {
			toastStatus(controller.levelPrev());
		} else if ("l+".equals(a) || "level+".equals(a) || "next".equals(a)) {
			toastStatus(controller.levelNext());
		} else if ("find".equals(a) || "search".equals(a)) {
			openSearch();
		} else if ("undo".equals(a)) {
			if (!requireEditModeToast()) {
				return;
			}
			toastStatus(controller.undoStatus());
		} else if ("center".equals(a)) {
			centerOnPlayer();
		} else if ("close".equals(a)) {
			close();
		} else if ("capture".equals(a)) {
			if (!requireEditModeToast()) {
				return;
			}
			openCapture();
		} else {
			Toast.makeText(host.getMainWindow(), "Unknown: " + action, Toast.LENGTH_SHORT).show();
		}
		refreshFromController();
	}

	/** @return false when Browse — toast already shown. */
	private boolean requireEditModeToast() {
		if (isControllerEditMode()) {
			return true;
		}
		if (!refuseGameMapEdit()) {
			Toast.makeText(host.getMainWindow(), "Switch to Edit mode first",
					Toast.LENGTH_SHORT).show();
		}
		return false;
	}

	/** @return true when the game's own map is shown, after saying it cannot be edited */
	private boolean refuseGameMapEdit() {
		if (snapshotMap == null || !snapshotMap.isReadOnly()) {
			return false;
		}
		Toast.makeText(host.getMainWindow(),
				"This is the game's own map. Long-press a room to add a note or a way."
						+ " Your own map is in Maps.",
				Toast.LENGTH_LONG).show();
		return true;
	}

	private void toggleLinkEditMode() {
		if (!requireEditModeToast()) {
			return;
		}
		linkEditMode = !linkEditMode;
		linkFromTileId = null;
		if (linkEditMode && drawEditMode) {
			drawEditMode = false;
			if (mapperView != null) {
				mapperView.setShowGrid(false);
			}
		}
		if (linkEditMode) {
			Toast.makeText(host.getMainWindow(),
					"Links: tap FROM tile, then TO tile", Toast.LENGTH_LONG).show();
		} else {
			Toast.makeText(host.getMainWindow(), "Links mode off", Toast.LENGTH_SHORT).show();
		}
		updateTitleForLinkMode();
		rebuildToolbar();
	}

	private void togglePathsLayout() {
		pathsLayout = !pathsLayout;
		if (mapperView != null) {
			mapperView.setPathsLayout(pathsLayout);
		}
		Toast.makeText(host.getMainWindow(),
				pathsLayout
						? "Layout: spread"
						: "Layout: packed",
				Toast.LENGTH_SHORT).show();
	}

	private void toggleArrowLabels() {
		showLinkLabels = !showLinkLabels;
		if (mapperView != null) {
			mapperView.setShowLinkLabels(showLinkLabels);
		}
		setStickyStatus(showLinkLabels
				? "Arrow labels on"
				: "Arrow labels off");
	}

	private void toggleDrawEditMode() {
		if (!requireEditModeToast()) {
			return;
		}
		drawEditMode = !drawEditMode;
		if (drawEditMode && linkEditMode) {
			linkEditMode = false;
			linkFromTileId = null;
		}
		if (mapperView != null) {
			mapperView.setShowGrid(drawEditMode);
			mapperView.setTileDragEnabled(true);
		}
		if (drawEditMode) {
			Toast.makeText(host.getMainWindow(),
					"Draw: tap empty=place · long-press empty=Here",
					Toast.LENGTH_LONG).show();
		} else {
			Toast.makeText(host.getMainWindow(), "Draw mode off", Toast.LENGTH_SHORT).show();
		}
		updateTitleForDrawMode();
		rebuildToolbar();
	}

	private void placeTileAt(final int gridX, final int gridY, final boolean setHere) {
		promptTileTitle(new TitleCallback() {
			@Override
			public void onTitle(String title) {
				if (controller != null) {
					toastStatus(controller.placeTile(Integer.valueOf(gridX),
							Integer.valueOf(gridY), title, setHere));
					refreshFromController();
				} else {
					String args = "add " + gridX + " " + gridY;
					if (title != null && title.length() > 0) {
						args = args + " " + title;
					}
					if (setHere) {
						args = args + " here";
					}
					host.runMapCommand(args);
					pullSnapshotFromService();
				}
			}
		});
	}

	private interface TitleCallback {
		void onTitle(String title);
	}

	private void promptTileTitle(final TitleCallback cb) {
		MainWindow activity = host.getMainWindow();
		final EditText input = new EditText(activity);
		input.setHint("Room title (optional)");
		input.setSingleLine(true);
		new AlertDialog.Builder(activity)
				.setTitle("New tile")
				.setView(input)
				.setPositiveButton("Place", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						cb.onTitle(input.getText().toString().trim());
					}
				})
				.setNeutralButton("No title", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						cb.onTitle(null);
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void runSetHere(String tileId) {
		if (controller != null) {
			toastStatus(controller.setHere(tileId));
			refreshFromController();
		} else {
			host.runMapCommand("here " + tileId);
			pullSnapshotFromService();
		}
	}

	private void runDeleteTile(String tileId) {
		if (controller != null) {
			toastStatus(controller.deleteTile(tileId));
			refreshFromController();
		} else {
			host.runMapCommand("delete " + tileId);
			pullSnapshotFromService();
		}
	}

	/**
	 * Placing a tile by hand pins it. Otherwise the automatic layout is free to
	 * move it back on the next visit, which makes hand-placement useless exactly
	 * where it is needed -- the rooms whose real layout only a player can work
	 * out. Unpin from the tile editor if the automatic layout should have it
	 * back. {@code .map move} is left alone so scripts keep their old behaviour.
	 */
	private void runMoveTile(String tileId, int x, int y) {
		if (controller != null) {
			toastStatus(controller.moveTileOnGrid(tileId, x, y));
			controller.setLockPosition(tileId, true);
			refreshFromController();
		} else {
			host.runMapCommand("move " + tileId + " " + x + " " + y);
			host.runMapCommand("lockposition for " + tileId + " on");
			pullSnapshotFromService();
		}
	}

	private void promptMoveTile(final MapTile tile) {
		if (tile == null) {
			return;
		}
		MainWindow activity = host.getMainWindow();
		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		int pad = (int) (12 * activity.getResources().getDisplayMetrics().density);
		root.setPadding(pad, pad, pad, pad);
		final EditText xEdit = new EditText(activity);
		xEdit.setHint("grid X");
		xEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
				| android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
		xEdit.setText(Integer.toString(tile.getGridX()));
		final EditText yEdit = new EditText(activity);
		yEdit.setHint("grid Y");
		yEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
				| android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
		yEdit.setText(Integer.toString(tile.getGridY()));
		root.addView(xEdit);
		root.addView(yEdit);
		new AlertDialog.Builder(activity)
				.setTitle("Move " + shortTileLabel(tile))
				.setView(root)
				.setPositiveButton("Move", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						try {
							int x = Integer.parseInt(xEdit.getText().toString().trim());
							int y = Integer.parseInt(yEdit.getText().toString().trim());
							runMoveTile(tile.getId(), x, y);
						} catch (NumberFormatException e) {
							Toast.makeText(activity, "Invalid coordinates",
									Toast.LENGTH_SHORT).show();
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void promptAddNeighbor(final MapTile from) {
		if (from == null) {
			return;
		}
		pullSnapshotFromService();
		MainWindow activity = host.getMainWindow();
		final EditText cmdEdit = new EditText(activity);
		cmdEdit.setHint("pick from Moves…");
		cmdEdit.setSingleLine(true);
		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		int pad = (int) (12 * activity.getResources().getDisplayMetrics().density);
		root.setPadding(pad, pad, pad, pad);
		TextView info = new TextView(activity);
		info.setText("Add neighbor from " + shortTileLabel(from)
				+ "\nPick the walk command from Moves.");
		root.addView(info);
		root.addView(cmdEdit);
		root.addView(buildMovesCommandPicker(activity, cmdEdit));
		new AlertDialog.Builder(activity)
				.setTitle("Add neighbor")
				.setView(root)
				.setPositiveButton("Add", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String cmd = cmdEdit.getText().toString().trim();
						if (cmd.length() == 0) {
							Toast.makeText(activity, "Enter a walk command",
									Toast.LENGTH_SHORT).show();
							return;
						}
						if (controller != null) {
							toastStatus(controller.addNeighbor(from.getId(), cmd));
							refreshFromController();
						} else {
							host.runMapCommand("neighbor " + cmd + " from " + from.getId());
							pullSnapshotFromService();
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/**
	 * Chips + full list from Edit→Moves (snapshot or defaults). Filling
	 * {@code cmdEdit} with the chosen command string.
	 */
	private View buildMovesCommandPicker(final MainWindow activity,
			final EditText cmdEdit) {
		float density = activity.getResources().getDisplayMetrics().density;
		int pad = (int) (8 * density);
		LinearLayout box = new LinearLayout(activity);
		box.setOrientation(LinearLayout.VERTICAL);
		final List<String> cmds = listMoveCommands();
		Button pickAll = new Button(activity);
		pickAll.setText("Pick from Moves… (" + cmds.size() + ")");
		pickAll.setAllCaps(false);
		pickAll.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showMovesCommandList(activity, cmdEdit, cmds);
			}
		});
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT,
				LinearLayout.LayoutParams.WRAP_CONTENT);
		lp.topMargin = pad / 2;
		box.addView(pickAll, lp);
		return box;
	}

	private void showMovesCommandList(MainWindow activity, final EditText cmdEdit,
			final List<String> cmds) {
		if (cmds == null || cmds.isEmpty()) {
			Toast.makeText(activity, "No Moves defined — use Edit → Moves",
					Toast.LENGTH_SHORT).show();
			return;
		}
		final CharSequence[] labels = new CharSequence[cmds.size()];
		java.util.Map<String, MapMoveEffect> effects = resolveMoveEffectsMap();
		for (int i = 0; i < cmds.size(); i++) {
			String c = cmds.get(i);
			MapMoveEffect fx = effects != null ? effects.get(c) : null;
			if (fx == null && effects != null) {
				fx = MapDirections.effectFor(c, effects);
			}
			String human = MapMoveEffectsDialog.humanEffect(fx);
			labels[i] = c + "  →  " + human;
		}
		new AlertDialog.Builder(activity)
				.setTitle("Moves")
				.setItems(labels, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which >= 0 && which < cmds.size()) {
							String c = cmds.get(which);
							cmdEdit.setText(c);
							cmdEdit.setSelection(c.length());
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/** Effective Moves table for pickers (snapshot → controller → defaults). */
	private java.util.LinkedHashMap<String, MapMoveEffect> resolveMoveEffectsMap() {
		java.util.LinkedHashMap<String, MapMoveEffect> map =
				MapDirections.parseMoveEffects(snapshotMoveEffects);
		if (map.isEmpty() && controller != null) {
			map = MapDirections.parseMoveEffects(
					controller.getCombinedMoveEffectsDisplay());
		}
		if (map.isEmpty()) {
			map = MapDirections.defaultMoveEffects();
			MapDirections.applyLevelCommands(map,
					MapDirections.DEFAULT_LEVEL_UP_COMMANDS,
					MapDirections.DEFAULT_LEVEL_DOWN_COMMANDS);
		}
		return map;
	}

	private List<String> listMoveCommands() {
		java.util.LinkedHashMap<String, MapMoveEffect> map = resolveMoveEffectsMap();
		ArrayList<String> out = new ArrayList<String>();
		// Prefer short compass / common first when present
		String[] prefer = new String[] {
				"n", "s", "e", "w", "ne", "nw", "se", "sw",
				"u", "d", "in", "out", "enter", "leave"
		};
		java.util.HashSet<String> seen = new java.util.HashSet<String>();
		for (String p : prefer) {
			if (map.containsKey(p)) {
				out.add(p);
				seen.add(p);
			}
		}
		for (String key : map.keySet()) {
			if (key != null && !seen.contains(key)) {
				out.add(key);
				seen.add(key);
			}
		}
		return out;
	}

	private void updateTitleForDrawMode() {
		if (titleView == null) {
			return;
		}
		if (!drawEditMode) {
			if (!linkEditMode) {
				refreshFromController();
			}
			return;
		}
		titleView.setText("Draw · tap empty cell");
	}

	private void onLinkEditTap(MapTile tile) {
		if (tile == null) {
			return;
		}
		if (linkFromTileId == null) {
			linkFromTileId = tile.getId();
			if (mapperView != null) {
				mapperView.setSelectedTileId(tile.getId());
			}
			Toast.makeText(host.getMainWindow(),
					"FROM " + shortTileLabel(tile) + " — now tap TO",
					Toast.LENGTH_SHORT).show();
			updateTitleForLinkMode();
			return;
		}
		if (linkFromTileId.equals(tile.getId())) {
			Toast.makeText(host.getMainWindow(), "Pick a different TO tile",
					Toast.LENGTH_SHORT).show();
			return;
		}
		final String fromId = linkFromTileId;
		final MapTile toTile = tile;
		linkFromTileId = null;
		updateTitleForLinkMode();
		showLinkVerbDialog(fromId, toTile);
	}

	private void showLinkVerbDialog(final String fromId, final MapTile toTile) {
		pullSnapshotFromService();
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		final MapTile from = map != null ? map.findTile(fromId) : null;
		if (from == null || toTile == null) {
			return;
		}
		MainWindow activity = host.getMainWindow();
		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		int pad = (int) (12 * activity.getResources().getDisplayMetrics().density);
		root.setPadding(pad, pad, pad, pad);

		TextView info = new TextView(activity);
		info.setText("Walk command from " + shortTileLabel(from)
				+ " → " + shortTileLabel(toTile)
				+ "\nPick from Moves, or type your own.");
		root.addView(info);

		final EditText cmdEdit = new EditText(activity);
		cmdEdit.setHint("command from Moves");
		cmdEdit.setSingleLine(true);
		root.addView(cmdEdit);

		root.addView(buildMovesCommandPicker(activity, cmdEdit));

		// Existing exits on FROM for unlink
		if (from.getExits() != null && !from.getExits().isEmpty()) {
			TextView exLabel = new TextView(activity);
			exLabel.setText("Existing exits (tap to unlink):");
			exLabel.setPadding(0, pad, 0, 0);
			root.addView(exLabel);
			for (final MapExit exit : from.getExits()) {
				if (exit == null || exit.getCommand() == null) {
					continue;
				}
				Button ub = new Button(activity);
				String dest = exit.getToId() != null ? shortId(exit.getToId()) : "?";
				String floorHint = describeExitFloorChange(from, exit);
				String mapHint = "";
				if (exit.getTargetMap() != null && exit.getTargetMap().length() > 0) {
					mapHint = " · map:" + exit.getTargetMap();
				}
				ub.setText("Unlink " + exit.getCommand() + " → " + dest
						+ floorHint + mapHint);
				ub.setAllCaps(false);
				ub.setTextSize(12f);
				ub.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						runUnlink(fromId, exit.getCommand());
					}
				});
				root.addView(ub);
			}
		}

		final AlertDialog dialog = new AlertDialog.Builder(activity)
				.setTitle("Add link")
				.setView(root)
				.setPositiveButton("Link", null)
				.setNegativeButton("Cancel", null)
				.create();
		dialog.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface d) {
				dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(
						new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								String cmd = cmdEdit.getText().toString().trim();
								if (cmd.length() == 0) {
									Toast.makeText(activity, "Enter a walk command",
											Toast.LENGTH_SHORT).show();
									return;
								}
								runLink(fromId, cmd, toTile.getId());
								linkEditMode = false;
								linkFromTileId = null;
								updateTitleForLinkMode();
								rebuildToolbar();
								dialog.dismiss();
							}
						});
			}
		});
		dialog.show();
	}

	private void showUnlinkPicker(final MapTile from) {
		if (from == null || from.getExits() == null || from.getExits().isEmpty()) {
			Toast.makeText(host.getMainWindow(), "No exits on this tile",
					Toast.LENGTH_SHORT).show();
			return;
		}
		final List<MapExit> exits = new ArrayList<MapExit>();
		List<CharSequence> labels = new ArrayList<CharSequence>();
		for (MapExit e : from.getExits()) {
			if (e == null || e.getCommand() == null) {
				continue;
			}
			exits.add(e);
			String floorHint = describeExitFloorChange(from, e);
			String mapHint = "";
			if (e.getTargetMap() != null && e.getTargetMap().length() > 0) {
				mapHint = " · map:" + e.getTargetMap();
			}
			labels.add(e.getCommand() + " → " + shortId(e.getToId())
					+ floorHint + mapHint);
		}
		CharSequence[] items = labels.toArray(new CharSequence[labels.size()]);
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle("Unlink exit")
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which >= 0 && which < exits.size()) {
							runUnlink(from.getId(), exits.get(which).getCommand());
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/** Expand overflow link label (+N) into a small menu of walk commands. */
	private void showLinkCommandsPopup(final MapTile from, final MapTile to,
			final List<String> commands) {
		if (from == null || to == null || commands == null || commands.isEmpty()) {
			return;
		}
		CharSequence[] items = new CharSequence[commands.size()];
		for (int i = 0; i < commands.size(); i++) {
			items[i] = commands.get(i);
		}
		final boolean edit = isControllerEditMode();
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle(shortTileLabel(from) + " → " + shortTileLabel(to))
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which < 0 || which >= commands.size()) {
							return;
						}
						final String cmd = commands.get(which);
						if (!edit) {
							Toast.makeText(host.getMainWindow(), cmd, Toast.LENGTH_SHORT).show();
							return;
						}
						new AlertDialog.Builder(host.getMainWindow())
								.setTitle(cmd)
								.setMessage("Unlink this exit?")
								.setPositiveButton("Unlink",
										new DialogInterface.OnClickListener() {
											@Override
											public void onClick(DialogInterface d, int w) {
												runUnlink(from.getId(), cmd);
											}
										})
								.setNegativeButton("Close", null)
								.show();
					}
				})
				.setNegativeButton("Close", null)
				.show();
	}

	private void runLink(String fromId, String cmd, String toId) {
		if (controller != null) {
			toastStatus(controller.linkBetween(fromId, cmd, toId));
			refreshFromController();
		} else {
			host.runMapCommand("link " + cmd + " from " + fromId + " to " + toId);
			pullSnapshotFromService();
		}
	}

	private void runUnlink(String fromId, String cmd) {
		if (controller != null) {
			toastStatus(controller.unlinkBetween(fromId, cmd));
			refreshFromController();
		} else {
			host.runMapCommand("unlink " + cmd + " from " + fromId);
			pullSnapshotFromService();
		}
	}

	private void updateTitleForLinkMode() {
		if (titleView == null) {
			return;
		}
		if (!linkEditMode) {
			if (drawEditMode) {
				updateTitleForDrawMode();
			} else {
				refreshFromController();
			}
			return;
		}
		if (linkFromTileId == null) {
			titleView.setText("Links · tap FROM");
		} else {
			titleView.setText("Links · tap TO");
		}
	}

	private static String shortTileLabel(MapTile tile) {
		if (tile == null) {
			return "?";
		}
		if (tile.getTitle() != null && tile.getTitle().length() > 0) {
			return tile.getTitle();
		}
		return shortId(tile.getId());
	}

	private static String shortId(String id) {
		if (id == null || id.length() == 0) {
			return "?";
		}
		return id.length() > 6 ? id.substring(0, 6) : id;
	}

	private void toastStatus(String msg) {
		if (msg != null && msg.length() > 0) {
			setStickyStatus(msg);
		}
	}

	/** Sticky one-liner under the title breadcrumb (auto-clears). */
	private void setStickyStatus(String msg) {
		stickyHandler.removeCallbacks(clearStickyRunnable);
		stickyStatus = msg != null ? msg : "";
		refreshTitleOnly();
		if (stickyStatus.length() > 0) {
			stickyHandler.postDelayed(clearStickyRunnable, 8000);
		}
	}

	private void refreshTitleOnly() {
		if (titleView == null || linkEditMode || drawEditMode) {
			return;
		}
		MudMap map = snapshotMap;
		if (map == null && controller != null) {
			map = controller.getMap();
		}
		if (map == null) {
			titleView.setText(stickyStatus.length() > 0 ? stickyStatus : "Map");
			return;
		}
		String base = formatTitleBreadcrumb(map);
		if (snapshotWalking) {
			// First: two lines fit, and an area's name can take both.
			titleView.setText(snapshotWalkStatus + "\n" + base);
			return;
		}
		if (stickyStatus != null && stickyStatus.length() > 0) {
			titleView.setText(base + "\n" + stickyStatus);
		} else {
			titleView.setText(base);
		}
	}

	private MapTile selectedOrCurrentTile() {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null) {
			return null;
		}
		if (selectedTileId != null) {
			MapTile t = map.findTile(selectedTileId);
			if (t != null) {
				return t;
			}
		}
		if (controller != null) {
			return controller.currentTile();
		}
		return map.findTile(map.getCurrentTileId());
	}

	private void pathToTile(MapTile tile) {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null || tile == null) {
			return;
		}
		if (map.isReadOnly()) {
			// The way may leave this area, and the area may not be the one the player is in.
			host.runMapCommand("path " + tile.getId());
			return;
		}
		String from = map.getCurrentTileId();
		List<String> path = MapPathfinder.findCommands(map, from, tile.getId());
		List<String> tileIds = MapPathfinder.findTileIds(map, from, tile.getId());
		if (path == null || path.isEmpty()) {
			if (mapperView != null) {
				mapperView.clearPathHighlight();
			}
			setStickyStatus("No path");
			return;
		}
		if (mapperView != null) {
			mapperView.setPathHighlight(tileIds);
		}
		final String joined = join(path, ";");
		setStickyStatus("Path: " + joined);
		final MapTile dest = tile;
		MainWindow activity = host.getMainWindow();
		new AlertDialog.Builder(activity)
				.setTitle("Path (" + path.size() + " steps)")
				.setMessage(joined)
				.setPositiveButton("Copy to input", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						host.insertMapperText(joined);
						setStickyStatus("Copied to input");
					}
				})
				.setNeutralButton("Go", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						goToTile(dest);
					}
				})
				.setNegativeButton("OK", null)
				.show();
	}

	/** Highlight path, sticky status, and send walk commands to the MUD. */
	private void goToTile(MapTile tile) {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null || tile == null) {
			return;
		}
		if (map.isReadOnly()) {
			// The way may leave this area, and the area may not be the one the player is in.
			host.runMapCommand("go " + tile.getId());
			return;
		}
		String from = map.getCurrentTileId();
		List<String> path = MapPathfinder.findCommands(map, from, tile.getId());
		List<String> tileIds = MapPathfinder.findTileIds(map, from, tile.getId());
		if (path == null || path.isEmpty()) {
			if (mapperView != null) {
				mapperView.clearPathHighlight();
			}
			setStickyStatus("No path");
			return;
		}
		if (mapperView != null) {
			mapperView.setPathHighlight(tileIds);
		}
		setStickyStatus("Go: " + join(path, ";"));
		// Service .map go sends each step separately (Record suppressed, Follow on).
		host.runMapCommand("go " + tile.getId());
	}

	private void showGameTileContext(final MapTile tile) {
		final List<String> items = new ArrayList<String>();
		final List<Runnable> actions = new ArrayList<Runnable>();
		items.add("Go there");
		actions.add(new Runnable() {
			@Override
			public void run() {
				goToTile(tile);
			}
		});
		items.add("Path to here");
		actions.add(new Runnable() {
			@Override
			public void run() {
				pathToTile(tile);
			}
		});
		final String note = tile.getNotes() != null ? tile.getNotes() : "";
		items.add(note.length() > 0 ? "Edit note…" : "Add note…");
		actions.add(new Runnable() {
			@Override
			public void run() {
				promptGameNote(tile, note);
			}
		});
		if (snapshotPlayerRoom != null && snapshotPlayerRoom.length() > 0
				&& !snapshotPlayerRoom.equals(tile.getId())) {
			items.add("Add a way here from your room…");
			actions.add(new Runnable() {
				@Override
				public void run() {
					promptGameWay(tile, snapshotPlayerRoom);
				}
			});
		}
		GameArea area = gameArea;
		for (final GameNotes.Way way : area != null ? area.notes.waysFrom(tile.getId())
				: java.util.Collections.<GameNotes.Way>emptyList()) {
			items.add("Remove your way \"" + way.command + "\"");
			actions.add(new Runnable() {
				@Override
				public void run() {
					host.runMapCommand("unlink " + way.command + " from " + way.from);
				}
			});
		}
		items.add("Center");
		actions.add(new Runnable() {
			@Override
			public void run() {
				if (mapperView != null) {
					mapperView.centerOnTile(tile);
				}
			}
		});
		if (snapshotWalking) {
			items.add("Stop walk");
			actions.add(new Runnable() {
				@Override
				public void run() {
					host.runMapCommand("stop");
				}
			});
		}
		String title = shortTileLabel(tile) + " (" + tile.getId() + ")";
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle(note.length() > 0 ? title + "\n" + note : title)
				.setItems(items.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						actions.get(which).run();
					}
				})
				.show();
	}

	private void promptGameNote(final MapTile tile, final String note) {
		final EditText edit = new EditText(host.getMainWindow());
		edit.setHint("Note, empty to remove");
		edit.setText(note);
		edit.setSelection(note.length());
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle("Note: " + shortTileLabel(tile))
				.setView(edit)
				.setPositiveButton("Save", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String text = edit.getText().toString().trim();
						host.runMapCommand("note for " + tile.getId() + " "
								+ (text.length() > 0 ? MapNoteText.encode(text) : "-"));
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void promptGameWay(final MapTile tile, final String from) {
		final EditText edit = new EditText(host.getMainWindow());
		edit.setHint("enter portal");
		edit.setSingleLine(true);
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle("Way to " + shortTileLabel(tile))
				.setMessage("The command that takes you there from the room you are in (" + from
						+ "). .map go will use it.")
				.setView(edit)
				.setPositiveButton("Save", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String command = edit.getText().toString().trim();
						if (command.length() > 0) {
							host.runMapCommand("link " + command + " from " + from + " to "
									+ tile.getId());
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void showTileContext(final MapTile tile) {
		if (snapshotMap != null && snapshotMap.isReadOnly()) {
			showGameTileContext(tile);
			return;
		}
		final MainWindow activity = host.getMainWindow();
		final boolean edit = isControllerEditMode();
		final CharSequence[] items = edit
				? new CharSequence[] {
						"Set as Here", "Edit tile", "Move…", "Add neighbor…", "Edit links…",
						"Add level…", "Link to map…",
						"Path to here", "Go there", "Change level", "Delete tile", "Center"
				}
				: new CharSequence[] {
						"Set as Here", "Path to here", "Go there", "Center"
				};
		new AlertDialog.Builder(activity)
				.setTitle(tile.getTitle() != null ? tile.getTitle() : "Tile")
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (!edit) {
							switch (which) {
							case 0:
								runSetHere(tile.getId());
								break;
							case 1:
								pathToTile(tile);
								break;
							case 2:
								goToTile(tile);
								break;
							case 3:
								if (mapperView != null) {
									mapperView.setCurrentTileId(tile.getId());
									mapperView.centerOnTile(tile);
								}
								break;
							default:
								break;
							}
							return;
						}
						switch (which) {
						case 0:
							runSetHere(tile.getId());
							break;
						case 1:
							openTileEditor(tile);
							break;
						case 2:
							promptMoveTile(tile);
							break;
						case 3:
							promptAddNeighbor(tile);
							break;
						case 4:
							showEditLinksMenu(tile);
							break;
						case 5:
							promptAddLevelFromTile(tile);
							break;
						case 6:
							promptLinkToMap(tile);
							break;
						case 7:
							pathToTile(tile);
							break;
						case 8:
							goToTile(tile);
							break;
						case 9:
							promptChangeLevel(tile);
							break;
						case 10:
							confirmDeleteTile(tile);
							break;
						case 11:
							if (mapperView != null) {
								mapperView.setCurrentTileId(tile.getId());
								mapperView.centerOnTile(tile);
							}
							break;
						default:
							break;
						}
					}
				})
				.show();
	}

	/**
	 * Edit links: add (pick destination on map, then walk verb) or unlink existing.
	 */
	private void showEditLinksMenu(final MapTile from) {
		if (from == null) {
			return;
		}
		CharSequence[] items = new CharSequence[] {
				"Add link (tap destination)…",
				"Unlink existing…"
		};
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle("Links from " + shortTileLabel(from))
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which == 0) {
							startAddLinkPickDestination(from);
						} else if (which == 1) {
							showUnlinkPicker(from);
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/** Prefill Links mode FROM this tile; next tap chooses TO, then verb dialog. */
	private void startAddLinkPickDestination(MapTile from) {
		if (from == null) {
			return;
		}
		if (!isControllerEditMode()) {
			Toast.makeText(host.getMainWindow(), "Switch to Edit mode first",
					Toast.LENGTH_SHORT).show();
			return;
		}
		if (drawEditMode) {
			drawEditMode = false;
			if (mapperView != null) {
				mapperView.setShowGrid(false);
			}
		}
		linkEditMode = true;
		linkFromTileId = from.getId();
		selectedTileId = from.getId();
		if (mapperView != null) {
			mapperView.setSelectedTileId(from.getId());
		}
		updateTitleForLinkMode();
		rebuildToolbar();
		Toast.makeText(host.getMainWindow(),
				"FROM " + shortTileLabel(from) + " — tap destination tile, then enter walk word",
				Toast.LENGTH_LONG).show();
	}

	private void confirmDeleteTile(final MapTile tile) {
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle("Delete tile?")
				.setMessage(shortTileLabel(tile))
				.setPositiveButton("Delete", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						runDeleteTile(tile.getId());
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void promptChangeLevel(final MapTile tile) {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null || tile == null) {
			return;
		}
		final List<MapLevel> levels = map.getLevels();
		CharSequence[] names = new CharSequence[levels.size()];
		for (int i = 0; i < levels.size(); i++) {
			MapLevel l = levels.get(i);
			names[i] = l.getName() != null ? l.getName() : l.getId();
		}
		new AlertDialog.Builder(host.getMainWindow())
				.setTitle("Move to level")
				.setItems(names, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which >= 0 && which < levels.size()) {
							MapLevel level = levels.get(which);
							String name = level.getName() != null ? level.getName() : level.getId();
							if (controller != null) {
								toastStatus(controller.moveTileLevel(tile.getId(), name));
							} else {
								host.runMapCommand("level move " + tile.getId() + " " + name);
								pullSnapshotFromService();
							}
						}
					}
				})
				.show();
	}

	private void openTileEditor(MapTile tile) {
		if (tile == null) {
			return;
		}
		selectedTileId = tile.getId();
		if (mapperView != null) {
			mapperView.setSelectedTileId(tile.getId());
		}
		if (controller != null) {
			new MapperTileEditorDialog(host.getMainWindow(), controller, tile).show();
			return;
		}
		// Service process owns the map — edit via .map title|note|lock* for <id>
		MainWindow activity = host.getMainWindow();
		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		int pad = (int) (12 * activity.getResources().getDisplayMetrics().density);
		root.setPadding(pad, pad, pad, pad);
		final EditText title = new EditText(activity);
		title.setHint("Title");
		title.setSingleLine(true);
		title.setText(tile.getTitle() != null ? tile.getTitle() : "");
		final EditText notes = new EditText(activity);
		notes.setHint("Notes");
		notes.setMinLines(2);
		notes.setText(tile.getNotes() != null ? tile.getNotes() : "");
		final CheckBox lockTitle = new CheckBox(activity);
		lockTitle.setText("Lock title (GMCP won't overwrite)");
		lockTitle.setChecked(tile.isLockTitle());
		final CheckBox lockPosition = new CheckBox(activity);
		lockPosition.setText("Lock position (GMCP won't move)");
		lockPosition.setChecked(tile.isLockPosition());
		root.addView(title);
		root.addView(notes);
		root.addView(lockTitle);
		root.addView(lockPosition);
		final String tileId = tile.getId();
		new AlertDialog.Builder(activity)
				.setTitle("Edit tile")
				.setView(root)
				.setPositiveButton("Save", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String t = title.getText().toString();
						String n = notes.getText().toString();
						host.runMapCommand("title for " + tileId + " " + t);
						host.runMapCommand("note for " + tileId + " " + MapNoteText.encode(n));
						host.runMapCommand("locktitle for " + tileId + " "
								+ (lockTitle.isChecked() ? "on" : "off"));
						host.runMapCommand("lockposition for " + tileId + " "
								+ (lockPosition.isChecked() ? "on" : "off"));
						pullSnapshotFromService();
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/** Read at the first search in the whole game; the service has its own. */
	private GameRoutes gameRoutes;

	private MapperSearchDialog.Search gameSearch(final MudMap map) {
		final java.io.File version = map.getSourceFile().getParentFile();
		return new MapperSearchDialog.Search() {
			@Override
			public void find(final String query, final MapperSearchDialog.Found found) {
				final GameRoutes have = gameRoutes != null && version.equals(gameRoutes.version)
						? gameRoutes : null;
				final String from = snapshotPlayerRoom;
				final java.io.File notes = new java.io.File(snapshotNotesFile);
				new Thread("bt-map-search") {
					@Override
					public void run() {
						GameRoutes all = have;
						List<GameRoutes.Place> places = null;
						try {
							if (all == null) {
								all = GameRoutes.read(version);
							}
							places = all.find(from, query, GameMap.readNotes(notes), 200);
						} catch (Exception e) {
							android.util.Log.w("BlowTorch", "game map search failed", e);
						} catch (OutOfMemoryError e) {
							android.util.Log.w("BlowTorch", "game map search failed", e);
						}
						final GameRoutes read = all;
						final List<GameRoutes.Place> result = places;
						snapshotHandler.post(new Runnable() {
							@Override
							public void run() {
								gameRoutes = read;
								found.places(result);
							}
						});
					}
				}.start();
			}
		};
	}

	private void openSearch() {
		pullSnapshotFromService();
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		if (map == null) {
			Toast.makeText(activity, "No map loaded", Toast.LENGTH_SHORT).show();
			return;
		}
		new MapperSearchDialog(activity, map, map.isReadOnly() ? gameSearch(map) : null,
				new MapperSearchDialog.Callback() {
					@Override
					public void onGo(MapTile tile, List<String> path) {
						if (tile != null && mapperView != null
								&& snapshotMap != null && snapshotMap.findTile(tile.getId()) != null) {
							selectedTileId = tile.getId();
							mapperView.setSelectedTileId(tile.getId());
							mapperView.centerOnTile(tile);
						}
						if (tile != null) {
							goToTile(tile);
						}
					}

					@Override
					public void onPath(MapTile tile, List<String> path) {
						if (tile != null && path == null) {
							host.runMapCommand("game room " + tile.getId());
							Toast.makeText(activity, "No way known. The map shows the room.",
									Toast.LENGTH_SHORT).show();
						} else if (tile != null) {
							pathToTile(tile);
						} else if (path == null || path.isEmpty()) {
							setStickyStatus("No path");
						} else {
							setStickyStatus("Path: " + join(path, ";"));
						}
					}
				}).show();
	}

	private void openCapture() {
		if (controller != null) {
			new MapperCapturePreviewDialog(host.getMainWindow(), controller,
					host.getRecentBufferText(40)).show();
			return;
		}
		host.runMapCommand("capture preview");
	}

	private void openLevelBrowser() {
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		MapperLevelBrowserDialog.show(activity, new MapperLevelBrowserDialog.Host() {
			@Override
			public MudMap getMap() {
				if (controller != null) {
					return controller.getMap();
				}
				return snapshotMap;
			}

			@Override
			public String getCurrentLevelId() {
				MudMap map = getMap();
				return map != null ? map.getCurrentLevelId() : null;
			}

			@Override
			public boolean isEditMode() {
				return isControllerEditMode();
			}

			@Override
			public void browseLevel(String levelId) {
				runBrowseLevel(levelId);
			}

			@Override
			public void goHereOnLevel(String levelId) {
				if (controller != null) {
					toastStatus(controller.goToLevel(levelId, true));
					refreshFromController();
				} else {
					runBrowseLevel(levelId);
					MudMap map = snapshotMap;
					MapTile first = null;
					if (map != null && levelId != null) {
						for (MapTile t : map.getTiles()) {
							if (t != null && levelId.equals(t.getLevelId())) {
								first = t;
								break;
							}
						}
					}
					if (first != null) {
						runSetHere(first.getId());
					}
				}
			}

			@Override
			public void floorUp() {
				runFloorUp();
			}

			@Override
			public void floorDown() {
				runFloorDown();
			}

			@Override
			public void centerOnTile(MapTile tile) {
				if (tile != null && mapperView != null) {
					selectedTileId = tile.getId();
					mapperView.setSelectedTileId(tile.getId());
					mapperView.centerOnTile(tile);
				}
			}

			@Override
			public void deleteLevel(final String levelId) {
				confirmDeleteLevel(levelId);
			}

			@Override
			public void renameLevel(final String levelId) {
				promptRenameLevel(levelId);
			}
		});
	}

	private void promptRenameLevel(final String levelId) {
		if (!isControllerEditMode()) {
			Toast.makeText(host.getMainWindow(), "Switch to Edit mode first",
					Toast.LENGTH_SHORT).show();
			return;
		}
		MainWindow activity = host.getMainWindow();
		if (activity == null || levelId == null || levelId.length() == 0) {
			return;
		}
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		MapLevel level = map != null ? map.findLevel(levelId) : null;
		if (level == null) {
			Toast.makeText(activity, "Unknown level", Toast.LENGTH_SHORT).show();
			return;
		}
		final EditText nameEdit = new EditText(activity);
		nameEdit.setSingleLine(true);
		nameEdit.setHint("Floor name");
		String cur = level.getName() != null ? level.getName() : "";
		nameEdit.setText(cur);
		nameEdit.setSelection(cur.length());
		new AlertDialog.Builder(activity)
				.setTitle("Rename floor")
				.setView(nameEdit)
				.setPositiveButton("Rename", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String neu = nameEdit.getText().toString().trim();
						if (neu.length() == 0) {
							Toast.makeText(activity, "Name required",
									Toast.LENGTH_SHORT).show();
							return;
						}
						if (controller != null) {
							toastStatus(controller.renameLevel(levelId, neu));
							refreshFromController();
						} else {
							host.runMapCommand("level rename " + levelId + " " + neu);
							pullSnapshotFromService();
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void promptRenameCurrentLevel() {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null || map.getCurrentLevelId() == null) {
			Toast.makeText(host.getMainWindow(), "No current floor",
					Toast.LENGTH_SHORT).show();
			return;
		}
		promptRenameLevel(map.getCurrentLevelId());
	}

	private void confirmDeleteLevel(final String levelId) {
		MainWindow activity = host.getMainWindow();
		if (activity == null || levelId == null || levelId.length() == 0) {
			return;
		}
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		MapLevel level = map != null ? map.findLevel(levelId) : null;
		String name;
		if (level != null && level.getName() != null && level.getName().length() > 0) {
			name = level.getName();
		} else if (level != null) {
			name = String.valueOf(level.getIndex());
		} else {
			name = levelId.length() > 8 ? levelId.substring(0, 8) : levelId;
		}
		int tileCount = 0;
		if (map != null) {
			for (MapTile t : map.getTiles()) {
				if (t != null && levelId.equals(t.getLevelId())) {
					tileCount++;
				}
			}
		}
		final String message = "Delete floor \"" + name + "\" and " + tileCount
				+ " tiles?\n\nUndo restores the whole map to the state before this delete.";
		new AlertDialog.Builder(activity)
				.setTitle("Delete level?")
				.setMessage(message)
				.setPositiveButton("Delete", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (controller != null) {
							toastStatus(controller.deleteLevel(levelId));
							refreshFromController();
						} else {
							host.runMapCommand("level delete " + levelId);
							pullSnapshotFromService();
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void rebuildToolbar() {
		// Bottom toolbar retired — tools live in bottom category radials
		// (Nav/Floors/Edit/More), hideable via title ▾ tools.
		if (toolbar != null) {
			toolbar.removeAllViews();
		}
	}

	private void wireCategoryChips() {
		if (overlayRoot == null) {
			return;
		}
		TextView nav = (TextView) overlayRoot.findViewById(R.id.mapper_cat_nav);
		TextView floors = (TextView) overlayRoot.findViewById(R.id.mapper_cat_floors);
		// Resource IDs keep legacy _build/_file names; the chips read Edit/Map.
		TextView editCat = (TextView) overlayRoot.findViewById(R.id.mapper_cat_build);
		TextView mapCat = (TextView) overlayRoot.findViewById(R.id.mapper_cat_file);
		TextView viewCat = (TextView) overlayRoot.findViewById(R.id.mapper_cat_view);
		if (nav != null) {
			nav.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openNavRadial();
				}
			});
		}
		if (floors != null) {
			floors.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openFloorsRadial();
				}
			});
		}
		if (editCat != null) {
			editCat.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openEditRadial();
				}
			});
		}
		if (mapCat != null) {
			mapCat.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openMapFileRadial();
				}
			});
		}
		if (viewCat != null) {
			viewCat.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openViewSyncRadial();
				}
			});
		}
	}

	private void openNavRadial() {
		showRadialOnOverlay(new Runnable() {
			@Override
			public void run() {
				MapperRadialMenu.showNav((ViewGroup) overlayRoot, radialListener(),
						isRecordingNow(), isFollowNow(), isRecordingNow() || isTextCaptureNow(),
						snapshotWalking);
			}
		});
	}

	private void openFloorsRadial() {
		showRadialOnOverlay(new Runnable() {
			@Override
			public void run() {
				MapperRadialMenu.showFloors((ViewGroup) overlayRoot, radialListener());
			}
		});
	}

	private void openEditRadial() {
		showRadialOnOverlay(new Runnable() {
			@Override
			public void run() {
				MapperRadialMenu.showEdit((ViewGroup) overlayRoot, radialListener(),
						drawEditMode, linkEditMode, pathsLayout,
						isAcceptOneWaySpecials());
			}
		});
	}

	private void openMapFileRadial() {
		showRadialOnOverlay(new Runnable() {
			@Override
			public void run() {
				MapperRadialMenu.showMapFile((ViewGroup) overlayRoot, radialListener());
			}
		});
	}

	private void openViewSyncRadial() {
		pullSnapshotFromService();
		showRadialOnOverlay(new Runnable() {
			@Override
			public void run() {
				// Service owns truth — UI controller is often null/stale.
				boolean gmcpOn = snapshotUseGmcp;
				boolean gmcpGrow = snapshotGmcpGrow;
				MapperRadialMenu.showViewSync((ViewGroup) overlayRoot, radialListener(),
						currentOpacityPercent(), gmcpOn, gmcpGrow, showLinkLabels,
						snapshotEchoWindow, minimal);
			}
		});
	}

	private boolean isRecordingNow() {
		if (controller != null) {
			return controller.isRecording();
		}
		return snapshotRecording;
	}

	private boolean isTextCaptureNow() {
		if (controller != null) {
			return controller.isTextCapture();
		}
		return snapshotTextCapture;
	}

	private boolean isFollowNow() {
		if (controller != null) {
			return controller.isFollowPlayer();
		}
		return snapshotFollow;
	}

	private int currentOpacityPercent() {
		if (controller != null) {
			return controller.getOpacity();
		}
		return snapshotOpacity;
	}

	private void showRadialOnOverlay(Runnable show) {
		if (overlayRoot == null || !(overlayRoot instanceof ViewGroup)) {
			return;
		}
		show.run();
	}

	private MapperRadialMenu.Listener radialListener() {
		return new MapperRadialMenu.Listener() {
			@Override
			public void onRadialAction(String action) {
				runRadialAction(action);
			}
		};
	}

	private void openLevelsRadial() {
		openFloorsRadial();
	}

	private void openToolsRadial() {
		openEditRadial();
	}

	private void runRadialAction(String action) {
		if (action == null) {
			return;
		}
		if (MapperRadialMenu.ACTION_LIST.equals(action)
				|| MapperRadialMenu.ACTION_LEVELS.equals(action)) {
			openLevelBrowser();
		} else if (MapperRadialMenu.ACTION_UP.equals(action)
				|| MapperRadialMenu.ACTION_FLOOR_UP.equals(action)) {
			runFloorUp();
		} else if (MapperRadialMenu.ACTION_DOWN.equals(action)
				|| MapperRadialMenu.ACTION_FLOOR_DOWN.equals(action)) {
			runFloorDown();
		} else if (MapperRadialMenu.ACTION_ROOT.equals(action)) {
			runGoRootLevel();
		} else if (MapperRadialMenu.ACTION_PARENT.equals(action)) {
			runGoToEntrance();
		} else if (MapperRadialMenu.ACTION_DELETE_LEVEL.equals(action)) {
			confirmDeleteCurrentLevel();
		} else if (MapperRadialMenu.ACTION_RENAME_LEVEL.equals(action)) {
			promptRenameCurrentLevel();
		} else if (MapperRadialMenu.ACTION_PATHS.equals(action)) {
			togglePathsLayout();
		} else if (MapperRadialMenu.ACTION_DRAW.equals(action)) {
			toggleDrawEditMode();
		} else if (MapperRadialMenu.ACTION_LINKS.equals(action)) {
			toggleLinkEditMode();
		} else if (MapperRadialMenu.ACTION_HERE.equals(action)) {
			MapTile tile = selectedOrCurrentTile();
			if (tile == null) {
				Toast.makeText(host.getMainWindow(), "Select a tile first",
						Toast.LENGTH_SHORT).show();
			} else {
				runSetHere(tile.getId());
			}
		} else if (MapperRadialMenu.ACTION_EDIT.equals(action)) {
			if (!requireEditModeToast()) {
				return;
			}
			MapTile tile = selectedOrCurrentTile();
			if (tile != null) {
				openTileEditor(tile);
			} else {
				Toast.makeText(host.getMainWindow(), "No tile selected",
						Toast.LENGTH_SHORT).show();
			}
		} else if (MapperRadialMenu.ACTION_SAVE.equals(action)) {
			if (controller != null) {
				toastStatus(controller.save());
			} else {
				host.runMapCommand("save");
				Toast.makeText(host.getMainWindow(), "Saving map…",
						Toast.LENGTH_SHORT).show();
			}
		} else if (MapperRadialMenu.ACTION_EXPORT.equals(action)) {
			if (controller != null) {
				toastStatus(controller.exportMap(""));
			} else {
				host.runMapCommand("export");
				Toast.makeText(host.getMainWindow(),
						"Exporting map to /BlowTorch/maps/…",
						Toast.LENGTH_SHORT).show();
			}
		} else if (MapperRadialMenu.ACTION_FIND.equals(action)) {
			openSearch();
		} else if (MapperRadialMenu.ACTION_NAME.equals(action)) {
			if (!isRecordingNow() && !isTextCaptureNow()) {
				Toast.makeText(host.getMainWindow(),
						"Name takes the room from the recent lines while Record is on"
								+ " or a Capture room ID regex is set.",
						Toast.LENGTH_SHORT).show();
			} else if (controller != null) {
				toastStatus(controller.nameFromBuffer());
				refreshFromController();
			} else {
				host.runMapCommand("name");
			}
		} else if (MapperRadialMenu.ACTION_REC.equals(action)) {
			runToolbarAction("rec");
		} else if (MapperRadialMenu.ACTION_FOLLOW.equals(action)) {
			runToolbarAction("follow");
		} else if (MapperRadialMenu.ACTION_UNDO.equals(action)) {
			runToolbarAction("undo");
		} else if (MapperRadialMenu.ACTION_CENTER.equals(action)) {
			runToolbarAction("center");
		} else if (MapperRadialMenu.ACTION_CLOSE.equals(action)) {
			// Title-bar ✕ closes the map; ignore legacy radial Close.
		} else if (MapperRadialMenu.ACTION_STOP_WALK.equals(action)) {
			host.runMapCommand("stop");
		} else if (MapperRadialMenu.ACTION_GO_THERE.equals(action)) {
			MapTile tile = selectedOrCurrentTile();
			if (tile == null) {
				Toast.makeText(host.getMainWindow(), "Select a tile first",
						Toast.LENGTH_SHORT).show();
			} else {
				goToTile(tile);
			}
		} else if (MapperRadialMenu.ACTION_PATH_TO.equals(action)) {
			MapTile tile = selectedOrCurrentTile();
			if (tile == null) {
				Toast.makeText(host.getMainWindow(), "Select a tile first",
						Toast.LENGTH_SHORT).show();
			} else {
				pathToTile(tile);
			}
		} else if (MapperRadialMenu.ACTION_MAPS.equals(action)) {
			openMapsBrowser();
		} else if (MapperRadialMenu.ACTION_NEW.equals(action)) {
			// Not gated on Edit mode. Starting a map is a file operation like Maps
			// and Save, neither of which is gated, and the welcome dialog sends
			// players straight here to name their first one -- where the gate just
			// answered "Switch to Edit mode first" and nothing happened.
			promptNewMap();
		} else if (MapperRadialMenu.ACTION_ONE_WAY.equals(action)) {
			toggleAcceptOneWaySpecials();
		} else if (MapperRadialMenu.ACTION_MOVES.equals(action)) {
			openMoveEffectsEditor();
		} else if (MapperRadialMenu.ACTION_RELAYOUT.equals(action)) {
			if (!requireEditModeToast()) {
				return;
			}
			if (controller != null) {
				toastStatus(controller.relayoutFromExits());
				refreshFromController();
			} else {
				host.runMapCommand("relayout");
				pullSnapshotFromService();
			}
		} else if (MapperRadialMenu.ACTION_MINIMAL.equals(action)) {
			setMinimal(!minimal);
		} else if (MapperRadialMenu.ACTION_OPACITY.equals(action)) {
			promptOpacity();
		} else if (MapperRadialMenu.ACTION_ARROW_LABELS.equals(action)) {
			toggleArrowLabels();
		} else if (MapperRadialMenu.ACTION_WINDOW_ECHO.equals(action)) {
			snapshotEchoWindow = !snapshotEchoWindow;
			host.runMapCommand(snapshotEchoWindow ? "echo on" : "echo off");
			setStickyStatus(snapshotEchoWindow
					? "Window echo on"
					: "Window echo off — status stays on the map");
		} else if (MapperRadialMenu.ACTION_CAPTURE.equals(action)) {
			openCapture();
		} else if (MapperRadialMenu.ACTION_GMCP.equals(action)) {
			snapshotUseGmcp = !snapshotUseGmcp;
			host.runMapCommand("gmcp toggle");
			Toast.makeText(host.getMainWindow(),
					snapshotUseGmcp ? "GMCP room sync ON" : "GMCP room sync off",
					Toast.LENGTH_SHORT).show();
			refreshGmcpSnapshotSoon();
		} else if (MapperRadialMenu.ACTION_GMCP_GROW.equals(action)) {
			snapshotGmcpGrow = !snapshotGmcpGrow;
			snapshotGmcpPolicy = snapshotGmcpGrow
					? MapperController.GMCP_POLICY_SYNC
					: MapperController.GMCP_POLICY_FOLLOW;
			host.runMapCommand("gmcp grow toggle");
			Toast.makeText(host.getMainWindow(),
					snapshotGmcpGrow
							? "GMCP auto-grow ON (sync)"
							: "GMCP grow off (follow only)",
					Toast.LENGTH_LONG).show();
			refreshGmcpSnapshotSoon();
		} else if (MapperRadialMenu.ACTION_LINK_MAP.equals(action)) {
			if (!requireEditModeToast()) {
				return;
			}
			MapTile tile = selectedOrCurrentTile();
			if (tile == null) {
				Toast.makeText(host.getMainWindow(), "Select a tile first",
						Toast.LENGTH_SHORT).show();
			} else {
				promptLinkToMap(tile);
			}
		} else if (MapperRadialMenu.ACTION_ADD_LEVEL.equals(action)) {
			if (!requireEditModeToast()) {
				return;
			}
			MapTile tile = selectedOrCurrentTile();
			if (tile == null) {
				Toast.makeText(host.getMainWindow(), "Select a tile first",
						Toast.LENGTH_SHORT).show();
			} else {
				promptAddLevelFromTile(tile);
			}
		}
	}

	private void openMapsBrowser() {
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		pullSnapshotFromService();
		final String currentName;
		if (controller != null && controller.getMap() != null) {
			currentName = controller.getMap().getName();
		} else if (snapshotMap != null) {
			currentName = snapshotMap.getName();
		} else {
			currentName = null;
		}
		MapperMapsBrowserDialog.show(new MapperMapsBrowserDialog.Host() {
			@Override
			public String getCurrentMapName() {
				return currentName;
			}

			@Override
			public String getWorldHost() {
				return host.getConnectionHost();
			}

			@Override
			public void openMap(String name) {
				if (name == null || name.trim().length() == 0) {
					return;
				}
				host.runMapCommand("load " + name.trim());
				Toast.makeText(host.getMainWindow(), "Opening \"" + name + "\"…",
						Toast.LENGTH_SHORT).show();
				if (overlayRoot != null) {
					overlayRoot.postDelayed(new Runnable() {
						@Override
						public void run() {
							pullSnapshotFromService();
							refreshFromController();
						}
					}, 400);
				}
			}

			@Override
			public String getGameMapState() {
				return snapshotGameMap;
			}

			@Override
			public void openGameMap() {
				host.runMapCommand("game");
			}

			@Override
			public void createNewMap() {
				if (!requireEditModeToast()) {
					return;
				}
				promptNewMap();
			}

			@Override
			public void deleteMap(String name) {
				if (name == null || name.trim().length() == 0) {
					return;
				}
				if (controller != null) {
					toastStatus(controller.deleteMap(name.trim()));
					refreshFromController();
				} else {
					host.runMapCommand("deletemap " + name.trim());
					pullSnapshotFromService();
					refreshFromController();
				}
			}

			@Override
			public android.content.Context getContext() {
				return host.getMainWindow();
			}
		});
	}

	private void openMoveEffectsEditor() {
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		pullSnapshotFromService();
		String initial = snapshotMoveEffects;
		if ((initial == null || initial.trim().length() == 0)
				&& controller != null) {
			initial = controller.getCombinedMoveEffectsDisplay();
		}
		if (initial == null) {
			initial = "";
		}
		MapMoveEffectsDialog dlg = new MapMoveEffectsDialog(activity, initial,
				new MapMoveEffectsDialog.Listener() {
					@Override
					public void onSaveCombinedTable(String combinedTable) {
						String oneLine = combinedTable != null
								? combinedTable.replace('\n', ';').replace('\r', ';')
								: "";
						host.runMapCommand("moves apply " + oneLine);
						snapshotMoveEffects = combinedTable != null
								? combinedTable : "";
						if (controller != null) {
							controller.applyCombinedMoveEffects(combinedTable);
						}
						Toast.makeText(host.getMainWindow(), "Moves saved",
								Toast.LENGTH_SHORT).show();
					}
				});
		dlg.show();
	}

	private boolean isAcceptOneWaySpecials() {
		if (controller != null) {
			return controller.isAcceptOneWaySpecials();
		}
		return sessionAcceptOneWaySpecials;
	}

	private void toggleAcceptOneWaySpecials() {
		boolean next;
		if (controller != null) {
			next = controller.toggleAcceptOneWaySpecials();
		} else {
			next = !sessionAcceptOneWaySpecials;
			sessionAcceptOneWaySpecials = next;
			host.runMapCommand(next ? "oneway on" : "oneway off");
		}
		Toast.makeText(host.getMainWindow(),
				next
						? "1-way ON — specials spawn new tiles"
						: "1-way off — specials close to unique inbound room",
				Toast.LENGTH_LONG).show();
		if (controller == null) {
			pullSnapshotFromService();
		}
	}

	/**
	 * A map name nobody is using yet: {@code default}, else {@code default 2}
	 * and upwards.
	 *
	 * @param activity Context for reading the saved map list.
	 * @return A free name, or plain {@code default} if the list cannot be read.
	 */
	private static String suggestFreeMapName(final MainWindow activity) {
		if (activity == null) {
			return MapperController.DEFAULT_MAP_NAME;
		}
		String base = MapperController.DEFAULT_MAP_NAME;
		if (!MapStore.exists(activity, base)) {
			return base;
		}
		for (int n = 2; n < 100; n++) {
			String candidate = base + " " + n;
			if (!MapStore.exists(activity, candidate)) {
				return candidate;
			}
		}
		return base;
	}

	private void promptNewMap() {
		MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		final android.widget.EditText input = new android.widget.EditText(activity);
		input.setHint("map name");
		input.setSingleLine(true);
		// Suggest a name that is actually free. It used to always offer "default",
		// so anyone who already had a map called default -- which is what the
		// mapper starts you with -- got "already exists, choose another name" and
		// a dialog that would not close, with no hint at what to type instead.
		input.setText(suggestFreeMapName(activity));
		input.selectAll();
		final AlertDialog dlg = new AlertDialog.Builder(activity)
				.setTitle("New map")
				.setMessage("Name must be unique (not already on disk).")
				.setView(input)
				.setPositiveButton("Create", null)
				.setNegativeButton("Cancel", null)
				.create();
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				dlg.getButton(AlertDialog.BUTTON_POSITIVE)
						.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								String name = input.getText() != null
										? input.getText().toString().trim() : "";
								if (name.length() == 0) {
									name = "default";
								}
								if (MapStore.exists(activity, name)) {
									Toast.makeText(activity,
											"Map \"" + MapStore.safeName(name)
													+ "\" already exists — choose another name",
											Toast.LENGTH_LONG).show();
									return;
								}
								dlg.dismiss();
								if (controller != null) {
									toastStatus(controller.newMap(name));
									refreshFromController();
								} else {
									host.runMapCommand("new " + name);
									pullSnapshotFromService();
								}
								markMapperOnboardingDone(activity);
							}
						});
			}
		});
		dlg.show();
	}

	/** Browse/go to unanchored root level (index 0, or first without anchor). */
	private void runGoRootLevel() {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null || map.getLevels() == null || map.getLevels().isEmpty()) {
			Toast.makeText(host.getMainWindow(), "No levels", Toast.LENGTH_SHORT).show();
			return;
		}
		MapLevel root = null;
		for (MapLevel level : map.getLevels()) {
			if (level == null) {
				continue;
			}
			String anchor = level.getAnchorTileId();
			if (anchor == null || anchor.length() == 0) {
				if (level.getIndex() == 0) {
					root = level;
					break;
				}
				if (root == null) {
					root = level;
				}
			}
		}
		if (root == null) {
			root = map.getLevels().get(0);
		}
		if (root == null || root.getId() == null) {
			Toast.makeText(host.getMainWindow(), "No root level", Toast.LENGTH_SHORT).show();
			return;
		}
		runBrowseLevel(root.getId());
	}

	/** Return to the anchor tile of the current level, if any. */
	private void runGoToEntrance() {
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null) {
			Toast.makeText(host.getMainWindow(), "No map", Toast.LENGTH_SHORT).show();
			return;
		}
		MapLevel current = map.findLevel(map.getCurrentLevelId());
		if (current == null) {
			Toast.makeText(host.getMainWindow(), "No current level", Toast.LENGTH_SHORT).show();
			return;
		}
		String anchorId = current.getAnchorTileId();
		if (anchorId == null || anchorId.length() == 0) {
			Toast.makeText(host.getMainWindow(), "No entrance anchor on this floor",
					Toast.LENGTH_SHORT).show();
			return;
		}
		MapTile door = map.findTile(anchorId);
		if (door == null) {
			Toast.makeText(host.getMainWindow(), "Anchor tile missing",
					Toast.LENGTH_SHORT).show();
			return;
		}
		if (door.getLevelId() != null) {
			runBrowseLevel(door.getLevelId());
		}
		runSetHere(door.getId());
		if (mapperView != null) {
			mapperView.centerOnTile(door);
		}
	}

	/**
	 * Delete current level — requires Edit mode; confirms then calls
	 * {@link MapperController#deleteLevel}.
	 */
	private void confirmDeleteCurrentLevel() {
		if (!isControllerEditMode()) {
			Toast.makeText(host.getMainWindow(),
					"Switch to Edit mode first",
					Toast.LENGTH_SHORT).show();
			return;
		}
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		if (map == null) {
			Toast.makeText(host.getMainWindow(), "No map", Toast.LENGTH_SHORT).show();
			return;
		}
		MapLevel current = map.findLevel(map.getCurrentLevelId());
		if (current == null) {
			Toast.makeText(host.getMainWindow(), "No current level", Toast.LENGTH_SHORT).show();
			return;
		}
		confirmDeleteLevel(current.getId());
	}

	private void runBrowseLevel(String levelId) {
		if (levelId == null || levelId.length() == 0) {
			return;
		}
		if (controller != null) {
			toastStatus(controller.browseLevel(levelId));
			refreshFromController();
			return;
		}
		MudMap map = snapshotMap;
		MapLevel level = map != null ? map.findLevel(levelId) : null;
		if (level != null) {
			String name = level.getName() != null ? level.getName() : level.getId();
			host.runMapCommand("level set " + name);
			pullSnapshotFromService();
		} else {
			Toast.makeText(host.getMainWindow(), "Unknown level", Toast.LENGTH_SHORT).show();
		}
	}

	private void runFloorUp() {
		if (controller != null) {
			toastStatus(controller.levelNext());
			refreshFromController();
		} else {
			host.runMapCommand("level next");
			pullSnapshotFromService();
		}
	}

	private void runFloorDown() {
		if (controller != null) {
			toastStatus(controller.levelPrev());
			refreshFromController();
		} else {
			host.runMapCommand("level prev");
			pullSnapshotFromService();
		}
	}

	public void refreshFromController() {
		if (mapperView == null) {
			return;
		}
		MudMap map = snapshotMap;
		if (map == null && controller != null) {
			map = controller.getMap();
		}
		if (map == null) {
			if (titleView != null) {
				refreshTitleOnly();
			}
			shownGameFloor = null;
			mapperView.setTiles(new ArrayList<MapTile>());
			mapperView.setTileIndex(new HashMap<String, MapTile>());
			mapperView.setLevelIndex(new HashMap<String, MapLevel>());
			return;
		}
		if (!linkEditMode && !drawEditMode) {
			refreshTitleOnly();
		}
		// A floor of the game's map never changes, so a step on it only moves Here.
		String floor = map.isReadOnly()
				? map.getSourceFile().getPath() + "\n" + snapshotNotesStamp + "\n"
						+ map.getCurrentLevelId() : null;
		if (floor == null || !floor.equals(shownGameFloor)) {
			mapperView.setTileIndex(buildTileIndex(map));
			mapperView.setLevelIndex(buildLevelIndex(map));
			mapperView.setTiles(tilesOnCurrentLevel(map));
			mapperView.setMarkNotes(floor != null);
			shownGameFloor = floor;
		}
		mapperView.setCurrentTileId(map.getCurrentTileId());
		mapperView.setSelectedTileId(selectedTileId);
		boolean follow = controller != null ? controller.isFollowPlayer() : snapshotFollow;
		mapperView.setFollowMode(follow);
		mapperView.setTileDragEnabled(isControllerEditMode());
		applyOpacity();
		updateEditModeToggleUi();
		rebuildToolbar();
	}

	private boolean isControllerEditMode() {
		if (controller != null) {
			return controller.isEditMode();
		}
		return sessionEditMode;
	}

	/**
	 * Title-bar Browse|Edit segmented control. Switching to Browse force-offs
	 * Draw and Links tools. When the map engine lives in the service process
	 * (controller == null), flip a local flag and send {@code .map mode …}.
	 */
	private void setEditModeFromUi(final boolean edit) {
		if (isControllerEditMode() == edit) {
			updateEditModeToggleUi();
			return;
		}
		if (edit && refuseGameMapEdit()) {
			updateEditModeToggleUi();
			return;
		}
		sessionEditMode = edit;
		if (controller != null) {
			controller.setEditMode(edit);
		} else {
			host.runMapCommand(edit ? "mode edit" : "mode browse");
		}
		if (!edit) {
			forceOffDrawAndLinks();
			if (mapperView != null) {
				mapperView.setTileDragEnabled(false);
			}
		} else if (mapperView != null) {
			mapperView.setTileDragEnabled(true);
		}
		updateEditModeToggleUi();
		setStickyStatus(edit ? "Edit mode" : "Browse mode (view only)");
		if (controller != null) {
			if (!linkEditMode && !drawEditMode) {
				refreshFromController();
			}
		} else if (overlayRoot != null) {
			// Service applies .map mode asynchronously — an immediate snapshot
			// still has editMode=false and would clobber sessionEditMode.
			final boolean wantEdit = edit;
			overlayRoot.postDelayed(new Runnable() {
				@Override
				public void run() {
					pullSnapshotFromService();
					sessionEditMode = wantEdit;
					updateEditModeToggleUi();
				}
			}, 250);
		}
	}

	private void forceOffDrawAndLinks() {
		boolean changed = false;
		if (drawEditMode) {
			drawEditMode = false;
			changed = true;
			if (mapperView != null) {
				mapperView.setShowGrid(false);
			}
		}
		if (linkEditMode) {
			linkEditMode = false;
			linkFromTileId = null;
			changed = true;
		}
		if (changed) {
			updateTitleForLinkMode();
			rebuildToolbar();
		}
	}

	private void updateEditModeToggleUi() {
		boolean edit = isControllerEditMode();
		final int active = 0xFFE8C547;
		final int inactive = 0xFF888888;
		final int activeBg = 0x33000000;
		final int clearBg = 0x00000000;
		if (modeBrowseBtn != null) {
			modeBrowseBtn.setTextColor(edit ? inactive : active);
			modeBrowseBtn.setBackgroundColor(edit ? clearBg : activeBg);
			modeBrowseBtn.getPaint().setFakeBoldText(!edit);
			modeBrowseBtn.invalidate();
		}
		if (modeEditBtn != null) {
			modeEditBtn.setTextColor(edit ? active : inactive);
			modeEditBtn.setBackgroundColor(edit ? activeBg : clearBg);
			modeEditBtn.getPaint().setFakeBoldText(edit);
			modeEditBtn.invalidate();
		}
	}

	private String formatTitleBreadcrumb(MudMap map) {
		String name = map.getName() != null ? map.getName() : "Map";
		String level = "?";
		MapLevel l = map.findLevel(map.getCurrentLevelId());
		if (l != null && l.getName() != null) {
			level = l.getName();
		} else if (l != null) {
			level = Integer.toString(l.getIndex());
		}
		boolean rec = controller != null ? controller.isRecording() : snapshotRecording;
		String recMark = rec ? " [REC]" : "";
		String modeMark = isControllerEditMode() ? "[Edit] " : "[Browse] ";
		String base = modeMark + name + " · L" + level;
		String anchorId = l != null ? l.getAnchorTileId() : null;
		if (anchorId != null && anchorId.length() > 0) {
			MapTile anchor = map.findTile(anchorId);
			String via = shortTileLabel(anchor);
			base = base + " ← " + via;
		}
		int openConflicts = countOpenConflicts(map);
		if (openConflicts > 0) {
			base = base + " ⚠" + openConflicts;
		}
		if (isControllerEditMode() && controller != null) {
			int undo = controller.getUndoDepth();
			if (undo > 0) {
				base = base + " ·↺" + undo;
			}
		}
		return base + recMark;
	}

	private static int countOpenConflicts(MudMap map) {
		if (map == null || map.getConflicts() == null) {
			return 0;
		}
		int n = 0;
		for (MapConflict c : map.getConflicts()) {
			if (c != null && !c.isResolved()) {
				n++;
			}
		}
		return n;
	}

	/**
	 * First-open intro until the player names/creates a map.
	 * Empty auto-{@code default} maps always get the intro (even if a stale
	 * onboarding pref was set), so a blank new session still coaches.
	 */
	private void maybeShowMapperIntro() {
		if (!visible || mapperIntroShownThisOpen || gameAreaPending) {
			return;
		}
		final MainWindow activity = host.getMainWindow();
		if (activity == null || activity.isFinishing()) {
			return;
		}
		MudMap map = snapshotMap;
		if (map == null && controller != null) {
			map = controller.getMap();
		}
		if (map == null) {
			// We do not know yet -- the map lives in the service and the snapshot
			// has not arrived. Not knowing is not the same as it being empty, and
			// treating it as empty greeted people who had a full map with "welcome
			// to the mapper" every time they opened it. Leave the shown-this-open
			// flag alone so this is reconsidered once the snapshot lands.
			return;
		}
		if (mapHasTiles(map)) {
			markMapperOnboardingDone(activity);
			return;
		}
		if (isEmptyStarterMap(map)) {
			final MainWindow activityForDisk = activity;
			final String mudHost = host.getConnectionHost();
			final String onDisk = bestSavedMapForHost(activityForDisk, mudHost);
			if (onDisk != null) {
				mapperIntroShownThisOpen = true;
				host.runMapCommand("load " + onDisk);
				if (overlayRoot != null) {
					overlayRoot.postDelayed(new Runnable() {
						@Override
						public void run() {
							pullSnapshotFromService();
							refreshFromController();
							MudMap refreshed = snapshotMap;
							if (refreshed == null && controller != null) {
								refreshed = controller.getMap();
							}
							if (mapHasTiles(refreshed)) {
								markMapperOnboardingDone(activityForDisk);
							} else {
								mapperIntroShownThisOpen = false;
								maybeShowMapperIntro();
							}
						}
					}, 450);
				}
				return;
			}
			// Still on blank default — keep coaching even if pref was set early.
			clearMapperOnboardingDone(activity);
		} else if (isMapperOnboardingDone(activity)) {
			return;
		}
		mapperIntroShownThisOpen = true;
		android.util.Log.i("BlowTorch", "mapper intro: showing (map="
				+ (map != null ? map.getName() : "null") + ")");
		setStickyStatus("Name your map to get started");
		showMapperIntroDialog(activity);
	}

	/** Saved map on disk for this world with the most tiles, or null. */
	private static String bestSavedMapForHost(final MainWindow activity,
			final String mudHost) {
		if (activity == null || mudHost == null || mudHost.trim().length() == 0) {
			return null;
		}
		List<String> names = MapStore.listMapsForHost(activity, mudHost.trim());
		String best = null;
		int bestTiles = 0;
		for (String name : names) {
			int n = MapStore.tileCountOf(activity, name);
			if (n > bestTiles) {
				bestTiles = n;
				best = name;
			}
		}
		return bestTiles > 0 ? best : null;
	}

	/** Blank in-memory/auto map: no tiles, name empty or {@code default}. */
	private static boolean isEmptyStarterMap(MudMap map) {
		if (mapHasTiles(map)) {
			return false;
		}
		if (map == null) {
			return true;
		}
		String name = map.getName();
		return name == null || name.trim().length() == 0
				|| "default".equalsIgnoreCase(name.trim());
	}

	private static boolean mapHasTiles(MudMap map) {
		return map != null && map.getTiles() != null && !map.getTiles().isEmpty();
	}

	private static boolean isMapperOnboardingDone(MainWindow activity) {
		if (activity == null) {
			return true;
		}
		return activity.getSharedPreferences(PREFS_MAPPER_ONBOARDING, 0)
				.getBoolean(PREF_MAPPER_ONBOARDING_DONE, false);
	}

	private static void markMapperOnboardingDone(MainWindow activity) {
		if (activity == null) {
			return;
		}
		activity.getSharedPreferences(PREFS_MAPPER_ONBOARDING, 0)
				.edit()
				.putBoolean(PREF_MAPPER_ONBOARDING_DONE, true)
				.apply();
	}

	private static void clearMapperOnboardingDone(MainWindow activity) {
		if (activity == null) {
			return;
		}
		activity.getSharedPreferences(PREFS_MAPPER_ONBOARDING, 0)
				.edit()
				.putBoolean(PREF_MAPPER_ONBOARDING_DONE, false)
				.apply();
	}

	private void showMapperIntroDialog(final MainWindow activity) {
		if (activity == null || activity.isFinishing()) {
			return;
		}
		String message = "MUD maps differ a lot — room layout, exits, and whether the "
				+ "server sends Room.Info over GMCP.\n\n"
				+ "This mapper is experimental and may have bugs. Please report issues "
				+ "on GitHub:\n"
				+ MAPPER_ISSUES_URL
				+ "\n\nStart by naming your new map.";
		try {
			AlertDialog dlg = new AlertDialog.Builder(activity)
					.setTitle("Welcome to the mapper")
					.setMessage(message)
					.setCancelable(true)
					.setPositiveButton("Name my map…", new DialogInterface.OnClickListener() {
						@Override
						public void onClick(DialogInterface dialog, int which) {
							promptFirstMapName(activity);
						}
					})
					.setNegativeButton("Later", null)
					.create();
			dlg.show();
		} catch (Exception e) {
			android.util.Log.e("BlowTorch", "mapper intro dialog failed", e);
			Toast.makeText(activity,
					"Mapper is experimental — use More → New map to name it. "
							+ "Bugs: " + MAPPER_ISSUES_URL,
					Toast.LENGTH_LONG).show();
		}
	}

	private void promptFirstMapName(final MainWindow activity) {
		final EditText input = new EditText(activity);
		input.setHint("map name");
		input.setSingleLine(true);
		input.setText("");
		final AlertDialog dlg = new AlertDialog.Builder(activity)
				.setTitle("Name your new map")
				.setMessage("Pick a unique name for this world (saved under /BlowTorch/maps/).")
				.setView(input)
				.setPositiveButton("Create", null)
				.setNegativeButton("Back", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						// Re-show intro next open until a map is created.
						mapperIntroShownThisOpen = false;
						showMapperIntroDialog(activity);
					}
				})
				.create();
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				dlg.getButton(AlertDialog.BUTTON_POSITIVE)
						.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								String name = input.getText() != null
										? input.getText().toString().trim() : "";
								if (name.length() == 0) {
									Toast.makeText(activity, "Enter a map name",
											Toast.LENGTH_SHORT).show();
									return;
								}
								if (MapStore.exists(activity, name)) {
									Toast.makeText(activity,
											"Map \"" + MapStore.safeName(name)
													+ "\" already exists — choose another name",
											Toast.LENGTH_LONG).show();
									return;
								}
								dlg.dismiss();
								if (controller != null) {
									toastStatus(controller.newMap(name));
									refreshFromController();
								} else {
									host.runMapCommand("new " + name);
									pullSnapshotFromService();
								}
								markMapperOnboardingDone(activity);
								showMapperStartChoices(activity);
							}
						});
			}
		});
		dlg.show();
	}

	private void showMapperStartChoices(final MainWindow activity) {
		// Same order as Help → Mapper "Which way of mapping fits your world".
		final CharSequence[] items = new CharSequence[] {
				"Use GMCP Room.Info (the game sends rooms)",
				"Room ids in the game text (no GMCP; Record stays off)",
				"Record while walking (no room ids at all)",
				"Draw tiles by hand"
		};
		new AlertDialog.Builder(activity)
				.setTitle("How do you want to map?")
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which == 1) {
							enterEditForTextCapture(activity);
						} else if (which == 2) {
							enterEditAndRecord();
						} else if (which == 3) {
							enterEditAndDraw();
						} else if (which == 0) {
							if (!snapshotUseGmcp) {
								snapshotUseGmcp = true;
								host.runMapCommand("gmcp on");
							}
							// Browse draws no new rooms.
							sessionEditMode = true;
							if (controller != null) {
								controller.setEditMode(true);
							} else {
								host.runMapCommand("mode edit");
							}
							updateEditModeToggleUi();
							setStickyStatus("Edit — GMCP Room.Info on, walk to grow the map");
						}
					}
				})
				.setNegativeButton("Close", null)
				.show();
	}

	/** Switch to Edit and turn on Draw (avoids stale snapshot clobbering Edit). */
	private void enterEditAndDraw() {
		sessionEditMode = true;
		if (controller != null) {
			controller.setEditMode(true);
		} else {
			host.runMapCommand("mode edit");
		}
		if (linkEditMode) {
			linkEditMode = false;
			linkFromTileId = null;
		}
		drawEditMode = true;
		if (mapperView != null) {
			mapperView.setShowGrid(true);
			mapperView.setTileDragEnabled(true);
		}
		updateEditModeToggleUi();
		updateTitleForDrawMode();
		rebuildToolbar();
		setStickyStatus("Draw: tap empty cell to place · long-press = Here");
	}

	/** Text mapping draws on its own; only Edit is needed, and Record must be off. */
	private void enterEditForTextCapture(final MainWindow activity) {
		if (!isTextCaptureNow()) {
			Toast.makeText(activity, "Set Options → Mapper → Capture room ID regex, then switch"
					+ " to Edit and walk; leave Record off. ⋮ → Help → Mapper has examples.",
					Toast.LENGTH_LONG).show();
			return;
		}
		sessionEditMode = true;
		if (controller != null) {
			controller.setEditMode(true);
		} else {
			host.runMapCommand("mode edit");
		}
		if (isRecordingNow()) {
			runToolbarAction("rec");
		}
		updateEditModeToggleUi();
		setStickyStatus("Edit — walk; the room id lines draw the map. Record stays off.");
	}

	/** Switch to Edit and start recording. */
	private void enterEditAndRecord() {
		sessionEditMode = true;
		if (controller != null) {
			controller.setEditMode(true);
		} else {
			host.runMapCommand("mode edit");
		}
		updateEditModeToggleUi();
		if (mapperView != null) {
			mapperView.setTileDragEnabled(true);
		}
		runToolbarAction("rec");
		setStickyStatus("Edit + Record — walk to grow the map");
	}

	private Map<String, MapTile> buildTileIndex(MudMap map) {
		HashMap<String, MapTile> byId = new HashMap<String, MapTile>();
		if (map == null || map.getTiles() == null) {
			return byId;
		}
		for (MapTile t : map.getTiles()) {
			if (t != null && t.getId() != null) {
				byId.put(t.getId(), t);
			}
		}
		return byId;
	}

	private Map<String, MapLevel> buildLevelIndex(MudMap map) {
		HashMap<String, MapLevel> byId = new HashMap<String, MapLevel>();
		if (map == null || map.getLevels() == null) {
			return byId;
		}
		for (MapLevel level : map.getLevels()) {
			if (level != null && level.getId() != null) {
				byId.put(level.getId(), level);
			}
		}
		return byId;
	}

	/**
	 * Visually switch the overlay to a linked map file (portal ○ badge).
	 * Saves the current map first so you do not lose edits.
	 */
	private void openLinkedMapVisual(final String mapName, final String viaCmd) {
		if (mapName == null || mapName.trim().length() == 0) {
			return;
		}
		final String name = mapName.trim();
		MainWindow activity = host.getMainWindow();
		if (controller != null) {
			toastStatus(controller.save());
			toastStatus(controller.openMap(name));
			selectedTileId = null;
			refreshFromController();
			if (mapperView != null) {
				mapperView.post(new Runnable() {
					@Override
					public void run() {
						MudMap m = controller.getMap();
						if (m == null || mapperView == null) {
							return;
						}
						MapTile here = m.findTile(m.getCurrentTileId());
						if (here != null) {
							mapperView.setFollowMode(false);
							mapperView.centerOnTile(here);
						}
					}
				});
			}
		} else {
			host.runMapCommand("save");
			host.runMapCommand("load " + name);
			selectedTileId = null;
			pullSnapshotFromService();
		}
		String via = viaCmd != null && viaCmd.trim().length() > 0
				? " via " + viaCmd.trim() : "";
		if (activity != null) {
			Toast.makeText(activity, "→ map:" + name + via, Toast.LENGTH_SHORT).show();
		}
	}

	/**
	 * Jump camera / Here to an inter-level exit destination and toast the level name.
	 */
	private void jumpToInterLevelDest(final MapTile dest) {
		if (dest == null) {
			return;
		}
		selectedTileId = dest.getId();
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		String levelName = "?";
		if (map != null) {
			MapLevel destLevel = map.findLevel(dest.getLevelId());
			if (destLevel != null && destLevel.getName() != null
					&& destLevel.getName().length() > 0) {
				levelName = destLevel.getName();
			} else if (destLevel != null) {
				levelName = "L" + destLevel.getIndex();
			}
		}
		if (controller != null) {
			// Browse to dest level for camera, then Set Here on the exit target.
			controller.browseLevel(dest.getLevelId());
			controller.setHere(dest.getId());
			refreshFromController();
		} else {
			// Service owns the map — setHere also switches currentLevelId.
			runSetHere(dest.getId());
		}
		final String destId = dest.getId();
		final String toastLevel = levelName;
		if (mapperView != null) {
			mapperView.post(new Runnable() {
				@Override
				public void run() {
					MudMap m = controller != null ? controller.getMap() : snapshotMap;
					MapTile t = m != null ? m.findTile(destId) : null;
					if (t == null) {
						return;
					}
					mapperView.setSelectedTileId(t.getId());
					mapperView.setFollowMode(false);
					mapperView.centerOnTile(t);
				}
			});
		}
		Toast.makeText(host.getMainWindow(), "→ " + toastLevel, Toast.LENGTH_SHORT).show();
	}

	private void refreshGmcpSnapshotSoon() {
		if (overlayRoot == null) {
			pullSnapshotFromService();
			return;
		}
		overlayRoot.postDelayed(new Runnable() {
			@Override
			public void run() {
				pullSnapshotFromService();
			}
		}, 250);
	}

	private void maybeShowPendingGmcpConflict(final org.json.JSONObject pending) {
		if (pending == null) {
			lastShownGmcpConflictKey = null;
			return;
		}
		final String tileId = pending.optString("tileId", "");
		final String kind = pending.optString("kind", "");
		final String message = pending.optString("message", "GMCP layout conflict");
		String key = tileId + "|" + kind + "|" + message;
		if (key.equals(lastShownGmcpConflictKey)) {
			return;
		}
		final MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		lastShownGmcpConflictKey = key;
		// The first four settle this one conflict. The last two are for when the
		// map is going wrong faster than it can be answered: a conflict usually
		// means the next few rooms will be wrong too, and having to leave the
		// dialog, find the menu and stop recording lets that happen meanwhile.
		final CharSequence[] choices = new CharSequence[] {
				"Apply",
				"Keep mine",
				"Apply all (this session)",
				"Keep all (this session)",
				"Undo last change",
				"Stop: recording and GMCP sync off"
		};
		new AlertDialog.Builder(activity)
				.setTitle("GMCP map conflict")
				.setMessage(message)
				.setItems(choices, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						lastShownGmcpConflictKey = null;
						// A load already running still holds this question.
						refresher.supersede();
						if (which == 0) {
							host.runMapCommand("gmcp apply");
						} else if (which == 1) {
							host.runMapCommand("gmcp keep");
						} else if (which == 2) {
							host.runMapCommand("gmcp applyall");
						} else if (which == 3) {
							host.runMapCommand("gmcp keepall");
						} else if (which == 4) {
							// Settle the prompt with "keep mine" first so it does not
							// fire again, then step back past the change that caused
							// it. Applying and then undoing would fight each other.
							host.runMapCommand("gmcp keep");
							host.runMapCommand("undo");
						} else {
							host.runMapCommand("gmcp keep");
							host.runMapCommand("record off");
							host.runMapCommand("gmcp off");
						}
						refreshGmcpSnapshotSoon();
					}
				})
				.setNegativeButton(android.R.string.cancel,
						new DialogInterface.OnClickListener() {
							@Override
							public void onClick(DialogInterface dialog, int which) {
								lastShownGmcpConflictKey = null;
							}
						})
				.show();
	}

	/**
	 * Pull JSON from the service process and apply it to the overlay.
	 * @return true when the snapshot was applied, including its map refresh
	 */
	public boolean pullSnapshotFromService() {
		refresher.supersede();
		Snapshot loaded = loadSnapshot();
		return loaded != null && applySnapshot(loaded);
	}

	/**
	 * The service says the map changed: once per room walked. Measured on an
	 * emulator with 500 rooms: pulling it here cost the UI thread 145 ms a room,
	 * with the map closed (issue #11).
	 */
	public void onServiceMapChanged(final boolean conflictPending) {
		// A question already shown: only a snapshot can say it is settled. The hint
		// may come from another connected world.
		if (MapSnapshotRefresher.hintNeedsSnapshot(visible, visibilityRestored,
				conflictPending || lastShownGmcpConflictKey != null)) {
			refresher.request();
		}
	}

	private String snapshotGameMap = GameMap.NONE;
	private boolean snapshotWalking;
	private String snapshotWalkStatus = "";
	/** Where the player is, which the area on screen need not show. */
	private String snapshotPlayerRoom;
	private String snapshotNotesFile = "";
	private String snapshotNotesStamp = "";
	/** File and floor of the game's map that {@link #mapperView} holds, or null. */
	private String shownGameFloor;

	private static final class Snapshot {
		final org.json.JSONObject root;
		final MudMap map;

		Snapshot(final org.json.JSONObject root, final MudMap map) {
			this.root = root;
			this.map = map;
		}
	}

	private static final java.util.concurrent.Executor SNAPSHOT_LOADER =
			java.util.concurrent.Executors.newSingleThreadExecutor(
					new java.util.concurrent.ThreadFactory() {
						@Override
						public Thread newThread(final Runnable r) {
							Thread t = new Thread(r, "bt-map-snapshot");
							t.setDaemon(true);
							return t;
						}
					});

	private final android.os.Handler snapshotHandler =
			new android.os.Handler(android.os.Looper.getMainLooper());

	private final MapSnapshotRefresher<Snapshot> refresher =
			new MapSnapshotRefresher<Snapshot>(new MapSnapshotRefresher.Source<Snapshot>() {
				@Override
				public Snapshot load() {
					return loadSnapshot();
				}

				@Override
				public void apply(final Snapshot loaded) {
					MainWindow activity = host != null ? host.getMainWindow() : null;
					if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
						return;
					}
					applySnapshot(loaded);
				}

				@Override
				public String world() {
					return host != null ? host.getConnectionHost() : null;
				}
			}, SNAPSHOT_LOADER, new java.util.concurrent.Executor() {
				@Override
				public void execute(final Runnable r) {
					snapshotHandler.post(r);
				}
			});

	/** Any thread: touches no field but {@link #host}. */
	private Snapshot loadSnapshot() {
		if (host == null) {
			return null;
		}
		try {
			String json = host.fetchMapperSnapshotJson();
			if (json == null || json.length() == 0) {
				return null;
			}
			org.json.JSONObject root = new org.json.JSONObject(json);
			MudMap map = MapStore.fromJson(root);
			String areaFile = root.optString("areaFile", "");
			if (areaFile.length() > 0 && !addGameArea(map, new java.io.File(areaFile),
					root.optString("notesFile", ""), root.optString("notesStamp", ""))) {
				return null;
			}
			return new Snapshot(root, map);
		} catch (Exception e) {
			android.util.Log.w("BlowTorch", "mapper snapshot parse failed", e);
			return null;
		}
	}

	/** The last area of the game's map read from disk. Its rooms are shared and never changed. */
	private volatile GameArea gameArea;

	private static final class GameArea {
		final MudMap map;
		final GameNotes notes;
		final String stamp;

		GameArea(final MudMap map, final GameNotes notes, final String stamp) {
			this.map = map;
			this.notes = notes;
			this.stamp = stamp;
		}
	}

	/** The service shows the game's map and {@link #snapshotMap} is still an older one. */
	private boolean gameAreaPending;

	/** @return false when the area is still to be read, which is not done on the UI thread */
	private boolean addGameArea(final MudMap map, final java.io.File file, final String notesFile,
			final String stamp) throws Exception {
		GameArea area = gameArea;
		if (area == null || !file.equals(area.map.getSourceFile()) || !stamp.equals(area.stamp)) {
			if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
				gameAreaPending = true;
				refresher.request();
				return false;
			}
			MudMap read = GameMapStore.loadArea(file);
			GameNotes notes = GameMap.readNotes(new java.io.File(notesFile));
			notes.applyTo(read);
			area = new GameArea(read, notes, stamp);
			gameArea = area;
		}
		map.setSourceFile(file);
		map.setLevels(area.map.getLevels());
		map.setTiles(area.map.getTiles());
		return true;
	}

	private boolean applySnapshot(final Snapshot loaded) {
		try {
			org.json.JSONObject root = loaded.root;
			snapshotRecording = root.optBoolean("recording", false);
			snapshotFollow = root.optBoolean("follow", true);
			sessionEditMode = root.optBoolean("editMode", sessionEditMode);
			sessionAcceptOneWaySpecials = root.optBoolean("acceptOneWaySpecials",
					sessionAcceptOneWaySpecials);
			snapshotUseGmcp = root.optBoolean("useGmcp", snapshotUseGmcp);
			snapshotGmcpGrow = root.optBoolean("gmcpGrow", snapshotGmcpGrow);
			snapshotEchoWindow = root.optBoolean("echoWindow", snapshotEchoWindow);
			snapshotTextCapture = root.optBoolean("textCapture", false);
			snapshotGmcpPolicy = root.optString("gmcpPolicy", snapshotGmcpPolicy);
			if (snapshotGmcpPolicy == null || snapshotGmcpPolicy.length() == 0) {
				snapshotGmcpPolicy = snapshotGmcpGrow
						? MapperController.GMCP_POLICY_SYNC
						: MapperController.GMCP_POLICY_FOLLOW;
			}
			maybeShowPendingGmcpConflict(root.optJSONObject("pendingGmcpConflict"));
			snapshotOpacity = root.optInt("opacity", 85);
			if (root.has("preferFloat")) {
				fullscreen = !root.optBoolean("preferFloat", true);
			}
			String tb = root.optString("toolbar", "");
			if (tb != null && tb.length() > 0) {
				snapshotToolbar = tb;
			}
			String me = root.optString("moveEffects", "");
			if (me != null) {
				snapshotMoveEffects = me;
			}
			if (me != null && me.trim().length() > 0 && controller != null) {
				// UI-side copy when a live controller exists in-process.
				controller.applyCombinedMoveEffects(me);
			}
			snapshotMap = loaded.map;
			gameAreaPending = false;
			snapshotGameMap = root.optString("gameMap", GameMap.NONE);
			snapshotPlayerRoom = root.optString("gameRoom", "");
			snapshotNotesFile = root.optString("notesFile", "");
			snapshotNotesStamp = root.optString("notesStamp", "");
			snapshotWalking = root.optBoolean("walking", false);
			String walk = root.optString("walkStatus", "");
			if (!walk.equals(snapshotWalkStatus)) {
				snapshotWalkStatus = walk;
				setStickyStatus(walk);
			}
			if (mapperView != null && loaded.map.isReadOnly()) {
				List<String> route = new ArrayList<String>();
				org.json.JSONArray ahead = root.optJSONArray("route");
				for (int i = 0; ahead != null && i < ahead.length(); i++) {
					route.add(ahead.optString(i));
				}
				mapperView.setPathHighlight(route);
			}
			// Now the world is known, so a deferred restore can finally run.
			restoreVisibility();
			restoreFloatGeometry();
			applyOpacity();
			applyLayoutMode();
			refreshFromController();
			return true;
		} catch (Exception e) {
			android.util.Log.w("BlowTorch", "mapper snapshot apply failed", e);
			return false;
		}
	}

	private List<MapTile> tilesOnCurrentLevel(MudMap map) {
		ArrayList<MapTile> out = new ArrayList<MapTile>();
		if (map == null) {
			return out;
		}
		String level = map.getCurrentLevelId();
		for (MapTile t : map.getTiles()) {
			if (t == null) {
				continue;
			}
			if (level == null || level.equals(t.getLevelId())) {
				out.add(t);
			}
		}
		return out;
	}

	@Override
	public void openMapUi() {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				open();
			}
		});
	}

	@Override
	public void closeMapUi() {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				close();
			}
		});
	}

	@Override
	public void toggleMapUi() {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				toggle();
			}
		});
	}

	@Override
	public void setMapMode(final boolean fullscreenMode) {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				setFullscreen(fullscreenMode);
			}
		});
	}

	@Override
	public void centerOnPlayer() {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				if (mapperView != null) {
					mapperView.setFollowMode(true);
					mapperView.centerOnCurrentTile(true);
				}
			}
		});
	}

	@Override
	public void zoomMap(final String action) {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				if (mapperView == null || action == null) {
					return;
				}
				String a = action.trim().toLowerCase(java.util.Locale.US);
				if (a.equals("in") || a.equals("+")) {
					mapperView.zoomIn();
				} else if (a.equals("out") || a.equals("-")) {
					mapperView.zoomOut();
				} else if (a.equals("reset") || a.equals("1") || a.equals("100%")) {
					mapperView.zoomReset();
				} else {
					try {
						mapperView.zoomBy(Float.parseFloat(a));
					} catch (NumberFormatException ignored) {
					}
				}
			}
		});
	}

	@Override
	public void onMapModelChanged() {
		runOnUi(new Runnable() {
			@Override
			public void run() {
				boolean pulled = pullSnapshotFromService();
				if (!isControllerEditMode()) {
					forceOffDrawAndLinks();
				}
				// The snapshot refresh already painted the tiles. forceOffDrawAndLinks
				// rebuilds the toolbar itself when Draw or Links were on.
				if (!pulled) {
					refreshFromController();
				}
			}
		});
	}

	@Override
	public void onMapperChanged() {
		onMapModelChanged();
	}


	private void setChromeVisible(boolean visibleTools) {
		chromeVisible = visibleTools;
		applyChromeVisibility();
	}

	private void applyChromeVisibility() {
		boolean showTools = chromeVisible && !minimal;
		if (bottomChrome != null) {
			bottomChrome.setVisibility(showTools ? View.VISIBLE : View.GONE);
		}
		if (chromeToggleBtn != null) {
			chromeToggleBtn.setText(chromeVisible ? "▾ tools" : "▸ tools");
		}
		MapperMapHolderAnchors next = MapperMapHolderAnchors.of(minimal, showTools);
		if (next.sameAs(appliedMapHolderAnchors)) {
			return;
		}
		View mapHolder = overlayRoot != null
				? overlayRoot.findViewById(R.id.mapper_map_holder) : null;
		if (mapHolder == null
				|| !(mapHolder.getLayoutParams() instanceof RelativeLayout.LayoutParams)) {
			return;
		}
		RelativeLayout.LayoutParams mp =
				(RelativeLayout.LayoutParams) mapHolder.getLayoutParams();
		if (minimal) {
			mp.removeRule(RelativeLayout.BELOW);
			mp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
		} else {
			mp.removeRule(RelativeLayout.ALIGN_PARENT_TOP);
			mp.addRule(RelativeLayout.BELOW, R.id.mapper_title_bar);
		}
		if (showTools) {
			mp.removeRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
			mp.addRule(RelativeLayout.ABOVE, R.id.mapper_bottom_chrome);
		} else {
			mp.removeRule(RelativeLayout.ABOVE);
			mp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
		}
		// The holder already owns this object. A second setLayoutParams would
		// request another layout beside the overlay write in applyLayoutMode.
		appliedMapHolderAnchors = next;
		if (overlayRoot != null) {
			overlayRoot.requestLayout();
		}
	}

	/** Pick opacity from a list — no step-cycling through near-invisible. */
	private void promptOpacity() {
		final MainWindow activity = host.getMainWindow();
		if (activity == null) {
			return;
		}
		final int[] steps = new int[] { 100, 90, 80, 70, 60, 50 };
		final int cur = currentOpacityPercent();
		CharSequence[] labels = new CharSequence[steps.length];
		int checked = 0;
		int bestDist = Integer.MAX_VALUE;
		for (int i = 0; i < steps.length; i++) {
			labels[i] = steps[i] + "%";
			int dist = Math.abs(steps[i] - cur);
			if (dist < bestDist) {
				bestDist = dist;
				checked = i;
			}
		}
		new AlertDialog.Builder(activity)
				.setTitle("Map opacity (now " + cur + "%)")
				.setSingleChoiceItems(labels, checked,
						new DialogInterface.OnClickListener() {
							@Override
							public void onClick(DialogInterface dialog, int which) {
								if (which < 0 || which >= steps.length) {
									return;
								}
								applyOpacityPercent(steps[which]);
								dialog.dismiss();
							}
						})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void applyOpacityPercent(int pct) {
		int next = Math.max(40, Math.min(100, pct));
		snapshotOpacity = next;
		if (controller != null) {
			controller.setOpacity(next);
		} else {
			host.runMapCommand("opacity " + next);
		}
		applyOpacity();
	}

	private String describeExitFloorChange(MapTile from, MapExit exit) {
		if (from == null || exit == null) {
			return "";
		}
		if (exit.getTargetMap() != null && exit.getTargetMap().length() > 0) {
			return "";
		}
		MudMap map = controller != null ? controller.getMap() : snapshotMap;
		MapTile to = null;
		if (map != null && exit.getToId() != null) {
			to = map.findTile(exit.getToId());
		}
		if (to != null && from.getLevelId() != null
				&& !from.getLevelId().equals(to.getLevelId())) {
			int fromIdx = levelIndexOf(map, from.getLevelId());
			int toIdx = levelIndexOf(map, to.getLevelId());
			if (fromIdx != Integer.MIN_VALUE && toIdx != Integer.MIN_VALUE) {
				if (toIdx > fromIdx) {
					return " · floor ↑";
				}
				if (toIdx < fromIdx) {
					return " · floor ↓";
				}
			}
			return " · other floor";
		}
		MapMoveEffect fx = MapDirections.effectFor(exit.getCommand(),
				resolveMoveEffectsMap());
		if (fx != null && fx.kind == MapMoveEffect.Kind.LEVEL) {
			return fx.levelDelta > 0 ? " · floor ↑" : " · floor ↓";
		}
		return "";
	}

	private int levelIndexOf(MudMap map, String levelId) {
		if (map == null || levelId == null) {
			return Integer.MIN_VALUE;
		}
		List<MapLevel> levels = map.getLevels();
		for (int i = 0; i < levels.size(); i++) {
			MapLevel l = levels.get(i);
			if (l != null && levelId.equals(l.getId())) {
				return l.getIndex();
			}
		}
		return Integer.MIN_VALUE;
	}

	private void promptAddLevelFromTile(final MapTile tile) {
		if (tile == null) {
			return;
		}
		final MainWindow activity = host.getMainWindow();
		CharSequence[] items = new CharSequence[] {
				"Floor ↑ — new or existing (same map)",
				"Floor ↓ — new or existing (same map)",
				"Independent floor — same map, no height (enter/out)",
				"Another map… — separate file (portal)"
		};
		new AlertDialog.Builder(activity)
				.setTitle("Link from " + shortTileLabel(tile))
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which == 0) {
							promptLevelTargetChoice(tile, 1);
						} else if (which == 1) {
							promptLevelTargetChoice(tile, -1);
						} else if (which == 2) {
							promptIndependentFloor(tile);
						} else if (which == 3) {
							promptLinkToMap(tile);
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/**
	 * Explicit choice: brand-new floor vs link back to a floor that already exists.
	 */
	private void promptLevelTargetChoice(final MapTile tile, final int levelDelta) {
		final MainWindow activity = host.getMainWindow();
		final MudMap map = controller != null ? controller.getMap() : snapshotMap;
		final List<MapLevel> others = new ArrayList<MapLevel>();
		if (map != null) {
			for (MapLevel l : map.getLevels()) {
				if (l == null) {
					continue;
				}
				if (tile.getLevelId() != null && tile.getLevelId().equals(l.getId())) {
					continue;
				}
				others.add(l);
			}
		}
		CharSequence[] items;
		if (others.isEmpty()) {
			items = new CharSequence[] {
					"Create a NEW floor " + (levelDelta > 0 ? "above" : "below"),
					"(no other floors to link yet)"
			};
		} else {
			items = new CharSequence[] {
					"Create a NEW floor " + (levelDelta > 0 ? "above" : "below"),
					"Link to an EXISTING floor…"
			};
		}
		String dir = levelDelta > 0 ? "up" : "down";
		new AlertDialog.Builder(activity)
				.setTitle("Floor " + dir)
				.setItems(items, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which == 0) {
							pickMoveThenLevelLink(tile, levelDelta, null, null);
						} else if (which == 1 && !others.isEmpty()) {
							pickExistingLevelThenLink(tile, levelDelta, others);
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	/** Same-map zone with no ↑/↓ relationship (shop, guild, ship…). */
	private void promptIndependentFloor(final MapTile tile) {
		final MainWindow activity = host.getMainWindow();
		final EditText nameEdit = new EditText(activity);
		nameEdit.setHint("Floor name (e.g. Guild hall)");
		nameEdit.setSingleLine(true);
		new AlertDialog.Builder(activity)
				.setTitle("Independent floor")
				.setMessage("Stays in this map file, but is not above/below by height.\n"
						+ "Use Another map… if it should be a separate saved zone.")
				.setView(nameEdit)
				.setPositiveButton("Next", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String name = nameEdit.getText().toString().trim();
						if (name.length() == 0) {
							name = "Area";
						}
						pickMoveThenLevelLink(tile, 0, null, name);
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void pickExistingLevelThenLink(final MapTile tile, final int levelDelta,
			final List<MapLevel> others) {
		final MainWindow activity = host.getMainWindow();
		final CharSequence[] labels = new CharSequence[others.size()];
		for (int i = 0; i < others.size(); i++) {
			MapLevel l = others.get(i);
			String name = l.getName() != null && l.getName().length() > 0
					? l.getName() : ("#" + l.getIndex());
			labels[i] = name + "  (index " + l.getIndex() + ")";
		}
		new AlertDialog.Builder(activity)
				.setTitle("Which existing floor?")
				.setItems(labels, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which < 0 || which >= others.size()) {
							return;
						}
						pickMoveThenLevelLink(tile, levelDelta,
								others.get(which).getId(), null);
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void pickMoveThenLevelLink(final MapTile tile, final int levelDelta,
			final String existingLevelId, final String independentName) {
		final MainWindow activity = host.getMainWindow();
		final EditText cmdEdit = new EditText(activity);
		final boolean independent = independentName != null
				&& independentName.length() > 0;
		if (independent) {
			cmdEdit.setHint("enter / out / portal…");
		} else {
			cmdEdit.setHint(levelDelta > 0 ? "u / up / climb…" : "d / down / descend…");
		}
		cmdEdit.setSingleLine(true);
		java.util.Map<String, MapMoveEffect> effects = resolveMoveEffectsMap();
		for (java.util.Map.Entry<String, MapMoveEffect> e : effects.entrySet()) {
			if (e.getValue() == null) {
				continue;
			}
			if (independent) {
				if (e.getValue().kind == MapMoveEffect.Kind.SPECIAL) {
					cmdEdit.setText(e.getKey());
					break;
				}
			} else if (e.getValue().kind == MapMoveEffect.Kind.LEVEL
					&& e.getValue().levelDelta == levelDelta) {
				cmdEdit.setText(e.getKey());
				break;
			}
		}
		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		int pad = (int) (12 * activity.getResources().getDisplayMetrics().density);
		root.setPadding(pad, pad, pad, pad);
		TextView info = new TextView(activity);
		String target;
		if (existingLevelId != null) {
			target = "Link to an EXISTING floor";
		} else if (independent) {
			target = "New independent floor \"" + independentName + "\"";
		} else {
			target = "Create a NEW floor " + (levelDelta > 0 ? "above" : "below");
		}
		info.setText(target + " from " + shortTileLabel(tile)
				+ "\nPick the Moves command for this exit.");
		root.addView(info);
		root.addView(cmdEdit);
		root.addView(buildMovesCommandPicker(activity, cmdEdit));
		new AlertDialog.Builder(activity)
				.setTitle("How do you enter?")
				.setView(root)
				.setPositiveButton("Add", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String cmd = cmdEdit.getText().toString().trim();
						if (cmd.length() == 0) {
							Toast.makeText(activity, "Pick a Moves command",
									Toast.LENGTH_SHORT).show();
							return;
						}
						runSetHere(tile.getId());
						if (controller != null) {
							toastStatus(controller.addLevelNeighbor(
									tile.getId(), cmd, existingLevelId,
									independentName));
							refreshFromController();
						} else if (existingLevelId != null) {
							host.runMapCommand("levelink " + cmd + " to "
									+ existingLevelId + " from " + tile.getId());
							pullSnapshotFromService();
						} else if (independent) {
							host.runMapCommand("levelink " + cmd + " independent "
									+ independentName + " from " + tile.getId());
							pullSnapshotFromService();
						} else {
							host.runMapCommand("levelink " + cmd + " new from "
									+ tile.getId());
							pullSnapshotFromService();
						}
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void pickMoveThenNeighbor(final MapTile tile, final int levelDelta) {
		pickMoveThenLevelLink(tile, levelDelta, null, null);
	}

	private void promptLinkToMap(final MapTile tile) {
		if (tile == null) {
			return;
		}
		final MainWindow activity = host.getMainWindow();
		final String mudHost = host.getConnectionHost();
		final List<String> names = new ArrayList<String>();
		if (mudHost != null && mudHost.trim().length() > 0) {
			names.addAll(MapStore.listMapsForHost(activity, mudHost));
		} else {
			names.addAll(MapStore.listMaps(activity));
		}
		if (names.isEmpty()) {
			Toast.makeText(activity, "No maps on disk yet — Save one first",
					Toast.LENGTH_SHORT).show();
			return;
		}
		final CharSequence[] labels = names.toArray(new CharSequence[names.size()]);
		new AlertDialog.Builder(activity)
				.setTitle("Link to map")
				.setItems(labels, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						if (which < 0 || which >= names.size()) {
							return;
						}
						final String mapName = names.get(which);
						final EditText cmdEdit = new EditText(activity);
						cmdEdit.setHint("enter / portal / out…");
						cmdEdit.setSingleLine(true);
						LinearLayout root = new LinearLayout(activity);
						root.setOrientation(LinearLayout.VERTICAL);
						int pad = (int) (12 * activity.getResources()
								.getDisplayMetrics().density);
						root.setPadding(pad, pad, pad, pad);
						TextView info = new TextView(activity);
						info.setText("Walk command that opens map \"" + mapName + "\"");
						root.addView(info);
						root.addView(cmdEdit);
						root.addView(buildMovesCommandPicker(activity, cmdEdit));
						new AlertDialog.Builder(activity)
								.setTitle("Portal command")
								.setView(root)
								.setPositiveButton("Link",
										new DialogInterface.OnClickListener() {
											@Override
											public void onClick(DialogInterface d,
													int w) {
												String cmd = cmdEdit.getText()
														.toString().trim();
												if (cmd.length() == 0) {
													Toast.makeText(activity,
															"Enter a command",
															Toast.LENGTH_SHORT).show();
													return;
												}
												createMapPortal(tile, cmd, mapName);
											}
										})
								.setNegativeButton("Cancel", null)
								.show();
					}
				})
				.setNegativeButton("Cancel", null)
				.show();
	}

	private void createMapPortal(MapTile tile, String cmd, String mapName) {
		if (tile == null || cmd == null || mapName == null) {
			return;
		}
		if (controller != null) {
			toastStatus(controller.linkMapPortal(tile.getId(), cmd, mapName));
			refreshFromController();
			return;
		}
		host.runMapCommand("portal " + cmd + " map " + mapName
				+ " from " + tile.getId());
		pullSnapshotFromService();
	}


	public void detach() {
		// Last chance: a session can end without the drag gesture ever finishing,
		// which is how "it does not remember after logging out" happens even when
		// dragging saves correctly.
		rememberFloatGeometry();
		if (controller != null) {
			controller.removeListener(this);
			if (controller.getUiBridge() == this) {
				controller.setUiBridge(null);
			}
		}
		if (overlayRoot != null && overlayRoot.getParent() instanceof ViewGroup) {
			((ViewGroup) overlayRoot.getParent()).removeView(overlayRoot);
		}
		overlayRoot = null;
		appliedGeometry = null;
		appliedMapHolderAnchors = null;
		attached = false;
		visible = false;
	}

	private void runOnUi(Runnable r) {
		MainWindow activity = host.getMainWindow();
		if (activity != null) {
			activity.runOnUiThread(r);
		}
	}

	private static String join(List<String> parts, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < parts.size(); i++) {
			if (i > 0) {
				sb.append(sep);
			}
			sb.append(parts.get(i));
		}
		return sb.toString();
	}
}
