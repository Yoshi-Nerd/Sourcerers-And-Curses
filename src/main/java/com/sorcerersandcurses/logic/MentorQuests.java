package com.sorcerersandcurses.logic;

/**
 * Missões Secundárias (Side-Quests) independentes dos 11 NPCs canônicos da Escola Jujutsu:
 * - 0..2: Treinos dos 3 Mestres (Atsuya Kusakabe, Shoko Ieiri e Yuki Tsukumo) que liberam
 *   Barreira Simples, Técnica Reversa e Expansão de Domínio.
 * - 3..9: Primeiras side-quests pós-Capítulo 1 dos personagens canônicos.
 * - 10..23: Cadeias adicionais de missões variadas para todos os 11 NPCs (incluindo Diretor Yaga),
 *   usando aparadas, esquivas, combos, ataques fortes, impactos ressonantes e treino no Boneco.
 *
 * Todos os ids abaixo fazem parte do formato salvo: NUNCA reordene, só acrescente no fim.
 */
public final class MentorQuests {
	public static final int NONE = -1;

	// 3 Mestres de Topo (formato salvo 0..2)
	public static final int SIMPLE = 0; // Atsuya Kusakabe (Barreira Simples)
	public static final int RCT = 1;    // Shoko Ieiri (Técnica Reversa)
	public static final int DOMAIN = 2; // Yuki Tsukumo (Expansão de Domínio)
	// 7 Side-quests originais pós-Capítulo 1 (formato salvo 3..9)
	public static final int GOJO = 3;
	public static final int MEGUMI = 4;
	public static final int NOBARA = 5;
	public static final int YUJI = 6;
	public static final int MAKI = 7;
	public static final int TOGE = 8;
	public static final int PANDA = 9;
	// 14 Side-quests adicionais para dar 2..3 missões variadas a cada um dos 11 NPCs (formato salvo 10..23)
	public static final int GOJO_2 = 10;     // Satoru Gojo: 5 Impactos Ressonantes
	public static final int GOJO_3 = 11;     // Satoru Gojo: 5 hostis Grau 2+
	public static final int YAGA_1 = 12;     // Masamichi Yaga: 30 golpes no Boneco de Treino
	public static final int YAGA_2 = 13;     // Masamichi Yaga: 15 hostis exorcizados
	public static final int KUSAKABE_2 = 14; // Atsuya Kusakabe: 8 Aparadas perfeitas
	public static final int SHOKO_2 = 15;    // Shoko Ieiri: 12 Esquivas perfeitas
	public static final int YUKI_2 = 16;     // Yuki Tsukumo: 15 Ataques Fortes
	public static final int MEGUMI_2 = 17;   // Megumi Fushiguro: 10 Esquivas perfeitas
	public static final int NOBARA_2 = 18;   // Nobara Kugisaki: 10 Combos fechados
	public static final int YUJI_2 = 19;     // Yuji Itadori: 3 Impactos Ressonantes
	public static final int MAKI_2 = 20;     // Maki Zenin: 12 Ataques Fortes
	public static final int TOGE_2 = 21;     // Toge Inumaki: 12 Combos fechados
	public static final int PANDA_2 = 22;    // Panda: 25 golpes no Boneco de Treino
	public static final int PANDA_3 = 23;    // Panda: 6 Aparadas perfeitas
	public static final int NANAMI_1 = 24;   // Kento Nanami: 8 Aparadas perfeitas (Precisão 7:3)
	public static final int NANAMI_2 = 25;   // Kento Nanami: 6 hostis Grau 2+ (Hora Extra)
	// Facção Renegada (formato salvo 26..33): só aceitas com Karma <= RENEGADE_KARMA_MAX; entregar custa Karma.
	public static final int JUNPEI_1 = 26;   // Junpei Yoshino: 10 hostis exorcizados
	public static final int JUNPEI_2 = 27;   // Junpei Yoshino: 8 combos fechados
	public static final int JUNPEI_3 = 28;   // Junpei Yoshino: 4 hostis Grau 2+
	public static final int KUROGANE_1 = 29; // Daigo Kurogane: 12 ataques fortes
	public static final int KUROGANE_2 = 30; // Daigo Kurogane: 10 aparadas perfeitas
	public static final int KUROGANE_3 = 31; // Daigo Kurogane: 20 técnicas em combate
	public static final int NEZUMI_1 = 32;   // Mio Nezumi: 10 esquivas perfeitas
	public static final int NEZUMI_2 = 33;   // Mio Nezumi: 3 hostis Grau 1+
	// Contratos de elite liberados pela Fama Renomado+ (formato salvo 34..35): 1 por lado.
	public static final int YAGA_ELITE = 34;     // Masamichi Yaga: 4 hostis Grau 1+ (caminho heroico)
	public static final int KUROGANE_ELITE = 35; // Daigo Kurogane: 4 hostis Grau 1+ (caminho renegado)
	public static final int COUNT = 36;
	/** Primeira side-quest da Facção Renegada (as anteriores são do caminho heroico). */
	public static final int FIRST_RENEGADE = JUNPEI_1;
	/** Karma máximo para os renegados oferecerem missões. */
	public static final int RENEGADE_KARMA_MAX = 40;

	public static final byte STAGE_NONE = 0;
	public static final byte STAGE_ACTIVE = 1;
	public static final byte STAGE_DONE = 2;

	/** Tipo de localização para guiar o HUD da side-quest enquanto está em andamento. */
	public static final byte LOC_COMBAT = 0;     // Combate fora da Escola / Cidade
	public static final byte LOC_HIGH_GRADE = 1; // Maldições de grau alto (Cidade Amaldiçoada)
	public static final byte LOC_DUMMY = 2;      // Boneco de Treino no pátio da Escola Jujutsu

	public static final int[] GOALS = {
			10, // 0: Kusakabe — 10 bloqueios/aparadas
			10, // 1: Shoko — 10 hostis Grau 3+
			3,  // 2: Yuki — 3 hostis Grau 1+
			20, // 3: Gojo — 20 técnicas em combate
			8,  // 4: Megumi — 8 hostis Grau 3+
			12, // 5: Nobara — 12 hostis exorcizados
			25, // 6: Yuji — 25 golpes reforçados
			15, // 7: Maki — 15 bloqueios/aparadas
			25, // 8: Toge — 25 técnicas em combate
			10, // 9: Panda — 10 hostis exorcizados
			5,  // 10: Gojo 2 — 5 Impactos Ressonantes
			5,  // 11: Gojo 3 — 5 hostis Grau 2+
			30, // 12: Yaga 1 — 30 golpes no Boneco de Treino
			15, // 13: Yaga 2 — 15 hostis exorcizados
			8,  // 14: Kusakabe 2 — 8 aparadas perfeitas
			12, // 15: Shoko 2 — 12 esquivas perfeitas
			15, // 16: Yuki 2 — 15 ataques fortes
			10, // 17: Megumi 2 — 10 esquivas perfeitas
			10, // 18: Nobara 2 — 10 combos completos
			3,  // 19: Yuji 2 — 3 Impactos Ressonantes
			12, // 20: Maki 2 — 12 ataques fortes
			12, // 21: Toge 2 — 12 combos completos
			25, // 22: Panda 2 — 25 golpes no Boneco de Treino
			6,  // 23: Panda 3 — 6 aparadas perfeitas
			8,  // 24: Nanami 1 — 8 aparadas perfeitas
			6,  // 25: Nanami 2 — 6 hostis Grau 2+
			10, // 26: Junpei 1 — 10 hostis exorcizados
			8,  // 27: Junpei 2 — 8 combos completos
			4,  // 28: Junpei 3 — 4 hostis Grau 2+
			12, // 29: Kurogane 1 — 12 ataques fortes
			10, // 30: Kurogane 2 — 10 aparadas perfeitas
			20, // 31: Kurogane 3 — 20 técnicas em combate
			10, // 32: Nezumi 1 — 10 esquivas perfeitas
			3,  // 33: Nezumi 2 — 3 hostis Grau 1+
			4,  // 34: Contrato de elite heroico — 4 hostis Grau 1+
			4   // 35: Contrato de elite renegado — 4 hostis Grau 1+
	};
	public static final int[] REWARD_XP = {
			400, 800, 1500, 600, 450, 400, 400, 450, 450, 450,
			900, 1400, 350, 550, 700, 550, 750, 600, 550, 650, 600, 600, 500, 700,
			800, 1400,
			400, 450, 600, 450, 500, 550, 450, 600,
			1800, 1800
	};
	public static final int[] REWARD_TP = {
			80, 150, 300, 120, 90, 80, 80, 95, 90, 90,
			160, 240, 75, 110, 140, 110, 145, 120, 115, 130, 120, 120, 100, 140,
			150, 250,
			80, 90, 120, 90, 100, 110, 90, 115,
			300, 300
	};
	public static final int[] REWARD_FAME = {
			20, 35, 60, 40, 30, 25, 25, 30, 30, 30,
			55, 80, 25, 35, 40, 35, 45, 40, 35, 40, 40, 40, 30, 45,
			45, 75,
			0, 0, 0, 0, 0, 0, 0, 0,
			100, 0
	};
	public static final int[] REWARD_YEN = {
			500, 1200, 2500, 600, 450, 400, 400, 450, 450, 450,
			1000, 1800, 350, 550, 800, 600, 900, 650, 600, 750, 650, 650, 500, 800,
			900, 1600,
			400, 450, 650, 450, 500, 550, 450, 650,
			3000, 3000
	};
	public static final long[] FLAGS = {
			StoryFlags.SIMPLE_DOMAIN_LEARNED,
			StoryFlags.RCT_LEARNED,
			StoryFlags.DOMAIN_LEARNED,
			0L, 0L, 0L, 0L, 0L, 0L, 0L,
			0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L,
			0L, 0L,
			0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L,
			0L, 0L
	};
	public static final String[] KEYS = {
			"simple", "rct", "domain", "gojo", "megumi", "nobara", "yuji", "maki", "toge", "panda",
			"gojo_2", "gojo_3", "yaga_1", "yaga_2", "kusakabe_2", "shoko_2", "yuki_2",
			"megumi_2", "nobara_2", "yuji_2", "maki_2", "toge_2", "panda_2", "panda_3",
			"nanami_1", "nanami_2",
			"junpei_1", "junpei_2", "junpei_3", "kurogane_1", "kurogane_2", "kurogane_3", "nezumi_1", "nezumi_2",
			"yaga_elite", "kurogane_elite"
	};
	public static final int[] NPC_ROLES = {
			Quests.NPC_BARRIER_MASTER, Quests.NPC_RCT_MASTER, Quests.NPC_DOMAIN_MASTER,
			Quests.NPC_MENTOR, Quests.NPC_MEGUMI, Quests.NPC_NOBARA,
			Quests.NPC_YUJI, Quests.NPC_MAKI, Quests.NPC_TOGE, Quests.NPC_PANDA,
			Quests.NPC_MENTOR, Quests.NPC_MENTOR, Quests.NPC_PRINCIPAL, Quests.NPC_PRINCIPAL,
			Quests.NPC_BARRIER_MASTER, Quests.NPC_RCT_MASTER, Quests.NPC_DOMAIN_MASTER,
			Quests.NPC_MEGUMI, Quests.NPC_NOBARA, Quests.NPC_YUJI,
			Quests.NPC_MAKI, Quests.NPC_TOGE, Quests.NPC_PANDA, Quests.NPC_PANDA,
			Quests.NPC_NANAMI, Quests.NPC_NANAMI,
			Quests.NPC_JUNPEI, Quests.NPC_JUNPEI, Quests.NPC_JUNPEI,
			Quests.NPC_KUROGANE, Quests.NPC_KUROGANE, Quests.NPC_KUROGANE,
			Quests.NPC_NEZUMI, Quests.NPC_NEZUMI,
			Quests.NPC_PRINCIPAL, Quests.NPC_KUROGANE
	};

	// Resultados da interação de side-quest
	public static final int TALK_LOCKED = 0;    // não cumpre pré-requisitos ainda
	public static final int TALK_STARTED = 1;   // aceitou a side-quest agora
	public static final int TALK_PROGRESS = 2;  // em andamento (ainda não atingiu a meta)
	public static final int TALK_COMPLETED = 3; // entregou agora e recebeu recompensas!
	public static final int TALK_ALREADY = 4;   // já concluída antes

	private MentorQuests() {}

	public static boolean valid(int id) {
		return id >= 0 && id < COUNT;
	}

	/** Retorna a primeira side-quest associada ao NPC (compatibilidade), ou -1. */
	public static int mentorForNpc(int npcRole) {
		for (int i = 0; i < COUNT; i++) {
			if (NPC_ROLES[i] == npcRole) {
				return i;
			}
		}
		return NONE;
	}

	/**
	 * Escolhe a side-quest mais relevante daquele NPC para exibir no diálogo:
	 * 1) pronta para entregar; 2) disponível para aceitar; 3) ativa em andamento;
	 * 4) bloqueada; 5) última concluída.
	 */
	public static int activeOrNextForNpc(SorcererData d, int npcRole) {
		int available = NONE;
		int active = NONE;
		int locked = NONE;
		int done = NONE;
		for (int i = 0; i < COUNT; i++) {
			if (NPC_ROLES[i] != npcRole) {
				continue;
			}
			int st = peekStatus(d, i);
			if (st == TALK_COMPLETED) {
				return i;
			}
			if (st == TALK_STARTED && available == NONE) {
				available = i;
			} else if (st == TALK_PROGRESS && active == NONE) {
				active = i;
			} else if (st == TALK_LOCKED && locked == NONE) {
				locked = i;
			} else if (st == TALK_ALREADY) {
				done = i;
			}
		}
		if (available != NONE) return available;
		if (active != NONE) return active;
		if (locked != NONE) return locked;
		return done;
	}

	/** Quantas side-quests este NPC oferece no total. */
	public static int countForNpc(int npcRole) {
		int n = 0;
		for (int i = 0; i < COUNT; i++) {
			if (NPC_ROLES[i] == npcRole) {
				n++;
			}
		}
		return n;
	}

	/** Quantas side-quests deste NPC o jogador já concluiu. */
	public static int doneCountForNpc(SorcererData d, int npcRole) {
		int n = 0;
		for (int i = 0; i < COUNT; i++) {
			if (NPC_ROLES[i] == npcRole && isDone(d, i)) {
				n++;
			}
		}
		return n;
	}

	/** Verdadeiro se este NPC tem pelo menos uma side-quest disponível ou pronta para entregar (`!` azul). */
	public static boolean hasNpcMarker(SorcererData d, int npcRole) {
		for (int i = 0; i < COUNT; i++) {
			if (NPC_ROLES[i] == npcRole && hasMarker(d, i)) {
				return true;
			}
		}
		return false;
	}

	/** Verdadeiro se o jogador possui alguma side-quest ativa em andamento deste NPC. */
	public static boolean hasActiveForNpc(SorcererData d, int npcRole) {
		for (int i = 0; i < COUNT; i++) {
			if (NPC_ROLES[i] == npcRole && d.mentorStage[i] == STAGE_ACTIVE && !isDone(d, i)) {
				return true;
			}
		}
		return false;
	}

	/** Tipo de localização da side-quest enquanto está em andamento (para o HUD de direção). */
	public static byte locationKind(int id) {
		return switch (id) {
			case YAGA_1, PANDA_2 -> LOC_DUMMY;
			case RCT, DOMAIN, MEGUMI, GOJO_3, NANAMI_2, JUNPEI_3, NEZUMI_2, YAGA_ELITE, KUROGANE_ELITE -> LOC_HIGH_GRADE;
			default -> LOC_COMBAT;
		};
	}

	/** Verdadeiro se é um dos 3 treinos de técnica de topo (Barreira Simples, Reversa, Domínio). */
	public static boolean isMasterTraining(int id) {
		return id >= 0 && id <= DOMAIN;
	}

	/** Verdadeiro se é uma side-quest da Facção Renegada (Karma negativo). */
	public static boolean isRenegade(int id) {
		return (id >= FIRST_RENEGADE && id <= NEZUMI_2) || id == KUROGANE_ELITE;
	}

	/** Contrato de elite (heroico ou renegado), liberado pela Fama Renomado+. */
	public static boolean isEliteContract(int id) {
		return id == YAGA_ELITE || id == KUROGANE_ELITE;
	}

	/** Os renegados só falam de trabalho com quem já tem Karma baixo (Delinquente ou pior). */
	public static boolean renegadeTrust(SorcererData d) {
		return Karma.applies(d) && d.karma <= RENEGADE_KARMA_MAX;
	}

	/** Verdadeiro se o jogador cumpre os pré-requisitos para desbloquear esta side-quest. */
	public static boolean meetsRequirements(SorcererData d, int id) {
		if (isRenegade(id) && !renegadeTrust(d)) {
			return false;
		}
		return switch (id) {
			case SIMPLE -> d.race != Origins.RESTRICTED && d.level >= 25 && d.attributes[Attr.RSV] >= 20;
			case RCT -> d.race != Origins.RESTRICTED && d.race != Origins.AWAKENED_CURSE
					&& d.level >= 35 && d.attributes[Attr.CTL] >= 30;
			case DOMAIN -> d.race != Origins.RESTRICTED && d.level >= 50 && d.attributes[Attr.RSV] >= 20
					&& Origins.hasInnate(d.innate)
					&& Techniques.masteryLevel(d, Techniques.innateTech(d.innate, 0)) >= 4;
			case GOJO -> d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED) && d.level >= 12;
			case MEGUMI, NOBARA, YUJI, MAKI, TOGE, PANDA, YAGA_1 -> d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED);
			case GOJO_2 -> isDone(d, GOJO) && d.level >= 18;
			case GOJO_3 -> isDone(d, GOJO_2) && d.level >= 28;
			case YAGA_2 -> isDone(d, YAGA_1) && d.level >= 14;
			case KUSAKABE_2 -> isDone(d, SIMPLE);
			case SHOKO_2 -> d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED) && d.level >= 15;
			case YUKI_2 -> d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED) && d.level >= 20;
			case MEGUMI_2 -> isDone(d, MEGUMI);
			case NOBARA_2 -> isDone(d, NOBARA);
			case YUJI_2 -> isDone(d, YUJI);
			case MAKI_2 -> isDone(d, MAKI);
			case TOGE_2 -> isDone(d, TOGE);
			case PANDA_2 -> isDone(d, PANDA);
			case PANDA_3 -> isDone(d, PANDA_2);
			case NANAMI_1 -> d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED) && d.level >= 10;
			case NANAMI_2 -> isDone(d, NANAMI_1) && d.level >= 16;
			case JUNPEI_1, KUROGANE_1, NEZUMI_1 -> d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED);
			case JUNPEI_2 -> isDone(d, JUNPEI_1);
			case JUNPEI_3 -> isDone(d, JUNPEI_2) && d.level >= 16;
			case KUROGANE_2 -> isDone(d, KUROGANE_1);
			case KUROGANE_3 -> isDone(d, KUROGANE_2) && d.level >= 18;
			case NEZUMI_2 -> isDone(d, NEZUMI_1) && d.level >= 24;
			// Heroico: quem não anda com os renegados (Karma > 40 ou sem alinhamento).
			case YAGA_ELITE -> NpcReactions.famous(d) && d.level >= 25 && !renegadeTrust(d)
					&& d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED);
			case KUROGANE_ELITE -> NpcReactions.famous(d) && d.level >= 25 && d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED);
			default -> false;
		};
	}

	public static boolean isDone(SorcererData d, int id) {
		if (!valid(id)) {
			return false;
		}
		return d.mentorStage[id] == STAGE_DONE || (FLAGS[id] != 0L && d.hasFlag(FLAGS[id]));
	}

	/** Verdadeiro se esta side-quest está disponível para aceitar ou pronta para entregar (`!` azul). */
	public static boolean hasMarker(SorcererData d, int id) {
		if (!valid(id) || isDone(d, id)) {
			return false;
		}
		if (d.mentorStage[id] == STAGE_NONE) {
			return meetsRequirements(d, id);
		}
		return d.mentorStage[id] == STAGE_ACTIVE && d.mentorProgress[id] >= GOALS[id];
	}

	/** Retorna o estado atual da side-quest sem modificá-la (para montar botões e telas). */
	public static int peekStatus(SorcererData d, int id) {
		if (!valid(id)) {
			return TALK_LOCKED;
		}
		if (isDone(d, id)) {
			return TALK_ALREADY;
		}
		if (d.mentorStage[id] == STAGE_NONE) {
			return meetsRequirements(d, id) ? TALK_STARTED : TALK_LOCKED;
		}
		return d.mentorProgress[id] >= GOALS[id] ? TALK_COMPLETED : TALK_PROGRESS;
	}

	/**
	 * Side-quest exibida no HUD de rastreamento: usa {@link SorcererData#trackedSideQuest} se válida
	 * e não concluída; senão escolhe automaticamente a primeira pronta para entregar ou ativa.
	 */
	public static int resolvedTracked(SorcererData d) {
		int t = d.trackedSideQuest;
		if (valid(t) && !isDone(d, t)) {
			int st = peekStatus(d, t);
			if (st == TALK_COMPLETED || st == TALK_PROGRESS || st == TALK_STARTED) {
				return t;
			}
		}
		return firstActiveOrReady(d);
	}

	public static int firstActiveOrReady(SorcererData d) {
		int firstActive = NONE;
		for (int i = 0; i < COUNT; i++) {
			if (d.mentorStage[i] == STAGE_ACTIVE && !isDone(d, i)) {
				if (d.mentorProgress[i] >= GOALS[i]) {
					return i;
				}
				if (firstActive == NONE) {
					firstActive = i;
				}
			}
		}
		return firstActive;
	}

	/** Fixa ou remove (id == NONE) a side-quest rastreada no HUD. */
	public static boolean setTracked(SorcererData d, int id) {
		if (id == NONE) {
			if (d.trackedSideQuest == NONE) {
				return false;
			}
			d.trackedSideQuest = NONE;
			d.sheetDirty = true;
			return true;
		}
		if (!valid(id) || isDone(d, id)) {
			return false;
		}
		int st = peekStatus(d, id);
		if (st == TALK_LOCKED || st == TALK_ALREADY) {
			return false;
		}
		d.trackedSideQuest = (byte) id;
		d.sheetDirty = true;
		return true;
	}

	/** Executa a ação do jogador na side-quest (aceitar ou entregar recompensa) e retorna {@code TALK_*}. */
	public static int talk(SorcererData d, int id) {
		if (!valid(id)) {
			return TALK_LOCKED;
		}
		if (isDone(d, id)) {
			d.mentorStage[id] = STAGE_DONE;
			return TALK_ALREADY;
		}
		if (d.mentorStage[id] == STAGE_NONE) {
			if (!meetsRequirements(d, id)) {
				return TALK_LOCKED;
			}
			d.mentorStage[id] = STAGE_ACTIVE;
			d.mentorProgress[id] = 0;
			d.trackedSideQuest = (byte) id;
			d.sheetDirty = true;
			return TALK_STARTED;
		}
		if (d.mentorProgress[id] >= GOALS[id]) {
			d.mentorStage[id] = STAGE_DONE;
			if (FLAGS[id] != 0L) {
				d.setFlag(FLAGS[id], true);
			}
			if (d.trackedSideQuest == id) {
				d.trackedSideQuest = (byte) firstActiveOrReady(d);
			}
			Progression.addXp(d, REWARD_XP[id]);
			d.trainingPoints += REWARD_TP[id];
			d.addYen(REWARD_YEN[id]);
			d.fame = Fame.clamp(d.fame + REWARD_FAME[id]);
			if (isRenegade(id)) {
				Karma.add(d, Karma.VILLAIN_SIDE_QUEST);
			}
			d.skillDirty = true;
			d.sheetDirty = true;
			return TALK_COMPLETED;
		}
		return TALK_PROGRESS;
	}

	/** Bloqueio ou aparada bem-sucedida: avança Kusakabe (SIMPLE) e Maki (MAKI). */
	public static long onBlockOrParryMask(SorcererData d) {
		long mask = 0;
		if (advance(d, SIMPLE)) mask |= 1L << SIMPLE;
		if (advance(d, MAKI)) mask |= 1L << MAKI;
		return mask;
	}

	/** Compatibilidade: retorna true se a side-quest de Barreira Simples avançou. */
	public static boolean onBlockOrParry(SorcererData d) {
		return (onBlockOrParryMask(d) & (1L << SIMPLE)) != 0;
	}

	/** Aparada perfeita: avança Kusakabe 2, Panda 3 e Nanami 1 (além do bloqueio/aparada geral). */
	public static long onParry(SorcererData d) {
		long mask = onBlockOrParryMask(d);
		if (advance(d, KUSAKABE_2)) mask |= 1L << KUSAKABE_2;
		if (advance(d, PANDA_3)) mask |= 1L << PANDA_3;
		if (advance(d, NANAMI_1)) mask |= 1L << NANAMI_1;
		if (advance(d, KUROGANE_2)) mask |= 1L << KUROGANE_2;
		return mask;
	}

	/** Esquiva perfeita de golpe hostil: avança Shoko 2 e Megumi 2. */
	public static long onDodge(SorcererData d) {
		long mask = 0;
		if (advance(d, SHOKO_2)) mask |= 1L << SHOKO_2;
		if (advance(d, MEGUMI_2)) mask |= 1L << MEGUMI_2;
		if (advance(d, NEZUMI_1)) mask |= 1L << NEZUMI_1;
		return mask;
	}

	/** Combo de combate fechado em hostil: avança Nobara 2 e Toge 2. */
	public static long onCombo(SorcererData d) {
		long mask = 0;
		if (advance(d, NOBARA_2)) mask |= 1L << NOBARA_2;
		if (advance(d, TOGE_2)) mask |= 1L << TOGE_2;
		if (advance(d, JUNPEI_2)) mask |= 1L << JUNPEI_2;
		return mask;
	}

	/** Ataque forte acertado em hostil: avança Yuki 2 e Maki 2. */
	public static long onHeavyHit(SorcererData d) {
		long mask = 0;
		if (advance(d, YUKI_2)) mask |= 1L << YUKI_2;
		if (advance(d, MAKI_2)) mask |= 1L << MAKI_2;
		if (advance(d, KUROGANE_1)) mask |= 1L << KUROGANE_1;
		return mask;
	}

	/** Impacto Ressonante (Kokusen) acertado em hostil: avança Gojo 2 e Yuji 2. */
	public static long onImpact(SorcererData d) {
		long mask = 0;
		if (advance(d, GOJO_2)) mask |= 1L << GOJO_2;
		if (advance(d, YUJI_2)) mask |= 1L << YUJI_2;
		return mask;
	}

	/** Golpe no Boneco de Treino da Escola: avança Yaga 1 e Panda 2. */
	public static long onDummyHit(SorcererData d) {
		long mask = 0;
		if (advance(d, YAGA_1)) mask |= 1L << YAGA_1;
		if (advance(d, PANDA_2)) mask |= 1L << PANDA_2;
		return mask;
	}

	/** Abate de hostil fora de spawner com grau {@code mobGrade}: avança Shoko, Yuki, Megumi, Nobara, Panda, Gojo 3 e Yaga 2. */
	public static long onKillHostile(SorcererData d, byte mobGrade) {
		long mask = 0;
		if (mobGrade >= Grade.GRADE_3 && advance(d, RCT)) mask |= 1L << RCT;
		if (mobGrade >= Grade.GRADE_1 && advance(d, DOMAIN)) mask |= 1L << DOMAIN;
		if (mobGrade >= Grade.GRADE_3 && advance(d, MEGUMI)) mask |= 1L << MEGUMI;
		if (mobGrade >= Grade.GRADE_2 && advance(d, GOJO_3)) mask |= 1L << GOJO_3;
		if (mobGrade >= Grade.GRADE_2 && advance(d, NANAMI_2)) mask |= 1L << NANAMI_2;
		if (advance(d, NOBARA)) mask |= 1L << NOBARA;
		if (advance(d, PANDA)) mask |= 1L << PANDA;
		if (advance(d, YAGA_2)) mask |= 1L << YAGA_2;
		if (advance(d, JUNPEI_1)) mask |= 1L << JUNPEI_1;
		if (mobGrade >= Grade.GRADE_2 && advance(d, JUNPEI_3)) mask |= 1L << JUNPEI_3;
		if (mobGrade >= Grade.GRADE_1 && advance(d, NEZUMI_2)) mask |= 1L << NEZUMI_2;
		if (mobGrade >= Grade.GRADE_1 && advance(d, YAGA_ELITE)) mask |= 1L << YAGA_ELITE;
		if (mobGrade >= Grade.GRADE_1 && advance(d, KUROGANE_ELITE)) mask |= 1L << KUROGANE_ELITE;
		return mask;
	}

	/** Uso de técnica: avança Gojo e Toge Inumaki. */
	public static long onTechnique(SorcererData d) {
		long mask = 0;
		if (advance(d, GOJO)) mask |= 1L << GOJO;
		if (advance(d, KUROGANE_3)) mask |= 1L << KUROGANE_3;
		if (advance(d, TOGE)) mask |= 1L << TOGE;
		return mask;
	}

	/** Golpe corpo a corpo reforçado em hostil: avança Yuji Itadori. */
	public static long onReinforceHit(SorcererData d) {
		return advance(d, YUJI) ? (1L << YUJI) : 0L;
	}

	private static boolean advance(SorcererData d, int id) {
		if (d.mentorStage[id] == STAGE_ACTIVE && d.mentorProgress[id] < GOALS[id]) {
			d.mentorProgress[id]++;
			return true;
		}
		return false;
	}
}
