package com.sorcerersandcurses.logic;

/**
 * Árvore de habilidades de classe: 8 nós por classe, comprados com pontos de classe.
 *
 * <pre>
 *            [0 tronco] → [1 tronco]
 *                  ┌──────┴──────┐
 *            [2 ramo A]     [5 ramo B]
 *            [3 ramo A]     [6 ramo B]
 *            [4 ápice A]    [7 ápice B]
 * </pre>
 * O ramo A combina com a especialização 1 e o B com a 2, mas qualquer jogador da classe compra os
 * dois. O ápice (1 ranque) exige 3 pontos no próprio ramo.
 *
 * Pontos de classe = (nível − nível em que a classe foi escolhida) / 5, menos os gastos. Os efeitos
 * são somados num array de bônus ({@link SorcererData#classBonus}) em recomputeDerived; os ganchos de
 * combate só leem uma posição desse array. Nada aqui aloca.
 */
public final class ClassTree {
	public static final int NODES = 8;
	public static final int LEVELS_PER_POINT = 5;
	public static final int APEX_BRANCH_POINTS = 3;

	// ---------- Efeitos (índices de classBonus) ----------
	/** Dano corpo a corpo (+fração). */
	public static final int MELEE_DMG = 0;
	/** Dano das técnicas inatas (+fração). */
	public static final int TECH_DMG = 1;
	/** Dano do Pulso (+fração). */
	public static final int PULSE_DMG = 2;
	/** Alcance das técnicas (+fração). */
	public static final int RANGE = 3;
	/** Duração de controles (+fração). */
	public static final int CONTROL_DUR = 4;
	/** Custo das técnicas (−fração). */
	public static final int TECH_COST = 5;
	/** Redução do bloqueio (+pontos, fração). */
	public static final int BLOCK = 6;
	/** Chance de crítico (+pontos, fração). */
	public static final int CRIT = 7;
	/** Dano recebido (−fração). */
	public static final int DMG_TAKEN = 8;
	/** Regeneração de vida (+fração). */
	public static final int REGEN = 9;
	/** Aura de cura: alcance e força (+fração). */
	public static final int HEAL_AURA = 10;
	/** Vida e dano das invocações (+fração). */
	public static final int SUMMON_STATS = 11;
	/** Invocações extras (inteiro). */
	public static final int SUMMON_SLOTS = 12;
	/** Chance de domar (+pontos, fração). */
	public static final int TAME_CHANCE = 13;
	/** Dano com ferramentas amaldiçoadas (+fração). */
	public static final int TOOL_DMG = 14;
	/** Recarga das técnicas (−fração). */
	public static final int COOLDOWN = 15;
	/** Janela do Impacto Ressonante (+ticks). */
	public static final int IMPACT_WINDOW = 16;
	/** Bônus do alvo marcado pelo Caçador (+fração). */
	public static final int MARK_DMG = 17;
	/** Dano em área (+fração). */
	public static final int AREA_DMG = 18;
	/** Dreno do reforço (−fração). */
	public static final int REINFORCE_DRAIN = 19;
	public static final int EFFECT_COUNT = 20;

	/** Se o efeito é mostrado como porcentagem (senão, número inteiro). */
	private static final boolean[] PERCENT = new boolean[EFFECT_COUNT];

	static {
		for (int i = 0; i < EFFECT_COUNT; i++) {
			PERCENT[i] = i != SUMMON_SLOTS && i != IMPACT_WINDOW;
		}
	}

	/** Ranques máximos por posição do nó (igual para todas as classes). */
	public static final int[] MAX_RANKS = {3, 3, 3, 2, 1, 3, 2, 1};

	/** [classe][nó] → efeito. Classe 0 (nenhuma) não tem árvore. */
	private static final int[][] EFFECT = {
			{},
			// Combate: corpo a corpo, Impacto e bloqueio
			{MELEE_DMG, DMG_TAKEN, CRIT, IMPACT_WINDOW, MELEE_DMG, BLOCK, REINFORCE_DRAIN, DMG_TAKEN},
			// Atirador: Pulso, alcance e marca
			{PULSE_DMG, RANGE, MARK_DMG, CRIT, PULSE_DMG, AREA_DMG, COOLDOWN, AREA_DMG},
			// Barreira: controle, custo e proteção
			{CONTROL_DUR, TECH_COST, CONTROL_DUR, TECH_DMG, CONTROL_DUR, BLOCK, DMG_TAKEN, TECH_COST},
			// Curandeiro: regeneração e aura
			{REGEN, HEAL_AURA, REGEN, DMG_TAKEN, HEAL_AURA, TECH_COST, COOLDOWN, REGEN},
			// Invocador: invocações e domar
			{SUMMON_STATS, TAME_CHANCE, SUMMON_STATS, TECH_DMG, SUMMON_STATS, TAME_CHANCE, COOLDOWN, SUMMON_SLOTS},
			// Mestre de Ferramentas: dano com ferramenta e abates
			{TOOL_DMG, MELEE_DMG, TOOL_DMG, CRIT, TOOL_DMG, MELEE_DMG, DMG_TAKEN, MELEE_DMG},
	};

	/** [classe][nó] → valor por ranque (fração, ou inteiro para slots/ticks). */
	private static final float[][] VALUE = {
			{},
			{0.04f, 0.03f, 0.03f, 1f, 0.10f, 0.05f, 0.10f, 0.10f},
			{0.05f, 0.05f, 0.04f, 0.03f, 0.10f, 0.05f, 0.05f, 0.10f},
			{0.05f, 0.04f, 0.05f, 0.05f, 0.10f, 0.05f, 0.04f, 0.10f},
			{0.08f, 0.06f, 0.06f, 0.04f, 0.10f, 0.04f, 0.04f, 0.10f},
			{0.05f, 0.03f, 0.06f, 0.04f, 0.10f, 0.03f, 0.04f, 1f},
			{0.04f, 0.03f, 0.04f, 0.03f, 0.10f, 0.04f, 0.03f, 0.10f},
	};

	private ClassTree() {}

	public static boolean hasTree(int cls) {
		return cls > Origins.CLASS_NONE && cls < Origins.CLASS_COUNT;
	}

	public static int effect(int cls, int node) {
		return hasTree(cls) && node >= 0 && node < NODES ? EFFECT[cls][node] : -1;
	}

	public static float value(int cls, int node) {
		return hasTree(cls) && node >= 0 && node < NODES ? VALUE[cls][node] : 0f;
	}

	public static boolean percent(int effect) {
		return effect >= 0 && effect < EFFECT_COUNT && PERCENT[effect];
	}

	public static boolean isApex(int node) {
		return node == 4 || node == 7;
	}

	/** Ramo do nó: 0 tronco, 1 ramo A, 2 ramo B. */
	public static int branch(int node) {
		return node < 2 ? 0 : node < 5 ? 1 : 2;
	}

	/** Nó do qual este depende (−1 = raiz). O ápice também exige {@link #APEX_BRANCH_POINTS} no ramo. */
	public static int parent(int node) {
		return switch (node) {
			case 0 -> -1;
			case 1 -> 0;
			case 2, 5 -> 1;
			default -> node - 1;
		};
	}

	/** Pontos de classe ganhos até agora. */
	public static int earnedPoints(SorcererData d) {
		if (!hasTree(d.sorcererClass) || d.classLevel <= 0) {
			return 0;
		}
		return Math.max(0, (d.level - d.classLevel) / LEVELS_PER_POINT);
	}

	public static int spentPoints(SorcererData d) {
		int s = 0;
		for (int i = 0; i < NODES; i++) {
			s += d.treeRanks[i];
		}
		return s;
	}

	public static int availablePoints(SorcererData d) {
		return earnedPoints(d) - spentPoints(d);
	}

	/** Pontos já gastos no ramo do nó (só os dois nós antes do ápice). */
	public static int branchPoints(byte[] ranks, int node) {
		int b = branch(node);
		if (b == 0) {
			return ranks[0] + ranks[1];
		}
		int first = b == 1 ? 2 : 5;
		return ranks[first] + ranks[first + 1];
	}

	/** O caminho até o nó está aberto (pai com pelo menos 1 ranque e, no ápice, 3 pontos no ramo)? */
	public static boolean unlocked(byte[] ranks, int node) {
		int parent = parent(node);
		if (parent >= 0 && ranks[parent] <= 0) {
			return false;
		}
		return !isApex(node) || branchPoints(ranks, node) >= APEX_BRANCH_POINTS;
	}

	/** Pode comprar mais um ranque deste nó agora? */
	public static boolean canSpend(SorcererData d, int node) {
		return hasTree(d.sorcererClass) && node >= 0 && node < NODES && d.treeRanks[node] < MAX_RANKS[node]
				&& availablePoints(d) > 0 && unlocked(d.treeRanks, node);
	}

	/** Compra um ranque (validado). */
	public static boolean spend(SorcererData d, int node) {
		if (!canSpend(d, node)) {
			return false;
		}
		d.treeRanks[node]++;
		d.markAttributesDirty();
		return true;
	}

	/** Zera a árvore (troca de classe, item de admin). */
	public static void reset(SorcererData d) {
		for (int i = 0; i < NODES; i++) {
			d.treeRanks[i] = 0;
		}
		d.markAttributesDirty();
	}

	/** Soma os efeitos comprados em {@code out} (zerado antes). Chamado em recomputeDerived. */
	public static void computeBonus(SorcererData d, float[] out) {
		for (int i = 0; i < EFFECT_COUNT; i++) {
			out[i] = 0f;
		}
		if (!hasTree(d.sorcererClass)) {
			return;
		}
		for (int n = 0; n < NODES; n++) {
			if (d.treeRanks[n] > 0) {
				out[EFFECT[d.sorcererClass][n]] += VALUE[d.sorcererClass][n] * d.treeRanks[n];
			}
		}
	}
}
