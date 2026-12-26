package com.resurrection.blowtorch2.lib.util;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.function.BooleanSupplier;

import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.method.PasswordTransformationMethod;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.TextView;

/**
 * TEMPORARY PROBE for issue #8: what the keyboard calls on the input bar.
 * Kept in memory until the player shares it. Letters and digits are masked,
 * and nothing is recorded while the bar hides a password.
 */
public final class ImeTrace {

	private static final int LIMIT = 400;
	private static final ArrayDeque<String> LINES = new ArrayDeque<String>();
	private static String header = "";
	private static boolean wasSecret;

	private ImeTrace() {
	}

	public static boolean on() {
		return true;
	}

	public static InputConnection wrap(final InputConnection base, final TextView field,
			final EditorInfo attrs, final BooleanSupplier secret) {
		if (base == null) {
			return null;
		}
		String ime = null;
		String version = "?";
		try {
			ime = Settings.Secure.getString(field.getContext().getContentResolver(),
					Settings.Secure.DEFAULT_INPUT_METHOD);
			if (ime != null) {
				version = field.getContext().getPackageManager()
						.getPackageInfo(ime.split("/")[0], 0).versionName;
			}
		} catch (Exception e) {
			version = "unknown (" + e.getClass().getSimpleName() + ")";
		}
		synchronized (LINES) {
			header = Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
					+ "\nkeyboard=" + ime + " " + version;
		}
		add("connect inputType=0x" + Integer.toHexString(attrs.inputType)
				+ " imeOptions=0x" + Integer.toHexString(attrs.imeOptions));
		return (InputConnection) Proxy.newProxyInstance(InputConnection.class.getClassLoader(),
				new Class<?>[] { InputConnection.class }, new InvocationHandler() {
					@Override
					public Object invoke(final Object proxy, final Method method,
							final Object[] args) throws Throwable {
						if (!hidden(field, secret)) {
							record(method.getName(), args, field);
						}
						try {
							return method.invoke(base, args);
						} catch (InvocationTargetException e) {
							throw e.getCause();
						}
					}
				});
	}

	/** Stays quiet after a password prompt until the bar has been empty. */
	private static boolean hidden(final TextView field, final BooleanSupplier secret) {
		if (secret.getAsBoolean()
				|| field.getTransformationMethod() instanceof PasswordTransformationMethod) {
			wasSecret = true;
			return true;
		}
		if (wasSecret && field.length() > 0) {
			return true;
		}
		wasSecret = false;
		return false;
	}

	private static void record(final String name, final Object[] args, final TextView field) {
		if (name.startsWith("get")) {
			return;
		}
		StringBuilder s = new StringBuilder(name).append('(');
		for (int i = 0; args != null && i < args.length; i++) {
			if (i > 0) {
				s.append(", ");
			}
			Object a = args[i];
			if (a instanceof CharSequence) {
				s.append('"').append(mask((CharSequence) a)).append('"');
			} else if (a instanceof KeyEvent) {
				int code = ((KeyEvent) a).getKeyCode();
				boolean control = code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_DEL;
				s.append(control ? KeyEvent.keyCodeToString(code) : "key")
						.append(" action=").append(((KeyEvent) a).getAction());
			} else if (a instanceof Number || a instanceof Boolean || a == null) {
				s.append(a);
			} else {
				s.append(a.getClass().getSimpleName());
			}
		}
		add(s.append(")  bar=\"").append(mask(field.getText())).append("\" sel=")
				.append(field.getSelectionStart()).append(',')
				.append(field.getSelectionEnd()).toString());
	}

	private static String mask(final CharSequence text) {
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\n') {
				s.append("\\n");
			} else if (c == '\r') {
				s.append("\\r");
			} else if (Character.isDigit(c)) {
				s.append('9');
			} else if (Character.isLetter(c)) {
				s.append(Character.isUpperCase(c) ? 'X' : 'x');
			} else {
				s.append(c == ' ' ? ' ' : '?');
			}
		}
		return s.toString();
	}

	public static void note(final String text) {
		add("** " + text);
	}

	private static void add(final String line) {
		synchronized (LINES) {
			if (LINES.size() >= LIMIT) {
				LINES.removeFirst();
			}
			LINES.addLast(SystemClock.uptimeMillis() + " " + line);
		}
	}

	public static String dump() {
		synchronized (LINES) {
			StringBuilder s = new StringBuilder(header).append('\n');
			for (String line : LINES) {
				s.append(line).append('\n');
			}
			return s.toString();
		}
	}
}
