package dev.ingamebrowser.client;

import dev.ingamebrowser.BrowserConfig;
import dev.ingamebrowser.ControlRouter;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class IngameBrowserClient {
	public static final Logger LOGGER = LoggerFactory.getLogger(IngameBrowserMod.MOD_ID);
	public static BrowserConfig config;
	public static BrowserSession session;

	private IngameBrowserClient() {
	}

	public static void init(IEventBus modBus) {
		Path configFile = FMLPaths.CONFIGDIR.get().resolve(BrowserConfig.FILE_NAME);
		config = BrowserConfig.load(configFile);
		session = new BrowserSession();
		LOGGER.info("Layout config: {}", configFile.toAbsolutePath());

		modBus.addListener(BrowserKeybinds::register);
		MinecraftForge.EVENT_BUS.addListener(IngameBrowserClient::onClientTick);
		MinecraftForge.EVENT_BUS.addListener(IngameBrowserClient::onRenderGui);
		MinecraftForge.EVENT_BUS.addListener(IngameBrowserClient::onScreenKey);
	}

	private static void onRenderGui(RenderGuiEvent.Post event) {
		Minecraft client = Minecraft.getInstance();
		if (session.mode() == ControlRouter.Mode.HIDDEN || client.screen != null) {
			return;
		}
		var graphics = event.getGuiGraphics();
		var window = event.getWindow();
		session.syncFrame(window.getGuiScaledWidth(), window.getGuiScaledHeight(), window.getWidth(), window.getHeight());
		session.render(graphics, true);
	}

	private static void onScreenKey(ScreenEvent.KeyPressed.Pre event) {
		if (event.getScreen() instanceof BrowserOverlayScreen) {
			return;
		}
		int key = event.getKeyCode();
		int scan = event.getScanCode();
		if (matches(BrowserKeybinds.toggle, key, scan)) {
			session.toggleVisible();
			session.afterHotkey(Minecraft.getInstance());
			event.setCanceled(true);
		} else if (matches(BrowserKeybinds.control, key, scan)) {
			session.toggleControl();
			session.afterHotkey(Minecraft.getInstance());
			event.setCanceled(true);
		} else if (matches(BrowserKeybinds.layout, key, scan)) {
			session.toggleLayout();
			session.afterHotkey(Minecraft.getInstance());
			event.setCanceled(true);
		}
	}

	private static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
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
