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
	/** Teleporte inicial ao pátio da Escola já aplicado (protege saves antigos). */
	public static final long INITIAL_SPAWN_DONE = 1L << 4;
	/** Técnicas de topo ensinadas por mentores NPC (side-quests / pré-requisitos da Árvore de Habilidades). */
	public static final long SIMPLE_DOMAIN_LEARNED = 1L << 5;
	public static final long RCT_LEARNED = 1L << 6;
	public static final long DOMAIN_LEARNED = 1L << 7;
	public static final long CHAPTER_2_COMPLETED = 1L << 8;
	/** Interlúdio do Arco do Junpei concluído e o desfecho da escolha final (só um dos dois fica marcado). */
	public static final long JUNPEI_ARC_COMPLETED = 1L << 9;
	public static final long JUNPEI_REDEEMED = 1L << 10;
	public static final long JUNPEI_FALLEN = 1L << 11;
	public static final long CHAPTER_3_COMPLETED = 1L << 12;
	/** Treino guiado no Boneco: primeira conclusão de cada desafio (TP pago uma vez). */
	public static final long TRAINING_1_DONE = 1L << 13;
	public static final long TRAINING_2_DONE = 1L << 14;
	public static final long TRAINING_3_DONE = 1L << 15;
	/** Permadeath (O Mais Honrado): o personagem renasceu e pode escolher outra dificuldade na tela de Origem. */
	public static final long DIFFICULTY_REPICK = 1L << 16;
	/** Talismã da Fortuna já dado pela primeira morte de Mahito / Hanami. */
	public static final long FORTUNE_MAHITO = 1L << 17;
	public static final long FORTUNE_HANAMI = 1L << 18;

	/** Nomes na mesma ordem dos bits, usados pelo comando /sc flag. */
	public static final String[] NAMES = {"ce_unlocked", "sukuna_vessel", "chapter_1_completed", "origin_chosen",
			"initial_spawn_done", "simple_domain_learned", "rct_learned", "domain_learned", "chapter_2_completed",
			"junpei_arc_completed", "junpei_redeemed", "junpei_fallen", "chapter_3_completed",
			"training_1_done", "training_2_done", "training_3_done",
			"difficulty_repick", "fortune_mahito", "fortune_hanami"};

	private StoryFlags() {}

	public static long bit(int index) {
		return 1L << index;
	}
}
