package com.sorcerersandcurses.logic;

/**
 * Sistema de Reconhecimento / Fama (Fase 4.5). Ganho ao concluir contratos do Mission Board;
 * usado futuramente para reputação, títulos, NPCs e desbloqueios. Lógica PURA com JUnit.
 */
public final class Fame {
	public static final int MAX = 1_000_000;

	public static final int[] THRESHOLDS = {0, 50, 200, 600, 1500, 4000};
	public static final String[] RANK_KEYS = {"unknown", "promising", "known", "respected", "renowned", "legendary"};
	public static final int[] RANK_COLORS = {0xFF9A93A8, 0xFF7AD7F0, 0xFF7BD88F, 0xFFFFC85A, 0xFFE07BF0, 0xFFFF6E4A};
	public static final int RANK_COUNT = RANK_KEYS.length;

	/** Fama base por grau da missão do Mission Board (Grau 4 .. Especial). */
	public static final int[] BOARD_FAME_BASE = {10, 25, 50, 90, 150, 250};

	private Fame() {}

	public static int clamp(int value) {
		return Math.max(0, Math.min(MAX, value));
	}

	public static int rank(int fame) {
		int f = clamp(fame);
		for (int i = RANK_COUNT - 1; i >= 0; i--) {
			if (f >= THRESHOLDS[i]) {
				return i;
			}
		}
		return 0;
	}

	/** Pontos necessários para o próximo ranque, ou 0 se já estiver no máximo. */
	public static int nextThreshold(int fame) {
		int r = rank(fame);
		return r + 1 < RANK_COUNT ? THRESHOLDS[r + 1] : 0;
	}

	/** Fama de recompensa de jogo, com o multiplicador da dificuldade. */
	public static int scaled(SorcererData d, int amount) {
		return amount <= 0 ? amount : Math.max(1, Math.round(amount * d.diffFameMult));
	}

	/** Fama de jogo (missões, Quadro, Cortina, Mestres): aplica a dificuldade. {@link #add} fica bruto. */
	public static boolean grant(SorcererData d, int amount) {
		return add(d, scaled(d, amount));
	}

	/** Soma Fama ao jogador. Retorna true se subiu de ranque de Reconhecimento. */
	public static boolean add(SorcererData d, int amount) {
		if (amount <= 0) {
			return false;
		}
		int oldRank = rank(d.fame);
		int next = clamp(d.fame + amount);
		if (next == d.fame) {
			return false;
		}
		d.fame = next;
		d.markSheetDirty();
		return rank(next) > oldRank;
	}

	public static boolean set(SorcererData d, int value) {
		int next = clamp(value);
		if (next == d.fame) {
			return false;
		}
		d.fame = next;
		d.markSheetDirty();
		return true;
	}

	/** Trocas grátis por dia no Mission Board: 1 padrão; 2 a partir do ranque Conhecido (200 Fama). */
	public static int freeRerolls(int fame) {
		return rank(fame) >= 2 ? 2 : 1;
	}

	/** Multiplicador de TP nas missões do Mission Board: +10% a partir do ranque Renomado (1500 Fama). */
	public static float boardTpMult(int fame) {
		return rank(fame) >= 4 ? 1.10f : 1.0f;
	}

	public static int boardReward(int cardGrade, byte type, int playerGrade) {
		int g = Grade.clamp(cardGrade);
		int t = MissionBoard.validType(type) ? type : MissionBoard.EXORCISM;
		return Math.max(1, Math.round(BOARD_FAME_BASE[g] * MissionBoard.TYPE_MULT[t] * MissionBoard.gradeMult(g, playerGrade)));
	}

	public static int dailyBonus(int playerGrade) {
		return BOARD_FAME_BASE[Grade.clamp(playerGrade)];
	}
}
