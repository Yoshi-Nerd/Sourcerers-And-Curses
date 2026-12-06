package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ApexLogicTest {
	@Test
	void simpleDomainDurationRadiusReductionAndBounds() {
		SorcererData d = new SorcererData();
		d.simpleDomainUntil = 200;
		d.simpleDomainX = 10.0;
		d.simpleDomainZ = 10.0;

		assertEquals(120, ApexLogic.simpleDomainDurationTicks(d)); // 6 s base
		assertEquals(0.20f, ApexLogic.simpleDomainReduction(d), 1e-5f);
		assertTrue(ApexLogic.isInsideSimpleDomain(d, 12.0, 10.0, 100));
		assertFalse(ApexLogic.isInsideSimpleDomain(d, 20.0, 10.0, 100));

		// Com Barreira Móvel (nó local 4 de TREE_DOMAIN), acompanha qualquer posição enquanto ativa
		d.skillRanks[SkillTree.globalIndex(SkillTree.TREE_DOMAIN, 4)] = 1;
		assertTrue(ApexLogic.isMobileSimpleDomain(d));
		assertTrue(ApexLogic.isInsideSimpleDomain(d, 50.0, 50.0, 100));
	}

	@Test
	void reverseTechniqueCostHealAutoHealAndOverloadCut() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.energy = 5000;
		d.skillRanks[SkillTree.NODE_RCT_AWAKEN] = 1;
		d.skillBonus[SkillTree.RCT_COST] = 0.24f;
		d.skillBonus[SkillTree.RCT_HEAL_RATE] = 0.40f;
		d.skillBonus[SkillTree.RCT_LOW_HP_BONUS] = 0.24f;
		d.skillBonus[SkillTree.RCT_AUTO_HEAL] = 1f;
		d.skillBonus[SkillTree.RCT_OVERLOAD_CUT] = 0.35f;

		assertEquals(152, ApexLogic.rctCostPerHp(d)); // 200 * 0.76
		float normalHeal = ApexLogic.rctHealPerStep(d, 0.80f);
		float lowHpHeal = ApexLogic.rctHealPerStep(d, 0.25f);
		assertTrue(lowHpHeal > normalHeal);
		assertTrue(ApexLogic.rctCanAutoHeal(d, 0.20f, 100));
		assertFalse(ApexLogic.rctCanAutoHeal(d, 0.50f, 100));

		// Pulso Positivo causa muito mais dano em maldições/mortos-vivos do que em vivos comuns
		assertTrue(ApexLogic.rctPulseDamage(d, true) > ApexLogic.rctPulseDamage(d, false) * 3f);

		// Restauração Plena corta a duração de Sobrecarga em 35%
		EnergyLogic.triggerOverload(d, 100);
		assertEquals(100 + Math.round(EnergyLogic.OVERLOAD_TECHNIQUE_LOCK_TICKS * 0.65f), d.overloadUntil);
	}

	@Test
	void constantFlowDisablesCeRegenAndScalesWithReverseMastery() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.skillRanks[SkillTree.NODE_RCT_AWAKEN] = 1;
		d.skillRanks[SkillTree.NODE_RCT_CONSTANT_FLOW] = 1;
		EnergyLogic.recomputeDerived(d);
		d.energy = d.maxEnergy / 2;
		d.rctChanneling = true;

		// Enquanto Fluxo Constante estiver ligado, a regeneração de EA fica desativada.
		int beforeEnergy = d.energy;
		EnergyLogic.update(d, 100);
		assertEquals(beforeEnergy, d.energy, "EA não deve regenerar com Fluxo Constante ativo");

		// Maestria I vs V: Maestria V cura mais e gasta menos EA por HP e na recuperação de exaustão.
		float healM1 = ApexLogic.rctHealPerStep(d, 0.5f);
		int costM1 = ApexLogic.rctCostPerHp(d);
		int burnM1 = ApexLogic.rctBurnoutRecoveryCostPerStep(d);

		Techniques.addMasteryXp(d, Techniques.REVERSE_TECHNIQUE, Techniques.xpForLevel(5));
		float healM5 = ApexLogic.rctHealPerStep(d, 0.5f);
		int costM5 = ApexLogic.rctCostPerHp(d);
		int burnM5 = ApexLogic.rctBurnoutRecoveryCostPerStep(d);

		assertTrue(healM5 > healM1, "Maestria V deve curar mais no Fluxo Constante");
		assertTrue(costM5 < costM1, "Maestria V deve gastar menos EA por HP no Fluxo Constante");
		assertTrue(burnM5 < burnM1, "Maestria V deve gastar menos EA na aceleração pós-Domínio");
	}
}
