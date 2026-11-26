package dev.ingamebrowser.client;

import dev.ingamebrowser.KeybindCatalog;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class BrowserKeybinds {
	public static final String CATEGORY = KeybindCatalog.CATEGORY_TRANSLATION;

	public static KeyMapping toggle;
	public static KeyMapping layout;
	public static KeyMapping control;

	private BrowserKeybinds() {
	}

	public static void register(RegisterKeyMappingsEvent event) {
		toggle = new KeyMapping(KeybindCatalog.TOGGLE_TRANSLATION, GLFW.GLFW_KEY_F8, CATEGORY);
		layout = new KeyMapping(KeybindCatalog.LAYOUT_TRANSLATION, GLFW.GLFW_KEY_F7, CATEGORY);
		control = new KeyMapping(KeybindCatalog.CONTROL_TRANSLATION, GLFW.GLFW_KEY_F6, CATEGORY);
		event.register(toggle);
		event.register(layout);
		event.register(control);
	}
}
