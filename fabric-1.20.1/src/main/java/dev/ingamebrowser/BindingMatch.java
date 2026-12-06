package dev.ingamebrowser;

/**
 * Compares a key event with the binding the player currently has, not the default F-key.
 * Scancode and mouse bindings are included. {@code KeyMapping.matches} ignores those when
 * the event also has a normal key code, which is why a rebound mouse or scancode key could
 * open from the world ({@code consumeClick}) and then fail inside the overlay screen.
 */
public final class BindingMatch {
	public enum Kind {
		KEYSYM,
		SCANCODE,
		MOUSE
	}

	private BindingMatch() {
	}

	public static boolean matches(Kind kind, int code, int keyCode, int scanCode, int mouseButton) {
		if (kind == null || code < 0) {
			return false;
		}
		return switch (kind) {
			case KEYSYM -> code == keyCode;
			case SCANCODE -> code == scanCode;
			case MOUSE -> mouseButton >= 0 && code == mouseButton;
		};
	}
}
