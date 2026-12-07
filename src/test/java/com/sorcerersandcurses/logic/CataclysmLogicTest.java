package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CataclysmLogicTest {
	@Test
	void meteoroCaiAcelerandoNoTempoDoAviso() {
		assertEquals(InnateKits.METEOR_DELAY, CataclysmLogic.METEOR_FALL_TICKS);
		assertEquals(0f, CataclysmLogic.meteorFall(0f), 1e-5);
		assertEquals(1f, CataclysmLogic.meteorFall(CataclysmLogic.METEOR_FALL_TICKS), 1e-5);
		float first = CataclysmLogic.meteorFall(5f) - CataclysmLogic.meteorFall(0f);
		float last = CataclysmLogic.meteorFall(30f) - CataclysmLogic.meteorFall(25f);
		assertTrue(last > first * 3f, "acelera na queda");
	}

	@Test
	void fugaCarregaEChegaNoAlvo() {
		assertEquals(InnateKits.FUGA_DELAY, CataclysmLogic.FUGA_CHARGE_TICKS);
		assertEquals(0f, CataclysmLogic.fugaDraw(0f), 1e-5);
		assertTrue(CataclysmLogic.fugaDraw(CataclysmLogic.FUGA_CHARGE_TICKS * 0.6f) > 1f, "easeOutBack passa de 1");
		assertEquals(1f, CataclysmLogic.fugaDraw(CataclysmLogic.FUGA_CHARGE_TICKS), 1e-5);
		assertFalse(CataclysmLogic.fugaArrived(10f, 20f, 3));
		assertTrue(CataclysmLogic.fugaArrived(20f, 20f, 8));
		assertTrue(CataclysmLogic.fugaArrived(5f, 200f, CataclysmLogic.FUGA_MAX_FLIGHT), "teto de voo");
	}

	@Test
	void supernovaOrbesAbremEExplodemAteORaio() {
		assertEquals(0f, CataclysmLogic.novaOrbit(0f), 1e-5);
		assertEquals(CataclysmLogic.NOVA_ORBIT, CataclysmLogic.novaOrbit(CataclysmLogic.NOVA_CHARGE_TICKS), 1e-5);
		float gap = CataclysmLogic.novaAngle(1, 0f) - CataclysmLogic.novaAngle(0, 0f);
		assertEquals((float) (Math.PI * 2 / CataclysmLogic.NOVA_ORBS), gap, 1e-5);
		assertTrue(CataclysmLogic.novaAngle(0, CataclysmLogic.NOVA_CHARGE_TICKS) > CataclysmLogic.novaAngle(0, 5f) * 2f, "gira mais rápido no fim");
		assertEquals(0f, CataclysmLogic.novaShrapnel(0f, 5f), 1e-5);
		assertEquals(5f, CataclysmLogic.novaShrapnel(CataclysmLogic.NOVA_BURST_TICKS, 5f), 1e-3);
	}

	@Test
	void azulMaximoEOAzulComumEmEscalaMaior() {
		assertEquals(InnateKits.MAX_BLUE_TICKS, LimitlessOrbLogic.blueTicks(true));
		assertEquals(LimitlessOrbLogic.BLUE_TICKS, LimitlessOrbLogic.blueTicks(false));
		assertEquals(0f, LimitlessOrbLogic.pullStrength(12f, false), 1e-5);
		assertTrue(LimitlessOrbLogic.pullStrength(12f, true) > 0f, "o Máximo puxa além do raio comum");
		assertTrue(LimitlessOrbLogic.pullStrength(5f, true) > LimitlessOrbLogic.pullStrength(5f, false));
		assertEquals(LimitlessOrbLogic.pullStrength(4f), LimitlessOrbLogic.pullStrength(4f, false), 1e-6);
		assertTrue(LimitlessOrbLogic.crushTick(0, true));
		assertFalse(LimitlessOrbLogic.crushTick(5, true));
		assertTrue(LimitlessOrbLogic.crushTick(10, true));
		assertFalse(LimitlessOrbLogic.crushTick(LimitlessOrbLogic.MAX_BLUE_TICKS - LimitlessOrbLogic.MAX_IMPLODE_TICKS, true));
		assertTrue(LimitlessOrbLogic.implodeTick(LimitlessOrbLogic.MAX_BLUE_TICKS - LimitlessOrbLogic.MAX_IMPLODE_TICKS, true));
		assertTrue(LimitlessOrbLogic.blueScale(30f, true) > LimitlessOrbLogic.blueScale(30f, false) * 2f);
		assertEquals(0f, LimitlessOrbLogic.blueScale(LimitlessOrbLogic.MAX_BLUE_TICKS - 1, true), 1e-4);
	}
}
