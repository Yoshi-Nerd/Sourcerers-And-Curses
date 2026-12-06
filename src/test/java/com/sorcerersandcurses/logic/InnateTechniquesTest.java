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
	void abilitiesAreDiscoveredByMastery() {
		int f = Origins.FUNERAL_BELL;
		for (int a = 0; a < 4; a++) {
			int tech = Techniques.innateTech(f, a);
			assertTrue(Techniques.innateUnlocked(f, 0, Techniques.xpForLevel(a + 1), tech), "habilidade " + a);
			if (a > 0) {
				assertFalse(Techniques.innateUnlocked(f, 0, Techniques.xpForLevel(a), tech), "habilidade " + a + " cedo");
			}
		}
		int ext5 = Techniques.innateTech(f, 4);
		assertFalse(Techniques.innateUnlocked(Origins.ASH_TIDE, 0, 0, Techniques.innateTech(f, 0)), "outra família");
		assertFalse(Techniques.innateUnlocked(f, Grade.GRADE_2 - 1, Techniques.xpForLevel(5), ext5));
		assertTrue(Techniques.innateUnlocked(f, Grade.GRADE_2, Techniques.xpForLevel(5), ext5));
		assertFalse(Techniques.innateUnlocked(f, Grade.GRADE_2, Techniques.xpForLevel(4), ext5));
	}

	@Test
	void newOriginSlotsOnlyDiscovered() {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.HUMAN, Origins.SHIRAITO, 0f, 0f));
		int innate = 0;
		for (byte s : d.slots) {
			if (Techniques.isInnate(s)) {
				innate++;
				assertEquals(Techniques.innateTech(Origins.GREY_THREADS, 0), s);
			}
		}
		assertEquals(1, innate, "só a primeira habilidade é conhecida no nível I");
	}

	@Test
	void masteryIsSharedByFamily() {
		SorcererData d = new SorcererData();
		d.innate = Origins.GREY_THREADS;
		int root = Techniques.innateTech(Origins.GREY_THREADS, 0);
		int other = Techniques.innateTech(Origins.GREY_THREADS, 2);
		d.masteryXp[root] = Techniques.xpForLevel(4);
		assertEquals(4, Techniques.masteryLevel(d, other));
		assertTrue(Techniques.knows(d, Techniques.innateTech(Origins.GREY_THREADS, 3)));
		assertFalse(Techniques.knows(d, Techniques.innateTech(Origins.GREY_THREADS, 4)));
		assertFalse(Techniques.knows(d, Techniques.innateTech(Origins.VOTIVE_FLAME, 0)));
	}

	@Test
	void learnIgnoresInnate() {
		SorcererData d = new SorcererData();
		int tech = Techniques.innateTech(Origins.ASH_TIDE, 0);
		Techniques.learn(d, tech, true);
		assertFalse(Techniques.knows(d, tech));
	}

	@Test
	void slotsAcceptOnlyKnownAndNoDuplicates() {
		SorcererData d = new SorcererData();
		d.innate = Origins.VOTIVE_FLAME;
		int a = Techniques.innateTech(Origins.VOTIVE_FLAME, 0);
		int b = Techniques.innateTech(Origins.VOTIVE_FLAME, 1);
		assertFalse(Techniques.setSlot(d, 0, b), "habilidade 2 ainda não descoberta");
		d.masteryXp[Techniques.masteryRoot(a)] = Techniques.xpForLevel(2);
		assertFalse(Techniques.setSlot(d, 0, Techniques.innateTech(Origins.IRON_SEEDS, 0)));
		assertFalse(Techniques.setSlot(d, 0, Techniques.REINFORCE));
		assertFalse(Techniques.setSlot(d, 9, a));
		assertTrue(Techniques.setSlot(d, 0, a));
		assertTrue(Techniques.setSlot(d, 1, b));
		assertTrue(Techniques.setSlot(d, 1, a));
		assertEquals(a, d.slots[1]);
		assertEquals(b, d.slots[0], "a técnica troca de lugar com a que estava no slot");
		assertTrue(Techniques.setSlot(d, 1, Techniques.NONE));
		assertEquals(Techniques.NONE, d.slots[1]);
	}

	@Test
	void barrierDiscountOnlyOnControl() {
		int bind = Techniques.innateTech(Origins.GREY_THREADS, 0);
		int breath = Techniques.innateTech(Origins.VOTIVE_FLAME, 2);
		assertTrue(Techniques.isControl(bind));
		assertFalse(Techniques.isControl(breath));
		int full = Techniques.cost(bind, 0, 1, Origins.COMBAT);
		assertEquals(full * Origins.BARRIER_CONTROL_COST_PERCENT / 100, Techniques.cost(bind, 0, 1, Origins.BARRIER));
		assertEquals(Techniques.cost(breath, 0, 1, Origins.COMBAT), Techniques.cost(breath, 0, 1, Origins.BARRIER));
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
