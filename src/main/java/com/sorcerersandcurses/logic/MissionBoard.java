package com.sorcerersandcurses.logic;

/**
 * Quadro de Missões (Fase 4.5): lógica PURA, sem Minecraft, coberta por JUnit.
 *
 * Três missões diárias por jogador, renovadas quando o dia do mundo muda (dayTime / 24000).
 * O sorteio é determinístico por (seed do mundo, UUID, dia, nonce) e escala com o grau do jogador.
 *
 * Todos os ids abaixo fazem parte do formato salvo: NUNCA reordene, só acrescente no fim.
 */
public final class MissionBoard {
	public static final int OFFERS = 3;
	public static final int NONE = -1;

	// Tipos de missão (formato salvo: só acrescente).
	public static final byte EXORCISM = 0;
	public static final byte HUNT = 1;
	public static final byte PURIFY = 2;
	public static final byte TRAINING = 3;
	public static final byte DUEL_MASTERY = 4;
	public static final byte BARRIER_HOLD = 5;
	public static final byte GRADE_BOUNTY = 6;
	public static final byte RESONANCE_TRIAL = 7;
	public static final int TYPE_COUNT = 8;
	public static final String[] TYPE_KEYS = {
			"exorcism", "hunt", "purify", "training",
			"duel", "barrier", "bounty", "resonance"
	};

	// Modificadores de Caçada em bits (formato salvo: só acrescente).
	public static final byte MOD_SWIFT = 1;
	public static final byte MOD_ARMORED = 2;
	public static final byte MOD_VAMPIRIC = 4;
	public static final byte MOD_EXPLOSIVE = 8;
	public static final int MOD_COUNT = 4;
	public static final String[] MOD_KEYS = {"swift", "armored", "vampiric", "explosive"};
	public static final int[] MOD_COUNT_BY_GRADE = {1, 1, 2, 2, 3, 4};

	// Estado de cada cartão (formato salvo: só acrescente).
	public static final byte AVAILABLE = 0;
	public static final byte ACTIVE = 1;
	public static final byte DONE = 2;
	public static final byte SPENT = 3;
	public static final int STATE_COUNT = 4;

	// Subtipos de Treino (boardArg).
	public static final byte TRAIN_TECHNIQUE = 0;
	public static final byte TRAIN_REINFORCE = 1;

	// Subtipos de Maestria de Combate (boardArg para DUEL_MASTERY).
	public static final byte DUEL_PARRY = 0;
	public static final byte DUEL_DODGE = 1;
	public static final byte DUEL_COMBO = 2;
	public static final byte DUEL_HEAVY = 3;
	public static final int DUEL_SUBTYPES = 4;

	// Subtipos de Prova de Ressonância (boardArg para RESONANCE_TRIAL).
	public static final byte RESONANCE_IMPACT = 0;
	public static final byte RESONANCE_TECHNIQUE = 1;
	public static final byte RESONANCE_REINFORCE = 2;
	public static final int RESONANCE_SUBTYPES = 3;

	// Constantes de balanceamento (espelhadas em docs/BALANCEAMENTO.md).
	public static final long TICKS_PER_DAY = 24000L;
	public static final int ANCHOR_DISTANCE = 48;
	public static final int REACH_RADIUS = 8;
	public static final int BARRIER_RADIUS = 14;
	public static final float BELOW_GRADE_MULT = 0.6f;
	public static final float ABOVE_GRADE_MULT = 1.0f;
	public static final float DAILY_BONUS_MULT = 1.5f;
	/** Custo em diamantes para reiniciar as 3 missões diárias do quadro. */
	public static final int DIAMOND_RESET_COST = 2;

	public static final int[] XP_BASE = {150, 1500, 4500, 10000, 18000, 28000};
	public static final int[] TP_BASE = {20, 50, 100, 180, 280, 400};
	/** Pagamento base em Ienes (¥) por grau do cartão (Grau 4 .. Especial). */
	public static final int[] YEN_BASE = {250, 600, 1400, 3000, 6000, 12000};
	public static final float[] TYPE_MULT = {1.0f, 1.3f, 1.15f, 0.4f, 1.1f, 1.25f, 1.2f, 1.05f};

	// Atributos dos mobs do quadro.
	public static final double HUNT_SCALE = 1.3;
	public static final double SWIFT_SPEED_MULT = 1.35;
	public static final double ARMORED_KB_RESIST = 0.5;
	public static final float VAMPIRIC_HEAL_FRAC = 0.25f;

	private MissionBoard() {}

	public static boolean validSlot(int slot) {
		return slot >= 0 && slot < OFFERS;
	}

	public static boolean validType(int type) {
		return type >= 0 && type < TYPE_COUNT;
	}

	public static boolean validState(int state) {
		return state >= 0 && state < STATE_COUNT;
	}

	/** Quadro disponível para qualquer personagem já criado, inclusive Maldição Desperta. */
	public static boolean available(SorcererData d) {
		return d.hasFlag(StoryFlags.ORIGIN_CHOSEN);
	}

	/** Treino usa técnicas/reforço: só aparece para Grau 4 com energia desperta e não Corpo Restringido. */
	public static boolean allowsTraining(SorcererData d) {
		return Grade.clamp(d.grade) == Grade.GRADE_4 && allowsCeMissions(d);
	}

	/** Verdadeiro se o jogador usa Energia Amaldiçoada (técnicas/reforço/impacto). */
	public static boolean allowsCeMissions(SorcererData d) {
		return d.race != Origins.RESTRICTED
				&& (d.hasFlag(StoryFlags.CE_UNLOCKED) || d.race == Origins.AWAKENED_CURSE);
	}

	/** Grau mínimo exigido na Caça de Grau para um cartão do grau informado. */
	public static byte bountyMinGrade(int cardGrade) {
		int g = Grade.clamp(cardGrade);
		if (g <= Grade.GRADE_3) {
			return Grade.GRADE_3;
		}
		return g == Grade.GRADE_2 ? Grade.GRADE_2 : Grade.GRADE_1;
	}

	public static long dayOf(long dayTime) {
		return Math.floorDiv(dayTime, TICKS_PER_DAY);
	}

	/** Deve renovar quando o dia mudou (inclusive via /time set), exceto com missão ativa (adiado). */
	public static boolean shouldRoll(SorcererData d, long day) {
		return available(d) && day != d.boardDay && d.boardActive == NONE;
	}

	// ---------- fórmulas de combate e recompensa ----------

	public static double huntHealth(int grade) {
		int g = Grade.clamp(grade);
		return 60.0 * (1.0 + 1.4 * g + 0.35 * g * g);
	}

	public static double huntDamage(int grade) {
		return 6.0 + 3.2 * Grade.clamp(grade);
	}

	public static double armoredArmor(int grade) {
		return 8.0 + 3.0 * Grade.clamp(grade);
	}

	public static float explosivePower(int grade) {
		return 2.0f + 0.35f * Grade.clamp(grade);
	}

	public static double remnantHealth(int grade) {
		int g = Grade.clamp(grade);
		return 28.0 * (1.0 + 0.9 * g + 0.15 * g * g);
	}

	public static double remnantDamage(int grade) {
		return 4.0 + 2.2 * Grade.clamp(grade);
	}

	public static float gradeMult(int cardGrade, int playerGrade) {
		int cg = Grade.clamp(cardGrade);
		int pg = Grade.clamp(playerGrade);
		if (cg < pg) {
			return BELOW_GRADE_MULT;
		}
		return cg > pg ? ABOVE_GRADE_MULT : 1.0f;
	}

	public static int rewardXp(int cardGrade, byte type, int playerGrade) {
		int g = Grade.clamp(cardGrade);
		int t = validType(type) ? type : EXORCISM;
		return Math.max(1, Math.round(XP_BASE[g] * TYPE_MULT[t] * gradeMult(g, playerGrade)));
	}

	public static int rewardTp(int cardGrade, byte type, int playerGrade) {
		return rewardTp(cardGrade, type, playerGrade, 0);
	}

	public static int rewardTp(int cardGrade, byte type, int playerGrade, int fame) {
		int g = Grade.clamp(cardGrade);
		int t = validType(type) ? type : EXORCISM;
		return Math.max(1, Math.round(TP_BASE[g] * TYPE_MULT[t] * gradeMult(g, playerGrade) * Fame.boardTpMult(fame)));
	}

	public static int dailyBonusTp(int playerGrade) {
		return Math.round(TP_BASE[Grade.clamp(playerGrade)] * DAILY_BONUS_MULT);
	}

	public static int rewardYen(int cardGrade, byte type, int playerGrade) {
		int g = Grade.clamp(cardGrade);
		int t = validType(type) ? type : EXORCISM;
		return Math.max(10, Math.round(YEN_BASE[g] * TYPE_MULT[t] * gradeMult(g, playerGrade)));
	}

	public static int dailyBonusYen(int playerGrade) {
		return Math.round(YEN_BASE[Grade.clamp(playerGrade)] * DAILY_BONUS_MULT);
	}

	public static int rewardFame(int cardGrade, byte type, int playerGrade) {
		return Fame.boardReward(cardGrade, type, playerGrade);
	}

	public static int dailyBonusFame(int playerGrade) {
		return Fame.dailyBonus(playerGrade);
	}

	/** Trocas grátis por dia dependem da Fama (1 padrão; 2 em Conhecido+); pagas custam (50 + 25×grau) × k TP. */
	public static int rerollCost(SorcererData d) {
		return rerollCost(d.grade, d.boardRerolls, d.fame);
	}

	public static int rerollCost(int playerGrade, int rerollsUsed) {
		return rerollCost(playerGrade, rerollsUsed, 0);
	}

	public static int rerollCost(int playerGrade, int rerollsUsed, int fame) {
		int paidIndex = rerollsUsed - (Fame.freeRerolls(fame) - 1);
		if (paidIndex <= 0) {
			return 0;
		}
		return (50 + 25 * Grade.clamp(playerGrade)) * paidIndex;
	}

	public static int doneCount(byte[] states) {
		int n = 0;
		for (int i = 0; i < OFFERS; i++) {
			if (states[i] == DONE) {
				n++;
			}
		}
		return n;
	}

	// ---------- estágios derivados (zero alocação) ----------

	public static int stages(byte type) {
		return (type == HUNT || type == PURIFY || type == BARRIER_HOLD) ? 2 : 1;
	}

	public static byte stageType(byte type, byte arg, int stage) {
		return switch (type) {
			case EXORCISM -> Quests.KILL;
			case HUNT, PURIFY -> stage == 0 ? Quests.REACH : Quests.KILL;
			case TRAINING -> arg == TRAIN_REINFORCE ? Quests.REINFORCE_HIT : Quests.TECHNIQUE;
			case DUEL_MASTERY -> switch (arg) {
				case DUEL_DODGE -> Quests.DODGE;
				case DUEL_COMBO -> Quests.COMBO;
				case DUEL_HEAVY -> Quests.HEAVY_HIT;
				default -> Quests.PARRY;
			};
			case BARRIER_HOLD -> stage == 0 ? Quests.REACH : Quests.SURVIVE_ZONE;
			case GRADE_BOUNTY -> Quests.HIGH_GRADE_KILL;
			case RESONANCE_TRIAL -> switch (arg) {
				case RESONANCE_TECHNIQUE -> Quests.TECHNIQUE;
				case RESONANCE_REINFORCE -> Quests.REINFORCE_HIT;
				default -> Quests.IMPACT_HIT;
			};
			default -> Quests.KILL;
		};
	}

	public static int stageArg(byte type, byte arg, int stage) {
		return switch (type) {
			case EXORCISM, TRAINING, DUEL_MASTERY, RESONANCE_TRIAL -> Quests.ANY;
			case HUNT -> stage == 0 ? REACH_RADIUS : Quests.TARGET_BOARD_HUNT;
			case PURIFY -> stage == 0 ? REACH_RADIUS : Quests.TARGET_BOARD_CURSE;
			case BARRIER_HOLD -> stage == 0 ? REACH_RADIUS : BARRIER_RADIUS;
			case GRADE_BOUNTY -> Grade.clamp(arg);
			default -> Quests.ANY;
		};
	}

	public static int stageCount(byte type, byte grade, byte arg, int stage) {
		int g = Grade.clamp(grade);
		return switch (type) {
			case EXORCISM -> 8 + 4 * g;
			case HUNT -> 1;
			case PURIFY -> stage == 0 ? 1 : (4 + g);
			case TRAINING -> arg == TRAIN_REINFORCE ? 15 : 10;
			case DUEL_MASTERY -> switch (arg) {
				case DUEL_DODGE -> 4 + 2 * g;
				case DUEL_COMBO -> 4 + 2 * g;
				case DUEL_HEAVY -> 5 + 2 * g;
				default -> 3 + g;
			};
			case BARRIER_HOLD -> stage == 0 ? 1 : (15 + 5 * g);
			case GRADE_BOUNTY -> 3 + g;
			case RESONANCE_TRIAL -> switch (arg) {
				case RESONANCE_TECHNIQUE -> 12 + 4 * g;
				case RESONANCE_REINFORCE -> 15 + 5 * g;
				default -> 2 + g;
			};
			default -> 1;
		};
	}

	public static byte activeStageType(SorcererData d) {
		if (!validSlot(d.boardActive)) {
			return Quests.NONE;
		}
		int s = d.boardActive;
		return stageType(d.boardType[s], d.boardArg[s], d.boardStage);
	}

	public static int activeStageArg(SorcererData d) {
		if (!validSlot(d.boardActive)) {
			return Quests.NONE;
		}
		int s = d.boardActive;
		return stageArg(d.boardType[s], d.boardArg[s], d.boardStage);
	}

	public static int activeStageCount(SorcererData d) {
		if (!validSlot(d.boardActive)) {
			return 0;
		}
		int s = d.boardActive;
		return stageCount(d.boardType[s], d.boardGrade[s], d.boardArg[s], d.boardStage);
	}

	public static boolean needsAnchor(SorcererData d) {
		return validSlot(d.boardActive) && activeStageType(d) == Quests.REACH && !d.boardAnchorSet;
	}

	public static void setAnchor(SorcererData d, int x, int y, int z) {
		d.boardAnchorX = x;
		d.boardAnchorY = y;
		d.boardAnchorZ = z;
		d.boardAnchorSet = true;
		d.boardDirty = true;
	}

	public static boolean isInKillPhase(SorcererData d) {
		if (!validSlot(d.boardActive)) {
			return false;
		}
		byte t = d.boardType[d.boardActive];
		return (t == HUNT || t == PURIFY) && d.boardStage == 1;
	}

	public static boolean isInSurvivePhase(SorcererData d) {
		return validSlot(d.boardActive) && d.boardType[d.boardActive] == BARRIER_HOLD && d.boardStage == 1;
	}

	// ---------- sorteio determinístico (SplitMix64) ----------

	public static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
		z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
		return z ^ (z >>> 31);
	}

	public static long daySeed(long worldSeed, long uuidMsb, long uuidLsb, long day, int nonce) {
		return mix(worldSeed ^ mix(uuidMsb) ^ mix(uuidLsb * 31L)
				^ mix(day * 0x9e3779b97f4a7c15L) ^ mix(nonce * 0x517cc1b727220a95L));
	}

	public static long offerSeed(long daySeed, int slot, int rerollIndex) {
		return mix(daySeed ^ ((long) (slot + 1) * 0x9e3779b97f4a7c15L)
				^ ((long) (rerollIndex + 1) * 0xbf58476d1ce4e5b9L));
	}

	private static int bound(long seed, int max) {
		return (int) Long.remainderUnsigned(seed, max);
	}

	/** Grau do cartão dado o grau do jogador e um inteiro 0..99. */
	public static byte rollGrade(int playerGrade, int r0_99) {
		int g = Grade.clamp(playerGrade);
		if (g == Grade.GRADE_4) {
			return (byte) (r0_99 < 85 ? Grade.GRADE_4 : Grade.GRADE_3);
		}
		if (g == Grade.GRADE_3) {
			if (r0_99 < 40) {
				return Grade.GRADE_4;
			}
			return (byte) (r0_99 < 90 ? Grade.GRADE_3 : Grade.GRADE_2);
		}
		if (g == Grade.SPECIAL) {
			return (byte) (r0_99 < 35 ? Grade.SEMI_SPECIAL : Grade.SPECIAL);
		}
		if (r0_99 < 35) {
			return (byte) (g - 1);
		}
		return (byte) (r0_99 < 90 ? g : g + 1);
	}

	public static byte rollType(int playerGrade, int cardGrade, boolean allowTraining, int r0_99) {
		return rollType(playerGrade, cardGrade, allowTraining, true, r0_99);
	}

	public static byte rollType(int playerGrade, int cardGrade, boolean allowTraining, boolean allowCe, int r0_99) {
		if (allowTraining && Grade.clamp(playerGrade) == Grade.GRADE_4 && Grade.clamp(cardGrade) == Grade.GRADE_4) {
			if (r0_99 < 16) return EXORCISM;
			if (r0_99 < 30) return HUNT;
			if (r0_99 < 44) return PURIFY;
			if (r0_99 < 58) return DUEL_MASTERY;
			if (r0_99 < 70) return BARRIER_HOLD;
			if (r0_99 < 80) return GRADE_BOUNTY;
			if (r0_99 < 90) return allowCe ? RESONANCE_TRIAL : DUEL_MASTERY;
			return TRAINING;
		}
		if (r0_99 < 16) return EXORCISM;
		if (r0_99 < 32) return HUNT;
		if (r0_99 < 46) return PURIFY;
		if (r0_99 < 62) return DUEL_MASTERY;
		if (r0_99 < 76) return BARRIER_HOLD;
		if (r0_99 < 88) return GRADE_BOUNTY;
		return allowCe ? RESONANCE_TRIAL : DUEL_MASTERY;
	}

	/** Escolhe MOD_COUNT_BY_GRADE[grade] modificadores distintos sem alocar. */
	public static byte rollMods(int cardGrade, long seed) {
		int needed = MOD_COUNT_BY_GRADE[Grade.clamp(cardGrade)];
		int mask = 0;
		int remaining = MOD_COUNT;
		long s = seed;
		for (int i = 0; i < needed; i++) {
			s = mix(s);
			int pick = bound(s, remaining);
			for (int bit = 0; bit < MOD_COUNT; bit++) {
				if ((mask & (1 << bit)) == 0) {
					if (pick == 0) {
						mask |= 1 << bit;
						break;
					}
					pick--;
				}
			}
			remaining--;
		}
		return (byte) mask;
	}

	public static void rollOffer(SorcererData d, int slot, long seed, int gradeOverride) {
		long s1 = mix(seed);
		byte grade = gradeOverride != NONE ? (byte) Grade.clamp(gradeOverride) : rollGrade(d.grade, bound(s1, 100));
		long s2 = mix(s1);
		byte type = rollType(d.grade, grade, allowsTraining(d), allowsCeMissions(d), bound(s2, 100));
		long s3 = mix(s2);
		byte mods = type == HUNT ? rollMods(grade, s3) : 0;
		byte arg = switch (type) {
			case TRAINING -> (byte) bound(mix(s3), 2);
			case DUEL_MASTERY -> (byte) bound(mix(s3), DUEL_SUBTYPES);
			case GRADE_BOUNTY -> bountyMinGrade(grade);
			case RESONANCE_TRIAL -> (byte) bound(mix(s3), RESONANCE_SUBTYPES);
			default -> 0;
		};
		d.boardGrade[slot] = grade;
		d.boardType[slot] = type;
		d.boardMods[slot] = mods;
		d.boardArg[slot] = arg;
	}

	/** Sorteia as 3 ofertas do dia, preferindo tipos distintos e garantindo ao menos 1 no grau do jogador. */
	public static void rollDay(SorcererData d, long day, long daySeed, int gradeOverride) {
		int playerGrade = Grade.clamp(d.grade);
		boolean hasPlayerGrade = false;
		for (int i = 0; i < OFFERS; i++) {
			for (int attempt = 0; attempt < 5; attempt++) {
				rollOffer(d, i, offerSeed(daySeed, i, attempt), gradeOverride);
				boolean dup = false;
				for (int prev = 0; prev < i; prev++) {
					if (d.boardType[prev] == d.boardType[i]) {
						dup = true;
						break;
					}
				}
				if (!dup) {
					break;
				}
			}
			d.boardState[i] = AVAILABLE;
			if (d.boardGrade[i] == playerGrade) {
				hasPlayerGrade = true;
			}
		}
		if (gradeOverride == NONE && !hasPlayerGrade) {
			rollOffer(d, 0, mix(offerSeed(daySeed, 0, 0) ^ 0x55AA55AA55AA55AAL), playerGrade);
		}
		d.boardDay = day;
		d.boardActive = NONE;
		d.boardStage = 0;
		d.boardProgress = 0;
		d.boardAnchorSet = false;
		d.boardRerolls = 0;
		d.boardBonusClaimed = false;
		d.boardReconcileTick = 0;
		d.boardDirty = true;
	}

	/**
	 * Grau do jogador mudou: re-sorteia só as ofertas AVAILABLE para o grau novo (ACTIVE/DONE/SPENT intactas,
	 * sem gastar trocas) e garante ao menos 1 AVAILABLE no grau do jogador.
	 * @return quantas ofertas foram re-sorteadas
	 */
	public static int refreshForGrade(SorcererData d, long daySeed) {
		int playerGrade = Grade.clamp(d.grade);
		int changed = 0;
		boolean hasPlayerGrade = false;
		int firstAvailable = NONE;
		for (int i = 0; i < OFFERS; i++) {
			if (d.boardState[i] != AVAILABLE) {
				continue;
			}
			if (firstAvailable == NONE) {
				firstAvailable = i;
			}
			for (int attempt = 0; attempt < 5; attempt++) {
				rollOffer(d, i, offerSeed(daySeed, i, attempt), NONE);
				boolean dup = false;
				for (int other = 0; other < OFFERS; other++) {
					if (other != i && (other < i || d.boardState[other] != AVAILABLE) && d.boardType[other] == d.boardType[i]) {
						dup = true;
						break;
					}
				}
				if (!dup) {
					break;
				}
			}
			if (d.boardGrade[i] == playerGrade) {
				hasPlayerGrade = true;
			}
			changed++;
		}
		if (firstAvailable != NONE && !hasPlayerGrade) {
			rollOffer(d, firstAvailable, mix(offerSeed(daySeed, firstAvailable, 0) ^ 0x55AA55AA55AA55AAL), playerGrade);
		}
		if (changed > 0) {
			d.boardDirty = true;
		}
		return changed;
	}

	// ---------- ações do jogador ----------

	public static boolean accept(SorcererData d, int slot) {
		if (!available(d) || !validSlot(slot) || d.boardActive != NONE || d.boardState[slot] != AVAILABLE) {
			return false;
		}
		d.boardActive = slot;
		d.boardState[slot] = ACTIVE;
		d.boardStage = 0;
		d.boardProgress = 0;
		d.boardAnchorSet = false;
		d.boardReconcileTick = 0;
		d.boardDirty = true;
		return true;
	}

	/** Desiste da missão ativa: o cartão fica SPENT até o próximo amanhecer. */
	public static boolean abandon(SorcererData d) {
		if (!validSlot(d.boardActive)) {
			return false;
		}
		d.boardState[d.boardActive] = SPENT;
		d.boardActive = NONE;
		d.boardStage = 0;
		d.boardProgress = 0;
		d.boardAnchorSet = false;
		d.boardReconcileTick = 0;
		d.boardDirty = true;
		return true;
	}

	/**
	 * Troca uma oferta AVAILABLE. Quando free == false, a 1ª troca do dia é grátis e as demais custam TP.
	 * Preserva a garantia de ao menos 1 oferta no grau do jogador.
	 */
	public static boolean reroll(SorcererData d, int slot, long daySeed, boolean free) {
		if (!available(d) || !validSlot(slot) || d.boardState[slot] != AVAILABLE) {
			return false;
		}
		int cost = free ? 0 : rerollCost(d);
		if (cost > 0 && d.trainingPoints < cost) {
			return false;
		}
		if (!free) {
			if (cost > 0) {
				d.trainingPoints -= cost;
				d.markSheetDirty();
			}
			d.boardRerolls++;
		}
		int playerGrade = Grade.clamp(d.grade);
		boolean otherMatches = false;
		for (int i = 0; i < OFFERS; i++) {
			if (i != slot && d.boardGrade[i] == playerGrade) {
				otherMatches = true;
				break;
			}
		}
		int gradeOverride = otherMatches ? NONE : playerGrade;
		byte prevType = d.boardType[slot];
		byte prevGrade = d.boardGrade[slot];
		byte prevMods = d.boardMods[slot];
		byte prevArg = d.boardArg[slot];
		int salt = d.boardRerolls + 1;
		for (int attempt = 0; attempt < 4; attempt++) {
			rollOffer(d, slot, offerSeed(daySeed, slot, salt * 8 + attempt), gradeOverride);
			if (d.boardType[slot] != prevType || d.boardGrade[slot] != prevGrade
					|| d.boardMods[slot] != prevMods || d.boardArg[slot] != prevArg) {
				break;
			}
		}
		d.boardDirty = true;
		return true;
	}

	// ---------- progresso ----------

	public static int onEvent(SorcererData d, int type, int arg) {
		if (!validSlot(d.boardActive)) {
			return Quests.NO_CHANGE;
		}
		byte expected = activeStageType(d);
		int expectedArg = activeStageArg(d);
		if (expected != type) {
			return Quests.NO_CHANGE;
		}
		if (expected == Quests.HIGH_GRADE_KILL) {
			if (arg < expectedArg) {
				return Quests.NO_CHANGE;
			}
		} else if (expectedArg != Quests.ANY && expectedArg != arg) {
			return Quests.NO_CHANGE;
		}
		return advance(d);
	}

	public static int checkState(SorcererData d, double x, double y, double z) {
		if (!validSlot(d.boardActive) || !d.boardAnchorSet) {
			return Quests.NO_CHANGE;
		}
		byte stType = activeStageType(d);
		if (stType != Quests.REACH && stType != Quests.SURVIVE_ZONE) {
			return Quests.NO_CHANGE;
		}
		int radius = activeStageArg(d);
		double dx = x - (d.boardAnchorX + 0.5);
		double dz = z - (d.boardAnchorZ + 0.5);
		boolean in = dx * dx + dz * dz <= (double) radius * radius
				&& Math.abs(y - d.boardAnchorY) <= Quests.ANCHOR_HEIGHT;
		return in ? advance(d) : Quests.NO_CHANGE;
	}

	private static int advance(SorcererData d) {
		int target = activeStageCount(d);
		d.boardProgress++;
		d.boardDirty = true;
		if (d.boardProgress < target) {
			return Quests.PROGRESS;
		}
		int totalStages = stages(d.boardType[d.boardActive]);
		if (d.boardStage + 1 < totalStages) {
			d.boardStage++;
			d.boardProgress = 0;
			return Quests.OBJECTIVE_DONE;
		}
		complete(d);
		return Quests.QUEST_DONE;
	}

	/**
	 * Conclui a missão ativa do quadro: dá XP, TP e bônus diário se todas as 3 estiverem DONE.
	 * Loot e mensagens ficam com BoardEvents.
	 * @return índice concluído (0..2), ou NONE
	 */
	public static int complete(SorcererData d) {
		int slot = d.boardActive;
		if (!validSlot(slot)) {
			return NONE;
		}
		int xp = rewardXp(d.boardGrade[slot], d.boardType[slot], d.grade);
		int tp = rewardTp(d.boardGrade[slot], d.boardType[slot], d.grade, d.fame);
		int yenGain = rewardYen(d.boardGrade[slot], d.boardType[slot], d.grade);
		int fameGain = rewardFame(d.boardGrade[slot], d.boardType[slot], d.grade);
		Progression.grantXp(d, xp);
		d.trainingPoints += tp;
		d.gainYen(yenGain);
		Fame.grant(d, fameGain);
		d.boardState[slot] = DONE;
		d.boardActive = NONE;
		d.boardStage = 0;
		d.boardProgress = 0;
		d.boardAnchorSet = false;
		d.boardReconcileTick = 0;
		if (!d.boardBonusClaimed && doneCount(d.boardState) == OFFERS) {
			d.boardBonusClaimed = true;
			d.trainingPoints += dailyBonusTp(d.grade);
			d.gainYen(dailyBonusYen(d.grade));
			Fame.grant(d, dailyBonusFame(d.grade));
		}
		d.boardDirty = true;
		d.markSheetDirty();
		return slot;
	}

	public static int forceComplete(SorcererData d) {
		return complete(d);
	}

	/** Zera o quadro (comando reset): força ressorteio no próximo passo. */
	public static void reset(SorcererData d) {
		d.boardDay = -1L;
		d.boardNonce = 0;
		for (int i = 0; i < OFFERS; i++) {
			d.boardType[i] = 0;
			d.boardGrade[i] = 0;
			d.boardMods[i] = 0;
			d.boardArg[i] = 0;
			d.boardState[i] = AVAILABLE;
		}
		d.boardActive = NONE;
		d.boardStage = 0;
		d.boardProgress = 0;
		d.boardAnchorSet = false;
		d.boardRerolls = 0;
		d.boardBonusClaimed = false;
		d.boardReconcileTick = 0;
		d.boardDirty = true;
	}
}
