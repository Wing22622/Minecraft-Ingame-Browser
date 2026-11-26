package dev.ingamebrowser.client;

import dev.ingamebrowser.KeybindCatalog;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class BrowserKeybinds {
	public static KeyMapping toggle;
	public static KeyMapping layout;
	public static KeyMapping control;

	private BrowserKeybinds() {
	}

	public static void register() {
		toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			KeybindCatalog.TOGGLE_TRANSLATION,
			GLFW.GLFW_KEY_F8,
			KeybindCatalog.CATEGORY_TRANSLATION
		));
		layout = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			KeybindCatalog.LAYOUT_TRANSLATION,
			GLFW.GLFW_KEY_F7,
			KeybindCatalog.CATEGORY_TRANSLATION
		));
		control = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			KeybindCatalog.CONTROL_TRANSLATION,
			GLFW.GLFW_KEY_F6,
			KeybindCatalog.CATEGORY_TRANSLATION
		));
	}
}
