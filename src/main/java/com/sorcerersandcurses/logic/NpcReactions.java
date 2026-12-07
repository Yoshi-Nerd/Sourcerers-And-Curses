package com.sorcerersandcurses.logic;

/**
 * Reações dos NPCs ao alinhamento (Karma) e à Fama (Bloco 2, etapa 5). Lógica pura: escolhe a chave de lang
 * da saudação (Strings montadas uma vez, em cache por papel) e decide recusas de serviço. Nada vai em payload.
 */
public final class NpcReactions {
	public static final byte BAND_NONE = 0;
	/** Faixa extrema baixa: Maligno (Karma 0–19). */
	public static final byte BAND_LOW = 1;
	/** Faixa extrema alta: Herói (Karma 80–100). */
	public static final byte BAND_HIGH = 2;
	/** Ranque de Fama a partir do qual os renegados reconhecem o jogador e os contratos de elite liberam (Renomado). */
	public static final int FAME_RENOWNED = 4;

	private static final String[] LOW_KEYS = new String[Quests.NPC_KEYS.length];
	private static final String[] HIGH_KEYS = new String[Quests.NPC_KEYS.length];
	private static final String[] DISTRUST_KEYS = new String[Quests.NPC_KEYS.length];
	private static final String[] FAME_KEYS = new String[Quests.NPC_KEYS.length];
	private static final String[] JUNPEI_REDEEMED_KEYS = new String[Quests.NPC_KEYS.length];
	private static final String[] JUNPEI_FALLEN_KEYS = new String[Quests.NPC_KEYS.length];

	static {
		for (int r = 0; r < Quests.NPC_KEYS.length; r++) {
			String base = "npc.sorcerers." + Quests.NPC_KEYS[r];
			LOW_KEYS[r] = base + ".karma_low";
			HIGH_KEYS[r] = base + ".karma_high";
			DISTRUST_KEYS[r] = base + ".distrust";
			FAME_KEYS[r] = base + ".fame_known";
			if (r == Quests.NPC_JUNPEI || r == Quests.NPC_NANAMI || r == Quests.NPC_YUJI) {
				JUNPEI_REDEEMED_KEYS[r] = base + ".junpei_redeemed";
				JUNPEI_FALLEN_KEYS[r] = base + ".junpei_fallen";
			}
		}
	}

	private NpcReactions() {}

	/** Faixa extrema de Karma (só para quem tem alinhamento: nunca Maldição Desperta). */
	public static byte band(SorcererData d) {
		if (!Karma.applies(d)) {
			return BAND_NONE;
		}
		int t = Karma.tier(d);
		return t == Karma.EVIL ? BAND_LOW : t == Karma.HERO ? BAND_HIGH : BAND_NONE;
	}

	public static boolean famous(SorcererData d) {
		return Fame.rank(d.fame) >= FAME_RENOWNED;
	}

	/**
	 * Chave da saudação reativa ou {@code null} (o diálogo usa a fala atual).
	 * Escola: fala por faixa extrema de Karma. Renegados: desconfiança com Karma alto; com Karma baixo e Fama
	 * Renomado+, "a Escola conhece você".
	 */
	public static String greetingKey(int role, SorcererData d) {
		if (role < 0 || role >= Quests.NPC_KEYS.length) {
			return null;
		}
		if (Quests.isRenegade(role)) {
			if (!MentorQuests.renegadeTrust(d)) {
				return DISTRUST_KEYS[role];
			}
			if (famous(d)) {
				return FAME_KEYS[role];
			}
			return junpeiOutcomeKey(role, d);
		}
		return switch (band(d)) {
			case BAND_LOW -> LOW_KEYS[role];
			case BAND_HIGH -> HIGH_KEYS[role];
			default -> junpeiOutcomeKey(role, d);
		};
	}

	/** Fala reativa ao desfecho do Arco do Junpei (apenas Junpei, Nanami e Yuji), ou {@code null}. */
	public static String junpeiOutcomeKey(int role, SorcererData d) {
		if (role < 0 || role >= Quests.NPC_KEYS.length) {
			return null;
		}
		if (d.hasFlag(StoryFlags.JUNPEI_REDEEMED)) {
			return JUNPEI_REDEEMED_KEYS[role];
		}
		if (d.hasFlag(StoryFlags.JUNPEI_FALLEN)) {
			return JUNPEI_FALLEN_KEYS[role];
		}
		return null;
	}

	/** Shoko Ieiri recusa tratamento e missões a quem é Maligno. */
	public static boolean refusesService(SorcererData d, int role) {
		return role == Quests.NPC_RCT_MASTER && band(d) == BAND_LOW;
	}
}
