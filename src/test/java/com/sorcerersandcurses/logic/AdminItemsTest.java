package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AdminItemsTest {
	@Test
	void rebirthUndoesEverythingButLevel() {
		SorcererData d = new SorcererData();
		d.level = 30;
		d.purchasedPoints = 2;
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.SHIRAITO, 0f, 0f));
		assertTrue(Origins.chooseClass(d, Origins.COMBAT));
		d.level = 45;
		ClassTree.spend(d, 0);
		Progression.allocate(d, Attr.FOR, 10);
		int root = Techniques.masteryRoot(Techniques.innateTech(d.innate, 0));
		d.masteryXp[root] = 999;

		Origins.rebirth(d);
		assertFalse(d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
		assertEquals(Origins.CLASS_NONE, d.sorcererClass);
		assertEquals(Origins.INNATE_NONE, d.innate);
		assertEquals(0, ClassTree.spentPoints(d));
		assertEquals(0, d.classLevel);
		assertEquals(0, d.masteryXp[root]);
		for (int a = 0; a < Attr.COUNT; a++) {
			assertEquals(0, d.attributes[a]);
		}
		assertEquals(Progression.defaultPoints(45, d.grade) + 2, d.unspentPoints);
		assertEquals(45, d.level);
		// pode criar de novo
		assertTrue(Origins.createOrigin(d, Origins.VESSEL, Origins.HIBANA, 0f, 0f));
	}

	@Test
	void scrollKeepsMasteryPerFamily() {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.KUROGANE, 0f, 0f));
		int ironRoot = Techniques.masteryRoot(Techniques.innateTech(Origins.IRON_SEEDS, 0));
		d.masteryXp[ironRoot] = Techniques.xpForLevel(3);
		assertTrue(Origins.setInnate(d, Origins.FUNERAL_BELL));
		assertEquals(Origins.FUNERAL_BELL, d.innate);
		for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
			assertNotEquals(Origins.IRON_SEEDS, Techniques.isInnate(d.slots[s]) ? Techniques.family(d.slots[s]) : -1);
		}
		assertTrue(Origins.setInnate(d, Origins.IRON_SEEDS));
		assertEquals(3, Techniques.masteryLevel(d, Techniques.innateTech(Origins.IRON_SEEDS, 0)));
		assertTrue(Techniques.knows(d, Techniques.innateTech(Origins.IRON_SEEDS, 2)), "maestria III mantém a habilidade 3");
		assertFalse(Origins.setInnate(d, 99));

		SorcererData fresh = new SorcererData();
		assertFalse(Origins.setInnate(fresh, Origins.ASH_TIDE), "sem personagem criado");
	}
}
