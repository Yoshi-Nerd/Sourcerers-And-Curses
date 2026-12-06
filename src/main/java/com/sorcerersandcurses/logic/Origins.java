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
	public static final byte SHIRAITO = 1;
	public static final byte HIBANA = 2;
	public static final byte KUROGANE = 3;
	public static final byte NARUKAMI = 4;
	public static final int CLAN_COUNT = 5;
	public static final String[] CLAN_KEYS = {"none", "shiraito", "hibana", "kurogane", "narukami"};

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

	// ---------- Técnicas inatas (famílias) ----------
	public static final byte INNATE_NONE = -1;
	public static final byte GREY_THREADS = 0;
	public static final byte VOTIVE_FLAME = 1;
	public static final byte IRON_SEEDS = 2;
	public static final byte FUNERAL_BELL = 3;
	public static final byte BROKEN_MIRROR = 4;
	public static final byte ASH_TIDE = 5;
	// Feedback v3: famílias novas, sempre no fim (o id é o formato salvo).
	public static final byte HOWLING_WIND = 6;
	public static final byte CRIMSON_THUNDER = 7;
	public static final byte PERPETUAL_FROST = 8;
	public static final byte ANCIENT_STONE = 9;
	public static final byte HUNGRY_ROOTS = 10;
	/** Só a Maldição da Humanidade. */
	public static final byte MUTABLE_FORM = 11;
	/** Rara, só no sorteio de humanos feiticeiros (Humano e Receptáculo sem clã). */
	public static final byte EXCHANGE = 12;
	// Feedback v4: famílias de doença (só maldições do tipo Doença).
	public static final byte VENOM_MIASMA = 13;
	public static final byte CONTAGIOUS_FEVER = 14;
	public static final int INNATE_COUNT = 15;
	public static final String[] INNATE_KEYS = {"grey_threads", "votive_flame", "iron_seeds", "funeral_bell", "broken_mirror", "ash_tide",
			"howling_wind", "crimson_thunder", "perpetual_frost", "ancient_stone", "hungry_roots", "mutable_form", "exchange",
			"venom_miasma", "contagious_fever"};
	/** Técnica de cada clã (índice = clã). Sem clã = sorteio. */
	private static final byte[] CLAN_INNATE = {INNATE_NONE, GREY_THREADS, VOTIVE_FLAME, IRON_SEEDS, FUNERAL_BELL};
	/** Sorteio dos humanos: 0 = comum, 1 = rara, 2 = nunca (só pelo tipo de maldição ou pela Humanidade). */
	private static final byte[] ROLL = {0, 0, 0, 0, 1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2};
	/** Técnicas de elemento: pool das maldições de Desastre Natural. */
	private static final boolean[] ELEMENTAL = {false, true, false, false, false, false, true, true, true, true, true, false, false,
			false, false};
	/** Técnicas de doença: pool das maldições de Doença. */
	private static final boolean[] DISEASE = {false, false, false, false, false, false, false, false, false, false, false, false, false,
			true, true};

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
	/** Sem tipo: 5% de chance de nascer Maldição da Humanidade (Forma Mutável). */
	public static final float HUMANITY_CHANCE = 0.05f;
	/** Reforço das maldições: sem custo de EA, mas com 60% da força (a da Humanidade fica inteira). */
	public static final float CURSE_REINFORCE_STRENGTH = 0.6f;
	/** Tufão: +10% de velocidade. */
	public static final double TYPHOON_SPEED = 0.10;
	/** Trovão: 10% dos golpes chamam um raio pequeno (3 de dano). */
	public static final float THUNDER_CHANCE = 0.10f;
	public static final float THUNDER_DAMAGE = 3f;
	/** Vulcão: imune a fogo e lava nos primeiros 10 s de exposição. */
	public static final int VOLCANO_FIRE_TICKS = 200;
	/** Terremoto: −10% de dano tomado parado. */
	public static final float EARTHQUAKE_STILL = 0.90f;
	/** Floresta: cura por passo de 5 ticks sobre grama, folhas e plantas (1 de vida/s). */
	public static final float FOREST_HEAL_PER_STEP = 0.25f;
	/** Peste: golpes envenenam por 3 s. */
	public static final int PLAGUE_POISON_TICKS = 60;
	/** Geada: golpes deixam o alvo lento por 2 s. */
	public static final int FROST_SLOW_TICKS = 40;
	/** Pesos do sorteio: comuns 70%, raras 25%, únicas 5% (sem únicas ainda: o peso vai para as raras). */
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
			{0, 0, 0, 0, 0, 0}, // sem clã
			{0, 0, 1, 0, 3, 2}, // Shiraito: controle e percepção
			{0, 0, 0, 4, 2, 0}, // Hibana: reserva
			{3, 3, 0, 0, 0, 0}, // Kurogane: corpo
			{0, 1, 1, 0, 1, 3}, // Narukami: percepção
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
	/** Shiraito: +10% de duração em efeitos de controle. */
	public static final int SHIRAITO_CONTROL_PERCENT = 110;
	/** Hibana: dano em área ignora 15% de resistência (×1,15). */
	public static final float HIBANA_AREA = 1.15f;
	/** Kurogane: +10% de dano físico com o reforço ligado. */
	public static final float KUROGANE_REINFORCED = 1.10f;
	/** Narukami: silêncios duram +0,5 s; ouve maldições a 32 blocos. */
	public static final int NARUKAMI_SILENCE_BONUS = 10;
	public static final double NARUKAMI_HEARING = 32.0;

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

	/** Só humanos e receptáculos pertencem a um clã. */
	public static boolean canHaveClan(int race) {
		return race == HUMAN || race == VESSEL;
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

	/** Sai no sorteio de um pool? */
	public static boolean rollable(int innate, int pool) {
		if (innate < 0 || innate >= INNATE_COUNT) {
			return false;
		}
		return switch (pool) {
			case POOL_DISASTER -> ELEMENTAL[innate];
			case POOL_DISEASE -> DISEASE[innate];
			case POOL_CURSE -> ROLL[innate] != 2 && !ELEMENTAL[innate] && innate != EXCHANGE;
			default -> ROLL[innate] != 2;
		};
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
			d.innate = VENOM_MIASMA;
			Techniques.replaceInnateSlots(d, before);
			d.techDirty = true;
		} else if (d.clan == DISASTER && !isElemental(d.innate)) {
			byte before = d.innate;
			d.innate = HOWLING_WIND;
			Techniques.replaceInnateSlots(d, before);
			d.techDirty = true;
		}
	}

	/** Missões e capítulos da história: por enquanto só feiticeiros (as maldições terão questline própria). */
	public static boolean canDoStory(SorcererData d) {
		return !(d.race == AWAKENED_CURSE && d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
	}

	/** O campo {@code clan} vale para esta raça? (clã para humanos e receptáculos, origem para maldições) */
	public static boolean validOrigin(int race, int clan) {
		if (canHaveClan(race)) {
			return validClan(clan);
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
			case HOWLING_WIND -> TYPHOON;
			case CRIMSON_THUNDER -> THUNDER;
			case PERPETUAL_FROST -> FROST;
			case VOTIVE_FLAME -> VOLCANO;
			case ANCIENT_STONE -> EARTHQUAKE;
			case HUNGRY_ROOTS -> FOREST;
			default -> 0;
		};
	}

	public static boolean isCurse(SorcererData d) {
		return d.race == AWAKENED_CURSE && d.hasFlag(StoryFlags.ORIGIN_CHOSEN);
	}

	/** Maldição da Humanidade: Maldição Desperta com a Forma Mutável. */
	public static boolean isHumanityCurse(SorcererData d) {
		return d.race == AWAKENED_CURSE && d.innate == MUTABLE_FORM;
	}

	/** Pontos iniciais do clã ou do tipo de maldição. */
	public static int[] originStart(int race, int clan) {
		if (canHaveClan(race) && validClan(clan)) {
			return CLAN_START[clan];
		}
		if (race == AWAKENED_CURSE && validCurseType(clan)) {
			return CURSE_TYPE_START[clan];
		}
		return NO_START;
	}

	/** Chave de tradução do clã ou do tipo de maldição ("clan.sorcerers.x" / "curse_type.sorcerers.x"). */
	public static String originLangKey(int race, int clan) {
		return race == AWAKENED_CURSE ? "curse_type.sorcerers." + key(CURSE_TYPE_KEYS, clan) : "clan.sorcerers." + key(CLAN_KEYS, clan);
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
			if ((!tiered || ROLL[i] == tier) && rollable(i, pool) && i != exclude) {
				count++;
			}
		}
		if (count == 0) {
			return exclude >= 0 ? (byte) exclude : GREY_THREADS;
		}
		int target = Math.min(count - 1, (int) (pick * count));
		for (int i = 0; i < INNATE_COUNT; i++) {
			if ((!tiered || ROLL[i] == tier) && rollable(i, pool) && i != exclude && target-- == 0) {
				return (byte) i;
			}
		}
		return GREY_THREADS;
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

	/** Duração da Sobrecarga em ticks para a raça. */
	public static int overloadTicks(int race, int base) {
		return race == VESSEL ? base * VESSEL_OVERLOAD_PERCENT / 100 : base;
	}

	/** Duração de um controle (atordoar, silenciar, cegar) com clã e classe. */
	public static int controlTicks(SorcererData d, int base) {
		int t = d.classBonus[ClassTree.CONTROL_DUR] > 0f ? Math.round(base * (1f + d.classBonus[ClassTree.CONTROL_DUR])) : base;
		if (clanOf(d) == SHIRAITO) {
			t = t * SHIRAITO_CONTROL_PERCENT / 100;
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

	/** Silêncio: controle + bônus do Narukami. */
	public static int silenceTicks(SorcererData d, int base) {
		return controlTicks(d, base) + (clanOf(d) == NARUKAMI ? NARUKAMI_SILENCE_BONUS : 0);
	}

	/** Dano em área (Hibana ignora parte da resistência). */
	public static float areaMultiplier(SorcererData d) {
		return (clanOf(d) == HIBANA ? HIBANA_AREA : 1f) * (curseType(d) == DISASTER ? DISASTER_AREA : 1f)
				* (1f + d.classBonus[ClassTree.AREA_DMG]);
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
		if (!canHaveClan(race) && race != AWAKENED_CURSE) {
			clan = CLAN_NONE;
		}
		if (!validOrigin(race, clan)) {
			return false;
		}
		d.race = (byte) race;
		d.clan = (byte) clan;
		if (!usesEnergy(race)) {
			d.innate = INNATE_NONE;
		} else if (race == AWAKENED_CURSE && clan == CURSE_TYPE_NONE && humanity < HUMANITY_CHANCE) {
			d.innate = MUTABLE_FORM;
		} else if (race == AWAKENED_CURSE) {
			d.innate = rollInnate(roll, pick, INNATE_NONE, poolOf(race, clan));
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
		if (clan == CLAN_NONE && (canHaveClan(race) || race == AWAKENED_CURSE)) {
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

	/** Dado do Destino: novo sorteio da inata para quem não tem clã (maldições: dentro do pool do tipo). */
	public static boolean reroll(SorcererData d, float roll, float pick) {
		boolean curse = d.race == AWAKENED_CURSE;
		if ((d.clan != CLAN_NONE && !curse) || !usesEnergy(d.race) || !d.hasFlag(StoryFlags.ORIGIN_CHOSEN) || isHumanityCurse(d)) {
			return false;
		}
		byte before = d.innate;
		d.innate = rollInnate(roll, pick, before, poolOf(d.race, d.clan));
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
		d.innate = (byte) innate;
		Techniques.replaceInnateSlots(d, before);
		d.techDirty = true;
		d.markAttributesDirty();
		return true;
	}
}
