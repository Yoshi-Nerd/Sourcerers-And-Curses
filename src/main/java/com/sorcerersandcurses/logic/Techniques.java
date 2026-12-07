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
	 * Técnicas inatas: 11 famílias canônicas × 6 habilidades (e 3 passivas na árvore).
	 * O id é INNATE_BASE + família × 6 + habilidade.
	 */
	public static final int INNATE_BASE = 4;
	public static final int ABILITIES_PER_INNATE = 6;
	public static final int PASSIVES_PER_INNATE = 3;
	public static final int BASE_ABILITIES = 3;
	/** Fundamentos (Reforço, Pulso, Esquiva, Punho Divergente): índices 0 a 3. */
	public static final int FUNDAMENTAL_COUNT = 4;
	/** Fim exclusivo das técnicas inatas (70). */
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
	public static final short NONE = -1;
	public static final int SLOT_COUNT = 4;
	public static final int BAR_COUNT = 2;
	public static final int TOTAL_SLOTS = SLOT_COUNT * BAR_COUNT;

	/** Chaves usadas em comandos e arquivos de idioma (80 técnicas). */
	public static final String[] KEYS = {"reinforce", "pulse", "dodge", "divergent_fist",
			// 0: Fala Amaldiçoada (Inumaki)
			"cs_halt", "cs_blast", "cs_plummet", "cs_twist", "cs_sleep", "cs_die",
			// 1: Projeção (Zenin)
			"proj_trace", "proj_freeze", "proj_blitz", "proj_ricochet", "proj_overdrive", "proj_mach",
			// 2: Ilimitado (Gojo)
			"lim_blue", "lim_infinity", "lim_warp", "lim_red", "lim_max_blue", "lim_purple",
			// 3: Manipulação de Sangue (Kamo)
			"bm_convergence", "bm_piercing", "bm_scale", "bm_slicing", "bm_binding", "bm_supernova",
			// 4: Boneco de Palha (Nobara)
			"sd_nail", "sd_volley", "sd_hairpin", "sd_trap_nails", "sd_resonance", "sd_grand_resonance",
			// 5: Santuário (Sukuna)
			"sh_dismantle", "sh_cleave", "sh_spiderweb", "sh_net", "sh_rush", "sh_fuga",
			// 6: Proporção (Nanami)
			"rat_strike", "rat_mark", "rat_collapse", "rat_dash", "rat_guard_break", "rat_overtime_cleave",
			// 7: Construção (Mai)
			"con_shot", "con_barricade", "con_hidden_round", "con_blade", "con_caltrops", "con_piercer",
			// 8: Boogie Woogie (Todo)
			"bw_clap", "bw_stone", "bw_feint", "bw_cross", "bw_combo", "bw_vibraslap",
			// 9: Chamas da Calamidade (Jogo)
			"df_ember", "df_eruption", "df_geyser", "df_flame_wall", "df_pyre", "df_meteor",
			// 10: Plantas da Calamidade (Hanami)
			"dp_roots", "dp_seeds", "dp_flower_field", "dp_wooden_ball", "dp_wooden_wall", "dp_solar_beam",
			// Habilidades de Topo (Fase 6 + 10)
			"simple_domain", "reverse_technique", "domain_expansion",
			// Habilidades ativas das Árvores (Auras, Foco, Controle)
			"aura_slam", "crimson_rush", "siphon_strike", "phantom_step", "keen_barrage", "focused_counter", "sense_wave"};

	/** Fundamentos: todos sabem desde o nível 1. */
	public static final int FUNDAMENTALS = (1 << REINFORCE) | (1 << PULSE) | (1 << DODGE);

	/** Custo base em centésimos de EA (antes do Controle e da maestria). */
	private static final int[] BASE_COST = {0, 800, 0, 1500,
			// 0: Fala Amaldiçoada
			1000, 1400, 1600, 2000, 2200, 3800,
			// 1: Projeção
			1000, 1400, 1600, 2000, 2400, 3800,
			// 2: Ilimitado
			1200, 1500, 1600, 2400, 3200, 4500,
			// 3: Manipulação de Sangue
			1000, 1600, 1800, 2000, 2200, 3600,
			// 4: Boneco de Palha
			900, 1400, 1600, 1800, 2600, 3800,
			// 5: Santuário
			1000, 1500, 1800, 2400, 2600, 4200,
			// 6: Proporção
			900, 1200, 1800, 1600, 2200, 3500,
			// 7: Construção
			900, 1400, 1600, 1800, 2000, 3600,
			// 8: Boogie Woogie
			900, 1000, 1400, 1800, 2200, 3500,
			// 9: Chamas da Calamidade
			1000, 1600, 1800, 2000, 2600, 4200,
			// 10: Plantas da Calamidade
			1100, 1500, 1800, 2200, 2400, 4000,
			// Barreira Simples (20 EA), Técnica Reversa (custo dinâmico por cura), Domínio (50 EA)
			2000, 1000, 5000,
			// Ativas das Árvores
			1200, 1400, 1800, 1000, 1400, 1200, 1000};
	/** Recarga base em ticks. */
	private static final int[] BASE_COOLDOWN = {0, 12, 30, 100,
			// 0: Fala Amaldiçoada
			60, 100, 120, 180, 240, 540,
			// 1: Projeção
			50, 140, 100, 160, 260, 520,
			// 2: Ilimitado
			80, 180, 100, 160, 320, 600,
			// 3: Manipulação de Sangue
			50, 120, 260, 140, 200, 480,
			// 4: Boneco de Palha
			30, 100, 120, 180, 260, 520,
			// 5: Santuário
			40, 90, 140, 200, 220, 580,
			// 6: Proporção
			40, 90, 160, 110, 200, 480,
			// 7: Construção
			35, 160, 120, 160, 200, 500,
			// 8: Boogie Woogie
			40, 40, 120, 160, 220, 480,
			// 9: Chamas da Calamidade
			45, 130, 160, 220, 280, 600,
			// 10: Plantas da Calamidade
			70, 110, 200, 160, 240, 560,
			// Barreira Simples (12 s), Técnica Reversa (sem recarga fixa), Domínio (5 min = 6000 ticks)
			240, 10, 6000,
			// Ativas das Árvores
			120, 140, 180, 100, 120, 160, 160};
	/** XP de maestria por acerto útil (alvo hostil). */
	private static final int[] XP_PER_HIT = {1, 5, 10, 12,
			8, 8, 9, 10, 10, 14,
			8, 9, 8, 10, 10, 14,
			8, 8, 8, 10, 12, 16,
			6, 10, 8, 10, 10, 14,
			6, 8, 10, 8, 12, 14,
			7, 9, 10, 10, 10, 16,
			8, 8, 10, 8, 10, 14,
			6, 8, 9, 10, 9, 14,
			8, 8, 8, 10, 10, 14,
			7, 9, 10, 8, 12, 16,
			8, 9, 8, 10, 9, 15,
			// Maestria das habilidades de topo (ganha ao usar com sucesso)
			20, 10, 40,
			// Maestria das ativas das Árvores
			10, 10, 12, 8, 10, 14, 8};
	/** Técnicas de controle (prender, silenciar, cegar): Barreirista paga 30% menos. */
	private static final boolean[] CONTROL = new boolean[COUNT];

	static {
		for (String key : new String[] {
				"cs_halt", "cs_sleep", "cs_die",
				"proj_freeze",
				"lim_blue", "lim_max_blue",
				"bm_binding",
				"sd_trap_nails",
				"bw_clap", "bw_cross",
				"df_flame_wall",
				"dp_roots", "dp_flower_field", "dp_wooden_wall",
				"simple_domain"
		}) {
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
		return family(tech) == d.innate && TechniqueTree.hasAbility(d, abilityIndex(tech));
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

	/** Habilidade dentro da família: 0 a 5 (0..2 base, 3 extensão IV, 4..5 extensão V). */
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
	 * Descoberta progressiva pela maestria geral da técnica (a da família): habilidade 0 no nível I,
	 * 1 no II, 2 no III, 3 no IV e 4..5 no V com Grau 2 ou mais (substituída por TechniqueTree na Etapa 2).
	 */
	public static boolean innateUnlocked(int innate, int grade, int rootMasteryXp, int tech) {
		if (!isInnate(tech) || family(tech) != innate) {
			return false;
		}
		return masteryLevel(rootMasteryXp) >= unlockLevel(abilityIndex(tech))
				&& (abilityIndex(tech) < ABILITIES_PER_INNATE - 2 || grade >= Grade.GRADE_2);
	}

	/** Nível de maestria geral em que a habilidade {@code ability} (0 a 5) é descoberta. */
	public static int unlockLevel(int ability) {
		return Math.min(MAX_MASTERY, ability + 1);
	}

	/** Técnica visível no slot {@code visibleIndex} (0..3) da barra ativa ({@code d.activeBar}). */
	public static short slotAt(SorcererData d, int visibleIndex) {
		if (visibleIndex < 0 || visibleIndex >= SLOT_COUNT) {
			return NONE;
		}
		return d.slots[(d.activeBar & 1) * SLOT_COUNT + visibleIndex];
	}

	/**
	 * Troca de técnica inata (criação, Dado do Destino, reset): tira dos slots as habilidades da antiga
	 * e põe as já descobertas da nova nos slots vazios, em ordem.
	 */
	public static void replaceInnateSlots(SorcererData d, int oldInnate) {
		for (int s = 0; s < TOTAL_SLOTS; s++) {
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
			for (int s = 0; s < TOTAL_SLOTS; s++) {
				slotted |= d.slots[s] == tech;
			}
			for (int s = 0; s < TOTAL_SLOTS && !slotted; s++) {
				if (d.slots[s] == NONE) {
					d.slots[s] = (short) tech;
					slotted = true;
				}
			}
		}
		d.techDirty = true;
	}

	/** Montagem dos slots (0..TOTAL_SLOTS-1): só técnicas conhecidas; a mesma técnica não fica em dois slots. */
	public static boolean setSlot(SorcererData d, int slot, int tech) {
		if (slot < 0 || slot >= TOTAL_SLOTS) {
			return false;
		}
		if (tech == NONE) {
			d.slots[slot] = NONE;
			d.techDirty = true;
			return true;
		}
		// Reforço, esquiva, Técnica Reversa (F) e Expansão de Domínio (B) têm teclas próprias.
		if (!knows(d, tech) || tech == REINFORCE || tech == DODGE || tech == REVERSE_TECHNIQUE || tech == DOMAIN_EXPANSION) {
			return false;
		}
		for (int s = 0; s < TOTAL_SLOTS; s++) {
			if (d.slots[s] == tech) {
				d.slots[s] = d.slots[slot];
			}
		}
		d.slots[slot] = (short) tech;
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

	/** Custo final: para inatas usa árvore da técnica (Passiva II); para demais, maestria I–V. */
	public static int cost(SorcererData d, int tech) {
		if (isInnate(tech)) {
			return Math.round(cost(tech, d.costReductionBp, 1, d.sorcererClass)
					* Origins.clanCostMultiplier(d)
					* TechniqueTree.innateCostMultiplier(d)
					* TechniqueDamage.costScale(d, tech) * BindingVows.costMultiplier(d));
		}
		return Math.round(cost(tech, d.costReductionBp, masteryLevel(d, tech), d.sorcererClass)
				* Origins.clanCostMultiplier(d)
				* TechniqueDamage.costScale(d, tech) * BindingVows.costMultiplier(d));
	}

	/** Maestria V: recarga −20%. */
	public static int cooldown(int tech, int level) {
		int c = BASE_COOLDOWN[tech];
		return level >= MAX_MASTERY ? c * 4 / 5 : c;
	}

	/** Recarga com Passiva II da árvore (inatas), maestria V (demais) e árvore de classe. */
	public static int cooldown(SorcererData d, int tech) {
		int c = isInnate(tech)
				? Math.round(BASE_COOLDOWN[tech] * TechniqueTree.innateCooldownMultiplier(d))
				: cooldown(tech, masteryLevel(d, tech));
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
	 * Soma XP de maestria (fundamentos/topo: 1..5) ou de Nível de Técnica (inatas: 1..16).
	 * @return o novo nível, se subiu; 0 se não subiu
	 */
	public static int addMasteryXp(SorcererData d, int tech, int amount) {
		int root = masteryRoot(tech);
		if (isInnate(tech)) {
			int before = TechniqueTree.level(d.masteryXp[root]);
			long xp = (long) d.masteryXp[root] + amount;
			d.masteryXp[root] = (int) Math.min(xp, Integer.MAX_VALUE);
			d.techDirty = true;
			int after = TechniqueTree.level(d.masteryXp[root]);
			return after > before ? after : 0;
		}
		int before = masteryLevel(d.masteryXp[root]);
		long xp = (long) d.masteryXp[root] + amount;
		d.masteryXp[root] = (int) Math.min(xp, Integer.MAX_VALUE);
		d.techDirty = true;
		int after = masteryLevel(d.masteryXp[root]);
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
