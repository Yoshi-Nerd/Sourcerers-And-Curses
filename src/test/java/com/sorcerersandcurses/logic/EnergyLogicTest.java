package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EnergyLogicTest {
	private static SorcererData unlocked() {
		SorcererData d = new SorcererData();
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		EnergyLogic.recomputeDerived(d);
		return d;
	}

	@Test
	void maxEnergyAndCostFromAttributes() {
		SorcererData d = unlocked();
		assertEquals(10000, d.maxEnergy);
		d.attributes[Attr.RSV] = 10;
		d.attributes[Attr.CTL] = 75;
		EnergyLogic.recomputeDerived(d);
		assertEquals(28000, d.maxEnergy); // 100 + 18*10
		// Controle não reduz mais custo de técnicas (apenas a árvore de classe reduz).
		assertEquals(0, d.costReductionBp);
		assertTrue(d.regenMultiplier > 1f);
		d.attributes[Attr.CTL] = 200;
		EnergyLogic.recomputeDerived(d);
		assertEquals(0, d.costReductionBp);
		assertEquals(10000, EnergyLogic.realCost(d, 10000));
	}

	@Test
	void lockedEnergyDoesNothing() {
		SorcererData d = new SorcererData();
		EnergyLogic.update(d, 100);
		assertEquals(0, d.energy);
	}

	@Test
	void regenOutOfCombatIsTwoPercentPerSecond() {
		SorcererData d = unlocked();
		for (int i = 0; i < 4; i++) {
			EnergyLogic.update(d, 1000 + i * 5L);
		}
		assertEquals(200, d.energy); // 2% de 10000 em 1 s
	}

	@Test
	void regenInCombatAndConcentration() {
		SorcererData d = unlocked();
		EnergyLogic.onCombatHit(d, 1000, true);
		for (int i = 0; i < 4; i++) {
			EnergyLogic.update(d, 1000 + i * 5L);
		}
		assertEquals(50, d.energy);
		d.concentrating = true;
		d.energy = 0;
		for (int i = 0; i < 4; i++) {
			EnergyLogic.update(d, 1000 + i * 5L);
		}
		assertEquals(200, d.energy);
	}

	@Test
	void reinforcementDrainsAndTurnsOff() {
		SorcererData d = unlocked();
		EnergyLogic.onCombatHit(d, 0, true); // em combate: regen 0,5%/s < dreno 1%/s
		d.energy = 60;
		d.reinforcing = true;
		long now = 0;
		while (d.reinforcing && now < 2000) {
			EnergyLogic.update(d, now);
			now += 5;
		}
		assertFalse(d.reinforcing);
		assertTrue(now < 2000);
	}

	@Test
	void overloadAfterSpendingEightyPercent() {
		SorcererData d = unlocked();
		d.energy = d.maxEnergy;
		long now = 10_000;
		assertTrue(EnergyLogic.trySpend(d, 4000, now));
		assertFalse(d.overloaded(now));
		assertTrue(EnergyLogic.trySpend(d, 4100, now + 60));
		assertTrue(d.overloaded(now + 60));
		assertEquals(now + 60 + 300, d.overloadUntil);
		assertEquals(now + 60 + 200, d.regenPenaltyUntil);
	}

	@Test
	void spendingOutsideWindowDoesNotOverload() {
		SorcererData d = unlocked();
		d.energy = d.maxEnergy;
		assertTrue(EnergyLogic.trySpend(d, 4500, 0));
		d.energy = d.maxEnergy;
		assertTrue(EnergyLogic.trySpend(d, 4500, 20 * 11));
		assertFalse(d.overloaded(20 * 11));
		assertFalse(EnergyLogic.trySpend(d, 999_999, 300));
	}

	@Test
	void momentumGrowsCapsAndDecays() {
		SorcererData d = unlocked();
		for (int i = 0; i < 40; i++) {
			EnergyLogic.onCombatHit(d, 0, true);
		}
		assertEquals(SorcererData.MOMENTUM_MAX, d.momentum);
		assertEquals(1.3f, EnergyLogic.consumeMomentum(d), 1e-6);
		assertEquals(0, d.momentum);
		d.momentum = 100;
		EnergyLogic.update(d, 10_000);
		assertEquals(94, d.momentum);
	}

	@Test
	void syncOnlyWhenMeaningful() {
		SorcererData d = unlocked();
		d.energy = 5000;
		int state = EnergyLogic.stateBits(d, 0);
		assertTrue(EnergyLogic.shouldSync(d, 0, state));
		EnergyLogic.markSent(d, 0, state);
		d.energy += 50; // 0,5%
		assertFalse(EnergyLogic.shouldSync(d, 5, state));
		assertTrue(EnergyLogic.shouldSync(d, 20, state));
		d.energy += 200; // >1%
		assertTrue(EnergyLogic.shouldSync(d, 6, state));
		EnergyLogic.markSent(d, 6, state);
		d.reinforcing = true;
		assertTrue(EnergyLogic.shouldSync(d, 7, EnergyLogic.stateBits(d, 7)));
	}

	@Test
	void reinforcementDrainsEvenOutOfCombat() {
		// Relatado: fora de combate a energia parava perto de 99% com o reforço ligado.
		SorcererData d = unlocked();
		d.energy = d.maxEnergy;
		d.reinforcing = true;
		for (long now = 0; now < 20 * 10; now += 5) {
			EnergyLogic.update(d, now);
			assertTrue(d.energy <= d.maxEnergy);
		}
		// 10 s a 1%/s = 10% gastos
		assertEquals(d.maxEnergy * 90 / 100, d.energy);
		for (long now = 200; now < 20 * 200 && d.reinforcing; now += 5) {
			EnergyLogic.update(d, now);
		}
		assertFalse(d.reinforcing, "reforço deveria desligar ao esvaziar");
		int empty = d.energy;
		EnergyLogic.update(d, 20 * 300);
		assertTrue(d.energy > empty, "regeneração volta quando o reforço desliga");
	}

	@Test
	void energyNeverExceedsMaxWhileConcentrating() {
		SorcererData d = unlocked();
		d.attributes[Attr.CTL] = 200;
		EnergyLogic.recomputeDerived(d);
		d.energy = d.maxEnergy - 1;
		d.concentrating = true;
		for (long now = 0; now < 2000; now += 5) {
			EnergyLogic.update(d, now);
			assertTrue(d.energy <= d.maxEnergy);
		}
		assertEquals(d.maxEnergy, d.energy);
	}

	@Test
	void instituteSafeZoneDoublesOutOfCombatRegen() {
		SorcererData outside = unlocked();
		SorcererData inside = unlocked();
		inside.lastRegion = 1;
		EnergyLogic.update(outside, 100);
		EnergyLogic.update(inside, 100);
		assertEquals(outside.energy * 2, inside.energy, "regeneração de EA no Instituto é 2x fora de combate");
	}
}
