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
		float scale = TechniqueDamage.scaling(sample) == TechniqueDamage.PHYSICAL ? TechniqueDamage.physical(d, family) : TechniqueDamage.magic(d);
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

	private static float base(int family, int ability) {
		return TechniqueDamage.base(Techniques.innateTech(family, ability));
	}

	/**
	 * Fase 6B: as técnicas físicas (entidades) têm dano em vários tiques. Medido no pior caso (alvo preso do
	 * começo ao fim), em unidades de dano base: as finalizações ficam juntas (±25%) e nada passa do teto.
	 */
	@Test
	void physicalTechniquesStayOnTheCurve() {
		float purple = base(Origins.LIMITLESS, 5) * HollowPurpleLogic.maxTotalMultiplier();
		float meteor = base(Origins.DISASTER_FLAMES, 5) * InnateKits.TELEGRAPH_MULT;
		float fuga = base(Origins.SHRINE, 5) * InnateKits.TELEGRAPH_MULT;
		float nova = base(Origins.BLOOD_MANIPULATION, 5) * InnateKits.CHARGED_MULT + InnateKits.bleedTotal(3, 1f);
		float[] finishers = {purple, meteor, fuga, nova};
		float min = Float.MAX_VALUE, max = 0f;
		for (float v : finishers) {
			min = Math.min(min, v);
			max = Math.max(max, v);
			assertTrue(v <= 18f, "finalização acima do teto: " + v);
		}
		assertTrue(max / min <= 1.25f, "finalizações dispersas: " + min + ".." + max);

		float blue = base(Origins.LIMITLESS, 0) * LimitlessOrbLogic.blueTotalMultiplier(false);
		float maxBlue = base(Origins.LIMITLESS, 4) * LimitlessOrbLogic.blueTotalMultiplier(true);
		float red = base(Origins.LIMITLESS, 3) * LimitlessOrbLogic.redTotalMultiplier();
		// Zonas de 3–5 s das outras famílias somam 12 a 15 de base (Malha, Muralha de Chamas).
		assertTrue(maxBlue <= 14f, "Azul Máximo " + maxBlue);
		assertTrue(blue <= 8f, "Azul " + blue);
		assertTrue(red <= 13f, "Vermelho " + red);

		// Fase Final: a escala física vem de FOR/AGI, sem CTL, e fica na faixa da mágica para um Grau 2.
		SorcererData d = grade2();
		d.effective[Attr.AGI] = 20;
		float ratio = TechniqueDamage.physical(d, Origins.RATIO);
		float proj = TechniqueDamage.physical(d, Origins.PROJECTION);
		float magic = TechniqueDamage.magic(d);
		d.effective[Attr.CTL] = 0;
		assertEquals(ratio, TechniqueDamage.physical(d, Origins.RATIO), 1e-6f, "física não escala com CTL");
		assertEquals(proj, TechniqueDamage.physical(d, Origins.PROJECTION), 1e-6f, "Projeção não escala com CTL");
		assertTrue(ratio <= magic && proj <= magic, "física " + ratio + "/" + proj + " passa da mágica " + magic);
		assertTrue(ratio >= magic * 0.85f && proj >= magic * 0.75f, "física ficou fraca: " + ratio + "/" + proj);
		assertEquals(Attr.AGI, TechniqueDamage.scalingAttr(Origins.PROJECTION));
		assertEquals(Attr.FOR, TechniqueDamage.scalingAttr(Origins.BOOGIE_WOOGIE));
		assertEquals(Attr.CTL, TechniqueDamage.scalingAttr(Origins.LIMITLESS));
	}

	@Test
	void deferredHitsAreWorthTheWarning() {
		assertTrue(InnateKits.TELEGRAPH_MULT >= 1.2f && InnateKits.TELEGRAPH_MULT <= 1.5f);
		assertTrue(InnateKits.bleedTotal(InnateKits.BLEED_MAX, 3f) < REF_PLAYER_HP * 0.6f);
	}
}
