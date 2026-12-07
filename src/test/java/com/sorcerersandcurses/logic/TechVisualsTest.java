package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Toda habilidade inata tem entrada na tabela de modelos, e todo modelo citado existe no catálogo. */
class TechVisualsTest {
	@Test
	void tableCoversEveryAbility() {
		assertEquals(Origins.INNATE_COUNT * Techniques.ABILITIES_PER_INNATE, TechVisuals.tableSize());
		int withModel = 0;
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				int m = TechVisuals.model(f, a);
				assertTrue(m >= -1 && m < AssetCatalog.MODELS.length, f + "/" + a);
				if (m >= 0) {
					withModel++;
					assertTrue(TechVisuals.life(m) >= TechVisuals.LIFE_SHORT);
				}
			}
		}
		assertTrue(withModel >= 45, "a maioria das habilidades usa modelo GeckoLib");
		assertEquals(-1, TechVisuals.model(Origins.LIMITLESS, 5)); // Vazio Roxo é entidade própria
		// Meteoro, Fuga, Supernova e Azul Máximo também viraram entidades próprias.
		assertEquals(-1, TechVisuals.model(Origins.DISASTER_FLAMES, 5));
		assertEquals(-1, TechVisuals.model(Origins.SHRINE, 5));
		assertEquals(-1, TechVisuals.model(Origins.BLOOD_MANIPULATION, 5));
		assertEquals(-1, TechVisuals.model(Origins.LIMITLESS, 4));
		assertEquals(-1, TechVisuals.model(-1, 0));
		assertEquals(-1, TechVisuals.model(0, 6));
	}
}
