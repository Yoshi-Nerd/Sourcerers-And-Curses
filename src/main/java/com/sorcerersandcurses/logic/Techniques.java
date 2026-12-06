package com.sorcerersandcurses.logic;

/**
 * Técnicas da Fase 2: fundamentos (reforço, Pulso, esquiva) e Punho Divergente, com maestria I a V
 * e o Impacto Ressonante.
 *
 * Tabela estática indexada pelo id numérico da técnica; estado por jogador em arrays do SorcererData.
 * Sem alocação e sem dependência do Minecraft (testável com JUnit puro).
 */
public final class Techniques {
	public static final int REINFORCE = 0;
	public static final int PULSE = 1;
	public static final int DODGE = 2;
	public static final int DIVERGENT_FIST = 3;
	/**
	 * Técnicas inatas: 13 famílias × 5 habilidades (3 base + extensão de maestria IV + extensão de
	 * maestria V com Grau 2). O id é INNATE_BASE + família × 5 + habilidade. A maestria é da família:
	 * fica guardada no id da primeira habilidade.
	 */
	public static final int INNATE_BASE = 4;
	public static final int ABILITIES_PER_INNATE = 5;
	public static final int BASE_ABILITIES = 3;
	/** Fundamentos (Reforço, Pulso, Esquiva, Punho Divergente): índices 0 a 3. */
	public static final int FUNDAMENTAL_COUNT = 4;
	/** Fim exclusivo das técnicas inatas (79). */
	public static final int INNATE_END = INNATE_BASE + Origins.INNATE_COUNT * ABILITIES_PER_INNATE;
	/** Habilidades de Topo (Fase 6 + 10): Barreira Simples nos slots; Reversa e Domínio em teclas dedicadas. */
	public static final int SIMPLE_DOMAIN = INNATE_END;
	public static final int REVERSE_TECHNIQUE = INNATE_END + 1;
	public static final int DOMAIN_EXPANSION = INNATE_END + 2;
	/** Habilidades ativas desbloqueadas pelas Árvores de Habilidade (Auras, Foco e Controle). */
	public static final int SKILL_ART_BASE = INNATE_END + 3;
	public static final int AURA_SLAM = SKILL_ART_BASE;
	public static final int CRIMSON_RUSH = SKILL_ART_BASE + 1;
	public static final int SIPHON_STRIKE = SKILL_ART_BASE + 2;
	public static final int PHANTOM_STEP = SKILL_ART_BASE + 3;
	public static final int KEEN_BARRAGE = SKILL_ART_BASE + 4;
	public static final int FOCUSED_COUNTER = SKILL_ART_BASE + 5;
	public static final int SENSE_WAVE = SKILL_ART_BASE + 6;
	public static final int SKILL_ART_COUNT = 7;
	public static final int COUNT = SKILL_ART_BASE + SKILL_ART_COUNT;
	/** Slot vazio. */
	public static final byte NONE = -1;
	public static final int SLOT_COUNT = 4;

	/** Chaves usadas em comandos e arquivos de idioma. Nunca reordene: o índice é o formato salvo. */
	public static final String[] KEYS = {"reinforce", "pulse", "dodge", "divergent_fist",
			// Fios Cinzentos (Shiraito)
			"thread_bind", "thread_trap", "thread_pull", "thread_share", "thread_cocoon",
			// Chama Votiva (Hibana)
			"votive_candle", "flame_circle", "votive_breath", "procession", "pyre",
			// Sementes de Ferro (Kurogane)
			"iron_seed", "iron_bloom", "iron_fist", "iron_thorns", "iron_forest",
			// Sino Fúnebre (Narukami)
			"funeral_toll", "echo", "dirge", "double_toll", "judgment_bell",
			// Espelho Partido (sem clã, rara)
			"mirror_reflect", "mirror_clone", "mirror_counter", "mirror_shatter", "mirror_gallery",
			// Maré de Cinzas (sem clã, rara)
			"ash_step", "ash_cloud", "ash_blades", "ash_wave", "ash_storm",
			// Vento Uivante (origem Tufão)
			"gale_burst", "updraft", "wind_blade", "vortex", "storm_eye",
			// Trovão Carmesim (origem Trovão)
			"spark", "chain_arc", "flash_step", "lightning_rod", "thunderhead",
			// Geada Perpétua (origem Geada)
			"ice_shard", "frost_armor", "frozen_ground", "frost_shatter", "glacial_age",
			// Pedra Ancestral (origem Terremoto)
			"stone_pillar", "quake", "stone_skin", "fissure", "mountain_fall",
			// Raízes Famintas (origem Floresta)
			"sap_drain", "thorn_field", "leaf_cocoon", "strangle", "ancestral_tree",
			// Forma Mutável (Maldição da Humanidade)
			"blade_arm", "deforming_touch", "flesh_copy", "absorbing_body", "soul_burst",
			// Troca (sem clã, rara)
			"swap", "swap_stone", "cross_swap", "feint", "exchange_wheel",
			// Miasma Venenoso (maldição de Doença)
			"toxic_spit", "miasma_cloud", "acid_blood", "venom_burst", "putrid_swamp",
			// Febre Contagiosa (maldição de Doença)
			"fever_touch", "contagion", "delirium", "rot", "epidemic",
			// Habilidades de Topo (Fase 6 + 10)
			"simple_domain", "reverse_technique", "domain_expansion",
			// Habilidades ativas das Árvores (Auras, Foco, Controle)
			"aura_slam", "crimson_rush", "siphon_strike", "phantom_step", "keen_barrage", "focused_counter", "sense_wave"};

	/** Fundamentos: todos sabem desde o nível 1. */
	public static final int FUNDAMENTALS = (1 << REINFORCE) | (1 << PULSE) | (1 << DODGE);

	/** Custo base em centésimos de EA (antes do Controle e da maestria). */
	private static final int[] BASE_COST = {0, 800, 0, 1500,
			1200, 1800, 1500, 2000, 4000,
			1200, 2000, 1500, 2500, 4000,
			1000, 1500, 2000, 2500, 4000,
			1500, 1200, 2000, 2500, 4000,
			1200, 1800, 1500, 2500, 4000,
			1200, 2000, 1500, 2500, 4000,
			1200, 1000, 1500, 2500, 4000,
			1000, 1800, 1200, 2200, 4000,
			1000, 1800, 2000, 2500, 4000,
			1400, 1800, 1800, 2500, 4000,
			1200, 2000, 1800, 2500, 4000,
			500, 1200, 2500, 2000, 4000,
			800, 600, 1500, 1500, 4000,
			1000, 1800, 1500, 2500, 4000,
			1000, 1500, 1500, 2200, 4000,
			// Barreira Simples (20 EA), Técnica Reversa (custo dinâmico por cura), Domínio (50 EA)
			2000, 1000, 5000,
			// Ativas das Árvores: Impacto Sísmico, Avanço Rompedor, Punho Vampírico, Passo Fantasma, Rajada, Contra-Golpe, Varredura
			1200, 1400, 1800, 1000, 1400, 1200, 1000};
	/** Recarga base em ticks. */
	private static final int[] BASE_COOLDOWN = {0, 12, 30, 100,
			60, 160, 120, 400, 600,
			40, 200, 100, 360, 600,
			40, 120, 300, 400, 600,
			120, 80, 300, 360, 600,
			160, 240, 120, 300, 600,
			80, 240, 100, 300, 600,
			100, 120, 80, 360, 600,
			50, 160, 100, 300, 600,
			50, 300, 240, 300, 600,
			120, 200, 400, 300, 600,
			80, 260, 400, 240, 600,
			20, 80, 400, 300, 600,
			40, 30, 160, 300, 600,
			40, 200, 320, 300, 600,
			60, 160, 240, 280, 600,
			// Barreira Simples (12 s), Técnica Reversa (sem recarga fixa), Domínio (5 min = 6000 ticks)
			240, 10, 6000,
			// Ativas das Árvores: 6 s, 7 s, 9 s, 5 s, 6 s, 8 s, 8 s
			120, 140, 180, 100, 120, 160, 160};
	/** XP de maestria por acerto útil (alvo hostil). */
	private static final int[] XP_PER_HIT = {1, 5, 10, 12,
			8, 8, 8, 10, 12,
			6, 4, 8, 6, 12,
			6, 10, 4, 6, 12,
			8, 8, 3, 10, 12,
			10, 10, 12, 10, 12,
			8, 4, 8, 8, 4,
			8, 6, 8, 6, 10,
			8, 8, 8, 10, 6,
			8, 8, 4, 10, 12,
			8, 8, 6, 10, 12,
			8, 4, 6, 10, 6,
			3, 8, 6, 10, 12,
			10, 8, 10, 10, 12,
			6, 4, 6, 10, 6,
			8, 8, 8, 10, 12,
			// Maestria das habilidades de topo (ganha ao usar com sucesso)
			20, 10, 40,
			// Maestria das ativas das Árvores
			10, 10, 12, 8, 10, 14, 8};
	/** Técnicas de controle (prender, silenciar, cegar): Barreirista paga 30% menos. */
	private static final boolean[] CONTROL = new boolean[COUNT];

	static {
		for (String key : new String[] {"thread_bind", "thread_trap", "thread_cocoon", "funeral_toll", "echo",
				"double_toll", "judgment_bell", "ash_cloud", "gale_burst", "vortex", "spark", "frozen_ground", "glacial_age",
				"quake", "fissure", "strangle", "cross_swap", "delirium", "simple_domain"}) {
			for (int i = 0; i < KEYS.length; i++) {
				if (KEYS[i].equals(key)) {
					CONTROL[i] = true;
				}
			}
		}
		if (KEYS.length != COUNT || BASE_COST.length != COUNT || BASE_COOLDOWN.length != COUNT || XP_PER_HIT.length != COUNT) {
			throw new IllegalStateException("Tabela de técnicas inconsistente");
		}
	}

	public static final int MAX_MASTERY = 5;
	/** XP acumulado para chegar a cada nível de maestria (I a V). */
	private static final int[] MASTERY_XP = {0, 100, 300, 700, 1500};
	public static final String[] ROMAN = {"I", "II", "III", "IV", "V"};

	// ---------- Pulso ----------
	public static final double PULSE_SPEED = 2.0; // blocos por tick
	public static final int PULSE_LIFETIME = 8; // ticks: alcance de ~16 blocos
	public static final float PULSE_BASE_DAMAGE = TechniqueDamage.PULSE_BASE;

	// ---------- Esquiva ----------
	public static final int DODGE_IFRAMES = 4;

	// ---------- Punho Divergente ----------
	public static final int FIST_PRIME_TICKS = 60; // o próximo golpe em até 3 s
	public static final int FIST_DELAY_TICKS = 6; // a energia chega depois do punho
	public static final float FIST_RATIO = 0.8f; // segundo impacto = 80% do dano de ataque

	// ---------- Impacto Ressonante ----------
	public static final float IMPACT_MULTIPLIER = 2.5f;
	public static final int IMPACT_REFUND_PERCENT = 10;
	public static final int IMPACT_BASE_WINDOW = 3;
	public static final int IMPACT_MAX_WINDOW = 6;
	public static final int IMPACT_STREAK_FOR_FOCUS = 3;
	public static final int IMPACT_MASTERY_XP = 10;
	/** Foco (3 Impactos seguidos): janela +2 ticks por 20 s. */
	public static final int FOCUS_TICKS = 400;
	public static final int FOCUS_WINDOW_BONUS = 2;

	/** Crítico de Percepção em golpes corpo a corpo. */
	public static final float PER_CRIT_MULTIPLIER = 1.5f;

	// ---------- Investida (esquiva para frente + golpe) ----------
	/** Janela, em ticks, depois de uma esquiva para frente, para o golpe de investida. */
	public static final int DASH_STRIKE_WINDOW = 10;
	/** Golpe de investida: ×1,75. Com Impacto ou crítico, soma +0,75 ao multiplicador deles. */
	public static final float DASH_STRIKE_MULTIPLIER = 1.75f;
	public static final float DASH_STRIKE_BONUS = DASH_STRIKE_MULTIPLIER - 1f;
	public static final int DASH_STRIKE_MASTERY_XP = 6;

	// ---------- Bloqueio (braços cruzados) ----------
	/** Redução = 30% + 0,6% por ponto efetivo de RES, com teto de 75%. Nunca bloqueia 100%. */
	public static final float BLOCK_BASE = 0.30f;
	public static final float BLOCK_PER_RES = 0.006f;
	public static final float BLOCK_CAP = 0.75f;
	/** Custo em centésimos de EA por golpe bloqueado (só com a EA desperta). Sem EA, bloqueia metade. */
	public static final int BLOCK_HIT_COST = 300;
	/** Bloqueando: velocidade −60%. */
	public static final double BLOCK_SLOW = -0.6;
	/** Golpes de frente: até ~80° para cada lado do olhar (cos 80° ≈ 0,17). */
	public static final double BLOCK_FRONT_DOT = 0.17;

	// ---------- Aparada ----------
	/** Golpe corpo a corpo até 4 ticks depois de começar a bloquear = aparada. */
	public static final int PARRY_WINDOW = 4;
	/** Re-apertar o bloqueio antes de 10 ticks não arma a aparada (sem spam). */
	public static final int PARRY_REARM_TICKS = 10;
	/** Atacante perde a guarda: lento e sem atacar por 1,5 s. */
	public static final int STAGGER_TICKS = 30;
	/** O próximo golpe do jogador nesse alvo, em até 2 s, causa ×1,5. */
	public static final int PARRY_PUNISH_TICKS = 40;
	public static final float PARRY_PUNISH_MULTIPLIER = 1.5f;

	// ---------- Ataque forte ----------
	/** Preparação de 10 ticks (0,5 s) antes de bater; ×1,8 do dano de ataque; recarga de 10 ticks depois. */
	public static final int HEAVY_WINDUP = 10;
	public static final float HEAVY_MULTIPLIER = 1.8f;
	public static final int HEAVY_COOLDOWN = 10;
	public static final double HEAVY_SLOW = -0.4;
	/** Alcance do ataque forte, além do alcance normal de ataque. */
	public static final double HEAVY_EXTRA_REACH = 0.5;

	// ---------- Ressonância ----------
	/** Hit-stop: o alvo do Impacto Ressonante congela por 4 ticks. */
	public static final int IMPACT_HITSTOP_TICKS = 4;

	/** Pode aparar agora? Só nos primeiros ticks de um bloqueio armado (ampliado por Auras → Bastião). */
	public static boolean canParry(SorcererData d, long now) {
		return d.blocking && d.parryArmed && now - d.blockStartTick <= PARRY_WINDOW + (int) d.skillBonus[SkillTree.PARRY_WINDOW];
	}

	/** Começou a bloquear: arma a aparada se o último bloqueio terminou há tempo suficiente. */
	public static void onBlockStart(SorcererData d, long now) {
		d.blockStartTick = now;
		d.parryArmed = now - d.lastBlockEndTick >= PARRY_REARM_TICKS;
	}

	public static void onBlockEnd(SorcererData d, long now) {
		d.lastBlockEndTick = now;
		d.parryArmed = false;
	}

	/** Aparada feita: o próximo golpe no atacante é punição. A aparada é uma por bloqueio. */
	public static void onParry(SorcererData d, int attackerId, long now) {
		d.parryArmed = false;
		d.parryTargetId = attackerId;
		d.parryPunishUntil = now + PARRY_PUNISH_TICKS;
	}

	/** Golpe no alvo que perdeu a guarda: consome a punição. */
	public static boolean consumeParryPunish(SorcererData d, int targetId, long now) {
		if (d.parryTargetId != targetId || now >= d.parryPunishUntil) {
			return false;
		}
		d.parryTargetId = -1;
		return true;
	}

	private Techniques() {}

	/** Id de uma chave (testes, comandos); -1 se não existir. Não use em tick. */
	public static int byKey(String key) {
		for (int i = 0; i < KEYS.length; i++) {
			if (KEYS[i].equals(key)) {
				return i;
			}
		}
		return -1;
	}

	public static int bit(int tech) {
		return 1 << tech;
	}

	public static boolean valid(int tech) {
		return tech >= 0 && tech < COUNT;
	}

	public static boolean knows(SorcererData d, int tech) {
		if (!valid(tech)) {
			return false;
		}
		if (tech < INNATE_BASE) {
			if (tech == DIVERGENT_FIST) {
				return (d.knownTechniques & bit(tech)) != 0 || SkillTree.hasActiveTech(d, tech);
			}
			return (d.knownTechniques & bit(tech)) != 0;
		}
		if (tech == SIMPLE_DOMAIN) {
			return SkillTree.hasSimpleDomain(d);
		}
		if (tech == REVERSE_TECHNIQUE) {
			return SkillTree.hasReverseTechnique(d);
		}
		if (tech == DOMAIN_EXPANSION) {
			return SkillTree.hasDomainExpansion(d);
		}
		if (isSkillArt(tech)) {
			return SkillTree.hasActiveTech(d, tech);
		}
		return innateUnlocked(d.innate, d.grade, d.masteryXp[masteryRoot(tech)], tech);
	}

	/** Habilidades de Topo (Barreira Simples, Técnica Reversa, Expansão de Domínio). */
	public static boolean isApexArt(int tech) {
		return tech >= INNATE_END && tech < SKILL_ART_BASE;
	}

	/** Habilidades ativas desbloqueadas pelas Árvores de Habilidade (equipáveis nos slots Z X C V). */
	public static boolean isSkillArt(int tech) {
		return tech >= SKILL_ART_BASE && tech < COUNT;
	}

	/** Habilidades físicas/sensoriais que Corpo Restringido pode usar pagando Estamina em vez de EA. */
	public static boolean isPhysicalSkillArt(int tech) {
		return tech == AURA_SLAM || tech == CRIMSON_RUSH || tech == PHANTOM_STEP
				|| tech == KEEN_BARRAGE || tech == FOCUSED_COUNTER || tech == SENSE_WAVE;
	}

	/** Custo em centésimos de estamina para Corpo Restringido usar uma habilidade física da árvore. */
	public static int physicalStaminaCost(int tech) {
		return switch (tech) {
			case AURA_SLAM -> 2500;
			case CRIMSON_RUSH -> 3000;
			case PHANTOM_STEP -> 2200;
			case KEEN_BARRAGE -> 2800;
			case FOCUSED_COUNTER -> 2400;
			case SENSE_WAVE -> 2000;
			default -> 0;
		};
	}

	// ---------- Técnicas inatas ----------

	public static boolean isInnate(int tech) {
		return tech >= INNATE_BASE && tech < INNATE_END;
	}

	/** Família (técnica inata) de um id, ou -1 para fundamentos e aprendidas. */
	public static int family(int tech) {
		return isInnate(tech) ? (tech - INNATE_BASE) / ABILITIES_PER_INNATE : -1;
	}

	/** Habilidade dentro da família: 0 a 2 base, 3 extensão IV, 4 extensão V. */
	public static int abilityIndex(int tech) {
		return isInnate(tech) ? (tech - INNATE_BASE) % ABILITIES_PER_INNATE : -1;
	}

	public static int innateTech(int innate, int ability) {
		return INNATE_BASE + innate * ABILITIES_PER_INNATE + ability;
	}

	/** Onde fica a maestria: a família inteira divide a da primeira habilidade. */
	public static int masteryRoot(int tech) {
		return isInnate(tech) ? INNATE_BASE + family(tech) * ABILITIES_PER_INNATE : tech;
	}

	public static boolean isControl(int tech) {
		return valid(tech) && CONTROL[tech];
	}

	/**
	 * Descoberta progressiva pela maestria geral da técnica (a da família): habilidade 1 no nível I,
	 * 2 no II, 3 no III, extensão no IV e extensão final no V com Grau 2 ou mais.
	 * Mesma regra no cliente e no servidor.
	 */
	public static boolean innateUnlocked(int innate, int grade, int rootMasteryXp, int tech) {
		if (!isInnate(tech) || family(tech) != innate) {
			return false;
		}
		return masteryLevel(rootMasteryXp) >= unlockLevel(abilityIndex(tech))
				&& (abilityIndex(tech) < ABILITIES_PER_INNATE - 1 || grade >= Grade.GRADE_2);
	}

	/** Nível de maestria geral em que a habilidade {@code ability} (0 a 4) é descoberta. */
	public static int unlockLevel(int ability) {
		return ability + 1;
	}

	/**
	 * Troca de técnica inata (criação, Dado do Destino, reset): tira dos slots as habilidades da antiga
	 * e põe as já descobertas da nova nos slots vazios, em ordem.
	 */
	public static void replaceInnateSlots(SorcererData d, int oldInnate) {
		for (int s = 0; s < SLOT_COUNT; s++) {
			if (isInnate(d.slots[s]) && (family(d.slots[s]) == oldInnate || family(d.slots[s]) != d.innate)) {
				d.slots[s] = NONE;
			}
		}
		if (d.innate < 0 || d.innate >= Origins.INNATE_COUNT) {
			d.techDirty = true;
			return;
		}
		for (int a = 0; a < ABILITIES_PER_INNATE; a++) {
			int tech = innateTech(d.innate, a);
			if (!knows(d, tech)) {
				continue;
			}
			boolean slotted = false;
			for (int s = 0; s < SLOT_COUNT; s++) {
				slotted |= d.slots[s] == tech;
			}
			for (int s = 0; s < SLOT_COUNT && !slotted; s++) {
				if (d.slots[s] == NONE) {
					d.slots[s] = (byte) tech;
					slotted = true;
				}
			}
		}
		d.techDirty = true;
	}

	/** Montagem dos slots: só técnicas conhecidas; a mesma técnica não fica em dois slots. */
	public static boolean setSlot(SorcererData d, int slot, int tech) {
		if (slot < 0 || slot >= SLOT_COUNT) {
			return false;
		}
		if (tech == NONE) {
			d.slots[slot] = NONE;
			d.techDirty = true;
			return true;
		}
		// Reforço, esquiva, Técnica Reversa (H) e Expansão de Domínio (B) têm teclas próprias.
		if (!knows(d, tech) || tech == REINFORCE || tech == DODGE || tech == REVERSE_TECHNIQUE || tech == DOMAIN_EXPANSION) {
			return false;
		}
		for (int s = 0; s < SLOT_COUNT; s++) {
			if (d.slots[s] == tech) {
				d.slots[s] = d.slots[slot];
			}
		}
		d.slots[slot] = (byte) tech;
		d.techDirty = true;
		return true;
	}

	public static int baseCost(int tech) {
		return BASE_COST[tech];
	}

	// ---------- Maestria ----------

	/** Nível de maestria (1 a 5) para um total de XP. */
	public static int masteryLevel(int xp) {
		int level = 1;
		while (level < MAX_MASTERY && xp >= MASTERY_XP[level]) {
			level++;
		}
		return level;
	}

	public static int masteryLevel(SorcererData d, int tech) {
		return masteryLevel(d.masteryXp[masteryRoot(tech)]);
	}

	/** XP acumulado que o nível precisa (1 a 5). */
	public static int xpForLevel(int level) {
		return MASTERY_XP[Math.max(1, Math.min(MAX_MASTERY, level)) - 1];
	}

	/** Progresso de 0 a 1 dentro do nível atual (1 no nível V). */
	public static float masteryProgress(int xp) {
		int level = masteryLevel(xp);
		if (level >= MAX_MASTERY) {
			return 1f;
		}
		int from = MASTERY_XP[level - 1];
		return (xp - from) / (float) (MASTERY_XP[level] - from);
	}

	/** Potência: +5% por nível acima de I. */
	public static float potency(int level) {
		return 1f + 0.05f * (level - 1);
	}

	/** Maestria III: custo −10%. Aplicado depois da redução do Controle. */
	public static int cost(int tech, int costReductionBp, int level) {
		int c = (int) ((long) BASE_COST[tech] * (10000 - costReductionBp) / 10000);
		return level >= 3 ? c * 9 / 10 : c;
	}

	/** Custo com o desconto de classe (Barreirista: controle −30%). */
	public static int cost(int tech, int costReductionBp, int level, int sorcererClass) {
		int c = cost(tech, costReductionBp, level);
		return sorcererClass == Origins.BARRIER && isControl(tech) ? c * Origins.BARRIER_CONTROL_COST_PERCENT / 100 : c;
	}

	/** Custo final: base com descontos × escala de dano (TechniqueDamage.costScale) × Voto (Último Fôlego). */
	public static int cost(SorcererData d, int tech) {
		return Math.round(cost(tech, d.costReductionBp, masteryLevel(d, tech), d.sorcererClass)
				* TechniqueDamage.costScale(d, tech) * BindingVows.costMultiplier(d));
	}

	/** Maestria V: recarga −20%. */
	public static int cooldown(int tech, int level) {
		int c = BASE_COOLDOWN[tech];
		return level >= MAX_MASTERY ? c * 4 / 5 : c;
	}

	/** Recarga com a árvore de classe (−% de recarga). */
	public static int cooldown(SorcererData d, int tech) {
		int c = cooldown(tech, masteryLevel(d, tech));
		float cut = Math.min(0.5f, d.classBonus[ClassTree.COOLDOWN]);
		return cut > 0f ? Math.round(c * (1f - cut)) : c;
	}

	/** Reforço: +15% de dano no nível I, +2,5 pontos por nível (V = +25%). */
	public static float reinforceBonus(int level) {
		return 0.15f + 0.025f * (level - 1);
	}

	/**
	 * Reforço: pontos temporários somados a FOR, RES e AGI (cada um), antes do retorno decrescente.
	 * 2 no nível I, +1 por nível de maestria, +1 a cada 10 pontos efetivos de CTL.
	 */
	public static int reinforceAttrBonus(int level, float effectiveCtl) {
		return 2 + (level - 1) + (int) (effectiveCtl / 10f);
	}

	/** Atributos que o reforço aumenta. */
	public static boolean reinforcedAttr(int attr) {
		return attr == Attr.FOR || attr == Attr.RES || attr == Attr.AGI;
	}

	/** Fração do dano bloqueada com os braços cruzados (RES efetiva). */
	public static float blockReduction(float effectiveRes) {
		return Math.min(BLOCK_CAP, BLOCK_BASE + effectiveRes * BLOCK_PER_RES);
	}

	/** Reforço com maestria III drena 10% menos. */
	public static int reinforceDrainBp(int level) {
		return level >= 3 ? EnergyLogic.REINFORCE_DRAIN_BP * 9 / 10 : EnergyLogic.REINFORCE_DRAIN_BP;
	}

	/**
	 * Soma XP de maestria. Só acertos em alvos hostis chamam isto.
	 * @return o novo nível, se subiu; 0 se não subiu
	 */
	public static int addMasteryXp(SorcererData d, int tech, int amount) {
		tech = masteryRoot(tech);
		int before = masteryLevel(d.masteryXp[tech]);
		long xp = (long) d.masteryXp[tech] + amount;
		d.masteryXp[tech] = (int) Math.min(xp, Integer.MAX_VALUE);
		d.techDirty = true;
		int after = masteryLevel(d.masteryXp[tech]);
		return after > before ? after : 0;
	}

	public static int xpPerHit(int tech) {
		return XP_PER_HIT[tech];
	}

	public static void learn(SorcererData d, int tech, boolean known) {
		if (!valid(tech) || tech >= INNATE_BASE) {
			return; // inatas vêm da origem, não de aprendizado
		}
		int next = known ? d.knownTechniques | bit(tech) : d.knownTechniques & ~bit(tech);
		d.knownTechniques = next | FUNDAMENTALS;
		d.techDirty = true;
	}

	// ---------- Danos ----------

	/** Dano do Pulso: base + Controle e Reserva, vezes potência (maestria × Ímpeto). */
	public static float pulseDamage(SorcererData d, float potency) {
		return TechniqueDamage.pulse(d, potency);
	}

	// ---------- Esquiva ----------

	/** Velocidade inicial da esquiva (blocos/tick): cresce com AGI até +0,5. */
	public static double dodgeSpeed(float effectiveAgi) {
		return 1.0 + Math.min(0.5, effectiveAgi * 0.01);
	}

	// ---------- Impacto Ressonante ----------

	/** Janela em ticks após ligar o reforço: 3 + (CTL + PER) / 40, até 6; Foco soma 2; Árvore Foco soma bônus. */
	public static int impactWindow(SorcererData d, long now) {
		int w = IMPACT_BASE_WINDOW + (int) ((d.effective[Attr.CTL] + d.effective[Attr.PER]) / 40f);
		w = Math.min(IMPACT_MAX_WINDOW, w) + Origins.impactWindowBonus(d) + (int) d.skillBonus[SkillTree.IMPACT_WINDOW];
		if (now < d.focusUntil) {
			w += FOCUS_WINDOW_BONUS;
		}
		return w;
	}

	/** Reforço ligado: abre a janela. Se a janela anterior passou sem Impacto, a sequência zera. */
	public static void onReinforceActivated(SorcererData d, long now) {
		if (!d.impactUsed) {
			d.impactStreak = 0;
		}
		d.reinforceActivatedTick = now;
		d.impactUsed = false;
	}

	/**
	 * Golpe corpo a corpo acertado. Se cair na janela, é um Impacto Ressonante: marca o crítico
	 * de 2,5× para este tick, devolve 10% da EA máxima e conta para o Foco.
	 * @return true se foi Impacto
	 */
	public static boolean tryImpact(SorcererData d, long now) {
		if (!d.reinforcing || d.impactUsed || now - d.reinforceActivatedTick > impactWindow(d, now)) {
			return false;
		}
		d.impactUsed = true;
		d.pendingImpactTick = now;
		int refundPct = IMPACT_REFUND_PERCENT + (int) d.skillBonus[SkillTree.IMPACT_REFUND];
		d.energy = Math.min(d.maxEnergy, d.energy + d.maxEnergy * refundPct / 100);
		if (++d.impactStreak >= IMPACT_STREAK_FOR_FOCUS) {
			d.impactStreak = 0;
			d.focusUntil = now + FOCUS_TICKS + (int) d.skillBonus[SkillTree.FOCUS_DURATION];
		}
		return true;
	}

	/**
	 * A janela do Impacto passou sem acerto: zera a sequência e desliga o Foco.
	 * Chamado no passo periódico (a cada 5 ticks).
	 * @return true se o jogador estava em Foco e perdeu
	 */
	public static boolean expireImpactWindow(SorcererData d, long now) {
		if (d.impactUsed || now - d.reinforceActivatedTick <= impactWindow(d, now)) {
			return false;
		}
		d.impactUsed = true;
		d.impactStreak = 0;
		boolean hadFocus = now < d.focusUntil;
		d.focusUntil = 0;
		return hadFocus;
	}

	/** Esquiva para frente: abre a janela do golpe de investida. */
	public static void onForwardDodge(SorcererData d, long now) {
		d.dashStrikeUntil = now + DASH_STRIKE_WINDOW;
	}

	/** Golpe corpo a corpo dentro da janela da investida: marca o bônus para este tick. */
	public static boolean tryDashStrike(SorcererData d, long now) {
		if (now >= d.dashStrikeUntil) {
			return false;
		}
		d.dashStrikeUntil = 0;
		d.pendingDashTick = now;
		return true;
	}

	/** Consome o bônus da investida marcado por {@link #tryDashStrike}, se for deste tick. */
	public static boolean consumeDashStrike(SorcererData d, long now) {
		if (d.pendingDashTick != now) {
			return false;
		}
		d.pendingDashTick = -1;
		return true;
	}

	/** Consome o crítico marcado por {@link #tryImpact}, se for deste tick. */
	public static boolean consumeImpact(SorcererData d, long now) {
		if (d.pendingImpactTick != now) {
			return false;
		}
		d.pendingImpactTick = -1;
		return true;
	}
}
