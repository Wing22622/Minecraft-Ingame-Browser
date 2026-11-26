package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class McefKeyCodesTest {
	@Test
	void windowsKeepsGlfwKeysSoMapScanCodeGlfwCanSeeThem() {
		McefKeyCodes.Host host = McefKeyCodes.Host.WINDOWS;
		assertEquals(McefKeyCodes.BACKSPACE, McefKeyCodes.cefKey(McefKeyCodes.BACKSPACE, host));
		assertEquals(McefKeyCodes.ENTER, McefKeyCodes.cefKey(McefKeyCodes.ENTER, host));
		assertEquals(McefKeyCodes.DELETE, McefKeyCodes.cefKey(McefKeyCodes.DELETE, host));
		assertEquals(McefKeyCodes.LEFT, McefKeyCodes.cefKey(McefKeyCodes.LEFT, host));
		assertEquals(McefKeyCodes.RIGHT, McefKeyCodes.cefKey(McefKeyCodes.RIGHT, host));
		assertEquals(McefKeyCodes.UP, McefKeyCodes.cefKey(McefKeyCodes.UP, host));
		assertEquals(McefKeyCodes.DOWN, McefKeyCodes.cefKey(McefKeyCodes.DOWN, host));
		assertEquals(McefKeyCodes.HOME, McefKeyCodes.cefKey(McefKeyCodes.HOME, host));
		assertEquals(McefKeyCodes.END, McefKeyCodes.cefKey(McefKeyCodes.END, host));
		assertEquals(McefKeyCodes.PAGE_UP, McefKeyCodes.cefKey(McefKeyCodes.PAGE_UP, host));
		assertEquals(McefKeyCodes.PAGE_DOWN, McefKeyCodes.cefKey(McefKeyCodes.PAGE_DOWN, host));
		assertEquals(McefKeyCodes.INSERT, McefKeyCodes.cefKey(McefKeyCodes.INSERT, host));
		assertEquals(McefKeyCodes.TAB, McefKeyCodes.cefKey(McefKeyCodes.TAB, host));
		assertEquals(65, McefKeyCodes.cefKey(65, host));
	}

	@Test
	void linuxSendsXKeysymsForKeysMcefDoesNotSpecialCase() {
		McefKeyCodes.Host host = McefKeyCodes.Host.LINUX;
		assertEquals(McefKeyCodes.BACKSPACE, McefKeyCodes.cefKey(McefKeyCodes.BACKSPACE, host));
		assertEquals(McefKeyCodes.ENTER, McefKeyCodes.cefKey(McefKeyCodes.ENTER, host));
		assertEquals(McefKeyCodes.DELETE, McefKeyCodes.cefKey(McefKeyCodes.DELETE, host));
		assertEquals(McefKeyCodes.LEFT, McefKeyCodes.cefKey(McefKeyCodes.LEFT, host));
		assertEquals(McefKeyCodes.UP, McefKeyCodes.cefKey(McefKeyCodes.UP, host));
		assertEquals(McefKeyCodes.TAB, McefKeyCodes.cefKey(McefKeyCodes.TAB, host));
		assertEquals(McefKeyCodes.XK_HOME, McefKeyCodes.cefKey(McefKeyCodes.HOME, host));
		assertEquals(McefKeyCodes.XK_END, McefKeyCodes.cefKey(McefKeyCodes.END, host));
		assertEquals(McefKeyCodes.XK_PAGE_UP, McefKeyCodes.cefKey(McefKeyCodes.PAGE_UP, host));
		assertEquals(McefKeyCodes.XK_PAGE_DOWN, McefKeyCodes.cefKey(McefKeyCodes.PAGE_DOWN, host));
		assertEquals(McefKeyCodes.XK_INSERT, McefKeyCodes.cefKey(McefKeyCodes.INSERT, host));
	}

	@Test
	void macKeepsGlfwCodesBecauseTheFallbackOnlyMapsPrintableCharacters() {
		McefKeyCodes.Host host = McefKeyCodes.Host.MAC;
		assertEquals(McefKeyCodes.BACKSPACE, McefKeyCodes.cefKey(McefKeyCodes.BACKSPACE, host));
		assertEquals(McefKeyCodes.HOME, McefKeyCodes.cefKey(McefKeyCodes.HOME, host));
		assertEquals(McefKeyCodes.INSERT, McefKeyCodes.cefKey(McefKeyCodes.INSERT, host));
	}

	@Test
	void numpadEnterIsSentAsEnterOnEveryHost() {
		assertEquals(McefKeyCodes.ENTER, McefKeyCodes.cefKey(McefKeyCodes.KP_ENTER, McefKeyCodes.Host.WINDOWS));
		assertEquals(McefKeyCodes.ENTER, McefKeyCodes.cefKey(McefKeyCodes.KP_ENTER, McefKeyCodes.Host.LINUX));
		assertEquals(McefKeyCodes.ENTER, McefKeyCodes.cefKey(McefKeyCodes.KP_ENTER, McefKeyCodes.Host.MAC));
	}

	@Test
	void osNamesMapOntoTheThreeNativePaths() {
		assertEquals(McefKeyCodes.Host.WINDOWS, McefKeyCodes.detect("Windows 11"));
		assertEquals(McefKeyCodes.Host.MAC, McefKeyCodes.detect("Mac OS X"));
		assertEquals(McefKeyCodes.Host.LINUX, McefKeyCodes.detect("Linux"));
	}
}
