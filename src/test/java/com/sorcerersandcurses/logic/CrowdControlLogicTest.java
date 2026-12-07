package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CrowdControlLogicTest {
	@Test
	void diminishesAndBecomesImmuneThenResetsAfterWindow() {
		SorcererData d = new SorcererData();
		long now = 1000L;
		assertEquals(40, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_STUN, 40, now));
		assertEquals(20, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_STUN, 40, now + 20));
		assertEquals(10, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_STUN, 40, now + 40));
		assertEquals(0, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_STUN, 40, now + 60));

		// Categorias independentes não compartilham estágio
		assertEquals(60, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_ROOT, 60, now + 60));
		assertEquals(40, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_SILENCE, 40, now + 60));

		// Depois da janela de 300 ticks sem renovar durante imunidade, volta a 100%
		long expired = now + 40 + CrowdControlLogic.DR_WINDOW_TICKS;
		assertEquals(40, CrowdControlLogic.apply(d, CrowdControlLogic.CAT_STUN, 40, expired));
	}
}
