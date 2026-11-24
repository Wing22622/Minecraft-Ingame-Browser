package dev.ingamebrowser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code config/ingame-browser.json}. Layout numbers are fractions of the GUI screen.
 */
public final class BrowserConfig {
	public static final String FILE_NAME = "ingame-browser.json";

	private final Path file;
	private String lastUrl;
	private final OverlayLayout layout;
	private float opacity;
	private boolean chromeHidden;

	private BrowserConfig(Path file, String lastUrl, OverlayLayout layout, float opacity, boolean chromeHidden) {
		this.file = file;
		this.lastUrl = lastUrl;
		this.layout = layout;
		this.opacity = opacity;
		this.chromeHidden = chromeHidden;
	}

	public static BrowserConfig load(Path file) {
		OverlayLayout defaults = OverlayLayout.defaults();
		if (file == null || !Files.isRegularFile(file)) {
			return new BrowserConfig(file, WebAddress.DEFAULT_URL, defaults, OverlayOpacity.DEFAULT, false);
		}
		try {
			String json = Files.readString(file, StandardCharsets.UTF_8);
			String url = unescape(stringField(json, "lastUrl"));
			if (url == null || url.isBlank()) {
				url = WebAddress.DEFAULT_URL;
			}
			OverlayLayout layout = new OverlayLayout(
				fraction(numberField(json, "x"), defaults.x(), true),
				fraction(numberField(json, "y"), defaults.y(), true),
				fraction(numberField(json, "width"), defaults.width(), false),
				fraction(numberField(json, "height"), defaults.height(), false)
			);
			return new BrowserConfig(file, url, layout, opacityField(json), booleanField(json, "chromeHidden", false));
		} catch (Exception ignored) {
			return new BrowserConfig(file, WebAddress.DEFAULT_URL, OverlayLayout.defaults(), OverlayOpacity.DEFAULT, false);
		}
	}

	public Path file() {
		return file;
	}

	public String lastUrl() {
		return lastUrl;
	}

	public void setLastUrl(String lastUrl) {
		this.lastUrl = lastUrl == null || lastUrl.isBlank() ? WebAddress.DEFAULT_URL : lastUrl;
	}

	public String initialUrl() {
		String normalized = WebAddress.normalize(lastUrl);
		return normalized == null ? WebAddress.DEFAULT_URL : normalized;
	}

	public OverlayLayout layout() {
		return layout;
	}

	public float opacity() {
		return opacity;
	}

	public void setOpacity(float opacity) {
		this.opacity = OverlayOpacity.clamp(opacity);
	}

	public boolean chromeHidden() {
		return chromeHidden;
	}

	public void setChromeHidden(boolean chromeHidden) {
		this.chromeHidden = chromeHidden;
	}

	public void save() throws IOException {
		if (file == null) {
			return;
		}
		Path parent = file.getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		String json = """
			{
			  "lastUrl": %s,
			  "x": %s,
			  "y": %s,
			  "width": %s,
			  "height": %s,
			  "opacity": %s,
			  "chromeHidden": %s
			}
			""".formatted(
			quote(lastUrl),
			Double.toString(layout.x()),
			Double.toString(layout.y()),
			Double.toString(layout.width()),
			Double.toString(layout.height()),
			Float.toString(opacity),
			Boolean.toString(chromeHidden)
		);
		Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
		Files.writeString(tmp, json, StandardCharsets.UTF_8);
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException ex) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static double fraction(Double value, double fallback, boolean allowZero) {
		if (value == null || !Double.isFinite(value) || value < 0.0 || value > 1.0) {
			return fallback;
		}
		if (!allowZero && value == 0.0) {
			return fallback;
		}
		return value;
	}

	private static float opacityField(String json) {
		Double value = numberField(json, "opacity");
		if (value == null) {
			return OverlayOpacity.DEFAULT;
		}
		return OverlayOpacity.clamp(value);
	}

	private static boolean booleanField(String json, String key, boolean fallback) {
		Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(true|false)").matcher(json);
		if (!matcher.find()) {
			return fallback;
		}
		return Boolean.parseBoolean(matcher.group(1));
	}

	private static Double numberField(String json, String key) {
		Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?(?:[eE][-+]?[0-9]+)?)").matcher(json);
		if (!matcher.find()) {
			return null;
		}
		return Double.parseDouble(matcher.group(1));
	}

	private static String stringField(String json, String key) {
		Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
		if (!matcher.find()) {
			return null;
		}
		return matcher.group(1);
	}

	private static String unescape(String value) {
		if (value == null) {
			return null;
		}
		StringBuilder out = new StringBuilder(value.length());
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			if (c != '\\' || i + 1 >= value.length()) {
				out.append(c);
				continue;
			}
			char next = value.charAt(++i);
			switch (next) {
				case '\\' -> out.append('\\');
				case '"' -> out.append('"');
				case 'n' -> out.append('\n');
				case 'r' -> out.append('\r');
				case 't' -> out.append('\t');
				case 'u' -> {
					if (i + 4 >= value.length()) {
						out.append('u');
						break;
					}
					String hex = value.substring(i + 1, i + 5);
					out.append((char) Integer.parseInt(hex, 16));
					i += 4;
				}
				default -> out.append(next);
			}
		}
		return out.toString();
	}

	private static String quote(String value) {
		StringBuilder out = new StringBuilder(value.length() + 2);
		out.append('"');
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '\\' -> out.append("\\\\");
				case '"' -> out.append("\\\"");
				case '\n' -> out.append("\\n");
				case '\r' -> out.append("\\r");
				case '\t' -> out.append("\\t");
				default -> {
					if (c < 0x20) {
						out.append(String.format("\\u%04x", (int) c));
					} else {
						out.append(c);
					}
				}
			}
		}
		out.append('"');
		return out.toString();
	}
}
