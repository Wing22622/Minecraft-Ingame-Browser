package dev.ingamebrowser.client;

import dev.ingamebrowser.PageKeys;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.awt.Canvas;
import java.awt.Component;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Forwards a Minecraft key into Chromium.
 *
 * <p>On Windows, JCEF derives the virtual key from {@code KeyEvent.scancode} via
 * {@code MapVirtualKey}. MCEF builds the event with the six-argument constructor, which
 * leaves that field at 0, so key-down is a zero key and only character events insert text.
 * When the scan code can be set, that is the event that is sent. Otherwise the key-down
 * MCEF already builds is used, plus a character event for Backspace, Delete, Enter, and Tab.
 */
final class PageKeyForwarder {
	private static final Component SOURCE = new Canvas();
	private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase().contains("win");
	private static final Field SCANCODE = scancodeField();
	private static final Method SEND = sendMethod();

	private PageKeyForwarder() {
	}

	static void press(MCEFBrowser browser, KeyEvent event) {
		if (browser == null) {
			return;
		}
		if (WINDOWS && sendWindows(browser, event, false)) {
			return;
		}
		browser.onKeyPressed(event);
		Integer typed = typedCharacter(event);
		if (typed != null) {
			browser.onCharTyped(new CharacterEvent(typed));
		}
	}

	static void release(MCEFBrowser browser, KeyEvent event) {
		if (browser == null) {
			return;
		}
		if (WINDOWS && sendWindows(browser, event, true)) {
			return;
		}
		browser.onKeyReleased(event);
	}

	private static Integer typedCharacter(KeyEvent event) {
		if (event.hasControlDown()) {
			return PageKeys.controlCharacter(event.key());
		}
		return PageKeys.editingCharacter(event.key());
	}

	private static boolean sendWindows(MCEFBrowser browser, KeyEvent event, boolean release) {
		Integer scan = PageKeys.windowsScanCode(event.key());
		if (scan == null || SCANCODE == null || SEND == null) {
			return false;
		}
		try {
			java.awt.event.KeyEvent awt = new java.awt.event.KeyEvent(
				SOURCE,
				release ? java.awt.event.KeyEvent.KEY_RELEASED : java.awt.event.KeyEvent.KEY_PRESSED,
				System.currentTimeMillis(),
				PageKeys.awtModifiers(event.modifiers()),
				0,
				java.awt.event.KeyEvent.CHAR_UNDEFINED
			);
			SCANCODE.setLong(awt, scan.longValue());
			SEND.invoke(browser.getCefBrowser(), awt);
			return true;
		} catch (Throwable t) {
			return false;
		}
	}

	private static Field scancodeField() {
		try {
			Field field = java.awt.event.KeyEvent.class.getDeclaredField("scancode");
			field.setAccessible(true);
			return field;
		} catch (Exception e) {
			return null;
		}
	}

	private static Method sendMethod() {
		try {
			Method method = null;
			Class<?> type = Class.forName("org.cef.browser.CefBrowser_N");
			method = type.getDeclaredMethod("sendKeyEvent", java.awt.event.KeyEvent.class);
			method.setAccessible(true);
			return method;
		} catch (Exception e) {
			return null;
		}
	}
}
