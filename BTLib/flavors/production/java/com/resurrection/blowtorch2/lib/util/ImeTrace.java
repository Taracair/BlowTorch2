package com.resurrection.blowtorch2.lib.util;

import java.util.function.BooleanSupplier;

import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.TextView;

/** Empty stand-in: the keyboard log is compiled into the test build only. */
public final class ImeTrace {

	private ImeTrace() {
	}

	public static boolean on() {
		return false;
	}

	public static InputConnection wrap(final InputConnection base, final TextView field,
			final EditorInfo attrs, final BooleanSupplier secret) {
		return base;
	}

	public static void note(final String text) {
	}

	public static String dump() {
		return "";
	}
}
