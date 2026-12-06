package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KarmaFameTest {
	private static SorcererData sorcerer(byte race) {
		SorcererData d = new SorcererData();
		d.race = race;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		return d;
	}

	@Test
	void karmaTiersBoundariesAndBenefits() {
		assertEquals(Karma.EVIL, Karma.tier(0));
		assertEquals(Karma.EVIL, Karma.tier(19));
		assertEquals(Karma.DELINQUENT, Karma.tier(20));
		assertEquals(Karma.DELINQUENT, Karma.tier(39));
		assertEquals(Karma.NEUTRAL, Karma.tier(40));
		assertEquals(Karma.NEUTRAL, Karma.tier(59));
		assertEquals(Karma.RIGHTEOUS, Karma.tier(60));
		assertEquals(Karma.RIGHTEOUS, Karma.tier(79));
		assertEquals(Karma.HERO, Karma.tier(80));
		assertEquals(Karma.HERO, Karma.tier(100));

		SorcererData d = sorcerer(Origins.HUMAN);
		assertEquals(Karma.DEFAULT, d.karma);
		assertEquals(Karma.NEUTRAL_XP_MULT, Karma.xpMult(d));
		assertEquals(1f, Karma.damageDealtMult(d));

		Karma.set(d, 10);
		assertTrue(Karma.isEvil(d));
		assertTrue(Karma.isVillain(d));
		assertEquals(Karma.EVIL_DAMAGE_MULT, Karma.damageDealtMult(d));
		assertEquals(Karma.EVIL_HEALTH_REGEN_MULT, Karma.healthRegenMult(d));

		Karma.set(d, 30);
		assertTrue(Karma.isEvil(d));
		assertFalse(Karma.isVillain(d));
		assertEquals(Karma.DELINQUENT_DAMAGE_MULT, Karma.damageDealtMult(d));
		assertEquals(Karma.DELINQUENT_SPEED_BONUS, Karma.speedBonus(d));

		Karma.set(d, 70);
		assertTrue(Karma.isGood(d));
		assertFalse(Karma.isHero(d));
		assertEquals(Karma.RIGHTEOUS_DAMAGE_TAKEN, Karma.damageTakenMult(d));
		assertEquals(Karma.RIGHTEOUS_CE_REGEN, Karma.ceRegenMult(d));

		Karma.set(d, 95);
		assertTrue(Karma.isGood(d));
		assertTrue(Karma.isHero(d));
		assertEquals(Karma.HERO_DAMAGE_TAKEN, Karma.damageTakenMult(d));
		assertEquals(Karma.HERO_CE_REGEN, Karma.ceRegenMult(d));
		assertEquals(Karma.HERO_HEALTH_REGEN_MULT, Karma.healthRegenMult(d));
	}

	@Test
	void karmaClampsAndSkipsAwakenedCurse() {
		SorcererData human = sorcerer(Origins.HUMAN);
		Karma.add(human, 999);
		assertEquals(Karma.MAX, human.karma);
		Karma.add(human, -999);
		assertEquals(Karma.MIN, human.karma);

		// Maldição Desperta não usa o Karma de feiticeiro.
		SorcererData curse = sorcerer(Origins.AWAKENED_CURSE);
		assertFalse(Karma.applies(curse));
		assertFalse(Karma.add(curse, 10));
		assertEquals(Karma.DEFAULT, curse.karma);
		assertEquals(1f, Karma.xpMult(curse));
		assertEquals(1f, Karma.damageDealtMult(curse));
	}

	@Test
	void storyQuestGrantsKarmaAndBoardGrantsFameNotKarma() {
		SorcererData d = sorcerer(Origins.HUMAN);
		assertTrue(Quests.forceStart(d, Quests.CH1_AWAKENING));
		Quests.complete(d);
		assertEquals(Karma.DEFAULT + Karma.STORY_QUEST, d.karma);

		int karmaBeforeBoard = d.karma;
		MissionBoard.rollDay(d, 1L, 123L, Grade.GRADE_4);
		assertTrue(MissionBoard.accept(d, 0));
		int expectedFame = MissionBoard.rewardFame(d.boardGrade[0], d.boardType[0], d.grade);
		MissionBoard.complete(d);
		assertEquals(karmaBeforeBoard, d.karma, "Quadro não altera Karma");
		assertEquals(expectedFame, d.fame, "Quadro concede Fama");
	}

	@Test
	void fameRanksAndThresholds() {
		assertEquals(0, Fame.rank(0));
		assertEquals(1, Fame.rank(50));
		assertEquals(2, Fame.rank(200));
		assertEquals(3, Fame.rank(600));
		assertEquals(4, Fame.rank(1500));
		assertEquals(5, Fame.rank(4000));
		assertEquals(50, Fame.nextThreshold(0));
		assertEquals(0, Fame.nextThreshold(4000));

		SorcererData d = sorcerer(Origins.HUMAN);
		assertFalse(Fame.add(d, 20));
		assertEquals(20, d.fame);
		assertTrue(Fame.add(d, 35), "cruzar 50 sobe de ranque");
		assertEquals(1, Fame.rank(d.fame));

		// Benefícios reais da Fama no Mission Board: Conhecido (200) -> 2 trocas grátis; Renomado (1500) -> +10% TP.
		assertEquals(1, Fame.freeRerolls(0));
		assertEquals(2, Fame.freeRerolls(200));
		assertEquals(0, MissionBoard.rerollCost(Grade.GRADE_3, 1, 200), "2ª troca grátis em Conhecido+");
		assertTrue(MissionBoard.rerollCost(Grade.GRADE_3, 2, 200) > 0, "3ª troca paga");
		assertEquals(1.0f, Fame.boardTpMult(200), 1e-6f);
		assertEquals(1.10f, Fame.boardTpMult(1500), 1e-6f);
		assertTrue(MissionBoard.rewardTp(Grade.GRADE_3, MissionBoard.EXORCISM, Grade.GRADE_3, 1500)
				> MissionBoard.rewardTp(Grade.GRADE_3, MissionBoard.EXORCISM, Grade.GRADE_3, 0));
	}
}
