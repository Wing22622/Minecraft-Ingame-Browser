package dev.ingamebrowser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayOpacityTest {
	@Test
	void zeroIsFullyTransparentAndOneKeepsTheColor() {
		assertEquals(0x00112233, OverlayOpacity.apply(0xFF112233, 0.0F));
		assertEquals(0xFF112233, OverlayOpacity.apply(0xFF112233, 1.0F));
		assertEquals(0x80112233, OverlayOpacity.apply(0xFF112233, 0.5F));
		assertEquals(0.0F, OverlayOpacity.clamp(-2));
		assertEquals(1.0F, OverlayOpacity.clamp(4));
		assertEquals(0.0F, OverlayOpacity.fromSlider(0, 100));
		assertEquals(1.0F, OverlayOpacity.fromSlider(100, 100));
	}

	@Test
	void opacityZeroAndHiddenChromePersist(@TempDir Path dir) throws Exception {
		Path file = dir.resolve(BrowserConfig.FILE_NAME);
		BrowserConfig config = BrowserConfig.load(file);
		assertEquals(1.0F, config.opacity());
		assertFalse(config.chromeHidden());
		config.setOpacity(0.0F);
		config.setChromeHidden(true);
		config.save();
		BrowserConfig loaded = BrowserConfig.load(file);
		assertEquals(0.0F, loaded.opacity());
		assertTrue(loaded.chromeHidden());
		assertEquals(0x00000000, OverlayOpacity.apply(0xFF000000, loaded.opacity()));
	}
}
