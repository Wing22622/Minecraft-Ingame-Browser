package dev.ingamebrowser;

/**
 * Maps the overlay's GUI rectangle onto the browser framebuffer.
 * MCEF reports a device scale of 1, so the CEF viewport is in CSS pixels.
 * Sizing that viewport in GUI pixels makes Minecraft stretch every CSS pixel by the
 * GUI scale, which is why the page looks huge next to normal Minecraft chrome.
 * The viewport instead uses the framebuffer pixels the GUI rectangle actually covers.
 */
public final class PageScale {
	public static final int MAX_BROWSER_PIXELS = 8192;

	private PageScale() {
	}

	public static int browserPixels(int guiSpan, int framebufferSize, int guiScreenSize) {
		if (guiSpan <= 0) {
			return 1;
		}
		if (framebufferSize <= 0 || guiScreenSize <= 0) {
			return Math.min(MAX_BROWSER_PIXELS, guiSpan);
		}
		long pixels = Math.round(guiSpan * (framebufferSize / (double) guiScreenSize));
		if (pixels < 1) {
			return 1;
		}
		if (pixels > MAX_BROWSER_PIXELS) {
			return MAX_BROWSER_PIXELS;
		}
		return (int) pixels;
	}

	/**
	 * Converts a position inside the GUI content box into a browser pixel.
	 * Values outside the box stay outside so the browser can see the pointer leave.
	 */
	public static int toBrowser(double localGui, int guiSpan, int browserSpan) {
		if (guiSpan <= 0 || browserSpan <= 0) {
			return 0;
		}
		return (int) Math.floor(localGui * browserSpan / (double) guiSpan);
	}
}
