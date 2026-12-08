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
}
