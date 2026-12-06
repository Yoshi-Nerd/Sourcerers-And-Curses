package com.sorcerersandcurses.logic;

/**
 * Loja do Arsenal da Escola Jujutsu (gerenciada por Maki Zenin): lógica PURA sem Minecraft.
 * Usa Ienes (¥) ganhos nas missões do Quadro, Side-Quests, Sparring e Eventos + ranque de Fama
 * para comprar Ferramentas Amaldiçoadas, o Uniforme da Escola Jujutsu, utilidades e Reforjas.
 */
public final class ArsenalShop {
	public static final int KATANA = 0;
	public static final int CHAIN = 1;
	public static final int WAR_FAN = 2;
	public static final int STAFF = 3;
	public static final int SPEAR = 4;
	public static final int HEADBAND = 5;
	public static final int JACKET = 6;
	public static final int PANTS = 7;
	public static final int BOOTS = 8;
	public static final int RETURN_TALISMAN = 9;
	public static final int GOLDEN_APPLE = 10;
	public static final int TRAINING_DUMMY = 11;
	public static final int SLAUGHTER_DEMON = 12;
	public static final int RATIO_CLEAVER = 13;
	public static final int PLAYFUL_CLOUD = 14;
	public static final int DRAGON_BONE = 15;
	public static final int SOUL_KATANA = 16;
	public static final int COUNT = 17;

	public static final int CAT_ALL = 0;
	public static final int CAT_WEAPONS = 1;
	public static final int CAT_UNIFORM = 2;
	public static final int CAT_ITEMS = 3;
	public static final int CAT_COUNT = 4;
	public static final String[] CAT_KEYS = {"all", "weapons", "uniform", "items"};

	public static final int OK = 0;
	public static final int LOCK_FAME = 1;
	public static final int LOCK_YEN = 2;

	public static final String[] ITEM_KEYS = {
			"item.sorcerers.cursed_katana",
			"item.sorcerers.cursed_chain",
			"item.sorcerers.war_fan",
			"item.sorcerers.cursed_staff",
			"item.sorcerers.inverted_spear",
			"item.sorcerers.jujutsu_headband",
			"item.sorcerers.jujutsu_jacket",
			"item.sorcerers.jujutsu_pants",
			"item.sorcerers.jujutsu_boots",
			"item.sorcerers.return_talisman",
			"item.minecraft.golden_apple",
			"item.sorcerers.training_dummy_spawn_egg",
			"item.sorcerers.slaughter_demon",
			"item.sorcerers.ratio_cleaver",
			"item.sorcerers.playful_cloud",
			"item.sorcerers.dragon_bone",
			"item.sorcerers.soul_katana"
	};

	public static final String[] DESC_KEYS = {
			"arsenal.sorcerers.desc.katana",
			"arsenal.sorcerers.desc.chain",
			"arsenal.sorcerers.desc.war_fan",
			"arsenal.sorcerers.desc.staff",
			"arsenal.sorcerers.desc.spear",
			"arsenal.sorcerers.desc.headband",
			"arsenal.sorcerers.desc.jacket",
			"arsenal.sorcerers.desc.pants",
			"arsenal.sorcerers.desc.boots",
			"arsenal.sorcerers.desc.talisman",
			"arsenal.sorcerers.desc.golden_apple",
			"arsenal.sorcerers.desc.dummy",
			"arsenal.sorcerers.desc.slaughter_demon",
			"arsenal.sorcerers.desc.ratio_cleaver",
			"arsenal.sorcerers.desc.playful_cloud",
			"arsenal.sorcerers.desc.dragon_bone",
			"arsenal.sorcerers.desc.soul_katana"
	};

	/** Custo em Ienes (¥) de cada item do Arsenal. */
	public static final int[] YEN_COST = {
			600, 750, 1400, 1800, 3500,
			450, 900, 750, 500,
			250, 350, 800,
			550, 2200, 4200, 4600, 7500
	};
	/** Ranque mínimo de Fama (0=Desconhecido, 1=Promissor, 2=Conhecido, 3=Respeitado, 4=Renomado). */
	public static final int[] MIN_FAME_RANK = {
			0, 0, 1, 2, 3,
			0, 1, 1, 0,
			0, 1, 1,
			0, 2, 3, 3, 4
	};

	/** Ajuste de preço (%) por faixa de Karma: Maligno, Delinquente, Neutro, Íntegro, Herói. */
	public static final int[] KARMA_PRICE_PCT = {25, 12, 0, -5, -10};
	/** Desconto (%) por ranque de Fama: Respeitado −5, Renomado −8, Lendário −10. */
	public static final int[] FAME_PRICE_PCT = {0, 0, 0, -5, -8, -10};
	/** Teto da soma Karma + Fama: nunca menos de −20% nem mais de +25%. */
	public static final int MIN_PRICE_PCT = -20;
	public static final int MAX_PRICE_PCT = 25;

	/** Custo em Ienes (¥) para reforjar uma Ferramenta Amaldiçoada do nível atual (0..3 → +1..+4). */
	public static final int[] REFORGE_COST_YEN = {500, 1200, 2500, 5000};

	private ArsenalShop() {}

	public static boolean valid(int id) {
		return id >= 0 && id < COUNT;
	}

	public static int categoryOf(int id) {
		if ((id >= KATANA && id <= SPEAR) || (id >= SLAUGHTER_DEMON && id <= SOUL_KATANA)) {
			return CAT_WEAPONS;
		}
		if (id >= HEADBAND && id <= BOOTS) {
			return CAT_UNIFORM;
		}
		return CAT_ITEMS;
	}

	/** Modificador total (%) da Maki para este jogador: Karma (se aplicável) + Fama, com teto. */
	public static int priceModPct(SorcererData d) {
		int pct = FAME_PRICE_PCT[Fame.rank(d.fame)];
		if (Karma.applies(d)) {
			pct += KARMA_PRICE_PCT[Karma.tier(d)];
		}
		return Math.max(MIN_PRICE_PCT, Math.min(MAX_PRICE_PCT, pct));
	}

	/** Aplica o modificador a um preço base (arredondado). */
	public static int adjust(SorcererData d, int base) {
		return base <= 0 ? 0 : Math.max(1, (base * (100 + priceModPct(d)) + 50) / 100);
	}

	/** Preço final em Ienes do item para este jogador (o que a loja mostra e cobra). */
	public static int price(SorcererData d, int id) {
		return valid(id) ? adjust(d, YEN_COST[id]) : 0;
	}

	public static int reforgePrice(SorcererData d, int currentLevel) {
		return adjust(d, reforgeCost(currentLevel));
	}

	public static int lockReason(SorcererData d, int id) {
		if (!valid(id)) {
			return LOCK_FAME;
		}
		if (Fame.rank(d.fame) < MIN_FAME_RANK[id]) {
			return LOCK_FAME;
		}
		if (d.yen < price(d, id)) {
			return LOCK_YEN;
		}
		return OK;
	}

	public static boolean canBuy(SorcererData d, int id) {
		return lockReason(d, id) == OK;
	}

	/** Efetua o débito em Ienes (¥) se todos os requisitos forem cumpridos. */
	public static boolean tryPurchase(SorcererData d, int id) {
		if (!canBuy(d, id)) {
			return false;
		}
		d.addYen(-price(d, id));
		return true;
	}

	public static int reforgeCost(int currentLevel) {
		if (currentLevel < 0 || currentLevel >= REFORGE_COST_YEN.length) {
			return 0;
		}
		return REFORGE_COST_YEN[currentLevel];
	}

	public static boolean tryPayReforge(SorcererData d, int currentLevel) {
		int cost = reforgePrice(d, currentLevel);
		if (cost <= 0 || d.yen < cost) {
			return false;
		}
		d.addYen(-cost);
		return true;
	}
}
