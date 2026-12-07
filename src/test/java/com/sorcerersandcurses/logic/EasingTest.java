package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Curvas do padrão de VFX: extremos certos, overshoot do outBack e nada de linear. */
class EasingTest {
	private static final float E = 1e-4f;

	@Test
	void endpoints() {
		assertEquals(0f, Easing.outExpo(0f), E);
		assertEquals(1f, Easing.outExpo(1f), E);
		assertEquals(0f, Easing.inOutQuad(0f), E);
		assertEquals(1f, Easing.inOutQuad(1f), E);
		assertEquals(0.5f, Easing.inOutQuad(0.5f), E);
		assertEquals(0f, Easing.outBack(0f), E);
		assertEquals(1f, Easing.outBack(1f), E);
		assertEquals(1f, Easing.outCubic(1f), E);
		assertEquals(0f, Easing.inQuad(0f), E);
	}

	@Test
	void shapes() {
		// outExpo chega rápido; outBack passa de 1 antes de assentar.
		assertTrue(Easing.outExpo(0.3f) > 0.85f);
		float peak = 0f;
		for (int i = 0; i <= 100; i++) {
			peak = Math.max(peak, Easing.outBack(i / 100f));
		}
		assertTrue(peak > 1.05f, "outBack precisa de overshoot");
		assertTrue(Easing.inOutQuad(0.25f) < 0.25f && Easing.inOutQuad(0.75f) > 0.75f);
		// Valores fora de 0..1 são presos.
		assertEquals(1f, Easing.outExpo(3f), E);
		assertEquals(0f, Easing.outExpo(-1f), E);
	}

	@Test
	void flashRisesThenFades() {
		assertEquals(0f, Easing.flash(0f, 0.1f), 0.05f);
		assertEquals(1f, Easing.flash(0.1f, 0.1f), 0.05f);
		assertEquals(0f, Easing.flash(1f, 0.1f), E);
	}
}
