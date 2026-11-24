package dev.ingamebrowser.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ingamebrowser.KeybindCatalog;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class BrowserKeybinds {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(KeybindCatalog.MOD_ID, KeybindCatalog.CATEGORY_PATH)
	);

	public static KeyMapping toggle;
	public static KeyMapping layout;
	public static KeyMapping control;

	private BrowserKeybinds() {
	}

	public static void register() {
		toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			KeybindCatalog.TOGGLE_TRANSLATION,
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F8,
			CATEGORY
		));
		layout = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			KeybindCatalog.LAYOUT_TRANSLATION,
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F7,
			CATEGORY
		));
		control = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			KeybindCatalog.CONTROL_TRANSLATION,
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_F6,
			CATEGORY
		));
	}
}
