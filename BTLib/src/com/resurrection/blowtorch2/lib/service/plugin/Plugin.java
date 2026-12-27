package com.resurrection.blowtorch2.lib.service.plugin;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.keplerproject.luajava.JavaFunction;
import org.keplerproject.luajava.LuaException;
import org.keplerproject.luajava.LuaObject;
import org.keplerproject.luajava.LuaState;
import org.keplerproject.luajava.LuaStateFactory;
import org.xmlpull.v1.XmlSerializer;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.os.Handler;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;
import android.util.Xml;

import com.resurrection.blowtorch2.lib.responder.GameText;
import com.resurrection.blowtorch2.lib.alias.AliasData;
import com.resurrection.blowtorch2.lib.alias.AliasLocalEcho;
import com.resurrection.blowtorch2.lib.alias.AliasParser;
import com.resurrection.blowtorch2.lib.alias.AliasExpansion;
import com.resurrection.blowtorch2.lib.alias.AliasPattern;
import com.resurrection.blowtorch2.lib.alias.AliasRecursion;
import com.resurrection.blowtorch2.lib.alias.AliasSetVariables;
import com.resurrection.blowtorch2.lib.alias.AnchoredAliasCaptures;
import com.resurrection.blowtorch2.lib.responder.IteratorModifiedException;
import com.resurrection.blowtorch2.lib.responder.TriggerResponder;
import com.resurrection.blowtorch2.lib.script.ScriptData;
import com.resurrection.blowtorch2.lib.service.Colorizer;
import com.resurrection.blowtorch2.lib.service.Connection;
import com.resurrection.blowtorch2.lib.service.ConnectionPluginCallback;
import com.resurrection.blowtorch2.lib.service.SettingsChangedListener;
import com.resurrection.blowtorch2.lib.service.StellarService;
import com.resurrection.blowtorch2.lib.service.LuaLibraryHelper;
import com.resurrection.blowtorch2.lib.service.WindowToken;
import com.resurrection.blowtorch2.lib.service.plugin.function.NoteFunction;
import com.resurrection.blowtorch2.lib.service.plugin.settings.BaseOption;
import com.resurrection.blowtorch2.lib.service.plugin.settings.Option;
import com.resurrection.blowtorch2.lib.service.plugin.settings.PluginSettings;
import com.resurrection.blowtorch2.lib.service.plugin.settings.SettingsGroup;
import com.resurrection.blowtorch2.lib.timer.TimerData;
import com.resurrection.blowtorch2.lib.timer.TimerParser;
import com.resurrection.blowtorch2.lib.timer.TimerSchedule;
import com.resurrection.blowtorch2.lib.trigger.TriggerData;
import com.resurrection.blowtorch2.lib.trigger.TriggerOrder;
import com.resurrection.blowtorch2.lib.trigger.TriggerParser;
import com.resurrection.blowtorch2.lib.trigger.condition.ConditionEvaluator;
import com.resurrection.blowtorch2.lib.window.TextTree;
import com.resurrection.blowtorch2.lib.window.TextTree.Line;

public class Plugin implements SettingsChangedListener {
	//we are a lua plugin.
	//we can give users 
	//Matcher colorStripper = StellarService.colordata.matcher("");
	LuaState L = null;
	private PluginSettings settings = null;
	Handler mHandler = null;
	Handler innerHandler = null;
	//private String mName = null;
	private String fullPath;
	private String shortName;
	ConnectionPluginCallback parent;
	Context mContext;
	StringBuffer joined_alias = new StringBuffer();
	Pattern alias_replace = Pattern.compile(joined_alias.toString());
	Matcher alias_replacer = alias_replace.matcher("");
	String mEncoding = "UTF-8";
	/** Live scheduler entries by timer name.
	 *
	 * Concurrent, not a HashMap: three threads touch it. CustomTimerTask.run removes
	 * from the java.util.Timer thread as a one-shot fires, start/stop/pause/cancel run
	 * on the connection handler, and updateTimerProgress iterates it on a binder thread
	 * out of getTimers(). The comment in CustomTimerTask.run records an NPE here that
	 * killed :stellar twice on 31 July 2026; that was guarded at the one site, while the
	 * map itself stayed unsynchronised and could also throw ConcurrentModificationException.
	 */
	final java.util.concurrent.ConcurrentHashMap<String, CustomTimerTask> timerTasks =
			new java.util.concurrent.ConcurrentHashMap<String, CustomTimerTask>();
	private boolean enabled = true;
	private String scriptBlock = "/";
	//private ArrayList<Integer> optionSkipSaveList = new ArrayList<Integer>();
	
	public static final int LUA_TNIL = 0;
	public static final int LUA_TBOOLEAN = 1;
	public static final int LUA_TTABLE = 5;
	public static final int LUA_TNUMBER = 3;
	public static final int LUA_TSTRING = 4;
	
	
	public Plugin(Handler h,ConnectionPluginCallback parent,String path,String dataDir) throws LuaException {
		setSettings(new PluginSettings());
		mHandler = h;
		L = LuaStateFactory.newLuaState();
		L.openLibs();
		//set up the path and cpath.
		
		
		
		//this is going to get ugly.
		//L.newTable();
		//L.pushString("package");
		//L.pushValue(-2);
		//L.setTable(LuaState.LUA_GLOBALSINDEX);
		
		//L.newTable();
		//L.pushString("preload");
		//L.pushValue(-2);
		//L.setTable(-4);
		//L.remove(-2);
		
		//L.pushString("lsqlite3");
		//--L.
		
		
		this.parent = parent;
		mContext = parent.getContext();
		//initTimers();
		initLua(path,dataDir);
		
	}
	
	public Plugin(PluginSettings settings,Handler h,ConnectionPluginCallback parent,String path,String dataDir) throws LuaException {
		this.settings = settings;
		mHandler = h;
	
		L = LuaStateFactory.newLuaState();
		mContext = parent.getContext();
		this.parent = parent;
		
		//initTimers();
		
		initLua(path,dataDir);
	}
	
	/*public Plugin(Handler serviceHandler, ConnectionPluginCallback parent2,
			String path) {
		this.mPath = path;
		
	}*/

	HashMap<String,Long> timerStartTimes;
	
	public void initTimers() {
		// Responders must run on the connection handler thread, not whichever thread
		// happened to call loadPlugins — same looper as trigger processing.
		if (mHandler != null) {
			innerHandler = new Handler(mHandler.getLooper()) {
				public void handleMessage(Message msg) {
					switch (msg.what) {
					case 100:
						DoTimerResponders((String) msg.obj);
						break;
					}
				}
			};
		} else {
			innerHandler = new Handler() {
				public void handleMessage(Message msg) {
					switch (msg.what) {
					case 100:
						DoTimerResponders((String) msg.obj);
						break;
					}
				}
			};
		}
		timerStartTimes = new HashMap<String,Long>();
		CONNECTION_TIMER = new Timer("blowtorch_"+this.getName()+"_timer",true);
		
		for(TimerData timer : settings.getTimers().values()) {
			timer.setRemainingTime(timer.getSeconds());
			if(timer.isPlaying()) {
				
				//l//ong startTime = SystemClock.elapsedRealtime();
				//CustomTimerTask task = new CustomTimerTask(timer.getName());
				//if(timer.isRepeat()) {
				//	timer.setStartTime(startTime);
				//	CONNECTION_TIMER.schedule(task, timer.getSeconds()*1000, timer.getSeconds()*1000);
				//} else {
				//	timer.setStartTime(startTime);
				//	CONNECTION_TIMER.schedule(task, timer.getSeconds()*1000);
				//}
				timer.setPlaying(false);
				startTimer(timer.getName());
			}
		}
	}

	private void initLua(String launchPath,String mDataDir) throws LuaException {
		//need to set up global functions, it all goes here.
		
		if(mDataDir == null) {
			//this is bad.
		} else {
			
			//set up the path/cpath.
			//TODO: add the plugin load path.
			String packagePath = mDataDir + "/lua/share/5.1/?.lua";
			if(launchPath != null && !launchPath.equals("")) {
				if(launchPath.contains("autohunt")) {
					int ten = launchPath.length();
					
				}
				File file = new File(launchPath);
				String dir = file.getParent();
				//file.getPar
				//L.pushString(dir);
				packagePath += ";" + dir + "/?.lua";
			}
			L.getGlobal("package");
			L.pushString(packagePath);
			L.setField(-2, "path");
			
			L.pushString(LuaLibraryHelper.buildCPath(mContext, mDataDir));
			L.setField(-2, "cpath");
			L.pop(1);
			
		}
		TriggerEnabledFunction tef = new TriggerEnabledFunction(L, this);
		tef.register("EnableTrigger");
		EnableAliasFunction eaf = new EnableAliasFunction(L, this);
		eaf.register("EnableAlias");
		NewAliasFunction naf = new NewAliasFunction(L, this);
		naf.register("NewAlias");
		NewTimerFunction newTimer = new NewTimerFunction(L, this);
		newTimer.register("NewTimer");
		HttpRequestFunction http = new HttpRequestFunction(L, this);
		http.register("HttpRequest");
		new ScheduleCallbackFunction(L, this).register("ScheduleCallback");
		new CancelCallbackFunction(L, this).register("CancelCallback");
		L.pushJavaObject(settings.getTriggers());
		L.setGlobal("triggers");
		
		L.pushJavaObject(mContext);
		L.setGlobal("context");

		try {
			String dn = parent.getDisplayName();
			String hn = parent.getHostName();
			L.pushString(dn != null ? dn : "");
			L.setGlobal("connection_display");
			L.pushString(hn != null ? hn : "");
			L.setGlobal("connection_host");
		} catch (Throwable t) {
			L.pushString("");
			L.setGlobal("connection_display");
			L.pushString("");
			L.setGlobal("connection_host");
		}
		
		NoteFunction nf = new NoteFunction(L,this,mHandler);
		nf.register("Note");
		
		//DrawWindowFunction dwf = new DrawWindowFunction(L,this,mHandler);
		//dwf.register("DrawWindow");
		
		WindowFunction wf = new WindowFunction(L, this);
		ExecuteScriptFunction esf = new ExecuteScriptFunction(L, this);
		GetWindowFunction mwf = new GetWindowFunction(L, this);
		WindowBufferFunction wbf = new WindowBufferFunction(L, this);
		RegisterFunctionCallback rfc = new RegisterFunctionCallback(L, this);
		WindowXCallSFunction wxctf = new WindowXCallSFunction(L, this);
		AppendLineToWindowFunction altwf = new AppendLineToWindowFunction(L, this);
		InvalidateWindowTextFunction iwtf = new InvalidateWindowTextFunction(L, this);
		CreateTextWindowFunction ctwf = new CreateTextWindowFunction(L, this);
		DestroyTextWindowFunction dtwf = new DestroyTextWindowFunction(L, this);
		ListTextWindowsFunction ltwf = new ListTextWindowsFunction(L, this);
		ShowTextWindowFunction stwf = new ShowTextWindowFunction(L, this);
		ClearTextWindowFunction cltwf = new ClearTextWindowFunction(L, this);
		NoteToWindowFunction ntwf = new NoteToWindowFunction(L, this);
		WindowExistsFunction wef = new WindowExistsFunction(L, this);
		GMCPSendFunction gsf = new GMCPSendFunction(L, this);
		MCPSendFunction msf = new MCPSendFunction(L, this);
		GetMcpStatusFunction gmsf = new GetMcpStatusFunction(L, this);
		UserPresentFunction upf = new UserPresentFunction(L, this);
		WindowXCallBFunction wxcbf = new WindowXCallBFunction(L, this);
		GetExternalStorageDirectoryFunction gesdf = new GetExternalStorageDirectoryFunction(L, this);
		GetDisplayDensityFunction gdsdf = new GetDisplayDensityFunction(L, this);
		AppendWindowSettingsFunction awsf = new AppendWindowSettingsFunction(L, this);
		GetStatusBarHeight gsbshf = new GetStatusBarHeight(L, this);
		//StatusBarHiddenMethod sghm = new StatusBarHiddenMethod(L);
		GetActionBarHeightFunction gabhf = new GetActionBarHeightFunction(L, this);
		GetPluginInstallDirectoryFunction gpidf = new GetPluginInstallDirectoryFunction(L, this);
		SendToServerFunction stsf = new SendToServerFunction(L, this);
		GetPluginIdFunction gpuidf = new GetPluginIdFunction(L, this);
		GetPluginSettingsFunction gpsf = new GetPluginSettingsFunction(L, this);
		ReloadSettingsFunction rlsf = new ReloadSettingsFunction(L, this);
		SaveSettingsFunction ssfun = new SaveSettingsFunction(L, this);
		NewTriggerFunction ntf = new NewTriggerFunction(L, this);
		DeleteTriggerFunction dtf = new DeleteTriggerFunction(L, this);
		CallPluginFunction cpf = new CallPluginFunction(L, this);
		PluginSupportsFunction psf = new PluginSupportsFunction(L, this);
		EnableTriggerGroupFunction etgf = new EnableTriggerGroupFunction(L, this);
		SimulateInputFunction sif = new SimulateInputFunction(L, this);
		DeleteTriggerGroupFunction dtgf = new DeleteTriggerGroupFunction(L, this);
		GetPluginNameFunction gpnf = new GetPluginNameFunction(L, this);
		SetVariableFunction svf = new SetVariableFunction(L, this);
		GetVariableFunction gvf = new GetVariableFunction(L, this);
		UnsetVariableFunction uvf = new UnsetVariableFunction(L, this);
		//common functions
		
		gabhf.register("GetActionBarHeight");
		gdsdf.register("GetDisplayDensity");
		gesdf.register("GetExternalStorageDirectory");
		gpuidf.register("GetPluginID");
		gpidf.register("GetPluginInstallDirectory");
		gsbshf.register("GetStatusBarHeight");
		stsf.register("SendToServer");
		//server functions
		altwf.register("AppendLineToWindow");
		awsf.register("AppendWindowSettings");
		ctwf.register("CreateTextWindow");
		dtwf.register("DestroyTextWindow");
		ltwf.register("ListTextWindows");
		stwf.register("ShowTextWindow");
		cltwf.register("ClearTextWindow");
		ntwf.register("NoteToWindow");
		wef.register("WindowExists");
		esf.register("ExecuteScript");
		gpsf.register("GetPluginSettings");
		mwf.register("GetWindowTokenByName");
		iwtf.register("InvalidateWindowText");
		wf.register("NewWindow");
		rlsf.register("ReloadSettings");
		rfc.register("RegisterSpecialCommand");
		ssfun.register("SaveSettings");
		gsf.register("Send_GMCP_Packet");
		msf.register("Send_MCP_Packet");
		gmsf.register("Get_MCP_Status");
		upf.register("UserPresent");
		wbf.register("WindowBuffer");
		wxctf.register("WindowXCallS");
		wxcbf.register("WindowXCallB");
		ntf.register("NewTrigger");
		dtf.register("DeleteTrigger");
		cpf.register("CallPlugin");
		psf.register("PluginSupports");
		etgf.register("EnableTriggerGroup");
		sif.register("Simulate");
		PluginInspectLuaFunctions.registerAll(L, this);
		dtgf.register("DeleteTriggerGroup");
		gpnf.register("GetPluginName");
		svf.register("SetVariable");
		gvf.register("GetVariable");
		uvf.register("UnsetVariable");
		/*L.getGlobal("Note");
		L.pushString("this is a test");
		int ret = L.pcall(1, 0, 0);
		if(ret != 0) {
			Log.e("LUA","TRIED TO CALL NOTE BUT FAILED: "+L.getLuaObject(L.getTop()).getString());
		}*/
		
		
		
		
		/*L.pushNil();
		while(L.next(LuaState.LUA_GLOBALSINDEX) != 0) {
			String two = L.typeName(L.type(-2));
			String one = L.typeName(L.type(-1));
			Log.e("LUA","value: " + two + " data: " + one);
		}*/
	}
	
	//public void 

	public void setSettings(PluginSettings settings) {
		this.settings = settings;
		
	}

	public PluginSettings getSettings() {
		return settings;
	}
	
	private final HashMap<String,String> captureMap = new HashMap<String,String>();
	/*public void process(TextTree input,StellarService service,boolean windowOpen,Handler pump,String display) {
		//if(this.settings.getName().equals("map_miniwindow")) {
			//inspection
		//<String,TriggerData> triggers = this.settings.getTriggers();
		//	Collection<TriggerData> c = triggers.values();
		//	c.contains("foo");
		//}
		String host = "";
		int port = 0;
		if(this.settings.getTriggers().size() == 0) return;
		if(sortedTriggers == null) {
			sortTriggers();
		}
		
		List<TriggerData> triggers = sortedTriggers;//new ArrayList<TriggerData>(this.settings.getTriggers().values());
//		Collections.sort(triggers,new Comparator() {
//		
//			
//			
//
//			public int compare(Object arg0, Object arg1) {
//				// TODO Auto-generated method stub
//				TriggerData a = (TriggerData)arg0;
//				TriggerData b = (TriggerData)arg1;
//				//if(a.getSequence() == 5 || b.getSequence() == 5) {
//					//Log.e("COMP","STOP HERE");
//				//}
//				if(a.getSequence() > b.getSequence()) return 1;
//				if(a.getSequence() < b.getSequence()) return -1;
//				
//				return 0;
//			}
//			
//		});
//		//sick ass shit in the hiznizouous
		ListIterator<TextTree.Line> it = input.getLines().listIterator(input.getLines().size());
		boolean keepEvaluating = true;
		int lineNum = input.getLines().size();
		while(it.hasPrevious() && keepEvaluating) {
			boolean done = false;
			boolean modified = false;
			//while(!done) {
				
				//try {
					TextTree.Line l = it.previous();
				//} catch(ConcurrentModificationException e) {
				//	modified = true;
				//	it = input.getLines().listIterator(input.getLines().size() - 1)
				//}
			//}
			//if(!modified) {
				lineNum = lineNum - 1;
			//}
			//StringBuffer tmp = TextTree.deColorLine(l);
			//test this line against each trigger.
			String str = TextTree.deColorLine(l).toString();
			for(TriggerData t : triggers) {
				if(!t.isInterpretAsRegex() && (t.getPattern().startsWith("%")
						|| t.getPattern().startsWith("@"))) {
					
				} else {
					if(t.isEnabled()) {
						
						t.getMatcher().reset(str);
						while(t.getMatcher().find() && keepEvaluating) {
							if(t.isFireOnce() && t.isFired()) {
								//do nothiong
							} else {
								if(t.isFireOnce()) {
									t.setFired(true);
								}
								
								captureMap.clear();
								for(int i=0;i<=t.getMatcher().groupCount();i++) {
									captureMap.put(Integer.toString(i), t.getMatcher().group(i));
								}
								for(TriggerResponder responder : t.getResponders()) {
									try {
										responder.doResponse(service.getApplicationContext(),input,lineNum,it,l,0,0,"",t, display,host,port, StellarService.getNotificationId(), windowOpen, pump,captureMap,L,t.getName(),mEncoding);
									} catch(IteratorModifiedException e) {
										it = e.getIterator();
									}
									if(input.getLines().size() == 0) {
										return;
									}
								}
								if(!t.isKeepEvaluating()) {
									keepEvaluating = false;
									break;
								}
								
								
							}
						}
					}
				}
			}
		}
		//return null;
	}
	
	public boolean process2(TextTree.Line l,String stripped,int lineNum,TextTree input,StellarService service,boolean windowOpen,Handler pump,String display) throws IteratorModifiedException {
		boolean modified = false;
		if(getSettings().getTriggers().size() == 0) return false;
		if(sortedTriggers == null) {
			sortTriggers();
			buildTriggerSystem();
			if(sortedTriggers == null) {
				return false;
			}
		}
		String host = "";
		int port = 0;
		//for(TriggerData t: sortedTriggers) {
		//	if(!t.isInterpretAsRegex() && t.getPattern().startsWith("%")) {
				
		//	} else {
				//if(t.isEnabled()) {
					massiveMatcher.reset(stripped);
					while(massiveMatcher.find()) {
						int index = -1;
						for(int i=1;i<=massiveMatcher.groupCount();i++) {
							if(massiveMatcher.group(i) != null) {
								index = i;
								i = massiveMatcher.groupCount()+1;
							}
						}
						
						if(index > 0) {
							TriggerData t = sortedTriggerMap.get(index);
							if(t.isFireOnce() && t.isFired()) {
								
							} else {
								if(t.isFireOnce()) {
									t.setFired(true);
								}
							}
							
							int start = massiveMatcher.start();
							int end = massiveMatcher.end();
							String matched = massiveMatcher.group(0);
							
							captureMap.clear();
							for(int i=index;i<=(t.getMatcher().groupCount()+index);i++) {
								captureMap.put(Integer.toString(i), massiveMatcher.group(i));
							}
							
							for(TriggerResponder responder : t.getResponders()) {
	
									responder.doResponse(service.getApplicationContext(),input,lineNum,null,l,start,end,matched,t, display,host,port, StellarService.getNotificationId(), windowOpen, pump,captureMap,L,t.getName(),mEncoding);
								
								if(input.getLines().size() == 0) {
									return true;
								}
							}
							if(!t.isKeepEvaluating()) {
								//keepEvaluating = false;
								break;
							}
						}
					}
				//}
			//}
		//}
			
		return modified;
	}*/
	
	public void initScripts(ArrayList<WindowToken> windows) {
		//for(Script)
		
		
		/*for(String script : settings.getScripts().keySet()) {
			//Log.e("LUA","ATTEMPTING TO LOAD:" + script + "\n" + settings.getScripts().get(script));
			if(script.equals("global")) {
				int ret =L.LdoString(settings.getScripts().get(script));
				if(ret != 0) {
					Log.e("LUA","PROBLEM LOADING SCRIPT:" + L.getLuaObject(-1).getString());
				}
			}
		}*/
	}
	


	


	
	
	

/*! \page page1 Lua Functions
 
\subsection sec1 Note
This is the basic linkage between Lua and the Console. The function will echo the parameter string to the main window.
\par Full Signature
\luacode
Note(text)
\endluacode
\param text The text to echo back
\returns nothing
\par Example
\luacode
Note("Example text!")
\endluacode
*/ 


	
	

	


	


	


	

	public void shutdown() {
		cancelScheduledCallbacks();
		//L.close();
		L = null;
	}

	/** {@code ScheduleCallback}: what = the script's id, obj = the function name. */
	private Handler mScheduledCallbacks;

	/** False when this plugin has no connection looper to run on. */
	boolean scheduleCallback(int id, String function, long delayMillis) {
		if (mHandler == null) {
			return false;
		}
		if (mScheduledCallbacks == null) {
			mScheduledCallbacks = new Handler(mHandler.getLooper()) {
				public void handleMessage(Message msg) {
					// Same rule as timers: a disabled plugin's callback is dropped.
					if (L == null || !isEnabled() || !(msg.obj instanceof String)) {
						return;
					}
					execute((String) msg.obj, Integer.toString(msg.what));
				}
			};
		}
		return mScheduledCallbacks.sendMessageDelayed(
				mScheduledCallbacks.obtainMessage(id, function), clampDelay(delayMillis));
	}

	/** uptime + Long.MAX_VALUE overflows and fires at once; cap at 30 days. */
	static long clampDelay(long delayMillis) {
		return Math.min(Math.max(0L, delayMillis), 30L * 24 * 60 * 60 * 1000);
	}

	void cancelScheduledCallback(int id) {
		if (mScheduledCallbacks != null) {
			mScheduledCallbacks.removeMessages(id);
		}
	}

	/** Every pending ScheduleCallback, so none fires into a dropped plugin. */
	public void cancelScheduledCallbacks() {
		if (mScheduledCallbacks != null) {
			mScheduledCallbacks.removeCallbacksAndMessages(null);
		}
	}

	public String getName() {
		// TODO Auto-generated method stub
		return settings.getName();
	}
	
	public void displayLuaError(String message) {
		mHandler.sendMessage(mHandler.obtainMessage(Connection.MESSAGE_PLUGINLUAERROR,"\n" + Colorizer.getRedColor() + message + Colorizer.getWhiteColor() + "\n"));
	}

	public void execute(String callback,String args) {
		L.getGlobal("debug");
		L.getField(L.getTop(), "traceback");
		L.remove(-2);
		
		L.getGlobal(callback);
		if(L.getLuaObject(-1).isFunction()) {
			L.pushString(args);
			
			int ret = L.pcall(1, 1, -3);
			
			if(ret != 0) {
				displayLuaError("Error calling function callback:"+settings.getName()+"("+callback+"):"+L.getLuaObject(-1).getString());
			}
			// Both branches leave the traceback function plus one result (the
			// return value, or the error object) on the stack. The error branch
			// used to pop neither, so every Lua error leaked two slots — a leak
			// proportional to the error rate, which is why it survived.
			L.pop(2);

		} else {
			L.pop(2);
		}
		
		checkStack("ExecuteCallback");
		
	}

	public void xcallS(String function, String str) {
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);
		
		L.getGlobal(function);
		if(L.getLuaObject(-1).isFunction()) {
			//pushTable("",map);
			L.pushString(str);
			int ret = L.pcall(1, 1, -3);
			if(ret != 0) {
				// A non-string error object (error({...}), error()) reads back as null.
				String message = L.type(-1) == LuaState.LUA_TSTRING.intValue()
						? L.toString(-1)
						: "(error object is " + L.typeName(L.type(-1)) + ", not a string)";
				displayLuaError("PluginXCallS Error in " + getName() + "." + function + ": "
						+ message);
			}
			// See execute(): the error branch leaked the error object and the
			// traceback function.
			L.pop(2);
		} else {
			L.pop(2);
		}

		checkStack("PluginXCallS");
	}
	
	private void pushTable(String key,Map<String,Object> map) {
		if(!key.equals("")) {
			L.pushString(key);
		}
		
		L.newTable();
		
		for(String tmp : map.keySet()) {
			Object o = map.get(tmp);
			if(o instanceof Map) {
				pushTable(tmp,(Map)o);
			} else {
				if(o instanceof String) {
					L.pushString(tmp);
					L.pushString((String)o);
					L.setTable(-3);
				} else if(o instanceof Integer) {
					L.pushString(tmp);
					L.pushString(Integer.toString((Integer)o));
					L.setTable(-3);
				}
			}
		}
		if(!key.equals("")) {
			L.setTable(-3);
		}
	}

	public LuaState getLuaState() {
		// TODO Auto-generated method stub
		return L;
	}

	/**
	 * {@code OnHttp(id, ok, status, body, err)} on this connection's looper.
	 * {@code err} is nil when the call succeeded. A missing function is reported
	 * and does not disconnect. The traceback index is recorded before the five
	 * arguments, because a relative {@code -2} would call the function again
	 * with the error object.
	 */
	public void deliverHttp(String function, int id, boolean ok, int status, byte[] body,
			String err, Map<String, String> headers) {
		LuaState state = getLuaState();
		if (state == null || function == null) {
			return;
		}
		int base = state.getTop();
		try {
			state.getGlobal("debug");
			state.getField(state.getTop(), "traceback");
			state.remove(-2);
			int traceback = state.getTop();
			state.getGlobal(function);
			if (!state.getLuaObject(-1).isFunction()) {
				displayLuaError("No function named: " + function + " in plugin: " + getName());
				state.pop(2);
				return;
			}
			state.pushNumber(id);
			state.pushBoolean(ok);
			state.pushNumber(status);
			state.pushString(body == null ? new byte[0] : body);
			if (err == null) {
				state.pushNil();
			} else {
				state.pushString(err);
			}
			state.newTable();
			if (headers != null) {
				for (Map.Entry<String, String> h : headers.entrySet()) {
					state.pushString(h.getKey());
					state.pushString(h.getValue());
					state.setTable(-3);
				}
			}
			int ret = state.pcall(6, 1, traceback);
			if (ret != 0) {
				displayLuaError("HttpRequest callback " + function + " in " + getName()
						+ ": " + state.getLuaObject(-1).getString());
			}
			state.pop(2);
		} catch (Throwable t) {
			state.setTop(base);
			displayLuaError("HttpRequest callback " + function + " in " + getName()
					+ ": " + t.getClass().getSimpleName());
		}
	}
	
	/*public void outputXMLInternal(XmlSerializer out) throws IllegalArgumentException, IllegalStateException, IOException {
		//see if lua has a SaveXML method.
		
		L.getGlobal("saveXML");
		if(L.getLuaObject(-1).isFunction()) {
			//call it and allow plugin to dump settings to the main wad.
			//need to dump plugin constants.
			//then call lua.
			out.startTag("", "plugin");
			dumpPluginCommonData(out);
			dumpLuaData(out);
			out.endTag("", "plugin");
		}
	}
	
	public void outputXMLExternal(StellarService service,XmlSerializer out) throws IllegalArgumentException, IllegalStateException, IOException {
		out.startTag("", "plugin");
		dumpPluginCommonData(out);
		dumpLuaData(out);
		out.endTag("", "plugin");
	}*/
	
	/*private void dumpLuaData(XmlSerializer out) {
		//now call the saveXML function in lua.
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);
		L.getGlobal("saveXML");
		if(L.getLuaObject(-1).isFunction()) {
			//out.startT
			
			L.pushJavaObject(out);
			
			int ret = L.pcall(1, 1, -3);
			if(ret != 0) {
				displayLuaError("Plugin SaveXML Error:" + L.getLuaObject(-1).getString());
			} else {
				//success
			}
			
		} else {
			L.pop(2);
		}
		
		checkStack("SaveXML");
	}*/
	
/*	public void outputXMLExternal(StellarService service) {
		L.getGlobal("saveXML");
		if(L.getLuaObject(-1).isFunction()) {
			//set up file for writing, calling saveXML.
			try {
				FileOutputStream fos = service.openFileOutput(settings.getPath(), Context.MODE_PRIVATE);
				
				XmlSerializer out = Xml.newSerializer();
				
				StringWriter writer = new StringWriter();
				
				out.setOutput(writer);
				
				out.startDocument("UTF-8", true);
				
				out.startTag("", "plugin");

				dumpPluginCommonData(out);
				
				out.endTag("", "plugin");
				out.endDocument();
				
				fos.write(writer.toString().getBytes());
				
				fos.close();
				
			} catch (FileNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IllegalArgumentException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IllegalStateException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			
		} else {
			//no saveXML detected, no saving needed, as the next parse will just pick up the same info.
	
		}
	}*/
	
	private void dumpPluginCommonData(XmlSerializer out) {
		try{
			out.attribute("", "author", settings.getAuthor());
			out.attribute("", "name", settings.getName());
			out.attribute("", "id", Integer.toString(settings.getId()));
			
		
			//out.
			//dump common/normal plugin data.
			for(AliasData alias : settings.getAliases().values()) {
				AliasParser.saveAliasToXML(out, alias);
			}
			
			for(TriggerData trigger : settings.getTriggers().values()) {
				TriggerParser.saveTriggerToXML(out, trigger);
			}
			
			for(TimerData timer : settings.getTimers().values()) {
				TimerParser.saveTimerToXML(out,timer);
			}
			
			for(String script : settings.getScripts().keySet()) {
				
				ScriptData d = settings.getScripts().get(script);
				out.startTag("", "script");
				out.attribute("", "name", script);
				if(d.isExecute()) {
					out.attribute("", "execute", "true");
				}
				
				//out.text(settings.getScripts().get(script));
				out.cdsect(d.getData());
				
				//out.cdsect(text)
				out.endTag("", "script");
			}
			
			/*L.pop(1);
			L.getGlobal("debug");
			L.getField(-1,"traceback");
			L.remove(-2);
			//L.pushJavaObject(out);
			L.getGlobal("saveXML");
			L.pushJavaObject(out);
			int ret = L.pcall(1, 1, -3);
			if(ret != 0) {
				Log.e("PLUGIN","SaveXML Error:" + L.getLuaObject(-1).getString());
				return;
			}*/
		
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public void setFullPath(String fullPath) {
		this.fullPath = fullPath;
	}

	public String getFullPath() {
		return fullPath;
	}

	public void setShortName(String shortName) {
		this.shortName = shortName;
	}

	public String getShortName() {
		return shortName;
	}
	
	public int getTriggerCount() {
		return settings.getTriggers().size();
	}
	
	public int getAliasCount() {
		return settings.getAliases().size();
	}
	
	public int getTimerCount() {
		return settings.getTimers().size();
	}
	
	public int getScriptCount() {
		return settings.getScripts().size();
	}
	
	public String getStorageType() {
		switch(settings.getLocationType()) {
		case INTERNAL:
			return "INTERNAL";
			//break;
		case EXTERNAL:
			return "EXTERNAL";
			//break;
		default:
			return "OOPS";
				//break;
		}
	}

	/**
	 * Run a plugin's GMCP trigger callback.
	 *
	 * <p>{@code data} is the GMCP table for the module that fired, and it is
	 * legitimately null: {@code GMCPData.getTable} finds nothing for a module
	 * whose body was never absorbed — an array body such as
	 * {@code Server.Supports.Set ["Core 1", …]} has no named node to live under.
	 * A trigger on such a module used to reach {@code pushTable}, which walks
	 * {@code map.keySet()}, and take the connection thread down with an NPE.
	 *
	 * <p>The callback still fires, with an empty table. A Lua author writing
	 * {@code for k,v in pairs(t)} gets no iterations, which is the truth: the
	 * packet arrived and carried nothing this side can name. Not firing at all
	 * would hide the packet entirely.
	 */
	public void handleGMCPCallback(String callback, HashMap<String, Object> data) {
		if (data == null) {
			data = new HashMap<String, Object>();
		}
		L.getGlobal("debug");
		L.getField(L.getTop(), "traceback");
		L.remove(-2);

		L.getGlobal(callback);
		if(L.getLuaObject(L.getTop()).isFunction()) {
			pushTable("",data);
			int ret = L.pcall(1, 1, -3);
			if(ret != 0) {
				displayLuaError("Error calling gmcp callback:" + callback + " error:\n"+L.getLuaObject(-1).getString());
			} else {
				//success.
				L.pop(2);
			}
		} else {
			//callback not defined.
			L.pop(2);
		}
		
		//checkStack("GMCP Callback");
	}
	
	public void addTrigger(TriggerData data) {
		this.getSettings().getTriggers().put(data.getName(), data);
		this.sortTriggers();
		parent.buildTriggerSystem();
		settings.setDirty(true);
	}

	public void updateTrigger(TriggerData from, TriggerData to) {
		TriggerData tmp = this.getSettings().getTriggers().remove(from.getName());
		this.getSettings().getTriggers().put(to.getName(),to);
		tmp = null;
		this.sortTriggers();
		parent.buildTriggerSystem();
		settings.setDirty(true);
	}
	
	/** Combined matcher for the enabled aliases; see {@link AliasPattern}. */
	private AliasPattern aliasPattern = AliasPattern.EMPTY;

	/**
	 * Local-echo policy of the first alias that matched in the most recent
	 * {@link #doAliasReplacement} call. {@link AliasLocalEcho#INHERIT} when
	 * nothing matched or the alias left the policy alone.
	 */
	private AliasLocalEcho lastReplacementLocalEcho = AliasLocalEcho.INHERIT;

	/** Policy from the last {@link #doAliasReplacement}; see field comment. */
	public AliasLocalEcho getLastReplacementLocalEcho() {
		return lastReplacementLocalEcho != null
				? lastReplacementLocalEcho : AliasLocalEcho.INHERIT;
	}

	/**
	 * Session variables for <code>${name}</code> in alias text, or null when
	 * there is no connection to ask.
	 */
	private java.util.Map<String, String> sessionVariables() {
		if (parent == null || parent.getSessionVariables() == null) {
			return null;
		}
		return parent.getSessionVariables().snapshot();
	}

	/** The connection this plugin belongs to; see PluginInspectLuaFunctions. */
	ConnectionPluginCallback getParentCallback() {
		return parent;
	}

	public void buildAliases() {
		// The joining and the group arithmetic moved to AliasPattern, which has
		// tests. It produces the same regex this built by hand, alternative for
		// alternative.
		AliasPattern built = AliasPattern.build(getSettings().getAliases().values());
		try {
			alias_replace = Pattern.compile(built.regex());
		} catch (PatternSyntaxException bad) {
			// AliasPattern compiles each alias on its own and drops the ones that will
			// not, so this is the join-only failure: two aliases declaring the same
			// named group compile separately and throw together. It was the last
			// unguarded compile reachable from a binder method — setAliasEnabled goes
			// straight here, and ConnectionBinderFacade has no catch of its own, so a
			// PatternSyntaxException (an IllegalArgumentException) was parcelled back
			// and re-thrown in the UI process. Same fix as buildTriggerSystem: fall
			// back to matching nothing, and drop the group map with it rather than
			// leave it describing a pattern that was never compiled.
			com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor(
					"Plugin.buildAliases: combined alias pattern would not compile in '"
					+ getName() + "', no alias will expand until the set changes", bad);
			built = AliasPattern.EMPTY;
			alias_replace = Pattern.compile("");
		}
		aliasPattern = built;
		joined_alias.setLength(0);
		joined_alias.append(built.regex());
		alias_replacer = alias_replace.matcher("");
	}
	
	public byte[] doAliasReplacement(byte[] input, Boolean reprocess) {
		return doAliasReplacement(input, reprocess, false);
	}

	/** @param gameText the line holds text the game printed; the result may carry {@link GameText} marks. */
	public byte[] doAliasReplacement(byte[] input, Boolean reprocess, boolean gameText) {
		try {
			return doAliasReplacementImpl(input, reprocess, gameText);
		} catch (Exception e) {
			if (parent != null) {
				parent.reportRuntimeError("alias replacement", e);
			} else {
				Log.e("BlowTorch", "alias replacement failed", e);
			}
			return input != null ? input : new byte[0];
		}
	}

	private byte[] doAliasReplacementImpl(byte[] input,Boolean reprocess, boolean gameText) {
		lastReplacementLocalEcho = AliasLocalEcho.INHERIT;
		if(joined_alias.length() > 0) {

			//Pattern to_replace = Pattern.compile(joined_alias.toString());
			byte[] retval = null;
			//Matcher replacer = null;
			try {
				alias_replacer.reset(new String(input,mEncoding));//replacer = to_replace.matcher(new String(bytes,the_settings.getEncoding()));
			} catch (UnsupportedEncodingException e1) {
				throw new RuntimeException(e1);
			}
			
			StringBuffer replaced = new StringBuffer();
			
			boolean found = false;
			boolean doTail = true;
			// Only for unanchored aliases on a line with game text.
			GameText.Filler joined = new GameText.Filler(false);
			boolean capturedFirstPolicy = false;
			while(alias_replacer.find()) {
				found = true;
				
				
				int index = AliasPattern.matchedGroup(alias_replacer);
				AliasData replace_with = aliasPattern.aliasForGroup(index);
				if (replace_with == null) {
					// A match we cannot attribute to an alias. Leave the text as
					// it was rather than dereference null, which is what this did
					// before and would have taken the connection down with it.
					if (gameText) {
						StringBuffer same = new StringBuffer();
						alias_replacer.appendReplacement(same, Matcher.quoteReplacement(
								alias_replacer.group(0)));
						joined.value(same.toString());
						continue;
					}
					alias_replacer.appendReplacement(replaced, Matcher.quoteReplacement(
							alias_replacer.group(0)));
					continue;
				}
				// First match on the player's input owns local-echo policy for
				// this expansion chain (including AliasRecursion hops below).
				if (!capturedFirstPolicy) {
					lastReplacementLocalEcho = replace_with.getLocalEcho();
					capturedFirstPolicy = true;
				}
				//AliasData replace_with = getSettings().getAliases().get(alias_replacer.group(0));
				//do special replace if only ^ is matched.
				//do lua execute if ^ and $ is matched
				
				
				boolean startAnchor = replace_with.getPre().startsWith("^");
				boolean endAnchor = replace_with.getPre().endsWith("$");
				String matchedText = alias_replacer.group(index);
				String typedLine = "";
				try {
					typedLine = new String(input, mEncoding);
				} catch (UnsupportedEncodingException e) {
					com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor(
							"Plugin.doAliasReplacement", e);
				}
				String wholeForCaptures = (startAnchor && !endAnchor) ? typedLine : matchedText;
				dispatchAliasSetVariables(replace_with,
						AliasExpansion.captures(replace_with, wholeForCaptures, matchedText));
				
				if(startAnchor && !endAnchor) {
					doTail = false;
					// Same tested path as the other two forms, so ${name}
					// variables work here as well.
					String finalString = AliasExpansion.expandForSend(replace_with, typedLine,
							matchedText, sessionVariables(), gameText, false);

					replaced.append(finalString);

				} else if(startAnchor && endAnchor) {
					String body = replace_with.getPost();
					boolean runLua = body != null && body.startsWith(scriptBlock) && !body.startsWith("//");
					String finalString = AliasExpansion.expandForSend(replace_with, matchedText,
							matchedText, sessionVariables(), gameText, runLua);

					// A typed ^x (.+)$ -> $1 may still turn into /code.
					if(finalString.startsWith(scriptBlock) && !finalString.startsWith("//")
							&& (runLua || !GameText.isMarked(finalString))) {
						this.runLuaString(GameText.strip(finalString).substring(scriptBlock.length()));
					} else {
						alias_replacer.appendReplacement(replaced, Matcher.quoteReplacement(finalString));
					}
					doTail = false;
					
				} else {
					// Substitute the alias's own capture groups first, then quote
					// the result. Quoting the raw replacement (which is what
					// stopped a "$" in captured text from throwing) also made
					// every $n literal, so unanchored aliases silently lost the
					// substitution the manual promises.
					// The whole typed line is only needed by the word-splitting
					// form, which this branch is not; pass the matched text.
					String plain = AliasExpansion.expandForSend(replace_with,
							matchedText, matchedText,
							sessionVariables(), gameText, false);
					if (gameText) {
						// The words around the match are the game's, and would become
						// part of whatever the body starts.
						StringBuffer head = new StringBuffer();
						alias_replacer.appendReplacement(head, "");
						joined.value(head.toString()).template(plain);
					} else {
						alias_replacer.appendReplacement(replaced,
								Matcher.quoteReplacement(plain));
					}
				}
			}
			if(doTail) {
				if (found && gameText) {
					StringBuffer tail = new StringBuffer();
					alias_replacer.appendTail(tail);
					replaced.append(joined.value(tail.toString()).toString());
				} else {
					alias_replacer.appendTail(replaced);
				}
			}
			// Marked text is expanded further by the send path, segment by segment.
			if(found && !gameText && !GameText.isMarked(replaced.toString())) { //if we replaced a match, we need to continue the find/match process until none are found.
				// The loop that used to live here is in AliasRecursion now, which
				// has tests. It builds its own matcher rather than reusing a
				// field, so two connections can no longer tread on each other's
				// match state, and it stops after a bounded number of passes.
				AliasRecursion.Result recursed = AliasRecursion.expand(alias_replace,
						aliasPattern, replaced.toString(), sessionVariables(),
						aliasSetVariableSink());
				if (recursed.hitLimit() && parent != null) {
					// Worth interrupting the player for: their alias set expands
					// into itself, and before the limit existed this hung the
					// connection thread instead of saying so.
					parent.reportRuntimeError("alias replacement",
							new IllegalStateException(
									"aliases kept expanding after "
											+ AliasRecursion.DEFAULT_MAX_PASSES
											+ " passes; one of them probably contains its own trigger"));
				}
				replaced.setLength(0);
				replaced.append(recursed.text());
			}
			//so replacer should contain the transformed string now.
			//pull the bytes back out.
			try {
				retval = replaced.toString().getBytes(mEncoding);
			} catch (UnsupportedEncodingException e1) {
				throw new RuntimeException(e1);
			}
			
			replaced.setLength(0);
			
			return retval;
		} else {
			return input;
		}
	}

	private AliasRecursion.MatchSink aliasSetVariableSink() {
		return new AliasRecursion.MatchSink() {
			public void onMatch(AliasData alias, java.util.Map<String, String> captures) {
				dispatchAliasSetVariables(alias, captures);
			}
		};
	}

	private void dispatchAliasSetVariables(AliasData alias,
			java.util.Map<String, String> captures) {
		AliasSetVariables.dispatch(alias, captures, mHandler,
				parent != null && parent.isWindowShowing());
	}

	private Timer CONNECTION_TIMER;
	
	private class CustomTimerTask extends java.util.TimerTask {

		private String name;
		private long startTime;
		/** Countdown length for this run. Repeat period stays the stored seconds. */
		private int displayFull;
		public CustomTimerTask(String name) {
			this.name = name;
			startTime = SystemClock.elapsedRealtime();
		}
		
		@Override
		public void run() {
			innerHandler.sendMessage(innerHandler.obtainMessage(100,name));
			TimerData d = getSettings().getTimers().get(name);
			if(d != null) {
				if(!d.isRepeat()) {
					timerTasks.remove(d.getName());
				} else {
					// stopTimer and pauseTimer take the entry out of the map from
					// another thread, and can do it while this firing is between
					// the settings lookup above and this line. The task is then
					// already cancelled, so there is no next period to stamp — and
					// the NPE that used to happen here was thrown on the timer
					// thread, where nothing catches it: it killed :stellar.
					// Twice on the production build, 31 July 2026 (11:29, 11:59).
					CustomTimerTask t = timerTasks.get(name);
					if (t != null) {
						t.setStartTime(SystemClock.elapsedRealtime());
						TimerData again = getSettings().getTimers().get(name);
						int stored = again != null && again.getSeconds() != null
								? again.getSeconds().intValue() : 0;
						t.setDisplayFull(TimerSchedule.normaliseSeconds(stored));
					}
				}
			}
			
		}

		public long getStartTime() {
			return startTime;
		}

		public void setStartTime(long startTime) {
			this.startTime = startTime;
		}

		public int getDisplayFull() {
			return displayFull;
		}

		public void setDisplayFull(final int displayFull) {
			this.displayFull = displayFull;
		}
		
	}
	
	private void DoTimerResponders(String ordinal) {
		//synchronized(the_settings) {
			if (!isEnabled()) {
				return;
			}
			
			//just a precaution, 
			if(innerHandler == null) {
				return; //responders need the handler, and will choke on null.
			}
			
			if(!getSettings().getTimers().containsKey(ordinal)) {
				return; // no ordinal
			}
			
			TimerData data = getSettings().getTimers().get(ordinal);
			if(data == null) {
				return; //this shoudn't happen. means there is a null entry in the map.
			}

			Connection connection = (parent instanceof Connection) ? (Connection) parent : null;
			//hasListener = isWindowShowing();
			if (ConditionEvaluator.evaluate(data.getConditions(), connection)) {
			for(TriggerResponder responder : data.getResponders()) {
				try {
					responder.doResponse(mContext,null,0,null,null,0,0,"",(Object)getSettings().getTimers().get(ordinal), parent.getDisplayName(),parent.getHostName(),parent.getPort(), StellarService.getNotificationId(), parent.isWindowShowing(), mHandler,captureMap,L,Plugin.this.getSettings().getTimers().get(ordinal).getName(),mEncoding);
				} catch (IteratorModifiedException ignored) {
					// won't ever get here because gag/replace actions can't be applied to timers.
				} catch (Exception e) {
					String tname = data.getName() != null ? data.getName() : ordinal;
					String rname = responder != null
							? responder.getClass().getSimpleName() : "?";
					if (parent != null) {
						parent.reportRuntimeError("timer \"" + tname + "\" / " + rname, e);
					} else {
						Log.e("BlowTorch", "timer responder failed: " + tname, e);
					}
				}
			}
			}
			
			if(data.isRepeat()) {
				stopTimer(ordinal);
				startTimer(ordinal);
			} else {
				stopTimer(ordinal);
			}
		//}
	}
	
	//public void initTimers() {
		
	//}
	
	public void startTimer(String key) {
		startTimer(key, false);
	}

	/**
	 * @param honourAboveDuration true only for {@code .timer duration 50s} /
	 *        {@code -50s}, where remaining may exceed the stored length.
	 */
	public void startTimer(final String key, final boolean honourAboveDuration) {
		TimerData d = getSettings().getTimers().get(key);
		if (d == null) {
			return;
		}
		if (timerTasks.containsKey(d.getName())) {
			return;
		}
		if (CONNECTION_TIMER == null) {
			initTimers();
		}
		// playing=true with no task is stale — e.g. the editor saved a copy that still
		// had playing set after the real task fired or was stopped elsewhere.
		d.setPlaying(false);

		// Every number below goes through TimerSchedule, which has tests. The two
		// branches this replaces — resume a paused run, or start a fresh one — differed
		// only in which value they multiplied, and both did it in int and unclamped.
		// A stored remaining time of -3590 (see TimerSchedule) or a duration near
		// Integer.MAX_VALUE both reached Timer.schedule as a negative delay, which is an
		// IllegalArgumentException on a synchronous binder thread: it killed the UI.
		int seconds = d.getSeconds() == null ? 0 : d.getSeconds().intValue();
		int remaining = d.getRemainingTime();
		long delay = TimerSchedule.firstDelayMillis(seconds, remaining, honourAboveDuration);
		int runFull = TimerSchedule.runFullSeconds(seconds, remaining, honourAboveDuration);
		CustomTimerTask task = new CustomTimerTask(d.getName());
		// One stamp, written to both. There were two, and they disagreed on a resumed
		// run: the task stamped itself with "now" while the TimerData was set back by
		// the part already spent. pauseTimer and updateTimerProgress read the task's,
		// the .timer info command reads the TimerData's — so resuming a 10 s timer with
		// 7 s left and pausing 2 s later stored 8 s remaining instead of 5, and repeated
		// pause/resume ratcheted a timer back up until it could never complete.
		long now = SystemClock.elapsedRealtime();
		long stamp = remaining > TimerSchedule.normaliseSeconds(seconds) && honourAboveDuration
				? now
				: TimerSchedule.startStamp(now, seconds, remaining);
		d.setStartTime(stamp);
		task.setStartTime(stamp);
		task.setDisplayFull(runFull);
		if (d.isRepeat()) {
			CONNECTION_TIMER.schedule(task, delay, TimerSchedule.periodMillis(seconds));
		} else {
			CONNECTION_TIMER.schedule(task, delay);
		}
		timerTasks.put(d.getName(), task);

		d.setPlaying(true);
	}
	
	/** Whether this timer has a live scheduler entry right now.
	 *
	 * The scheduler map, not the playing flag: the flag can be stale, which is the
	 * whole reason startTimer clears it. Callers that need to put a running timer back
	 * the way they found it — an edit, a duration change — have to ask this first,
	 * because cancelling is what tells them apart afterwards.
	 *
	 * @param key The timer name.
	 * @return true when a task is scheduled for it.
	 */
	public boolean isTimerRunning(final String key) {
		return timerTasks.containsKey(key);
	}

	/**
	 * Countdown length of the live run, or 0 when the timer is not scheduled.
	 * Longer than the stored seconds after {@code .timer duration 50s}.
	 */
	public int timerDisplayFull(final String key) {
		CustomTimerTask task = timerTasks.get(key);
		if (task == null) {
			return 0;
		}
		return task.getDisplayFull();
	}

	/** Cancels the scheduler entry only; does not reset remaining time (for edits while paused). */
	public void cancelTimerTask(final String key) {
		CustomTimerTask task = timerTasks.get(key);
		if (task != null) {
			task.cancel();
			timerTasks.remove(key);
		}
	}

	/**
	 * Changes the stored duration.
	 *
	 * <p>A timer that was running keeps running, on the new length, starting from now.
	 * Changing how long a timer runs is not a request to stop it — that is what stop
	 * is for — and the old remaining time cannot be carried over, because it is a
	 * position inside a run of the <em>old</em> length.
	 *
	 * @return false when no timer with that name exists.
	 */
	public boolean setTimerDuration(String key, int seconds) {
		TimerData d = getSettings().getTimers().get(key);
		if (d == null || seconds <= 0) {
			return false;
		}
		boolean wasRunning = isTimerRunning(key);
		cancelTimerTask(key);
		d.setSeconds(seconds);
		d.setRemainingTime(seconds);
		d.setPlaying(false);
		getSettings().setDirty(true);
		if (wasRunning) {
			startTimer(key);
		}
		return true;
	}

	public void stopTimer(String key) {
		CustomTimerTask task = timerTasks.get(key);
		if(task != null) {
			task.cancel();
			timerTasks.remove(key);
		}
		TimerData d = getSettings().getTimers().get(key);
		if(d != null) {
			d.setRemainingTime(d.getSeconds());
			d.setPlaying(false);
		}
	}
	
	public void pauseTimer(String key) {
		CustomTimerTask task = timerTasks.get(key);
		TimerData d = getSettings().getTimers().get(key);
		if (task != null) {
			task.cancel();
			timerTasks.remove(key);
			long taskStartTime = task.getStartTime();
			if (d != null) {
				long now = SystemClock.elapsedRealtime();
				// Clamped: the start stamp uses elapsedRealtime, which counts through
				// doze, while java.util.Timer does not fire during it — so a run can
				// look hours overdue and the old subtraction stored a negative, which
				// the next play handed to the scheduler.
				d.setRemainingTime(TimerSchedule.remainingAfterPause(
						task.getDisplayFull() > 0 ? task.getDisplayFull()
								: (d.getSeconds() == null ? 0 : d.getSeconds().intValue()),
						now - taskStartTime));
				d.setPlaying(false);
			}
		} else if (d != null && d.isPlaying()) {
			// Stale running flag with no scheduler entry — clear it so play works again.
			d.setPlaying(false);
		}
	}
	
	public void resetTimer(String obj) {
		CustomTimerTask task = timerTasks.get(obj);
		boolean running = false;
		if(task != null) {
			//was running, need to restart
			//task.cancel();
			//timerTasks.remove(obj);
			running = true;
		}
		
		if(!running) {
			stopTimer(obj);
		} else {
			stopTimer(obj);
			startTimer(obj);
		}
	}
	
	/** Refreshes the remaining time of every running timer, for the list rows.
	 *
	 * Reached from getTimers()/getPluginTimers(), i.e. on a binder thread, while the
	 * scheduler thread removes entries from timerTasks as tasks fire. Iterating the
	 * entry set of the ConcurrentHashMap rather than looking each key up again removes
	 * the window where get() returned null and this NPE'd back into the UI process.
	 */
	public void updateTimerProgress() {
		long now = SystemClock.elapsedRealtime();
		for (java.util.Map.Entry<String, CustomTimerTask> e : timerTasks.entrySet()) {
			CustomTimerTask t = e.getValue();
			if (t == null) {
				continue;
			}
			TimerData d = getSettings().getTimers().get(e.getKey());
			if (d != null) {
				// Clamped for the same reason as pauseTimer: an overdue run must read
				// as 0 left, not as a negative that the next play would schedule.
				int stored = d.getSeconds() == null ? 0 : d.getSeconds().intValue();
				int full = t.getDisplayFull() > 0 ? t.getDisplayFull() : stored;
				d.setRemainingTime(TimerSchedule.remainingWhileRunning(full, now - t.getStartTime()));
			}
		}
	}
	
	public void updateBooleanSetting(String key,boolean value) {
		settings.getOptions().updateBoolean(key,value);
		settings.setDirty(true);
	}
	
	public void updateIntegerSetting(String key,int value) {
		settings.getOptions().updateInteger(key,value);
		settings.setDirty(true);
	}
	
	public void updateFloatSetting(String key,float value) {
		settings.getOptions().updateFloat(key,value);
		settings.setDirty(true);
	}
	
	public void updateStringSetting(String key,String value) {
		settings.getOptions().updateString(key,value);
		settings.setDirty(true);
	}
	
	public void setEncoding(String encoding) {
		this.mEncoding = encoding;
	}

	
/*! \page entry_points Lua State Entry Points
 * \section entrypoints Background Service Entry Points
 * \subsection OnBackgroundStartup OnBackgroundStartup
 * Called when all plugins have been parsed and loaded, but before the connection to the server is initiated.
 * 
 * \param none
 */
	public void doBackgroundStartup() {
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);
		
		L.getGlobal("OnBackgroundStartup");
		if(L.getLuaObject(-1).isFunction()) {
			int ret = L.pcall(0, 1, -2);
			if(ret != 0) {
				displayLuaError("Error in OnBackgroundStartup:"+L.getLuaObject(-1).getString());
			} else {
				L.pop(2);
			}
		} else {
			L.pop(2);
		}
		
		checkStack("OnBackgroundStartup");
	}

/*! \page entry_points
 * \subsection OnXmlExport OnXmlExport
 * When the BlowTorch core has initiated a settings serialization (saves the settings) this will be called to notify the plugin that it needs to serialize any data that it needs to, and provides an android.xml.XMLSerializer that is set up to be either to the main settings wad or the external plugin's descriptor file.
 * 
 * \param out \b android.xml.XmlSerialzer represent the output serializer object.
 * 
 * \note Please check the documentation of the android java class or the examples for saving data for details of what the body of this function should look like. 
 */

	public void scriptXmlExport(XmlSerializer out) {
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);
		
		L.getGlobal("OnXmlExport");
		if(L.getLuaObject(-1).isFunction()) {
			L.pushJavaObject(out);
			int retval = L.pcall(1, 1, -3);
			if(retval != 0) {
				displayLuaError("Plugin: "+this.getName()+" OnXmlExport() Error:" + L.getLuaObject(-1).getString());
			} else {
				L.pop(2);
			}
		} else {
			L.pop(2);
		}
		checkStack("OnXmlExport");
		
	}
	
	private ArrayList<TriggerData> sortedTriggers = null;
	public void sortTriggers() {
		if(this.settings.getTriggers().size() == 0) return;
		sortedTriggers = new ArrayList<TriggerData>(this.settings.getTriggers().values());
		Collections.sort(sortedTriggers, TriggerOrder.COMPARATOR);
	}
	
	public ArrayList<TriggerData> getSortedTriggers() {
		if(sortedTriggers == null) { sortTriggers(); }
		return sortedTriggers;
	}
	
	// Plugin.buildTriggerSystem() and the massivePattern/massiveMatcher/
	// massiveTriggerString/sortedTriggerMap/triggerBuilder fields lived here and were
	// removed on 2 Aug 2026. They were a fossil copy of the trigger system: a public
	// method with no caller anywhere in Java or in the Lua assets, whose only consumer
	// (process2) has been commented out for years. It was worth deleting rather than
	// leaving, because it still had every defect the 1 Aug audit closed in
	// Connection.buildTriggerSystem — it joined the raw getPattern() field unguarded,
	// never quoted a literal trigger at all, and tested "@" instead of
	// McpEngine.TRIGGER_CHAR. Anyone who wired it up, or who "fixed triggers" by
	// editing it, would have reintroduced that finding in full. The live one is
	// Connection.buildTriggerSystem, which builds through TriggerPattern.

/*! \page entry_points
 * \subsection OnOptionsChanged OnOptionsChanged
 * This function is called whenever a plugin defined option has changed through the user activating the options menu UI.
 * 
 * \param key \b string the key value of the option that changed
 * \param value \b string the new value of the option
 * 
 * \note There are a few demonstrations on how to use this function in the button window and chat window plugins.
 */
	
	@Override
	public void updateSetting(String key, String value) {
		if(L != null) {
			L.getGlobal("debug");
			L.getField(-1, "traceback");
			L.remove(-2);
			
			L.getGlobal("OnOptionChanged");
			if(L.getLuaObject(-1).isFunction()) {
				L.pushString(key);
				L.pushString(value);
				int ret = L.pcall(2, 1, -4);
				if(ret != 0) {
					displayLuaError("Error in OnOptionChanged:"+L.getLuaObject(-1).getString());
					
				} else {
					L.pop(2);
				}
			} else {
				L.pop(2);
			}
			
			checkStack("OnOptionChanged");
		}
	}

	public void pushOptionsToLua() {
		dumpOption(this.getSettings().getOptions());
	}
	
	private void dumpOption(SettingsGroup group) {
		// Snapshot: OnOptionChanged (Lua) may call SettingsGroup.addOption —
		// e.g. button_window ensureLayoutSettingsOptions injecting a CallbackOption.
		// Iterating the live ArrayList then throws ConcurrentModificationException
		// and kills :stellar on every connect.
		ArrayList<Option> options = new ArrayList<Option>(group.getOptions());
		if(!this.getSettings().getName().equals("button_window")) {
			long foo = System.currentTimeMillis();
		}
		for(Option o : options) {
			if(o instanceof SettingsGroup) {
				dumpOption((SettingsGroup)o);
			} else {
				BaseOption tmp = (BaseOption)o;
				L.getGlobal("debug");
				L.getField(-1, "traceback");
				L.remove(-2);
				
				L.getGlobal("OnOptionChanged");
				if(L.getLuaObject(-1).isFunction()) {
					L.pushString(tmp.getKey());
					Object raw = tmp.getValue();
					L.pushString(raw != null ? raw.toString() : "");
					int ret = L.pcall(2, 1, -4);
					if(ret != 0) {
						displayLuaError("Error in OnOptionChanged:"+L.getLuaObject(-1).getString());
					} else {
						L.pop(2);
					}
				} else {
					L.pop(2);
				}
				
				checkStack("OnOptionChanged");
			}
		}
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}
	
	public boolean isEnabled() {
		return enabled;
	}

	public void markTriggersDirty() {
		parent.setTriggersDirty();
		
	}
	
	private boolean debug = true;

	/** Stack top the first checkStack() saw. A bridge call should return to it. */
	private int mStackBaseline = -1;

	/**
	 * Barrier for the leak this method used to pretend to guard: it read
	 * {@code L.getTop()} into a local and threw it away, so it read as a safety
	 * net at every call site and was an empty function.
	 *
	 * <p>Each bridge entry point pushes and pops symmetrically, so the top after
	 * one should equal the top after the previous one. Growth means a path left
	 * something behind. This logs and does not throw: turning a stack leak into
	 * an exception inside {@code :stellar} would be strictly worse than the leak.
	 */
	private void checkStack(String method) {
		if(L == null) {
			return;
		}
		int top = L.getTop();
		if(mStackBaseline < 0) {
			mStackBaseline = top;
			return;
		}
		if(top > mStackBaseline) {
			com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor(
					"Plugin.checkStack",
					new IllegalStateException("Lua stack grew to " + top
							+ " (was " + mStackBaseline + ") after " + method
							+ " in plugin " + getName()));
			// Re-baseline so one leaking path reports its step, not every call
			// that follows it.
			mStackBaseline = top;
		}
	}

	public void callFunction(String function) {
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);
		
		L.getGlobal(function);
		if(L.getLuaObject(-1).isFunction()) {
			//L.pushJavaObject(out);
			int retval = L.pcall(0, 1, -2);
			if(retval != 0) {
				displayLuaError("Plugin: "+this.getName()+" Script callback("+function+") Error:" + L.getLuaObject(-1).getString());
			}
			// See execute(): the error branch leaked the error object and the
			// traceback function.
			L.pop(2);
		} else {
			displayLuaError("No function named: "+function+" in plugin: "+this.getName());
			L.pop(2);
		}
	}

	/**
	 * Call an optional Lua function and return the string it produced.
	 *
	 * <p>Unlike {@link #callFunction(String, String)} this says nothing when the
	 * function is not defined: it is for hooks a plugin may or may not implement,
	 * where a missing one is an answer rather than a mistake.
	 *
	 * @param function The global to call.
	 * @param data The single string argument.
	 * @return What the function returned, or null when it is absent, failed, or
	 *         returned nil.
	 */
	public String callFunctionResult(String function, String data) {
		if (L == null || function == null) {
			return null;
		}
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);

		L.getGlobal(function);
		if (!L.getLuaObject(-1).isFunction()) {
			L.pop(2);
			return null;
		}
		L.pushString(data == null ? "" : data);
		int retval = L.pcall(1, 1, -2);
		if (retval != 0) {
			displayLuaError("Plugin: " + this.getName() + " Script callback(" + function
					+ ") Error:" + L.getLuaObject(-1).getString());
			L.pop(2);
			return null;
		}
		String result = L.getLuaObject(-1).getString();
		L.pop(2);
		return result;
	}

	public void callFunction(String function, String data) {
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);
		
		L.getGlobal(function);
		if(L.getLuaObject(-1).isFunction()) {
			//L.pushJavaObject(out);
			L.pushString(data);
			int retval = L.pcall(1, 1, -2);
			if(retval != 0) {
				displayLuaError("Plugin: "+this.getName()+" Script callback("+function+") Error:" + L.getLuaObject(-1).getString());
			}
			// See execute(): the error branch leaked the error object and the
			// traceback function.
			//
			// Reported, not changed in this pass: the error-handler index here
			// (and in callFunctionResult) is -2, which with one argument pushed
			// points at the called function rather than at debug.traceback. On
			// an error Lua then calls the plugin's own function a second time
			// with the error message as its argument — for a hook with side
			// effects that is a duplicated action, not just a missing
			// traceback. Pop counts are unaffected either way.
			L.pop(2);
		} else {
			displayLuaError("No function named: "+function+" in plugin: "+this.getName());
			L.pop(2);
		}
	}

	/**
	 * {@code OnIncoming(data)}. Runs on the connection thread for a finished
	 * chunk, before that chunk is displayed or matched.
	 *
	 * <p>Null means leave the chunk alone (no function, a Lua error, nil, or
	 * any return that is not a string). An empty array drops the chunk. The
	 * error handler is {@code -3}: the argument sits above the function, and
	 * {@code -2} would call {@code OnIncoming} again with the error object.
	 */
	public byte[] filterIncoming(final byte[] data) {
		if (L == null || data == null) {
			return null;
		}
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);

		L.getGlobal("OnIncoming");
		if (!L.isFunction(-1)) {
			L.pop(2);
			checkStack("OnIncoming");
			return null;
		}
		L.pushString(data);
		int ret = L.pcall(1, 1, -3);
		if (ret != 0) {
			displayLuaError("Plugin: " + getName() + " OnIncoming() Error:"
					+ L.getLuaObject(-1).getString());
			L.pop(2);
			checkStack("OnIncoming");
			return null;
		}
		byte[] out = null;
		if (L.type(-1) == LuaState.LUA_TSTRING.intValue()) {
			out = L.toBytes(-1);
			if (out == null) {
				out = new byte[0];
			}
		}
		L.pop(2);
		checkStack("OnIncoming");
		return out;
	}

	/** True when this plugin's Lua state defines {@code OnIncoming}. */
	public boolean offersInboundHook() {
		return checkPluginSupports("OnIncoming");
	}

	/**
	 * {@code OnOutgoing(data)}. Runs on the connection thread for one
	 * already-aliased batch, before unaccent, MCP quoting, and the socket write.
	 *
	 * <p>Null means leave the batch alone (no function, a Lua error, nil, or
	 * any return that is not a string). An empty array drops the batch. The
	 * error handler is {@code -3}: the argument sits above the function, and
	 * {@code -2} would call {@code OnOutgoing} again with the error object.
	 */
	public byte[] filterOutgoing(final byte[] data) {
		if (L == null || data == null) {
			return null;
		}
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);

		L.getGlobal("OnOutgoing");
		if (!L.isFunction(-1)) {
			L.pop(2);
			checkStack("OnOutgoing");
			return null;
		}
		L.pushString(data);
		int ret = L.pcall(1, 1, -3);
		if (ret != 0) {
			displayLuaError("Plugin: " + getName() + " OnOutgoing() Error:"
					+ L.getLuaObject(-1).getString());
			L.pop(2);
			checkStack("OnOutgoing");
			return null;
		}
		byte[] out = null;
		if (L.type(-1) == LuaState.LUA_TSTRING.intValue()) {
			out = L.toBytes(-1);
			if (out == null) {
				out = new byte[0];
			}
		}
		L.pop(2);
		checkStack("OnOutgoing");
		return out;
	}

	/** True when this plugin's Lua state defines {@code OnOutgoing}. */
	public boolean offersOutboundHook() {
		return checkPluginSupports("OnOutgoing");
	}

	/**
	 * {@code OnGmcp(module, body)}. The body is UTF-8 JSON, or empty when the
	 * message had none. Null means leave the body (no function, a Lua error,
	 * nil, or any return that is not a string). An empty array drops the message.
	 *
	 * <p>Measured 2026-11-10: a live {@code Room.Info} reached this call
	 * ({@code pcall} 0) and {@code Note} logged the room name.
	 *
	 * <p>The error handler is {@code -4}: the stack is traceback, function,
	 * module, body. {@code -3} is the function, and an error would call
	 * {@code OnGmcp} again.
	 */
	public byte[] filterGmcp(final String module, final byte[] body) {
		if (L == null || body == null) {
			return null;
		}
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);

		L.getGlobal("OnGmcp");
		if (!L.isFunction(-1)) {
			L.pop(2);
			checkStack("OnGmcp");
			return null;
		}
		L.pushString(module == null ? "" : module);
		L.pushString(body);
		int ret = L.pcall(2, 1, -4);
		if (ret != 0) {
			displayLuaError("Plugin: " + getName() + " OnGmcp() Error:"
					+ L.getLuaObject(-1).getString());
			L.pop(2);
			checkStack("OnGmcp");
			return null;
		}
		byte[] out = null;
		if (L.type(-1) == LuaState.LUA_TSTRING.intValue()) {
			out = L.toBytes(-1);
			if (out == null) {
				out = new byte[0];
			}
		}
		L.pop(2);
		checkStack("OnGmcp");
		return out;
	}

	/** True when this plugin's Lua state defines {@code OnGmcp}. */
	public boolean offersGmcpHook() {
		return checkPluginSupports("OnGmcp");
	}

	/**
	 * {@code OnConnected()}. No arguments. The return is raw Lua bytes, or
	 * null when this plugin sends nothing (no function, a Lua error, nil, or
	 * any return that is not a string).
	 *
	 * <p>The error handler is {@code -2}: nothing sits above the function, and
	 * {@code -1} would call {@code OnConnected} again with the error object.
	 */
	public byte[] connectedPreamble() {
		if (L == null) {
			return null;
		}
		L.getGlobal("debug");
		L.getField(-1, "traceback");
		L.remove(-2);

		L.getGlobal("OnConnected");
		if (!L.isFunction(-1)) {
			L.pop(2);
			checkStack("OnConnected");
			return null;
		}
		int ret = L.pcall(0, 1, -2);
		if (ret != 0) {
			displayLuaError("Plugin: " + getName() + " OnConnected() Error:"
					+ L.getLuaObject(-1).getString());
			L.pop(2);
			checkStack("OnConnected");
			return null;
		}
		byte[] out = null;
		if (L.type(-1) == LuaState.LUA_TSTRING.intValue()) {
			out = L.toBytes(-1);
			if (out == null) {
				out = new byte[0];
			}
		}
		L.pop(2);
		checkStack("OnConnected");
		return out;
	}

	/** True when this plugin's Lua state defines {@code OnConnected}. */
	public boolean offersConnectedHook() {
		return checkPluginSupports("OnConnected");
	}

	public boolean checkPluginSupports(String function) {
		if(L != null) {
			L.getGlobal(function);
			if(L.isFunction(-1)) {
				L.pop(1);
				return true;
			} else {
				L.pop(1);
				return false;
			}
		}
		
		return false;
	}
	
	public boolean runLuaString(String str) {
		//boolean ret = false;
		if(L != null) {
			L.getGlobal("debug");
			L.getField(-1, "traceback");
			L.remove(-2);
			
			int ret = L.LloadString(str);
			if(ret != 0) {
				//invalid lua, no dice for you
				displayLuaError(L.getLuaObject(-1).getString());
				return false;
			}
			
			ret = L.pcall(0, 1, -2);
			if(ret != 0) {
				displayLuaError(L.getLuaObject(-1).getString());
				return true;
			} else {
				return true;
			}
			
		}
		return false;
	}

	public String getScriptBlock() {
		return scriptBlock;
	}

	public void setScriptBlock(String scriptBlock) {
		this.scriptBlock = scriptBlock;
	}

	public String getOptionValue(String key) {
		// TODO Auto-generated method stub
		SettingsGroup g = settings.getOptions();
		
		return g.getOptionValue(key);
	}


	
	
	
}
