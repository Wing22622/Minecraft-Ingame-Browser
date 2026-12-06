package dev.ingamebrowser.client;

import dev.ingamebrowser.BrowserConfig;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.HotkeyEdges;
import dev.ingamebrowser.KeybindCatalog;
import dev.ingamebrowser.TabState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class IngameBrowserClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger(KeybindCatalog.MOD_ID);
	public static BrowserConfig config;
	public static TabState tabs;
	public static BrowserSession session;
	private static final HotkeyEdges HOTKEYS = new HotkeyEdges();

	@Override
	public void onInitializeClient() {
		Path configFile = FabricLoader.getInstance().getConfigDir().resolve(BrowserConfig.FILE_NAME);
		config = BrowserConfig.load(configFile);
		tabs = TabState.load(readIfPresent(configFile), config.lastUrl());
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
				if (!LiveKeys.matchesAny(key, scan, -1)) {
					return true;
				}
				// Remember the key is already down so the tick does not fire the same press again
				// after this menu closes.
				HOTKEYS.note(
					LiveKeys.isDown(BrowserKeybinds.toggle) || LiveKeys.matches(BrowserKeybinds.toggle, key, scan, -1),
					LiveKeys.isDown(BrowserKeybinds.layout) || LiveKeys.matches(BrowserKeybinds.layout, key, scan, -1),
					LiveKeys.isDown(BrowserKeybinds.control) || LiveKeys.matches(BrowserKeybinds.control, key, scan, -1)
				);
				applyHotkey(key, scan);
				session.afterHotkey(client);
				return false;
			});
		});
	}

	private static void onClientTick(Minecraft client) {
		boolean ours = client.screen == null || client.screen instanceof BrowserOverlayScreen;
		boolean acted = false;
		for (HotkeyEdges.Action action : HOTKEYS.poll(
			LiveKeys.isDown(BrowserKeybinds.toggle),
			LiveKeys.isDown(BrowserKeybinds.layout),
			LiveKeys.isDown(BrowserKeybinds.control),
			ours
		)) {
			switch (action) {
				case TOGGLE -> session.toggleVisible();
				case LAYOUT -> session.toggleLayout();
				case CONTROL -> session.toggleControl();
			}
			acted = true;
		}
		if (acted) {
			session.afterHotkey(client);
		}
		session.maintain(client);
		session.syncScreen(client);
	}

	private static void applyHotkey(int key, int scan) {
		if (LiveKeys.matches(BrowserKeybinds.toggle, key, scan, -1)) {
			session.toggleVisible();
		} else if (LiveKeys.matches(BrowserKeybinds.layout, key, scan, -1)) {
			session.toggleLayout();
		} else if (LiveKeys.matches(BrowserKeybinds.control, key, scan, -1)) {
			session.toggleControl();
		}
	}

	private static String readIfPresent(Path file) {
		try {
			return Files.isRegularFile(file) ? Files.readString(file) : "";
		} catch (IOException e) {
			LOGGER.warn("Could not read tab list", e);
			return "";
		}
	}
}
