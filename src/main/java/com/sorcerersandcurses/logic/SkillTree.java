package com.sorcerersandcurses.logic;

/**
 * Árvore de Habilidades Completa (Fase 10 + 6):
 * 5 linhas de evolução (Controle e Leitura, Foco, Auras, Energia Reversa e Domínio), cada uma com
 * 16 nós ramificados em constelação (80 nós totais), habilidades ATIVAS (combate físico, movimento e
 * sentidos) + PASSIVAS, e pré-requisitos cross-tree (nós de uma árvore exigindo nós de outra).
 *
 * Moeda própria: 1 Ponto de Habilidade a cada 3 níveis (independente de classe/origem) + pontos bônus.
 * Lógica PURA sem Minecraft: bônus somados em {@link SorcererData#skillBonus} no {@code recomputeDerived}.
 */
public final class SkillTree {
	public static final int TREE_CONTROL = 0;
	public static final int TREE_FOCUS = 1;
	public static final int TREE_AURAS = 2;
	public static final int TREE_REVERSE = 3;
	public static final int TREE_DOMAIN = 4;
	public static final int TREE_COUNT = 5;

	public static final int NODES_PER_TREE = 16;
	public static final int TOTAL_NODES = TREE_COUNT * NODES_PER_TREE;
	public static final int LEVELS_PER_POINT = 3;

	public static final String[] TREE_KEYS = {"control", "focus", "auras", "reverse", "domain"};
	public static final int[] TREE_COLORS = {0xFF4CD6E8, 0xFF56B8FF, 0xFFFF9C4A, 0xFF7BE8B8, 0xFFB87BFF};

	// ---------- Efeitos pré-calculados em SorcererData.skillBonus ----------
	// Foco
	public static final int IMPACT_WINDOW = 0;
	public static final int MOMENTUM_GAIN = 1;
	public static final int IMPACT_MULT = 2;
	public static final int IMPACT_REFUND = 3;
	public static final int FOCUS_DURATION = 4;
	public static final int CRIT_CHANCE = 5;
	public static final int CRIT_DAMAGE = 6;
	public static final int COMBO_DAMAGE = 7;
	public static final int CONCENTRATE_SPEED = 8;
	public static final int COMBAT_REGEN = 9;
	public static final int MOMENTUM_POTENCY = 10;
	// Auras
	public static final int REINFORCE_ATTRS = 11;
	public static final int STAMINA_MAX = 12;
	public static final int HEAVY_DAMAGE = 13;
	public static final int DASH_DAMAGE = 14;
	public static final int REINFORCE_MELEE = 15;
	public static final int BLOCK_STAMINA = 16;
	public static final int PARRY_WINDOW = 17;
	public static final int PARRY_PUNISH = 18;
	public static final int DAMAGE_TAKEN = 19;
	public static final int PARRY_STAMINA_REFUND = 20;
	public static final int GROUP_DEFENSE = 21;
	public static final int GROUP_REGEN = 22;
	public static final int GROUP_RANGE = 23;
	public static final int GROUP_DAMAGE = 24;
	// Energia Reversa
	public static final int RCT_UNLOCKED = 25;
	public static final int RCT_COST = 26;
	public static final int RCT_HEAL_RATE = 27;
	public static final int RCT_LOW_HP_BONUS = 28;
	public static final int RCT_AUTO_HEAL = 29;
	public static final int RCT_CLEANSE = 30;
	public static final int RCT_ALLY_RANGE = 31;
	public static final int RCT_OVERLOAD_CUT = 32;
	public static final int RCT_CURSE_DAMAGE = 33;
	public static final int RCT_PULSE_RADIUS = 34;
	public static final int RCT_CURSE_STUN = 35;
	// Domínio & Barreiras
	public static final int BARRIER_POWER = 36;
	public static final int ZONE_DURATION = 37;
	public static final int SIMPLE_DOMAIN_UNLOCKED = 38;
	public static final int SIMPLE_DOMAIN_DURATION = 39;
	public static final int SIMPLE_DOMAIN_REDUCTION = 40;
	public static final int DOMAIN_UNLOCKED = 41;
	public static final int DOMAIN_CLASH = 42;
	public static final int DOMAIN_RADIUS = 43;
	public static final int DOMAIN_DURATION = 44;
	public static final int DOMAIN_COOLDOWN = 45;
	public static final int VOW_POWER = 46;
	public static final int DOMAIN_OVERLOAD_CUT = 47;
	// Controle e Leitura + melhorias básicas do personagem
	public static final int VITAL_SIGHT = 48;          // >= 1 libera barra de vida e Grau no Lock-on e acima dos mobs!
	public static final int MOVE_SPEED = 49;           // +fração velocidade de movimento
	public static final int MELEE_REACH = 50;          // +blocos de alcance corpo a corpo
	public static final int ATTACK_SPEED = 51;         // +fração velocidade de ataque
	public static final int MAX_HEALTH_FLAT = 52;      // +vida máxima fixa
	public static final int MELEE_STAMINA_CUT = 53;    // −fração custo de estamina em socos
	public static final int STAMINA_REGEN = 54;        // +fração regeneração de estamina
	public static final int OUT_COMBAT_REGEN = 55;     // +fração regeneração de EA fora de combate
	public static final int MAX_ENERGY_MULT = 56;      // +fração EA máxima
	public static final int TECH_COST_CUT = 57;        // −fração custo de EA das técnicas
	public static final int PULSE_DAMAGE_MULT = 58;    // +fração dano do Pulso
	public static final int LOCKON_DAMAGE = 59;        // +fração dano contra alvo sob Lock-on
	public static final int LOCKON_CRIT = 60;          // +chance de crítico contra alvo sob Lock-on
	public static final int ACTIVE_UNLOCK = 61;        // marca nó que desbloqueia habilidade ativa (activeTech >= 0)
	public static final int RCT_CONSTANT_FLOW = 62;    // >= 1 permite alternar Técnica Reversa com um toque (sem segurar)
	public static final int EFFECT_COUNT = 63;

	// ---------- Motivos de bloqueio ----------
	public static final int OK = 0;
	public static final int LOCK_MAXED = 1;
	public static final int LOCK_RACE = 2;
	public static final int LOCK_TREE_ATTR = 3;
	public static final int LOCK_PARENT = 4;
	public static final int LOCK_CROSS_TREE = 5;
	public static final int LOCK_LEVEL = 6;
	public static final int LOCK_MASTERY = 7;
	public static final int LOCK_MENTOR = 8;
	public static final int LOCK_POINTS = 9;
	public static final int LOCK_TP = 10;

	/**
	 * Definição imutável de um nó da constelação de habilidades.
	 * {@code parentLocal < 0} = raiz; {@code crossReqGlobal >= 0} = exige nó comprado em outra árvore;
	 * {@code activeTech >= 0} = desbloqueia essa técnica ativa; {@code gx, gy} = posição no canvas livre.
	 */
	public record NodeDef(
			int tree, int local, int parentLocal, int gx, int gy,
			String key, int maxRank, boolean apex,
			int minLevel, int masteryTech, int minMastery, long mentorFlag, int crossReqGlobal,
			int tpCost, int activeTech,
			int effect1, float val1, int effect2, float val2) {
		public int globalIndex() {
			return tree * NODES_PER_TREE + local;
		}
	}

	private static final NodeDef[] NODES = new NodeDef[TOTAL_NODES];

	// Índices globais importantes referenciados por cross-tree e consultas rápidas:
	public static final int NODE_VITAL_SIGHT = globalIndex(TREE_CONTROL, 1);
	public static final int NODE_FINE_CONTROL = globalIndex(TREE_CONTROL, 7);
	public static final int NODE_AGILE_STRIDE = globalIndex(TREE_CONTROL, 11);
	public static final int NODE_MENTAL_CLARITY = globalIndex(TREE_FOCUS, 0);
	public static final int NODE_STEADY_FLOW = globalIndex(TREE_FOCUS, 1);
	public static final int NODE_KEEN_EYE = globalIndex(TREE_FOCUS, 6);
	public static final int NODE_COMBAT_CALM = globalIndex(TREE_FOCUS, 12);
	public static final int NODE_DENSE_SHROUD = globalIndex(TREE_AURAS, 0);
	public static final int NODE_UNYIELDING_VIGOR = globalIndex(TREE_AURAS, 1);
	public static final int NODE_COUNTER_TEMPO = globalIndex(TREE_AURAS, 8);
	public static final int NODE_RCT_AWAKEN = globalIndex(TREE_REVERSE, 0);
	public static final int NODE_RCT_CONSTANT_FLOW = globalIndex(TREE_REVERSE, 6);
	public static final int NODE_SIMPLE_DOMAIN = globalIndex(TREE_DOMAIN, 2);
	public static final int NODE_DOMAIN_EXPANSION = globalIndex(TREE_DOMAIN, 6);

	static {
		// ==================== ÁRVORE 0: CONTROLE E LEITURA (16 nós) ====================
		// Tronco central (0 → 1 Leitura Vital)
		reg(TREE_CONTROL, 0, -1, 0, 0, "sensory_awakening", 1, false, 5, -1, 0, 0L, -1, 0, -1, MOVE_SPEED, 0.04f, -1, 0f);
		reg(TREE_CONTROL, 1, 0, 0, 62, "vital_sight", 1, false, 5, -1, 0, 0L, -1, 0, -1, VITAL_SIGHT, 1f, -1, 0f);
		// Galho A (Esquerda): Leitura & Sentidos (2..5)
		reg(TREE_CONTROL, 2, 1, -130, 124, "sense_wave_art", 1, false, 10, -1, 0, 0L, -1, 50, Techniques.SENSE_WAVE, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_CONTROL, 3, 2, -195, 190, "tactician_eye", 2, false, 20, -1, 0, 0L, -1, 80, -1, LOCKON_DAMAGE, 0.08f, -1, 0f);
		reg(TREE_CONTROL, 4, 2, -85, 196, "weakness_read", 2, false, 25, Techniques.SENSE_WAVE, 2, 0L, -1, 120, -1, LOCKON_CRIT, 0.05f, -1, 0f);
		reg(TREE_CONTROL, 5, 3, -155, 276, "combat_omniscience", 1, true, 45, Techniques.SENSE_WAVE, 3, 0L, NODE_KEEN_EYE, 280, -1, LOCKON_DAMAGE, 0.12f, CRIT_DAMAGE, 0.15f);
		// Galho B (Centro): Controle de Fluxo (6..10)
		reg(TREE_CONTROL, 6, 1, 0, 134, "basal_efficiency", 2, false, 10, -1, 0, 0L, -1, 50, -1, MELEE_STAMINA_CUT, 0.10f, -1, 0f);
		reg(TREE_CONTROL, 7, 6, -42, 206, "fine_control", 2, false, 15, -1, 0, 0L, -1, 90, -1, OUT_COMBAT_REGEN, 0.12f, -1, 0f);
		reg(TREE_CONTROL, 8, 6, 48, 206, "condensed_reserve", 2, false, 25, -1, 0, 0L, -1, 130, -1, MAX_ENERGY_MULT, 0.08f, -1, 0f);
		reg(TREE_CONTROL, 9, 8, 86, 276, "refined_pulse", 2, false, 30, Techniques.PULSE, 3, 0L, -1, 150, -1, PULSE_DAMAGE_MULT, 0.15f, -1, 0f);
		reg(TREE_CONTROL, 10, 7, -18, 290, "perfect_flow", 1, true, 50, Techniques.PULSE, 4, 0L, NODE_COMBAT_CALM, 300, -1, TECH_COST_CUT, 0.12f, OUT_COMBAT_REGEN, 0.15f);
		// Galho C (Direita): Atletismo & Técnica (11..15)
		reg(TREE_CONTROL, 11, 1, 138, 124, "agile_stride", 2, false, 10, -1, 0, 0L, -1, 50, -1, MOVE_SPEED, 0.06f, -1, 0f);
		reg(TREE_CONTROL, 12, 11, 198, 192, "martial_reach", 2, false, 20, -1, 0, 0L, -1, 100, -1, MELEE_REACH, 0.35f, -1, 0f);
		reg(TREE_CONTROL, 13, 11, 122, 202, "second_wind", 2, false, 25, -1, 0, 0L, -1, 110, -1, STAMINA_REGEN, 0.20f, -1, 0f);
		reg(TREE_CONTROL, 14, 12, 232, 266, "attack_rhythm", 2, false, 35, -1, 0, 0L, -1, 150, -1, ATTACK_SPEED, 0.08f, -1, 0f);
		reg(TREE_CONTROL, 15, 13, 154, 290, "honed_body", 1, true, 45, -1, 0, 0L, NODE_UNYIELDING_VIGOR, 280, -1, MAX_HEALTH_FLAT, 4f, ATTACK_SPEED, 0.10f);

		// ==================== ÁRVORE 1: FOCO (16 nós) ====================
		reg(TREE_FOCUS, 0, -1, 0, 0, "mental_clarity", 1, false, 5, -1, 0, 0L, -1, 0, -1, IMPACT_WINDOW, 1f, -1, 0f);
		reg(TREE_FOCUS, 1, 0, 0, 62, "steady_flow", 2, false, 10, -1, 0, 0L, -1, 0, -1, MOMENTUM_GAIN, 0.12f, -1, 0f);
		// Galho A (Esquerda): Ressonância (2..5)
		reg(TREE_FOCUS, 2, 1, -135, 124, "harmonic_pulse", 2, false, 15, Techniques.REINFORCE, 2, 0L, -1, 60, -1, IMPACT_MULT, 0.12f, -1, 0f);
		reg(TREE_FOCUS, 3, 2, -205, 194, "resonant_return", 2, false, 25, Techniques.REINFORCE, 3, 0L, -1, 140, -1, IMPACT_REFUND, 4f, -1, 0f);
		reg(TREE_FOCUS, 4, 2, -98, 200, "predator_eye", 2, false, 25, -1, 0, 0L, NODE_VITAL_SIGHT, 120, -1, IMPACT_MULT, 0.10f, LOCKON_DAMAGE, 0.08f);
		reg(TREE_FOCUS, 5, 3, -165, 286, "flow_state", 1, true, 40, Techniques.REINFORCE, 4, 0L, -1, 300, -1, FOCUS_DURATION, 200f, IMPACT_WINDOW, 1f);
		// Galho B (Centro): Precisão & Combate Ágil (6..10) — inclui Rajada de Golpes e Contra-Golpe (cross-tree Auras!)
		reg(TREE_FOCUS, 6, 1, 0, 130, "keen_eye", 2, false, 15, -1, 0, 0L, -1, 60, -1, CRIT_CHANCE, 0.04f, -1, 0f);
		reg(TREE_FOCUS, 7, 6, -46, 204, "keen_barrage_art", 1, false, 20, -1, 0, 0L, -1, 100, Techniques.KEEN_BARRAGE, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_FOCUS, 8, 6, 52, 204, "vital_strike", 2, false, 25, Techniques.REINFORCE, 3, 0L, -1, 140, -1, CRIT_DAMAGE, 0.15f, -1, 0f);
		reg(TREE_FOCUS, 9, 7, -64, 286, "focused_counter_art", 1, true, 35, Techniques.KEEN_BARRAGE, 2, 0L, NODE_COUNTER_TEMPO, 220, Techniques.FOCUSED_COUNTER, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_FOCUS, 10, 8, 42, 288, "perfect_execution", 1, true, 45, Techniques.REINFORCE, 4, 0L, -1, 300, -1, COMBO_DAMAGE, 0.22f, CRIT_CHANCE, 0.05f);
		// Galho C (Direita): Mobilidade & Mente Serena (11..15) — inclui Passo Fantasma!
		reg(TREE_FOCUS, 11, 1, 138, 124, "phantom_step_art", 1, false, 15, Techniques.DODGE, 2, 0L, -1, 70, Techniques.PHANTOM_STEP, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_FOCUS, 12, 11, 118, 204, "combat_calm", 2, false, 25, Techniques.PULSE, 2, 0L, -1, 130, -1, COMBAT_REGEN, 0.20f, -1, 0f);
		reg(TREE_FOCUS, 13, 11, 205, 198, "deep_breath", 2, false, 20, -1, 0, 0L, -1, 80, -1, CONCENTRATE_SPEED, 0.25f, -1, 0f);
		reg(TREE_FOCUS, 14, 13, 225, 274, "evasive_instinct", 2, false, 35, Techniques.PHANTOM_STEP, 3, 0L, -1, 160, -1, DASH_DAMAGE, 0.15f, MOVE_SPEED, 0.05f);
		reg(TREE_FOCUS, 15, 12, 135, 290, "transcendent_momentum", 1, true, 50, Techniques.REINFORCE, 4, 0L, -1, 300, -1, MOMENTUM_POTENCY, 0.15f, -1, 0f);

		// ==================== ÁRVORE 2: AURAS (16 nós — Lutador Físico Completo!) ====================
		reg(TREE_AURAS, 0, -1, 0, 0, "dense_shroud", 1, false, 5, -1, 0, 0L, -1, 0, -1, REINFORCE_ATTRS, 2f, -1, 0f);
		reg(TREE_AURAS, 1, 0, 0, 62, "unyielding_vigor", 2, false, 10, -1, 0, 0L, -1, 0, -1, STAMINA_MAX, 0.10f, -1, 0f);
		// Galho A (Esquerda): Vanguarda Física (2..6) — Punho Divergente, Impacto Sísmico, Avanço Rompedor e Punho Vampírico (cross-tree Reversa!)
		reg(TREE_AURAS, 2, 1, -136, 122, "divergent_fist_art", 1, false, 10, -1, 0, 0L, -1, 50, Techniques.DIVERGENT_FIST, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_AURAS, 3, 2, -212, 190, "aura_slam_art", 1, false, 15, Techniques.REINFORCE, 2, 0L, -1, 80, Techniques.AURA_SLAM, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_AURAS, 4, 2, -112, 196, "crimson_rush_art", 1, false, 20, Techniques.DODGE, 2, 0L, -1, 100, Techniques.CRIMSON_RUSH, ACTIVE_UNLOCK, 1f, -1, 0f);
		reg(TREE_AURAS, 5, 3, -218, 276, "crushing_aura", 1, true, 40, Techniques.AURA_SLAM, 3, 0L, -1, 280, -1, REINFORCE_MELEE, 0.14f, HEAVY_DAMAGE, 0.18f);
		reg(TREE_AURAS, 6, 4, -104, 282, "siphon_strike_art", 1, true, 40, Techniques.DIVERGENT_FIST, 3, 0L, NODE_RCT_AWAKEN, 260, Techniques.SIPHON_STRIKE, ACTIVE_UNLOCK, 1f, -1, 0f);
		// Galho B (Centro): Bastião & Força Bruta (7..11)
		reg(TREE_AURAS, 7, 1, 0, 132, "iron_guard", 2, false, 15, -1, 0, 0L, -1, 60, -1, BLOCK_STAMINA, 0.15f, -1, 0f);
		reg(TREE_AURAS, 8, 7, -38, 206, "counter_tempo", 2, false, 25, Techniques.REINFORCE, 3, 0L, -1, 140, -1, PARRY_WINDOW, 1f, PARRY_PUNISH, 0.15f);
		reg(TREE_AURAS, 9, 7, 50, 206, "heavy_impact", 2, false, 20, -1, 0, 0L, -1, 90, -1, HEAVY_DAMAGE, 0.14f, -1, 0f);
		reg(TREE_AURAS, 10, 9, 64, 282, "berserker_focus", 2, false, 30, Techniques.REINFORCE, 3, 0L, NODE_STEADY_FLOW, 160, -1, REINFORCE_MELEE, 0.10f, MOMENTUM_GAIN, 0.15f);
		reg(TREE_AURAS, 11, 8, -28, 290, "living_wall", 1, true, 45, Techniques.REINFORCE, 4, 0L, -1, 300, -1, DAMAGE_TAKEN, 0.08f, PARRY_STAMINA_REFUND, 0.25f);
		// Galho C (Direita): Presença / Coop (12..15)
		reg(TREE_AURAS, 12, 1, 142, 122, "protective_aura", 2, false, 15, -1, 0, 0L, -1, 60, -1, GROUP_DEFENSE, 0.05f, -1, 0f);
		reg(TREE_AURAS, 13, 12, 130, 202, "reviving_aura", 2, false, 25, -1, 0, 0L, -1, 140, -1, GROUP_REGEN, 0.15f, -1, 0f);
		reg(TREE_AURAS, 14, 12, 214, 196, "relentless_dash", 2, false, 25, Techniques.DODGE, 3, 0L, -1, 130, -1, DASH_DAMAGE, 0.16f, -1, 0f);
		reg(TREE_AURAS, 15, 13, 162, 288, "institute_beacon", 1, true, 50, -1, 0, 0L, -1, 300, -1, GROUP_RANGE, 6f, GROUP_DAMAGE, 0.08f);

		// ==================== ÁRVORE 3: ENERGIA REVERSA (16 nós) ====================
		reg(TREE_REVERSE, 0, -1, 0, 0, "positive_awakening", 1, false, 35, -1, 0, StoryFlags.RCT_LEARNED, -1, 0, Techniques.REVERSE_TECHNIQUE, RCT_UNLOCKED, 1f, -1, 0f);
		reg(TREE_REVERSE, 1, 0, 0, 62, "inverted_flow", 2, false, 40, Techniques.REVERSE_TECHNIQUE, 2, 0L, -1, 0, -1, RCT_COST, 0.12f, -1, 0f);
		// Galho A (Esquerda): Vitalidade (2..6)
		reg(TREE_REVERSE, 2, 1, -135, 124, "cellular_regen", 2, false, 45, Techniques.REVERSE_TECHNIQUE, 2, 0L, -1, 60, -1, RCT_HEAL_RATE, 0.20f, -1, 0f);
		reg(TREE_REVERSE, 3, 2, -206, 194, "emergency_reserve", 2, false, 55, Techniques.REVERSE_TECHNIQUE, 3, 0L, -1, 140, -1, RCT_LOW_HP_BONUS, 0.12f, -1, 0f);
		reg(TREE_REVERSE, 4, 2, -104, 200, "blood_fortitude", 2, false, 50, Techniques.REVERSE_TECHNIQUE, 2, 0L, NODE_DENSE_SHROUD, 150, -1, MAX_HEALTH_FLAT, 4f, RCT_HEAL_RATE, 0.10f);
		reg(TREE_REVERSE, 5, 3, -190, 284, "undying_body", 1, true, 65, Techniques.REVERSE_TECHNIQUE, 4, 0L, -1, 300, -1, RCT_AUTO_HEAL, 1f, -1, 0f);
		reg(TREE_REVERSE, 6, 3, -104, 286, "constant_flow", 1, true, 65, Techniques.REVERSE_TECHNIQUE, 4, 0L, -1, 280, -1, RCT_CONSTANT_FLOW, 1f, -1, 0f);
		// Galho B (Centro): Purificação (7..10)
		reg(TREE_REVERSE, 7, 1, 0, 132, "curse_cleanser", 2, false, 45, Techniques.REVERSE_TECHNIQUE, 2, 0L, -1, 60, -1, RCT_CLEANSE, 1f, -1, 0f);
		reg(TREE_REVERSE, 8, 7, -28, 208, "positive_projection", 2, false, 55, Techniques.REVERSE_TECHNIQUE, 3, 0L, -1, 140, -1, RCT_ALLY_RANGE, 5f, -1, 0f);
		reg(TREE_REVERSE, 9, 7, 56, 208, "vital_harmony", 2, false, 55, Techniques.REVERSE_TECHNIQUE, 3, 0L, -1, 140, -1, GROUP_REGEN, 0.20f, -1, 0f);
		reg(TREE_REVERSE, 10, 8, 10, 290, "full_restoration", 1, true, 65, Techniques.REVERSE_TECHNIQUE, 4, 0L, -1, 300, -1, RCT_OVERLOAD_CUT, 0.35f, -1, 0f);
		// Galho C (Direita): Energia Positiva Anti-Maldição (11..15)
		reg(TREE_REVERSE, 11, 1, 140, 124, "positive_touch", 2, false, 45, Techniques.REVERSE_TECHNIQUE, 2, 0L, -1, 60, -1, RCT_CURSE_DAMAGE, 0.15f, -1, 0f);
		reg(TREE_REVERSE, 12, 11, 124, 204, "purifying_wave", 2, false, 55, Techniques.REVERSE_TECHNIQUE, 3, 0L, -1, 140, -1, RCT_PULSE_RADIUS, 3f, -1, 0f);
		reg(TREE_REVERSE, 13, 11, 212, 198, "radiant_output", 2, false, 55, Techniques.REVERSE_TECHNIQUE, 3, 0L, -1, 150, -1, RCT_CURSE_DAMAGE, 0.15f, RCT_COST, 0.08f);
		reg(TREE_REVERSE, 14, 13, 224, 278, "exorcist_surge", 1, false, 65, Techniques.REVERSE_TECHNIQUE, 4, 0L, -1, 220, -1, RCT_PULSE_RADIUS, 3f, RCT_HEAL_RATE, 0.15f);
		reg(TREE_REVERSE, 15, 12, 136, 290, "positive_annihilation", 1, true, 70, Techniques.REVERSE_TECHNIQUE, 5, 0L, -1, 300, -1, RCT_CURSE_STUN, 1f, RCT_CURSE_DAMAGE, 0.20f);

		// ==================== ÁRVORE 4: DOMÍNIO & BARREIRAS (16 nós) ====================
		reg(TREE_DOMAIN, 0, -1, 0, 0, "barrier_foundation", 1, false, 15, -1, 0, 0L, -1, 0, -1, BARRIER_POWER, 0.10f, -1, 0f);
		reg(TREE_DOMAIN, 1, 0, 0, 62, "spiritual_contour", 2, false, 20, -1, 0, 0L, -1, 0, -1, ZONE_DURATION, 0.10f, -1, 0f);
		// Galho A (Esquerda): Domínio Simples (2..5)
		reg(TREE_DOMAIN, 2, 1, -138, 124, "simple_domain_art", 1, false, 25, -1, 0, StoryFlags.SIMPLE_DOMAIN_LEARNED, -1, 60, Techniques.SIMPLE_DOMAIN, SIMPLE_DOMAIN_UNLOCKED, 1f, -1, 0f);
		reg(TREE_DOMAIN, 3, 2, -208, 196, "reinforced_ring", 2, false, 35, Techniques.SIMPLE_DOMAIN, 2, 0L, -1, 140, -1, SIMPLE_DOMAIN_DURATION, 1.5f, -1, 0f);
		reg(TREE_DOMAIN, 4, 2, -104, 200, "mobile_barrier", 2, false, 40, Techniques.SIMPLE_DOMAIN, 2, 0L, NODE_AGILE_STRIDE, 150, -1, MOVE_SPEED, 0.05f, SIMPLE_DOMAIN_DURATION, 1f);
		reg(TREE_DOMAIN, 5, 3, -172, 286, "inviolable_dome", 1, true, 50, Techniques.SIMPLE_DOMAIN, 4, 0L, -1, 300, -1, SIMPLE_DOMAIN_REDUCTION, 0.25f, -1, 0f);
		// Galho B (Centro): Supremacia — Expansão de Domínio (6..10)
		reg(TREE_DOMAIN, 6, 1, 0, 130, "domain_expansion_art", 1, false, 50, -1, 0, StoryFlags.DOMAIN_LEARNED, -1, 140, Techniques.DOMAIN_EXPANSION, DOMAIN_UNLOCKED, 1f, -1, 0f);
		reg(TREE_DOMAIN, 7, 6, -42, 206, "domain_refinement", 2, false, 60, Techniques.DOMAIN_EXPANSION, 2, 0L, -1, 180, -1, DOMAIN_CLASH, 0.15f, -1, 0f);
		reg(TREE_DOMAIN, 8, 6, 52, 206, "precise_domain", 2, false, 60, Techniques.DOMAIN_EXPANSION, 2, 0L, NODE_MENTAL_CLARITY, 180, -1, DOMAIN_CLASH, 0.12f, CRIT_CHANCE, 0.05f);
		reg(TREE_DOMAIN, 9, 8, 68, 284, "crushing_barrier", 2, false, 65, Techniques.DOMAIN_EXPANSION, 3, 0L, -1, 220, -1, BARRIER_POWER, 0.15f, DOMAIN_RADIUS, 2f);
		reg(TREE_DOMAIN, 10, 7, -34, 290, "domain_sovereign", 1, true, 75, Techniques.DOMAIN_EXPANSION, 4, 0L, -1, 300, -1, DOMAIN_RADIUS, 4f, DOMAIN_CLASH, 0.20f);
		// Galho C (Direita): Sustentação & Votos (11..15)
		reg(TREE_DOMAIN, 11, 1, 140, 124, "spiritual_sustain", 2, false, 35, -1, 0, 0L, -1, 60, -1, DOMAIN_DURATION, 2f, ZONE_DURATION, 0.08f);
		reg(TREE_DOMAIN, 12, 11, 124, 204, "disciplined_vow", 2, false, 55, Techniques.DOMAIN_EXPANSION, 2, 0L, -1, 140, -1, DOMAIN_COOLDOWN, 0.15f, VOW_POWER, 0.10f);
		reg(TREE_DOMAIN, 13, 11, 212, 198, "oath_mastery", 2, false, 40, -1, 0, 0L, -1, 120, -1, VOW_POWER, 0.12f, -1, 0f);
		reg(TREE_DOMAIN, 14, 13, 224, 278, "barrier_echo", 2, false, 55, -1, 0, 0L, -1, 160, -1, ZONE_DURATION, 0.15f, TECH_COST_CUT, 0.05f);
		reg(TREE_DOMAIN, 15, 12, 140, 290, "unshaken_mind", 1, true, 70, Techniques.DOMAIN_EXPANSION, 4, 0L, -1, 300, -1, DOMAIN_OVERLOAD_CUT, 0.50f, -1, 0f);
	}

	private static void reg(int tree, int local, int parentLocal, int gx, int gy,
			String key, int maxRank, boolean apex,
			int minLevel, int masteryTech, int minMastery, long mentorFlag, int crossReqGlobal,
			int tpCost, int activeTech,
			int effect1, float val1, int effect2, float val2) {
		NODES[tree * NODES_PER_TREE + local] = new NodeDef(tree, local, parentLocal, gx, gy,
				key, maxRank, apex, minLevel, masteryTech, minMastery, mentorFlag, crossReqGlobal,
				tpCost, activeTech, effect1, val1, effect2, val2);
	}

	private SkillTree() {}

	public static boolean validTree(int tree) {
		return tree >= 0 && tree < TREE_COUNT;
	}

	public static boolean validLocal(int local) {
		return local >= 0 && local < NODES_PER_TREE;
	}

	public static boolean validGlobal(int index) {
		return index >= 0 && index < TOTAL_NODES;
	}

	public static int globalIndex(int tree, int local) {
		return tree * NODES_PER_TREE + local;
	}

	public static NodeDef def(int tree, int local) {
		return NODES[globalIndex(tree, local)];
	}

	public static NodeDef def(int globalIndex) {
		return NODES[globalIndex];
	}

	public static int parent(int tree, int local) {
		return def(tree, local).parentLocal;
	}

	public static boolean isApex(int tree, int local) {
		return def(tree, local).apex;
	}

	// ---------- Moeda própria (1 Ponto de Habilidade a cada 3 níveis, independente de classe) ----------

	public static int earnedPoints(SorcererData d) {
		return Math.max(0, d.level / LEVELS_PER_POINT) + Math.max(0, d.bonusSkillPoints);
	}

	public static int spentPoints(SorcererData d) {
		int sum = 0;
		for (int i = 0; i < TOTAL_NODES; i++) {
			sum += d.skillRanks[i];
		}
		return sum;
	}

	/** Quantos pontos o jogador já investiu em uma árvore específica. */
	public static int spentInTree(SorcererData d, int tree) {
		if (!validTree(tree)) {
			return 0;
		}
		int base = tree * NODES_PER_TREE;
		int sum = 0;
		for (int i = 0; i < NODES_PER_TREE; i++) {
			sum += d.skillRanks[base + i];
		}
		return sum;
	}

	public static int availablePoints(SorcererData d) {
		return Math.max(0, earnedPoints(d) - spentPoints(d));
	}

	public static int nextPointLevel(int level) {
		int next = ((level / LEVELS_PER_POINT) + 1) * LEVELS_PER_POINT;
		return next <= Progression.MAX_LEVEL ? next : 0;
	}

	public static int rank(SorcererData d, int tree, int local) {
		return d.skillRanks[globalIndex(tree, local)];
	}

	public static int treePoints(SorcererData d, int tree) {
		int base = tree * NODES_PER_TREE;
		int sum = 0;
		for (int i = 0; i < NODES_PER_TREE; i++) {
			sum += d.skillRanks[base + i];
		}
		return sum;
	}

	// ---------- Requisitos de árvore e nó (incluindo Cross-Tree!) ----------

	public static boolean raceAllowed(byte race, int tree) {
		if (tree == TREE_REVERSE) {
			return race != Origins.RESTRICTED && race != Origins.AWAKENED_CURSE;
		}
		if (tree == TREE_DOMAIN) {
			return race != Origins.RESTRICTED;
		}
		return true;
	}

	public static boolean meetsTreeAttr(SorcererData d, int tree) {
		return switch (tree) {
			case TREE_CONTROL -> true; // árvore básica de características e leitura: aberta a todos!
			case TREE_FOCUS -> d.attributes[Attr.PER] >= 10 || d.attributes[Attr.CTL] >= 10;
			case TREE_AURAS -> d.attributes[Attr.FOR] >= 10 || d.attributes[Attr.RES] >= 10;
			case TREE_REVERSE -> d.attributes[Attr.CTL] >= 30;
			case TREE_DOMAIN -> d.attributes[Attr.RSV] >= 20;
			default -> false;
		};
	}

	/** Corpo Restringido não usa Reforço de EA: requisitos de Reforço passam a pedir Esquiva Amaldiçoada. */
	public static int effectiveMasteryTech(SorcererData d, NodeDef n) {
		if (n.masteryTech == Techniques.REINFORCE && d.race == Origins.RESTRICTED) {
			return Techniques.DODGE;
		}
		return n.masteryTech;
	}

	public static int lockReason(SorcererData d, int tree, int local) {
		if (!validTree(tree) || !validLocal(local)) {
			return LOCK_MAXED;
		}
		NodeDef n = def(tree, local);
		if (d.skillRanks[n.globalIndex()] >= n.maxRank) {
			return LOCK_MAXED;
		}
		if (!raceAllowed(d.race, tree)) {
			return LOCK_RACE;
		}
		if (!meetsTreeAttr(d, tree)) {
			return LOCK_TREE_ATTR;
		}
		if (n.parentLocal >= 0 && rank(d, tree, n.parentLocal) <= 0) {
			return LOCK_PARENT;
		}
		if (n.crossReqGlobal >= 0 && d.skillRanks[n.crossReqGlobal] <= 0) {
			return LOCK_CROSS_TREE;
		}
		if (d.level < n.minLevel) {
			return LOCK_LEVEL;
		}
		int mTech = effectiveMasteryTech(d, n);
		if (mTech >= 0 && Techniques.masteryLevel(d, mTech) < n.minMastery) {
			return LOCK_MASTERY;
		}
		if (n.mentorFlag != 0L && !d.hasFlag(n.mentorFlag)) {
			return LOCK_MENTOR;
		}
		if (availablePoints(d) <= 0) {
			return LOCK_POINTS;
		}
		if (n.tpCost > 0 && d.trainingPoints < n.tpCost) {
			return LOCK_TP;
		}
		return OK;
	}

	public static boolean canSpend(SorcererData d, int tree, int local) {
		return lockReason(d, tree, local) == OK;
	}

	/** Custo em TP para redistribuir todos os Pontos de Habilidade no Survival. */
	public static final int RESPEC_TP_COST = 250;

	/** Compra 1 ranque do nó (validado no servidor). Deduz 1 Ponto de Habilidade + eventual TP. */
	public static boolean spend(SorcererData d, int globalIndex) {
		if (!validGlobal(globalIndex)) {
			return false;
		}
		int tree = globalIndex / NODES_PER_TREE;
		int local = globalIndex % NODES_PER_TREE;
		if (!canSpend(d, tree, local)) {
			return false;
		}
		NodeDef n = NODES[globalIndex];
		d.skillRanks[globalIndex]++;
		if (n.tpCost > 0) {
			d.trainingPoints -= n.tpCost;
		}
		// Auto-equipa habilidades ativas de slot no primeiro slot livre (Z X C V).
		if (n.activeTech >= 0 && d.skillRanks[globalIndex] == 1 && isSlottableActive(n.activeTech)) {
			autoEquipSlot(d, n.activeTech);
		}
		d.skillDirty = true;
		d.techDirty = true;
		d.markAttributesDirty();
		return true;
	}

	/** Verdadeiro se o jogador tem pontos gastos e TP suficiente para resetar as árvores no Survival. */
	public static boolean canRespec(SorcererData d) {
		return spentPoints(d) > 0 && d.trainingPoints >= RESPEC_TP_COST;
	}

	/** Redistribui todos os pontos das árvores pagando {@link #RESPEC_TP_COST} TP. */
	public static boolean respec(SorcererData d) {
		if (!canRespec(d)) {
			return false;
		}
		d.trainingPoints -= RESPEC_TP_COST;
		reset(d);
		return true;
	}

	public static void reset(SorcererData d) {
		for (int i = 0; i < TOTAL_NODES; i++) {
			d.skillRanks[i] = 0;
		}
		// Limpa slots que apontavam para técnicas ativas da árvore que deixaram de ser conhecidas.
		for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
			int t = d.slots[s];
			if (t != Techniques.NONE && !Techniques.knows(d, t)) {
				d.slots[s] = Techniques.NONE;
			}
		}
		d.skillDirty = true;
		d.techDirty = true;
		d.markAttributesDirty();
	}

	private static boolean isSlottableActive(int tech) {
		return tech != Techniques.REVERSE_TECHNIQUE && tech != Techniques.DOMAIN_EXPANSION;
	}

	private static void autoEquipSlot(SorcererData d, int tech) {
		for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
			if (d.slots[s] == tech) {
				return;
			}
		}
		for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
			if (d.slots[s] == Techniques.NONE) {
				d.slots[s] = (byte) tech;
				return;
			}
		}
	}

	// ---------- Consultas rápidas ----------

	public static boolean hasVitalSight(SorcererData d) {
		return d.skillRanks[NODE_VITAL_SIGHT] > 0;
	}

	public static boolean hasSimpleDomain(SorcererData d) {
		return d.skillRanks[NODE_SIMPLE_DOMAIN] > 0;
	}

	public static boolean hasReverseTechnique(SorcererData d) {
		return d.skillRanks[NODE_RCT_AWAKEN] > 0;
	}

	/** Verdadeiro se o jogador possui o nó Fluxo Constante (ativa/desativa Técnica Reversa com um toque). */
	public static boolean hasConstantFlow(SorcererData d) {
		return d.skillRanks[NODE_RCT_CONSTANT_FLOW] > 0;
	}

	public static boolean hasDomainExpansion(SorcererData d) {
		return d.skillRanks[NODE_DOMAIN_EXPANSION] > 0;
	}

	/** Verdadeiro se o jogador comprou o nó que libera a técnica ativa {@code tech}. */
	public static boolean hasActiveTech(SorcererData d, int tech) {
		for (int i = 0; i < TOTAL_NODES; i++) {
			if (NODES[i].activeTech == tech && d.skillRanks[i] > 0) {
				return true;
			}
		}
		return false;
	}

	/** Soma todos os bônus comprados em {@code out}. Chamado apenas em recomputeDerived. */
	public static void computeBonus(SorcererData d, float[] out) {
		for (int i = 0; i < EFFECT_COUNT; i++) {
			out[i] = 0f;
		}
		for (int i = 0; i < TOTAL_NODES; i++) {
			int r = d.skillRanks[i];
			if (r <= 0) {
				continue;
			}
			NodeDef n = NODES[i];
			if (n.effect1 >= 0) {
				out[n.effect1] += n.val1 * r;
			}
			if (n.effect2 >= 0) {
				out[n.effect2] += n.val2 * r;
			}
		}
	}

	public static boolean isPercent(int effect) {
		return switch (effect) {
			case IMPACT_WINDOW, IMPACT_REFUND, FOCUS_DURATION, REINFORCE_ATTRS, PARRY_WINDOW, GROUP_RANGE,
					RCT_UNLOCKED, RCT_AUTO_HEAL, RCT_CLEANSE, RCT_ALLY_RANGE, RCT_PULSE_RADIUS, RCT_CURSE_STUN,
					SIMPLE_DOMAIN_UNLOCKED, SIMPLE_DOMAIN_DURATION, DOMAIN_UNLOCKED, DOMAIN_RADIUS, DOMAIN_DURATION,
					VITAL_SIGHT, MELEE_REACH, MAX_HEALTH_FLAT, ACTIVE_UNLOCK, RCT_CONSTANT_FLOW -> false;
			default -> true;
		};
	}

	public static boolean isReduction(int effect) {
		return switch (effect) {
			case BLOCK_STAMINA, DAMAGE_TAKEN, GROUP_DEFENSE, RCT_COST, RCT_OVERLOAD_CUT,
					SIMPLE_DOMAIN_REDUCTION, DOMAIN_COOLDOWN, DOMAIN_OVERLOAD_CUT,
					MELEE_STAMINA_CUT, TECH_COST_CUT -> true;
			default -> false;
		};
	}

	public static boolean isToggleUnlock(int effect) {
		return effect == RCT_UNLOCKED || effect == RCT_AUTO_HEAL || effect == RCT_CURSE_STUN
				|| effect == RCT_CONSTANT_FLOW
				|| effect == SIMPLE_DOMAIN_UNLOCKED || effect == DOMAIN_UNLOCKED
				|| effect == VITAL_SIGHT || effect == ACTIVE_UNLOCK;
	}
}
