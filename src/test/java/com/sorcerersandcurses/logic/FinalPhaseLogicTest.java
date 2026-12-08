package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Fase Final, Etapa 1: XP de jogo com multiplicadores e refresh do Quadro por grau. */
class FinalPhaseLogicTest {
	@Test
	void grantXpAppliesDifficultyAndBoost() {
		SorcererData d = new SorcererData();
		assertEquals(100, Progression.scaledXp(d, 100));
		d.diffXpMult = 1.5f;
		assertEquals(150, Progression.scaledXp(d, 100));
		d.xpBoostTicks = 20;
		assertEquals(300, Progression.scaledXp(d, 100), "reforço ×2 multiplica separado da dificuldade");
		d.diffXpMult = 0.8f;
		d.xpBoostTicks = 0;
		assertEquals(8, Progression.scaledXp(d, 10));
		assertEquals(1, Progression.scaledXp(d, 1), "nunca zera um ganho positivo");
		assertEquals(0, Progression.scaledXp(d, 0));
		SorcererData raw = new SorcererData();
		raw.diffXpMult = 0.8f;
		Progression.addXp(raw, 50);
		assertEquals(50, raw.xp, "addXp fica bruto (comandos)");
		Progression.grantXp(raw, 10);
		assertEquals(58, raw.xp);
	}

	@Test
	void difficultyMultipliersMatchSpec() {
		assertArrayEquals(new float[] {1.5f, 1.0f, 0.8f, 0.8f}, Difficulty.XP);
		assertArrayEquals(new float[] {1.5f, 1.0f, 0.75f, 0.75f}, Difficulty.YEN);
		assertArrayEquals(new float[] {1.25f, 1.0f, 0.85f, 0.85f}, Difficulty.FAME);
		assertArrayEquals(new float[] {0.7f, 1.0f, 1.4f, 1.4f}, Difficulty.ENEMY_HP);
		assertArrayEquals(new float[] {0.6f, 1.0f, 1.35f, 1.35f}, Difficulty.ENEMY_DAMAGE);
		assertArrayEquals(new float[] {1.5f, 1.0f, 0.75f, 0.75f}, Difficulty.ITEMS);
		assertEquals(Difficulty.SORCERER, Difficulty.DEFAULT);
		assertEquals(Difficulty.DEFAULT, Difficulty.clamp(9));
		assertTrue(Difficulty.permadeath(Difficulty.HONORED));
		assertFalse(Difficulty.permadeath(Difficulty.VETERAN));
		SorcererData d = new SorcererData();
		Difficulty.apply(d, Difficulty.ROOKIE);
		assertEquals(150, d.scaledYen(100));
		assertEquals(-500, d.scaledYen(-500), "gasto na loja não é escalado");
		d.addYen(1000);
		d.addYen(-400);
		assertEquals(600, d.yen);
		d.gainYen(100);
		assertEquals(750, d.yen);
		assertEquals(125, Fame.scaled(d, 100));
		Difficulty.apply(d, Difficulty.VETERAN);
		assertEquals(85, Fame.scaled(d, 100));
		assertEquals(75, d.scaledYen(100));
		assertEquals(80, Progression.scaledXp(d, 100));
	}

	@Test
	void itemCountScalingNeverLosesAReward() {
		assertEquals(1, Difficulty.scaleCount(1, 0.75f, 0.99f));
		assertEquals(3, Difficulty.scaleCount(4, 0.75f, 0.5f));
		assertEquals(2, Difficulty.scaleCount(1, 1.5f, 0.1f));
		assertEquals(1, Difficulty.scaleCount(1, 1.5f, 0.9f));
		assertEquals(6, Difficulty.scaleCount(4, 1.5f, 0.0f));
		assertEquals(0, Difficulty.scaleCount(0, 1.5f, 0.0f));
	}

	@Test
	void fortuneTimeStacksAndOnlyRunsWhenTicked() {
		SorcererData d = new SorcererData();
		FortuneLogic.use(d);
		FortuneLogic.use(d);
		assertEquals(2 * FortuneLogic.BOOST_TICKS, d.xpBoostTicks, "o acumulável é o tempo");
		assertEquals(200, Progression.scaledXp(d, 100), "multiplicador fixo ×2");
		assertFalse(FortuneLogic.tick(d, 5));
		assertEquals(2 * FortuneLogic.BOOST_TICKS - 5, d.xpBoostTicks);
		d.xpBoostTicks = 3;
		assertTrue(FortuneLogic.tick(d, 5), "acaba e avisa");
		assertEquals(0, d.xpBoostTicks);
		assertFalse(FortuneLogic.tick(d, 5));
		assertEquals(100, Progression.scaledXp(d, 100));
		d.xpBoostTicks = Integer.MAX_VALUE - 10;
		FortuneLogic.use(d);
		assertEquals(Integer.MAX_VALUE, d.xpBoostTicks, "satura sem estourar");
		assertEquals(0, FortuneLogic.boardChancePercent(Grade.GRADE_3));
		assertEquals(2, FortuneLogic.boardChancePercent(Grade.GRADE_2));
		assertEquals(3, FortuneLogic.boardChancePercent(Grade.GRADE_1));
		assertEquals(4, FortuneLogic.boardChancePercent(Grade.SPECIAL));
	}

	@Test
	void setGradeMarksBoardRefreshOnlyOnChange() {
		SorcererData d = new SorcererData();
		Progression.setGrade(d, d.grade);
		assertFalse(d.boardGradeDirty);
		Progression.setGrade(d, Grade.GRADE_3);
		assertTrue(d.boardGradeDirty);
	}

	@Test
	void boardRefreshKeepsActiveDoneSpentAndRerolls() {
		SorcererData d = new SorcererData();
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.grade = Grade.GRADE_4;
		MissionBoard.rollDay(d, 3L, 12345L, MissionBoard.NONE);
		assertTrue(MissionBoard.accept(d, 0));
		d.boardState[1] = MissionBoard.DONE;
		byte t0 = d.boardType[0], g0 = d.boardGrade[0], t1 = d.boardType[1], g1 = d.boardGrade[1];
		int rerolls = d.boardRerolls;
		d.grade = Grade.GRADE_2;
		int changed = MissionBoard.refreshForGrade(d, 999L);
		assertEquals(1, changed, "só a oferta AVAILABLE muda");
		assertEquals(t0, d.boardType[0]);
		assertEquals(g0, d.boardGrade[0]);
		assertEquals(t1, d.boardType[1]);
		assertEquals(g1, d.boardGrade[1]);
		assertEquals(MissionBoard.ACTIVE, d.boardState[0]);
		assertEquals(rerolls, d.boardRerolls, "não gasta trocas");
		assertEquals(Grade.GRADE_2, d.boardGrade[2], "a AVAILABLE garante o grau novo");
		assertTrue(d.boardDirty);
	}

	@Test
	void spawnBoostRaisesOnlyTheCapAndPacesThePass() {
		assertEquals(98, SpawnBoost.monsterCap(70));
		int passes = 0;
		for (long t = 0; t < 2000; t++) {
			if (SpawnBoost.passTick(t, 7)) {
				passes++;
				assertEquals(0, (t + 7) % EnergyLogic.UPDATE_INTERVAL, "cai num passo de 5 ticks do jogador");
			}
		}
		assertEquals(10, passes, "1 passe a cada 200 ticks");
		assertTrue(SpawnBoost.wantsSpawn(0) && SpawnBoost.wantsSpawn(SpawnBoost.FEW_HOSTILES - 1));
		assertFalse(SpawnBoost.wantsSpawn(SpawnBoost.FEW_HOSTILES));
		assertEquals(SpawnBoost.MIN_DIST, SpawnBoost.distance(0f));
		assertEquals(SpawnBoost.MAX_DIST, SpawnBoost.distance(1f));
		assertEquals(SpawnBoost.MAX_DIST, SpawnBoost.distance(7f));
		assertTrue(SpawnBoost.rollCurse(0) && !SpawnBoost.rollCurse(99));
	}
}
