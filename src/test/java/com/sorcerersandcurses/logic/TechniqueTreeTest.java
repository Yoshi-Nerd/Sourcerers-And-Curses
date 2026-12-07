package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TechniqueTreeTest {
	private static SorcererData playerWithInnate(byte innate) {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.clan = Origins.CLAN_NONE;
		d.innate = innate;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		return d;
	}

	@Test
	void levelCurveAndTotalPointsMatchAllNodesCost() {
		assertEquals(1, TechniqueTree.level(0));
		assertEquals(16, TechniqueTree.level(TechniqueTree.xpForLevel(16)));
		assertEquals(16, TechniqueTree.level(Integer.MAX_VALUE));
		for (int l = 1; l <= TechniqueTree.MAX_LEVEL; l++) {
			assertEquals(l, TechniqueTree.level(TechniqueTree.xpForLevel(l)));
		}
		int sumCosts = 0;
		for (int n = 1; n < TechniqueTree.NODES; n++) {
			sumCosts += TechniqueTree.NODE_COST[n];
		}
		assertEquals(TechniqueTree.MAX_LEVEL - 1, sumCosts);
	}

	@Test
	void dagPrerequisitesGradeGateAndAutoEquipWork() {
		SorcererData d = playerWithInnate(Origins.RATIO);
		int root = Techniques.innateTech(Origins.RATIO, 0);
		assertTrue(Techniques.knows(d, root));
		assertFalse(TechniqueTree.canUnlock(d, 1)); // sem pontos no Nv 1

		// Sobe até o Nv 16 via XP de maestria (que nas inatas usa Técnica 1..16)
		int newLevel = Techniques.addMasteryXp(d, root, TechniqueTree.xpForLevel(16));
		assertEquals(16, newLevel);
		assertEquals(15, TechniqueTree.availablePoints(d));

		// Não pode pular direto para o nó 3 (precisa do nó 1)
		assertFalse(TechniqueTree.canUnlock(d, 3));
		assertFalse(TechniqueTree.unlock(d, 3));

		// Desbloqueia nó 1 -> nó 3 -> tenta nó 5 antes de Grau 2 (recusado) -> Grau 2 libera nó 5
		assertTrue(TechniqueTree.unlock(d, 1));
		assertEquals((short) Techniques.innateTech(Origins.RATIO, 1), d.slots[2]);
		assertTrue(TechniqueTree.unlock(d, 3));
		assertFalse(TechniqueTree.canUnlock(d, 5));
		d.grade = Grade.GRADE_2;
		assertTrue(TechniqueTree.unlock(d, 5));
		assertTrue(Techniques.knows(d, Techniques.innateTech(Origins.RATIO, 5)));
	}

	@Test
	void passivesApplyCostCooldownDamageAndControlBonusesAndRespecCleansSlots() {
		SorcererData d = playerWithInnate(Origins.CURSED_SPEECH);
		int root = Techniques.innateTech(Origins.CURSED_SPEECH, 0);
		Techniques.addMasteryXp(d, root, TechniqueTree.xpForLevel(16));
		d.grade = Grade.GRADE_2;

		int costBase = Techniques.cost(d, root);
		int cdBase = Techniques.cooldown(d, root);
		float avgBase = TechniqueDamage.average(d, root, 0f);
		int ctrlBase = Origins.controlTicks(d, 100);

		assertTrue(TechniqueTree.unlock(d, 6));
		assertTrue(TechniqueTree.unlock(d, 7)); // Passiva II: -10% EA e recarga
		assertEquals(Math.round(costBase * TechniqueTree.PASSIVE_2_COST_MULT), Techniques.cost(d, root), 1);
		assertEquals(Math.round(cdBase * TechniqueTree.PASSIVE_2_CD_MULT), Techniques.cooldown(d, root), 1);

		assertTrue(TechniqueTree.unlock(d, 8)); // Passiva III: +12% dano e +15% controle
		assertEquals(avgBase * TechniqueTree.PASSIVE_3_POWER_MULT, TechniqueDamage.average(d, root, 0f), 1e-3f);
		assertEquals(ctrlBase * TechniqueTree.PASSIVE_3_CONTROL_PERCENT / 100, Origins.controlTicks(d, 100));

		// Respec no survival cobra 100 TP
		assertFalse(TechniqueTree.respec(d, false));
		d.trainingPoints = 150;
		assertTrue(TechniqueTree.unlock(d, 1));
		assertTrue(TechniqueTree.respec(d, false));
		assertEquals(50, d.trainingPoints);
		assertEquals(1, d.techniqueTreeMask);
		assertFalse(Techniques.knows(d, Techniques.innateTech(Origins.CURSED_SPEECH, 1)));
	}
}
