package com.sorcerersandcurses.logic;

/**
 * Perfil sonoro por tipo de som (lógica pura): volume (e, no Minecraft, o alcance: volume 1 = 16 blocos),
 * variação de pitch e regra anti-repetição para combos rápidos. Os valores estão em docs/BALANCEAMENTO.md.
 */
public final class SfxLogic {
	/** Volume por tipo (índice = AssetCatalog.K_*): UI, leve, pesado, conjuração, ambiente, explosão, grande. */
	private static final float[] VOLUME = {1.0f, 0.9f, 1.2f, 1.0f, 0.6f, 1.8f, 2.0f};
	/** Variação máxima de pitch (±) por tipo. */
	private static final float[] PITCH_VARIANCE = {0.02f, 0.12f, 0.07f, 0.06f, 0.03f, 0.08f, 0.04f};
	/** Fração da variação abaixo da qual dois pitches seguidos soam "iguais". */
	private static final float MIN_STEP_FRACTION = 0.3f;

	private SfxLogic() {}

	public static float volume(int kind) {
		return VOLUME[kind];
	}

	public static float variance(int kind) {
		return PITCH_VARIANCE[kind];
	}

	/** Alcance audível em blocos (o Minecraft usa 16 × volume). */
	public static float range(int kind) {
		return 16.0f * VOLUME[kind];
	}

	/**
	 * Pitch de uma reprodução. {@code rnd01} em [0, 1); {@code lastPitch} é o pitch anterior do MESMO som
	 * (0 se nenhum): se ficar quase igual, o desvio é espelhado para o outro lado, evitando repetição audível.
	 */
	public static float pitch(int kind, float rnd01, float lastPitch) {
		float var = PITCH_VARIANCE[kind];
		float p = 1.0f + (rnd01 * 2.0f - 1.0f) * var;
		if (lastPitch > 0.0f && Math.abs(p - lastPitch) < var * MIN_STEP_FRACTION) {
			p = 2.0f - p;
		}
		return p;
	}
}
