package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebAddressTest {
	@Test
	void keepsHttpUrlsAndAddsHttpsToHosts() {
		assertNull(WebAddress.normalize("  "));
		assertNull(WebAddress.normalize(null));
		assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", WebAddress.normalize("  https://www.youtube.com/watch?v=dQw4w9WgXcQ  "));
		assertEquals("http://localhost:8080/guide", WebAddress.normalize("http://localhost:8080/guide"));
		assertEquals("https://youtube.com/feed", WebAddress.normalize("youtube.com/feed"));
		assertEquals("https://localhost", WebAddress.normalize("localhost"));
	}

	@Test
	void searchesPlainTextAndRefusesNonHttpSchemes() {
		String search = WebAddress.normalize("elytra guide");
		assertTrue(search.startsWith("https://www.google.com/search?q="));
		assertTrue(search.contains("elytra"));
		assertTrue(search.contains("guide"));

		String script = WebAddress.normalize("javascript:alert(1)");
		assertFalse(script.toLowerCase(Locale.ROOT).startsWith("javascript:"));
		assertTrue(script.startsWith("https://"));

		String file = WebAddress.normalize("file:///etc/passwd");
		assertFalse(file.toLowerCase(Locale.ROOT).startsWith("file:"));
		assertTrue(file.startsWith("https://"));
	}
}
