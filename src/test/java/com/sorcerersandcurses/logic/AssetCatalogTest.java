package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** O catálogo gerado, o sounds.json e os arquivos de arte (placeholders ou definitivos) têm de bater sempre. */
class AssetCatalogTest {
	private static boolean exists(String path) {
		return AssetCatalogTest.class.getResource("/assets/sorcerers/" + path) != null;
	}

	@Test
	void arraysAlinhados() {
		assertEquals(AssetCatalog.SOUNDS.length, AssetCatalog.SOUND_KIND.length);
		assertEquals(AssetCatalog.SOUNDS.length, AssetCatalog.SOUND_GROUP.length);
		assertEquals(Quests.NPC_KEYS.length, AssetCatalog.NPC_SLIM.length);
		Set<String> unicos = new HashSet<>();
		for (String s : AssetCatalog.SOUNDS) {
			assertTrue(unicos.add(s), "som repetido: " + s);
		}
		for (byte k : AssetCatalog.SOUND_KIND) {
			assertTrue(k >= 0 && k <= AssetCatalog.K_BIG);
		}
	}

	@Test
	void cadaSomTemEventoEArquivo() throws Exception {
		String json;
		try (InputStream in = AssetCatalogTest.class.getResourceAsStream("/assets/sorcerers/sounds.json")) {
			assertNotNull(in, "sounds.json ausente");
			json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		for (int i = 0; i < AssetCatalog.SOUNDS.length; i++) {
			String id = AssetCatalog.SOUNDS[i];
			assertTrue(json.contains("\"" + id + "\""), "sounds.json sem " + id);
			assertTrue(exists("sounds/" + AssetCatalog.SOUND_GROUP[i] + "/" + id + ".ogg"), "falta .ogg de " + id);
		}
	}

	@Test
	void cadaModeloTemArquivos() {
		for (String id : AssetCatalog.MODELS) {
			assertTrue(exists("geo/" + id + ".geo.json"), "falta geo de " + id);
			assertTrue(exists("animations/" + id + ".animation.json"), "falta animação de " + id);
			assertTrue(exists("textures/fx/" + id + ".png"), "falta textura de " + id);
		}
	}

	@Test
	void cadaNpcTemSkin() {
		for (String key : Quests.NPC_KEYS) {
			assertTrue(exists("textures/entity/npc/" + key + ".png"), "falta skin de " + key);
		}
	}
}
