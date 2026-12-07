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

	/** Regra de áudio: todo .ogg é Vorbis MONO 44100 Hz (estéreo não é posicional no Minecraft). */
	@Test
	void cadaSomEhVorbisMono44100() throws Exception {
		for (int i = 0; i < AssetCatalog.SOUNDS.length; i++) {
			String path = "/assets/sorcerers/sounds/" + AssetCatalog.SOUND_GROUP[i] + "/" + AssetCatalog.SOUNDS[i] + ".ogg";
			byte[] head;
			try (InputStream in = AssetCatalogTest.class.getResourceAsStream(path)) {
				assertNotNull(in, "falta " + path);
				head = in.readNBytes(128);
			}
			int at = -1;
			for (int k = 0; k + 15 < head.length && at < 0; k++) {
				if (head[k] == 1 && head[k + 1] == 'v' && head[k + 2] == 'o' && head[k + 3] == 'r' && head[k + 4] == 'b'
						&& head[k + 5] == 'i' && head[k + 6] == 's') {
					at = k + 7;
				}
			}
			assertTrue(at > 0, "não é Ogg Vorbis: " + path);
			int channels = head[at + 4] & 0xFF;
			int rate = (head[at + 5] & 0xFF) | (head[at + 6] & 0xFF) << 8 | (head[at + 7] & 0xFF) << 16 | (head[at + 8] & 0xFF) << 24;
			assertEquals(1, channels, "não é mono: " + path);
			assertEquals(44100, rate, "não é 44100 Hz: " + path);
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
