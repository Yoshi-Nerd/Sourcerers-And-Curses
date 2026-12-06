package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MissionBoardTest {
	private static SorcererData sorcerer(byte race, byte grade) {
		SorcererData d = new SorcererData();
		d.race = race;
		d.grade = grade;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		if (race != Origins.RESTRICTED) {
			d.setFlag(StoryFlags.CE_UNLOCKED, true);
		}
		return d;
	}

	@Test
	void deterministicRollBySeed() {
		SorcererData a = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		SorcererData b = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		long seed = MissionBoard.daySeed(12345L, 111L, 222L, 7L, 0);
		MissionBoard.rollDay(a, 7L, seed, MissionBoard.NONE);
		MissionBoard.rollDay(b, 7L, seed, MissionBoard.NONE);
		assertArrayEquals(a.boardType, b.boardType);
		assertArrayEquals(a.boardGrade, b.boardGrade);
		assertArrayEquals(a.boardMods, b.boardMods);
		assertArrayEquals(a.boardArg, b.boardArg);

		// Dia, UUID ou nonce diferentes produzem seeds diferentes.
		assertNotEquals(seed, MissionBoard.daySeed(12345L, 111L, 222L, 8L, 0));
		assertNotEquals(seed, MissionBoard.daySeed(12345L, 111L, 223L, 7L, 0));
		assertNotEquals(seed, MissionBoard.daySeed(12345L, 111L, 222L, 7L, 1));
	}

	@Test
	void gradeDistributionMatchesSpec() {
		int samples = 10_000;
		for (int pg = 0; pg < Grade.COUNT; pg++) {
			int below = 0;
			int same = 0;
			int above = 0;
			for (int i = 0; i < samples; i++) {
				int r = (int) Long.remainderUnsigned(MissionBoard.mix(i * 131L + pg * 17L + 1), 100);
				byte g = MissionBoard.rollGrade(pg, r);
				assertTrue(g >= pg - 1, "nunca 2 graus abaixo");
				assertTrue(g <= Math.min(Grade.SPECIAL, pg + 1), "nunca 2 graus acima ou acima de Especial");
				if (g < pg) {
					below++;
				} else if (g == pg) {
					same++;
				} else {
					above++;
				}
			}
			double pBelow = below / (double) samples;
			double pSame = same / (double) samples;
			double pAbove = above / (double) samples;
			if (pg == Grade.GRADE_4) {
				assertEquals(0.0, pBelow, 0.001);
				assertEquals(0.85, pSame, 0.02);
				assertEquals(0.15, pAbove, 0.02);
			} else if (pg == Grade.GRADE_3) {
				assertEquals(0.40, pBelow, 0.02);
				assertEquals(0.50, pSame, 0.02);
				assertEquals(0.10, pAbove, 0.02);
			} else if (pg == Grade.SPECIAL) {
				assertEquals(0.35, pBelow, 0.02);
				assertEquals(0.65, pSame, 0.02);
				assertEquals(0.0, pAbove, 0.001);
			} else {
				assertEquals(0.35, pBelow, 0.02);
				assertEquals(0.55, pSame, 0.02);
				assertEquals(0.10, pAbove, 0.02);
			}
		}
	}

	@Test
	void alwaysHasAtLeastOneCardAtPlayerGradeEvenAfterReroll() {
		for (int pg = 0; pg < Grade.COUNT; pg++) {
			SorcererData d = sorcerer(Origins.HUMAN, (byte) pg);
			for (int day = 0; day < 200; day++) {
				d.trainingPoints = 10_000;
				long seed = MissionBoard.daySeed(99L, 5L, 9L, day, 0);
				MissionBoard.rollDay(d, day, seed, MissionBoard.NONE);
				assertTrue(hasGrade(d, pg), "dia " + day + " grau " + pg);
				for (int slot = 0; slot < MissionBoard.OFFERS; slot++) {
					assertTrue(MissionBoard.reroll(d, slot, seed, false));
					assertTrue(hasGrade(d, pg), "após troca slot " + slot + " grau " + pg);
				}
			}
		}
	}

	private static boolean hasGrade(SorcererData d, int g) {
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			if (d.boardGrade[i] == g) {
				return true;
			}
		}
		return false;
	}

	@Test
	void trainingOnlyForGrade4WithEnergyAndNotRestricted() {
		SorcererData g3 = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		SorcererData restricted = sorcerer(Origins.RESTRICTED, Grade.GRADE_4);
		SorcererData g4 = sorcerer(Origins.HUMAN, Grade.GRADE_4);
		boolean sawTraining = false;
		for (int day = 0; day < 200; day++) {
			long seed = MissionBoard.daySeed(7L, 1L, 2L, day, 0);
			MissionBoard.rollDay(g3, day, seed, MissionBoard.NONE);
			MissionBoard.rollDay(restricted, day, seed, MissionBoard.NONE);
			MissionBoard.rollDay(g4, day, seed, MissionBoard.NONE);
			for (int i = 0; i < MissionBoard.OFFERS; i++) {
				assertNotEquals(MissionBoard.TRAINING, g3.boardType[i]);
				assertNotEquals(MissionBoard.TRAINING, restricted.boardType[i]);
				if (g4.boardType[i] == MissionBoard.TRAINING) {
					assertEquals(Grade.GRADE_4, g4.boardGrade[i]);
					sawTraining = true;
				}
			}
		}
		assertTrue(sawTraining, "Grau 4 deve poder receber Treino");
	}

	@Test
	void huntModifierCountMatchesGradeWithDistinctBits() {
		for (int g = 0; g < Grade.COUNT; g++) {
			for (int i = 0; i < 100; i++) {
				byte mask = MissionBoard.rollMods(g, MissionBoard.mix(g * 1000L + i));
				assertEquals(MissionBoard.MOD_COUNT_BY_GRADE[g], Integer.bitCount(mask & 0xFF));
				assertEquals(0, mask & ~0x0F, "só bits válidos");
			}
		}
	}

	@Test
	void rewardsScaleWithGradeTypeAndBelowPenalty() {
		assertEquals(150, MissionBoard.rewardXp(Grade.GRADE_4, MissionBoard.EXORCISM, Grade.GRADE_4));
		assertEquals(20, MissionBoard.rewardTp(Grade.GRADE_4, MissionBoard.EXORCISM, Grade.GRADE_4));
		// Abaixo do grau: ×0,6
		assertEquals(90, MissionBoard.rewardXp(Grade.GRADE_4, MissionBoard.EXORCISM, Grade.GRADE_3));
		assertEquals(12, MissionBoard.rewardTp(Grade.GRADE_4, MissionBoard.EXORCISM, Grade.GRADE_3));
		// Caçada ×1,3, Purificação ×1,15, Treino ×0,4
		assertEquals(Math.round(1500 * 1.3f), MissionBoard.rewardXp(Grade.GRADE_3, MissionBoard.HUNT, Grade.GRADE_3));
		assertEquals(Math.round(1500 * 1.15f), MissionBoard.rewardXp(Grade.GRADE_3, MissionBoard.PURIFY, Grade.GRADE_3));
		assertEquals(Math.round(150 * 0.4f), MissionBoard.rewardXp(Grade.GRADE_4, MissionBoard.TRAINING, Grade.GRADE_4));
		// Acima do grau: ×1,0
		assertEquals(1500, MissionBoard.rewardXp(Grade.GRADE_3, MissionBoard.EXORCISM, Grade.GRADE_4));
	}

	@Test
	void dailyBonusPaidOnceOnlyWhenAllThreeDone() {
		SorcererData d = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		long seed = MissionBoard.daySeed(1L, 2L, 3L, 1L, 0);
		MissionBoard.rollDay(d, 1L, seed, Grade.GRADE_3);
		int expectedTp = 0;
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			assertTrue(MissionBoard.accept(d, i));
			expectedTp += MissionBoard.rewardTp(d.boardGrade[i], d.boardType[i], d.grade);
			assertEquals(i, MissionBoard.complete(d));
		}
		assertTrue(d.boardBonusClaimed);
		assertEquals(expectedTp + MissionBoard.dailyBonusTp(Grade.GRADE_3), d.trainingPoints);

		// Se desistir de uma (SPENT), não paga bônus mesmo concluindo as outras duas.
		SorcererData d2 = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		MissionBoard.rollDay(d2, 1L, seed, Grade.GRADE_3);
		assertTrue(MissionBoard.accept(d2, 0));
		assertTrue(MissionBoard.abandon(d2));
		assertEquals(MissionBoard.SPENT, d2.boardState[0]);
		assertFalse(MissionBoard.accept(d2, 0));
		for (int i = 1; i < MissionBoard.OFFERS; i++) {
			assertTrue(MissionBoard.accept(d2, i));
			MissionBoard.complete(d2);
		}
		assertFalse(d2.boardBonusClaimed);
	}

	@Test
	void acceptAbandonRerollRulesAndCosts() {
		SorcererData d = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		long seed = MissionBoard.daySeed(5L, 6L, 7L, 2L, 0);
		MissionBoard.rollDay(d, 2L, seed, MissionBoard.NONE);

		// 1ª troca grátis
		assertEquals(0, MissionBoard.rerollCost(d));
		assertTrue(MissionBoard.reroll(d, 0, seed, false));
		assertEquals(1, d.boardRerolls);

		// 2ª troca custa (50 + 25*1) * 1 = 75 TP; sem TP falha sem alterar estado.
		assertEquals(75, MissionBoard.rerollCost(d));
		byte beforeType = d.boardType[1];
		assertFalse(MissionBoard.reroll(d, 1, seed, false));
		assertEquals(1, d.boardRerolls);
		assertEquals(beforeType, d.boardType[1]);

		d.trainingPoints = 75;
		assertTrue(MissionBoard.reroll(d, 1, seed, false));
		assertEquals(0, d.trainingPoints);
		assertEquals(2, d.boardRerolls);
		assertEquals(150, MissionBoard.rerollCost(d));

		// Só uma ativa por vez; não troca cartão ativo.
		assertTrue(MissionBoard.accept(d, 0));
		assertFalse(MissionBoard.accept(d, 1));
		assertFalse(MissionBoard.reroll(d, 0, seed, true));
		assertTrue(MissionBoard.abandon(d));
		assertFalse(MissionBoard.reroll(d, 0, seed, true));
	}

	@Test
	void shouldRollHandlesDayChangeBackwardAndActiveDelay() {
		SorcererData d = sorcerer(Origins.HUMAN, Grade.GRADE_4);
		assertTrue(MissionBoard.shouldRoll(d, 0L));
		MissionBoard.rollDay(d, 5L, 123L, MissionBoard.NONE);
		assertFalse(MissionBoard.shouldRoll(d, 5L));
		assertTrue(MissionBoard.shouldRoll(d, 6L));
		// /time set voltando o dia também dispara renovação.
		assertTrue(MissionBoard.shouldRoll(d, 2L));
		// Com missão ativa, a virada é adiada.
		assertTrue(MissionBoard.accept(d, 0));
		assertFalse(MissionBoard.shouldRoll(d, 6L));
		assertTrue(MissionBoard.abandon(d));
		assertTrue(MissionBoard.shouldRoll(d, 6L));
	}

	@Test
	void stagesProgressAndCurseOriginAllowed() {
		// Maldição Desperta: história bloqueada, mas quadro funciona.
		SorcererData curse = sorcerer(Origins.AWAKENED_CURSE, Grade.GRADE_4);
		assertFalse(Origins.canDoStory(curse));
		assertTrue(MissionBoard.available(curse));
		curse.boardDay = 1L;
		curse.boardType[0] = MissionBoard.HUNT;
		curse.boardGrade[0] = Grade.GRADE_4;
		curse.boardState[0] = MissionBoard.AVAILABLE;
		assertTrue(MissionBoard.accept(curse, 0));
		assertTrue(MissionBoard.needsAnchor(curse));
		MissionBoard.setAnchor(curse, 100, 64, 100);
		assertFalse(MissionBoard.needsAnchor(curse));
		assertEquals(Quests.NO_CHANGE, MissionBoard.checkState(curse, 0, 64, 0));
		assertEquals(Quests.OBJECTIVE_DONE, MissionBoard.checkState(curse, 100, 64, 100));
		assertTrue(MissionBoard.isInKillPhase(curse));
		assertEquals(Quests.NO_CHANGE, MissionBoard.onEvent(curse, Quests.KILL, Quests.TARGET_HOSTILE));
		assertEquals(Quests.QUEST_DONE, MissionBoard.onEvent(curse, Quests.KILL, Quests.TARGET_BOARD_HUNT));
		assertEquals(MissionBoard.DONE, curse.boardState[0]);
		assertTrue(curse.trainingPoints > 0);

		// História e quadro progridem juntos no mesmo evento sem interferir.
		SorcererData human = sorcerer(Origins.HUMAN, Grade.GRADE_4);
		assertTrue(Quests.forceStart(human, Quests.CH1_ESCORT));
		assertEquals(Quests.OBJECTIVE_DONE, Quests.onEvent(human, Quests.TALK, Quests.NPC_MAKI));
		human.boardDay = 1L;
		human.boardType[0] = MissionBoard.EXORCISM;
		human.boardGrade[0] = Grade.GRADE_4;
		human.boardState[0] = MissionBoard.AVAILABLE;
		assertTrue(MissionBoard.accept(human, 0));
		assertEquals(Quests.PROGRESS, Quests.onEvent(human, Quests.KILL, Quests.TARGET_HOSTILE));
		assertEquals(Quests.PROGRESS, MissionBoard.onEvent(human, Quests.KILL, Quests.TARGET_HOSTILE));
		assertEquals(1, human.questProgress[1]);
		assertEquals(1, human.boardProgress);
	}

	@Test
	void newMissionTypesDuelBarrierBountyAndResonanceWork() {
		SorcererData d = sorcerer(Origins.HUMAN, Grade.GRADE_3);
		d.boardDay = 1L;

		// 1) Maestria de Combate (Aparadas)
		d.boardType[0] = MissionBoard.DUEL_MASTERY;
		d.boardGrade[0] = Grade.GRADE_3;
		d.boardArg[0] = MissionBoard.DUEL_PARRY;
		d.boardState[0] = MissionBoard.AVAILABLE;
		assertTrue(MissionBoard.accept(d, 0));
		int neededParries = MissionBoard.activeStageCount(d);
		for (int i = 0; i < neededParries - 1; i++) {
			assertEquals(Quests.PROGRESS, MissionBoard.onEvent(d, Quests.PARRY, Quests.ANY));
		}
		assertEquals(Quests.QUEST_DONE, MissionBoard.onEvent(d, Quests.PARRY, Quests.ANY));
		assertEquals(MissionBoard.DONE, d.boardState[0]);

		// 2) Defesa de Barreira (chegar à área + sustentar dentro do raio por N segundos)
		d.boardType[1] = MissionBoard.BARRIER_HOLD;
		d.boardGrade[1] = Grade.GRADE_4;
		d.boardArg[1] = 0;
		d.boardState[1] = MissionBoard.AVAILABLE;
		assertTrue(MissionBoard.accept(d, 1));
		MissionBoard.setAnchor(d, 50, 64, 50);
		assertEquals(Quests.OBJECTIVE_DONE, MissionBoard.checkState(d, 50, 64, 50));
		assertTrue(MissionBoard.isInSurvivePhase(d));
		// Fora do raio não avança
		assertEquals(Quests.NO_CHANGE, MissionBoard.checkState(d, 90, 64, 90));
		int holdSecs = MissionBoard.activeStageCount(d);
		for (int s = 0; s < holdSecs - 1; s++) {
			assertEquals(Quests.PROGRESS, MissionBoard.checkState(d, 55, 64, 50));
		}
		assertEquals(Quests.QUEST_DONE, MissionBoard.checkState(d, 55, 64, 50));
		assertEquals(MissionBoard.DONE, d.boardState[1]);

		// 3) Caça de Grau (só conta hostis >= grau mínimo)
		d.boardType[2] = MissionBoard.GRADE_BOUNTY;
		d.boardGrade[2] = Grade.GRADE_2;
		d.boardArg[2] = Grade.GRADE_2;
		d.boardState[2] = MissionBoard.AVAILABLE;
		assertTrue(MissionBoard.accept(d, 2));
		assertEquals(Quests.NO_CHANGE, MissionBoard.onEvent(d, Quests.HIGH_GRADE_KILL, Grade.GRADE_3));
		int bountyCount = MissionBoard.activeStageCount(d);
		for (int i = 0; i < bountyCount - 1; i++) {
			assertEquals(Quests.PROGRESS, MissionBoard.onEvent(d, Quests.HIGH_GRADE_KILL, Grade.GRADE_2));
		}
		assertEquals(Quests.QUEST_DONE, MissionBoard.onEvent(d, Quests.HIGH_GRADE_KILL, Grade.GRADE_1));
		assertEquals(MissionBoard.DONE, d.boardState[2]);

		// 4) Corpo Restringido não recebe Prova de Ressonância (que exige EA)
		SorcererData restricted = sorcerer(Origins.RESTRICTED, Grade.GRADE_3);
		for (int day = 0; day < 100; day++) {
			MissionBoard.rollDay(restricted, day, MissionBoard.daySeed(3L, 4L, 5L, day, 0), MissionBoard.NONE);
			for (int i = 0; i < MissionBoard.OFFERS; i++) {
				assertNotEquals(MissionBoard.RESONANCE_TRIAL, restricted.boardType[i]);
			}
		}
	}
}
