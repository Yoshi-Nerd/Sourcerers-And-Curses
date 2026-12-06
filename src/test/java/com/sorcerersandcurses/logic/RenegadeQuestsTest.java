package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RenegadeQuestsTest {
	private static SorcererData evilHuman() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		d.level = 30;
		d.karma = 30;
		return d;
	}

	@Test
	void renegadesAreAppendedAtTheEndOfSavedFormats() {
		assertEquals(13, Quests.NPC_JUNPEI);
		assertEquals(15, Quests.NPC_NEZUMI);
		assertEquals(16, Quests.NPC_KEYS.length);
		assertEquals("junpei", Quests.NPC_KEYS[Quests.NPC_JUNPEI]);
		assertEquals(Quests.NPC_IJICHI + 1, Quests.INSTITUTE_NPCS);
		assertEquals(26, MentorQuests.FIRST_RENEGADE);
		assertEquals(36, MentorQuests.COUNT);
		assertEquals("nanami_2", MentorQuests.KEYS[MentorQuests.NANAMI_2]);
		int[] arrays = {MentorQuests.GOALS.length, MentorQuests.REWARD_XP.length, MentorQuests.REWARD_TP.length,
				MentorQuests.REWARD_FAME.length, MentorQuests.REWARD_YEN.length, MentorQuests.FLAGS.length,
				MentorQuests.KEYS.length, MentorQuests.NPC_ROLES.length};
		for (int n : arrays) {
			assertEquals(MentorQuests.COUNT, n);
		}
		for (int id = 0; id < MentorQuests.COUNT; id++) {
			assertEquals(MentorQuests.isRenegade(id), Quests.isRenegade(MentorQuests.NPC_ROLES[id]), "quest " + id);
		}
		for (int role : Quests.RENEGADE_NPCS) {
			assertTrue(MentorQuests.countForNpc(role) >= 2, "renegado com missões: " + role);
		}
	}

	@Test
	void onlyLowKarmaUnlocksAndDeliveringCostsKarma() {
		SorcererData d = evilHuman();
		d.karma = 41;
		assertFalse(MentorQuests.renegadeTrust(d));
		assertEquals(MentorQuests.TALK_LOCKED, MentorQuests.talk(d, MentorQuests.JUNPEI_1));
		assertFalse(MentorQuests.hasNpcMarker(d, Quests.NPC_JUNPEI));

		d.karma = MentorQuests.RENEGADE_KARMA_MAX;
		assertTrue(MentorQuests.hasNpcMarker(d, Quests.NPC_JUNPEI));
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(d, MentorQuests.JUNPEI_1));
		for (int i = 0; i < MentorQuests.GOALS[MentorQuests.JUNPEI_1]; i++) {
			assertTrue((MentorQuests.onKillHostile(d, Grade.GRADE_4) & (1L << MentorQuests.JUNPEI_1)) != 0);
		}
		int fame = d.fame;
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(d, MentorQuests.JUNPEI_1));
		assertEquals(MentorQuests.RENEGADE_KARMA_MAX + Karma.VILLAIN_SIDE_QUEST, d.karma, "entregar custa Karma");
		assertEquals(fame, d.fame, "renegados não dão Fama");
		// Sem Junpei 1, o 2 fica bloqueado; depois dele, libera.
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.peekStatus(d, MentorQuests.JUNPEI_2));

		// Maldição Desperta não tem Karma: os renegados nunca confiam nela.
		SorcererData curse = evilHuman();
		curse.race = Origins.AWAKENED_CURSE;
		assertFalse(MentorQuests.meetsRequirements(curse, MentorQuests.KUROGANE_1));
		// Heroico com Karma alto continua sem acesso.
		SorcererData hero = evilHuman();
		hero.karma = 90;
		assertFalse(MentorQuests.meetsRequirements(hero, MentorQuests.NEZUMI_1));
	}

	@Test
	void masksBeyondBit31AdvanceTheRightQuests() {
		SorcererData d = evilHuman();
		d.mentorStage[MentorQuests.NEZUMI_2] = MentorQuests.STAGE_ACTIVE;
		d.mentorStage[MentorQuests.KUROGANE_3] = MentorQuests.STAGE_ACTIVE;
		d.mentorStage[MentorQuests.NEZUMI_1] = MentorQuests.STAGE_ACTIVE;
		assertEquals(0L, MentorQuests.onKillHostile(d, Grade.GRADE_2) & (1L << MentorQuests.NEZUMI_2), "Grau 2 não conta");
		assertNotEquals(0L, MentorQuests.onKillHostile(d, Grade.GRADE_1) & (1L << MentorQuests.NEZUMI_2));
		assertNotEquals(0L, MentorQuests.onTechnique(d) & (1L << MentorQuests.KUROGANE_3));
		assertNotEquals(0L, MentorQuests.onDodge(d) & (1L << MentorQuests.NEZUMI_1));
		assertEquals(1, d.mentorProgress[MentorQuests.NEZUMI_2]);
		assertEquals(0, d.mentorProgress[1], "bit 33 não pode vazar para a missão 1 (RCT)");
	}

	@Test
	void renegadePathPaysTheSameAsTheHeroicReference() {
		// Referência heroica: Gojo + as 7 primeiras missões dos alunos/Nanami pós-Capítulo 1 (8 missões).
		int[] heroic = {MentorQuests.GOJO, MentorQuests.MEGUMI, MentorQuests.NOBARA, MentorQuests.YUJI,
				MentorQuests.MAKI, MentorQuests.TOGE, MentorQuests.PANDA, MentorQuests.NANAMI_1};
		int hx = 0, ht = 0, hy = 0, rx = 0, rt = 0, ry = 0, n = 0;
		for (int id : heroic) {
			hx += MentorQuests.REWARD_XP[id];
			ht += MentorQuests.REWARD_TP[id];
			hy += MentorQuests.REWARD_YEN[id];
		}
		for (int id = MentorQuests.FIRST_RENEGADE; id <= MentorQuests.NEZUMI_2; id++) {
			rx += MentorQuests.REWARD_XP[id];
			rt += MentorQuests.REWARD_TP[id];
			ry += MentorQuests.REWARD_YEN[id];
			assertEquals(0, MentorQuests.REWARD_FAME[id]);
			n++;
		}
		assertEquals(heroic.length, n, "8 missões renegadas");
		assertEquals(hx, rx, "XP total igual ao caminho heroico");
		assertEquals(ht, rt, "TP total igual");
		assertEquals(hy, ry, "Ienes totais iguais");
	}
}
