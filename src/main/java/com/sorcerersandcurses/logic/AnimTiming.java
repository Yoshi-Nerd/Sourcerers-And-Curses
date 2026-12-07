package com.sorcerersandcurses.logic;

/**
 * Tempo das animações de corpo (Fase 6B, Etapa 3): duração e tick de impacto de cada uma. O servidor usa o
 * tick de impacto como atraso do VFX, para o efeito nascer no quadro exato do golpe. Deve bater com
 * {@code assets/sorcerers/player_animations/sorcerers.animation.json} (o AnimTimingTest confere).
 */
public final class AnimTiming {
	/** Ids de animação (mesmos do AnimPayload). Nunca reordene. */
	public static final byte CAST = 0;
	public static final byte SEAL = 1;
	public static final byte CHARGE = 2;
	public static final byte DOMAIN = 3;
	public static final byte HIT = 4;
	public static final byte DODGE = 5;
	public static final byte VICTORY = 6;
	public static final byte JAB_L = 7;
	public static final byte JAB_R = 8;
	public static final byte HOOK = 9;
	public static final byte COMBO_HEAVY = 10;
	public static final byte FINISHER = 11;
	/** Recuo com o golpe vindo da esquerda / direita de quem apanha. */
	public static final byte HIT_L = 12;
	public static final byte HIT_R = 13;
	public static final int BASIC_COUNT = 14;
	/** Selo por família inata: SEAL_FAMILY_BASE + família (0..INNATE_COUNT-1). */
	public static final byte SEAL_FAMILY_BASE = 20;
	public static final int ID_LIMIT = SEAL_FAMILY_BASE + Origins.INNATE_COUNT;

	/** Nome no arquivo de animação, por id (null = id livre). */
	public static final String[] NAMES = new String[ID_LIMIT];
	/** Duração em ticks e tick de impacto, por id. */
	public static final int[] LENGTH = new int[ID_LIMIT];
	public static final int[] IMPACT = new int[ID_LIMIT];

	static {
		def(CAST, "cast", 10, 2);
		def(SEAL, "seal", 12, 2);
		def(CHARGE, "charge", 14, Techniques.HEAVY_WINDUP);
		def(DOMAIN, "domain", 32, 4);
		def(HIT, "hit", 8, 0);
		def(DODGE, "dodge", 8, 0);
		def(VICTORY, "victory", 24, 6);
		def(JAB_L, "jab_l", 6, 2);
		def(JAB_R, "jab_r", 6, 2);
		def(HOOK, "hook", 8, 3);
		def(COMBO_HEAVY, "combo_heavy", 9, 4);
		def(FINISHER, "finisher", 12, 5);
		def(HIT_L, "hit_l", 8, 0);
		def(HIT_R, "hit_r", 8, 0);
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			def(SEAL_FAMILY_BASE + f, "seal_" + Origins.INNATE_KEYS[f], 12, 2);
		}
	}

	private AnimTiming() {}

	private static void def(int id, String name, int length, int impact) {
		NAMES[id] = name;
		LENGTH[id] = length;
		IMPACT[id] = impact;
	}

	public static boolean valid(int id) {
		return id >= 0 && id < ID_LIMIT && NAMES[id] != null;
	}

	/**
	 * Recuo direcional: golpe de frente ou de trás usa {@link #HIT}; dos lados, {@link #HIT_L}/{@link #HIT_R}.
	 * @param victimYaw yaw (graus) de quem apanha; (dx, dz) = posição do atacante menos a da vítima
	 */
	public static byte hitFrom(float victimYaw, double dx, double dz) {
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1e-4) {
			return HIT;
		}
		double yaw = Math.toRadians(victimYaw);
		double fx = -Math.sin(yaw);
		double fz = Math.cos(yaw);
		double ax = dx / len;
		double az = dz / len;
		double front = fx * ax + fz * az;
		if (Math.abs(front) > 0.6) {
			return HIT;
		}
		// Direita de quem olha para f = (-cos, -sin) no plano do Minecraft.
		double right = -Math.cos(yaw) * ax - Math.sin(yaw) * az;
		return right > 0 ? HIT_R : HIT_L;
	}

	/** Selo da família, ou o selo genérico sem família. */
	public static byte sealFor(int family) {
		return family >= 0 && family < Origins.INNATE_COUNT ? (byte) (SEAL_FAMILY_BASE + family) : SEAL;
	}

	/** Golpe do combo pelo tamanho da sequência (0 = 1º golpe) e tipo (pesado ou não). */
	public static byte comboHit(int index, boolean heavy, boolean finished) {
		if (finished) {
			return FINISHER;
		}
		if (heavy) {
			return COMBO_HEAVY;
		}
		int m = index % 3;
		return m == 0 ? JAB_L : (m == 1 ? JAB_R : HOOK);
	}
}
