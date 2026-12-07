package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DialogChoicesTest {
	private static SorcererData human() {
		SorcererData d = new SorcererData();
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		return d;
	}

	@Test
	void storyChoiceOnlyAtTheTalkObjectiveAndOnce() {
		SorcererData d = human();
		assertEquals(DialogChoices.NONE, DialogChoices.pending(d, Quests.NPC_MEGUMI), "sem missão, sem escolha");
		Quests.forceStart(d, Quests.CH1_DETENTION);
		assertEquals(DialogChoices.MEGUMI_CIVILIANS, DialogChoices.pending(d, Quests.NPC_MEGUMI));
		assertTrue(DialogChoices.blocksTalk(DialogChoices.MEGUMI_CIVILIANS));
		assertEquals(DialogChoices.NONE, DialogChoices.pending(d, Quests.NPC_NANAMI), "outro NPC não oferece");
		int before = d.karma;
		assertEquals(6, DialogChoices.choose(d, DialogChoices.MEGUMI_CIVILIANS, DialogChoices.A));
		assertEquals(before + 6, d.karma);
		assertTrue(DialogChoices.made(d, DialogChoices.MEGUMI_CIVILIANS));
		assertFalse(DialogChoices.pickedB(d, DialogChoices.MEGUMI_CIVILIANS));
		assertEquals(0, DialogChoices.choose(d, DialogChoices.MEGUMI_CIVILIANS, DialogChoices.B), "não escolhe duas vezes");
		assertEquals(DialogChoices.NONE, DialogChoices.pending(d, Quests.NPC_MEGUMI));
	}

	@Test
	void freeKuroganeOfferNeedsChapterOneAndLowersKarma() {
		SorcererData d = human();
		assertEquals(DialogChoices.NONE, DialogChoices.pending(d, Quests.NPC_KUROGANE));
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		assertEquals(DialogChoices.KUROGANE_OFFER, DialogChoices.pending(d, Quests.NPC_KUROGANE));
		assertFalse(DialogChoices.blocksTalk(DialogChoices.KUROGANE_OFFER));
		int before = d.karma;
		assertEquals(-10, DialogChoices.choose(d, DialogChoices.KUROGANE_OFFER, DialogChoices.B));
		assertEquals(before - 10, d.karma);
		assertTrue(DialogChoices.pickedB(d, DialogChoices.KUROGANE_OFFER));
	}

	@Test
	void junpeiFinalChoiceSetsTheOutcomeFlag() {
		SorcererData d = human();
		Quests.forceStart(d, Quests.JP_Q06);
		assertEquals(DialogChoices.JUNPEI_FINAL, DialogChoices.pending(d, Quests.NPC_JUNPEI));
		assertEquals(-12, DialogChoices.choose(d, DialogChoices.JUNPEI_FINAL, DialogChoices.B));
		assertTrue(d.hasFlag(StoryFlags.JUNPEI_FALLEN));
		assertFalse(d.hasFlag(StoryFlags.JUNPEI_REDEEMED));
		SorcererData e = human();
		Quests.forceStart(e, Quests.JP_Q06);
		DialogChoices.choose(e, DialogChoices.JUNPEI_FINAL, DialogChoices.A);
		assertTrue(e.hasFlag(StoryFlags.JUNPEI_REDEEMED));
	}

	@Test
	void everyChoiceHasOppositeKarmaAndAStoryOrFreeMoment() {
		int storyMoments = 0;
		for (int c = 0; c < DialogChoices.COUNT; c++) {
			assertTrue(DialogChoices.KARMA[c][DialogChoices.A] > 0 && DialogChoices.KARMA[c][DialogChoices.B] < 0, DialogChoices.KEYS[c]);
			if (DialogChoices.QUEST[c] != Quests.NONE) {
				storyMoments++;
				Quests.Quest q = Quests.get(DialogChoices.QUEST[c]);
				boolean talksToNpc = false;
				for (int o = 0; o < q.objectives(); o++) {
					talksToNpc |= q.type[o] == Quests.TALK && q.arg[o] == DialogChoices.ROLE[c];
				}
				assertTrue(talksToNpc, "missão da escolha fala com o NPC: " + DialogChoices.KEYS[c]);
			}
		}
		assertTrue(storyMoments >= 6, "pelo menos 6 momentos da história (incluindo Cap. 3)");
	}

	@Test
	void chapter3ChoicesWorkAtTodoAndMakiMoments() {
		SorcererData d = human();
		Quests.forceStart(d, Quests.CH3_Q01);
		Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL);
		assertEquals(DialogChoices.TODO_QUESTION, DialogChoices.pending(d, Quests.NPC_TODO));
		assertEquals(5, DialogChoices.choose(d, DialogChoices.TODO_QUESTION, DialogChoices.A));
		Quests.forceStart(d, Quests.CH3_Q04);
		assertEquals(DialogChoices.ZENIN_PRIDE, DialogChoices.pending(d, Quests.NPC_MAKI));
		assertEquals(-6, DialogChoices.choose(d, DialogChoices.ZENIN_PRIDE, DialogChoices.B));
		assertTrue(DialogChoices.pickedB(d, DialogChoices.ZENIN_PRIDE));
	}
}
