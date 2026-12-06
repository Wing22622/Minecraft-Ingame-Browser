package dev.ingamebrowser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HotkeyAndTabTest {
	private static final int F6 = 295;
	private static final int F7 = 296;
	private static final int F8 = 297;

	@Test
	void reboundKeysFireTheirOwnActionsAndToggleClosesOnTheNextPress() {
		HotkeyEdges edges = new HotkeyEdges();
		assertTrue(edges.poll(false, false, false, true).isEmpty());

		assertEquals(List.of(HotkeyEdges.Action.TOGGLE), edges.poll(true, false, false, true));
		assertTrue(edges.poll(true, false, false, true).isEmpty());
		assertTrue(edges.poll(false, false, false, true).isEmpty());
		assertEquals(List.of(HotkeyEdges.Action.TOGGLE), edges.poll(true, false, false, true));

		assertEquals(List.of(HotkeyEdges.Action.LAYOUT), edges.poll(false, true, false, true));
		edges.poll(false, false, false, true);
		assertEquals(List.of(HotkeyEdges.Action.CONTROL), edges.poll(false, false, true, true));
	}

	@Test
	void pressesAreIgnoredWhileAnotherScreenOwnsTheKeyboardButAreRemembered() {
		HotkeyEdges edges = new HotkeyEdges();
		edges.poll(false, false, false, true);
		assertTrue(edges.poll(true, true, true, false).isEmpty());
		assertTrue(edges.poll(true, true, true, true).isEmpty());
	}

	@Test
	void matchingUsesTheAssignedBindingRatherThanTheDefaultFKeys() {
		assertTrue(BindingMatch.matches(BindingMatch.Kind.KEYSYM, 66, 66, 0, -1));
		assertFalse(BindingMatch.matches(BindingMatch.Kind.KEYSYM, 66, F8, 0, -1));
		assertFalse(BindingMatch.matches(BindingMatch.Kind.KEYSYM, 66, F7, 0, -1));
		assertFalse(BindingMatch.matches(BindingMatch.Kind.KEYSYM, 66, F6, 0, -1));
		assertTrue(BindingMatch.matches(BindingMatch.Kind.SCANCODE, 48, 66, 48, -1));
		assertFalse(BindingMatch.matches(BindingMatch.Kind.SCANCODE, 48, 66, 0, -1));
		assertTrue(BindingMatch.matches(BindingMatch.Kind.MOUSE, 3, 66, 0, 3));
		assertFalse(BindingMatch.matches(BindingMatch.Kind.MOUSE, 3, 66, 0, -1));
		assertFalse(BindingMatch.matches(BindingMatch.Kind.KEYSYM, -1, -1, 0, -1));
	}

	@Test
	void tabsCanBeAddedSwitchedAndClosedButStayWithinTheCap(@TempDir Path dir) throws Exception {
		TabState tabs = TabState.single("youtube.com");
		assertEquals("https://youtube.com", tabs.activeUrl());
		assertTrue(tabs.addBlank());
		assertEquals(TabState.BLANK, tabs.activeUrl());
		tabs.select(0);
		assertEquals("https://youtube.com", tabs.activeUrl());
		assertFalse(tabs.close(5));
		assertTrue(tabs.close(1));
		assertEquals(1, tabs.size());
		assertFalse(tabs.close(0));

		for (int i = 0; i < TabState.MAX - 1; i++) {
			assertTrue(tabs.addBlank());
		}
		assertEquals(TabState.MAX, tabs.size());
		assertFalse(tabs.canAdd());
		assertFalse(tabs.addBlank());

		Path file = dir.resolve(BrowserConfig.FILE_NAME);
		BrowserConfig config = BrowserConfig.load(file);
		config.setLastUrl("https://youtube.com");
		config.setOpacity(0f);
		config.setChromeHidden(true);
		config.save();
		String merged = TabState.merge(Files.readString(file), tabs);
		Files.writeString(file, merged);

		BrowserConfig loaded = BrowserConfig.load(file);
		assertEquals("https://youtube.com", loaded.lastUrl());
		assertEquals(0f, loaded.opacity(), 0.0001f);
		assertTrue(loaded.chromeHidden());
		TabState restored = TabState.load(merged, "https://fallback.example");
		assertEquals(TabState.MAX, restored.size());
		assertEquals(tabs.active(), restored.active());
		assertEquals("https://youtube.com", restored.url(0));
		assertEquals(TabState.BLANK, restored.url(1));
	}

	@Test
	void missingTabsFallBackToTheLastUrlAndJavascriptIsNotKept() {
		TabState tabs = TabState.load("{\"lastUrl\":\"https://example.com\"}", "https://example.com");
		assertEquals(1, tabs.size());
		assertEquals("https://example.com", tabs.activeUrl());

		TabState rejected = TabState.load("{\"tabs\":[\"javascript:alert(1)\",\"about:blank\",\"file:///tmp/x\"]}", "https://example.com");
		assertEquals(TabState.BLANK, rejected.url(0));
		assertEquals(TabState.BLANK, rejected.url(1));
		assertEquals(TabState.BLANK, rejected.url(2));
	}

	@Test
	void tabClicksHitTheTabTheCloseBoxOrTheNewButton() {
		OverlayLayout.Rect content = new OverlayLayout.Rect(10, 40, 200, 100);
		OverlayLayout.Rect strip = TabBar.strip(content);
		assertNull(TabBar.hit(strip, 2, 0, 0));
		TabBar.Hit tab = TabBar.hit(strip, 2, strip.x() + 4, strip.y() + 4);
		assertEquals(TabBar.Part.TAB, tab.part());
		assertEquals(0, tab.index());
		OverlayLayout.Rect first = TabBar.tab(strip, 0, 2);
		TabBar.Hit close = TabBar.hit(strip, 2, first.right() - 2, first.y() + 2);
		assertEquals(TabBar.Part.CLOSE, close.part());
		assertEquals(0, close.index());
		OverlayLayout.Rect plus = TabBar.plus(strip);
		TabBar.Hit created = TabBar.hit(strip, 2, plus.x() + 2, plus.y() + 2);
		assertEquals(TabBar.Part.NEW, created.part());
		assertNull(TabBar.hit(null, 2, 0, 0));
	}
}
