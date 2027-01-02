package com.resurrection.blowtorch2.lib.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import android.content.Context;
import android.graphics.RenderNode;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

/** Android's own XML reader is not the one the JVM tests use. */
@RunWith(AndroidJUnit4.class)
public class GameMapDeviceTest {

	private static final String TAG = "GameMapDeviceTest";

	@Test
	public void readsAMapAndRefusesADoctype() throws Exception {
		String xml = "<?xml version=\"1.0\"?><map><areas><area id=\"1\" name=\"A &amp; B\"/></areas>"
				+ "<rooms><room id=\"5\" area=\"1\" title=\"x\"><coord x=\"1\" y=\"2\" z=\"0\"/>"
				+ "<exit direction=\"north\" target=\"6\"/></room></rooms></map>";
		MudMap map = MmpParser.parse(new ByteArrayInputStream(xml.getBytes("UTF-8"))).get(0);
		assertEquals("A & B", map.getName());
		assertEquals(-2, map.findTile("5").getGridY());
		try {
			MmpParser.parse(new ByteArrayInputStream(xml.replace("<map>",
					"<!DOCTYPE map [<!ENTITY a \"b\">]><map>").getBytes("UTF-8")));
			fail();
		} catch (IOException expected) {
			// refused
		}
	}

	/** Needs {@code -e mmp /data/local/tmp/map.xml}; times go to logcat. */
	@Test
	public void timesAWholeGameMap() throws Exception {
		String path = InstrumentationRegistry.getArguments().getString("mmp");
		Assume.assumeTrue(path != null);
		final Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
		File world = new File(ctx.getCacheDir(), "game-map-test");
		long t = System.nanoTime();
		MmpParser.parse(new FileInputStream(path));
		t = lap("parse alone", t);
		GameMapStore.Installed map = GameMapStore.install(world, new FileInputStream(path), "", "");
		t = lap("install " + map.rooms() + " rooms", t);
		map = GameMapStore.open(world);
		t = lap("open index", t);
		GameRoutes all = GameRoutes.read(map.dir);
		t = lap("read all rooms for routes", t);
		all = GameRoutes.read(map.dir);
		t = lap("read them again", t);
		lap("route of " + all.route("46870", "58856", GameNotes.NONE).commands.size() + " steps", t);
		t = System.nanoTime();
		all.find("46870", "nothing like it", GameNotes.NONE, 20);
		t = lap("search that finds nothing", t);
		File biggest = null;
		for (File f : map.dir.listFiles()) {
			if (f.getName().startsWith("area-") && (biggest == null || f.length() > biggest.length())) {
				biggest = f;
			}
		}
		for (int i = 0; i < 3; i++) {
			t = System.nanoTime();
			GameMapStore.loadArea(biggest);
			lap("load biggest file", t);
		}
		for (String room : new String[] { biggestFloorRoom(map) }) {
			final MudMap area = GameMapStore.loadArea(map.areaFileOf(room));
			final String level = area.findTile(room).getLevelId();
			InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
				@Override
				public void run() {
					draw(ctx, area, level);
				}
			});
		}
	}

	private static String biggestFloorRoom(final GameMapStore.Installed map) throws Exception {
		String best = null;
		int most = 0;
		for (File f : map.dir.listFiles()) {
			if (!f.getName().startsWith("area-") || f.length() < 50000) {
				continue;
			}
			Map<String, Integer> perLevel = new HashMap<String, Integer>();
			for (MapTile tile : GameMapStore.loadArea(f).getTiles()) {
				Integer n = perLevel.get(tile.getLevelId());
				perLevel.put(tile.getLevelId(), n == null ? 1 : n + 1);
				if (n != null && n > most) {
					most = n;
					best = tile.getId();
				}
			}
		}
		return best;
	}

	private static void draw(final Context ctx, final MudMap area, final String level) {
		MapperView view = new MapperView(ctx);
		view.layout(0, 0, 1080, 1800);
		Map<String, MapTile> index = new HashMap<String, MapTile>();
		List<MapTile> floor = new ArrayList<MapTile>();
		long t = System.nanoTime();
		for (MapTile tile : area.getTiles()) {
			index.put(tile.getId(), tile);
			if (level.equals(tile.getLevelId())) {
				floor.add(tile);
			}
		}
		view.setTileIndex(index);
		view.setTiles(floor);
		view.setCurrentTileId(floor.get(floor.size() / 2).getId());
		lap("hand over " + area.getTiles().size() + " rooms, floor of " + floor.size(), t);
		RenderNode node = new RenderNode("map");
		node.setPosition(0, 0, 1080, 1800);
		view.centerOnTile(floor.get(floor.size() / 2));
		view.zoomBy(2.5f);
		frames(view, node, "zoomed in 2.5 times");
		view.zoomReset();
		for (int step = 0; step < 6; step++) {
			frames(view, node, "zoom step -" + step);
			view.zoomOut();
		}
	}

	private static void frames(final MapperView view, final RenderNode node, final String what) {
		long t = System.nanoTime();
		record(view, node);
		long first = System.nanoTime() - t;
		for (int i = 0; i < 9; i++) {
			record(view, node);
		}
		t = System.nanoTime();
		for (int i = 0; i < 10; i++) {
			record(view, node);
		}
		Log.i(TAG, "frame, " + what + ": " + (System.nanoTime() - t) / 100000 / 100.0
				+ " ms, the first " + first / 10000 / 100.0 + " ms");
	}

	/** The UI thread's share of a frame; what the GPU then does is not in it. */
	private static void record(final MapperView view, final RenderNode node) {
		view.onDraw(node.beginRecording());
		node.endRecording();
	}

	private static long lap(final String what, final long since) {
		long now = System.nanoTime();
		Log.i(TAG, what + ": " + (now - since) / 10000 / 100.0 + " ms");
		return now;
	}
}
