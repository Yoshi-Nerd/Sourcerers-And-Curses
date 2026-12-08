package com.sorcerersandcurses.logic;

/**
 * Dificuldade global do mundo (Fase Final, item 15). Soma-se à dificuldade vanilla. Lógica PURA: os
 * multiplicadores ficam em cache no SorcererData ({@link #apply}) para nenhum ganho consultar o SavedData.
 * Ids são formato salvo (WorldSitesData): nunca reordene, só acrescente.
 */
public final class Difficulty {
	public static final byte ROOKIE = 0;
	public static final byte SORCERER = 1;
	public static final byte VETERAN = 2;
	public static final byte HONORED = 3;
	public static final int COUNT = 4;
	public static final byte DEFAULT = SORCERER;
	public static final String[] KEYS = {"rookie", "sorcerer", "veteran", "honored"};
	public static final int[] COLORS = {0xFF7BD88F, 0xFF7AD7F0, 0xFFFFC85A, 0xFFFF5A5A};

	/** XP de jogo. */
	public static final float[] XP = {1.5f, 1.0f, 0.8f, 0.8f};
	/** Ienes (só ganhos positivos; gastos na loja não mudam). */
	public static final float[] YEN = {1.5f, 1.0f, 0.75f, 0.75f};
	/** Fama. */
	public static final float[] FAME = {1.25f, 1.0f, 0.85f, 0.85f};
	/** Vida máxima de hostis elegíveis e chefes. */
	public static final float[] ENEMY_HP = {0.7f, 1.0f, 1.4f, 1.4f};
	/** Dano de fonte hostil (e Domínio de chefe) no jogador. */
	public static final float[] ENEMY_DAMAGE = {0.6f, 1.0f, 1.35f, 1.35f};
	/** Itens recebidos do mod (loot do Quadro e recompensas fixas; não drops vanilla). */
	public static final float[] ITEMS = {1.5f, 1.0f, 0.75f, 0.75f};

	private Difficulty() {}

	public static byte clamp(int id) {
		return id >= 0 && id < COUNT ? (byte) id : DEFAULT;
	}

	/** O Mais Honrado: a morte reinicia o personagem. */
	public static boolean permadeath(int id) {
		return clamp(id) == HONORED;
	}

	/** Copia os multiplicadores da dificuldade para o cache do jogador. */
	public static void apply(SorcererData d, int id) {
		byte k = clamp(id);
		d.diffXpMult = XP[k];
		d.diffYenMult = YEN[k];
		d.diffFameMult = FAME[k];
		d.diffItemMult = ITEMS[k];
	}

	/**
	 * Quantidade de um item recebido com o multiplicador; a fração vira chance ({@code roll01} em [0, 1)).
	 * Uma recompensa nunca some: o mínimo é 1 quando a base é positiva.
	 */
	public static int scaleCount(int base, float mult, float roll01) {
		if (base <= 0) {
			return 0;
		}
		float v = base * mult;
		int whole = (int) v;
		if (roll01 < v - whole) {
			whole++;
		}
		return Math.max(1, whole);
	}
}
