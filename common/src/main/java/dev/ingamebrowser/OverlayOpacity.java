package dev.ingamebrowser;

/**
 * Opacity is 0 (fully transparent) through 1 (fully opaque). Only the overlay's own pixels use it.
 */
public final class OverlayOpacity {
	public static final float DEFAULT = 1.0F;
	/** The slider stays findable when the rest of the overlay is invisible. */
	public static final float SLIDER_FLOOR = 0.45F;

	private OverlayOpacity() {
	}

	public static float clamp(double value) {
		if (!Double.isFinite(value)) {
			return DEFAULT;
		}
		if (value < 0.0) {
			return 0.0F;
		}
		if (value > 1.0) {
			return 1.0F;
		}
		return (float) value;
	}

	public static int apply(int argb, float opacity) {
		int alpha = (argb >>> 24) & 0xFF;
		int scaled = Math.round(alpha * clamp(opacity));
		return (scaled << 24) | (argb & 0x00FFFFFF);
	}

	public static float fromSlider(double localX, int width) {
		if (width <= 0) {
			return 0.0F;
		}
		return clamp(localX / width);
	}
}
