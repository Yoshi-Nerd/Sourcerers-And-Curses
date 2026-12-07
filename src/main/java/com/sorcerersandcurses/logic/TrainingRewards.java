package com.sorcerersandcurses.logic;

/**
 * Treino guiado no Boneco (Fase 6B): recompensa de TP só na primeira conclusão de cada desafio.
 * A marca fica em bits de {@link SorcererData#storyFlags} (nada novo no formato salvo).
 */
public final class TrainingRewards {
	public static final int CHALLENGES = 3;
	/** TP da primeira conclusão: Ritmo, Força, Kokusen. */
	public static final int[] REWARD_TP = {10, 15, 25};
	/** Notas 0 = S .. 3 = C. */
	public static final int GRADE_C = 3;
	private static final long[] FLAGS = {StoryFlags.TRAINING_1_DONE, StoryFlags.TRAINING_2_DONE, StoryFlags.TRAINING_3_DONE};

	private TrainingRewards() {}

	public static boolean done(SorcererData d, int challenge) {
		return challenge >= 0 && challenge < CHALLENGES && d.hasFlag(FLAGS[challenge]);
	}

	/** Marca o desafio e devolve o TP dado (0 se inválido ou já concluído antes). */
	public static int claim(SorcererData d, int challenge, int grade) {
		if (challenge < 0 || challenge >= CHALLENGES || grade < 0 || grade > GRADE_C || done(d, challenge)) {
			return 0;
		}
		d.setFlag(FLAGS[challenge], true);
		d.trainingPoints += REWARD_TP[challenge];
		return REWARD_TP[challenge];
	}
}
