package com.resurrection.blowtorch2.lib.responder.ack;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;
import java.util.ListIterator;
import java.util.regex.Matcher;

import org.keplerproject.luajava.LuaState;
import org.xmlpull.v1.XmlSerializer;

import android.content.Context;
import android.os.Handler;
import android.os.Message;
import android.os.Parcel;
import android.os.Parcelable;

import com.resurrection.blowtorch2.lib.responder.GameText;
import com.resurrection.blowtorch2.lib.service.SlashLine;
import com.resurrection.blowtorch2.lib.responder.TriggerResponder;
import com.resurrection.blowtorch2.lib.service.Colorizer;
import com.resurrection.blowtorch2.lib.service.Connection;
import com.resurrection.blowtorch2.lib.timer.TimerData;
import com.resurrection.blowtorch2.lib.trigger.TriggerData;
import com.resurrection.blowtorch2.lib.window.TextTree;

public class AckResponder extends TriggerResponder implements Parcelable {

	public static final String LUA_SCRIPT_PREFIX = "/";

	private String ackWith;
	
	public AckResponder() {
		super(RESPONDER_TYPE.ACK);
		ackWith = "";
		this.setFireType(FIRE_WHEN.WINDOW_BOTH);
	}
	
	public AckResponder(RESPONDER_TYPE pType) {
		super(pType);
	}
	
	public AckResponder copy() {
		AckResponder tmp = new AckResponder();
		tmp.ackWith = this.ackWith;
		tmp.setFireType(this.getFireType());
		return tmp;
	}
	
	public boolean equals(Object o) {
		if(o == this) return true;
		if(!(o instanceof AckResponder)) return false;
		
		AckResponder test = (AckResponder)o;
		
		if(!test.getAckWith().equals(this.getAckWith())) return false;
		if(test.getFireType() != this.getFireType()) return false;
		return true;
	}
	
	Character cr = new Character((char)13);
	Character lf = new Character((char)10);
	String crlf = cr.toString() + lf.toString();

	@Override
	public boolean doResponse(Context c,TextTree tree,int lineNumber,ListIterator<TextTree.Line> iterator,TextTree.Line line,int start,int end,String matched,Object source, String displayname,String host,int port, int triggernumber,
			boolean windowIsOpen,Handler dispatcher,HashMap<String,String> captureMap,LuaState L,String name,String encoding) {
		if(windowIsOpen) {
			if(this.getFireType() == FIRE_WHEN.WINDOW_CLOSED || this.getFireType() == FIRE_WHEN.WINDOW_NEVER) return false;
		} else {
			if(this.getFireType() == FIRE_WHEN.WINDOW_OPEN || this.getFireType() == FIRE_WHEN.WINDOW_NEVER) return false;
		}
		
		//Log.e("ACKRESPONDER","RESPONDING WITH: " + this.getAckWith());
		// The player's text decides whether this is Lua, never what the game printed.
		boolean runLua = shouldSendAckAsLua(this.getAckWith());
		String xformed = GameText.captures(this.getAckWith(), captureMap, runLua);

		if (runLua) {
			String luaBody = GameText.strip(xformed).trim().substring(LUA_SCRIPT_PREFIX.length());

			L.getGlobal("debug");
			L.getField(-1, "traceback");
			L.remove(-2);

			int ret = L.LloadString(luaBody);
			if (ret != 0) {
				// Not one chunk (/a();say hi): it goes out split on ;, so quote it for that.
				String split = GameText.captures(this.getAckWith(), captureMap, false);
				Message msg = dispatcher.obtainMessage(Connection.MESSAGE_SENDDATA_STRING, (split + crlf));
				dispatcher.sendMessage(msg);
				L.pop(2);
			} else {
				GameText.setCaught(captureMap == null ? null : captureMap.values());
				try {
					ret = L.pcall(0, 1, -2);
				} finally {
					GameText.setCaught(null);
				}
				if (ret != 0) {
					String str = null;
					if (source instanceof TimerData) {
						str = "Error in timer(" + ((TimerData) source).getName() + "): " + L.getLuaObject(-1).getString();
					} else if (source instanceof TriggerData) {
						str = "Error in trigger(" + ((TriggerData) source).getName() + "): " + L.getLuaObject(-1).getString();
					}

					dispatcher.sendMessage(dispatcher.obtainMessage(Connection.MESSAGE_PLUGINLUAERROR, "\n" + Colorizer.getRedColor() + str + Colorizer.getWhiteColor() + "\n"));
					L.pop(1);
				}
				L.pop(1);
			}
		} else if (xformed != null && !xformed.isEmpty()) {
			Message msg = dispatcher.obtainMessage(Connection.MESSAGE_SENDDATA_STRING, (lineToSend(xformed) + crlf));
			dispatcher.sendMessage(msg);
		}

		return false;
	}
	
	public AckResponder(Parcel in) {
		super(RESPONDER_TYPE.ACK);
		readFromParcel(in);
	}
	
	public static Parcelable.Creator<AckResponder> CREATOR = new Parcelable.Creator<AckResponder>() {

		public AckResponder createFromParcel(Parcel source) {
			return new AckResponder(source);
		}

		public AckResponder[] newArray(int size) {
			return new AckResponder[size];
		}
		
	};

	public int describeContents() {
		return 0;
	}
	
	public void readFromParcel(Parcel in) {
		setAckWith(in.readString());
		String fireType = in.readString();
		//Log.e("ACKRESPONDER","READING FROM PARCEL, FIRE TYPE:" + fireType);
		if(fireType.equals(FIRE_WINDOW_OPEN)) {
			//Log.e("ACKRESPONDER","attempting to set open");
			setFireType(FIRE_WHEN.WINDOW_OPEN);
		} else if (fireType.equals(FIRE_WINDOW_CLOSED)) {
			//Log.e("ACKRESPONDER","attempting to set closed");
			setFireType(FIRE_WHEN.WINDOW_CLOSED);
		} else if (fireType.equals(FIRE_ALWAYS)) {
			//Log.e("ACKRESPONDER","attempting to set both");
			setFireType(FIRE_WHEN.WINDOW_BOTH);
		} else if (fireType.equals(FIRE_NEVER)) {
			//Log.e("ACKRESPONDER","attempting to set never");
			setFireType(FIRE_WHEN.WINDOW_NEVER);
		} else {
			//Log.e("ACKRESPONDER","defaulting to both");
			setFireType(FIRE_WHEN.WINDOW_BOTH);
		}
	}

	public void writeToParcel(Parcel out, int flags) {
		out.writeString(ackWith);
		out.writeString(this.getFireType().getString());
	}

	public void setAckWith(String ackWith) {
		if(ackWith == null) ackWith = "";
		this.ackWith = ackWith;
	}

	public String getAckWith() {
		return ackWith;
	}

	/** Blanks before {@code //} would hide it from the send path; {@code /code} ignores them too. */
	static String lineToSend(String xformed) {
		return xformed.trim().startsWith("//") ? xformed.substring(xformed.indexOf("//")) : xformed;
	}

	public static boolean shouldSendAckAsLua(String xformed) {
		if (xformed == null) {
			return false;
		}
		String trimmed = xformed.trim();
		return trimmed.startsWith(LUA_SCRIPT_PREFIX) && trimmed.length() > LUA_SCRIPT_PREFIX.length()
				&& !trimmed.startsWith("//")
				// A client command, not Lua.
				&& SlashLine.of(trimmed, true, false) != SlashLine.SEARCH;
	}

	@Override
	public void saveResponderToXML(XmlSerializer out) throws IllegalArgumentException, IllegalStateException, IOException {
		AckResponderParser.saveResponderToXML(out, this);
	}

	/*@Override
	public void doResponse(Context c, String displayname, int triggernumber,
			boolean windowIsOpen, Handler dispatcher,
			HashMap<String, String> captureMap, LAUNCH_MODE mode) {
		// TODO Auto-generated method stub
		
	}*/

}
