package dev.ingamebrowser.client;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.McefKeyCodes;
import dev.ingamebrowser.OverlayChrome;
import dev.ingamebrowser.OverlayLayout;
import dev.ingamebrowser.OverlayOpacity;
import dev.ingamebrowser.PageScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

import java.util.List;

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

	public void onScreenRemoved() {
		if (ControlRouter.capturesInput(mode)) {
			mode = ControlRouter.Mode.GAME;
		}
	}

	public void afterHotkey(Minecraft client) {
		if (mode == ControlRouter.Mode.GAME && client.level == null) {
			mode = ControlRouter.Mode.INTERACT;
		}
		var screen = client.screen;
		if (mode == ControlRouter.Mode.GAME && client.level != null && screen != null && !(screen instanceof BrowserOverlayScreen)) {
			client.setScreen(null);
			return;
		}
		syncScreen(client);
	}

	public void syncScreen(Minecraft client) {
		boolean capture = ControlRouter.capturesInput(mode);
		boolean ours = client.screen instanceof BrowserOverlayScreen;
		if (capture && !ours) {
			client.setScreen(new BrowserOverlayScreen(this));
		} else if (!capture && ours) {
			client.setScreen(null);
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
		ensureBrowser(framebufferWidth, framebufferHeight, guiWidth, guiHeight);
		resize(view.content(), framebufferWidth, framebufferHeight, guiWidth, guiHeight);
		return view;
	}

	public String displayedUrl() {
		try {
			if (browser != null) {
				String url = browser.getURL();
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
				browser.loadURL(url);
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
				String url = browser.getURL();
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

	public void pressKey(int glfwKey, int scanCode, int modifiers) {
		if (browser == null) {
			return;
		}
		browser.sendKeyPress(McefKeyCodes.cefKey(glfwKey, McefKeyCodes.HOST), scanCode, modifiers);
		browser.setFocus(true);
	}

	public void releaseKey(int glfwKey, int scanCode, int modifiers) {
		if (browser == null) {
			return;
		}
		browser.sendKeyRelease(McefKeyCodes.cefKey(glfwKey, McefKeyCodes.HOST), scanCode, modifiers);
	}

	public void typeChar(char codePoint, int modifiers) {
		if (browser == null || codePoint == 0) {
			return;
		}
		browser.sendKeyTyped(codePoint, modifiers);
		browser.setFocus(true);
	}

	public void render(GuiGraphics graphics, boolean captions) {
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

		Font font = Minecraft.getInstance().font;
		if (chrome && !textureReady()) {
			drawWrapped(graphics, font, statusMessage(), content.x() + 8, content.y() + 12, Math.max(20, content.width() - 16), paint(startFailed == null ? 0xFFE7E0D6 : 0xFFFFB4B4, opacity));
		}

		if (chrome && mode == ControlRouter.Mode.LAYOUT) {
			graphics.fill(content.x(), content.y(), content.right(), content.bottom(), paint(0x663A2E1A, opacity));
			OverlayLayout.Rect grip = view.grip();
			graphics.fill(grip.x(), grip.y(), grip.right(), grip.bottom(), paint(0xFFE0A45A, opacity));
			Component hint = Component.translatable("ingame-browser.layout_hint");
			int hintWidth = font.width(hint);
			int hintX = content.x() + 8;
			int hintY = content.y() + 8;
			graphics.fill(hintX - 4, hintY - 3, hintX + hintWidth + 4, hintY + 12, paint(0xEE1A140C, opacity));
			graphics.drawString(font, hint, hintX, hintY, paint(0xFFFFF4E0, opacity));
		}

		if (chrome) {
			outline(graphics, window.x(), window.y(), window.width(), window.height(), paint(mode == ControlRouter.Mode.LAYOUT ? 0xFFE0A45A : 0xFFD0894A, opacity));
			drawSlider(graphics);
		}

		if (captions && chrome && view.slots() != null) {
			drawCaption(graphics, font, view.slots().backX(), OverlayChrome.NAV, "ingame-browser.back", opacity);
			drawCaption(graphics, font, view.slots().forwardX(), OverlayChrome.NAV, "ingame-browser.forward", opacity);
			drawCaption(graphics, font, view.slots().reloadX(), OverlayChrome.RELOAD, "ingame-browser.reload", opacity);
			drawCaption(graphics, font, view.slots().layoutX(), OverlayChrome.LAYOUT, "ingame-browser.layout", opacity);
			drawCaption(graphics, font, view.slots().controlX(), OverlayChrome.CONTROL, "ingame-browser.page", opacity);
			drawCaption(graphics, font, view.slots().frameX(), OverlayChrome.FRAME, "ingame-browser.hide_frame", opacity);
			drawCaption(graphics, font, view.slots().closeX(), OverlayChrome.CLOSE, "ingame-browser.close", opacity);
			String url = displayedUrl();
			int addressX = view.slots().addressX();
			int addressY = view.slots().addressY();
			graphics.enableScissor(addressX, addressY, addressX + view.slots().addressW(), addressY + OverlayChrome.BUTTON_H);
			graphics.drawString(font, url, addressX + 4, addressY + 6, paint(0xFFE7E0D6, opacity));
			graphics.disableScissor();
		}
	}

	private void drawSlider(GuiGraphics graphics) {
		OverlayLayout.Rect slider = view.slider();
		if (slider == null) {
			return;
		}
		float shown = Math.max(IngameBrowserClient.config.opacity(), OverlayOpacity.SLIDER_FLOOR);
		graphics.fill(slider.x(), slider.y(), slider.right(), slider.bottom(), paint(0xFF3A342C, shown));
		int fill = slider.x() + Math.round(slider.width() * IngameBrowserClient.config.opacity());
		graphics.fill(slider.x(), slider.y(), Math.max(slider.x() + 2, fill), slider.bottom(), paint(0xFFD0894A, shown));
	}

	private void drawCaption(GuiGraphics graphics, Font font, int x, int width, String key, float opacity) {
		int y = view.slots().y();
		graphics.fill(x, y, x + width, y + OverlayChrome.BUTTON_H, paint(0xFF3A342C, opacity));
		graphics.enableScissor(x, y, x + width, y + OverlayChrome.BUTTON_H);
		graphics.drawString(font, Component.translatable(key), x + 3, y + 6, paint(0xFFF4EFE6, opacity));
		graphics.disableScissor();
	}

	private static void outline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
		graphics.fill(x, y, x + width, y + 1, color);
		graphics.fill(x, y + height - 1, x + width, y + height, color);
		graphics.fill(x, y, x + 1, y + height, color);
		graphics.fill(x + width - 1, y, x + width, y + height, color);
	}

	private static void drawWrapped(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
		List<FormattedCharSequence> lines = font.split(text, width);
		int lineY = y;
		for (FormattedCharSequence line : lines) {
			graphics.drawString(font, line, x, lineY, color);
			lineY += font.lineHeight;
		}
	}

	private static int paint(int argb, float opacity) {
		return OverlayOpacity.apply(argb, opacity);
	}

	private boolean textureReady() {
		return browser != null && browser.getRenderer() != null && browser.getRenderer().getTextureID() != 0;
	}

	private void drawBrowser(GuiGraphics graphics, OverlayLayout.Rect content, float opacity) {
		if (!textureReady()) {
			return;
		}
		int argb = paint(0xFFFFFFFF, opacity);
		int alpha = (argb >>> 24) & 0xFF;
		if (alpha == 0) {
			return;
		}
		int texture = browser.getRenderer().getTextureID();
		Matrix4f matrix = graphics.pose().last().pose();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableDepthTest();
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, texture);
		Tesselator tesselator = Tesselator.getInstance();
		BufferBuilder buffer = tesselator.getBuilder();
		buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		float x1 = content.x();
		float y1 = content.y();
		float x2 = content.right();
		float y2 = content.bottom();
		int red = (argb >>> 16) & 0xFF;
		int green = (argb >>> 8) & 0xFF;
		int blue = argb & 0xFF;
		buffer.vertex(matrix, x1, y2, 0).uv(0.0F, 1.0F).color(red, green, blue, alpha).endVertex();
		buffer.vertex(matrix, x2, y2, 0).uv(1.0F, 1.0F).color(red, green, blue, alpha).endVertex();
		buffer.vertex(matrix, x2, y1, 0).uv(1.0F, 0.0F).color(red, green, blue, alpha).endVertex();
		buffer.vertex(matrix, x1, y1, 0).uv(0.0F, 0.0F).color(red, green, blue, alpha).endVertex();
		tesselator.end();
		RenderSystem.enableDepthTest();
	}

	private void ensureBrowser(int framebufferWidth, int framebufferHeight, int guiWidth, int guiHeight) {
		if (browser != null || startFailed != null) {
			return;
		}
		if (!MCEF.isInitialized()) {
			return;
		}
		try {
			String url = pendingUrl != null ? pendingUrl : IngameBrowserClient.config.initialUrl();
			int width = PageScale.browserPixels(view.content().width(), framebufferWidth, guiWidth);
			int height = PageScale.browserPixels(view.content().height(), framebufferHeight, guiHeight);
			browser = MCEF.createBrowser(url, false, Math.max(1, width), Math.max(1, height));
			browser.useBrowserControls(false);
			browser.setCursorChangeListener(cursor -> {
			});
			try {
				browser.setZoomLevel(0);
			} catch (Throwable ignored) {
				// Zoom stays at whatever CEF defaulted to.
			}
			pixelW = Math.max(1, width);
			pixelH = Math.max(1, height);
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
		if (!MCEF.isInitialized()) {
			return Component.translatable("ingame-browser.loading", Component.translatable("ingame-browser.stage.initializing"));
		}
		return Component.translatable("ingame-browser.waiting");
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
