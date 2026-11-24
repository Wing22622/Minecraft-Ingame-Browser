package dev.ingamebrowser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrowserConfigTest {
	@Test
	void missingFileUsesDefaultsAndDoesNotCreateIt(@TempDir Path dir) {
		Path file = dir.resolve(BrowserConfig.FILE_NAME);
		BrowserConfig config = BrowserConfig.load(file);

		assertFalse(Files.exists(file));
		assertEquals(WebAddress.DEFAULT_URL, config.initialUrl());
		OverlayLayout.Rect placed = config.layout().place(1920, 1080);
		assertTrue(placed.x() >= 0 && placed.y() >= 0);
		assertTrue(placed.right() <= 1920 && placed.bottom() <= 1080);
	}

	@Test
	void roundTripKeepsUrlAndWindow(@TempDir Path dir) throws Exception {
		Path file = dir.resolve(BrowserConfig.FILE_NAME);
		BrowserConfig config = BrowserConfig.load(file);
		config.setLastUrl("https://example.com/?q=\"hi\"&x=1\\2/路徑");
		config.layout().moveTopLeft(40, 50, 1000, 800);
		config.layout().resizeFromTopLeft(640, 420, 1000, 800);
		config.save();

		assertFalse(Files.exists(file.resolveSibling(BrowserConfig.FILE_NAME + ".tmp")));
		BrowserConfig loaded = BrowserConfig.load(file);
		assertEquals("https://example.com/?q=\"hi\"&x=1\\2/路徑", loaded.lastUrl());

		OverlayLayout.Rect original = config.layout().place(1000, 800);
		OverlayLayout.Rect restored = loaded.layout().place(1000, 800);
		assertEquals(original, restored);
		assertEquals(40, restored.x());
		assertEquals(50, restored.y());
		assertEquals(640, restored.width());
		assertEquals(420, restored.height());

		loaded.layout().moveTopLeft(0, 0, 1000, 800);
		loaded.save();
		OverlayLayout.Rect pinned = BrowserConfig.load(file).layout().place(1000, 800);
		assertEquals(0, pinned.x());
		assertEquals(0, pinned.y());
	}

	@Test
	void corruptFileFallsBackToDefaults(@TempDir Path dir) throws Exception {
		Path file = dir.resolve(BrowserConfig.FILE_NAME);
		Files.writeString(file, "{");
		BrowserConfig config = BrowserConfig.load(file);
		assertEquals(WebAddress.DEFAULT_URL, config.lastUrl());
		assertEquals(OverlayLayout.defaults().width(), config.layout().width());
	}
}
