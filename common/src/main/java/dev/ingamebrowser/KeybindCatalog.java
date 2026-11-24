package dev.ingamebrowser;

/**
 * Key bind ids shared by the client registrar and the language files.
 * Defaults are SDL scancode names, which is what Minecraft 26.3 stores.
 */
public final class KeybindCatalog {
	public static final String MOD_ID = "ingame-browser";
	public static final String CATEGORY_PATH = "main";

	public static final String CATEGORY_TRANSLATION = "key.category.ingame-browser.main";
	public static final String TOGGLE_TRANSLATION = "key.ingame-browser.toggle";
	public static final String LAYOUT_TRANSLATION = "key.ingame-browser.layout";
	public static final String CONTROL_TRANSLATION = "key.ingame-browser.control";

	public static final String TOGGLE_DEFAULT = "F8";
	public static final String LAYOUT_DEFAULT = "F7";
	public static final String CONTROL_DEFAULT = "F6";

	private KeybindCatalog() {
	}
}
