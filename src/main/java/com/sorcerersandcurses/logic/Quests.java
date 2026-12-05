package com.sorcerersandcurses.logic;

/**
 * Missões de história (Fase 4): registro estático, sem Minecraft, testável com JUnit.
 *
 * Cada missão tem até {@link #MAX_OBJECTIVES} objetivos em sequência (o atual é o primeiro incompleto),
 * pré-requisito e recompensas (XP, flag de história, grau). O progresso fica no SorcererData como o índice
 * da missão ativa, um contador int por objetivo e um long com as missões concluídas (bit = índice).
 *
 * O índice é o formato salvo: NUNCA reordene, só acrescente no fim.
 */
public final class Quests {
	public static final int NONE = -1;
	/** Argumento curinga: o objetivo aceita qualquer alvo/NPC/item/técnica. */
	public static final int ANY = -1;
	public static final int MAX_OBJECTIVES = 3;

	// Tipos de objetivo. Os de evento avançam por abate, conversa, uso; os de estado são checados a cada 20 ticks.
	public static final byte KILL = 0;
	public static final byte TALK = 1;
	public static final byte USE_ITEM = 2;
	public static final byte TECHNIQUE = 3;
	public static final byte BLOCK = 4;
	public static final byte REINFORCE_HIT = 5;
	public static final byte REACH = 6;
	public static final byte LEVEL = 7;
	public static final byte GRADE = 8;

	// Alvos de abate (argumento de KILL).
	public static final int TARGET_HOSTILE = 0;
	public static final int TARGET_QUEST_CURSE = 1;
	public static final int TARGET_BOSS = 2;

	// NPCs (argumento de TALK). Formato salvo da entidade: só acrescente.
	public static final int NPC_MENTOR = 0;
	public static final int NPC_PRINCIPAL = 1;
	public static final String[] NPC_KEYS = {"mentor", "principal"};

	// Itens de missão (argumento de USE_ITEM).
	public static final int ITEM_FINGER = 0;

	// O que aparece quando o jogador chega à área marcada.
	public static final byte SPAWN_NONE = 0;
	public static final byte SPAWN_CURSES = 1;
	public static final byte SPAWN_BOSS = 2;

	/** Distância (blocos) da área marcada a partir de onde o jogador estava quando o objetivo começou. */
	public static final int ANCHOR_DISTANCE = 40;
	/** Tolerância vertical para considerar que o jogador chegou à área. */
	public static final int ANCHOR_HEIGHT = 16;
	/** Maldições menores que aparecem no prédio (cap. 1, missão 4). */
	public static final int CURSES_SPAWNED = 5;
	/** Nível exigido para a promoção a Grau 3 no fim do capítulo 1. */
	public static final int PROMOTION_LEVEL = 6;

	// Resultado de um evento.
	public static final int NO_CHANGE = 0;
	public static final int PROGRESS = 1;
	public static final int OBJECTIVE_DONE = 2;
	public static final int QUEST_DONE = 3;

	/** Definição imutável de uma missão. */
	public static final class Quest {
		public final String key;
		public final int chapter;
		public final int prereq;
		public final byte[] type;
		public final int[] arg;
		public final int[] count;
		public final int xp;
		public final long flag;
		/** Grau dado ao concluir (Grade.*), ou NONE. */
		public final int grade;
		/** Item de missão entregue ao começar (ITEM_*), ou NONE. */
		public final int startItem;
		/** Técnica aprendida ao concluir (Techniques.*), ou NONE. */
		public final int learn;
		public final byte spawn;

		Quest(String key, int chapter, int prereq, int xp, long flag, int grade, int startItem, int learn, byte spawn,
				int... objectives) {
			this.key = key;
			this.chapter = chapter;
			this.prereq = prereq;
			this.xp = xp;
			this.flag = flag;
			this.grade = grade;
			this.startItem = startItem;
			this.learn = learn;
			this.spawn = spawn;
			int n = objectives.length / 3;
			if (n < 1 || n > MAX_OBJECTIVES || objectives.length % 3 != 0) {
				throw new IllegalArgumentException(key);
			}
			type = new byte[n];
			arg = new int[n];
			count = new int[n];
			for (int i = 0; i < n; i++) {
				type[i] = (byte) objectives[i * 3];
				arg[i] = objectives[i * 3 + 1];
				count[i] = Math.max(1, objectives[i * 3 + 2]);
			}
		}

		public int objectives() {
			return type.length;
		}
	}

	// Capítulo 1: O Despertar. XP e recompensas em docs/BALANCEAMENTO.md.
	public static final int CH1_AWAKENING = 0;
	public static final int CH1_MENTOR = 1;
	public static final int CH1_EVALUATION = 2;
	public static final int CH1_BUILDING = 3;
	public static final int CH1_DETENTION = 4;
	public static final int CH1_PROMOTION = 5;
	// Hotfix 2: 3 missões entre o Centro de Detenção e a promoção (acrescentadas no fim: índice = formato salvo).
	public static final int CH1_RUMORS = 6;
	public static final int CH1_ESCORT = 7;
	public static final int CH1_REFINED = 8;

	private static final Quest[] ALL = {
			new Quest("ch1_q01", 1, NONE, 100, StoryFlags.CE_UNLOCKED, NONE, ITEM_FINGER, NONE, SPAWN_NONE,
					USE_ITEM, ITEM_FINGER, 1),
			new Quest("ch1_q02", 1, CH1_AWAKENING, 200, 0L, NONE, NONE, Techniques.DIVERGENT_FIST, SPAWN_NONE,
					TALK, NPC_MENTOR, 1, BLOCK, ANY, 5, REINFORCE_HIT, ANY, 10),
			new Quest("ch1_q03", 1, CH1_MENTOR, 300, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_PRINCIPAL, 1, TECHNIQUE, ANY, 5),
			new Quest("ch1_q04", 1, CH1_EVALUATION, 400, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_PRINCIPAL, 1, REACH, 8, 1, KILL, TARGET_QUEST_CURSE, CURSES_SPAWNED),
			new Quest("ch1_q05", 1, CH1_BUILDING, 600, 0L, NONE, NONE, NONE, SPAWN_BOSS,
					TALK, NPC_PRINCIPAL, 1, REACH, 10, 1, KILL, TARGET_BOSS, 1),
			new Quest("ch1_q06", 1, CH1_REFINED, 400, StoryFlags.CHAPTER_1_COMPLETED, Grade.GRADE_3, NONE, NONE, SPAWN_NONE,
					LEVEL, PROMOTION_LEVEL, 1, TALK, NPC_PRINCIPAL, 1),
			new Quest("ch1_q07", 1, CH1_DETENTION, 350, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_MENTOR, 1, REACH, 8, 1, KILL, TARGET_QUEST_CURSE, 6),
			new Quest("ch1_q08", 1, CH1_RUMORS, 350, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_PRINCIPAL, 1, KILL, TARGET_HOSTILE, 12),
			new Quest("ch1_q09", 1, CH1_ESCORT, 400, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MENTOR, 1, TECHNIQUE, ANY, 15, REINFORCE_HIT, ANY, 20),
	};

	/** Ordem da história (diário e início automático); o índice continua sendo o formato salvo. */
	public static final int[] STORY_ORDER = {CH1_AWAKENING, CH1_MENTOR, CH1_EVALUATION, CH1_BUILDING, CH1_DETENTION,
			CH1_RUMORS, CH1_ESCORT, CH1_REFINED, CH1_PROMOTION};

	public static final int COUNT = ALL.length;

	static {
		if (STORY_ORDER.length != ALL.length) {
			throw new IllegalStateException("STORY_ORDER precisa listar todas as missões");
		}
		if (COUNT > 64) {
			throw new IllegalStateException("questsDone é um long: no máximo 64 missões");
		}
	}

	private Quests() {}

	public static Quest get(int q) {
		return ALL[q];
	}

	public static boolean valid(int q) {
		return q >= 0 && q < COUNT;
	}

	public static boolean isDone(SorcererData d, int q) {
		return valid(q) && (d.questsDone & (1L << q)) != 0;
	}

	/** Pode começar agora: história liberada, nenhuma ativa, não concluída e pré-requisito feito. */
	public static boolean canStart(SorcererData d, int q) {
		return valid(q) && Origins.canDoStory(d) && d.quest == NONE && !isDone(d, q)
				&& (ALL[q].prereq == NONE || isDone(d, ALL[q].prereq));
	}

	public static boolean start(SorcererData d, int q) {
		if (!canStart(d, q)) {
			return false;
		}
		begin(d, q);
		return true;
	}

	/** Começa ignorando pré-requisitos e conclusão (comando de teste); ainda exige a história liberada. */
	public static boolean forceStart(SorcererData d, int q) {
		if (!valid(q) || !Origins.canDoStory(d)) {
			return false;
		}
		begin(d, q);
		return true;
	}

	private static void begin(SorcererData d, int q) {
		d.quest = q;
		clearProgress(d);
		d.questDirty = true;
	}

	private static void clearProgress(SorcererData d) {
		for (int i = 0; i < MAX_OBJECTIVES; i++) {
			d.questProgress[i] = 0;
		}
		d.questAnchorSet = false;
	}

	/** Primeira missão disponível para começar sozinha (personagem criado e nenhuma ativa), ou NONE. */
	public static int firstAvailable(SorcererData d) {
		if (d.quest != NONE || !d.hasFlag(StoryFlags.ORIGIN_CHOSEN) || !Origins.canDoStory(d)) {
			return NONE;
		}
		for (int i = 0; i < COUNT; i++) {
			int q = STORY_ORDER[i];
			if (canStart(d, q)) {
				return q;
			}
		}
		return NONE;
	}

	/** Índice do objetivo atual (o primeiro incompleto), ou NONE sem missão ativa. */
	public static int objective(SorcererData d) {
		if (!valid(d.quest)) {
			return NONE;
		}
		Quest q = ALL[d.quest];
		for (int i = 0; i < q.objectives(); i++) {
			if (d.questProgress[i] < q.count[i]) {
				return i;
			}
		}
		return q.objectives() - 1;
	}

	public static int objectiveType(SorcererData d) {
		int o = objective(d);
		return o == NONE ? NONE : ALL[d.quest].type[o];
	}

	/** Evento de jogo (abate, conversa, uso de item...). Conclui a missão quando o último objetivo fecha. */
	public static int onEvent(SorcererData d, int type, int arg) {
		int o = objective(d);
		if (o == NONE || !Origins.canDoStory(d)) {
			return NO_CHANGE;
		}
		Quest q = ALL[d.quest];
		if (q.type[o] != type || (q.arg[o] != ANY && q.arg[o] != arg)) {
			return NO_CHANGE;
		}
		return advance(d, q, o);
	}

	/** Objetivos de estado (área, nível, grau). Chamado a cada 20 ticks com a posição do jogador. */
	public static int checkState(SorcererData d, double x, double y, double z) {
		int o = objective(d);
		if (o == NONE || !Origins.canDoStory(d)) {
			return NO_CHANGE;
		}
		Quest q = ALL[d.quest];
		boolean reached = switch (q.type[o]) {
			case REACH -> d.questAnchorSet && inArea(d, q.arg[o], x, y, z);
			case LEVEL -> d.level >= q.arg[o];
			case GRADE -> d.grade >= q.arg[o];
			default -> false;
		};
		return reached ? advance(d, q, o) : NO_CHANGE;
	}

	static boolean inArea(SorcererData d, int radius, double x, double y, double z) {
		double dx = x - (d.questAnchorX + 0.5);
		double dz = z - (d.questAnchorZ + 0.5);
		return dx * dx + dz * dz <= (double) radius * radius && Math.abs(y - d.questAnchorY) <= ANCHOR_HEIGHT;
	}

	private static int advance(SorcererData d, Quest q, int o) {
		d.questProgress[o]++;
		d.questDirty = true;
		if (d.questProgress[o] < q.count[o]) {
			return PROGRESS;
		}
		d.questAnchorSet = false; // a próxima área (se houver) é marcada de novo
		if (o + 1 < q.objectives()) {
			return OBJECTIVE_DONE;
		}
		complete(d);
		return QUEST_DONE;
	}

	/** Precisa marcar a área do objetivo atual. */
	public static boolean needsAnchor(SorcererData d) {
		return objectiveType(d) == REACH && !d.questAnchorSet;
	}

	public static void setAnchor(SorcererData d, int x, int y, int z) {
		d.questAnchorX = x;
		d.questAnchorY = y;
		d.questAnchorZ = z;
		d.questAnchorSet = true;
		d.questDirty = true;
	}

	/**
	 * Conclui a missão ativa e aplica as recompensas puras (XP, flag, grau). Itens, mensagens e a próxima
	 * missão ficam com o lado do Minecraft.
	 * @return índice concluído, ou NONE
	 */
	public static int complete(SorcererData d) {
		int q = d.quest;
		if (!valid(q)) {
			return NONE;
		}
		Quest def = ALL[q];
		d.questsDone |= 1L << q;
		d.quest = NONE;
		clearProgress(d);
		Progression.addXp(d, def.xp);
		if (def.flag != 0L) {
			d.setFlag(def.flag, true);
		}
		if (def.learn != NONE && !Techniques.knows(d, def.learn)) {
			Techniques.learn(d, def.learn, true);
			d.techDirty = true;
		}
		if (def.grade != NONE && d.grade < def.grade) {
			Progression.setGrade(d, def.grade);
		}
		d.questDirty = true;
		d.markSheetDirty();
		return q;
	}

	/** Missão seguinte na corrente (pré-requisito = esta), ou NONE. */
	public static int next(int q) {
		for (int n = 0; n < COUNT; n++) {
			if (ALL[n].prereq == q && n != q) {
				return n;
			}
		}
		return NONE;
	}

	/** Quantas maldições aparecem na área: o total do objetivo de abate de maldições da missão. */
	public static int curseCount(int q) {
		Quest def = ALL[q];
		for (int o = 0; o < def.objectives(); o++) {
			if (def.type[o] == KILL && def.arg[o] == TARGET_QUEST_CURSE) {
				return def.count[o];
			}
		}
		return CURSES_SPAWNED;
	}

	/** Apaga todo o progresso de missões (flags de história ficam). */
	public static void reset(SorcererData d) {
		d.quest = NONE;
		d.questsDone = 0L;
		clearProgress(d);
		d.questDirty = true;
	}

	/** Índice pela chave (comandos), ou NONE. */
	public static int byKey(String key) {
		for (int q = 0; q < COUNT; q++) {
			if (ALL[q].key.equals(key)) {
				return q;
			}
		}
		return NONE;
	}
}
