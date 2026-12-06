package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SkillTreeTest {
	@Test
	void pointsScaleEveryThreeLevelsRegardlessOfClass() {
		SorcererData d = new SorcererData();
		d.level = 1;
		assertEquals(0, SkillTree.earnedPoints(d));
		assertEquals(3, SkillTree.nextPointLevel(1));
		d.level = 3;
		assertEquals(1, SkillTree.earnedPoints(d));
		assertEquals(6, SkillTree.nextPointLevel(3));
		d.level = 50;
		assertEquals(16, SkillTree.earnedPoints(d));
		d.bonusSkillPoints = 2;
		assertEquals(18, SkillTree.earnedPoints(d));
		assertEquals(0, SkillTree.nextPointLevel(99));
		assertEquals(0, SkillTree.nextPointLevel(100));
	}

	@Test
	void raceAndAttributeRequirementsEnforced() {
		SorcererData d = new SorcererData();
		d.level = 60;
		d.trainingPoints = 5000;
		d.race = Origins.RESTRICTED;
		assertTrue(SkillTree.raceAllowed(d.race, SkillTree.TREE_CONTROL));
		assertTrue(SkillTree.raceAllowed(d.race, SkillTree.TREE_FOCUS));
		assertTrue(SkillTree.raceAllowed(d.race, SkillTree.TREE_AURAS));
		assertFalse(SkillTree.raceAllowed(d.race, SkillTree.TREE_REVERSE));
		assertFalse(SkillTree.raceAllowed(d.race, SkillTree.TREE_DOMAIN));
		assertEquals(SkillTree.LOCK_RACE, SkillTree.lockReason(d, SkillTree.TREE_DOMAIN, 0));

		d.race = Origins.AWAKENED_CURSE;
		assertFalse(SkillTree.raceAllowed(d.race, SkillTree.TREE_REVERSE));
		assertTrue(SkillTree.raceAllowed(d.race, SkillTree.TREE_DOMAIN));

		d.race = Origins.HUMAN;
		assertEquals(SkillTree.OK, SkillTree.lockReason(d, SkillTree.TREE_CONTROL, 0), "Controle é aberta sem requisito de atributo");
		assertEquals(SkillTree.LOCK_TREE_ATTR, SkillTree.lockReason(d, SkillTree.TREE_FOCUS, 0));
		d.attributes[Attr.PER] = 10;
		assertEquals(SkillTree.OK, SkillTree.lockReason(d, SkillTree.TREE_FOCUS, 0));
	}

	@Test
	void crossTreeActiveSkillAndVitalSightWork() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.level = 60;
		d.attributes[Attr.FOR] = 20;
		d.attributes[Attr.CTL] = 35;
		d.trainingPoints = 4000;

		// Leitura Vital na árvore Controle e Leitura
		assertFalse(SkillTree.hasVitalSight(d));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_CONTROL, 0)));
		assertTrue(SkillTree.spend(d, SkillTree.NODE_VITAL_SIGHT));
		assertTrue(SkillTree.hasVitalSight(d));

		// Punho Divergente agora vem da árvore de Auras (nó 2)
		assertFalse(Techniques.knows(d, Techniques.DIVERGENT_FIST));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 0)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 1)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 2)));
		assertTrue(Techniques.knows(d, Techniques.DIVERGENT_FIST));

		// Avanço Rompedor (nó 4) -> Punho Vampírico (nó 6) exige cross-tree Energia Reversa (NODE_RCT_AWAKEN) + Maestria III
		Techniques.addMasteryXp(d, Techniques.DODGE, Techniques.xpForLevel(2));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 4)));
		assertTrue(Techniques.knows(d, Techniques.CRIMSON_RUSH));
		assertEquals(SkillTree.LOCK_CROSS_TREE, SkillTree.lockReason(d, SkillTree.TREE_AURAS, 6));

		// Desbloqueia Energia Reversa (exige flag RCT_LEARNED) + Maestria III em Punho Divergente
		d.setFlag(StoryFlags.RCT_LEARNED, true);
		assertTrue(SkillTree.spend(d, SkillTree.NODE_RCT_AWAKEN));
		assertEquals(SkillTree.LOCK_MASTERY, SkillTree.lockReason(d, SkillTree.TREE_AURAS, 6));
		Techniques.addMasteryXp(d, Techniques.DIVERGENT_FIST, Techniques.xpForLevel(3));
		assertEquals(SkillTree.OK, SkillTree.lockReason(d, SkillTree.TREE_AURAS, 6));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 6)));
		assertTrue(Techniques.knows(d, Techniques.SIPHON_STRIKE));
	}

	@Test
	void focusControlAndAurasBonusesApplyInDerived() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.level = 50;
		d.attributes[Attr.PER] = 15;
		d.attributes[Attr.FOR] = 15;
		d.trainingPoints = 2000;
		EnergyLogic.recomputeDerived(d);

		int baseStam = d.maxStamina;
		int baseWin = Techniques.impactWindow(d, 0);
		float baseCrit = d.critChance;

		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_FOCUS, 0)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_FOCUS, 1)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_FOCUS, 6))); // Olho Clínico
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 0)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 1)));
		EnergyLogic.recomputeDerived(d);

		assertEquals(baseWin + 1, Techniques.impactWindow(d, 0));
		assertEquals(baseCrit + 0.04f, d.critChance, 1e-5f);
		assertEquals(Math.round(baseStam * 1.10f), d.maxStamina);
		assertEquals(5, SkillTree.spentPoints(d));
		assertEquals(11, SkillTree.availablePoints(d));

		SkillTree.reset(d);
		assertEquals(0, SkillTree.spentPoints(d));
		assertEquals(16, SkillTree.availablePoints(d));
	}

	@Test
	void autoEquipActiveAndRespecClearsUnlearnedSlots() {
		SorcererData d = new SorcererData();
		d.race = Origins.RESTRICTED;
		d.level = 30;
		d.attributes[Attr.FOR] = 15;
		d.trainingPoints = 500;
		// Corpo Restringido cumpre requisitos de maestria de Reforço usando Esquiva Amaldiçoada
		Techniques.addMasteryXp(d, Techniques.DODGE, Techniques.xpForLevel(2));
		for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
			d.slots[s] = Techniques.NONE;
		}
		assertFalse(SkillTree.canRespec(d)); // nenhum ponto gasto ainda

		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 0)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 1)));
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 2))); // Punho Divergente (slot 0)
		assertTrue(SkillTree.spend(d, SkillTree.globalIndex(SkillTree.TREE_AURAS, 3))); // Impacto Sísmico (slot 1)
		assertEquals(4, SkillTree.spentInTree(d, SkillTree.TREE_AURAS));
		assertEquals(Techniques.DIVERGENT_FIST, d.slots[0]);
		assertEquals(Techniques.AURA_SLAM, d.slots[1]);

		assertTrue(SkillTree.canRespec(d));
		int tpBefore = d.trainingPoints;
		assertTrue(SkillTree.respec(d));
		assertEquals(tpBefore - SkillTree.RESPEC_TP_COST, d.trainingPoints);
		assertEquals(0, SkillTree.spentPoints(d));
		assertEquals(0, SkillTree.spentInTree(d, SkillTree.TREE_AURAS));
		assertEquals(Techniques.NONE, d.slots[0]);
		assertEquals(Techniques.NONE, d.slots[1]);
	}
}
