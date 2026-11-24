package dev.ingamebrowser;

import java.util.HashMap;
import java.util.Map;

/**
 * Editing keys for the embedded browser.
 *
 * <p>Letters already arrive as SDL text (a character event). Backspace, Enter, Delete, Tab,
 * and the arrows do not. JCEF on Windows turns a key-down into a virtual key by reading
 * {@code java.awt.event.KeyEvent.scancode} and passing it to {@code MapVirtualKey}. MCEF's
 * key-down event leaves that field at 0, so the virtual key is 0 and Chromium ignores it.
 * The Windows scan codes below are the inverse of SDL's {@code scancodes_windows.h} table,
 * which is the set-1 scan code {@code MapVirtualKey} expects.
 */
public final class PageKeys {
	public static final int BACKSPACE = 42;
	public static final int TAB = 43;
	public static final int RETURN = 40;
	public static final int KP_ENTER = 88;
	public static final int DELETE = 76;
	public static final int LEFT = 80;
	public static final int RIGHT = 79;
	public static final int UP = 82;
	public static final int DOWN = 81;
	public static final int HOME = 74;
	public static final int END = 77;
	public static final int PAGE_UP = 75;
	public static final int PAGE_DOWN = 78;
	public static final int INSERT = 73;
	public static final int A = 4;
	public static final int C = 6;
	public static final int V = 25;
	public static final int X = 27;

	private static final Map<Integer, Integer> WINDOWS_SCAN = new HashMap<>();

	static {
		// Index is the Windows set-1 scan code. Value is the SDL scancode. Unknown entries are 0.
		int[] windowsToSdl = {
			0, 41, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 45, 46, 42, 43,
			20, 26, 8, 21, 23, 28, 24, 12, 18, 19, 47, 48, 40, 224, 4, 22,
			7, 9, 10, 11, 13, 14, 15, 51, 52, 53, 225, 49, 29, 27, 6, 25,
			5, 17, 16, 54, 55, 56, 229, 85, 226, 44, 57, 58, 59, 60, 61, 62,
			63, 64, 65, 66, 67, 83, 71, 95, 96, 97, 86, 92, 93, 94, 87, 89,
			90, 91, 98, 99
		};
		for (int windows = 0; windows < windowsToSdl.length; windows++) {
			int sdl = windowsToSdl[windows];
			if (sdl != 0) {
				WINDOWS_SCAN.put(sdl, windows);
			}
		}
		// Extended keys. MapVirtualKey uses the low byte; these are the set-1 codes SDL lists with an E0 prefix.
		WINDOWS_SCAN.put(KP_ENTER, 0x1C);
		WINDOWS_SCAN.put(HOME, 0x47);
		WINDOWS_SCAN.put(UP, 0x48);
		WINDOWS_SCAN.put(PAGE_UP, 0x49);
		WINDOWS_SCAN.put(LEFT, 0x4B);
		WINDOWS_SCAN.put(RIGHT, 0x4D);
		WINDOWS_SCAN.put(END, 0x4F);
		WINDOWS_SCAN.put(DOWN, 0x50);
		WINDOWS_SCAN.put(PAGE_DOWN, 0x51);
		WINDOWS_SCAN.put(INSERT, 0x52);
		WINDOWS_SCAN.put(DELETE, 0x53);
	}

	private PageKeys() {
	}

	/**
	 * Character Chromium applies for a non-letter editing key, or null when the key is not one of those.
	 * Enter is carriage return, which is what WebKit expects.
	 */
	public static Integer editingCharacter(int sdlScancode) {
		return switch (sdlScancode) {
			case BACKSPACE -> 8;
			case DELETE -> 127;
			case RETURN, KP_ENTER -> 13;
			case TAB -> 9;
			default -> null;
		};
	}

	/** Ctrl+A/C/V/X as the control characters Chromium already treats as select, copy, paste, and cut. */
	public static Integer controlCharacter(int sdlScancode) {
		return switch (sdlScancode) {
			case A -> 1;
			case C -> 3;
			case V -> 22;
			case X -> 24;
			default -> null;
		};
	}

	public static boolean isNavigation(int sdlScancode) {
		return switch (sdlScancode) {
			case LEFT, RIGHT, UP, DOWN, HOME, END, PAGE_UP, PAGE_DOWN, INSERT -> true;
			default -> false;
		};
	}

	public static Integer windowsScanCode(int sdlScancode) {
		return WINDOWS_SCAN.get(sdlScancode);
	}

	/** Same masks MCEF uses to turn SDL modifier bits into an AWT extended modifier mask. */
	public static int awtModifiers(int sdlModifiers) {
		int mask = 0;
		if ((sdlModifiers & 0x3) != 0) {
			mask |= 1 | 64;
		}
		if ((sdlModifiers & 192) != 0) {
			mask |= 2 | 128;
		}
		if ((sdlModifiers & 768) != 0) {
			mask |= 8 | 512;
		}
		if ((sdlModifiers & 3072) != 0) {
			mask |= 4 | 256;
		}
		return mask;
	}
}
