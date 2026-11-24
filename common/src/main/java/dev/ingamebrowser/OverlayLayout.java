package dev.ingamebrowser;

/**
 * Window rectangle as fractions of the GUI screen, so a saved layout survives a resolution change.
 * Pixel placement is clamped on every read.
 */
public final class OverlayLayout {
	/** Smallest page-only window. The framed window uses a larger floor so the buttons still fit. */
	public static final int MIN_WIDTH = 160;
	public static final int MIN_HEIGHT = 96;

	private double x;
	private double y;
	private double width;
	private double height;

	public OverlayLayout(double x, double y, double width, double height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	public static OverlayLayout defaults() {
		return new OverlayLayout(0.08, 0.07, 0.84, 0.86);
	}

	public double x() {
		return x;
	}

	public double y() {
		return y;
	}

	public double width() {
		return width;
	}

	public double height() {
		return height;
	}

	public Rect place(int screenWidth, int screenHeight) {
		return place(screenWidth, screenHeight, MIN_WIDTH, MIN_HEIGHT);
	}

	public Rect place(int screenWidth, int screenHeight, int minWidth, int minHeight) {
		int sw = Math.max(1, screenWidth);
		int sh = Math.max(1, screenHeight);
		int minW = Math.min(minWidth, sw);
		int minH = Math.min(minHeight, sh);
		int w = clamp(round(width * sw), minW, sw);
		int h = clamp(round(height * sh), minH, sh);
		int px = clamp(round(x * sw), 0, sw - w);
		int py = clamp(round(y * sh), 0, sh - h);
		return new Rect(px, py, w, h);
	}

	public void moveTopLeft(int newX, int newY, int screenWidth, int screenHeight) {
		moveTopLeft(newX, newY, screenWidth, screenHeight, MIN_WIDTH, MIN_HEIGHT);
	}

	public void moveTopLeft(int newX, int newY, int screenWidth, int screenHeight, int minWidth, int minHeight) {
		Rect current = place(screenWidth, screenHeight, minWidth, minHeight);
		commit(newX, newY, current.width(), current.height(), screenWidth, screenHeight, minWidth, minHeight);
	}

	public void resizeFromTopLeft(int newWidth, int newHeight, int screenWidth, int screenHeight) {
		resizeFromTopLeft(newWidth, newHeight, screenWidth, screenHeight, MIN_WIDTH, MIN_HEIGHT);
	}

	public void resizeFromTopLeft(int newWidth, int newHeight, int screenWidth, int screenHeight, int minWidth, int minHeight) {
		Rect current = place(screenWidth, screenHeight, minWidth, minHeight);
		commit(current.x(), current.y(), newWidth, newHeight, screenWidth, screenHeight, minWidth, minHeight);
	}

	private void commit(int px, int py, int w, int h, int screenWidth, int screenHeight, int minWidth, int minHeight) {
		int sw = Math.max(1, screenWidth);
		int sh = Math.max(1, screenHeight);
		int minW = Math.min(minWidth, sw);
		int minH = Math.min(minHeight, sh);
		w = clamp(w, minW, sw);
		h = clamp(h, minH, sh);
		px = clamp(px, 0, sw - w);
		py = clamp(py, 0, sh - h);
		this.x = px / (double) sw;
		this.y = py / (double) sh;
		this.width = w / (double) sw;
		this.height = h / (double) sh;
	}

	public static int clamp(int value, int min, int max) {
		if (max < min) {
			return min;
		}
		return Math.max(min, Math.min(max, value));
	}

	public static int round(double value) {
		return (int) Math.round(value);
	}

	public record Rect(int x, int y, int width, int height) {
		public int right() {
			return x + width;
		}

		public int bottom() {
			return y + height;
		}

		public boolean contains(double px, double py) {
			return px >= x && py >= y && px < right() && py < bottom();
		}
	}
}
