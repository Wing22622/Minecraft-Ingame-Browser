package dev.ingamebrowser;

import java.util.ArrayList;
import java.util.List;

/**
 * Rising edges for the three overlay bindings.
 *
 * <p>The client polls this even while the overlay screen is open. Minecraft only increments
 * {@code KeyMapping} click counts when no screen is open, so a rebound key could open the
 * overlay from the world and then do nothing once page control or layout had taken the keyboard.
 */
public final class HotkeyEdges {
	public enum Action {
		TOGGLE,
		LAYOUT,
		CONTROL
	}

	private boolean seen;
	private boolean toggle;
	private boolean layout;
	private boolean control;

	public List<Action> poll(boolean toggleDown, boolean layoutDown, boolean controlDown, boolean accept) {
		List<Action> fired = new ArrayList<>();
		if (seen && accept) {
			if (toggleDown && !toggle) {
				fired.add(Action.TOGGLE);
			}
			if (layoutDown && !layout) {
				fired.add(Action.LAYOUT);
			}
			if (controlDown && !control) {
				fired.add(Action.CONTROL);
			}
		}
		seen = true;
		toggle = toggleDown;
		layout = layoutDown;
		control = controlDown;
		return fired;
	}

	/**
	 * Records that these keys are already down without firing. A menu that handled the press
	 * calls this so the following tick does not treat the same hold as a new edge.
	 */
	public void note(boolean toggleDown, boolean layoutDown, boolean controlDown) {
		seen = true;
		toggle = toggleDown;
		layout = layoutDown;
		control = controlDown;
	}
}
