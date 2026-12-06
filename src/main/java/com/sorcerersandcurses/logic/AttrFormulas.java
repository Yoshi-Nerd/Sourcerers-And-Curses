package com.sorcerersandcurses.logic;

/**
 * Quanto cada ponto efetivo de atributo vale. Fonte única para o servidor (modificadores)
 * e para a Ficha no cliente (valores exibidos), para os dois nunca divergirem.
 */
public final class AttrFormulas {
	public static final double FOR_ATTACK_DAMAGE = 0.22; // + dano por ponto
	public static final double FOR_KNOCKBACK = 0.015;
	public static final double RES_HEALTH = 1.5; // + vida por ponto (0,75 coração)
	public static final double RES_ARMOR = 0.15;
	public static final double RES_KB_RESIST = 0.007;
	public static final double RES_KB_RESIST_CAP = 0.65;
	public static final double AGI_SPEED = 0.006; // +0,6% velocidade por ponto
	public static final double AGI_ATTACK_SPEED = 0.014; // +1,4% ritmo de ataque por ponto

	/** Regeneração de vida fora de combate: base + bônus por ponto efetivo de RES (vida por segundo). */
	public static final float HEALTH_REGEN_BASE = 0.25f;
	public static final float HEALTH_REGEN_PER_RES = 0.018f;

	private AttrFormulas() {}

	/** Vida por segundo recuperada fora de combate. RES 0 = 0,25/s; RES 50 = 1,15/s. */
	public static float healthRegenPerSecond(float effectiveRes) {
		return HEALTH_REGEN_BASE + effectiveRes * HEALTH_REGEN_PER_RES;
	}

	public static double knockbackResist(float effectiveRes) {
		return Math.min(RES_KB_RESIST_CAP, effectiveRes * RES_KB_RESIST);
	}
}
