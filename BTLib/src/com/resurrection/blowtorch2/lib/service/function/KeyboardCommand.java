package com.resurrection.blowtorch2.lib.service.function;

import java.io.UnsupportedEncodingException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.resurrection.blowtorch2.lib.responder.GameText;
import com.resurrection.blowtorch2.lib.service.Connection;

public class KeyboardCommand extends SpecialCommand {
	String encoding;

	/** First token: text ops, edit ops, caret, history, line step. */
	static final Pattern OP_PATTERN = Pattern.compile(
			"^\\s*(insertliteral|insertword|insert|add|popup|flush|close|clear|selectall|sel|copy|cut|paste|"
			+ "cursorstart|start|cursorend|end|"
			+ "stepf|stepr|stepb|stepl|stepu|stepd|lineu|lined)"
			+ "{0,1}\\s*(add\\s+|popup\\s+|flush\\s+){0,1}(.*)$",
			Pattern.CASE_INSENSITIVE);

	public KeyboardCommand() {
		this.commandName = "keyboard";
		this.encoding = "UTF-8";
	}
	
	public void setEncoding(String encoding) {
		this.encoding = encoding;
	}

	static String operationOf(String line) {
		if (line == null) {
			return "";
		}
		Matcher m = OP_PATTERN.matcher(line);
		if (!m.matches()) {
			return "";
		}
		String op = m.group(1);
		return op == null ? "" : op.toLowerCase();
	}
	
	public Object execute(Object o,Connection c) {
		return execute((String) o, null, c);
	}

	/** An argument with {@link GameText} marks: the bar may be sent later, without them. */
	public Object executeMarked(final String marked, final Connection c) {
		return execute(GameText.strip(marked), marked, c);
	}

	private Object execute(final String o, final String marked, final Connection c) {
		boolean failed = false;
		if(o==null) {
			failed = true;
		} else if(((String)o).equals("")) {
			failed = true;
		}
		
		if(failed || ((String) o).trim().length() == 0) {
			c.sendDataToWindow(usage());
			return null;
		}

		Matcher m = OP_PATTERN.matcher((String)o);
		String operation1 = "";
		String operation2 = "";
		String text = "";
		if(m.matches()) {
			operation1 = m.group(1);
			operation2 = m.group(2);
			text = m.group(3);
			if (marked != null) {
				text = GameText.kept(marked, m.start(3), false).substring(m.start(3));
			}
		}
		if (operation1 == null || operation1.length() == 0) {
			c.sendDataToWindow(usage());
			return null;
		}
		boolean doadd = false;
		boolean dopopup = false;
		boolean doflush = false;
		boolean doclear = false;
		boolean doclose = false;
		
		if(operation1 != null && !operation1.equals("")) {
			operation1 = operation1.replaceAll("\\s", "");
			if(operation1.equalsIgnoreCase("add")) {
				doadd = true;
			}
			if(operation1.equalsIgnoreCase("popup")) {
				dopopup = true;
			}
		}
		if(operation2 != null && !operation2.equals("")) {
			operation2 = operation2.replaceAll("\\s", "");
			if(operation2.equalsIgnoreCase("add")) {
				doadd = true;
			}
			if(operation2.equalsIgnoreCase("popup")) {
				dopopup = true;
			}
		}
		
		if(operation1 != null && !operation1.equals("")) {
			String op = operation1.toLowerCase();
			if(op.equals("insertliteral")) {
				c.getService().doInputBarInsertLiteral(text == null ? "" : text);
				return null;
			} else if(op.equals("insert") || op.equals("insertword")) {
				// TapActionEditor seeds ".kb insert $word"; spacing rules live in
				// InputWordInsert.apply. insertliteral is the no-spacing escape.
				c.getService().doInputBarInsertWord(text == null ? "" : text.trim());
				return null;
			} else if(op.equals("flush")) {
				doflush = true;
			} else if(op.equals("clear")) {
				doclear = true;
			} else if(op.equals("close")) {
				doclose = true;
			} else if(op.equals("selectall") || op.equals("sel")) {
				c.getService().doInputBarSelectAll();
				return null;
			} else if(op.equals("copy")) {
				c.getService().doInputBarCopy();
				return null;
			} else if(op.equals("cut")) {
				c.getService().doInputBarCut();
				return null;
			} else if(op.equals("paste")) {
				c.getService().doInputBarPaste();
				return null;
			} else if(op.equals("cursorstart") || op.equals("start")) {
				c.getService().doInputBarCursorToStart();
				return null;
			} else if(op.equals("cursorend") || op.equals("end")) {
				c.getService().doInputBarCursorToEnd();
				return null;
			} else if(op.equals("stepf") || op.equals("stepr")) {
				c.getService().doInputBarCursorStep(1);
				return null;
			} else if(op.equals("stepb") || op.equals("stepl")) {
				c.getService().doInputBarCursorStep(-1);
				return null;
			} else if(op.equals("stepu")) {
				c.getService().doInputBarHistory(-1);
				return null;
			} else if(op.equals("stepd")) {
				c.getService().doInputBarHistory(1);
				return null;
			} else if(op.equals("lineu")) {
				c.getService().doInputBarCursorVertical(-1);
				return null;
			} else if(op.equals("lined")) {
				c.getService().doInputBarCursorVertical(1);
				return null;
			}
		}
		
		Boolean foo = new Boolean(true);
		try {
			text = new String(c.doKeyboardAliasReplace(text.getBytes(encoding),foo,marked != null),encoding);
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
		}
		
		c.getService().doShowKeyboard(text,dopopup,doadd,doflush,doclear,doclose);
		return null;
	}

	private static String usage() {
		return getErrorMessage("Keyboard (kb) special command usage:",
				"Text ops: insert, insertliteral, insertword, add, popup, flush, close, clear\n" +
				"Edit ops: sel | selectall, cut, copy, paste\n" +
				"Cursor: start | cursorstart, end | cursorend,\n" +
				"        stepf | stepr (right), stepb | stepl (left),\n" +
				"        lineu / lined — caret one line up / down\n" +
				"History: stepu (older), stepd (newer)\n" +
				"A word that is not one of these prints this usage and does not change the bar.\n" +
				"Examples:\n" +
				"  .kb popup reply   — set text and show IME\n" +
				"  .kb add foo       — append without popup\n" +
				"  .kb insert troll  — drop at the caret, spaced like a tap ($word)\n" +
				"  .kb insertliteral troll — same text exactly as typed\n" +
				"  .kb insertword troll — same as insert\n" +
				"  .kb flush         — send current input\n" +
				"  .kb clear         — empty the bar\n" +
				"  .kb sel / .kb cut — select all / cut\n" +
				"  .kb start / .kb end — caret to start / end\n" +
				"  .kb stepf / .kb stepb — caret ±1 character\n" +
				"  .kb stepu / .kb stepd — previous / next command (always, even in a wrapped bar)\n" +
				"  .kb lineu / .kb lined — caret one line up / down, no history\n"
				+ "Edit tools strip: .editpanel on|off · Edit button: .editbutton on|off\n");
	}
}
