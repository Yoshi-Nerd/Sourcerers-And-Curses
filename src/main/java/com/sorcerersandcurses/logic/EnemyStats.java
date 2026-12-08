package com.sorcerersandcurses.logic;

/**
 * Atributos base dos inimigos das missões (Fase Final, Lote D). Fonte única para o spawn
 * ({@code QuestWorld}, {@code CursedSpiritEntity}) e para {@link RecommendedLevel}, que calcula o
 * nível recomendado com estes mesmos números. Valores em docs/BALANCEAMENTO.md.
 */
public final class EnemyStats {
	// Maldição comum das missões (variante LESSER, sem grau aplicado aos atributos).
	public static final double LESSER_HEALTH = 24;
	public static final double LESSER_DAMAGE = 4.5;
	public static final double LESSER_ARMOR = 2;
	// Ondas do Capítulo 2 (e Arco do Junpei) e do Capítulo 3.
	public static final double CH2_WAVE_HEALTH = 65;
	public static final double CH2_WAVE_DAMAGE = 8.5;
	public static final double CH2_WAVE_ARMOR = 4;
	public static final double CH3_WAVE_HEALTH = 85;
	public static final double CH3_WAVE_DAMAGE = 10;
	public static final double CH3_WAVE_ARMOR = 5;

	// Portador de Dedo (ch1_q05; a Cortina reaproveita a variante, com vida e dano próprios).
	public static final double BEARER_HEALTH = 150;
	public static final double BEARER_DAMAGE = 7;
	public static final double BEARER_SPEED = 0.23;
	/** Onda de choque de curta distância: × dano de ataque (antes 1,15). */
	public static final float BEARER_WAVE_MULT = 0.9f;
	/** Rajada telegrafada à distância: × dano de ataque. */
	public static final float BEARER_BLAST_MULT = 1.1f;
	/** Aviso antes do golpe especial: 16 → 21 ticks (+30%). */
	public static final int BEARER_TELEGRAPH = 21;
	public static final int BEARER_SPECIAL_COOLDOWN = 100;

	// Chefe do ginásio da Escola Abandonada (jp_q05).
	public static final double GYM_HEALTH = 760;
	public static final double GYM_DAMAGE = 22;
	public static final int GYM_SPECIAL_COOLDOWN = 95;
	public static final float GYM_SPECIAL_MULT = 0.85f;

	// Mahito (ch2_q10).
	public static final double MAHITO_HEALTH = 380;
	public static final double MAHITO_DAMAGE = 15;
	public static final double MAHITO_ARMOR = 10;
	public static final int MAHITO_SPECIAL_COOLDOWN = 85;
	public static final float MAHITO_SPECIAL_MULT = 1.25f;
	public static final float MAHITO_DOMAIN_DAMAGE = 3.0f;
	public static final int MAHITO_DOMAIN_DURATION = 140;
	public static final int MAHITO_DOMAIN_COOLDOWN = 600;
	/** Amplificador do Wither do acerto garantido (0 = Wither I). */
	public static final int MAHITO_DOMAIN_WITHER_AMP = 0;

	// Hanami (ch3_q09).
	public static final double HANAMI_HEALTH = 860;
	public static final double HANAMI_DAMAGE = 18;
	public static final double HANAMI_ARMOR = 8;
	public static final int HANAMI_SPECIAL_COOLDOWN = 80;
	public static final float HANAMI_SPECIAL_MULT = 1.25f;
	public static final float HANAMI_DOMAIN_DAMAGE = 5.0f;
	public static final int HANAMI_DOMAIN_DURATION = 220;
	public static final int HANAMI_DOMAIN_COOLDOWN = 380;

	// Hostil natural de referência (zumbi), antes do grau e da escala de nível.
	public static final double NATURAL_HEALTH = 20;
	public static final double NATURAL_DAMAGE = 3;
	public static final double NATURAL_ARMOR = 2;

	private EnemyStats() {}
}
