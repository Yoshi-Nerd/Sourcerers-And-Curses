package com.sorcerersandcurses.logic;

/**
 * Sistema de Karma para feiticeiros (0 = Maligno ... 50 = Neutro ... 100 = Herói).
 * Lógica PURA, sem Minecraft, coberta por JUnit.
 *
 * Aplica-se a feiticeiros (não à Maldição Desperta). As 5 faixas dão benefícios pequenos e
 * servem de base para futuros caminhos de história e diálogos de NPCs.
 */
public final class Karma {
	public static final int MIN = 0;
	public static final int MAX = 100;
	public static final int DEFAULT = 50;

	public static final int EVIL = 0;
	public static final int DELINQUENT = 1;
	public static final int NEUTRAL = 2;
	public static final int RIGHTEOUS = 3;
	public static final int HERO = 4;
	public static final int TIER_COUNT = 5;

	public static final String[] TIER_KEYS = {"evil", "delinquent", "neutral", "righteous", "hero"};
	public static final int[] TIER_COLORS = {0xFFD93838, 0xFFE07845, 0xFFC8C2D0, 0xFF6BD48A, 0xFF3BE87A};

	// Fontes de alteração de Karma (documentadas em docs/BALANCEAMENTO.md).
	public static final int HOSTILE_KILL = 1;
	public static final int BOSS_KILL = 5;
	public static final int STORY_QUEST = 8;
	public static final int SCHOOL_SIDE_QUEST = 6;
	public static final int VILLAIN_SIDE_QUEST = -8;
	public static final int VILLAGER_KILL = -10;
	public static final int IRON_GOLEM_KILL = -15;
	public static final int ALLY_SORCERER_KILL = -20;

	// Benefícios por faixa.
	public static final float EVIL_DAMAGE_MULT = 1.06f;
	public static final float EVIL_HEALTH_REGEN_MULT = 0.95f;
	public static final float DELINQUENT_DAMAGE_MULT = 1.03f;
	public static final double DELINQUENT_SPEED_BONUS = 0.03;
	public static final float NEUTRAL_XP_MULT = 1.05f;
	public static final float RIGHTEOUS_DAMAGE_TAKEN = 0.95f;
	public static final float RIGHTEOUS_CE_REGEN = 1.05f;
	public static final float HERO_DAMAGE_TAKEN = 0.92f;
	public static final float HERO_CE_REGEN = 1.08f;
	public static final float HERO_HEALTH_REGEN_MULT = 1.05f;

	private Karma() {}

	public static int clamp(int value) {
		return Math.max(MIN, Math.min(MAX, value));
	}

	/** Karma se aplica a feiticeiros com personagem criado (não à Maldição Desperta). */
	public static boolean applies(SorcererData d) {
		return d.hasFlag(StoryFlags.ORIGIN_CHOSEN) && d.race != Origins.AWAKENED_CURSE;
	}

	public static boolean applies(byte race, boolean originChosen) {
		return originChosen && race != Origins.AWAKENED_CURSE;
	}

	public static int tier(int karma) {
		int k = clamp(karma);
		if (k < 20) {
			return EVIL;
		}
		if (k < 40) {
			return DELINQUENT;
		}
		if (k < 60) {
			return NEUTRAL;
		}
		return k < 80 ? RIGHTEOUS : HERO;
	}

	public static int tier(SorcererData d) {
		return tier(d.karma);
	}

	/** Alinhamento positivo (Íntegro ou Herói): acesso a rotas e NPCs da escola. */
	public static boolean isGood(SorcererData d) {
		return applies(d) && d.karma >= 60;
	}

	/** Alinhamento negativo (Delinquente ou Maligno): acesso a rotas e NPCs vilões. */
	public static boolean isEvil(SorcererData d) {
		return applies(d) && d.karma <= 39;
	}

	public static boolean isHero(SorcererData d) {
		return applies(d) && d.karma >= 80;
	}

	public static boolean isVillain(SorcererData d) {
		return applies(d) && d.karma <= 19;
	}

	/** Soma (ou subtrai) Karma se aplicável. Retorna true se o valor mudou. */
	public static boolean add(SorcererData d, int delta) {
		if (delta == 0 || !applies(d)) {
			return false;
		}
		return set(d, d.karma + delta);
	}

	/** Define o Karma diretamente (comandos/testes). Retorna true se o valor mudou. */
	public static boolean set(SorcererData d, int value) {
		int next = clamp(value);
		if (next == d.karma) {
			return false;
		}
		int oldTier = tier(d.karma);
		d.karma = next;
		d.markSheetDirty();
		if (tier(next) != oldTier) {
			d.markAttributesDirty();
		}
		return true;
	}

	public static float damageDealtMult(SorcererData d) {
		if (!applies(d)) {
			return 1f;
		}
		return switch (tier(d.karma)) {
			case EVIL -> EVIL_DAMAGE_MULT;
			case DELINQUENT -> DELINQUENT_DAMAGE_MULT;
			default -> 1f;
		};
	}

	public static float damageTakenMult(SorcererData d) {
		if (!applies(d)) {
			return 1f;
		}
		return switch (tier(d.karma)) {
			case RIGHTEOUS -> RIGHTEOUS_DAMAGE_TAKEN;
			case HERO -> HERO_DAMAGE_TAKEN;
			default -> 1f;
		};
	}

	public static float ceRegenMult(SorcererData d) {
		if (!applies(d)) {
			return 1f;
		}
		return switch (tier(d.karma)) {
			case RIGHTEOUS -> RIGHTEOUS_CE_REGEN;
			case HERO -> HERO_CE_REGEN;
			default -> 1f;
		};
	}

	public static float healthRegenMult(SorcererData d) {
		if (!applies(d)) {
			return 1f;
		}
		return switch (tier(d.karma)) {
			case EVIL -> EVIL_HEALTH_REGEN_MULT;
			case HERO -> HERO_HEALTH_REGEN_MULT;
			default -> 1f;
		};
	}

	public static double speedBonus(SorcererData d) {
		return applies(d) && tier(d.karma) == DELINQUENT ? DELINQUENT_SPEED_BONUS : 0.0;
	}

	public static float xpMult(SorcererData d) {
		return applies(d) && tier(d.karma) == NEUTRAL ? NEUTRAL_XP_MULT : 1f;
	}
}
