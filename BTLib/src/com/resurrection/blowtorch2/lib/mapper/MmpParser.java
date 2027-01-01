package com.resurrection.blowtorch2.lib.mapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;
import org.xml.sax.ext.DefaultHandler2;

/**
 * Reads a map in the MUD Mapping Protocol format (the file GMCP {@code Client.Map}
 * points at) into one {@link MudMap} per area.
 * Format: https://mudstandards.org/MMP_Specification/
 */
final class MmpParser extends DefaultHandler2 {

	static final int MAX_ROOMS = 200000;
	private static final int MAX_TITLE = 200;

	private final Map<String, String> areaNames = new HashMap<String, String>();
	private final Map<String, MudMap> areas = new LinkedHashMap<String, MudMap>();
	private final Map<String, String> areaOfRoom = new HashMap<String, String>();
	private final Map<String, Map<Integer, MapLevel>> levels =
			new HashMap<String, Map<Integer, MapLevel>>();
	private final Map<String, String> commands = new HashMap<String, String>();

	private MapTile room;
	private String roomArea;
	private int roomZ;

	private MmpParser() {
	}

	/** Areas in file order, each with at least one room. Exits to another area carry its name. */
	static List<MudMap> parse(final InputStream in) throws IOException {
		MmpParser p = new MmpParser();
		try {
			XMLReader reader = SAXParserFactory.newInstance().newSAXParser().getXMLReader();
			reader.setContentHandler(p);
			reader.setErrorHandler(p);
			reader.setEntityResolver(p);
			reader.setProperty("http://xml.org/sax/properties/lexical-handler", p);
			reader.parse(new InputSource(in));
		} catch (SAXException e) {
			throw new IOException("not a readable map file: " + e.getMessage(), e);
		} catch (javax.xml.parsers.ParserConfigurationException e) {
			throw new IOException(e.getMessage(), e);
		}
		return p.finish();
	}

	/** The format has no DTD, and entities in a file from the network are refused. */
	@Override
	public void startDTD(final String name, final String publicId, final String systemId)
			throws SAXException {
		throw new SAXException("DOCTYPE is not allowed");
	}

	@Override
	public void startElement(final String uri, final String localName, final String qName,
			final Attributes a) throws SAXException {
		String tag = qName != null && qName.length() > 0 ? qName : localName;
		if ("area".equals(tag)) {
			String id = a.getValue("id");
			String name = a.getValue("name");
			if (id != null && name != null && name.trim().length() > 0) {
				areaNames.put(id.trim(), clip(name));
			}
		} else if ("room".equals(tag)) {
			startRoom(a);
		} else if (room != null && "coord".equals(tag)) {
			room.setGridX(number(a.getValue("x")));
			// The file counts north as +y, the mapper as -y.
			room.setGridY(-number(a.getValue("y")));
			roomZ = number(a.getValue("z"));
		} else if (room != null && "exit".equals(tag)) {
			addExit(a.getValue("direction"), a.getValue("target"));
		}
	}

	private void startRoom(final Attributes a) throws SAXException {
		room = null;
		String id = clip(a.getValue("id"));
		if (id.length() == 0 || id.indexOf(' ') >= 0 || areaOfRoom.containsKey(id)) {
			return;
		}
		if (areaOfRoom.size() >= MAX_ROOMS) {
			throw new SAXException("more than " + MAX_ROOMS + " rooms");
		}
		String area = a.getValue("area");
		roomArea = area != null ? area.trim() : "";
		roomZ = 0;
		room = new MapTile(id, null, 0, 0);
		room.setExternalId(id);
		room.setTitle(clip(a.getValue("title")));
	}

	private void addExit(final String direction, final String target) {
		String dir = clip(direction);
		String to = clip(target);
		if (dir.length() == 0 || to.length() == 0) {
			return;
		}
		String command = commands.get(dir);
		if (command == null) {
			command = dir;
			commands.put(dir, command);
		}
		room.addExit(GameMapStore.exit(room.getId(), command, to));
	}

	@Override
	public void endElement(final String uri, final String localName, final String qName) {
		String tag = qName != null && qName.length() > 0 ? qName : localName;
		if (room == null || !"room".equals(tag)) {
			return;
		}
		MudMap map = areas.get(roomArea);
		if (map == null) {
			map = new MudMap("game-area-" + areas.size(), null);
			areas.put(roomArea, map);
			levels.put(roomArea, new TreeMap<Integer, MapLevel>());
		}
		room.setLevelId(GameMapStore.floor(levels.get(roomArea), roomZ).getId());
		map.getTiles().add(room);
		areaOfRoom.put(room.getId(), roomArea);
		room = null;
	}

	private List<MudMap> finish() throws IOException {
		if (areas.isEmpty()) {
			throw new IOException("no rooms in the map file");
		}
		for (Map.Entry<String, MudMap> e : areas.entrySet()) {
			MudMap map = e.getValue();
			map.setName(nameOf(e.getKey()));
			map.setLevels(new ArrayList<MapLevel>(levels.get(e.getKey()).values()));
			for (MapTile tile : map.getTiles()) {
				for (MapExit exit : tile.getExits()) {
					String other = areaOfRoom.get(exit.getToId());
					if (other != null && !other.equals(e.getKey())) {
						exit.setTargetMap(nameOf(other));
					}
				}
			}
		}
		return new ArrayList<MudMap>(areas.values());
	}

	private String nameOf(final String areaId) {
		String name = areaNames.get(areaId);
		return name != null ? name : "Area " + areaId;
	}

	/** One line without tabs, which is what {@link GameMapStore} keeps a room on. */
	private static String clip(final String s) {
		String t = s != null ? s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim() : "";
		return t.length() > MAX_TITLE ? t.substring(0, MAX_TITLE) : t;
	}

	private static int number(final String s) {
		try {
			return s != null ? (int) Math.round(Double.parseDouble(s.trim())) : 0;
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
