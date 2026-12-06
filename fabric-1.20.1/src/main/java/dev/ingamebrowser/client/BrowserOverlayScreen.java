package dev.ingamebrowser.client;

import com.cinemamod.mcef.MCEFBrowser;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.McefKeyCodes;
import dev.ingamebrowser.OverlayChrome;
import dev.ingamebrowser.OverlayLayout;
import dev.ingamebrowser.OverlayOpacity;
import dev.ingamebrowser.WebAddress;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Captures the mouse and keyboard while the player is controlling the page or the window frame.
 * Game mode does not open this screen, so look and movement stay with Minecraft.
 * {@link #isPauseScreen()} stays false so the world keeps ticking.
 */
public class BrowserOverlayScreen extends Screen {
	private final BrowserSession session;
	private Button backButton;
	private Button forwardButton;
	private Button reloadButton;
	private Button layoutButton;
	private Button controlButton;
	private Button frameButton;
	private Button closeButton;
	private EditBox address;
	private boolean pageFocused;
	private boolean dragging;
	private boolean resizing;
	private boolean slidingOpacity;
	private boolean layoutDirty;
	private boolean trackingBrowser;
	private int dragOffsetX;
	private int dragOffsetY;
	private boolean swallowChar;

	public BrowserOverlayScreen(BrowserSession session) {
		super(Component.translatable("ingame-browser.title"));
		this.session = session;
	}

	@Override
	protected void init() {
		backButton = addRenderableWidget(Button.builder(Component.translatable("ingame-browser.back"), button -> navigate(-1)).bounds(0, 0, OverlayChrome.NAV, OverlayChrome.BUTTON_H).build());
		forwardButton = addRenderableWidget(Button.builder(Component.translatable("ingame-browser.forward"), button -> navigate(1)).bounds(0, 0, OverlayChrome.NAV, OverlayChrome.BUTTON_H).build());
		reloadButton = addRenderableWidget(Button.builder(Component.translatable("ingame-browser.reload"), button -> reload()).bounds(0, 0, OverlayChrome.RELOAD, OverlayChrome.BUTTON_H).build());
		layoutButton = addRenderableWidget(Button.builder(layoutLabel(), button -> {
			session.toggleLayout();
			refreshModeButtons();
		}).bounds(0, 0, OverlayChrome.LAYOUT, OverlayChrome.BUTTON_H).build());
		controlButton = addRenderableWidget(Button.builder(Component.translatable("ingame-browser.game"), button -> {
			session.toggleControl();
			session.afterHotkey(minecraft);
		}).bounds(0, 0, OverlayChrome.CONTROL, OverlayChrome.BUTTON_H).build());
		frameButton = addRenderableWidget(Button.builder(Component.translatable("ingame-browser.hide_frame"), button -> session.hideChrome()).bounds(0, 0, OverlayChrome.FRAME, OverlayChrome.BUTTON_H).build());
		closeButton = addRenderableWidget(Button.builder(Component.translatable("ingame-browser.close"), button -> {
			session.hide();
			session.afterHotkey(minecraft);
		}).bounds(0, 0, OverlayChrome.CLOSE, OverlayChrome.BUTTON_H).build());

		address = new EditBox(this.font, 0, 0, 40, OverlayChrome.BUTTON_H, Component.translatable("ingame-browser.address"));
		address.setMaxLength(4096);
		address.setHint(Component.translatable("ingame-browser.address"));
		address.setValue(session.displayedUrl());
		address.moveCursorToStart();
		addRenderableWidget(address);
		positionControls();
		setFocused(null);
		address.setFocused(false);
	}

	@Override
	public void tick() {
		super.tick();
		if (address != null) {
			address.tick();
		}
		pulse();
	}

	@Override
	public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		pulse();
		session.render(graphics, false);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void removed() {
		session.saveUrl();
		session.onScreenRemoved();
		super.removed();
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (LiveKeys.matchesAny(-1, -1, button)) {
			return true;
		}
		if (session.hitTabs(mouseX, mouseY)) {
			if (address != null) {
				boolean focus = session.takeAddressFocus();
				address.setValue(session.displayedUrl());
				address.moveCursorToStart();
				address.setFocused(focus);
				if (focus) {
					focusPage(false);
				}
			}
			return true;
		}
		trackingBrowser = false;
		pulse();
		OverlayChrome.View view = session.view();
		if (adjustOpacity(mouseX, mouseY)) {
			slidingOpacity = true;
			return true;
		}
		if (session.mode() == ControlRouter.Mode.LAYOUT && view.window().contains(mouseX, mouseY)) {
			if (view.grip().contains(mouseX, mouseY)) {
				resizing = true;
				return true;
			}
			if (super.mouseClicked(mouseX, mouseY, button)) {
				return true;
			}
			dragging = true;
			dragOffsetX = (int) mouseX - view.window().x();
			dragOffsetY = (int) mouseY - view.window().y();
			return true;
		}
		if (super.mouseClicked(mouseX, mouseY, button)) {
			if (address.isFocused()) {
				focusPage(false);
			}
			return true;
		}
		if (session.mode() == ControlRouter.Mode.INTERACT && session.browser() != null && view.content().contains(mouseX, mouseY)) {
			address.setFocused(false);
			focusPage(true);
			session.browser().sendMousePress(session.browserX(mouseX), session.browserY(mouseY), button);
			trackingBrowser = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (slidingOpacity) {
			slidingOpacity = false;
			session.saveUrl();
			return true;
		}
		if (dragging || resizing) {
			dragging = false;
			resizing = false;
			if (layoutDirty) {
				layoutDirty = false;
				session.saveUrl();
			}
			return true;
		}
		boolean tracked = trackingBrowser;
		trackingBrowser = false;
		boolean handled = super.mouseReleased(mouseX, mouseY, button);
		if (tracked && session.browser() != null && session.mode() == ControlRouter.Mode.INTERACT) {
			session.browser().sendMouseRelease(session.browserX(mouseX), session.browserY(mouseY), button);
			return true;
		}
		return handled;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (slidingOpacity) {
			adjustOpacity(mouseX, mouseY);
			return true;
		}
		if (dragging) {
			IngameBrowserClient.config.layout().moveTopLeft((int) mouseX - dragOffsetX, (int) mouseY - dragOffsetY, this.width, this.height, minWidth(), minHeight());
			layoutDirty = true;
			pulse();
			return true;
		}
		if (resizing) {
			OverlayChrome.View view = session.view();
			IngameBrowserClient.config.layout().resizeFromTopLeft((int) mouseX - view.window().x(), (int) mouseY - view.window().y(), this.width, this.height, minWidth(), minHeight());
			layoutDirty = true;
			pulse();
			return true;
		}
		if (trackingBrowser && session.browser() != null && session.mode() == ControlRouter.Mode.INTERACT) {
			session.browser().sendMouseMove(session.browserX(mouseX), session.browserY(mouseY));
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		OverlayChrome.View view = session.view();
		if (session.mode() != ControlRouter.Mode.INTERACT || session.browser() == null || !view.content().contains(mouseX, mouseY)) {
			return super.mouseScrolled(mouseX, mouseY, delta);
		}
		session.browser().sendMouseWheel(session.browserX(mouseX), session.browserY(mouseY), delta, 0);
		return true;
	}

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		if (session.mode() == ControlRouter.Mode.INTERACT && session.browser() != null && !trackingBrowser) {
			session.browser().sendMouseMove(session.browserX(mouseX), session.browserY(mouseY));
		}
		super.mouseMoved(mouseX, mouseY);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (LiveKeys.matchesAny(keyCode, scanCode, -1)) {
			// The client tick applies the live binding. Swallow it so the page does not type the key.
			swallowChar = true;
			return true;
		}
		swallowChar = false;
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToAddress(session.mode(), addressFocused)) {
			if (isEnter(keyCode)) {
				submitAddress();
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				address.setFocused(false);
				focusPage(true);
				return true;
			}
			return super.keyPressed(keyCode, scanCode, modifiers);
		}
		if (session.mode() == ControlRouter.Mode.LAYOUT && keyCode == GLFW.GLFW_KEY_ESCAPE) {
			session.toggleLayout();
			refreshModeButtons();
			return true;
		}
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused) && session.browser() != null) {
			session.pressKey(keyCode, scanCode, modifiers);
			return true;
		}
		return false;
	}

	@Override
	public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
		if (LiveKeys.matchesAny(keyCode, scanCode, -1)) {
			return true;
		}
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToAddress(session.mode(), addressFocused)) {
			return super.keyReleased(keyCode, scanCode, modifiers);
		}
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused) && session.browser() != null) {
			session.releaseKey(keyCode, scanCode, modifiers);
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		if (swallowChar) {
			swallowChar = false;
			return true;
		}
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToAddress(session.mode(), addressFocused)) {
			return super.charTyped(codePoint, modifiers);
		}
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused) && session.browser() != null) {
			session.typeChar(codePoint, modifiers);
			return true;
		}
		return false;
	}

	private void pulse() {
		if (minecraft != null) {
			var window = minecraft.getWindow();
			session.syncFrame(this.width, this.height, window.getWidth(), window.getHeight());
		}
		positionControls();
		syncAddress();
		updateNavButtons();
		refreshModeButtons();
		if (address != null && session.takeAddressFocus()) {
			address.setValue(session.displayedUrl());
			address.moveCursorToStart();
			address.setFocused(true);
			focusPage(false);
		} else {
			focusPage(session.mode() == ControlRouter.Mode.INTERACT && (address == null || !address.isFocused()));
		}
	}

	private void positionControls() {
		boolean chrome = !IngameBrowserClient.config.chromeHidden();
		setChromeVisible(chrome);
		OverlayChrome.Slots slots = session.view().slots();
		if (!chrome || slots == null) {
			return;
		}
		move(backButton, slots.backX(), slots.y(), OverlayChrome.NAV);
		move(forwardButton, slots.forwardX(), slots.y(), OverlayChrome.NAV);
		move(reloadButton, slots.reloadX(), slots.y(), OverlayChrome.RELOAD);
		move(layoutButton, slots.layoutX(), slots.y(), OverlayChrome.LAYOUT);
		move(controlButton, slots.controlX(), slots.y(), OverlayChrome.CONTROL);
		move(frameButton, slots.frameX(), slots.y(), OverlayChrome.FRAME);
		move(closeButton, slots.closeX(), slots.y(), OverlayChrome.CLOSE);
		address.setX(slots.addressX());
		address.setY(slots.addressY());
		address.setWidth(slots.addressW());
	}

	private void setChromeVisible(boolean visible) {
		backButton.visible = visible;
		forwardButton.visible = visible;
		reloadButton.visible = visible;
		layoutButton.visible = visible;
		controlButton.visible = visible;
		frameButton.visible = visible;
		closeButton.visible = visible;
		address.visible = visible;
		if (!visible && address.isFocused()) {
			address.setFocused(false);
		}
	}

	private boolean adjustOpacity(double mouseX, double mouseY) {
		if (IngameBrowserClient.config.chromeHidden()) {
			return false;
		}
		OverlayLayout.Rect slider = session.view().slider();
		if (slider == null || (!slidingOpacity && !slider.contains(mouseX, mouseY))) {
			return false;
		}
		IngameBrowserClient.config.setOpacity(OverlayOpacity.fromSlider(mouseX - slider.x(), slider.width()));
		return true;
	}

	private static int minWidth() {
		return IngameBrowserClient.config.chromeHidden() ? OverlayLayout.MIN_WIDTH : OverlayChrome.CHROME_MIN_WIDTH;
	}

	private static int minHeight() {
		return IngameBrowserClient.config.chromeHidden() ? OverlayLayout.MIN_HEIGHT : OverlayChrome.CHROME_MIN_HEIGHT;
	}

	private void syncAddress() {
		if (address == null || address.isFocused()) {
			return;
		}
		String url = session.displayedUrl();
		if (!url.equals(address.getValue())) {
			address.setValue(url);
			address.moveCursorToStart();
		}
	}

	private void submitAddress() {
		String normalized = WebAddress.normalize(address.getValue());
		if (normalized == null) {
			return;
		}
		address.setValue(normalized);
		address.moveCursorToStart();
		address.setFocused(false);
		session.load(normalized);
		focusPage(true);
	}

	private void navigate(int direction) {
		MCEFBrowser page = session.browser();
		if (page == null) {
			return;
		}
		try {
			if (direction < 0 && page.canGoBack()) {
				page.goBack();
			} else if (direction > 0 && page.canGoForward()) {
				page.goForward();
			}
		} catch (Throwable t) {
			IngameBrowserClient.LOGGER.warn("Navigation failed", t);
		}
	}

	private void reload() {
		MCEFBrowser page = session.browser();
		if (page == null) {
			return;
		}
		try {
			page.reload();
		} catch (Throwable t) {
			IngameBrowserClient.LOGGER.warn("Reload failed", t);
		}
	}

	private void updateNavButtons() {
		boolean back = false;
		boolean forward = false;
		MCEFBrowser page = session.browser();
		if (page != null) {
			try {
				back = page.canGoBack();
				forward = page.canGoForward();
			} catch (Throwable ignored) {
				back = false;
				forward = false;
			}
		}
		backButton.active = back;
		forwardButton.active = forward;
		reloadButton.active = page != null;
	}

	private void refreshModeButtons() {
		if (layoutButton != null) {
			layoutButton.setMessage(layoutLabel());
		}
	}

	private Component layoutLabel() {
		return Component.translatable(session.mode() == ControlRouter.Mode.LAYOUT ? "ingame-browser.layout_on" : "ingame-browser.layout");
	}

	private void focusPage(boolean focused) {
		MCEFBrowser page = session.browser();
		boolean want = page != null && focused && session.mode() == ControlRouter.Mode.INTERACT && (address == null || !address.isFocused());
		if (want == pageFocused) {
			return;
		}
		pageFocused = want;
		if (page != null) {
			page.setFocus(want);
		}
	}

	private static void move(Button button, int x, int y, int width) {
		button.setX(x);
		button.setY(y);
		button.setWidth(width);
	}

	private static boolean isEnter(int key) {
		return key == McefKeyCodes.ENTER || key == McefKeyCodes.KP_ENTER;
	}
}
