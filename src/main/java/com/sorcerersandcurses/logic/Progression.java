package com.sorcerersandcurses.logic;

/**
 * Regras de progressão: curva de XP, retorno decrescente dos atributos e custo de TP.
 * Tudo pré-calculado ou aritmética pura: nenhuma alocação.
 */
public final class Progression {
	public static final int MAX_LEVEL = 100;
	public static final int POINTS_PER_LEVEL = 3;
	public static final int POINTS_PER_PROMOTION = 2;
	public static final int STARTING_POINTS = 3;
	/** Teto de uma compra em lote, para um pacote nunca virar um laço longo. */
	public static final int MAX_BULK = 1000;

	/** XP_TO_NEXT[n] = XP para ir do nível n ao n+1. Índice 0 e 100 não são usados (0). */
	private static final int[] XP_TO_NEXT = new int[MAX_LEVEL + 1];

	static {
		for (int level = 1; level < MAX_LEVEL; level++) {
			XP_TO_NEXT[level] = (int) Math.round(100.0 * Math.pow(level, 1.6));
		}
	}

	private Progression() {}

	/** XP de personagem por abate (hotfix 2): max(3, vida máxima ÷ 2,5), teto 60; chefes ×3, teto 300. */
	public static final int KILL_XP_MIN = 3;
	public static final int KILL_XP_CAP = 60;
	public static final float KILL_XP_HEALTH_DIV = 2.5f;
	public static final int BOSS_XP_MULT = 3;
	public static final int BOSS_XP_CAP = 300;
	/** Mobs gerados por Mob Spawner concedem 25% do XP normal (anti-farm). */
	public static final float SPAWNER_XP_MULT = 0.25f;

	public static int killXp(float maxHealth, boolean boss) {
		return killXp(maxHealth, boss, false);
	}

	public static int killXp(float maxHealth, boolean boss, boolean fromSpawner) {
		int base = Math.max(KILL_XP_MIN, Math.round(Math.max(0f, maxHealth) / KILL_XP_HEALTH_DIV));
		int raw = boss ? Math.min(BOSS_XP_CAP, base * BOSS_XP_MULT) : Math.min(KILL_XP_CAP, base);
		return fromSpawner ? Math.max(1, Math.round(raw * SPAWNER_XP_MULT)) : raw;
	}

	public static int xpToNext(int level) {
		return level < 1 || level >= MAX_LEVEL ? 0 : XP_TO_NEXT[level];
	}

	/**
	 * Valor efetivo de um atributo: 100% até 50 pontos, 60% de 51 a 100, 30% acima de 100.
	 */
	public static float effective(int points) {
		if (points <= 50) {
			return Math.max(points, 0);
		}
		if (points <= 100) {
			return 50f + (points - 50) * 0.6f;
		}
		return 80f + (points - 100) * 0.3f;
	}

	/** Custo em TP do próximo ponto comprado: 100 + 20 × pontos já comprados. */
	public static int tpCostForNext(int purchased) {
		return 100 + 20 * purchased;
	}

	/** Multiplicador fixo do Talismã da Fortuna enquanto houver tempo de bônus. */
	public static final float XP_BOOST_MULT = 2.0f;

	/** XP de jogo já com os multiplicadores (dificuldade × reforço), arredondado. Sem lookup: valores em cache no SorcererData. */
	public static int scaledXp(SorcererData d, int base) {
		if (base <= 0) {
			return 0;
		}
		float mult = d.diffXpMult * (d.xpBoostTicks > 0 ? XP_BOOST_MULT : 1f);
		return Math.max(1, Math.round(base * mult));
	}

	/**
	 * XP de jogo (abates, missões, Quadro, Cortina, Sparring, Santuários): aplica dificuldade e reforço.
	 * {@link #addXp} fica bruto para comandos.
	 * @return quantos níveis foram ganhos
	 */
	public static int grantXp(SorcererData d, int base) {
		return addXp(d, scaledXp(d, base));
	}

	/**
	 * Soma XP e sobe de nível quantas vezes couber. Cada nível dá POINTS_PER_LEVEL pontos.
	 * @return quantos níveis foram ganhos
	 */
	public static int addXp(SorcererData d, int amount) {
		if (amount <= 0 || d.level >= MAX_LEVEL) {
			return 0;
		}
		long xp = (long) d.xp + amount;
		int gained = 0;
		while (d.level < MAX_LEVEL && xp >= XP_TO_NEXT[d.level]) {
			xp -= XP_TO_NEXT[d.level];
			d.level++;
			gained++;
		}
		d.xp = d.level >= MAX_LEVEL ? 0 : (int) Math.min(xp, Integer.MAX_VALUE);
		if (gained > 0) {
			d.unspentPoints += gained * POINTS_PER_LEVEL + humanBonus(d, d.level - gained, d.level);
			d.markSheetDirty();
		}
		return gained;
	}

	/**
	 * Define o nível diretamente (comando de debug). Recalcula os pontos livres como se o
	 * jogador tivesse subido normalmente, preservando os pontos já distribuídos por nível.
	 */
	public static void setLevel(SorcererData d, int level) {
		int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
		int delta = (clamped - d.level) * POINTS_PER_LEVEL + humanBonus(d, d.level, clamped);
		d.level = clamped;
		d.xp = 0;
		d.unspentPoints = Math.max(0, d.unspentPoints + delta);
		d.markSheetDirty();
	}

	/** Humano com a origem escolhida: +1 ponto a cada 10 níveis (negativo ao descer de nível). */
	private static int humanBonus(SorcererData d, int from, int to) {
		if (d.race != Origins.HUMAN || !d.hasFlag(StoryFlags.ORIGIN_CHOSEN)) {
			return 0;
		}
		return Origins.humanBonusPoints(to) - Origins.humanBonusPoints(from);
	}

	/** Gasta um ponto livre (de nível) num atributo. */
	public static boolean allocate(SorcererData d, int attr) {
		return allocate(d, attr, 1) == 1;
	}

	/**
	 * Gasta até {@code amount} pontos livres num atributo ({@code amount <= 0} = todos).
	 * @return quantos pontos foram gastos
	 */
	public static int allocate(SorcererData d, int attr, int amount) {
		if (!Attr.valid(attr) || d.unspentPoints <= 0) {
			return 0;
		}
		int n = amount <= 0 ? d.unspentPoints : Math.min(amount, d.unspentPoints);
		d.unspentPoints -= n;
		d.attributes[attr] += n;
		d.markAttributesDirty();
		return n;
	}

	/** Compra um ponto de atributo com Pontos de Treino. */
	public static boolean buyWithTp(SorcererData d, int attr) {
		return buyWithTp(d, attr, 1) == 1;
	}

	/**
	 * Compra até {@code amount} pontos com TP ({@code amount <= 0} = quantos couberem).
	 * O custo cresce a cada ponto comprado.
	 * @return quantos pontos foram comprados
	 */
	public static int buyWithTp(SorcererData d, int attr, int amount) {
		if (!Attr.valid(attr)) {
			return 0;
		}
		int limit = amount <= 0 ? MAX_BULK : Math.min(amount, MAX_BULK);
		int bought = 0;
		while (bought < limit) {
			int cost = tpCostForNext(d.purchasedPoints);
			if (d.trainingPoints < cost) {
				break;
			}
			d.trainingPoints -= cost;
			d.purchasedPoints++;
			d.attributes[attr]++;
			bought++;
		}
		if (bought > 0) {
			d.markAttributesDirty();
		}
		return bought;
	}

	/** Quantos pontos dá para comprar agora com o TP disponível (para a Ficha). */
	public static int affordablePoints(int trainingPoints, int purchased) {
		int n = 0;
		int tp = trainingPoints;
		while (n < MAX_BULK) {
			int cost = tpCostForNext(purchased + n);
			if (tp < cost) {
				break;
			}
			tp -= cost;
			n++;
		}
		return n;
	}

	/**
	 * Pontos livres padrão de um personagem novo neste nível e grau (sem raça nem clã): os iniciais,
	 * os de cada nível e os de cada promoção. Usado pelo Selo do Renascimento.
	 */
	public static int defaultPoints(int level, int grade) {
		return STARTING_POINTS + (Math.max(1, level) - 1) * POINTS_PER_LEVEL + Math.max(0, grade) * POINTS_PER_PROMOTION;
	}

	/** Promove ou rebaixa o grau. Cada promoção dá POINTS_PER_PROMOTION pontos livres. */
	public static void setGrade(SorcererData d, int grade) {
		int target = Grade.clamp(grade);
		if (target > d.grade) {
			d.unspentPoints += (target - d.grade) * POINTS_PER_PROMOTION;
		}
		if (target != d.grade) {
			d.boardGradeDirty = true;
		}
		d.grade = (byte) target;
		d.markSheetDirty();
	}
}
