package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MobGradesTest {
	@Test
	void naturalDistributionMatchesSpecAndNeverRollsSpecial() {
		int[] counts = new int[Grade.COUNT];
		for (int r = 0; r < 100; r++) {
			byte g = MobGrades.rollNatural(r);
			assertTrue(MobGrades.valid(g));
			counts[g]++;
		}
		assertEquals(MobGrades.WEIGHT_GRADE_4, counts[Grade.GRADE_4]);
		assertEquals(MobGrades.WEIGHT_GRADE_3, counts[Grade.GRADE_3]);
		assertEquals(MobGrades.WEIGHT_GRADE_2, counts[Grade.GRADE_2]);
		assertEquals(MobGrades.WEIGHT_GRADE_1, counts[Grade.GRADE_1]);
		assertEquals(0, counts[Grade.SEMI_SPECIAL], "Semi-Especial não nasce naturalmente");
		assertEquals(0, counts[Grade.SPECIAL], "Especial reservado para boss battles");
	}

	@Test
	void statsAndXpGrowMonotonicallyWithGrade() {
		for (int g = 1; g < Grade.COUNT; g++) {
			assertTrue(MobGrades.healthMult(g) > MobGrades.healthMult(g - 1), "vida cresce no grau " + g);
			assertTrue(MobGrades.damageMult(g) > MobGrades.damageMult(g - 1), "dano cresce no grau " + g);
			assertTrue(MobGrades.armorBonus(g) > MobGrades.armorBonus(g - 1), "armadura cresce no grau " + g);
			assertTrue(MobGrades.xpMult(g) > MobGrades.xpMult(g - 1), "XP cresce no grau " + g);
		}
		assertEquals(1.0, MobGrades.healthMult(Grade.GRADE_4), 1e-6);
		assertEquals(1.0f, MobGrades.xpMult(Grade.GRADE_4), 1e-6f);
		assertEquals(1.0f, MobGrades.xpMult(MobGrades.NONE), 1e-6f);
		assertEquals(0, MobGrades.bonusTp(Grade.GRADE_4));
		assertEquals(0, MobGrades.bonusTp(Grade.GRADE_3));
		assertEquals(8, MobGrades.bonusTp(Grade.GRADE_2));
		assertEquals(22, MobGrades.bonusTp(Grade.GRADE_1));
		assertTrue(MobGrades.bonusTp(Grade.SPECIAL) > MobGrades.bonusTp(Grade.GRADE_1));
	}

	@Test
	void adaptiveNaturalRollAndLevelScalingGrowInEndgame() {
		int highGradeForG4 = 0;
		int highGradeForG1 = 0;
		int semiForG1 = 0;
		for (int r = 0; r < 100; r++) {
			byte g4 = MobGrades.rollNaturalForGrade(Grade.GRADE_4, r);
			byte g1 = MobGrades.rollNaturalForGrade(Grade.GRADE_1, r);
			assertTrue(g1 < Grade.SPECIAL, "Especial continua exclusivo de chefes");
			if (g4 >= Grade.GRADE_2) highGradeForG4++;
			if (g1 >= Grade.GRADE_2) highGradeForG1++;
			if (g1 == Grade.SEMI_SPECIAL) semiForG1++;
		}
		assertTrue(highGradeForG1 > highGradeForG4, "Grau 1 encontra muito mais maldições fortes");
		assertTrue(semiForG1 > 0, "Grau 1 pode encontrar Semi-Especial no mundo");
		assertEquals(1.0, MobGrades.levelHealthScale(1), 1e-6);
		assertEquals(1.0, MobGrades.levelHealthScale(10), 1e-6);
		assertTrue(MobGrades.levelHealthScale(50) >= 2.0);
		assertTrue(MobGrades.levelDamageScale(50) > 1.5);
	}
}
