package com.sorcerersandcurses.logic;

/**
 * Técnicas máximas como entidades físicas (Fase 6B, sugestão 3): Meteoro (Chamas 5), Fuga (Santuário 5) e Supernova
 * (Sangue 5). Números e regras puras, sem Minecraft. O Azul Máximo está em {@link LimitlessOrbLogic}.
 */
public final class CataclysmLogic {
	// ---------------- Meteoro ----------------
	/** Queda: do céu até o ponto mirado no mesmo tempo do antigo aviso ({@link InnateKits#METEOR_DELAY}). */
	public static final int METEOR_FALL_TICKS = InnateKits.METEOR_DELAY;
	/** Altura de partida e recuo horizontal (para trás do conjurador): a queda vem inclinada. */
	public static final float METEOR_HEIGHT = 28f;
	public static final float METEOR_BACK = 10f;
	/** Raio da explosão (o mesmo do antigo aviso) e da cratera. */
	public static final float METEOR_RADIUS = 6f;
	public static final float METEOR_CRATER = 3.5f;
	/** Ticks do impacto no cliente (bola de fogo, anéis e coluna de fumaça). */
	public static final int METEOR_IMPACT_TICKS = 24;
	/** Raio visual da rocha. */
	public static final float METEOR_VISUAL_RADIUS = 1.6f;

	// ---------------- Fuga ----------------
	/** Carga do arco de chamas na mão (= o antigo aviso, {@link InnateKits#FUGA_DELAY}). */
	public static final int FUGA_CHARGE_TICKS = InnateKits.FUGA_DELAY;
	/** Voo: blocos por tick, teto de ticks, passo da colisão amostrada. */
	public static final float FUGA_SPEED = 2.5f;
	public static final int FUGA_MAX_FLIGHT = 24;
	public static final float FUGA_STEP = 0.5f;
	public static final float FUGA_HIT_RADIUS = 0.5f;
	/** Raio da explosão em chamas. */
	public static final float FUGA_RADIUS = 5.5f;
	/** Ticks da coluna de fogo no cliente. */
	public static final int FUGA_IMPACT_TICKS = 26;

	// ---------------- Supernova ----------------
	/** Orbes de sangue comprimido que giram em volta do conjurador antes de explodir. */
	public static final int NOVA_ORBS = 6;
	public static final int NOVA_CHARGE_TICKS = 10;
	/** Raio da órbita no fim da carga e raio de explosão base (× alcance). */
	public static final float NOVA_ORBIT = 1.6f;
	public static final float NOVA_RADIUS = 5f;
	/** Ticks dos estilhaços no cliente. */
	public static final int NOVA_BURST_TICKS = 14;

	private CataclysmLogic() {}

	/** Progresso da queda do Meteoro (0..1), acelerando (easeInQuad): parece cair pelo peso. */
	public static float meteorFall(float age) {
		return Easing.inQuad(age / METEOR_FALL_TICKS);
	}

	/** Comprimento do arco de chamas na carga da Fuga: nasce com easeOutBack. */
	public static float fugaDraw(float age) {
		return Easing.outBack(age / FUGA_CHARGE_TICKS);
	}

	/** Voo da Fuga acabou? (chegou no alvo mirado ou no teto de ticks) */
	public static boolean fugaArrived(float travelled, float targetDist, int age) {
		return travelled >= targetDist || age >= FUGA_MAX_FLIGHT;
	}

	/** Raio da órbita dos orbes na carga da Supernova: abrem com easeOutBack. */
	public static float novaOrbit(float age) {
		return NOVA_ORBIT * Easing.outBack(age / NOVA_CHARGE_TICKS);
	}

	/** Ângulo do orbe {@code k}: espaçados por igual e girando mais rápido no fim da carga. */
	public static float novaAngle(int k, float age) {
		float u = Easing.clamp01(age / NOVA_CHARGE_TICKS);
		return k * (float) (Math.PI * 2.0 / NOVA_ORBS) + u * u * 7f;
	}

	/** Distância dos estilhaços ao centro {@code t} ticks depois da explosão (easeOutExpo até o raio). */
	public static float novaShrapnel(float t, float radius) {
		return radius * Easing.outExpo(t / NOVA_BURST_TICKS);
	}
}
