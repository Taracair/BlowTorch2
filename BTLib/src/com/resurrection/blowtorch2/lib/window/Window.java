/*
 * Copyright (C) Dan Block 2013
 */
package com.resurrection.blowtorch2.lib.window;


import java.io.File;
import java.io.UnsupportedEncodingException;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.ListIterator;
import org.keplerproject.luajava.JavaFunction;
import org.keplerproject.luajava.LuaException;
import org.keplerproject.luajava.LuaObject;
import org.keplerproject.luajava.LuaState;
import org.keplerproject.luajava.LuaStateFactory;

import com.resurrection.blowtorch2.lib.service.IWindowCallback;
import com.resurrection.blowtorch2.lib.service.LuaLibraryHelper;
import com.resurrection.blowtorch2.lib.service.plugin.settings.BaseOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.BooleanOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.ColorOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.FileOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.IntegerOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.ListOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.SettingsGroup;
import com.resurrection.blowtorch2.lib.service.plugin.settings.StringOption;


import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.text.ClipboardManager;
import android.util.AttributeSet;
import android.util.Log;

import android.view.Gravity;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.OverScroller;
import android.widget.RelativeLayout;
import android.widget.RelativeLayout.LayoutParams;

import com.resurrection.blowtorch2.lib.service.Colorizer;
import com.resurrection.blowtorch2.lib.service.SettingsChangedListener;
import com.resurrection.blowtorch2.lib.service.SgrStyle;
import com.resurrection.blowtorch2.lib.service.WindowToken;
import com.resurrection.blowtorch2.lib.settings.HyperSettings;
import com.resurrection.blowtorch2.lib.settings.HyperSettings.LINK_MODE;
import com.resurrection.blowtorch2.lib.service.function.GrabberCommand;
import com.resurrection.blowtorch2.lib.service.function.PickCommand;
import com.resurrection.blowtorch2.lib.trigger.style.StyleInspect;
import com.resurrection.blowtorch2.lib.trigger.style.StyleLineModel;
import com.resurrection.blowtorch2.lib.trigger.style.StyleMatchSpec;
import com.resurrection.blowtorch2.lib.util.TimingTrace;
import com.resurrection.blowtorch2.lib.window.TextTree.Line;
import com.resurrection.blowtorch2.lib.window.TextTree.Selection;
import com.resurrection.blowtorch2.lib.window.TextTree.SelectionCursor;
import com.resurrection.blowtorch2.lib.window.TextTree.Unit;


/**
 * Programmable mini-window and ANSI drawing.
 */

@SuppressWarnings("deprecation")
public class Window extends View implements AnimatedRelativeLayout.OnAnimationEndListener, SettingsChangedListener {
	/** Add text to the main output window. */
	private static final int MESSAGE_ADDTEXT = 0;
	/** Redraw the screen. */
	private static final int MESSAGE_DRAW = 117;
	/** Immediately send the contents of the input bar to the server. */
	private static final int MESSAGE_FLUSHBUFFER = 118;
	/** Shutdown all windows and exit (?). */
	private static final int MESSAGE_SHUTDOWN = 119;
	/** Cross thread bridge message for the WindowXCallS function. */
	private static final int MESSAGE_PROCESSXCALLS = 4;
	/** Clear all the text in the input bar. */
	private static final int MESSAGE_CLEARTEXT = 5;
	/** Indicate that the settings have changed and should be reloaded. */
	private static final int MESSAGE_SETTINGSCHANGED = 6;
	/** Indicates that the system encoding has changed. */
	private static final int MESSAGE_ENCODINGCHANGED = 7;
	/** Sent from the onTouchEvent handler to indicate that selection should begin. */
	private static final int MESSAGE_STARTSELECTION = 8;
	/** Sent from the selection widget, scroll down. */
	private static final int MESSAGE_SCROLLDOWN = 9;
	/** Sent from the selection widget, scroll up. */
	private static final int MESSAGE_SCROLLUP = 10;
	/** Sent from the selection widget, scroll right. */
	private static final int MESSAGE_SCROLLRIGHT = 11;
	/** Sent from the selection widget, scroll left. */
	private static final int MESSAGE_SCROLLLEFT = 12;
	/** Cross thread bridge message for the WindowXCallB lua function. */
	private static final int MESSAGE_XCALLB = 13;
	/** Message used from lua I think to reset the window, and add text to it. */
	private static final int MESSAGE_RESETWITHDATA = 14;
	/** Server took over echoing (telnet ECHO): hide what is typed. arg1 1 = local echo on. */
	private static final int MESSAGE_LOCALECHO = 15;
	private static final int MESSAGE_WIDEAMBIGUOUS = 120;
	/** Scroll repeat rate inital value. */
	private static final int SCROLL_REPEAT_RATE = 300;
	/** Lua relative stack location -2. */
	private static final int TOP_MINUS_TWO = -2;
	/** Lua relative stack location -2. */
	private static final int TOP_MINUS_THREE = -3;
	/** Lua relative stack location -2. */
	private static final int TOP_MINUS_FOUR = -4;
	/** Lua relative stack location -2. */
	private static final int TOP_MINUS_FIVE = -5;
	/** Maximum fling velocity. */
	private static final float MAX_VELOCITY = 900f;
	/** Stop fling coast below this (px/s); keep in sync with calculateScrollBack. */
	private static final float FLING_STOP_VELOCITY = 15f;

	/** How far above the screen to look for the colour still in effect. */
	private static final int BLEED_SEARCH_MAX_LINES = 1000;

	/** The activity that owns this window. */
	private MainWindowCallback mParent = null;
	/** The bitmap that holds the "return to the bottom of the buffer" button graphic. */
	/** The bitmap that holds the selection widget cancel button. */
	private Bitmap mTextSelectionCancelBitmap = null;
	/** The bitmap that holds the selection widget copy button. */
	private Bitmap mTextSelectionCopyBitmap = null;
	private Bitmap mTextSelectionTriggerBitmap = null;
	/** The bitmap that holds the selection widget cursor swap button. */
	private Bitmap mTextSelectionSwapBitmap = null;
	/** Rectangle that represents the hot-zone (clickable region) for the home button. */
	private Rect mHomeWidgetRect = new Rect();
	/** Active scrollback-search highlight (line reference + query). */
	private TextTree.Line mSearchHighlightLine = null;
	private String mSearchHighlightQuery = null;
	/** Character offsets of matches within the highlighted line's plain text. */
	private final java.util.ArrayList<Integer> mSearchMatchStarts = new java.util.ArrayList<Integer>();
	private int mSearchMatchLen = 0;
	private final Paint mSearchMatchPaint = new Paint();
	private final Paint mSearchMatchTextPaint = new Paint();
	private boolean mTapDismissKeyboard = true;
	/** When true, newest buffer lines draw at the top (older below). */
	private boolean mNewestAtTop = false;
	/** When true, game text wraps around floating buttons (main window only). */
	private boolean mAvoidButtons = false;
	private int mAvoidButtonMargin = 0;
	/**
	 * While text wraps around button holes: break at whole words instead of
	 * one letter at a time. Default false = letters.
	 */
	private boolean mAvoidBreakWords = false;
	/** Sides (one hole) or between (gaps). Default sides. */
	private int mAvoidFlow = WindowToken.DEFAULT_AVOID_BUTTONS_FLOW;
	/** Supplies Window-local floating-button rects; null on extra-text windows. */
	private FloatingButtonObstacles mFloatingButtonObstacles;
	private final ArrayList<ButtonTextFlow.RectPx> mAvoidButtonRects =
			new ArrayList<ButtonTextFlow.RectPx>();
	private final ArrayList<ButtonTextFlow.Run> mAvoidRuns =
			new ArrayList<ButtonTextFlow.Run>();
	private final StringBuilder mAvoidWrapPlain = new StringBuilder(128);
	private final int[] mAvoidIo = new int[3];
	private final boolean[] mAvoidLinkFlag = new boolean[1];
	private boolean mAvoidRemap;
	private int mAvoidVisualRows = 1;
	private float mAvoidY0;
	private int mAvoidSliceFrom;
	/** Viewport blob for the wrap-row being painted; null when not remapped. */
	private ButtonTextFlow.RectPx mAvoidBlobPx;
	private int mAvoidHoleCol0;
	private int mAvoidHoleCol1;
	/** View-space bands from the last onDraw, for tap/copy while avoid-buttons is on. */
	private final ArrayList<AvoidHitSpan> mAvoidHitSpans = new ArrayList<AvoidHitSpan>();
	private final float[] mAvoidCellIo = new float[4];
	/** When true, finished lines that match a recent long line paint dimmer. */
	private boolean mDimRepeatedLines = false;
	/** When true, OSC 8 hrefs are tappable. Independent of regex linkify. */
	private boolean mOsc8Links = true;
	/** How many recent long lines the dimmer remembers. */
	private int mDimRepeatedWindow = RepeatedLineDimmer.DEFAULT_WINDOW;
	/** How hard to dim (10–90); 50 keeps half the colour. */
	private int mDimRepeatedStrength = RepeatedLineDimmer.DEFAULT_STRENGTH;
	/** True while {@link #onDraw} is painting a line marked {@code dimRepeated}. */
	private boolean mPaintingDimLine = false;
	/** Last undimmed FG applied to {@code p}; dim is a multiply after this. */
	private int mResolvedFg = 0xFFFFFFFF;
	/** Extra empty pixels above game text (notch / camera). Buttons unaffected. */
	private int mTopPadding = 0;
	/** Extra empty pixels below game text, always. Buttons unaffected. */
	private int mBottomPadding = 0;
	/** Further empty pixels below game text while the soft keyboard is up. */
	private int mBottomPaddingIme = 0;
	/** Keyboard lift in px, pushed by {@link ChromeController#applyImeChromeLift}. */
	private int mImeLiftPx = 0;
	/** Gain applied to finger travel when scrolling. 1.0 means the text tracks the finger. */
	private float mScrollSensitivity = 1.0f;
	/**
	 * The {@code scroll_sensitivity} percent behind {@link #mScrollSensitivity}.
	 * Kept alongside the gain so extra-text overlays can inherit this window's
	 * percent without reading the settings tree from another process.
	 */
	private int mScrollSensitivityChoice = WindowToken.DEFAULT_SCROLL_SENSITIVITY;
	/** Options → Window → Android fling Off: the 50–500% list. On: OverScroller from finger velocity. */
	private boolean mAndroidFling = false;
	private OverScroller mFlingScroller;
	private VelocityTracker mVelocityTracker;
	/**
	 * Extra insets when an extra-text drawer covers this window (push-main).
	 * Shrinks the painted text region only — layout stays full-bleed so
	 * {@code button_window} coordinates are unchanged.
	 */
	private int mDrawerInsetTop = 0;
	private int mDrawerInsetBottom = 0;
	/**
	 * Second view of this window's buffer ({@code .split}). Same TextTree, own
	 * scroll. Null when not split. Only the primary registers an IWindowCallback.
	 */
	private Window mBufferFollower;
	/**
	 * True on the secondary pane: adopts the primary's buffer and must not
	 * rewrap or empty it when its own size changes.
	 */
	private boolean mSharedBufferFollower;
	/** When true, IME lift skips game text windows (input bar still rises). */
	private boolean mImeKeepText = false;
	private boolean mCutoutPortrait = true;
	private boolean mCutoutLandscape = true;
	/** The buffer object that this window uses to store and draw ansi text.
	 *
	 * <p><b>Only the UI thread may change this buffer.</b> onDraw walks its line list
	 * three times per frame -- getScreenIterator, the bleed search and the draw loop --
	 * and only the first of those catches ConcurrentModificationException. A change
	 * from another thread would therefore not slow drawing down, it would throw out of
	 * onDraw and take the activity with it.
	 *
	 * <p>That is safe today because everything arrives through mHandler, which is
	 * created on the UI thread: the IWindowCallback binder stub only ever posts
	 * messages, it never touches the buffer itself. Keep it that way. If you need to
	 * feed text in from another thread, post a MESSAGE_ADDTEXT rather than calling
	 * addBytes directly -- {@link #warnIfNotUiThread} will complain in the log if you
	 * forget. */
	private TextTree mBuffer = null;
	/** Set once the buffer-thread rule has been reported, so the log is not flooded. */
	private boolean mBufferThreadWarned = false;
	/** The buffer that is used to buffer text when BufferText() is set. */
	private TextTree mHoldBuffer = null;
	/** The maximum height for this window. I don't think this is used. */
	private int mMaxHeight;
	/** The preference for fontsize. */
	private int mPrefFontSize = WindowToken.DEFAULT_FONT_SIZE;
	/** The height of this window. */
	private int mHeight = 1;
	/** The width of this window. */
	private int mWidth = 1;
	/** The measured width of one character using the preference font size. */
	private int mOneCharWidth = 1;
	/** Proportional face: glyphs wider than their cells are drawn narrower, not cut. */
	private boolean mSqueezeToCells;
	/** The display density of the device's display panel. */
	private float mDensity;
	/** The LuaState associated with this window. */
	private LuaState mL = null;
	/** The string name of the plugin that launched this window. */
	private String mOwner;
	/** Variable to store the calculated number of lines that can be drawn at the current font size. */
	private int mCalculatedLinesInWindow;
	/** The preference value for the extra line space to add to each line. */
	private int mPrefLineExtra = 2;
	/** The preference value for the total linesize, the sum of the font + extra. */
	private int mPrefLineSize = (int) mPrefFontSize + mPrefLineExtra;
	/** The preferred font to use to draw text. */
	private Typeface mPrefFont = Typeface.MONOSPACE;
	/** The calclualated number of rows in the window for the preferred line size. */
	private int mCalculatedRowsInWindow;
	/** Tracker value for weather or not text selection should be available for this window. */
	private boolean mTextSelectionEnabled = true;
	/** The current fling velocity. */
	private double mFlingVelocity;
	/** The number of chars to fit to the width of the window, -1 to disable. */
	private int mFitChars = -1;
	/** Tracker value for weather or not to buffer incoming text (used while text selecting). */
	private boolean mBufferText = false;
	/** After a send, scroll to the live edge. Incoming text is unchanged. */
	private boolean mJumpOnSend = true;
	/** Tracker value for weather or not the window has a script OnMeasure function implemented. */
	private boolean mHasScriptOnMeasure = false;
	/** Tracker value for what the current color debug mode is. */
	private int mColorDebugMode = 0;
	/** Tracker value for the current link mode. */
	private LINK_MODE mLinkMode = LINK_MODE.HIGHLIGHT_COLOR_ONLY_BLAND;
	/** Tracker value for the current link decoration color. */
	private int mLinkHighlightColor = HyperSettings.DEFAULT_HYPERLINK_COLOR;
	/** Light paper + darkened ink. Off by default. Extra-text copies the main window. */
	private boolean mLightPaper = false;
	/** 1 grey … 5 near-white. Default 2 = original warm paper. Extra-text copies main. */
	private int mLightPaperShade = LightPaper.SHADE_DEFAULT;
	/** ANSI Drawing routine current color register. */
	private Integer mSelectedColor = Integer.valueOf(37);
	/** ANSI Drawing routine current brightness register. */
	private Integer mSelectedBright = Integer.valueOf(0);
	/** Italic / underline / strike / reverse / faint / blink. Not a typeface. */
	private final SgrStyle mSgr = new SgrStyle();
	/** When true, MUD SGR 1 also sets {@link SgrStyle#weight()}. */
	private boolean mSgr1Weight;
	/** Slow/fast blink hide-phase for this frame (clock, not cached RGB). */
	private boolean mBlinkHiddenSlow;
	private boolean mBlinkHiddenFast;
	private boolean mBlinkSawThisFrame;
	private boolean mBlinkFastSawThisFrame;
	private boolean mBlinkPosted;
	private final Runnable mBlinkInvalidate = new Runnable() {
		@Override
		public void run() {
			mBlinkPosted = false;
			if (windowShowing) {
				invalidate();
			}
		}
	};

	/**
	 * Per-line tiles while the finger or fling moves the viewport. 6 Sep 2026,
	 * Pixel 9a, hw=1, settled dense-colour coast: hit-heavy windows avgMs 4–8
	 * vs typeset fling 32–38; finger-down that afternoon was still typeset
	 * (hitN=0, avgMs 14–16). Opaque cell-height tiles clipped g/j.
	 * Player, same day: wrap-wide at .width 150 sluggish on vertical dense
	 * colour; a 120% cap then made sideways worse than typeset (rebake every
	 * overscan). Bake the viewport until a sideways pan, then wrap-wide so
	 * pan blits. .width still drops the ring via {@link #calculateCharacterFeatures}.
	 */
	private static final int LINE_TILE_SLOTS = 256;
	private static final class LineTileSlot {
		Bitmap bmp;
		Canvas canvas;
		int key = Integer.MIN_VALUE;
		int w;
		int h;
		float origin;
		int fg;
		int resolvedFg;
		int bg;
		int bgPaintColor;
		int sgrBits;
		Integer selectedColor;
		Integer selectedBackground;
		Integer selectedBright;
		boolean xterm256FG;
		boolean xterm256BG;
		boolean trueColorFG;
		boolean trueColorBG;
	}
	private final LineTileSlot[] mLineTiles = new LineTileSlot[LINE_TILE_SLOTS];
	private final Paint mLineTileBlitPaint = new Paint();
	private int mLineTileBytes;
	private boolean mLineTileWrap;

	private boolean lineTilesWanted() {
		if (!mFingerDown && Math.abs(mFlingVelocity) <= FLING_STOP_VELOCITY) {
			return false;
		}
		if (theSelection != null || selectedSelector != null) {
			return false;
		}
		if (tapHoldPaint()) {
			return false;
		}
		return mBuffer != null && mBuffer.getBrokenLineCount() != 0;
	}

	private void dropLineTiles() {
		for (int i = 0; i < LINE_TILE_SLOTS; i++) {
			final LineTileSlot s = mLineTiles[i];
			if (s == null) {
				continue;
			}
			if (s.bmp != null) {
				s.bmp.recycle();
				s.bmp = null;
			}
			s.canvas = null;
			s.key = Integer.MIN_VALUE;
		}
		mLineTileBytes = 0;
		mLineTileWrap = false;
	}

	private void invalidateLineTiles() {
		for (int i = 0; i < LINE_TILE_SLOTS; i++) {
			if (mLineTiles[i] != null) {
				mLineTiles[i].key = Integer.MIN_VALUE;
			}
		}
	}

	private LineTileSlot lineTileSlot(final int key) {
		final int i = (key & 0x7fffffff) % LINE_TILE_SLOTS;
		if (mLineTiles[i] == null) {
			mLineTiles[i] = new LineTileSlot();
		}
		return mLineTiles[i];
	}

	private void saveLineTileSgr(final LineTileSlot s) {
		s.fg = p.getColor();
		s.resolvedFg = mResolvedFg;
		s.bg = b.getColor();
		s.bgPaintColor = mBgPaintColor;
		s.sgrBits = mSgr.bits();
		s.selectedColor = mSelectedColor;
		s.selectedBackground = mSelectedBackground;
		s.selectedBright = mSelectedBright;
		s.xterm256FG = mXterm256FG;
		s.xterm256BG = mXterm256BG;
		s.trueColorFG = mTrueColorFG;
		s.trueColorBG = mTrueColorBG;
	}

	private void restoreLineTileSgr(final LineTileSlot s) {
		p.setColor(s.fg);
		b.setColor(s.bg);
		mBgPaintColor = s.bgPaintColor;
		mSgr.setBits(s.sgrBits);
		mSelectedColor = s.selectedColor;
		mSelectedBackground = s.selectedBackground;
		mSelectedBright = s.selectedBright;
		mXterm256FG = s.xterm256FG;
		mXterm256BG = s.xterm256BG;
		mTrueColorFG = s.trueColorFG;
		mTrueColorBG = s.trueColorBG;
		mResolvedFg = s.resolvedFg;
		applySgrDecorations(p);
	}

	private boolean lineTileable(final TextTree.Line line) {
		return line != null
				&& line.getBreaks() == 0
				&& line.getInlineImageKey() == null
				&& line != mSearchHighlightLine;
	}

	/** Union of the {@link #drawTextOnGrid} clip box and the ANSI cell. */
	private float lineTileTop(final float logicalY) {
		final float baseline = screenBaselineY(logicalY);
		return Math.min(cellTop(logicalY), baseline + mGridFontMetrics.ascent);
	}

	private float lineTileBottom(final float logicalY) {
		final float baseline = screenBaselineY(logicalY);
		final float lineBot = baseline
				+ Math.max(mGridFontMetrics.descent + 1f, (float) mPrefLineExtra);
		return Math.max(cellBottom(logicalY), lineBot);
	}

	private int lineTileHeight(final float logicalY) {
		return Math.max(1, (int) Math.ceil(lineTileBottom(logicalY) - lineTileTop(logicalY)));
	}

	private int lineTileWrapWidth() {
		final int vw = Math.max(1, getWidth());
		return Math.max(vw, (int) Math.ceil(canvasWidthPx()));
	}

	private int lineTileWidth() {
		final int vw = Math.max(1, getWidth());
		final int wrap = lineTileWrapWidth();
		if ((mDragAxis == DRAG_HORIZONTAL || mLineTileWrap) && wrap > vw) {
			return wrap;
		}
		return vw;
	}

	private float lineTileOrigin(final int w) {
		if (w >= lineTileWrapWidth()) {
			return 0f;
		}
		final float wrap = Math.max((float) getWidth(), canvasWidthPx());
		float origin = mScrollX;
		float maxOrigin = wrap - w;
		if (maxOrigin < 0f) {
			maxOrigin = 0f;
		}
		if (origin > maxOrigin) {
			origin = maxOrigin;
		}
		if (origin < 0f) {
			origin = 0f;
		}
		return origin;
	}

	private int lineTileByteBudget(final int tileW, final int h) {
		return LINE_TILE_SLOTS * Math.max(1, tileW) * Math.max(1, h) * 4;
	}

	private boolean blitLineTile(final Canvas hw, final int key, final float logicalY) {
		if (!lineTilesWanted()) {
			return false;
		}
		final LineTileSlot s = lineTileSlot(key);
		if (s.key != key || s.bmp == null) {
			return false;
		}
		if (s.h != lineTileHeight(logicalY)) {
			return false;
		}
		final float dest = s.origin - mScrollX;
		final int vw = getWidth();
		if (dest > 0.5f || dest + s.w < vw - 0.5f) {
			return false;
		}
		hw.drawBitmap(s.bmp, dest, lineTileTop(logicalY), mLineTileBlitPaint);
		restoreLineTileSgr(s);
		return true;
	}

	private Canvas beginLineTile(final int key, final float logicalY) {
		int w = lineTileWidth();
		final int h = lineTileHeight(logicalY);
		if (w < 1 || h < 1) {
			return null;
		}
		try {
			final LineTileSlot s = lineTileSlot(key);
			final int wrap = lineTileWrapWidth();
			if (s.bmp != null && s.w >= wrap && wrap > getWidth()) {
				w = s.w;
			}
			if (s.bmp == null || s.w != w || s.h != h) {
				final int add = w * h * 4;
				int live = mLineTileBytes;
				if (s.bmp != null) {
					live -= s.w * s.h * 4;
				}
				if (live + add > lineTileByteBudget(w, h)) {
					return null;
				}
				if (s.bmp != null) {
					mLineTileBytes -= s.w * s.h * 4;
					s.bmp.recycle();
					s.bmp = null;
				}
				s.bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
				s.canvas = new Canvas(s.bmp);
				s.w = w;
				s.h = h;
				mLineTileBytes += add;
			}
			s.origin = lineTileOrigin(s.w);
			s.bmp.eraseColor(0);
			s.canvas.save();
			s.canvas.translate(mScrollX - s.origin, -lineTileTop(logicalY));
			s.key = Integer.MIN_VALUE;
			return s.canvas;
		} catch (OutOfMemoryError e) {
			return null;
		}
	}

	private void finishLineTile(final Canvas hw, final int key, final float logicalY) {
		final LineTileSlot s = lineTileSlot(key);
		if (s.canvas != null) {
			try {
				s.canvas.restore();
			} catch (RuntimeException ignored) {
			}
		}
		if (s.bmp == null) {
			return;
		}
		hw.drawBitmap(s.bmp, s.origin - mScrollX, lineTileTop(logicalY), mLineTileBlitPaint);
		saveLineTileSgr(s);
		s.key = key;
	}

	/** ANSI Drawing routine current background color. */
	private Integer mSelectedBackground = Integer.valueOf(60);
	/** Utility variable that is used by the ANSI drawing routine to properly handle xterm 256 colors. */
	private boolean mXterm256FGStart = false;
	/** Utility variable that is used by the ANSI drawing routine to properly handle xterm 256 colors. */
	private boolean mXterm256BGStart = false;
	/** Utility variable that is used by the ANSI drawing routine to properly handle xterm 256 colors. */
	private boolean mXterm256Color = false;
	/** True while the current foreground register holds an xterm-256 palette index. */
	private boolean mXterm256FG = false;
	/** True while the current background register holds an xterm-256 palette index. */
	private boolean mXterm256BG = false;
	/** Collecting {@code 38;2;R;G;B} / {@code 48;2;R;G;B} components. */
	private boolean mTrueColorCollect = false;
	private boolean mTrueColorIsFG = true;
	private int mTrueColorCount = 0;
	private final int[] mTrueColorRGB = new int[3];
	/** Foreground is a packed 0xRRGGBB truecolor value in {@link #mSelectedColor}. */
	private boolean mTrueColorFG = false;
	/** Background is a packed 0xRRGGBB truecolor value in {@link #mSelectedBackground}. */
	private boolean mTrueColorBG = false;
	/** The handler message queue for this window. */
	private Handler mHandler = null;
	/** The handler message queue for the main window that holds this window. */
	private Handler mMainWindowHandler = null;
	/** Paint object associated with drawing text inside of the magnifier widget. */
	private Paint mTextSelectionIndicatorPaint = new Paint();
	/** Paint object associated with drawing the background highlight color of the magnifier widget. */
	private Paint mTextSelectionIndicatorBackgroundPaint = new Paint();
	/** The paint object associated with drawing the circle around the magnifier widget. */
	private Paint mTextSelectionIndicatorCirclePaint = new Paint();
	/** Synchronization target for touch handling and text adding (i think). */
	private Object mToken = new Object(); //token for synchronization.
	/** The user configurable settings for this window. */
	private SettingsGroup mSettings = null;

	public SettingsGroup getSettings() {
		return mSettings;
	}
	/** Application context. */
	//private Context mContext = null;
	/** Disc radius of the copy widget, from {@link PrefixPickLoupe} size. */
	private int mSelectionIndicatorHalfDimension = 60;
	/** Copy, swap, close, trigger button centres from {@link CopyLoupeLayout#placeButtons}. */
	private final float[] mCopyLoupeButtons = new float[8];
	/** Destination for a copy-widget action icon. */
	private final RectF mCopyLoupeIconDst = new RectF();
	/** Leftover finger pixels on the copy disc, X then Y. */
	private final float[] mCopyDragRem = new float[2];
	private float mCopyDragLastX;
	private float mCopyDragLastY;
	private long mCopyDragLastTime;
	/** Scroll repeat acceleration. */
	private int mScrollRepeatRateStep = 1;
	/** Scroll repeat rate variable. */
	private int mScrollRepeatRate = SCROLL_REPEAT_RATE;
	/** The minimum scroll repeat rate. */
	private int mScrollRepeatRateMin = 60;
	/** Indicates that a finger is currently down on the touchpad. */
	boolean mFingerDown = false;
	/** The difference between the last touch event and this event. */
	int diff_amount = 0;
	/** The x value of the start of the touch event. */
	Float start_x = null;
	/** The y value of the start of the touch event. */
	Float mStartY = null;
	/** Line/column at ACTION_DOWN (for selection / double-tap). */
	private int mTouchDownLine = 0;
	private int mTouchDownColumn = 0;
	/** Last completed tap (for double-tap to start text selection). */
	private long mLastTapUpTime = 0L;
	private float mLastTapUpX = 0f;
	private float mLastTapUpY = 0f;
	/** Previous MOVE sample (avoids allocating MotionEvent every frame). */
	private float mMoveLastY = 0f;
	private long mMoveLastTime = 0L;
	/** Indicates that the finger has left the touchpad. */
	boolean finger_down_to_up = false;
	/** The system time in millis that the last frame was drawn at. */
	long mLastFrameTime = 0;
	/** If a touch event happened inside of a link hitbox it will be noted here. */
	public int mTouchInLink = -1;
	/** Indicates weather a touch event happened inside of the jump to home button. */
	boolean homeWidgetFingerDown = false;
	/** The first finger pointer id. */
	int pointer = -1;
	/** Fling acceleration for scrolling. */
	float fling_accel = 200.0f; //(units per sec);
	/** List of link boxes found on the current drawing routine. */
	private ArrayList<LinkBox> linkBoxes = new ArrayList<LinkBox>(); /** TODO: make this into a preallocated list of a fixed size so you don't reallocate during the draw phase. */
	/** Paint object for the scroll bar. */
	private Paint mScrollerPaint = new Paint();
	/** Indicates if the home widget is being drawn. */
	private boolean homeWidgetShowing = false;
	/** Date overlay + position mark while in history. Options → Window → Scroll dates */
	private boolean mScrollDates = false;
	private int mScrollDatesOpacity = WindowToken.DEFAULT_SCROLL_DATES_OPACITY;
	/** Per-line arrival time on the right. Options → Window → Line timestamps */
	private boolean mLineStamps = false;
	private int mLineStampsFields = TimestampFormat.DEFAULT;
	private final Paint mJumpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	/** Same window name as {@code ConnectionSettingsIO}'s main game window. */
	private static final String MAIN_DISPLAY = "mainDisplay";
	private final GlobalGestureSession mGlobalGesture = new GlobalGestureSession();
	private final Paint mGestureChromePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	/** {@code .debug renderer show}. Not a setting. */
	private boolean mRendererDebug;
	private int mDbgTiles;
	private int mDbgBake;
	private int mDbgType;
	private String mGestureDir;
	private String mGestureCmd;
	private float mGestureAtX;
	private float mGestureAtY;
	private int mGlobalScrollAxis;
	private float mGlobalScrollPendingX;
	private float mGlobalScrollPendingY;
	private long mGlobalScrollLastTime;
	private float mGlobalScrollVy;
	/** Vertical two-finger lift has armed a coast. A later move or the last lift must not stop it. */
	private boolean mGlobalScrollCoast;
	private boolean mGestureCopyReady;
	private float mGestureCopyX0;
	private float mGestureCopyY0;
	private float mGestureCopyX1;
	private float mGestureCopyY1;
	private final Path mJumpPath = new Path();
	private final Paint mWhenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	/** View bounds for the the scroller rectangle. */
	Rect scrollerRect = new Rect();
	/** This is kind of a promiscuous variable, color is set on the fly. */
	Paint featurePaint = new Paint();
	/** The internal memory location of the internal lua default libraries for BlowTorch. */
	private String mDataDir = null;
	/** Foreground text paint object, short name for code readability. */
	Paint p = new Paint();
	/** Backgrond highlighting paint object, short name for code readabliity. */
	Paint b = new Paint();
	/** What b's colour was last set to. The draw loop tests it once per unit, and
	 * Paint.getColor() crosses into native code every time; b is only ever recoloured
	 * from the four places that call setBgPaintColor. Paint defaults to black. */
	private int mBgPaintColor = 0xFF000000;

	/** Recolour the background paint, keeping the cached copy in step. */
	private void setBgPaintColor(final int color) {
		b.setColor(color);
		mBgPaintColor = color;
	}
	/** The configured hyperlink background or highlight color. */
	Paint linkColor = null;
	/** The minimum amount of scroll, i think this gets set before use. */
	private Double SCROLL_MIN = 24d;
	/** The current scrollback amount. */
	private Double mScrollback = SCROLL_MIN;
	/** Uhg. The screen iterator. I'm not really sure this whole thing is worth it. There has to be a better way. */
	ListIterator<TextTree.Line> screenIt = null;
	/** Helper object for the draw routine, iterates a line object unit to unit. */
	ListIterator<Unit> unitIterator = null;
	/** The minimum hitbox size for a link. */
	private int mLinkBoxHeightMinimum = 20;
	/** Inidcates the presence of a global OnDraw(Canvas) function in the backing script. */
	boolean mHasDrawRoutine = true;
	/** The name of this window. */
	private String mName = null;
	/** The clipping rectangle for the draw routine. */
	private Rect mClipRect = new Rect();
	/** The current link click that is being clicked. */
	private StringBuffer mCurrentLink = new StringBuffer();
	
	/** Constructor to be used, the others aren't really suppposed to be there. 
	 * 
	 * @param pDataDir The path to the internal lua libraries.
	 * @param context The application context.
	 * @param name The name of the window. 
	 * @param owner The plugin owner of the window.
	 * @param mainWindowHandler The callback handler to the MainWindow Activity.
	 * @param settings The serializable settings for the window.
	 * @param activity The MainWindowCallback to use to report changes from the scripts
	 */
	public Window(final String pDataDir,
			final Context context,
			final String name,
			final String owner,
			final Handler mainWindowHandler,
			final SettingsGroup settings,
			final MainWindowCallback activity) {
		super(context);
		this.mParent = activity;
		init(pDataDir, name, owner, mainWindowHandler, settings);
	}
	
	/** Generic window constructor, here to pass the lint test. Will not work. 
	 * 
	 * @param c Application Context
	 */
	public Window(final Context c) {
		super(c);
	}
	
	/** XML Inflation constructor, here to pass the lint test. Will not work. 
	 * 
	 * @param c Application context
	 * @param a I'm not really sure but you can't use it from lua.
	 */
	public Window(final Context c, final AttributeSet a) {
		super(c, a);
	}
	
	/** Kicks off a lua error message to the main output window. This has to be sent round trip through the Service in order to be picked up by the internal buffer.
	 * 
	 * @param message The lua error to display.
	 */
	public final void displayLuaError(final String message) {
		// Recorded here as well as on the service side: this is the process the error
		// happened in, and if the hop across to the service fails the only trace left
		// would be red text in the game window.
		try {
			com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logError(
					getContext().getApplicationContext(), mName == null ? "window" : mName, message);
		} catch (Exception ignored) {
		}
		mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_DISPLAYLUAERROR, "\n" + Colorizer.getRedColor() + message + Colorizer.getWhiteColor() + "\n"));
	}
	
	@Override
	protected final void onAttachedToWindow() {
		windowShowing = true;
		// Registered here rather than the first time a picture is seen in
		// onDraw. Doing it from the draw pass meant mutating the store's
		// listener list from inside a draw, and the store iterates that same
		// list to announce a load — the exact shape of bug the wait(5) retry
		// loop in onDraw was built to paper over.
		if (!mInlineImageListening) {
			FrameImageStore.get().addListener(mInlineImageRepaint);
			mInlineImageListening = true;
		}
	}
	
	@Override
	protected final void onDetachedFromWindow() {
		windowShowing = false;
		// The image store outlives any one Window — it is process-wide — so a
		// listener left on it would hold this view and its Activity alive.
		if (mInlineImageListening) {
			FrameImageStore.get().removeListener(mInlineImageRepaint);
			mInlineImageListening = false;
		}
		removeCallbacks(mBlinkInvalidate);
		mBlinkPosted = false;
		dropLineTiles();
	}
	


	/** Initialization routine. It all starts here.
	 * 
	 * @param dataDir The path to the internal lua libraries.
	 * @param name The name of the window. 
	 * @param owner The plugin owner of the window.
	 * @param mainWindowHandler The callback handler to the MainWindow Activity.
	 * @param settings The serializable settings for the window.
	 */
	private void init(final String dataDir, final String name, final String owner, final Handler mainWindowHandler, final SettingsGroup settings) {
		this.mDataDir = dataDir;
		this.mDensity = this.getContext().getResources().getDisplayMetrics().density;
		applyCopyLoupeSize();
		mTextSelectionCancelBitmap = BitmapFactory.decodeResource(this.getContext().getResources(), com.resurrection.blowtorch2.lib.R.drawable.cancel_tiny);
		mTextSelectionCopyBitmap = BitmapFactory.decodeResource(this.getContext().getResources(), com.resurrection.blowtorch2.lib.R.drawable.copy_tiny);
		mTextSelectionSwapBitmap = BitmapFactory.decodeResource(this.getContext().getResources(), com.resurrection.blowtorch2.lib.R.drawable.swap);
		mTextSelectionTriggerBitmap = BitmapFactory.decodeResource(this.getContext().getResources(), com.resurrection.blowtorch2.lib.R.drawable.trigger_tiny);
		
		mTextSelectionIndicatorPaint.setStyle(Paint.Style.STROKE);
		mTextSelectionIndicatorPaint.setStrokeWidth(1 * mDensity);
		mTextSelectionIndicatorPaint.setColor(0xFFFF0000);
		mTextSelectionIndicatorPaint.setAntiAlias(true);
		
		mTextSelectionIndicatorBackgroundPaint.setStyle(Paint.Style.FILL);
		mTextSelectionIndicatorBackgroundPaint.setColor(0x770000FF);
		
		mTextSelectionIndicatorCirclePaint.setStyle(Paint.Style.STROKE);
		mTextSelectionIndicatorCirclePaint.setStrokeWidth(2);
		mTextSelectionIndicatorCirclePaint.setColor(0xFFFFFFFF);
		DashPathEffect dpe = new DashPathEffect(new float[]{3, 3}, 0);
		
		mTextSelectionIndicatorCirclePaint.setPathEffect(dpe);
		mTextSelectionIndicatorCirclePaint.setAntiAlias(true);
		// Modest yellow fill; matched glyphs redrawn in black for contrast on dark mud text.
		mSearchMatchPaint.setStyle(Paint.Style.FILL);
		mSearchMatchPaint.setColor(0xCCF6E27A);
		mSearchMatchTextPaint.setStyle(Paint.Style.FILL);
		mSearchMatchTextPaint.setColor(0xFF000000);
		mSearchMatchTextPaint.setAntiAlias(true);
		mLoupeHighlightPaint.setStyle(Paint.Style.FILL);
		mLoupeHighlightPaint.setColor(0x66FFEB3B);
		mLoupePanelPaint.setStyle(Paint.Style.FILL);
		mLoupePanelPaint.setColor(0xEE212121);
		mLoupePanelPaint.setAntiAlias(true);
		mLoupeTextPaint.setStyle(Paint.Style.FILL);
		mLoupeTextPaint.setColor(0xFFFFFFFF);
		mLoupeTextPaint.setAntiAlias(true);
		mPrefixPickLoupeEdge.setStyle(Paint.Style.STROKE);
		mPrefixPickLoupeEdge.setStrokeWidth(4f * mDensity);
		mPrefixPickLoupeEdge.setAntiAlias(true);
		mPrefixPickLoupeEdge.setColor(0xFFAA22AA);
		this.mSettings = settings;
		this.mSettings.setListener(this);
		mBuffer = new TextTree();
		mHoldBuffer = new TextTree();
		// The UI keeps its own copy of the service's scrollback, so it needs the
		// same byte budget — otherwise the cap that bounds one process leaves the
		// other free to grow.
		mBuffer.setMaxBytes(WindowToken.BUFFER_BYTE_BUDGET);
		mHoldBuffer.setMaxBytes(WindowToken.BUFFER_BYTE_BUDGET);
		mHandler = new Handler() {
			public void handleMessage(final Message msg) {
				switch(msg.what) {
				case MESSAGE_RESETWITHDATA:
					Window.this.resetAndAddText((byte[]) msg.obj);
					break;
				case MESSAGE_SCROLLLEFT:
					mScrollRepeatRate -= (mScrollRepeatRateStep++) * 5; if (mScrollRepeatRate < mScrollRepeatRateMin) { mScrollRepeatRate = mScrollRepeatRateMin; }
					Window.this.doScrollLeft(true);
					break;
				case MESSAGE_SCROLLRIGHT:
					mScrollRepeatRate -= (mScrollRepeatRateStep++) *5 ; if (mScrollRepeatRate < mScrollRepeatRateMin) { mScrollRepeatRate = mScrollRepeatRateMin; }
					Window.this.doScrollRight(true);
					break;
				case MESSAGE_SCROLLDOWN:
					mScrollRepeatRate -= (mScrollRepeatRateStep++) * 5; if (mScrollRepeatRate < mScrollRepeatRateMin) { mScrollRepeatRate = mScrollRepeatRateMin; }
					Window.this.doScrollDown(true);
					break;
				case MESSAGE_SCROLLUP:
					mScrollRepeatRate -= (mScrollRepeatRateStep++) * 5; if (mScrollRepeatRate < mScrollRepeatRateMin) { mScrollRepeatRate = mScrollRepeatRateMin; }
					Window.this.doScrollUp(true);
					break;
				case MESSAGE_STARTSELECTION:
					Window.this.startSelection(msg.arg1, msg.arg2);
					break;
				case MESSAGE_ENCODINGCHANGED:
					Window.this.updateEncoding((String) msg.obj);
					break;
				case MESSAGE_WIDEAMBIGUOUS:
					Window.this.updateWideAmbiguous(msg.arg1 == 1);
					break;
				case MESSAGE_LOCALECHO:
					Window.this.onLocalEchoChanged(msg.arg1 == 1);
					break;
				case MESSAGE_SETTINGSCHANGED:
					Window.this.doUpdateSetting(msg.getData().getString("KEY"), msg.getData().getString("VALUE"));
					break;
				case MESSAGE_CLEARTEXT:
					mBuffer.empty();
					mHoldBuffer.empty();
					kickBufferFollower();
					break;
				case MESSAGE_SHUTDOWN:
					Window.this.shutdown();
					break;
				case MESSAGE_FLUSHBUFFER:
					Window.this.flushBuffer();
					break;
				case MESSAGE_DRAW:
					Window.this.invalidate();
					break;
					
				case MESSAGE_ADDTEXT:
					Window.this.addBytes((byte[]) msg.obj, false);
					break;
				case MESSAGE_PROCESSXCALLS:
					Window.this.xcallS(msg.getData().getString("FUNCTION"), (String) msg.obj);
					
					break;
				case MESSAGE_XCALLB:
					//try {
					try {
						Window.this.xcallB(msg.getData().getString("FUNCTION"), (byte[]) msg.obj);
					} catch (LuaException e) {
						e.printStackTrace();
					}
					break;
				default:
					break;
				}
			}
		};
		
		
		//lua startup.
		mOwner = owner;
		
		this.mMainWindowHandler = mainWindowHandler;
		
		mName = name;
		
		//start extracting and setting settings.
		IntegerOption fontsize = (IntegerOption) settings.findOptionByKey("font_size");
		IntegerOption lineextra = (IntegerOption) settings.findOptionByKey("line_extra");
		IntegerOption buffersize = (IntegerOption) settings.findOptionByKey("buffer_size");
		FileOption fontpath = (FileOption) settings.findOptionByKey("font_path");
		ListOption colorOption = (ListOption) settings.findOptionByKey("color_option");
		ColorOption hyperlinkcolor = (ColorOption) settings.findOptionByKey("hyperlink_color");
		
		BooleanOption wordwrap = (BooleanOption) settings.findOptionByKey("word_wrap");
		IntegerOption canvasWidth = (IntegerOption) settings.findOptionByKey("text_canvas_width");
		if (canvasWidth != null) {
			mCanvasWidthFactor = Math.max(1.0f,
					Math.min(2.0f, ((Integer) canvasWidth.getValue()).intValue() / 100f));
		}
		BooleanOption avoidButtons = (BooleanOption) settings.findOptionByKey("text_avoid_buttons");
		if (avoidButtons != null) {
			mAvoidButtons = (Boolean) avoidButtons.getValue();
		}
		ListOption avoidBreak = (ListOption) settings.findOptionByKey("text_avoid_buttons_break");
		if (avoidBreak != null) {
			mAvoidBreakWords = ((Integer) avoidBreak.getValue()).intValue()
					== WindowToken.AVOID_BUTTONS_BREAK_WORDS;
		}
		IntegerOption avoidMargin = (IntegerOption) settings.findOptionByKey("text_avoid_buttons_margin");
		if (avoidMargin != null) {
			mAvoidButtonMargin = WindowToken.clampAvoidMargin(
					((Integer) avoidMargin.getValue()).intValue());
		}
		ListOption avoidFlow = (ListOption) settings.findOptionByKey("text_avoid_buttons_flow");
		if (avoidFlow != null) {
			mAvoidFlow = WindowToken.clampAvoidFlow(((Integer) avoidFlow.getValue()).intValue());
		}
		BooleanOption jumpOnSend = (BooleanOption) settings.findOptionByKey("jump_on_send");
		if (jumpOnSend != null) {
			mJumpOnSend = (Boolean) jumpOnSend.getValue();
		}
		BooleanOption hlenabled = (BooleanOption) settings.findOptionByKey("hyperlinks_enabled");
		BooleanOption tapDismiss = (BooleanOption) settings.findOptionByKey("tap_dismiss_keyboard");
		if (tapDismiss != null) {
			mTapDismissKeyboard = (Boolean) tapDismiss.getValue();
		}
		BooleanOption newestAtTop = (BooleanOption) settings.findOptionByKey("newest_at_top");
		if (newestAtTop != null) {
			mNewestAtTop = (Boolean) newestAtTop.getValue();
		}
		IntegerOption dimWindow = (IntegerOption) settings.findOptionByKey("dim_repeated_window");
		if (dimWindow != null) {
			applyDimRepeatedWindow((Integer) dimWindow.getValue());
		}
		IntegerOption dimStrength = (IntegerOption) settings.findOptionByKey("dim_repeated_strength");
		if (dimStrength != null) {
			applyDimRepeatedStrength((Integer) dimStrength.getValue());
		}
		BooleanOption dimRepeated = (BooleanOption) settings.findOptionByKey("dim_repeated_lines");
		if (dimRepeated != null) {
			applyDimRepeatedLines((Boolean) dimRepeated.getValue());
		}
		BooleanOption lightPaper = (BooleanOption) settings.findOptionByKey("light_paper");
		if (lightPaper != null) {
			mLightPaper = (Boolean) lightPaper.getValue();
		}
		IntegerOption lightPaperShade =
				(IntegerOption) settings.findOptionByKey("light_paper_shade");
		if (lightPaperShade != null) {
			mLightPaperShade = LightPaper.clampShade(
					((Integer) lightPaperShade.getValue()).intValue());
		}
		BooleanOption scrollDates = (BooleanOption) settings.findOptionByKey("scroll_dates");
		if (scrollDates != null) {
			mScrollDates = (Boolean) scrollDates.getValue();
		}
		IntegerOption scrollDatesOpacity =
				(IntegerOption) settings.findOptionByKey("scroll_dates_opacity");
		if (scrollDatesOpacity != null) {
			mScrollDatesOpacity = WindowToken.clampScrollDatesOpacity(
					((Integer) scrollDatesOpacity.getValue()).intValue());
		}
		BooleanOption lineStamps = (BooleanOption) settings.findOptionByKey("line_stamps");
		if (lineStamps != null) {
			mLineStamps = (Boolean) lineStamps.getValue();
		}
		IntegerOption lineStampsFields =
				(IntegerOption) settings.findOptionByKey("line_stamps_fields");
		if (lineStampsFields != null) {
			mLineStampsFields = TimestampFormat.clamp(
					((Integer) lineStampsFields.getValue()).intValue());
		}
		IntegerOption pickLoupeSize =
				(IntegerOption) settings.findOptionByKey("pick_loupe_size");
		if (pickLoupeSize != null) {
			int n = PrefixPickLoupe.clampSize(
					((Integer) pickLoupeSize.getValue()).intValue());
			pickLoupeSize.setValue(Integer.valueOf(n));
			mPickLoupeSize = n;
		}
		IntegerOption pickLoupeZoom =
				(IntegerOption) settings.findOptionByKey("pick_loupe_zoom");
		if (pickLoupeZoom != null) {
			int n = PrefixPickLoupe.clampZoom(
					((Integer) pickLoupeZoom.getValue()).intValue());
			pickLoupeZoom.setValue(Integer.valueOf(n));
			mPickLoupeZoom = n;
		}
		IntegerOption copyLoupeSize =
				(IntegerOption) settings.findOptionByKey("copy_loupe_size");
		if (copyLoupeSize != null) {
			int n = PrefixPickLoupe.clampSize(
					((Integer) copyLoupeSize.getValue()).intValue());
			copyLoupeSize.setValue(Integer.valueOf(n));
			mCopyLoupeSize = n;
		}
		IntegerOption copyLoupeZoom =
				(IntegerOption) settings.findOptionByKey("copy_loupe_zoom");
		if (copyLoupeZoom != null) {
			int n = PrefixPickLoupe.clampZoom(
					((Integer) copyLoupeZoom.getValue()).intValue());
			copyLoupeZoom.setValue(Integer.valueOf(n));
			mCopyLoupeZoom = n;
		}
		applyCopyLoupeSize();
		BooleanOption osc8Links = (BooleanOption) settings.findOptionByKey("osc8_links");
		if (osc8Links != null) {
			applyOsc8Links((Boolean) osc8Links.getValue());
		}
		IntegerOption topPadding = (IntegerOption) settings.findOptionByKey("top_padding");
		if (topPadding != null) {
			mTopPadding = Math.max(0, (Integer) topPadding.getValue());
		}
		IntegerOption bottomPadding = (IntegerOption) settings.findOptionByKey("bottom_padding");
		if (bottomPadding != null) {
			mBottomPadding = Math.max(0, (Integer) bottomPadding.getValue());
		}
		IntegerOption bottomPaddingIme =
				(IntegerOption) settings.findOptionByKey("bottom_padding_keyboard");
		if (bottomPaddingIme != null) {
			mBottomPaddingIme = Math.max(0, (Integer) bottomPaddingIme.getValue());
		}
		BooleanOption imeKeepText = (BooleanOption) settings.findOptionByKey("ime_keep_text");
		if (imeKeepText != null) {
			mImeKeepText = (Boolean) imeKeepText.getValue();
		}
		BooleanOption cutoutPortrait = (BooleanOption) settings.findOptionByKey("cutout_portrait");
		if (cutoutPortrait != null) {
			mCutoutPortrait = (Boolean) cutoutPortrait.getValue();
		}
		BooleanOption cutoutLandscape = (BooleanOption) settings.findOptionByKey("cutout_landscape");
		if (cutoutLandscape != null) {
			mCutoutLandscape = (Boolean) cutoutLandscape.getValue();
		}
		ListOption scrollSensitivity = (ListOption) settings.findOptionByKey("scroll_sensitivity");
		if (scrollSensitivity != null) {
			int percent = ScrollSensitivity.migrateWindowXml(
					((Integer) scrollSensitivity.getValue()).intValue());
			scrollSensitivity.setValue(Integer.valueOf(percent));
			mScrollSensitivityChoice = percent;
			mScrollSensitivity = ScrollSensitivity.gain(Integer.valueOf(percent));
		}
		BooleanOption androidFling = (BooleanOption) settings.findOptionByKey("android_fling");
		if (androidFling != null) {
			mAndroidFling = Boolean.TRUE.equals(androidFling.getValue());
		}
		
		ListOption hlmode = (ListOption) settings.findOptionByKey("hyperlink_mode");
		
		mPrefFont = loadFontFromName((String) fontpath.getValue());
		setGridTypeface(p);
		
		int bufferLines = (Integer) buffersize.getValue();
		// Legacy default was 300; raise once so existing profiles get usable scrollback.
		if (bufferLines <= 300) {
			bufferLines = WindowToken.DEFAULT_BUFFER_SIZE;
			buffersize.setValue(bufferLines);
		}
		mBuffer.setMaxLines(bufferLines);
		mHoldBuffer.setMaxLines(mBuffer.getMaxLines());
		if (mBuffer.getMaxLines() != ((Integer) buffersize.getValue()).intValue()) {
			buffersize.setValue(Integer.valueOf(mBuffer.getMaxLines()));
		}
		
		mPrefLineExtra = (Integer) lineextra.getValue();
		mPrefFontSize = (Integer) fontsize.getValue();
		setCharacterSizes(mPrefFontSize, mPrefLineExtra);
		
		switch((Integer) colorOption.getValue()) {
		case 0:
			this.setColorDebugMode(0);
			break;
		case 1:
			this.setColorDebugMode(3);
			break;
		case 2:
			this.setColorDebugMode(1);
			break;
		case 3:
			this.setColorDebugMode(2);
		default:
			break;
		}
		
		this.setWordWrap((Boolean) wordwrap.getValue());
		this.setLinkColor((Integer) hyperlinkcolor.getValue());
		this.setLinkMode((Integer) hlmode.getValue());
		this.setLinksEnabled((Boolean) hlenabled.getValue());
		applyUrlLinkSettingsFrom(settings);
		mStyleGrabber = new StyleGrabberOverlay(new StyleGrabberOverlay.Host() {
			public Context context() {
				return getContext();
			}
			public StyleGrabberOverlay.Inspect inspectStyleAt(final float x, final float y) {
				return Window.this.inspectStyleAt(x, y);
			}
			public void invalidateHost() {
				invalidate();
			}
			public void openNewStyleTrigger(final StyleMatchSpec spec, final String pattern) {
				if (mMainWindowHandler == null) {
					return;
				}
				Message msg = mMainWindowHandler.obtainMessage(
						MainWindow.MESSAGE_OPEN_STYLE_TRIGGER, spec);
				if (pattern != null) {
					msg.getData().putString("pattern", pattern);
				}
				mMainWindowHandler.sendMessage(msg);
			}
			public int overlayWidth() {
				return getWidth();
			}
			public int overlayHeight() {
				return getHeight();
			}
			public void dismissGrabber() {
				if (mMainWindowHandler == null) {
					return;
				}
				Message msg = mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_GRABBER);
				msg.arg1 = GrabberCommand.MODE_OFF;
				mMainWindowHandler.sendMessage(msg);
			}
			public void yieldFinger(final MotionEvent event) {
				Window.this.yieldFingerFromGrabber(event);
			}
		});
	}

	/** Rebuild the buffer URL finder from hyperlink bare/extras options. */
	private void applyUrlLinkSettingsFrom(final SettingsGroup settings) {
		boolean bare = true;
		String extras = "";
		if (settings != null) {
			BooleanOption bareOpt = (BooleanOption) settings.findOptionByKey("hyperlink_bare_domains");
			if (bareOpt != null && bareOpt.getValue() instanceof Boolean) {
				bare = (Boolean) bareOpt.getValue();
			}
			StringOption extrasOpt = (StringOption) settings.findOptionByKey("hyperlink_extra_tlds");
			if (extrasOpt != null && extrasOpt.getValue() instanceof String) {
				extras = (String) extrasOpt.getValue();
			}
		}
		if (mBuffer != null) {
			mBuffer.setUrlLinkSettings(bare, extras);
		}
		if (mHoldBuffer != null) {
			mHoldBuffer.setUrlLinkSettings(bare, extras);
		}
	}

	private void applyDimRepeatedLines(final boolean enabled) {
		mDimRepeatedLines = enabled;
		if (mBuffer != null) {
			mBuffer.setDimRepeatedWindow(mDimRepeatedWindow);
			mBuffer.setDimRepeatedLines(enabled);
		}
		invalidateLineTiles();
	}

	private void applyOsc8Links(final boolean enabled) {
		mOsc8Links = enabled;
		if (mBuffer != null) {
			mBuffer.setOsc8Links(enabled);
		}
	}

	private void applyDimRepeatedWindow(final int n) {
		mDimRepeatedWindow = RepeatedLineDimmer.clampWindow(n);
		if (mBuffer != null) {
			mBuffer.setDimRepeatedWindow(mDimRepeatedWindow);
		}
	}

	private void applyDimRepeatedStrength(final int n) {
		mDimRepeatedStrength = RepeatedLineDimmer.clampStrength(n);
		invalidateLineTiles();
	}
	
	/** Resets the buffer with the given argument. 
	 * 
	 * @param obj The text to add in bytes.
	 */
	protected final void resetAndAddText(final byte[] obj) {
		mBuffer.empty();
		mHoldBuffer.empty();
		addBytes(obj, true);
	}

	/** The end of the WindowXCallB Lua function.
	 * 
	 * @param string The name of the global callback function to call.
	 * @param bytes The bytes to provide to it (gets converted to a lua string without going through java.
	 * @throws LuaException Thown when there is a problem with lua.
	 */
	protected final void xcallB(final String string, final byte[] bytes) throws LuaException {
		if (mL == null) { return; }
		mL.getGlobal("debug");
		mL.getField(-1, "traceback");
		mL.remove(TOP_MINUS_TWO);
		
		mL.getGlobal(string);
		if (mL.getLuaObject(-1).isFunction()) {
			mL.pushObjectValue(bytes);
			int ret = mL.pcall(1, 1, TOP_MINUS_THREE);
			if (ret != 0) {
				displayLuaError("WindowXCallB calling: " + string + " error:" + mL.getLuaObject(-1).getString());
			}
			// Both branches leave the traceback function plus one result (the
			// return value, or the error object). The error branch used to pop
			// neither, so every Lua error leaked two slots.
			mL.pop(2);
		} else {
			mL.pop(2);
		}
	}

	/**
	 * Open the widget with everything between the two fingers already selected.
	 *
	 * <p>Both ends are resolved the same way a single touch is, so each snaps to
	 * real text rather than to empty padding, and then the outer edges of the two
	 * become the span. The player still adjusts it with the widget afterwards —
	 * this only saves dragging across the whole passage first.
	 *
	 * <p>Line 0 is the newest line, so the earlier text is the one with the
	 * larger line index; that is what decides which end is the start.
	 *
	 * @param lineA Buffer line under the first finger.
	 * @param colA Column under the first finger.
	 * @param lineB Buffer line under the second finger.
	 * @param colB Column under the second finger.
	 */
	private void startSelectionBetween(final int lineA, final int colA,
			final int lineB, final int colB) {
		TextTree.Selection a = resolveSelectionForPoint(lineA, colA);
		TextTree.Selection b = resolveSelectionForPoint(lineB, colB);
		if (a == null || b == null) {
			// One finger was somewhere with no text under it; fall back to the
			// old behaviour rather than guess at a span.
			startSelection(lineA, colA);
			return;
		}
		TextTree.Selection earlier = a;
		TextTree.Selection later = b;
		if (a.start.line < b.start.line
				|| (a.start.line == b.start.line && a.start.column > b.start.column)) {
			earlier = b;
			later = a;
		}
		TextTree.Selection span = mBuffer.new Selection(earlier.start, later.end);
		beginSelectionWith(span);
	}

	/** Starts the selection mode, sets up structures and flags that cause the widget to be drawn in onDraw(...).
	 * 
	 * @param line Starting line.
	 * @param column Starting column.
	 */
	private void startSelection(final int line, final int column) {
		beginSelectionWith(resolveSelectionForPoint(line, column));
	}

	/** The shared half of opening the widget, whatever decided the span. */
	private void beginSelectionWith(final TextTree.Selection selection) {
		theSelection = selection;
		if (theSelection == null) {
			firstPress = true;
		} else {
			// Prefer floating the widget above the caret so it stays on-screen at live bottom.
			// Newest-at-top: float below so it stays clear of the live edge at the top.
			selectionIndicatorVectorX = mOneCharWidth + mSelectionIndicatorHalfDimension;
			if (mNewestAtTop) {
				selectionIndicatorVectorY = mSelectionIndicatorHalfDimension
						+ Math.max(mPrefLineSize, (int) (8 * mDensity));
			} else {
				selectionIndicatorVectorY = -mSelectionIndicatorHalfDimension
						- Math.max(mPrefLineSize, (int) (8 * mDensity));
			}
			this.setOnTouchListener(textSelectionTouchHandler);
			selectedSelector = theSelection.end;
			moveWidgetToSelector(selectedSelector);
			
			//start the window buffering so it does not interfere with our biz-nas.
			this.setBufferText(true);
			// Hide buttons only — widget stays drawn on this window.
			if (mMainWindowHandler != null) {
				mMainWindowHandler.sendMessage(
						mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_TEXTSELECTION_FOCUS, this.getTag()));
			}
			this.invalidate();
		}
		
	}

	/**
	 * Map a touch to a selection. Short buffers sit at the bottom with empty padding above;
	 * taps there (or past the end of a short line) used to return null and never open the widget.
	 */
	private TextTree.Selection resolveSelectionForPoint(final int line, final int column) {
		final int broken = mBuffer.getBrokenLineCount();
		if (broken <= 0) {
			return null;
		}
		int useLine = line;
		int useColumn = column;
		if (useLine < 0) {
			useLine = 0;
		} else if (useLine >= broken) {
			useLine = broken - 1;
		}
		if (useColumn < 0) {
			useColumn = 0;
		}

		TextTree.Selection sel = mBuffer.getSelectionForPoint(useLine, useColumn);
		if (sel != null) {
			return sel;
		}
		if (useColumn != 0) {
			sel = mBuffer.getSelectionForPoint(useLine, 0);
			if (sel != null) {
				return sel;
			}
		}
		for (int d = 1; d < broken; d++) {
			final int newer = useLine - d;
			if (newer >= 0) {
				sel = mBuffer.getSelectionForPoint(newer, 0);
				if (sel != null) {
					return sel;
				}
			}
			final int older = useLine + d;
			if (older < broken) {
				sel = mBuffer.getSelectionForPoint(older, 0);
				if (sel != null) {
					return sel;
				}
			}
		}
		return null;
	}

	/** Convert raw view touch Y to a buffer broken-line index (0 = live / newest). */
	private int touchYToBufferLine(final float touchY) {
		if (avoidButtonsActive() && mAvoidHitSpans.size() > 0) {
			for (int i = 0; i < mAvoidHitSpans.size(); i++) {
				AvoidHitSpan s = mAvoidHitSpans.get(i);
				if (touchY >= s.viewTop && touchY < s.viewBottom) {
					return s.bufferLine;
				}
			}
		}
		// Short content always draws at the live edge; keep scroll delta at 0 so empty
		// padding does not invent huge line numbers before clamp.
		double scrollDelta = mScrollback - SCROLL_MIN;
		if (mBuffer.getBrokenLineCount() <= mCalculatedLinesInWindow) {
			scrollDelta = 0;
		}
		final int pad = textPadTop();
		final float localY = Math.max(0f, touchY - pad);
		final float y;
		if (mNewestAtTop) {
			// Newest at top: line 0 near top of content area.
			y = (float) (localY + scrollDelta);
		} else {
			// Classic: newest at bottom of content area.
			y = (float) (contentHeight() - localY + scrollDelta);
		}
		if (mPrefLineSize <= 0) {
			return 0;
		}
		return (int) Math.floor(y / (float) mPrefLineSize);
	}

	/**
	 * Map iterator-space baseline Y (content-height space) to on-screen baseline.
	 * Applies top padding and optional newest-at-top flip.
	 */
	private float screenBaselineY(final float logicalY) {
		final int pad = textPadTop();
		final int ch = contentHeight();
		if (!mNewestAtTop) {
			return pad + logicalY;
		}
		return pad + (ch - logicalY + mPrefLineSize);
	}

	/** Screen Y for a buffer line index (0 = newest), used by selection chrome. */
	private int bufferLineToScreenY(final int line, final float withinLineOffset) {
		if (avoidButtonsActive() && mAvoidHitSpans.size() > 0) {
			for (int i = 0; i < mAvoidHitSpans.size(); i++) {
				AvoidHitSpan s = mAvoidHitSpans.get(i);
				if (s.bufferLine == line) {
					return Math.round(s.viewBaseline + withinLineOffset);
				}
			}
		}
		final double scrollDelta = mScrollback - SCROLL_MIN;
		final float logicalFromBottom = line * mPrefLineSize + withinLineOffset - (float) scrollDelta;
		final int pad = textPadTop();
		final int ch = contentHeight();
		if (mNewestAtTop) {
			return pad + (int) logicalFromBottom;
		}
		return pad + (int) (ch - logicalFromBottom);
	}

	/**
	 * Unclamped bottom inset: the player's own padding, the keyboard-only extra
	 * while the keyboard is up, and any drawer covering this window.
	 *
	 * <p>The two player settings add up when the keyboard is out, which is what
	 * "both at once" in the options means.
	 */
	private int rawPadBottom() {
		int raw = mBottomPadding + Math.max(0, mDrawerInsetBottom);
		if (mImeLiftPx > 0) {
			raw += mBottomPaddingIme;
		}
		return raw;
	}

	/**
	 * Clamped bottom inset for game text (pixels).
	 *
	 * <p>Top wins ties: the top pad is the one that clears a camera cutout, so a
	 * bottom pad big enough to starve the text gives way instead.
	 */
	private int textPadBottom() {
		final int raw = rawPadBottom();
		if (raw <= 0 || mHeight <= 0) {
			return 0;
		}
		final int minText = Math.max(1, mPrefLineSize);
		final int maxPad = Math.max(0, mHeight - minText - clampedPadTopRaw());
		return Math.min(raw, maxPad);
	}

	/** Top pad clamped against the view alone, before the bottom pad is known. */
	private int clampedPadTopRaw() {
		final int raw = mTopPadding + mDrawerInsetTop;
		if (raw <= 0 || mHeight <= 0) {
			return 0;
		}
		final int minText = Math.max(1, mPrefLineSize);
		return Math.min(raw, Math.max(0, mHeight - minText));
	}

	/** Clamped top inset for game text (pixels). */
	private int textPadTop() {
		final int raw = clampedPadTopRaw();
		if (raw <= 0) {
			return 0;
		}
		final int minText = Math.max(1, mPrefLineSize);
		final int maxPad = Math.max(0, mHeight - minText - textPadBottom());
		return Math.min(raw, maxPad);
	}

	/** Drawable text area height after top/bottom padding. */
	private int contentHeight() {
		return Math.max(Math.max(1, mPrefLineSize),
				mHeight - textPadTop() - textPadBottom());
	}

	/**
	 * Re-measure the text area after an inset changed, keeping the player's
	 * place in the scrollback.
	 *
	 * <p>{@link #SCROLL_MIN} is derived from {@link #contentHeight()}, so every
	 * caller that moves an inset has to shift {@link #mScrollback} by the same
	 * amount or the view jumps. One copy, called from all of them.
	 */
	private void reflowForInsetChange() {
		if (mWidth <= 0 || mHeight <= 0) {
			return;
		}
		if (!mFingerDown) {
			stopFling();
		}
		calculateCharacterFeatures(mWidth, mHeight);
		final double slack = 5 * Window.this.getResources().getDisplayMetrics().density;
		if (mScrollback == SCROLL_MIN) {
			SCROLL_MIN = contentHeight() - slack;
			mScrollback = SCROLL_MIN;
		} else {
			double oldmin = SCROLL_MIN;
			SCROLL_MIN = contentHeight() - slack;
			mScrollback -= oldmin - SCROLL_MIN;
		}
	}

	/**
	 * Tell this window how far the soft keyboard has lifted it, so the
	 * keyboard-only bottom padding can come and go with the keyboard.
	 *
	 * <p>Pushed from {@link ChromeController#applyImeChromeLift}, which already
	 * owns the one authority for keyboard height — this must not grow a second
	 * estimator of its own.
	 */
	public final void setImeLiftPx(final int liftPx) {
		final int lift = liftPx < 0 ? 0 : liftPx;
		if (lift == mImeLiftPx) {
			return;
		}
		final boolean wasUp = mImeLiftPx > 0;
		mImeLiftPx = lift;
		if (mAvoidButtons || !mAvoidButtonRects.isEmpty()) {
			dropLineTiles();
			invalidate();
		}
		if (mBottomPaddingIme <= 0 || wasUp == (lift > 0)) {
			return;
		}
		reflowForInsetChange();
		invalidate();
	}

	/** Visible on-screen button rects in this window's pixel space. */
	public interface FloatingButtonObstacles {
		void collectWindowLocalRects(Window window, List<ButtonTextFlow.RectPx> dest);
	}

	public void setFloatingButtonObstacles(final FloatingButtonObstacles src) {
		mFloatingButtonObstacles = src;
	}

	/** Reflow when the switch is on, a hole was showing, or a hole just appeared. */
	static boolean shouldReflowAvoid(final boolean global, final boolean hadRects,
			final boolean hasRects) {
		return global || hadRects || hasRects;
	}

	public void onFloatingButtonsMoved() {
		if (!"mainDisplay".equals(mName) || mFloatingButtonObstacles == null) {
			return;
		}
		final boolean had = !mAvoidButtonRects.isEmpty();
		refreshAvoidButtonRects();
		if (!shouldReflowAvoid(mAvoidButtons, had, !mAvoidButtonRects.isEmpty())) {
			return;
		}
		dropLineTiles();
		invalidate();
	}

	private static final class AvoidHitSpan {
		final float viewTop;
		final float viewBottom;
		final float viewBaseline;
		final int bufferLine;
		final int visualRow;
		final int sliceFrom;
		final int holeCol1;
		final float blobLeft;
		final float blobRight;
		final ButtonTextFlow.Run[] runs;

		AvoidHitSpan(final float viewTop, final float viewBottom, final float viewBaseline,
				final int bufferLine, final int visualRow, final int sliceFrom,
				final int holeCol1, final float blobLeft, final float blobRight,
				final ButtonTextFlow.Run[] runs) {
			this.viewTop = viewTop;
			this.viewBottom = viewBottom;
			this.viewBaseline = viewBaseline;
			this.bufferLine = bufferLine;
			this.visualRow = visualRow;
			this.sliceFrom = sliceFrom;
			this.holeCol1 = holeCol1;
			this.blobLeft = blobLeft;
			this.blobRight = blobRight;
			this.runs = runs;
		}
	}

	private boolean avoidButtonsActive() {
		return "mainDisplay".equals(mName)
				&& (mAvoidButtons || !mAvoidButtonRects.isEmpty());
	}

	boolean textAvoidsButtons() {
		return mAvoidButtons;
	}

	private void refreshAvoidButtonRects() {
		mAvoidButtonRects.clear();
		if (!"mainDisplay".equals(mName) || mFloatingButtonObstacles == null) {
			return;
		}
		mFloatingButtonObstacles.collectWindowLocalRects(this, mAvoidButtonRects);
		if (mAvoidButtonMargin > 0) {
			for (int i = 0; i < mAvoidButtonRects.size(); i++) {
				mAvoidButtonRects.set(i, ButtonTextFlow.outset(mAvoidButtonRects.get(i),
						mAvoidButtonMargin));
			}
		}
	}

	private void beginAvoidWrapRow(final Line l, final int dataIndex, final float y,
			final int bufferLine) {
		mAvoidRemap = false;
		mAvoidVisualRows = 1;
		mAvoidY0 = y;
		mAvoidSliceFrom = 0;
		mAvoidBlobPx = null;
		mAvoidHoleCol0 = 0;
		mAvoidHoleCol1 = 0;
		mAvoidRuns.clear();
		if (!avoidButtonsActive() || mAvoidButtonRects.isEmpty() || dataIndex < 0
				|| mOneCharWidth <= 0 || mCalculatedRowsInWindow <= 0) {
			recordAvoidHitSpans(bufferLine, y, 1, 0, null);
			return;
		}
		int rowTop = Math.round(cellTop(y));
		int rowH = Math.max(1, mPrefLineSize);
		int rowBottom = rowTop + rowH;
		ButtonTextFlow.RectPx blob = ButtonTextFlow.mergedBlobPx(mAvoidButtonRects, rowTop,
				rowBottom);
		if (blob == null) {
			recordAvoidHitSpans(bufferLine, y, 1, 0, null);
			return;
		}
		int viewportCols = mCalculatedRowsInWindow;
		String plain = peekWrapRowCells(l, dataIndex);
		int n = plain.length();
		int scrollCols = (int) Math.floor(mScrollX / (float) mOneCharWidth);
		if (scrollCols < 0) {
			scrollCols = 0;
		}
		mAvoidSliceFrom = Math.min(scrollCols, n);
		int vis = n - mAvoidSliceFrom;
		if (vis > viewportCols) {
			vis = viewportCols;
		}
		if (vis < 0) {
			vis = 0;
		}
		int sliceEnd = mAvoidSliceFrom + vis;
		if (sliceEnd > n) {
			sliceEnd = n;
			vis = sliceEnd - mAvoidSliceFrom;
		}
		String slice = vis > 0 ? plain.substring(mAvoidSliceFrom, sliceEnd) : "";
		if (vis <= 0) {
			recordAvoidHitSpans(bufferLine, y, 1, mAvoidSliceFrom, null);
			return;
		}
		// Letters: hardBreak one character at a time. Words: break at spaces so
		// a word is not split across the button hole. The line's own soft wraps
		// are already Breaks. Global word-wrap is a different option.
		// Leftover on this screen row is not placed on the next one.
		boolean wordBreak = mAvoidBreakWords;
		boolean between = mAvoidFlow == WindowToken.AVOID_BUTTONS_FLOW_BETWEEN;
		List<ButtonTextFlow.Run> runs;
		if (!between) {
			runs = ButtonTextFlow.layoutInRow(vis, mAvoidButtonRects,
					rowTop, rowH, mOneCharWidth, viewportCols, wordBreak, !wordBreak, slice);
		} else {
			runs = ButtonTextFlow.layoutBetween(vis, mAvoidButtonRects, rowTop, rowH,
					mOneCharWidth, viewportCols, getWidth(), wordBreak, !wordBreak, slice);
		}
		mAvoidRuns.addAll(runs);
		mAvoidRemap = true;
		mAvoidVisualRows = 1;
		mAvoidBlobPx = blob;
		int[] holeCols = ButtonTextFlow.blobColumns(blob, mOneCharWidth, 0, viewportCols);
		if (holeCols != null) {
			mAvoidHoleCol0 = holeCols[0];
			mAvoidHoleCol1 = holeCols[1];
		}
		ButtonTextFlow.Run[] runArr = mAvoidRuns.isEmpty() ? null
				: mAvoidRuns.toArray(new ButtonTextFlow.Run[mAvoidRuns.size()]);
		recordAvoidHitSpans(bufferLine, y, mAvoidVisualRows, mAvoidSliceFrom, runArr);
	}

	private void recordAvoidHitSpans(final int bufferLine, final float logicalY0,
			final int visualRows, final int sliceFrom, final ButtonTextFlow.Run[] runs) {
		if (!avoidButtonsActive() || mPrefLineSize <= 0) {
			return;
		}
		int rows = visualRows < 1 ? 1 : visualRows;
		for (int i = 0; i < rows; i++) {
			float logical = logicalY0 + i * mPrefLineSize;
			int holeCol1 = mAvoidHoleCol1;
			float blobLeft = mAvoidBlobPx != null ? mAvoidBlobPx.left : 0f;
			float blobRight = mAvoidBlobPx != null ? mAvoidBlobPx.right : 0f;
			if (i > 0 && mAvoidFlow != WindowToken.AVOID_BUTTONS_FLOW_BETWEEN) {
				int step = mNewestAtTop ? -mPrefLineSize : mPrefLineSize;
				int rowTop = Math.round(cellTop(logicalY0)) + i * step;
				ButtonTextFlow.RectPx rowBlob = ButtonTextFlow.mergedBlobPx(mAvoidButtonRects,
						rowTop, rowTop + mPrefLineSize);
				if (rowBlob != null) {
					blobLeft = rowBlob.left;
					blobRight = rowBlob.right;
					int[] cols = ButtonTextFlow.blobColumns(rowBlob, mOneCharWidth, 0,
							mCalculatedRowsInWindow);
					if (cols != null) {
						holeCol1 = cols[1];
					}
				}
			}
			mAvoidHitSpans.add(new AvoidHitSpan(cellTop(logical), cellBottom(logical),
					screenBaselineY(logical), bufferLine, i, sliceFrom, holeCol1, blobLeft,
					blobRight, runs));
		}
	}

	/** This wrap row, one char per display column. */
	private String peekWrapRowCells(final Line l, final int dataIndex) {
		mAvoidWrapPlain.setLength(0);
		if (l == null || dataIndex < 0) {
			return "";
		}
		java.util.LinkedList<Unit> data = l.getData();
		if (data == null) {
			return "";
		}
		final char tail = maxScrollX() > 0f ? 'x' : ButtonTextFlow.WIDE_TAIL;
		for (int i = dataIndex; i < data.size(); i++) {
			Unit u = data.get(i);
			if (u instanceof TextTree.Break || u instanceof TextTree.NewLine) {
				break;
			}
			if (u instanceof TextTree.Text) {
				String s = ((TextTree.Text) u).getString();
				if (s != null) {
					CellWidth.appendCells(mAvoidWrapPlain, s, tail, wideAmbiguous());
				}
			}
		}
		return mAvoidWrapPlain.toString();
	}

	private ButtonTextFlow.Run avoidRunAt(final int wrapSrc) {
		int src = wrapSrc - mAvoidSliceFrom;
		if (src < 0) {
			return null;
		}
		for (int i = 0; i < mAvoidRuns.size(); i++) {
			ButtonTextFlow.Run r = mAvoidRuns.get(i);
			if (src >= r.srcStart && src < r.srcEnd) {
				return r;
			}
		}
		return null;
	}

	private int avoidWrapRowAdvance() {
		return 1;
	}

	private float avoidGlyphX(final ButtonTextFlow.Run run, final int destCol) {
		if (run != null && run.clipRight >= 0) {
			if (run.rightPocket) {
				return ButtonTextFlow.rightPocketViewX(destCol, run.holeCol1, run.anchorLeft,
						run.anchorRight, mOneCharWidth, mScrollX);
			}
			return ButtonTextFlow.panViewX(destCol, mAvoidSliceFrom, mOneCharWidth, mScrollX);
		}
		ButtonTextFlow.RectPx blob = blobForAvoidRun(run);
		int hole1 = holeCol1For(run, blob);
		if (blob != null && destCol >= hole1) {
			return ButtonTextFlow.rightPocketViewX(destCol, hole1, blob.left, blob.right,
					mOneCharWidth, mScrollX);
		}
		if (blob != null) {
			return ButtonTextFlow.leftPocketViewX(destCol, mAvoidSliceFrom, blob.left, blob.right,
					mOneCharWidth, mScrollX);
		}
		return ButtonTextFlow.panViewX(destCol, mAvoidSliceFrom, mOneCharWidth, mScrollX);
	}

	/** Row 0 keeps the blob captured at layout. Later wrap rows recompute it. */
	private ButtonTextFlow.RectPx blobForAvoidRun(final ButtonTextFlow.Run run) {
		if (run == null || run.visualRow <= 0) {
			return mAvoidBlobPx;
		}
		int step = mNewestAtTop ? -mPrefLineSize : mPrefLineSize;
		int rowTop = Math.round(cellTop(mAvoidY0)) + run.visualRow * step;
		ButtonTextFlow.RectPx blob = ButtonTextFlow.mergedBlobPx(mAvoidButtonRects, rowTop,
				rowTop + Math.max(1, mPrefLineSize));
		return blob != null ? blob : mAvoidBlobPx;
	}

	private int holeCol1For(final ButtonTextFlow.Run run, final ButtonTextFlow.RectPx blob) {
		if (run == null || run.visualRow <= 0) {
			return mAvoidHoleCol1;
		}
		int[] cols = ButtonTextFlow.blobColumns(blob, mOneCharWidth, 0, mCalculatedRowsInWindow);
		if (cols == null) {
			return mAvoidHoleCol1;
		}
		return cols[1];
	}

	private void clipAvoidGlyph(final Canvas c, final ButtonTextFlow.Run run, final int destCol) {
		if (run != null && run.clipRight >= 0) {
			int h = Math.max(1, getHeight());
			if (run.clipRight > run.clipLeft) {
				c.clipRect(run.clipLeft, 0, run.clipRight, h);
			} else {
				c.clipRect(0, 0, 0, 0);
			}
			return;
		}
		if (run != null && run.visualRow > 0) {
			ButtonTextFlow.RectPx blob = blobForAvoidRun(run);
			int[] cols = ButtonTextFlow.blobColumns(blob, mOneCharWidth, 0, mCalculatedRowsInWindow);
			int hole0 = cols != null ? cols[0] : mAvoidHoleCol0;
			int hole1 = cols != null ? cols[1] : mAvoidHoleCol1;
			int h = Math.max(1, getHeight());
			int w = Math.max(1, getWidth());
			if (blob == null) {
				return;
			}
			if (destCol < hole0) {
				c.clipRect(0, 0, blob.left, h);
			} else if (destCol >= hole1) {
				c.clipRect(blob.right, 0, w, h);
			} else {
				c.clipRect(0, 0, 0, 0);
			}
			return;
		}
		clipAvoidPocket(c, destCol);
	}

	/** Clip a panned remnant to the viewport pocket so it does not smear under the button. */
	private void clipAvoidPocket(final Canvas c, final int destCol) {
		if (mAvoidBlobPx == null || c == null) {
			return;
		}
		int h = Math.max(1, getHeight());
		int w = Math.max(1, getWidth());
		if (destCol < mAvoidHoleCol0) {
			c.clipRect(0, 0, mAvoidBlobPx.left, h);
		} else if (destCol >= mAvoidHoleCol1) {
			c.clipRect(mAvoidBlobPx.right, 0, w, h);
		} else {
			c.clipRect(0, 0, 0, 0);
		}
	}

	private boolean paintAvoidMappedText(final Canvas c, final Line l, final TextTree.Text text,
			final Paint textPaint, final Paint bgPaint, final boolean useBackground,
			final boolean scrollingGesture, final int linemode, final int startcol,
			final int endcol, final int[] io, final boolean[] linkFlag) {
		String s = text.getString();
		if (s == null) {
			s = "";
		}
		int n = text.charcount;
		int workingcol = io[0];
		int tapCol = io[1];
		int searchPlainPos = io[2];
		boolean doingLink = linkFlag[0];
		int consumed = 0;
		int linkedTo = 0;
		while (consumed < n) {
			ButtonTextFlow.Run run = avoidRunAt(workingcol + consumed);
			if (run == null) {
				consumed++;
				continue;
			}
			int src = workingcol + consumed - mAvoidSliceFrom;
			int take = Math.min(run.srcEnd - src, n - consumed);
			if (take <= 0) {
				break;
			}
			// A wide glyph the gap or the pan cuts is drawn whole and clipped.
			int utf16 = CellWidth.indexAtCell(s, consumed, wideAmbiguous());
			int utf16End = CellWidth.indexAfterCell(s, consumed + take - 1, wideAmbiguous());
			String piece = s.substring(utf16, utf16End);
			int cutCells = consumed - CellWidth.cells(s, 0, utf16, wideAmbiguous());
			int destCol = run.destCol + (src - run.srcStart);
			float dx = avoidGlyphX(run, destCol) - cutCells * mOneCharWidth;
			float dy = mAvoidY0 + run.visualRow * mPrefLineSize;
			c.save();
			try {
			clipAvoidGlyph(c, run, destCol);
			if (theSelection != null) {
				int finishCol = workingcol + consumed + take;
				boolean selected = false;
				switch (linemode) {
				case 1:
					selected = finishCol > startcol && workingcol + consumed <= endcol;
					break;
				case 2:
					selected = finishCol > startcol;
					break;
				case 3:
					selected = true;
					break;
				case 4:
					selected = workingcol + consumed <= endcol;
					break;
				default:
					break;
				}
				if (selected) {
					c.drawRect(dx, cellTop(dy), dx + cellWidth(CellWidth.cells(piece, wideAmbiguous())), cellBottom(dy),
							mTextSelectionIndicatorBackgroundPaint);
				}
			}
			if (useBackground) {
				c.drawRect(dx, cellTop(dy), dx + cellWidth(CellWidth.cells(piece, wideAmbiguous())), cellBottom(dy), bgPaint);
			}
			if (l == mSearchHighlightLine && mSearchMatchLen > 0
					&& !mSearchMatchStarts.isEmpty() && piece.length() > 0) {
				int unitPlainStart = searchPlainPos + (utf16);
				for (int mi = 0; mi < mSearchMatchStarts.size(); mi++) {
					int matchStart = mSearchMatchStarts.get(mi).intValue();
					int matchEnd = matchStart + mSearchMatchLen;
					int overlapStart = Math.max(matchStart, unitPlainStart);
					int overlapEnd = Math.min(matchEnd, unitPlainStart + piece.length());
					if (overlapStart >= overlapEnd) {
						continue;
					}
					int localStart = overlapStart - unitPlainStart;
					int localEnd = overlapEnd - unitPlainStart;
					float left = dx + cellWidthPrefix(piece, localStart);
					float right = left + cellWidthSpan(piece, localStart, localEnd);
					c.drawRect(left, cellTop(dy), right, cellBottom(dy), mSearchMatchPaint);
				}
			}
			boolean mxpLink = text.getHref() != null
					&& com.resurrection.blowtorch2.lib.service.mxp.MxpLinks.isMxpHref(text.getHref())
					&& !com.resurrection.blowtorch2.lib.service.mxp.MxpLinks.isExpireCommand(
							text.getHref());
			boolean osc8 = (mOsc8Links || mxpLink) && text.getHref() != null
					&& !com.resurrection.blowtorch2.lib.service.mxp.MxpLinks.isExpireCommand(
							text.getHref());
			Paint drawPaint = textPaint;
			if (osc8 || text.isLink() || doingLink) {
				if (text instanceof TextTree.WhiteSpace && !osc8) {
					for (int z = 0; z < linkBoxes.size(); z++) {
						if (linkBoxes.get(z).getData() == null) {
							linkBoxes.get(z).setData(mCurrentLink.toString());
						}
					}
					mCurrentLink.setLength(0);
					doingLink = false;
				} else {
					if (!osc8) {
						doingLink = true;
						// A cut glyph is in two pieces but once in the address.
						mCurrentLink.append(s, Math.max(utf16, linkedTo), utf16End);
						linkedTo = utf16End;
					}
					if (!scrollingGesture || mLinkMode == LINK_MODE.BACKGROUND) {
						Rect r = new Rect();
						final float linkY = screenBaselineY(dy);
						r.left = (int) dx;
						r.top = (int) (linkY - textPaint.getTextSize());
						r.right = (int) (dx + cellWidth(CellWidth.cells(piece, wideAmbiguous())));
						r.bottom = (int) (linkY + 5);
						fillLinkBackground(c, r);
						if (!scrollingGesture) {
							LinkBox linkbox = new LinkBox(null, r);
							if (osc8) {
								linkbox.setData(text.getHref());
							}
							linkbox.setLabel(piece);
							linkBoxes.add(linkbox);
						}
					}
					if (linkColor != null) {
						styleLinkGlyph(linkColor, textPaint);
						drawPaint = linkColor;
					}
				}
			}
			markTappableWords(c, text, dx, dy, drawPaint, scrollingGesture, tapCol + utf16,
					piece);
			drawTextOnGrid(c, piece, dx, dy, drawPaint);
			if (l == mSearchHighlightLine) {
				drawSearchMatchText(c, piece, dx, dy, searchPlainPos + utf16);
			}
			} finally {
				c.restore();
			}
			consumed += take;
		}
		io[0] = workingcol + n;
		io[1] = tapCol + s.length();
		io[2] = searchPlainPos + s.length();
		linkFlag[0] = doingLink;
		return doingLink;
	}

	/**
	 * Cover game text with drawer overlays without changing view layout
	 * (keeps button_window full-bleed). Pass zeros to clear.
	 */
	public final void setDrawerTextInsets(final int topPx, final int bottomPx) {
		int t = topPx < 0 ? 0 : topPx;
		int b = bottomPx < 0 ? 0 : bottomPx;
		if (t == mDrawerInsetTop && b == mDrawerInsetBottom) {
			return;
		}
		mDrawerInsetTop = t;
		mDrawerInsetBottom = b;
		reflowForInsetChange();
		invalidate();
		android.content.Context ctx = getContext();
		if (ctx instanceof MainWindow) {
			((MainWindow) ctx).scheduleRenawsAfterChromeRefresh();
		}
	}

	private void endTextSelectionMode(final View v) {
		v.setOnTouchListener(null);
		if (theSelection != null) {
			theSelection.start = null;
			theSelection.end = null;
		}
		theSelection = null;
		selectedSelector = null;
		mFingerDown = false;
		stopFling();
		Window.this.flushBuffer();
		Window.this.setBufferText(false);
		if (mMainWindowHandler != null) {
			mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_TEXTSELECTION_RELEASE);
		}
		v.invalidate();
	}
	
	/** Called from the MainWindow when the system encoding changes. 
	 * 
	 * @param value The new encoding value.
	 */
	protected final void updateEncoding(final String value) {
		mBuffer.setEncoding(value);
		mHoldBuffer.setEncoding(value);
	}

	private void updateWideAmbiguous(final boolean wide) {
		mHoldBuffer.setWideAmbiguous(wide);
		if (!mSharedBufferFollower && mBuffer.isWideAmbiguous() != wide) {
			mBuffer.setWideAmbiguous(wide);
			jumpToZero();
		}
		invalidateLineTiles();
		invalidate();
		kickBufferFollower();
	}

	private boolean wideAmbiguous() {
		return mBuffer != null && mBuffer.isWideAmbiguous();
	}

	/** Telnet ECHO changed hands. Only the main window has an input bar to hide,
	 * so the base class does nothing.
	 *
	 * @param enabled true when the client echoes locally (normal typing), false
	 *        while the server has taken echoing over — a password prompt.
	 */
	protected void onLocalEchoChanged(final boolean enabled) {
		// The input bar belongs to the activity, not to this view.
		if (mParent != null) {
			mParent.setLocalEchoOff(!enabled);
		}
	}

	/** Implementation of the settings handler routine to handle when settings change. 
	 * 
	 * @param key The key of the setting that changed.
	 * @param value The new value of the setting.
	 */
	protected final void doUpdateSetting(final String key, final String value) {
		mSettings.setOption(key, value);
	}
	
	/** Updates relevant draw routine structures and temporary values. Measures one character and handles the fit routine. 
	 * 
	 * @param width Window width.
	 * @param height Window height.
	 */
	public final void calculateCharacterFeatures(final int width, final int height) {
		
		if (height == 0 && width == 0) {
			return;
		}
		mCalculatedLinesInWindow = (int) (contentHeight() / mPrefLineSize);
		
		featurePaint.setTypeface(mPrefFont);
		applyTerminalFontFeatures(featurePaint);
		featurePaint.setTextSize(mPrefFontSize);
		float w = featurePaint.measureText("W");
		float i = featurePaint.measureText("i");
		mSqueezeToCells = CellPixels.proportional(w, i);
		mOneCharWidth = CellPixels.width(w, featurePaint.measureText("M"), i,
				featurePaint.measureText(" "), featurePaint.measureText("0"),
				featurePaint.measureText("\u4e00"));
		mCalculatedRowsInWindow = width / mOneCharWidth;
		if (mCalculatedRowsInWindow < 1) {
			mCalculatedRowsInWindow = 1;
		}
		// Columns the buffer wraps at. Deliberately NOT mCalculatedRowsInWindow:
		// getCalculatedColumns() hands that field to MainWindow.reportLiveNawsToService,
		// so widening it would tell the MUD "my terminal is 180 columns" while the
		// screen still shows 90 — the server would then wrap for a width the player
		// cannot see. The physical value stays the truth we send; only wrapping and
		// drawing use the wider canvas.
		mWrapColumns = (int) (mCalculatedRowsInWindow * mCanvasWidthFactor);
		if (mWrapColumns < mCalculatedRowsInWindow) {
			mWrapColumns = mCalculatedRowsInWindow;
		}
		if (mCalculatedLinesInWindow < 1) {
			mCalculatedLinesInWindow = 1;
		}
		
		selectionIndicatorVectorX = mOneCharWidth + mSelectionIndicatorHalfDimension;
		if (automaticBreaks) {
			this.setLineBreaks(0);
		}
		clampScrollX();
		
		if (mBuffer.getBrokenLineCount() == 0) {
			jumpToZero();
		}
		dropLineTiles();
	}

	/** Pixel width of {@code charCount} terminal cells (ANSI maps need a fixed grid). */
	private float cellWidth(final int charCount) {
		if (charCount <= 0 || mOneCharWidth <= 0) {
			return 0f;
		}
		return mOneCharWidth * (float) charCount;
	}

	/** Pixel width of a text unit on the fixed cell grid.
	 * Display cells come from {@link CellWidth} so a wide glyph's background
	 * and link box cover both columns. */
	private float cellWidth(final TextTree.Text text) {
		if (text == null) {
			return 0f;
		}
		final String s = text.getString();
		if (s == null || s.length() == 0) {
			return 0f;
		}
		return cellWidth(CellWidth.cells(s, wideAmbiguous()));
	}

	/** Pixel width of {@code s[0, utf16End)} on the display grid. */
	private float cellWidthPrefix(final String s, final int utf16End) {
		return cellWidth(CellWidth.cells(s, 0, utf16End, wideAmbiguous()));
	}

	/** Pixel width of {@code s[utf16Start, utf16End)} on the display grid. */
	private float cellWidthSpan(final String s, final int utf16Start, final int utf16End) {
		return cellWidth(CellWidth.cells(s, utf16Start, utf16End, wideAmbiguous()));
	}

	/**
	 * Draw {@code s} on a fixed terminal grid starting at {@code x}.
	 * ASCII and Block Elements occupy one cell; East-Asian-wide and emoji
	 * occupy two ({@link CellWidth}). Combining marks draw on the previous
	 * glyph and do not advance.
	 * Block elements (U+2580–U+259F) are painted geometrically so maps stay
	 * aligned even when the active font lacks those glyphs.
	 * Returns the pixel advance for the whole run.
	 */
	/** Reused so drawing a run of text does not allocate; getFontMetrics()
	 * returns a fresh object on every call. */
	private final Paint.FontMetrics mGridFontMetrics = new Paint.FontMetrics();

	/** Widths for a run of text, reused for the same reason. */
	private float[] mGridWidths = new float[256];

	/** Printable ASCII, probed once per font to learn whether it all sits on the grid. */
	private static final String ASCII_PROBE = buildAsciiProbe();

	private static String buildAsciiProbe() {
		final StringBuilder sb = new StringBuilder(0x7F - 0x20);
		for (int cp = 0x20; cp < 0x7F; cp++) {
			sb.append((char) cp);
		}
		return sb.toString();
	}

	// What the cached grid facts below were measured against. Advances depend on the
	// typeface and the text size, so those are the key -- not the Paint instance, since
	// drawing alternates between the body paint and the link paint.
	private Typeface mGridCacheTypeface = null;
	private float mGridCacheTextSize = -1f;
	private int mGridCacheCell = -1;
	private boolean mGridAsciiUniform = false;
	/** True while this line is a cell map: glyphs stay on column origins. */
	private boolean mPinGlyphsToCells;
	/** Reused by {@link #lineNeedsCellOrigins}; onDraw must not allocate per line. */
	private final StringBuilder mDrawLinePlain = new StringBuilder(128);
	/** Adjacent same-colour words joined during a fling; no per-frame String. */
	private final StringBuilder mCoalesceRun = new StringBuilder(128);
	/** workingcol / tapCol out-params for {@link #drawCoalescedScrollRun}. */
	private final int[] mCoalesceIo = new int[2];

	/**
	 * Refresh the cached font metrics and the "all printable ASCII is exactly one cell
	 * wide" answer, but only when the font actually changed. Both used to be recomputed
	 * for every drawn word: getTextWidths shapes the string through the text engine, so
	 * an ordinary line of output was being shaped twice, once to measure and once to draw.
	 */
	private void ensureGridCache(final Paint paint) {
		final Typeface tf = paint.getTypeface();
		final float ts = paint.getTextSize();
		if (tf == mGridCacheTypeface && ts == mGridCacheTextSize && mOneCharWidth == mGridCacheCell) {
			return;
		}
		mGridCacheTypeface = tf;
		mGridCacheTextSize = ts;
		mGridCacheCell = mOneCharWidth;
		paint.getFontMetrics(mGridFontMetrics);
		final int probeLen = ASCII_PROBE.length();
		if (mGridWidths.length < probeLen) {
			mGridWidths = new float[probeLen];
		}
		paint.getTextWidths(ASCII_PROBE, mGridWidths);
		boolean uniform = mOneCharWidth > 0;
		for (int i = 0; i < probeLen; i++) {
			if (Math.abs(mGridWidths[i] - mOneCharWidth) >= 0.01f) {
				uniform = false;
				break;
			}
		}
		mGridAsciiUniform = uniform;
	}

	private boolean lineNeedsCellOrigins(final Line line) {
		// 6 Sep 2026, 79-line dense-colour fling: 4–6ms/frame. Same during a
		// no-glyph walk. Not enough alone to reach 16ms.
		mDrawLinePlain.setLength(0);
		if (line == null) {
			return false;
		}
		final java.util.LinkedList<TextTree.Unit> data = line.getData();
		if (data == null) {
			return false;
		}
		for (final TextTree.Unit u : data) {
			if (u instanceof TextTree.Text) {
				final String s = ((TextTree.Text) u).getString();
				if (s != null) {
					mDrawLinePlain.append(s);
				}
			}
		}
		return TextTree.paintPinsToCellGrid(mDrawLinePlain);
	}

	/**
	 * Finger or fling: one drawText for this colour's words. Idle frames keep
	 * the per-unit path (selection, search, tap chrome, links).
	 */
	private boolean shouldCoalesceScrollRun(final boolean scrollingGesture,
			final TextTree.Line line, final TextTree.Text text, final boolean doingLink) {
		return scrollingGesture
				&& !mAvoidRemap
				&& theSelection == null
				&& selectedSelector == null
				&& line != mSearchHighlightLine
				&& !mPinGlyphsToCells
				&& !doingLink
				&& text != null
				&& text.getHref() == null
				&& !text.isLink();
	}

	/**
	 * Consume following TEXT/WHITESPACE units of this colour from
	 * {@link #unitIterator}. Stops before COLOR, newline, or a link.
	 * {@code io[0]} is workingcol, {@code io[1]} is tapCol.
	 * 6 Sep 2026 settled dense-colour fling (addMs=0, 79–80 lines): ~1000
	 * coalesced runs, ~960 drawText, gridMs 14–16 of worst 34–38 (avg 17–31).
	 * Same afternoon, no-glyph walk: worst 19–22, gridMs=0, restMs ~12, pinScan
	 * 5–6, colorMs 3–4. Paper fill <1ms (black is the paper colour). hw=1.
	 */
	private float drawCoalescedScrollRun(final Canvas c, final TextTree.Text first,
			final float x, final float y, final Paint textPaint, final Paint bgPaint,
			final boolean useBackground, final int[] io) {
		mCoalesceRun.setLength(0);
		TextTree.drainSamePaintText(unitIterator, first, mCoalesceRun, io);
		if (useBackground && mCoalesceRun.length() > 0) {
			c.drawRect(x, cellTop(y), x + cellWidth(CellWidth.cells(mCoalesceRun, wideAmbiguous())),
					cellBottom(y), bgPaint);
		}
		return x + drawTextOnGrid(c, mCoalesceRun, x, y, textPaint);
	}

	/** True when the unit is nothing but spaces. */
	private static boolean isAllSpaces(final CharSequence s, final int len) {
		for (int i = 0; i < len; i++) {
			if (s.charAt(i) != ' ') {
				return false;
			}
		}
		return true;
	}

	/** True when every character is printable ASCII, so the probe above covers it. */
	private static boolean isPlainAscii(final CharSequence s, final int len) {
		for (int i = 0; i < len; i++) {
			final char ch = s.charAt(i);
			if (ch < 0x20 || ch > 0x7E) {
				return false;
			}
		}
		return true;
	}

	private float drawTextOnGrid(final Canvas c, final CharSequence s, final float x, final float y,
			final Paint paint) {
		if (s == null || s.length() == 0) {
			return 0f;
		}
		final float baseline = screenBaselineY(y);
		final float cell = mOneCharWidth;

		if (blinkGlyphsHiddenThisUnit()) {
			return gridAdvance(s);
		}

		// A space paints nothing, so the only reason to hand one to the canvas is a
		// decoration that spans it. Backgrounds, selection and search matches are all
		// drawn as their own rectangles by the caller, which leaves underline. About
		// half of all units are whitespace -- every gap between two words is its own
		// unit -- so skipping them halves the number of draw calls a line costs.
		final int spaceLen = s.length();
		if (isAllSpaces(s, spaceLen)
				&& !paint.isUnderlineText() && !paint.isStrikeThruText()
				&& !mSgr.doubleUnderline()) {
			return cell * spaceLen;
		}
		ensureGridCache(paint);
		final boolean overlayPass = paint == mWeightPaint;

		// Cell-map lines stay on cell origins (batched drawText drifted after
		// emoji fallback). Other uniform ASCII is one drawText per colour run.
		// Upright ASCII does not clip: 5 Sep 2026, per-glyph clips were ~30ms of
		// a 40ms frame. 6 Sep 2026 settled dense-colour fling: clips 0–1, gridMs
		// 13–20 of worst 32–38ms (~900–1100 drawText). Skipping those drawTexts
		// (walk): worst 19–22. Paper-only frames were <1ms. Italic still clips.
		final float drawnWidth;
		if (mGridAsciiUniform && isPlainAscii(s, s.length())) {
			final boolean clipItalic = paint.getTextSkewX() != 0f;
			if (clipItalic) {
				final Paint.FontMetrics fm = mGridFontMetrics;
				final float textTop = baseline + fm.ascent;
				final float textBot = baseline + fm.descent + 1f;
				c.save();
				c.clipRect(x, textTop, x + s.length() * cell, textBot);
			}
			if (mPinGlyphsToCells) {
				for (int i = 0; i < s.length(); i++) {
					c.drawText(s, i, i + 1, x + i * cell, baseline, paint);
				}
			} else {
				c.drawText(s, 0, s.length(), x, baseline, paint);
			}
			if (clipItalic) {
				c.restore();
			}
			drawnWidth = cell * s.length();
		} else {

			final Paint.FontMetrics fm = mGridFontMetrics;
			// Block fills use the full line box; text must keep room below the baseline
			// for descenders (y, g, j, p) — clipping to baseline cut them off.
			final float lineTop = baseline - mPrefLineSize + Math.max(0, mPrefLineExtra);
			final float lineBot = baseline + Math.max(fm.descent + 1f, (float) mPrefLineExtra);
			final float textTop = baseline + fm.ascent;
			final float textBot = baseline + fm.descent + 1f;

			final int len = s.length();
			if (mGridWidths.length < len) {
				mGridWidths = new float[len];
			}
			paint.getTextWidths(s, 0, len, mGridWidths);

			float cursor = x;
			float lastGlyphX = x;
			int lastGlyphCols = 1;
			int i = 0;
			while (i < len) {
				final int cp = Character.codePointAt(s, i);
				final int charCount = Character.charCount(cp);
				final int cols = CellWidth.cells(cp, wideAmbiguous());
				final boolean isBlock = cp >= 0x2580 && cp <= 0x259F;
				final float w = mGridWidths[i];

				if (cols == 0) {
					c.save();
					c.clipRect(lastGlyphX, textTop,
							lastGlyphX + lastGlyphCols * cell, textBot);
					c.drawText(s, i, i + charCount, lastGlyphX, baseline, paint);
					c.restore();
					i += charCount;
					continue;
				}

				final boolean exactCell = cols == 1 && !isBlock && Math.abs(w - cell) < 0.01f;
				final boolean fitsCell = cols == 1 && !isBlock && w > 0f && w <= cell + 0.5f;

				if (exactCell || fitsCell) {
					c.drawText(s, i, i + charCount, cursor, baseline, paint);
				} else if (isBlock) {
					if (!overlayPass) {
						c.save();
						c.clipRect(cursor, lineTop, cursor + cols * cell, lineBot);
						drawBlockElement(c, cp, cursor, lineTop, lineBot, cols * cell, paint);
						c.restore();
					}
				} else if (cols == 2) {
					c.save();
					c.clipRect(cursor, lineTop, cursor + 2f * cell, lineBot);
					if (CellWidth.isAmbiguous(cp)) {
						drawAmbiguousWide(c, s, i, i + charCount, cp, cursor, baseline, paint, w,
								2f * cell);
					} else {
						drawGlyphInRoom(c, s, i, i + charCount, cursor, baseline, paint, w,
								2f * cell);
					}
					c.restore();
				} else if (mSqueezeToCells) {
					drawGlyphInRoom(c, s, i, i + charCount, cursor, baseline, paint, w, cell);
				} else {
					c.save();
					c.clipRect(cursor, textTop, cursor + cell, textBot);
					c.drawText(s, i, i + charCount, cursor, baseline, paint);
					c.restore();
				}
				lastGlyphX = cursor;
				lastGlyphCols = cols;
				cursor += cols * cell;
				i += charCount;
			}
			drawnWidth = cursor - x;
		}
		if (!overlayPass) {
			drawDoubleUnderlineHairline(c, x, y, drawnWidth, paint);
		}
		if (paintWeight() && !overlayPass) {
			mWeightPaint.setTextSize(paint.getTextSize());
			mWeightPaint.setAntiAlias(true);
			mWeightPaint.setColor(paint.getColor());
			mWeightPaint.setTypeface(Typeface.create(mPrefFont, Typeface.BOLD));
			applyTerminalFontFeatures(mWeightPaint);
			mWeightPaint.setFakeBoldText(true);
			mWeightPaint.setTextSkewX(paint.getTextSkewX());
			drawTextOnGrid(c, s, x, y, mWeightPaint);
		}
		return drawnWidth;
	}

	/**
	 * A frame piece has to touch the next one, so it is stretched over both
	 * cells. Any other symbol keeps its shape and sits in the middle.
	 */
	private void drawAmbiguousWide(final Canvas c, final CharSequence s, final int start,
			final int end, final int cp, final float x, final float baseline,
			final Paint paint, final float w, final float room) {
		if (w <= 0f || w > room || !CellWidth.joinsNeighbour(cp)) {
			drawGlyphInRoom(c, s, start, end, x + Math.max(0f, (room - w) / 2f), baseline,
					paint, w, room);
			return;
		}
		final float was = paint.getTextScaleX();
		paint.setTextScaleX(was * room / w);
		c.drawText(s, start, end, x, baseline, paint);
		paint.setTextScaleX(was);
	}

	/** Draw one glyph whose advance is {@code w}, narrowed to {@code room} if the face needs it. */
	private void drawGlyphInRoom(final Canvas c, final CharSequence s, final int start,
			final int end, final float x, final float baseline, final Paint paint,
			final float w, final float room) {
		if (!mSqueezeToCells || w <= room) {
			c.drawText(s, start, end, x, baseline, paint);
			return;
		}
		final float was = paint.getTextScaleX();
		paint.setTextScaleX(was * room / w);
		c.drawText(s, start, end, x, baseline, paint);
		paint.setTextScaleX(was);
	}

	/**
	 * Highlight the selected part of one unit. {@code from} and {@code to} are
	 * columns inside it, ends included. {@code linemode} is 1 for a one-row
	 * selection, 2 for its first row, 3 in between, 4 for its last row.
	 */
	private void drawSelectionBehind(final Canvas c, final TextTree.Text text, final float x,
			final float y, final int linemode, final int from, final int to) {
		final String s = text.getString();
		if (linemode < 1 || linemode > 4 || s == null) {
			return;
		}
		final int a = linemode <= 2 ? CellWidth.indexAtCell(s, from, wideAmbiguous()) : 0;
		final int b = linemode == 1 || linemode == 4
				? CellWidth.indexAfterCell(s, to, wideAmbiguous()) : s.length();
		if (a >= b) {
			return;
		}
		c.drawRect(x + cellWidthPrefix(s, a), cellTop(y), x + cellWidthPrefix(s, b),
				cellBottom(y), mTextSelectionIndicatorBackgroundPaint);
	}

	private float gridAdvance(final CharSequence s) {
		if (s == null || s.length() == 0) {
			return 0f;
		}
		if (mGridAsciiUniform && isPlainAscii(s, s.length())) {
			return mOneCharWidth * s.length();
		}
		return mOneCharWidth * CellWidth.cells(s, wideAmbiguous());
	}

	private boolean blinkGlyphsHiddenThisUnit() {
		if (mSgr.fastBlink()) {
			mBlinkSawThisFrame = true;
			mBlinkFastSawThisFrame = true;
			return mBlinkHiddenFast;
		}
		if (mSgr.blink()) {
			mBlinkSawThisFrame = true;
			return mBlinkHiddenSlow;
		}
		return false;
	}

	private void drawDoubleUnderlineHairline(final Canvas c, final float x, final float y,
			final float width, final Paint paint) {
		if (!mSgr.doubleUnderline() || width <= 0f || c == null || paint == null) {
			return;
		}
		// Two equal hairlines. A density-tall rect under Paint's native underline
		// was one thin stroke plus a bar (measured on the baudtest Doubleul row).
		final float stroke = Math.max(1f, mDensity * 0.35f);
		final float gap = Math.max(2f, mDensity);
		final float y1 = screenBaselineY(y) + Math.max(1f, mDensity);
		final float y2 = y1 + stroke + gap;
		c.drawRect(x, y1, x + width, y1 + stroke, paint);
		c.drawRect(x, y2, x + width, y2 + stroke, paint);
	}

	private void scheduleBlinkIfNeeded() {
		final boolean scrollingNow = mFingerDown
				|| Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY;
		if (!mBlinkSawThisFrame || !windowShowing || scrollingNow) {
			removeCallbacks(mBlinkInvalidate);
			mBlinkPosted = false;
			return;
		}
		if (mBlinkPosted) {
			return;
		}
		mBlinkPosted = true;
		final long delay = mBlinkFastSawThisFrame ? SgrStyle.BLINK_FAST_MS
				: SgrStyle.BLINK_SLOW_MS;
		postDelayed(mBlinkInvalidate, delay);
	}

	/** Reused by {@link #drawInlineImage}; onDraw must not allocate per frame. */
	private final android.graphics.Rect mInlineImageSrc = new android.graphics.Rect();
	private final android.graphics.RectF mInlineImageDst = new android.graphics.RectF();
	private android.graphics.Paint mInlineImagePaint;
	/** True once this Window has asked the image store to tell it about loads. */
	private boolean mInlineImageListening;

	/**
	 * Draw a picture over the block of lines a marker reserved for it.
	 *
	 * <p>The block is the marker's own line and the blank lines after it, so its
	 * height is a whole number of line heights and no line is ever a different
	 * size from its neighbours. That is the whole trick: scrolling, selection,
	 * link hit boxes and the scrollbar all assume a uniform line height, and
	 * this leaves every one of those assumptions true.
	 *
	 * <p>Both directions are handled. With "newest at top" on, the lines after
	 * the marker are drawn <i>above</i> it, so the top of the box is whichever
	 * end came out smaller on screen rather than the marker's own line.
	 *
	 * <p>Nothing is drawn while the picture is still loading, or if it never
	 * arrived. The reserved lines are simply blank, which is what they already
	 * were.
	 */
	private void drawInlineImage(final Canvas c, final Line line, final float baselineY) {
		String key = line.getInlineImageKey();
		if (key == null) {
			return;
		}
		android.graphics.Bitmap bmp = FrameImageStore.get().getBitmap(key);
		if (bmp == null || bmp.isRecycled()) {
			return;
		}
		int lines = line.getInlineImageLines();
		if (lines < 1) {
			lines = 1;
		}
		float thisEnd = cellTop(baselineY);
		float otherEnd = cellTop(baselineY + ((lines - 1) * mPrefLineSize));
		float top = Math.min(thisEnd, otherEnd);
		float height = lines * mPrefLineSize;
		// A hair of margin so a light picture does not run into the screen edge.
		float left = 2 * mDensity;
		float width = mWidth - (left * 2);
		if (width <= 0 || height <= 0) {
			return;
		}

		// Fit inside the box and keep the proportions. A map stretched to the
		// shape of a text block is a map you cannot read distances off.
		float scale = Math.min(width / bmp.getWidth(), height / bmp.getHeight());
		float drawW = bmp.getWidth() * scale;
		float drawH = bmp.getHeight() * scale;
		float drawX = left + ((width - drawW) / 2f);
		float drawY = top + ((height - drawH) / 2f);

		if (mInlineImagePaint == null) {
			mInlineImagePaint = new android.graphics.Paint();
			mInlineImagePaint.setFilterBitmap(true);
			mInlineImagePaint.setAntiAlias(true);
		}
		mInlineImageSrc.set(0, 0, bmp.getWidth(), bmp.getHeight());
		mInlineImageDst.set(drawX, drawY, drawX + drawW, drawY + drawH);
		c.drawBitmap(bmp, mInlineImageSrc, mInlineImageDst, mInlineImagePaint);
	}

	/** Repaint when a picture finishes loading after the line was already drawn. */
	private final FrameImageStore.Listener mInlineImageRepaint = new FrameImageStore.Listener() {
		@Override
		public void onFrameImageChanged(String key) {
			postInvalidate();
		}
	};

	/** Top of the ANSI background / block cell for baseline {@code y}. */
	private float cellTop(final float baselineY) {
		final float y = screenBaselineY(baselineY);
		return y - mPrefLineSize + Math.max(0, mPrefLineExtra);
	}

	/** Bottom of the ANSI background cell — includes descender room. */
	private float cellBottom(final float baselineY) {
		return screenBaselineY(baselineY) + Math.max(2, mPrefLineExtra + 2);
	}

	/**
	 * Paint Unicode Block Elements into a single cell. Returns true if handled.
	 * Shades are opaque blends (not alpha) so they keep a hard cell edge on colored backgrounds.
	 * @see <a href="https://www.unicode.org/charts/PDF/U2580.pdf">U+2580 Block Elements</a>
	 */
	private boolean drawBlockElement(final Canvas c, final int cp, final float left,
			final float top, final float bot, final float cell, final Paint paint) {
		if (cp < 0x2580 || cp > 0x259F) {
			return false;
		}
		final int oldStyle = paint.getStyle() == Paint.Style.FILL ? 0
				: (paint.getStyle() == Paint.Style.STROKE ? 1 : 2);
		paint.setStyle(Paint.Style.FILL);
		final float h = bot - top;
		final float right = left + cell;
		switch (cp) {
		case 0x2588: // FULL BLOCK
			c.drawRect(left, top, right, bot, paint);
			break;
		case 0x2580: // UPPER HALF
			c.drawRect(left, top, right, top + h * 0.5f, paint);
			break;
		case 0x2584: // LOWER HALF
			c.drawRect(left, top + h * 0.5f, right, bot, paint);
			break;
		case 0x258C: // LEFT HALF
			c.drawRect(left, top, left + cell * 0.5f, bot, paint);
			break;
		case 0x2590: // RIGHT HALF
			c.drawRect(left + cell * 0.5f, top, right, bot, paint);
			break;
		case 0x2591: // LIGHT SHADE
		case 0x2592: // MEDIUM SHADE
		case 0x2593: // DARK SHADE
			{
				final int amount = (cp == 0x2591) ? 64 : (cp == 0x2592) ? 128 : 192;
				final int color = paint.getColor();
				paint.setColor(LightPaper.shadeTowardPaper(color, amount, mLightPaper,
						mLightPaperShade));
				c.drawRect(left, top, right, bot, paint);
				paint.setColor(color);
			}
			break;
		default:
			{
				// Remaining partial blocks (⅛…⅞): approximate by filled fraction.
				if (cp >= 0x2581 && cp <= 0x2587) {
					final float frac = (cp - 0x2580) / 8f; // lower N/8
					c.drawRect(left, bot - h * frac, right, bot, paint);
				} else if (cp >= 0x2589 && cp <= 0x258F) {
					c.drawRect(left, top, left + cell * ((cp - 0x2588) / 8f), bot, paint);
				} else {
					c.drawRect(left, top, right, bot, paint);
				}
			}
			break;
		}
		if (oldStyle == 1) {
			paint.setStyle(Paint.Style.STROKE);
		} else if (oldStyle == 2) {
			paint.setStyle(Paint.Style.FILL_AND_STROKE);
		}
		return true;
	}
	

	/** Setter for mName.
	 * 
	 * @param name New name value.
	 */
	public final void setName(final String name) {
		mName = name;
	}
	
	/** Getter for mName. 
	 * 
	 * @return The name of this window.
	 */
	public final String getName() {
		return mName;
	}
	

	@Override
	public boolean dispatchTouchEvent(final MotionEvent event) {
		if (mStyleGrabber != null
				&& (mStyleGrabber.isOn() || mStyleGrabber.consumingGesture())) {
			if (mStyleGrabber.onTouch(event)) {
				invalidate();
				return true;
			}
		}
		return super.dispatchTouchEvent(event);
	}

	public void setStyleGrabberMode(final int mode) {
		if (mStyleGrabber == null) {
			return;
		}
		mStyleGrabber.setMode(mode);
		if (mode == GrabberCommand.MODE_OFF) {
			mStyleGrabberModels = null;
		} else {
			stopFling();
			mLastFrameTime = 0;
			cancelPrefixPickGesture();
			mPrefixPickMode = PickCommand.MODE_OFF;
		}
	}

	public void setPrefixPickMode(final int mode) {
		mPrefixPickMode = mode;
		if (mode == PickCommand.MODE_OFF) {
			cancelPrefixPickGesture();
			mPrefixPickPrefix = "";
			mPrefixPickSent = false;
		} else {
			stopFling();
			if (mStyleGrabber != null && mStyleGrabber.isOn()) {
				mStyleGrabber.setMode(GrabberCommand.MODE_OFF);
				mStyleGrabberModels = null;
			}
		}
		invalidate();
	}

	public String getPrefixPickPrefix() {
		return mPrefixPickPrefix == null ? "" : mPrefixPickPrefix;
	}

	/** Lua: hold a pad tile; prefix is that tile's tap command. */
	public void prefixPickHoldButton(final String prefix) {
		mPrefixPickSent = false;
		setPrefixPickPrefix(prefix);
	}

	/** Lua: swipe/slide from a tile onto the game text (screen coordinates). */
	public void prefixPickSlide(final String prefix, final double rawX,
			final double rawY) {
		setPrefixPickPrefix(prefix);
		int[] loc = new int[2];
		getLocationOnScreen(loc);
		float x = (float) rawX - loc[0];
		float y = (float) rawY - loc[1];
		if (!mPrefixPickFinger) {
			beginPrefixPickFinger(x, y);
		} else {
			handlePrefixPickMove(x, y);
		}
	}

	private void prefixPickSlideFromEvent(final String prefix,
			final MotionEvent e, final int pointerIndex) {
		if (e == null || pointerIndex < 0 || pointerIndex >= e.getPointerCount()) {
			return;
		}
		float rawX = e.getRawX() - e.getX() + e.getX(pointerIndex);
		float rawY = e.getRawY() - e.getY() + e.getY(pointerIndex);
		prefixPickSlide(prefix, rawX, rawY);
	}

	/** Lua: second finger on the full-bleed pad. Returns that pointer id. */
	public int prefixPickSecondDown(final String prefix, final MotionEvent e) {
		if (e == null) {
			return -1;
		}
		int idx = e.getActionIndex();
		prefixPickSlideFromEvent(prefix, e, idx);
		return e.getPointerId(idx);
	}

	/** Lua: move of the word finger while the pad still holds the tile. */
	public void prefixPickSecondMove(final String prefix, final MotionEvent e,
			final double pointerId) {
		if (e == null) {
			return;
		}
		int idx = e.findPointerIndex((int) pointerId);
		prefixPickSlideFromEvent(prefix, e, idx);
	}

	/** Lua: view X of the pointer that caused this action (POINTER_DOWN/UP). */
	public float prefixPickActionX(final MotionEvent e) {
		if (e == null) {
			return 0f;
		}
		return e.getX(e.getActionIndex());
	}

	/** Lua: view Y of the pointer that caused this action. */
	public float prefixPickActionY(final MotionEvent e) {
		if (e == null) {
			return 0f;
		}
		return e.getY(e.getActionIndex());
	}

	/** Lua: pointer id of the pointer that caused this action. */
	public int prefixPickActionPointerId(final MotionEvent e) {
		if (e == null) {
			return -1;
		}
		return e.getPointerId(e.getActionIndex());
	}

	/** Lua: finger up on the tile. True when a word was sent. */
	public boolean prefixPickButtonFingerUp() {
		boolean sent = mPrefixPickSent;
		if (mPrefixPickFinger) {
			endPrefixPickFinger(true);
			sent = mPrefixPickSent;
		}
		mPrefixPickSent = false;
		return sent;
	}

	/** Lua: pad cancelled the gesture (second finger on the pad, ACTION_CANCEL). */
	public void prefixPickButtonCancel() {
		if (mPrefixPickFinger) {
			endPrefixPickFinger(false);
		}
		mPrefixPickSent = false;
	}

	public void setPrefixPickPrefix(final String prefix) {
		mPrefixPickPrefix = prefix == null ? "" : prefix;
		if (mPrefixPickFinger) {
			invalidate();
		}
	}

	public void cancelPrefixPickGesture() {
		cancelPrefixPickLongPress();
		cancelPrefixPickEdge();
		endPrefixPickFinger(false);
	}

	private boolean hasPrefixPickPrefix() {
		return PrefixWordJoin.usablePrefix(mPrefixPickPrefix);
	}

	private boolean windowStartsPickOnDown() {
		if (mPrefixPickMode == PickCommand.MODE_ONCE
				|| mPrefixPickMode == PickCommand.MODE_HOLD
				|| mPrefixPickMode == PickCommand.MODE_TAP) {
			return true;
		}
		return mPrefixPickMode == PickCommand.MODE_BUTTON_DOUBLE
				&& hasPrefixPickPrefix();
	}

	private void beginPrefixPickFinger(final float x, final float y) {
		if (theSelection != null) {
			return;
		}
		cancelTapLongPress();
		cancelPrefixPickLongPress();
		dismissLoupe();
		mPrefixPickFinger = true;
		mPrefixPickSent = false;
		mPrefixPickFingerX = x;
		mPrefixPickFingerY = y;
		stopFling();
		if (!mBufferText) {
			setBufferText(true);
			mPrefixPickFroze = true;
		} else {
			mPrefixPickFroze = false;
		}
		updatePrefixPickAt(x, y);
		updatePrefixPickEdge(y);
		invalidate();
	}

	private void endPrefixPickFinger(final boolean send) {
		cancelPrefixPickEdge();
		String word = mPrefixPickWord;
		if (mPrefixPickFroze) {
			flushBuffer();
			mPrefixPickFroze = false;
		}
		mPrefixPickFinger = false;
		mPrefixPickWord = null;
		mPrefixPickSpan = null;
		mPrefixPickSent = send && word != null;
		if (mPrefixPickSent && mMainWindowHandler != null) {
			mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
					MainWindow.MESSAGE_PREFIX_PICK_WORD, word));
		}
		invalidate();
	}

	private void updatePrefixPickAt(final float x, final float y) {
		mPrefixPickFingerX = x;
		mPrefixPickFingerY = y;
		mPrefixPickWord = null;
		mPrefixPickSpan = null;
		mPrefixPickBox.setEmpty();
		mPrefixPickRowText = "";
		if (mBuffer == null || mOneCharWidth <= 0 || mPrefLineSize <= 0) {
			return;
		}
		int broken = touchYToBufferLine(y);
		if (broken < 0) {
			broken = 0;
		}
		TextTree.Line line = lineAtBroken(broken);
		if (line == null) {
			return;
		}
		mPrefixPickBroken = broken;
		int visualCol = touchXToColumn(x, y);
		String plain = TextTree.deColorLine(line).toString();
		java.util.List<String> rows = PrefixPickHit.visualRows(line);
		if (mPrefixPickWrapRow >= 0 && mPrefixPickWrapRow < rows.size()) {
			mPrefixPickRowText = rows.get(mPrefixPickWrapRow);
		}
		AlnumWordAt.Span span = PrefixPickHit.spanOnRows(plain, rows,
				mPrefixPickWrapRow, visualCol, wideAmbiguous());
		if (span == null) {
			return;
		}
		mPrefixPickWord = span.text;
		mPrefixPickSpan = span;
		int rowStart = PrefixPickHit.rowStart(rows, mPrefixPickWrapRow);
		String row = (mPrefixPickWrapRow >= 0 && mPrefixPickWrapRow < rows.size())
				? rows.get(mPrefixPickWrapRow) : "";
		mPrefixPickRowText = row;
		int visStart = Math.max(span.start, rowStart);
		int visEnd = Math.min(span.end, rowStart + row.length());
		int cells = Math.max(1, CellWidth.cells(row, visStart - rowStart, visEnd - rowStart, wideAmbiguous()));
		int wrapSrc = visStart - rowStart;
		if (wrapSrc < 0) {
			wrapSrc = 0;
		}
		int left;
		int top;
		int bottom;
		if (avoidViewCell(broken, CellWidth.cells(row, 0, wrapSrc, wideAmbiguous()), mAvoidCellIo)) {
			left = (int) mAvoidCellIo[0];
			top = (int) mAvoidCellIo[2];
			bottom = (int) mAvoidCellIo[3];
			int wrapEnd = CellWidth.cells(row, 0, visEnd - rowStart, wideAmbiguous()) - 1;
			if (wrapEnd > CellWidth.cells(row, 0, wrapSrc, wideAmbiguous()) && avoidViewCell(broken, wrapEnd, mAvoidCellIo)) {
				int rightCell = (int) mAvoidCellIo[0] + mOneCharWidth;
				if (rightCell > left) {
					cells = Math.max(1, (rightCell - left) / Math.max(1, mOneCharWidth));
				}
			}
		} else {
			left = (int) PrefixPickLoupe.cellLeft(
					CellWidth.cells(row, 0, wrapSrc, wideAmbiguous()), mOneCharWidth, mScrollX);
			float a = bufferLineToScreenY(broken, 0f);
			float b = bufferLineToScreenY(broken, mPrefLineSize);
			top = (int) Math.min(a, b);
			bottom = (int) Math.max(a, b);
		}
		int right = left + cells * mOneCharWidth;
		mPrefixPickBox.set(left, top, right, bottom);
	}

	private TextTree.Line lineAtBroken(final int broken) {
		if (mBuffer == null || mBuffer.getLines() == null) {
			return null;
		}
		int working = 0;
		for (TextTree.Line l : mBuffer.getLines()) {
			int rows = 1 + l.breaks;
			if (broken >= working && broken < working + rows) {
				mPrefixPickWrapRow = broken - working;
				return l;
			}
			working += rows;
		}
		return null;
	}

	private void handlePrefixPickMove(final float x, final float y) {
		updatePrefixPickAt(x, y);
		updatePrefixPickEdge(y);
		invalidate();
	}

	private void updatePrefixPickEdge(final float y) {
		float edge = 48f * mDensity;
		int topBand = textPadTop() + (int) edge;
		int bottomBand = mHeight - textPadBottom() - (int) edge;
		boolean inEdge = y < topBand || y > bottomBand;
		if (inEdge) {
			applyPrefixPickEdgeScroll(y);
			if (mPrefixPickEdge == null) {
				mPrefixPickEdge = new Runnable() {
					public void run() {
						if (!mPrefixPickFinger) {
							return;
						}
						applyPrefixPickEdgeScroll(mPrefixPickFingerY);
						postDelayed(this, 32);
					}
				};
				postDelayed(mPrefixPickEdge, 32);
			}
		} else {
			cancelPrefixPickEdge();
		}
	}

	private void applyPrefixPickEdgeScroll(final float y) {
		if (!mPrefixPickFinger || mPrefLineSize <= 0 || mBuffer == null) {
			return;
		}
		float edge = 48f * mDensity;
		int topBand = textPadTop() + (int) edge;
		int bottomBand = mHeight - textPadBottom() - (int) edge;
		float step = mPrefLineSize * 0.4f;
		if (y < topBand) {
			mScrollback += mNewestAtTop ? -step : step;
		} else if (y > bottomBand) {
			mScrollback += mNewestAtTop ? step : -step;
		} else {
			return;
		}
		if (mScrollback < SCROLL_MIN) {
			mScrollback = SCROLL_MIN;
		} else if (mScrollback >= (mBuffer.getBrokenLineCount() * mPrefLineSize)) {
			mScrollback = (double) (mBuffer.getBrokenLineCount() * mPrefLineSize);
		}
		updatePrefixPickAt(mPrefixPickFingerX, mPrefixPickFingerY);
		invalidate();
	}

	private void cancelPrefixPickLongPress() {
		if (mPrefixPickLongPress != null) {
			removeCallbacks(mPrefixPickLongPress);
			mPrefixPickLongPress = null;
		}
	}

	private void cancelPrefixPickEdge() {
		if (mPrefixPickEdge != null) {
			removeCallbacks(mPrefixPickEdge);
			mPrefixPickEdge = null;
		}
	}

	/**
	 * One row of the pick loupe on the window cell grid. A single drawText of
	 * the row drifted vs {@code mOneCharWidth} (same reason as
	 * {@link #drawTextOnGrid}).
	 */
	private void drawPrefixPickGridRow(final Canvas c, final String row,
			final float baseline) {
		if (row == null || row.length() == 0 || mOneCharWidth <= 0) {
			return;
		}
		final float cell = mOneCharWidth;
		int col = 0;
		for (int i = 0; i < row.length();) {
			final int cp = row.codePointAt(i);
			final int next = i + Character.charCount(cp);
			final int cols = CellWidth.cells(cp, wideAmbiguous());
			final float left = PrefixPickLoupe.cellLeft(col, cell, mScrollX);
			if (cols == 2 && CellWidth.isAmbiguous(cp)) {
				drawAmbiguousWide(c, row, i, next, cp, left, baseline, mLoupeTextPaint,
						mLoupeTextPaint.measureText(row, i, next), 2f * cell);
			} else {
				drawGlyphInRoom(c, row, i, next, left, baseline, mLoupeTextPaint,
						mSqueezeToCells ? mLoupeTextPaint.measureText(row, i, next) : 0f,
						Math.max(1, cols) * cell);
			}
			col += cols;
			i = next;
		}
	}

	private String prefixPickRowAtBroken(final int broken) {
		if (mBuffer == null || mBuffer.getLines() == null || broken < 0) {
			return "";
		}
		int working = 0;
		for (TextTree.Line l : mBuffer.getLines()) {
			int rows = 1 + l.breaks;
			if (broken >= working && broken < working + rows) {
				int wrap = broken - working;
				java.util.List<String> vis = PrefixPickHit.visualRows(l);
				if (wrap >= 0 && wrap < vis.size()) {
					return vis.get(wrap);
				}
				return "";
			}
			working += rows;
		}
		return "";
	}

	private void drawPrefixPick(final Canvas c) {
		if (!mPrefixPickFinger) {
			return;
		}
		if (!mPrefixPickBox.isEmpty()) {
			c.drawRect(mPrefixPickBox, mLoupeHighlightPaint);
		}
		float r = PrefixPickLoupe.radiusPx(mDensity, mPickLoupeSize);
		float gap = 10f * mDensity;
		float cx = mPrefixPickFingerX + r + gap;
		float cy = mPrefixPickFingerY - r - gap;
		if (cx + r > mWidth) {
			cx = mPrefixPickFingerX - r - gap;
		}
		if (cx - r < 0) {
			cx = r + 4f * mDensity;
		}
		if (cy - r < 0) {
			cy = mPrefixPickFingerY + r + gap;
		}
		if (cy + r > mHeight) {
			cy = mHeight - r - 4f * mDensity;
		}
		float scale = PrefixPickLoupe.scale(mPickLoupeZoom);
		int paper = LightPaper.paper(mLightPaper, mLightPaperShade);
		c.save();
		mPrefixPickClip.reset();
		mPrefixPickClip.addCircle(cx, cy, r, Path.Direction.CW);
		c.clipPath(mPrefixPickClip);
		c.drawColor(paper);
		c.translate(cx, cy);
		c.scale(scale, scale);
		c.translate(-mPrefixPickFingerX, -mPrefixPickFingerY);
		if (!mPrefixPickBox.isEmpty()) {
			c.drawRect(mPrefixPickBox, mLoupeHighlightPaint);
		}
		if (mPrefFontSize > 0 && mPrefLineSize > 0 && mOneCharWidth > 0) {
			mLoupeTextPaint.setTextSize(mPrefFontSize);
			mLoupeTextPaint.setTypeface(mPrefFont);
			applyTerminalFontFeatures(mLoupeTextPaint);
			mLoupeTextPaint.setUnderlineText(false);
			mLoupeTextPaint.setStrikeThruText(false);
			mLoupeTextPaint.setFakeBoldText(false);
			mLoupeTextPaint.setColor(mLightPaper
					? LightPaper.inkFor(paper) : 0xFFFFFFFF);
			int around = 4;
			for (int d = -around; d <= around; d++) {
				int broken = mPrefixPickBroken + d;
				String row = prefixPickRowAtBroken(broken);
				if (row.length() == 0) {
					continue;
				}
				float a = bufferLineToScreenY(broken, 0f);
				float b = bufferLineToScreenY(broken, mPrefLineSize);
				float baseline = Math.max(a, b) - mLoupeTextPaint.descent();
				drawPrefixPickGridRow(c, row, baseline);
			}
		}
		c.restore();
		c.drawCircle(cx, cy, r, mPrefixPickLoupeEdge);
		String label = PrefixWordJoin.sendLine(mPrefixPickPrefix, mPrefixPickWord);
		if (label == null) {
			label = mPrefixPickWord;
		}
		if (label != null && label.length() > 0) {
			float capSize = Math.max(mPrefFontSize * 1.15f, 14f * mDensity);
			mLoupeTextPaint.setTextSize(capSize);
			mLoupeTextPaint.setTypeface(mPrefFont);
			applyTerminalFontFeatures(mLoupeTextPaint);
			mLoupeTextPaint.setColor(0xFFFFFFFF);
			float pad = 6f * mDensity;
			float tw = mLoupeTextPaint.measureText(label);
			float panelW = tw + pad * 2f;
			float panelH = capSize + pad * 2f;
			PrefixPickLoupe.captionBox(cx, cy, r, panelW, panelH, 6f * mDensity,
					mWidth, mHeight, mPrefixPickCaption);
			mLoupePanelRect.set(mPrefixPickCaption[0], mPrefixPickCaption[1],
					mPrefixPickCaption[2], mPrefixPickCaption[3]);
			c.drawRoundRect(mLoupePanelRect, 8f * mDensity, 8f * mDensity,
					mLoupePanelPaint);
			c.drawText(label, mPrefixPickCaption[0] + pad,
					mPrefixPickCaption[1] + pad - mLoupeTextPaint.ascent(),
					mLoupeTextPaint);
		}
	}

	/** Grabber consumed DOWN (✕ / panel). Keep this finger as a scroll. */
	void yieldFingerFromGrabber(final MotionEvent event) {
		int idx = event.getActionIndex();
		pointer = event.getPointerId(idx);
		float x = event.getX(idx);
		float y = event.getY(idx);
		start_x = Float.valueOf(x);
		mStartY = Float.valueOf(y);
		mMoveLastY = y;
		mMoveLastTime = event.getEventTime();
		mDownX = Float.valueOf(x);
		mMoveLastX = Float.valueOf(x);
		mDragAxis = DRAG_UNDECIDED;
		mFingerDown = true;
		finger_down_to_up = false;
		mLastFrameTime = 0;
		stopFling();
		mTouchInLink = -1;
		mTouchInTapWord = -1;
		if (mAndroidFling) {
			obtainVelocityTracker();
			mVelocityTracker.addMovement(event);
		}
	}

	private StyleGrabberOverlay.Inspect inspectStyleAt(final float x, final float y) {
		if (mBuffer == null || mBuffer.getLines() == null || mBuffer.getLines().isEmpty()) {
			return null;
		}
		int broken = touchYToBufferLine(y);
		int visualCol = touchXToColumn(x, y);
		StyleInspect.Hit hit = StyleInspect.at(mBuffer.getLines(), styleGrabberModels(),
				broken, visualCol, mWrapColumns);
		if (hit == null || hit.snap == null) {
			return null;
		}
		float cellLeft = 0f;
		float cellTop = 0f;
		float cellRight = 0f;
		float cellBottom = 0f;
		if (mOneCharWidth > 0 && mPrefLineSize > 0) {
			if (avoidViewCell(broken, visualCol, mAvoidCellIo)) {
				cellLeft = mAvoidCellIo[0];
				cellRight = cellLeft + mOneCharWidth;
				cellTop = mAvoidCellIo[2];
				cellBottom = mAvoidCellIo[3];
			} else {
				cellLeft = visualCol * (float) mOneCharWidth - mScrollX;
				cellRight = cellLeft + mOneCharWidth;
				float a = bufferLineToScreenY(broken, 0f);
				float b = bufferLineToScreenY(broken, mPrefLineSize);
				cellTop = Math.min(a, b);
				cellBottom = Math.max(a, b);
			}
		}
		return new StyleGrabberOverlay.Inspect(hit.snap, hit.glyph,
				cellLeft, cellTop, cellRight, cellBottom);
	}

	/** Classic mode returns false and the rest of {@link #onTouchEvent} runs unchanged. */
	private boolean dispatchGlobalGesture(final MotionEvent t) {
		if (!MAIN_DISPLAY.equals(getName())) {
			return false;
		}
		if (theSelection != null || mPrefixPickFinger || mTapLongPressFired || mLoupeActive) {
			return false;
		}
		if (mStyleGrabber != null && mStyleGrabber.isOn()) {
			return false;
		}
		GlobalGestures cfg = GlobalGestures.current();
		if (t.getActionMasked() == MotionEvent.ACTION_DOWN) {
			mGlobalScrollAxis = 0;
			mGlobalScrollPendingX = 0f;
			mGlobalScrollPendingY = 0f;
			mGlobalScrollLastTime = 0L;
			mGlobalScrollVy = 0f;
			mGlobalScrollCoast = false;
			mGestureCopyReady = false;
		}
		if (cfg.mode() == GlobalGestures.MODE_CLASSIC) {
			mGlobalGesture.reset();
			clearGesturePreview();
			return false;
		}
		mGlobalGesture.setConfig(cfg, 8f * mDensity, 24f * mDensity);
		if (t.getPointerCount() >= 2) {
			mGestureCopyX0 = t.getX(0);
			mGestureCopyY0 = t.getY(0);
			mGestureCopyX1 = t.getX(1);
			mGestureCopyY1 = t.getY(1);
			mGestureCopyReady = true;
		}
		GlobalGestureSession.Decision d = feedGlobalGesture(t);
		if (d.kind == GlobalGestureSession.Decision.Kind.IGNORE) {
			if (t.getPointerCount() >= 2 && cfg.twoFingerMode()) {
				endGlobalGestureTouch(true);
				return true;
			}
			return false;
		}
		applyGlobalGesture(t, d);
		return true;
	}

	/** History, then the current point. The session keeps the furthest sample. */
	private void noteGlobalGestureLift(final MotionEvent t) {
		int count = t.getPointerCount();
		if (count < 2) {
			return;
		}
		int hist = t.getHistorySize();
		for (int i = 0; i < hist; i++) {
			mGlobalGesture.noteLift(
					t.getHistoricalX(0, i), t.getHistoricalY(0, i),
					t.getHistoricalX(1, i), t.getHistoricalY(1, i));
		}
		mGlobalGesture.noteLift(t.getX(0), t.getY(0), t.getX(1), t.getY(1));
	}

	private GlobalGestureSession.Decision feedGlobalGesture(final MotionEvent t) {
		int count = t.getPointerCount();
		float x0 = count > 0 ? t.getX(0) : 0f;
		float y0 = count > 0 ? t.getY(0) : 0f;
		float x1 = count > 1 ? t.getX(1) : 0f;
		float y1 = count > 1 ? t.getY(1) : 0f;
		long time = t.getEventTime();
		switch (t.getActionMasked()) {
		case MotionEvent.ACTION_DOWN:
			return mGlobalGesture.onDown(time, x0, y0);
		case MotionEvent.ACTION_POINTER_DOWN:
			return mGlobalGesture.onPointerDown(time, count, x0, y0, x1, y1);
		case MotionEvent.ACTION_MOVE:
			return mGlobalGesture.onMove(time, count, x0, y0, x1, y1);
		case MotionEvent.ACTION_POINTER_UP:
			noteGlobalGestureLift(t);
			return mGlobalGesture.onPointerUp(time, count - 1, t.getActionIndex());
		case MotionEvent.ACTION_UP:
			return mGlobalGesture.onUp(time, x0, y0);
		case MotionEvent.ACTION_CANCEL:
			return mGlobalGesture.onCancel();
		default:
			return GlobalGestureSession.Decision.ignore();
		}
	}

	private void applyGlobalGesture(final MotionEvent t, final GlobalGestureSession.Decision d) {
		int action = t.getActionMasked();
		int axisBefore = mGlobalScrollAxis;
		switch (d.kind) {
		case PREVIEW:
			mGestureDir = d.direction;
			mGestureCmd = d.command;
			int at = d.finger;
			if (at < 0 || at >= t.getPointerCount()) {
				at = 0;
			}
			if (t.getPointerCount() > at) {
				mGestureAtX = t.getX(at);
				mGestureAtY = t.getY(at);
			}
			break;
		case SCROLL:
			clearGesturePreview();
			nudgeGlobalScroll(d.dx, d.dy, t.getEventTime());
			if (mAndroidFling) {
				if (mVelocityTracker == null) {
					obtainVelocityTracker();
				}
				mVelocityTracker.addMovement(t);
			}
			break;
		case COPY:
			openGlobalGestureCopy(t);
			clearGesturePreview();
			break;
		case FIRE:
			if (d.command != null && mMainWindowHandler != null) {
				mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
						MainWindow.MESSAGE_SENDBUTTONDATA, d.command));
			}
			clearGesturePreview();
			break;
		default:
			clearGesturePreview();
			break;
		}
		boolean keepFling = false;
		if (action == MotionEvent.ACTION_CANCEL) {
			mGlobalScrollCoast = false;
		}
		if (d.kind != GlobalGestureSession.Decision.Kind.SCROLL) {
			boolean lift = action == MotionEvent.ACTION_UP
					|| action == MotionEvent.ACTION_POINTER_UP;
			if (lift && axisBefore == 2
					&& d.kind == GlobalGestureSession.Decision.Kind.EAT) {
				keepFling = armGlobalScrollFling(t);
				if (keepFling) {
					mGlobalScrollCoast = true;
				}
			}
			mGlobalScrollAxis = 0;
			mGlobalScrollPendingX = 0f;
			mGlobalScrollPendingY = 0f;
			mGlobalScrollLastTime = 0L;
			mGlobalScrollVy = 0f;
		}
		boolean preserveCoast = keepFling
				|| (mGlobalScrollCoast
						&& d.kind == GlobalGestureSession.Decision.Kind.EAT
						&& (action == MotionEvent.ACTION_MOVE
								|| action == MotionEvent.ACTION_UP));
		if (!preserveCoast) {
			mGlobalScrollCoast = false;
		}
		boolean scrolling = d.kind == GlobalGestureSession.Decision.Kind.SCROLL;
		// Inside 8 dp the eat must not drop the down point. Sideways scroll
		// locks from that point once the finger passes the slop; vertical does not.
		boolean atDown = action == MotionEvent.ACTION_MOVE
				&& d.kind == GlobalGestureSession.Decision.Kind.EAT
				&& !cancelHoldFor(t, d);
		boolean fingerDown = scrolling || atDown;
		endGlobalGestureTouch(cancelHoldFor(t, d), preserveCoast,
				(scrolling && mAndroidFling) || atDown, fingerDown);
		if (scrolling || preserveCoast) {
			postInvalidateOnAnimation();
		} else {
			invalidate();
		}
	}

	/** A second finger, or a move past the 8 dp slop, cancels the word menu.
	 * An eat inside that slop leaves the menu armed. */
	private boolean cancelHoldFor(final MotionEvent t, final GlobalGestureSession.Decision d) {
		if (d.kind != GlobalGestureSession.Decision.Kind.EAT) {
			return true;
		}
		if (t.getPointerCount() >= 2 || start_x == null || mStartY == null) {
			return true;
		}
		float dx = t.getX(0) - start_x.floatValue();
		float dy = t.getY(0) - mStartY.floatValue();
		return Math.hypot(dx, dy) > 8f * mDensity;
	}

	private void openGlobalGestureCopy(final MotionEvent t) {
		if (!mTextSelectionEnabled || mBuffer.getBrokenLineCount() == 0) {
			return;
		}
		boolean live = t.getPointerCount() >= 2;
		if (!live && !mGestureCopyReady) {
			return;
		}
		float x0 = live ? t.getX(0) : mGestureCopyX0;
		float y0 = live ? t.getY(0) : mGestureCopyY0;
		float x1 = live ? t.getX(1) : mGestureCopyX1;
		float y1 = live ? t.getY(1) : mGestureCopyY1;
		stopFling();
		int line = touchYToBufferLine(y0);
		int col = touchXToColumn(x0, y0);
		int line2 = touchYToBufferLine(y1);
		int col2 = touchXToColumn(x1, y1);
		if (line2 != line || col2 != col) {
			startSelectionBetween(line, col, line2, col2);
		} else {
			startSelection(line, col);
		}
	}

	private void nudgeGlobalScroll(final float fingerDx, final float fingerDy, final long eventTime) {
		float dx = fingerDx;
		float dy = fingerDy;
		if (mGlobalScrollAxis == 0) {
			mGlobalScrollPendingX += dx;
			mGlobalScrollPendingY += dy;
			if (Math.hypot(mGlobalScrollPendingX, mGlobalScrollPendingY) < 8f * mDensity) {
				return;
			}
			mGlobalScrollAxis = GlobalGestureSession.scrollAxis(
					mGlobalScrollPendingX, mGlobalScrollPendingY, maxScrollX() > 0f);
			dx = mGlobalScrollPendingX;
			dy = mGlobalScrollPendingY;
			mGlobalScrollPendingX = 0f;
			mGlobalScrollPendingY = 0f;
		}
		if (mGlobalScrollAxis == 1) {
			scrollHorizontallyBy(-dx);
			mGlobalScrollVy = 0f;
			return;
		}
		noteGlobalScrollVelocity(fingerDy, eventTime);
		float gain = mAndroidFling ? 1f : mScrollSensitivity;
		double delta = (mNewestAtTop ? -dy : dy) * gain;
		mScrollback = mScrollback + delta;
		double max = mBuffer.getBrokenLineCount() * mPrefLineSize;
		if (mScrollback < SCROLL_MIN) {
			mScrollback = SCROLL_MIN;
		} else if (mScrollback >= max) {
			mScrollback = max;
		}
		stopFling();
	}

	/** Same cap as a one-finger drag, from this event's vertical delta. */
	private void noteGlobalScrollVelocity(final float fingerDy, final long eventTime) {
		if (mGlobalScrollLastTime != 0L && eventTime > mGlobalScrollLastTime) {
			float dt = (eventTime - mGlobalScrollLastTime) / 1000f;
			if (dt < 0.001f) {
				dt = 0.001f;
			}
			float v = fingerDy / dt;
			if (v > MAX_VELOCITY) {
				v = MAX_VELOCITY;
			} else if (v < -MAX_VELOCITY) {
				v = -MAX_VELOCITY;
			}
			mGlobalScrollVy = v;
		}
		mGlobalScrollLastTime = eventTime;
	}

	/** Coast after a two-finger lift the same way a one-finger lift does. */
	private boolean armGlobalScrollFling(final MotionEvent t) {
		if (mAndroidFling) {
			float vy = mGlobalScrollVy;
			if (mVelocityTracker != null) {
				mVelocityTracker.addMovement(t);
				final ViewConfiguration vc = ViewConfiguration.get(getContext());
				mVelocityTracker.computeCurrentVelocity(1000,
						vc.getScaledMaximumFlingVelocity());
				int n = t.getPointerCount();
				if (n > 0) {
					float sum = 0f;
					for (int i = 0; i < n; i++) {
						sum += mVelocityTracker.getYVelocity(t.getPointerId(i));
					}
					vy = sum / n;
				}
			}
			startAndroidFling(vy);
			return mFlingScroller != null && !mFlingScroller.isFinished();
		}
		mFlingVelocity = mGlobalScrollVy * mScrollSensitivity;
		if (Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY) {
			finger_down_to_up = true;
			return true;
		}
		return false;
	}

	private void endGlobalGestureTouch(final boolean cancelHold) {
		endGlobalGestureTouch(cancelHold, false, false, false);
	}

	private void endGlobalGestureTouch(final boolean cancelHold, final boolean keepFling,
			final boolean keepTracker, final boolean fingerDown) {
		// Line tiles need the finger down. Sideways scroll needs the original
		// down x, which an eat inside 8 dp must not clear.
		mFingerDown = fingerDown;
		if (!fingerDown) {
			pointer = -1;
			mDragAxis = DRAG_UNDECIDED;
			mMoveLastX = null;
			mDownX = null;
		}
		if (cancelHold) {
			cancelTapLongPress();
			cancelPrefixPickLongPress();
		}
		if (!keepTracker) {
			recycleVelocityTracker();
		}
		if (!keepFling) {
			stopFling();
		}
	}

	private void clearGesturePreview() {
		if (mGestureDir == null && mGestureCmd == null) {
			return;
		}
		mGestureDir = null;
		mGestureCmd = null;
	}

	private void drawGlobalGestureChrome(final Canvas c) {
		if (c == null || !MAIN_DISPLAY.equals(getName())) {
			return;
		}
		GlobalGestures g = GlobalGestures.current();
		mGestureChromePaint.setAntiAlias(true);
		mGestureChromePaint.setColor(0xBB2A4A6E);
		mGestureChromePaint.setStyle(Paint.Style.FILL);
		mGestureChromePaint.setTextAlign(Paint.Align.CENTER);
		if (g.showMode()) {
			String label = g.chromeLabel();
			float d = mDensity;
			mGestureChromePaint.setTextAlign(android.graphics.Paint.Align.LEFT);
			mGestureChromePaint.setTextSize(16f * d);
			android.graphics.Paint.FontMetrics fm = mGestureChromePaint.getFontMetrics();
			float textW = mGestureChromePaint.measureText(label);
			float padX = 8f * d;
			float padY = 4f * d;
			float boxW = textW + padX * 2f;
			float boxH = (fm.descent - fm.ascent) + padY * 2f;
			float rightLimit = mWidth - (24f * d);
			float left = rightLimit - boxW;
			if (left < 8f * d) {
				left = 8f * d;
			}
			float right = left + boxW;
			if (right > rightLimit) {
				right = rightLimit;
			}
			float top = 12f * d;
			mGestureChromePaint.setColor(0xE8141418);
			c.drawRoundRect(left, top, right, top + boxH, 6f * d, 6f * d,
					mGestureChromePaint);
			mGestureChromePaint.setColor(0xFFF2F4F6);
			int clip = c.save();
			c.clipRect(left, top, right, top + boxH);
			c.drawText(label, left + padX, top + padY - fm.ascent, mGestureChromePaint);
			c.restoreToCount(clip);
			mGestureChromePaint.setTextAlign(android.graphics.Paint.Align.CENTER);
		}
		if (mGestureDir == null && (mGestureCmd == null || mGestureCmd.length() == 0)) {
			return;
		}
		drawGesturePreview(c, g);
	}

	public void setRendererDebug(final boolean on) {
		if (mRendererDebug == on) {
			return;
		}
		mRendererDebug = on;
		invalidate();
	}

	private void drawRendererDebug(final Canvas c) {
		if (!mRendererDebug || c == null) {
			return;
		}
		final String label = RendererDebugLabel.format(mDbgTiles, mDbgBake, mDbgType,
				c.isHardwareAccelerated());
		final float d = mDensity > 0f ? mDensity : 1f;
		mGestureChromePaint.setAntiAlias(true);
		mGestureChromePaint.setStyle(Paint.Style.FILL);
		mGestureChromePaint.setTextAlign(Paint.Align.LEFT);
		final float padX = 8f * d;
		final float padY = 4f * d;
		final float left = 8f * d;
		final float rightLimit = mWidth - (8f * d);
		final float maxText = rightLimit - left - padX * 2f;
		float textSize = 16f * d;
		mGestureChromePaint.setTextSize(textSize);
		float textW = mGestureChromePaint.measureText(label);
		textSize = RendererDebugLabel.fitTextSize(textSize, textW, maxText, 11f * d);
		mGestureChromePaint.setTextSize(textSize);
		textW = mGestureChromePaint.measureText(label);
		final Paint.FontMetrics fm = mGestureChromePaint.getFontMetrics();
		final float boxH = (fm.descent - fm.ascent) + padY * 2f;
		float right = left + textW + padX * 2f;
		if (right > rightLimit) {
			right = rightLimit;
		}
		if (right - left < 1f) {
			return;
		}
		float top = 12f * d;
		if (MAIN_DISPLAY.equals(getName()) && GlobalGestures.current().showMode()) {
			top += boxH + (4f * d);
		}
		mGestureChromePaint.setColor(0xE8141418);
		c.drawRoundRect(left, top, right, top + boxH, 6f * d, 6f * d, mGestureChromePaint);
		mGestureChromePaint.setColor(0xFFF2F4F6);
		final int clip = c.save();
		c.clipRect(left, top, right, top + boxH);
		c.drawText(label, left + padX, top + padY - fm.ascent, mGestureChromePaint);
		c.restoreToCount(clip);
		mGestureChromePaint.setTextAlign(Paint.Align.CENTER);
	}

	private void drawGesturePreview(final Canvas c, final GlobalGestures g) {
		float d = mDensity;
		float radius = 42f * d;
		float cx = mGestureAtX;
		float cy = mGestureAtY - (78f * d);
		float margin = 8f * d;
		if (cx < radius + margin) {
			cx = radius + margin;
		} else if (cx > mWidth - radius - margin) {
			cx = mWidth - radius - margin;
		}
		float labelH = 28f * d;
		float top = cy - radius - (10f * d) - labelH;
		if (top < margin) {
			cy += margin - top;
		}
		if (cy + radius > mGestureAtY - (20f * d)) {
			cy = mGestureAtY - (20f * d) - radius;
		}
		int active = GlobalGestures.sectorIndex(mGestureDir);
		if (g.showArrow() && active >= 0) {
			android.graphics.RectF oval = new android.graphics.RectF(
					cx - radius, cy - radius, cx + radius, cy + radius);
			for (int i = 0; i < 8; i++) {
				mGestureChromePaint.setStyle(android.graphics.Paint.Style.FILL);
				mGestureChromePaint.setColor(i == active ? 0xDD3D6A96 : 0x55304458);
				c.drawArc(oval, i * 45f - 20.5f, 41f, true, mGestureChromePaint);
			}
			drawGestureArrowHead(c, cx, cy, active, radius);
		}
		if (g.showCommand() && mGestureCmd != null && mGestureCmd.length() > 0) {
			drawGestureCommand(c, cx, cy - radius - (8f * d), mGestureCmd);
		}
	}

	private void drawGestureArrowHead(final Canvas c, final float cx, final float cy,
			final int sector, final float radius) {
		double rad = Math.toRadians(sector * 45.0);
		float ux = (float) Math.cos(rad);
		float uy = (float) Math.sin(rad);
		float px = -uy;
		float py = ux;
		float tip = radius * 0.78f;
		float base = radius * 0.22f;
		float half = radius * 0.2f;
		android.graphics.Path path = new android.graphics.Path();
		path.moveTo(cx + ux * tip, cy + uy * tip);
		path.lineTo(cx + ux * base - px * half, cy + uy * base - py * half);
		path.lineTo(cx + ux * base + px * half, cy + uy * base + py * half);
		path.close();
		mGestureChromePaint.setStyle(android.graphics.Paint.Style.FILL);
		mGestureChromePaint.setColor(0xE6F2F4F6);
		c.drawPath(path, mGestureChromePaint);
	}

	private void drawGestureCommand(final Canvas c, final float cx, final float bottom,
			final String command) {
		String label = command.length() > 42 ? command.substring(0, 41) + "…" : command;
		mGestureChromePaint.setTextSize(14f * mDensity);
		float textW = mGestureChromePaint.measureText(label);
		float padX = 10f * mDensity;
		float boxW = textW + padX * 2f;
		float boxH = mGestureChromePaint.getTextSize() + (12f * mDensity);
		float left = cx - boxW * 0.5f;
		float margin = 8f * mDensity;
		if (left < margin) {
			left = margin;
		} else if (left + boxW > mWidth - margin) {
			left = mWidth - margin - boxW;
		}
		float top = bottom - boxH;
		android.graphics.RectF box = new android.graphics.RectF(left, top, left + boxW, bottom);
		mGestureChromePaint.setStyle(android.graphics.Paint.Style.FILL);
		mGestureChromePaint.setColor(0xE8141418);
		c.drawRoundRect(box, 6f * mDensity, 6f * mDensity, mGestureChromePaint);
		mGestureChromePaint.setStyle(android.graphics.Paint.Style.STROKE);
		mGestureChromePaint.setStrokeWidth(Math.max(1f, mDensity));
		mGestureChromePaint.setColor(0x9988CCFF);
		c.drawRoundRect(box, 6f * mDensity, 6f * mDensity, mGestureChromePaint);
		mGestureChromePaint.setStyle(android.graphics.Paint.Style.FILL);
		mGestureChromePaint.setColor(0xFFF2F4F6);
		mGestureChromePaint.setTextAlign(android.graphics.Paint.Align.LEFT);
		c.drawText(label, left + padX, top + boxH * 0.5f + mGestureChromePaint.getTextSize() * 0.35f,
				mGestureChromePaint);
		mGestureChromePaint.setTextAlign(android.graphics.Paint.Align.CENTER);
	}

	@Override
	public final boolean onTouchEvent(final MotionEvent t) {
		final int action = t.getActionMasked();
		if (action == MotionEvent.ACTION_POINTER_DOWN && mPrefixPickFinger) {
			endPrefixPickFinger(false);
			return true;
		}
		if (dispatchGlobalGesture(t)) {
			return true;
		}
		// Two fingers on the game text → open copy widget (one-finger long-press does not).
		if (mTextSelectionEnabled && theSelection == null
				&& action == MotionEvent.ACTION_POINTER_DOWN
				&& t.getPointerCount() >= 2
				&& mBuffer.getBrokenLineCount() != 0
				&& (mStyleGrabber == null || !mStyleGrabber.isOn())) {
			mHandler.removeMessages(MESSAGE_STARTSELECTION);
			stopFling();
			// Prefer the first finger's current position (not a stale ACTION_DOWN that may
			// have been above short text / empty padding and produced a null hit).
			int selLine = mTouchDownLine;
			int selCol = mTouchDownColumn;
			try {
				int idx0 = t.findPointerIndex(t.getPointerId(0));
				if (idx0 >= 0) {
					float x0 = t.getX(idx0);
					float y0 = t.getY(idx0);
					selLine = touchYToBufferLine(y0);
					selCol = touchXToColumn(x0, y0);
				}
			} catch (Exception ignored) {
			}
			// Where the second finger landed. Selecting everything between the
			// two is what people expect from a two-finger grab, and it saves
			// dragging the widget across the whole span afterwards; the widget
			// then adjusts the edges as before.
			int selLine2 = selLine;
			int selCol2 = selCol;
			boolean haveSecond = false;
			try {
				int idx1 = t.findPointerIndex(t.getPointerId(1));
				if (idx1 >= 0) {
					selLine2 = touchYToBufferLine(t.getY(idx1));
					selCol2 = touchXToColumn(t.getX(idx1), t.getY(idx1));
					haveSecond = true;
				}
			} catch (Exception ignored) {
			}
			if (haveSecond && (selLine2 != selLine || selCol2 != selCol)) {
				startSelectionBetween(selLine, selCol, selLine2, selCol2);
			} else {
				startSelection(selLine, selCol);
			}
			return true;
		}

		int pointerIndex = (t.getAction() & MotionEvent.ACTION_POINTER_ID_MASK) >> MotionEvent.ACTION_POINTER_ID_SHIFT;
		int pointerId = t.getPointerId(pointerIndex);
		
		if (pointer > 0 && pointerId != pointer) {
			//but invalidate this anyway
			this.invalidate();
			return false;
		}
			//normal
		if (!scrollingEnabled) {
			return false;
		}
		int index = t.findPointerIndex(pointerId);
		start_x = Float.valueOf(t.getX(index));
		start_x = start_x + 1;
		
		if (mBuffer.getBrokenLineCount() != 0) {
			Rect rect = new Rect();
			if (!mFingerDown) {
				
				rect.top = 0;
				rect.left = 0;
				rect.right = mWidth;
				rect.bottom = mHeight;
				
				
				Point point = new Point();
				point.x = (int) t.getX();
				point.y = (int) t.getY();
				if (!rect.contains((int) t.getX(), (int) t.getY())) {
					return false;
				}
			}
			
			synchronized (mToken) {
			if (action == MotionEvent.ACTION_CANCEL) {
				// ListPopupWindow for the tap menu delivers CANCEL while the
				// finger is still down. Clearing mTapLongPressFired made the
				// later UP look like a loose tap and hid the keyboard.
				cancelTapLongPress();
				cancelPrefixPickLongPress();
				if (mPrefixPickFinger) {
					endPrefixPickFinger(false);
				}
				dismissLoupe();
				mFingerDown = false;
				recycleVelocityTracker();
				stopFling();
				this.invalidate();
				return true;
			}
			if (action == MotionEvent.ACTION_POINTER_DOWN) {
				cancelTapLongPress();
				cancelPrefixPickLongPress();
				if (mPrefixPickFinger) {
					endPrefixPickFinger(false);
				}
				dismissLoupe();
				recycleVelocityTracker();
				stopFling();
			}
			if (action == MotionEvent.ACTION_DOWN) {
				pointer = pointerId;
				start_x = Float.valueOf(t.getX(index));
				mStartY = Float.valueOf(t.getY(index));
				mMoveLastY = mStartY.floatValue();
				mMoveLastTime = t.getEventTime();
				//calculate row/col
				float x = t.getX(index);
				float y = t.getY(index);
				stopFling();
				mFingerDown = true;
				finger_down_to_up = false;
				mLastFrameTime = 0;
				if (mAndroidFling) {
					obtainVelocityTracker();
					mVelocityTracker.addMovement(t);
				}
				
				// Only hit-test links when idle — boxes are stale during drag/fling.
				mTouchInLink = -1;
				mTouchInTapWord = -1;
				if (Math.abs(mFlingVelocity) <= FLING_STOP_VELOCITY) {
					for (int tmpCount = 0; tmpCount < linkBoxes.size(); tmpCount++) {
						if (linkBoxes.get(tmpCount).getBox().contains(start_x.intValue(), mStartY.intValue())) {
							mTouchInLink = tmpCount;
						}
					}
					for (int tmpCount = 0; tmpCount < tapBoxes.size(); tmpCount++) {
						if (tapBoxes.get(tmpCount).getBox().contains(start_x.intValue(), mStartY.intValue())) {
							mTouchInTapWord = tmpCount;
						}
					}
				}
				
				if (mStyleGrabber == null || !mStyleGrabber.isOn()) {
					if (windowStartsPickOnDown()) {
						beginPrefixPickFinger(x, y);
					} else {
						scheduleTapLongPress();
					}
				}

				mDragAxis = DRAG_UNDECIDED;
				mMoveLastX = Float.valueOf(x);
				mDownX = Float.valueOf(x);
				mTouchDownLine = touchYToBufferLine(y);
				mTouchDownColumn = touchXToColumn(x, y);
				// One-finger long-press no longer opens the copy widget.
				
				if (homeWidgetShowing) {
					if (mHomeWidgetRect.contains((int) x, (int) t.getY())) {
						homeWidgetFingerDown = true;
					}
				}
				
			}
			
			if (action == MotionEvent.ACTION_MOVE && mTapLongPress != null
					&& mStartY != null && mDownX != null) {
				// Past the same 8 dp the axis lock uses: this is a scroll, not a
				// hold. Cancelling here and not only in the axis block, because
				// that block is skipped entirely when the canvas is no wider than
				// the window — the ordinary 100% case, where the only gesture is
				// the vertical scroll and it must cancel a hold just the same.
				float heldDx = t.getX(index) - mDownX.floatValue();
				float heldDy = t.getY(index) - mStartY.floatValue();
				float holdSlop = 8f * mDensity;
				if (Math.abs(heldDx) > holdSlop || Math.abs(heldDy) > holdSlop) {
					cancelTapLongPress();
					cancelPrefixPickLongPress();
				}
			}

			if (action == MotionEvent.ACTION_MOVE && mPrefixPickFinger) {
				handlePrefixPickMove(t.getX(index), t.getY(index));
				return true;
			}

			if (action == MotionEvent.ACTION_MOVE && (mTapLongPressFired || mLoupeActive)) {
				// The hold has already opened the menu or the loupe. Letting the
				// rest of this method run would scroll the text out from under
				// it. The gesture belongs to that overlay now.
				if (mLoupeActive) {
					mLoupeFingerX = t.getX(index);
					mLoupeFingerY = t.getY(index);
					if (mLoupeMerged != null) {
						TapLoupe.Target now = TapLoupe.underFinger(mLoupeMerged,
								(int) mLoupeFingerX, (int) mLoupeFingerY,
								TapLoupe.radiusPx(mPrefLineSize, mDensity),
								Math.max(1, mPrefLineSize));
						if (now != null) {
							mLoupeSelected = now;
						}
					}
					invalidate();
				}
				return true;
			}

			if (action == MotionEvent.ACTION_MOVE && maxScrollX() > 0f
					&& mDragAxis == DRAG_UNDECIDED
					&& mStartY != null && mDownX != null) {
				// Decide the axis once per gesture and keep it. Re-deciding per
				// event let a sideways drag also feed the vertical block below,
				// which moves mScrollback — the buffer would creep while the
				// player scrolls across.
				float dx = t.getX(index) - mDownX.floatValue();
				float dy = t.getY(index) - mStartY.floatValue();
				float slop = 8f * mDensity;
				if (Math.abs(dx) >= slop || Math.abs(dy) >= slop) {
					mDragAxis = Math.abs(dx) > Math.abs(dy) ? DRAG_HORIZONTAL : DRAG_VERTICAL;
				}
			}

			if (action == MotionEvent.ACTION_MOVE && mDragAxis == DRAG_HORIZONTAL) {
				// Drag the canvas with the finger: moving left shows what is
				// further right, so the offset grows as x falls.
				float nowX = t.getX(index);
				if (mMoveLastX != null) {
					scrollHorizontallyBy(mMoveLastX.floatValue() - nowX);
				}
				mMoveLastX = Float.valueOf(nowX);
				stopFling();
				mTouchInLink = -1;
				return true;
			}

			if (action == MotionEvent.ACTION_MOVE) {
				if (mAndroidFling && mVelocityTracker != null) {
					mVelocityTracker.addMovement(t);
				}
				float nowY = t.getY(index);
				long nowtime = t.getEventTime();
				float time = (nowtime - mMoveLastTime) / 1000.0f;
				if (time < 0.001f) {
					time = 0.001f;
				}
				float dist = nowY - mMoveLastY;
				final float gain = mAndroidFling ? 1.0f : mScrollSensitivity;
				if (!mAndroidFling) {
					float velocity = dist / time;
					// Cap what a finger can plausibly do first, then apply the sensitivity
					// gain — clamping afterwards would make every setting above Normal
					// saturate at the same speed and feel identical.
					if (velocity > MAX_VELOCITY) {
						velocity = MAX_VELOCITY;
					} else if (velocity < -MAX_VELOCITY) {
						velocity = -MAX_VELOCITY;
					}
					mFlingVelocity = velocity * mScrollSensitivity;
				}

				if (mStartY != null
						&& Math.abs(nowY - mStartY) >= Math.max(mPrefLineSize * 2f, 32f * mDensity)) {
					mTouchInLink = -1;
				}

				if (dist != 0f) {
					final double delta = (mNewestAtTop ? -dist : dist) * gain;
					mScrollback = mScrollback + delta;
					if (mScrollback < SCROLL_MIN) {
						mScrollback = SCROLL_MIN;
					} else if (mScrollback >= ((mBuffer.getBrokenLineCount() * mPrefLineSize))) {
						mScrollback = (double) ((mBuffer.getBrokenLineCount() * mPrefLineSize));
					}
					diff_amount = 0;
					mMoveLastY = nowY;
					mMoveLastTime = nowtime;
				} else {
					mMoveLastTime = nowtime;
				}
			}						
			
			if (action == MotionEvent.ACTION_UP) {
		        pointer = -1;
		        mFingerDown = false;
		        finger_down_to_up = true;
		        boolean wasHorizontal = mDragAxis == DRAG_HORIZONTAL;
		        mDragAxis = DRAG_UNDECIDED;
		        mMoveLastX = null;
		        mDownX = null;
		        float androidFlingVy = 0f;
		        boolean considerAndroidFling = mAndroidFling && !wasHorizontal;
		        if (considerAndroidFling && mVelocityTracker != null) {
		        	mVelocityTracker.addMovement(t);
		        	final ViewConfiguration vc = ViewConfiguration.get(getContext());
		        	mVelocityTracker.computeCurrentVelocity(1000,
		        			vc.getScaledMaximumFlingVelocity());
		        	androidFlingVy = mVelocityTracker.getYVelocity(pointerId);
		        }
		        recycleVelocityTracker();
		        if (wasHorizontal) {
		        	// Sideways drags end here: no fling, no tap, no keyboard dismiss.
		        	abortAndroidFlingScroller();
		        	this.invalidate();
		        	return true;
		        }

				float upX = t.getX(index);
				float upY = t.getY(index);
				float tapSlop = Math.max(mPrefLineSize * 2f, 32f * mDensity);
				boolean smallMove = mStartY != null && start_x != null
						&& Math.abs(upY - mStartY) < tapSlop
						&& Math.abs(upX - start_x) < tapSlop;

				if (mStyleGrabber != null && mStyleGrabber.isOn() && smallMove
						&& !mLoupeActive && !mTapLongPressFired) {
					if (mStyleGrabber.inspectFeedTap(upX, upY)) {
						stopFling();
						cancelTapLongPress();
						this.invalidate();
						return true;
					}
				}
		         
				cancelTapLongPress();
				cancelPrefixPickLongPress();
				if (mPrefixPickFinger) {
					endPrefixPickFinger(true);
					mTapLongPressFired = false;
					mTouchInTapWord = -1;
					mTouchInLink = -1;
					return true;
				}
				if (mLoupeActive) {
					fireLoupeSelection();
					dismissLoupe();
					mTapLongPressFired = false;
					mTouchInTapWord = -1;
					mTouchInLink = -1;
					return true;
				}
				if (mTapLongPressFired) {
					// The hold already opened the menu. Sending on the way up as
					// well would both ask and act on the same gesture.
					mTapLongPressFired = false;
					mTouchInTapWord = -1;
					mTouchInLink = -1;
					return true;
				}

				if (mTouchInTapWord > -1 && smallMove
						&& mTouchInTapWord < tapBoxes.size()) {
					// A listed word was tapped. An http(s)/mailto link on the
					// same spot still wins — opening a browser is the surprise
					// to get wrong. MXP SEND is a command, same as the trigger,
					// so the player's tappable word takes that tap.
					String href = null;
					if (mTouchInLink >= 0 && mTouchInLink < linkBoxes.size()) {
						href = linkBoxes.get(mTouchInLink).getData();
					}
					if (mTouchInLink < 0
							|| com.resurrection.blowtorch2.lib.service.mxp.MxpLinks
									.tapWordOverrides(href)
							|| OscEight.tapWordOverrides(href)) {
						// The box already carries the finished commands: each rule
						// has its own, so they cannot be rebuilt from one setting.
						boolean sendsFirst = false;
						String[] cmds;
						if (mTouchInTapWord < tapCommands.size()) {
							TapTarget target = tapCommands.get(mTouchInTapWord);
							cmds = target.commands;
							sendsFirst = target.tapSendsFirst;
						} else {
							cmds = new String[] { tapBoxes.get(mTouchInTapWord).getData() };
						}
						if (cmds.length > 1 && !sendsFirst) {
							// More than one and the action has not been told to
							// pick: ask, anchored on the word that was hit so the
							// menu points at what it is about.
							openTapWordMenu(cmds, tapBoxes.get(mTouchInTapWord).getBox());
						} else {
							// One command, or the action says a tap sends the first
							// one and leaves the rest to a hold.
							mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
									MainWindow.MESSAGE_TAPWORDCOMMAND, cmds[0]));
						}
						mTouchInTapWord = -1;
						mTouchInLink = -1;
						return true;
					}
				}
				mTouchInTapWord = -1;
				if (mTouchInLink > -1 && smallMove) {
					android.graphics.Rect hit = linkBoxes.get(mTouchInLink).getBox();
					int cx = (hit.left + hit.right) / 2;
					mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
							MainWindow.MESSAGE_LAUNCHURL, cx, hit.top,
							linkBoxes.get(mTouchInLink).getData()));
			        mTouchInLink = -1;
				} else if (smallMove) {
					if (homeWidgetShowing && homeWidgetFingerDown) {
						if (mHomeWidgetRect.contains((int) upX, (int) upY)) {
							mScrollback = SCROLL_MIN;
							homeWidgetFingerDown = false;
							this.invalidate();
						}
					} else if (mTapDismissKeyboard) {
						// Loose tap on the game window (not a button): dismiss soft keyboard.
						mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_HIDEKEYBOARD);
					}
				} else {
					if (homeWidgetShowing && homeWidgetFingerDown) {
						if (mHomeWidgetRect.contains((int) upX, (int) upY)) {
							mScrollback = SCROLL_MIN;
							homeWidgetFingerDown = false;
							this.invalidate();
						}
					}
				}
				if (considerAndroidFling && !smallMove) {
					startAndroidFling(androidFlingVy);
				} else if (mAndroidFling) {
					stopFling();
				}
		        
			}
			
			}
			// Sync to vsync during drag/fling — full invalidate() every MOVE was janky on main.
			if (action == MotionEvent.ACTION_MOVE
					|| (action == MotionEvent.ACTION_UP && Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY)) {
				postInvalidateOnAnimation();
			} else {
				this.invalidate();
			}
			
			return true; //consumes
		}
		
		return false;
	}
	
	/** Reports, once, if this window's buffer is being changed off the UI thread.
	 *
	 * <p>Deliberately a loud complaint rather than a lock or a swallowed exception. The
	 * rule described on {@link #mBuffer} holds today, so anything this catches is a new
	 * mistake, and the useful thing is a stack trace pointing at the caller that broke
	 * it -- not a quietly dropped frame that hides the cause, and not a lock on every
	 * frame paying for a race that does not exist.
	 *
	 * @param what Name of the operation, for the log line.
	 */
	private void warnIfNotUiThread(final String what) {
		if (mBufferThreadWarned) {
			return;
		}
		if (Looper.myLooper() == Looper.getMainLooper()) {
			return;
		}
		mBufferThreadWarned = true;
		// logThrowable, not plain logcat: this is a latent crash, and a rule broken
		// during a play session is no use to anyone if it has rolled out of the ring
		// buffer by the time the crash gets reported.
		com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logThrowable(
				"Window[" + mName + "]." + what,
				new IllegalStateException("buffer changed on " + Thread.currentThread().getName()
						+ ", not the UI thread; onDraw walks it unguarded — post a message instead"));
	}

	/** @return This window's {@code scroll_sensitivity} percent. */
	public final int getScrollSensitivityChoice() {
		return mScrollSensitivityChoice;
	}

	/** @return Whether Options → Window → Android fling is on. */
	public final boolean isAndroidFling() {
		return mAndroidFling;
	}

	/**
	 * Coast with {@link OverScroller} after lift, like a web page. Drag stays
	 * 1:1. Extra-text overlays are driven through here; their SettingsGroup is
	 * not persisted.
	 */
	public final void applyAndroidFling(final boolean on) {
		mAndroidFling = on;
		stopFling();
		if (!on) {
			recycleVelocityTracker();
		}
	}

	private void obtainVelocityTracker() {
		if (mVelocityTracker == null) {
			mVelocityTracker = VelocityTracker.obtain();
		} else {
			mVelocityTracker.clear();
		}
	}

	private void recycleVelocityTracker() {
		if (mVelocityTracker != null) {
			mVelocityTracker.recycle();
			mVelocityTracker = null;
		}
	}

	private void abortAndroidFlingScroller() {
		if (mFlingScroller != null) {
			mFlingScroller.forceFinished(true);
		}
	}

	/** Stop coasting: old velocity and OverScroller both. */
	private void stopFling() {
		abortAndroidFlingScroller();
		mFlingVelocity = 0;
	}

	private void startAndroidFling(final float fingerVy) {
		final ViewConfiguration vc = ViewConfiguration.get(getContext());
		if (!AndroidFlingCoast.shouldFling(Math.abs(fingerVy),
				vc.getScaledMinimumFlingVelocity())) {
			stopFling();
			return;
		}
		if (mFlingScroller == null) {
			mFlingScroller = new OverScroller(getContext());
		}
		final int minY = SCROLL_MIN.intValue();
		int maxY = (int) ((long) mBuffer.getBrokenLineCount() * (long) mPrefLineSize);
		if (maxY < minY) {
			maxY = minY;
		}
		int vel = AndroidFlingCoast.yVelocity(fingerVy, mNewestAtTop);
		int maxVel = vc.getScaledMaximumFlingVelocity();
		if (vel > maxVel) {
			vel = maxVel;
		} else if (vel < -maxVel) {
			vel = -maxVel;
		}
		final int start = (int) Math.round(mScrollback);
		mFlingScroller.fling(0, start, 0, vel, 0, 0, minY, maxY, 0, 0);
		mFlingVelocity = vel;
	}

	/**
	 * Advance {@link OverScroller} one frame. Returns true when that path owns
	 * the scroll so the constant-deceleration fling must not also run.
	 */
	private boolean stepAndroidFling() {
		if (!mAndroidFling || mFingerDown || mFlingScroller == null
				|| mFlingScroller.isFinished()) {
			return false;
		}
		mFlingScroller.computeScrollOffset();
		mScrollback = (double) mFlingScroller.getCurrY();
		final double max = (double) ((mBuffer.getBrokenLineCount() * mPrefLineSize));
		if (mScrollback <= SCROLL_MIN) {
			mScrollback = SCROLL_MIN;
			mFlingScroller.forceFinished(true);
		} else if (mScrollback >= max) {
			mScrollback = max;
			mFlingScroller.forceFinished(true);
		}
		if (mFlingScroller.isFinished()) {
			mFlingVelocity = 0;
			mLastFrameTime = 0;
			Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);
		} else {
			final float v = mFlingScroller.getCurrVelocity();
			mFlingVelocity = v >= FLING_STOP_VELOCITY ? v : FLING_STOP_VELOCITY + 1f;
		}
		return true;
	}

	/** @return Whether this window paints light paper. */
	public final boolean isLightPaper() {
		return mLightPaper;
	}

	public final int getLightPaperShade() {
		return mLightPaperShade;
	}

	/**
	 * Extra-text overlays inherit the main window's light paper rather than
	 * their own (unpersisted) SettingsGroup.
	 */
	public final void applyLightPaper(final boolean light) {
		if (mLightPaper == light) {
			return;
		}
		mLightPaper = light;
		dropLineTiles();
		invalidate();
	}

	/**
	 * Extra-text copies this from main. Shade is ignored while light paper is
	 * off; changing it still invalidates so a later on uses the new sheet.
	 */
	public final void applyLightPaperShade(final int shade) {
		final int next = LightPaper.clampShade(shade);
		if (mLightPaperShade == next) {
			return;
		}
		mLightPaperShade = next;
		dropLineTiles();
		invalidate();
	}

	public void setSgr1Weight(boolean on) {
		if (mSgr1Weight == on) {
			return;
		}
		mSgr1Weight = on;
		dropLineTiles();
		invalidate();
	}

	/** Trigger 66/67, or MUD SGR 1 when the Service box is on. 67 must not pop the latter. */
	private boolean paintWeight() {
		return mSgr.weight()
				|| (mSgr1Weight && mSelectedBright != null && mSelectedBright.intValue() == 1);
	}

	/**
	 * Set the scroll gain from a {@code scroll_sensitivity} percent.
	 * Extra-text overlays are driven through here rather than through their
	 * SettingsGroup, which is never persisted for them.
	 *
	 * @param choice A percent (50–500) or a legacy list index; out of range means 100%.
	 */
	public final void applyScrollSensitivityChoice(final Integer choice) {
		int percent = choice == null
				? WindowToken.DEFAULT_SCROLL_SENSITIVITY
				: ScrollSensitivity.migrateWindowXml(choice.intValue());
		mScrollSensitivityChoice = percent;
		mScrollSensitivity = ScrollSensitivity.gain(Integer.valueOf(percent));
		stopFling();
	}

	static float scrollSensitivityFromChoice(final Integer choice) {
		return ScrollSensitivity.gain(choice);
	}

	/** Called from onDraw, calculates a new scrollback value for this frame. */
	private void calculateScrollBack() {
		if (stepAndroidFling()) {
			return;
		}

		if (mLastFrameTime == 0) { //never drawn before
			if (mBuffer.getBrokenLineCount() <= mCalculatedLinesInWindow) { mScrollback = SCROLL_MIN; return;}
			if (mFingerDown) {
				// Newest-at-top: drag up to dig into history (older lines below).
				// Prefer live MOVE updates; this path is a fallback if MOVE skipped a frame.
				if (diff_amount != 0) {
					final double delta = mNewestAtTop ? -diff_amount : diff_amount;
					mScrollback = mScrollback + delta;
					if (mScrollback < SCROLL_MIN) {
						mScrollback = SCROLL_MIN;
					} else {
						if (mScrollback >= ((mBuffer.getBrokenLineCount() * mPrefLineSize))) {
							mScrollback = (double) ((mBuffer.getBrokenLineCount() * mPrefLineSize));
						}
					}
					diff_amount = 0;
				}
			} else {
				if (finger_down_to_up) {
					mLastFrameTime = System.currentTimeMillis(); 
					finger_down_to_up = false;
				}
			}
		} else {
			
			if (!mFingerDown) {				
				long nowdrawtime = System.currentTimeMillis(); 
				
				float durationSinceLastFrame = ((float) (nowdrawtime - mLastFrameTime)) / 1000.0f; //convert to seconds
				mLastFrameTime = System.currentTimeMillis();
				final double flingSign = mNewestAtTop ? -1.0 : 1.0;
				// Scale the deceleration by the same gain as the speed. A fling covers
				// v^2 / 2a, so leaving `a` alone would make double sensitivity travel
				// four times as far — this keeps the distance linear in the setting and
				// the fling lasting about as long at every setting.
				final float decel = fling_accel * mScrollSensitivity;
				if (mFlingVelocity < 0) {
					mFlingVelocity = mFlingVelocity + decel * durationSinceLastFrame;
					mScrollback =  mScrollback + flingSign * mFlingVelocity * durationSinceLastFrame;
				} else if (mFlingVelocity > 0) {
					mFlingVelocity = mFlingVelocity - decel * durationSinceLastFrame;
					mScrollback =  mScrollback + flingSign * mFlingVelocity * durationSinceLastFrame;
				}
				
				if (Math.abs(mFlingVelocity) < FLING_STOP_VELOCITY) {
					stopFling();
					mLastFrameTime = 0;
					Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);
				}
					
				if (mScrollback <= SCROLL_MIN) {
					mScrollback = SCROLL_MIN;
					stopFling();
					mLastFrameTime = 0;
					Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);
				}
				
				if (mScrollback >= ((mBuffer.getBrokenLineCount() * mPrefLineSize))) {
					mScrollback = (double) ((mBuffer.getBrokenLineCount() * mPrefLineSize));
					stopFling();
					mLastFrameTime = 0;
					Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);
					
				}
			}

			
		}
			
	}
	
	public void runScriptOnCreate() {
		if(mL == null) return;
		mL.getGlobal("debug");
		mL.getField(-1, "traceback");
		mL.remove(-2);
		
/*! \page entry_points
 * \section window Window Lua State Entry Points
 * \subsection OnCreate OnCreate
 * Called during window creation. After the main script has been loaded and the actual backing android View is created and shown.
 * 
 * \param none
 * 
 * \note General initialization of code can be done when the script is loaded. But certain graphical subsystems will be unavailable until this callback is called.
 */
		
		mL.getGlobal("OnCreate");
		if(mL.getLuaObject(-1).isFunction()) {
			int tmp = mL.pcall(0, 1, -2);
			if(tmp != 0) {
				displayLuaError("Calling OnCreate: "+mL.getLuaObject(-1).getString());
			}
			//Log.e("LUAWINDOW","OnCreate Success for window ("+this.getName()+")!");
			// Error branch used to pop neither the error object nor the
			// traceback function.
			mL.pop(2);
		} else {
			mL.pop(2);
		}
		
		mL.getGlobal("OnMeasure");
		if(mL.isFunction(-1)) {
			mHasScriptOnMeasure = true;
		} else {
			mHasScriptOnMeasure = false;
		}
		mL.pop(1);
	}
	

	// Reverted 6 Sep 2026: viewport blit was cheap (avgMs 1–2), capture 38–57.
	// RenderNode rec 46–57ms, recN 5–24/2s reverse: jumps + black bottom half.
	@Override
	public final void onDraw(final Canvas hw) {
		final long timingStart = TimingTrace.paintStart(getName());
		boolean timingDrew = false;
		try {
		mDbgTiles = 0;
		mDbgBake = 0;
		mDbgType = 0;
		Canvas c = hw;
		mBlinkSawThisFrame = false;
		mBlinkFastSawThisFrame = false;
		final long blinkNow = SystemClock.uptimeMillis();
		mBlinkHiddenSlow = ((blinkNow / SgrStyle.BLINK_SLOW_MS) & 1L) == 1L;
		mBlinkHiddenFast = ((blinkNow / SgrStyle.BLINK_FAST_MS) & 1L) == 1L;
		int startline2 = 0, startcol = 0, endline = 0, endcol = 0;
		if (theSelection  != null) {

			if (theSelection.start.line == theSelection.end.line) {
				startline2 = theSelection.start.line;
				endline = theSelection.start.line;
				if (theSelection.end.column < theSelection.start.column) {
					startcol = theSelection.end.column;
					endcol = theSelection.start.column;
				} else{
					startcol = theSelection.start.column;
					endcol = theSelection.end.column;
				}
			} else if (theSelection.end.line >  theSelection.start.line) {
				startline2 = theSelection.end.line;
				startcol = theSelection.end.column;
				endline = theSelection.start.line;
				endcol = theSelection.start.column;
			} else {
				startline2 = theSelection.start.line;
				startcol = theSelection.start.column;
				endline = theSelection.end.line;
				endcol = theSelection.end.column;
			}
		}
		
		
		if (mBuffer.getBrokenLineCount() != 0) {
			if (linkColor == null) {
				
				linkColor = new Paint();
				linkColor.setAntiAlias(true);
				linkColor.setColor(themedLinkColor());
			}
			
			linkColor.setColor(themedLinkColor());
			calculateScrollBack();
			c.save();
			
			setBgPaintColor(LightPaper.paper(mLightPaper, mLightPaperShade));
			// Own bounds only, never drawColor. drawColor fills the whole clip,
			// and an extra text overlay turns clipChildren off on every parent up
			// to its root so the copy widget's disc is not cropped — which made
			// this one call paint over the float title bar (⋮ handle, title, ✕)
			// sitting above the text. For a window whose parent does clip this is
			// the same pixels drawColor covered.
			//
			// getWidth/getHeight rather than mWidth/mHeight: those fields are also
			// assigned by setDimensions/setWidth, which write the LayoutParams and
			// return, so between such a call and the next layout pass they hold a
			// requested size the canvas does not have yet. An undersized rect here
			// would leave an unpainted band on the main game window.
			c.drawRect(0, 0, getWidth(), getHeight(), b); // full window including pad = paper
			
			mClipRect.top = textPadTop();
			mClipRect.left = 0;
			mClipRect.right = mWidth;
			mClipRect.bottom = Math.max(mClipRect.top + 1, mHeight - textPadBottom());
			
			c.clipRect(mClipRect);
			
			c.drawRect(0, 0, mClipRect.right - mClipRect.left, mClipRect.top - mClipRect.bottom, b);
			p.setTypeface(mPrefFont);
			applyTerminalFontFeatures(p);
			p.setAntiAlias(true);
			p.setTextSize(mPrefFontSize);
			p.setColor(0xFFFFFFFF);
			p.setUnderlineText(false);
			p.setStrikeThruText(false);
			p.setTextSkewX(0f);
			mSgr.clear();
			ensureGridCache(p);
			refreshAvoidButtonRects();
			mAvoidHitSpans.clear();
			
			// Sideways scroll is applied at the row origin rather than with
			// canvas.translate on purpose: link boxes are built from this same x
			// while drawing, so they stay in the space raw touch coordinates are
			// in and hit testing needs no compensation.
			float x = -mScrollX;
			float y = 0;
			final int ch = contentHeight();
			if (mPrefLineSize * mCalculatedLinesInWindow < ch) {
				
				y = ((mPrefLineSize * mCalculatedLinesInWindow) - ch) - mPrefLineSize;
				//Log.e("STARTY","STARTY IS:"+y);
			}
			
			
			//Iterator<TextTree.Unit> u = null;
			boolean stop = false;
			
			//TODO: STEP 0
			//calculate the y position of the first line.
			//float max_y = PREF_LINESIZE*the_tree.getLines().size();
			
			
			//instead of being able to draw from the buttom up like i would have liked.
			//we are going to do the first in hopefully few, really expensive operations.
			
			//TODO: STEP 1
			//noting the current scrollback & window size, calculate the position of the first line of text that we need to draw.
			//float y_position = WINDOW_HEIGHT+PREF_LINESIZE;
			//float line_number = y_position/PREF_LINESIZE;
			
			//TODO: STEP 2
			//new step 2, get an iterator to the start of the scrollback
			
			//get the iterator of the list at the given position.
			//i = the_tree.getLines().listIterator(line_number);
			//use our super cool iterator function.
			//Float offset = 0f;
			//synchronized(synch) {
			
			IteratorBundle bundle = null;
			boolean gotIt = false;
			// Retry without sleeping. This used to wait(5) between tries, up to twenty
			// times, which is a tenth of a second of frozen UI inside one frame — and
			// sleeping the only thread that drains the message queue cannot help,
			// because on this Handler the buffer is filled by that same thread.
			// Retries are also not free: a late throw means getScreenIterator walked
			// most of the scrollback first, so a few tries is the sensible ceiling and
			// the frame after this one is a better place to be than this one.
			int maxTries = 3;
			int tries = 0;

			while (!gotIt && tries < maxTries) {
				try {
					tries = tries + 1;
					bundle = getScreenIterator(mScrollback, mPrefLineSize);
					gotIt = true;
				} catch (ConcurrentModificationException e) {
					// Buffer mutated mid-draw. Give up on this frame and ask for another.
					Log.e("BlowTorch", "buffer changed under onDraw, try " + tries, e);
				}
			}
			if (!gotIt) {
				this.invalidate();
				return;
			}
			screenIt = bundle.getI();
			y = bundle.getOffset();
			int extraLines = bundle.getExtraLines();
			if (screenIt == null) {
				return;
			}
			
			int startline = bundle.getStartLine();
			int workingline = startline;
			int workingcol = 0;
			// Column within the whole logical line, for tappable matching only.
			// workingcol cannot serve: it resets on every soft wrap (case BREAK),
			// while a match is found against the line as one string, so on every
			// wrapped row the two would disagree and the marks would land on the
			// wrong characters or nowhere. Counted in the same units as that
			// string (UTF-16 chars), reset only where the line's hits are found.
			int tapCol = 0;
			
			//TODO: STEP 3
			//find bleed.
			boolean bleeding = false;
			int back = 0;
			// Bounded on purpose. This searches back for the colour still in effect at
			// the top of the screen, and stops at the first one it finds. With no
			// colour to find it used to walk to the end of the scrollback and back
			// again on every frame — the original comment below calls that out. That
			// is why plain output scrolled worse than coloured output.
			//
			// Giving up after BLEED_SEARCH_MAX_LINES means: no colour code within that
			// many lines above the screen, so the default colour is what should be
			// drawn anyway. A buffer that plain has nothing to bleed.
			// Measured on a real MUD 28.07.2026: worst case over 300 frames of hard
			// scrolling was 9 lines and 2ms, because coloured output stops the scan
			// at the first code found. The 1000 line limit only bites on a buffer
			// with no colour at all above the screen.
			while (screenIt.hasNext() && !bleeding && back < BLEED_SEARCH_MAX_LINES) {

				Line l = screenIt.next();
				back++;

				for (Unit u : l.getData()) {
					if (u instanceof TextTree.Color) {
						mXterm256Color = false;
						mXterm256FGStart = false;
						mXterm256BGStart = false;
						mTrueColorCollect = false;
						mTrueColorCount = 0;
						for (int i = 0; i < ((TextTree.Color) u).getOperations().size(); i++) {
							updateColorRegisters(((TextTree.Color) u).getOperations().get(i));
							Colorizer.COLOR_TYPE type = Colorizer.getColorType(((TextTree.Color) u).getOperations().get(i));
							if (Colorizer.stopsFgBleedSearch(type)) {
								bleeding = true;
							}
						}
						if (mTrueColorFG) {
							p.setColor(0xFF000000 | (mSelectedColor.intValue() & 0xFFFFFF));
						} else if (mXterm256FG) {
							p.setColor(0xFF000000 | Colorizer.getColorValue(mSelectedBright, mSelectedColor, true));
						} else {
							p.setColor(0xFF000000 | Colorizer.getColorValue(mSelectedBright, mSelectedColor, false));
						}
						themeBleedForeground();
						// Do not bleed backgrounds: reset to paper (skipped as a cell).
						setBgPaintColor(LightPaper.paper(mLightPaper, mLightPaperShade));
	
					}
				}
			}
			
			if (!bleeding) {
				p.setColor(0xFF000000 | Colorizer.getColorValue(0, 37, false));
				p.setColor(LightPaper.remapForeground(p.getColor(), mLightPaper, true,
						mLightPaperShade));
				mSgr.clear();
			}
			// Reverse needs the register background; otherwise keep paper (do not
			// bleed a leftover 40 as a cell fill). Faint dims the bleed FG.
			if (mSgr.reverse()) {
				applyAnsiPaints(p, b);
			} else {
				applySgrDecorations(p);
				if (mSgr.faint()) {
					p.setColor(LightPaper.dimTowardPaper(p.getColor(),
							SgrStyle.FAINT_DIM_PERCENT, mLightPaper, mLightPaperShade));
				}
			}
			mResolvedFg = p.getColor();
			mPaintingDimLine = false;
			//TODO: STEP 4
			//advance the iterator back the number of units it took to find a bleed.
			//second real expensive move. In the case of a no color text buffer, it would walk from scroll to end and back every time. USE COLOR 
			while (back > 0) {
				screenIt.previous();
				back--;
			}

			if (screenIt.hasNext()) {
				screenIt.next(); // the bleed/back stuff seems to be messing with my calculation
			}
			//TODO: STEP 5
			//draw the text, from top to bottom.	
			
			boolean scrollingGesture = (mFingerDown && !tapHoldPaint())
					|| Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY;

			int drawnlines = 0;
			boolean doingLink = false;
			
			mCurrentLink.setLength(0);
			if (!scrollingGesture) {
				linkBoxes.clear();
				tapBoxes.clear();
				tapCommands.clear();
			}
			
			while (!stop && screenIt.hasPrevious()) {
				Line l = screenIt.previous();
				final int lineRows = 1 + l.getBreaks();
				final int tileKey = workingline;
				final float y0 = y;
				// Each Line has its own iterator. .avoidbuttons on assigned it
				// every line; off reused another line's exhausted iterator so
				// the screen painted empty (phone, 17 Sep 2026).
				unitIterator = l.getIterator();
				if (avoidButtonsActive()) {
					beginAvoidWrapRow(l, unitIterator.nextIndex(), y, workingline);
				} else {
					mAvoidRemap = false;
				}
				int avoidRowsForLine = avoidWrapRowAdvance();
				// Remap is viewport-Y, not line-local: a tile baked beside a button
				// would keep the hole after the line has scrolled off it.
				final boolean avoidTileOk = !mAvoidRemap;
				if (avoidTileOk && lineTileable(l) && blitLineTile(hw, tileKey, y0)) {
					if (mRendererDebug) {
						mDbgTiles++;
					}
					y = y + avoidRowsForLine * mPrefLineSize;
					x = -mScrollX;
					drawnlines += avoidRowsForLine;
					workingline = workingline - lineRows;
					drawLineStamp(hw, l, y0);
					if (drawnlines > mCalculatedLinesInWindow + extraLines) {
						stop = true;
					}
					continue;
				}
				boolean cap = false;
				if (avoidTileOk && lineTilesWanted() && lineTileable(l)) {
					final Canvas tile = beginLineTile(tileKey, y0);
					if (tile != null) {
						c = tile;
						cap = true;
					}
				}
				if (mRendererDebug) {
					if (cap) {
						mDbgBake++;
					} else {
						mDbgType++;
					}
				}
				try {
				int searchPlainPos = 0;
				mPaintingDimLine = mDimRepeatedLines && l.isDimRepeated();
				applyRepeatedLineForeground(p);

				// A picture the server sent, drawn over this line and the blank
				// ones under it. Before the text, so a line that somehow has both
				// still shows its text on top rather than under.
				if (l.getInlineImageKey() != null) {
					drawInlineImage(c, l, y);
				}


				mPinGlyphsToCells = lineNeedsCellOrigins(l);
				if (!scrollingGesture) {
					findTapHitsForLine(l);
				} else {
					mLineTapHits = NO_TAP_HITS;
				}
				tapCol = 0;

				int linemode = 0;
				if (startline2 == endline && startline2 == workingline) {
					linemode = 1;
				} else if (startline2 == workingline) {
					linemode = 2;
				} else if (startline2 > workingline && endline < workingline) {
					
					linemode = 3;
				} else if (endline == workingline) {
					linemode = 4;
					
				}
				
				boolean finishedWithNewLine = false;
				
				while (unitIterator.hasNext()) {
					Unit u = unitIterator.next();
					final boolean useBackground =
							!LightPaper.skipCellBackground(mBgPaintColor, mLightPaper,
									mLightPaperShade);
					
					switch(u.type) {
					case WHITESPACE:
					case TEXT:
						TextTree.Text text = (TextTree.Text) u;
						if (mAvoidRemap) {
							mAvoidIo[0] = workingcol;
							mAvoidIo[1] = tapCol;
							mAvoidIo[2] = searchPlainPos;
							mAvoidLinkFlag[0] = doingLink;
							paintAvoidMappedText(c, l, text, p, b, useBackground,
									scrollingGesture, linemode, startcol, endcol,
									mAvoidIo, mAvoidLinkFlag);
							workingcol = mAvoidIo[0];
							tapCol = mAvoidIo[1];
							searchPlainPos = mAvoidIo[2];
							doingLink = mAvoidLinkFlag[0];
							break;
						}
						if (shouldCoalesceScrollRun(scrollingGesture, l, text, doingLink)) {
							mCoalesceIo[0] = workingcol;
							mCoalesceIo[1] = tapCol;
							x = drawCoalescedScrollRun(c, text, x, y, p, b,
									useBackground, mCoalesceIo);
							workingcol = mCoalesceIo[0];
							tapCol = mCoalesceIo[1];
							break;
						}
						if (theSelection != null) {
							drawSelectionBehind(c, text, x, y, linemode,
									startcol - workingcol, endcol - workingcol);
						}
						
						if (useBackground) {
							c.drawRect(x, cellTop(y), x + cellWidth(text), cellBottom(y), b);
						}

						if (l == mSearchHighlightLine && mSearchMatchLen > 0
								&& !mSearchMatchStarts.isEmpty()) {
							String unitStr = text.getString();
							if (unitStr != null && unitStr.length() > 0) {
								int unitLen = unitStr.length();
								int unitPlainStart = searchPlainPos;
								for (int mi = 0; mi < mSearchMatchStarts.size(); mi++) {
									int matchStart = mSearchMatchStarts.get(mi).intValue();
									int matchEnd = matchStart + mSearchMatchLen;
									int overlapStart = Math.max(matchStart, unitPlainStart);
									int overlapEnd = Math.min(matchEnd, unitPlainStart + unitLen);
									if (overlapStart >= overlapEnd) {
										continue;
									}
									int localStart = overlapStart - unitPlainStart;
									int localEnd = overlapEnd - unitPlainStart;
									float left = x + cellWidthPrefix(unitStr, localStart);
									float right = left + cellWidthSpan(unitStr, localStart, localEnd);
									c.drawRect(left, cellTop(y), right, cellBottom(y), mSearchMatchPaint);
								}
							}
						}
						
						boolean mxpLink = text.getHref() != null
								&& com.resurrection.blowtorch2.lib.service.mxp.MxpLinks.isMxpHref(text.getHref())
								&& !com.resurrection.blowtorch2.lib.service.mxp.MxpLinks.isExpireCommand(text.getHref());
						boolean osc8 = (mOsc8Links || mxpLink) && text.getHref() != null
								&& !com.resurrection.blowtorch2.lib.service.mxp.MxpLinks.isExpireCommand(text.getHref());
						if (osc8 || text.isLink() || doingLink) {
							if (u instanceof TextTree.WhiteSpace && !osc8) {
								// Regex: whitespace ends the link. OSC 8 keeps
								// spaces inside "click here" as part of the span.
								for (int z = 0; z < linkBoxes.size(); z++) {
									if (linkBoxes.get(z).getData() == null) {
										linkBoxes.get(z).setData(mCurrentLink.toString());
									}
								}
								mCurrentLink.setLength(0);
								doingLink = false;
							} else {
								if (!osc8) {
									doingLink = true;
									mCurrentLink.append(text.getString());
								}
								
								
								Rect r = new Rect();
								final float linkY = screenBaselineY(y);
								r.left = (int) x;
								r.top = (int) (linkY - p.getTextSize());
								r.right = (int) (x + cellWidth(text));
								r.bottom = (int) (linkY + 5);
								fillLinkBackground(c, r);
								
								int linkBoxHeightDips = (int) ((r.bottom - r.top) / this.getResources().getDisplayMetrics().density);
								if (linkBoxHeightDips < mLinkBoxHeightMinimum) {
									int additionalAmount = (mLinkBoxHeightMinimum - linkBoxHeightDips) / 2;
									if (additionalAmount > 0) {
										r.top -= additionalAmount * this.getResources().getDisplayMetrics().density;
										r.bottom += additionalAmount * this.getResources().getDisplayMetrics().density;
									}
								}
								
								LinkBox linkbox = new LinkBox(null, r);
								if (osc8) {
									linkbox.setData(text.getHref());
								}
								linkbox.setLabel(text.getString());
								if (!scrollingGesture) {
									linkBoxes.add(linkbox);
								}
								
							}
						}
						if (doingLink || osc8) {
							styleLinkGlyph(linkColor, p);
							
							markTappableWords(c, text, x, y, linkColor, scrollingGesture, tapCol);
							tapCol += text.getString() != null ? text.getString().length() : 0;
							workingcol += text.charcount;
							x += drawTextOnGrid(c, text.getString(), x, y, linkColor);
							if (l == mSearchHighlightLine) {
								drawSearchMatchText(c, text.getString(), x - cellWidth(text), y, searchPlainPos);
							}
							searchPlainPos += text.getString() != null ? text.getString().length() : 0;
							
						} else {
							
							markTappableWords(c, text, x, y, p, scrollingGesture, tapCol);
							tapCol += text.getString() != null ? text.getString().length() : 0;
							workingcol += text.charcount;
							x += drawTextOnGrid(c, text.getString(), x, y, p);
							if (l == mSearchHighlightLine) {
								drawSearchMatchText(c, text.getString(), x - cellWidth(text), y, searchPlainPos);
							}
							searchPlainPos += text.getString() != null ? text.getString().length() : 0;
						}

						break;
					case COLOR:
						applyColorUnit((TextTree.Color) u, p, b);
						mResolvedFg = p.getColor();
						applyRepeatedLineForeground(p);
						if (mColorDebugMode == 1 || mColorDebugMode == 2) {
							String str = "";
							try {
								str = new String(((TextTree.Color) u).bin,"ISO-8859-1");
							} catch (UnsupportedEncodingException e) {
								e.printStackTrace();
							}
							c.drawText(str, x, screenBaselineY(y), p);
							x += p.measureText(str);
						}
						break;
					case NEWLINE:
					case BREAK:
						if (u instanceof TextTree.NewLine) {
							if (doingLink) {
								for (int z = 0; z < linkBoxes.size(); z++) {
									if (linkBoxes.get(z).getData() == null) {
										linkBoxes.get(z).setData(mCurrentLink.toString());
									}
								}
								mCurrentLink.setLength(0);
								doingLink = false;
								//REGISTER LINK BOX
							}
						} else if (u instanceof TextTree.Break) {
							workingline = workingline -1;
							if (startline2 == endline && startline2 == workingline) {
								linemode = 1;
							} else if (startline2 == workingline) {
								linemode = 2;
							} else if (startline2 > workingline && endline < workingline) {
								
								linemode = 3;
							} else if (endline == workingline) {
								linemode = 4;
								
							} else {
								linemode = -1;
							}
						}
						
						finishedWithNewLine = true;
						
						int avoidRows = avoidWrapRowAdvance();
						y = y + avoidRows * mPrefLineSize;
						x = -mScrollX;
						drawnlines += avoidRows;
						workingcol = 0;
						if (drawnlines > mCalculatedLinesInWindow + extraLines) {
							stop = true;
						}
						if (!stop && u instanceof TextTree.Break) {
							beginAvoidWrapRow(l, unitIterator.nextIndex(), y, workingline);
						}
						break;
					default:
						break;
					}
				}
				if (!finishedWithNewLine) {
					int avoidRows = avoidWrapRowAdvance();
					y = y + avoidRows * mPrefLineSize;
					x = -mScrollX;
					drawnlines += avoidRows;
					workingcol = 0;
				}
				workingline = workingline - 1;
				workingcol = 0;
				l.resetIterator();
				} finally {
					if (cap) {
						finishLineTile(hw, tileKey, y0);
						c = hw;
					}
				}
				drawLineStamp(hw, l, y0);
			}
			if (!scrollingGesture || theSelection != null) {
				showScroller(c);
			}
			c.restore();
			drawGlobalGestureChrome(c);
			drawRendererDebug(hw);
			if (!mFingerDown && Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY) {
				postInvalidateOnAnimation();
			} else if (!mFingerDown) {
				stopFling();
			}
		
		}
		
		//phew, do the lua stuff, and lets be done with this.
		c.save();
		boolean scrollingNow = mFingerDown
				|| Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY;
		if (mHasDrawRoutine && !scrollingNow) {
			if (mL != null) {
				
/*! \page entry_points
 * \subsection OnDraw OnDraw
 * This function is called whenever the window is dirty and needs to redraw custom content.
 * 
 * \param canvas
 * 
 * \note It is difficult to know exactly what needs to be freed for garbage collection, how to do it, and weather or not it worked. 
 * A good example is the button window, it has many custom resources and I had run into memory issues with it when closing/opening the window a few times. 
 * It may never happen, it may happen after 100 open/close cycles, or 5, but the general trend of running the foreground process out of memory is an immediate termination of the window. 
 * So if you are in a case where you are coming back into the appliation after a phone call or web browser and it immediatly exits, this may be the culprit.
 */
				
				mL.getGlobal("debug");
				mL.getField(mL.getTop(), "traceback");
				mL.remove(TOP_MINUS_TWO);
				
				
				mL.getGlobal("OnDraw");
				if (mL.isFunction(mL.getTop())) {
					mL.pushJavaObject(c);
					int ret = mL.pcall(1, 1, TOP_MINUS_THREE);
					if (ret != 0) {
						displayLuaError("Error calling OnDraw: " + mL.getLuaObject(-1).toString());
					}
					// This leaked two slots per erroring frame: a broken OnDraw
					// climbed the stack at frame rate.
					mL.pop(2);
				} else {
					mHasDrawRoutine = false;
					mL.pop(2);
				}
			}
		}

		c.restore();
		drawLoupe(c);
		drawPrefixPick(c);
		drawSelectionWidget(c);
		if (mStyleGrabber != null) {
			mStyleGrabber.draw(c);
		}
		scheduleBlinkIfNeeded();
		timingDrew = true;
		} finally {
			if (timingDrew && timingStart != 0L) {
				TimingTrace.paint(timingStart,
						hw != null && hw.isHardwareAccelerated() ? 1 : 0,
						mRendererDebug ? 1 : 0,
						mDbgTiles, mDbgBake, mDbgType);
			}
		}
	}

	/** Utility class to keep track of a drawn link's hitbox and link info. */
	private class LinkBox {
		/** The link data (url). */
		private String mData;
		/** Display text for the loupe, when this box is a candidate. */
		private String mLabel;
		/** The hitbox in view coordinates. */
		private Rect mBox;
		/** Public constructor.
		 * 
		 * @param link Link data.
		 * @param rect Hitbox. 
		 */
		public LinkBox(final String link, final Rect rect) {
			//this.mData = link;
			this.mBox = rect;
		}
		/** Setter for data. 
		 * 
		 * @param data The data.
		 */
		public void setData(final String data) {
			this.mData = data;
		}
		/** Getter for data.
		 * 
		 * @return The data.
		 */
		public String getData() {
			return mData;
		}
		public void setLabel(final String label) {
			this.mLabel = label;
		}
		public String getLabel() {
			return mLabel;
		}
		/** Getter for the hitbox. 
		 * 
		 * @return The hitbox.
		 */
		public Rect getBox() {
			return mBox;
		}
	}
	
	/** Draws the scroller rectangle (and I think the selection box. 
	 * 
	 * @param c The canvas to draw on.
	 */
	public final void showScroller(final Canvas c) {
		mScrollerPaint.setColor(0xFFFF0000);
		
		if (mBuffer.getBrokenLineCount() < 1) {
			return; //no scroller to show.
		}

		final boolean atLiveEdge = mScrollback <= SCROLL_MIN + 3 * mDensity;
		
		if (!atLiveEdge
				&& mBuffer.getBrokenLineCount() > mCalculatedLinesInWindow) {
			homeWidgetShowing = true;
			layoutHomeWidgetRect();
			drawJumpChevron(c);
			if (mScrollDates) {
				drawWhenCluster(c);
			}
		} else {
			homeWidgetShowing = false;
		}
		
		double scrollerSize = 0.0f;
		double scrollerPos = 0.0f;
		double posPercent = 0.0f;
		
		float workingHeight = contentHeight();
		float workingWidth = mWidth;
		final float density = this.getResources().getDisplayMetrics().density;
		final int pad = textPadTop();
		
		Float windowPercent = workingHeight / (mBuffer.getBrokenLineCount()*mPrefLineSize);
		if (windowPercent > 1) {
			//then we have but 1 page to show
			return;
		}

		// Live output: do not paint the always-on right-edge thumb (reads as a stray
		// blue line). Show it only while scrolled into history. Scroll dates
		// replaces it with the mark next to the jump chevron.
		if (!atLiveEdge && !mScrollDates) {
			scrollerSize = windowPercent * workingHeight;
			posPercent = (mScrollback - (workingHeight / 2)) / (mBuffer.getBrokenLineCount() * mPrefLineSize);
			scrollerPos = workingHeight * posPercent;
			if (!mNewestAtTop) {
				scrollerPos = workingHeight - scrollerPos;
			}
			scrollerPos += pad;

			int blueValue = Math.max(0, Math.min(255, (int) (-1 * 255 * posPercent + 255)));
			int redValue = Math.max(0, Math.min(255, (int) (255 * posPercent)));
			int alphaValue = Math.max(0, Math.min(255, (int) ((255 - 70) * posPercent + 70)));
			int finalColor = android.graphics.Color.argb(alphaValue, redValue, 100, blueValue);
			mScrollerPaint.setColor(finalColor);
			scrollerRect.set((int) workingWidth - (int) (2 * density), (int) (scrollerPos - scrollerSize / 2), (int) workingWidth, (int) (scrollerPos + scrollerSize / 2));

			c.drawRect(scrollerRect, mScrollerPaint);
		}
		
		if (theSelection != null) {
			//compute rects for the guys.
			int startLeft;
			int startRight;
			int startTop;
			int startBottom;
			if (avoidViewCell(theSelection.start.line, theSelection.start.column, mAvoidCellIo)) {
				startLeft = (int) mAvoidCellIo[0];
				startRight = startLeft + mOneCharWidth;
				startTop = (int) mAvoidCellIo[2];
				startBottom = (int) mAvoidCellIo[3];
			} else {
				int startEdge = bufferLineToScreenY(theSelection.start.line, 0);
				if (mNewestAtTop) {
					startTop = startEdge;
					startBottom = startEdge + mPrefLineSize;
				} else {
					startBottom = startEdge;
					startTop = startEdge - mPrefLineSize;
				}
				startLeft = (int) (theSelection.start.column * mOneCharWidth
						- mScrollX);
				startRight = startLeft + mOneCharWidth;
			}

			int endLeft;
			int endRight;
			int endTop;
			int endBottom;
			if (avoidViewCell(theSelection.end.line, theSelection.end.column, mAvoidCellIo)) {
				endLeft = (int) mAvoidCellIo[0];
				endRight = endLeft + mOneCharWidth;
				endTop = (int) mAvoidCellIo[2];
				endBottom = (int) mAvoidCellIo[3];
			} else {
				int endEdge = bufferLineToScreenY(theSelection.end.line, 0);
				if (mNewestAtTop) {
					endTop = endEdge;
					endBottom = endEdge + mPrefLineSize;
				} else {
					endBottom = endEdge;
					endTop = endEdge - mPrefLineSize;
				}
				endLeft = (int) (theSelection.end.column * mOneCharWidth
						- mScrollX);
				endRight = endLeft + mOneCharWidth;
			}
			
			//int scroll_from_bottom = (int) (scrollback-SCROLL_MIN);
			
			c.drawRect(startLeft, startTop - 2, startRight, startBottom - 2, mTextSelectionIndicatorPaint);
			c.drawRect(endLeft, endTop - 2, endRight, endBottom - 2, mTextSelectionIndicatorPaint);
			
			int x = 0, y = 0;
			if (selectedSelector == theSelection.end) {
				x = endLeft + (endRight - endLeft) / 2;
				y = endTop + (endBottom - endTop) / 2;
			} else {
				x = startLeft + (startRight - startLeft) / 2;
				y = startTop + (startBottom - startTop) / 2;
			}
			
			if((Window.this.getContext().getResources().getConfiguration().screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK) == Configuration.SCREENLAYOUT_SIZE_XLARGE) {
				c.drawCircle(x, y-2, 50*density, mTextSelectionIndicatorCirclePaint);
			} else {
				c.drawCircle(x, y-2, 33*density, mTextSelectionIndicatorCirclePaint);
			}
			
		}
		
	}

	/**
	 * Paint the text selection widget.
	 *
	 * This used to live at the tail of showScroller, behind that method's own exit
	 * conditions -- and showScroller returns early when the buffer fits on one page,
	 * since there is no scrollbar worth drawing. Selection would then be fully live:
	 * touch handler installed, buttons hidden, taps landing on the widget's icons --
	 * with nothing painted. Pressing where the close icon happens to be put it all
	 * back, which is what made it look like the widget had broken rather than never
	 * been drawn. It is the selection's business, not the scrollbar's.
	 *
	 * Drawn after the text clip restore so copy/swap/close/trigger sit outside
	 * the disc without being cropped by the pad.
	 */
	private void drawSelectionWidget(final Canvas c) {
		if (selectedSelector == null) {
			return;
		}
		float discR = PrefixPickLoupe.radiusPx(mDensity, mCopyLoupeSize);
		float btnR = CopyLoupeLayout.buttonRadiusPx(mDensity);
		float gap = CopyLoupeLayout.gapPx(mDensity);
		CopyLoupeLayout.placeButtons(mWidgetX, mWidgetY, discR, btnR, gap,
				getWidth(), getHeight(), mCopyLoupeButtons);
		float cx = mWidgetX;
		float cy = mWidgetY;
		float srcX = selectorCenterX;
		float srcY = selectorCenterY;
		float scale = PrefixPickLoupe.scale(mCopyLoupeZoom);
		int paper = LightPaper.paper(mLightPaper, mLightPaperShade);
		c.save();
		mPrefixPickClip.reset();
		mPrefixPickClip.addCircle(cx, cy, discR, Path.Direction.CW);
		c.clipPath(mPrefixPickClip);
		c.drawColor(paper);
		c.translate(cx, cy);
		c.scale(scale, scale);
		c.translate(-srcX, -srcY);
		if (mOneCharWidth > 0 && mPrefLineSize > 0) {
			float cell = mOneCharWidth;
			float left = srcX - 0.5f * cell;
			float top = srcY - 0.5f * mPrefLineSize;
			c.drawRect(left, top, left + cell, top + mPrefLineSize,
					mLoupeHighlightPaint);
		}
		if (mPrefFontSize > 0 && mPrefLineSize > 0 && mOneCharWidth > 0) {
			mLoupeTextPaint.setTextSize(mPrefFontSize);
			mLoupeTextPaint.setTypeface(mPrefFont);
			applyTerminalFontFeatures(mLoupeTextPaint);
			mLoupeTextPaint.setUnderlineText(false);
			mLoupeTextPaint.setStrikeThruText(false);
			mLoupeTextPaint.setFakeBoldText(false);
			mLoupeTextPaint.setColor(mLightPaper
					? LightPaper.inkFor(paper) : 0xFFFFFFFF);
			int around = 4;
			for (int d = -around; d <= around; d++) {
				int broken = selectedSelector.line + d;
				String row = prefixPickRowAtBroken(broken);
				if (row.length() == 0) {
					continue;
				}
				float a = bufferLineToScreenY(broken, 0f);
				float b = bufferLineToScreenY(broken, mPrefLineSize);
				float baseline = Math.max(a, b) - mLoupeTextPaint.descent();
				drawPrefixPickGridRow(c, row, baseline);
			}
		}
		c.restore();
		c.drawCircle(cx, cy, discR, mPrefixPickLoupeEdge);
		drawCopyLoupeButton(c, mCopyLoupeButtons[0], mCopyLoupeButtons[1], btnR,
				mTextSelectionCopyBitmap);
		drawCopyLoupeButton(c, mCopyLoupeButtons[2], mCopyLoupeButtons[3], btnR,
				mTextSelectionSwapBitmap);
		drawCopyLoupeButton(c, mCopyLoupeButtons[4], mCopyLoupeButtons[5], btnR,
				mTextSelectionCancelBitmap);
		drawCopyLoupeButton(c, mCopyLoupeButtons[6], mCopyLoupeButtons[7], btnR,
				mTextSelectionTriggerBitmap);
	}

	private void drawCopyLoupeButton(final Canvas c, final float cx,
			final float cy, final float r, final Bitmap icon) {
		if (icon == null) {
			return;
		}
		float side = CopyLoupeLayout.iconSidePx(r);
		float left = cx - side / 2f;
		float top = cy - side / 2f;
		mCopyLoupeIconDst.set(left, top, left + side, top + side);
		c.drawBitmap(icon, null, mCopyLoupeIconDst, null);
	}

	private void applyCopyLoupeSize() {
		mSelectionIndicatorHalfDimension = Math.max(1,
				Math.round(PrefixPickLoupe.radiusPx(mDensity, mCopyLoupeSize)));
	}

	private int copyLoupeHit(final float x, final float y) {
		float discR = PrefixPickLoupe.radiusPx(mDensity, mCopyLoupeSize);
		float btnR = CopyLoupeLayout.buttonRadiusPx(mDensity);
		CopyLoupeLayout.placeButtons(mWidgetX, mWidgetY, discR, btnR,
				CopyLoupeLayout.gapPx(mDensity), getWidth(), getHeight(),
				mCopyLoupeButtons);
		return CopyLoupeLayout.hit(x, y, mWidgetX, mWidgetY, discR,
				mCopyLoupeButtons, btnR);
	}

	private void nudgeCopyLoupeFromFinger(final float nowX, final float nowY,
			final long nowTime) {
		float dx = nowX - mCopyDragLastX;
		float dy = mCopyDragLastY - nowY;
		float dt = (float) (nowTime - mCopyDragLastTime);
		mCopyDragLastX = nowX;
		mCopyDragLastY = nowY;
		mCopyDragLastTime = nowTime;
		int cols = CopyLoupeDrag.cells(mCopyDragRem, 0, dx, mOneCharWidth, dt);
		int rows = CopyLoupeDrag.cells(mCopyDragRem, 1, dy, mPrefLineSize, dt);
		mScrollRepeatRate = SCROLL_REPEAT_RATE;
		mScrollRepeatRateStep = 1;
		int n = cols >= 0 ? cols : -cols;
		for (int i = 0; i < n; i++) {
			if (cols > 0) {
				doScrollRight(false);
			} else {
				doScrollLeft(false);
			}
		}
		n = rows >= 0 ? rows : -rows;
		for (int i = 0; i < n; i++) {
			if (rows > 0) {
				doScrollUp(false);
			} else {
				doScrollDown(false);
			}
		}
	}

	private SelectionWidgetButtons copyLoupeButton(final int hit) {
		switch (hit) {
		case CopyLoupeLayout.HIT_COPY:
			return SelectionWidgetButtons.NEXT;
		case CopyLoupeLayout.HIT_SWAP:
			return SelectionWidgetButtons.COPY;
		case CopyLoupeLayout.HIT_EXIT:
			return SelectionWidgetButtons.EXIT;
		case CopyLoupeLayout.HIT_TRIGGER:
			return SelectionWidgetButtons.TRIGGER;
		case CopyLoupeLayout.HIT_DISC:
			return SelectionWidgetButtons.CENTER;
		default:
			return null;
		}
	}

	/** Clears all text from the buffer. */
	public final void clearText() {
		warnIfNotUiThread("clearText");
		mBuffer.dumpToBytes(false);
		mBuffer.prune();
	}
	
	/** Dump held bytes through {@link #addBytesImpl} so line tiles and scroll
	 * follow the same path as live ingest. */
	public final void flushBuffer() {
		warnIfNotUiThread("flushBuffer");
		byte[] held = mHoldBuffer.dumpToBytes(false);
		if (held == null) {
			held = new byte[0];
		}
		mBufferText = false;
		if (held.length > 0) {
			addBytesImpl(held, false);
			return;
		}
		drawingIterator = null;
		invalidate();
		kickBufferFollower();
	}

	/** Scroll so that {@code brokenLinesFromBottom} broken lines sit above the live edge. */
	public void scrollToBrokenLineFromBottom(int brokenLinesFromBottom) {
		synchronized (mToken) {
			if (brokenLinesFromBottom < 0) {
				brokenLinesFromBottom = 0;
			}
			int maxScrollLines = Math.max(0, mBuffer.getBrokenLineCount() - mCalculatedLinesInWindow);
			if (brokenLinesFromBottom > maxScrollLines) {
				brokenLinesFromBottom = maxScrollLines;
			}
			mScrollback = SCROLL_MIN + (brokenLinesFromBottom * (double) mPrefLineSize);
			stopFling();
		}
		invalidate();
	}

	/**
	 * Keyboard scroll, on the UI thread. The step is added to the current
	 * offset. One column is {@code mOneCharWidth} pixels.
	 */
	public void applyScrollStep(final ScrollStep.Decision move) {
		if (move == null) {
			return;
		}
		if (move.kind == ScrollStep.Kind.JUMP) {
			jumpToStart();
			return;
		}
		if (move.kind != ScrollStep.Kind.MOVE || move.amount == 0) {
			return;
		}
		if (move.horizontal()) {
			stopFling();
			scrollHorizontallyBy(move.amount * (float) mOneCharWidth);
			return;
		}
		if (mPrefLineSize <= 0 || mBuffer == null) {
			return;
		}
		int px = ScrollStep.verticalPixels(move.amount, mNewestAtTop, mPrefLineSize);
		if (px == 0) {
			return;
		}
		synchronized (mToken) {
			double max = mBuffer.getBrokenLineCount() * (double) mPrefLineSize;
			mScrollback = ScrollStep.clampScrollback(
					mScrollback.doubleValue() + px, SCROLL_MIN.doubleValue(), max);
			stopFling();
		}
		invalidate();
	}

	public void setSearchHighlight(String query, int brokenFromBottom, boolean caseSensitive) {
		mSearchHighlightQuery = query;
		mSearchHighlightLine = null;
		mSearchMatchStarts.clear();
		mSearchMatchLen = 0;
		if (query != null && query.length() > 0 && mBuffer != null) {
			int walked = 0;
			for (TextTree.Line line : mBuffer.getLines()) {
				int breaks = 1 + line.breaks;
				if (walked + breaks > brokenFromBottom) {
					mSearchHighlightLine = line;
					break;
				}
				walked += breaks;
			}
			if (mSearchHighlightLine != null) {
				String plain = TextTree.deColorLine(mSearchHighlightLine).toString();
				String hay = caseSensitive ? plain
						: plain.toLowerCase(java.util.Locale.getDefault());
				String needle = caseSensitive ? query
						: query.toLowerCase(java.util.Locale.getDefault());
				mSearchMatchLen = needle.length();
				int from = 0;
				while (from < hay.length() && mSearchMatchLen > 0) {
					int at = hay.indexOf(needle, from);
					if (at < 0) {
						break;
					}
					mSearchMatchStarts.add(Integer.valueOf(at));
					from = at + Math.max(1, mSearchMatchLen);
				}
			}
		}
		invalidate();
	}

	public void clearSearchHighlight() {
		mSearchHighlightLine = null;
		mSearchHighlightQuery = null;
		mSearchMatchStarts.clear();
		mSearchMatchLen = 0;
		invalidate();
	}

	/**
	 * Find {@code query} in scrollback. Returns broken-line offsets from bottom
	 * for each match (newest first), capped at {@code maxResults}. Offset points
	 * at the wrapped visual row that contains the first occurrence on that line.
	 */
	public java.util.ArrayList<Integer> findInScrollback(String query, int maxResults) {
		return findInScrollback(query, maxResults, false);
	}

	public java.util.ArrayList<Integer> findInScrollback(String query, int maxResults, boolean caseSensitive) {
		java.util.ArrayList<Integer> hits = new java.util.ArrayList<Integer>();
		if (query == null || query.trim().isEmpty() || mBuffer == null) {
			return hits;
		}
		String needle = caseSensitive ? query : query.toLowerCase(java.util.Locale.getDefault());
		boolean whenQuery = mScrollDates && LineStamp.looksLikeWhenQuery(query.trim());
		int brokenFromBottom = 0;
		for (TextTree.Line line : mBuffer.getLines()) {
			String plain = TextTree.deColorLine(line).toString();
			String hay = caseSensitive ? plain
					: plain.toLowerCase(java.util.Locale.getDefault());
			int matchAt = hay.indexOf(needle);
			boolean whenHit = whenQuery && LineStamp.matchesQuery(line.getReceivedAt(), query.trim());
			int breaks = 1 + line.breaks;
			if (matchAt >= 0 || whenHit) {
				int breaksBefore = 0;
				int chars = 0;
				for (TextTree.Unit u : line.getData()) {
					if (u instanceof TextTree.Break) {
						if (chars <= matchAt) {
							breaksBefore++;
						}
					} else if (u instanceof TextTree.Text) {
						String s = ((TextTree.Text) u).getString();
						if (s != null) {
							chars += s.length();
						}
					}
				}
				int rowFromBottom = line.breaks - breaksBefore;
				if (rowFromBottom < 0) {
					rowFromBottom = 0;
				}
				hits.add(Integer.valueOf(brokenFromBottom + rowFromBottom));
				if (hits.size() >= maxResults) {
					break;
				}
			}
			brokenFromBottom += breaks;
		}
		return hits;
	}

	/** Redraw matched glyphs in black over the yellow highlight fill. */
	private void drawSearchMatchText(Canvas c, String unitStr, float x, float y, int unitPlainStart) {
		if (mSearchMatchLen <= 0 || mSearchMatchStarts.isEmpty()
				|| unitStr == null || unitStr.length() == 0) {
			return;
		}
		int unitLen = unitStr.length();
		mSearchMatchTextPaint.setTextSize(p.getTextSize());
		mSearchMatchTextPaint.setTypeface(p.getTypeface());
		applyTerminalFontFeatures(mSearchMatchTextPaint);
		for (int mi = 0; mi < mSearchMatchStarts.size(); mi++) {
			int matchStart = mSearchMatchStarts.get(mi).intValue();
			int matchEnd = matchStart + mSearchMatchLen;
			int overlapStart = Math.max(matchStart, unitPlainStart);
			int overlapEnd = Math.min(matchEnd, unitPlainStart + unitLen);
			if (overlapStart >= overlapEnd) {
				continue;
			}
			int localStart = overlapStart - unitPlainStart;
			int localEnd = overlapEnd - unitPlainStart;
			float left = x + cellWidthPrefix(unitStr, localStart);
			drawTextOnGrid(c, unitStr.substring(localStart, localEnd), left, y,
					mSearchMatchTextPaint);
		}
	}

	public String getScrollbackLinePreview(int brokenLinesFromBottom) {
		return getScrollbackLinePreview(brokenLinesFromBottom, null, false);
	}

	/** Preview of the line at {@code brokenLinesFromBottom}, centered on {@code query} when found. */
	public String getScrollbackLinePreview(int brokenLinesFromBottom, String query, boolean caseSensitive) {
		int walked = 0;
		for (TextTree.Line line : mBuffer.getLines()) {
			int breaks = 1 + line.breaks;
			if (walked + breaks > brokenLinesFromBottom) {
				String plain = TextTree.deColorLine(line).toString();
				if (query != null && query.length() > 0 && plain.length() > 0) {
					String hay = caseSensitive ? plain
							: plain.toLowerCase(java.util.Locale.getDefault());
					String needle = caseSensitive ? query
							: query.toLowerCase(java.util.Locale.getDefault());
					int at = hay.indexOf(needle);
					if (at >= 0) {
						int start = Math.max(0, at - 24);
						int end = Math.min(plain.length(), at + query.length() + 24);
						return (start > 0 ? "…" : "") + plain.substring(start, end)
								+ (end < plain.length() ? "…" : "");
					}
				}
				if (plain.length() > 120) {
					return plain.substring(0, 117) + "…";
				}
				return plain;
			}
			walked += breaks;
		}
		return "";
	}

	/** If the window has been scrolled back, this function will return it to home. */
	public final void jumpToZero() {
		synchronized (mToken) {
			SCROLL_MIN = contentHeight() - (double) (5 * Window.this.getResources().getDisplayMetrics().density);
			mScrollback = SCROLL_MIN;
			stopFling();
		}
	}

	/** This is kind of a hack function, schedule a redraw for i milliseconds.
	 * 
	 * @param i The number of milliseconds to wait before drawing.
	 */
	public final void doDelayedDraw(final int i) {
		if (!mHandler.hasMessages(MESSAGE_DRAW)) {
			mHandler.sendEmptyMessageDelayed(MESSAGE_DRAW, i);
		}
	}

	/** Sets the color debug mode for the window. */
	public void setColorDebugMode(int i) {
		mColorDebugMode = i;
		doDelayedDraw(1);
	}

	/** Sets the active encoding for the window. */
	public void setEncoding(String pEncoding) {	
		mBuffer.setEncoding(pEncoding);
		mHoldBuffer.setEncoding(pEncoding);
		
	}

	public void setCharacterSizes(int fontSize, int fontSpaceExtra) {
		mPrefFontSize = fontSize;
		mPrefLineExtra = fontSpaceExtra;
		mPrefLineSize = (int) (mPrefFontSize + mPrefLineExtra);
		calculateCharacterFeatures(mWidth,mHeight);
	}

	public final void applyFontSize(final int size) {
		int use = ExtraTextSlot.clampFontSize(size);
		if (use == mPrefFontSize) {
			return;
		}
		setCharacterSizes(use, mPrefLineExtra);
		invalidate();
	}

	public void setMaxLines(int maxLines) {
		mBuffer.setMaxLines(maxLines);
		mHoldBuffer.setMaxLines(maxLines);
		invalidateLineTiles();
		kickBufferFollower();
	}

	public void setFont(Typeface font) {
		mPrefFont = font;
		dropLineTiles();
	}
	
	public void setBold(boolean bold) {
		if(bold) {
			mPrefFont = Typeface.create(mPrefFont, Typeface.BOLD);
			setGridTypeface(p);
		} else {
			mPrefFont = Typeface.create(mPrefFont, Typeface.NORMAL);
			setGridTypeface(p);
		}
		dropLineTiles();
	}
	
	public Typeface getFont() {
		return mPrefFont;
	}

	/** Visible columns in this window (for NAWS / word wrap). */
	public int getCalculatedColumns() {
		return mCalculatedRowsInWindow;
	}

	/** Visible rows in this window (for NAWS). */
	public int getCalculatedRows() {
		return mCalculatedLinesInWindow;
	}
	
	
	/**
	 * How much wider than the screen the text canvas is (1.0 = as now). The
	 * player scrolls the overflow into view sideways; see {@link #mScrollX}.
	 */
	private float mCanvasWidthFactor = 1.0f;
	/** Columns the buffer wraps at — the canvas, not the screen (and not NAWS). */
	private int mWrapColumns = 0;
	/** Pixels of canvas hidden off the left edge. 0 = ordinary behaviour. */
	private float mScrollX = 0f;
	/** Axis this drag was locked to; nothing until the finger has committed. */
	private int mDragAxis = DRAG_UNDECIDED;
	/** Last X seen during a horizontal drag. */
	private Float mMoveLastX = null;
	/**
	 * X where the finger went down. Not start_x: that one is overwritten near
	 * the top of onTouchEvent on every event, including MOVE, so the sideways
	 * distance measured against it was always about one pixel and the axis
	 * lock could only ever come out vertical.
	 */
	private Float mDownX = null;
	private static final int DRAG_UNDECIDED = 0;
	private static final int DRAG_VERTICAL = 1;
	private static final int DRAG_HORIZONTAL = 2;

	/** Most matches one rule may mark on one line — see findTapHitsForLine. */
	private static final int MAX_TAP_HITS_PER_LINE = 16;
	/** Same shape as {@link #linkBoxes}, and in the same (raw touch) space. */
	private final ArrayList<LinkBox> tapBoxes = new ArrayList<LinkBox>();
	/** What a tap on one box does: what it may send, and whether it asks. */
	private static final class TapTarget {
		final String[] commands;
		final boolean tapSendsFirst;

		TapTarget(String[] commands, boolean tapSendsFirst) {
			this.commands = commands;
			this.tapSendsFirst = tapSendsFirst;
		}
	}

	/**
	 * What each box in {@link #tapBoxes} would send, {@code $word} already
	 * filled in, one entry per box and in the same order. Kept beside the boxes
	 * rather than as an index into {@link #mTapRules}: the boxes are rebuilt on
	 * every draw while a trigger edit can replace the rule list in between, and
	 * an index would then point at a different rule or past the end.
	 */
	private final ArrayList<TapTarget> tapCommands = new ArrayList<TapTarget>();
	private int mTouchInTapWord = -1;
	/**
	 * Pending "the finger has been on this word long enough" for the box under
	 * it, or null when nothing is waiting.
	 *
	 * <p>This class handles touch by hand — there is no GestureDetector here and
	 * adding one would have to take over the vertical scroll, the fling and the
	 * sideways drag as well. A posted runnable is the small version: it only
	 * knows about tap words and the loupe, and everything else on the touch path is untouched.
	 */
	private Runnable mTapLongPress = null;
	/**
	 * Set once the menu has been opened by holding, so the finger coming back up
	 * does not then also send a command.
	 */
	private boolean mTapLongPressFired = false;
	private final Paint mTapUnderlinePaint = new Paint();
	private final Paint mTapTextPaint = new Paint();
	private final Paint mWeightPaint = new Paint();
	private final Paint mLoupeHighlightPaint = new Paint();
	private final Paint mLoupePanelPaint = new Paint();
	private final Paint mLoupeTextPaint = new Paint();
	private final RectF mLoupePanelRect = new RectF();
	private ArrayList<TapLoupe.Target> mLoupeMerged = null;
	private TapLoupe.Target mLoupeSelected = null;
	private boolean mLoupeActive = false;
	private float mLoupeFingerX;
	private float mLoupeFingerY;
	private int mPrefixPickMode = 0;
	private boolean mPrefixPickSent = false;
	private int mPickLoupeSize = PrefixPickLoupe.DEFAULT_SIZE;
	private int mPickLoupeZoom = PrefixPickLoupe.DEFAULT_ZOOM;
	private int mCopyLoupeSize = PrefixPickLoupe.DEFAULT_SIZE;
	private int mCopyLoupeZoom = PrefixPickLoupe.DEFAULT_ZOOM;
	private final float[] mPrefixPickCaption = new float[4];
	private String mPrefixPickPrefix = "";
	private boolean mPrefixPickFinger = false;
	private boolean mPrefixPickFroze = false;
	private String mPrefixPickWord = null;
	private String mPrefixPickRowText = "";
	private AlnumWordAt.Span mPrefixPickSpan = null;
	private int mPrefixPickBroken = 0;
	private int mPrefixPickWrapRow = 0;
	private float mPrefixPickFingerX;
	private float mPrefixPickFingerY;
	private final Rect mPrefixPickBox = new Rect();
	private final Path mPrefixPickClip = new Path();
	private final Paint mPrefixPickLoupeEdge = new Paint();
	private Runnable mPrefixPickLongPress = null;
	private Runnable mPrefixPickEdge = null;
	private StyleGrabberOverlay mStyleGrabber;
	private StyleLineModel[] mStyleGrabberModels;
	private int mStyleGrabberBytes = -1;
	private int mStyleGrabberLineCount = -1;

	private StyleLineModel[] styleGrabberModels() {
		if (mBuffer == null) {
			return new StyleLineModel[0];
		}
		int bytes = mBuffer.getTotalBytes();
		int lines = mBuffer.getLines() == null ? 0 : mBuffer.getLines().size();
		if (mStyleGrabberModels != null && bytes == mStyleGrabberBytes
				&& lines == mStyleGrabberLineCount) {
			return mStyleGrabberModels;
		}
		mStyleGrabberModels = StyleLineModel.buildTree(mBuffer);
		mStyleGrabberBytes = bytes;
		mStyleGrabberLineCount = lines;
		return mStyleGrabberModels;
	}

	/**
	 * One trigger carrying a TapAction: what to look for, what to send, and how
	 * to mark it. The pattern is matched here, while drawing, because the mark
	 * cannot cross the binder — see {@code TapAction}.
	 */
	public static final class TapRule {
		public final java.util.regex.Pattern pattern;
		/** One entry sends straight away; more than one opens a menu. */
		public final String[] commands;
		/** With several commands, whether a tap sends the first one. */
		public final boolean tapSendsFirst;
		public final boolean underline;
		public final boolean bold;
		public final boolean frame;
		/** 0 = the whole match is tappable, 1-9 = that capture group. */
		public final int group;

		public TapRule(java.util.regex.Pattern pattern, String[] commands,
				boolean tapSendsFirst, boolean underline,
				boolean bold, boolean frame, int group) {
			this.pattern = pattern;
			this.commands = commands != null && commands.length > 0
					? commands : new String[] { "look $word" };
			this.tapSendsFirst = tapSendsFirst;
			this.underline = underline;
			this.bold = bold;
			this.frame = frame;
			this.group = group;
		}
	}

	/**
	 * One match on the line being drawn: the columns it covers and the commands
	 * a tap on it sends, {@code $word} and the groups already filled in.
	 *
	 * <p>Matching happens once per line, not once per coloured run, so a match
	 * that crosses a colour change still counts — the trigger that made the rule
	 * sees the whole line too, and the two disagreeing was visible as "the
	 * trigger fired but nothing lit up". The marks are still drawn run by run,
	 * each in its own colour, so a two-colour phrase stays two colours.
	 */
	private static final class TapHit {
		final int startCol;
		final int endCol;
		final String[] commands;
		final boolean tapSendsFirst;
		final boolean underline;
		final boolean bold;
		final boolean frame;

		TapHit(int startCol, int endCol, String[] commands, boolean tapSendsFirst,
				boolean underline, boolean bold, boolean frame) {
			this.startCol = startCol;
			this.endCol = endCol;
			this.commands = commands;
			this.tapSendsFirst = tapSendsFirst;
			this.underline = underline;
			this.bold = bold;
			this.frame = frame;
		}
	}

	/** Shared empty result, so a line with no hits costs no allocation. */
	private static final ArrayList<TapHit> NO_TAP_HITS = new ArrayList<TapHit>();

	/** Hits on the line currently being drawn, in line columns. */
	private ArrayList<TapHit> mLineTapHits = NO_TAP_HITS;

	/**
	 * What was found on one line and what it was found from.
	 *
	 * <p>Generation, character count and unit count are the whole invalidation
	 * test. Text arriving mid-line does not mutate a line: a chunk that carries
	 * on an unfinished line builds a <em>new</em> Line object from the old one's
	 * data, so it is a different key and misses the cache on its own. What is
	 * left to catch is a line rewritten in place — a replace responder — and
	 * that changes the character count, or the unit count when the replacement
	 * happens to be the same length.
	 *
	 * <p>Rewrapping calls updateData and only adds or removes Break units, which
	 * this does not match against and which do not count as characters, so the
	 * hits stay right across a rotation.
	 */
	private static final class CachedTapHits {
		final int generation;
		final int charcount;
		final int units;
		final ArrayList<TapHit> hits;

		CachedTapHits(int generation, int charcount, int units, ArrayList<TapHit> hits) {
			this.generation = generation;
			this.charcount = charcount;
			this.units = units;
			this.hits = hits;
		}
	}

	/**
	 * Tap hits already worked out, per line.
	 *
	 * <p>Weak on purpose: the key is a line of the buffer, and lines are dropped
	 * from the buffer as it scrolls past its limit. A strong map would hold
	 * every line ever drawn alive for the life of the activity.
	 *
	 * <p>{@code TextTree.Line} does not override {@code equals}/{@code hashCode},
	 * so this is identity-keyed, which is what is wanted: two different lines
	 * with the same text are still two entries.
	 */
	private final java.util.WeakHashMap<TextTree.Line, CachedTapHits> mTapHitCache =
			new java.util.WeakHashMap<TextTree.Line, CachedTapHits>();

	/** Bumped by {@link #setTapRules}; every cached line is stale at once. */
	private int mTapRulesGeneration;

	private java.util.List<TapRule> mTapRules = new ArrayList<TapRule>();

	/** Replaces the rule set; called when triggers are loaded or edited. */
	public void setTapRules(final java.util.List<TapRule> rules) {
		mTapRules = rules != null ? rules : new ArrayList<TapRule>();
		mTapRulesGeneration++;
		mTapHitCache.clear();
		mLineTapHits = NO_TAP_HITS;
		this.invalidate();
	}

	/**
	 * Mark every trigger-matched run in this text unit and remember where it was
	 * drawn, so a tap can find it. Runs inside onDraw, so it does nothing at all
	 * — no matcher, no allocation — for a world with no tap triggers.
	 */
	private void markTappableWords(final Canvas c, final TextTree.Text text,
			final float x, final float y, final Paint p, final boolean scrollingGesture,
			final int unitStartCol) {
		markTappableWords(c, text, x, y, p, scrollingGesture, unitStartCol, null);
	}

	private void markTappableWords(final Canvas c, final TextTree.Text text,
			final float x, final float y, final Paint p, final boolean scrollingGesture,
			final int unitStartCol, final String slice) {
		if (scrollingGesture || text == null || mLineTapHits.isEmpty()) {
			return;
		}
		String s = slice != null ? slice : text.getString();
		if (s == null || s.length() == 0) {
			return;
		}
		final int unitEndCol = unitStartCol + s.length();
		for (int i = 0; i < mLineTapHits.size(); i++) {
			TapHit hit = mLineTapHits.get(i);
			// The part of this match that falls inside this coloured run. A
			// match spanning two runs is drawn as two pieces and leaves two hit
			// boxes, both carrying the same commands, so a tap on either half
			// does the same thing.
			int from = Math.max(hit.startCol, unitStartCol);
			int to = Math.min(hit.endCol, unitEndCol);
			if (from >= to) {
				continue;
			}
			drawTapHit(c, x, y, p, s, from - unitStartCol, to - unitStartCol,
					scrollingGesture, hit.commands, hit.tapSendsFirst,
					hit.underline, hit.bold, hit.frame);
		}
	}

	/**
	 * Find every tappable match on one line, before its runs are drawn.
	 *
	 * <p>Costs nothing at all when no trigger carries a tap action: the rule
	 * list is empty and this returns before touching the line.
	 */
	private void findTapHitsForLine(final TextTree.Line line) {
		mLineTapHits = NO_TAP_HITS;
		if (mTapRules.isEmpty() || line == null) {
			return;
		}
		// The player's own regexes, matched against every line on screen. Doing
		// that once per frame is what a fling costs: sixty passes a second over
		// the same forty unchanged lines. The line is the unit of work, so the
		// answer is remembered per line and the fling reads it back.
		java.util.LinkedList<TextTree.Unit> data = line.getData();
		final int units = data != null ? data.size() : 0;
		CachedTapHits cached = mTapHitCache.get(line);
		if (cached != null && cached.generation == mTapRulesGeneration
				&& cached.charcount == line.charcount && cached.units == units) {
			mLineTapHits = cached.hits;
			return;
		}
		ArrayList<TapHit> found = computeTapHitsForLine(line);
		mTapHitCache.put(line,
				new CachedTapHits(mTapRulesGeneration, line.charcount, units, found));
		mLineTapHits = found;
	}

	/**
	 * The matching itself. Returns the shared empty list when nothing matched,
	 * which is the usual answer, so most lines cost no allocation at all.
	 */
	private ArrayList<TapHit> computeTapHitsForLine(final TextTree.Line line) {
		ArrayList<TapHit> out = null;
		StringBuilder plain = mLineTextScratch;
		plain.setLength(0);
		// Line.getIterator() hands out the line's ONE shared iterator, not a new
		// one: walking that here left it at the end and the drawing loop, which
		// asks for the same object straight afterwards, drew no units at all —
		// a connected session with an empty screen. Walk the list itself.
		java.util.LinkedList<TextTree.Unit> units = line.getData();
		if (units == null) {
			return NO_TAP_HITS;
		}
		// A fresh iterator, not get(i): this is a LinkedList and indexed access
		// would walk it again for every unit.
		for (TextTree.Unit unit : units) {
			if (unit instanceof TextTree.Text) {
				String piece = ((TextTree.Text) unit).getString();
				if (piece != null) {
					plain.append(piece);
				}
			}
		}
		if (plain.length() == 0) {
			return NO_TAP_HITS;
		}
		// Matcher takes a CharSequence, so the builder is matched as it stands:
		// this runs per line per frame and a String copy of every line on screen
		// is not something onDraw should be doing.
		CharSequence s = plain;
		for (int r = 0; r < mTapRules.size(); r++) {
			TapRule rule = mTapRules.get(r);
			if (rule.pattern == null) {
				continue;
			}
			java.util.regex.Matcher m = rule.pattern.matcher(s);
			int hits = 0;
			while (m.find()) {
				if (m.end() == m.start()) {
					break;
				}
				// The pattern is whatever the player typed, and this runs for
				// every line on screen. One that matches almost anything (".",
				// "\\s*") would otherwise put a box, a Rect and a String[] on
				// every character of every line. Marking the first few is still
				// a usable answer.
				if (++hits > MAX_TAP_HITS_PER_LINE) {
					break;
				}
				int start = m.start();
				int end = m.end();
				if (rule.group > 0 && rule.group <= m.groupCount()
						&& m.start(rule.group) >= 0) {
					// Only the chosen group lights up; the rest of the match was
					// there to recognise the line.
					start = m.start(rule.group);
					end = m.end(rule.group);
					if (start >= end) {
						continue;
					}
				}
				String tapped = s.subSequence(start, end).toString();
				String[] filled = new String[rule.commands.length];
				for (int i = 0; i < filled.length; i++) {
					filled[i] = fillTapCommand(rule.commands[i], tapped, m);
				}
				if (out == null) {
					out = new ArrayList<TapHit>(4);
				}
				out.add(new TapHit(start, end, filled, rule.tapSendsFirst,
						rule.underline, rule.bold, rule.frame));
			}
		}
		return out != null ? out : NO_TAP_HITS;
	}

	/** Scratch for {@link #findTapHitsForLine}; onDraw allocates nothing new. */
	private final StringBuilder mLineTextScratch = new StringBuilder();

	/**
	 * Fill a command in: {@code $word} is the text that will be tappable,
	 * {@code $0} the whole match, {@code $1}…{@code $9} its capture groups. A
	 * group the pattern does not have becomes empty rather than staying as the
	 * literal {@code $7} — the game should not be sent a dollar sign because a
	 * bracket was removed from the pattern.
	 */
	static String fillTapCommand(final String command, final String tapped,
			final java.util.regex.Matcher m) {
		if (command == null || command.indexOf('$') < 0) {
			return command != null ? command : "";
		}
		com.resurrection.blowtorch2.lib.responder.GameText.Filler out =
				new com.resurrection.blowtorch2.lib.responder.GameText.Filler(false);
		for (int i = 0; i < command.length(); i++) {
			char ch = command.charAt(i);
			if (ch != '$' || i + 1 >= command.length()) {
				out.template(ch);
				continue;
			}
			if (command.startsWith("$word", i)) {
				out.value(tapped);
				i += "$word".length() - 1;
				continue;
			}
			char next = command.charAt(i + 1);
			if (next >= '0' && next <= '9') {
				int g = next - '0';
				String value = null;
				if (g == 0) {
					value = m.group();
				} else if (g <= m.groupCount()) {
					value = m.group(g);
				}
				out.value(value);
				i++;
				continue;
			}
			out.template(ch);
		}
		return out.toString();
	}

	/** Mark one run of characters as tappable and remember where it was drawn. */
	private void drawTapHit(final Canvas c, final float x, final float y, final Paint p,
			final String source, final int start, final int end, final boolean scrollingGesture,
			final String[] commands, final boolean tapSendsFirst,
			final boolean underline, final boolean bold,
			final boolean frame) {
		float left = x + cellWidthPrefix(source, start);
		float right = left + cellWidthSpan(source, start, end);
		float bottom = cellBottom(y);
		float top = cellTop(y);

		if (frame) {
			// Subtle box so the word reads as something you can press.
			mTapUnderlinePaint.setStyle(Paint.Style.STROKE);
			mTapUnderlinePaint.setStrokeWidth(Math.max(1f, mDensity));
			mTapUnderlinePaint.setColor(p.getColor());
			mTapUnderlinePaint.setAlpha(110);
			float inset = mDensity;
			c.drawRect(left - inset, top + inset, right + inset, bottom - inset,
					mTapUnderlinePaint);
			mTapUnderlinePaint.setStyle(Paint.Style.FILL);
		}
		if (underline) {
			mTapUnderlinePaint.setColor(p.getColor());
			mTapUnderlinePaint.setAlpha(150);
			c.drawRect(left, bottom - Math.max(2f, mDensity * 1.5f), right, bottom - 1f,
					mTapUnderlinePaint);
		}
		if (bold) {
			// Redraw over the glyphs already on the canvas. Same grid routine as
			// the original draw, so a bold face cannot widen the word and push
			// the rest of the line out of its cells. The colour is the one the
			// text already has — colouring a word is a colour trigger's job.
			mTapTextPaint.setTextSize(p.getTextSize());
			mTapTextPaint.setAntiAlias(true);
			mTapTextPaint.setColor(p.getColor());
			mTapTextPaint.setTypeface(bold ? Typeface.create(mPrefFont, Typeface.BOLD) : mPrefFont);
			applyTerminalFontFeatures(mTapTextPaint);
			mTapTextPaint.setFakeBoldText(bold);
			drawTextOnGrid(c, source.substring(start, end), left, y, mTapTextPaint);
		}

		Rect r = new Rect();
		r.left = (int) left;
		r.right = (int) right;
		r.top = (int) top;
		r.bottom = (int) bottom;
		int heightDips = (int) ((r.bottom - r.top) / mDensity);
		if (heightDips < mLinkBoxHeightMinimum) {
			int extra = (int) (((mLinkBoxHeightMinimum - heightDips) / 2) * mDensity);
			if (extra > 0) {
				r.top -= extra;
				r.bottom += extra;
			}
		}
		if (!scrollingGesture) {
			// LinkBox's constructor drops its first argument (the assignment is
			// commented out) and links fill the data in later via setData. That
			// is why $word came out empty before: getData() was null.
			LinkBox box = new LinkBox(commands[0], r);
			box.setData(commands[0]);
			box.setLabel(source.substring(start, end));
			tapBoxes.add(box);
			tapCommands.add(new TapTarget(commands, tapSendsFirst));
		}
	}

	/**
	 * Ask which command the player meant, anchored on the word that was hit.
	 *
	 * @param cmds the finished commands, {@code $word} already filled in.
	 * @param box where the word was, in the same space the boxes are built in.
	 */
	private void openTapWordMenu(final String[] cmds, final Rect box) {
		if (cmds == null || cmds.length == 0 || box == null) {
			return;
		}
		mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
				MainWindow.MESSAGE_TAPWORDMENU, box.centerX(), box.top, cmds));
	}

	/** Menu, loupe or .pick hold — not a scroll, so tappable paint stays. */
	private boolean tapHoldPaint() {
		return mTapLongPress != null || mTapLongPressFired || mLoupeActive
				|| mPrefixPickFinger;
	}

	/**
	 * Start the clock on a hold, when there is something for a hold to do.
	 *
	 * <p>A word with several commands still opens the command menu. Several
	 * different words near the finger — on the same line, or stacked in the
	 * same column — open a loupe instead. A lone one-command word does not
	 * arm a timer.
	 *
	 * <p>The commands and the anchor are taken <b>now</b>, not looked up when the
	 * hold expires. The boxes are rebuilt on every draw and the game keeps
	 * writing while a finger rests on the screen, so by then the same index can
	 * be a different word — the menu would offer commands for something the
	 * player never touched.
	 */
	private void scheduleTapLongPress() {
		cancelTapLongPress();
		mTapLongPressFired = false;
		if (start_x == null || mStartY == null) {
			return;
		}
		final ArrayList<TapLoupe.Target> merged = buildLoupeTargets();
		final int fx = start_x.intValue();
		final int fy = mStartY.intValue();
		final int radius = TapLoupe.radiusPx(mPrefLineSize, mDensity);
		final TapLoupe.Query q = TapLoupe.query(merged, fx, fy, radius,
				Math.max(1, mPrefLineSize));
		if (q.kind == TapLoupe.Kind.NONE || q.selected == null) {
			return;
		}
		mTapLongPress = new Runnable() {
			public void run() {
				mTapLongPress = null;
				mTapLongPressFired = true;
				if (q.kind == TapLoupe.Kind.MENU) {
					Rect box = new Rect(q.selected.left, q.selected.top,
							q.selected.right, q.selected.bottom);
					openTapWordMenu(q.selected.commands, box);
				} else {
					mLoupeMerged = merged;
					mLoupeSelected = q.selected;
					mLoupeFingerX = fx;
					mLoupeFingerY = fy;
					mLoupeActive = true;
					invalidate();
				}
			}
		};
		postDelayed(mTapLongPress, android.view.ViewConfiguration.getLongPressTimeout());
	}

	/** The gesture turned into something else, or ended. Drop the pending hold. */
	private void cancelTapLongPress() {
		if (mTapLongPress != null) {
			removeCallbacks(mTapLongPress);
			mTapLongPress = null;
		}
	}

	private ArrayList<TapLoupe.Target> buildLoupeTargets() {
		ArrayList<TapLoupe.Target> raw = new ArrayList<TapLoupe.Target>();
		int n = Math.min(tapBoxes.size(), tapCommands.size());
		for (int i = 0; i < n; i++) {
			LinkBox box = tapBoxes.get(i);
			TapTarget t = tapCommands.get(i);
			if (box == null || box.getBox() == null || t == null
					|| t.commands == null || t.commands.length == 0) {
				continue;
			}
			Rect r = box.getBox();
			String label = box.getLabel();
			if (label == null || label.length() == 0) {
				label = t.commands[0];
			}
			raw.add(new TapLoupe.Target(r.left, r.top, r.right, r.bottom, label,
					t.commands, t.tapSendsFirst, false));
		}
		for (int i = 0; i < linkBoxes.size(); i++) {
			LinkBox box = linkBoxes.get(i);
			if (box == null || box.getBox() == null || box.getData() == null
					|| box.getData().length() == 0) {
				continue;
			}
			Rect r = box.getBox();
			String label = box.getLabel();
			if (label == null || label.length() == 0) {
				label = box.getData();
			}
			raw.add(new TapLoupe.Target(r.left, r.top, r.right, r.bottom, label,
					new String[] { box.getData() }, true, true));
		}
		return new ArrayList<TapLoupe.Target>(
				TapLoupe.merge(raw, Math.max(1, mPrefLineSize)));
	}

	private void fireLoupeSelection() {
		TapLoupe.Target t = mLoupeSelected;
		if (t == null || t.commands == null || t.commands.length == 0) {
			return;
		}
		if (t.launchHref) {
			Rect box = new Rect(t.left, t.top, t.right, t.bottom);
			int cx = (box.left + box.right) / 2;
			mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
					MainWindow.MESSAGE_LAUNCHURL, cx, box.top, t.commands[0]));
			return;
		}
		if (TapLoupe.pickOpensMenu(t)) {
			openTapWordMenu(t.commands, new Rect(t.left, t.top, t.right, t.bottom));
			return;
		}
		mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(
				MainWindow.MESSAGE_TAPWORDCOMMAND, t.commands[0]));
	}

	private void dismissLoupe() {
		if (!mLoupeActive && mLoupeMerged == null) {
			return;
		}
		mLoupeActive = false;
		mLoupeMerged = null;
		mLoupeSelected = null;
		invalidate();
	}

	private void drawLoupe(final Canvas c) {
		if (!mLoupeActive || mLoupeSelected == null) {
			return;
		}
		TapLoupe.Target t = mLoupeSelected;
		c.drawRect(t.left, t.top, t.right, t.bottom, mLoupeHighlightPaint);
		String label = t.label;
		if (label == null || label.length() == 0) {
			label = t.commands.length > 0 ? t.commands[0] : "";
		}
		float textSize = Math.max(mPrefLineSize * 1.6f, 18f * mDensity);
		mLoupeTextPaint.setTextSize(textSize);
		mLoupeTextPaint.setTypeface(mPrefFont);
		applyTerminalFontFeatures(mLoupeTextPaint);
		float pad = 8f * mDensity;
		float tw = mLoupeTextPaint.measureText(label);
		float panelW = tw + pad * 2f;
		float panelH = textSize + pad * 2f;
		float px = mLoupeFingerX + 36f * mDensity;
		float py = mLoupeFingerY - panelH - 16f * mDensity;
		if (px + panelW > mWidth) {
			px = mLoupeFingerX - panelW - 36f * mDensity;
		}
		if (px < 0) {
			px = pad;
		}
		if (py < 0) {
			py = mLoupeFingerY + 16f * mDensity;
		}
		mLoupePanelRect.set(px, py, px + panelW, py + panelH);
		c.drawRoundRect(mLoupePanelRect, 8f * mDensity, 8f * mDensity, mLoupePanelPaint);
		c.drawText(label, px + pad, py + pad - mLoupeTextPaint.ascent(), mLoupeTextPaint);
	}

	/** Canvas column under a screen X, including sideways pan. */
	private int touchXToColumn(final float x) {
		if (mOneCharWidth <= 0) {
			return 0;
		}
		int column = (int) Math.floor((x + mScrollX) / (float) mOneCharWidth);
		return column < 0 ? 0 : column;
	}

	private int touchXToColumn(final float x, final float y) {
		if (avoidButtonsActive() && mOneCharWidth > 0 && mAvoidHitSpans.size() > 0) {
			for (int i = 0; i < mAvoidHitSpans.size(); i++) {
				AvoidHitSpan s = mAvoidHitSpans.get(i);
				if (y < s.viewTop || y >= s.viewBottom) {
					continue;
				}
				if (s.runs == null || s.runs.length == 0) {
					return touchXToColumn(x);
				}
				int destCol;
				if (spanUsesGapClip(s)) {
					destCol = gapDestCol(s, x);
				} else if (x >= s.blobRight) {
					destCol = ButtonTextFlow.rightPocketDestCol(x, s.holeCol1, s.blobLeft,
							s.blobRight, mOneCharWidth, mScrollX);
				} else {
					destCol = ButtonTextFlow.leftPocketDestCol(x, s.sliceFrom, s.blobLeft,
							s.blobRight, mOneCharWidth, mScrollX);
				}
				if (destCol < 0) {
					destCol = 0;
				}
				return mapAvoidDestColToSrc(s, destCol);
			}
		}
		return touchXToColumn(x);
	}

	private boolean spanUsesGapClip(final AvoidHitSpan s) {
		if (s.runs == null) {
			return false;
		}
		for (int j = 0; j < s.runs.length; j++) {
			ButtonTextFlow.Run r = s.runs[j];
			if (r.visualRow == s.visualRow && r.clipRight >= 0) {
				return true;
			}
		}
		return false;
	}

	private int gapDestCol(final AvoidHitSpan s, final float x) {
		ButtonTextFlow.Run hit = null;
		int best = Integer.MAX_VALUE;
		for (int j = 0; j < s.runs.length; j++) {
			ButtonTextFlow.Run r = s.runs[j];
			if (r.visualRow != s.visualRow || r.clipRight < 0) {
				continue;
			}
			if (x >= r.clipLeft && x < r.clipRight) {
				hit = r;
				break;
			}
			int dist = x < r.clipLeft ? (int) (r.clipLeft - x) : (int) (x - r.clipRight);
			if (dist < best) {
				best = dist;
				hit = r;
			}
		}
		if (hit == null) {
			return touchXToColumn(x);
		}
		if (hit.rightPocket) {
			return ButtonTextFlow.rightPocketDestCol(x, hit.holeCol1, hit.anchorLeft,
					hit.anchorRight, mOneCharWidth, mScrollX);
		}
		return ButtonTextFlow.panDestCol(x, s.sliceFrom, mOneCharWidth, mScrollX);
	}

	private int mapAvoidDestColToSrc(final AvoidHitSpan s, final int destCol) {
		int mapped = nearestAvoidSrc(s, destCol, true);
		if (mapped >= 0) {
			return mapped;
		}
		mapped = nearestAvoidSrc(s, destCol, false);
		if (mapped >= 0) {
			return mapped;
		}
		return s.sliceFrom + destCol;
	}

	private int nearestAvoidSrc(final AvoidHitSpan s, final int destCol,
			final boolean thisVisualRowOnly) {
		ButtonTextFlow.Run nearest = null;
		int nearestDist = Integer.MAX_VALUE;
		int exact = -1;
		for (int j = 0; j < s.runs.length; j++) {
			ButtonTextFlow.Run r = s.runs[j];
			if (thisVisualRowOnly && r.visualRow != s.visualRow) {
				continue;
			}
			int width = r.srcEnd - r.srcStart;
			if (width <= 0) {
				continue;
			}
			int left = r.destCol;
			int right = r.destCol + width;
			if (destCol >= left && destCol < right) {
				exact = s.sliceFrom + r.srcStart + (destCol - r.destCol);
				if (thisVisualRowOnly) {
					return exact;
				}
			}
			int dist = destCol < left ? left - destCol : destCol - (right - 1);
			if (dist < nearestDist) {
				nearestDist = dist;
				nearest = r;
			}
		}
		if (exact >= 0 && !thisVisualRowOnly) {
			return exact;
		}
		if (nearest == null) {
			return -1;
		}
		int width = nearest.srcEnd - nearest.srcStart;
		int dc = destCol;
		if (dc < nearest.destCol) {
			dc = nearest.destCol;
		}
		if (dc >= nearest.destCol + width) {
			dc = nearest.destCol + width - 1;
		}
		return s.sliceFrom + nearest.srcStart + (dc - nearest.destCol);
	}

	private boolean avoidViewCell(final int bufferLine, final int srcCol, final float[] out) {
		if (!avoidButtonsActive() || mOneCharWidth <= 0 || out == null || out.length < 4) {
			return false;
		}
		for (int i = 0; i < mAvoidHitSpans.size(); i++) {
			AvoidHitSpan s = mAvoidHitSpans.get(i);
			if (s.bufferLine != bufferLine || s.runs == null) {
				continue;
			}
			int src = srcCol - s.sliceFrom;
			for (int j = 0; j < s.runs.length; j++) {
				ButtonTextFlow.Run r = s.runs[j];
				if (r.visualRow != s.visualRow) {
					continue;
				}
				if (src >= r.srcStart && src < r.srcEnd) {
					int dest = r.destCol + (src - r.srcStart);
					if (r.clipRight >= 0) {
						if (r.rightPocket) {
							out[0] = ButtonTextFlow.rightPocketViewX(dest, r.holeCol1,
									r.anchorLeft, r.anchorRight, mOneCharWidth, mScrollX);
						} else {
							out[0] = ButtonTextFlow.panViewX(dest, s.sliceFrom, mOneCharWidth,
									mScrollX);
						}
					} else if (dest >= s.holeCol1) {
						out[0] = ButtonTextFlow.rightPocketViewX(dest, s.holeCol1, s.blobLeft,
								s.blobRight, mOneCharWidth, mScrollX);
					} else {
						out[0] = ButtonTextFlow.leftPocketViewX(dest, s.sliceFrom, s.blobLeft,
								s.blobRight, mOneCharWidth, mScrollX);
					}
					out[1] = s.viewBaseline;
					out[2] = s.viewTop;
					out[3] = s.viewBottom;
					return true;
				}
			}
		}
		return false;
	}

	/** Widest the canvas gets, in pixels. */
	private float canvasWidthPx() {
		return mWrapColumns > 0 ? mWrapColumns * (float) mOneCharWidth : 0f;
	}

	/**
	 * Furthest left the canvas can be pushed. Zero when the canvas is no wider
	 * than the window — which is the factor-1.0 default, so the sideways gesture
	 * is inert for anyone who leaves the option alone.
	 */
	private float maxScrollX() {
		float over = canvasWidthPx() - mWidth;
		return over > 0f ? over : 0f;
	}

	private void clampScrollX() {
		float max = maxScrollX();
		if (mScrollX > max) {
			mScrollX = max;
		}
		if (mScrollX < 0f) {
			mScrollX = 0f;
		}
	}

	/** Move the canvas sideways by {@code dx} pixels. True if it actually moved. */
	public boolean scrollHorizontallyBy(final float dx) {
		float before = mScrollX;
		mScrollX = mScrollX + dx;
		clampScrollX();
		if (mScrollX != before) {
			mLineTileWrap = true;
			// The copy widget is anchored to a column, so it has to travel with
			// the canvas rather than stay where it was opened.
			if (theSelection != null && selectedSelector != null) {
				moveWidgetToSelector(selectedSelector);
			}
			this.invalidate();
			return true;
		}
		return false;
	}

	public void setCanvasWidthFactor(final float factor) {
		float f = factor;
		if (f < 1.0f) {
			f = 1.0f;
		}
		if (f > 2.0f) {
			f = 2.0f;
		}
		if (f == mCanvasWidthFactor) {
			return;
		}
		mCanvasWidthFactor = f;
		mScrollX = 0f;
		calculateCharacterFeatures(mWidth, mHeight);
		this.invalidate();
	}

	public float getCanvasWidthFactor() {
		return mCanvasWidthFactor;
	}

	boolean automaticBreaks = true;
	public void setLineBreaks(Integer i) {
		if (mSharedBufferFollower) {
			// Same TextTree as the primary: wrap stays the primary's columns.
			invalidateLineTiles();
			this.invalidate();
			return;
		}
		if(i == 0) {
			if(mWrapColumns != 0) {
				mBuffer.setLineBreakAt(mWrapColumns);
			} else {
				mBuffer.setLineBreakAt(80);
			}
			automaticBreaks = true;
		} else {
			mBuffer.setLineBreakAt(i);
			automaticBreaks = false;
		}
		invalidateLineTiles();
		this.invalidate();
		kickBufferFollower();
	}
	
	public void setWordWrap(boolean pIn ) {
		if (!mSharedBufferFollower) {
			mBuffer.setWordWrap(pIn);
		}
		jumpToZero();
		invalidateLineTiles();
		this.invalidate();
		kickBufferFollower();
	}
	
	public void setLinkMode(LINK_MODE mode) {
		this.mLinkMode = mode;
	}
	
	public void setLinkColor(int linkColor) {
		// Old default navy (0xFF3333AA) is unreadable on black MUD backgrounds.
		if ((linkColor & 0x00FFFFFF) == 0x003333AA) {
			linkColor = HyperSettings.DEFAULT_HYPERLINK_COLOR;
		}
		this.mLinkHighlightColor = linkColor;
	}

	public void setBuffer(TextTree buffer) {
		boolean linkify = mBuffer != null && mBuffer.isLinkify();
		final boolean wide = wideAmbiguous();
		this.mBuffer = buffer;
		if (this.mBuffer != null) {
			this.mBuffer.setLinkify(linkify);
			// Service-side trees arrive with the default finder; re-apply this
			// window's bare/extras so Options stick after MainWindow.initWindow
			// (and Extra text) adopt the shared buffer.
			if (!mSharedBufferFollower) {
				applyUrlLinkSettingsFrom(mSettings);
				this.mBuffer.setDimRepeatedWindow(mDimRepeatedWindow);
				this.mBuffer.setDimRepeatedLines(mDimRepeatedLines);
				this.mBuffer.setOsc8Links(mOsc8Links);
				this.mBuffer.setWideAmbiguous(wide);
			}
		}
		// Pointer swap only — without a draw kick, a window that already laid
		// out against the empty constructor tree can stay blank after adopting
		// a full service-side buffer (UI process restart onto a live connection).
		drawingIterator = null;
		invalidateLineTiles();
		invalidate();
	}

	/** Secondary {@code .split} pane: same buffer, own scroll; do not rewrap. */
	public void setSharedBufferFollower(boolean follower) {
		mSharedBufferFollower = follower;
	}

	public boolean isSharedBufferFollower() {
		return mSharedBufferFollower;
	}

	/** Primary pane points at the secondary so buffer mutations redraw both. */
	public void setBufferFollower(Window follower) {
		mBufferFollower = follower;
	}

	public Window getBufferFollower() {
		return mBufferFollower;
	}

	/** Redraw after the shared TextTree changed (content or wrap). Not for scroll. */
	public void redrawFromSharedBuffer() {
		drawingIterator = null;
		invalidateLineTiles();
		invalidate();
	}

	private void kickBufferFollower() {
		if (mBufferFollower != null) {
			mBufferFollower.redrawFromSharedBuffer();
		}
	}
	
	public void clearAllText() {
			warnIfNotUiThread("clearAllText");
			mBuffer.empty();
			invalidateLineTiles();
			kickBufferFollower();
	}
	
	public void addBytes(byte[] obj,boolean jumpToEnd) {
			addBytesImpl(obj,jumpToEnd);
	}
	
	public void addText(String str,boolean jumpToEnd) {
		try {
			addBytesImpl(str.getBytes(mBuffer.getEncoding()),jumpToEnd);
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
		}
		
	}
	
	private void addBytesImpl(byte[] obj,boolean jumpToEnd) {
		warnIfNotUiThread("addBytes");
		if(obj.length == 0) return;
		
			if(mBufferText) {
				//synchronized(synch) {
					mHoldBuffer.addBytesImplSimple(obj);
				//}
				return;
			}
			invalidateLineTiles();
			
			int oldbrokencount = mBuffer.getBrokenLineCount();
			double old_max = mBuffer.getBrokenLineCount() * mPrefLineSize;
			//synchronized(synch) {
			int linesadded = 0;
			try {
				linesadded = mBuffer.addBytesImpl(obj);
			} catch (UnsupportedEncodingException e) {
				e.printStackTrace();
			}
			int tmpcount = mBuffer.getBrokenLineCount();
			drawingIterator = null;
			
			if(jumpToEnd) {
				mScrollback = SCROLL_MIN;
				//mHandler.sendEmptyMessage(MSG_CLEAR_NEW_TEXT_INDICATOR);
			} else {
				if(mBuffer.getBrokenLineCount() <= mCalculatedLinesInWindow) {
					mScrollback = SCROLL_MIN;
				} else {
					if(mScrollback > SCROLL_MIN + mPrefLineSize ) {
						//scrollback = oldposition * (the_tree.getBrokenLineCount()*PREF_LINESIZE);
						double new_max = mBuffer.getBrokenLineCount()*mPrefLineSize;
						int lines = (int) ((new_max - old_max)/mPrefLineSize);
						
						mScrollback += linesadded*mPrefLineSize;
						//Log.e("BYTE",mName+"REPORT: old_max="+old_max+" new_max="+new_max+" delta="+(new_max-old_max)+" scrollback="+scrollback + " lines="+lines + " oldbroken="+oldbrokencount+ "newbroken="+the_tree.getBrokenLineCount());
						
					} else {
						mScrollback = SCROLL_MIN;
					}
				
				}
			}
			mBuffer.prune();
			tmpcount = mBuffer.getBrokenLineCount();
			drawingIterator = null;
			kickBufferFollower();
			if (mFingerDown || Math.abs(mFlingVelocity) > FLING_STOP_VELOCITY) {
				postInvalidateOnAnimation();
			} else {
				this.invalidate();
			}
	}
	
	
	
	private Colorizer.COLOR_TYPE updateColorRegisters(Integer i) {
		if(i == null) return Colorizer.COLOR_TYPE.NOT_A_COLOR;

		// Truecolor: ESC[38;2;R;G;Bm / ESC[48;2;R;G;Bm (chafa portraits, modern terminals)
		if (mTrueColorCollect) {
			int component = i.intValue();
			if (component < 0) {
				component = 0;
			} else if (component > 255) {
				component = 255;
			}
			mTrueColorRGB[mTrueColorCount++] = component;
			if (mTrueColorCount >= 3) {
				int packed = (mTrueColorRGB[0] << 16) | (mTrueColorRGB[1] << 8) | mTrueColorRGB[2];
				if (mTrueColorIsFG) {
					mSelectedColor = Integer.valueOf(packed);
					mTrueColorFG = true;
					mXterm256FG = false;
				} else {
					mSelectedBackground = Integer.valueOf(packed);
					mTrueColorBG = true;
					mXterm256BG = false;
				}
				mTrueColorCollect = false;
				mTrueColorCount = 0;
			}
			return null;
		}
		
		if(mXterm256Color) {
			if(mXterm256FGStart) {
				mSelectedColor = i;
				mXterm256FGStart = false;
				mXterm256Color = false;
				mXterm256FG = true;
				mTrueColorFG = false;
			} else if(mXterm256BGStart) {
				mSelectedBackground = i;
				mXterm256BGStart = false;
				mXterm256Color = false;
				mXterm256BG = true;
				mTrueColorBG = false;
			}
			
			return null;
		}
		
		Colorizer.COLOR_TYPE type = Colorizer.getColorType(i);
		switch(type) {
		case FOREGROUND:
			mSelectedColor = i;
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			mXterm256FG = false;
			mTrueColorFG = false;
			mTrueColorCollect = false;
			break;
		case BACKGROUND:
			mSelectedBackground = i;
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			mXterm256BG = false;
			mTrueColorBG = false;
			mTrueColorCollect = false;
			break;
		case ZERO_CODE:
			mSelectedBright = 0;
			mSelectedColor = 37;
			mSelectedBackground = 40;
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			mXterm256FG = false;
			mXterm256BG = false;
			mTrueColorFG = false;
			mTrueColorBG = false;
			mTrueColorCollect = false;
			mTrueColorCount = 0;
			mSgr.clear();
			break;
		case BRIGHT_CODE:
			mSelectedBright = 1;
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			break;
		case NORMAL_INTENSITY:
			// SGR 22: neither bold nor faint. Must clear leftover SGR 1 or
			// default grey (#BBBBBB) paints as bright white (#FFFFFF).
			mSelectedBright = 0;
			mSgr.clearFaint();
			mSgr.clearWeight();
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			break;
		case DIM_CODE:
			// After 38/48, "2" starts truecolor (not classic DIM).
			if (mXterm256FGStart || mXterm256BGStart) {
				mTrueColorCollect = true;
				mTrueColorIsFG = mXterm256FGStart;
				mTrueColorCount = 0;
				mXterm256FGStart = false;
				mXterm256BGStart = false;
				mXterm256Color = false;
			} else {
				mSgr.setFaint(true);
			}
			break;
		case SGR_STYLE:
			mSgr.apply(i.intValue());
			break;
		case DEFAULT_FOREGROUND:
			mSelectedColor = 37;
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			mXterm256FG = false;
			mTrueColorFG = false;
			break;
		case DEFAULT_BACKGROUND:
			mSelectedBackground = 40;
			mXterm256FGStart = false;
			mXterm256BGStart = false;
			mXterm256Color = false;
			mXterm256BG = false;
			mTrueColorBG = false;
			break;
		case XTERM_256_FG_START:
			mXterm256FGStart = true;
			mTrueColorCollect = false;
			break;
		case XTERM_256_BG_START:
			mXterm256BGStart = true;
			mTrueColorCollect = false;
			break;
		case XTERM_256_FIVE:
			if(mXterm256BGStart || mXterm256FGStart) {
				mXterm256Color = true;
			} else {
				mSgr.setBlink(true);
			}
			break;
		default:
			return Colorizer.COLOR_TYPE.NOT_A_COLOR;
		}
		
		return type;
	}

	/**
	 * Fingerprint of the ANSI registers that feed {@link #updateColorRegisters}.
	 * Mid-sequence flags (FG/BG start, truecolor collect) are reset at the top of
	 * every colour unit before its ops run, so they are not part of "before".
	 */
	private int ansiRegisterFingerprint() {
		int h = mSelectedColor != null ? mSelectedColor.intValue() : 0;
		h = 31 * h + (mSelectedBackground != null ? mSelectedBackground.intValue() : 0);
		h = 31 * h + (mSelectedBright != null ? mSelectedBright.intValue() : 0);
		h = 31 * h + (mXterm256FG ? 1 : 0) + (mXterm256BG ? 2 : 0)
				+ (mTrueColorFG ? 4 : 0) + (mTrueColorBG ? 8 : 0);
		h = 31 * h + (mLightPaper ? 16 : 0) + mLightPaperShade;
		h = 31 * h + mSgr.bits();
		h = 31 * h + (mSgr1Weight ? 32 : 0);
		return h;
	}

	/**
	 * Run one colour unit: replay its SGR ops into the registers and paint, or
	 * reuse the memo on the unit when the before-state matches. Measured 12 Aug
	 * 2026: dense combat spent ~10 ms/frame here re-parsing the same ~2500 units
	 * every fling frame; the memo makes steady scrolling revisit cached results.
	 * 6 Sep 2026: first paint of a dense dump, 1169 COLORs miss, 9–10ms; settled
	 * fling cache hits 3ms (~1100 of ~1170 change paint). Same with glyphs
	 * skipped: still 3–4ms.
	 */
	private void applyColorUnit(final TextTree.Color cu, final Paint textPaint,
			final Paint bgPaint) {
		mXterm256Color = false;
		mXterm256FGStart = false;
		mXterm256BGStart = false;
		mTrueColorCollect = false;
		mTrueColorCount = 0;

		final int beforeFp = ansiRegisterFingerprint();
		if (mColorDebugMode == 0 && cu.drawCacheValid && cu.drawCacheBeforeFp == beforeFp) {
			if (textPaint.getColor() != cu.drawCacheFg) {
				textPaint.setColor(cu.drawCacheFg);
			}
			if (bgPaint.getColor() != cu.drawCacheBg) {
				bgPaint.setColor(cu.drawCacheBg);
			}
			if (bgPaint == b) {
				mBgPaintColor = cu.drawCacheBg;
			}
			mSelectedColor = cu.drawCacheSelectedColor;
			mSelectedBackground = cu.drawCacheSelectedBackground;
			mSelectedBright = cu.drawCacheSelectedBright;
			mXterm256FG = cu.drawCacheXterm256FG;
			mXterm256BG = cu.drawCacheXterm256BG;
			mTrueColorFG = cu.drawCacheTrueColorFG;
			mTrueColorBG = cu.drawCacheTrueColorBG;
			mSgr.setBits(cu.drawCacheSgr);
			applySgrDecorations(textPaint);
			return;
		}

		final java.util.ArrayList<Integer> ops = cu.getOperations();
		if (ops != null) {
			for (int i = 0, n = ops.size(); i < n; i++) {
				updateColorRegisters(ops.get(i));
			}
		}

		if (mColorDebugMode == 2 || mColorDebugMode == 3) {
			textPaint.setColor(LightPaper.remapForeground(
					0xFF000000 | Colorizer.getColorValue(0, 37, false),
					mLightPaper, true, mLightPaperShade));
			setBgPaintColor(LightPaper.remapBackground(
					0xFF000000 | Colorizer.getColorValue(0, 40, false),
					mLightPaper, true, mLightPaperShade));
			return;
		}

		applyAnsiPaints(textPaint, bgPaint);

		cu.drawCacheBeforeFp = beforeFp;
		cu.drawCacheFg = textPaint.getColor();
		cu.drawCacheBg = bgPaint == b ? mBgPaintColor : bgPaint.getColor();
		cu.drawCacheSelectedColor = mSelectedColor;
		cu.drawCacheSelectedBackground = mSelectedBackground;
		cu.drawCacheSelectedBright = mSelectedBright;
		cu.drawCacheXterm256FG = mXterm256FG;
		cu.drawCacheXterm256BG = mXterm256BG;
		cu.drawCacheTrueColorFG = mTrueColorFG;
		cu.drawCacheTrueColorBG = mTrueColorBG;
		cu.drawCacheSgr = mSgr.bits();
		cu.drawCacheValid = true;
	}

	/** Apply current FG/BG registers to text and background paints. */
	private void applyAnsiPaints(final Paint textPaint, final Paint bgPaint) {
		final boolean defaultFg = LightPaper.isDefaultAnsiForeground(
				mSelectedColor, mXterm256FG, mTrueColorFG);
		final boolean defaultBg = LightPaper.isDefaultAnsiBackground(
				mSelectedBackground, mXterm256BG, mTrueColorBG);
		final int fgRaw;
		if (mTrueColorFG) {
			fgRaw = 0xFF000000 | (mSelectedColor.intValue() & 0xFFFFFF);
		} else {
			fgRaw = 0xFF000000 | Colorizer.getColorValue(
					mSelectedBright, mSelectedColor, mXterm256FG);
		}
		int fg = LightPaper.remapForeground(fgRaw, mLightPaper, defaultFg,
				mLightPaperShade);
		final int bgRaw = mTrueColorBG
				? (0xFF000000 | (mSelectedBackground.intValue() & 0xFFFFFF))
				: (0xFF000000 | Colorizer.getColorValue(0, mSelectedBackground, mXterm256BG));
		int bg = LightPaper.remapBackground(bgRaw, mLightPaper, defaultBg,
				mLightPaperShade);
		if (mSgr.reverse()) {
			final int swapped = fg;
			fg = bg;
			bg = swapped;
		}
		if (mSgr.faint()) {
			fg = LightPaper.dimTowardPaper(fg, SgrStyle.FAINT_DIM_PERCENT,
					mLightPaper, mLightPaperShade);
		}
		if (textPaint.getColor() != fg) {
			textPaint.setColor(fg);
		}
		if (bgPaint.getColor() != bg) {
			bgPaint.setColor(bg);
		}
		if (bgPaint == b) {
			mBgPaintColor = bg;
		}
		applySgrDecorations(textPaint);
	}

	/**
	 * Underline / strike / italic skew from {@link #mSgr}. Italic is skew, not
	 * {@link Typeface#ITALIC} — {@code ensureGridCache} keys typeface+size.
	 */
	private void applySgrDecorations(final Paint textPaint) {
		textPaint.setUnderlineText(mSgr.underline() && !mSgr.doubleUnderline());
		textPaint.setStrikeThruText(mSgr.strike());
		textPaint.setTextSkewX(mSgr.italic() ? SgrStyle.ITALIC_SKEW : 0f);
	}

	/** Bleed search found an open FG; remap it the same way {@link #applyAnsiPaints} does. */
	private void themeBleedForeground() {
		final boolean defaultFg = LightPaper.isDefaultAnsiForeground(
				mSelectedColor, mXterm256FG, mTrueColorFG);
		p.setColor(LightPaper.remapForeground(p.getColor(), mLightPaper, defaultFg,
				mLightPaperShade));
	}

	private int themedLinkColor() {
		return LightPaper.remapForeground(mLinkHighlightColor, mLightPaper, false,
				mLightPaperShade);
	}

	/** Link-mode bar behind the glyphs. Uses {@code linkColor}, so style the glyphs after. */
	private void fillLinkBackground(final Canvas c, final Rect r) {
		if (mLinkMode != LINK_MODE.BACKGROUND || linkColor == null || c == null || r == null) {
			return;
		}
		linkColor.setColor(themedLinkColor());
		c.drawRect(r.left, r.top, r.right, r.bottom, linkColor);
	}

	/** Size, face, and letter colour for one link run. */
	private void styleLinkGlyph(final Paint link, final Paint src) {
		link.setTextSize(src.getTextSize());
		link.setTypeface(src.getTypeface());
		final int selected = mSelectedColor.intValue();
		link.setColor(LinkGlyphStyle.color(mLinkMode, src.getColor(), themedLinkColor(),
				mLinkHighlightColor, selected));
		link.setUnderlineText(LinkGlyphStyle.modeUnderline(mLinkMode) || src.isUnderlineText());
		link.setStrikeThruText(src.isStrikeThruText());
		link.setTextSkewX(src.getTextSkewX());
		applyTerminalFontFeatures(link);
	}

	/** Scale resolved FG toward the paper by the player's dim strength. */
	private int dimRepeatedForeground(final int color) {
		return LightPaper.dimTowardPaper(color, mDimRepeatedStrength, mLightPaper,
				mLightPaperShade);
	}

	/**
	 * Apply {@link #mResolvedFg} to {@code paint}, dimmed when this line is a
	 * repeat. Called after colour-cache lookup so a dimmed line cannot write
	 * the scaled value into {@code Color.drawCacheFg}.
	 */
	private void applyRepeatedLineForeground(final Paint paint) {
		if (mPaintingDimLine) {
			paint.setColor(dimRepeatedForeground(mResolvedFg));
		} else if (paint.getColor() != mResolvedFg) {
			paint.setColor(mResolvedFg);
		}
	}
	
	public void setCullExtraneous(boolean pIn) {
		
		//synchronized(synch) {
			mBuffer.setCullExtraneous(pIn);
		//}
			
	}
	
	private class IteratorBundle {
		private ListIterator<TextTree.Line> i;
		private Float offset;
		private int extraLines;
		private int startLine;
		public IteratorBundle(ListIterator<TextTree.Line> pI,double pOffset,int lines,int startline) {
			setI(pI);
			setOffset((float)pOffset);
			setExtraLines(lines);
			setStartLine(startline);
		}
		public void setOffset(Float offset) {
			this.offset = offset;
		}
		public Float getOffset() {
			return offset;
		}
		public void setI(ListIterator<TextTree.Line> i) {
			this.i = i;
		}
		public ListIterator<TextTree.Line> getI() {
			return i;
		}
		public void setExtraLines(int extraLines) {
			this.extraLines = extraLines;
		}
		public int getExtraLines() {
			return extraLines;
		}
		public int getStartLine() {
			return startLine;
		}
		public void setStartLine(int startLine) {
			this.startLine = startLine;
		}
		
	}
	ListIterator<Line> drawingIterator = null;
	private IteratorBundle getScreenIterator(double pIn, float pLineSize) {
		float working_h = 0;
		double pY = pIn;
		double max = mBuffer.getBrokenLineCount() * pLineSize;
		if (pY >= max) {
			pY = max;
		}

		int startline = 0;
		int current = 0;
		// A fresh listIterator() is already positioned at the head and costs O(1) on
		// a LinkedList. Rewinding the cached one instead walked every node back to
		// the start on each frame, so scrolling got slower the longer the scrollback
		// grew — visibly janky well before the buffer looked full on screen.
		drawingIterator = mBuffer.getLines().listIterator();

		if (mBuffer.getBrokenLineCount() <= mCalculatedLinesInWindow) {
			int offset = 0;
			final int ch = contentHeight();
			if (mPrefLineSize * mCalculatedLinesInWindow < ch) {
				offset = ((mPrefLineSize) * mCalculatedLinesInWindow) - ch;
			}
			int under = mCalculatedLinesInWindow - (mBuffer.getBrokenLineCount() - 1);
			// Count broken lines (wraps), not Line objects — matches touch/selection indices.
			while (drawingIterator.hasNext()) {
				Line l = drawingIterator.next();
				startline += 1 + l.getBreaks();
			}
			// First drawn row is oldest; workingline starts at this value then decrements to 0 (newest).
			if (startline > 0) {
				startline = startline - 1;
			}
			float tmpy = (under * pLineSize - (offset + (mPrefLineSize / 3)));

			return new IteratorBundle(drawingIterator, tmpy, 0, startline);
		}
		int lines = 1;

		while (drawingIterator.hasNext()) {
			Line l = drawingIterator.next();
			working_h += pLineSize * (1 + l.getBreaks());
			current += 1 + l.getBreaks();
			lines = lines + 1;

			if (working_h >= pY) {
				int y = 0;
				final int ch = contentHeight();
				if (mPrefLineSize * mCalculatedLinesInWindow < ch) {
					y = ((mPrefLineSize) * mCalculatedLinesInWindow) - ch;
				}
				double delta = working_h - pY;
				double offset = delta - pLineSize;
				int extra = (int) Math.ceil(delta / pLineSize);
				if (drawingIterator.hasPrevious()) {
					drawingIterator.previous();
				}
				if (l.breaks > 0) {
					startline += l.breaks;
				}
				return new IteratorBundle(drawingIterator, -1 * offset, extra, startline);
			}
			startline += 1 + l.getBreaks();
		}

		return new IteratorBundle(drawingIterator, pLineSize, 0, startline);
	}

	public void setLinksEnabled(boolean hyperLinkEnabled) {
		mBuffer.setLinkify(hyperLinkEnabled);
	}

	public boolean windowShowing = false;
	public boolean loaded() {
		
		return windowShowing;
	}

	private IWindowCallback.Stub mCallback = new IWindowCallback.Stub() {

		public void rawDataIncoming(byte[] raw) throws RemoteException {
			mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_ADDTEXT, raw));
		}

		public void redraw() throws RemoteException {
			mHandler.sendEmptyMessage(Window.MESSAGE_FLUSHBUFFER);
		}

		public void shutdown() throws RemoteException {
			mHandler.sendEmptyMessage(MESSAGE_SHUTDOWN);
		}

		public void xcallS(String function, String str) throws RemoteException {
			Message msg = mHandler.obtainMessage(MESSAGE_PROCESSXCALLS,str);
			msg.getData().putString("FUNCTION", function);
			mHandler.sendMessage(msg);
		}

		public void clearText() throws RemoteException {
			mHandler.sendEmptyMessage(MESSAGE_CLEARTEXT);
		}

		@Override
		public void updateSetting(String key, String value)
				throws RemoteException {
			//mHandler.sendMessage(mHandler.ob)
			Message m = mHandler.obtainMessage(MESSAGE_SETTINGSCHANGED);
			m.getData().putString("KEY", key);
			m.getData().putString("VALUE", value);
			mHandler.sendMessage(m);
		}
		
		public void setEncoding(String value) {
			mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_ENCODINGCHANGED,value));
		}

		public void setWideAmbiguous(boolean wide) {
			mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_WIDEAMBIGUOUS, wide ? 1 : 0, 0));
		}

		public void setLocalEcho(boolean enabled) {
			mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_LOCALECHO, enabled ? 1 : 0, 0));
		}

		public void tapRulesChanged() {
			// Straight to the activity: it owns the rules and coalesces the
			// refreshes, and this window has nothing to do with them.
			Handler h = mMainWindowHandler;
			if (h != null) {
				h.removeMessages(MainWindow.MESSAGE_REFRESHTAPRULES);
				h.sendEmptyMessageDelayed(MainWindow.MESSAGE_REFRESHTAPRULES, 250);
			}
		}

		@Override
		public void xcallB(String function, byte[] raw) throws RemoteException {
			Message m = mHandler.obtainMessage(MESSAGE_XCALLB,raw);
			m.getData().putString("FUNCTION", function);
			mHandler.sendMessage(m);
		}

		@Override
		public void resetWithRawDataIncoming(byte[] raw) throws RemoteException {
			mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_RESETWITHDATA,raw));
			
		}
		
	};
	
	public IWindowCallback.Stub getCallback() {
		return mCallback;
	}

	public void setBufferText(boolean bufferText) {
		this.mBufferText = bufferText;
	}

	public boolean isBufferText() {
		return mBufferText;
	}


	
	protected void xcallS(String string, String str) {
		if(mL == null) return;
		mL.getGlobal("debug");
		mL.getField(mL.getTop(), "traceback");
		mL.remove(-2);
		
		mL.getGlobal(string);
		if(mL.getLuaObject(-1).isFunction()) {
			
			//need to start iterating the given map, re-creating the table on the other side.
			//pushTable("",obj);
			mL.pushString(str);
			
			int ret = mL.pcall(1, 1, -3);
			if(ret !=0) {
				displayLuaError("WindowXCallT Error:" + mL.getLuaObject(-1).getString());
			}
			// Error branch used to pop neither the error object nor the
			// traceback function.
			mL.pop(2);
			
		} else {
			mL.pop(2);
		}
	}
	

	private void initLua() {
		mL.openLibs();
		String launchPath = mParent.getPathForPlugin(mOwner);
		if(mDataDir == null) {
			//this is bad.
		} else {
			
			//set up the path/cpath.
			//TODO: add the plugin load path.
			String packagePath = mDataDir + "/lua/share/5.1/?.lua";
			if(launchPath != null && !launchPath.equals("")) {
				File file = new File(launchPath);
				String dir = file.getParent();
				//file.getPar
				//L.pushString(dir);
				packagePath += ";" + dir + "/?.lua";
			}
			mL.getGlobal("package");
			mL.pushString(packagePath);
			mL.setField(-2, "path");
			
			mL.pushString(LuaLibraryHelper.buildCPath(getContext(), mDataDir));
			mL.setField(-2, "cpath");
			mL.pop(1);
			
		}
		
		
		NoteFunction df = new NoteFunction(mL);
		OptionsMenuFunction omf = new OptionsMenuFunction(mL);
		PluginXCallSFunction pxcf = new PluginXCallSFunction(mL);
		SheduleCallbackFunction scf = new SheduleCallbackFunction(mL);
		CancelSheduleCallbackFunction cscf = new CancelSheduleCallbackFunction(mL);
		GetDisplayDensityFunction gddf = new GetDisplayDensityFunction(mL); 
		SendToServerFunction stsf = new SendToServerFunction(mL);
		GetExternalStorageDirectoryFunction gesdf = new GetExternalStorageDirectoryFunction(mL);
		PushMenuStackFunction pmsf = new PushMenuStackFunction(mL);
		PopMenuStackFunction popmsf = new PopMenuStackFunction(mL);
		GetStatusBarHeight gsbshf = new GetStatusBarHeight(mL);
		StatusBarHiddenMethod sghm = new StatusBarHiddenMethod(mL);
		GetActionBarHeightFunction gabhf = new GetActionBarHeightFunction(mL);
		GetPluginInstallDirectoryFunction gpisdf = new GetPluginInstallDirectoryFunction(mL);
        CloseOptionsDialogFunction codf = new CloseOptionsDialogFunction(mL);
        GetActivityFunction gaf = new GetActivityFunction(mL);
        PluginInstalledFunction pif = new PluginInstalledFunction(mL);
        WindowSupportsFunction wsf = new WindowSupportsFunction(mL);
        WindowCallFunction wcf = new WindowCallFunction(mL);
        WindowBroadcastFunction wbcf = new WindowBroadcastFunction(mL);
        GetOptionValueFunction ogvf = new GetOptionValueFunction(mL);
		try {
			
			gsbshf.register("GetStatusBarHeight");
			//iv.register("Invalidate");
			df.register("Note");
			//bf.register("GetBounds");
			omf.register("AddOptionCallback");
			pxcf.register("PluginXCallS");
			scf.register("ScheduleCallback");
			cscf.register("CancelCallback");
			gddf.register("GetDisplayDensity");
			stsf.register("SendToServer");
			gesdf.register("GetExternalStorageDirectory");
			pmsf.register("PushMenuStack");
			popmsf.register("PopMenuStack");
			sghm.register("IsStatusBarHidden");
			gabhf.register("GetActionBarHeight");
			gpisdf.register("GetPluginInstallDirectory");
			codf.register("CloseOptionsDialog");
			gaf.register("GetActivity");
			pif.register("PluginInstalled");
			wcf.register("WindowCall");
			wsf.register("WindowSupports");
			wbcf.register("WindowBroadcast");
			ogvf.register("GetOptionValue");
		} catch (LuaException e) {
			e.printStackTrace();
		}
		
	}
	
	
	boolean noScript = true;
	public void loadScript(String body) {
		boolean replacing = mL != null;
		int keepW = getWidth();
		int keepH = getHeight();
		if (replacing) {
			shutdown();
			mL.close();
			mL = null;
		}
		if(body == null || body.equals("")) {
			noScript = true;
			return;
		}
		noScript = false;
		this.mL = LuaStateFactory.newLuaState();
		initLua();
		mL.pushJavaObject(this);
		mL.setGlobal("view");
		
		
		
		mL.getGlobal("debug");
		mL.getField(mL.getTop(), "traceback");
		mL.remove(-2);
		mL.LloadString(body);
		int ret = mL.pcall(0, 1, -2);
		if(ret != 0) {
			displayLuaError("Error Loading Script: "+mL.getLuaObject(mL.getTop()).getString());
		}
		// Error branch used to pop neither the error object nor the traceback
		// function.
		mL.pop(2);
		// A replaced script's OnDestroy recycled the button bitmaps. OnCreate
		// does not allocate them; OnSizeChanged does, and only when the size
		// changes. The view already has a size, so call it now.
		hasOnSizeChanged = true;
		if (replacing && keepW > 0 && keepH > 0) {
			callLuaOnSizeChanged(keepW, keepH, keepW, keepH);
			invalidate();
		}

	}
	

	
	/*! \page page1
\section window Window Functions
\subsection AddOptionCallback AddOptionCallback
Add a top level menu item that will call a global function when pressed.

\par Full Signature
\luacode
AddOptionCallback(functionName,menuText,iconDrawable)
\endluacode
\param functionName \b string value of the function name that will be called when the menu item is pressed.
\param menuText \b string value that will appear on the menu item.
\param iconDrawable \b android.graphics.drawable.Drawable the drawable resource that will be used for the icon.
\returns nothing
\par Example with no icon
\luacode
AddOptionCallback("functionName","Click Me!",nil)
\endluacode
\par Example with icon
\luacode
drawable = luajava.newInstance("android.drawable.BitmapDrawable",context:getResources(),"/path/to/image.png")
function menuClicked()
	Note("Menu Item Clicked!")
end

AddOptionCallback("menuClicked","Click Me!",drawable)
\endluacode

	*/
	private class OptionsMenuFunction extends JavaFunction {

		public OptionsMenuFunction(LuaState L) {
			super(L);
		}

		@Override
		public int execute() throws LuaException {
			String funcName = this.getParam(2).getString();
			String title = this.getParam(3).getString();
			
			
			
			
			Object o = null;
			LuaObject tmp = this.getParam(4);
			if(tmp != null && tmp.isJavaObject()) {
				o = tmp.getObject();
			}
			
			//Handler h = 
			Message msg = mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_ADDOPTIONCALLBACK);
			if(o != null) msg.obj = o;
			Bundle b = msg.getData();
			b.putString("funcName", funcName);
			b.putString("title", title);
			b.putString("window", mName);
			msg.setData(b);
			mMainWindowHandler.sendMessage(msg);
			return 0;
		}
		
	}
	
  /*! \page page1
\subsection sec4 CancelCallback
Cancel a scheduled call made with ScheduleCallback.
\note This will cancel all pending callbacks with the given identifier.

\par Full Signature
\luacode
CancelCallback(id)
\endluacode
\param id \b number the callback id to cancel
\returns nothing
\par Example 
\luacode
CancelCallback(100)
\endluacode
	*/
	private class CancelSheduleCallbackFunction extends JavaFunction {

		public CancelSheduleCallbackFunction(LuaState L) {
			super(L);

		}

		@Override
		public int execute() throws LuaException {
			int id = Integer.parseInt(this.getParam(2).getString());
			//String callback = this.getParam(3).getString();
			//callScheduleCallback(id,callback);
			callbackHandler.removeMessages(id);
			return 0;
		}
		
	}
	
  /*! \page page1
\subsection sec16 CloseOptionsDialog
Closes the Options dialog if it is currently open.

\par Full Signature
\luacode
CloseOptionsDialog()
\endluacode
\param none
\returns nothing
\par Example 
\luacode
CloseOptionsDialog()
\endluacode
	*/
	private class CloseOptionsDialogFunction extends JavaFunction {
		public CloseOptionsDialogFunction(LuaState L) {
			super(L);
		}
		
		@Override
		public int execute() throws LuaException {
			// TODO Auto-generated method stub
			mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_CLOSEOPTIONSDIALOG));
			return 0;
		}
	}
	
	private class GetActionBarHeightFunction extends JavaFunction {

		public GetActionBarHeightFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			// TODO Auto-generated method stub
			L.pushString(Integer.toString(((int)Window.this.mParent.getTitleBarHeight())));
			return 1;
		}
		
	}
	
 /*! \page page1
\subsection sec0 GetActivity
Get a handle to the current Activity that is hosting the foreground window process.

\par Full Signature
\luacode
GetActivity()
\endluacode
\param none
\returns \b android.app.Activity the current Activity that is hosting the foreground processes.
\par Example 
\luacode
activity = GetActivity()
\endluacode
	*/
	private class GetActivityFunction extends JavaFunction {

		public GetActivityFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			//Log.e("PLUGIN","Get External storage state:"+Environment)
			L.pushJavaObject((Activity)mParent.getActivity());
			return 1;
		}
		
	}
	
	 /*! \page page1
	\subsection GetOptionValue GetOptionValue
	Gets an option value by key from the parent plugin's option table.

	\par Full Signature
	\luacode
	GetOptionValue(key)
	\endluacode
	\param key \b unique key for the option given.
	\returns The value of the option, this could be a string, number or boolean, lists will return the ordinal of the selected value.
	\par Example 
	\luacode
	value = GetOptionValue("input_mode")
	\endluacode
		*/
		private class GetOptionValueFunction extends JavaFunction {
			//HashMap<String,String> 
			public GetOptionValueFunction(LuaState L) {
				super(L);
				// TODO Auto-generated constructor stub
			}

			@Override
			public int execute() throws LuaException {
				//String token = this.getParam(2).getString();
				String key = this.getParam(2).getString();
				//LuaObject foo = this.getParam(3);
				
				
				//--if(foo.isTable()) {
				//	Log.e("DEBUG","ARGUMENT IS TABLE");
				//}
				//HashMap<String,Object> dump = dumpTable("t",3);
				//
				/*L.pushNil();
				while(L.next(2) != 0) {
					
					String id = L.toString(-2);
					LuaObject l = L.getLuaObject(-1);
					if(l.isTable()) {
						//need to dump more tables
					} else {
						
					}
				}*/
				//mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_X, obj))
				//Message msg = mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_PLUGINXCALLS,foo.getString());
				
				String ret;
				try {
					ret = mParent.getPluginOption(mOwner, key);
				} catch (RemoteException e) {
					L.pushNil();
					return 1;
				}
				
				//msg.getData().putString("PLUGIN",mOwner);
				//msg.getData().putString("FUNCTION", function);
				L.pushString(ret);
				//mMainWindowHandler.sendMessage(msg);
				// TODO Auto-generated method stub
				return 1;
			}		
			
		}
	
	private class GetDisplayDensityFunction extends JavaFunction {

		public GetDisplayDensityFunction(LuaState L) {
			super(L);
			
		}

		@Override
		public int execute() throws LuaException {
			float density = Window.this.getContext().getResources().getDisplayMetrics().density;
			//if((Window.this.getContext().getResources().getConfiguration().screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK) == Configuration.SCREENLAYOUT_SIZE_XLARGE) {
			//	density = density * 1.5f;
			//}
			//Log.e("WINODW","PUSHING DENSITY:"+Float.toString(density));
			L.pushNumber(density);
			return 1;
		}
		
	}
	

		private class GetExternalStorageDirectoryFunction extends JavaFunction {

			public GetExternalStorageDirectoryFunction(LuaState L) {
				super(L);
				// TODO Auto-generated constructor stub
			}

			@Override
			public int execute() throws LuaException {
				//Log.e("PLUGIN","Get External storage state:"+Environment)
				if(Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
					L.pushString(Environment.getExternalStorageDirectory().getAbsolutePath());
				} else {
					L.pushNil();
				}
				return 1;
			}
			
		}
		
	 
		

	private class GetPluginInstallDirectoryFunction extends JavaFunction {

		public GetPluginInstallDirectoryFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			//Log.e("PLUGIN","Get External storage state:"+Environment)
			/*if(Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
				L.pushString(Environment.getExternalStorageDirectory().getAbsolutePath());
			} else {
				L.pushNil();
			}*/
			String path = mParent.getPathForPlugin(mOwner);
			//Log.e("LUA","FETCHED PATH ("+path+") for plugin, "+mOwner);
			File file = new File(path);
			String dir = file.getParent();
			//file.getPar
			L.pushString(dir);
			return 1;
		}
		
	}
	

	private class GetStatusBarHeight extends JavaFunction {

		public GetStatusBarHeight(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			// TODO Auto-generated method stub
			L.pushString(Integer.toString((int)Window.this.mParent.getStatusBarHeight()));
			return 1;
		}
		
	}
	
	/*! \page page1
\subsection sec14 IsStatusBarHidden
Gets the state of the status bar.

\par Full Signature
\luacode
IsStatusBarHidden()
\endluacode
\param none
\returns \b bool true if the status bar is hidden (full screen), false if the status bar is being shown (non full screen)
\par Example 
\luacode
if(IsStatusBarHidden()) then
 Note("status bar hidden")
else
 Note("status bar not hidden")
end
\endluacode
	*/
	private class StatusBarHiddenMethod extends JavaFunction {

		public StatusBarHiddenMethod(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			// TODO Auto-generated method stub
			L.pushBoolean(Window.this.mParent.isStatusBarHidden());
			return 1;
		}
		
	}
	
	

	protected class NoteFunction extends JavaFunction {

		public NoteFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			String foo = this.getParam(2).getString();
			//Log.e("LUAWINDOW","DEBUG:"+foo);
			Window.this.mParent.dispatchLuaText(foo);
			return 0;
		}
		
	}
	
  /*! \page page1
\subsection PluginXCallS PluginXCallS
Calls a function in the parent plugin's Lua state. Provides one way signaling across the AIDL bridge to the plugin host running in the background.

\par Full Signature
\luacode
PluginXCallS(functionName,data)
\endluacode
\param functionName \b string the global function in the plugin's host Lua state.
\param data \b string the data to pass as a argument to the given function
\returns nothing
\par Example 
\luacode
PluginXCallS("saveData","300")
\endluacode
\note Tables can be serialized to a string and reconstituted in the plugin using loadstring(...) but the performance may suffer if the tables are large. See PluginXCallB for a slightly faster method of communication that doesn't involve the heavy Java string manipulation.
	*/
	private class PluginXCallSFunction extends JavaFunction {
		//HashMap<String,String> 
		public PluginXCallSFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			//String token = this.getParam(2).getString();
			String function = this.getParam(2).getString();
			LuaObject foo = this.getParam(3);
			
			
			//--if(foo.isTable()) {
			//	Log.e("DEBUG","ARGUMENT IS TABLE");
			//}
			//HashMap<String,Object> dump = dumpTable("t",3);
			//
			/*L.pushNil();
			while(L.next(2) != 0) {
				
				String id = L.toString(-2);
				LuaObject l = L.getLuaObject(-1);
				if(l.isTable()) {
					//need to dump more tables
				} else {
					
				}
			}*/
			//mHandler.sendMessage(mHandler.obtainMessage(MESSAGE_X, obj))
			Message msg = mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_PLUGINXCALLS,foo.getString());
			
			msg.getData().putString("PLUGIN",mOwner);
			msg.getData().putString("FUNCTION", function);
			
			mMainWindowHandler.sendMessage(msg);
			// TODO Auto-generated method stub
			return 0;
		}		
		
	}
	

	
  /*! \page page1
\subsection sec12 PopMenuStack
Removes the current menu item and returns the menu stack to its previous state.

\par Full Signature
\luacode
PopMenuStack()
\endluacode
\param none
\returns nothing
\par Example 
\luacode
PopMenuStack()
\endluacode
\see PushMenuStack
	*/
	private class PopMenuStackFunction extends JavaFunction {

		public PopMenuStackFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_POPMENUSTACK));
			return 0;
		}
		
	}
		
 /*! \page page1
\subsection sec11 PushMenuStack
Starts the creating of a new menu object, providing a global function name to call that will handle weather or not the back button is pressed while the menu stack is active.
After this function is called, the [PopulateMenu](entry_points.html#PopulateMenu) entry point will be called when the operating system has created the new menu to show.


\par Full Signature
\luacode
PushMenuStack(callbackName)
\endluacode
\param \b string the name of a global function to call if the back button is pressed to cancel the menu.
\returns nothing
\par Example 
\luacode
function PopulateMenu(menu)
 menu:addItem(0,1,1,foo)
end
PushMenuStack("menuBackPressed")

function menuBackPressed()
	PopMenuStack()
end
\endluacode
\see this relies largely on the Android Menu and MenuItem classes, please refer to the documentation and other menu related sample code.
	*/
	private class PushMenuStackFunction extends JavaFunction {

		public PushMenuStackFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			//LuaObject func = this.getParam(2);
			//L.isFunction(-1);
			/*if(!L.isFunction(-1)) {
				this.L.pushString("Argument must be a function call back to be called on back button press.");
				this.L.error();
				return 0;
			}*/
			//this.L.LcheckString(2);
			
			String function = this.getParam(2).getString();
			
			//Log.e("PUSHMENUSTACK","FUNCTION NAME:"+function);
			
			Message m = mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_PUSHMENUSTACK,Window.this.mName);
			m.getData().putString("CALLBACK", function);
			
			mMainWindowHandler.sendMessage(m);
			return 0;
		}
		
	}
	

	private class SendToServerFunction extends JavaFunction {

		public SendToServerFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException {
			if(this.getParam(2).isNil()) { return 0; }
			//Log.e("LUAWINDOW","script is sending:"+this.getParam(2).getString()+" to server.");
			mMainWindowHandler.sendMessage(mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_SENDBUTTONDATA,this.getParam(2).getString()));
			return 0;
		}
		
	}
		
  /*! \page page1
\subsection sec3 ScheduleCallback
Add a top level menu item that will call a global function when pressed.

\par Full Signature
\luacode
ScheduleCallback(id,callbackName,delayMillis)
\endluacode
\param id \b number unique identifier associated with this event, will be passed to the callback.
\param callbackName \b string name of the global function to call after the desired elapsed time.
\param delayMillis \b dumber how long in milliseconds to delay the execution of the callback
\returns nothing
\par Example
\luacode
function delayCallback(id)
 Note(string.format("event %d fired.",id))
end

ScheduleCallback(100,"delayCallback",3000)
ScheduleCallback(104,"delayCallback",5000)
\endluacode
\tableofcontents
	*/
	private class SheduleCallbackFunction extends JavaFunction {

		public SheduleCallbackFunction(LuaState L) {
			super(L);

		}

		@Override
		public int execute() throws LuaException {
			int id = (int)this.getParam(2).getNumber();
			String callback = this.getParam(3).getString();
			long delay = Long.parseLong(this.getParam(4).getString());
			// uptime + a huge delay overflows and fires at once; cap at 30 days.
			delay = Math.min(Math.max(0L, delay), 30L * 24 * 60 * 60 * 1000);
			//callScheduleCallback(id,callback);
			Message msg = callbackHandler.obtainMessage(id,callback);
			callbackHandler.sendMessageDelayed(msg, delay);
			return 0;
		}
		
	}
	

	
	private Handler callbackHandler = new Handler() {
		public void handleMessage(Message msg) {
			// The id is msg.what; arg1 was never set, so callbacks received "0".
			Window.this.callScheduleCallback(msg.what,(String)msg.obj);
			
			
		}
	};
	
	
	
	private void callScheduleCallback(int id,String callback) {
		if(mL == null) return;
		mL.getGlobal("debug");
		mL.getField(-1, "traceback");
		mL.remove(-2);
		
		mL.getGlobal(callback);
		if(mL.getLuaObject(-1).isFunction()) {
			//prepare to call.
			mL.pushString(Integer.toString(id));
			int ret = mL.pcall(1, 1, -3);
			if(ret != 0) {
				displayLuaError("Scheduled callback("+callback+") error:"+mL.getLuaObject(-1).toString());
			}
			// Same as xcallB: the error branch popped neither the error object
			// nor the traceback function.
			mL.pop(2);
		} else {
			//error no function.
			mL.pop(2);
		}
	}
	
	public void callFunction(String callback, String data) {
		mL.getGlobal("debug");
		mL.getField(mL.getTop(), "traceback");
		mL.remove(-2);
		
		mL.getGlobal(callback);
		if(mL.isFunction(mL.getTop())) {
			if(data != null) {
				mL.pushString(data);
			} else {
				mL.pushNil();
			}
			int tmp = mL.pcall(1, 1, -3);
			if(tmp != 0) {
				displayLuaError("Error calling window script function "+callback+": "+mL.getLuaObject(-1).getString());
			}
			// remove(-2) above left the traceback function on the stack, and
			// pcall leaves one result whichever way it went — so two, not one.
			// This popped 1 on success and 0 on error, which made it the worst
			// leak of the set: it grew on the NORMAL path. Everything
			// MainWindow.windowCall does comes through here — clearButtons on
			// every pause, restoreButtons on every resume, cancelTouchGesture
			// on every cancelled touch.
			mL.pop(2);
		} else {
			mL.pop(2);
		}
	}

	/**
	 * Same stack as {@link #callFunction}: the traceback stays under the result,
	 * so both paths pop 2.
	 */
	public String callFunctionResult(String callback, String data) {
		if (mL == null) {
			return null;
		}
		mL.getGlobal("debug");
		mL.getField(mL.getTop(), "traceback");
		mL.remove(-2);

		mL.getGlobal(callback);
		if (!mL.isFunction(mL.getTop())) {
			mL.pop(2);
			return null;
		}
		if (data != null) {
			mL.pushString(data);
		} else {
			mL.pushNil();
		}
		int tmp = mL.pcall(1, 1, -3);
		if (tmp != 0) {
			displayLuaError("Error calling window script function " + callback + ": "
					+ mL.getLuaObject(-1).getString());
			mL.pop(2);
			return null;
		}
		String result = null;
		if (mL.isString(-1)) {
			result = mL.toString(-1);
		}
		mL.pop(2);
		return result;
	}
	
  /*! \page page1
\subsection PluginInstalled PluginInstalled
Checks whether a plugin is installed.

\par Full Signature
\luacode
PluginInstalled(name)
\endluacode
\param name \b the plugin name to test.
\returns \b boolean whether or not the plugin is installed.
\par Example 
\luacode
if(PluginInstalled("button_window")) then
	WindowCall("button_window","clearButtons")
end
\endluacode
	*/
	private class PluginInstalledFunction extends JavaFunction {

		public PluginInstalledFunction(LuaState L) {
			super(L);
			
		}

		@Override
		public int execute() throws LuaException, RemoteException {
			String desired = this.getParam(2).getString();
			boolean result = mParent.isPluginInstalled(desired);
			//parent.isPluginInstalled();
			L.pushBoolean(result);
			return 1;
		}
		
	}

  /*! \page page1
\subsection WindowBroadcast WindowBroadcast
Calls a named global function in every window (if the window has defined it).

\par Full Signature
\luacode
WindowBroadcast(function,arg)
\endluacode
\param function \b the function to call.
\param arg \b string a string or number to provide to the function as an argument.
\returns nothing
\par Example 
\luacode
WindowBroadcast("adjustZOrder","now")
\endluacode
	*/
	private class WindowBroadcastFunction extends JavaFunction {

		public WindowBroadcastFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException, RemoteException {
			String function = this.getParam(2).getString();
			String data = this.getParam(3).getString();
			mParent.windowBroadcast(function, data);
			
			return 0;
		}
		
	}
  /*! \page page1
\subsection WindowCall WindowCall
Calls a named global function on the target window.

\par Full Signature
\luacode
WindowCall(name,function,arg)
\endluacode
\param name \b string the name of the window to target.
\param function \b the function to call.
\param arg \b string a string or number to provide to the function as an argument.
\returns nothing
\par Example 
\luacode
WindowCall("button_window","loadButtonSet","default")
\endluacode
\see WindowSupports to test whether or not it has a global function of a desired name.
	*/
	private class WindowCallFunction extends JavaFunction {

		public WindowCallFunction(LuaState L) {
			super(L);
			// TODO Auto-generated constructor stub
		}

		@Override
		public int execute() throws LuaException, RemoteException {
			String window = this.getParam(2).getString();
			String function = this.getParam(3).getString();
			String data = this.getParam(4).getString();
			
			mParent.windowCall(window,function,data);
			return 0;
		}
		
	}
	  /*! \page page1
\subsection WindowSupports WindowSupports
Tests whether a named global function exists in the target window.

\par Full Signature
\luacode
WindowSupports(name,function)
\endluacode
\param name \b string the name of the window to target.
\param function \b the function to test.
\returns \b boolean true if the window has a global function named \b function, false if not.
\par Example 
\luacode
if(WindowSupports("button_window","clearButtons")) then
	WindowCall("button_window","clearButtons")
end
\endluacode
\tableofcontents
		*/
		private class WindowSupportsFunction extends JavaFunction {

			public WindowSupportsFunction(LuaState L) {
				super(L);
				// TODO Auto-generated constructor stub
			}

			@Override
			public int execute() throws LuaException, RemoteException {
				String desired = this.getParam(2).getString();
				String function = this.getParam(2).getString();
				boolean ret = mParent.checkWindowSupports(desired,function);
				L.pushBoolean(ret);
				return 1;
			}
			
		}
	
	/*public void callFunction(String callback,Object o) {
		L.getGlobal("debug");
		L.getField(L.getTop(), "traceback");
		L.remove(-2);
		
		L.getGlobal(callback);
		
		if(L.isFunction(L.getTop())) {
			L.pushJavaObject(o);
			int tmp = L.pcall(1, 1, -3);
			if(tmp != 0) {
				displayLuaError("Error calling script callback: "+L.getLuaObject(-1).getString());
			} else {
				L.pop(2);
			}
		} else {
			L.pop(2);
		}
	}*/



	public void setDimensions(int width, int height) {
		LayoutParams p = (LayoutParams) this.getLayoutParams();
		p.width = width;
		p.height = height;
		mWidth = width;
		mHeight = height;
		calculateCharacterFeatures(mWidth,mHeight);
		//View v = ((View)this.getParent());
		//RelativeLayout.LayoutParams p = (LayoutParams) v.getLayoutParams();
		//p.height = mHeight;
		//p.width = mWidth;
		
		//Log.e("WINDOW","WINDOW HEIGHT NOW:" + mHeight);
		//v.setLayoutParams(p);
		//v.requestLayout();
		//this.requestLayout();
	}
	
	public void setWidth(int width) {
		LayoutParams p = (LayoutParams) this.getLayoutParams();
		p.width = width;
		//p.height = height;
		this.mWidth = width;
		calculateCharacterFeatures(mWidth,mHeight);
	}
	
	public void setHeight(int height) {
		LayoutParams p = (LayoutParams) this.getLayoutParams();
		//p.width = width;
		p.height = height;
		calculateCharacterFeatures(mWidth,mHeight);
	}
	

	/*public void updateAnchor(int x, int y) {
		View v = ((View)this.getParent());
		//v.setPadding(x, y, 0, 0);
		LayoutParams p = (LayoutParams) v.getLayoutParams();
		p.setMargins(x, y, 0, 0);
		
		//v.requestLayout();
	}*/
	
	public RelativeLayout getParentView() {
		return (RelativeLayout)this.getParent();
	}

	public void onCustomAnimationEnd() {
		//call into lua to notify that the parent animation has completed.
		callFunction("onParentAnimationEnd",null);
	}
	
	@Override
	public void onAnimationEnd() {
		//call into lua to notify that the parent animation has completed.
		callFunction("onAnimationEnd",null);
	}
	
	/*public void addView(View v) {
		RelativeLayout tmp = this.getParentView();
		tmp.addView(v);
		//tmp.getLayoutParams().
		//RelativeLayout.LayoutParams p = (LayoutParams) tmp.getLayoutParams();
		//p.setma
	}*/
	
	public int getMaxHeight() {
		return mMaxHeight;
	}
	
	public int getMaxWidth() {
		return mMaxHeight;
	}



	@Override
	public void updateSetting(String key, String value) {
		//convert to enum value, then switch, handle accordingly.
		BaseOption o = (BaseOption) mSettings.findOptionByKey(key);
		if (o == null) {
			return;
		}
		o.setValue(value);
		try {
			KEYS tmp = KEYS.valueOf(key);
			switch(tmp) {
			case hyperlinks_enabled:
				this.setLinksEnabled((Boolean)o.getValue());
				break;
			case hyperlink_mode:
				this.setLinkMode((Integer)o.getValue());
				break;
				
			case hyperlink_color:
				this.setLinkColor((Integer)o.getValue());
				break;
			case hyperlink_bare_domains:
			case hyperlink_extra_tlds:
				applyUrlLinkSettingsFrom(mSettings);
				break;
				
			case word_wrap:
				this.setWordWrap((Boolean)o.getValue());
				break;
			case text_canvas_width:
				// Stored as percent so it can be an IntegerOption like the rest.
				setCanvasWidthFactor(((Integer) o.getValue()).intValue() / 100f);
				break;
			case text_avoid_buttons:
				mAvoidButtons = (Boolean) o.getValue();
				dropLineTiles();
				this.invalidate();
				break;
			case text_avoid_buttons_break:
				mAvoidBreakWords = ((Integer) o.getValue()).intValue()
						== WindowToken.AVOID_BUTTONS_BREAK_WORDS;
				dropLineTiles();
				this.invalidate();
				break;
			case text_avoid_buttons_margin:
				mAvoidButtonMargin = WindowToken.clampAvoidMargin(((Integer) o.getValue()).intValue());
				((IntegerOption) o).setValue(Integer.valueOf(mAvoidButtonMargin));
				dropLineTiles();
				this.invalidate();
				break;
			case text_avoid_buttons_flow:
				mAvoidFlow = WindowToken.clampAvoidFlow(((Integer) o.getValue()).intValue());
				((ListOption) o).setValue(Integer.valueOf(mAvoidFlow));
				dropLineTiles();
				this.invalidate();
				break;
			case jump_on_send:
				mJumpOnSend = (Boolean) o.getValue();
				break;
			case newest_at_top:
				mNewestAtTop = (Boolean) o.getValue();
				dropLineTiles();
				jumpToZero();
				this.invalidate();
				break;
			case dim_repeated_lines:
				applyDimRepeatedLines((Boolean) o.getValue());
				this.invalidate();
				break;
			case dim_repeated_window:
				applyDimRepeatedWindow((Integer) o.getValue());
				this.invalidate();
				break;
			case dim_repeated_strength:
				applyDimRepeatedStrength((Integer) o.getValue());
				this.invalidate();
				break;
			case light_paper:
				applyLightPaper((Boolean) o.getValue());
				if ("mainDisplay".equals(mName) && mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_LIGHT_PAPER);
				}
				break;
			case light_paper_shade:
				{
					int n = LightPaper.clampShade(((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					applyLightPaperShade(n);
				}
				if ("mainDisplay".equals(mName) && mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_LIGHT_PAPER);
				}
				break;
			case scroll_dates:
				mScrollDates = (Boolean) o.getValue();
				this.invalidate();
				break;
			case scroll_dates_opacity:
				{
					int n = WindowToken.clampScrollDatesOpacity(
							((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					mScrollDatesOpacity = n;
				}
				this.invalidate();
				break;
			case line_stamps:
				mLineStamps = (Boolean) o.getValue();
				this.invalidate();
				break;
			case line_stamps_log:
				break;
			case line_stamps_fields:
				{
					int n = TimestampFormat.clamp(((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					mLineStampsFields = n;
				}
				this.invalidate();
				break;
			case osc8_links:
				applyOsc8Links((Boolean) o.getValue());
				this.invalidate();
				break;
			case top_padding:
				mTopPadding = Math.max(0, (Integer) o.getValue());
				calculateCharacterFeatures(mWidth, mHeight);
				jumpToZero();
				this.invalidate();
				break;
			case bottom_padding:
				mBottomPadding = Math.max(0, (Integer) o.getValue());
				calculateCharacterFeatures(mWidth, mHeight);
				jumpToZero();
				this.invalidate();
				break;
			case bottom_padding_keyboard:
				mBottomPaddingIme = Math.max(0, (Integer) o.getValue());
				calculateCharacterFeatures(mWidth, mHeight);
				jumpToZero();
				this.invalidate();
				break;
			case ime_keep_text:
				mImeKeepText = (Boolean) o.getValue();
				if (mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_IME_LIFT);
				}
				break;
			case cutout_portrait:
				mCutoutPortrait = (Boolean) o.getValue();
				if (mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_IME_LIFT);
				}
				break;
			case cutout_landscape:
				mCutoutLandscape = (Boolean) o.getValue();
				if (mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_IME_LIFT);
				}
				break;
			case input_bar_show_edit:
			case input_bar_show_send:
			case input_edit_tools_two_rows:
				// Main-window chrome only; extra-text tokens ignore the layout refresh.
				if ("mainDisplay".equals(mName) && mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_INPUT_ACTIONS);
				}
				break;
			case scroll_sensitivity:
				applyScrollSensitivityChoice((Integer) o.getValue());
				// Overlays set to "same as main window" track this value, and they
				// live in MainWindow, not in the settings tree.
				if ("mainDisplay".equals(mName) && mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_EXTRA_TEXT_SCROLL);
				}
				break;
			case android_fling:
				applyAndroidFling(Boolean.TRUE.equals(o.getValue()));
				if ("mainDisplay".equals(mName) && mMainWindowHandler != null) {
					mMainWindowHandler.sendEmptyMessage(MainWindow.MESSAGE_REFRESH_EXTRA_TEXT_SCROLL);
				}
				break;
			
			case color_option:
				switch((Integer)o.getValue()) {
				case 0:
					this.setColorDebugMode(0);
					break;
				case 1:
					this.setColorDebugMode(3);
					break;
				case 2:
					this.setColorDebugMode(1);
					break;
				case 3:
					this.setColorDebugMode(2);
				}
				break;				
			case font_size:
				setCharacterSizes((Integer)o.getValue(),mPrefLineExtra);
				break;
			case line_extra:
				setCharacterSizes(mPrefFontSize,(Integer)o.getValue());
				break;
			case pick_loupe_size:
				{
					int n = PrefixPickLoupe.clampSize(((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					mPickLoupeSize = n;
				}
				this.invalidate();
				break;
			case pick_loupe_zoom:
				{
					int n = PrefixPickLoupe.clampZoom(((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					mPickLoupeZoom = n;
				}
				this.invalidate();
				break;
			case copy_loupe_size:
				{
					int n = PrefixPickLoupe.clampSize(((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					mCopyLoupeSize = n;
					applyCopyLoupeSize();
					if (selectedSelector != null) {
						moveWidgetToSelector(selectedSelector);
					}
				}
				this.invalidate();
				break;
			case copy_loupe_zoom:
				{
					int n = PrefixPickLoupe.clampZoom(((Integer) o.getValue()).intValue());
					o.setValue(Integer.valueOf(n));
					mCopyLoupeZoom = n;
				}
				this.invalidate();
				break;
			case buffer_size:
				setMaxLines((Integer)o.getValue());
				// setMaxLines clamps. Put the number it settled on back into the
				// option, so the field shows what the window really keeps rather
				// than what was typed at it.
				if (mBuffer.getMaxLines() != ((Integer)o.getValue()).intValue()) {
					((IntegerOption)o).setValue(Integer.valueOf(mBuffer.getMaxLines()));
				}
				if (!mSharedBufferFollower && mMainWindowHandler != null) {
					Message msg = mMainWindowHandler.obtainMessage(MainWindow.MESSAGE_WINDOWBUFFERMAXCHANGED);
					msg.arg1 = mBuffer.getMaxLines();
					msg.getData().putString("PLUGIN", this.mOwner);
					msg.getData().putString("WINDOW", mName);
					mMainWindowHandler.sendMessage(msg);
				}
				break;
			case font_path:
				mPrefFont = loadFontFromName((String)o.getValue());
				setGridTypeface(p);
				calculateCharacterFeatures(mWidth, mHeight);
				dropLineTiles();
				this.invalidate();
				break;
			case tap_dismiss_keyboard:
				mTapDismissKeyboard = (Boolean) o.getValue();
				break;
				
			}
		} catch(IllegalArgumentException ignored) {
			// Key belongs to some other settings group; not ours to apply.
		} catch (NullPointerException ignored) {
			// Missing option object — ignore rather than crash the options UI.
		}
		if (mBufferFollower != null && !mSharedBufferFollower) {
			mBufferFollower.updateSetting(key, value);
		}
	}
	
	private void setLinkMode(Integer value) {
		switch(value) {
		case 0:
			setLinkMode(HyperSettings.LINK_MODE.NONE);
			break;
		case 1:
			setLinkMode(HyperSettings.LINK_MODE.HIGHLIGHT);
			break;
		case 2:
			setLinkMode(HyperSettings.LINK_MODE.HIGHLIGHT_COLOR);
			break;
		case 3:
			setLinkMode(HyperSettings.LINK_MODE.HIGHLIGHT_COLOR_ONLY_BLAND);
			break;
		case 4:
			setLinkMode(HyperSettings.LINK_MODE.BACKGROUND);
			break;
		}
	}

	private enum KEYS {
		hyperlinks_enabled,
		hyperlink_mode,
		hyperlink_color,
		hyperlink_bare_domains,
		hyperlink_extra_tlds,
		word_wrap,
		text_canvas_width,
		text_avoid_buttons,
		text_avoid_buttons_break,
		text_avoid_buttons_margin,
		text_avoid_buttons_flow,
		jump_on_send,
		newest_at_top,
		dim_repeated_lines,
		dim_repeated_window,
		dim_repeated_strength,
		light_paper,
		light_paper_shade,
		scroll_dates,
		scroll_dates_opacity,
		line_stamps,
		line_stamps_log,
		line_stamps_fields,
		osc8_links,
		top_padding,
		bottom_padding,
		bottom_padding_keyboard,
		ime_keep_text,
		cutout_portrait,
		cutout_landscape,
		input_bar_show_edit,
		input_bar_show_send,
		input_edit_tools_two_rows,
		android_fling,
		scroll_sensitivity,
		color_option,
		screen_on,
		font_size,
		line_extra,
		pick_loupe_size,
		pick_loupe_zoom,
		copy_loupe_size,
		copy_loupe_zoom,
		buffer_size,
		font_path,
		tap_dismiss_keyboard
	}

	/**
	 * Turn off liga/kern/calt on grid paints. The typeface's own advances are
	 * not the cell grid (batched drawText drifted after emoji fallback; the
	 * ASCII probe still reported uniform widths).
	 */
	private static final String TERMINAL_FONT_FEATURES =
			"'liga' 0,'dlig' 0,'clig' 0,'calt' 0,'kern' 0";

	private void setGridTypeface(final Paint paint) {
		paint.setTypeface(mPrefFont);
		applyTerminalFontFeatures(paint);
	}

	private static void applyTerminalFontFeatures(final Paint paint) {
		if (paint == null) {
			return;
		}
		paint.setFontFeatureSettings(TERMINAL_FONT_FEATURES);
	}

	private Typeface loadFontFromName(String name) {
		Typeface font = loadBundledOrSystemMonospace();
		if (name == null || name.length() == 0 || name.equals("none") || name.equals("monospace")) {
			return font;
		}
		try {
			// Bundled assets: "fonts/DejaVuSansMono.ttf"
			if (name.startsWith("fonts/") && FontCatalog.isFontFileName(name)) {
				// Null means the asset is missing. Keep the mono fallback loaded
				// above rather than handing null to Paint, which would silently
				// switch the grid to the default proportional face.
				final Typeface asset = typefaceFromAssetWithEmojiFallback(name);
				return asset != null ? asset : font;
			}
			if(name.contains("/")) {
				java.io.File fontFile = new java.io.File(name);
				boolean fromShared = name.contains(Environment.getExternalStorageDirectory().getPath());
				if (fromShared) {
					String sdstate = Environment.getExternalStorageState();
					if(!(Environment.MEDIA_MOUNTED.equals(sdstate) || Environment.MEDIA_MOUNTED_READ_ONLY.equals(sdstate))) {
						return font;
					}
				}
				Typeface fromFile = typefaceFromFileWithFallbacks(fontFile);
				if (fromFile != null) {
					font = fromFile;
				}
			} else {
				if(name.equals("sans serif") || name.equals("sans serrif")) {
					font = Typeface.SANS_SERIF;
				} else if (name.equals("default")) {
					font = Typeface.DEFAULT;
				} else {
					font = loadBundledOrSystemMonospace();
				}
			}
		} catch (RuntimeException e) {
			font = loadBundledOrSystemMonospace();
		}
		return font;
	}

	/**
	 * Prefer the bundled DejaVu Sans Mono (includes U+2580–U+259F at mono width),
	 * then a real system mono TTF, then {@link Typeface#MONOSPACE}.
	 */
	private Typeface loadBundledOrSystemMonospace() {
		Typeface bundled = typefaceFromAssetWithEmojiFallback("fonts/DejaVuSansMono.ttf");
		if (bundled != null) {
			return bundled;
		}
		String[] candidates = new String[] {
				"/system/fonts/DroidSansMono.ttf",
				"/system/fonts/RobotoMono-Regular.ttf",
				"/system/fonts/CutiveMono.ttf",
				"/system/fonts/NotoSansMono-Regular.ttf",
				"/system/fonts/SourceCodePro-Regular.ttf"
		};
		for (String path : candidates) {
			java.io.File f = new java.io.File(path);
			if (f.isFile()) {
				try {
					return Typeface.createFromFile(f);
				} catch (RuntimeException ignored) {
				}
			}
		}
		return Typeface.MONOSPACE;
	}

	/**
	 * DejaVu from assets does not pick up the system emoji chain by itself, so
	 * missing glyphs become tofu (measured on baudtest U+1F400 and the
	 * LociTerm line). API 29+ chains Noto Color Emoji as a fallback for holes
	 * only; Block Elements stay DejaVu. Non-DejaVu faces also chain DejaVu
	 * before emoji so maps keep box drawing on Atkinson / Inconsolata.
	 */
	private Typeface typefaceFromAssetWithEmojiFallback(final String assetPath) {
		if (android.os.Build.VERSION.SDK_INT >= 29) {
			Typeface chained = typefaceApi29FromAsset(assetPath);
			if (chained != null) {
				return chained;
			}
		}
		try {
			return Typeface.createFromAsset(getContext().getAssets(), assetPath);
		} catch (RuntimeException ignored) {
			return null;
		}
	}

	private Typeface typefaceFromFileWithFallbacks(final java.io.File file) {
		if (file == null || !file.isFile()) {
			return null;
		}
		if (android.os.Build.VERSION.SDK_INT >= 29) {
			Typeface chained = typefaceApi29FromFile(file);
			if (chained != null) {
				return chained;
			}
		}
		try {
			return Typeface.createFromFile(file);
		} catch (RuntimeException ignored) {
			return null;
		}
	}

	@android.annotation.TargetApi(29)
	private Typeface typefaceApi29FromAsset(final String assetPath) {
		try {
			android.graphics.fonts.Font monoFont = new android.graphics.fonts.Font.Builder(
					getContext().getAssets(), assetPath).build();
			return chainFallbacks(monoFont, FontCatalog.isDejaVuAsset(assetPath));
		} catch (java.io.IOException e) {
			return null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	@android.annotation.TargetApi(29)
	private Typeface typefaceApi29FromFile(final java.io.File file) {
		try {
			android.graphics.fonts.Font monoFont =
					new android.graphics.fonts.Font.Builder(file).build();
			return chainFallbacks(monoFont, false);
		} catch (java.io.IOException e) {
			return null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	@android.annotation.TargetApi(29)
	private Typeface chainFallbacks(final android.graphics.fonts.Font primary,
			final boolean skipDejaVu) {
		android.graphics.fonts.FontFamily monoFamily =
				new android.graphics.fonts.FontFamily.Builder(primary).build();
		Typeface.CustomFallbackBuilder builder =
				new Typeface.CustomFallbackBuilder(monoFamily);
		if (!skipDejaVu) {
			addAssetFallback(builder, FontCatalog.DEJAVU_ASSET);
		}
		addSystemEmojiFallback(builder);
		return builder.build();
	}

	@android.annotation.TargetApi(29)
	private void addAssetFallback(final Typeface.CustomFallbackBuilder builder,
			final String assetPath) {
		try {
			android.graphics.fonts.Font font = new android.graphics.fonts.Font.Builder(
					getContext().getAssets(), assetPath).build();
			android.graphics.fonts.FontFamily family =
					new android.graphics.fonts.FontFamily.Builder(font).build();
			builder.addCustomFallback(family);
		} catch (java.io.IOException ignored) {
		} catch (IllegalArgumentException ignored) {
		} catch (RuntimeException ignored) {
		}
	}

	@android.annotation.TargetApi(29)
	private void addSystemEmojiFallback(final Typeface.CustomFallbackBuilder builder) {
		String[] paths = {
				"/system/fonts/NotoColorEmoji.ttf",
				"/system/fonts/NotoColorEmojiFlags.ttf",
		};
		for (String path : paths) {
			java.io.File f = new java.io.File(path);
			if (!f.isFile()) {
				continue;
			}
			try {
				android.graphics.fonts.Font font =
						new android.graphics.fonts.Font.Builder(f).build();
				android.graphics.fonts.FontFamily family =
						new android.graphics.fonts.FontFamily.Builder(font).build();
				builder.addCustomFallback(family);
			} catch (java.io.IOException ignored) {
			} catch (IllegalArgumentException ignored) {
				return;
			}
		}
	}
	
	private View.OnTouchListener textSelectionTouchHandler = new View.OnTouchListener() {
		
		@Override
		public boolean onTouch(View v, MotionEvent event) {
			//calculate out the position
			
			float x = event.getX();
			float y = event.getY();
			int line = touchYToBufferLine(y);
			int column = touchXToColumn(x, y);
			
			switch(event.getAction()) {
			case MotionEvent.ACTION_DOWN: {
				SelectionWidgetButtons downBtn = copyLoupeButton(
						copyLoupeHit(event.getX(), event.getY()));
				if (downBtn != null && downBtn != SelectionWidgetButtons.CENTER) {
					selectionButtonDown = downBtn;
					v.invalidate();
				} else if (Math.abs(theSelection.start.line - line) < 2
						&& Math.abs(theSelection.start.column - column) < 2) {
					selectedSelector = theSelection.start;
					selectionFingerDown = true;
					moveWidgetToSelector(selectedSelector);
					v.invalidate();
				} else if (Math.abs(theSelection.end.line - line) < 2
						&& Math.abs(theSelection.end.column - column) < 2) {
					selectedSelector = theSelection.end;
					moveWidgetToSelector(selectedSelector);
					selectionFingerDown = true;
					v.invalidate();
				} else if (downBtn == SelectionWidgetButtons.CENTER) {
					selectionButtonDown = SelectionWidgetButtons.CENTER;
					mCopyDragRem[0] = 0f;
					mCopyDragRem[1] = 0f;
					mCopyDragLastX = event.getX();
					mCopyDragLastY = event.getY();
					mCopyDragLastTime = event.getEventTime();
				}
				break;
			}
				
			case MotionEvent.ACTION_MOVE:
				if(selectionButtonDown != null && selectionButtonDown == SelectionWidgetButtons.CENTER) {
					nudgeCopyLoupeFromFinger(event.getX(), event.getY(),
							event.getEventTime());
					v.invalidate();
					return true;
				}
				if(selectedSelector != null && selectionFingerDown == true) {
					selectedSelector.column = column;
					selectedSelector.line = line;
					//Log.e("window","moving selector-> line:"+line+" col:"+column);
					
					widgetCenterMovedX += (x - widgetCenterMoveXLast);
					widgetCenterMovedY -= (event.getY() - widgetCenterMoveYLast);
					widgetCenterMoveXLast = (int) x;
					widgetCenterMoveYLast = (int) event.getY();
					if(Math.abs(widgetCenterMovedX) > mOneCharWidth) {
						int sign = (int)Math.signum(widgetCenterMovedX);
						if(sign > 0) {
							mScrollRepeatRate = SCROLL_REPEAT_RATE;
							mScrollRepeatRateStep = 1;
							doScrollRight(false);
						} else if(sign < 0) {
							mScrollRepeatRate = SCROLL_REPEAT_RATE;
							mScrollRepeatRateStep = 1;
							doScrollLeft(false);
						}
						widgetCenterMovedX = 0;
						v.invalidate();
					} 
					
					if(Math.abs(widgetCenterMovedY) > mPrefLineSize) {
						int sign = (int) Math.signum(widgetCenterMovedY);
						if(sign > 0) {
							mScrollRepeatRate = SCROLL_REPEAT_RATE;
							mScrollRepeatRateStep = 1;
							doScrollUp(false);
						} else if(sign < 0) {
							mScrollRepeatRate = SCROLL_REPEAT_RATE;
							mScrollRepeatRateStep = 1;
							doScrollDown(false);
						}

						widgetCenterMovedY = 0;
						v.invalidate();
					}

					
					v.invalidate();
				}
				break;
			case MotionEvent.ACTION_UP:
				selectionFingerDown = false;
				if(theSelection != null) {
					mHandler.removeMessages(MESSAGE_SCROLLDOWN);
					mHandler.removeMessages(MESSAGE_SCROLLUP);
					mHandler.removeMessages(MESSAGE_SCROLLLEFT);
					mHandler.removeMessages(MESSAGE_SCROLLRIGHT);
					mScrollRepeatRate = SCROLL_REPEAT_RATE;
					mScrollRepeatRateStep = 1;

					SelectionWidgetButtons tmp = copyLoupeButton(
							copyLoupeHit(event.getX(), event.getY()));
					if (selectionButtonDown != null && tmp == selectionButtonDown) {
						switch (tmp) {
						case NEXT:
							String copy = mBuffer.getTextSection(theSelection);
							ClipboardManager cpMan = (ClipboardManager) v.getContext()
									.getSystemService(Context.CLIPBOARD_SERVICE);
							cpMan.setText(copy);
							endTextSelectionMode(v);
							return true;
						case COPY:
							if (selectedSelector == theSelection.end) {
								selectedSelector = theSelection.start;
							} else {
								selectedSelector = theSelection.end;
							}
							moveWidgetToSelector(selectedSelector);
							break;
						case EXIT:
							endTextSelectionMode(v);
							return true;
						case TRIGGER:
							String phrase = mBuffer.getTextSection(theSelection);
							endTextSelectionMode(v);
							if (phrase != null && mMainWindowHandler != null) {
								mMainWindowHandler.sendMessage(
										mMainWindowHandler.obtainMessage(
												MainWindow.MESSAGE_OPEN_PHRASE_TRIGGER,
												phrase));
							}
							return true;
						default:
							break;
						}
						v.invalidate();
					}
				}
				selectionButtonDown = null;
				break;
			}
			return true;
		}
	};
	
	private int widgetCenterMovedX = 0;
	private int widgetCenterMovedY = 0;
	private int widgetCenterMoveXLast = 0;
	private int widgetCenterMoveYLast = 0;
	
	private int mWidgetX = 0;
	private int mWidgetY = 0;
	
	private SelectionCursor selectedSelector;
	private Selection theSelection;
	boolean firstPress = true;
	
	private enum SelectionWidgetButtons {
		CENTER,
		EXIT,
		COPY,
		NEXT,
		TRIGGER,
	}
	
	private SelectionWidgetButtons selectionButtonDown = null;
	
	private void calculateWidgetPosition(int startX,int startY) {
		//test to see if we can place it here.
		//add the vector to the components of the widget's center
		int newWidgetX = (int) (startX + selectionIndicatorVectorX);
		int newWidgetY = (int) ((int) (startY + selectionIndicatorVectorY));
		final int half = mSelectionIndicatorHalfDimension;
		final int viewW = this.getWidth();
		final int viewH = this.getHeight();
		
		if((newWidgetX + half) > viewW) {
			selectionIndicatorVectorX -= mOneCharWidth;
			if(selectionIndicatorVectorX < (mOneCharWidth + half)) {
				selectionIndicatorVectorX = -(selectionIndicatorVectorX+mOneCharWidth);
			}
			newWidgetX = (int) (startX + selectionIndicatorVectorX);
			
		} else if((newWidgetX - half) < 0) {
			//flip the vector
			selectionIndicatorVectorX += mOneCharWidth;
			if(selectionIndicatorVectorX > -(mOneCharWidth+half)) {
				selectionIndicatorVectorX = -(selectionIndicatorVectorX-mOneCharWidth);
			}
			newWidgetX = (int) (startX + selectionIndicatorVectorX);
		}
		
		if((newWidgetY + half) > viewH) {
			selectionIndicatorVectorY -= mPrefLineSize;
			newWidgetY = (int) (startY + selectionIndicatorVectorY);
			if(newWidgetY + half > viewH) {
				// Pull fully above the caret / bottom edge (live output case).
				selectionIndicatorVectorY = -half - Math.max(mPrefLineSize, (int) (8 * mDensity));
				newWidgetY = (int) (startY + selectionIndicatorVectorY);
			}
			
		} else if ((newWidgetY - half) < 0) {
			selectionIndicatorVectorY += mPrefLineSize;
			
			newWidgetY = (int) (startY + selectionIndicatorVectorY);
			if(newWidgetY - half < 0) {
				selectionIndicatorVectorY = +half;
				newWidgetY = (int) (startY + selectionIndicatorVectorY);
			}
		}

		// Hard clamp so the full circle stays inside the window (input bar / bottom
		// caret used to push the widget off-screen so copy appeared "broken").
		if (newWidgetX - half < 0) {
			newWidgetX = half;
		} else if (newWidgetX + half > viewW) {
			newWidgetX = Math.max(half, viewW - half);
		}
		if (newWidgetY - half < 0) {
			newWidgetY = half;
		} else if (newWidgetY + half > viewH) {
			newWidgetY = Math.max(half, viewH - half);
		}
		
		mWidgetX = newWidgetX;
		mWidgetY = newWidgetY;
		
	}
	
	private void moveWidgetToSelector(TextTree.SelectionCursor cursor) {
		
		int part1 = (int) (selectedSelector.line * mPrefLineSize + (0.5 * mPrefLineSize));
		int part2 = (int) (selectedSelector.line * mPrefLineSize - (0.5 * mPrefLineSize));
		
		
		if(part1 > mScrollback) {
			//calculate how much scroll to go to get to be true.
			//int tmp = (int) (scrollback-SCROLL_MIN);
			//int howmuch = part2 - part1;
			mScrollback = (double) part1;
		} else if(part2 < (mScrollback-SCROLL_MIN)) {
			mScrollback -= ((mScrollback-SCROLL_MIN) - part2);
		}
		
		int endx;
		int endy;
		if (avoidViewCell(selectedSelector.line, selectedSelector.column, mAvoidCellIo)) {
			endx = (int) (mAvoidCellIo[0] + 0.5f * mOneCharWidth);
			endy = (int) ((mAvoidCellIo[2] + mAvoidCellIo[3]) / 2f);
		} else {
			endx = (int) ((selectedSelector.column * mOneCharWidth) + (0.5*mOneCharWidth) - mScrollX);
			endy = bufferLineToScreenY(selectedSelector.line, (float) (0.5 * mPrefLineSize));
		}
		//widgetX = endx;
		//widgetY = endy;
		selectorCenterX = endx;
		selectorCenterY = endy;
		calculateWidgetPosition(selectorCenterX,selectorCenterY);
	}
	
	private int selectorCenterX = 0;
	private int selectorCenterY = 0;
	
	private float selectionIndicatorVectorX = 160;
	private float selectionIndicatorVectorY = 0;
	
	private boolean selectionFingerDown = false;
	private boolean scrollingEnabled = true;

/*! \page entry_points
 * \subsection OnDestroy OnDestroy
 * When the foreground process is being terimnated normally; used for memory management (freeing custom bitmaps, data, stuff that needs to be garbage collected).
 * 
 * \param none
 * 
 * \note It is difficult to know exactly what needs to be freed for garbage collection, how to do it, and wheather or not it worked. See the button window script for an example demonstrating use. The button window has many custom resources and I had run into memory issues with it when closing/opening the window a few times. It may never happen, it may happen after 100 open/close cycles, or 5, but the general trend of running the foreground process out of memory is an immediate termination of the window. So if you are in a case where you are coming back into the BlowTorch after a phone call or web browser session and it immediatly exits, this may be the culprit.
 */
		
	public void shutdown() {
		//Log.e("LUAWINDOW","SHUTTING DOWN: "+mName);
		if(mL == null) return;
		//call into lua to notify shutdown imminent.
		
		mL.getGlobal("debug");
		mL.getField(-1, "traceback");
		mL.remove(-2);
		
		Log.e("WINDOW","   Calling OnDestroy for state: " + mL.getStateId());
		
		mL.getGlobal("OnDestroy");
		Log.e("WINDOW"," getting global");
		if(mL.getLuaObject(mL.getTop()).isFunction()) {
			Log.e("WINDOW"," is function");
			int ret = mL.pcall(0, 1, -2);
			if(ret != 0) {
				Log.e("WINDOW","LUA ERROR:" + mL.getLuaObject(-1).getString());
				displayLuaError("Error in OnDestroy: "+mL.getLuaObject(-1).getString());
			}
			// Error branch used to pop neither the error object nor the
			// traceback function.
			mL.pop(2);
		} else {
			//no method.
			mL.pop(2);
		}
		// OnDestroy can remove the listeners it knows. Anything still
		// registered on this window is dropped here, then scheduled callbacks.
		removeLuaPreDrawListeners();
		callbackHandler.removeCallbacksAndMessages(null);
	}

	private void removeLuaPreDrawListeners() {
		if (mL == null) {
			return;
		}
		Object[] proxies = mL.copyProxies();
		// Siblings (the map) share this window's root. A dialog does not.
		removePreDrawListeners(getRootView(), proxies);
		View[] views = mL.copyPreDrawViews();
		for (int i = 0; i < views.length; i++) {
			if (views[i] != null) {
				// Attach merges the floating observer into the live one and kills it.
				removeFromObserver(views[i].getViewTreeObserver(), proxies);
			}
		}
		ViewTreeObserver[] observers = mL.copyPreDrawObservers();
		for (int i = 0; i < observers.length; i++) {
			removeFromObserver(observers[i], proxies);
		}
	}

	private static void removeFromObserver(ViewTreeObserver observer, Object[] proxies) {
		if (observer == null || !observer.isAlive() || proxies == null) {
			return;
		}
		for (int i = 0; i < proxies.length; i++) {
			if (proxies[i] instanceof ViewTreeObserver.OnPreDrawListener) {
				observer.removeOnPreDrawListener(
						(ViewTreeObserver.OnPreDrawListener) proxies[i]);
			}
		}
	}

	private static void removePreDrawListeners(View view, Object[] proxies) {
		if (view == null || proxies == null) {
			return;
		}
		removeFromObserver(view.getViewTreeObserver(), proxies);
		if (view instanceof ViewGroup) {
			ViewGroup group = (ViewGroup) view;
			for (int i = 0; i < group.getChildCount(); i++) {
				removePreDrawListeners(group.getChildAt(i), proxies);
			}
		}
	}
	
	public void closeLua() {
		if(mL != null) {
			mL.close();
			mL = null;
		}
	}
	
	@Override
	protected final void onMeasure(final int widthSpec, final int heightSpec) {
		int height = MeasureSpec.getSize(heightSpec);
		int width = MeasureSpec.getSize(widthSpec);
		
/*! \page entry_points
 * \subsection OnMeasure OnMeasure
 * Whenever the layout hierarchy initiates re-measuring (window hierarchy changed) this function is called, many times. There is much to know about this function. More documentation will come, but the information passed in the variables is called a measure spec. It contains the target dimension and the measurement mode. More information can be found here. <insert link>
 * 
 * \param widthspec
 * \param heightspec
 * 
 * \return width and height, see note
\par Example
\luacode
function OnMeasure(wspec,hspec)	
	if(wspec == measurespec_width and hspec == measurespec_height) then return measured_width,measured_height end
	--Note(string.format("measurespecs: %d, %d\n",wspec,hspec))
	measurespec_width = wspec
	measurespec_height = hspec
	measured_width = MeasureSpec:getSize(wspec)
	--local wmode = MeasureSpec:getMode(wspec)
	
	measured_height = MeasureSpec:getSize(hspec)
	--local hmode = MeasureSpec:getMode(hspec)
	
	function test()
		local orientation = view:getParent():getOrientation()
	end
	local ret,err = pcall(test,debug.traceback)
	if(not ret) then
		--there was a problem, but do we care
		--Note("stat widget is relative, width:"..measured_width.." height:"..measured_height.."\n")
		return measured_width,measured_height
	end
	
	
	local orientation = view:getParent():getOrientation()
	if(orientation == LinearLayout.VERTICAL) then
		view:fitFontSize(36)
		view:doFitFontSize(measured_width)
		measured_height = view:getLineSize()*view:getBuffer():getBrokenLineCount()
		
		--Note("stat widget is vertical, width:"..measured_width.." height:"..measured_height.."\n")
		return measured_width,measured_height
	else
		view:setCharacterSizes((measured_height-6)/3,2)
		measured_width = 37*view:measure("a")
		view:fitFontSize(-1)
		measured_height = view:getLineSize()*view:getBuffer():getBrokenLineCount()
		--Note("stat widget is horizontal, width:"..measured_width.." height:"..measured_height.."\n")
		return measured_width,measured_height
	end
	--end
	
	

end
\endluacode
 * 
 * \note This function expects a measured width and height value returned, e.g. return width,height is expected. If it is not supplied the window will not appear. 
 */
		if (mHasScriptOnMeasure && mL != null) {
			mL.getGlobal("debug");
			mL.getField(-1, "traceback");
			mL.remove(TOP_MINUS_TWO);
			
			mL.getGlobal("OnMeasure");
			if (mL.isFunction(-1)) {
				mL.pushNumber(widthSpec);
				mL.pushNumber(heightSpec);
				int ret = mL.pcall(2, 2, TOP_MINUS_FOUR);
				if (ret != 0) {
					displayLuaError("Error in OnMeasure:" + mL.getLuaObject(-1).getString());
					setMeasuredDimension(1, 1);
					// The error object AND the traceback function. This popped
					// only the error object, so a scripted window whose
					// OnMeasure is broken leaked a slot per layout pass.
					mL.pop(2);
					return;
				} else {
					int retHeight = (int) mL.getLuaObject(-1).getNumber();
					int retWidth = (int) mL.getLuaObject(TOP_MINUS_TWO).getNumber();
					// Two results plus the traceback function. Popping 2 left
					// the traceback behind on every measure pass — the success
					// path, so this grew during ordinary layout.
					mL.pop(3);
					setMeasuredDimension(retWidth, retHeight);
					return;
				}
			} else {
				mL.pop(2);
			}
		}
		int hspec = MeasureSpec.getMode(heightSpec);
		if (width != mWidth) {
			doFitFontSize(width);
		}
		switch(hspec) {
		case MeasureSpec.AT_MOST:
			break;
		case MeasureSpec.EXACTLY:
			break;
		case MeasureSpec.UNSPECIFIED:
			height = (mBuffer.getBrokenLineCount() * mPrefLineSize) + mPrefLineExtra;
			break;
		default:
			break;
		}
		
		setMeasuredDimension(width, height);
		
	}
	
	protected void onSizeChanged(int w,int h,int oldw,int oldh) {
		boolean dofit = false;
		if(mWidth != w) {
			dofit = true;
		}
		mWidth = w;
		mHeight = h;
		if(dofit) {
			doFitFontSize(mWidth);
		}
		calculateCharacterFeatures(mWidth,mHeight);
		

		//int diff = oldh - h;
		//scrollback -= diff;
		if(mScrollback == SCROLL_MIN) {
			SCROLL_MIN = contentHeight()-(double)(5*Window.this.getResources().getDisplayMetrics().density);
			mScrollback = SCROLL_MIN;
		} else {
			//we have to calculate the new scrollback position.
			double oldmin = SCROLL_MIN;
			SCROLL_MIN = contentHeight()-(double)(5*Window.this.getResources().getDisplayMetrics().density);
			mScrollback -= oldmin - SCROLL_MIN;
		}
		
		//if(the_tree.getBrokenLineCount() <= CALCULATED_LINESINWINDOW) {
		//	scrollback = 0.0;
		//}

		
		layoutHomeWidgetRect();
		
		Float foo = new Float(0);
		//foo.
		
/*! \page entry_points
 * \subsection OnSizeChanged OnSizeChanged
 * If the window's size changes this function is called.
 * 
 * \param new width
 * \param new height
 * \param old width
 * \param old height
 * 
 * \return none
\par Example
\luacode
function OnSizeChanged(w,h,oldw,oldh)
	Note("Window starting OnSizeChanged()")
	if(w == 0 and h == 0) then
		draw = false
	end
end
\endluacode
 * 
 */
		
		if(mL == null || !hasOnSizeChanged) return;
		callLuaOnSizeChanged(w, h, oldw, oldh);
		this.invalidate();
	}

	private void callLuaOnSizeChanged(int w, int h, int oldw, int oldh) {
		if (mL == null || !hasOnSizeChanged) {
			return;
		}
		mL.getGlobal("debug");
		mL.getField(mL.getTop(), "traceback");
		mL.remove(-2);
		mL.getGlobal("OnSizeChanged");
		if(mL.getLuaObject(mL.getTop()).isFunction()) {
			mL.pushString(Integer.toString(w));
			mL.pushString(Integer.toString(h));
			mL.pushString(Integer.toString(oldw));
			mL.pushString(Integer.toString(oldh));
			int ret = mL.pcall(4, 1, -6);
			if(ret != 0) {
				displayLuaError("Window("+mName+") OnSizeChangedError: " + mL.getLuaObject(-1).getString());
			}
			// Error branch used to pop neither the error object nor the
			// traceback function.
			mL.pop(2);
		} else {
			hasOnSizeChanged = false;
			mL.pop(2);
		}
	}
	boolean hasOnSizeChanged = true;
	
	/**
	 * Place the jump-to-live chevron at bottom-right, above the overflow FAB.
	 * Newest-at-top only flips the arrow direction when drawing.
	 */
	private void layoutHomeWidgetRect() {
		int size = (int) (45 * mDensity);
		int margin = (int) (4 * mDensity);
		int clear = (int) (56 * mDensity);
		mHomeWidgetRect.set(mWidth - size - margin,
				mHeight - size - clear,
				mWidth - margin,
				mHeight - clear);
	}

	/** Dark bluish chevron: jump to live. Points down, or up when newest-at-top. */
	private void drawJumpChevron(final Canvas c) {
		Rect r = mHomeWidgetRect;
		float cx = r.exactCenterX();
		float cy = r.exactCenterY();
		float w = r.width() * 0.28f;
		float h = r.height() * 0.18f;
		mJumpPath.reset();
		if (mNewestAtTop) {
			mJumpPath.moveTo(cx, cy - h);
			mJumpPath.lineTo(cx + w, cy + h * 0.55f);
			mJumpPath.lineTo(cx - w, cy + h * 0.55f);
		} else {
			mJumpPath.moveTo(cx, cy + h);
			mJumpPath.lineTo(cx + w, cy - h * 0.55f);
			mJumpPath.lineTo(cx - w, cy - h * 0.55f);
		}
		mJumpPath.close();
		mJumpPaint.setStyle(Paint.Style.FILL);
		mJumpPaint.setColor(0xBB2A4A6E);
		c.drawPath(mJumpPath, mJumpPaint);
	}

	/**
	 * Arrival time of this logical line, on the right of its first visual row.
	 * Paint-only: not in the tree, so wrap / triggers / copy stay unchanged.
	 * Drawn on the hardware canvas after a tile blit so toggling does not
	 * require baking the stamp into the tile.
	 */
	private void drawLineStamp(final Canvas hw, final Line l, final float y0) {
		if (!mLineStamps || hw == null || l == null) {
			return;
		}
		long at = l.getReceivedAt();
		if (at <= 0L) {
			return;
		}
		String label = TimestampFormat.lineLabel(at, mLineStampsFields);
		if (label.length() == 0) {
			return;
		}
		float baseline = screenBaselineY(y0);
		float size = Math.max(8f * mDensity, mPrefLineSize * 0.7f);
		mWhenPaint.setTextSize(size);
		mWhenPaint.setTypeface(Typeface.SANS_SERIF);
		mWhenPaint.setTextAlign(Paint.Align.RIGHT);
		float pad = 3f * mDensity;
		float textX = mWidth - 4f * mDensity;
		float w = mWhenPaint.measureText(label);
		int scrim = mLightPaper
				? android.graphics.Color.argb(0xA0, 0xE8, 0xE4, 0xDC)
				: android.graphics.Color.argb(0xB0, 0x10, 0x14, 0x1C);
		mWhenPaint.setColor(scrim);
		hw.drawRect(textX - w - pad, baseline - size + 1f, textX + pad * 0.4f,
				baseline + 3f * mDensity, mWhenPaint);
		int ink = android.graphics.Color.argb(0xFF, 0x8A, 0xA4, 0xC0);
		if (mLightPaper) {
			ink = LightPaper.remapForeground(ink, true, false, mLightPaperShade);
		}
		mWhenPaint.setColor(ink);
		hw.drawText(label, textX, baseline, mWhenPaint);
	}

	/**
	 * Date of the text on screen, plus a short position mark, to the left of
	 * the overflow ⋮. Off the live edge only — the caller already checked.
	 */
	private void drawWhenCluster(final Canvas c) {
		long stamp = viewportStampMillis();
		String label = stamp > 0L
				? LineStamp.overlayLabel(stamp, System.currentTimeMillis()) : "";
		float f = mScrollDatesOpacity / 100f;
		int dateA = Math.max(0, Math.min(255, Math.round(255f * f)));
		int trackA = Math.max(0, Math.min(255, Math.round(0x44 / 0.75f * f)));
		int thumbA = Math.max(0, Math.min(255, Math.round(0xCC / 0.75f * f)));
		int margin = (int) (4 * mDensity);
		int fab = (int) (48 * mDensity);
		int gap = (int) (6 * mDensity);
		int trackW = Math.max(2, (int) (3 * mDensity));
		int trackH = (int) (28 * mDensity);
		float clusterCy = mHeight - margin - fab / 2f;
		int sliderRight = mWidth - margin - fab - gap;
		int sliderLeft = sliderRight - trackW;
		int sliderTop = Math.round(clusterCy - trackH / 2f);
		int sliderBottom = sliderTop + trackH;
		mWhenPaint.setTextSize(11f * mDensity);
		mWhenPaint.setTypeface(Typeface.SANS_SERIF);
		mWhenPaint.setTextAlign(Paint.Align.RIGHT);
		float textX = sliderLeft - gap;
		float textY = clusterCy + mWhenPaint.getTextSize() * 0.35f;
		if (label.length() > 0) {
			mWhenPaint.setColor(android.graphics.Color.argb(dateA, 0x8A, 0xA4, 0xC0));
			c.drawText(label, textX, textY, mWhenPaint);
		}
		mWhenPaint.setColor(android.graphics.Color.argb(trackA, 0x2A, 0x4A, 0x6E));
		c.drawRect(sliderLeft, sliderTop, sliderRight, sliderBottom, mWhenPaint);
		float total = Math.max(1f, (float) (mBuffer.getBrokenLineCount() * mPrefLineSize));
		float window = Math.max(1f, (float) contentHeight());
		float maxScroll = Math.max(1f, total - window);
		float fromLive = (float) Math.max(0, mScrollback - SCROLL_MIN);
		float pos = Math.min(1f, fromLive / maxScroll);
		// pos 0 = live edge. Live text sits at the bottom of the window, so
		// the thumb belongs at the bottom of the track (flipped when newest-at-top).
		if (!mNewestAtTop) {
			pos = 1f - pos;
		}
		int thumbH = Math.max(trackW * 2, (int) (trackH * (window / total)));
		if (thumbH > trackH) {
			thumbH = trackH;
		}
		int travel = trackH - thumbH;
		int thumbTop = sliderTop + (int) (pos * travel);
		mWhenPaint.setColor(android.graphics.Color.argb(thumbA, 0x3A, 0x5F, 0x8A));
		c.drawRect(sliderLeft, thumbTop, sliderRight, thumbTop + thumbH, mWhenPaint);
	}

	/** Stamp of the line at the centre of the viewport, or 0. */
	private long viewportStampMillis() {
		if (mBuffer == null || mPrefLineSize <= 0) {
			return 0L;
		}
		int skip = (int) Math.max(0, (mScrollback - SCROLL_MIN) / mPrefLineSize)
				+ Math.max(0, mCalculatedLinesInWindow / 2);
		for (TextTree.Line line : mBuffer.getLines()) {
			int rows = 1 + line.getBreaks();
			if (skip < rows) {
				return line.getReceivedAt();
			}
			skip -= rows;
		}
		return 0L;
	}

	private void doScrollDown(boolean repeat) {
		//Log.e("FOO","do scroll down");
		selectedSelector.line -= 1;
		if(selectedSelector.line < 0) {
			selectedSelector.line = 0;
			repeat = false;
		} else {
			if (mNewestAtTop) {
				// Newer lines sit toward the top.
				int remainder = ((int) (mScrollback - SCROLL_MIN) % mPrefLineSize) - mPrefLineSize;
				selectorCenterY -= mPrefLineSize;
				if (selectorCenterY - mPrefLineSize < remainder) {
					selectorCenterY += mPrefLineSize;
					mScrollback -= mPrefLineSize;
				}
			} else {
				int remainder = ((int)(mScrollback-SCROLL_MIN) % mPrefLineSize) + mPrefLineSize;
				selectorCenterY += mPrefLineSize;
				if(selectorCenterY > this.getHeight() - remainder) {
					selectorCenterY -= mPrefLineSize;
					mScrollback -= mPrefLineSize;
				}
			}
			calculateWidgetPosition(selectorCenterX,selectorCenterY);
		}
	
		this.invalidate();
		if(repeat) {
			mHandler.sendEmptyMessageDelayed(MESSAGE_SCROLLDOWN,mScrollRepeatRate);
		} else {
			mHandler.removeMessages(MESSAGE_SCROLLDOWN);
		}
	}
	
	private void doScrollUp(boolean repeat) {
		//Log.e("FOO","do scroll up");
		selectedSelector.line += 1;
		if(selectedSelector.line == mBuffer.getBrokenLineCount()) {
			selectedSelector.line -= 1;
			repeat = false;
		} else {
			if (mNewestAtTop) {
				// Older lines sit toward the bottom.
				int remainder = ((int) (mScrollback - SCROLL_MIN) % mPrefLineSize) + mPrefLineSize;
				selectorCenterY += mPrefLineSize;
				if (selectorCenterY > this.getHeight() - remainder) {
					selectorCenterY -= mPrefLineSize;
					mScrollback += mPrefLineSize;
				}
			} else {
				int remainder = ((int)(mScrollback-SCROLL_MIN) % mPrefLineSize)-mPrefLineSize;
				selectorCenterY -= mPrefLineSize;
				if(selectorCenterY - (mPrefLineSize) < remainder) {
					selectorCenterY = selectorCenterY + mPrefLineSize;
					mScrollback += mPrefLineSize;
				}
			}
			calculateWidgetPosition(selectorCenterX,selectorCenterY);
		}
		this.invalidate();
		if(repeat) {
			mHandler.sendEmptyMessageDelayed(MESSAGE_SCROLLUP,mScrollRepeatRate);
		} else {
			mHandler.removeMessages(MESSAGE_SCROLLUP);
		}
	}
	
	private void doScrollLeft(boolean repeat) {
		boolean movedCol = false;
		if (selectedSelector.column > 0) {
			selectedSelector.column -= 1;
			movedCol = true;
		}
		boolean panned = false;
		if (mScrollX > 0f && CopyLoupeLayout.discAgainstLeft(mWidgetX,
				mSelectionIndicatorHalfDimension)) {
			panned = scrollHorizontallyBy(-mOneCharWidth);
		}
		if (!panned && movedCol) {
			selectorCenterX -= mOneCharWidth;
			calculateWidgetPosition(selectorCenterX, selectorCenterY);
		}
		this.invalidate();
		if(repeat) {
			mHandler.sendEmptyMessageDelayed(MESSAGE_SCROLLLEFT,mScrollRepeatRate);
		}else {
			mHandler.removeMessages(MESSAGE_SCROLLLEFT);
		}
	}
	
	private void doScrollRight(boolean repeat) {
		selectedSelector.column += 1;
		boolean panned = false;
		if (maxScrollX() > 0f && CopyLoupeLayout.discAgainstRight(mWidgetX,
				mSelectionIndicatorHalfDimension, getWidth())) {
			panned = scrollHorizontallyBy(mOneCharWidth);
		}
		if (!panned) {
			selectorCenterX += mOneCharWidth;
			calculateWidgetPosition(selectorCenterX, selectorCenterY);
			this.invalidate();
		}
		if(repeat) {
			mHandler.sendEmptyMessageDelayed(MESSAGE_SCROLLRIGHT, mScrollRepeatRate);
		}else {
			mHandler.removeMessages(MESSAGE_SCROLLRIGHT);
		}
	}
	
	public boolean isTextSelectionEnabled() {
		return mTextSelectionEnabled;
	}



	public void setTextSelectionEnabled(boolean textSelectionEnabled) {
		this.mTextSelectionEnabled = textSelectionEnabled;
		//Log.e("sfdsf","setting text selection enabled="+textSelectionEnabled);
	}
	
	public void setScrollingEnabled(boolean scrollingEnabled) {
		this.scrollingEnabled  = scrollingEnabled;
	}
	
	public boolean isScrollingEnabled() {
		return this.scrollingEnabled;
	}

	/** Options → Window → Keep text still with keyboard */
	public boolean isImeKeepText() {
		return mImeKeepText;
	}

	public boolean isCutoutPortrait() {
		return mCutoutPortrait;
	}

	public boolean isCutoutLandscape() {
		return mCutoutLandscape;
	}

	public void jumpToStart() {
		mScrollback = SCROLL_MIN;
		stopFling();
		this.invalidate();
	}

	/** Button Lua asks this before {@link #jumpToStart}. A scroll line stays put. */
	public boolean scrollKeepsPlace(final String line) {
		return ScrollStep.keepsPlace(line);
	}



	
	public void populateMenu(Menu menu) {
		if(mL == null) return;
		mL.getGlobal("debug");
		mL.getField(-1, "traceback");
		mL.remove(-2);
/*! \page entry_points
 * \subsection PopulateMenu PopulateMenu
 * Called during the activity creation process. [I think] Before OnCreate is called, but after the plugin windows have been loaded and the script bodies run.
 * 
 * \param menu android.menu.Menu that is the menu for the foreground window activity.
\par Example
\luacode
menucallback = {}

function menucallback.onMenuItemClick(item)
	Note("menu item clicked")
	
	--this function must return true if it consumes the click event.
	return true
end
menucallback_cb = luajava.createProxy("android.view.MenuItem$OnMenuItemClickListener",menucallback)

 
function PopulateMenu(menu)
 	--see android Menu documentation, menu:add() returns an android.menu.MenuItem
 	--that can be manipulated to have a drawable (more sample code coming soon)
 	--and can be configured for Android 4.0 (ICS)+ features.
 	item = menu:add(0,401,401,"Ex Button Sets")
	item:setOnMenuItemClickListener(buttonsetMenuClicked_cb)
end
 
\endluacode
 * \note Need some example code. It is necessary to create and attach menu items to the top level menu. This is how the button window script attaches its menu item into the top level list.
 *  \tableofcontents
 */
		mL.getGlobal("PopulateMenu");
		if(mL.getLuaObject(-1).isFunction()) {
			mL.pushJavaObject(menu);
			int ret = mL.pcall(1, 1, -3);
			if(ret != 0) {
				displayLuaError("Error in PopulateMenu:"+mL.getLuaObject(-1).getString());
			} else {
				mL.pop(2);
			}
		} else {
			mL.pop(2);
		}
	}

	public boolean checkSupports(String function) {
		if(mL != null) {
			mL.getGlobal(function);
			
			boolean ret = mL.isFunction(-1);
			mL.pop(1);
			return ret;
		}
		return false;
	}

	public boolean jumpsOnSend() {
		return mJumpOnSend;
	}

	public int getLineSize() {
		return mPrefLineSize;
	}
	
	public void fitFontSize(int chars) {
		//Log.e("LUA","SETTING FITCHARS:"+chars);
		mFitChars = chars;
	}
		
	public void doFitFontSize(int width) {
		if(mFitChars < 0) return;
		//Log.e("LUA","DOING THE FIT ROUTINE: "+mWidth+" chars:"+fitChars + " for window: "+this.getName());
		int windowWidth = width;
		//int windowWidth = service.getResources().getDisplayMetrics().widthPixels;
		//if(service.getResources().getDisplayMetrics().heightPixels > windowWidth) {
		//	windowWidth = service.getResources().getDisplayMetrics().heightPixels;
		//}
		float fontSize = 8.0f;
		float delta = 1.0f;
		Paint p = new Paint();
		p.setTextSize(8.0f);
		//p.setTypeface(Typeface.createFromFile(service.getFontName()));
		p.setTypeface(Typeface.MONOSPACE);
		boolean done = false;
		
		float charWidth = p.measureText("A");
		float charsPerLine = windowWidth / charWidth;
		
		if(charsPerLine < mFitChars) {
			//for QVGA screens, this test will always fail on the first step.
			done = true;
		} else {
			fontSize += delta;
			p.setTextSize(fontSize);
		}
		
		while(!done) {
			charWidth = p.measureText("A");
			charsPerLine = windowWidth / charWidth;
			if(Math.floor(charsPerLine) <= mFitChars) {
				done = true;
				fontSize -= delta; //return to the previous font size that produced > 80 characters.
			} else {
				fontSize += delta;
				p.setTextSize(fontSize);
			}
		}
		
		mPrefFontSize = (int) fontSize;
		mPrefLineSize = mPrefFontSize + mPrefLineExtra;
		calculateCharacterFeatures(mWidth,mHeight);
		//return (int)fontSize;
	}

	public TextTree getBuffer() {
		return mBuffer;
	}
	
	public double measure(String str) {
		return featurePaint.measureText(str);
	}
}

