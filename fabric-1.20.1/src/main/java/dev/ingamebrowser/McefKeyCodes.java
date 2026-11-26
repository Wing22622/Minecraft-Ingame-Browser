package dev.ingamebrowser;

import java.util.Locale;

/**
 * GLFW key codes to pass into MCEF 2.1.6 {@code sendKeyPress} / {@code sendKeyRelease}.
 *
 * <p>That build's native {@code N_SendKeyEvent} (java-cef {@code a78e832}) stores the GLFW key
 * in both {@code keyCode} and {@code keyChar}, and stores the GLFW scan code separately.
 * On Windows, {@code MapScanCodeGLFW} turns the GLFW key into a set-1 scan code (Backspace
 * goes through {@code glfwGetKeyScancode}) and {@code MapVirtualKey} produces the virtual key.
 * On Linux and macOS the same function special-cases Backspace, Delete, Enter, Escape, Tab,
 * and the arrows from the GLFW key code. Other keys on Linux are treated as X11 keysyms.
 * The 26.3 Windows AWT scan-code fill does not apply: this path never builds an AWT
 * {@code KeyEvent}.
 */
public final class McefKeyCodes {
	public static final int ESCAPE = 256;
	public static final int ENTER = 257;
	public static final int TAB = 258;
	public static final int BACKSPACE = 259;
	public static final int INSERT = 260;
	public static final int DELETE = 261;
	public static final int RIGHT = 262;
	public static final int LEFT = 263;
	public static final int DOWN = 264;
	public static final int UP = 265;
	public static final int PAGE_UP = 266;
	public static final int PAGE_DOWN = 267;
	public static final int HOME = 268;
	public static final int END = 269;
	public static final int KP_ENTER = 335;

	/** X11 keysyms. Linux uses these when the GLFW key is not in MCEF's special-case list. */
	public static final int XK_HOME = 0xFF50;
	public static final int XK_PAGE_UP = 0xFF55;
	public static final int XK_PAGE_DOWN = 0xFF56;
	public static final int XK_END = 0xFF57;
	public static final int XK_INSERT = 0xFF63;

	public enum Host {
		WINDOWS,
		MAC,
		LINUX
	}

	public static final Host HOST = detect(System.getProperty("os.name", ""));

	private McefKeyCodes() {
	}

	public static Host detect(String osName) {
		String name = osName == null ? "" : osName.toLowerCase(Locale.ROOT);
		if (name.contains("win")) {
			return Host.WINDOWS;
		}
		if (name.contains("mac")) {
			return Host.MAC;
		}
		return Host.LINUX;
	}

	/**
	 * Key code argument for {@code MCEFBrowser.sendKeyPress} and {@code sendKeyRelease}.
	 * The scan code from GLFW is passed through unchanged; Windows needs that hardware
	 * scan code for letters and any key this table does not rewrite.
	 */
	public static int cefKey(int glfwKey, Host host) {
		int key = glfwKey == KP_ENTER ? ENTER : glfwKey;
		if (host != Host.LINUX) {
			return key;
		}
		return switch (key) {
			case HOME -> XK_HOME;
			case END -> XK_END;
			case PAGE_UP -> XK_PAGE_UP;
			case PAGE_DOWN -> XK_PAGE_DOWN;
			case INSERT -> XK_INSERT;
			default -> key;
		};
	}
}
