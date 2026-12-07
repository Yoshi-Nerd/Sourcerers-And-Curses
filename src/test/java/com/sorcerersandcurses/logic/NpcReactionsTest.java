package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NpcReactionsTest {
	private static SorcererData human(int karma, int fame) {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		d.level = 30;
		d.karma = karma;
		d.fame = fame;
		return d;
	}

	@Test
	void greetingFollowsExtremeKarmaBandsWithFallback() {
		assertEquals("npc.sorcerers.mentor.karma_low", NpcReactions.greetingKey(Quests.NPC_MENTOR, human(10, 0)));
		assertEquals("npc.sorcerers.principal.karma_high", NpcReactions.greetingKey(Quests.NPC_PRINCIPAL, human(90, 0)));
		assertNull(NpcReactions.greetingKey(Quests.NPC_YUJI, human(50, 0)), "faixa do meio usa a fala atual");
		assertNull(NpcReactions.greetingKey(Quests.NPC_YUJI, human(30, 0)), "Delinquente não é extremo");
		// Mesma String em cache (sem alocar a cada diálogo).
		assertSame(NpcReactions.greetingKey(Quests.NPC_MAKI, human(5, 0)), NpcReactions.greetingKey(Quests.NPC_MAKI, human(0, 0)));
		// Sem alinhamento (Maldição Desperta) nunca reage ao Karma.
		SorcererData curse = human(0, 0);
		curse.race = Origins.AWAKENED_CURSE;
		assertEquals(NpcReactions.BAND_NONE, NpcReactions.band(curse));
		assertNull(NpcReactions.greetingKey(Quests.NPC_MENTOR, curse));
	}

	@Test
	void renegadesReactToHighKarmaAndFame() {
		assertEquals("npc.sorcerers.junpei.distrust", NpcReactions.greetingKey(Quests.NPC_JUNPEI, human(70, 0)));
		assertNull(NpcReactions.greetingKey(Quests.NPC_KUROGANE, human(30, 0)));
		int renowned = Fame.THRESHOLDS[NpcReactions.FAME_RENOWNED];
		assertEquals("npc.sorcerers.kurogane.fame_known", NpcReactions.greetingKey(Quests.NPC_KUROGANE, human(30, renowned)));
		assertEquals("npc.sorcerers.nezumi.distrust", NpcReactions.greetingKey(Quests.NPC_NEZUMI, human(70, renowned)),
				"Karma alto pesa mais que a Fama");
	}

	@Test
	void shokoRefusesOnlyEvil() {
		assertTrue(NpcReactions.refusesService(human(10, 0), Quests.NPC_RCT_MASTER));
		assertFalse(NpcReactions.refusesService(human(25, 0), Quests.NPC_RCT_MASTER));
		assertFalse(NpcReactions.refusesService(human(10, 0), Quests.NPC_MENTOR));
	}

	@Test
	void arsenalPriceFollowsKarmaAndFameWithCap() {
		SorcererData d = human(50, 0);
		assertEquals(0, ArsenalShop.priceModPct(d));
		assertEquals(600, ArsenalShop.price(d, ArsenalShop.KATANA));
		d.karma = 5;
		assertEquals(25, ArsenalShop.priceModPct(d));
		assertEquals(750, ArsenalShop.price(d, ArsenalShop.KATANA), "Maligno paga +25%");
		d.karma = 90;
		assertEquals(540, ArsenalShop.price(d, ArsenalShop.KATANA), "Herói paga −10%");
		d.fame = Fame.THRESHOLDS[5];
		assertEquals(ArsenalShop.MIN_PRICE_PCT, ArsenalShop.priceModPct(d), "Herói Lendário bate no teto de desconto");
		d.karma = 5;
		assertEquals(15, ArsenalShop.priceModPct(d), "Fama alivia o sobrepreço do Maligno");
		SorcererData curse = human(5, 0);
		curse.race = Origins.AWAKENED_CURSE;
		assertEquals(0, ArsenalShop.priceModPct(curse), "sem alinhamento, Karma não pesa");
		assertEquals(ArsenalShop.reforgeCost(1), ArsenalShop.reforgePrice(human(50, 0), 1));
	}

	@Test
	void renownedFameUnlocksOneEliteContractPerSide() {
		int renowned = Fame.THRESHOLDS[NpcReactions.FAME_RENOWNED];
		SorcererData hero = human(70, Fame.THRESHOLDS[3]);
		assertFalse(MentorQuests.meetsRequirements(hero, MentorQuests.YAGA_ELITE), "Respeitado ainda não");
		hero.fame = renowned;
		assertTrue(MentorQuests.meetsRequirements(hero, MentorQuests.YAGA_ELITE));
		assertFalse(MentorQuests.meetsRequirements(hero, MentorQuests.KUROGANE_ELITE), "herói não pega o contrato sujo");
		SorcererData villain = human(20, renowned);
		assertTrue(MentorQuests.meetsRequirements(villain, MentorQuests.KUROGANE_ELITE));
		assertFalse(MentorQuests.meetsRequirements(villain, MentorQuests.YAGA_ELITE), "renegado não pega o contrato da Escola");
		assertTrue(MentorQuests.isRenegade(MentorQuests.KUROGANE_ELITE));
		assertFalse(MentorQuests.isRenegade(MentorQuests.YAGA_ELITE));
		// Maior que qualquer missão comum, mas sem passar do dobro do treino de Domínio.
		for (int id : new int[] {MentorQuests.YAGA_ELITE, MentorQuests.KUROGANE_ELITE}) {
			assertTrue(MentorQuests.REWARD_XP[id] > MentorQuests.REWARD_XP[MentorQuests.DOMAIN]);
			assertTrue(MentorQuests.REWARD_XP[id] <= 2 * MentorQuests.REWARD_XP[MentorQuests.DOMAIN]);
		}
		assertEquals(MentorQuests.REWARD_XP[MentorQuests.YAGA_ELITE], MentorQuests.REWARD_XP[MentorQuests.KUROGANE_ELITE]);
		assertEquals(MentorQuests.REWARD_YEN[MentorQuests.YAGA_ELITE], MentorQuests.REWARD_YEN[MentorQuests.KUROGANE_ELITE]);
		// Progresso: abate de Grau 1+.
		villain.mentorStage[MentorQuests.KUROGANE_ELITE] = MentorQuests.STAGE_ACTIVE;
		assertNotEquals(0L, MentorQuests.onKillHostile(villain, Grade.GRADE_1) & (1L << MentorQuests.KUROGANE_ELITE));
	}

	@Test
	void junpeiOutcomeAndKyotoReactionsWork() {
		SorcererData redeemed = human(50, 0);
		redeemed.setFlag(StoryFlags.JUNPEI_REDEEMED, true);
		assertEquals("npc.sorcerers.nanami.junpei_redeemed", NpcReactions.greetingKey(Quests.NPC_NANAMI, redeemed));
		assertEquals("npc.sorcerers.yuji.junpei_redeemed", NpcReactions.greetingKey(Quests.NPC_YUJI, redeemed));
		assertNull(NpcReactions.greetingKey(Quests.NPC_TODO, redeemed), "NPCs sem reação ao Junpei usam fala padrão");

		SorcererData fallen = human(30, 0);
		fallen.setFlag(StoryFlags.JUNPEI_FALLEN, true);
		assertEquals("npc.sorcerers.junpei.junpei_fallen", NpcReactions.greetingKey(Quests.NPC_JUNPEI, fallen));
		assertEquals("npc.sorcerers.nanami.junpei_fallen", NpcReactions.greetingKey(Quests.NPC_NANAMI, fallen));
		assertEquals("npc.sorcerers.todo.karma_high", NpcReactions.greetingKey(Quests.NPC_TODO, human(90, 0)));
	}
}
