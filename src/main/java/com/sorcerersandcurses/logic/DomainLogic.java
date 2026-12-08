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
	/** Estilo de Domínio exclusivo do chefe Mahito (desacoplado das famílias de jogador). */
	public static final byte BOSS_DOMAIN_MAHITO = 100;

	/** Cor temática ARGB de cada uma das 11 famílias inatas canônicas (usada no domo e anel no cliente). */
	public static final int[] DOMAIN_COLORS = {
			0xFFE8C24A, // 0: cursed_speech — Eco da Palavra Absoluta
			0xFF6CD6FF, // 1: projection — Câmara dos 24 Quadros
			0xFF5A98FF, // 2: limitless — Vazio Ilimitado
			0xFFD6324A, // 3: blood_manipulation — Santuário Carmesim
			0xFFD88A56, // 4: straw_doll — Palco da Ressonância
			0xFFC8263A, // 5: shrine — Santuário Malevolente
			0xFFE0B44A, // 6: ratio — Corte da Proporção
			0xFF8BE2FF, // 7: construction — Forja da Matéria
			0xFFFFBE46, // 8: boogie_woogie — Palco da Troca
			0xFFFF6A28, // 9: disaster_flames — Monte do Caixão de Ferro
			0xFF56C84C  // 10: disaster_plants — Jardim Brilhante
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
	 * Maestria (1..5) + atributo de escala efetivo / 25 + bônus DOMAIN_CLASH × 4 + Ímpeto / 1000.
	 * O atributo é CTL nas famílias mágicas, FOR em Proporção/Boogie Woogie e AGI na Projeção.
	 */
	public static float refinement(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.DOMAIN_EXPANSION);
		return mastery + d.effective[TechniqueDamage.scalingAttr(d.innate)] / 25.0f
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

	/** Cor temática ARGB para a família inata ou estilo de chefe. */
	public static int color(int innate) {
		if (innate == BOSS_DOMAIN_MAHITO) {
			return 0xFF7B4FD6;
		}
		return innate >= 0 && innate < DOMAIN_COLORS.length ? DOMAIN_COLORS[innate] : 0xFFC56BFF;
	}
}
