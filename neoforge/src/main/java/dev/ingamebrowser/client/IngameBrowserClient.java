package dev.ingamebrowser.client;

import dev.ingamebrowser.BrowserConfig;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.KeybindCatalog;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

@Mod(value = KeybindCatalog.MOD_ID, dist = Dist.CLIENT)
public final class IngameBrowserClient {
	public static final Logger LOGGER = LoggerFactory.getLogger(KeybindCatalog.MOD_ID);
	public static BrowserConfig config;
	public static BrowserSession session;

	public IngameBrowserClient(IEventBus modBus) {
		Path configFile = FMLPaths.CONFIGDIR.get().resolve(BrowserConfig.FILE_NAME);
		config = BrowserConfig.load(configFile);
		session = new BrowserSession();
		LOGGER.info("Layout config: {}", configFile.toAbsolutePath());

		modBus.addListener(BrowserKeybinds::register);
		NeoForge.EVENT_BUS.addListener(IngameBrowserClient::onClientTick);
		NeoForge.EVENT_BUS.addListener(IngameBrowserClient::onRenderGui);
		NeoForge.EVENT_BUS.addListener(IngameBrowserClient::onScreenKey);
	}

	private static void onRenderGui(RenderGuiEvent.Post event) {
		Minecraft client = Minecraft.getInstance();
		if (session.mode() == ControlRouter.Mode.HIDDEN || client.gui.screen() != null) {
			return;
		}
		var graphics = event.getGuiGraphics();
		var window = client.getWindow();
		session.syncFrame(graphics.guiWidth(), graphics.guiHeight(), window.getWidth(), window.getHeight());
		session.render(graphics, true);
	}

	private static void onScreenKey(ScreenEvent.KeyPressed.Pre event) {
		if (event.getScreen() instanceof BrowserOverlayScreen) {
			return;
		}
		var key = event.getKeyEvent();
		if (BrowserKeybinds.toggle.matches(key)) {
			session.toggleVisible();
			session.afterHotkey(Minecraft.getInstance());
			event.setCanceled(true);
		} else if (BrowserKeybinds.control.matches(key)) {
			session.toggleControl();
			session.afterHotkey(Minecraft.getInstance());
			event.setCanceled(true);
		} else if (BrowserKeybinds.layout.matches(key)) {
			session.toggleLayout();
			session.afterHotkey(Minecraft.getInstance());
			event.setCanceled(true);
		}
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		Minecraft client = Minecraft.getInstance();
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
