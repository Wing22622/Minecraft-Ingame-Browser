package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayLayoutTest {
	@Test
	void defaultsStayInsideTheScreen() {
		OverlayLayout.Rect large = OverlayLayout.defaults().place(1920, 1080);
		assertTrue(large.x() >= 0 && large.y() >= 0);
		assertTrue(large.right() <= 1920 && large.bottom() <= 1080);
		assertTrue(large.width() >= OverlayLayout.MIN_WIDTH);
		assertTrue(large.height() >= OverlayLayout.MIN_HEIGHT);

		OverlayLayout.Rect small = OverlayLayout.defaults().place(320, 240);
		assertTrue(small.right() <= 320 && small.bottom() <= 240);
		assertTrue(small.width() >= OverlayLayout.MIN_WIDTH);
		assertTrue(small.height() >= OverlayLayout.MIN_HEIGHT);
	}

	@Test
	void minimumWindowIsSmallEnoughForACorner() {
		OverlayLayout layout = OverlayLayout.defaults();
		layout.resizeFromTopLeft(10, 10, 1920, 1080);
		OverlayLayout.Rect corner = layout.place(1920, 1080);
		assertEquals(OverlayLayout.MIN_WIDTH, corner.width());
		assertEquals(OverlayLayout.MIN_HEIGHT, corner.height());
		assertTrue(corner.width() < 320);
		assertTrue(corner.height() < 176);
		assertTrue(corner.right() <= 1920 && corner.bottom() <= 1080);
	}

	@Test
	void moveAndResizeClampToTheScreen() {
		OverlayLayout layout = OverlayLayout.defaults();
		layout.moveTopLeft(-40, -20, 1000, 800);
		OverlayLayout.Rect pinned = layout.place(1000, 800);
		assertEquals(0, pinned.x());
		assertEquals(0, pinned.y());

		layout.moveTopLeft(100, 80, 1000, 800);
		layout.resizeFromTopLeft(10, 10, 1000, 800);
		OverlayLayout.Rect min = layout.place(1000, 800);
		assertEquals(100, min.x());
		assertEquals(80, min.y());
		assertEquals(OverlayLayout.MIN_WIDTH, min.width());
		assertEquals(OverlayLayout.MIN_HEIGHT, min.height());

		layout.resizeFromTopLeft(5000, 5000, 1000, 800);
		OverlayLayout.Rect max = layout.place(1000, 800);
		assertEquals(0, max.x());
		assertEquals(0, max.y());
		assertEquals(1000, max.width());
		assertEquals(800, max.height());
	}

	@Test
	void repeatedPlacementDoesNotDrift() {
		OverlayLayout layout = new OverlayLayout(0.08, 0.07, 0.84, 0.86);
		OverlayLayout.Rect first = layout.place(1920, 1080);
		layout.moveTopLeft(first.x(), first.y(), 1920, 1080);
		layout.resizeFromTopLeft(first.width(), first.height(), 1920, 1080);
		assertEquals(first, layout.place(1920, 1080));
	}
}
