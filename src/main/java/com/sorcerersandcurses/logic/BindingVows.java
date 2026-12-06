package com.sorcerersandcurses.logic;

/**
 * Fase 6.5: Votos Vinculantes (Grau 2+, máx. 2 ativos simultâneos).
 * Lógica 100% pura e sem alocação: salva como bitmask em {@link SorcererData#activeVows}.
 * Escala com {@link SkillTree#VOW_POWER} (galho Sustentação & Votos de Domínio & Barreiras).
 *
 * NUNCA reordene os índices (0..4): são bits persistentes no NBT.
 */
public final class BindingVows {
	/** Revelar a Técnica: anuncia a técnica inata ao iniciar combate (+15% dano inato). */
	public static final int REVEAL_TECH = 0;
	/** Juramento de Distância: +20% dano a >8 blocos, −20% dano corpo a corpo (<4 blocos). */
	public static final int DISTANCE_OATH = 1;
	/** Pacto do Último Fôlego: abaixo de 30% de vida ganha +30% dano e −25% custo de EA. */
	public static final int LAST_BREATH = 2;
	/** Voto do Silêncio: abdica de técnicas inatas em troca de +22% dano físico e −25% custo de estamina. */
	public static final int SILENT_VOW = 3;
	/** Pacto da Barreira Aberta: Domínio com +6 blocos de raio e +20% dano, mas sem prender quem está dentro. */
	public static final int OPEN_BARRIER = 4;

	public static final int COUNT = 5;
	public static final int MAX_ACTIVE = 2;
	/** Grau mínimo para firmar Votos Vinculantes (Grau 2). */
	public static final int MIN_GRADE = Grade.GRADE_2;

	public static final String[] KEYS = {"reveal", "distance", "last_breath", "silent", "open_barrier"};

	public static final int TOGGLE_DENIED = 0;
	public static final int TOGGLE_ON = 1;
	public static final int TOGGLE_OFF = 2;
	/** Desativado durante combate: dispara penalidade de Sobrecarga imediata. */
	public static final int TOGGLE_BROKEN = 3;

	public static final float REVEAL_INNATE_BONUS = 0.15f;
	public static final float DISTANCE_FAR_BONUS = 0.20f;
	public static final float DISTANCE_CLOSE_PENALTY = 0.20f;
	public static final float LAST_BREATH_DAMAGE_BONUS = 0.30f;
	public static final float LAST_BREATH_COST_CUT = 0.25f;
	public static final float SILENT_MELEE_BONUS = 0.22f;
	public static final float SILENT_STAMINA_CUT = 0.25f;
	public static final float OPEN_BARRIER_RADIUS_BONUS = 6.0f;
	public static final float OPEN_BARRIER_DAMAGE_BONUS = 0.20f;
	public static final float LOW_HP_THRESHOLD = 0.30f;
	public static final double FAR_DISTANCE_SQ = 8.0 * 8.0;
	public static final double CLOSE_DISTANCE_SQ = 4.0 * 4.0;

	private BindingVows() {}

	public static boolean valid(int vow) {
		return vow >= 0 && vow < COUNT;
	}

	public static int byKey(String key) {
		for (int i = 0; i < COUNT; i++) {
			if (KEYS[i].equals(key)) {
				return i;
			}
		}
		return -1;
	}

	public static int bit(int vow) {
		return 1 << vow;
	}

	/** Verdadeiro se o jogador alcançou o grau mínimo para firmar Votos Vinculantes. */
	public static boolean unlocked(SorcererData d) {
		return d.grade >= MIN_GRADE;
	}

	public static boolean isActive(SorcererData d, int vow) {
		return valid(vow) && (d.activeVows & bit(vow)) != 0;
	}

	public static int activeCount(SorcererData d) {
		return Integer.bitCount(d.activeVows & ((1 << COUNT) - 1));
	}

	/** Multiplicador dos benefícios dos Votos vindo da Árvore Domínio & Barreiras (VOW_POWER). */
	public static float powerScale(SorcererData d) {
		return 1f + Math.max(0f, d.skillBonus[SkillTree.VOW_POWER]);
	}

	public static boolean canToggle(SorcererData d, int vow) {
		if (!valid(vow)) {
			return false;
		}
		if (isActive(d, vow)) {
			return true; // sempre pode desativar (em combate sofre Sobrecarga!)
		}
		if (!unlocked(d)) {
			return false;
		}
		if (vow == REVEAL_TECH && !Origins.hasInnate(d.innate)) {
			return false;
		}
		if (vow == OPEN_BARRIER && !SkillTree.hasDomainExpansion(d)) {
			return false;
		}
		return activeCount(d) < MAX_ACTIVE;
	}

	/**
	 * Alterna um Voto Vinculante. Desativar durante combate quebra o pacto e dispara Sobrecarga imediata.
	 */
	public static int toggle(SorcererData d, int vow, long now) {
		if (!canToggle(d, vow)) {
			return TOGGLE_DENIED;
		}
		int b = bit(vow);
		if ((d.activeVows & b) != 0) {
			d.activeVows = (byte) (d.activeVows & ~b);
			d.sheetDirty = true;
			if (d.inCombat(now)) {
				EnergyLogic.triggerOverload(d, now);
				return TOGGLE_BROKEN;
			}
			return TOGGLE_OFF;
		}
		d.activeVows = (byte) (d.activeVows | b);
		d.sheetDirty = true;
		return TOGGLE_ON;
	}

	public static boolean blocksInnate(SorcererData d) {
		return isActive(d, SILENT_VOW);
	}

	public static boolean disablesDomainContainment(SorcererData d) {
		return isActive(d, OPEN_BARRIER);
	}

	public static float domainRadiusBonus(SorcererData d) {
		return isActive(d, OPEN_BARRIER) ? OPEN_BARRIER_RADIUS_BONUS * powerScale(d) : 0f;
	}

	public static float domainDamageMultiplier(SorcererData d) {
		return isActive(d, OPEN_BARRIER) ? (1f + OPEN_BARRIER_DAMAGE_BONUS * powerScale(d)) : 1f;
	}

	/** Redução do custo de estamina em golpes corpo a corpo pelo Voto do Silêncio. */
	public static float meleeStaminaMultiplier(SorcererData d) {
		if (!isActive(d, SILENT_VOW)) {
			return 1f;
		}
		float cut = Math.min(0.45f, SILENT_STAMINA_CUT * powerScale(d));
		return 1f - cut;
	}

	/**
	 * Multiplicador de dano total dos Votos ativos.
	 * @param isInnate verdadeiro para habilidades da técnica inata (falso para físico/melee)
	 * @param distSq quadrado da distância até o alvo (ou -1 se irrelevante)
	 * @param lowHp verdadeiro se o atacante estiver abaixo de 30% de vida
	 */
	public static float damageMultiplier(SorcererData d, boolean isInnate, double distSq, boolean lowHp) {
		if (d.activeVows == 0) {
			return 1f;
		}
		float scale = powerScale(d);
		float mult = 1f;
		if (isInnate && isActive(d, REVEAL_TECH)) {
			mult *= 1f + REVEAL_INNATE_BONUS * scale;
		}
		if (!isInnate && isActive(d, SILENT_VOW)) {
			mult *= 1f + SILENT_MELEE_BONUS * scale;
		}
		if (distSq >= 0.0 && isActive(d, DISTANCE_OATH)) {
			if (distSq >= FAR_DISTANCE_SQ) {
				mult *= 1f + DISTANCE_FAR_BONUS * scale;
			} else if (distSq < CLOSE_DISTANCE_SQ) {
				mult *= 1f - DISTANCE_CLOSE_PENALTY;
			}
		}
		if (lowHp && isActive(d, LAST_BREATH)) {
			mult *= 1f + LAST_BREATH_DAMAGE_BONUS * scale;
		}
		return mult;
	}

	/** Multiplicador de custo de EA do Pacto do Último Fôlego quando abaixo de 30% de vida. */
	public static float costMultiplier(SorcererData d) {
		if (d.lowHp && isActive(d, LAST_BREATH)) {
			float cut = Math.min(0.45f, LAST_BREATH_COST_CUT * powerScale(d));
			return 1f - cut;
		}
		return 1f;
	}
}
