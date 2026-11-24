package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageScaleTest {
	@Test
	void viewportUsesFramebufferPixelsNotGuiPixels() {
		assertEquals(400, PageScale.browserPixels(400, 960, 960));
		assertEquals(800, PageScale.browserPixels(400, 1920, 960));
		assertEquals(1200, PageScale.browserPixels(400, 1920, 640));
	}

	@Test
	void shrinkingTheGuiRectShrinksTheBrowser() {
		int large = PageScale.browserPixels(480, 1920, 960);
		int compact = PageScale.browserPixels(320, 1920, 960);
		assertTrue(compact < large);
		assertEquals(640, compact);
	}

	@Test
	void pointerMapsIntoTheHigherResolutionBuffer() {
		assertEquals(150, PageScale.toBrowser(75, 200, 400));
		assertEquals(10, PageScale.toBrowser(10, 100, 100));
		assertEquals(-20, PageScale.toBrowser(-10, 200, 400));
	}
}
