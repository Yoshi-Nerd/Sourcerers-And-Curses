package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcerersandcurses.logic.CityLayout.Lot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CityLayoutTest {
	private static final int H = SiteLayout.CITY_HALF;

	@Test
	void cityIs256AndLotsStayInsideWithoutOverlap() {
		assertEquals(128, H);
		Lot[] lots = CityLayout.LOTS;
		for (int i = 0; i < lots.length; i++) {
			Lot a = lots[i];
			assertTrue(a.x0 <= a.x1 && a.z0 <= a.z1, "AABB válida " + i);
			assertTrue(a.x0 >= -H && a.x1 <= H && a.z0 >= -H && a.z1 <= H, "lote dentro de CITY_HALF " + i);
			assertTrue(a.palette >= 0 && a.palette < 7, "paleta válida " + i);
			for (int j = i + 1; j < lots.length; j++) {
				Lot b = lots[j];
				boolean overlap = a.x1 >= b.x0 && a.x0 <= b.x1 && a.z1 >= b.z0 && a.z0 <= b.z1;
				assertFalse(overlap, "lotes " + i + " e " + j + " se sobrepõem");
			}
		}
	}

	@Test
	void streetsAreContinuousAndNeverCoveredByLots() {
		for (int d = -H; d <= H; d++) {
			if (CityLayout.axisStreet(d) == CityLayout.AXIS_NONE) {
				continue;
			}
			// A rua que passa em x = d (ou z = d) atravessa a Cidade inteira sem lote em cima.
			for (int t = -H; t <= H; t++) {
				assertEquals(-1, CityLayout.lotAt(d, t), "rua N-S coberta em " + d + "," + t);
				assertEquals(-1, CityLayout.lotAt(t, d), "rua L-O coberta em " + t + "," + d);
				assertTrue(CityLayout.isStreet(d, t) && CityLayout.isStreet(t, d));
			}
		}
		// Avenida central, ruas secundárias e anel externo existem.
		assertEquals(CityLayout.AXIS_ASPHALT, CityLayout.axisStreet(0));
		assertEquals(CityLayout.AXIS_ASPHALT, CityLayout.axisStreet(64));
		assertEquals(CityLayout.AXIS_ASPHALT, CityLayout.axisStreet(-123));
		assertEquals(CityLayout.AXIS_WALK, CityLayout.axisStreet(H));
		assertEquals(CityLayout.AXIS_NONE, CityLayout.axisStreet(30));
	}

	@Test
	void requiredLotTypesExist() {
		assertTrue(CityLayout.countOfType(CityLayout.RESERVED) >= 2, "lotes RESERVED para lugares futuros");
		assertEquals(2, CityLayout.countOfType(CityLayout.SHRINE), "2 Santuários Selados");
		assertEquals(3, CityLayout.countOfType(CityLayout.SUBWAY_ENTRANCE), "3 bocas do metrô");
		assertEquals(1, CityLayout.countOfType(CityLayout.DETENTION));
		int school = CityLayout.firstOfType(CityLayout.ABANDONED_SCHOOL);
		assertTrue(school >= 0, "lote da Escola Abandonada");
		Lot s = CityLayout.LOTS[school];
		assertEquals(48, s.x1 - s.x0 + 1);
		assertEquals(48, s.z1 - s.z0 + 1);
		byte[] variety = {CityLayout.RESIDENTIAL, CityLayout.SHOP, CityLayout.KONBINI, CityLayout.APARTMENT,
				CityLayout.PARKING, CityLayout.PARK, CityLayout.STATION, CityLayout.HOSPITAL, CityLayout.POLICE,
				CityLayout.CLOCK, CityLayout.GLASS_TOWER, CityLayout.CORPORATE, CityLayout.PLAZA};
		for (byte t : variety) {
			assertTrue(CityLayout.countOfType(t) >= 1, "tipo presente: " + t);
		}
		// Paleta determinística pelo hash da posição.
		assertEquals(CityLayout.paletteFor(72, 40), CityLayout.paletteFor(72, 40));
	}

	@Test
	void chunkIndexMatchesBruteForce() {
		int[][] centers = {{0, 0}, {420, -160}, {-777, 1031}, {13, 7}};
		for (int[] c : centers) {
			int cityX = c[0], cityZ = c[1];
			int[][] idx = CityLayout.chunkIndex(cityX, cityZ);
			int minCx = CityLayout.minChunk(cityX), maxCx = CityLayout.maxChunk(cityX);
			int minCz = CityLayout.minChunk(cityZ), maxCz = CityLayout.maxChunk(cityZ);
			int spanZ = maxCz - minCz + 1;
			assertEquals((maxCx - minCx + 1) * spanZ, idx.length);
			int[] seen = new int[CityLayout.LOTS.length];
			for (int cx = minCx; cx <= maxCx; cx++) {
				for (int cz = minCz; cz <= maxCz; cz++) {
					List<Integer> expected = new ArrayList<>();
					for (int l = 0; l < CityLayout.LOTS.length; l++) {
						Lot lot = CityLayout.LOTS[l];
						boolean hit = false;
						for (int x = cx << 4; x <= (cx << 4) + 15 && !hit; x++) {
							for (int z = cz << 4; z <= (cz << 4) + 15 && !hit; z++) {
								hit = lot.contains(x - cityX, z - cityZ);
							}
						}
						if (hit) {
							expected.add(l);
						}
					}
					int[] got = idx[(cx - minCx) * spanZ + (cz - minCz)];
					assertArrayEquals(expected.stream().mapToInt(Integer::intValue).toArray(), got,
							"chunk " + cx + "," + cz);
					for (int g : got) {
						seen[g]++;
					}
				}
			}
			for (int l = 0; l < seen.length; l++) {
				assertTrue(seen[l] >= 1, "lote " + l + " indexado em algum chunk");
			}
		}
	}

	@Test
	void subwayConnectsEntrancesPlatformsAndArena() {
		// Trilhos contínuos de uma ponta a outra do túnel.
		Lot tunnel = CityLayout.UNDERGROUND[CityLayout.UNDERGROUND.length - 1];
		assertEquals(CityLayout.TUNNEL, tunnel.type);
		for (int dx = tunnel.x0; dx <= tunnel.x1; dx++) {
			for (int z : new int[] {-CityLayout.RAIL_Z, CityLayout.RAIL_Z}) {
				int i = CityLayout.undergroundAt(dx, z);
				assertTrue(i >= 0, "trilho sem túnel em " + dx);
				byte t = CityLayout.UNDERGROUND[i].type;
				assertTrue(t == CityLayout.TUNNEL || t == CityLayout.ARENA, "trilho em " + dx);
			}
		}
		for (Lot l : CityLayout.UNDERGROUND) {
			assertTrue(Math.abs(l.x0) <= H && Math.abs(l.x1) <= H && Math.abs(l.z0) <= H && Math.abs(l.z1) <= H);
			if (l.type == CityLayout.STAIR) {
				// Boca na superfície e fundo no andar da plataforma, com plataforma logo além do fundo.
				int topX = l.facing == CityLayout.E || l.facing == CityLayout.W ? l.height : l.centerX();
				int topZ = l.facing == CityLayout.N || l.facing == CityLayout.S ? l.height : l.centerZ();
				assertEquals(1, CityLayout.stairWalk(l, topX, topZ), "boca da escada");
				int endZ = l.facing == CityLayout.S ? l.z1 : l.z0;
				assertEquals(CityLayout.PLATFORM_FLOOR + 1, CityLayout.stairWalk(l, l.centerX(), endZ), "fundo da escada");
				int beyond = endZ + (l.facing == CityLayout.S ? 1 : -1);
				int p = CityLayout.undergroundAt(l.centerX(), beyond);
				assertTrue(p >= 0 && CityLayout.UNDERGROUND[p].type == CityLayout.PLATFORM, "escada desemboca na plataforma");
				// Cada escada fica dentro de uma boca de metrô de superfície.
				int lot = CityLayout.lotAt(l.centerX(), l.height);
				assertTrue(lot >= 0 && CityLayout.LOTS[lot].type == CityLayout.SUBWAY_ENTRANCE, "boca em lote próprio");
			}
			if (l.type == CityLayout.PLATFORM) {
				int edge = l.z0 > 0 ? l.z0 - 1 : l.z1 + 1;
				int t = CityLayout.undergroundAt(l.centerX(), edge);
				assertTrue(t >= 0 && CityLayout.UNDERGROUND[t].type == CityLayout.TUNNEL, "plataforma junto ao túnel");
			}
		}
		int a = CityLayout.undergroundAt(CityLayout.SUBWAY_ARENA_X, CityLayout.SUBWAY_ARENA_Z);
		assertEquals(CityLayout.ARENA, CityLayout.UNDERGROUND[a].type, "arena reservada do Túnel do Metrô");
	}

	@Test
	void questAnchorsNpcsAndSpawnStayOnFreeGround() {
		int[] cityQuests = {Quests.CH1_BUILDING, Quests.CH1_DETENTION, Quests.CH1_RUMORS,
				Quests.CH2_Q02, Quests.CH2_Q05, Quests.CH2_Q08, Quests.CH2_Q10};
		for (int q : cityQuests) {
			int x = SiteLayout.cityQuestOffsetX(q), z = SiteLayout.cityQuestOffsetZ(q);
			assertTrue(CityLayout.isWalkableAnchor(x, z, 5), "âncora livre da missão " + q + " em " + x + "," + z);
		}
		int dx = SiteLayout.cityQuestOffsetX(Quests.CH1_DETENTION);
		int dz = SiteLayout.cityQuestOffsetZ(Quests.CH1_DETENTION);
		assertEquals(CityLayout.DETENTION, CityLayout.LOTS[CityLayout.lotAt(dx, dz)].type, "chefe do ch1_q05 no Centro de Detenção");
		for (int role : SiteLayout.CITY_NPC_ROLES) {
			int x = SiteLayout.cityNpcOffsetX(role), z = SiteLayout.cityNpcOffsetZ(role);
			if (role == Quests.NPC_JUNPEI) {
				assertEquals(CityLayout.ABANDONED_SCHOOL, CityLayout.LOTS[CityLayout.lotAt(x, z)].type, "Junpei na Escola Abandonada");
				continue;
			}
			if (role == Quests.NPC_NEZUMI) {
				int u = CityLayout.undergroundAt(x, z);
				assertEquals(CityLayout.PLATFORM, CityLayout.UNDERGROUND[u].type, "Mio na plataforma do Metrô");
				assertEquals(CityLayout.PLATFORM_FLOOR + 1, SiteLayout.cityNpcOffsetY(role));
				continue;
			}
			assertEquals(1, SiteLayout.cityNpcOffsetY(role));
			assertEquals(-1, CityLayout.lotAt(x, z), "NPC do posto fora de lotes");
			assertEquals(CityLayout.AXIS_WALK, CityLayout.axisStreet(x), "NPC do posto na calçada");
		}
		assertTrue(CityLayout.isStreet(SiteLayout.citySpawnOffsetX(), SiteLayout.citySpawnOffsetZ()), "spawn na avenida");
		for (Lot l : CityLayout.LOTS) {
			if (l.type == CityLayout.SHRINE) {
				assertTrue(Math.abs(l.centerX()) > 64 || Math.abs(l.centerZ()) > 64, "santuário na periferia");
			}
		}
	}
}
