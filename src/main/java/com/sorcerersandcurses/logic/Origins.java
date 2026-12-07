package com.sorcerersandcurses.logic;

/**
 * Raças, clãs, classes, especializações e técnicas inatas: ids fixos (byte no SorcererData),
 * chaves de tradução e as regras puras de cada uma. Nunca reordene: o índice é o formato salvo.
 *
 * Tudo aqui é tabela estática ou aritmética: as regras são lidas em eventos (dano, uso de técnica,
 * passo de 5 ticks) sem alocação nem busca em Map.
 */
public final class Origins {
	// ---------- Raças ----------
	public static final byte HUMAN = 0;
	public static final byte RESTRICTED = 1;
	public static final byte VESSEL = 2;
	public static final byte AWAKENED_CURSE = 3;
	public static final int RACE_COUNT = 4;
	public static final String[] RACE_KEYS = {"human", "restricted", "vessel", "awakened_curse"};

	// ---------- Clãs ----------
	public static final byte CLAN_NONE = 0;
	public static final byte INUMAKI = 1;
	public static final byte ZENIN = 2;
	public static final byte GOJO = 3;
	public static final byte KAMO = 4;
	public static final int CLAN_COUNT = 5;
	public static final String[] CLAN_KEYS = {"none", "inumaki", "zenin", "gojo", "kamo"};

	// ---------- Classes ----------
	/** Classe 0 = ainda não escolhida (a escolha acontece no nível 10). */
	public static final byte CLASS_NONE = 0;
	public static final byte COMBAT = 1;
	public static final byte MARKSMAN = 2;
	public static final byte BARRIER = 3;
	public static final byte HEALER = 4;
	public static final byte SUMMONER = 5;
	public static final byte TOOL_MASTER = 6;
	public static final int CLASS_COUNT = 7;
	public static final String[] CLASS_KEYS = {"none", "combat", "marksman", "barrier", "healer", "summoner", "tool_master"};
	public static final int CLASS_MIN_LEVEL = 10;
	public static final int SPEC_MIN_LEVEL = 40;

	/** Especialização 0 = nenhuma; 1 e 2 = as duas opções da classe. */
	public static final byte SPEC_NONE = 0;
	public static final String[][] SPEC_KEYS = {
			{"none", "none", "none"},
			{"none", "resonant_fist", "guardian"},
			{"none", "hunter", "artillery"},
			{"none", "sealer", "architect"},
			{"none", "field_medic", "restorer"},
			{"none", "tamer", "legion"},
			{"none", "arsenal", "single_blade"},
	};

	// ---------- Técnicas inatas (11 famílias canônicas) ----------
	public static final byte INNATE_NONE = -1;
	public static final byte CURSED_SPEECH = 0;
	public static final byte PROJECTION = 1;
	public static final byte LIMITLESS = 2;
	public static final byte BLOOD_MANIPULATION = 3;
	public static final byte STRAW_DOLL = 4;
	public static final byte SHRINE = 5;
	public static final byte RATIO = 6;
	public static final byte CONSTRUCTION = 7;
	public static final byte BOOGIE_WOOGIE = 8;
	public static final byte DISASTER_FLAMES = 9;
	public static final byte DISASTER_PLANTS = 10;
	public static final int INNATE_COUNT = 11;
	public static final String[] INNATE_KEYS = {
			"cursed_speech", "projection", "limitless", "blood_manipulation",
			"straw_doll", "shrine", "ratio", "construction", "boogie_woogie",
			"disaster_flames", "disaster_plants"
	};
	/** Técnica de cada clã (índice = clã). Sem clã = sorteio. */
	private static final byte[] CLAN_INNATE = {INNATE_NONE, CURSED_SPEECH, PROJECTION, LIMITLESS, BLOOD_MANIPULATION};
	/** Sorteio dos feiticeiros sem clã e Receptáculo Especial: 0 = comum, 1 = rara, 2 = exclusivas (4 clãs e Santuário/Sukuna). */
	private static final byte[] ROLL = {2, 2, 2, 2, 0, 2, 0, 0, 1, 0, 0};
	/** Técnicas de elemento (Desastre Natural): Chamas da Calamidade e Plantas da Calamidade. */
	private static final boolean[] ELEMENTAL = {false, false, false, false, false, false, false, false, false, true, true};
	/** Técnicas de doença (temporariamente Plantas da Calamidade até a Fase 11). */
	private static final boolean[] DISEASE = {false, false, false, false, false, false, false, false, false, false, true};

	// ---------- Origens de Receptáculo (no lugar do clã, para a raça Receptáculo) ----------
	public static final byte VESSEL_SPECIAL_CURSE = 0;
	public static final byte VESSEL_SUKUNA = 1;
	public static final int VESSEL_ORIGIN_COUNT = 2;
	public static final String[] VESSEL_ORIGIN_KEYS = {"special_curse", "sukuna"};
	/** Pontos iniciais de cada origem de Receptáculo (FOR, RES, AGI, RSV, CTL, PER). Maldição Especial: +3 livres. */
	public static final int[][] VESSEL_ORIGIN_START = {
			{0, 0, 0, 0, 0, 0}, // Maldição Especial: +3 livres
			{2, 1, 0, 2, 1, 0}, // Receptáculo do Sukuna: força, reserva e controle
	};
	public static final float SUKUNA_VESSEL_SEAL_DAMAGE = 1.22f;
	public static final float SUKUNA_MELEE_BONUS = 1.10f;
	public static final float SUKUNA_COST_SCALE = 1.05f;
	public static final int SUKUNA_OVERLOAD_PERCENT = 125;

	// ---------- Pools do sorteio ----------
	/** Humano e Receptáculo sem clã: comuns e raras (inclui a Troca). */
	public static final int POOL_HUMAN = 0;
	/** Maldição sem tipo: comuns e raras sem elementos, doenças e Troca. */
	public static final int POOL_CURSE = 1;
	/** Maldição de Desastre Natural: só elementais, sorteio uniforme. */
	public static final int POOL_DISASTER = 2;
	/** Maldição de Doença: só doenças, sorteio uniforme. */
	public static final int POOL_DISEASE = 3;

	// ---------- Tipos de maldição (no lugar do clã, para a Maldição Desperta) ----------
	/** Para a Maldição Desperta o campo {@code clan} guarda o tipo (formato 6; ids abaixo). */
	public static final byte CURSE_TYPE_NONE = 0;
	public static final byte DISASTER = 1;
	public static final byte DISEASE_TYPE = 2;
	public static final int CURSE_TYPE_COUNT = 3;
	public static final String[] CURSE_TYPE_KEYS = {"none", "disaster", "disease"};
	/** Pontos iniciais de cada tipo (FOR, RES, AGI, RSV, CTL, PER). Sem tipo: +3 livres. */
	public static final int[][] CURSE_TYPE_START = {
			{0, 0, 0, 0, 0, 0}, // sem tipo: +3 livres
			{2, 1, 1, 2, 0, 0}, // Desastre Natural: força bruta e reserva
			{0, 1, 0, 2, 2, 1}, // Doença: reserva, controle e percepção
	};
	/** Sem tipo: recupera 12% da EA ao abater (no lugar de 8%). */
	public static final int PLAIN_CURSE_FEED_PERCENT = 12;
	/** Desastre Natural (Calamidade): dano em área ×1,10. */
	public static final float DISASTER_AREA = 1.10f;

	/**
	 * Afinidade do desastre: o bônus do elemento sorteado (vem com o passivo da técnica elemental da
	 * maldição de Desastre Natural). Doença usa PLAGUE (o passivo do tipo). Ids só de regra, não salvos.
	 */
	public static final byte TYPHOON = 1;
	public static final byte THUNDER = 2;
	public static final byte FROST = 3;
	public static final byte VOLCANO = 4;
	public static final byte EARTHQUAKE = 5;
	public static final byte FOREST = 6;
	public static final byte PLAGUE = 7;
	private static final int[] NO_START = new int[Attr.COUNT];
	/** Sem tipo: chance de nascer Maldição da Humanidade (pausada até a Fase 11). */
	public static final float HUMANITY_CHANCE = 0.0f;
	/** Reforço das maldições: sem custo de EA, mas com 60% da força (a da Humanidade fica inteira). */
	public static final float CURSE_REINFORCE_STRENGTH = 0.6f;
	/** Vulcão: imune a fogo e lava nos primeiros 10 s de exposição. */
	public static final int VOLCANO_FIRE_TICKS = 200;
	/** Floresta: cura por passo de 5 ticks sobre grama, folhas e plantas (1 de vida/s). */
	public static final float FOREST_HEAL_PER_STEP = 0.25f;
	/** Peste: golpes envenenam por 3 s. */
	public static final int PLAGUE_POISON_TICKS = 60;
	/** Pesos do sorteio: comuns 70%, raras 30%. */
	public static final float COMMON_WEIGHT = 0.70f;

	// ---------- Atributos por raça ----------
	/**
	 * Pontos iniciais de cada raça (ordem de Attr: FOR, RES, AGI, RSV, CTL, PER), somados uma vez na
	 * criação e retirados no reset.
	 */
	public static final int[][] RACE_START = {
			{2, 2, 2, 2, 2, 2}, // Humano: equilibrado
			{5, 4, 5, 0, 0, 3}, // Corpo Restringido: físico
			{3, 3, 1, 5, 2, 1}, // Receptáculo: reserva e corpo
			{2, 4, 2, 4, 3, 0}, // Maldição Desperta: resistência e controle
	};
	/** Pontos iniciais de cada clã (mesma ordem), somados aos da raça na criação. Sem clã = 0 (ganha +3 livres). */
	public static final int[][] CLAN_START = {
			{0, 0, 0, 0, 0, 0}, // Sem clã
			{0, 0, 0, 1, 3, 2}, // Inumaki: Controle e Percepção (+Reserva)
			{2, 0, 3, 0, 1, 0}, // Zenin: Agilidade e Força (+Controle)
			{0, 0, 0, 2, 3, 1}, // Gojo: Controle e Reserva (+Percepção)
			{1, 3, 0, 0, 2, 0}, // Kamo: Resistência e Controle (+Força)
	};

	/**
	 * Escalonamento por ponto: multiplica o valor efetivo de cada atributo (depois do retorno
	 * decrescente). Quanto maior, mais cada ponto daquele atributo rende para a raça.
	 */
	public static final float[][] RACE_SCALING = {
			{1.05f, 1.05f, 1.05f, 1.05f, 1.05f, 1.05f},
			{1.25f, 1.10f, 1.20f, 1.00f, 1.00f, 1.00f},
			{1.10f, 1.00f, 0.90f, 1.25f, 1.00f, 0.95f},
			{1.00f, 1.25f, 1.00f, 1.10f, 1.15f, 0.90f},
	};

	// ---------- Regras de raça ----------
	/** Corpo Restringido: +40% nos atributos físicos efetivos (FOR, RES, AGI). */
	public static final float RESTRICTED_PHYSICAL = 1.4f;
	/** Receptáculo: +25% de reserva. */
	public static final float VESSEL_RESERVE = 1.25f;
	/** Receptáculo: Sobrecarga dura 50% mais. */
	public static final int VESSEL_OVERLOAD_PERCENT = 150;
	/** Receptáculo: a maldição selada desperta abaixo de 30% de vida: +20% de dano. */
	public static final float VESSEL_SEAL_HEALTH = 0.30f;
	public static final float VESSEL_SEAL_DAMAGE = 1.20f;
	/** Maldição Desperta: cura 0,5 de vida por passo (2/s) gastando 0,75 EA por passo, enquanto houver mais de 10%. */
	public static final float CURSE_HEAL_PER_STEP = 0.5f;
	public static final int CURSE_HEAL_COST = 75;
	public static final int CURSE_HEAL_MIN_PERCENT = 10;
	/** Maldição Desperta: recupera 8% da EA máxima ao derrotar humanos hostis e maldições menores. */
	public static final int CURSE_FEED_PERCENT = 8;
	/** Humano: +1 ponto de atributo a cada 10 níveis. */
	public static final int HUMAN_BONUS_EVERY = 10;
	/** Sem clã: +3 pontos livres na criação. */
	public static final int CLANLESS_BONUS_POINTS = 3;

	// ---------- Regras de clã ----------
	/** Inumaki: +10% duração de controle, +0,5 s silêncio e -15% recuo vocal. */
	public static final int INUMAKI_CONTROL_PERCENT = 110;
	public static final int INUMAKI_SILENCE_BONUS = 10;
	public static final float INUMAKI_BACKLASH_SCALE = 0.85f;
	/** Zenin: +10% dano físico com Reforço ativo e -15% custo de estamina na Esquiva. */
	public static final float ZENIN_REINFORCED = 1.10f;
	public static final float ZENIN_DODGE_STAMINA = 0.85f;
	/** Gojo: -12% custo de EA nas técnicas e Seis Olhos (contorno a 32 blocos concentrando). */
	public static final float GOJO_COST_SCALE = 0.88f;
	public static final double GOJO_SIX_EYES_RANGE = 32.0;
	/** Kamo: +12% eficiência de cura/regeneração e -50% duração de veneno. */
	public static final float KAMO_HEAL_MULT = 1.12f;
	public static final float KAMO_POISON_SCALE = 0.50f;

	// ---------- Regras de classe ----------
	/** Feiticeiro de Combate: janela do Impacto +1 tick, reforço drena 25% menos. */
	public static final int COMBAT_IMPACT_BONUS = 1;
	public static final int COMBAT_REINFORCE_DRAIN_PERCENT = 75;
	/** Punho Ressonante: cada crítico seguido soma +10% no próximo golpe, até +30%. */
	public static final float RESONANT_CHAIN_STEP = 0.10f;
	public static final int RESONANT_CHAIN_MAX = 3;
	/** Guardião: bloqueio +15% (teto 90%), sem custo de EA; provoca maldições num raio de 8. */
	public static final float GUARDIAN_BLOCK_BONUS = 0.15f;
	public static final float GUARDIAN_BLOCK_CAP = 0.90f;
	public static final double GUARDIAN_TAUNT_RANGE = 8.0;
	/** Atirador: Pulso +25% de dano, técnicas com +20% de alcance. */
	public static final float MARKSMAN_PULSE = 1.25f;
	public static final float MARKSMAN_RANGE = 1.20f;
	/** Caçador: Pulso marca o alvo por 6 s; o alvo marcado toma +15% de tudo que você causa. */
	public static final int HUNTER_MARK_TICKS = 120;
	public static final float HUNTER_MARK_DAMAGE = 1.15f;
	/** Artilheiro: Pulso explode num raio de 2,5 com 60% do dano. */
	public static final double ARTILLERY_RADIUS = 2.5;
	public static final float ARTILLERY_RATIO = 0.6f;
	/** Barreirista: técnicas de controle custam 30% menos e duram +20%. */
	public static final int BARRIER_CONTROL_COST_PERCENT = 70;
	public static final int BARRIER_CONTROL_PERCENT = 120;
	/** Selador: prisões (enraizar) +50% de duração. */
	public static final int SEALER_ROOT_PERCENT = 150;
	/** Arquiteto: enquanto bloqueia, aliados num raio de 6 ganham Resistência I. */
	public static final double ARCHITECT_RANGE = 6.0;
	/** Curandeiro: regeneração de vida ×2 e aura de cura (8 blocos) para aliados em combate. */
	public static final float HEALER_REGEN = 2f;
	public static final double HEALER_AURA_RANGE = 8.0;
	/** Invocador: chance de domar uma maldição derrotada e limite de invocações. */
	public static final float TAME_CHANCE = 0.35f;
	public static final int SUMMON_SLOTS = 3;
	public static final int LEGION_SLOTS = 5;
	/** Domador: invocações +50% de vida e dano; Legião: −25% de vida. */
	public static final float TAMER_STATS = 0.5f;
	public static final float LEGION_HEALTH = -0.25f;
	/** Mestre de Ferramentas: +25% de dano com ferramentas amaldiçoadas. */
	public static final float TOOL_MASTER_DAMAGE = 1.25f;
	/** Arsenal: +5% por ferramenta diferente usada nos últimos 10 s, até 3. */
	public static final float ARSENAL_STEP = 0.05f;
	public static final int ARSENAL_WINDOW = 200;
	/** Lâmina Única: +1% a cada 10 abates com a mesma ferramenta, até +30%. */
	public static final int SINGLE_BLADE_KILLS_PER_PERCENT = 10;
	public static final int SINGLE_BLADE_MAX_PERCENT = 30;

	private Origins() {}

	public static String key(String[] keys, int index) {
		return index >= 0 && index < keys.length ? keys[index] : keys[0];
	}

	public static String specKey(int cls, int spec) {
		if (cls < 0 || cls >= CLASS_COUNT || spec < 0 || spec > 2) {
			return "none";
		}
		return SPEC_KEYS[cls][spec];
	}

	public static String innateKey(int innate) {
		return innate >= 0 && innate < INNATE_COUNT ? INNATE_KEYS[innate] : "none";
	}

	public static boolean validRace(int race) {
		return race >= 0 && race < RACE_COUNT;
	}

	public static boolean validClan(int clan) {
		return clan >= 0 && clan < CLAN_COUNT;
	}

	/** Só humanos pertencem a um clã (Receptáculos têm origens próprias; Maldições têm tipos). */
	public static boolean canHaveClan(int race) {
		return race == HUMAN;
	}

	public static boolean validVesselOrigin(int origin) {
		return origin >= 0 && origin < VESSEL_ORIGIN_COUNT;
	}

	public static int vesselOrigin(SorcererData d) {
		return d.race == VESSEL && validVesselOrigin(d.clan) ? d.clan : -1;
	}

	public static boolean isSukunaVessel(SorcererData d) {
		return d.race == VESSEL && d.clan == VESSEL_SUKUNA;
	}

	/** Corpo Restringido não usa energia: sem técnicas, domínio nem reversa. */
	public static boolean usesEnergy(int race) {
		return race != RESTRICTED;
	}

	/** Combinações pensadas: Corpo Restringido só luta ou usa ferramentas; Maldição Desperta não cura. */
	public static boolean classAllowed(int race, int cls) {
		if (cls <= CLASS_NONE || cls >= CLASS_COUNT) {
			return false;
		}
		if (race == RESTRICTED) {
			return cls == COMBAT || cls == TOOL_MASTER;
		}
		return !(race == AWAKENED_CURSE && cls == HEALER);
	}

	public static boolean isRare(int innate) {
		return innate >= 0 && innate < INNATE_COUNT && ROLL[innate] == 1;
	}

	public static boolean isElemental(int innate) {
		return innate >= 0 && innate < INNATE_COUNT && ELEMENTAL[innate];
	}

	public static boolean isDisease(int innate) {
		return innate >= 0 && innate < INNATE_COUNT && DISEASE[innate];
	}

	/** Sai no sorteio de um pool? Maldição Sem Tipo sorteia comuns e Calamidades como raras (sem Boogie Woogie nem Santuário). */
	public static boolean rollable(int innate, int pool) {
		if (innate < 0 || innate >= INNATE_COUNT) {
			return false;
		}
		return switch (pool) {
			case POOL_DISASTER -> ELEMENTAL[innate];
			case POOL_DISEASE -> DISEASE[innate];
			case POOL_CURSE -> ROLL[innate] != 2 && innate != BOOGIE_WOOGIE;
			default -> ROLL[innate] != 2;
		};
	}

	private static byte rollTier(int innate, int pool) {
		return pool == POOL_CURSE && ELEMENTAL[innate] ? 1 : ROLL[innate];
	}

	/** Pool do sorteio (e do Dado do Destino) de quem tem esta raça e clã/tipo. */
	public static int poolOf(int race, int clan) {
		if (race != AWAKENED_CURSE) {
			return POOL_HUMAN;
		}
		return clan == DISASTER ? POOL_DISASTER : clan == DISEASE_TYPE ? POOL_DISEASE : POOL_CURSE;
	}

	public static boolean validCurseType(int type) {
		return type >= 0 && type < CURSE_TYPE_COUNT;
	}

	/** Migração do formato 5 (8 origens) para o 6 (3 tipos): elementais → Desastre, Peste → Doença. */
	public static byte migrateCurseOrigin(int oldOrigin) {
		return oldOrigin >= 1 && oldOrigin <= 6 ? DISASTER : oldOrigin == 7 ? DISEASE_TYPE : CURSE_TYPE_NONE;
	}

	/**
	 * Resto da migração do formato 5 para o 6 (depois de ler técnicas e slots): a maldição de Doença
	 * precisa de uma técnica de doença e toda maldição criada já tem a energia desbloqueada.
	 */
	public static void migrateCurse(SorcererData d) {
		if (d.race != AWAKENED_CURSE || !d.hasFlag(StoryFlags.ORIGIN_CHOSEN)) {
			return;
		}
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		if (d.clan == DISEASE_TYPE && !isDisease(d.innate)) {
			byte before = d.innate;
			d.innate = DISASTER_PLANTS;
			Techniques.replaceInnateSlots(d, before);
			d.techDirty = true;
		} else if (d.clan == DISASTER && !isElemental(d.innate)) {
			byte before = d.innate;
			d.innate = DISASTER_FLAMES;
			Techniques.replaceInnateSlots(d, before);
			d.techDirty = true;
		}
	}

	/** Missões e capítulos da história: por enquanto só feiticeiros (as maldições terão questline própria). */
	public static boolean canDoStory(SorcererData d) {
		return !(d.race == AWAKENED_CURSE && d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
	}

	/** O campo {@code clan} vale para esta raça? (clã para humanos, origem para receptáculos/maldições) */
	public static boolean validOrigin(int race, int clan) {
		if (canHaveClan(race)) {
			return validClan(clan);
		}
		if (race == VESSEL) {
			return validVesselOrigin(clan);
		}
		return race == AWAKENED_CURSE ? validCurseType(clan) : clan == CLAN_NONE;
	}

	/** Clã de verdade (Maldição Desperta guarda a origem no mesmo campo; para ela, sem clã). */
	public static int clanOf(SorcererData d) {
		return canHaveClan(d.race) ? d.clan : CLAN_NONE;
	}

	/** Tipo da maldição (0 = sem tipo; 0 também para quem não é maldição). */
	public static int curseType(SorcererData d) {
		return d.race == AWAKENED_CURSE && validCurseType(d.clan) ? d.clan : CURSE_TYPE_NONE;
	}

	/**
	 * Afinidade da maldição para os passivos de origem: Desastre → o elemento da técnica sorteada
	 * (TYPHOON..FOREST), Doença → PLAGUE, sem tipo → 0.
	 */
	public static int curseAspect(SorcererData d) {
		int type = curseType(d);
		if (type == DISEASE_TYPE) {
			return PLAGUE;
		}
		if (type != DISASTER) {
			return 0;
		}
		return switch (d.innate) {
			case DISASTER_FLAMES -> VOLCANO;
			case DISASTER_PLANTS -> FOREST;
			default -> 0;
		};
	}

	public static boolean isCurse(SorcererData d) {
		return d.race == AWAKENED_CURSE && d.hasFlag(StoryFlags.ORIGIN_CHOSEN);
	}

	/** Maldição da Humanidade (pausada até a Fase 11). */
	public static boolean isHumanityCurse(SorcererData d) {
		return false;
	}

	/** Migra clã de saves antigos (< formato 20) para os 4 clãs canônicos. */
	public static byte migrateLegacyClan(byte oldClan) {
		return switch (oldClan) {
			case 1 -> INUMAKI;
			case 2 -> GOJO;
			case 3 -> ZENIN;
			case 4 -> KAMO;
			default -> CLAN_NONE;
		};
	}

	/** Migra família inata antiga (0..14) para as 11 famílias canônicas. */
	public static byte migrateLegacyInnate(byte oldInnate) {
		return switch (oldInnate) {
			case 0, 11 -> SHRINE;
			case 1, 6, 7, 8, 9 -> DISASTER_FLAMES;
			case 2, 10, 13, 14 -> DISASTER_PLANTS;
			case 3 -> CURSED_SPEECH;
			case 4 -> CONSTRUCTION;
			case 5 -> BLOOD_MANIPULATION;
			case 12 -> BOOGIE_WOOGIE;
			default -> INNATE_NONE;
		};
	}

	/** Pontos iniciais do clã, da origem de receptáculo ou do tipo de maldição. */
	public static int[] originStart(int race, int clan) {
		if (canHaveClan(race) && validClan(clan)) {
			return CLAN_START[clan];
		}
		if (race == VESSEL && validVesselOrigin(clan)) {
			return VESSEL_ORIGIN_START[clan];
		}
		if (race == AWAKENED_CURSE && validCurseType(clan)) {
			return CURSE_TYPE_START[clan];
		}
		return NO_START;
	}

	/** Chave de tradução do clã, origem de receptáculo ou tipo de maldição. */
	public static String originLangKey(int race, int clan) {
		if (race == AWAKENED_CURSE) {
			return "curse_type.sorcerers." + key(CURSE_TYPE_KEYS, clan);
		}
		if (race == VESSEL) {
			return "vessel_origin.sorcerers." + key(VESSEL_ORIGIN_KEYS, clan);
		}
		return "clan.sorcerers." + key(CLAN_KEYS, clan);
	}

	/** EA recuperada ao abater (porcentagem da máxima): maldição sem tipo 12%, as outras 8%. */
	public static int curseFeedPercent(SorcererData d) {
		return curseType(d) == CURSE_TYPE_NONE && !isHumanityCurse(d) ? PLAIN_CURSE_FEED_PERCENT : CURSE_FEED_PERCENT;
	}

	/** Reforço sem custo de EA: maldições. */
	public static boolean freeReinforce(SorcererData d) {
		return d.race == AWAKENED_CURSE;
	}

	/** Força do reforço (dano, pontos e redução de dano): maldições 60%, a da Humanidade inteira. */
	public static float reinforceStrength(SorcererData d) {
		return d.race == AWAKENED_CURSE && !isHumanityCurse(d) ? CURSE_REINFORCE_STRENGTH : 1f;
	}

	/** Técnica do clã (sem sorteio) ou {@link #INNATE_NONE} para quem não tem clã. */
	public static byte clanInnate(int clan) {
		return validClan(clan) ? CLAN_INNATE[clan] : INNATE_NONE;
	}

	/**
	 * Sorteio sem clã: comuns 70%, raras 30% (as únicas entram depois). {@code roll} e {@code pick}
	 * em [0, 1). {@code exclude} evita repetir a técnica atual no Dado do Destino.
	 */
	public static byte rollInnate(float roll, float pick, int exclude) {
		return rollInnate(roll, pick, exclude, POOL_HUMAN);
	}

	/**
	 * Sorteio num pool. Humanos e maldições sem tipo: comuns 70% / raras 30%. Desastre e Doença:
	 * uniforme dentro do pool (o {@code roll} é ignorado).
	 */
	public static byte rollInnate(float roll, float pick, int exclude, int pool) {
		boolean tiered = pool == POOL_HUMAN || pool == POOL_CURSE;
		byte tier = (byte) (roll >= COMMON_WEIGHT ? 1 : 0);
		int count = 0;
		for (int i = 0; i < INNATE_COUNT; i++) {
			if ((!tiered || rollTier(i, pool) == tier) && rollable(i, pool) && i != exclude) {
				count++;
			}
		}
		if (count == 0 && tiered && tier == 1) {
			tier = 0;
			for (int i = 0; i < INNATE_COUNT; i++) {
				if (rollTier(i, pool) == tier && rollable(i, pool) && i != exclude) {
					count++;
				}
			}
		}
		if (count == 0) {
			return exclude >= 0 ? (byte) exclude : STRAW_DOLL;
		}
		int target = Math.min(count - 1, (int) (pick * count));
		for (int i = 0; i < INNATE_COUNT; i++) {
			if ((!tiered || rollTier(i, pool) == tier) && rollable(i, pool) && i != exclude && target-- == 0) {
				return (byte) i;
			}
		}
		return STRAW_DOLL;
	}

	/** Pontos de bônus de humano acumulados até um nível (1 a cada 10). */
	public static int humanBonusPoints(int level) {
		return level / HUMAN_BONUS_EVERY;
	}

	/** Escalonamento da raça num atributo (1 para raça ou atributo inválidos). */
	public static float raceScaling(int race, int attr) {
		return validRace(race) && Attr.valid(attr) ? RACE_SCALING[race][attr] : 1f;
	}

	/**
	 * Multiplicador total do valor efetivo de um atributo: escalonamento da raça × físico do Corpo
	 * Restringido. Antes da criação do personagem vale 1 (a raça ainda não existe). Usado no servidor
	 * (recomputeDerived) e na Ficha, para os dois nunca divergirem.
	 */
	public static float attrMultiplier(int race, boolean originChosen, int attr) {
		if (!originChosen) {
			return 1f;
		}
		float m = raceScaling(race, attr);
		return physicalAttr(attr) ? m * physicalMultiplier(race) : m;
	}

	/** Multiplicador dos atributos físicos efetivos (Corpo Restringido). */
	public static float physicalMultiplier(int race) {
		return race == RESTRICTED ? RESTRICTED_PHYSICAL : 1f;
	}

	public static boolean physicalAttr(int attr) {
		return attr == Attr.FOR || attr == Attr.RES || attr == Attr.AGI;
	}

	/** Multiplicador da energia máxima: Receptáculo +25%, Corpo Restringido zero. */
	public static float reserveMultiplier(int race) {
		return race == VESSEL ? VESSEL_RESERVE : race == RESTRICTED ? 0f : 1f;
	}

	/** Duração da Sobrecarga em ticks para a raça (Receptáculo do Sukuna tolera melhor: 125% vs 150%). */
	public static int overloadTicks(int race, int base) {
		return race == VESSEL ? base * VESSEL_OVERLOAD_PERCENT / 100 : base;
	}

	public static int overloadTicks(SorcererData d, int base) {
		return isSukunaVessel(d) ? base * SUKUNA_OVERLOAD_PERCENT / 100 : overloadTicks(d.race, base);
	}

	/** Duração de um controle (atordoar, silenciar, cegar) com clã, árvore da técnica e classe. */
	public static int controlTicks(SorcererData d, int base) {
		int t = d.classBonus[ClassTree.CONTROL_DUR] > 0f ? Math.round(base * (1f + d.classBonus[ClassTree.CONTROL_DUR])) : base;
		if (clanOf(d) == INUMAKI) {
			t = t * INUMAKI_CONTROL_PERCENT / 100;
		}
		if (TechniqueTree.hasPassive(d, 2)) {
			t = t * TechniqueTree.PASSIVE_3_CONTROL_PERCENT / 100;
		}
		if (d.sorcererClass == BARRIER) {
			t = t * BARRIER_CONTROL_PERCENT / 100;
		}
		return t;
	}

	/** Duração de uma prisão (enraizar): controle + Selador. */
	public static int rootTicks(SorcererData d, int base) {
		int t = controlTicks(d, base);
		if (d.sorcererClass == BARRIER && d.specialization == 1) {
			t = t * SEALER_ROOT_PERCENT / 100;
		}
		return t;
	}

	/** Silêncio: controle + bônus do clã Inumaki. */
	public static int silenceTicks(SorcererData d, int base) {
		return controlTicks(d, base) + (clanOf(d) == INUMAKI ? INUMAKI_SILENCE_BONUS : 0);
	}

	/** Dano em área (Desastre Natural ×1,10 + classe). */
	public static float areaMultiplier(SorcererData d) {
		return (curseType(d) == DISASTER ? DISASTER_AREA : 1f) * (1f + d.classBonus[ClassTree.AREA_DMG]);
	}

	/** Multiplicador de custo de EA por clã/origem (Gojo: −12%; Receptáculo do Sukuna: +5%). */
	public static float clanCostMultiplier(SorcererData d) {
		if (clanOf(d) == GOJO) {
			return GOJO_COST_SCALE;
		}
		return isSukunaVessel(d) ? SUKUNA_COST_SCALE : 1f;
	}

	/** Multiplicador de cura/regeneração por clã (Kamo: +12%). */
	public static float clanHealMultiplier(SorcererData d) {
		return clanOf(d) == KAMO ? KAMO_HEAL_MULT : 1f;
	}

	/** Multiplicador de estamina na esquiva por clã (Zenin: −15%). */
	public static float clanDodgeStaminaMultiplier(SorcererData d) {
		return clanOf(d) == ZENIN ? ZENIN_DODGE_STAMINA : 1f;
	}

	/** Alcance das técnicas (Atirador +20%). */
	public static float rangeMultiplier(SorcererData d) {
		return (d.sorcererClass == MARKSMAN ? MARKSMAN_RANGE : 1f) * (1f + d.classBonus[ClassTree.RANGE]);
	}

	/** Dreno do reforço por classe (Combate drena 25% menos). */
	public static int reinforceDrain(SorcererData d, int drainBp) {
		if (freeReinforce(d)) {
			return 0;
		}
		int bp = d.sorcererClass == COMBAT ? drainBp * COMBAT_REINFORCE_DRAIN_PERCENT / 100 : drainBp;
		float cut = d.classBonus[ClassTree.REINFORCE_DRAIN];
		return cut > 0f ? Math.round(bp * (1f - Math.min(0.9f, cut))) : bp;
	}

	/** Bônus na janela do Impacto Ressonante (Combate). */
	public static int impactWindowBonus(SorcererData d) {
		return (d.sorcererClass == COMBAT ? COMBAT_IMPACT_BONUS : 0) + Math.round(d.classBonus[ClassTree.IMPACT_WINDOW]);
	}

	/** Limite de invocações ativas. */
	public static int summonSlots(SorcererData d) {
		if (d.sorcererClass != SUMMONER) {
			return 0;
		}
		int slots = d.specialization == 2 ? LEGION_SLOTS : SUMMON_SLOTS;
		slots += Math.round(d.classBonus[ClassTree.SUMMON_SLOTS]);
		return d.race == AWAKENED_CURSE ? slots + 1 : slots;
	}

	/** Multiplicador do Pulso: Atirador +25% e a árvore de classe. */
	public static float pulseMultiplier(SorcererData d) {
		return (d.sorcererClass == MARKSMAN ? MARKSMAN_PULSE : 1f) * (1f + d.classBonus[ClassTree.PULSE_DMG]);
	}

	/** Bônus de Lâmina Única para um total de abates com a ferramenta. */
	public static float singleBladeBonus(int kills) {
		return Math.min(SINGLE_BLADE_MAX_PERCENT, kills / SINGLE_BLADE_KILLS_PER_PERCENT) / 100f;
	}

	/** Pode escolher especialização agora? */
	public static boolean canChooseSpec(SorcererData d) {
		return d.sorcererClass != CLASS_NONE && d.specialization == SPEC_NONE && d.level >= SPEC_MIN_LEVEL;
	}

	/** Pode escolher classe agora? */
	public static boolean canChooseClass(SorcererData d) {
		return d.sorcererClass == CLASS_NONE && d.level >= CLASS_MIN_LEVEL && d.hasFlag(StoryFlags.ORIGIN_CHOSEN);
	}

	/**
	 * Criação do personagem: valida e aplica raça, clã e técnica inata. Permanente: só funciona uma vez
	 * (o comando de operador desfaz). {@code roll}/{@code pick} sorteiam a inata de quem não tem clã.
	 * @return false se a escolha for inválida ou já tiver sido feita
	 */
	public static boolean createOrigin(SorcererData d, int race, int clan, float roll, float pick) {
		return createOrigin(d, race, clan, roll, pick, 1f);
	}

	/**
	 * Criação com o terceiro sorteio: {@code humanity} em [0, 1) abaixo de {@link #HUMANITY_CHANCE} faz da
	 * maldição sem origem uma Maldição da Humanidade. Para a Maldição Desperta, {@code clan} é a origem.
	 */
	public static boolean createOrigin(SorcererData d, int race, int clan, float roll, float pick, float humanity) {
		if (d.hasFlag(StoryFlags.ORIGIN_CHOSEN) || !validRace(race)) {
			return false;
		}
		if (!canHaveClan(race) && race != AWAKENED_CURSE && race != VESSEL) {
			clan = CLAN_NONE;
		}
		if (!validOrigin(race, clan)) {
			return false;
		}
		d.race = (byte) race;
		d.clan = (byte) clan;
		if (!usesEnergy(race)) {
			d.innate = INNATE_NONE;
		} else if (race == AWAKENED_CURSE) {
			d.innate = rollInnate(roll, pick, INNATE_NONE, poolOf(race, clan));
		} else if (race == VESSEL) {
			d.innate = clan == VESSEL_SUKUNA ? SHRINE : rollInnate(roll, pick, INNATE_NONE, POOL_HUMAN);
		} else if (clan != CLAN_NONE) {
			d.innate = clanInnate(clan);
		} else {
			d.innate = rollInnate(roll, pick, INNATE_NONE, POOL_HUMAN);
		}
		int[] start = RACE_START[race];
		int[] clanStart = originStart(race, clan);
		for (int i = 0; i < Attr.COUNT; i++) {
			d.attributes[i] += start[i] + clanStart[i];
		}
		if (clan == CLAN_NONE && (canHaveClan(race) || race == AWAKENED_CURSE || race == VESSEL)) {
			d.unspentPoints += CLANLESS_BONUS_POINTS;
		}
		if (race == HUMAN) {
			d.unspentPoints += humanBonusPoints(d.level);
		}
		// Uma classe escolhida antes (debug) que a raça não permite volta a ficar em aberto.
		if (d.sorcererClass != CLASS_NONE && !classAllowed(race, d.sorcererClass)) {
			d.sorcererClass = CLASS_NONE;
			d.specialization = SPEC_NONE;
		}
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		// Maldições já nascem com a energia amaldiçoada (os feiticeiros esperam a história).
		if (race == AWAKENED_CURSE) {
			d.setFlag(StoryFlags.CE_UNLOCKED, true);
		}
		java.util.Arrays.fill(d.techniqueTreeMasks, (short) 1);
		d.techniqueTreeMask = 1;
		Techniques.replaceInnateSlots(d, INNATE_NONE);
		d.techDirty = true;
		if (race == AWAKENED_CURSE) {
			// Já nasce com a reserva cheia (a energia está desbloqueada desde o começo).
			EnergyLogic.recomputeDerived(d);
			d.energy = d.maxEnergy;
		}
		d.markAttributesDirty();
		return true;
	}

	/** Escolha da classe (nível 10). */
	public static boolean chooseClass(SorcererData d, int cls) {
		if (!canChooseClass(d) || !classAllowed(d.race, cls)) {
			return false;
		}
		d.sorcererClass = (byte) cls;
		d.specialization = SPEC_NONE;
		d.classLevel = d.level;
		ClassTree.reset(d);
		d.markAttributesDirty();
		d.techDirty = true;
		return true;
	}

	/** Escolha da especialização (nível 40). */
	public static boolean chooseSpec(SorcererData d, int spec) {
		if (!canChooseSpec(d) || spec < 1 || spec > 2) {
			return false;
		}
		d.specialization = (byte) spec;
		d.markAttributesDirty();
		return true;
	}

	/** Dado do Destino: novo sorteio da inata para sem clã, Receptáculo Especial e maldições (recusa Sukuna). */
	public static boolean reroll(SorcererData d, float roll, float pick) {
		boolean curse = d.race == AWAKENED_CURSE;
		boolean specialVessel = d.race == VESSEL && d.clan == VESSEL_SPECIAL_CURSE;
		boolean clanlessHuman = d.race == HUMAN && d.clan == CLAN_NONE;
		if ((!curse && !specialVessel && !clanlessHuman) || !usesEnergy(d.race)
				|| !d.hasFlag(StoryFlags.ORIGIN_CHOSEN) || isHumanityCurse(d)) {
			return false;
		}
		byte before = d.innate;
		if (hasInnate(before)) {
			d.techniqueTreeMasks[before] = (short) (d.techniqueTreeMask | 1);
		}
		d.innate = rollInnate(roll, pick, before, poolOf(d.race, d.clan));
		d.techniqueTreeMask = hasInnate(d.innate) ? ((d.techniqueTreeMasks[d.innate] & 0xFFFF) | 1) : 1;
		Techniques.replaceInnateSlots(d, before);
		d.techDirty = true;
		d.markSheetDirty();
		return true;
	}

	/** Desfaz a criação (comando de operador; no futuro, item de endgame). */
	public static void resetOrigin(SorcererData d) {
		byte before = d.innate;
		if (d.hasFlag(StoryFlags.ORIGIN_CHOSEN) && validRace(d.race)) {
			int[] start = RACE_START[d.race];
			int[] clanStart = originStart(d.race, d.clan);
			for (int i = 0; i < Attr.COUNT; i++) {
				d.attributes[i] = Math.max(0, d.attributes[i] - start[i] - clanStart[i]);
			}
		}
		d.race = HUMAN;
		d.clan = CLAN_NONE;
		d.innate = INNATE_NONE;
		d.sorcererClass = CLASS_NONE;
		d.specialization = SPEC_NONE;
		d.classLevel = 0;
		ClassTree.reset(d);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, false);
		java.util.Arrays.fill(d.techniqueTreeMasks, (short) 1);
		d.techniqueTreeMask = 1;
		Techniques.replaceInnateSlots(d, before);
		d.techDirty = true;
		d.markAttributesDirty();
	}

	/**
	 * Selo do Renascimento (admin): desfaz raça, clã, inata, classe, especialização e árvore, zera os
	 * atributos (pontos voltam ao padrão do nível, mais os comprados com TP) e as maestrias. O nível,
	 * o XP, o grau e a história ficam. Depois disso o jogador cria o personagem de novo.
	 */
	public static void rebirth(SorcererData d) {
		resetOrigin(d);
		for (int i = 0; i < Attr.COUNT; i++) {
			d.attributes[i] = 0;
		}
		d.unspentPoints = Progression.defaultPoints(d.level, d.grade) + d.purchasedPoints + Quests.storyPointsEarned(d);
		for (int i = 0; i < Techniques.COUNT; i++) {
			d.masteryXp[i] = 0;
		}
		d.techDirty = true;
		d.markAttributesDirty();
	}

	/** Verdadeiro se o id corresponde a uma técnica inata válida (0..INNATE_COUNT-1). */
	public static boolean hasInnate(int innate) {
		return innate >= 0 && innate < INNATE_COUNT;
	}

	/**
	 * Pergaminho das Técnicas (admin): troca a técnica inata para outra família sem refazer a origem.
	 * A maestria fica guardada por família, então voltar a uma técnica devolve o progresso dela.
	 */
	public static boolean setInnate(SorcererData d, int innate) {
		if (innate < 0 || innate >= INNATE_COUNT || !d.hasFlag(StoryFlags.ORIGIN_CHOSEN) || !usesEnergy(d.race)) {
			return false;
		}
		byte before = d.innate;
		if (hasInnate(before)) {
			d.techniqueTreeMasks[before] = (short) (d.techniqueTreeMask | 1);
		}
		d.innate = (byte) innate;
		d.techniqueTreeMask = (d.techniqueTreeMasks[innate] & 0xFFFF) | 1;
		Techniques.replaceInnateSlots(d, before);
		d.techDirty = true;
		d.markAttributesDirty();
		return true;
	}
}
