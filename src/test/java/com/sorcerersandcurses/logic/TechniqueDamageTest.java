package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TechniqueDamageTest {
	private static SorcererData plain(int ctl, int rsv) {
		SorcererData d = new SorcererData();
		d.attributes[Attr.CTL] = ctl;
		d.attributes[Attr.RSV] = rsv;
		EnergyLogic.recomputeDerived(d);
		return d;
	}

	@Test
	void controlRaisesMagicScaling() {
		SorcererData d = plain(0, 0);
		assertEquals(1f, TechniqueDamage.magic(d), 1e-6);
		d = plain(20, 10);
		// 1 + 20 × 0,045 + 10 × 0,008
		assertEquals(1.98f, TechniqueDamage.magic(d), 1e-5);
	}

	@Test
	void pulseAndFistFormulas() {
		SorcererData d = plain(10, 20);
		assertEquals(5f + 3f + 1f, TechniqueDamage.pulse(d, 1f), 1e-5);
		assertEquals(Techniques.FIST_RATIO, TechniqueDamage.fistRatio(d), 1e-5, "Punho Divergente não escala com CTL");
		d.effective[Attr.FOR] = 10;
		assertEquals(Techniques.FIST_RATIO * 1.15f, TechniqueDamage.fistRatio(d), 1e-5);
		assertEquals(0.8f, Techniques.FIST_RATIO, 1e-6);
	}

	@Test
	void averageUsesBaseScaleMasteryAndTree() {
		SorcererData d = plain(20, 0);
		int speech = Techniques.innateTech(Origins.CURSED_SPEECH, 0);
		float base = TechniqueDamage.base(speech);
		assertTrue(base > 0f);
		float avg = TechniqueDamage.average(d, speech, 0f);
		assertEquals(base * 1.9f * Origins.areaMultiplier(d), avg, 1e-4);

		d.masteryXp[Techniques.masteryRoot(speech)] = Techniques.xpForLevel(Techniques.MAX_MASTERY);
		assertTrue(TechniqueDamage.average(d, speech, 0f) > avg, "maestria aumenta o dano");

		// fundamentos e técnicas sem dano
		assertEquals(0f, TechniqueDamage.average(d, Techniques.REINFORCE, 5f));
		assertEquals(5f * TechniqueDamage.fistRatio(d), TechniqueDamage.average(d, Techniques.DIVERGENT_FIST, 5f), 1e-5);
	}

	@Test
	void zonesHavePerSecond() {
		SorcererData d = plain(0, 0);
		int wall = Techniques.innateTech(Origins.DISASTER_FLAMES, 3);
		assertEquals(TechniqueDamage.ZONE, TechniqueDamage.mode(wall));
		assertEquals(TechniqueDamage.average(d, wall, 0f) * 2f, TechniqueDamage.perSecond(d, wall, 0f), 1e-5);
		assertEquals(0f, TechniqueDamage.perSecond(d, Techniques.PULSE, 0f));
	}

	@Test
	void everyInnateHasModeAndDamageMatchesMode() {
		SorcererData d = plain(10, 10);
		for (int t = 0; t < Techniques.COUNT; t++) {
			if (TechniqueDamage.mode(t) == TechniqueDamage.NONE) {
				assertEquals(0f, TechniqueDamage.average(d, t, 0f), "técnica " + t);
			} else if (Techniques.isInnate(t)) {
				assertTrue(TechniqueDamage.average(d, t, 0f) > 0f, "técnica " + t);
			}
		}
	}

	@Test
	void clansAddStartingAttributesAndResetRemovesThem() {
		for (int clan = 0; clan < Origins.CLAN_COUNT; clan++) {
			SorcererData d = new SorcererData();
			assertTrue(Origins.createOrigin(d, Origins.HUMAN, clan, 0f, 0f));
			for (int a = 0; a < Attr.COUNT; a++) {
				assertEquals(Origins.RACE_START[Origins.HUMAN][a] + Origins.CLAN_START[clan][a], d.attributes[a],
						"clã " + clan + " atributo " + a);
			}
			Origins.resetOrigin(d);
			for (int a = 0; a < Attr.COUNT; a++) {
				assertEquals(0, d.attributes[a]);
			}
		}
		assertArrayEquals(new int[] {0, 0, 0, 2, 3, 1}, Origins.CLAN_START[Origins.GOJO]);
	}
	@Test
	void costGrowsWithDamageScaleAndControl() {
		SorcererData d = new SorcererData();
		assertEquals(1f, TechniqueDamage.costScale(d, Techniques.PULSE), 1e-6f, "sem atributos, custo base");
		assertEquals(1f, TechniqueDamage.costScale(d, Techniques.REINFORCE), 1e-6f);
		assertEquals(Techniques.cost(Techniques.PULSE, 0, 1), Techniques.cost(d, Techniques.PULSE));
		d.effective[Attr.CTL] = 20f;
		// Pulso: (5 + 6) / 5 = 2,2 → custo × (1 + 1,2 × 0,85 + 20 × 0,02) = × 2,42
		assertEquals(2.42f, TechniqueDamage.costScale(d, Techniques.PULSE), 1e-4f);
		assertEquals(Math.round(Techniques.cost(Techniques.PULSE, 0, 1) * 2.42f), Techniques.cost(d, Techniques.PULSE));
		assertEquals(1f, TechniqueDamage.costScale(d, Techniques.DODGE), 1e-6f, "esquiva não escala custo");
		assertEquals(1f, TechniqueDamage.costScale(d, Techniques.REINFORCE), 1e-6f, "reforço não escala custo");
		d.effective[Attr.CTL] = 1000f;
		assertEquals(TechniqueDamage.COST_SCALE_CAP, TechniqueDamage.costScale(d, Techniques.PULSE), 1e-6f, "teto");
	}
}
