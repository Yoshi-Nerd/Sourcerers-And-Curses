package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CityNavTest {
	@Test
	void compassDirections() {
		assertEquals(0, CityNav.direction(0, 0, 0, -10), "norte = -Z");
		assertEquals(2, CityNav.direction(0, 0, 10, 0), "leste = +X");
		assertEquals(4, CityNav.direction(0, 0, 0, 10));
		assertEquals(6, CityNav.direction(0, 0, -10, 0));
		assertEquals(7, CityNav.direction(0, 0, -10, -10), "noroeste");
		assertEquals(3, CityNav.direction(0, 0, 10, 10), "sudeste");
	}

	@Test
	void signsStandOnFreeSidewalkCorners() {
		assertEquals(9, CityNav.SIGNS.length);
		for (int[] s : CityNav.SIGNS) {
			assertEquals(-1, CityLayout.lotAt(s[0], s[1]), "placa fora de lotes em " + s[0] + "," + s[1]);
			assertEquals(CityLayout.AXIS_WALK, CityLayout.axisStreet(s[0]), "calçada em x " + s[0]);
			assertEquals(CityLayout.AXIS_WALK, CityLayout.axisStreet(s[1]), "calçada em z " + s[1]);
			for (int l = 0; l < CityNav.LANDMARKS; l++) {
				int d = CityNav.signDirection(0, l);
				assertTrue(d >= 0 && d < CityNav.DIRECTIONS);
			}
		}
	}

	@Test
	void landmarksPointTheRightWay() {
		// Escola Abandonada fica a noroeste do centro (dx -108..-86 / dz -54..-15).
		int center = 4; // placa do cruzamento central (0, 0) na esquina (10, 10)
		assertEquals(0, CityNav.SIGNS[center][0] - 10);
		assertEquals(7, CityNav.signDirection(center, CityNav.SCHOOL));
		assertEquals(5, CityNav.signDirection(center, CityNav.OUTPOST), "posto a sudoeste da esquina (10, 10)");
		int[] t = new int[2];
		CityNav.nearestSubway(0, 0, t);
		assertEquals(CityLayout.SUBWAY_ENTRANCE, CityLayout.LOTS[CityLayout.lotAt(t[0], t[1])].type);
	}
}
