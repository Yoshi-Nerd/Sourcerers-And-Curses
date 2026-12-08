package com.sorcerersandcurses.logic;

/**
 * Nível recomendado das missões (Fase Final, item 8). Tabela estática calculada uma vez na carga da
 * classe, por dificuldade: história, side-quests e graus do Quadro. Nada é alocado depois.
 *
 * <p>Nível recomendado = menor L em que o tempo para morrer (TTD) é ≥ 1,5 × o tempo para matar (TTK):
 * <ul>
 *   <li>Jogador de referência no nível L: {@link Progression#defaultPoints} + pontos de história das
 *   missões anteriores, divididos igualmente entre FOR/RES/AGI (com {@link Progression#effective}).
 *   Vida 20 + RES × 1,5; armadura base + por grau + RES × 0,15; golpe = arma de referência por grau +
 *   FOR × 0,22, ritmo 1,6 × (1 + AGI × 0,014); técnica física de referência a cada 4 s.</li>
 *   <li>Inimigo: chefe ou onda ({@link EnemyStats}), hostis naturais com {@link MobGrades} e
 *   {@link MobGrades#levelHealthScale}, vezes a vida e o dano da dificuldade, mais golpe especial e o
 *   DPS médio do Domínio (dano × duração / (duração + recarga)).</li>
 *   <li>Missão sem combate herda o nível da anterior na história (ou do objetivo LEVEL), então a
 *   tabela nunca desce na ordem dos capítulos.</li>
 * </ul>
 * Números do modelo em docs/BALANCEAMENTO.md.
 */
public final class RecommendedLevel {
	// ---- jogador de referência ----
	public static final float BASE_HEALTH = 20f;
	public static final float WEAPON_BASE = 6f;
	public static final float WEAPON_PER_GRADE = 4f;
	public static final float ARMOR_BASE = 2f;
	public static final float ARMOR_PER_GRADE = 4f;
	public static final float ATTACKS_PER_SECOND = 1.6f;
	/** Fração dos golpes do jogador que acertam. */
	public static final float PLAYER_HIT_RATE = 0.8f;
	/** Técnica física de referência: dano base e intervalo em segundos. */
	public static final float TECH_BASE = 10f;
	public static final float TECH_PERIOD = 4f;
	// ---- inimigo ----
	/** Fração dos golpes corpo a corpo do inimigo que acertam (bloqueio, esquiva, distância). */
	public static final float ENEMY_HIT_RATE = 0.15f;
	/** Golpe especial telegrafado: metade acerta. */
	public static final float SPECIAL_HIT_RATE = 0.5f;
	/** Inimigos de uma onda que atacam ao mesmo tempo. */
	public static final int MAX_CONCURRENT = 3;
	/** Contra ondas, golpes em área e técnicas de área rendem 1,5× o dano de um alvo só. */
	public static final float WAVE_AREA = 1.5f;
	/** Margem de segurança: TTD ≥ 1,5 × TTK. */
	public static final float SAFETY = 1.5f;
	public static final int MAX = Progression.MAX_LEVEL;

	private static final int D = Difficulty.COUNT;
	private static final int[][] STORY = new int[D][Quests.COUNT];
	private static final int[][] SIDE = new int[D][MentorQuests.COUNT];
	private static final int[][] BOARD = new int[D][Grade.COUNT];
	// Estado de história antes de cada missão (pontos e grau), na ordem STORY_ORDER.
	private static final int[] STORY_POINTS_BEFORE = new int[Quests.COUNT];
	private static final int[] GRADE_BEFORE = new int[Quests.COUNT];

	/** Grau mínimo dos hostis das side-quests de abate (-1 = sem combate, -2 = qualquer hostil). */
	private static final int ANY = -2;
	private static final int[] SIDE_KILL_GRADE = new int[MentorQuests.COUNT];
	/** Nível mínimo de cada side-quest (espelha MentorQuests.meetsRequirements). */
	private static final int[] SIDE_MIN_LEVEL = new int[MentorQuests.COUNT];

	static {
		java.util.Arrays.fill(SIDE_KILL_GRADE, -1);
		SIDE_KILL_GRADE[MentorQuests.RCT] = Grade.GRADE_3;
		SIDE_KILL_GRADE[MentorQuests.DOMAIN] = Grade.GRADE_1;
		SIDE_KILL_GRADE[MentorQuests.MEGUMI] = Grade.GRADE_3;
		SIDE_KILL_GRADE[MentorQuests.NOBARA] = ANY;
		SIDE_KILL_GRADE[MentorQuests.PANDA] = ANY;
		SIDE_KILL_GRADE[MentorQuests.GOJO_3] = Grade.GRADE_2;
		SIDE_KILL_GRADE[MentorQuests.YAGA_2] = ANY;
		SIDE_KILL_GRADE[MentorQuests.NANAMI_2] = Grade.GRADE_2;
		SIDE_KILL_GRADE[MentorQuests.JUNPEI_1] = ANY;
		SIDE_KILL_GRADE[MentorQuests.JUNPEI_3] = Grade.GRADE_2;
		SIDE_KILL_GRADE[MentorQuests.NEZUMI_2] = Grade.GRADE_1;
		SIDE_KILL_GRADE[MentorQuests.YAGA_ELITE] = Grade.GRADE_1;
		SIDE_KILL_GRADE[MentorQuests.KUROGANE_ELITE] = Grade.GRADE_1;

		java.util.Arrays.fill(SIDE_MIN_LEVEL, Quests.PROMOTION_LEVEL); // Capítulo 1 concluído
		SIDE_MIN_LEVEL[MentorQuests.SIMPLE] = 25;
		SIDE_MIN_LEVEL[MentorQuests.KUSAKABE_2] = 25;
		SIDE_MIN_LEVEL[MentorQuests.RCT] = 35;
		SIDE_MIN_LEVEL[MentorQuests.DOMAIN] = 50;
		SIDE_MIN_LEVEL[MentorQuests.GOJO] = 12;
		SIDE_MIN_LEVEL[MentorQuests.GOJO_2] = 18;
		SIDE_MIN_LEVEL[MentorQuests.GOJO_3] = 28;
		SIDE_MIN_LEVEL[MentorQuests.YAGA_2] = 14;
		SIDE_MIN_LEVEL[MentorQuests.SHOKO_2] = 15;
		SIDE_MIN_LEVEL[MentorQuests.YUKI_2] = 20;
		SIDE_MIN_LEVEL[MentorQuests.NANAMI_1] = 10;
		SIDE_MIN_LEVEL[MentorQuests.NANAMI_2] = 16;
		SIDE_MIN_LEVEL[MentorQuests.JUNPEI_3] = 16;
		SIDE_MIN_LEVEL[MentorQuests.KUROGANE_3] = 18;
		SIDE_MIN_LEVEL[MentorQuests.NEZUMI_2] = 24;
		SIDE_MIN_LEVEL[MentorQuests.YAGA_ELITE] = 25;
		SIDE_MIN_LEVEL[MentorQuests.KUROGANE_ELITE] = 25;

		int pts = 0;
		int grade = Grade.GRADE_4;
		for (int i = 0; i < Quests.STORY_ORDER.length; i++) {
			int q = Quests.STORY_ORDER[i];
			STORY_POINTS_BEFORE[q] = pts;
			GRADE_BEFORE[q] = grade;
			pts += Quests.storyPoints(q);
			Quests.Quest def = Quests.get(q);
			if (def.grade != Quests.NONE) {
				grade = Math.max(grade, def.grade);
			}
		}
		for (int diff = 0; diff < D; diff++) {
			buildStory(diff);
			buildSide(diff);
			buildBoard(diff);
		}
	}

	private RecommendedLevel() {}

	public static int story(int difficulty, int quest) {
		return Quests.valid(quest) ? STORY[Difficulty.clamp(difficulty)][quest] : 1;
	}

	public static int side(int difficulty, int id) {
		return MentorQuests.valid(id) ? SIDE[Difficulty.clamp(difficulty)][id] : 1;
	}

	public static int board(int difficulty, int grade) {
		return BOARD[Difficulty.clamp(difficulty)][Grade.clamp(grade)];
	}

	/** Cor do rótulo: verde (nível do jogador ≥ recomendado), amarelo (até 3 abaixo), vermelho. */
	public static int color(int playerLevel, int recommended) {
		if (playerLevel >= recommended) {
			return 0xFF55FF55;
		}
		return playerLevel >= recommended - 3 ? 0xFFFFDD55 : 0xFFFF5555;
	}

	// ---------- construção da tabela ----------

	private static void buildStory(int diff) {
		int floor = 1;
		for (int i = 0; i < Quests.STORY_ORDER.length; i++) {
			int q = Quests.STORY_ORDER[i];
			Quests.Quest def = Quests.get(q);
			int rec = floor;
			for (int o = 0; o < def.objectives(); o++) {
				if (def.type[o] == Quests.LEVEL) {
					rec = Math.max(rec, def.arg[o]);
				}
			}
			int combat = storyCombat(diff, q, def);
			rec = Math.max(rec, combat);
			STORY[diff][q] = Math.min(MAX, rec);
			floor = STORY[diff][q];
		}
	}

	private static int storyCombat(int diff, int q, Quests.Quest def) {
		int g = GRADE_BEFORE[q];
		int pts = STORY_POINTS_BEFORE[q];
		switch (def.spawn) {
			case Quests.SPAWN_CURSES -> {
				int count = Quests.curseCount(q);
				if (def.chapter >= 2) {
					boolean ch3 = Quests.isChapter3(q);
					return solve(diff, g, pts, ch3 ? EnemyStats.CH3_WAVE_HEALTH : EnemyStats.CH2_WAVE_HEALTH,
							ch3 ? EnemyStats.CH3_WAVE_DAMAGE : EnemyStats.CH2_WAVE_DAMAGE,
							ch3 ? EnemyStats.CH3_WAVE_ARMOR : EnemyStats.CH2_WAVE_ARMOR, count, 0, 0f, 0f, 0, 0, false);
				}
				return solve(diff, g, pts, EnemyStats.LESSER_HEALTH, EnemyStats.LESSER_DAMAGE, EnemyStats.LESSER_ARMOR,
						count, 0, 0f, 0f, 0, 0, false);
			}
			case Quests.SPAWN_BOSS -> {
				return solve(diff, g, pts, EnemyStats.BEARER_HEALTH, EnemyStats.BEARER_DAMAGE, EnemyStats.LESSER_ARMOR, 1,
						EnemyStats.BEARER_SPECIAL_COOLDOWN, EnemyStats.BEARER_WAVE_MULT, 0f, 0, 0, false);
			}
			case Quests.SPAWN_GYM_BOSS -> {
				return solve(diff, g, pts, EnemyStats.GYM_HEALTH, EnemyStats.GYM_DAMAGE, EnemyStats.LESSER_ARMOR, 1,
						EnemyStats.GYM_SPECIAL_COOLDOWN, EnemyStats.GYM_SPECIAL_MULT, 0f, 0, 0, false);
			}
			case Quests.SPAWN_MAHITO -> {
				return solve(diff, g, pts, EnemyStats.MAHITO_HEALTH, EnemyStats.MAHITO_DAMAGE, EnemyStats.MAHITO_ARMOR, 1,
						EnemyStats.MAHITO_SPECIAL_COOLDOWN, EnemyStats.MAHITO_SPECIAL_MULT, EnemyStats.MAHITO_DOMAIN_DAMAGE,
						EnemyStats.MAHITO_DOMAIN_DURATION, EnemyStats.MAHITO_DOMAIN_COOLDOWN, false);
			}
			case Quests.SPAWN_HANAMI -> {
				return solve(diff, g, pts, EnemyStats.HANAMI_HEALTH, EnemyStats.HANAMI_DAMAGE, EnemyStats.HANAMI_ARMOR, 1,
						EnemyStats.HANAMI_SPECIAL_COOLDOWN, EnemyStats.HANAMI_SPECIAL_MULT, EnemyStats.HANAMI_DOMAIN_DAMAGE,
						EnemyStats.HANAMI_DOMAIN_DURATION, EnemyStats.HANAMI_DOMAIN_COOLDOWN, false);
			}
			default -> {
			}
		}
		int best = 1;
		for (int o = 0; o < def.objectives(); o++) {
			if (def.type[o] == Quests.KILL && def.arg[o] == Quests.TARGET_HOSTILE) {
				best = Math.max(best, natural(diff, g, pts, g));
			} else if (def.type[o] == Quests.HIGH_GRADE_KILL) {
				best = Math.max(best, natural(diff, g, pts, def.arg[o]));
			}
		}
		return best;
	}

	private static void buildSide(int diff) {
		for (int id = 0; id < MentorQuests.COUNT; id++) {
			int floor = SIDE_MIN_LEVEL[id];
			int rec = floor;
			int kill = SIDE_KILL_GRADE[id];
			if (kill != -1) {
				int q = storyQuestAtLevel(diff, floor);
				int g = GRADE_BEFORE[q];
				rec = Math.max(rec, natural(diff, g, STORY_POINTS_BEFORE[q], kill == ANY ? g : kill));
			}
			SIDE[diff][id] = Math.min(MAX, rec);
		}
	}

	private static void buildBoard(int diff) {
		int floor = 1;
		for (int g = 0; g < Grade.COUNT; g++) {
			int pts = storyPointsAtGrade(g);
			int rec = solve(diff, g, pts, MissionBoard.huntHealth(g), MissionBoard.huntDamage(g), EnemyStats.LESSER_ARMOR,
					1, 0, 0f, 0f, 0, 0, false);
			BOARD[diff][g] = Math.min(MAX, Math.max(Math.max(floor, levelAtGrade(diff, g)), rec));
			floor = BOARD[diff][g];
		}
	}

	/** Última missão da história com nível recomendado ≤ L (estado de pontos/grau nesse ponto). */
	private static int storyQuestAtLevel(int diff, int level) {
		int last = Quests.STORY_ORDER[0];
		for (int i = 0; i < Quests.STORY_ORDER.length; i++) {
			int q = Quests.STORY_ORDER[i];
			if (STORY[diff][q] > level) {
				break;
			}
			last = q;
		}
		return last;
	}

	/**
	 * Nível em que a história entrega o grau g (nível recomendado da missão de promoção); acima do
	 * último grau da história, o nível mínimo do grau ({@link Grade#minLevel}).
	 */
	private static int levelAtGrade(int diff, int g) {
		if (g <= Grade.GRADE_4) {
			return 1;
		}
		for (int i = 0; i < Quests.STORY_ORDER.length; i++) {
			int q = Quests.STORY_ORDER[i];
			if (Quests.get(q).grade == g) {
				return STORY[diff][q];
			}
		}
		return Grade.minLevel(g);
	}

	/** Pontos de história quando o jogador chega ao grau g (fim da missão que o promove). */
	private static int storyPointsAtGrade(int g) {
		int pts = 0;
		for (int i = 0; i < Quests.STORY_ORDER.length; i++) {
			int q = Quests.STORY_ORDER[i];
			if (GRADE_BEFORE[q] >= g) {
				return STORY_POINTS_BEFORE[q];
			}
			pts = STORY_POINTS_BEFORE[q] + Quests.storyPoints(q);
		}
		return pts;
	}

	private static int natural(int diff, int grade, int pts, int mobGrade) {
		return solve(diff, grade, pts, EnemyStats.NATURAL_HEALTH * MobGrades.healthMult(mobGrade),
				EnemyStats.NATURAL_DAMAGE * MobGrades.damageMult(mobGrade),
				EnemyStats.NATURAL_ARMOR + MobGrades.armorBonus(mobGrade), 1, 0, 0f, 0f, 0, 0, true);
	}

	/**
	 * Menor nível em que o jogador de referência (grau, pontos de história) vence com folga.
	 * {@code levelScaled}: hostil natural, cuja vida e dano crescem com o nível do jogador.
	 */
	static int solve(int diff, int grade, int storyPts, double health, double damage, double armor, int count,
			int specialCooldown, float specialMult, float domainDamage, int domainDuration, int domainCooldown,
			boolean levelScaled) {
		float hpMult = Difficulty.ENEMY_HP[diff];
		float dmgMult = Difficulty.ENEMY_DAMAGE[diff];
		for (int level = 1; level <= MAX; level++) {
			int share = Progression.defaultPoints(level, grade) + storyPts;
			float attr = Progression.effective(share / 3);
			float hp = BASE_HEALTH + attr * (float) AttrFormulas.RES_HEALTH;
			float armorP = ARMOR_BASE + ARMOR_PER_GRADE * grade + attr * (float) AttrFormulas.RES_ARMOR;
			float melee = WEAPON_BASE + WEAPON_PER_GRADE * grade + attr * (float) AttrFormulas.FOR_ATTACK_DAMAGE;
			float aps = ATTACKS_PER_SECOND * (1f + attr * (float) AttrFormulas.AGI_ATTACK_SPEED);
			float phys = 1f + attr * TechniqueDamage.PHYS_PER_FOR + attr * TechniqueDamage.PHYS_PER_AGI;
			float eArmor = (float) armor;
			float dps = reduce(melee, eArmor) * aps * PLAYER_HIT_RATE + reduce(TECH_BASE * phys, eArmor) / TECH_PERIOD;

			double eHealth = health * hpMult;
			double eDamage = damage * dmgMult;
			if (levelScaled) {
				eHealth *= MobGrades.levelHealthScale(level);
				eDamage *= MobGrades.levelDamageScale(level);
			}
			if (count > 1) {
				dps *= WAVE_AREA;
			}
			float ttk = (float) (eHealth * count) / dps;
			float eDps = reduce((float) eDamage, armorP) * ENEMY_HIT_RATE * Math.min(count, MAX_CONCURRENT);
			if (specialCooldown > 0) {
				eDps += reduce((float) eDamage * specialMult, armorP) / (specialCooldown / 20f) * SPECIAL_HIT_RATE;
			}
			if (domainDuration > 0) {
				eDps += domainDamage * dmgMult * domainDuration / (float) (domainDuration + domainCooldown);
			}
			float ttd = hp / Math.max(0.001f, eDps);
			if (ttd >= SAFETY * ttk) {
				return level;
			}
		}
		return MAX;
	}

	/** Redução de dano da armadura vanilla (sem resistência de armadura). */
	static float reduce(float damage, float armor) {
		float cut = Math.min(20f, Math.max(armor / 5f, armor - damage / 2f));
		return damage * (1f - cut / 25f);
	}
}
