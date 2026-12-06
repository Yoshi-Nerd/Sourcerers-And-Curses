package com.sorcerersandcurses.logic;

/**
 * Grau das criaturas hostis (Grau 4 até Especial): sorteio natural, escalonamento de atributos,
 * multiplicador de XP por abate e cores de exibição. Lógica PURA, sem Minecraft, coberta por JUnit.
 *
 * Grau Especial (e Semi-Especial) não nascem naturalmente: ficam reservados para chefes de história.
 */
public final class MobGrades {
	public static final byte NONE = -1;

	// Pesos de spawn natural (soma = 100): maioria Grau 4 e 3, menos Grau 2, raro Grau 1.
	public static final int WEIGHT_GRADE_4 = 50;
	public static final int WEIGHT_GRADE_3 = 32;
	public static final int WEIGHT_GRADE_2 = 13;
	public static final int WEIGHT_GRADE_1 = 5;

	// Multiplicadores de vida, dano, armadura extra e XP por grau (índice = Grade.*).
	private static final double[] HEALTH_MULT = {1.00, 1.60, 2.80, 5.00, 8.50, 14.00};
	private static final double[] DAMAGE_MULT = {1.00, 1.30, 1.75, 2.35, 3.10, 4.00};
	private static final double[] ARMOR_BONUS = {0.0, 3.0, 6.0, 10.0, 14.0, 18.0};
	private static final float[] XP_MULT = {1.0f, 1.4f, 2.1f, 3.2f, 4.5f, 6.5f};
	/** TP bônus concedido ao exorcizar criaturas naturais raras (Grau 2+). */
	private static final int[] BONUS_TP = {0, 0, 8, 22, 45, 90};

	/** Escalonamento adaptativo por nível do jogador próximo (a partir do nível 10). */
	public static final int LEVEL_SCALE_START = 10;
	public static final double LEVEL_HEALTH_STEP = 0.025;
	public static final double LEVEL_DAMAGE_STEP = 0.015;

	/** Cor de exibição do grau no HUD (Lock-on, Mission Board). */
	public static final int[] COLORS = {
			0xFFB8B2C4, // Grau 4
			0xFF7AD7F0, // Grau 3
			0xFF7BD88F, // Grau 2
			0xFFFFC85A, // Grau 1
			0xFFE07BF0, // Semi-Especial
			0xFFFF5A5A  // Especial
	};

	private MobGrades() {}

	public static boolean valid(int grade) {
		return grade >= 0 && grade < Grade.COUNT;
	}

	/** Sorteia o grau natural de um hostil comum dado um inteiro 0..99. Nunca devolve Semi-Especial nem Especial. */
	public static byte rollNatural(int r0_99) {
		int r = Math.floorMod(r0_99, 100);
		if (r < WEIGHT_GRADE_4) {
			return Grade.GRADE_4;
		}
		if (r < WEIGHT_GRADE_4 + WEIGHT_GRADE_3) {
			return Grade.GRADE_3;
		}
		if (r < WEIGHT_GRADE_4 + WEIGHT_GRADE_3 + WEIGHT_GRADE_2) {
			return Grade.GRADE_2;
		}
		return Grade.GRADE_1;
	}

	/**
	 * Sorteio natural adaptado ao grau do jogador mais próximo: em graus altos aparecem mais maldições
	 * Grau 2/1 e, a partir de Grau 2, uma chance rara de Semi-Especial. Nunca sorteia Grau Especial.
	 */
	public static byte rollNaturalForGrade(int playerGrade, int r0_99) {
		int pg = Grade.clamp(playerGrade);
		if (pg <= Grade.GRADE_4) {
			return rollNatural(r0_99);
		}
		int r = Math.floorMod(r0_99, 100);
		if (pg == Grade.GRADE_3) {
			if (r < 30) return Grade.GRADE_4;
			if (r < 68) return Grade.GRADE_3;
			if (r < 90) return Grade.GRADE_2;
			return Grade.GRADE_1;
		}
		if (pg == Grade.GRADE_2) {
			if (r < 15) return Grade.GRADE_4;
			if (r < 45) return Grade.GRADE_3;
			if (r < 78) return Grade.GRADE_2;
			if (r < 97) return Grade.GRADE_1;
			return Grade.SEMI_SPECIAL;
		}
		// Grau 1, Semi-Especial ou Especial: combate de alto nível no mundo aberto.
		if (r < 8) return Grade.GRADE_4;
		if (r < 26) return Grade.GRADE_3;
		if (r < 58) return Grade.GRADE_2;
		if (r < 90) return Grade.GRADE_1;
		return Grade.SEMI_SPECIAL;
	}

	/** Multiplicador extra de vida para mobs naturais perto de jogadores acima do nível 10. */
	public static double levelHealthScale(int playerLevel) {
		return 1.0 + Math.max(0, playerLevel - LEVEL_SCALE_START) * LEVEL_HEALTH_STEP;
	}

	/** Multiplicador extra de dano para mobs naturais perto de jogadores acima do nível 10. */
	public static double levelDamageScale(int playerLevel) {
		return 1.0 + Math.max(0, playerLevel - LEVEL_SCALE_START) * LEVEL_DAMAGE_STEP;
	}

	public static double healthMult(int grade) {
		return valid(grade) ? HEALTH_MULT[grade] : 1.0;
	}

	public static double damageMult(int grade) {
		return valid(grade) ? DAMAGE_MULT[grade] : 1.0;
	}

	public static double armorBonus(int grade) {
		return valid(grade) ? ARMOR_BONUS[grade] : 0.0;
	}

	/** Multiplicador de XP de personagem ao eliminar a criatura. */
	public static float xpMult(int grade) {
		return valid(grade) ? XP_MULT[grade] : 1f;
	}

	/** TP extra ao exorcizar criaturas de Grau 2 ou superior (fora de spawner). */
	public static int bonusTp(int grade) {
		return valid(grade) ? BONUS_TP[grade] : 0;
	}

	public static int color(int grade) {
		return COLORS[Grade.clamp(grade)];
	}
}
