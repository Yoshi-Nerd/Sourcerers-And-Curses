package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class InnateTechniquesTest {
	@Test
	void idsAndFamilies() {
		assertEquals(Techniques.INNATE_BASE + Origins.INNATE_COUNT * Techniques.ABILITIES_PER_INNATE, Techniques.INNATE_END);
		assertEquals(Techniques.INNATE_END + 3 + Techniques.SKILL_ART_COUNT, Techniques.COUNT);
		assertEquals(Techniques.COUNT, Techniques.KEYS.length);
		assertTrue(Techniques.isApexArt(Techniques.SIMPLE_DOMAIN));
		assertTrue(Techniques.isApexArt(Techniques.REVERSE_TECHNIQUE));
		assertTrue(Techniques.isApexArt(Techniques.DOMAIN_EXPANSION));
		assertTrue(Techniques.isSkillArt(Techniques.AURA_SLAM));
		assertTrue(Techniques.isPhysicalSkillArt(Techniques.PHANTOM_STEP));
		assertFalse(Techniques.isInnate(Techniques.SIMPLE_DOMAIN));
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				int tech = Techniques.innateTech(f, a);
				assertTrue(Techniques.isInnate(tech));
				assertEquals(f, Techniques.family(tech));
				assertEquals(a, Techniques.abilityIndex(tech));
				assertEquals(Techniques.innateTech(f, 0), Techniques.masteryRoot(tech));
			}
		}
		assertFalse(Techniques.isInnate(Techniques.PULSE));
		assertEquals(Techniques.PULSE, Techniques.masteryRoot(Techniques.PULSE));
	}

	@Test
	void abilitiesAreUnlockedByTechniqueTree() {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.INUMAKI, 0f, 0f));
		int root = Techniques.innateTech(Origins.CURSED_SPEECH, 0);
		assertTrue(Techniques.knows(d, root));
		for (int a = 1; a < Techniques.ABILITIES_PER_INNATE; a++) {
			assertFalse(Techniques.knows(d, Techniques.innateTech(Origins.CURSED_SPEECH, a)), "habilidade " + a + " começa travada");
		}
		d.masteryXp[root] = TechniqueTree.xpForLevel(TechniqueTree.MAX_LEVEL);
		assertTrue(TechniqueTree.unlock(d, 1));
		assertTrue(TechniqueTree.unlock(d, 3));
		assertFalse(TechniqueTree.canUnlock(d, 5), "habilidade máxima exige Grau 2");
		d.grade = Grade.GRADE_2;
		assertTrue(TechniqueTree.unlock(d, 5));
		assertTrue(Techniques.knows(d, Techniques.innateTech(Origins.CURSED_SPEECH, 5)));
	}

	@Test
	void newOriginSlotsOnlyDiscovered() {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.INUMAKI, 0f, 0f));
		int innate = 0;
		for (short s : d.slots) {
			if (Techniques.isInnate(s)) {
				innate++;
				assertEquals(Techniques.innateTech(Origins.CURSED_SPEECH, 0), s);
			}
		}
		assertEquals(1, innate, "só a primeira habilidade é conhecida no nível I");
	}

	@Test
	void masteryIsSharedByFamily() {
		SorcererData d = new SorcererData();
		d.innate = Origins.CURSED_SPEECH;
		int root = Techniques.innateTech(Origins.CURSED_SPEECH, 0);
		int other = Techniques.innateTech(Origins.CURSED_SPEECH, 2);
		d.masteryXp[root] = TechniqueTree.xpForLevel(8);
		assertEquals(8, TechniqueTree.level(d));
		assertEquals(root, Techniques.masteryRoot(other));
		assertTrue(Techniques.knows(d, root));
		assertFalse(Techniques.knows(d, other), "precisa desbloquear o nó na árvore");
		assertTrue(TechniqueTree.unlock(d, 2));
		assertTrue(Techniques.knows(d, other));
		assertFalse(Techniques.knows(d, Techniques.innateTech(Origins.DISASTER_FLAMES, 0)));
	}

	@Test
	void learnIgnoresInnate() {
		SorcererData d = new SorcererData();
		int tech = Techniques.innateTech(Origins.BOOGIE_WOOGIE, 0);
		Techniques.learn(d, tech, true);
		assertFalse(Techniques.knows(d, tech));
	}

	@Test
	void slotsAcceptOnlyKnownAndNoDuplicates() {
		SorcererData d = new SorcererData();
		d.innate = Origins.DISASTER_FLAMES;
		int a = Techniques.innateTech(Origins.DISASTER_FLAMES, 0);
		int b = Techniques.innateTech(Origins.DISASTER_FLAMES, 1);
		assertFalse(Techniques.setSlot(d, 0, b), "habilidade 2 ainda não descoberta");
		d.masteryXp[Techniques.masteryRoot(a)] = TechniqueTree.xpForLevel(2);
		assertTrue(TechniqueTree.unlock(d, 1));
		assertFalse(Techniques.setSlot(d, 0, Techniques.innateTech(Origins.PROJECTION, 0)));
		assertFalse(Techniques.setSlot(d, 0, Techniques.REINFORCE));
		assertFalse(Techniques.setSlot(d, 9, a));
		assertTrue(Techniques.setSlot(d, 0, a));
		assertTrue(Techniques.setSlot(d, 1, b));
		assertTrue(Techniques.setSlot(d, 1, a));
		assertEquals(a, d.slots[1]);
		assertEquals(b, d.slots[0], "a técnica troca de lugar com a que estava no slot");
		// Barra 2 (slots 4..7) e slotAt()
		assertTrue(Techniques.setSlot(d, 4, a));
		d.activeBar = 1;
		assertEquals(a, Techniques.slotAt(d, 0));
		d.activeBar = 0;
		assertTrue(Techniques.setSlot(d, 1, Techniques.NONE));
		assertEquals(Techniques.NONE, d.slots[1]);
	}

	@Test
	void barrierDiscountOnlyOnControl() {
		int halt = Techniques.innateTech(Origins.CURSED_SPEECH, 0);
		int blast = Techniques.innateTech(Origins.CURSED_SPEECH, 1);
		assertTrue(Techniques.isControl(halt));
		assertFalse(Techniques.isControl(blast));
		int full = Techniques.cost(halt, 0, 1, Origins.COMBAT);
		assertEquals(full * Origins.BARRIER_CONTROL_COST_PERCENT / 100, Techniques.cost(halt, 0, 1, Origins.BARRIER));
		assertEquals(Techniques.cost(blast, 0, 1, Origins.COMBAT), Techniques.cost(blast, 0, 1, Origins.BARRIER));
	}

	@Test
	void combatClassWidensImpactWindow() {
		SorcererData d = new SorcererData();
		int before = Techniques.impactWindow(d, 0L);
		d.sorcererClass = Origins.COMBAT;
		assertEquals(before + 1, Techniques.impactWindow(d, 0L));
		assertEquals(75, Origins.reinforceDrain(d, 100));
	}
}
