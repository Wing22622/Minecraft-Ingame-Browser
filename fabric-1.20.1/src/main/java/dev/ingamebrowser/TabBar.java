package dev.ingamebrowser;

/**
 * Tab strip geometry inside the overlay chrome. The strip sits where the page used to start;
 * the page is shifted down by {@link #HEIGHT}.
 */
public final class TabBar {
	public static final int HEIGHT = 16;
	public static final int PLUS = 18;
	public static final int CLOSE = 12;

	public enum Part {
		TAB,
		CLOSE,
		NEW
	}

	public record Hit(Part part, int index) {
	}

	private TabBar() {
	}

	public static OverlayLayout.Rect strip(OverlayLayout.Rect content) {
		return new OverlayLayout.Rect(content.x(), content.y(), content.width(), HEIGHT);
	}

	public static OverlayLayout.Rect plus(OverlayLayout.Rect strip) {
		return new OverlayLayout.Rect(strip.right() - PLUS, strip.y(), PLUS, strip.height());
	}

	public static OverlayLayout.Rect tab(OverlayLayout.Rect strip, int index, int count) {
		int usable = Math.max(1, strip.width() - PLUS);
		int width = Math.max(1, usable / Math.max(1, count));
		int x = strip.x() + index * width;
		int remaining = strip.x() + usable - x;
		if (index == count - 1) {
			width = Math.max(1, remaining);
		}
		return new OverlayLayout.Rect(x, strip.y(), width, strip.height());
	}

	public static OverlayLayout.Rect closeBox(OverlayLayout.Rect tab) {
		return new OverlayLayout.Rect(tab.right() - CLOSE, tab.y(), CLOSE, tab.height());
	}

	public static Hit hit(OverlayLayout.Rect strip, int count, double x, double y) {
		if (strip == null || count <= 0 || !strip.contains(x, y)) {
			return null;
		}
		if (plus(strip).contains(x, y)) {
			return new Hit(Part.NEW, -1);
		}
		for (int i = 0; i < count; i++) {
			OverlayLayout.Rect tab = tab(strip, i, count);
			if (!tab.contains(x, y)) {
				continue;
			}
			if (count > 1 && closeBox(tab).contains(x, y)) {
				return new Hit(Part.CLOSE, i);
			}
			return new Hit(Part.TAB, i);
		}
		return null;
	}
}
