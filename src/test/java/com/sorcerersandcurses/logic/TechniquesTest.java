package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TechniquesTest {
	private static SorcererData unlocked() {
		SorcererData d = new SorcererData();
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		EnergyLogic.recomputeDerived(d);
		d.energy = d.maxEnergy;
		return d;
	}

	@Test
	void fundamentalsKnownFromStart() {
		SorcererData d = new SorcererData();
		assertTrue(Techniques.knows(d, Techniques.REINFORCE));
		assertTrue(Techniques.knows(d, Techniques.PULSE));
		assertTrue(Techniques.knows(d, Techniques.DODGE));
		assertFalse(Techniques.knows(d, Techniques.DIVERGENT_FIST));
		assertFalse(Techniques.knows(d, Techniques.NONE));
		Techniques.learn(d, Techniques.DIVERGENT_FIST, true);
		assertTrue(Techniques.knows(d, Techniques.DIVERGENT_FIST));
		// Esquecer um fundamento não tem efeito.
		Techniques.learn(d, Techniques.PULSE, false);
		assertTrue(Techniques.knows(d, Techniques.PULSE));
	}

	@Test
	void masteryLevelsAndProgress() {
		assertEquals(1, Techniques.masteryLevel(0));
		assertEquals(1, Techniques.masteryLevel(99));
		assertEquals(2, Techniques.masteryLevel(100));
		assertEquals(3, Techniques.masteryLevel(300));
		assertEquals(4, Techniques.masteryLevel(700));
		assertEquals(5, Techniques.masteryLevel(1500));
		assertEquals(5, Techniques.masteryLevel(Integer.MAX_VALUE));
		assertEquals(0.5f, Techniques.masteryProgress(50), 1e-6);
		assertEquals(1f, Techniques.masteryProgress(5000), 1e-6);
		for (int level = 1; level <= Techniques.MAX_MASTERY; level++) {
			assertEquals(level, Techniques.masteryLevel(Techniques.xpForLevel(level)));
		}

		SorcererData d = new SorcererData();
		assertEquals(0, Techniques.addMasteryXp(d, Techniques.PULSE, 99));
		assertEquals(2, Techniques.addMasteryXp(d, Techniques.PULSE, 1));
		assertTrue(d.techDirty);
	}

	@Test
	void masteryEffects() {
		// III: custo −10%, V: recarga −20%; potência +5% por nível.
		assertEquals(800, Techniques.cost(Techniques.PULSE, 0, 1));
		assertEquals(720, Techniques.cost(Techniques.PULSE, 0, 3));
		assertEquals(440 * 9 / 10, Techniques.cost(Techniques.PULSE, 4500, 3)); // CTL no teto + maestria III
		assertEquals(12, Techniques.cooldown(Techniques.PULSE, 4));
		assertEquals(9, Techniques.cooldown(Techniques.PULSE, 5));
		assertEquals(24, Techniques.cooldown(Techniques.DODGE, 5));
		assertEquals(1.2f, Techniques.potency(5), 1e-6);
		assertEquals(0.15f, Techniques.reinforceBonus(1), 1e-6);
		assertEquals(0.25f, Techniques.reinforceBonus(5), 1e-6);
		assertEquals(90, Techniques.reinforceDrainBp(3));
	}

	@Test
	void impactWindowScalesAndCaps() {
		SorcererData d = unlocked();
		assertEquals(3, Techniques.impactWindow(d, 0));
		d.attributes[Attr.CTL] = 40;
		d.attributes[Attr.PER] = 40;
		EnergyLogic.recomputeDerived(d);
		assertEquals(5, Techniques.impactWindow(d, 0));
		d.attributes[Attr.CTL] = 300;
		d.attributes[Attr.PER] = 300;
		EnergyLogic.recomputeDerived(d);
		assertEquals(Techniques.IMPACT_MAX_WINDOW, Techniques.impactWindow(d, 0));
		d.focusUntil = 100;
		assertEquals(Techniques.IMPACT_MAX_WINDOW + Techniques.FOCUS_WINDOW_BONUS, Techniques.impactWindow(d, 50));
	}

	@Test
	void impactInsideWindowOnly() {
		SorcererData d = unlocked();
		d.energy = 5000;
		d.reinforcing = true;
		Techniques.onReinforceActivated(d, 100);
		assertFalse(Techniques.tryImpact(d, 104), "fora da janela de 3 ticks");

		Techniques.onReinforceActivated(d, 200);
		assertTrue(Techniques.tryImpact(d, 203));
		assertEquals(6000, d.energy, "devolve 10% da máxima");
		assertFalse(Techniques.tryImpact(d, 203), "um Impacto por ativação");
		assertTrue(Techniques.consumeImpact(d, 203));
		assertFalse(Techniques.consumeImpact(d, 203), "crítico consumido uma vez");

		d.reinforcing = false;
		Techniques.onReinforceActivated(d, 300);
		assertFalse(Techniques.tryImpact(d, 300), "sem reforço ligado não há Impacto");
	}

	@Test
	void threeImpactsInARowGiveFocus() {
		SorcererData d = unlocked();
		d.reinforcing = true;
		for (int i = 0; i < 2; i++) {
			Techniques.onReinforceActivated(d, 100 + i * 10);
			assertTrue(Techniques.tryImpact(d, 101 + i * 10));
		}
		// Janela perdida: a sequência zera.
		Techniques.onReinforceActivated(d, 200);
		Techniques.onReinforceActivated(d, 210);
		assertEquals(0, d.impactStreak);
		for (int i = 0; i < 3; i++) {
			Techniques.onReinforceActivated(d, 300 + i * 10);
			assertTrue(Techniques.tryImpact(d, 300 + i * 10));
		}
		assertEquals(0, d.impactStreak);
		assertEquals(320 + Techniques.FOCUS_TICKS, d.focusUntil);
		assertTrue((EnergyLogic.stateBits(d, 321) & EnergyLogic.STATE_FOCUS) != 0);
	}

	@Test
	void reinforceDrainDropsWithMastery() {
		SorcererData d = unlocked();
		d.reinforcing = true;
		d.combatUntil = Long.MAX_VALUE;
		int before = d.energy;
		EnergyLogic.update(d, 5);
		int drainI = before - d.energy;
		assertEquals(25, drainI); // 1%/s de 10000 a cada 5 ticks

		SorcererData m = unlocked();
		m.reinforcing = true;
		m.combatUntil = Long.MAX_VALUE;
		m.masteryXp[Techniques.REINFORCE] = Techniques.xpForLevel(3);
		before = m.energy;
		EnergyLogic.update(m, 5);
		assertEquals(22, before - m.energy); // 0,9%/s
	}

	@Test
	void pulseDamageScales() {
		SorcererData d = unlocked();
		assertEquals(5f, Techniques.pulseDamage(d, 1f), 1e-6);
		d.attributes[Attr.CTL] = 20;
		d.attributes[Attr.RSV] = 20;
		EnergyLogic.recomputeDerived(d);
		// 5 + 0,3 × 20 + 0,05 × 20 = 12
		assertEquals(12f, Techniques.pulseDamage(d, 1f), 1e-5);
		assertEquals(15.6f, Techniques.pulseDamage(d, 1.3f), 1e-4);
	}

	@Test
	void blockReductionScalesWithResAndIsCapped() {
		assertEquals(0.30f, Techniques.blockReduction(0f), 1e-6);
		assertEquals(0.60f, Techniques.blockReduction(50f), 1e-6);
		assertEquals(0.75f, Techniques.blockReduction(75f), 1e-6);
		assertEquals(0.75f, Techniques.blockReduction(500f), 1e-6);
		assertTrue(Techniques.blockReduction(Float.MAX_VALUE) < 1f, "nunca bloqueia 100%");
	}

	@Test
	void reinforceGivesTemporaryPhysicalPoints() {
		assertEquals(2, Techniques.reinforceAttrBonus(1, 0f));
		assertEquals(6, Techniques.reinforceAttrBonus(5, 0f));
		assertEquals(4, Techniques.reinforceAttrBonus(1, 25f));
		SorcererData d = unlocked();
		d.attributes[Attr.FOR] = 10;
		d.reinforcing = true;
		EnergyLogic.recomputeDerived(d);
		assertEquals(2, d.reinforceAttrBonus);
		assertEquals(12f, d.effective[Attr.FOR], 1e-6);
		assertEquals(2f, d.effective[Attr.RES], 1e-6);
		assertEquals(2f, d.effective[Attr.AGI], 1e-6);
		assertEquals(0f, d.effective[Attr.RSV], 1e-6);
		assertEquals(0f, d.effective[Attr.CTL], 1e-6);
		// Somado antes do retorno decrescente: 50 + 2 = 52 → 50 + 2 × 0,6.
		d.attributes[Attr.FOR] = 50;
		EnergyLogic.recomputeDerived(d);
		assertEquals(51.2f, d.effective[Attr.FOR], 1e-4);
		d.reinforcing = false;
		EnergyLogic.recomputeDerived(d);
		assertEquals(0, d.reinforceAttrBonus);
		assertEquals(50f, d.effective[Attr.FOR], 1e-6);
	}

	@Test
	void focusIsLostWhenImpactWindowExpires() {
		SorcererData d = unlocked();
		d.reinforcing = true;
		d.focusUntil = 1000;
		d.impactStreak = 2;
		Techniques.onReinforceActivated(d, 100);
		int window = Techniques.impactWindow(d, 100);
		assertFalse(Techniques.expireImpactWindow(d, 100 + window), "ainda dentro da janela");
		assertTrue(Techniques.expireImpactWindow(d, 101 + window), "janela passou sem acerto: perde o Foco");
		assertEquals(0, d.focusUntil);
		assertEquals(0, d.impactStreak);
		assertFalse(Techniques.expireImpactWindow(d, 200), "só uma vez por janela");

		// Com acerto na janela, nada se perde.
		d.focusUntil = 1000;
		Techniques.onReinforceActivated(d, 300);
		assertTrue(Techniques.tryImpact(d, 301));
		assertFalse(Techniques.expireImpactWindow(d, 400));
		assertEquals(1000, d.focusUntil);
	}

	@Test
	void dashStrikeWindow() {
		SorcererData d = unlocked();
		assertFalse(Techniques.tryDashStrike(d, 50));
		Techniques.onForwardDodge(d, 100);
		assertFalse(Techniques.tryDashStrike(d, 100 + Techniques.DASH_STRIKE_WINDOW), "fora da janela");
		Techniques.onForwardDodge(d, 200);
		assertTrue(Techniques.tryDashStrike(d, 205));
		assertTrue(Techniques.consumeDashStrike(d, 205));
		assertFalse(Techniques.consumeDashStrike(d, 205), "consumido uma vez");
		assertFalse(Techniques.tryDashStrike(d, 206), "um golpe por esquiva");
	}
}
