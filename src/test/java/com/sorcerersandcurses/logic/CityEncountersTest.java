package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import com.sorcerersandcurses.logic.CityLayout.Lot;
import org.junit.jupiter.api.Test;

class CityEncountersTest {
	@Test
	void schoolTriggersAndSpawnsStayInsideTheAbandonedSchoolLot() {
		Lot school = CityLayout.LOTS[CityLayout.firstOfType(CityLayout.ABANDONED_SCHOOL)];
		for (int id : new int[] {CityEncounters.SCHOOL_HALL, CityEncounters.SCHOOL_GYM}) {
			int[] b = CityEncounters.TRIGGER[id];
			assertTrue(school.contains(b[0], b[2]) && school.contains(b[3], b[5]), "gatilho dentro do lote " + id);
			int[] s = CityEncounters.SPAWNS[id];
			for (int i = 0; i < s.length; i += 2) {
				assertEquals(id, CityEncounters.encounterAt(s[i], CityEncounters.FLOOR_DY[id], s[i + 1]), "spawn dentro da AABB");
				assertTrue(CityEncounters.insideSchoolBuilding(s[i], s[i + 1]));
			}
		}
		// Prédio e ginásio cabem no lote com o muro e o pátio de entrada a leste.
		assertTrue(school.contains(CityEncounters.MAIN_X0, CityEncounters.MAIN_Z0));
		assertTrue(school.contains(CityEncounters.GYM_X1, CityEncounters.GYM_Z1));
		assertTrue(CityEncounters.MAIN_X1 < school.x1 - 10, "pátio de entrada");
		// Junpei fica no pátio, fora do prédio, dentro do lote.
		assertTrue(school.contains(CityEncounters.JUNPEI_X, CityEncounters.JUNPEI_Z));
		assertFalse(CityEncounters.insideSchoolBuilding(CityEncounters.JUNPEI_X, CityEncounters.JUNPEI_Z));
		assertEquals(-1, CityEncounters.encounterAt(CityEncounters.JUNPEI_X, 1, CityEncounters.JUNPEI_Z));
		assertEquals(3 * CityEncounters.FLOOR_H, CityEncounters.FLOOR_H * CityEncounters.FLOORS, "3 andares");
	}

	@Test
	void subwayArenaTriggerIsUndergroundInsideTheArena() {
		int id = CityEncounters.SUBWAY_ARENA;
		int[] b = CityEncounters.TRIGGER[id];
		for (int x : new int[] {b[0], b[3]}) {
			for (int z : new int[] {b[2], b[5]}) {
				int u = CityLayout.undergroundAt(x, z);
				assertTrue(u >= 0 && CityLayout.UNDERGROUND[u].type == CityLayout.ARENA, "canto da AABB na arena");
			}
		}
		assertTrue(b[4] < 0, "gatilho subterrâneo");
		assertEquals(-1, CityEncounters.encounterAt(CityLayout.SUBWAY_ARENA_X, 1, CityLayout.SUBWAY_ARENA_Z), "rua acima não dispara");
		assertEquals(id, CityEncounters.encounterAt(CityLayout.SUBWAY_ARENA_X, CityEncounters.FLOOR_DY[id], CityLayout.SUBWAY_ARENA_Z));
		int[] s = CityEncounters.SPAWNS[id];
		for (int i = 0; i < s.length; i += 2) {
			assertEquals(id, CityEncounters.encounterAt(s[i], CityEncounters.FLOOR_DY[id], s[i + 1]));
		}
		assertTrue(CityEncounters.BOSS[id]);
	}

	@Test
	void cooldownAndCounts() {
		assertTrue(CityEncounters.ready(-1L, 0L));
		assertFalse(CityEncounters.ready(100L, 100L + CityEncounters.COOLDOWN_TICKS - 1));
		assertTrue(CityEncounters.ready(100L, 100L + CityEncounters.COOLDOWN_TICKS));
		assertEquals(5, CityEncounters.spawnCount(CityEncounters.SCHOOL_HALL));
		assertEquals(3, CityEncounters.spawnCount(CityEncounters.SCHOOL_GYM));
		assertEquals(CityEncounters.COUNT, CityEncounters.KEYS.length);
		// AABBs não se sobrepõem.
		for (int i = 0; i < CityEncounters.COUNT; i++) {
			for (int j = i + 1; j < CityEncounters.COUNT; j++) {
				int[] a = CityEncounters.TRIGGER[i], c = CityEncounters.TRIGGER[j];
				boolean overlap = a[0] <= c[3] && a[3] >= c[0] && a[1] <= c[4] && a[4] >= c[1] && a[2] <= c[5] && a[5] >= c[2];
				assertFalse(overlap, i + " x " + j);
			}
		}
	}

	@Test
	void abandonedEncounterExpiresAfterThreeMinutes() {
		assertEquals(3600L, CityEncounters.IDLE_DESPAWN_TICKS);
		assertFalse(CityEncounters.idleExpired(1000L, 1000L + CityEncounters.IDLE_DESPAWN_TICKS - 1));
		assertTrue(CityEncounters.idleExpired(1000L, 1000L + CityEncounters.IDLE_DESPAWN_TICKS));
		assertTrue(CityEncounters.IDLE_DESPAWN_TICKS < CityEncounters.COOLDOWN_TICKS, "some antes da recarga terminar");
	}

	@Test
	void junpeiArcAnchorsSitInsideTheAbandonedSchool() {
		assertEquals(CityEncounters.SCHOOL_HALL, CityEncounters.encounterAt(SiteLayout.cityQuestOffsetX(Quests.JP_Q03), 1,
				SiteLayout.cityQuestOffsetZ(Quests.JP_Q03)), "jp_q03 no corredor do térreo");
		assertEquals(CityEncounters.SCHOOL_GYM, CityEncounters.encounterAt(SiteLayout.cityQuestOffsetX(Quests.JP_Q05), 1,
				SiteLayout.cityQuestOffsetZ(Quests.JP_Q05)), "jp_q05 no ginásio");
		int x = SiteLayout.cityQuestOffsetX(Quests.JP_Q01), z = SiteLayout.cityQuestOffsetZ(Quests.JP_Q01);
		assertEquals(CityLayout.ABANDONED_SCHOOL, CityLayout.LOTS[CityLayout.lotAt(x, z)].type, "jp_q01 no pátio");
		assertFalse(CityEncounters.insideSchoolBuilding(x, z), "pátio fora do prédio");
	}
}
