package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HollowPurpleLogicTest {
	@Test
	void primeiroTickApagaAEsferaInteira() {
		int n = 0;
		for (int x = -4; x <= 4; x++) {
			for (int y = -4; y <= 4; y++) {
				for (int z = -4; z <= 4; z++) {
					if (HollowPurpleLogic.carves(x, y, z, 0.5, 0.5, 0.5, 0, 0, 0, false, 3f)) {
						n++;
					}
				}
			}
		}
		// Esfera de raio 3 em blocos: ~113 (4/3·π·27).
		assertTrue(n > 100 && n < 130, "blocos na esfera: " + n);
		assertTrue(HollowPurpleLogic.carves(0, 0, 0, 0.5, 0.5, 0.5, 0, 0, 0, false, 3f));
		assertFalse(HollowPurpleLogic.carves(4, 0, 0, 0.5, 0.5, 0.5, 0, 0, 0, false, 3f));
	}

	@Test
	void cascaFrontalSoTestaOQueONovoCentroCobre() {
		// Andou 1 bloco em +X: o centro antigo já foi apagado, a frente não.
		assertFalse(HollowPurpleLogic.carves(0, 0, 0, 1.5, 0.5, 0.5, 0.5, 0.5, 0.5, true, 3f));
		assertTrue(HollowPurpleLogic.carves(4, 0, 0, 1.5, 0.5, 0.5, 0.5, 0.5, 0.5, true, 3f));
		int shell = 0;
		for (int x = -5; x <= 6; x++) {
			for (int y = -4; y <= 4; y++) {
				for (int z = -4; z <= 4; z++) {
					if (HollowPurpleLogic.carves(x, y, z, 1.4, 0.5, 0.5, 0.5, 0.5, 0.5, true, 3f)) {
						shell++;
						assertTrue(x >= 1, "casca só na frente do movimento");
					}
				}
			}
		}
		assertTrue(shell > 0 && shell < 60, "casca: " + shell);
	}

	@Test
	void pulsosEDano() {
		assertTrue(HollowPurpleLogic.pulseTick(0));
		assertFalse(HollowPurpleLogic.pulseTick(1));
		assertTrue(HollowPurpleLogic.pulseTick(HollowPurpleLogic.HIT_INTERVAL));
		assertFalse(HollowPurpleLogic.pulseTick(-1));
		assertEquals(10f * HollowPurpleLogic.PULSE_MULT, HollowPurpleLogic.pulseDamage(10f), 1e-4);
	}

	@Test
	void cargaConvergeEVooNasceESome() {
		assertEquals(1.8f, HollowPurpleLogic.orbitRadius(0f), 1e-4);
		assertEquals(0f, HollowPurpleLogic.orbitRadius(1f), 1e-4);
		assertTrue(HollowPurpleLogic.orbitAngle(1f) > HollowPurpleLogic.orbitAngle(0.5f) * 2f);
		assertEquals(0f, HollowPurpleLogic.flightScale(0f), 1e-4);
		assertTrue(HollowPurpleLogic.flightScale(3f) > 0.9f, "cresce com easeOutBack");
		assertEquals(1f, HollowPurpleLogic.flightScale(50f), 1e-4);
		assertEquals(0f, HollowPurpleLogic.flightScale(HollowPurpleLogic.FLIGHT_TICKS), 1e-4);
		assertEquals(90f, HollowPurpleLogic.SPEED * HollowPurpleLogic.FLIGHT_TICKS, 1e-3);
	}
}
