package dev.ingamebrowser.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ingamebrowser.KeybindCatalog;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

public final class BrowserKeybinds {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(KeybindCatalog.MOD_ID, KeybindCatalog.CATEGORY_PATH)
	);

	public static KeyMapping toggle;
	public static KeyMapping layout;
	public static KeyMapping control;

	private BrowserKeybinds() {
	}

	public static void register(RegisterKeyMappingsEvent event) {
		event.registerCategory(CATEGORY);
		toggle = new KeyMapping(
			KeybindCatalog.TOGGLE_TRANSLATION,
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F8,
			CATEGORY
		);
		layout = new KeyMapping(
			KeybindCatalog.LAYOUT_TRANSLATION,
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F7,
			CATEGORY
		);
		control = new KeyMapping(
			KeybindCatalog.CONTROL_TRANSLATION,
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F6,
			CATEGORY
		);
		event.register(toggle);
		event.register(layout);
		event.register(control);
	}
}
