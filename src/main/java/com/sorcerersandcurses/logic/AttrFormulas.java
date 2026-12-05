package com.sorcerersandcurses.logic;

/**
 * Quanto cada ponto efetivo de atributo vale. Fonte única para o servidor (modificadores)
 * e para a Ficha no cliente (valores exibidos), para os dois nunca divergirem.
 */
public final class AttrFormulas {
	public static final double FOR_ATTACK_DAMAGE = 0.15; // + dano por ponto
	public static final double FOR_KNOCKBACK = 0.01;
	public static final double RES_HEALTH = 1.0; // + vida por ponto (meio coração)
	public static final double RES_ARMOR = 0.1;
	public static final double RES_KB_RESIST = 0.005;
	public static final double RES_KB_RESIST_CAP = 0.5;
	public static final double AGI_SPEED = 0.004; // +0,4% velocidade por ponto
	public static final double AGI_ATTACK_SPEED = 0.01; // +1% ritmo de ataque por ponto

	/** Regeneração de vida fora de combate: base + bônus por ponto efetivo de RES (vida por segundo). */
	public static final float HEALTH_REGEN_BASE = 0.25f;
	public static final float HEALTH_REGEN_PER_RES = 0.012f;

	private AttrFormulas() {}

	/** Vida por segundo recuperada fora de combate. RES 0 = 0,25/s; RES 50 = 0,85/s. */
	public static float healthRegenPerSecond(float effectiveRes) {
		return HEALTH_REGEN_BASE + effectiveRes * HEALTH_REGEN_PER_RES;
	}

	public static double knockbackResist(float effectiveRes) {
		return Math.min(RES_KB_RESIST_CAP, effectiveRes * RES_KB_RESIST);
	}
}
