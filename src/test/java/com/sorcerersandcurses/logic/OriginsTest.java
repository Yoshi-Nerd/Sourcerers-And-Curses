package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OriginsTest {
	private static SorcererData created(int race, int clan) {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, race, clan, 0f, 0f));
		return d;
	}

	@Test
	void clanGivesItsInnateAndChoiceIsPermanent() {
		SorcererData d = created(Origins.HUMAN, Origins.ZENIN);
		assertEquals(Origins.PROJECTION, d.innate);
		assertTrue(d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
		assertFalse(Origins.createOrigin(d, Origins.VESSEL, Origins.GOJO, 0f, 0f));
		assertEquals(Origins.HUMAN, d.race);
		// As habilidades descobertas vão para os slots vazios.
		int inSlots = 0;
		for (short s : d.slots) {
			if (Techniques.isInnate(s)) {
				assertEquals(Origins.PROJECTION, Techniques.family(s));
				inSlots++;
			}
		}
		assertTrue(inSlots > 0);
	}

	@Test
	void racesWithoutClanIgnoreIt() {
		SorcererData restricted = created(Origins.RESTRICTED, Origins.KAMO);
		assertEquals(Origins.CLAN_NONE, restricted.clan);
		assertEquals(Origins.INNATE_NONE, restricted.innate);
		assertEquals(new SorcererData().unspentPoints, restricted.unspentPoints, "Corpo Restringido não ganha os pontos de sem clã");
		// Para a Maldição Desperta o campo guarda o tipo (1 = Desastre Natural), não um clã.
		SorcererData curse = created(Origins.AWAKENED_CURSE, Origins.DISASTER);
		assertEquals(Origins.DISASTER, curse.clan);
		assertEquals(Origins.CLAN_NONE, Origins.clanOf(curse));
		assertTrue(Origins.isElemental(curse.innate));
	}

	@Test
	void clanlessGetsPointsAndRoll() {
		SorcererData d = created(Origins.VESSEL, Origins.CLAN_NONE);
		assertEquals(new SorcererData().unspentPoints + Origins.CLANLESS_BONUS_POINTS, d.unspentPoints);
		assertFalse(Origins.isRare(d.innate));
	}

	@Test
	void rollWeightsAndExclude() {
		assertEquals(Origins.BOOGIE_WOOGIE, Origins.rollInnate(0.70f, 0f, Origins.INNATE_NONE), "única rara no pool humano é Boogie Woogie");
		// Todas as sem clã comuns e raras são alcançáveis; as de clã e Santuário nunca saem.
		boolean[] seen = new boolean[Origins.INNATE_COUNT];
		for (int i = 0; i < 100; i++) {
			seen[Origins.rollInnate(0.1f, i / 100f, Origins.INNATE_NONE)] = true;
			seen[Origins.rollInnate(0.9f, i / 100f, Origins.INNATE_NONE)] = true;
		}
		for (int i = 0; i < Origins.INNATE_COUNT; i++) {
			assertEquals(Origins.rollable(i, Origins.POOL_HUMAN), seen[i], "família " + Origins.INNATE_KEYS[i]);
		}
		assertFalse(seen[Origins.SHRINE], "Santuário é exclusivo do Receptáculo do Sukuna");
		// O Dado do Destino nunca repete a atual.
		for (int i = 0; i < 100; i++) {
			assertNotEquals(Origins.STRAW_DOLL, Origins.rollInnate(0.1f, i / 100f, Origins.STRAW_DOLL));
		}
	}

	@Test
	void vesselHasOnlyTwoOriginsAndExclusiveShrine() {
		assertFalse(Origins.canHaveClan(Origins.VESSEL));
		assertFalse(Origins.validOrigin(Origins.VESSEL, Origins.GOJO));
		SorcererData special = created(Origins.VESSEL, Origins.VESSEL_SPECIAL_CURSE);
		assertEquals(Origins.VESSEL_SPECIAL_CURSE, Origins.vesselOrigin(special));
		assertNotEquals(Origins.SHRINE, special.innate);
		assertEquals(new SorcererData().unspentPoints + Origins.CLANLESS_BONUS_POINTS, special.unspentPoints);
		assertTrue(Origins.reroll(special, 0.1f, 0.5f), "Maldição Especial pode usar Dado do Destino");
		assertNotEquals(Origins.SHRINE, special.innate);

		SorcererData sukuna = created(Origins.VESSEL, Origins.VESSEL_SUKUNA);
		assertTrue(Origins.isSukunaVessel(sukuna));
		assertEquals(Origins.SHRINE, sukuna.innate);
		assertEquals(new SorcererData().unspentPoints, sukuna.unspentPoints, "Sukuna começa com atributos fixos, sem +3");
		assertFalse(Origins.reroll(sukuna, 0.1f, 0.5f), "Sukuna não troca de técnica no Dado");
		assertEquals(Origins.SUKUNA_COST_SCALE, Origins.clanCostMultiplier(sukuna), 1e-6f);
		assertEquals(1.22f, Origins.SUKUNA_VESSEL_SEAL_DAMAGE, 1e-6f);
		assertEquals(250, Origins.overloadTicks(sukuna, 200));

		// POOL_CURSE sorteia comuns (70%) e Calamidades como raras (30%), sem Boogie Woogie nem Santuário
		boolean seenFlameOrPlant = false;
		for (int i = 0; i < 100; i++) {
			byte r = Origins.rollInnate(0.9f, i / 100f, Origins.INNATE_NONE, Origins.POOL_CURSE);
			assertTrue(Origins.isElemental(r), "rara de POOL_CURSE deve ser Calamidade");
			seenFlameOrPlant = true;
		}
		assertTrue(seenFlameOrPlant);
		assertFalse(Origins.rollable(Origins.SHRINE, Origins.POOL_CURSE));
	}

	@Test
	void rerollOnlyForClanless() {
		SorcererData clan = created(Origins.HUMAN, Origins.GOJO);
		assertFalse(Origins.reroll(clan, 0f, 0f));
		SorcererData free = created(Origins.HUMAN, Origins.CLAN_NONE);
		byte before = free.innate;
		assertTrue(Origins.reroll(free, 0f, 0f));
		assertNotEquals(before, free.innate);
		for (short s : free.slots) {
			if (Techniques.isInnate(s)) {
				assertEquals(free.innate, Techniques.family(s), "slots da inata antiga são trocados");
			}
		}
	}

	@Test
	void classRules() {
		assertTrue(Origins.classAllowed(Origins.RESTRICTED, Origins.COMBAT));
		assertTrue(Origins.classAllowed(Origins.RESTRICTED, Origins.TOOL_MASTER));
		assertFalse(Origins.classAllowed(Origins.RESTRICTED, Origins.MARKSMAN));
		assertFalse(Origins.classAllowed(Origins.AWAKENED_CURSE, Origins.HEALER));
		assertTrue(Origins.classAllowed(Origins.HUMAN, Origins.HEALER));
		assertFalse(Origins.classAllowed(Origins.HUMAN, Origins.CLASS_NONE));

		SorcererData d = created(Origins.HUMAN, Origins.CLAN_NONE);
		d.level = Origins.CLASS_MIN_LEVEL - 1;
		assertFalse(Origins.chooseClass(d, Origins.COMBAT));
		d.level = Origins.CLASS_MIN_LEVEL;
		assertTrue(Origins.chooseClass(d, Origins.COMBAT));
		assertFalse(Origins.chooseClass(d, Origins.MARKSMAN), "classe é escolhida uma vez");
		assertFalse(Origins.chooseSpec(d, 1));
		d.level = Origins.SPEC_MIN_LEVEL;
		assertFalse(Origins.chooseSpec(d, 3));
		assertTrue(Origins.chooseSpec(d, 2));
		assertEquals("guardian", Origins.specKey(d.sorcererClass, d.specialization));
	}

	@Test
	void classNeedsOrigin() {
		SorcererData d = new SorcererData();
		d.level = 50;
		assertFalse(Origins.chooseClass(d, Origins.COMBAT));
	}

	@Test
	void humanBonusEveryTenLevels() {
		assertEquals(0, Origins.humanBonusPoints(9));
		assertEquals(1, Origins.humanBonusPoints(10));
		assertEquals(5, Origins.humanBonusPoints(59));
		SorcererData d = created(Origins.HUMAN, Origins.ZENIN);
		int before = d.unspentPoints;
		Progression.setLevel(d, 20);
		int levelPoints = (20 - 1) * Progression.POINTS_PER_LEVEL;
		assertEquals(before + levelPoints + 2, d.unspentPoints);
	}

	@Test
	void restrictedAndVesselDerived() {
		SorcererData base = new SorcererData();
		base.setFlag(StoryFlags.CE_UNLOCKED, true);
		base.attributes[Attr.FOR] = 30;
		EnergyLogic.recomputeDerived(base);

		SorcererData r = created(Origins.RESTRICTED, Origins.CLAN_NONE);
		r.setFlag(StoryFlags.CE_UNLOCKED, true);
		r.attributes[Attr.FOR] = 30;
		EnergyLogic.recomputeDerived(r);
		// Corpo Restringido: ×1,4 físico × escalonamento 1,25 em FOR.
		assertEquals(base.effective[Attr.FOR] * 1.4f * 1.25f, r.effective[Attr.FOR], 1e-3);
		assertEquals(0f, r.effective[Attr.CTL], 1e-6);
		assertEquals(0, r.maxEnergy);
		assertFalse(Origins.usesEnergy(r.race));

		SorcererData v = created(Origins.VESSEL, Origins.VESSEL_SUKUNA);
		v.setFlag(StoryFlags.CE_UNLOCKED, true);
		EnergyLogic.recomputeDerived(v);
		// RSV inicial 5 + 2 do Sukuna, escalonamento 1,25, reserva ×1,25.
		assertEquals(Math.round((100f + 18f * 7 * 1.25f) * 100f * 1.25f), v.maxEnergy, 1);
		assertEquals(300, Origins.overloadTicks(Origins.VESSEL, 200));
		assertEquals(250, Origins.overloadTicks(v, 200));
		assertEquals(200, Origins.overloadTicks(Origins.HUMAN, 200));
	}

	@Test
	void raceStartingAttributesAndReset() {
		for (int race = 0; race < Origins.RACE_COUNT; race++) {
			SorcererData d = created(race, Origins.CLAN_NONE);
			for (int a = 0; a < Attr.COUNT; a++) {
				assertEquals(Origins.RACE_START[race][a], d.attributes[a], "raça " + race + " atributo " + a);
			}
			d.attributes[Attr.FOR] += 7; // pontos gastos pelo jogador ficam
			Origins.resetOrigin(d);
			assertEquals(7, d.attributes[Attr.FOR]);
			for (int a = 1; a < Attr.COUNT; a++) {
				assertEquals(0, d.attributes[a]);
			}
		}
	}

	@Test
	void raceScalingMultipliesEffective() {
		// Sem origem escolhida nada muda.
		assertEquals(1f, Origins.attrMultiplier(Origins.AWAKENED_CURSE, false, Attr.RES), 1e-6);
		assertEquals(1.05f, Origins.attrMultiplier(Origins.HUMAN, true, Attr.PER), 1e-6);
		assertEquals(1.25f * 1.4f, Origins.attrMultiplier(Origins.RESTRICTED, true, Attr.FOR), 1e-6);
		assertEquals(0.90f, Origins.attrMultiplier(Origins.VESSEL, true, Attr.AGI), 1e-6);

		SorcererData curse = created(Origins.AWAKENED_CURSE, Origins.CLAN_NONE);
		curse.attributes[Attr.RES] = 40;
		EnergyLogic.recomputeDerived(curse);
		assertEquals(40f * 1.25f, curse.effective[Attr.RES], 1e-4);
		assertEquals(40f * 1.25f, curse.baseEffectiveRes, 1e-4);
		// Cada raça tem pelo menos um atributo principal (>1,1) e nenhum fica abaixo de 0,9.
		for (int race = 0; race < Origins.RACE_COUNT; race++) {
			float best = 0f;
			for (int a = 0; a < Attr.COUNT; a++) {
				assertTrue(Origins.RACE_SCALING[race][a] >= 0.9f);
				best = Math.max(best, Origins.RACE_SCALING[race][a]);
			}
			assertTrue(best >= 1.05f);
		}
	}

	@Test
	void clanAndClassDurationsAndMultipliers() {
		SorcererData d = new SorcererData();
		assertEquals(100, Origins.controlTicks(d, 100));
		d.clan = Origins.INUMAKI;
		assertEquals(110, Origins.controlTicks(d, 100));
		assertEquals(110 + Origins.INUMAKI_SILENCE_BONUS, Origins.silenceTicks(d, 100));
		d.sorcererClass = Origins.BARRIER;
		assertEquals(132, Origins.controlTicks(d, 100));
		d.specialization = 1;
		assertEquals(198, Origins.rootTicks(d, 100));

		d.clan = Origins.GOJO;
		assertEquals(Origins.GOJO_COST_SCALE, Origins.clanCostMultiplier(d), 1e-6f);
		d.clan = Origins.KAMO;
		assertEquals(Origins.KAMO_HEAL_MULT, Origins.clanHealMultiplier(d), 1e-6f);
		d.clan = Origins.ZENIN;
		assertEquals(Origins.ZENIN_DODGE_STAMINA, Origins.clanDodgeStaminaMultiplier(d), 1e-6f);
	}

	@Test
	void legacySaveMigrationMapsClansAndInnates() {
		assertEquals(Origins.INUMAKI, Origins.migrateLegacyClan((byte) 1));
		assertEquals(Origins.GOJO, Origins.migrateLegacyClan((byte) 2));
		assertEquals(Origins.ZENIN, Origins.migrateLegacyClan((byte) 3));
		assertEquals(Origins.KAMO, Origins.migrateLegacyClan((byte) 4));
		assertEquals(Origins.CLAN_NONE, Origins.migrateLegacyClan((byte) 0));

		assertEquals(Origins.SHRINE, Origins.migrateLegacyInnate((byte) 0));
		assertEquals(Origins.DISASTER_FLAMES, Origins.migrateLegacyInnate((byte) 1));
		assertEquals(Origins.DISASTER_PLANTS, Origins.migrateLegacyInnate((byte) 2));
		assertEquals(Origins.CURSED_SPEECH, Origins.migrateLegacyInnate((byte) 3));
		assertEquals(Origins.CONSTRUCTION, Origins.migrateLegacyInnate((byte) 4));
		assertEquals(Origins.BLOOD_MANIPULATION, Origins.migrateLegacyInnate((byte) 5));
		assertEquals(Origins.BOOGIE_WOOGIE, Origins.migrateLegacyInnate((byte) 12));
		assertEquals(Origins.INNATE_NONE, Origins.migrateLegacyInnate((byte) -1));
	}

	@Test
	void summonSlots() {
		SorcererData d = new SorcererData();
		assertEquals(0, Origins.summonSlots(d));
		d.sorcererClass = Origins.SUMMONER;
		assertEquals(3, Origins.summonSlots(d));
		d.specialization = 2;
		assertEquals(5, Origins.summonSlots(d));
		d.race = Origins.AWAKENED_CURSE;
		assertEquals(6, Origins.summonSlots(d));
	}

	@Test
	void singleBladeCaps() {
		assertEquals(0f, Origins.singleBladeBonus(9), 1e-6);
		assertEquals(0.05f, Origins.singleBladeBonus(55), 1e-6);
		assertEquals(0.30f, Origins.singleBladeBonus(100000), 1e-6);
	}

	@Test
	void resetClearsEverything() {
		SorcererData d = created(Origins.HUMAN, Origins.KAMO);
		d.level = 50;
		Origins.chooseClass(d, Origins.HEALER);
		Origins.resetOrigin(d);
		assertFalse(d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
		assertEquals(Origins.INNATE_NONE, d.innate);
		assertEquals(Origins.CLASS_NONE, d.sorcererClass);
		for (short s : d.slots) {
			assertFalse(Techniques.isInnate(s));
		}
	}
}
