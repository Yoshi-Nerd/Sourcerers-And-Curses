package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class InnateKitsTest {
	@Test
	void echoBonusCapsAtThreeStacks() {
		assertEquals(1f, InnateKits.echoMultiplier(0), 1e-6);
		assertEquals(1.4f, InnateKits.echoMultiplier(2), 1e-6);
		assertEquals(1.6f, InnateKits.echoMultiplier(9), 1e-6);
		assertEquals(1f, InnateKits.echoMultiplier(-1), 1e-6);
	}

	@Test
	void dieRecoilGrowsPerPlayerAndInumakiReducesIt() {
		assertEquals(4f, InnateKits.dieRecoil(0, 1f), 1e-6);
		assertEquals(7f, InnateKits.dieRecoil(2, 1f), 1e-6);
		assertEquals(7f * Origins.INUMAKI_BACKLASH_SCALE, InnateKits.dieRecoil(2, Origins.INUMAKI_BACKLASH_SCALE), 1e-5);
	}

	@Test
	void rhythmStacksExpiresAndScalesVibraslap() {
		int r = InnateKits.addRhythm(0, 0, 100);
		assertEquals(1, r);
		r = InnateKits.addRhythm(r, 200, 150);
		r = InnateKits.addRhythm(r, 200, 160);
		r = InnateKits.addRhythm(r, 200, 170);
		assertEquals(InnateKits.RHYTHM_MAX, r);
		assertEquals(0, InnateKits.rhythm(r, 200, 200), "Ritmo some quando vence");
		assertEquals(1, InnateKits.addRhythm(3, 200, 250), "Depois de vencer recomeça do 1");
		assertEquals(1, InnateKits.vibraslapTargets(0));
		assertEquals(3, InnateKits.vibraslapTargets(3));
		assertEquals(1.75f, InnateKits.rhythmMultiplier(3), 1e-6);
	}

	@Test
	void pyreAndSeedPayoffsScaleWithStacksAndCap() {
		assertEquals(0f, InnateKits.pyreDamage(0, 2f), 1e-6);
		assertEquals(2.5f * 5 * 2f, InnateKits.pyreDamage(8, 2f), 1e-6);
		assertEquals(2.5f * 3 * 1.5f, InnateKits.seedBloom(7, 1.5f), 1e-6);
		assertEquals(5f, InnateKits.seedHeal(10f), 1e-6);
		assertEquals(0f, InnateKits.seedHeal(-3f), 1e-6);
	}

	@Test
	void telegraphedAttacksGiveTimeToDodge() {
		assertTrue(InnateKits.ROOT_DELAY >= 10, "Raízes: ao menos 0,5 s de aviso");
		assertTrue(InnateKits.ERUPTION_DELAY < InnateKits.METEOR_DELAY);
		assertTrue(InnateKits.TELEGRAPH_MULT > 1f);
	}

	@Test
	void lineDistanceOnlyCountsPointsAlongTheBeam() {
		assertEquals(1.0, InnateKits.lineDist2(0, 0, 0, 1, 0, 0, 20, 5, 1, 0), 1e-9);
		assertEquals(Double.MAX_VALUE, InnateKits.lineDist2(0, 0, 0, 1, 0, 0, 20, -2, 0, 0));
		assertEquals(Double.MAX_VALUE, InnateKits.lineDist2(0, 0, 0, 1, 0, 0, 20, 21, 0, 0));
	}

	@Test
	void passiveSynergies() {
		assertEquals(InnateKits.ECHO_TICKS * 2, InnateKits.echoTicks(true));
		assertEquals(InnateKits.ECHO_TICKS, InnateKits.echoTicks(false));
		assertEquals(2, InnateKits.heatFirstStacks(true, false));
		assertEquals(1, InnateKits.heatFirstStacks(true, true), "só a primeira aplicação");
		assertEquals(1, InnateKits.heatFirstStacks(false, false));
		assertEquals(InnateKits.SEED_BLOOM_SUN_TICKS, InnateKits.seedBloomTicks(true, true));
		assertEquals(InnateKits.SEED_BLOOM_TICKS, InnateKits.seedBloomTicks(true, false));
		assertEquals(InnateKits.SEED_BLOOM_TICKS, InnateKits.seedBloomTicks(false, true));
	}

	/** Combo máximo (Eco ×3 + Morra!, Calor ×5 + Pira) não pode abater um jogador sozinho: teto de dano por combo. */
	@Test
	void maxComboStaysBelowOneShot() {
		float scale = 3.0f; // escala mágica generosa (CTL alto)
		float die = 12f * scale * InnateKits.echoMultiplier(InnateKits.ECHO_MAX);
		float pyre = InnateKits.pyreDamage(InnateKits.HEAT_MAX, scale) + 5f * scale * 0.5f;
		float seed = InnateKits.seedBloom(InnateKits.SEED_MAX, scale);
		assertTrue(die < 70f, "Morra! com Eco 3: " + die);
		assertTrue(pyre < 70f, "Pira com Calor 5: " + pyre);
		assertTrue(seed < 40f, "Semente 3: " + seed);
	}

	@Test
	void projectionFramesAndFreeze() {
		assertEquals(1, InnateKits.addStack(0, 0, 100, InnateKits.FRAMES_MAX));
		assertEquals(3, InnateKits.addStack(3, 500, 100, InnateKits.FRAMES_MAX), "teto de 3");
		assertEquals(1, InnateKits.addStack(3, 50, 100, InnateKits.FRAMES_MAX), "venceu: recomeça");
		assertEquals(15, InnateKits.freezeTicks(0, false));
		assertEquals(45, InnateKits.freezeTicks(3, false));
		assertEquals(22, InnateKits.freezeTicks(3, true), "Reforço corta pela metade");
		assertEquals(1.75f, InnateKits.framesMultiplier(3, InnateKits.MACH_PER_FRAME), 1e-6);
		assertEquals(160, InnateKits.framesTicks(true));
	}

	@Test
	void infinityDrainScalesAndPassiveHelps() {
		assertEquals(0, InnateKits.infinityDrain(0f, false));
		assertEquals(1500, InnateKits.infinityDrain(10f, false));
		assertEquals(1125, InnateKits.infinityDrain(10f, true));
	}

	@Test
	void bleedTicksDecayAndCapAtFive() {
		assertEquals(0f, InnateKits.bleedTick(0, 2f), 1e-6);
		assertEquals(0.6f * 5 * 2f, InnateKits.bleedTick(9, 2f), 1e-5);
		assertEquals(0.6f * (5 + 4 + 3 + 2 + 1), InnateKits.bleedTotal(5, 1f), 1e-5);
		assertTrue(InnateKits.bleedTotal(5, 3f) < 40f, "sangramento cheio não abate sozinho");
	}

	@Test
	void freeFamilyFormulas() {
		assertEquals(1.75f, InnateKits.resonanceMultiplier(3), 1e-6);
		assertEquals(2.25f, InnateKits.resonanceMultiplier(9), 1e-6, "teto de 5 pregos");
		assertEquals(300, InnateKits.nailTicks(true));
		assertEquals(6f, InnateKits.cleaveBonus(100f), 1e-6);
		assertEquals(InnateKits.CLEAVE_BONUS_CAP, InnateKits.cleaveBonus(1000f), 1e-6);
		assertEquals(1.3f, InnateKits.rushMultiplier(5f, 100f), 1e-6);
		assertEquals(1f, InnateKits.rushMultiplier(60f, 100f), 1e-6);
		assertEquals(160, InnateKits.ratioMarkTicks(true));
		assertEquals(120, InnateKits.barricadeTicks(true));
		assertTrue(InnateKits.flanked(0, 1, 0, -1), "alvo olha para longe do atirador");
		assertFalse(InnateKits.flanked(0, 1, 0, 1), "alvo olha para o atirador");
	}
}
