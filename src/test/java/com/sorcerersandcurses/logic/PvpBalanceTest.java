package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Tabela de dano por família (6A): nenhum combo de 3 técnicas abate sozinho um jogador Grau 2 e as famílias ficam próximas. */
class PvpBalanceTest {
	private static final float REF_PLAYER_HP = 60f;

	private static SorcererData grade2() {
		SorcererData d = new SorcererData();
		d.effective[Attr.CTL] = 30;
		d.effective[Attr.RSV] = 20;
		d.effective[Attr.FOR] = 30;
		return d;
	}

	/** Soma das 3 maiores bases da família, vezes a escala dela e a potência máxima da árvore. */
	private static float top3(SorcererData d, int family) {
		float a = 0, b = 0, c = 0;
		for (int i = 0; i < Techniques.ABILITIES_PER_INNATE; i++) {
			float v = TechniqueDamage.base(Techniques.innateTech(family, i));
			if (v > a) { c = b; b = a; a = v; }
			else if (v > b) { c = b; b = v; }
			else if (v > c) { c = v; }
		}
		int sample = Techniques.innateTech(family, 0);
		float scale = TechniqueDamage.scaling(sample) == TechniqueDamage.PHYSICAL ? TechniqueDamage.physical(d) : TechniqueDamage.magic(d);
		return (a + b + c) * scale * TechniqueTree.potency(TechniqueTree.MAX_LEVEL);
	}

	@Test
	void noThreeTechniqueComboOneShotsAGrade2Player() {
		SorcererData d = grade2();
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			float burst = top3(d, f);
			assertTrue(burst < REF_PLAYER_HP * 1.5f, "família " + f + " burst " + burst);
		}
	}

	@Test
	void familiesStayWithinASaneSpread() {
		SorcererData d = grade2();
		float min = Float.MAX_VALUE, max = 0f;
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			float v = top3(d, f);
			min = Math.min(min, v);
			max = Math.max(max, v);
		}
		// Boogie Woogie é o piso (dano físico baixo, mas Vibraslap multiplica em vários alvos); Chamas é o teto (telegrafado).
		assertTrue(max / min < 2.3f, "dispersão " + min + ".." + max);
	}

	@Test
	void deferredHitsAreWorthTheWarning() {
		assertTrue(InnateKits.TELEGRAPH_MULT >= 1.2f && InnateKits.TELEGRAPH_MULT <= 1.5f);
		assertTrue(InnateKits.bleedTotal(InnateKits.BLEED_MAX, 3f) < REF_PLAYER_HP * 0.6f);
	}
}
