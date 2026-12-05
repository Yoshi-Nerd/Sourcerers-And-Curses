package com.sorcerersandcurses.logic;

/**
 * Flags de história como bits de um único long no SorcererData.
 * Ler uma flag é uma operação de bit, sem Map nem NBT em tempo de jogo.
 * Nunca reordene: o índice do bit é o formato salvo.
 */
public final class StoryFlags {
	public static final long CE_UNLOCKED = 1L;
	public static final long SUKUNA_VESSEL = 1L << 1;
	public static final long CHAPTER_1_COMPLETED = 1L << 2;
	/** Raça e clã escolhidos na criação do personagem (permanente). */
	public static final long ORIGIN_CHOSEN = 1L << 3;

	/** Nomes na mesma ordem dos bits, usados pelo comando /sc flag. */
	public static final String[] NAMES = {"ce_unlocked", "sukuna_vessel", "chapter_1_completed", "origin_chosen"};

	private StoryFlags() {}

	public static long bit(int index) {
		return 1L << index;
	}
}
