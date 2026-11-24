package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlRouterTest {
	@Test
	void visibilityOpensInGameModeAndClosesAgain() {
		assertEquals(ControlRouter.Mode.GAME, ControlRouter.toggleVisible(ControlRouter.Mode.HIDDEN));
		assertEquals(ControlRouter.Mode.HIDDEN, ControlRouter.toggleVisible(ControlRouter.Mode.GAME));
		assertEquals(ControlRouter.Mode.HIDDEN, ControlRouter.toggleVisible(ControlRouter.Mode.INTERACT));
		assertFalse(ControlRouter.capturesInput(ControlRouter.Mode.GAME));
		assertFalse(ControlRouter.capturesInput(ControlRouter.Mode.HIDDEN));
	}

	@Test
	void controlKeySwitchesPageAndGameWithoutUsingLayout() {
		assertEquals(ControlRouter.Mode.INTERACT, ControlRouter.toggleControl(ControlRouter.Mode.GAME));
		assertEquals(ControlRouter.Mode.INTERACT, ControlRouter.toggleControl(ControlRouter.Mode.HIDDEN));
		assertEquals(ControlRouter.Mode.GAME, ControlRouter.toggleControl(ControlRouter.Mode.INTERACT));
		assertEquals(ControlRouter.Mode.GAME, ControlRouter.toggleControl(ControlRouter.Mode.LAYOUT));
		assertTrue(ControlRouter.capturesInput(ControlRouter.Mode.INTERACT));
		assertTrue(ControlRouter.capturesInput(ControlRouter.Mode.LAYOUT));
	}

	@Test
	void layoutKeyRestoresAHiddenFrame() {
		ControlRouter.LayoutPress restored = ControlRouter.onLayoutKey(ControlRouter.Mode.INTERACT, true);
		assertEquals(ControlRouter.Mode.LAYOUT, restored.mode());
		assertFalse(restored.chromeHidden());
		ControlRouter.LayoutPress fromGame = ControlRouter.onLayoutKey(ControlRouter.Mode.GAME, true);
		assertEquals(ControlRouter.Mode.LAYOUT, fromGame.mode());
		assertFalse(fromGame.chromeHidden());
		ControlRouter.LayoutPress toggle = ControlRouter.onLayoutKey(ControlRouter.Mode.LAYOUT, false);
		assertEquals(ControlRouter.Mode.INTERACT, toggle.mode());
		assertFalse(toggle.chromeHidden());
	}

	@Test
	void typingFollowsFocusOnlyWhileInteracting() {
		assertTrue(ControlRouter.forwardsTypingToPage(ControlRouter.Mode.INTERACT, false));
		assertFalse(ControlRouter.forwardsTypingToPage(ControlRouter.Mode.INTERACT, true));
		assertFalse(ControlRouter.forwardsTypingToPage(ControlRouter.Mode.GAME, false));
		assertFalse(ControlRouter.forwardsTypingToPage(ControlRouter.Mode.LAYOUT, false));
		assertTrue(ControlRouter.forwardsTypingToAddress(ControlRouter.Mode.INTERACT, true));
		assertTrue(ControlRouter.forwardsTypingToAddress(ControlRouter.Mode.LAYOUT, true));
		assertFalse(ControlRouter.forwardsTypingToAddress(ControlRouter.Mode.GAME, true));
		assertFalse(ControlRouter.forwardsTypingToAddress(ControlRouter.Mode.INTERACT, false));
	}
}
