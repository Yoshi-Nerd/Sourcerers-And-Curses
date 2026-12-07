package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BindingVowsTest {
	@Test
	void gradeGateLimitAndCombatBreakOverload() {
		SorcererData d = new SorcererData();
		d.grade = Grade.GRADE_3;
		d.innate = Origins.DISASTER_FLAMES;
		assertFalse(BindingVows.unlocked(d));
		assertEquals(BindingVows.TOGGLE_DENIED, BindingVows.toggle(d, BindingVows.DISTANCE_OATH, 100));

		d.grade = Grade.GRADE_2;
		assertTrue(BindingVows.unlocked(d));
		assertEquals(BindingVows.TOGGLE_ON, BindingVows.toggle(d, BindingVows.REVEAL_TECH, 100));
		assertEquals(BindingVows.TOGGLE_ON, BindingVows.toggle(d, BindingVows.DISTANCE_OATH, 100));
		assertEquals(2, BindingVows.activeCount(d));
		// Terceiro voto recusado (limite 2)
		assertEquals(BindingVows.TOGGLE_DENIED, BindingVows.toggle(d, BindingVows.LAST_BREATH, 100));

		// Desativar fora de combate não causa Sobrecarga
		assertEquals(BindingVows.TOGGLE_OFF, BindingVows.toggle(d, BindingVows.REVEAL_TECH, 100));
		assertFalse(d.overloaded(100));

		// Ativar Último Fôlego e quebrar em combate dispara Sobrecarga imediata
		assertEquals(BindingVows.TOGGLE_ON, BindingVows.toggle(d, BindingVows.LAST_BREATH, 100));
		d.combatUntil = 200;
		assertEquals(BindingVows.TOGGLE_BROKEN, BindingVows.toggle(d, BindingVows.LAST_BREATH, 120));
		assertTrue(d.overloaded(120));
	}

	@Test
	void multipliersAndVowPowerScaling() {
		SorcererData d = new SorcererData();
		d.grade = Grade.GRADE_1;
		d.innate = Origins.DISASTER_FLAMES;
		d.skillBonus[SkillTree.VOW_POWER] = 0.20f;

		BindingVows.toggle(d, BindingVows.DISTANCE_OATH, 0);
		BindingVows.toggle(d, BindingVows.LAST_BREATH, 0);

		// Longe (>8 blocos) e vida cheia: 1 + 0.20 * 1.2 = 1.24
		assertEquals(1.24f, BindingVows.damageMultiplier(d, false, 100.0, false), 1e-4f);
		// Perto (<4 blocos) e vida cheia: 0.80
		assertEquals(0.80f, BindingVows.damageMultiplier(d, false, 4.0, false), 1e-4f);
		// Vida baixa (<30%) + longe: 1.24 * (1 + 0.30 * 1.2) = 1.24 * 1.36
		assertEquals(1.24f * 1.36f, BindingVows.damageMultiplier(d, false, 100.0, true), 1e-4f);

		d.lowHp = true;
		// Custo reduzido: 1 - 0.25 * 1.2 = 0.70
		assertEquals(0.70f, BindingVows.costMultiplier(d), 1e-4f);
	}

	@Test
	void silentVowAndOpenBarrierMechanics() {
		SorcererData d = new SorcererData();
		d.grade = Grade.GRADE_1;
		d.innate = Origins.DISASTER_FLAMES;

		// Voto do Silêncio bloqueia inata, amplia dano físico (+22%) e corta estamina corpo a corpo (-25%)
		assertEquals(BindingVows.TOGGLE_ON, BindingVows.toggle(d, BindingVows.SILENT_VOW, 0));
		assertTrue(BindingVows.blocksInnate(d));
		assertEquals(1.22f, BindingVows.damageMultiplier(d, false, 4.0, false), 1e-4f);
		assertEquals(1.0f, BindingVows.damageMultiplier(d, true, 4.0, false), 1e-4f);
		assertEquals(0.75f, BindingVows.meleeStaminaMultiplier(d), 1e-4f);

		// Pacto da Barreira Aberta exige Expansão de Domínio desbloqueada na árvore
		assertEquals(BindingVows.TOGGLE_DENIED, BindingVows.toggle(d, BindingVows.OPEN_BARRIER, 0));
		d.skillRanks[SkillTree.NODE_DOMAIN_EXPANSION] = 1;
		assertEquals(BindingVows.TOGGLE_ON, BindingVows.toggle(d, BindingVows.OPEN_BARRIER, 0));
		assertTrue(BindingVows.disablesDomainContainment(d));
		assertEquals(6.0f, BindingVows.domainRadiusBonus(d), 1e-4f);
		assertEquals(1.20f, BindingVows.domainDamageMultiplier(d), 1e-4f);
	}
}
