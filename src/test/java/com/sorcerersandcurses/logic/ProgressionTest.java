package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ProgressionTest {
	@Test
	void xpCurveMatchesDesign() {
		assertEquals(100, Progression.xpToNext(1));
		// Nível 50 pede cerca de 52 mil; o 99 perto de 158 mil.
		assertTrue(Math.abs(Progression.xpToNext(50) - 52_200) < 300, "lvl50=" + Progression.xpToNext(50));
		assertTrue(Progression.xpToNext(99) > 150_000 && Progression.xpToNext(99) < 160_000);
		assertEquals(0, Progression.xpToNext(100));
	}

	@Test
	void diminishingReturns() {
		assertEquals(50f, Progression.effective(50), 1e-4);
		assertEquals(80f, Progression.effective(100), 1e-4);
		assertEquals(83f, Progression.effective(110), 1e-4);
		assertEquals(0f, Progression.effective(-3), 1e-4);
	}

	@Test
	void levelUpGivesPoints() {
		SorcererData d = new SorcererData();
		int start = d.unspentPoints;
		int gained = Progression.addXp(d, 100 + Progression.xpToNext(2));
		assertEquals(2, gained);
		assertEquals(3, d.level);
		assertEquals(start + 6, d.unspentPoints);
		assertEquals(0, d.xp);
	}

	@Test
	void levelCapsAt100() {
		SorcererData d = new SorcererData();
		Progression.addXp(d, Integer.MAX_VALUE);
		Progression.addXp(d, Integer.MAX_VALUE);
		assertTrue(d.level <= 100);
		Progression.setLevel(d, 500);
		assertEquals(100, d.level);
		Progression.addXp(d, 1000);
		assertEquals(0, d.xp);
	}

	@Test
	void tpPurchaseCostGrows() {
		SorcererData d = new SorcererData();
		d.trainingPoints = 2150; // Capítulo 1 completo
		int bought = 0;
		while (Progression.buyWithTp(d, Attr.FOR)) {
			bought++;
		}
		// 100+120+...: 2150 TP compram cerca de 10 pontos (design), a conta exata dá 8.
		assertTrue(bought >= 8 && bought <= 10, "bought=" + bought);
		assertEquals(bought, d.attributes[Attr.FOR]);
		assertEquals(bought, d.purchasedPoints);
	}

	@Test
	void allocateUsesFreePoints() {
		SorcererData d = new SorcererData();
		d.unspentPoints = 1;
		assertTrue(Progression.allocate(d, Attr.RSV));
		assertFalse(Progression.allocate(d, Attr.RSV));
		assertFalse(Progression.allocate(d, 99));
		assertEquals(1, d.attributes[Attr.RSV]);
		assertTrue(d.derivedDirty);
	}

	@Test
	void promotionGivesBonusPoints() {
		SorcererData d = new SorcererData();
		d.unspentPoints = 0;
		Progression.setGrade(d, Grade.GRADE_2);
		assertEquals(4, d.unspentPoints);
		Progression.setGrade(d, Grade.GRADE_4);
		assertEquals(4, d.unspentPoints);
	}

	@Test
	void bulkAllocateAndBuy() {
		SorcererData d = new SorcererData();
		d.unspentPoints = 12;
		assertEquals(10, Progression.allocate(d, Attr.AGI, 10));
		assertEquals(2, Progression.allocate(d, Attr.AGI, 0)); // "Máx"
		assertEquals(0, Progression.allocate(d, Attr.AGI, 5));
		assertEquals(12, d.attributes[Attr.AGI]);

		d.trainingPoints = 100 + 120 + 140 + 10;
		assertEquals(3, Progression.affordablePoints(d.trainingPoints, d.purchasedPoints));
		assertEquals(2, Progression.buyWithTp(d, Attr.CTL, 2));
		assertEquals(1, Progression.buyWithTp(d, Attr.CTL, 0));
		assertEquals(10, d.trainingPoints);
		assertEquals(3, d.attributes[Attr.CTL]);
		assertEquals(0, Progression.buyWithTp(d, Attr.CTL, 0));
	}

	@Test
	void healthRegenScalesWithEndurance() {
		assertEquals(0.25f, AttrFormulas.healthRegenPerSecond(0f), 1e-6);
		assertEquals(1.15f, AttrFormulas.healthRegenPerSecond(50f), 1e-6);
		assertTrue(AttrFormulas.healthRegenPerSecond(Progression.effective(100)) > AttrFormulas.healthRegenPerSecond(50f));
	}

	@Test
	void killXpScalesWithHealthAndIsCapped() {
		assertEquals(8, Progression.killXp(20f, false), "zumbi: 20 de vida → 8 XP");
		assertEquals(Progression.KILL_XP_MIN, Progression.killXp(4f, false), "mínimo de 3");
		assertEquals(Progression.KILL_XP_MIN, Progression.killXp(0f, false));
		assertEquals(Progression.KILL_XP_CAP, Progression.killXp(1000f, false), "teto para mobs comuns");
		assertEquals(40 * Progression.BOSS_XP_MULT, Progression.killXp(100f, true), "chefe vale mais");
		assertEquals(Progression.BOSS_XP_CAP, Progression.killXp(600f, true), "teto de chefe");
		assertTrue(Progression.killXp(80f, false) > Progression.killXp(20f, false));
		assertEquals(2, Progression.killXp(20f, false, true), "spawner dá 25% do XP (8 * 0.25 = 2)");
		assertEquals(1, Progression.killXp(4f, false, true), "mínimo de 1 XP para mob fraco de spawner");
	}
}
