package dev.ingamebrowser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pages open in one overlay. Each entry is the URL that tab was last told to load.
 * {@link #BLANK} is an empty tab, not a homepage.
 */
public final class TabState {
	public static final int MAX = 8;
	public static final String BLANK = "about:blank";

	private final List<String> urls = new ArrayList<>();
	private int active;

	private TabState() {
	}

	public static TabState single(String url) {
		TabState state = new TabState();
		state.urls.add(keep(url));
		return state;
	}

	public int size() {
		return urls.size();
	}

	public int active() {
		return active;
	}

	public String url(int index) {
		return urls.get(index);
	}

	public String activeUrl() {
		return urls.get(active);
	}

	public List<String> urls() {
		return Collections.unmodifiableList(urls);
	}

	public boolean canAdd() {
		return urls.size() < MAX;
	}

	public boolean addBlank() {
		if (!canAdd()) {
			return false;
		}
		urls.add(BLANK);
		active = urls.size() - 1;
		return true;
	}

	public void select(int index) {
		if (index >= 0 && index < urls.size()) {
			active = index;
		}
	}

	public boolean close(int index) {
		if (urls.size() <= 1 || index < 0 || index >= urls.size()) {
			return false;
		}
		urls.remove(index);
		if (active > index) {
			active--;
		}
		if (active >= urls.size()) {
			active = urls.size() - 1;
		}
		return true;
	}

	public void setActiveUrl(String url) {
		urls.set(active, keep(url));
	}

	public static TabState load(String json, String fallbackUrl) {
		TabState state = new TabState();
		if (json != null) {
			Matcher matcher = Pattern.compile("\"tabs\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL).matcher(json);
			if (matcher.find()) {
				Matcher item = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"").matcher(matcher.group(1));
				while (item.find() && state.urls.size() < MAX) {
					state.urls.add(keep(unescape(item.group(1))));
				}
			}
			Matcher activeMatcher = Pattern.compile("\"activeTab\"\\s*:\\s*(-?\\d+)").matcher(json);
			if (activeMatcher.find()) {
				try {
					state.active = Integer.parseInt(activeMatcher.group(1));
				} catch (NumberFormatException ignored) {
					state.active = 0;
				}
			}
		}
		if (state.urls.isEmpty()) {
			state.urls.add(keep(fallbackUrl));
		}
		if (state.active < 0 || state.active >= state.urls.size()) {
			state.active = 0;
		}
		return state;
	}

	/**
	 * Puts {@code tabs} and {@code activeTab} into a config document written by {@link BrowserConfig}.
	 * Existing copies of those keys are replaced. The other fields are left as they were.
	 */
	public static String merge(String configJson, TabState tabs) {
		String body = configJson == null ? "{\n}" : configJson;
		body = body.replaceAll(",?\\s*\"tabs\"\\s*:\\s*\\[(?:.|\n)*?]", "");
		body = body.replaceAll(",?\\s*\"activeTab\"\\s*:\\s*-?\\d+", "");
		int end = body.lastIndexOf('}');
		if (end < 0) {
			body = "{\n}";
			end = body.lastIndexOf('}');
		}
		String head = body.substring(0, end).stripTrailing();
		if (!head.endsWith("{") && !head.endsWith(",")) {
			head = head + ",";
		}
		return head + "\n  \"tabs\": " + tabs.toJsonArray() + ",\n  \"activeTab\": " + tabs.active + "\n" + body.substring(end);
	}

	public String toJsonArray() {
		StringBuilder out = new StringBuilder();
		out.append('[');
		for (int i = 0; i < urls.size(); i++) {
			if (i > 0) {
				out.append(", ");
			}
			out.append(quote(urls.get(i)));
		}
		out.append(']');
		return out.toString();
	}

	private static String keep(String url) {
		if (url == null || url.isBlank() || BLANK.equals(url)) {
			return BLANK;
		}
		String trimmed = url.trim();
		String lower = trimmed.toLowerCase(Locale.ROOT);
		if (lower.startsWith("javascript:") || lower.startsWith("file:")) {
			return BLANK;
		}
		String normalized = WebAddress.normalize(trimmed);
		if (normalized == null) {
			return BLANK;
		}
		if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
			return normalized;
		}
		return BLANK;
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
				default -> out.append(c);
			}
		}
		out.append('"');
		return out.toString();
	}

	private static String unescape(String value) {
		StringBuilder out = new StringBuilder(value.length());
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			if (c != '\\' || i + 1 >= value.length()) {
				out.append(c);
				continue;
			}
			char next = value.charAt(++i);
			out.append(next == 'n' ? '\n' : next);
		}
		return out.toString();
	}
}
