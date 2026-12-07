package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SiteLayoutTest {
	@Test
	void instituteAndNpcOffsetsStayInsideFootprint() {
		int half = SiteLayout.INSTITUTE_HALF;
		assertTrue(Math.abs(SiteLayout.spawnOffsetX()) < half);
		assertTrue(Math.abs(SiteLayout.spawnOffsetZ()) < half);
		assertTrue(Math.abs(SiteLayout.npcOffsetX(Quests.NPC_MENTOR)) < half);
		assertTrue(Math.abs(SiteLayout.npcOffsetZ(Quests.NPC_MENTOR)) < half);
		assertTrue(Math.abs(SiteLayout.npcOffsetX(Quests.NPC_PRINCIPAL)) < half);
		assertTrue(Math.abs(SiteLayout.npcOffsetZ(Quests.NPC_PRINCIPAL)) < half);
		assertNotEquals(SiteLayout.npcOffsetZ(Quests.NPC_MENTOR), SiteLayout.npcOffsetZ(Quests.NPC_PRINCIPAL));
	}

	@Test
	void cityQuartBoundsMatchCityHalf() {
		int cx = 420;
		int cz = -160;
		assertTrue(SiteLayout.containsCityQuart(cx >> 2, cz >> 2, cx, cz));
		assertTrue(SiteLayout.containsCityQuart((cx + SiteLayout.CITY_HALF) >> 2, cz >> 2, cx, cz));
		assertTrue(SiteLayout.containsCityQuart((cx - SiteLayout.CITY_HALF) >> 2, cz >> 2, cx, cz));
		assertFalse(SiteLayout.containsCityQuart((cx + SiteLayout.CITY_HALF + 8) >> 2, cz >> 2, cx, cz));
		assertFalse(SiteLayout.containsCityQuart(0, 0, cx, cz));
	}

	@Test
	void blendHeightSmoothlyInterpolates() {
		assertEquals(70, SiteLayout.blendHeight(70, 80, 0, 8));
		assertEquals(80, SiteLayout.blendHeight(70, 80, 8, 8));
		assertEquals(80, SiteLayout.blendHeight(70, 80, 12, 8));
		assertEquals(75, SiteLayout.blendHeight(70, 80, 4, 8));
		int prev = 70;
		for (int d = 1; d <= 8; d++) {
			int cur = SiteLayout.blendHeight(70, 80, d, 8);
			assertTrue(cur >= prev, "transição monotônica em d=" + d);
			prev = cur;
		}
	}

	@Test
	void safeZoneAndCardinalDirectionsWork() {
		assertTrue(SiteLayout.insideInstitute(100, 100, 100, 100));
		assertTrue(SiteLayout.insideInstitute(144, 56, 100, 100));
		assertTrue(SiteLayout.insideInstitute(145, 100, 100, 100), "Pista de Corrida acoplada a Leste");
		assertFalse(SiteLayout.insideInstitute(55, 100, 100, 100), "Oeste fora dos muros");
		assertFalse(SiteLayout.insideInstitute(100 + SiteLayout.TRACK_MAX_X + 1, 100, 100, 100), "Leste fora da Pista");
		assertEquals(0, SiteLayout.cardinalIndex(0, -10), "Norte");
		assertEquals(1, SiteLayout.cardinalIndex(10, -10), "Nordeste");
		assertEquals(2, SiteLayout.cardinalIndex(10, 0), "Leste");
		assertEquals(4, SiteLayout.cardinalIndex(0, 10), "Sul");
		assertEquals(6, SiteLayout.cardinalIndex(-10, 0), "Oeste");
		assertTrue(SiteLayout.insideCity(420, -160, 420, -160));
		assertFalse(SiteLayout.insideCity(420 + SiteLayout.CITY_HALF + 1, -160, 420, -160));
		// Âncoras urbanas do Capítulo 1 caem no interior dos prédios SW e SE com folga >= 5 blocos das paredes.
		int bx = SiteLayout.cityQuestOffsetX(Quests.CH1_BUILDING);
		int bz = SiteLayout.cityQuestOffsetZ(Quests.CH1_BUILDING);
		assertTrue(bx >= -26 && bx <= -17 && bz >= 17 && bz <= 26, "CH1_BUILDING no saguão SW");
		int rx = SiteLayout.cityQuestOffsetX(Quests.CH1_RUMORS);
		int rz = SiteLayout.cityQuestOffsetZ(Quests.CH1_RUMORS);
		assertTrue(rx >= 17 && rx <= 26 && rz >= 17 && rz <= 26, "CH1_RUMORS no saguão SE");
		// Seta relativa: olhando Sul (yaw 0 = +Z), alvo +Z está na frente (0), -X à direita (2), -Z atrás (4), +X à esquerda (6).
		assertEquals(0, SiteLayout.relativeArrowIndex(0, 10, 0f), "frente");
		assertEquals(2, SiteLayout.relativeArrowIndex(-10, 0, 0f), "direita");
		assertEquals(4, SiteLayout.relativeArrowIndex(0, -10, 0f), "trás");
		assertEquals(6, SiteLayout.relativeArrowIndex(10, 0, 0f), "esquerda");
		assertEquals(0, SiteLayout.relativeArrowIndex(0, -10, 180f), "olhando Norte, alvo Norte está na frente");
	}

	@Test
	void cityOutpostNpcsStandOnSidewalksAwayFromQuestArenas() {
		assertTrue(SiteLayout.cityNpcSlot(Quests.NPC_NANAMI) >= 0, "Nanami tem posto na Cidade");
		assertEquals(-1, SiteLayout.cityNpcSlot(Quests.NPC_PRINCIPAL));
		int road = SiteLayout.CITY_ROAD_HALF;
		int sw = road + SiteLayout.CITY_SIDEWALK_WIDTH;
		for (int role : SiteLayout.CITY_NPC_ROLES) {
			if (role == Quests.NPC_JUNPEI || role == Quests.NPC_NEZUMI) {
				continue; // Escola Abandonada e plataforma do Metrô (conferidos no CityLayoutTest)
			}
			int ax = Math.abs(SiteLayout.cityNpcOffsetX(role));
			assertTrue(ax > road + 1 && ax <= sw, "na calçada, fora do asfalto e do meio-fio");
			int z = SiteLayout.cityNpcOffsetZ(role);
			assertTrue(z > road && z < 21, "longe do cruzamento (Mahito) e das arenas de missão");
		}
	}
}
