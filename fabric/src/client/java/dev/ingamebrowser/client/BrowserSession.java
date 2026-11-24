package dev.ingamebrowser.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.OverlayChrome;
import dev.ingamebrowser.OverlayLayout;
import dev.ingamebrowser.OverlayOpacity;
import dev.ingamebrowser.PageScale;
import dev.ingamebrowser.WebAddress;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;

/**
 * One browser that stays alive while the overlay is visible.
 * Game mode draws it on the HUD. Interact and layout open a screen that captures input.
 */
public final class BrowserSession {
	private ControlRouter.Mode mode = ControlRouter.Mode.HIDDEN;
	private MCEFBrowser browser;
	private int pixelW = -1;
	private int pixelH = -1;
	private Throwable startFailed;
	private String pendingUrl;
	private OverlayChrome.View view = OverlayChrome.view(OverlayLayout.defaults(), 1, 1, true);

	public ControlRouter.Mode mode() {
		return mode;
	}

	public MCEFBrowser browser() {
		return browser;
	}

	public int pixelWidth() {
		return Math.max(1, pixelW);
	}

	public int pixelHeight() {
		return Math.max(1, pixelH);
	}

	public OverlayChrome.View view() {
		return view;
	}

	public void toggleVisible() {
		mode = ControlRouter.toggleVisible(mode);
		if (mode == ControlRouter.Mode.HIDDEN) {
			saveUrl();
			closeBrowser();
		}
	}

	public void toggleControl() {
		mode = ControlRouter.toggleControl(mode);
	}

	public void toggleLayout() {
		ControlRouter.LayoutPress press = ControlRouter.onLayoutKey(mode, IngameBrowserClient.config.chromeHidden());
		mode = press.mode();
		if (IngameBrowserClient.config.chromeHidden() != press.chromeHidden()) {
			IngameBrowserClient.config.setChromeHidden(press.chromeHidden());
			saveConfig();
		}
	}

	public void hideChrome() {
		IngameBrowserClient.config.setChromeHidden(true);
		saveConfig();
	}

	public void hide() {
		if (mode == ControlRouter.Mode.HIDDEN) {
			return;
		}
		mode = ControlRouter.Mode.HIDDEN;
		saveUrl();
		closeBrowser();
	}

	/**
	 * A screen closed underneath us (we asked it to, or something else replaced it).
	 * Dropping back to game mode keeps the page on the HUD instead of reopening the screen.
	 */
	public void onScreenRemoved() {
		if (ControlRouter.capturesInput(mode)) {
			mode = ControlRouter.Mode.GAME;
		}
	}

	/**
	 * Hotkeys can fire while a menu is open. Showing the overlay then leaves that menu
	 * so the window is actually on screen. The title screen has no world behind it, so
	 * the overlay becomes a screen there instead.
	 */
	public void afterHotkey(Minecraft client) {
		if (mode == ControlRouter.Mode.GAME && client.level == null) {
			mode = ControlRouter.Mode.INTERACT;
		}
		var screen = client.gui.screen();
		if (mode == ControlRouter.Mode.GAME && client.level != null && screen != null && !(screen instanceof BrowserOverlayScreen)) {
			client.gui.setScreen(null);
			return;
		}
		syncScreen(client);
	}

	public void syncScreen(Minecraft client) {
		boolean capture = ControlRouter.capturesInput(mode);
		boolean ours = client.gui.screen() instanceof BrowserOverlayScreen;
		if (capture && !ours) {
			client.gui.setScreen(new BrowserOverlayScreen(this));
		} else if (!capture && ours) {
			client.gui.setScreen(null);
		}
	}

	public void maintain(Minecraft client) {
		if (mode == ControlRouter.Mode.HIDDEN || client == null) {
			return;
		}
		Window window = client.getWindow();
		syncFrame(window.getGuiScaledWidth(), window.getGuiScaledHeight(), window.getWidth(), window.getHeight());
	}

	public OverlayChrome.View syncFrame(int guiWidth, int guiHeight, int framebufferWidth, int framebufferHeight) {
		view = OverlayChrome.view(IngameBrowserClient.config.layout(), guiWidth, guiHeight, !IngameBrowserClient.config.chromeHidden());
		ensureBrowser();
		resize(view.content(), framebufferWidth, framebufferHeight, guiWidth, guiHeight);
		return view;
	}

	public String displayedUrl() {
		try {
			if (browser != null) {
				String url = browser.getCefBrowser().getURL();
				if (url != null && !url.isBlank() && !"about:blank".equals(url)) {
					return url;
				}
			}
		} catch (Throwable ignored) {
			// The page has not published a URL yet.
		}
		if (pendingUrl != null && !pendingUrl.isBlank()) {
			return pendingUrl;
		}
		return IngameBrowserClient.config.initialUrl();
	}

	public void load(String url) {
		pendingUrl = url;
		IngameBrowserClient.config.setLastUrl(url);
		if (browser != null) {
			try {
				browser.getCefBrowser().loadURL(url);
				pendingUrl = null;
			} catch (Throwable t) {
				IngameBrowserClient.LOGGER.warn("Could not open {}", url, t);
			}
		}
		saveConfig();
	}

	public void saveUrl() {
		try {
			if (browser != null) {
				String url = browser.getCefBrowser().getURL();
				if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
					IngameBrowserClient.config.setLastUrl(url);
				}
			}
		} catch (Throwable ignored) {
			// Keep the last URL we already stored.
		}
		saveConfig();
	}

	public int browserX(double guiX) {
		OverlayLayout.Rect content = view.content();
		return PageScale.toBrowser(guiX - content.x(), content.width(), pixelWidth());
	}

	public int browserY(double guiY) {
		OverlayLayout.Rect content = view.content();
		return PageScale.toBrowser(guiY - content.y(), content.height(), pixelHeight());
	}

	public void render(GuiGraphicsExtractor graphics, boolean captions) {
		float opacity = IngameBrowserClient.config.opacity();
		boolean chrome = !IngameBrowserClient.config.chromeHidden();
		OverlayLayout.Rect window = view.window();
		OverlayLayout.Rect content = view.content();
		if (chrome) {
			graphics.fill(window.x(), window.y(), window.right(), window.bottom(), paint(0xF0161616, opacity));
			graphics.fill(window.x(), window.y(), window.right(), window.y() + 22, paint(0xFF2A2724, opacity));
			graphics.fill(content.x(), content.y(), content.right(), content.bottom(), paint(0xFF101010, opacity));
		}
		drawBrowser(graphics, content, opacity);

		if (chrome && (browser == null || browser.getTextureView() == null)) {
			Component status = statusMessage();
			graphics.textWithWordWrap(
				Minecraft.getInstance().font,
				status,
				content.x() + 8,
				content.y() + 12,
				Math.max(20, content.width() - 16),
				paint(startFailed == null ? 0xFFE7E0D6 : 0xFFFFB4B4, opacity)
			);
		}

		if (chrome && mode == ControlRouter.Mode.LAYOUT) {
			graphics.fill(content.x(), content.y(), content.right(), content.bottom(), paint(0x663A2E1A, opacity));
			OverlayLayout.Rect grip = view.grip();
			graphics.fill(grip.x(), grip.y(), grip.right(), grip.bottom(), paint(0xFFE0A45A, opacity));
			Component hint = Component.translatable("ingame-browser.layout_hint");
			int hintWidth = Minecraft.getInstance().font.width(hint.getString());
			int hintX = content.x() + 8;
			int hintY = content.y() + 8;
			graphics.fill(hintX - 4, hintY - 3, hintX + hintWidth + 4, hintY + 12, paint(0xEE1A140C, opacity));
			graphics.text(Minecraft.getInstance().font, hint, hintX, hintY, paint(0xFFFFF4E0, opacity), false);
		}

		if (chrome) {
			graphics.outline(window.x(), window.y(), window.width(), window.height(), paint(mode == ControlRouter.Mode.LAYOUT ? 0xFFE0A45A : 0xFFD0894A, opacity));
			drawSlider(graphics);
		}

		if (captions && chrome && view.slots() != null) {
			drawCaption(graphics, view.slots().backX(), OverlayChrome.NAV, "ingame-browser.back", opacity);
			drawCaption(graphics, view.slots().forwardX(), OverlayChrome.NAV, "ingame-browser.forward", opacity);
			drawCaption(graphics, view.slots().reloadX(), OverlayChrome.RELOAD, "ingame-browser.reload", opacity);
			drawCaption(graphics, view.slots().layoutX(), OverlayChrome.LAYOUT, "ingame-browser.layout", opacity);
			drawCaption(graphics, view.slots().controlX(), OverlayChrome.CONTROL, "ingame-browser.page", opacity);
			drawCaption(graphics, view.slots().frameX(), OverlayChrome.FRAME, "ingame-browser.hide_frame", opacity);
			drawCaption(graphics, view.slots().closeX(), OverlayChrome.CLOSE, "ingame-browser.close", opacity);
			String url = displayedUrl();
			graphics.enableScissor(view.slots().addressX(), view.slots().addressY(), view.slots().addressX() + view.slots().addressW(), view.slots().addressY() + OverlayChrome.BUTTON_H);
			graphics.text(Minecraft.getInstance().font, url, view.slots().addressX() + 4, view.slots().addressY() + 6, paint(0xFFE7E0D6, opacity), false);
			graphics.disableScissor();
		}
	}

	private void drawSlider(GuiGraphicsExtractor graphics) {
		OverlayLayout.Rect slider = view.slider();
		if (slider == null) {
			return;
		}
		float shown = Math.max(IngameBrowserClient.config.opacity(), OverlayOpacity.SLIDER_FLOOR);
		graphics.fill(slider.x(), slider.y(), slider.right(), slider.bottom(), paint(0xFF3A342C, shown));
		int fill = slider.x() + Math.round(slider.width() * IngameBrowserClient.config.opacity());
		graphics.fill(slider.x(), slider.y(), Math.max(slider.x() + 2, fill), slider.bottom(), paint(0xFFD0894A, shown));
	}

	private void drawCaption(GuiGraphicsExtractor graphics, int x, int width, String key, float opacity) {
		int y = view.slots().y();
		graphics.fill(x, y, x + width, y + OverlayChrome.BUTTON_H, paint(0xFF3A342C, opacity));
		graphics.enableScissor(x, y, x + width, y + OverlayChrome.BUTTON_H);
		graphics.text(Minecraft.getInstance().font, Component.translatable(key), x + 3, y + 6, paint(0xFFF4EFE6, opacity), false);
		graphics.disableScissor();
	}

	private static int paint(int argb, float opacity) {
		return OverlayOpacity.apply(argb, opacity);
	}

	private void drawBrowser(GuiGraphicsExtractor graphics, OverlayLayout.Rect content, float opacity) {
		if (browser == null) {
			return;
		}
		GpuTextureView texture = browser.getTextureView();
		if (texture == null) {
			return;
		}
		graphics.guiRenderState.addGuiElement(new BlitRenderState(
			RenderPipelines.GUI_TEXTURED,
			TextureSetup.singleTexture(texture, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
			new Matrix3x2f(graphics.pose()),
			content.x(),
			content.y(),
			content.right(),
			content.bottom(),
			0.0F,
			1.0F,
			0.0F,
			1.0F,
			paint(0xFFFFFFFF, opacity),
			graphics.scissorStack.peek()
		));
	}

	private void ensureBrowser() {
		if (browser != null || startFailed != null) {
			return;
		}
		MCEFApi.Initialization init;
		try {
			init = MCEFApi.initialize();
		} catch (Throwable t) {
			startFailed = t;
			return;
		}
		if (!init.isDone()) {
			return;
		}
		try {
			MCEFApi api = init.getFuture().join();
			String url = pendingUrl != null ? pendingUrl : IngameBrowserClient.config.initialUrl();
			browser = api.createBrowser(url, false);
			try {
				browser.getCefBrowser().setZoomLevel(0);
			} catch (Throwable ignored) {
				// Zoom stays at whatever CEF defaulted to.
			}
			pixelW = -1;
			pixelH = -1;
			pendingUrl = null;
			IngameBrowserClient.LOGGER.info("Opened browser at {}", url);
		} catch (Throwable t) {
			startFailed = t;
			IngameBrowserClient.LOGGER.error("MCEF failed to start", t);
		}
	}

	private void resize(OverlayLayout.Rect content, int framebufferWidth, int framebufferHeight, int guiWidth, int guiHeight) {
		if (browser == null) {
			return;
		}
		int width = PageScale.browserPixels(content.width(), framebufferWidth, guiWidth);
		int height = PageScale.browserPixels(content.height(), framebufferHeight, guiHeight);
		if (width == pixelW && height == pixelH) {
			return;
		}
		browser.resize(width, height);
		pixelW = width;
		pixelH = height;
	}

	private void closeBrowser() {
		if (browser == null) {
			return;
		}
		try {
			browser.setFocus(false);
			browser.close();
		} catch (Throwable t) {
			IngameBrowserClient.LOGGER.error("Could not close the browser", t);
		}
		browser = null;
		pixelW = -1;
		pixelH = -1;
		startFailed = null;
	}

	private void saveConfig() {
		try {
			IngameBrowserClient.config.save();
		} catch (Exception e) {
			IngameBrowserClient.LOGGER.error("Could not save browser config", e);
		}
	}

	private Component statusMessage() {
		if (startFailed != null) {
			return Component.translatable("ingame-browser.error", rootMessage(startFailed));
		}
		if (browser != null) {
			return Component.translatable("ingame-browser.waiting");
		}
		try {
			MCEFApi.Initialization init = MCEFApi.initialize();
			Component stage = Component.translatable(stageKey(init.getStage()));
			float percent = init.getPercentage();
			if (percent >= 0.0F) {
				return Component.translatable("ingame-browser.loading_percent", stage, (int) percent);
			}
			return Component.translatable("ingame-browser.loading", stage);
		} catch (Throwable t) {
			return Component.translatable("ingame-browser.error", rootMessage(t));
		}
	}

	private static String stageKey(MCEFApi.Initialization.Stage stage) {
		return switch (stage) {
			case NOT_STARTED -> "ingame-browser.stage.not_started";
			case DOWNLOADING -> "ingame-browser.stage.downloading";
			case EXTRACTING -> "ingame-browser.stage.extracting";
			case INSTALL -> "ingame-browser.stage.install";
			case INITIALIZING -> "ingame-browser.stage.initializing";
			case DONE -> "ingame-browser.stage.done";
		};
	}

	private static String rootMessage(Throwable t) {
		Throwable cause = t;
		while (cause.getCause() != null && cause.getCause() != cause) {
			cause = cause.getCause();
		}
		String message = cause.getMessage();
		if (message == null || message.isBlank()) {
			return cause.getClass().getSimpleName();
		}
		return message;
	}
}
