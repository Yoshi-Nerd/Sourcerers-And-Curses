package com.sorcerersandcurses.logic;

/**
 * Azul e Vermelho (Ilimitado, habilidades 0 e 3) como entidades físicas: números e regras puras (sem Minecraft).
 * Azul: esfera parada que puxa tudo num raio de 10 com força crescente perto do núcleo, esmaga no núcleo e implode
 * no fim. Vermelho: carga presa à mão, disparo muito rápido e explosão de repulsão (empurrão extremo, blocos num
 * raio de 4 e dano extra se o alvo bater numa parede logo depois).
 */
public final class LimitlessOrbLogic {
	// ---------------- Azul ----------------
	/** Duração total do Azul. */
	public static final int BLUE_TICKS = 80;
	/** Alcance da mira para posicionar o Azul (× multiplicador de alcance). */
	public static final float BLUE_RANGE = 16f;
	/** Raio de atração. */
	public static final float BLUE_RADIUS = 10f;
	/** Raio do núcleo (esmagamento). */
	public static final float BLUE_CORE = 1.8f;
	/** Puxão (blocos/tick) na borda e junto do núcleo; cresce com o quadrado da proximidade. */
	public static final float BLUE_PULL_MIN = 0.06f;
	public static final float BLUE_PULL_MAX = 0.55f;
	/** Quanto da velocidade antiga fica a cada tick de puxão (o resto vira atração). */
	public static final float BLUE_DRAG = 0.55f;
	/** Esmagamento: a cada N ticks quem está no núcleo leva {@link #CRUSH_MULT} × dano. */
	public static final int CRUSH_INTERVAL = 5;
	public static final float CRUSH_MULT = 0.2f;
	/** Implosão nos últimos ticks: raio e dano. */
	public static final int IMPLODE_TICKS = 5;
	public static final float IMPLODE_RADIUS = 4f;
	public static final float IMPLODE_MULT = 0.8f;
	/** Puxão da implosão (blocos/tick, para o centro). */
	public static final float IMPLODE_PULL = 0.9f;

	// ---------------- Vermelho ----------------
	/** Carga presa à frente da mão. */
	public static final int RED_CHARGE_TICKS = 15;
	/** Velocidade do disparo (blocos/tick) e voo máximo. */
	public static final float RED_SPEED = 2.4f;
	public static final int RED_MAX_FLIGHT = 40;
	/** Passo da checagem de colisão ao longo do trajeto do tick. */
	public static final float RED_STEP = 0.5f;
	/** Raio de colisão com entidades (somado à meia largura do alvo). */
	public static final float RED_HIT_RADIUS = 0.6f;
	/** Explosão: raio da repulsão, empurrão na origem (cai à metade na borda) e subida. */
	public static final float RED_REPEL_RADIUS = 5f;
	public static final float RED_KNOCKBACK = 2.2f;
	public static final float RED_KNOCKBACK_UP = 0.45f;
	/** Raio da esfera de blocos quebrados no impacto. */
	public static final float RED_CARVE_RADIUS = 4f;
	/** Janela (ticks) em que bater numa parede depois do empurrão dá dano extra. */
	public static final int WALL_WINDOW = 12;
	public static final float WALL_MULT = 0.4f;
	/** Quanto a entidade fica no ponto do impacto (anéis no cliente e checagem de parede). */
	public static final int RED_IMPACT_TICKS = 14;
	/** Vermelho num alvo marcado pelo Azul (InnateKits.RED_ON_BLUE_MULT). */
	public static final float RED_ON_BLUE_MULT = InnateKits.RED_ON_BLUE_MULT;

	private LimitlessOrbLogic() {}

	/** Puxão do Azul a {@code dist} blocos do centro: 0 fora do raio, cresce com (1 − d/R)², nunca passa do centro. */
	public static float pullStrength(float dist) {
		if (dist >= BLUE_RADIUS || dist <= 0.05f) {
			return 0f;
		}
		float k = 1f - dist / BLUE_RADIUS;
		float pull = BLUE_PULL_MIN + (BLUE_PULL_MAX - BLUE_PULL_MIN) * k * k;
		return Math.min(pull, dist * 0.5f);
	}

	/** Tick de esmagamento (o tick do surgimento já esmaga). */
	public static boolean crushTick(int age) {
		return age >= 0 && age < BLUE_TICKS - IMPLODE_TICKS && age % CRUSH_INTERVAL == 0;
	}

	/** Tick exato da implosão. */
	public static boolean implodeTick(int age) {
		return age == BLUE_TICKS - IMPLODE_TICKS;
	}

	/** Escala visual do Azul: nasce com easeOutBack e colapsa com easeInQuad durante a implosão. */
	public static float blueScale(float age) {
		float grow = Easing.outBack(age / 6f);
		float collapse = 1f - Easing.inQuad((age - (BLUE_TICKS - IMPLODE_TICKS)) / (IMPLODE_TICKS - 1f));
		return grow * collapse;
	}

	/** Empurrão do Vermelho a {@code dist} blocos do impacto: máximo na origem, metade na borda, 0 fora. */
	public static float knockback(float dist) {
		if (dist > RED_REPEL_RADIUS) {
			return 0f;
		}
		return RED_KNOCKBACK * (1f - 0.5f * Math.max(0f, dist) / RED_REPEL_RADIUS);
	}

	/** Dano do Vermelho no alvo: ×{@link #RED_ON_BLUE_MULT} se a marca do Azul foi consumida. */
	public static float redDamage(float techDamage, boolean marked) {
		return marked ? techDamage * RED_ON_BLUE_MULT : techDamage;
	}

	/** Raio do anel de choque k (0..2) aos {@code t} ticks do impacto: começa 2k ticks depois, abre com easeOutExpo. */
	public static float shockRingRadius(int k, float t) {
		float local = (t - 2f * k) / 10f;
		if (local <= 0f) {
			return 0f;
		}
		return (2f + 1.6f * k) * 2.2f * Easing.outExpo(local);
	}

	// ---------------- Azul Máximo (habilidade 4): o mesmo Azul físico em escala maior ----------------
	/** Duração (= {@link InnateKits#MAX_BLUE_TICKS}). */
	public static final int MAX_BLUE_TICKS = InnateKits.MAX_BLUE_TICKS;
	/** Raio de atração e núcleo (o núcleo é o raio do antigo vórtice). */
	public static final float MAX_BLUE_RADIUS = 14f;
	public static final float MAX_BLUE_CORE = 4.5f;
	public static final float MAX_BLUE_PULL_MAX = 0.7f;
	/** Esmaga a cada N ticks (como o pulso do antigo vórtice) com 0,75 × o dano do pulso (era 1,0). */
	public static final int MAX_CRUSH_INTERVAL = 10;
	public static final float MAX_CRUSH_MULT = 0.75f;
	/** Implosão final: raio, dano (× pulso) e cratera (blocos, respeita a regra e a Escola). */
	public static final int MAX_IMPLODE_TICKS = 6;
	public static final float MAX_IMPLODE_RADIUS = 6f;
	public static final float MAX_IMPLODE_MULT = 2.0f;
	public static final float MAX_CRATER_RADIUS = 3f;
	/** Escala visual em relação ao Azul comum. */
	public static final float MAX_VISUAL_SCALE = 2.2f;

	public static int blueTicks(boolean max) {
		return max ? MAX_BLUE_TICKS : BLUE_TICKS;
	}

	public static int implodeTicks(boolean max) {
		return max ? MAX_IMPLODE_TICKS : IMPLODE_TICKS;
	}

	public static float blueRadius(boolean max) {
		return max ? MAX_BLUE_RADIUS : BLUE_RADIUS;
	}

	public static float blueCore(boolean max) {
		return max ? MAX_BLUE_CORE : BLUE_CORE;
	}

	public static float implodeRadius(boolean max) {
		return max ? MAX_IMPLODE_RADIUS : IMPLODE_RADIUS;
	}

	public static float crushMult(boolean max) {
		return max ? MAX_CRUSH_MULT : CRUSH_MULT;
	}

	public static float implodeMult(boolean max) {
		return max ? MAX_IMPLODE_MULT : IMPLODE_MULT;
	}

	/**
	 * Dano total máximo do Azul num alvo preso no núcleo do começo ao fim, em múltiplos do dano: esmagamentos
	 * mais a implosão. Usado pelo PvpBalanceTest.
	 */
	public static float blueTotalMultiplier(boolean max) {
		int crushes = 0;
		for (int age = 0; age < blueTicks(max); age++) {
			if (crushTick(age, max)) {
				crushes++;
			}
		}
		return crushes * crushMult(max) + implodeMult(max);
	}

	/** Dano máximo do Vermelho num alvo (marca do Azul consumida + choque na parede), em múltiplos do dano. */
	public static float redTotalMultiplier() {
		return RED_ON_BLUE_MULT + WALL_MULT;
	}

	/** Puxão do Azul (comum ou Máximo) a {@code dist} blocos do centro. */
	public static float pullStrength(float dist, boolean max) {
		if (!max) {
			return pullStrength(dist);
		}
		if (dist >= MAX_BLUE_RADIUS || dist <= 0.05f) {
			return 0f;
		}
		float k = 1f - dist / MAX_BLUE_RADIUS;
		float pull = BLUE_PULL_MIN + (MAX_BLUE_PULL_MAX - BLUE_PULL_MIN) * k * k;
		return Math.min(pull, dist * 0.5f);
	}

	public static boolean crushTick(int age, boolean max) {
		if (!max) {
			return crushTick(age);
		}
		return age >= 0 && age < MAX_BLUE_TICKS - MAX_IMPLODE_TICKS && age % MAX_CRUSH_INTERVAL == 0;
	}

	public static boolean implodeTick(int age, boolean max) {
		return age == blueTicks(max) - implodeTicks(max);
	}

	/** Escala visual (já com o fator do Máximo): nasce com easeOutBack e colapsa com easeInQuad na implosão. */
	public static float blueScale(float age, boolean max) {
		if (!max) {
			return blueScale(age);
		}
		float grow = Easing.outBack(age / 10f);
		float collapse = 1f - Easing.inQuad((age - (MAX_BLUE_TICKS - MAX_IMPLODE_TICKS)) / (MAX_IMPLODE_TICKS - 1f));
		return grow * collapse * MAX_VISUAL_SCALE;
	}
}
