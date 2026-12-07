package com.sorcerersandcurses.logic;

/**
 * Progressão da Técnica Inata baseada em Nível de Técnica (1..16) e Pontos de Técnica (1 por nível ganho),
 * gastos em uma Árvore da Técnica com 9 nós (6 ativas + 3 passivas). Substitui os Ranks I–V apenas nas
 * técnicas inatas; fundamentos, Barreira Simples, Reversa e Domínio mantêm maestria I–V.
 *
 * Lógica pura, sem alocação em runtime.
 */
public final class TechniqueTree {
	public static final int ACTIVES = Techniques.ABILITIES_PER_INNATE;
	public static final int PASSIVES = Techniques.PASSIVES_PER_INNATE;
	public static final int NODES = ACTIVES + PASSIVES;
	public static final int PASSIVE_BASE = ACTIVES;
	public static final int ULTIMATE_NODE = 5;
	public static final int ALL_NODES_MASK = (1 << NODES) - 1;

	public static final int MAX_LEVEL = 16;
	/** XP acumulado necessário para atingir cada nível da técnica inata (1 a 16). Total = 4500. */
	public static final int[] XP_FOR_LEVEL = {
			0, 60, 140, 240, 370, 530, 720, 950,
			1220, 1530, 1890, 2300, 2760, 3280, 3860, 4500
	};

	/** Custo em Pontos de Técnica por nó (soma dos nós 1..8 = 15 = MAX_LEVEL - 1). */
	public static final int[] NODE_COST = {0, 1, 1, 2, 2, 3, 1, 2, 3};
	/** Pai primário de cada nó no grafo da árvore (-1 = raiz). O nó 5 aceita o nó 3 OU o nó 4. */
	public static final int[] NODE_PARENT = {-1, 0, 0, 1, 2, 3, 0, 6, 7};
	public static final String[] PASSIVE_KEYS = {"base", "efficiency", "awakening"};

	public static final int RESPEC_TP_COST = 100;
	public static final float PASSIVE_2_COST_MULT = 0.90f;
	public static final float PASSIVE_2_CD_MULT = 0.90f;
	public static final float PASSIVE_3_POWER_MULT = 1.12f;
	public static final int PASSIVE_3_CONTROL_PERCENT = 115;

	private TechniqueTree() {}

	/** Nível atual (1..16) para um total de XP da família inata. */
	public static int level(int xp) {
		int lvl = 1;
		while (lvl < MAX_LEVEL && xp >= XP_FOR_LEVEL[lvl]) {
			lvl++;
		}
		return lvl;
	}

	/** Nível da técnica inata equipada no jogador (1 se não tiver inata). */
	public static int level(SorcererData d) {
		if (!Origins.hasInnate(d.innate)) {
			return 1;
		}
		return level(d.masteryXp[Techniques.innateTech(d.innate, 0)]);
	}

	public static int xpForLevel(int level) {
		return XP_FOR_LEVEL[Math.max(1, Math.min(MAX_LEVEL, level)) - 1];
	}

	/** Progresso de 0 a 1 dentro do nível atual (1 no nível máximo). */
	public static float progress(int xp) {
		int lvl = level(xp);
		if (lvl >= MAX_LEVEL) {
			return 1f;
		}
		int from = XP_FOR_LEVEL[lvl - 1];
		return Math.max(0f, (xp - from) / (float) (XP_FOR_LEVEL[lvl] - from));
	}

	/** Pontos de Técnica ganhos até agora (1 por nível acima de 1, até 15). */
	public static int earnedPoints(SorcererData d) {
		return Origins.hasInnate(d.innate) ? Math.max(0, level(d) - 1) : 0;
	}

	/** Soma dos pontos já gastos na máscara informada. */
	public static int spentPoints(int mask) {
		int spent = 0;
		for (int n = 1; n < NODES; n++) {
			if ((mask & (1 << n)) != 0) {
				spent += NODE_COST[n];
			}
		}
		return spent;
	}

	public static int availablePoints(SorcererData d) {
		return Origins.hasInnate(d.innate) ? Math.max(0, earnedPoints(d) - spentPoints(d.techniqueTreeMask)) : 0;
	}

	public static boolean hasNode(int mask, int node) {
		return node == 0 || (node > 0 && node < NODES && (mask & (1 << node)) != 0);
	}

	public static boolean hasNode(SorcererData d, int node) {
		return Origins.hasInnate(d.innate) && hasNode(d.techniqueTreeMask, node);
	}

	public static boolean hasAbility(SorcererData d, int ability) {
		return ability >= 0 && ability < ACTIVES && hasNode(d, ability);
	}

	/** Passivo 0 (base), 1 (eficiência) ou 2 (despertar) está desbloqueado? */
	public static boolean hasPassive(SorcererData d, int passiveIndex) {
		return passiveIndex >= 0 && passiveIndex < PASSIVES && hasNode(d, PASSIVE_BASE + passiveIndex);
	}

	public static boolean parentSatisfied(int mask, int node) {
		if (node < 0 || node >= NODES) {
			return false;
		}
		if (node == ULTIMATE_NODE) {
			return hasNode(mask, 3) || hasNode(mask, 4);
		}
		int p = NODE_PARENT[node];
		return p < 0 || hasNode(mask, p);
	}

	public static boolean meetsGrade(SorcererData d, int node) {
		return node != ULTIMATE_NODE || d.grade >= Grade.GRADE_2;
	}

	public static boolean canUnlock(SorcererData d, int node) {
		return Origins.hasInnate(d.innate)
				&& node >= 1 && node < NODES
				&& !hasNode(d, node)
				&& parentSatisfied(d.techniqueTreeMask, node)
				&& meetsGrade(d, node)
				&& availablePoints(d) >= NODE_COST[node];
	}

	/** Desbloqueia um nó na árvore gastando Pontos de Técnica; ativas novas entram num slot vazio se houver. */
	public static boolean unlock(SorcererData d, int node) {
		if (!canUnlock(d, node)) {
			return false;
		}
		d.techniqueTreeMask |= (1 << node) | 1;
		d.techniqueTreeMasks[d.innate] = (short) d.techniqueTreeMask;
		if (node < ACTIVES) {
			int tech = Techniques.innateTech(d.innate, node);
			boolean slotted = false;
			for (int s = 0; s < Techniques.TOTAL_SLOTS; s++) {
				slotted |= d.slots[s] == tech;
			}
			for (int s = 0; s < Techniques.TOTAL_SLOTS && !slotted; s++) {
				if (d.slots[s] == Techniques.NONE) {
					d.slots[s] = (short) tech;
					slotted = true;
				}
			}
		}
		d.markAttributesDirty();
		d.techDirty = true;
		return true;
	}

	/**
	 * Reinicia os pontos da árvore da técnica inata (mantendo a habilidade inicial e o nível/XP).
	 * No Survival custa {@link #RESPEC_TP_COST} TP; no Criativo é gratuito.
	 */
	public static boolean respec(SorcererData d, boolean free) {
		if ((d.techniqueTreeMask & ~1) == 0) {
			return false;
		}
		if (!free && d.trainingPoints < RESPEC_TP_COST) {
			return false;
		}
		if (!free) {
			d.trainingPoints -= RESPEC_TP_COST;
			d.markSheetDirty();
		}
		d.techniqueTreeMask = 1;
		if (Origins.hasInnate(d.innate)) {
			d.techniqueTreeMasks[d.innate] = 1;
		}
		for (int s = 0; s < Techniques.TOTAL_SLOTS; s++) {
			int t = d.slots[s];
			if (Techniques.isInnate(t) && Techniques.abilityIndex(t) > 0) {
				d.slots[s] = Techniques.NONE;
			}
		}
		d.markAttributesDirty();
		d.techDirty = true;
		return true;
	}

	/** Potência pelo nível da técnica (1..16): +1,5% por nível acima de 1 (teto +22,5% no Nv 16). */
	public static float potency(int techLevel) {
		int clamped = Math.max(1, Math.min(MAX_LEVEL, techLevel));
		return 1f + 0.015f * (clamped - 1);
	}

	public static float innateCostMultiplier(SorcererData d) {
		return hasPassive(d, 1) ? PASSIVE_2_COST_MULT : 1f;
	}

	public static float innateCooldownMultiplier(SorcererData d) {
		return hasPassive(d, 1) ? PASSIVE_2_CD_MULT : 1f;
	}

	public static float innateDamageMultiplier(SorcererData d) {
		return hasPassive(d, 2) ? PASSIVE_3_POWER_MULT : 1f;
	}
}
