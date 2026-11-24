package dev.ingamebrowser;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Turns whatever the player typed in the address bar into an https URL or a web search.
 */
public final class WebAddress {
	public static final String DEFAULT_URL = "https://www.google.com";

	private WebAddress() {
	}

	/**
	 * @return an http(s) URL to load, or {@code null} when the field is empty
	 */
	public static String normalize(String raw) {
		if (raw == null) {
			return null;
		}
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) {
			return null;
		}
		if (hasWhitespace(trimmed)) {
			return search(trimmed);
		}

		String lower = trimmed.toLowerCase(Locale.ROOT);
		if (lower.startsWith("https://") || lower.startsWith("http://")) {
			return trimmed;
		}
		// Don't hand the embedded browser file:, javascript:, or other schemes from the address bar.
		if (lower.contains(":")) {
			return search(trimmed);
		}
		if (isLocalHost(lower) || looksLikeHost(trimmed)) {
			return "https://" + trimmed;
		}
		return search(trimmed);
	}

	private static boolean hasWhitespace(String value) {
		for (int i = 0; i < value.length(); i++) {
			if (Character.isWhitespace(value.charAt(i))) {
				return true;
			}
		}
		return false;
	}

	private static boolean isLocalHost(String lower) {
		return lower.equals("localhost") || lower.startsWith("localhost:") || lower.startsWith("localhost/");
	}

	private static boolean looksLikeHost(String value) {
		int slash = value.indexOf('/');
		String host = slash >= 0 ? value.substring(0, slash) : value;
		int colon = host.indexOf(':');
		if (colon >= 0) {
			host = host.substring(0, colon);
		}
		return host.contains(".") && !host.startsWith(".") && !host.endsWith(".");
	}

	private static String search(String query) {
		return "https://www.google.com/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
	}
}
