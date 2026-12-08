package com.sorcerersandcurses.logic;

/**
 * Vazio Roxo (Ilimitado, habilidade 5) como entidade física: números e regras puras (sem Minecraft).
 * Carga presa à frente do conjurador, depois voo reto abrindo um túnel esférico e ferindo quem está na hitbox.
 */
public final class HollowPurpleLogic {
	/** Fase de carga: Azul e Vermelho orbitam e convergem à frente do conjurador. */
	public static final int CHARGE_TICKS = 30;
	/** Fase de voo em linha reta. */
	public static final int FLIGHT_TICKS = 100;
	/** Blocos por tick no voo (100 ticks = 90 blocos). */
	public static final float SPEED = 0.9f;
	/** Distância do centro da carga aos olhos do conjurador. */
	public static final float CHARGE_DISTANCE = 3.0f;
	/** Lado da hitbox (5×5×5): dano em quem estiver dentro. */
	public static final float HITBOX = 5.0f;
	/** Raio da esfera que apaga blocos (túnel de 6 blocos de diâmetro). */
	public static final float CARVE_RADIUS = 3.0f;
	/** Teto de blocos apagados por tick (segurança de TPS). */
	public static final int MAX_CARVE_PER_TICK = 256;
	/**
	 * Dano em pulsos: a cada N ticks quem está na hitbox leva {@link #PULSE_MULT} × dano da técnica, no máximo
	 * {@link #MAX_HITS_PER_TARGET} vezes por alvo. Quem é atravessado fica ~6 ticks na hitbox, então leva os 3
	 * pulsos: total 1,25 × (igual às outras finalizações telegrafadas), sem depender do alinhamento dos ticks.
	 */
	public static final int HIT_INTERVAL = 2;
	public static final int MAX_HITS_PER_TARGET = 3;
	public static final float PULSE_MULT = InnateKits.TELEGRAPH_MULT / MAX_HITS_PER_TARGET;
	/** Lentidão no conjurador durante a carga (amplificador 1 = −30%). */
	public static final int CHARGE_SLOW_AMP = 1;
	/** Raio visual da esfera no voo (cliente). */
	public static final float VISUAL_RADIUS = 2.6f;
	/** Tremor (cliente): intensidade no disparo e no voo, alcance em blocos até zerar. */
	public static final float FIRE_SHAKE = 3.5f;
	public static final float FLIGHT_SHAKE = 1.1f;
	public static final float SHAKE_RANGE = 48f;

	private HollowPurpleLogic() {}

	/**
	 * Casca frontal: o bloco (centro em bx+0,5...) está dentro da esfera atual e fora da esfera do tick anterior.
	 * Sem esfera anterior ({@code hasPrev = false}) vale a esfera inteira.
	 */
	public static boolean carves(int bx, int by, int bz, double cx, double cy, double cz, double px, double py, double pz,
			boolean hasPrev, float r) {
		double r2 = (double) r * r;
		double dx = bx + 0.5 - cx, dy = by + 0.5 - cy, dz = bz + 0.5 - cz;
		if (dx * dx + dy * dy + dz * dz > r2) {
			return false;
		}
		if (!hasPrev) {
			return true;
		}
		double qx = bx + 0.5 - px, qy = by + 0.5 - py, qz = bz + 0.5 - pz;
		return qx * qx + qy * qy + qz * qz > r2;
	}

	/** Pulso de dano neste tick de voo? (o primeiro tick de voo já fere) */
	public static boolean pulseTick(int flightAge) {
		return flightAge >= 0 && flightAge % HIT_INTERVAL == 0;
	}

	/** Dano total máximo num alvo, em múltiplos do dano da técnica. */
	public static float maxTotalMultiplier() {
		return PULSE_MULT * MAX_HITS_PER_TARGET;
	}

	/** Dano de cada pulso a partir do dano da técnica. */
	public static float pulseDamage(float techDamage) {
		return techDamage * PULSE_MULT;
	}

	/** Raio da órbita Azul/Vermelho na carga (0..1 de progresso): fecha com easeInOutQuad até zero. */
	public static float orbitRadius(float u) {
		return 1.8f * (1f - Easing.inOutQuad(u));
	}

	/** Ângulo da órbita: acelera conforme convergem. */
	public static float orbitAngle(float u) {
		u = Easing.clamp01(u);
		return u * u * 9f;
	}

	/** Escala do Roxo no voo: nasce com easeOutBack e some nos últimos 10 ticks com easeInQuad. */
	public static float flightScale(float flightAge) {
		float grow = Easing.outBack(flightAge / 5f);
		float fade = 1f - Easing.inQuad((flightAge - (FLIGHT_TICKS - 10)) / 10f);
		return grow * fade;
	}
}
