package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageKeysTest {
	@Test
	void editingKeysHaveTheCharactersChromiumApplies() {
		assertEquals(8, PageKeys.editingCharacter(PageKeys.BACKSPACE));
		assertEquals(127, PageKeys.editingCharacter(PageKeys.DELETE));
		assertEquals(13, PageKeys.editingCharacter(PageKeys.RETURN));
		assertEquals(13, PageKeys.editingCharacter(PageKeys.KP_ENTER));
		assertEquals(9, PageKeys.editingCharacter(PageKeys.TAB));
		assertNull(PageKeys.editingCharacter(PageKeys.LEFT));
		assertNull(PageKeys.editingCharacter(PageKeys.A));
	}

	@Test
	void arrowsHomeAndEndAreNavigationKeys() {
		assertTrue(PageKeys.isNavigation(PageKeys.LEFT));
		assertTrue(PageKeys.isNavigation(PageKeys.RIGHT));
		assertTrue(PageKeys.isNavigation(PageKeys.UP));
		assertTrue(PageKeys.isNavigation(PageKeys.DOWN));
		assertTrue(PageKeys.isNavigation(PageKeys.HOME));
		assertTrue(PageKeys.isNavigation(PageKeys.END));
	}

	@Test
	void windowsScanCodesMatchTheSet1TableJcefPassesToMapVirtualKey() {
		assertEquals(0x0E, PageKeys.windowsScanCode(PageKeys.BACKSPACE));
		assertEquals(0x1C, PageKeys.windowsScanCode(PageKeys.RETURN));
		assertEquals(0x0F, PageKeys.windowsScanCode(PageKeys.TAB));
		assertEquals(0x4B, PageKeys.windowsScanCode(PageKeys.LEFT));
		assertEquals(0x4D, PageKeys.windowsScanCode(PageKeys.RIGHT));
		assertEquals(0x48, PageKeys.windowsScanCode(PageKeys.UP));
		assertEquals(0x50, PageKeys.windowsScanCode(PageKeys.DOWN));
		assertEquals(0x53, PageKeys.windowsScanCode(PageKeys.DELETE));
		assertEquals(0x1E, PageKeys.windowsScanCode(PageKeys.A));
	}

	@Test
	void controlShortcutsUseTheStandardControlCharacters() {
		assertEquals(1, PageKeys.controlCharacter(PageKeys.A));
		assertEquals(3, PageKeys.controlCharacter(PageKeys.C));
		assertEquals(22, PageKeys.controlCharacter(PageKeys.V));
		assertEquals(24, PageKeys.controlCharacter(PageKeys.X));
		assertEquals(65, PageKeys.awtModifiers(1));
		assertEquals(130, PageKeys.awtModifiers(192));
	}
}
