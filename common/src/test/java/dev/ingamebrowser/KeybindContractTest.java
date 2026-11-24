package dev.ingamebrowser;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Locks the key bind contract the client registrar and language files share.
 * Registering a {@code KeyMapping} needs a running Minecraft client, so this checks the
 * wiring those binds are created from: translation keys, default keys, and the registrar call.
 */
class KeybindContractTest {
	private static final Pattern KEYS = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"\\s*:");

	@Test
	void languageFilesCoverTheSameKeys() throws Exception {
		Set<String> english = keys(root().resolve("common/src/main/resources/assets/ingame-browser/lang/en_us.json"));
		Set<String> hongKong = keys(root().resolve("common/src/main/resources/assets/ingame-browser/lang/zh_hk.json"));
		assertEquals(english, hongKong);
		assertTrue(english.contains(KeybindCatalog.CATEGORY_TRANSLATION));
		assertTrue(english.contains(KeybindCatalog.TOGGLE_TRANSLATION));
		assertTrue(english.contains(KeybindCatalog.LAYOUT_TRANSLATION));
		assertTrue(english.contains(KeybindCatalog.CONTROL_TRANSLATION));
		assertTrue(english.contains("ingame-browser.page"));
		assertTrue(english.contains("ingame-browser.game"));
		assertTrue(english.contains("ingame-browser.address"));
		assertTrue(english.contains("ingame-browser.layout_hint"));
		assertTrue(english.size() >= 20);
	}

	@Test
	void registrarUsesTheCatalogAndMinecraftKeyBindApi() throws Exception {
		String fabric = Files.readString(root().resolve("fabric/src/client/java/dev/ingamebrowser/client/BrowserKeybinds.java"));
		assertTrue(fabric.contains("KeyMappingHelper.registerKeyMapping"));
		assertRegistrar(fabric);

		String neoforge = Files.readString(root().resolve("neoforge/src/main/java/dev/ingamebrowser/client/BrowserKeybinds.java"));
		assertTrue(neoforge.contains("RegisterKeyMappingsEvent"));
		assertTrue(neoforge.contains("event.register(toggle)"));
		assertRegistrar(neoforge);

		String metadata = Files.readString(root().resolve("fabric/src/main/resources/fabric.mod.json"));
		assertTrue(metadata.contains("\"id\": \"ingame-browser\""));
		assertTrue(metadata.contains("\"environment\": \"client\""));
		assertTrue(metadata.contains("dev.ingamebrowser.client.IngameBrowserClient"));
		assertTrue(metadata.contains("\"mcef-modern\""));
		assertTrue(metadata.contains("\"minecraft\": \"~26.3\""));

		String neo = Files.readString(root().resolve("neoforge/src/main/resources/META-INF/neoforge.mods.toml"));
		assertTrue(neo.contains("modId=\"${mod_id}\""));
		assertTrue(neo.contains("modId=\"rinku\""));
		assertTrue(neo.contains("side=\"CLIENT\""));
	}

	private static void assertRegistrar(String source) {
		assertTrue(source.contains("KeybindCatalog.TOGGLE_TRANSLATION"));
		assertTrue(source.contains("KeybindCatalog.LAYOUT_TRANSLATION"));
		assertTrue(source.contains("KeybindCatalog.CONTROL_TRANSLATION"));
		assertTrue(source.contains("InputConstants.KEY_" + KeybindCatalog.CONTROL_DEFAULT));
		assertTrue(source.contains("InputConstants.Type.KEYBOARD"));
		assertTrue(source.contains("InputConstants.KEY_" + KeybindCatalog.TOGGLE_DEFAULT));
		assertTrue(source.contains("InputConstants.KEY_" + KeybindCatalog.LAYOUT_DEFAULT));
		assertTrue(source.contains("KeyMapping.Category.register"));
	}

	private static Path root() {
		Path dir = Path.of("").toAbsolutePath();
		while (dir != null && !Files.isRegularFile(dir.resolve("settings.gradle"))) {
			dir = dir.getParent();
		}
		if (dir == null) {
			throw new IllegalStateException("settings.gradle not found");
		}
		return dir;
	}

	private static Set<String> keys(Path file) throws Exception {
		String json = Files.readString(file);
		Matcher matcher = KEYS.matcher(json);
		Set<String> keys = new HashSet<>();
		while (matcher.find()) {
			keys.add(matcher.group(1));
			assertFalseBlank(json, matcher.group(1));
		}
		return keys;
	}

	private static void assertFalseBlank(String json, String key) {
		int value = json.indexOf("\"" + key + "\"");
		assertTrue(value >= 0);
		int colon = json.indexOf(':', value);
		assertTrue(colon > value);
		assertTrue(json.substring(colon + 1).trim().startsWith("\""));
		assertFalse(json.substring(colon + 1).trim().startsWith("\"\""));
	}

	private static void assertFalse(boolean condition) {
		org.junit.jupiter.api.Assertions.assertFalse(condition);
	}
}
