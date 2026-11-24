package dev.ingamebrowser.client;

import dev.ingamebrowser.BrowserConfig;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.KeybindCatalog;
import net.dimaskama.mcef.api.MCEFApi;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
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

		try {
			MCEFApi.initialize();
		} catch (Throwable t) {
			LOGGER.error("Could not start MCEF", t);
		}

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(KeybindCatalog.MOD_ID, "overlay"), (graphics, delta) -> {
			Minecraft client = Minecraft.getInstance();
			if (session.mode() == ControlRouter.Mode.HIDDEN || client.gui.screen() != null) {
				return;
			}
			var window = client.getWindow();
			session.syncFrame(graphics.guiWidth(), graphics.guiHeight(), window.getWidth(), window.getHeight());
			session.render(graphics, true);
		});

		ClientTickEvents.END_CLIENT_TICK.register(IngameBrowserClient::onClientTick);
		ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof BrowserOverlayScreen) {
				return;
			}
			ScreenKeyboardEvents.beforeKeyPress(screen).register((current, event) -> {
				if (BrowserKeybinds.toggle.matches(event)) {
					session.toggleVisible();
					session.afterHotkey(client);
				} else if (BrowserKeybinds.control.matches(event)) {
					session.toggleControl();
					session.afterHotkey(client);
				} else if (BrowserKeybinds.layout.matches(event)) {
					session.toggleLayout();
					session.afterHotkey(client);
				}
			});
		});
	}

	private static void onClientTick(Minecraft client) {
		if (client.gui.screen() == null) {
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

	private static boolean drain(net.minecraft.client.KeyMapping mapping) {
		if (mapping == null || !mapping.consumeClick()) {
			return false;
		}
		while (mapping.consumeClick()) {
			// One press, even if the key repeated before this tick.
		}
		return true;
	}
}
