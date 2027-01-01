package com.resurrection.blowtorch2.lib.service.plugin.settings;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Random;

import org.keplerproject.luajava.LuaException;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xmlpull.v1.XmlSerializer;

import com.resurrection.blowtorch2.lib.alias.AliasData;
import com.resurrection.blowtorch2.lib.alias.AliasParser;
import com.resurrection.blowtorch2.lib.mapper.MapDirections;
import com.resurrection.blowtorch2.lib.script.ScriptData;
import com.resurrection.blowtorch2.lib.service.Connection;
import com.resurrection.blowtorch2.lib.service.WindowToken;
import com.resurrection.blowtorch2.lib.service.WindowTokenParser;
import com.resurrection.blowtorch2.lib.service.function.SpecialCommand;
import com.resurrection.blowtorch2.lib.service.plugin.ConnectionSettingsPlugin;
import com.resurrection.blowtorch2.lib.service.plugin.Plugin;
import com.resurrection.blowtorch2.lib.settings.HyperSettings;
import com.resurrection.blowtorch2.lib.speedwalk.DirectionData;
import com.resurrection.blowtorch2.lib.timer.TimerData;
import com.resurrection.blowtorch2.lib.timer.TimerParser;
import com.resurrection.blowtorch2.lib.trigger.TriggerData;
import com.resurrection.blowtorch2.lib.trigger.TriggerParser;

import android.content.Context;
import android.os.Handler;
import android.sax.Element;
import android.sax.ElementListener;
import android.sax.EndElementListener;
import android.sax.RootElement;
import android.sax.StartElementListener;
import android.sax.TextElementListener;
import android.util.Log;
import android.util.Xml;

public class ConnectionSetttingsParser extends PluginParser {

	public enum OPTION_KEY {
		encoding,
		orientation,
		screen_on,
		fullscreen,
		fullscreen_editor,
		use_suggestions,
		floating_buttons_enabled,
		keep_last,
		input_history_size,
		word_complete,
		word_complete_lines,
		word_complete_loose,
		word_complete_typos,
		word_complete_skip_head,
		word_complete_wrong_first,
		word_complete_phrases,
		word_complete_symbols,
		word_complete_next,
		word_complete_short_first,
		word_complete_shorter_first,
		device_state_variables,
		sensor_screen_off,
		sensor_background,
		sensors_enabled,
		sensor_my_shakes,
		word_complete_ghost,
		word_complete_split,
		word_complete_caret,
		word_complete_ghost_lines,
		word_complete_show,
		word_complete_persist,
		word_complete_rank,
		word_complete_pairs,
		word_complete_where,
		word_complete_order,
		word_complete_opacity,
		speak_quiet_typing,
		prompt_bar,
		grow_input_bar,
		lowercase_command_start,
		unaccent_send,
		input_hyphenate,
		input_hyphen_lang,
		input_hyphen_full,
		compatibility_mode,
		local_echo,
		process_system_commands,
		process_semicolon,
		slash_runs_lua,
		ambiguous_wide,
		echo_alias_updates,
		keep_wifi_alive,
		keep_cpu_awake,
		notification_grouping,
		auto_reconnect,
		auto_reconnect_limit,
		cull_extraneous_color,
		debug_telnet,
		sgr1_weight,
		bell_vibrate,
		trigger_sound_stream,
		trigger_sound_warn_silent,
		tap_menu_opacity,
		bell_notification,
		bell_display, use_gmcp, gmcp_supports, log_gmcp, gmcp_feed, gmcp_suggest_modules,
		frame_image_placement, frame_image_lines,
		use_mcp, mcp_packages, log_mcp, mcp_feed, mcp_omit_output, mcp_auto_negotiate,
		use_mtts, use_msdp, use_mssp, use_mccp, use_mxp, log_mxp, mxp_feed,
		show_regex_warning,
		session_log, session_log_echo, session_log_directory, default_settings_directory,
		terminal_width, terminal_height, terminal_size_hint,
		persistent_connection,
		overflow_button_opacity, overflow_button_background, overflow_button_border,
		overflow_button_corner,
		mapper_enabled, mapper_recording_default, mapper_follow, mapper_float,
		mapper_opacity, mapper_path_auto_send, mapper_echo_window, mapper_use_gmcp,
		mapper_gmcp_use_num, mapper_gmcp_use_coords, mapper_gmcp_create_exits,
		mapper_gmcp_grow, mapper_gmcp_policy,
		mapper_auto_reverse_link, mapper_accept_one_way_specials,
		mapper_toolbar_actions,
		mapper_capture_title_regex, mapper_capture_exits_regex, mapper_capture_id_regex,
		mapper_level_up_commands, mapper_level_down_commands, mapper_move_effects,
		extra_text_windows_enabled, extra_text_windows,
		gauge_widgets_enabled, gauge_widgets,
		chat_unread_dot, chat_announce, chat_announce_seconds, chat_android_notify,
		chat_max_messages,
		global_gesture_mode,
		global_gesture_scroll,
		global_gesture_hold_ms,
		global_gesture_show_mode,
		global_gesture_show_arrow,
		global_gesture_show_command,
		global_gesture_two_dir,
		global_gesture_two_copy,
		global_gesture_two_scroll,
		global_gesture_blank_scroll,
		global_gesture_bindings,
		shortcuts_on,
		shortcut_pad,
		shortcut_toprow,
		shortcut_idle,
		shortcut_ctrl_edit,
		shortcut_prefix,
		keyboard_shortcuts
	}
	
	/**
	 * The boolean this replaced: on meant floating, off meant the strip below
	 * the game window. Read from old profiles, never written again.
	 */
	public static final String LEGACY_OVERLAY_KEY = "word_complete_overlay";

	ConnectionSettingsPlugin settings = null;
	public ConnectionSetttingsParser(String location, Context context,
			ArrayList<Plugin> plugins, Handler serviceHandler,Connection parent) {
		super(location, null,context, plugins, serviceHandler,parent);
		// TODO Auto-generated constructor stub
		type = TYPE.INTERNAL;
	}

	//overrided for awesome sake.
	protected void attatchListeners(RootElement root) {
		Element windows = root.getChild("windows");
		Element window = windows.getChild("window");
		/*window.setEndElementListener(new EndElementListener() {

			public void end() {
				Log.e("XMLPARSE","successfuly encountered a window element.");
			}
			
		});*/
		
		
		//Element aliases = root.getChild(BasePluginParser.TAG_ALIASES);
		//Element triggers = root.getChild(BasePluginParser.TAG_TRIGGERS);
		//Element timers = root.getChild(BasePluginParser.TAG_TIMERS);
		Element plugins = root.getChild("plugins");
		
		Element link = plugins.getChild("link");
		///Element timer = timers.getChild("timer");
		//Element trigger = triggers.getChild("trigger");
		//Element alias = aliases.getChild("alias");
		Element script = root.getChild("script");
		Element triggers = root.getChild("triggers");
		Element timers = root.getChild("timers");
		Element directions = root.getChild("directions");
		Element dirEntries = directions.getChild("entry");
		
		//do our attatch listener dance.
		TriggerParser.registerListeners(triggers, GLOBAL_HANDLER, current_trigger, current_timer);
		AliasParser.registerListeners(root, GLOBAL_HANDLER, current_alias);
		TimerParser.registerListeners(timers, GLOBAL_HANDLER, current_trigger, current_timer);
		WindowTokenParser.registerListeners(window, current_window, GLOBAL_HANDLER);
		script.setTextElementListener(new TextElementListener() {

			public void start(Attributes a) {
				current_script_name = a.getValue("",BasePluginParser.ATTR_NAME);
				if(a.getValue("","execute") != null) {
					if(a.getValue("","execute").equals("true")) {
						current_script_execute = true;
					} else {
						current_script_execute = false;
					}
				} else {
					current_script_execute = false;
				}
			}

			public void end(String body) {
				//Log.e("SCRIPT","SCRIPT BODY:\n"+body);
				
				if(current_script_name == null) {
					Random r = new Random();
					r.setSeed(System.currentTimeMillis());
					int rand = r.nextInt();
					
					current_script_name = Integer.toHexString(rand).toUpperCase();
					
				}
				//current_script_body = body;
				ScriptData d = new ScriptData();
				d.setName(current_script_name);
				d.setData(body);
				d.setExecute(current_script_execute);
				settings.getSettings().getScripts().put(current_script_name, d);
			}
			
		});
		
		dirEntries.setStartElementListener(new StartElementListener() {

			@Override
			public void start(Attributes a) {
				DirectionData d = new DirectionData();
				d.setDirection(a.getValue("","dir"));
				d.setCommand(a.getValue("","cmd"));
				String rev = a.getValue("","rev");
				d.setReverse(rev == null ? "" : rev);
				
				settings.getDirections().put(d.getDirection(), d);
			}
			
		});
		
		/*plugins.setStartElementListener(new StartElementListener() {

			public void start(Attributes attributes) {
				Log.e("PARSE","PLUGIN ELEMENT ENCOUNTERED");
			}
			
		});*/
		
		link.setStartElementListener(new StartElementListener() {

			public void start(Attributes a) {
				
				if(a.getValue("", "file") != null) {
					Log.e("XML","LINK NODE ENCOUNTERED");
					String link = a.getValue("","file");
					settings.getLinks().add(link);
				}
				//s
			}
			
		});
		
		Element options = root.getChild("options");
		Element option = options.getChild("option");
		option.setTextElementListener(new TextElementListener() {
			String current_key = null;
			@Override
			public void start(Attributes a) {
				current_key = a.getValue("","key");
			}

			@Override
			public void end(String body) {
				if(current_key == null) {
					return;
				}
				// Profiles written before the bar became a three-way choice say
				// word_complete_overlay=true|false. setOption looks the key up in
				// the options map and drops what it does not find, so without this
				// the player's choice would silently become the default — and
				// handing "false" straight to the list option is worse: ListOption
				// keeps its current value when the text is not a number, so a
				// player who chose the strip would end up floating.
				if(LEGACY_OVERLAY_KEY.equals(current_key)) {
					settings.getSettings().getOptions().setOption(
							OPTION_KEY.word_complete_where.name(),
							Integer.toString("false".equalsIgnoreCase(body.trim())
									? com.resurrection.blowtorch2.lib.window.WordSuggestions.WHERE_BAR
									: com.resurrection.blowtorch2.lib.window.WordSuggestions.WHERE_FLOATING));
					return;
				}
				settings.getSettings().getOptions().setOption(current_key, body);
			}
			
		});
		super.attatchListeners(root);
		
		
	}
	
	private class GlobalHandler implements NewItemCallback {

		public void addAlias(String key, AliasData a) {
			// TODO Auto-generated method stub
			settings.getSettings().getAliases().put(key, a.copy());
		}

		public void addTrigger(String key, TriggerData t) {
			settings.getSettings().getTriggers().put(key, t.copy());
			
		}

		public void addTimer(String key, TimerData t) {
			t.setRemainingTime(t.getSeconds());
			settings.getSettings().getTimers().put(key, t.copy());
		}

		public void addScript(String name, String body, boolean b) {
			// TODO Auto-generated method stub
			
		}
		
		public void addWindow(String name, WindowToken w) {
			settings.getSettings().getWindows().put(w.getName(), w);
		}
		
	}
	
	private GlobalHandler GLOBAL_HANDLER = new GlobalHandler();
	
	public ArrayList<Plugin> load(Connection parent,String dataDir) {
		
		ArrayList<Plugin> result = new ArrayList<Plugin>();
		try {
			settings = new ConnectionSettingsPlugin(serviceHandler,parent,dataDir);
		} catch (LuaException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		
		try {
			result = super.load();
			migrateLegacyUseGmcp();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (SAXException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		result.add(0, settings);
		//plugins.addAll(result);
		
		return result;
	}

	/**
	 * Before the default flipped to off, {@code use_gmcp=true} was omitted from
	 * saves. A saved profile with no key therefore meant "on". Built-in defaults
	 * ({@code path == null}) keep the new plugin default (off).
	 */
	private void migrateLegacyUseGmcp() throws IOException {
		if (path == null || settings == null) {
			return;
		}
		byte[] bytes = snapshotDocumentBytes();
		if (bytes == null || bytes.length == 0) {
			return;
		}
		String doc = new String(bytes, "UTF-8");
		if (doc.contains("key=\"use_gmcp\"") || doc.contains("key='use_gmcp'")) {
			return;
		}
		settings.getSettings().getOptions().setOption("use_gmcp", "true");
	}
	
	public static String outputXML(ConnectionSettingsPlugin p,ArrayList<Plugin> plugins) throws IllegalArgumentException, IllegalStateException, IOException {
		XmlSerializer out = Xml.newSerializer();
		StringWriter writer = new StringWriter();
		//out.setFeature("http://xmlpull.org/v1/doc/features.html#indent-output", true);
		//out.setProperty("http://xmlpull.org/v1/doc/properties.html#serializer-indentation", "  ");
		//out.setProperty("http://xmlpull.org/v1/doc/properties.html#serializer-line-separator", "\n");
		out.setFeature("http://xmlpull.org/v1/doc/features.html#indent-output", true);
		out.setOutput(writer);
		out.startDocument("UTF-8", true);
		out.startTag("", "blowtorch");
		out.attribute("", "xmlversion", "2");
		out.startTag("", "windows");
	
		
		
		for(WindowToken w : p.getSettings().getWindows().values()) {
			WindowTokenParser.saveToXml(out,w);
		}
		
		out.endTag("", "windows");
		
		outputOptions(out,p);
		
		out.startTag("", "triggers");
		for(TriggerData t : p.getSettings().getTriggers().values()) {
			TriggerParser.saveTriggerToXML(out, t);
		}
		out.endTag("", "triggers");
		
		out.startTag("", "aliases");
		for(AliasData a : p.getSettings().getAliases().values()) {
			AliasParser.saveAliasToXML(out, a);
		}
		out.endTag("", "aliases");
		
		out.startTag("","timers");
		for(TimerData t : p.getSettings().getTimers().values()) {
			TimerParser.saveTimerToXML(out, t);
		}
		out.endTag("", "timers");
		
		out.startTag("", "directions");
		for(DirectionData d : p.getDirections().values()) {
			out.startTag("","entry");
			out.attribute("", "dir", d.getDirection());
			out.attribute("", "cmd", d.getCommand());
			if (d.getReverse() != null && d.getReverse().trim().length() > 0) {
				out.attribute("", "rev", d.getReverse().trim());
			}
			out.endTag("","entry");
		}
		out.endTag("", "directions");
		
		for(String key : p.getSettings().getScripts().keySet()) {
			ScriptData d = p.getSettings().getScripts().get(key);
			
			out.startTag("", "script");
			out.attribute("", "name", key);
			if(d.isExecute()) {
				out.attribute("", "execute", "true");
			}
			if(d.getData().endsWith("\n")) {
				out.cdsect(d.getData().substring(0, d.getData().length()-1));
			} else {
				out.cdsect(d.getData());
			}
			out.endTag("", "script");
		}
		
		out.startTag("","plugins");
		for(String link : p.getLinks()) {
			out.startTag("", "link");
			out.attribute("", "file", link);
			out.endTag("", "link");
		}
		
		//output "internal" plugins.
		for(Plugin plugin : plugins) {
			if(plugin.getStorageType().equals("INTERNAL")) {
				PluginParser.saveToXml(out,plugin);
			}// else {
				
			//}
		}
		
		
		out.endTag("", "plugins");
		out.endTag("", "blowtorch");
		out.endDocument();
		
		//go back through the link list and check if the settings are dirty, if so then save the link.
		/*for(String link : p.getLinks()) {
			for(Plugin plugin : plugins) {
				if(plugin.getStorageType().equals("EXTERNAL") && plugin.getSettings().isDirty() &&) {
					String filename = plugin.getFullPath();
					File file = new File(filename);
					FileOutputStream fos = new FileOutputStream(file);
					fos.write(Plugin.outputXML(plugin.getSettings()).getBytes());
					fos.close();
				}
			}
		}*/
		
		return writer.toString();
	}
	
	private static void outputOptions(XmlSerializer out,ConnectionSettingsPlugin p) throws IllegalArgumentException, IllegalStateException, IOException {
		out.startTag("", "options");
		SettingsGroup g = p.getSettings().getOptions();
		dumpOptions(out,g);
		out.endTag("", "options");
	}
	
	/** Keys this parser owns. Lookup, so a foreign key costs nothing to skip. */
	private static final java.util.HashSet<String> CONNECTION_OPTION_KEYS =
			new java.util.HashSet<String>();
	static {
		for (OPTION_KEY k : OPTION_KEY.values()) {
			CONNECTION_OPTION_KEYS.add(k.name());
		}
	}

	/** @return true if {@code key} is a connection option this parser should write. */
	public static boolean isConnectionOptionKey(final String key) {
		return key != null && CONNECTION_OPTION_KEYS.contains(key);
	}

	private static void dumpOptions(XmlSerializer out,SettingsGroup o) throws IllegalArgumentException, IllegalStateException, IOException {
		for(Option tmp : o.getOptions()) {
			if(tmp instanceof SettingsGroup) {
				dumpOptions(out,(SettingsGroup)tmp);
			} else {
				BaseOption opt = (BaseOption)tmp;
				// Root options now contain the main window's group (see
				// ConnectionSettingsIO.buildSettingsPage). Those keys belong to
				// WindowTokenParser and are written there, inside <window>. We still
				// recurse so the nested "Extra text" group is reached, but a key we
				// do not own is skipped rather than thrown on.
				if (!isConnectionOptionKey(opt.getKey())) {
					continue;
				}
				try {
					boolean dooutput = false;
					OPTION_KEY key = OPTION_KEY.valueOf(opt.getKey());
					switch(key) {
					case slash_runs_lua:
					case process_semicolon:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case encoding:
						// Always persist encoding; runtime default is UTF-8 (needed for chafa / Unicode art).
						dooutput = true;
						break;
					case orientation:
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case screen_on:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case fullscreen:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case ambiguous_wide:
					case fullscreen_editor:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case use_suggestions:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case floating_buttons_enabled:
						// Default is true; persist explicit false so disable sticks.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case keep_last:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case input_history_size:
						// Never persisted before: the key was simply missing from this
						// enum, so the writer skipped it as a foreign key and the size
						// went back to 75 on every restart.
						// 75 is the option's default, set in ConnectionSettingsPlugin.
						if((Integer)opt.getValue() != 75) {
							dooutput = true;
						}
						break;
					case word_complete:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_lines:
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.window.WordSuggestions.DEFAULT_MAX_LINES) {
							dooutput = true;
						}
						break;
					case word_complete_loose:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_typos:
						// Default is true; persist when the player turns it off.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case word_complete_skip_head:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case word_complete_wrong_first:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_phrases:
						// Default is false; see ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_symbols:
						// Default is false; see ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_next:
						// Default is true; persist when the player turns it off.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case word_complete_short_first:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_shorter_first:
						// Default is false; see ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case device_state_variables:
						// Default is false; see ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case sensor_screen_off:
					case sensor_background:
						// Default is false; see ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case sensors_enabled:
						// Default is true. Only a world that was silenced is written.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case sensor_my_shakes:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_ghost:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_split:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_caret:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_ghost_lines:
						if((Integer)opt.getValue() != 1) {
							dooutput = true;
						}
						break;
					case word_complete_show:
						if((Integer)opt.getValue() != 8) {
							dooutput = true;
						}
						break;
					case word_complete_persist:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_rank:
						// Default is true; persist when the player turns it off.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case word_complete_pairs:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case word_complete_where:
						// A list, so an Integer index. Default is floating; see
						// ConnectionSettingsPlugin. Miss this case and the key is
						// dropped as foreign and never written — which is what
						// input_history_size above did.
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.window.WordSuggestions.DEFAULT_WHERE) {
							dooutput = true;
						}
						break;
					case word_complete_order:
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.window.WordSuggestions.DEFAULT_ORDER) {
							dooutput = true;
						}
						break;
					case speak_quiet_typing:
						// Default is false; see ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
				case word_complete_opacity:
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.window.WordSuggestions.DEFAULT_OPACITY) {
							dooutput = true;
						}
						break;
					case prompt_bar:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case grow_input_bar:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case lowercase_command_start:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case unaccent_send:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case input_hyphenate:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case input_hyphen_lang:
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case input_hyphen_full:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case compatibility_mode:
						// Default is true; persist when the player turns it off.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case local_echo:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case process_system_commands:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case echo_alias_updates:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case keep_wifi_alive:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case keep_cpu_awake:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case notification_grouping:
						// List index; default 0 (one stack). Keep in sync with the plugin.
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case cull_extraneous_color:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case debug_telnet:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case sgr1_weight:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case show_regex_warning:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case use_gmcp:
						// Always persist. Default flipped to false for new profiles;
						// a missing key on load still means the old implicit-on (see
						// migrateLegacyUseGmcp). If we only wrote non-defaults, a
						// fresh world that saved "off" would look like a legacy
						// profile on the next load and GMCP would turn itself on.
						dooutput = true;
						break;
					case gmcp_supports:
						if(!((String)opt.getValue()).equals("\"Char 1\", \"Room 1\", \"Core 1\", \"Char.Login 1\", \"Client.Media 1\"")) {
							dooutput = true;
						}
						break;
					case log_gmcp:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case gmcp_feed:
						// Default false; persist true so enable sticks across reconnect.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case gmcp_suggest_modules:
						// Default true since 2.2.0; persist false so opting *out*
						// sticks. Written the other way round, turning it off would
						// silently come back on at the next load.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case frame_image_placement:
						// 0 = its own window, the default.
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case frame_image_lines:
						if((Integer)opt.getValue() != 12) {
							dooutput = true;
						}
						break;
					case use_mcp:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case mcp_packages:
						if(!((String)opt.getValue()).equals(com.resurrection.blowtorch2.lib.service.McpPackageRegistry.DEFAULT_PACKAGES)) {
							dooutput = true;
						}
						break;
					case log_mcp:
					case mcp_feed:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case mcp_omit_output:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mcp_auto_negotiate:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case use_mtts:
					case use_msdp:
					case use_mssp:
						// All default false; persist true so enable sticks.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case use_mccp:
						// Defaults true, so it is the off state that has to be persisted.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case use_mxp:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case log_mxp:
					case mxp_feed:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case session_log:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case session_log_echo:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case session_log_directory:
						if(opt.getValue() != null && !((String)opt.getValue()).equals("")) {
							dooutput = true;
						}
						break;
					case default_settings_directory:
						if(opt.getValue() != null && !((String)opt.getValue()).equals("")) {
							dooutput = true;
						}
						break;
					case bell_vibrate:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case trigger_sound_stream:
						// A list, so an Integer index. Miss this case and the key is
						// dropped as foreign and the player's choice never written.
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.util.TriggerSounds.DEFAULT_STREAM) {
							dooutput = true;
						}
						break;
					case trigger_sound_warn_silent:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case tap_menu_opacity:
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.window.MainWindow.DEFAULT_TAP_MENU_OPACITY) {
							dooutput = true;
						}
						break;
					case bell_notification:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case bell_display:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
					case auto_reconnect:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case auto_reconnect_limit:
						if((Integer)opt.getValue() != 5) {
							dooutput = true;
						}
						break;
					case terminal_width:
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case terminal_height:
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case terminal_size_hint:
						// Default is false (tip off). Persist true so enabling the tip sticks.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case persistent_connection:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case overflow_button_opacity:
						if((Integer)opt.getValue()
								!= ConnectionSettingsPlugin.OVERFLOW_OPACITY_DEFAULT) {
							dooutput = true;
						}
						break;
					case overflow_button_background:
					case overflow_button_border:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case overflow_button_corner:
						// A list, so an Integer index. Default is bottom right;
						// see OverflowButtonCorner. Miss this case and the key
						// is dropped as foreign and never written.
						if((Integer)opt.getValue()
								!= com.resurrection.blowtorch2.lib.window.OverflowButtonCorner.DEFAULT) {
							dooutput = true;
						}
						break;
					case mapper_enabled:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_recording_default:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case mapper_follow:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_float:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_opacity:
						if((Integer)opt.getValue() != 85) {
							dooutput = true;
						}
						break;
					case mapper_path_auto_send:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case mapper_echo_window:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_use_gmcp:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_gmcp_use_num:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_gmcp_use_coords:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case mapper_gmcp_create_exits:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_gmcp_grow:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_gmcp_policy:
						if(opt.getValue() != null && !((String)opt.getValue()).equals("sync")) {
							dooutput = true;
						}
						break;
					case mapper_auto_reverse_link:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case mapper_accept_one_way_specials:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case mapper_toolbar_actions:
						if(opt.getValue() != null && !((String)opt.getValue()).equals(
								"record,follow,level-,level+,find,undo,center,close")) {
							dooutput = true;
						}
						break;
					case mapper_capture_title_regex:
						if(opt.getValue() != null && !((String)opt.getValue()).equals(
								"^([A-Z].*)$")) {
							dooutput = true;
						}
						break;
					case mapper_capture_id_regex:
						if (opt.getValue() != null && ((String) opt.getValue()).length() > 0) {
							dooutput = true;
						}
						break;
					case mapper_capture_exits_regex:
						if(opt.getValue() != null && !((String)opt.getValue()).equals(
								"(?i)exits?:\\s*(.*)")) {
							dooutput = true;
						}
						break;
					case mapper_level_up_commands:
						if(opt.getValue() != null && !((String)opt.getValue()).equals(
								"u,up,climb,ascend")) {
							dooutput = true;
						}
						break;
					case mapper_level_down_commands:
						if(opt.getValue() != null && !((String)opt.getValue()).equals(
								"d,down,descend")) {
							dooutput = true;
						}
						break;
					case mapper_move_effects:
						if(opt.getValue() != null && !((String)opt.getValue()).equals(
								MapDirections.defaultMoveEffectsString())) {
							dooutput = true;
						}
						break;
					case extra_text_windows_enabled:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case extra_text_windows:
						if(opt.getValue() != null && !((String)opt.getValue()).equals("[]")
								&& !((String)opt.getValue()).equals("")) {
							dooutput = true;
						}
						break;
					case gauge_widgets_enabled:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case gauge_widgets:
						if(opt.getValue() != null && !((String)opt.getValue()).equals("[]")
								&& !((String)opt.getValue()).equals("")) {
							dooutput = true;
						}
						break;
					case chat_unread_dot:
						// Default true in ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case chat_announce:
						// List index; default 0 (Off). Keep in sync with the plugin.
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case chat_announce_seconds:
						// Default 60 in ConnectionSettingsPlugin.
						if((Integer)opt.getValue() != 60) {
							dooutput = true;
						}
						break;
					case chat_android_notify:
						// Default false in ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case chat_max_messages:
						// Default 4000 in ConnectionSettingsPlugin.
						if((Integer)opt.getValue() != 4000) {
							dooutput = true;
						}
						break;
					case global_gesture_mode:
						if((Integer)opt.getValue() != 0) {
							dooutput = true;
						}
						break;
					case global_gesture_scroll:
						if((Integer)opt.getValue() != 1) {
							dooutput = true;
						}
						break;
					case global_gesture_hold_ms:
						if((Integer)opt.getValue() != 280) {
							dooutput = true;
						}
						break;
					case global_gesture_show_mode:
						// Stored either way. Leaving the key out reloads the plugin default.
						dooutput = opt.getValue() instanceof Boolean;
						break;
					case global_gesture_show_arrow:
					case global_gesture_show_command:
					case global_gesture_two_dir:
					case global_gesture_two_copy:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case global_gesture_two_scroll:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case global_gesture_blank_scroll:
						// Default false in ConnectionSettingsPlugin.
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case global_gesture_bindings:
						if(opt.getValue() != null && !opt.getValue().toString().equals("")) {
							dooutput = true;
						}
						break;
					case shortcuts_on:
					case shortcut_toprow:
					case shortcut_idle:
					case shortcut_prefix:
						if((Boolean)opt.getValue() != false) {
							dooutput = true;
						}
						break;
					case shortcut_pad:
					case shortcut_ctrl_edit:
						if((Boolean)opt.getValue() != true) {
							dooutput = true;
						}
						break;
					case keyboard_shortcuts:
						if(opt.getValue() != null && !opt.getValue().toString().equals("")) {
							dooutput = true;
						}
						break;
					}
					if(dooutput) {
						out.startTag("", "option");
						out.attribute("", "key", opt.getKey());
						out.text(opt.getValue().toString());
						out.endTag("", "option");
					}
				} catch (IllegalArgumentException e){
					
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logThrowable("ConnectionSetttingsParser.write settings option", e);
				}
			}
		}

	}

}
