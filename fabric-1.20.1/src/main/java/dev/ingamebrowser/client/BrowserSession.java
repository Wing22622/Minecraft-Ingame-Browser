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
import dev.ingamebrowser.TabBar;
import dev.ingamebrowser.TabState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * One browser that stays alive while the overlay is visible.
 * Game mode draws it on the HUD. Interact and layout open a screen that captures input.
 */
public final class BrowserSession {
	private static final class Page {
		private MCEFBrowser browser;
		private int pixelW = -1;
		private int pixelH = -1;
		private Throwable startFailed;
		private String pendingUrl;
	}

	private ControlRouter.Mode mode = ControlRouter.Mode.HIDDEN;
	private final List<Page> pages = new ArrayList<>();
	private OverlayLayout.Rect tabStrip;
	private boolean focusAddress;
	private int noticeTicks;
	private OverlayChrome.View view = OverlayChrome.view(OverlayLayout.defaults(), 1, 1, true);

	public ControlRouter.Mode mode() {
		return mode;
	}

	public MCEFBrowser browser() {
		Page page = activePage();
		return page == null ? null : page.browser;
	}

	public int pixelWidth() {
		Page page = activePage();
		return Math.max(1, page == null ? 1 : page.pixelW);
	}

	public int pixelHeight() {
		Page page = activePage();
		return Math.max(1, page == null ? 1 : page.pixelH);
	}

	public boolean hitTabs(double x, double y) {
		TabState tabs = IngameBrowserClient.tabs;
		TabBar.Hit hit = TabBar.hit(tabStrip, tabs == null ? 0 : tabs.size(), x, y);
		if (hit == null || tabs == null) {
			return false;
		}
		rememberActiveUrl();
		switch (hit.part()) {
			case NEW -> {
				if (!tabs.addBlank()) {
					noticeTicks = 80;
				} else {
					focusAddress = true;
				}
			}
			case CLOSE -> {
				if (tabs.close(hit.index()) && hit.index() < pages.size()) {
					closeQuiet(pages.remove(hit.index()));
				}
			}
			case TAB -> tabs.select(hit.index());
		}
		saveConfig();
		return true;
	}

	public boolean takeAddressFocus() {
		if (!focusAddress) {
			return false;
		}
		focusAddress = false;
		return true;
	}

	public OverlayChrome.View view() {
		return view;
	}

	public void toggleVisible() {
		mode = ControlRouter.toggleVisible(mode);
		if (mode == ControlRouter.Mode.HIDDEN) {
			saveUrl();
			closeBrowsers();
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
		closeBrowsers();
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
		OverlayChrome.View base = OverlayChrome.view(IngameBrowserClient.config.layout(), guiWidth, guiHeight, !IngameBrowserClient.config.chromeHidden());
		if (IngameBrowserClient.config.chromeHidden()) {
			tabStrip = null;
			view = base;
		} else {
			tabStrip = TabBar.strip(base.content());
			OverlayLayout.Rect content = base.content();
			OverlayLayout.Rect shifted = new OverlayLayout.Rect(
				content.x(),
				content.y() + TabBar.HEIGHT,
				content.width(),
				Math.max(1, content.height() - TabBar.HEIGHT)
			);
			view = new OverlayChrome.View(base.window(), shifted, base.grip(), base.slots(), base.slider());
		}
		syncPages(framebufferWidth, framebufferHeight, guiWidth, guiHeight);
		resize(view.content(), framebufferWidth, framebufferHeight, guiWidth, guiHeight);
		return view;
	}

	public String displayedUrl() {
		Page page = activePage();
		String live = liveUrl(page);
		if (live != null) {
			return live;
		}
		if (page != null && page.pendingUrl != null && !page.pendingUrl.isBlank() && !TabState.BLANK.equals(page.pendingUrl)) {
			return page.pendingUrl;
		}
		TabState tabs = IngameBrowserClient.tabs;
		if (tabs == null || TabState.BLANK.equals(tabs.activeUrl())) {
			return "";
		}
		return tabs.activeUrl();
	}

	public void load(String url) {
		Page page = activePage();
		if (page != null) {
			page.pendingUrl = url;
		}
		if (IngameBrowserClient.tabs != null) {
			IngameBrowserClient.tabs.setActiveUrl(url);
		}
		IngameBrowserClient.config.setLastUrl(url);
		if (page != null && page.browser != null) {
			try {
				page.browser.loadURL(url);
				page.pendingUrl = null;
			} catch (Throwable t) {
				IngameBrowserClient.LOGGER.warn("Could not open {}", url, t);
			}
		}
		saveConfig();
	}

	public void saveUrl() {
		rememberActiveUrl();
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
		MCEFBrowser page = browser();
		if (page == null) {
			return;
		}
		page.sendKeyPress(McefKeyCodes.cefKey(glfwKey, McefKeyCodes.HOST), scanCode, modifiers);
		page.setFocus(true);
	}

	public void releaseKey(int glfwKey, int scanCode, int modifiers) {
		MCEFBrowser page = browser();
		if (page == null) {
			return;
		}
		page.sendKeyRelease(McefKeyCodes.cefKey(glfwKey, McefKeyCodes.HOST), scanCode, modifiers);
	}

	public void typeChar(char codePoint, int modifiers) {
		MCEFBrowser page = browser();
		if (page == null || codePoint == 0) {
			return;
		}
		page.sendKeyTyped(codePoint, modifiers);
		page.setFocus(true);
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
		Page page = activePage();
		if (chrome && !textureReady(page)) {
			drawWrapped(graphics, font, statusMessage(page), content.x() + 8, content.y() + 12, Math.max(20, content.width() - 16), paint(page == null || page.startFailed == null ? 0xFFE7E0D6 : 0xFFFFB4B4, opacity));
		}
		if (chrome && tabStrip != null) {
			drawTabs(graphics, font, opacity);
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

	private boolean textureReady(Page page) {
		return page != null && page.browser != null && page.browser.getRenderer() != null && page.browser.getRenderer().getTextureID() != 0;
	}

	private void drawBrowser(GuiGraphics graphics, OverlayLayout.Rect content, float opacity) {
		Page page = activePage();
		if (!textureReady(page)) {
			return;
		}
		int argb = paint(0xFFFFFFFF, opacity);
		int alpha = (argb >>> 24) & 0xFF;
		if (alpha == 0) {
			return;
		}
		int texture = page.browser.getRenderer().getTextureID();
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

	private void drawTabs(GuiGraphics graphics, Font font, float opacity) {
		TabState tabs = IngameBrowserClient.tabs;
		if (tabs == null || tabStrip == null) {
			return;
		}
		graphics.fill(tabStrip.x(), tabStrip.y(), tabStrip.right(), tabStrip.bottom(), paint(0xFF1C1916, opacity));
		for (int i = 0; i < tabs.size(); i++) {
			OverlayLayout.Rect tab = TabBar.tab(tabStrip, i, tabs.size());
			boolean current = i == tabs.active();
			graphics.fill(tab.x(), tab.y(), tab.right(), tab.bottom(), paint(current ? 0xFF5C4632 : 0xFF2E2A26, opacity));
			String label = TabState.BLANK.equals(tabs.url(i))
				? Component.translatable("ingame-browser.tab_new").getString()
				: tabs.url(i);
			int textRight = tabs.size() > 1 ? TabBar.closeBox(tab).x() - 2 : tab.right() - 2;
			graphics.enableScissor(tab.x() + 2, tab.y(), Math.max(tab.x() + 3, textRight), tab.bottom());
			graphics.drawString(font, label, tab.x() + 3, tab.y() + 4, paint(0xFFF4EFE6, opacity));
			graphics.disableScissor();
			if (tabs.size() > 1) {
				OverlayLayout.Rect box = TabBar.closeBox(tab);
				graphics.drawString(font, "x", box.x() + 3, box.y() + 4, paint(0xFFFFD0C4, opacity));
			}
		}
		OverlayLayout.Rect plus = TabBar.plus(tabStrip);
		boolean full = !tabs.canAdd();
		graphics.fill(plus.x(), plus.y(), plus.right(), plus.bottom(), paint(full ? 0xFF3A342C : 0xFFD0894A, opacity));
		graphics.drawString(font, "+", plus.x() + 5, plus.y() + 4, paint(full ? 0xFF8A8178 : 0xFF1A140C, opacity));
		if (noticeTicks > 0) {
			noticeTicks--;
			String fullText = Component.translatable("ingame-browser.tabs_full").getString();
			graphics.drawString(font, fullText, tabStrip.x() + 4, tabStrip.y() + 4, paint(0xFFFFB4B4, opacity));
		}
	}

	private void syncPages(int framebufferWidth, int framebufferHeight, int guiWidth, int guiHeight) {
		TabState tabs = IngameBrowserClient.tabs;
		if (tabs == null) {
			return;
		}
		while (pages.size() > tabs.size()) {
			closeQuiet(pages.remove(pages.size() - 1));
		}
		while (pages.size() < tabs.size()) {
			pages.add(openPage(tabs.url(pages.size()), framebufferWidth, framebufferHeight, guiWidth, guiHeight));
		}
		for (int i = 0; i < pages.size(); i++) {
			Page page = pages.get(i);
			if (page.browser == null && page.startFailed == null) {
				pages.set(i, openPage(tabs.url(i), framebufferWidth, framebufferHeight, guiWidth, guiHeight));
			}
		}
	}

	private Page openPage(String url, int framebufferWidth, int framebufferHeight, int guiWidth, int guiHeight) {
		Page page = new Page();
		page.pendingUrl = url;
		if (!MCEF.isInitialized()) {
			return page;
		}
		try {
			int width = PageScale.browserPixels(view.content().width(), framebufferWidth, guiWidth);
			int height = PageScale.browserPixels(view.content().height(), framebufferHeight, guiHeight);
			page.browser = MCEF.createBrowser(url, false, Math.max(1, width), Math.max(1, height));
			page.browser.useBrowserControls(false);
			page.browser.setCursorChangeListener(cursor -> {
			});
			try {
				page.browser.setZoomLevel(0);
			} catch (Throwable ignored) {
				// Zoom stays at whatever CEF defaulted to.
			}
			page.pixelW = Math.max(1, width);
			page.pixelH = Math.max(1, height);
			page.pendingUrl = null;
			IngameBrowserClient.LOGGER.info("Opened browser at {}", url);
		} catch (Throwable t) {
			page.startFailed = t;
			IngameBrowserClient.LOGGER.error("MCEF failed to start", t);
		}
		return page;
	}

	private void resize(OverlayLayout.Rect content, int framebufferWidth, int framebufferHeight, int guiWidth, int guiHeight) {
		Page page = activePage();
		if (page == null || page.browser == null) {
			return;
		}
		int width = PageScale.browserPixels(content.width(), framebufferWidth, guiWidth);
		int height = PageScale.browserPixels(content.height(), framebufferHeight, guiHeight);
		if (width == page.pixelW && height == page.pixelH) {
			return;
		}
		page.browser.resize(width, height);
		page.pixelW = width;
		page.pixelH = height;
	}

	private void closeBrowsers() {
		for (Page page : pages) {
			closeQuiet(page);
		}
		pages.clear();
	}

	private static void closeQuiet(Page page) {
		if (page == null || page.browser == null) {
			return;
		}
		try {
			page.browser.setFocus(false);
			page.browser.close();
		} catch (Throwable t) {
			IngameBrowserClient.LOGGER.error("Could not close the browser", t);
		}
		page.browser = null;
	}

	private Page activePage() {
		TabState tabs = IngameBrowserClient.tabs;
		if (tabs == null) {
			return null;
		}
		int index = tabs.active();
		if (index < 0 || index >= pages.size()) {
			return null;
		}
		return pages.get(index);
	}

	private String liveUrl(Page page) {
		try {
			if (page != null && page.browser != null) {
				String url = page.browser.getURL();
				if (url != null && !url.isBlank() && !TabState.BLANK.equals(url)) {
					return url;
				}
			}
		} catch (Throwable ignored) {
			// The page has not published a URL yet.
		}
		return null;
	}

	private void rememberActiveUrl() {
		Page page = activePage();
		String url = liveUrl(page);
		if (url == null || IngameBrowserClient.tabs == null) {
			return;
		}
		if (url.startsWith("http://") || url.startsWith("https://")) {
			IngameBrowserClient.tabs.setActiveUrl(url);
			IngameBrowserClient.config.setLastUrl(url);
		}
	}

	private void saveConfig() {
		try {
			rememberActiveUrl();
			IngameBrowserClient.config.save();
			if (IngameBrowserClient.tabs != null && IngameBrowserClient.config.file() != null) {
				java.nio.file.Path file = IngameBrowserClient.config.file();
				String merged = TabState.merge(java.nio.file.Files.readString(file), IngameBrowserClient.tabs);
				java.nio.file.Files.writeString(file, merged);
			}
		} catch (Exception e) {
			IngameBrowserClient.LOGGER.error("Could not save browser config", e);
		}
	}

	private Component statusMessage(Page page) {
		if (page != null && page.startFailed != null) {
			return Component.translatable("ingame-browser.error", rootMessage(page.startFailed));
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
