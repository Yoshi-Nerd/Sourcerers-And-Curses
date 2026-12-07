package com.sorcerersandcurses.logic;

/**
 * Fase 6.5 (Bloco A): fórmulas puras da Barreira Simples (slot) e da Técnica Reversa (tecla H).
 * Sem referências a Minecraft e sem alocação; testada diretamente em JUnit.
 */
public final class ApexLogic {
	// ---------- Barreira Simples ----------
	public static final float SIMPLE_DOMAIN_BASE_DURATION_SEC = 6.0f;
	public static final double SIMPLE_DOMAIN_BASE_RADIUS = 3.5;
	public static final float SIMPLE_DOMAIN_BASE_REDUCTION = 0.20f;
	public static final float SIMPLE_DOMAIN_MAX_REDUCTION = 0.55f;

	// ---------- Técnica Reversa (Energia Positiva) ----------
	/** Razão base: 2 EA (200 centésimos) para cada 1 HP curado. */
	public static final int RCT_BASE_CE_PER_HP = 200;
	/** Cura base por segundo: 3,0 HP/s (0,75 HP por passo de 5 ticks). */
	public static final float RCT_BASE_HEAL_PER_SEC = 3.0f;
	/** Limiar de vida baixa para o galho Reserva de Emergência (< 40% HP). */
	public static final float RCT_LOW_HP_THRESHOLD = 0.40f;
	/** Limiar e recarga do ápice Corpo Imortal (auto-cura de emergência < 25% HP). */
	public static final float RCT_AUTO_HEAL_THRESHOLD = 0.25f;
	public static final int RCT_AUTO_HEAL_COOLDOWN_TICKS = 900; // 45 s
	/** Pulso Positivo anti-maldição (Shift + H). */
	public static final int RCT_PULSE_BASE_COST = 2800; // 28 EA
	public static final int RCT_PULSE_COOLDOWN_TICKS = 140; // 7 s
	public static final double RCT_PULSE_BASE_RADIUS = 3.5;
	public static final float RCT_PULSE_BASE_DAMAGE = 9.0f;
	public static final int RCT_CURSE_STUN_TICKS = 30; // 1,5 s
	/** Fluxo Constante: ticks extras descontados por passo (5 ticks) na exaustão pós-Domínio e recarga do Domínio. */
	public static final int RCT_BURNOUT_OVERLOAD_ACCEL = 10; // 3× mais rápido no total
	public static final int RCT_BURNOUT_DOMAIN_CD_ACCEL = 15; // 4× mais rápido no total

	private ApexLogic() {}

	// ==================== BARREIRA SIMPLES ====================

	/** Duração em ticks da Barreira Simples (base 6 s + maestria + bônus da árvore). */
	public static int simpleDomainDurationTicks(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.SIMPLE_DOMAIN);
		float sec = SIMPLE_DOMAIN_BASE_DURATION_SEC + (mastery - 1) * 0.75f
				+ d.skillBonus[SkillTree.SIMPLE_DOMAIN_DURATION];
		return Math.max(40, Math.round(sec * 20f));
	}

	/** Raio da Barreira Simples em blocos. */
	public static double simpleDomainRadius(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.SIMPLE_DOMAIN);
		return SIMPLE_DOMAIN_BASE_RADIUS + (mastery >= 4 ? 0.75 : 0.0);
	}

	/** Redução de dano contra técnicas/magia dentro da Barreira Simples (0,20 a 0,55). */
	public static float simpleDomainReduction(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.SIMPLE_DOMAIN);
		float red = SIMPLE_DOMAIN_BASE_REDUCTION + (mastery - 1) * 0.03f
				+ d.skillBonus[SkillTree.SIMPLE_DOMAIN_REDUCTION];
		return Math.min(SIMPLE_DOMAIN_MAX_REDUCTION, red);
	}

	/** Verdadeiro se o jogador possui o nó Barreira Móvel (índice local 4 de TREE_DOMAIN). */
	public static boolean isMobileSimpleDomain(SorcererData d) {
		return d.skillRanks[SkillTree.globalIndex(SkillTree.TREE_DOMAIN, 4)] > 0;
	}

	/** Verdadeiro se a Barreira Simples está ativa e a posição (px, pz) está dentro do anel. */
	public static boolean isInsideSimpleDomain(SorcererData d, double px, double pz, long now) {
		if (now >= d.simpleDomainUntil) {
			return false;
		}
		if (isMobileSimpleDomain(d)) {
			return true;
		}
		double dx = px - d.simpleDomainX;
		double dz = pz - d.simpleDomainZ;
		double r = simpleDomainRadius(d) + 0.35;
		return dx * dx + dz * dz <= r * r;
	}

	// ==================== TÉCNICA REVERSA (F) ====================

	/** Verdadeiro quando o jogador possui Fluxo Constante e o manteve ativado. */
	public static boolean isConstantFlowActive(SorcererData d) {
		return d.rctChanneling && SkillTree.hasConstantFlow(d);
	}

	/**
	 * Custo em centésimos de EA por 1 HP curado.
	 * Com Fluxo Constante ativo, gasta naturalmente mais energia (×1,70 no I), mas reduz fortemente
	 * com a Maestria em Energia Reversa (−12% por nível, até ×1,22 no V) além de RCT_COST.
	 */
	public static int rctCostPerHp(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.REVERSE_TECHNIQUE);
		float cut = Math.min(0.55f, d.skillBonus[SkillTree.RCT_COST] + (mastery >= 3 ? 0.10f : 0f));
		float flowMult = isConstantFlowActive(d) ? (1.70f - (mastery - 1) * 0.12f) : 1.0f;
		float vow = BindingVows.costMultiplier(d);
		return Math.max(80, Math.round(RCT_BASE_CE_PER_HP * flowMult * (1f - cut) * vow));
	}

	/**
	 * Vida curada por passo de 5 ticks (4 passos/s) ao canalizar Técnica Reversa.
	 * Com Fluxo Constante ativo, cura muito mais forte (×1,75 no I até ×2,35 na Maestria V).
	 */
	public static float rctHealPerStep(SorcererData d, float hpFraction) {
		int mastery = Techniques.masteryLevel(d, Techniques.REVERSE_TECHNIQUE);
		float mult = 1f + (mastery - 1) * 0.12f + d.skillBonus[SkillTree.RCT_HEAL_RATE];
		if (hpFraction < RCT_LOW_HP_THRESHOLD) {
			mult += d.skillBonus[SkillTree.RCT_LOW_HP_BONUS];
		}
		if (isConstantFlowActive(d)) {
			mult *= 1.75f + (mastery - 1) * 0.15f;
		}
		return (RCT_BASE_HEAL_PER_SEC / EnergyLogic.UPDATES_PER_SECOND) * mult * Origins.clanHealMultiplier(d);
	}

	/** Dreno contínuo de manutenção do Fluxo Constante por passo de 5 ticks (cai com Maestria). */
	public static int rctConstantMaintenanceCostPerStep(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.REVERSE_TECHNIQUE);
		int base = 100 - (mastery - 1) * 12; // 4,0 EA/s (I) → 2,08 EA/s (V)
		float cut = Math.min(0.55f, d.skillBonus[SkillTree.RCT_COST]);
		return Math.max(25, Math.round(base * (1f - cut) * BindingVows.costMultiplier(d)));
	}

	/** Custo alto extra por passo de 5 ticks para acelerar a exaustão pós-Domínio e recarga do Domínio. */
	public static int rctBurnoutRecoveryCostPerStep(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.REVERSE_TECHNIQUE);
		int base = 460 - (mastery - 1) * 45; // 18,4 EA/s (I) → 11,2 EA/s (V) antes de descontos
		float cut = Math.min(0.50f, d.skillBonus[SkillTree.RCT_COST]);
		return Math.max(120, Math.round(base * (1f - cut) * BindingVows.costMultiplier(d)));
	}

	/** Verdadeiro se o jogador pode purificar debuffs ao canalizar Reversa. */
	public static boolean rctCanCleanse(SorcererData d) {
		return d.skillBonus[SkillTree.RCT_CLEANSE] > 0f;
	}

	/** Raio de projeção positiva em aliados (0 se não comprado; 5 ou 10 blocos). */
	public static double rctAllyRange(SorcererData d) {
		return d.skillBonus[SkillTree.RCT_ALLY_RANGE];
	}

	/** Verdadeiro se o ápice Corpo Imortal pode disparar cura automática de emergência agora. */
	public static boolean rctCanAutoHeal(SorcererData d, float hpFraction, long now) {
		return SkillTree.hasReverseTechnique(d)
				&& d.skillBonus[SkillTree.RCT_AUTO_HEAL] > 0f
				&& hpFraction > 0f && hpFraction < RCT_AUTO_HEAL_THRESHOLD
				&& now >= d.rctAutoHealCooldownUntil
				&& d.energy >= 400;
	}

	/** Custo em centésimos de EA do Pulso Positivo anti-maldição (Shift + H). */
	public static int rctPulseCost(SorcererData d) {
		int mastery = Techniques.masteryLevel(d, Techniques.REVERSE_TECHNIQUE);
		float cut = Math.min(0.55f, d.skillBonus[SkillTree.RCT_COST] + (mastery >= 3 ? 0.10f : 0f));
		return Math.max(800, Math.round(RCT_PULSE_BASE_COST * (1f - cut) * BindingVows.costMultiplier(d)));
	}

	/** Raio do Pulso Positivo em blocos (3,5 até 9,5+ com galho Energia Positiva). */
	public static double rctPulseRadius(SorcererData d) {
		return RCT_PULSE_BASE_RADIUS + d.skillBonus[SkillTree.RCT_PULSE_RADIUS];
	}

	/** Dano do Pulso Positivo contra maldições/mortos-vivos (escala com CTL, maestria e RCT_CURSE_DAMAGE). */
	public static float rctPulseDamage(SorcererData d, boolean isCurseOrUndead) {
		int mastery = Techniques.masteryLevel(d, Techniques.REVERSE_TECHNIQUE);
		float base = (RCT_PULSE_BASE_DAMAGE + d.effective[Attr.CTL] * 0.25f) * Techniques.potency(mastery);
		if (isCurseOrUndead) {
			return base * (1.6f + d.skillBonus[SkillTree.RCT_CURSE_DAMAGE]);
		}
		return base * 0.45f; // contra alvos vivos comuns o pulso positivo causa dano bem menor
	}

	/** Verdadeiro se o Pulso Positivo aplica atordoamento em maldições/mortos-vivos (ápice Aniquilação Positiva). */
	public static boolean rctStunsCurses(SorcererData d) {
		return d.skillBonus[SkillTree.RCT_CURSE_STUN] > 0f;
	}

	/** Corte percentual da Sobrecarga pelo ápice Restauração Plena (0..0,50). */
	public static float overloadCut(SorcererData d) {
		return Math.min(0.50f, d.skillBonus[SkillTree.RCT_OVERLOAD_CUT]);
	}
}
