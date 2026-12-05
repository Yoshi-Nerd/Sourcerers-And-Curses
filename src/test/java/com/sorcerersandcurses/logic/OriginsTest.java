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
		SorcererData d = created(Origins.HUMAN, Origins.KUROGANE);
		assertEquals(Origins.IRON_SEEDS, d.innate);
		assertTrue(d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
		assertFalse(Origins.createOrigin(d, Origins.VESSEL, Origins.HIBANA, 0f, 0f));
		assertEquals(Origins.HUMAN, d.race);
		// As 3 habilidades base vão para os slots vazios.
		int inSlots = 0;
		for (byte s : d.slots) {
			if (Techniques.isInnate(s)) {
				assertEquals(Origins.IRON_SEEDS, Techniques.family(s));
				inSlots++;
			}
		}
		assertTrue(inSlots > 0);
	}

	@Test
	void racesWithoutClanIgnoreIt() {
		SorcererData restricted = created(Origins.RESTRICTED, Origins.NARUKAMI);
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
		assertFalse(Origins.isRare(Origins.rollInnate(0.69f, 0.99f, Origins.INNATE_NONE)));
		assertTrue(Origins.isRare(Origins.rollInnate(0.70f, 0f, Origins.INNATE_NONE)));
		// Todas as comuns e raras são alcançáveis; as de origem e a da Humanidade nunca saem.
		boolean[] seen = new boolean[Origins.INNATE_COUNT];
		for (int i = 0; i < 100; i++) {
			seen[Origins.rollInnate(0.1f, i / 100f, Origins.INNATE_NONE)] = true;
			seen[Origins.rollInnate(0.9f, i / 100f, Origins.INNATE_NONE)] = true;
		}
		for (int i = 0; i < Origins.INNATE_COUNT; i++) {
			assertEquals(Origins.rollable(i, Origins.POOL_HUMAN), seen[i], "família " + Origins.INNATE_KEYS[i]);
		}
		// O Dado do Destino nunca repete a atual.
		for (int i = 0; i < 100; i++) {
			assertNotEquals(Origins.BROKEN_MIRROR, Origins.rollInnate(0.9f, i / 100f, Origins.BROKEN_MIRROR));
		}
	}

	@Test
	void rerollOnlyForClanless() {
		SorcererData clan = created(Origins.HUMAN, Origins.HIBANA);
		assertFalse(Origins.reroll(clan, 0f, 0f));
		SorcererData free = created(Origins.HUMAN, Origins.CLAN_NONE);
		byte before = free.innate;
		assertTrue(Origins.reroll(free, 0f, 0f));
		assertNotEquals(before, free.innate);
		for (byte s : free.slots) {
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
		SorcererData d = created(Origins.HUMAN, Origins.KUROGANE);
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

		SorcererData v = created(Origins.VESSEL, Origins.HIBANA);
		v.setFlag(StoryFlags.CE_UNLOCKED, true);
		EnergyLogic.recomputeDerived(v);
		// RSV inicial 5 + 4 do Hibana, escalonamento 1,25, reserva ×1,25.
		assertEquals(Math.round((100f + 12f * 9 * 1.25f) * 100f * 1.25f), v.maxEnergy, 1);
		assertEquals(300, Origins.overloadTicks(Origins.VESSEL, 200));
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
	void clanAndClassDurations() {
		SorcererData d = new SorcererData();
		assertEquals(100, Origins.controlTicks(d, 100));
		d.clan = Origins.SHIRAITO;
		assertEquals(110, Origins.controlTicks(d, 100));
		d.sorcererClass = Origins.BARRIER;
		assertEquals(132, Origins.controlTicks(d, 100));
		d.specialization = 1;
		assertEquals(198, Origins.rootTicks(d, 100));
		d.clan = Origins.NARUKAMI;
		assertEquals(120 + Origins.NARUKAMI_SILENCE_BONUS, Origins.silenceTicks(d, 100));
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
		SorcererData d = created(Origins.VESSEL, Origins.NARUKAMI);
		d.level = 50;
		Origins.chooseClass(d, Origins.HEALER);
		Origins.resetOrigin(d);
		assertFalse(d.hasFlag(StoryFlags.ORIGIN_CHOSEN));
		assertEquals(Origins.INNATE_NONE, d.innate);
		assertEquals(Origins.CLASS_NONE, d.sorcererClass);
		for (byte s : d.slots) {
			assertFalse(Techniques.isInnate(s));
		}
	}
}
