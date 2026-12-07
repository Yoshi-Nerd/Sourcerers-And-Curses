package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DomainLogicTest {
	@Test
	void clashResolutionRadiusDurationAndOverloadCut() {
		assertEquals(DomainLogic.CLASH_TIE, DomainLogic.resolveClash(5.0f, 5.2f)); // diferença < 10%
		assertEquals(DomainLogic.CLASH_WIN, DomainLogic.resolveClash(6.0f, 4.5f));
		assertEquals(DomainLogic.CLASH_LOSE, DomainLogic.resolveClash(4.0f, 5.5f));

		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.innate = Origins.DISASTER_FLAMES;
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.skillRanks[SkillTree.NODE_DOMAIN_EXPANSION] = 1;
		d.skillBonus[SkillTree.DOMAIN_RADIUS] = 6f;
		d.skillBonus[SkillTree.DOMAIN_DURATION] = 4f;
		d.skillBonus[SkillTree.DOMAIN_COOLDOWN] = 0.30f;
		d.skillBonus[SkillTree.DOMAIN_OVERLOAD_CUT] = 0.50f;

		assertTrue(DomainLogic.canExpand(d, 100));
		assertEquals(18.0f, DomainLogic.radius(d), 1e-4f);
		assertEquals(280, DomainLogic.durationTicks(d)); // (10 + 4) * 20
		assertEquals(Math.round(DomainLogic.BASE_COOLDOWN_TICKS * 0.70f), DomainLogic.cooldownTicks(d));
		assertEquals(0.50f, DomainLogic.postOverloadCut(d), 1e-4f);

		// Sobrecarga pós-domínio cortada em 50% por Mente Inabalável
		EnergyLogic.triggerOverload(d, 100, DomainLogic.postOverloadCut(d));
		assertEquals(100 + EnergyLogic.OVERLOAD_TECHNIQUE_LOCK_TICKS / 2, d.overloadUntil);
	}

	@Test
	void restrictedBodyAndSimpleDomainAreImmuneToSureHit() {
		SorcererData restricted = new SorcererData();
		restricted.race = Origins.RESTRICTED;
		assertTrue(DomainLogic.isImmuneToSureHit(restricted, 0, 0, 100), "Corpo Restringido imune ao acerto garantido");

		SorcererData human = new SorcererData();
		human.race = Origins.HUMAN;
		assertFalse(DomainLogic.isImmuneToSureHit(human, 0, 0, 100));
		human.simpleDomainUntil = 200;
		human.simpleDomainX = 0;
		human.simpleDomainZ = 0;
		assertTrue(DomainLogic.isImmuneToSureHit(human, 2.0, 0, 100), "Barreira Simples protege do acerto garantido");
		assertFalse(DomainLogic.isImmuneToSureHit(human, 10.0, 0, 100), "fora do anel perde proteção");
	}
}
