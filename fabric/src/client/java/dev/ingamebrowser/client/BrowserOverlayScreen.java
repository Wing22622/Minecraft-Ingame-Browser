package dev.ingamebrowser.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ingamebrowser.ControlRouter;
import dev.ingamebrowser.OverlayChrome;
import dev.ingamebrowser.OverlayLayout;
import dev.ingamebrowser.OverlayOpacity;
import dev.ingamebrowser.WebAddress;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.cef.browser.CefBrowser;

/**
 * Captures the mouse and keyboard while the player is controlling the page or the window frame.
 * Game mode does not open this screen, so look and movement stay with Minecraft.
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
		address.moveCursorToStart(false);
		addRenderableWidget(address);
		positionControls();
		clearFocus();
		address.setFocused(false);
	}

	@Override
	public void tick() {
		super.tick();
		pulse();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		pulse();
		session.render(graphics, false);
		OverlayChrome.View view = session.view();
		if (session.mode() == ControlRouter.Mode.INTERACT && session.browser() != null && view.content().contains(mouseX, mouseY)) {
			graphics.requestCursor(session.browser().getCursorType());
		}
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		trackingBrowser = false;
		pulse();
		OverlayChrome.View view = session.view();
		if (adjustOpacity(event.x(), event.y())) {
			slidingOpacity = true;
			return true;
		}
		if (session.mode() == ControlRouter.Mode.LAYOUT && view.window().contains(event.x(), event.y())) {
			if (view.grip().contains(event.x(), event.y())) {
				resizing = true;
				return true;
			}
			if (super.mouseClicked(event, doubled)) {
				return true;
			}
			dragging = true;
			dragOffsetX = (int) event.x() - view.window().x();
			dragOffsetY = (int) event.y() - view.window().y();
			return true;
		}
		if (super.mouseClicked(event, doubled)) {
			if (address.isFocused()) {
				focusPage(false);
			}
			return true;
		}
		if (session.mode() == ControlRouter.Mode.INTERACT && session.browser() != null && view.content().contains(event.x(), event.y())) {
			address.setFocused(false);
			focusPage(true);
			session.browser().onMouseClicked(toBrowser(event), doubled);
			trackingBrowser = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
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
		boolean handled = super.mouseReleased(event);
		if (tracked && session.browser() != null && session.mode() == ControlRouter.Mode.INTERACT) {
			session.browser().onMouseReleased(toBrowser(event));
			return true;
		}
		return handled;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (slidingOpacity) {
			adjustOpacity(event.x(), event.y());
			return true;
		}
		if (dragging) {
			IngameBrowserClient.config.layout().moveTopLeft((int) event.x() - dragOffsetX, (int) event.y() - dragOffsetY, this.width, this.height, minWidth(), minHeight());
			layoutDirty = true;
			pulse();
			return true;
		}
		if (resizing) {
			OverlayChrome.View view = session.view();
			IngameBrowserClient.config.layout().resizeFromTopLeft((int) event.x() - view.window().x(), (int) event.y() - view.window().y(), this.width, this.height, minWidth(), minHeight());
			layoutDirty = true;
			pulse();
			return true;
		}
		if (trackingBrowser && session.browser() != null && session.mode() == ControlRouter.Mode.INTERACT) {
			session.browser().onMouseMoved(session.browserX(event.x()), session.browserY(event.y()));
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		OverlayChrome.View view = session.view();
		if (session.mode() != ControlRouter.Mode.INTERACT || session.browser() == null || !view.content().contains(mouseX, mouseY)) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		double amount = scrollY != 0.0 ? scrollY : scrollX;
		session.browser().onMouseScrolled(session.browserX(mouseX), session.browserY(mouseY), amount);
		return true;
	}

	@Override
	public void mouseMoved(double x, double y) {
		if (session.mode() == ControlRouter.Mode.INTERACT && session.browser() != null && !trackingBrowser) {
			session.browser().onMouseMoved(session.browserX(x), session.browserY(y));
		}
		super.mouseMoved(x, y);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (isToggle(event)) {
			session.toggleVisible();
			session.afterHotkey(minecraft);
			return true;
		}
		if (isControl(event)) {
			session.toggleControl();
			session.afterHotkey(minecraft);
			return true;
		}
		if (isLayoutKey(event)) {
			session.toggleLayout();
			refreshModeButtons();
			return true;
		}
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToAddress(session.mode(), addressFocused)) {
			if (isEnter(event)) {
				submitAddress();
				return true;
			}
			if (event.isEscape()) {
				address.setFocused(false);
				focusPage(true);
				return true;
			}
			return super.keyPressed(event);
		}
		if (session.mode() == ControlRouter.Mode.LAYOUT && event.isEscape()) {
			session.toggleLayout();
			refreshModeButtons();
			return true;
		}
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused) && session.browser() != null) {
			PageKeyForwarder.press(session.browser(), event);
			return true;
		}
		return false;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (isToggle(event) || isControl(event) || isLayoutKey(event)) {
			return true;
		}
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToAddress(session.mode(), addressFocused)) {
			return super.keyReleased(event);
		}
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused) && session.browser() != null) {
			PageKeyForwarder.release(session.browser(), event);
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToAddress(session.mode(), addressFocused)) {
			return super.charTyped(event);
		}
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused) && session.browser() != null) {
			session.browser().onCharTyped(event);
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
		updateTextInput();
	}

	private void updateTextInput() {
		if (minecraft == null) {
			return;
		}
		boolean addressFocused = address != null && address.isFocused();
		if (ControlRouter.forwardsTypingToPage(session.mode(), addressFocused)) {
			// SDL only delivers characters and IME commits after text input is started.
			// EditBox does this for itself; the page is not a Minecraft text field, so the screen owns it.
			minecraft.onTextInputFocusChange(this, true);
			OverlayChrome.View view = session.view();
			var content = view.content();
			minecraft.textInputManager().setTextInputArea(content.x(), content.y(), content.right(), content.bottom());
			focusPage(true);
		} else if (!addressFocused) {
			minecraft.textInputManager().stopTextInput(this);
			focusPage(false);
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
			// setValue jumps to the end, which scrolls "https:" off a short field and leaves "//www...".
			address.moveCursorToStart(false);
		}
	}

	private void submitAddress() {
		String normalized = WebAddress.normalize(address.getValue());
		if (normalized == null) {
			return;
		}
		address.setValue(normalized);
		address.moveCursorToStart(false);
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
			CefBrowser cef = page.getCefBrowser();
			if (direction < 0 && cef.canGoBack()) {
				cef.goBack();
			} else if (direction > 0 && cef.canGoForward()) {
				cef.goForward();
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
			page.getCefBrowser().reload();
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
				CefBrowser cef = page.getCefBrowser();
				back = cef.canGoBack();
				forward = cef.canGoForward();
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
		if (page != null && !want && session.mode() == ControlRouter.Mode.INTERACT) {
			page.setFocus(false);
		} else if (want) {
			page.setFocus(true);
		}
	}

	private MouseButtonEvent toBrowser(MouseButtonEvent event) {
		return new MouseButtonEvent(session.browserX(event.x()), session.browserY(event.y()), event.buttonInfo());
	}

	private static void move(Button button, int x, int y, int width) {
		button.setX(x);
		button.setY(y);
		button.setWidth(width);
	}

	private static boolean isToggle(KeyEvent event) {
		return BrowserKeybinds.toggle != null && BrowserKeybinds.toggle.matches(event);
	}

	private static boolean isLayoutKey(KeyEvent event) {
		return BrowserKeybinds.layout != null && BrowserKeybinds.layout.matches(event);
	}

	private static boolean isControl(KeyEvent event) {
		return BrowserKeybinds.control != null && BrowserKeybinds.control.matches(event);
	}

	private static boolean isEnter(KeyEvent event) {
		return event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER;
	}
}
