package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AdminItemsTest {
	@Test
	void rebirthUndoesEverythingButLevel() {
		SorcererData d = new SorcererData();
		d.level = 30;
		d.purchasedPoints = 2;
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.INUMAKI, 0f, 0f));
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
		assertTrue(Origins.createOrigin(d, Origins.VESSEL, Origins.VESSEL_SUKUNA, 0f, 0f));
	}

	@Test
	void scrollKeepsMasteryPerFamily() {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.ZENIN, 0f, 0f));
		int projRoot = Techniques.masteryRoot(Techniques.innateTech(Origins.PROJECTION, 0));
		d.masteryXp[projRoot] = TechniqueTree.xpForLevel(4);
		assertTrue(TechniqueTree.unlock(d, 1));
		assertTrue(Origins.setInnate(d, Origins.CURSED_SPEECH));
		assertEquals(Origins.CURSED_SPEECH, d.innate);
		assertFalse(TechniqueTree.hasAbility(d, 1), "nova família começa só com a habilidade inicial");
		for (int s = 0; s < Techniques.TOTAL_SLOTS; s++) {
			assertNotEquals(Origins.PROJECTION, Techniques.isInnate(d.slots[s]) ? Techniques.family(d.slots[s]) : -1);
		}
		assertTrue(Origins.setInnate(d, Origins.PROJECTION));
		assertEquals(4, TechniqueTree.level(d), "o XP guardado da família volta ao nível 4");
		assertTrue(TechniqueTree.hasAbility(d, 1), "nós desbloqueados da árvore voltam ao retornar para a família");
		assertEquals(2, TechniqueTree.availablePoints(d), "pontos restantes mantidos");
		assertFalse(Origins.setInnate(d, 99));

		SorcererData fresh = new SorcererData();
		assertFalse(Origins.setInnate(fresh, Origins.BOOGIE_WOOGIE), "sem personagem criado");
	}
}
