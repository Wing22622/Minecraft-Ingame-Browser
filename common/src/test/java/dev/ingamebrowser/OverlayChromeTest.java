package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayChromeTest {
	@Test
	void minimumWindowKeepsTheAddressAndButtonsInside() {
		OverlayLayout layout = new OverlayLayout(0, 0, 1, 1);
		layout.resizeFromTopLeft(OverlayChrome.CHROME_MIN_WIDTH, OverlayChrome.CHROME_MIN_HEIGHT, 1920, 1080, OverlayChrome.CHROME_MIN_WIDTH, OverlayChrome.CHROME_MIN_HEIGHT);
		OverlayChrome.View view = OverlayChrome.view(layout, 1920, 1080, true);
		OverlayChrome.Slots slots = view.slots();
		assertTrue(slots.addressW() >= 32);
		assertTrue(slots.addressX() >= view.window().x());
		assertTrue(slots.closeX() + OverlayChrome.CLOSE <= view.window().right());
		assertTrue(slots.backX() >= slots.addressX() + slots.addressW());
		assertTrue(view.content().width() > 0 && view.content().height() > 0);
		assertTrue(view.content().bottom() <= view.window().bottom());
	}
}
