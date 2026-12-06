package com.sorcerersandcurses.logic;

/**
 * Fase 6.5 (Bloco B): lógica pura da Expansão de Domínio (tecla B), Choque de Domínios,
 * imunidade de Corpo Restringido / Barreira Simples e os 15 domínios temáticos originais.
 * Sem referências a Minecraft e sem alocação; testada diretamente em JUnit.
 */
public final class DomainLogic {
	public static final float BASE_RADIUS = 12.0f;
	public static final float MAX_RADIUS = 26.0f;
	public static final float BASE_DURATION_SEC = 10.0f;
	public static final int BASE_COOLDOWN_TICKS = 2400; // 120 s
	public static final int MIN_COST = 8000; // 80 EA mínimo
	public static final float COST_MAX_ENERGY_FRACTION = 0.60f;
	public static final float CLASH_MARGIN = 0.10f; // diferença < 10% = empate em Choque

	public static final int CLASH_TIE = 0;
	public static final int CLASH_WIN = 1;
	public static final int CLASH_LOSE = 2;

	/** Cor temática ARGB de cada uma das 15 famílias inatas (usada no domo e anel no cliente). */
	public static final int[] DOMAIN_COLORS = {
			0xFFB8C4D4, // 0: gray_threads — Tear do Silêncio Cinzento
			0xFFFF6A28, // 1: votive_flame — Fornalha do Voto Ardente
			0xFF8896A6, // 2: iron_seeds — Jardim das Lanças de Ferro
			0xFFE8C24A, // 3: funeral_bell — Campanário do Dobrar Final
			0xFF8BE2FF, // 4: broken_mirror — Câmara dos Cem Reflexos
			0xFF9A8BA8, // 5: ash_tide — Costa das Cinzas Imóveis
			0xFF98F0D2, // 6: howling_wind — Olho da Tormenta Branca
			0xFFFF3A4E, // 7: crimson_thunder — Altar do Raio Carmesim
			0xFF72D4FF, // 8: perpetual_frost — Santuário do Inverno Eterno
			0xFFC29B68, // 9: ancient_stone — Monólito da Serra Primordial
			0xFF56C84C, // 10: hungry_roots — Bosque da Raiz Voraz
			0xFFD45A8E, // 11: mutable_form — Crisálida das Mil Formas
			0xFFFFBE46, // 12: transposition — Tabuleiro da Inversão
			0xFF7ED836, // 13: venom_miasma — Pântano do Miasma Puro
			0xFFE86634  // 14: contagious_fever — Enfermaria do Delírio Rubro
	};

	private DomainLogic() {}

	/** Verdadeiro se o jogador atende aos requisitos para expandir seu Domínio agora. */
	public static boolean canExpand(SorcererData d, long now) {
		return SkillTree.hasDomainExpansion(d)
				&& Origins.hasInnate(d.innate)
				&& d.race != Origins.RESTRICTED
				&& d.hasFlag(StoryFlags.CE_UNLOCKED)
				&& !d.overloaded(now)
				&& now >= d.silencedUntil
				&& now >= d.cooldownUntil[Techniques.DOMAIN_EXPANSION];
	}

	/** Custo em centésimos de EA: 60% da reserva máxima (mín. 80 EA), com descontos de Maestria III e Voto. */
	public static int cost(SorcererData d) {
		int base = Math.max(MIN_COST, Math.round(d.maxEnergy * COST_MAX_ENERGY_FRACTION));
		int mastery = Techniques.masteryLevel(d, Techniques.DOMAIN_EXPANSION);
		float mult = (mastery >= 3 ? 0.90f : 1f) * BindingVows.costMultiplier(d);
		return Math.max(MIN_COST / 2, Math.round(base * mult));
	}

	/** Raio da esfera em blocos (12 base + bônus de DOMAIN_RADIUS + Pacto da Barreira Aberta, teto 26). */
	public static float radius(SorcererData d) {
		return Math.min(MAX_RADIUS, BASE_RADIUS + d.skillBonus[SkillTree.DOMAIN_RADIUS] + BindingVows.domainRadiusBonus(d));
	}

	/** Duração em ticks (10 s base + 1 s/Maestria + DOMAIN_DURATION). */
	public static int durationTicks(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.DOMAIN_EXPANSION);
		float sec = BASE_DURATION_SEC + (mastery - 1) * 1.0f + d.skillBonus[SkillTree.DOMAIN_DURATION];
		return Math.max(100, Math.round(sec * 20f));
	}

	/** Recarga em ticks (120 s base, reduzida por Maestria V, árvore de classe e DOMAIN_COOLDOWN). */
	public static int cooldownTicks(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.DOMAIN_EXPANSION);
		float mult = mastery >= Techniques.MAX_MASTERY ? 0.80f : 1f;
		float cut = Math.min(0.55f, d.classBonus[ClassTree.COOLDOWN] + d.skillBonus[SkillTree.DOMAIN_COOLDOWN]);
		return Math.max(400, Math.round(BASE_COOLDOWN_TICKS * mult * (1f - cut)));
	}

	/**
	 * Pontuação de Refinamento usada no Choque de Domínios:
	 * Maestria (1..5) + CTL efetivo / 25 + bônus DOMAIN_CLASH × 4 + Ímpeto / 1000.
	 */
	public static float refinement(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.DOMAIN_EXPANSION);
		return mastery + d.effective[Attr.CTL] / 25.0f
				+ d.skillBonus[SkillTree.DOMAIN_CLASH] * 4.0f
				+ d.momentum / 1000.0f;
	}

	/**
	 * Resolve um Choque entre o domínio A e o domínio B.
	 * @return {@link #CLASH_WIN} se A esmaga B, {@link #CLASH_LOSE} se B esmaga A, ou {@link #CLASH_TIE} se empatam (< 10%)
	 */
	public static int resolveClash(float refineA, float refineB) {
		float max = Math.max(0.01f, Math.max(refineA, refineB));
		float diff = refineA - refineB;
		if (Math.abs(diff) / max < CLASH_MARGIN) {
			return CLASH_TIE;
		}
		return diff > 0f ? CLASH_WIN : CLASH_LOSE;
	}

	/**
	 * Verdadeiro se um jogador está imune ao acerto garantido de um Domínio inimigo:
	 * Corpo Restringido (0 EA: barreiras comuns não detectam) OU dentro de sua Barreira Simples ativa.
	 */
	public static boolean isImmuneToSureHit(SorcererData victim, double px, double pz, long now) {
		if (victim.race == Origins.RESTRICTED) {
			return true;
		}
		return ApexLogic.isInsideSimpleDomain(victim, px, pz, now);
	}

	/** Corte adicional de Sobrecarga pós-domínio vindo do ápice Mente Inabalável (0..0,50). */
	public static float postOverloadCut(SorcererData d) {
		return Math.min(0.50f, d.skillBonus[SkillTree.DOMAIN_OVERLOAD_CUT]);
	}

	/** Dano base por pulso (1×/s) do acerto garantido de um Domínio. */
	public static float sureHitDamage(SorcererData owner) {
		int mastery = Techniques.masteryLevel(owner, Techniques.DOMAIN_EXPANSION);
		float base = 4.5f + owner.effective[Attr.CTL] * 0.14f + owner.effective[Attr.RSV] * 0.04f;
		return base * Techniques.potency(mastery) * (1f + owner.skillBonus[SkillTree.BARRIER_POWER])
				* BindingVows.domainDamageMultiplier(owner);
	}

	/** Cor temática ARGB para a família inata. */
	public static int color(int innate) {
		return innate >= 0 && innate < DOMAIN_COLORS.length ? DOMAIN_COLORS[innate] : 0xFFC56BFF;
	}
}
