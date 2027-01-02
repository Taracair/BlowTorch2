package com.resurrection.blowtorch2.lib.mapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Draws map tiles on a pan/zoomable grid with exit arrows/labels and
 * current-room highlight.
 */
public class MapperView extends View {

	public interface TileInteractionListener {
		void onTileTap(MapTile tile);
		void onTileLongPress(MapTile tile);
		/** Double-tap a tile (Set as Here). */
		void onTileDoubleTap(MapTile tile);
		/** Empty grid cell tapped (Draw mode). */
		void onEmptyTap(int gridX, int gridY);
		/** Empty grid cell long-pressed (Draw mode). */
		void onEmptyLongPress(int gridX, int gridY);
		/** Tile dragged to a new grid cell (long-press + drag). */
		void onTileDragEnd(MapTile tile, int gridX, int gridY);
		/**
		 * User tapped an overflow link label (more than
		 * {@link #MAX_VISIBLE_LINK_LABELS} commands on one edge).
		 */
		void onLinkCommandsTap(MapTile from, MapTile to, List<String> commands);
		/**
		 * User tapped an inter-level exit badge (▲/▼/◆) on a tile.
		 * {@code dest} is the exit destination on another level.
		 */
		void onInterLevelExitTap(MapTile from, MapExit exit, MapTile dest);
		/** Both fingers down and up, without a pinch. */
		void onTwoFingerTap();
	}

	private static final float BASE_TILE = 56f;
	private static final float MIN_SCALE = 0.35f;
	private static final float MAX_SCALE = 3.5f;
	/** Step factor for {@link #zoomIn()}/{@link #zoomOut()} (CLI / buttons). */
	private static final float ZOOM_STEP = 1.25f;
	/** Grid pitch multiplier when Paths layout is on (space for arrows). */
	private static final float PATHS_PITCH = 1.75f;
	/**
	 * Packed pitch — thin gutter for shaft + arrowheads (cardinals and diagonals)
	 * without looking like spread layout.
	 */
	private static final float PACK_PITCH = 1.22f;
	/** Drawn tile body as a fraction of the cell (Paths leaves a wide gutter). */
	private static final float PATHS_BODY_FRAC = 0.48f;
	private static final float PACK_BODY_FRAC = 0.72f;
	/** Show this many walk words on an edge before collapsing to “+N”. */
	public static final int MAX_VISIBLE_LINK_LABELS = 2;

	private static final class LinkBadge {
		final RectF bounds = new RectF();
		final String fromId;
		final String toId;
		final List<String> commands;

		LinkBadge(String fromId, String toId, List<String> commands) {
			this.fromId = fromId;
			this.toId = toId;
			this.commands = commands;
		}
	}

	/** Kind of cross-level exit badge drawn on a tile body. */
	private enum InterLevelKind {
		UP, DOWN, SPECIAL
	}

	private static final class InterLevelBadge {
		final RectF bounds = new RectF();
		final String fromId;
		final MapExit exit;
		final String destId;
		final InterLevelKind kind;

		InterLevelBadge(String fromId, MapExit exit, String destId, InterLevelKind kind) {
			this.fromId = fromId;
			this.exit = exit;
			this.destId = destId;
			this.kind = kind;
		}
	}

	private final Paint tileFill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint tileStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint currentFill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint selectedStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
	private final Paint exitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint linkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint linkLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint linkLabelBg = new Paint(Paint.ANTI_ALIAS_FLAG);
	/**
	 * Links whose drawn line does not mean what the command means -- a {@code w}
	 * that lands diagonally because the world does not fit a grid. Amber, solid
	 * (it has been walked), and routed along the axes rather than straight, so
	 * the diagonal is never read as a diagonal move.
	 */
	private final Paint mismatchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	/** Same amber, solid: a dash effect on a filled arrow head eats the head. */
	private final Paint mismatchHeadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	/**
	 * Exits nobody has walked yet -- listed by the game, or a reverse the mapper
	 * assumed. Drawn dim and quiet: they are claims, not knowledge, and they
	 * must not shout louder than a link known to be real but drawn crookedly.
	 */
	private final Paint unverifiedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint unverifiedHeadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	/** Dash lengths are in pixels, so the effect is rebuilt when zoom changes. */
	private float dashBuiltForScale = -1f;
	private DashPathEffect dashEffect;
	private final Path elbowPath = new Path();
	private final Paint specialPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint interUpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint interDownPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint interSpecialPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint interBadgeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint interLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint bgPaint = new Paint();
	private final Paint gridPaint = new Paint();
	private final Paint dragGhostFill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint dragGhostStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint pathHighlightFill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint pathHighlightStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF tmpRect = new RectF();
	private final Path arrowPath = new Path();
	/** {@link #tiles} by id: every frame looks up both ends of every exit. */
	private final Map<String, MapTile> drawnById = new HashMap<String, MapTile>();
	/** Exits between two rooms of the drawn floor, in room order. */
	private final List<DrawnLink> drawnLinks = new ArrayList<DrawnLink>();

	private static final class DrawnLink {
		final MapTile from;
		final MapTile to;
		final MapExit exit;

		DrawnLink(MapTile from, MapTile to, MapExit exit) {
			this.from = from;
			this.to = to;
			this.exit = exit;
		}
	}

	/** First room in each cell of the drawn floor. */
	private final Map<Long, MapTile> drawnByCell = new HashMap<Long, MapTile>();
	private final List<LinkBadge> linkBadges = new ArrayList<LinkBadge>();
	/**
	 * Label boxes already put down this frame. Links are labelled at their own
	 * midpoint, and midpoints collide -- two directions of one link share theirs
	 * exactly, and neighbouring links land close enough to overlap. Each new
	 * label is stepped aside until it sits clear of these.
	 */
	private final BoxIndex placedLabels = new BoxIndex();
	private final List<InterLevelBadge> interLevelBadges = new ArrayList<InterLevelBadge>();
	private boolean markNotes;
	private final Path notePath = new Path();
	private final Paint notePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final java.util.HashSet<String> pathHighlightIds = new java.util.HashSet<String>();

	private final ScaleGestureDetector scaleDetector;
	private final GestureDetector gestureDetector;

	private List<MapTile> tiles = new ArrayList<MapTile>();
	/** Full-map id→tile index for resolving exits to other levels. */
	private Map<String, MapTile> tileById = new HashMap<String, MapTile>();
	/** Full-map id→level for index / name lookups. */
	private Map<String, MapLevel> levelById = new HashMap<String, MapLevel>();
	private String currentTileId;
	private String selectedTileId;
	private TileInteractionListener listener;

	private float scale = 1f;
	private float offsetX;
	private float offsetY;
	private boolean followMode = true;
	private boolean centeredOnce;
	private boolean showGrid;
	/**
	 * When true, cells are spaced apart so exit arrows/labels fit between tiles.
	 * When false (Pack), tiles sit nearly adjacent.
	 */
	private boolean pathsLayout = true;
	/** Draw exit command labels on arrows (spread and packed). */
	private boolean showLinkLabels = true;
	/** When true, long-press on a tile starts reposition drag. */
	private boolean tileDragEnabled = true;
	private boolean tileDragging;
	private MapTile draggingTile;
	private int dragGridX;
	private int dragGridY;

	private float lastPanX;
	private float lastPanY;
	private boolean panning;
	private boolean scaling;
	/**
	 * True once a second finger joined this gesture. Blocks long-press tile
	 * menus / drag so pinch-zoom is not interrupted.
	 */
	private boolean multiTouchActive;
	private final TwoFingerTap twoFingerTap = new TwoFingerTap();
	private final int touchSlop;
	private float downX;
	private float downY;
	private float offsetAtDownX;
	private float offsetAtDownY;
	private boolean followAtDown;
	private float fingerX0;
	private float fingerY0;
	private float fingerX1;
	private float fingerY1;
	private final Handler handler = new Handler(Looper.getMainLooper());

	public MapperView(Context context) {
		this(context, null);
	}

	public MapperView(Context context, AttributeSet attrs) {
		this(context, attrs, 0);
	}

	public MapperView(Context context, AttributeSet attrs, int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
		tileFill.setColor(0xFF2A3A4A);
		tileFill.setStyle(Paint.Style.FILL);
		tileStroke.setColor(0xFF8AA0B8);
		tileStroke.setStyle(Paint.Style.STROKE);
		tileStroke.setStrokeWidth(2f);
		currentFill.setColor(0xFF3D6B4F);
		currentFill.setStyle(Paint.Style.FILL);
		selectedStroke.setColor(0xFFE8C547);
		selectedStroke.setStyle(Paint.Style.STROKE);
		selectedStroke.setStrokeWidth(3.5f);
		textPaint.setColor(0xFFEEEEEE);
		textPaint.setTextAlign(Paint.Align.LEFT);
		exitPaint.setColor(0xFFB8D4FF);
		exitPaint.setStrokeWidth(3f);
		exitPaint.setStyle(Paint.Style.STROKE);
		linkPaint.setColor(0xFF9EC5FF);
		linkPaint.setStrokeWidth(2.5f);
		linkPaint.setStyle(Paint.Style.STROKE);
		linkPaint.setStrokeCap(Paint.Cap.ROUND);
		mismatchPaint.setColor(0xFFFFB454);
		mismatchPaint.setStrokeWidth(2.5f);
		mismatchPaint.setStyle(Paint.Style.STROKE);
		mismatchPaint.setStrokeCap(Paint.Cap.ROUND);
		mismatchPaint.setStrokeJoin(Paint.Join.ROUND);
		mismatchHeadPaint.setColor(0xFFFFB454);
		mismatchHeadPaint.setStyle(Paint.Style.FILL);
		unverifiedPaint.setColor(0x888C97A8);
		unverifiedPaint.setStrokeWidth(2.5f);
		unverifiedPaint.setStyle(Paint.Style.STROKE);
		unverifiedPaint.setStrokeCap(Paint.Cap.ROUND);
		unverifiedPaint.setStrokeJoin(Paint.Join.ROUND);
		unverifiedHeadPaint.setColor(0x888C97A8);
		unverifiedHeadPaint.setStyle(Paint.Style.FILL);
		linkLabelPaint.setColor(0xFFF0F6FF);
		linkLabelPaint.setTextAlign(Paint.Align.CENTER);
		linkLabelBg.setColor(0xCC102030);
		linkLabelBg.setStyle(Paint.Style.FILL);
		specialPaint.setColor(0xFFFFB060);
		specialPaint.setStyle(Paint.Style.FILL);
		interUpPaint.setColor(0xFF5ED4E8);
		interUpPaint.setStyle(Paint.Style.FILL);
		interUpPaint.setTextAlign(Paint.Align.CENTER);
		interDownPaint.setColor(0xFFE8B84A);
		interDownPaint.setStyle(Paint.Style.FILL);
		interDownPaint.setTextAlign(Paint.Align.CENTER);
		interSpecialPaint.setColor(0xFFFF8C40);
		interSpecialPaint.setStyle(Paint.Style.FILL);
		interSpecialPaint.setTextAlign(Paint.Align.CENTER);
		interBadgeBg.setColor(0xAA102030);
		interBadgeBg.setStyle(Paint.Style.FILL);
		interLabelPaint.setColor(0xFFD0E8F0);
		interLabelPaint.setTextAlign(Paint.Align.CENTER);
		bgPaint.setColor(0x00000000);
		gridPaint.setColor(0x33FFFFFF);
		gridPaint.setStrokeWidth(1f);
		gridPaint.setStyle(Paint.Style.STROKE);
		dragGhostFill.setColor(0x66E8C547);
		dragGhostFill.setStyle(Paint.Style.FILL);
		dragGhostStroke.setColor(0xFFE8C547);
		dragGhostStroke.setStyle(Paint.Style.STROKE);
		dragGhostStroke.setStrokeWidth(3f);
		notePaint.setColor(0xFFFFD54F);
		pathHighlightFill.setColor(0x443D7AB8);
		pathHighlightFill.setStyle(Paint.Style.FILL);
		pathHighlightStroke.setColor(0xFF6EB0FF);
		pathHighlightStroke.setStyle(Paint.Style.STROKE);
		pathHighlightStroke.setStrokeWidth(3f);

		scaleDetector = new ScaleGestureDetector(context,
				new ScaleGestureDetector.SimpleOnScaleGestureListener() {
					@Override
					public boolean onScaleBegin(ScaleGestureDetector detector) {
						scaling = true;
						panning = false;
						followMode = false;
						return true;
					}

					@Override
					public boolean onScale(ScaleGestureDetector detector) {
						float focusX = detector.getFocusX();
						float focusY = detector.getFocusY();
						float prev = scale;
						float next = clamp(prev * detector.getScaleFactor(), MIN_SCALE, MAX_SCALE);
						if (prev <= 0f || Math.abs(next - prev) < 0.0001f) {
							return true;
						}
						float worldX = (focusX - offsetX) / prev;
						float worldY = (focusY - offsetY) / prev;
						scale = next;
						offsetX = focusX - worldX * scale;
						offsetY = focusY - worldY * scale;
						invalidate();
						return true;
					}

					@Override
					public void onScaleEnd(ScaleGestureDetector detector) {
						scaling = false;
						invalidate();
					}
				});

		gestureDetector = new GestureDetector(context,
				new GestureDetector.SimpleOnGestureListener() {
					@Override
					public boolean onDown(MotionEvent e) {
						return true;
					}

					@Override
					public boolean onSingleTapConfirmed(MotionEvent e) {
						InterLevelBadge inter = hitInterLevelBadge(e.getX(), e.getY());
						if (inter != null && listener != null && inter.exit != null) {
							MapTile from = findTile(inter.fromId);
							if (from != null) {
								MapTile dest = resolveTile(inter.destId);
								boolean portal = inter.exit.getTargetMap() != null
										&& inter.exit.getTargetMap().trim().length() > 0;
								// Cross-map portals may use self as toId; still fire.
								if (dest != null || portal) {
									selectedTileId = from.getId();
									invalidate();
									listener.onInterLevelExitTap(from, inter.exit, dest);
									return true;
								}
							}
						}
						LinkBadge badge = hitLinkBadge(e.getX(), e.getY());
						if (badge != null && listener != null) {
							MapTile from = findTile(badge.fromId);
							MapTile to = findTile(badge.toId);
							if (from != null && to != null) {
								listener.onLinkCommandsTap(from, to,
										new ArrayList<String>(badge.commands));
								return true;
							}
						}
						MapTile tile = hitTest(e.getX(), e.getY());
						if (tile != null) {
							selectedTileId = tile.getId();
							invalidate();
							if (listener != null) {
								listener.onTileTap(tile);
							}
							return true;
						}
						if (listener != null) {
							int[] g = screenToGrid(e.getX(), e.getY());
							listener.onEmptyTap(g[0], g[1]);
						}
						return true;
					}

					@Override
					public void onLongPress(MotionEvent e) {
						// Only single-finger hold opens tile edit / drag.
						if (multiTouchActive || scaling) {
							return;
						}
						MapTile tile = hitTest(e.getX(), e.getY());
						if (tile != null) {
							selectedTileId = tile.getId();
							if (tileDragEnabled) {
								tileDragging = true;
								draggingTile = tile;
								int[] g = screenToGrid(e.getX(), e.getY());
								dragGridX = g[0];
								dragGridY = g[1];
								panning = false;
								invalidate();
								return;
							}
							invalidate();
							if (listener != null) {
								listener.onTileLongPress(tile);
							}
							return;
						}
						if (listener != null) {
							int[] g = screenToGrid(e.getX(), e.getY());
							listener.onEmptyLongPress(g[0], g[1]);
						}
					}

					@Override
					public boolean onDoubleTap(MotionEvent e) {
						MapTile tile = hitTest(e.getX(), e.getY());
						if (tile != null) {
							selectedTileId = tile.getId();
							invalidate();
							if (listener != null) {
								listener.onTileDoubleTap(tile);
							}
							return true;
						}
						centerOnCurrentTile(true);
						return true;
					}
				});
	}

	public void setTileInteractionListener(TileInteractionListener listener) {
		this.listener = listener;
	}

	public void setTiles(List<MapTile> tiles) {
		this.tiles = tiles != null ? new ArrayList<MapTile>(tiles) : new ArrayList<MapTile>();
		drawnById.clear();
		drawnByCell.clear();
		for (MapTile tile : this.tiles) {
			if (tile != null && !drawnByCell.containsKey(cellKey(tile.getGridX(), tile.getGridY()))) {
				drawnByCell.put(cellKey(tile.getGridX(), tile.getGridY()), tile);
			}
			if (tile != null && tile.getId() != null && !drawnById.containsKey(tile.getId())) {
				drawnById.put(tile.getId(), tile);
			}
		}
		drawnLinks.clear();
		for (MapTile tile : this.tiles) {
			if (tile == null || tile.getExits() == null) {
				continue;
			}
			for (MapExit exit : tile.getExits()) {
				MapTile dest = exit != null && exit.getCommand() != null
						? findTile(exit.getToId()) : null;
				if (dest != null) {
					drawnLinks.add(new DrawnLink(tile, dest, exit));
				}
			}
		}
		if (!centeredOnce && currentTileId != null) {
			handler.post(new Runnable() {
				@Override
				public void run() {
					centerOnCurrentTile(false);
					centeredOnce = true;
				}
			});
		}
		invalidate();
	}

	/**
	 * Full-map tile id→tile lookup so exits can resolve destinations on other
	 * levels (current {@link #setTiles} list is level-filtered).
	 */
	public void setTileIndex(Map<String, MapTile> byId) {
		this.tileById = byId != null
				? new HashMap<String, MapTile>(byId)
				: new HashMap<String, MapTile>();
		invalidate();
	}

	/**
	 * Full-map level id→level lookup for index comparison and badge labels.
	 */
	public void setLevelIndex(Map<String, MapLevel> byId) {
		this.levelById = byId != null
				? new HashMap<String, MapLevel>(byId)
				: new HashMap<String, MapLevel>();
		invalidate();
	}

	public void setCurrentTileId(String currentTileId) {
		String prev = this.currentTileId;
		this.currentTileId = currentTileId;
		if (followMode && currentTileId != null
				&& (prev == null || !prev.equals(currentTileId))) {
			centerOnCurrentTile(false);
		}
		invalidate();
	}

	public void setSelectedTileId(String selectedTileId) {
		this.selectedTileId = selectedTileId;
		invalidate();
	}

	public String getSelectedTileId() {
		return selectedTileId;
	}

	public void setFollowMode(boolean followMode) {
		this.followMode = followMode;
		if (followMode) {
			centerOnCurrentTile(false);
		}
	}

	public boolean isFollowMode() {
		return followMode;
	}

	public void setShowGrid(boolean showGrid) {
		this.showGrid = showGrid;
		invalidate();
	}

	public boolean isShowGrid() {
		return showGrid;
	}

	/** Spread tiles for arrows (Paths) vs packed neighbors (Pack). */
	public void setPathsLayout(boolean pathsLayout) {
		if (this.pathsLayout == pathsLayout) {
			return;
		}
		float oldCs = cellSize();
		float centerWorldX = 0f;
		float centerWorldY = 0f;
		if (oldCs > 0f && getWidth() > 0 && getHeight() > 0) {
			centerWorldX = (getWidth() * 0.5f - offsetX) / oldCs;
			centerWorldY = (getHeight() * 0.5f - offsetY) / oldCs;
		}
		this.pathsLayout = pathsLayout;
		if (oldCs > 0f && getWidth() > 0 && getHeight() > 0) {
			float newCs = cellSize();
			offsetX = getWidth() * 0.5f - centerWorldX * newCs;
			offsetY = getHeight() * 0.5f - centerWorldY * newCs;
		}
		invalidate();
	}

	public boolean isPathsLayout() {
		return pathsLayout;
	}

	/** Show exit command labels on arrows (spread and packed). */
	public void setShowLinkLabels(boolean show) {
		if (this.showLinkLabels == show) {
			return;
		}
		this.showLinkLabels = show;
		invalidate();
	}

	public boolean isShowLinkLabels() {
		return showLinkLabels;
	}

	/** Mark rooms that have a note. */
	public void setMarkNotes(boolean mark) {
		markNotes = mark;
	}

	/** Highlight a route (tile ids). Null/empty clears. */
	public void setPathHighlight(List<String> tileIds) {
		pathHighlightIds.clear();
		if (tileIds != null) {
			for (String id : tileIds) {
				if (id != null && id.length() > 0) {
					pathHighlightIds.add(id);
				}
			}
		}
		invalidate();
	}

	public void clearPathHighlight() {
		if (pathHighlightIds.isEmpty()) {
			return;
		}
		pathHighlightIds.clear();
		invalidate();
	}

	public void setTileDragEnabled(boolean tileDragEnabled) {
		this.tileDragEnabled = tileDragEnabled;
		if (!tileDragEnabled) {
			tileDragging = false;
			draggingTile = null;
		}
	}

	public boolean isTileDragEnabled() {
		return tileDragEnabled;
	}

	/** Spacing of the logical grid (cell pitch). */
	private float cellSize() {
		float pitch = pathsLayout ? PATHS_PITCH : PACK_PITCH;
		float cs = BASE_TILE * scale * pitch;
		return cs < 1f ? 1f : cs;
	}

	/** Drawn size of the tile body inside its cell. */
	private float bodySize() {
		return cellSize() * (pathsLayout ? PATHS_BODY_FRAC : PACK_BODY_FRAC);
	}

	private float bodyLeft(int gridX) {
		float cs = cellSize();
		float bs = bodySize();
		return offsetX + gridX * cs + (cs - bs) * 0.5f;
	}

	private float bodyTop(int gridY) {
		float cs = cellSize();
		float bs = bodySize();
		return offsetY + gridY * cs + (cs - bs) * 0.5f;
	}

	private float cellCenterX(int gridX) {
		float cs = cellSize();
		return offsetX + gridX * cs + cs * 0.5f;
	}

	private float cellCenterY(int gridY) {
		float cs = cellSize();
		return offsetY + gridY * cs + cs * 0.5f;
	}

	/** Convert screen coordinates to map grid cell. */
	public int[] screenToGrid(float x, float y) {
		float cs = cellSize();
		int gx = (int) Math.floor((x - offsetX) / cs);
		int gy = (int) Math.floor((y - offsetY) / cs);
		return new int[] { gx, gy };
	}

	public void centerOnCurrentTile(boolean animateIgnored) {
		MapTile tile = findTile(currentTileId);
		if (tile == null && tiles.size() > 0) {
			tile = tiles.get(0);
		}
		centerOnTile(tile);
	}

	public void centerOnTile(MapTile tile) {
		if (tile == null || getWidth() == 0 || getHeight() == 0) {
			return;
		}
		float cs = cellSize();
		offsetX = getWidth() * 0.5f - (tile.getGridX() * cs + cs * 0.5f);
		offsetY = getHeight() * 0.5f - (tile.getGridY() * cs + cs * 0.5f);
		invalidate();
	}

	/** Zoom in by {@link #ZOOM_STEP}, keeping the view center stable. */
	public void zoomIn() {
		zoomAtViewCenter(scale * ZOOM_STEP);
	}

	/** Zoom out by {@link #ZOOM_STEP}, keeping the view center stable. */
	public void zoomOut() {
		zoomAtViewCenter(scale / ZOOM_STEP);
	}

	/** Reset scale to 1, keeping the view center stable. */
	public void zoomReset() {
		zoomAtViewCenter(1f);
	}

	/**
	 * Multiply current scale by {@code factor}, keeping the view center stable.
	 * Same focus math as pinch zoom with focus at the view midpoint.
	 */
	public void zoomBy(float factor) {
		if (factor <= 0f || Float.isNaN(factor) || Float.isInfinite(factor)) {
			return;
		}
		zoomAtViewCenter(scale * factor);
	}

	/** Apply a target scale while pinning the world point under the view center. */
	private void zoomAtViewCenter(float nextScale) {
		followMode = false;
		float prev = scale;
		float next = clamp(nextScale, MIN_SCALE, MAX_SCALE);
		if (prev <= 0f || Math.abs(next - prev) < 0.0001f) {
			return;
		}
		if (getWidth() <= 0 || getHeight() <= 0) {
			scale = next;
			invalidate();
			return;
		}
		float focusX = getWidth() * 0.5f;
		float focusY = getHeight() * 0.5f;
		float worldX = (focusX - offsetX) / prev;
		float worldY = (focusY - offsetY) / prev;
		scale = next;
		offsetX = focusX - worldX * scale;
		offsetY = focusY - worldY * scale;
		invalidate();
	}

	@Override
	protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);
		canvas.drawRect(0, 0, getWidth(), getHeight(), bgPaint);
		float cs = cellSize();
		float bs = bodySize();
		if (showGrid && cs > 8f && getWidth() > 0 && getHeight() > 0) {
			int minX = (int) Math.floor((-offsetX) / cs) - 1;
			int maxX = (int) Math.ceil((getWidth() - offsetX) / cs) + 1;
			int minY = (int) Math.floor((-offsetY) / cs) - 1;
			int maxY = (int) Math.ceil((getHeight() - offsetY) / cs) + 1;
			maxX = Math.min(maxX, minX + 40);
			maxY = Math.min(maxY, minY + 60);
			for (int gx = minX; gx <= maxX; gx++) {
				float x = offsetX + gx * cs;
				canvas.drawLine(x, 0, x, getHeight(), gridPaint);
			}
			for (int gy = minY; gy <= maxY; gy++) {
				float y = offsetY + gy * cs;
				canvas.drawLine(0, y, getWidth(), y, gridPaint);
			}
		}

		linkBadges.clear();
		placedLabels.clear();
		interLevelBadges.clear();
		drawLinkArrows(canvas, bs);

		// Floor names hang off the tile: 14 characters at most, see truncate().
		float tileReach = cs + 14f * Math.max(7f, 8.5f * scale);
		float inset = (cs - bs) * 0.5f;
		int width = getWidth();
		int height = getHeight();
		for (MapTile tile : tiles) {
			if (tile == null) {
				continue;
			}
			float left = offsetX + tile.getGridX() * cs + inset;
			float top = offsetY + tile.getGridY() * cs + inset;
			if (isOutOfView(left, top, left + bs, top + bs, tileReach, width, height)) {
				continue;
			}
			tmpRect.set(left, top, left + bs, top + bs);
			boolean isCurrent = currentTileId != null && currentTileId.equals(tile.getId());
			boolean isSelected = selectedTileId != null && selectedTileId.equals(tile.getId());
			boolean onPath = pathHighlightIds.contains(tile.getId());
			canvas.drawRoundRect(tmpRect, 6f * scale, 6f * scale,
					onPath && !isCurrent ? pathHighlightFill
							: (isCurrent ? currentFill : tileFill));
			canvas.drawRoundRect(tmpRect, 6f * scale, 6f * scale,
					isSelected ? selectedStroke : tileStroke);
			if (onPath) {
				canvas.drawRoundRect(tmpRect, 6f * scale, 6f * scale, pathHighlightStroke);
			}
			if (markNotes && tile.getNotes() != null && tile.getNotes().length() > 0) {
				float fold = bs * 0.28f;
				notePath.rewind();
				notePath.moveTo(left + bs - fold, top);
				notePath.lineTo(left + bs, top);
				notePath.lineTo(left + bs, top + fold);
				notePath.close();
				canvas.drawPath(notePath, notePaint);
			}
			drawSpecialExitDots(canvas, tile, left, top, bs);
			String label = tile.getTitle();
			if (label == null || label.length() == 0) {
				label = shortId(tile.getId());
			}
			drawTileTitle(canvas, label, left, top, bs);
			drawInterLevelBadges(canvas, tile, left, top, bs);
		}
		if (tileDragging && draggingTile != null) {
			float left = bodyLeft(dragGridX);
			float top = bodyTop(dragGridY);
			tmpRect.set(left, top, left + bs, top + bs);
			canvas.drawRoundRect(tmpRect, 6f * scale, 6f * scale, dragGhostFill);
			canvas.drawRoundRect(tmpRect, 6f * scale, 6f * scale, dragGhostStroke);
		}
	}

	/**
	 * True when a box is further than {@code reach} outside the view. Without
	 * this every room's title is laid out up to 12 times a frame, seen or not.
	 */
	static boolean isOutOfView(float x1, float y1, float x2, float y2, float reach,
			int width, int height) {
		return Math.max(x1, x2) + reach < 0f || Math.min(x1, x2) - reach > width
				|| Math.max(y1, y2) + reach < 0f || Math.min(y1, y2) - reach > height;
	}

	/**
	 * Draw directed arrows between tiles for exits that have a known destination
	 * on the same drawn set. Spread mode: offset A→B / B→A.
	 * Packed mode: one centered shaft per pair (bidirectional → heads both ends).
	 * Exit labels follow {@link #showLinkLabels} in both layouts.
	 */
	private void drawLinkArrows(Canvas canvas, float bodySize) {
		if (scale < 0.4f) {
			return;
		}
		linkPaint.setStrokeCap(Paint.Cap.ROUND);
		linkLabelPaint.setTextSize(Math.max(7f, (pathsLayout ? 9.5f : 8f) * scale));
		// A label is up to 36 characters and may slide its own width along the link.
		float linkReach = bodySize + 45f * linkLabelPaint.getTextSize();
		// In room order, so a label keeps its place while the map is panned.
		Map<String, List<String>> grouped = new LinkedHashMap<String, List<String>>();
		// Commands proved by actually walking them, kept beside the raw list so
		// tap handling and the overflow popup still see plain commands.
		Map<String, Set<String>> walked = new HashMap<String, Set<String>>();
		float cs = cellSize();
		float half = cs * 0.5f;
		int width = getWidth();
		int height = getHeight();
		for (DrawnLink link : drawnLinks) {
			if (isOutOfView(offsetX + link.from.getGridX() * cs + half,
					offsetY + link.from.getGridY() * cs + half,
					offsetX + link.to.getGridX() * cs + half,
					offsetY + link.to.getGridY() * cs + half, linkReach, width, height)) {
				continue;
			}
			String key = link.from.getId() + "\0" + link.to.getId();
			List<String> cmds = grouped.get(key);
			if (cmds == null) {
				cmds = new ArrayList<String>();
				grouped.put(key, cmds);
			}
			String cmd = link.exit.getCommand().trim();
			if (cmd.length() > 0 && !cmds.contains(cmd)) {
				cmds.add(cmd);
			}
			if (cmd.length() > 0 && link.exit.isVerified()) {
				Set<String> proved = walked.get(key);
				if (proved == null) {
					proved = new HashSet<String>();
					walked.put(key, proved);
				}
				proved.add(cmd);
			}
		}

		java.util.HashSet<String> drawnUndirected = new java.util.HashSet<String>();

		for (Map.Entry<String, List<String>> e : grouped.entrySet()) {
			String key = e.getKey();
			int sep = key.indexOf('\0');
			if (sep <= 0) {
				continue;
			}
			String fromId = key.substring(0, sep);
			String toId = key.substring(sep + 1);
			MapTile from = findTile(fromId);
			MapTile to = findTile(toId);
			List<String> cmds = e.getValue();
			if (from == null || to == null || cmds == null || cmds.isEmpty()) {
				continue;
			}
			if (fromId.equals(toId)) {
				continue;
			}

			float fromCx = cellCenterX(from.getGridX());
			float fromCy = cellCenterY(from.getGridY());
			float toCx = cellCenterX(to.getGridX());
			float toCy = cellCenterY(to.getGridY());
			float dx = toCx - fromCx;
			float dy = toCy - fromCy;
			float len = (float) Math.sqrt(dx * dx + dy * dy);
			if (len < 4f) {
				continue;
			}
			float ux = dx / len;
			float uy = dy / len;

			if (!pathsLayout) {
				String undirected = fromId.compareTo(toId) < 0
						? fromId + "\0" + toId
						: toId + "\0" + fromId;
				if (drawnUndirected.contains(undirected)) {
					continue;
				}
				drawnUndirected.add(undirected);
				List<String> back = grouped.get(toId + "\0" + fromId);
				boolean bidir = back != null && !back.isEmpty();
				boolean asCommanded = linkDrawnAsCommanded(from, to, cmds, back);
				Set<String> proved = walked.get(key);
				Set<String> provedBack = walked.get(toId + "\0" + fromId);
				boolean anyWalked = (proved != null && !proved.isEmpty())
						|| (provedBack != null && !provedBack.isEmpty());
				if (!anyWalked) {
					// Nobody has been through this yet, either way. Dim and
					// dashed: it is a claim, not knowledge.
					drawMismatchLink(canvas, bodySize, from, to,
							fromCx, fromCy, toCx, toCy, bidir,
							unverifiedPaint, unverifiedHeadPaint, true);
				} else if (asCommanded) {
					drawPackedLink(canvas, bodySize, fromCx, fromCy, toCx, toCy,
							ux, uy, bidir);
				} else {
					drawMismatchLink(canvas, bodySize, from, to,
							fromCx, fromCy, toCx, toCy, bidir,
							mismatchPaint, mismatchHeadPaint, false);
				}
				// No labels here on purpose. This layout exists to be compact,
				// and that is lost the moment text is threaded between rooms
				// drawn a few pixels apart. Spread layout is where commands
				// are meant to be read.
				continue;
			}

			// This layout draws each direction as its own line, nudged to one
			// side so the pair runs parallel. The dashed routes have to take the
			// same nudge, or both directions of a link land on the same pixels
			// and their labels sit exactly on top of one another.
			float sideOff = 5f * scale;
			float sideX = -uy * sideOff;
			float sideY = ux * sideOff;

			Set<String> provedOne = walked.get(key);
			boolean walkedOne = provedOne != null && !provedOne.isEmpty();
			if (!walkedOne) {
				drawMismatchLink(canvas, bodySize, from, to,
						fromCx + sideX, fromCy + sideY, toCx + sideX, toCy + sideY,
						false, unverifiedPaint, unverifiedHeadPaint, true);
				if (showLinkLabels) {
					drawLinkLabelAt(canvas, elbowLabelX, elbowLabelY, cmds,
							from.getId(), to.getId(), provedOne, ux, uy);
				}
				continue;
			}

			if (!linkDrawnAsCommanded(from, to, cmds, grouped.get(toId + "\0" + fromId))) {
				drawMismatchLink(canvas, bodySize, from, to,
						fromCx + sideX, fromCy + sideY, toCx + sideX, toCy + sideY,
						false, mismatchPaint, mismatchHeadPaint, false);
				if (showLinkLabels) {
					drawLinkLabelAt(canvas, elbowLabelX, elbowLabelY, cmds,
							from.getId(), to.getId(), provedOne, ux, uy);
				}
				continue;
			}

			linkPaint.setStrokeWidth(Math.max(1.5f, 2.2f * scale));
			float edge = bodySize * 0.52f;
			float off = 5f * scale;
			float ox = -uy * off;
			float oy = ux * off;
			float x1 = fromCx + ux * edge + ox;
			float y1 = fromCy + uy * edge + oy;
			float x2 = toCx - ux * edge + ox;
			float y2 = toCy - uy * edge + oy;
			canvas.drawLine(x1, y1, x2, y2, linkPaint);
			drawArrowHead(canvas, x2, y2, ux, uy, false);

			if (showLinkLabels) {
				// The point on the shaft; drawLinkLabelAt centres the chip on it.
				float midX = x1 + (x2 - x1) * LINK_LABEL_T;
				float midY = y1 + (y2 - y1) * LINK_LABEL_T;
				drawLinkLabelAt(canvas, midX, midY, cmds, from.getId(), to.getId(),
						provedOne, ux, uy);
			}
		}
	}

	/**
	 * Label a link, stepped aside from any label already placed this frame.
	 *
	 * The step is perpendicular to the link, so labels that would have stacked
	 * end up beside each other: two rooms one above the other put their
	 * labels left and right of the line, two side by side put theirs above and
	 * below. It alternates either way of the line and widens, so a busy junction
	 * fans out instead of piling up. After a few tries it gives up and draws
	 * where it is -- better a rare overlap than a label wandering far from the
	 * link it belongs to.
	 */
	private void drawLinkLabelAt(Canvas canvas, float midX, float midY,
			List<String> cmds, String fromId, String toId, Set<String> walkedCmds,
			float ux, float uy) {
		String label = formatLinkLabel(cmds, walkedCmds);
		float tw = linkLabelPaint.measureText(label);
		float pad = 4f * scale;
		// Font metrics rather than text size. Ascent and descent are not
		// symmetrical about the baseline, so deriving the box from the size
		// alone left the glyphs sitting low in it -- invisible on a vertical
		// link, where the offset is sideways, but plainly off-axis on a
		// horizontal one, which is exactly how it looked on the map.
		final Paint.FontMetrics fm = linkLabelPaint.getFontMetrics();
		final float halfGlyph = (fm.ascent + fm.descent) * 0.5f;
		float bh = (fm.descent - fm.ascent) + pad * 1.2f;

		float px = -uy;
		float py = ux;
		if (Math.abs(px) < 0.001f && Math.abs(py) < 0.001f) {
			px = 1f;
			py = 0f;
		}
		float stepX = px * (tw * 0.5f + pad * 2f);
		float stepY = py * (bh + 2f * scale);
		// Sliding along the link keeps a label obviously on that link. Stepping
		// away from it does not, which is why the search tries along first.
		// A whole label width, not half: the two directions of one link run on
		// parallel lines only 10*scale apart, so their labels always collide,
		// and a half-width slide did not clear the other one -- the search fell
		// through to stepping aside every time, which is the drift being fixed.
		float alongX = ux * (tw + pad * 3f);
		float alongY = uy * (bh + 2f * scale);

		// Sit the chip *on* the shaft rather than tucked beside it. Its opaque
		// background masks the line underneath, which reads as the label being
		// part of the arrow instead of floating near it. cy is a text baseline,
		// so subtracting the glyph half-height puts the letters, not just the
		// box, on the point we were given.
		final float baseX = midX;
		final float baseY = midY - halfGlyph;

		float cx = baseX;
		float cy = baseY;
		boolean clear = false;
		for (int attempt = 0; attempt < LABEL_ATTEMPTS && !clear; attempt++) {
			float[] nudge = labelNudge(attempt, stepX, stepY, alongX, alongY);
			cx = baseX + nudge[0];
			cy = baseY + nudge[1];
			tmpRect.set(cx - tw * 0.5f - pad, cy + fm.ascent - pad * 0.6f,
					cx + tw * 0.5f + pad, cy + fm.descent + pad * 0.6f);
			clear = !overlapsPlacedLabel(tmpRect);
		}
		if (!clear) {
			// Nowhere free nearby. Back onto its own shaft: a label that overlaps
			// is a nuisance, one sitting beside the wrong link is a lie.
			cx = baseX;
			cy = baseY;
			tmpRect.set(cx - tw * 0.5f - pad, cy + fm.ascent - pad * 0.6f,
					cx + tw * 0.5f + pad, cy + fm.descent + pad * 0.6f);
		}

		canvas.drawRoundRect(tmpRect, 4f * scale, 4f * scale, linkLabelBg);
		canvas.drawText(label, cx, cy, linkLabelPaint);
		placedLabels.add(tmpRect.left, tmpRect.top, tmpRect.right, tmpRect.bottom);
		if (cmds.size() > MAX_VISIBLE_LINK_LABELS) {
			LinkBadge badge = new LinkBadge(fromId, toId, cmds);
			badge.bounds.set(tmpRect);
			badge.bounds.inset(-6f * scale, -6f * scale);
			linkBadges.add(badge);
		}
	}

	/** How many places {@link #labelNudge} can offer before we give up. */
	static final int LABEL_ATTEMPTS = 7;

	/**
	 * Where a direction label sits on its line (source toward destination).
	 * Both directions used to share the midpoint and always collided; the
	 * search then pushed the loser off the line. Bias separates them.
	 */
	private static final float LINK_LABEL_T = 0.30f;

	/**
	 * N-th label placement: slide along the link first, then one step aside.
	 * Stepping only away put labels two heights out, looking like another link.
	 */
	static float[] labelNudge(int attempt, float stepX, float stepY,
			float alongX, float alongY) {
		switch (attempt) {
		case 1:
			return new float[] { alongX, alongY };
		case 2:
			return new float[] { -alongX, -alongY };
		case 3:
			return new float[] { stepX, stepY };
		case 4:
			return new float[] { -stepX, -stepY };
		case 5:
			return new float[] { alongX + stepX, alongY + stepY };
		case 6:
			return new float[] { -alongX - stepX, -alongY - stepY };
		default:
			return new float[] { 0f, 0f };
		}
	}

	private boolean overlapsPlacedLabel(RectF candidate) {
		return placedLabels.overlaps(candidate.left, candidate.top, candidate.right,
				candidate.bottom);
	}

	/**
	 * Compact neighbor link: single centered shaft; bidirectional gets heads
	 * on both ends. Uses square-edge ray hits so diagonal arrows exit at the
	 * correct corner and their heads point NE/NW/SE/SW.
	 */
	private void drawPackedLink(Canvas canvas, float bodySize,
			float fromCx, float fromCy, float toCx, float toCy,
			float ux, float uy, boolean bidirectional) {
		float bodyHalf = bodySize * 0.5f;
		float edge = rayHitSquare(bodyHalf, ux, uy);
		// Sit tips just outside the body so the head lives in the gutter.
		float out = Math.max(1.2f, 1.8f * scale);
		float tipToX = toCx - ux * (edge + out);
		float tipToY = toCy - uy * (edge + out);
		float tipFromX = fromCx + ux * (edge + out);
		float tipFromY = fromCy + uy * (edge + out);

		float head = Math.max(5f, 6.2f * scale);
		float shaftPad = head * 0.72f;
		float x1 = tipFromX + ux * (bidirectional ? shaftPad : head * 0.15f);
		float y1 = tipFromY + uy * (bidirectional ? shaftPad : head * 0.15f);
		float x2 = tipToX - ux * shaftPad;
		float y2 = tipToY - uy * shaftPad;

		float gap = (float) Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1));
		linkPaint.setStrokeWidth(Math.max(1.1f, 1.4f * scale));
		if (gap >= 2f) {
			canvas.drawLine(x1, y1, x2, y2, linkPaint);
		}
		// Always draw heads in the true link direction (works for diagonals).
		drawArrowHead(canvas, tipToX, tipToY, ux, uy, true);
		if (bidirectional) {
			drawArrowHead(canvas, tipFromX, tipFromY, -ux, -uy, true);
		}
	}

	/** Corner of the last elbow drawn, so the caller can hang the label there. */
	private float elbowLabelX;
	private float elbowLabelY;

	/**
	 * A link whose geometry disagrees with its command (solid amber), or one
	 * nobody has walked (dashed grey): routed along the axes with one
	 * right-angled turn instead of running straight.
	 *
	 * The turn is what carries the meaning. A straight diagonal reads as "there
	 * is a southwest exit here"; a line that leaves west and then drops south
	 * reads as "this room is over there, and getting to it is not a diagonal
	 * move" -- which is what the map actually knows.
	 *
	 * The corner goes through whichever of the two candidate cells is empty, so
	 * the detour does not cut across a room. With both occupied there is no room
	 * to turn in, and it stays straight -- still in its colour, so the link is
	 * marked either way.
	 */
	private void drawMismatchLink(Canvas canvas, float bodySize,
			MapTile from, MapTile to, float fromCx, float fromCy,
			float toCx, float toCy, boolean bidirectional,
			Paint linePaint, Paint headPaint, boolean dashed) {
		// Dashes mean one thing only: nobody has walked this yet. A link that has
		// been walked draws solid even when the grid forced it round a corner --
		// the corner already says the geometry is not literal.
		if (dashed) {
			ensureDashForScale(linePaint);
		} else {
			linePaint.setPathEffect(null);
		}
		linePaint.setStrokeWidth(Math.max(1.1f, 1.6f * scale));
		float bodyHalf = bodySize * 0.5f;
		float out = Math.max(1.2f, 1.8f * scale);
		float head = Math.max(5f, 6.2f * scale);

		boolean sameRow = from.getGridY() == to.getGridY();
		boolean sameCol = from.getGridX() == to.getGridX();
		float cornerX = 0f;
		float cornerY = 0f;
		boolean elbow = false;
		if (!sameRow && !sameCol) {
			// Leaving horizontally turns at the destination's column; leaving
			// vertically turns at its row.
			boolean horizontalFirstFree = tileAt(to.getGridX(), from.getGridY()) == null;
			boolean verticalFirstFree = tileAt(from.getGridX(), to.getGridY()) == null;
			if (horizontalFirstFree) {
				cornerX = toCx;
				cornerY = fromCy;
				elbow = true;
			} else if (verticalFirstFree) {
				cornerX = fromCx;
				cornerY = toCy;
				elbow = true;
			}
		}

		float u1x;
		float u1y;
		float u2x;
		float u2y;
		if (elbow) {
			u1x = Math.signum(cornerX - fromCx);
			u1y = Math.signum(cornerY - fromCy);
			u2x = Math.signum(toCx - cornerX);
			u2y = Math.signum(toCy - cornerY);
		} else {
			float dx = toCx - fromCx;
			float dy = toCy - fromCy;
			float len = (float) Math.sqrt(dx * dx + dy * dy);
			if (len < 0.001f) {
				return;
			}
			u1x = dx / len;
			u1y = dy / len;
			u2x = u1x;
			u2y = u1y;
		}

		float startX = fromCx + u1x * (rayHitSquare(bodyHalf, u1x, u1y) + out);
		float startY = fromCy + u1y * (rayHitSquare(bodyHalf, u1x, u1y) + out);
		float tipToX = toCx - u2x * (rayHitSquare(bodyHalf, u2x, u2y) + out);
		float tipToY = toCy - u2y * (rayHitSquare(bodyHalf, u2x, u2y) + out);
		float endX = tipToX - u2x * head * 0.72f;
		float endY = tipToY - u2y * head * 0.72f;
		if (bidirectional) {
			startX += u1x * head * 0.72f;
			startY += u1y * head * 0.72f;
		}

		elbowPath.reset();
		elbowPath.moveTo(startX, startY);
		if (elbow) {
			elbowPath.lineTo(cornerX, cornerY);
			elbowLabelX = cornerX;
			elbowLabelY = cornerY - 3f * scale;
		} else {
			elbowLabelX = startX + (endX - startX) * LINK_LABEL_T;
			elbowLabelY = startY + (endY - startY) * LINK_LABEL_T;
		}
		elbowPath.lineTo(endX, endY);
		canvas.drawPath(elbowPath, linePaint);

		// Heads are drawn solid: a dashed outline on a filled triangle eats it.
		drawArrowHead(canvas, tipToX, tipToY, u2x, u2y, true, headPaint);
		if (bidirectional) {
			float tipFromX = fromCx + u1x * (rayHitSquare(bodyHalf, u1x, u1y) + out);
			float tipFromY = fromCy + u1y * (rayHitSquare(bodyHalf, u1x, u1y) + out);
			drawArrowHead(canvas, tipFromX, tipFromY, -u1x, -u1y, true, headPaint);
		}
	}

	/**
	 * True when a compass command on the link steps the same way the line is
	 * drawn. A diagonal placement is not a southwest exit. Non-compass commands
	 * never match.
	 */
	private static boolean linkDrawnAsCommanded(MapTile from, MapTile to,
			List<String> forward, List<String> back) {
		int sx = Integer.signum(to.getGridX() - from.getGridX());
		int sy = Integer.signum(to.getGridY() - from.getGridY());
		return anyCommandSteps(forward, sx, sy) || anyCommandSteps(back, -sx, -sy);
	}

	private static boolean anyCommandSteps(List<String> cmds, int sx, int sy) {
		if (cmds == null) {
			return false;
		}
		for (String cmd : cmds) {
			int[] d = MapDirections.gridDelta(cmd);
			if (d != null && Integer.signum(d[0]) == sx && Integer.signum(d[1]) == sy) {
				return true;
			}
		}
		return false;
	}

	/** Tile occupying a grid cell on the drawn level, or null. */
	private MapTile tileAt(int gridX, int gridY) {
		return drawnByCell.get(cellKey(gridX, gridY));
	}

	private static long cellKey(int gridX, int gridY) {
		return ((long) gridX << 32) | (gridY & 0xffffffffL);
	}

	private void ensureDashForScale(Paint paint) {
		if (dashBuiltForScale != scale) {
			dashEffect = new DashPathEffect(new float[] {
					Math.max(3f, 4.5f * scale), Math.max(2.5f, 3.5f * scale) }, 0f);
			dashBuiltForScale = scale;
		}
		paint.setPathEffect(dashEffect);
	}

	/**
	 * Distance from square center to the border along unit vector (ux, uy).
	 * Diagonals hit a corner ({@code half·√2}); cardinals hit a side ({@code half}).
	 */
	private static float rayHitSquare(float half, float ux, float uy) {
		float ax = Math.abs(ux);
		float ay = Math.abs(uy);
		float m = Math.max(ax, ay);
		if (m < 0.0001f) {
			return half;
		}
		return half / m;
	}

	/**
	 * Link label: unwalked commands in brackets, per direction. Walking one way
	 * does not prove the reverse.
	 */
	private static String formatLinkLabel(List<String> cmds, Set<String> walkedCmds) {
		if (cmds.size() <= MAX_VISIBLE_LINK_LABELS) {
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < cmds.size(); i++) {
				if (i > 0) {
					sb.append(" · ");
				}
				sb.append(labelFor(cmds.get(i), walkedCmds));
			}
			return sb.toString();
		}
		return labelFor(cmds.get(0), walkedCmds) + " · " + labelFor(cmds.get(1), walkedCmds)
				+ " +" + (cmds.size() - MAX_VISIBLE_LINK_LABELS);
	}

	private static String labelFor(String cmd, Set<String> walkedCmds) {
		String shown = shortCmd(cmd);
		if (walkedCmds != null && walkedCmds.contains(cmd)) {
			return shown;
		}
		return "(" + shown + ")";
	}

	private static String shortCmd(String cmd) {
		if (cmd == null) {
			return "?";
		}
		String c = cmd.trim();
		if (c.length() <= 12) {
			return c;
		}
		return c.substring(0, 11) + "…";
	}

	private void drawArrowHead(Canvas canvas, float tipX, float tipY, float ux,
			float uy, boolean packed) {
		drawArrowHead(canvas, tipX, tipY, ux, uy, packed, linkPaint);
	}

	private void drawArrowHead(Canvas canvas, float tipX, float tipY, float ux,
			float uy, boolean packed, Paint paint) {
		float size = Math.max(5f, (packed ? 6.0f : 8f) * scale);
		float spread = packed ? 0.52f : 0.55f;
		float bx = tipX - ux * size;
		float by = tipY - uy * size;
		float px = -uy * size * spread;
		float py = ux * size * spread;
		arrowPath.reset();
		arrowPath.moveTo(tipX, tipY);
		arrowPath.lineTo(bx + px, by + py);
		arrowPath.lineTo(bx - ux * size * (packed ? 0.18f : 0.12f),
				by - uy * size * (packed ? 0.18f : 0.12f));
		arrowPath.lineTo(bx - px, by - py);
		arrowPath.close();
		linkPaint.setStyle(Paint.Style.FILL);
		canvas.drawPath(arrowPath, linkPaint);
		linkPaint.setStyle(Paint.Style.STROKE);
	}

	/** @deprecated use {@link #drawArrowHead(Canvas, float, float, float, float, boolean)} */
	private void drawArrowHead(Canvas canvas, float tipX, float tipY, float ux, float uy) {
		drawArrowHead(canvas, tipX, tipY, ux, uy, !pathsLayout);
	}

	/** Dots for specials / unknown exits that have no drawable destination arrow. */
	private void drawSpecialExitDots(Canvas canvas, MapTile tile, float left, float top,
			float tileSize) {
		float cx = left + tileSize * 0.5f;
		float cy = top + tileSize * 0.5f;
		int specialIndex = 0;
		for (MapExit exit : tile.getExits()) {
			if (exit == null || exit.getCommand() == null) {
				continue;
			}
			MapTile dest = resolveTile(exit.getToId());
			if (dest != null) {
				// Same-level → arrow; cross-level → corner badge (not a center dot).
				continue;
			}
			float ox = cx + (specialIndex % 3 - 1) * (6f * scale);
			float oy = cy + tileSize * 0.18f + (specialIndex / 3) * (6f * scale);
			canvas.drawCircle(ox, oy, Math.max(2.5f, 3.5f * scale), specialPaint);
			specialIndex++;
		}
	}

	/**
	 * Corner glyphs: ▲ up, ▼ down, ○ other-map portal (tap opens that map),
	 * ◆ in/out / other floor on this map.
	 */
	private void drawInterLevelBadges(Canvas canvas, MapTile tile, float left, float top,
			float tileSize) {
		if (tile == null || tile.getExits() == null || scale < 0.35f) {
			return;
		}
		MapExit upExit = null;
		MapExit downExit = null;
		MapExit mapPortalExit = null;
		MapExit specialExit = null;
		MapTile upDest = null;
		MapTile downDest = null;
		MapTile specialDest = null;
		for (MapExit exit : tile.getExits()) {
			if (exit == null) {
				continue;
			}
			if (exit.getTargetMap() != null && exit.getTargetMap().trim().length() > 0) {
				if (mapPortalExit == null) {
					mapPortalExit = exit;
				}
				continue;
			}
			if (exit.getToId() == null) {
				continue;
			}
			MapTile dest = resolveTile(exit.getToId());
			if (dest == null || sameLevel(tile, dest)) {
				continue;
			}
			InterLevelKind kind = classifyInterLevel(tile, dest, exit.getCommand());
			if (kind == InterLevelKind.UP && upExit == null) {
				upExit = exit;
				upDest = dest;
			} else if (kind == InterLevelKind.DOWN && downExit == null) {
				downExit = exit;
				downDest = dest;
			} else if (kind == InterLevelKind.SPECIAL && specialExit == null) {
				specialExit = exit;
				specialDest = dest;
			}
		}
		float glyphSize = Math.max(10f, 13f * scale);
		float pad = Math.max(3f, 4f * scale);
		float hitPad = Math.max(6f, 8f * scale);
		if (upExit != null && upDest != null) {
			placeInterLevelBadge(canvas, tile, upExit, upDest, InterLevelKind.UP,
					left + tileSize * 0.5f, top + pad + glyphSize * 0.35f,
					glyphSize, hitPad, "▲", interUpPaint);
		}
		if (downExit != null && downDest != null) {
			placeInterLevelBadge(canvas, tile, downExit, downDest, InterLevelKind.DOWN,
					left + tileSize * 0.5f, top + tileSize - pad,
					glyphSize, hitPad, "▼", interDownPaint);
		}
		if (mapPortalExit != null) {
			placeInterLevelBadge(canvas, tile, mapPortalExit, tile, InterLevelKind.SPECIAL,
					left + tileSize - pad - glyphSize * 0.2f,
					top + tileSize * 0.38f + glyphSize * 0.15f,
					glyphSize, hitPad, "○", interSpecialPaint);
		} else if (specialExit != null && specialDest != null) {
			placeInterLevelBadge(canvas, tile, specialExit, specialDest, InterLevelKind.SPECIAL,
					left + tileSize - pad - glyphSize * 0.2f,
					top + tileSize * 0.5f + glyphSize * 0.15f,
					glyphSize, hitPad, "◆", interSpecialPaint);
		}
	}

	private void placeInterLevelBadge(Canvas canvas, MapTile from, MapExit exit, MapTile dest,
			InterLevelKind kind, float cx, float baselineY, float glyphSize, float hitPad,
			String glyph, Paint paint) {
		paint.setTextSize(glyphSize);
		float tw = paint.measureText(glyph);
		float bgPad = Math.max(2f, 3f * scale);
		tmpRect.set(cx - tw * 0.5f - bgPad, baselineY - glyphSize + bgPad * 0.4f,
				cx + tw * 0.5f + bgPad, baselineY + bgPad * 0.6f);
		canvas.drawRoundRect(tmpRect, 3f * scale, 3f * scale, interBadgeBg);
		canvas.drawText(glyph, cx, baselineY, paint);

		InterLevelBadge badge = new InterLevelBadge(from.getId(), exit, dest.getId(), kind);
		badge.bounds.set(tmpRect);
		badge.bounds.inset(-hitPad, -hitPad);
		interLevelBadges.add(badge);

		// Spread layout only — packed cells have no room for floor name text.
		if (pathsLayout && scale >= 0.95f) {
			String label = null;
			if (exit != null && exit.getTargetMap() != null
					&& exit.getTargetMap().trim().length() > 0) {
				label = exit.getTargetMap().trim();
			} else {
				label = levelLabel(dest != null ? dest.getLevelId() : null);
			}
			if (label != null && label.length() > 0) {
				interLabelPaint.setTextSize(Math.max(7f, 8.5f * scale));
				String shortName = truncate(label, scale * 0.85f);
				float ly;
				if (kind == InterLevelKind.UP) {
					ly = tmpRect.top - 2f * scale;
				} else if (kind == InterLevelKind.DOWN) {
					ly = tmpRect.bottom + interLabelPaint.getTextSize();
				} else {
					ly = tmpRect.centerY() + interLabelPaint.getTextSize() * 0.35f;
					cx = tmpRect.right + 2f * scale
							+ interLabelPaint.measureText(shortName) * 0.5f;
				}
				canvas.drawText(shortName, cx, ly, interLabelPaint);
			}
		}
	}

	private InterLevelKind classifyInterLevel(MapTile from, MapTile dest, String command) {
		String norm = MapDirections.normalize(command, null);
		Integer delta = MapDirections.levelDelta(norm);
		if (delta != null) {
			return delta.intValue() > 0 ? InterLevelKind.UP : InterLevelKind.DOWN;
		}
		if (norm != null) {
			String n = norm.toLowerCase(java.util.Locale.US);
			if ("climb".equals(n) || "ascend".equals(n)) {
				return InterLevelKind.UP;
			}
			if ("descend".equals(n)) {
				return InterLevelKind.DOWN;
			}
		}
		int fromIdx = levelIndex(from != null ? from.getLevelId() : null);
		int toIdx = levelIndex(dest != null ? dest.getLevelId() : null);
		if (fromIdx != Integer.MIN_VALUE && toIdx != Integer.MIN_VALUE) {
			if (toIdx > fromIdx) {
				return InterLevelKind.UP;
			}
			if (toIdx < fromIdx) {
				return InterLevelKind.DOWN;
			}
		}
		return InterLevelKind.SPECIAL;
	}

	private boolean sameLevel(MapTile a, MapTile b) {
		if (a == null || b == null) {
			return false;
		}
		String la = a.getLevelId();
		String lb = b.getLevelId();
		if (la == null && lb == null) {
			return true;
		}
		return la != null && la.equals(lb);
	}

	private int levelIndex(String levelId) {
		if (levelId == null) {
			return Integer.MIN_VALUE;
		}
		MapLevel level = levelById.get(levelId);
		return level != null ? level.getIndex() : Integer.MIN_VALUE;
	}

	private String levelLabel(String levelId) {
		if (levelId == null) {
			return null;
		}
		MapLevel level = levelById.get(levelId);
		if (level == null) {
			return null;
		}
		if (level.getName() != null && level.getName().length() > 0) {
			return level.getName();
		}
		return "L" + level.getIndex();
	}

	private MapTile resolveTile(String id) {
		if (id == null) {
			return null;
		}
		MapTile t = tileById.get(id);
		if (t != null) {
			return t;
		}
		return findTile(id);
	}

	private LinkBadge hitLinkBadge(float x, float y) {
		for (int i = linkBadges.size() - 1; i >= 0; i--) {
			LinkBadge b = linkBadges.get(i);
			if (b.bounds.contains(x, y)) {
				return b;
			}
		}
		return null;
	}

	private InterLevelBadge hitInterLevelBadge(float x, float y) {
		for (int i = interLevelBadges.size() - 1; i >= 0; i--) {
			InterLevelBadge b = interLevelBadges.get(i);
			if (b.bounds.contains(x, y)) {
				return b;
			}
		}
		return null;
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		final int action = event.getActionMasked();
		scaleDetector.onTouchEvent(event);
		if (action == MotionEvent.ACTION_DOWN) {
			multiTouchActive = false;
		} else if (action == MotionEvent.ACTION_POINTER_DOWN
				|| event.getPointerCount() >= 2) {
			multiTouchActive = true;
			cancelPendingGestures(event);
		}
		// One-finger only: do not leave a long-press timer running during pinch.
		if (!tileDragging && !scaling && !multiTouchActive
				&& event.getPointerCount() < 2) {
			gestureDetector.onTouchEvent(event);
		}
		switch (action) {
		case MotionEvent.ACTION_DOWN:
			lastPanX = event.getX();
			lastPanY = event.getY();
			downX = lastPanX;
			downY = lastPanY;
			offsetAtDownX = offsetX;
			offsetAtDownY = offsetY;
			followAtDown = followMode;
			fingerX0 = lastPanX;
			fingerY0 = lastPanY;
			twoFingerTap.primaryDown();
			panning = !tileDragging;
			scaling = false;
			break;
		case MotionEvent.ACTION_POINTER_DOWN:
			// Second finger: stop one-finger pan so pinch does not jump.
			panning = false;
			scaling = true;
			if (event.getPointerCount() == 2) {
				boolean priorPastSlop = Math.abs(event.getX(0) - downX) > touchSlop
						|| Math.abs(event.getY(0) - downY) > touchSlop;
				fingerX0 = event.getX(0);
				fingerY0 = event.getY(0);
				fingerX1 = event.getX(1);
				fingerY1 = event.getY(1);
				twoFingerTap.secondDown(event.getEventTime(), priorPastSlop);
			} else {
				twoFingerTap.extraFinger();
			}
			break;
		case MotionEvent.ACTION_MOVE:
			if (event.getPointerCount() >= 2) {
				twoFingerTap.move(fingerX0, fingerY0, event.getX(0), event.getY(0), touchSlop);
				twoFingerTap.move(fingerX1, fingerY1, event.getX(1), event.getY(1), touchSlop);
			}
			if (tileDragging) {
				int[] g = screenToGrid(event.getX(), event.getY());
				if (g[0] != dragGridX || g[1] != dragGridY) {
					dragGridX = g[0];
					dragGridY = g[1];
					invalidate();
				}
				break;
			}
			if (panning && !scaling && !multiTouchActive
					&& !scaleDetector.isInProgress()
					&& event.getPointerCount() == 1) {
				float dx = event.getX() - lastPanX;
				float dy = event.getY() - lastPanY;
				if (Math.abs(dx) > 1f || Math.abs(dy) > 1f) {
					offsetX += dx;
					offsetY += dy;
					lastPanX = event.getX();
					lastPanY = event.getY();
					followMode = false;
					invalidate();
				}
			}
			break;
		case MotionEvent.ACTION_POINTER_UP: {
			// Remaining finger must not inherit stale pan deltas from before pinch.
			int upIndex = event.getActionIndex();
			int remainIndex = upIndex == 0 ? 1 : 0;
			if (remainIndex < event.getPointerCount()) {
				lastPanX = event.getX(remainIndex);
				lastPanY = event.getY(remainIndex);
			}
			panning = event.getPointerCount() - 1 == 1 && !tileDragging;
			if (event.getPointerCount() - 1 < 2) {
				scaling = false;
			}
			break;
		}
		case MotionEvent.ACTION_UP:
		case MotionEvent.ACTION_CANCEL: {
			boolean twoTap = false;
			if (action == MotionEvent.ACTION_UP) {
				twoTap = twoFingerTap.lift(0, event.getEventTime());
			} else {
				twoFingerTap.cancel();
			}
			if (tileDragging) {
				MapTile moved = draggingTile;
				int gx = dragGridX;
				int gy = dragGridY;
				tileDragging = false;
				draggingTile = null;
				invalidate();
				if (moved != null && listener != null) {
					listener.onTileDragEnd(moved, gx, gy);
				}
			}
			panning = false;
			scaling = false;
			multiTouchActive = false;
			if (twoTap) {
				offsetX = offsetAtDownX;
				offsetY = offsetAtDownY;
				followMode = followAtDown;
				invalidate();
				if (listener != null) {
					listener.onTwoFingerTap();
				}
			}
			break;
		}
		default:
			break;
		}
		return true;
	}

	/** Abort GestureDetector long-press / tap state (e.g. when a pinch starts). */
	private void cancelPendingGestures(MotionEvent prototype) {
		if (prototype == null) {
			return;
		}
		MotionEvent cancel = MotionEvent.obtain(prototype);
		cancel.setAction(MotionEvent.ACTION_CANCEL);
		gestureDetector.onTouchEvent(cancel);
		cancel.recycle();
	}

	private MapTile hitTest(float x, float y) {
		float cs = cellSize();
		float bs = bodySize();
		// Prefer the drawn body; fall back to the full cell for fat-finger taps.
		MapTile bodyHit = null;
		MapTile cellHit = null;
		for (int i = tiles.size() - 1; i >= 0; i--) {
			MapTile tile = tiles.get(i);
			if (tile == null) {
				continue;
			}
			float bl = bodyLeft(tile.getGridX());
			float bt = bodyTop(tile.getGridY());
			if (x >= bl && x <= bl + bs && y >= bt && y <= bt + bs) {
				bodyHit = tile;
				break;
			}
			float cl = offsetX + tile.getGridX() * cs;
			float ct = offsetY + tile.getGridY() * cs;
			if (cellHit == null
					&& x >= cl && x <= cl + cs && y >= ct && y <= ct + cs) {
				cellHit = tile;
			}
		}
		return bodyHit != null ? bodyHit : cellHit;
	}

	private MapTile findTile(String id) {
		return id != null ? drawnById.get(id) : null;
	}

	/**
	 * Draw room title inside the tile body: 1–3 wrapped lines, adaptive font
	 * (short titles larger, long titles smaller), clipped/ellipsized so text
	 * never sticks out past the tile rectangle. Exit arrow labels are separate.
	 */
	private void drawTileTitle(Canvas canvas, String label, float left, float top,
			float bs) {
		if (scale < 0.45f || label == null || label.length() == 0) {
			return;
		}
		float pad = Math.max(2f, bs * 0.08f);
		float maxH = bs - pad * 2f;
		if (maxH < 8f) {
			return;
		}
		TitleLayout title = titleLayouts.get(label);
		// Mid-pinch the old layout is stretched; the lifted finger redraws it exactly.
		if (title == null || (!scaling && (title.bodySize != bs || title.spread != pathsLayout))) {
			if (titleLayouts.size() >= MAX_TITLE_LAYOUTS) {
				titleLayouts.clear();
			}
			title = fitTitle(label, bs, pad, maxH);
			titleLayouts.put(label, title);
		}
		float stretch = bs / title.bodySize;
		textPaint.setTextSize(title.textSize);
		canvas.save();
		canvas.clipRect(left + pad, top + pad, left + bs - pad, top + bs - pad);
		float dy = top + pad + Math.max(0f, (maxH - title.layout.getHeight() * stretch) * 0.5f);
		canvas.translate(left + pad, dy);
		if (stretch != 1f) {
			canvas.scale(stretch, stretch);
		}
		title.layout.draw(canvas);
		canvas.restore();
	}

	private static final int MAX_TITLE_LAYOUTS = 4000;

	/** Fitted titles by text. Fitting one builds up to 12 layouts, once per size and not per frame. */
	private final Map<String, TitleLayout> titleLayouts = new HashMap<String, TitleLayout>();

	private static final class TitleLayout {
		final StaticLayout layout;
		final float textSize;
		final float bodySize;
		final boolean spread;

		TitleLayout(StaticLayout layout, float textSize, float bodySize, boolean spread) {
			this.layout = layout;
			this.textSize = textSize;
			this.bodySize = bodySize;
			this.spread = spread;
		}
	}

	private TitleLayout fitTitle(String label, float bs, float pad, float maxH) {
		int maxW = Math.max(8, (int) (bs - pad * 2f));
		float maxSize = Math.max(8f, 12f * scale * (pathsLayout ? 0.95f : 1f));
		float minSize = Math.max(6f, 6.5f * scale);
		float lo = minSize;
		float hi = maxSize;
		// Largest font that still fits in ≤3 lines within the tile height.
		for (int i = 0; i < 10; i++) {
			float mid = (lo + hi) * 0.5f;
			textPaint.setTextSize(mid);
			StaticLayout candidate = buildTileTitleLayout(label, maxW, true);
			if (candidate.getHeight() <= maxH) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		float size = lo;
		textPaint.setTextSize(size);
		StaticLayout layout = buildTileTitleLayout(label, maxW, true);
		if (layout.getHeight() > maxH) {
			size = minSize;
			textPaint.setTextSize(size);
			layout = buildTileTitleLayout(label, maxW, true);
		}
		return new TitleLayout(layout, size, bs, pathsLayout);
	}

	private StaticLayout buildTileTitleLayout(String label, int maxW,
			boolean ellipsize) {
		StaticLayout.Builder b = StaticLayout.Builder.obtain(
				label, 0, label.length(), textPaint, maxW)
				.setAlignment(Layout.Alignment.ALIGN_CENTER)
				.setIncludePad(false)
				.setLineSpacing(0f, 1f)
				.setMaxLines(3);
		if (ellipsize) {
			b.setEllipsize(TextUtils.TruncateAt.END);
		}
		return b.build();
	}

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}

	private static String shortId(String id) {
		if (id == null) {
			return "?";
		}
		return id.length() > 4 ? id.substring(0, 4) : id;
	}

	/** Truncate for compact badges (exit/inter-level labels) — not tile titles. */
	private static String truncate(String s, float scale) {
		int max = scale >= 1.2f ? 14 : (scale >= 0.8f ? 10 : 6);
		if (s == null) {
			return "";
		}
		if (s.length() <= max) {
			return s;
		}
		return s.substring(0, Math.max(1, max - 1)) + "…";
	}
}
