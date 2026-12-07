package com.sorcerersandcurses.logic;

/**
 * Funções de easing para VFX e animação (padrão do projeto: nada de interpolação linear em escala, alfa
 * ou velocidade). Entrada t em 0..1 (fora disso é limitada); saída 0..1 (easeOutBack passa de 1 no meio).
 */
public final class Easing {
	private static final float BACK_C1 = 1.70158f;
	private static final float BACK_C3 = BACK_C1 + 1f;

	private Easing() {}

	public static float clamp01(float t) {
		return t < 0f ? 0f : (t > 1f ? 1f : t);
	}

	public static float outExpo(float t) {
		t = clamp01(t);
		return t >= 1f ? 1f : 1f - (float) Math.pow(2.0, -10.0 * t);
	}

	public static float inOutQuad(float t) {
		t = clamp01(t);
		return t < 0.5f ? 2f * t * t : 1f - (-2f * t + 2f) * (-2f * t + 2f) / 2f;
	}

	public static float outBack(float t) {
		t = clamp01(t);
		float u = t - 1f;
		return 1f + BACK_C3 * u * u * u + BACK_C1 * u * u;
	}

	public static float outCubic(float t) {
		t = clamp01(t);
		float u = 1f - t;
		return 1f - u * u * u;
	}

	public static float inQuad(float t) {
		t = clamp01(t);
		return t * t;
	}

	/** Sobe rápido e some suave: alfa típico de clarão (pico em {@code peak}, 0..1). */
	public static float flash(float t, float peak) {
		t = clamp01(t);
		if (t < peak) {
			return outExpo(t / peak);
		}
		return 1f - inOutQuad((t - peak) / (1f - peak));
	}
}
