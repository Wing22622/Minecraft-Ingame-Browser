package dev.ingamebrowser.client;

import dev.ingamebrowser.BrowserConfig;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.KeybindCatalog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class IngameBrowserClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger(KeybindCatalog.MOD_ID);
	public static BrowserConfig config;
	public static BrowserSession session;

	@Override
	public void onInitializeClient() {
		Path configFile = FabricLoader.getInstance().getConfigDir().resolve(BrowserConfig.FILE_NAME);
		config = BrowserConfig.load(configFile);
		session = new BrowserSession();
		LOGGER.info("Layout config: {}", configFile.toAbsolutePath());

		BrowserKeybinds.register();

		HudRenderCallback.EVENT.register((graphics, tickDelta) -> {
			Minecraft client = Minecraft.getInstance();
			if (session.mode() == ControlRouter.Mode.HIDDEN || client.screen != null) {
				return;
			}
			var window = client.getWindow();
			session.syncFrame(window.getGuiScaledWidth(), window.getGuiScaledHeight(), window.getWidth(), window.getHeight());
			session.render(graphics, true);
		});

		ClientTickEvents.END_CLIENT_TICK.register(IngameBrowserClient::onClientTick);
		ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof BrowserOverlayScreen) {
				return;
			}
			ScreenKeyboardEvents.allowKeyPress(screen).register((current, key, scan, modifiers) -> {
				if (matches(BrowserKeybinds.toggle, key, scan)) {
					session.toggleVisible();
					session.afterHotkey(client);
					return false;
				}
				if (matches(BrowserKeybinds.control, key, scan)) {
					session.toggleControl();
					session.afterHotkey(client);
					return false;
				}
				if (matches(BrowserKeybinds.layout, key, scan)) {
					session.toggleLayout();
					session.afterHotkey(client);
					return false;
				}
				return true;
			});
		});
	}

	private static void onClientTick(Minecraft client) {
		if (client.screen == null) {
			if (drain(BrowserKeybinds.toggle)) {
				session.toggleVisible();
			}
			if (drain(BrowserKeybinds.layout)) {
				session.toggleLayout();
			}
			if (drain(BrowserKeybinds.control)) {
				session.toggleControl();
			}
		}
		session.maintain(client);
		session.syncScreen(client);
	}

	private static boolean matches(KeyMapping mapping, int key, int scan) {
		return mapping != null && mapping.matches(key, scan);
	}

	private static boolean drain(KeyMapping mapping) {
		if (mapping == null || !mapping.consumeClick()) {
			return false;
		}
		while (mapping.consumeClick()) {
			// One press, even if the key repeated before this tick.
		}
		return true;
	}
}
