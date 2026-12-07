package com.sorcerersandcurses.logic;

/**
 * Retornos Decrescentes (Diminishing Returns) para controle de grupo em PvP (jogador contra jogador).
 *
 * Dentro de uma janela de 15 s (300 ticks) após o último controle daquela categoria, aplicações
 * repetidas têm duração reduzida:
 * - 1º controle: 100%
 * - 2º controle: 50%
 * - 3º controle: 25%
 * - 4º+ controle: imune (0 ticks) até a janela expirar.
 *
 * Lógica pura, sem alocação.
 */
public final class CrowdControlLogic {
	public static final int CAT_STUN = 0;
	public static final int CAT_ROOT = 1;
	public static final int CAT_SILENCE = 2;
	public static final int CAT_COUNT = 3;

	/** Janela de decaimento dos Retornos Decrescentes: 15 segundos (300 ticks). */
	public static final int DR_WINDOW_TICKS = 300;
	public static final int IMMUNE_STAGE = 3;

	private CrowdControlLogic() {}

	/**
	 * Aplica um controle de categoria {@code category} em {@code target} no tick {@code now}.
	 * @return duração efetiva em ticks (&ge; 1) ou 0 se imune
	 */
	public static int apply(SorcererData target, int category, int baseTicks, long now) {
		if (category < 0 || category >= CAT_COUNT || baseTicks <= 0) {
			return 0;
		}
		if (now >= target.ccDrResetAt[category]) {
			target.ccDrStage[category] = 0;
		}
		int stage = target.ccDrStage[category] & 0xFF;
		if (stage >= IMMUNE_STAGE) {
			return 0;
		}
		int effective = Math.max(1, baseTicks >> stage);
		target.ccDrStage[category] = (byte) (stage + 1);
		target.ccDrResetAt[category] = now + DR_WINDOW_TICKS;
		return effective;
	}

	/** Retorna o estágio atual de DR (0..3), considerando expiração da janela no tick {@code now}. */
	public static int stage(SorcererData target, int category, long now) {
		if (category < 0 || category >= CAT_COUNT || now >= target.ccDrResetAt[category]) {
			return 0;
		}
		return target.ccDrStage[category] & 0xFF;
	}

	public static void reset(SorcererData target) {
		for (int i = 0; i < CAT_COUNT; i++) {
			target.ccDrStage[i] = 0;
			target.ccDrResetAt[i] = 0;
		}
	}
}
