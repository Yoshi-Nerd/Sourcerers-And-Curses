package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LimitlessOrbLogicTest {
	@Test
	void puxaoCresceAoChegarPertoENaoPassaDoCentro() {
		assertEquals(0f, LimitlessOrbLogic.pullStrength(10f), 1e-5);
		assertEquals(0f, LimitlessOrbLogic.pullStrength(12f), 1e-5);
		float far = LimitlessOrbLogic.pullStrength(9f);
		float mid = LimitlessOrbLogic.pullStrength(5f);
		float near = LimitlessOrbLogic.pullStrength(2f);
		assertTrue(far > 0f && far < mid && mid < near, far + " < " + mid + " < " + near);
		assertTrue(LimitlessOrbLogic.pullStrength(0.4f) <= 0.2f + 1e-5, "não atravessa o centro");
		assertTrue(near <= LimitlessOrbLogic.BLUE_PULL_MAX);
	}

	@Test
	void esmagamentoEImplosao() {
		assertTrue(LimitlessOrbLogic.crushTick(0));
		assertFalse(LimitlessOrbLogic.crushTick(1));
		assertTrue(LimitlessOrbLogic.crushTick(LimitlessOrbLogic.CRUSH_INTERVAL));
		int implode = LimitlessOrbLogic.BLUE_TICKS - LimitlessOrbLogic.IMPLODE_TICKS;
		assertTrue(LimitlessOrbLogic.implodeTick(implode));
		assertFalse(LimitlessOrbLogic.implodeTick(implode - 1));
		assertFalse(LimitlessOrbLogic.crushTick(implode), "a implosão substitui o esmagamento");
		assertEquals(1f, LimitlessOrbLogic.blueScale(40f), 1e-4);
		assertEquals(0f, LimitlessOrbLogic.blueScale(LimitlessOrbLogic.BLUE_TICKS - 1), 1e-4);
		assertTrue(LimitlessOrbLogic.blueScale(implode + 2) < 1f);
	}

	@Test
	void vermelhoEmpurraEMarcaAmplifica() {
		assertEquals(LimitlessOrbLogic.RED_KNOCKBACK, LimitlessOrbLogic.knockback(0f), 1e-5);
		assertEquals(LimitlessOrbLogic.RED_KNOCKBACK * 0.5f, LimitlessOrbLogic.knockback(LimitlessOrbLogic.RED_REPEL_RADIUS), 1e-5);
		assertEquals(0f, LimitlessOrbLogic.knockback(LimitlessOrbLogic.RED_REPEL_RADIUS + 0.1f), 1e-5);
		assertEquals(14f, LimitlessOrbLogic.redDamage(10f, true), 1e-4);
		assertEquals(10f, LimitlessOrbLogic.redDamage(10f, false), 1e-4);
		assertTrue(LimitlessOrbLogic.RED_IMPACT_TICKS >= LimitlessOrbLogic.WALL_WINDOW, "a entidade vive a janela de parede");
		assertTrue(LimitlessOrbLogic.RED_STEP < LimitlessOrbLogic.RED_HIT_RADIUS * 2f, "passo não pula alvos");
	}

	@Test
	void aneisDeChoqueEscalonados() {
		assertEquals(0f, LimitlessOrbLogic.shockRingRadius(1, 1f), 1e-5);
		assertTrue(LimitlessOrbLogic.shockRingRadius(0, 1f) > 0f);
		assertTrue(LimitlessOrbLogic.shockRingRadius(2, 30f) > LimitlessOrbLogic.shockRingRadius(0, 30f));
	}
}
