package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ClassTreeTest {
	private static SorcererData withClass(int cls, int levelChosen) {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.CLAN_NONE, 0f, 0f));
		d.level = levelChosen;
		assertTrue(Origins.chooseClass(d, cls));
		return d;
	}

	@Test
	void pointsEveryFiveLevelsAfterClass() {
		SorcererData d = withClass(Origins.COMBAT, 12);
		assertEquals(12, d.classLevel);
		assertEquals(0, ClassTree.availablePoints(d));
		d.level = 16;
		assertEquals(0, ClassTree.earnedPoints(d));
		d.level = 17;
		assertEquals(1, ClassTree.earnedPoints(d));
		d.level = 42;
		assertEquals(6, ClassTree.earnedPoints(d));
		assertTrue(ClassTree.spend(d, 0));
		assertEquals(5, ClassTree.availablePoints(d));

		SorcererData none = new SorcererData();
		none.level = 100;
		assertEquals(0, ClassTree.earnedPoints(none), "sem classe não há pontos");
	}

	@Test
	void pathRanksAndApexRules() {
		SorcererData d = withClass(Origins.MARKSMAN, 10);
		d.level = 10 + 5 * 20; // pontos de sobra
		assertFalse(ClassTree.spend(d, 1), "o tronco 2 exige o tronco 1");
		assertFalse(ClassTree.spend(d, 2), "o ramo exige o tronco");
		assertTrue(ClassTree.spend(d, 0));
		assertTrue(ClassTree.spend(d, 1));
		// ramo A: 2 → 3 → ápice 4
		assertTrue(ClassTree.spend(d, 2));
		assertTrue(ClassTree.spend(d, 3));
		assertFalse(ClassTree.spend(d, 4), "ápice exige 3 pontos no ramo");
		assertTrue(ClassTree.spend(d, 3));
		assertTrue(ClassTree.spend(d, 4));
		assertFalse(ClassTree.spend(d, 4), "ápice tem 1 ranque");
		// ramo B também pode ser comprado
		assertTrue(ClassTree.spend(d, 5));
		for (int i = 1; i < ClassTree.MAX_RANKS[0]; i++) {
			assertTrue(ClassTree.spend(d, 0));
		}
		assertFalse(ClassTree.spend(d, 0), "ranque máximo");
		assertFalse(ClassTree.spend(d, 8));
		assertFalse(ClassTree.spend(d, -1));
	}

	@Test
	void noPointsNoPurchase() {
		SorcererData d = withClass(Origins.COMBAT, 10);
		assertFalse(ClassTree.spend(d, 0));
	}

	@Test
	void bonusesReachDerivedAndResetClears() {
		SorcererData d = withClass(Origins.BARRIER, 10);
		d.level = 60;
		EnergyLogic.recomputeDerived(d);
		int before = d.costReductionBp;
		ClassTree.spend(d, 0);
		ClassTree.spend(d, 1);
		ClassTree.spend(d, 1);
		EnergyLogic.recomputeDerived(d);
		assertEquals(0.05f, d.classBonus[ClassTree.CONTROL_DUR], 1e-6);
		assertEquals(0.08f, d.classBonus[ClassTree.TECH_COST], 1e-6);
		assertEquals(before + 800, d.costReductionBp);
		ClassTree.reset(d);
		EnergyLogic.recomputeDerived(d);
		assertEquals(0f, d.classBonus[ClassTree.TECH_COST], 1e-6);
		assertEquals(before, d.costReductionBp);
	}

	@Test
	void everyClassHasValidTable() {
		for (int c = 1; c < Origins.CLASS_COUNT; c++) {
			for (int n = 0; n < ClassTree.NODES; n++) {
				int e = ClassTree.effect(c, n);
				assertTrue(e >= 0 && e < ClassTree.EFFECT_COUNT);
				float v = ClassTree.value(c, n);
				if (ClassTree.percent(e)) {
					assertTrue(v >= 0.03f && v <= 0.10f, "3–10% por ranque: classe " + c + " nó " + n);
				} else {
					assertEquals(1f, v);
				}
			}
		}
	}

	@Test
	void classChangeResetsTreeAndClassLevelSurvivesCopy() {
		SorcererData d = withClass(Origins.COMBAT, 10);
		d.level = 30;
		ClassTree.spend(d, 0);
		SorcererData copy = new SorcererData();
		copy.copyPersistentFrom(d);
		assertEquals(10, copy.classLevel);
		assertEquals(1, copy.treeRanks[0]);
		Origins.resetOrigin(d);
		assertEquals(0, d.classLevel);
		assertEquals(0, ClassTree.spentPoints(d));
	}
}
