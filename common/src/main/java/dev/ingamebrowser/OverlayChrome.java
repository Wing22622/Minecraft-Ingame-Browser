package dev.ingamebrowser;

/**
 * Chrome geometry shared by the interactive screen and the watch-only HUD.
 * The framed minimum stays wide enough for the buttons. The page-only minimum is smaller.
 */
public final class OverlayChrome {
	public static final int PAD = 4;
	public static final int CHROME = 36;
	public static final int BUTTON_H = 20;
	public static final int NAV = 30;
	public static final int RELOAD = 44;
	public static final int LAYOUT = 44;
	public static final int CONTROL = 44;
	public static final int FRAME = 22;
	public static final int CLOSE = 36;
	public static final int GAP = 2;
	public static final int CHROME_MIN_WIDTH = 320;
	public static final int CHROME_MIN_HEIGHT = 148;

	private OverlayChrome() {
	}

	public static View view(OverlayLayout layout, int guiWidth, int guiHeight, boolean chrome) {
		OverlayLayout.Rect window = layout.place(
			guiWidth,
			guiHeight,
			chrome ? CHROME_MIN_WIDTH : OverlayLayout.MIN_WIDTH,
			chrome ? CHROME_MIN_HEIGHT : OverlayLayout.MIN_HEIGHT
		);
		if (!chrome) {
			OverlayLayout.Rect page = new OverlayLayout.Rect(window.x(), window.y(), window.width(), window.height());
			return new View(window, page, grip(window), null, null);
		}
		return new View(window, content(window), grip(window), slots(window), slider(window));
	}

	public static OverlayLayout.Rect content(OverlayLayout.Rect window) {
		return new OverlayLayout.Rect(
			window.x() + PAD,
			window.y() + CHROME,
			Math.max(1, window.width() - PAD * 2),
			Math.max(1, window.height() - CHROME - PAD)
		);
	}

	public static OverlayLayout.Rect grip(OverlayLayout.Rect window) {
		return new OverlayLayout.Rect(window.right() - 16, window.bottom() - 16, 16, 16);
	}

	public static OverlayLayout.Rect slider(OverlayLayout.Rect window) {
		return new OverlayLayout.Rect(window.x() + PAD, window.y() + 24, Math.max(1, window.width() - PAD * 2), 8);
	}

	public static Slots slots(OverlayLayout.Rect window) {
		int y = window.y() + 2;
		int right = window.right() - PAD;
		int closeX = right - CLOSE;
		int frameX = closeX - GAP - FRAME;
		int controlX = frameX - GAP - CONTROL;
		int layoutX = controlX - GAP - LAYOUT;
		int reloadX = layoutX - GAP - RELOAD;
		int forwardX = reloadX - GAP - NAV;
		int backX = forwardX - GAP - NAV;
		int addressX = window.x() + PAD;
		int addressW = Math.max(32, backX - GAP - addressX);
		return new Slots(addressX, y, addressW, backX, forwardX, reloadX, layoutX, controlX, frameX, closeX, y);
	}

	public record View(
		OverlayLayout.Rect window,
		OverlayLayout.Rect content,
		OverlayLayout.Rect grip,
		Slots slots,
		OverlayLayout.Rect slider
	) {
	}

	public record Slots(
		int addressX,
		int addressY,
		int addressW,
		int backX,
		int forwardX,
		int reloadX,
		int layoutX,
		int controlX,
		int frameX,
		int closeX,
		int y
	) {
	}
}
