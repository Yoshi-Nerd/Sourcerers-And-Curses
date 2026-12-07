package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrainingRewardsTest {
	@Test
	void firstCompletionPaysOnce() {
		SorcererData d = new SorcererData();
		int before = d.trainingPoints;
		assertEquals(TrainingRewards.REWARD_TP[0], TrainingRewards.claim(d, 0, 2));
		assertTrue(TrainingRewards.done(d, 0));
		assertEquals(0, TrainingRewards.claim(d, 0, 0));
		assertEquals(before + TrainingRewards.REWARD_TP[0], d.trainingPoints);
	}

	@Test
	void invalidInputPaysNothing() {
		SorcererData d = new SorcererData();
		assertEquals(0, TrainingRewards.claim(d, 3, 0));
		assertEquals(0, TrainingRewards.claim(d, -1, 0));
		assertEquals(0, TrainingRewards.claim(d, 1, 4));
		assertEquals(TrainingRewards.REWARD_TP[2], TrainingRewards.claim(d, 2, 3));
	}
}
