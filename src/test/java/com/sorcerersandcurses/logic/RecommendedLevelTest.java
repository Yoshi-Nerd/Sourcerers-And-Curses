package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Fase Final, item 8: nível recomendado pela fórmula TTD ≥ 1,5 × TTK. */
class RecommendedLevelTest {

	@Test
	void storyLevelGrowsInChapterOrder() {
		for (int diff = 0; diff < Difficulty.COUNT; diff++) {
			int prev = 0;
			for (int q : Quests.STORY_ORDER) {
				int rec = RecommendedLevel.story(diff, q);
				assertTrue(rec >= prev, "dificuldade " + diff + ": " + Quests.get(q).key + " = " + rec + " < " + prev);
				prev = rec;
			}
		}
	}

	@Test
	void fingerBearerComesBeforePromotion() {
		int bearer = RecommendedLevel.story(Difficulty.SORCERER, Quests.CH1_DETENTION);
		assertEquals("ch1_q05", Quests.get(Quests.CH1_DETENTION).key);
		assertTrue(bearer < Quests.PROMOTION_LEVEL, "Portador de Dedo " + bearer);
	}

	@Test
	void bossesHitTheirTargets() {
		int s = Difficulty.SORCERER;
		assertEquals(5, RecommendedLevel.story(s, Quests.CH1_DETENTION), 1, "Portador de Dedo");
		assertEquals(18, RecommendedLevel.story(s, Quests.CH2_Q10), 1, "Mahito");
		assertEquals(28, RecommendedLevel.story(s, Quests.CH3_Q09), 1, "Hanami");
		// O ginásio vem depois da promoção a Grau 2 (nível 20): o alvo é a própria trava.
		int gym = RecommendedLevel.story(s, Quests.JP_Q05);
		assertTrue(gym >= Quests.CH2_PROMOTION_LEVEL && gym <= Quests.CH2_PROMOTION_LEVEL + 2, "ginásio " + gym);
	}

	@Test
	void difficultyMovesTheRecommendation() {
		for (int q : new int[] {Quests.CH1_DETENTION, Quests.CH2_Q10, Quests.CH3_Q09}) {
			int rookie = RecommendedLevel.story(Difficulty.ROOKIE, q);
			int normal = RecommendedLevel.story(Difficulty.SORCERER, q);
			int veteran = RecommendedLevel.story(Difficulty.VETERAN, q);
			assertTrue(rookie <= normal && normal <= veteran, Quests.get(q).key + " " + rookie + "/" + normal + "/" + veteran);
			assertEquals(veteran, RecommendedLevel.story(Difficulty.HONORED, q));
		}
	}

	@Test
	void sideQuestsAndBoardStayInRange() {
		for (int diff = 0; diff < Difficulty.COUNT; diff++) {
			for (int id = 0; id < MentorQuests.COUNT; id++) {
				int rec = RecommendedLevel.side(diff, id);
				assertTrue(rec >= 1 && rec <= Progression.MAX_LEVEL, MentorQuests.KEYS[id] + " " + rec);
			}
			int prev = 0;
			for (int g = 0; g < Grade.COUNT; g++) {
				int rec = RecommendedLevel.board(diff, g);
				assertTrue(rec >= prev && rec <= Progression.MAX_LEVEL, "quadro grau " + g + " " + rec);
				prev = rec;
			}
		}
		assertTrue(RecommendedLevel.side(Difficulty.SORCERER, MentorQuests.DOMAIN) >= 50);
	}

	@Test
	void colorFollowsTheGap() {
		assertEquals(0xFF55FF55, RecommendedLevel.color(10, 10));
		assertEquals(0xFFFFDD55, RecommendedLevel.color(8, 10));
		assertEquals(0xFFFF5555, RecommendedLevel.color(5, 10));
	}

	/** Gera a tabela em java.io.tmpdir/recommended_levels.txt (conferência e docs/BALANCEAMENTO.md). */
	@Test
	void printTable() throws java.io.IOException {
		StringBuilder sb = new StringBuilder("Nível recomendado (Calouro/Feiticeiro/Veterano):\n");
		for (int q : Quests.STORY_ORDER) {
			sb.append(Quests.get(q).key).append(' ');
			for (int d = 0; d < 3; d++) {
				sb.append(RecommendedLevel.story(d, q)).append(d < 2 ? "/" : "\n");
			}
		}
		for (int id = 0; id < MentorQuests.COUNT; id++) {
			sb.append("side ").append(MentorQuests.KEYS[id]).append(' ');
			for (int d = 0; d < 3; d++) {
				sb.append(RecommendedLevel.side(d, id)).append(d < 2 ? "/" : "\n");
			}
		}
		for (int g = 0; g < Grade.COUNT; g++) {
			sb.append("quadro ").append(Grade.KEYS[g]).append(' ');
			for (int d = 0; d < 3; d++) {
				sb.append(RecommendedLevel.board(d, g)).append(d < 2 ? "/" : "\n");
			}
		}
		java.nio.file.Files.writeString(java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "recommended_levels.txt"), sb);
	}
}
