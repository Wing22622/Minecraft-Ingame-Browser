package dev.ingamebrowser;

/**
 * Which device the overlay currently owns. The client applies this; the rules stay free of Minecraft.
 */
public final class ControlRouter {
	public enum Mode {
		HIDDEN,
		GAME,
		INTERACT,
		LAYOUT
	}

	private ControlRouter() {
	}

	public static Mode toggleVisible(Mode mode) {
		return mode == Mode.HIDDEN ? Mode.GAME : Mode.HIDDEN;
	}

	public static Mode toggleControl(Mode mode) {
		return switch (mode) {
			case HIDDEN, GAME -> Mode.INTERACT;
			case INTERACT, LAYOUT -> Mode.GAME;
		};
	}

	public static Mode toggleLayout(Mode mode) {
		return mode == Mode.LAYOUT ? Mode.INTERACT : Mode.LAYOUT;
	}

	/**
	 * F7 restores a hidden frame and enters layout. When the frame is already visible it toggles layout as usual.
	 */
	public static LayoutPress onLayoutKey(Mode mode, boolean chromeHidden) {
		if (chromeHidden) {
			return new LayoutPress(mode == Mode.HIDDEN ? Mode.LAYOUT : Mode.LAYOUT, false);
		}
		return new LayoutPress(toggleLayout(mode), false);
	}

	public record LayoutPress(Mode mode, boolean chromeHidden) {
	}

	public static boolean capturesInput(Mode mode) {
		return mode == Mode.INTERACT || mode == Mode.LAYOUT;
	}

	public static boolean forwardsTypingToPage(Mode mode, boolean addressFocused) {
		return mode == Mode.INTERACT && !addressFocused;
	}

	public static boolean forwardsTypingToAddress(Mode mode, boolean addressFocused) {
		return (mode == Mode.INTERACT || mode == Mode.LAYOUT) && addressFocused;
	}
}
