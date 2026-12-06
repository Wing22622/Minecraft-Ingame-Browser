package dev.ingamebrowser.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ingamebrowser.BindingMatch;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Reads the key the player assigned, including a rebound one.
 * {@code KeyMapping.click} does not run while a screen is open, and its static map keeps only
 * one binding per physical key, so polling the live field is what makes close, layout, and the
 * game/page switch follow Controls after the overlay has focus.
 */
public final class LiveKeys {
	private LiveKeys() {
	}

	public static boolean isDown(KeyMapping mapping) {
		InputConstants.Key bound = bound(mapping);
		if (bound == null || bound.getValue() < 0) {
			return false;
		}
		long window = Minecraft.getInstance().getWindow().getWindow();
		if (window == 0L) {
			return false;
		}
		return switch (bound.getType()) {
			case KEYSYM -> GLFW.glfwGetKey(window, bound.getValue()) == GLFW.GLFW_PRESS;
			case MOUSE -> GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
			case SCANCODE -> scancodeDown(window, bound.getValue());
		};
	}

	public static boolean matches(KeyMapping mapping, int keyCode, int scanCode, int mouseButton) {
		InputConstants.Key bound = bound(mapping);
		if (bound == null) {
			return false;
		}
		BindingMatch.Kind kind = switch (bound.getType()) {
			case KEYSYM -> BindingMatch.Kind.KEYSYM;
			case SCANCODE -> BindingMatch.Kind.SCANCODE;
			case MOUSE -> BindingMatch.Kind.MOUSE;
		};
		return BindingMatch.matches(kind, bound.getValue(), keyCode, scanCode, mouseButton);
	}

	public static boolean matchesAny(int keyCode, int scanCode, int mouseButton) {
		return matches(BrowserKeybinds.toggle, keyCode, scanCode, mouseButton)
			|| matches(BrowserKeybinds.layout, keyCode, scanCode, mouseButton)
			|| matches(BrowserKeybinds.control, keyCode, scanCode, mouseButton);
	}

	private static boolean scancodeDown(long window, int scancode) {
		for (int code = GLFW.GLFW_KEY_SPACE; code <= GLFW.GLFW_KEY_LAST; code++) {
			if (GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS && GLFW.glfwGetKeyScancode(code) == scancode) {
				return true;
			}
		}
		return false;
	}

	private static InputConstants.Key bound(KeyMapping mapping) {
		return mapping == null ? null : mapping.key;
	}
}
