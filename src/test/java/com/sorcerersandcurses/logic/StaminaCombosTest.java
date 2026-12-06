package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StaminaCombosTest {
	private static SorcererData fresh() {
		SorcererData d = new SorcererData();
		EnergyLogic.recomputeDerived(d);
		d.stamina = d.maxStamina;
		return d;
	}

	@Test
	void maxStaminaFromAttributes() {
		SorcererData d = fresh();
		assertEquals(10000, d.maxStamina);
		d.attributes[Attr.AGI] = 20;
		d.attributes[Attr.RES] = 10;
		EnergyLogic.recomputeDerived(d);
		assertEquals(10000 + 3000 + 800, d.maxStamina); // 100 + 1.5*20 + 0.8*10
	}

	@Test
	void meleeCostScalesWithDamageAndCaps() {
		assertEquals(400 + 240, Stamina.meleeCost(4f, false));
		assertEquals(400 + 240 + Stamina.HEAVY_EXTRA, Stamina.meleeCost(4f, true));
		assertEquals(Stamina.LIGHT_CAP, Stamina.meleeCost(1000f, false));
	}

	@Test
	void exhaustedHitIsWeakAndEmptiesBar() {
		SorcererData d = fresh();
		assertEquals(1f, Stamina.payMelee(d, 4f, false, 10));
		assertEquals(10000 - 640, d.stamina);
		d.stamina = 100;
		assertEquals(Stamina.EXHAUSTED_MULTIPLIER, Stamina.payMelee(d, 4f, false, 11));
		assertEquals(0, d.stamina);
	}

	@Test
	void regenAfterDelayAndNotWhileBlocking() {
		SorcererData d = fresh();
		Stamina.trySpend(d, 5000, 100);
		Stamina.update(d, 105);
		assertEquals(5000, d.stamina, "ainda no atraso");
		Stamina.update(d, 100 + Stamina.REGEN_DELAY);
		assertEquals(5000 + Stamina.REGEN_OUT_OF_COMBAT / 4, d.stamina);
		d.blocking = true;
		int before = d.stamina;
		Stamina.update(d, 200);
		assertEquals(before, d.stamina, "bloqueando não regenera");
	}

	@Test
	void guardBreaksWhenStaminaRunsOutBlocking() {
		SorcererData d = fresh();
		d.blocking = true;
		assertFalse(Stamina.blockHit(d, 4f, 10));
		assertEquals(10000 - Stamina.blockCost(4f), d.stamina);
		d.stamina = 500;
		assertTrue(Stamina.blockHit(d, 4f, 11));
		assertTrue(d.guardBroken);
		assertFalse(d.blocking);
		assertFalse(Stamina.canBlock(d));
		d.stamina = d.maxStamina - 1;
		Stamina.update(d, 12);
		assertTrue(d.guardBroken, "só volta com a barra cheia");
		d.stamina = d.maxStamina;
		Stamina.update(d, 13);
		assertFalse(d.guardBroken);
		assertTrue(Stamina.canBlock(d));
	}

	@Test
	void parryWindowAndRearm() {
		SorcererData d = fresh();
		d.blocking = true;
		Techniques.onBlockStart(d, 100);
		assertTrue(Techniques.canParry(d, 100 + Techniques.PARRY_WINDOW));
		assertFalse(Techniques.canParry(d, 101 + Techniques.PARRY_WINDOW));
		Techniques.onParry(d, 42, 102);
		assertFalse(Techniques.canParry(d, 102), "uma aparada por bloqueio");
		assertFalse(Techniques.consumeParryPunish(d, 7, 103), "outro alvo");
		assertTrue(Techniques.consumeParryPunish(d, 42, 103));
		assertFalse(Techniques.consumeParryPunish(d, 42, 104), "consumida");

		// Soltar e apertar de novo rápido demais não arma a aparada.
		Techniques.onBlockEnd(d, 110);
		Techniques.onBlockStart(d, 112);
		assertFalse(Techniques.canParry(d, 112));
		Techniques.onBlockEnd(d, 113);
		Techniques.onBlockStart(d, 113 + Techniques.PARRY_REARM_TICKS);
		assertTrue(Techniques.canParry(d, 113 + Techniques.PARRY_REARM_TICKS));
	}

	@Test
	void combosMatchLongestSuffix() {
		SorcererData d = fresh();
		long t = 100;
		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(Combos.RUPTURE, Combos.registerHit(d, Combos.HEAVY, t++));
		assertEquals(0, d.comboLen, "fechar o combo zera a sequência");
		assertEquals(3, d.comboHits);

		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(Combos.RISING, Combos.registerHit(d, Combos.HEAVY, t++), "L L L F vence L L F");

		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(-1, Combos.registerHit(d, Combos.HEAVY, t++));
		assertEquals(Combos.HAMMER, Combos.registerHit(d, Combos.HEAVY, t++));

		assertEquals(-1, Combos.registerHit(d, Combos.HEAVY, t++));
		assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, t++));
		assertEquals(Combos.FLOW, Combos.registerHit(d, Combos.LIGHT, t++));
	}

	@Test
	void comboTimesOut() {
		SorcererData d = fresh();
		Combos.registerHit(d, Combos.LIGHT, 100);
		Combos.registerHit(d, Combos.LIGHT, 110);
		assertEquals(-1, Combos.registerHit(d, Combos.HEAVY, 111 + Combos.TIMEOUT), "pausa longa zera a sequência");
		assertEquals(1, d.comboLen);
		assertEquals(1, d.comboHits);
	}

	@Test
	void bufferKeepsLastFourHits() {
		SorcererData d = fresh();
		for (int i = 0; i < 6; i++) {
			assertEquals(-1, Combos.registerHit(d, Combos.LIGHT, 100 + i));
		}
		assertEquals(Combos.MAX_LENGTH - 1 + 1, d.comboLen);
		assertEquals(Combos.RISING, Combos.registerHit(d, Combos.HEAVY, 110));
	}
}
