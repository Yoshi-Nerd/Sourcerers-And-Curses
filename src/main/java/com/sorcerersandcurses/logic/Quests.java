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
	public static final byte PARRY = 9;
	public static final byte DODGE = 10;
	public static final byte COMBO = 11;
	public static final byte HEAVY_HIT = 12;
	public static final byte IMPACT_HIT = 13;
	public static final byte DUMMY_HIT = 14;
	public static final byte SURVIVE_ZONE = 15;
	public static final byte HIGH_GRADE_KILL = 16;
	public static final byte SPARRING_WIN = 17;

	// Alvos de abate (argumento de KILL).
	public static final int TARGET_HOSTILE = 0;
	public static final int TARGET_QUEST_CURSE = 1;
	public static final int TARGET_BOSS = 2;
	public static final int TARGET_BOARD_HUNT = 3;
	public static final int TARGET_BOARD_CURSE = 4;
	public static final int TARGET_MAHITO = 5;
	public static final int TARGET_HANAMI = 6;

	// NPCs (argumento de TALK / SPARRING_WIN). Formato salvo da entidade: só acrescente.
	public static final int NPC_MENTOR = 0;         // Satoru Gojo
	public static final int NPC_PRINCIPAL = 1;      // Masamichi Yaga
	public static final int NPC_BARRIER_MASTER = 2; // Atsuya Kusakabe
	public static final int NPC_RCT_MASTER = 3;     // Shoko Ieiri
	public static final int NPC_DOMAIN_MASTER = 4;  // Yuki Tsukumo
	public static final int NPC_MEGUMI = 5;         // Megumi Fushiguro
	public static final int NPC_NOBARA = 6;         // Nobara Kugisaki
	public static final int NPC_YUJI = 7;           // Yuji Itadori
	public static final int NPC_MAKI = 8;           // Maki Zenin
	public static final int NPC_TOGE = 9;           // Toge Inumaki
	public static final int NPC_PANDA = 10;         // Panda
	public static final int NPC_NANAMI = 11;        // Kento Nanami
	public static final int NPC_IJICHI = 12;        // Kiyotaka Ijichi (transporte, sem side-quests)
	// Facção Renegada (Bloco 2, etapa 3): só na Cidade e só oferecem missões com Karma baixo.
	public static final int NPC_JUNPEI = 13;        // Junpei Yoshino (Escola Abandonada)
	public static final int NPC_KUROGANE = 14;      // Daigo Kurogane (renegado original, posto da Cidade)
	public static final int NPC_NEZUMI = 15;        // Mio Nezumi (renegada original, plataforma do Metrô)
	// Delegação de Kyoto (Bloco 3): ficam na Pista de Corrida acoplada ao lado Leste da Escola Jujutsu.
	public static final int NPC_TODO = 16;          // Aoi Todo
	public static final int NPC_MAI = 17;           // Mai Zenin
	public static final int NPC_KAMO = 18;          // Noritoshi Kamo
	public static final int NPC_MIWA = 19;          // Kasumi Miwa
	/** Papéis 0..11 têm side-quests (grade 2 × 6 da aba Secundárias); os seguintes são de serviço. */
	public static final int SIDE_QUEST_NPCS = 12;
	/** Papéis 0..12 ficam no pátio principal da Escola Jujutsu; 13..15 na Cidade; 16..19 na Pista de Corrida. */
	public static final int INSTITUTE_NPCS = 13;
	/** Renegados (formato salvo: só acrescente). */
	public static final int[] RENEGADE_NPCS = {NPC_JUNPEI, NPC_KUROGANE, NPC_NEZUMI};
	/** Delegação de Kyoto (formato salvo: só acrescente). */
	public static final int[] KYOTO_NPCS = {NPC_TODO, NPC_MAI, NPC_KAMO, NPC_MIWA};
	public static final String[] NPC_KEYS = {
			"mentor", "principal", "barrier_master", "rct_master", "domain_master",
			"megumi", "nobara", "yuji", "maki", "toge", "panda", "nanami", "ijichi",
			"junpei", "kurogane", "nezumi",
			"todo", "mai", "kamo", "miwa"
	};

	public static boolean isRenegade(int role) {
		return role >= NPC_JUNPEI && role <= NPC_NEZUMI;
	}

	public static boolean isKyoto(int role) {
		return role >= NPC_TODO && role <= NPC_MIWA;
	}

	/** NPCs que pertencem à Escola Jujutsu (pátio principal 0..12 + Pista de Corrida 16..19). */
	public static boolean isInstituteNpc(int role) {
		return (role >= 0 && role < INSTITUTE_NPCS) || isKyoto(role);
	}

	// Itens de missão (argumento de USE_ITEM).
	public static final int ITEM_FINGER = 0;

	// O que aparece quando o jogador chega à área marcada.
	public static final byte SPAWN_NONE = 0;
	public static final byte SPAWN_CURSES = 1;
	public static final byte SPAWN_BOSS = 2;
	public static final byte SPAWN_MAHITO = 3;
	/** Chefe do ginásio da Escola Abandonada (Interlúdio do Arco do Junpei). */
	public static final byte SPAWN_GYM_BOSS = 4;
	/** Chefe Hanami (Grau Especial) na clareira da invasão do Capítulo 3. */
	public static final byte SPAWN_HANAMI = 5;

	/** Distância (blocos) da área marcada a partir de onde o jogador estava quando o objetivo começou. */
	public static final int ANCHOR_DISTANCE = 40;
	/** Tolerância vertical para considerar que o jogador chegou à área. */
	public static final int ANCHOR_HEIGHT = 16;
	/** Maldições menores que aparecem no prédio (cap. 1, missão 4). */
	public static final int CURSES_SPAWNED = 4;
	/** Nível exigido para a promoção a Grau 3 no fim do capítulo 1. */
	public static final int PROMOTION_LEVEL = 6;
	/** Nível exigido para a promoção a Grau 2 no fim do capítulo 2. */
	public static final int CH2_PROMOTION_LEVEL = 20;
	/** Nível exigido para a promoção a Grau 1 no fim do capítulo 3. */
	public static final int CH3_PROMOTION_LEVEL = 30;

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
		/** Missão de chefe, duelo canônico ou promoção: vale MAJOR_STORY_POINTS pontos de atributo. */
		public boolean major;

		/** Marca a missão como chefe/duelo/promoção na definição (só usado na tabela ALL). */
		Quest major() {
			this.major = true;
			return this;
		}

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

	// Capítulo 2: Sombra na Cidade — Arco de Kento Nanami & Mahito (12 missões, índices 9..20).
	public static final int CH2_Q01 = 9;
	public static final int CH2_Q02 = 10;
	public static final int CH2_Q03 = 11;
	public static final int CH2_Q04 = 12;
	public static final int CH2_Q05 = 13;
	public static final int CH2_Q06 = 14;
	public static final int CH2_Q07 = 15;
	public static final int CH2_Q08 = 16;
	public static final int CH2_Q09 = 17;
	public static final int CH2_Q10 = 18;
	public static final int CH2_Q11 = 19;
	public static final int CH2_PROMOTION = 20;

	// Interlúdio: Arco do Junpei (6 missões, índices 21..26) entre a Promoção a Grau 2 e o futuro Capítulo 3.
	public static final int JP_Q01 = 21;
	public static final int JP_Q02 = 22;
	public static final int JP_Q03 = 23;
	public static final int JP_Q04 = 24;
	public static final int JP_Q05 = 25;
	public static final int JP_Q06 = 26;
	/** Valor de {@link Quest#chapter} do Interlúdio (não é salvo: o futuro Capítulo 3 usa 4 e a chave "ch3"). */
	public static final int JUNPEI_CHAPTER = 3;

	// Capítulo 3: Evento de Intercâmbio de Kyoto (10 missões, índices 27..36) após o Interlúdio do Junpei.
	public static final int CH3_Q01 = 27;
	public static final int CH3_Q02 = 28;
	public static final int CH3_Q03 = 29;
	public static final int CH3_Q04 = 30;
	public static final int CH3_Q05 = 31;
	public static final int CH3_Q06 = 32;
	public static final int CH3_Q07 = 33;
	public static final int CH3_Q08 = 34;
	public static final int CH3_Q09 = 35;
	public static final int CH3_PROMOTION = 36;
	public static final int CHAPTER_3 = 4;

	private static final Quest[] ALL = {
			new Quest("ch1_q01", 1, NONE, 100, StoryFlags.CE_UNLOCKED, NONE, ITEM_FINGER, NONE, SPAWN_NONE,
					USE_ITEM, ITEM_FINGER, 1),
			new Quest("ch1_q02", 1, CH1_AWAKENING, 200, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MENTOR, 1, BLOCK, ANY, 5, REINFORCE_HIT, ANY, 10),
			new Quest("ch1_q03", 1, CH1_MENTOR, 300, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_PRINCIPAL, 1, TECHNIQUE, ANY, 5),
			new Quest("ch1_q04", 1, CH1_EVALUATION, 400, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_NOBARA, 1, REACH, 8, 1, KILL, TARGET_QUEST_CURSE, CURSES_SPAWNED),
			new Quest("ch1_q05", 1, CH1_BUILDING, 600, 0L, NONE, NONE, NONE, SPAWN_BOSS,
					TALK, NPC_MEGUMI, 1, REACH, 10, 1, KILL, TARGET_BOSS, 1).major(),
			new Quest("ch1_q06", 1, CH1_REFINED, 400, StoryFlags.CHAPTER_1_COMPLETED, Grade.GRADE_3, NONE, NONE, SPAWN_NONE,
					LEVEL, PROMOTION_LEVEL, 1, TALK, NPC_PRINCIPAL, 1).major(),
			new Quest("ch1_q07", 1, CH1_DETENTION, 350, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_YUJI, 1, REACH, 8, 1, KILL, TARGET_QUEST_CURSE, 6),
			new Quest("ch1_q08", 1, CH1_RUMORS, 350, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MAKI, 1, KILL, TARGET_HOSTILE, 12),
			new Quest("ch1_q09", 1, CH1_ESCORT, 400, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MENTOR, 1, TECHNIQUE, ANY, 15, REINFORCE_HIT, ANY, 20),
			// Capítulo 2: Sombra na Cidade (12 missões com duelos canônicos e chefe Mahito)
			new Quest("ch2_q01", 2, CH1_PROMOTION, 450, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_NANAMI, 1, COMBO, ANY, 8),
			new Quest("ch2_q02", 2, CH2_Q01, 600, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					REACH, 8, 1, KILL, TARGET_QUEST_CURSE, 6),
			new Quest("ch2_q03", 2, CH2_Q02, 750, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_NANAMI, 1, SPARRING_WIN, NPC_NANAMI, 1).major(),
			new Quest("ch2_q04", 2, CH2_Q03, 650, 0L, NONE, NONE, NONE, SPAWN_NONE,
					PARRY, ANY, 6, DODGE, ANY, 8),
			new Quest("ch2_q05", 2, CH2_Q04, 800, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_NANAMI, 1, REACH, 8, 1, KILL, TARGET_QUEST_CURSE, 8),
			new Quest("ch2_q06", 2, CH2_Q05, 850, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MAKI, 1, SPARRING_WIN, NPC_MAKI, 1, HEAVY_HIT, ANY, 10).major(),
			new Quest("ch2_q07", 2, CH2_Q06, 950, 0L, NONE, NONE, NONE, SPAWN_NONE,
					HIGH_GRADE_KILL, Grade.GRADE_2, 6),
			new Quest("ch2_q08", 2, CH2_Q07, 900, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_YUJI, 1, REACH, 8, 1, KILL, TARGET_QUEST_CURSE, 10),
			new Quest("ch2_q09", 2, CH2_Q08, 1000, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MEGUMI, 1, SPARRING_WIN, NPC_MEGUMI, 1, IMPACT_HIT, ANY, 3).major(),
			new Quest("ch2_q10", 2, CH2_Q09, 1800, 0L, NONE, NONE, NONE, SPAWN_MAHITO,
					TALK, NPC_NANAMI, 1, REACH, 10, 1, KILL, TARGET_MAHITO, 1).major(),
			new Quest("ch2_q11", 2, CH2_Q10, 700, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_NANAMI, 1, TALK, NPC_MENTOR, 1),
			new Quest("ch2_q12", 2, CH2_Q11, 1600, StoryFlags.CHAPTER_2_COMPLETED, Grade.GRADE_2, NONE, NONE, SPAWN_NONE,
					LEVEL, CH2_PROMOTION_LEVEL, 1, TALK, NPC_PRINCIPAL, 1).major(),
			// Interlúdio: Arco do Junpei (Escola Abandonada da Cidade, chefe do ginásio e escolha de Karma no fim)
			new Quest("jp_q01", JUNPEI_CHAPTER, CH2_PROMOTION, 900, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_NANAMI, 1, REACH, 10, 1),
			new Quest("jp_q02", JUNPEI_CHAPTER, JP_Q01, 700, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_JUNPEI, 1),
			new Quest("jp_q03", JUNPEI_CHAPTER, JP_Q02, 1100, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					REACH, 8, 1, KILL, TARGET_QUEST_CURSE, 8),
			new Quest("jp_q04", JUNPEI_CHAPTER, JP_Q03, 1000, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_JUNPEI, 1, TECHNIQUE, ANY, 12, DODGE, ANY, 6),
			new Quest("jp_q05", JUNPEI_CHAPTER, JP_Q04, 1800, 0L, NONE, NONE, NONE, SPAWN_GYM_BOSS,
					TALK, NPC_JUNPEI, 1, REACH, 8, 1, KILL, TARGET_BOSS, 1).major(),
			new Quest("jp_q06", JUNPEI_CHAPTER, JP_Q05, 1200, StoryFlags.JUNPEI_ARC_COMPLETED, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_JUNPEI, 1, TALK, NPC_NANAMI, 1),
			// Capítulo 3: Evento de Intercâmbio de Kyoto (Pista de Corrida, duelos de Kyoto, Hanami e Promoção a Grau 1)
			new Quest("ch3_q01", CHAPTER_3, JP_Q06, 1000, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_PRINCIPAL, 1, TALK, NPC_TODO, 1),
			new Quest("ch3_q02", CHAPTER_3, CH3_Q01, 900, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_NANAMI, 1, TALK, NPC_YUJI, 1),
			new Quest("ch3_q03", CHAPTER_3, CH3_Q02, 1200, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MIWA, 1, SPARRING_WIN, NPC_MIWA, 1),
			new Quest("ch3_q04", CHAPTER_3, CH3_Q03, 1300, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_MAKI, 1, SPARRING_WIN, NPC_MAI, 1),
			new Quest("ch3_q05", CHAPTER_3, CH3_Q04, 1400, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					REACH, 10, 1, KILL, TARGET_QUEST_CURSE, 10),
			new Quest("ch3_q06", CHAPTER_3, CH3_Q05, 1600, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_KAMO, 1, SPARRING_WIN, NPC_KAMO, 1).major(),
			new Quest("ch3_q07", CHAPTER_3, CH3_Q06, 1800, 0L, NONE, NONE, NONE, SPAWN_NONE,
					TALK, NPC_TODO, 1, SPARRING_WIN, NPC_TODO, 1).major(),
			new Quest("ch3_q08", CHAPTER_3, CH3_Q07, 1600, 0L, NONE, NONE, NONE, SPAWN_CURSES,
					TALK, NPC_MENTOR, 1, REACH, 10, 1, KILL, TARGET_QUEST_CURSE, 8),
			new Quest("ch3_q09", CHAPTER_3, CH3_Q08, 2200, 0L, NONE, NONE, NONE, SPAWN_HANAMI,
					TALK, NPC_TODO, 1, REACH, 10, 1, KILL, TARGET_HANAMI, 1).major(),
			new Quest("ch3_q10", CHAPTER_3, CH3_Q09, 2400, StoryFlags.CHAPTER_3_COMPLETED, Grade.GRADE_1, NONE, NONE, SPAWN_NONE,
					LEVEL, CH3_PROMOTION_LEVEL, 1, TALK, NPC_PRINCIPAL, 1).major(),
	};

	/** Ordem da história (diário e início automático); o índice continua sendo o formato salvo. */
	public static final int[] STORY_ORDER = {
			CH1_AWAKENING, CH1_MENTOR, CH1_EVALUATION, CH1_BUILDING, CH1_DETENTION,
			CH1_RUMORS, CH1_ESCORT, CH1_REFINED, CH1_PROMOTION,
			CH2_Q01, CH2_Q02, CH2_Q03, CH2_Q04, CH2_Q05, CH2_Q06,
			CH2_Q07, CH2_Q08, CH2_Q09, CH2_Q10, CH2_Q11, CH2_PROMOTION,
			JP_Q01, JP_Q02, JP_Q03, JP_Q04, JP_Q05, JP_Q06,
			CH3_Q01, CH3_Q02, CH3_Q03, CH3_Q04, CH3_Q05, CH3_Q06, CH3_Q07, CH3_Q08, CH3_Q09, CH3_PROMOTION
	};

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
		if (q.type[o] != type) {
			return NO_CHANGE;
		}
		if (type == HIGH_GRADE_KILL) {
			if (arg < q.arg[o]) {
				return NO_CHANGE;
			}
		} else if (q.arg[o] != ANY && q.arg[o] != arg) {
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

	/** XP de história por ponto de atributo livre (dificuldade da missão). */
	public static final int XP_PER_STORY_POINT = 400;
	/** Faixa de pontos livres das missões normais do modo história. */
	public static final int MIN_STORY_POINTS = 1;
	public static final int MAX_STORY_POINTS = 3;
	/** Pontos das missões de chefe, duelo canônico e promoção (Quest.major). */
	public static final int MAJOR_STORY_POINTS = 6;

	/** Pontos de atributo livres ao concluir: chefe/duelo/promoção = 6; demais = XP / 400, entre 1 e 3. */
	public static int storyPoints(int q) {
		if (!valid(q)) {
			return 0;
		}
		Quest def = ALL[q];
		return def.major ? MAJOR_STORY_POINTS
				: Math.max(MIN_STORY_POINTS, Math.min(MAX_STORY_POINTS, def.xp / XP_PER_STORY_POINT));
	}

	/** Soma dos pontos de história de todas as missões concluídas (derivado de questsDone, sem NBT novo). */
	public static int storyPointsEarned(SorcererData d) {
		return storyPointsFor(d.questsDone);
	}

	/** Mesma soma a partir da máscara de missões concluídas (usada também pela Ficha no cliente). */
	public static int storyPointsFor(long done) {
		int sum = 0;
		for (int q = 0; q < COUNT; q++) {
			if ((done & (1L << q)) != 0L) {
				sum += storyPoints(q);
			}
		}
		return sum;
	}

	/**
	 * Conclui a missão ativa e aplica as recompensas puras (XP, pontos de atributo, flag, grau). Itens,
	 * mensagens e a próxima missão ficam com o lado do Minecraft.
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
		Progression.grantXp(d, def.xp);
		d.unspentPoints += storyPoints(q);
		Karma.add(d, Karma.STORY_QUEST);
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

	/** Capítulos disponíveis na história (para o seletor do Diário). */
	public static final int CHAPTER_COUNT = 4;
	/** Entrada 3 do Diário = Interlúdio do Arco do Junpei ("jp"); entrada 4 = Capítulo 3 ("ch3"). */
	public static final String[] CHAPTER_KEYS = {"ch1", "ch2", "jp", "ch3"};

	/** Missão do Interlúdio do Arco do Junpei. */
	public static boolean isJunpeiArc(int q) {
		return q >= JP_Q01 && q <= JP_Q06;
	}

	/** Missão do Capítulo 3 (Evento de Intercâmbio de Kyoto). */
	public static boolean isChapter3(int q) {
		return q >= CH3_Q01 && q <= CH3_PROMOTION;
	}

	public static int chapterCount(int chapter) {
		int n = 0;
		for (int i = 0; i < COUNT; i++) {
			if (ALL[i].chapter == chapter) {
				n++;
			}
		}
		return n;
	}

	public static int chapterDoneCount(SorcererData d, int chapter) {
		int n = 0;
		for (int i = 0; i < COUNT; i++) {
			if (ALL[i].chapter == chapter && isDone(d, i)) {
				n++;
			}
		}
		return n;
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
