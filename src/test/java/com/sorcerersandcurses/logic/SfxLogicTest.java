package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SfxLogicTest {
	@Test
	void pitchFicaDentroDaVariacao() {
		for (int kind = 0; kind <= AssetCatalog.K_BIG; kind++) {
			for (float r = 0.0f; r < 1.0f; r += 0.05f) {
				float p = SfxLogic.pitch(kind, r, 0.0f);
				assertTrue(Math.abs(p - 1.0f) <= SfxLogic.variance(kind) + 1e-6f, "tipo " + kind + " r=" + r);
			}
		}
	}

	@Test
	void pitchSeguidoIgualEEspelhado() {
		int k = AssetCatalog.K_LIGHT;
		float primeiro = SfxLogic.pitch(k, 0.8f, 0.0f);
		float segundo = SfxLogic.pitch(k, 0.8f, primeiro);
		assertTrue(Math.abs(segundo - primeiro) >= SfxLogic.variance(k) * 0.3f - 1e-6f);
		assertTrue(Math.abs(segundo - 1.0f) <= SfxLogic.variance(k) + 1e-6f);
	}

	@Test
	void alcanceCresceComOVolume() {
		assertEquals(16.0f * SfxLogic.volume(AssetCatalog.K_BIG), SfxLogic.range(AssetCatalog.K_BIG), 1e-6f);
		assertTrue(SfxLogic.range(AssetCatalog.K_EXPLOSION) > SfxLogic.range(AssetCatalog.K_UI));
	}
}
