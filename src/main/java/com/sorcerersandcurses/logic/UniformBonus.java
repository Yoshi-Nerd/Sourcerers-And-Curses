package com.sorcerersandcurses.logic;

/**
 * Bônus de conjunto do Uniforme da Escola Jujutsu (lógica pura, testável em JUnit):
 * - 2+ peças: +12% regeneração de Energia Amaldiçoada (ou +12% estamina para Corpo Restringido).
 * - 4 peças (conjunto completo): +10% Estamina máxima e -10% dano mágico/técnico recebido.
 */
public final class UniformBonus {
	public static final int PIECES_TIER_1 = 2;
	public static final int PIECES_FULL = 4;

	public static final float CE_REGEN_MULT = 1.12f;
	public static final float STAMINA_MAX_MULT = 1.10f;
	public static final float MAGIC_DAMAGE_MULT = 0.90f;

	private UniformBonus() {}

	public static float ceRegenMult(int pieces) {
		return pieces >= PIECES_TIER_1 ? CE_REGEN_MULT : 1.0f;
	}

	public static float staminaMaxMult(int pieces) {
		return pieces >= PIECES_FULL ? STAMINA_MAX_MULT : 1.0f;
	}

	public static float magicDamageTakenMult(int pieces) {
		return pieces >= PIECES_FULL ? MAGIC_DAMAGE_MULT : 1.0f;
	}
}
