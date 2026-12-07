package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Maldição Desperta (Feedback v4): 3 tipos, pools de técnica, Humanidade, energia, história, migração e reforço. */
class CurseTypesTest {
	private static SorcererData curse(int type, float roll, float pick, float humanity) {
		SorcererData d = new SorcererData();
		assertTrue(Origins.createOrigin(d, Origins.AWAKENED_CURSE, type, roll, pick, humanity));
		return d;
	}

	@Test
	void threeTypesWithTables() {
		assertEquals(3, Origins.CURSE_TYPE_COUNT);
		assertEquals(Origins.CURSE_TYPE_COUNT, Origins.CURSE_TYPE_KEYS.length);
		assertEquals(Origins.CURSE_TYPE_COUNT, Origins.CURSE_TYPE_START.length);
		for (int t = 1; t < Origins.CURSE_TYPE_COUNT; t++) {
			int sum = 0;
			for (int v : Origins.CURSE_TYPE_START[t]) {
				sum += v;
			}
			assertEquals(6, sum, "tipo " + Origins.CURSE_TYPE_KEYS[t] + " soma 6 pontos");
		}
		for (int t = 0; t < Origins.CURSE_TYPE_COUNT; t++) {
			assertTrue(Origins.validOrigin(Origins.AWAKENED_CURSE, t));
		}
		assertFalse(Origins.validOrigin(Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_COUNT));
		assertEquals("curse_type.sorcerers.disease", Origins.originLangKey(Origins.AWAKENED_CURSE, Origins.DISEASE_TYPE));
		assertEquals("clan.sorcerers.gojo", Origins.originLangKey(Origins.HUMAN, Origins.GOJO));
	}

	@Test
	void disasterRollsOnlyElementsUniformly() {
		boolean[] seen = new boolean[Origins.INNATE_COUNT];
		for (int i = 0; i < 200; i++) {
			for (float roll : new float[] {0.05f, 0.95f}) {
				SorcererData d = curse(Origins.DISASTER, roll, i / 200f, 0f);
				assertTrue(Origins.isElemental(d.innate), "desastre: só elemento, tirou " + d.innate);
				assertFalse(Origins.isHumanityCurse(d), "Humanidade só sem tipo");
				seen[d.innate] = true;
			}
		}
		for (int i = 0; i < Origins.INNATE_COUNT; i++) {
			assertEquals(Origins.isElemental(i), seen[i], "pool do desastre: " + Origins.INNATE_KEYS[i]);
		}
	}

	@Test
	void diseaseRollsOnlyDiseases() {
		boolean[] seen = new boolean[Origins.INNATE_COUNT];
		for (int i = 0; i < 100; i++) {
			SorcererData d = curse(Origins.DISEASE_TYPE, 0.5f, i / 100f, 0f);
			assertTrue(Origins.isDisease(d.innate));
			seen[d.innate] = true;
		}
		assertTrue(seen[Origins.DISASTER_PLANTS], "Doença usa Plantas da Calamidade temporariamente até a Fase 11");
		assertEquals(Origins.PLAGUE, Origins.curseAspect(curse(Origins.DISEASE_TYPE, 0f, 0f, 1f)), "passivo Portador");
	}

	@Test
	void plainCurseRollsTheRestAndGetsPoints() {
		for (int i = 0; i < 100; i++) {
			for (float roll : new float[] {0.1f, 0.9f}) {
				SorcererData d = curse(Origins.CURSE_TYPE_NONE, roll, i / 100f, 0.5f);
				assertNotEquals(Origins.BOOGIE_WOOGIE, d.innate, "Boogie Woogie só para feiticeiros humanos");
				assertTrue(Origins.rollable(d.innate, Origins.POOL_CURSE));
				assertEquals(new SorcererData().unspentPoints + Origins.CLANLESS_BONUS_POINTS, d.unspentPoints);
			}
		}
		assertEquals(new SorcererData().unspentPoints, curse(Origins.DISASTER, 0f, 0f, 1f).unspentPoints, "com tipo, sem +3");
	}

	@Test
	void boogieWoogieOnlyForHumanSorcerers() {
		for (int pool : new int[] {Origins.POOL_CURSE, Origins.POOL_DISASTER, Origins.POOL_DISEASE}) {
			assertFalse(Origins.rollable(Origins.BOOGIE_WOOGIE, pool), "pool " + pool);
		}
		assertTrue(Origins.rollable(Origins.BOOGIE_WOOGIE, Origins.POOL_HUMAN));
		assertEquals(Origins.POOL_HUMAN, Origins.poolOf(Origins.HUMAN, Origins.CLAN_NONE));
		assertEquals(Origins.POOL_HUMAN, Origins.poolOf(Origins.VESSEL, Origins.VESSEL_SPECIAL_CURSE));
		assertEquals(Origins.POOL_CURSE, Origins.poolOf(Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_NONE));
		for (int i = 0; i < 200; i++) {
			assertNotEquals(Origins.BOOGIE_WOOGIE, Origins.rollInnate(0.95f, i / 200f, Origins.INNATE_NONE, Origins.POOL_CURSE));
		}
	}

	@Test
	void humanityRollIsPausedUntilPhase11() {
		SorcererData born = curse(Origins.CURSE_TYPE_NONE, 0f, 0f, 0f);
		assertFalse(Origins.isHumanityCurse(born));
		assertEquals(0.0f, Origins.HUMANITY_CHANCE, 1e-6f);
	}

	@Test
	void destinyDieStaysInsideThePool() {
		SorcererData disaster = curse(Origins.DISASTER, 0.1f, 0f, 1f);
		SorcererData disease = curse(Origins.DISEASE_TYPE, 0.1f, 0f, 1f);
		SorcererData plain = curse(Origins.CURSE_TYPE_NONE, 0.1f, 0f, 1f);
		for (int i = 0; i < 50; i++) {
			float roll = i % 2 == 0 ? 0.1f : 0.9f;
			assertTrue(Origins.reroll(disaster, roll, i / 50f));
			assertTrue(Origins.isElemental(disaster.innate));
			assertTrue(Origins.reroll(disease, roll, i / 50f));
			assertTrue(Origins.isDisease(disease.innate));
			assertTrue(Origins.reroll(plain, roll, i / 50f));
			assertTrue(Origins.rollable(plain.innate, Origins.POOL_CURSE));
		}
	}

	@Test
	void curseStartsWithEnergyUnlockedAndFull() {
		SorcererData d = curse(Origins.DISEASE_TYPE, 0.3f, 0.3f, 1f);
		assertTrue(d.hasFlag(StoryFlags.CE_UNLOCKED));
		assertTrue(d.maxEnergy > 0);
		assertEquals(d.maxEnergy, d.energy);
		SorcererData h = new SorcererData();
		Origins.createOrigin(h, Origins.HUMAN, Origins.GOJO, 0f, 0f);
		assertFalse(h.hasFlag(StoryFlags.CE_UNLOCKED), "feiticeiro desbloqueia pela história");
	}

	@Test
	void cursesCannotDoStoryYet() {
		assertFalse(Origins.canDoStory(curse(Origins.CURSE_TYPE_NONE, 0f, 0f, 1f)));
		SorcererData h = new SorcererData();
		Origins.createOrigin(h, Origins.HUMAN, Origins.CLAN_NONE, 0f, 0f);
		assertTrue(Origins.canDoStory(h));
		assertTrue(Origins.canDoStory(new SorcererData()), "antes da criação nada é bloqueado");
	}

	@Test
	void typePassives() {
		SorcererData disaster = curse(Origins.DISASTER, 0f, 0f, 1f);
		SorcererData plain = curse(Origins.CURSE_TYPE_NONE, 0f, 0f, 1f);
		assertEquals(Origins.areaMultiplier(plain) * Origins.DISASTER_AREA, Origins.areaMultiplier(disaster), 1e-5f, "Calamidade");
		assertEquals(Origins.PLAIN_CURSE_FEED_PERCENT, Origins.curseFeedPercent(plain));
		assertTrue(Origins.curseFeedPercent(disaster) < Origins.PLAIN_CURSE_FEED_PERCENT);
		assertNotEquals(0, Origins.curseAspect(disaster), "o elemento sorteado dá o bônus do desastre");
		assertEquals(0, Origins.curseAspect(plain));
	}

	@Test
	void formatFiveOriginsMigrate() {
		assertEquals(Origins.CURSE_TYPE_NONE, Origins.migrateCurseOrigin(0));
		for (int o = Origins.TYPHOON; o <= Origins.FOREST; o++) {
			assertEquals(Origins.DISASTER, Origins.migrateCurseOrigin(o));
		}
		assertEquals(Origins.DISEASE_TYPE, Origins.migrateCurseOrigin(Origins.PLAGUE));
		assertEquals(Origins.CURSE_TYPE_NONE, Origins.migrateCurseOrigin(42));
		// Antiga Peste (sem técnica de doença) vira Doença com Plantas da Calamidade.
		SorcererData d = curse(Origins.CURSE_TYPE_NONE, 0.1f, 0f, 1f);
		d.setFlag(StoryFlags.CE_UNLOCKED, false);
		d.clan = Origins.migrateCurseOrigin(Origins.PLAGUE);
		Origins.migrateCurse(d);
		assertEquals(Origins.DISASTER_PLANTS, d.innate);
		assertTrue(d.hasFlag(StoryFlags.CE_UNLOCKED), "maldição antiga ganha a energia desbloqueada");
		// Desastre sem elemental passa para Chamas da Calamidade.
		SorcererData t = curse(Origins.DISASTER, 0f, 0f, 1f);
		t.innate = Origins.SHRINE;
		Origins.migrateCurse(t);
		assertEquals(Origins.DISASTER_FLAMES, t.innate);
		// Humano não é tocado.
		SorcererData h = new SorcererData();
		Origins.createOrigin(h, Origins.HUMAN, Origins.CLAN_NONE, 0f, 0f);
		Origins.migrateCurse(h);
		assertFalse(h.hasFlag(StoryFlags.CE_UNLOCKED));
	}

	@Test
	void curseReinforceIsFreeButWeaker() {
		SorcererData d = curse(Origins.DISASTER, 0f, 0f, 1f);
		d.attributes[Attr.CTL] = 40;
		EnergyLogic.recomputeDerived(d);
		assertEquals(0, Origins.reinforceDrain(d, 100));
		assertEquals(Origins.CURSE_REINFORCE_STRENGTH, Origins.reinforceStrength(d), 1e-6f);
		d.energy = d.maxEnergy / 2;
		int before = d.energy;
		d.reinforcing = true;
		for (long now = 0; now < 200; now += 5) {
			EnergyLogic.update(d, now);
		}
		assertTrue(d.reinforcing);
		assertTrue(d.energy >= before, "maldição não gasta energia no reforço");
		SorcererData h = new SorcererData();
		Origins.createOrigin(h, Origins.HUMAN, Origins.GOJO, 0f, 0f);
		h.setFlag(StoryFlags.CE_UNLOCKED, true);
		h.attributes[Attr.CTL] = 40;
		h.reinforcing = true;
		EnergyLogic.recomputeDerived(h);
		EnergyLogic.recomputeDerived(d);
		assertTrue(h.reinforceAttrBonus > 0);
		assertEquals(Math.round(h.reinforceAttrBonus * Origins.CURSE_REINFORCE_STRENGTH), d.reinforceAttrBonus, 1);
		assertTrue(EnergyLogic.reinforceDamageTaken(d) > EnergyLogic.reinforceDamageTaken(h));
	}

	@Test
	void persistentCopyKeepsTheWholeSheet() {
		SorcererData d = curse(Origins.DISASTER, 0.3f, 0.4f, 1f);
		d.level = 30;
		d.xp = 123;
		d.trainingPoints = 55;
		d.sorcererClass = Origins.COMBAT;
		d.classLevel = 10;
		d.treeRanks[0] = 2;
		d.slots[2] = (short) Techniques.innateTech(d.innate, 0);
		d.masteryXp[5] = 999;
		d.reinforcing = true;
		SorcererData n = new SorcererData();
		n.copyPersistentFrom(d);
		assertEquals(d.race, n.race);
		assertEquals(d.clan, n.clan);
		assertEquals(d.innate, n.innate);
		assertEquals(d.storyFlags, n.storyFlags);
		assertEquals(30, n.level);
		assertEquals(123, n.xp);
		assertEquals(55, n.trainingPoints);
		assertEquals(Origins.COMBAT, n.sorcererClass);
		assertEquals(10, n.classLevel);
		assertEquals(2, n.treeRanks[0]);
		assertArrayEquals(d.slots, n.slots);
		assertArrayEquals(d.masteryXp, n.masteryXp);
		assertArrayEquals(d.attributes, n.attributes);
		assertFalse(n.reinforcing, "estado de execução não é copiado");
		assertFalse(Origins.createOrigin(n, Origins.HUMAN, Origins.CLAN_NONE, 0f, 0f), "a escolha continua travada");
	}
}
