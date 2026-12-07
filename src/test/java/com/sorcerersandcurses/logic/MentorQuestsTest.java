package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MentorQuestsTest {
	@Test
	void simpleDomainMentorSideQuestFlow() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.level = 10;
		d.attributes[Attr.RSV] = 5;
		assertEquals(MentorQuests.TALK_LOCKED, MentorQuests.talk(d, MentorQuests.SIMPLE));
		assertFalse(MentorQuests.hasMarker(d, MentorQuests.SIMPLE));

		d.level = 25;
		d.attributes[Attr.RSV] = 20;
		assertTrue(MentorQuests.hasMarker(d, MentorQuests.SIMPLE));
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(d, MentorQuests.SIMPLE));
		assertFalse(MentorQuests.hasMarker(d, MentorQuests.SIMPLE));

		for (int i = 0; i < 9; i++) {
			assertTrue(MentorQuests.onBlockOrParry(d));
		}
		assertEquals(MentorQuests.TALK_PROGRESS, MentorQuests.talk(d, MentorQuests.SIMPLE));
		assertTrue(MentorQuests.onBlockOrParry(d));
		assertTrue(MentorQuests.hasMarker(d, MentorQuests.SIMPLE));

		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(d, MentorQuests.SIMPLE));
		assertTrue(d.hasFlag(StoryFlags.SIMPLE_DOMAIN_LEARNED));
		assertEquals(MentorQuests.TALK_ALREADY, MentorQuests.talk(d, MentorQuests.SIMPLE));
	}

	@Test
	void rctAndDomainMentorsRespectRaceAndMastery() {
		SorcererData curse = new SorcererData();
		curse.race = Origins.AWAKENED_CURSE;
		curse.level = 60;
		curse.attributes[Attr.CTL] = 40;
		curse.attributes[Attr.RSV] = 30;
		curse.innate = Origins.DISASTER_FLAMES;
		Techniques.addMasteryXp(curse, Techniques.innateTech(Origins.DISASTER_FLAMES, 0), Techniques.xpForLevel(4));
		assertFalse(MentorQuests.meetsRequirements(curse, MentorQuests.RCT), "Maldição não faz treino de Reversa");
		assertTrue(MentorQuests.meetsRequirements(curse, MentorQuests.DOMAIN), "Maldição pode aprender Domínio");

		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(curse, MentorQuests.DOMAIN));
		assertEquals(0, MentorQuests.onKillHostile(curse, Grade.GRADE_3)); // precisa Grau 1+
		for (int i = 0; i < 3; i++) {
			assertNotEquals(0, MentorQuests.onKillHostile(curse, Grade.GRADE_1));
		}
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(curse, MentorQuests.DOMAIN));
		assertTrue(curse.hasFlag(StoryFlags.DOMAIN_LEARNED));
	}

	@Test
	void postChapter1CanonicalSideQuestsUnlockAndTrackProgress() {
		SorcererData d = new SorcererData();
		d.race = Origins.HUMAN;
		d.level = 15;
		// Antes de fechar o Capítulo 1, side-quests canônicas ficam bloqueadas
		assertEquals(MentorQuests.TALK_LOCKED, MentorQuests.peekStatus(d, MentorQuests.YUJI));
		assertFalse(MentorQuests.hasMarker(d, MentorQuests.YUJI));
		assertEquals(MentorQuests.TALK_LOCKED, MentorQuests.peekStatus(d, MentorQuests.GOJO));

		// Após fechar Capítulo 1, marcador azul aparece para os personagens canônicos
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.peekStatus(d, MentorQuests.YUJI));
		assertTrue(MentorQuests.hasMarker(d, MentorQuests.YUJI));
		assertTrue(MentorQuests.hasMarker(d, MentorQuests.GOJO));
		assertEquals(MentorQuests.YUJI, MentorQuests.mentorForNpc(Quests.NPC_YUJI));
		assertEquals(MentorQuests.YAGA_1, MentorQuests.mentorForNpc(Quests.NPC_PRINCIPAL));
		assertTrue(MentorQuests.hasNpcMarker(d, Quests.NPC_PRINCIPAL));

		// Aceita e progride Yuji (25 golpes reforçados) + Gojo (20 técnicas)
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(d, MentorQuests.YUJI));
		assertEquals(MentorQuests.YUJI, MentorQuests.resolvedTracked(d));
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(d, MentorQuests.GOJO));
		assertEquals(MentorQuests.GOJO, MentorQuests.resolvedTracked(d));
		for (int i = 0; i < MentorQuests.GOALS[MentorQuests.YUJI]; i++) {
			assertTrue((MentorQuests.onReinforceHit(d) & (1 << MentorQuests.YUJI)) != 0);
		}
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.peekStatus(d, MentorQuests.YUJI));
		assertTrue(MentorQuests.hasMarker(d, MentorQuests.YUJI));
		int fameBefore = d.fame;
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(d, MentorQuests.YUJI));
		assertTrue(d.fame >= fameBefore + MentorQuests.REWARD_FAME[MentorQuests.YUJI]);
		assertEquals(MentorQuests.TALK_ALREADY, MentorQuests.peekStatus(d, MentorQuests.YUJI));
		assertFalse(MentorQuests.hasMarker(d, MentorQuests.YUJI));
		// Concluir Yuji 1 libera Yuji 2 (Impactos Ressonantes) no mesmo NPC!
		assertTrue(MentorQuests.hasNpcMarker(d, Quests.NPC_YUJI));
		assertEquals(MentorQuests.YUJI_2, MentorQuests.activeOrNextForNpc(d, Quests.NPC_YUJI));
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(d, MentorQuests.YUJI_2));
		for (int i = 0; i < MentorQuests.GOALS[MentorQuests.YUJI_2]; i++) {
			assertTrue((MentorQuests.onImpact(d) & (1 << MentorQuests.YUJI_2)) != 0);
		}
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(d, MentorQuests.YUJI_2));

		// Diretor Yaga: treino no Boneco de Treino -> Yaga 2
		assertEquals(MentorQuests.TALK_STARTED, MentorQuests.talk(d, MentorQuests.YAGA_1));
		for (int i = 0; i < MentorQuests.GOALS[MentorQuests.YAGA_1]; i++) {
			assertTrue((MentorQuests.onDummyHit(d) & (1 << MentorQuests.YAGA_1)) != 0);
		}
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(d, MentorQuests.YAGA_1));
		assertEquals(MentorQuests.YAGA_2, MentorQuests.activeOrNextForNpc(d, Quests.NPC_PRINCIPAL));

		// Todos os 11 NPCs possuem pelo menos 2 side-quests.
		for (int role = 0; role < Quests.SIDE_QUEST_NPCS; role++) {
			assertTrue(MentorQuests.countForNpc(role) >= 2, "NPC " + role + " precisa de >= 2 side-quests");
		}

		for (int i = 0; i < MentorQuests.GOALS[MentorQuests.GOJO]; i++) {
			assertTrue((MentorQuests.onTechnique(d) & (1 << MentorQuests.GOJO)) != 0);
		}
		assertEquals(MentorQuests.TALK_COMPLETED, MentorQuests.talk(d, MentorQuests.GOJO));
	}
}
