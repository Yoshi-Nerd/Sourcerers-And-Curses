package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Fase 6B, Etapa 2: cada clã canônico tem emblema PNG 32×32 em textures/gui/clan (tools/gen_clan_emblems.py). */
class ClanEmblemsTest {
	@Test
	void everyCanonicalClanHasA32pxEmblem() throws IOException {
		for (int c = 1; c < Origins.CLAN_COUNT; c++) {
			Path p = Path.of("src/main/resources/assets/sorcerers/textures/gui/clan/" + Origins.CLAN_KEYS[c] + ".png");
			assertTrue(Files.exists(p), "emblema ausente: " + p);
			try (InputStream in = Files.newInputStream(p); DataInputStream d = new DataInputStream(in)) {
				d.skipNBytes(16); // assinatura (8) + tamanho e tipo do IHDR (8)
				assertEquals(32, d.readInt(), "largura de " + p);
				assertEquals(32, d.readInt(), "altura de " + p);
			}
		}
	}
}
