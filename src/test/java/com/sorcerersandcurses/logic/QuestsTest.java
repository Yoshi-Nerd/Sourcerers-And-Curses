package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuestsTest {
	private static SorcererData human() {
		SorcererData d = new SorcererData();
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		return d;
	}

	@Test
	void registryIsConsistent() {
		assertTrue(Quests.COUNT >= 6 && Quests.COUNT <= 64);
		for (int q = 0; q < Quests.COUNT; q++) {
			Quests.Quest def = Quests.get(q);
			assertTrue(def.prereq == Quests.NONE || Quests.valid(def.prereq), def.key + ": pré-requisito válido");
			assertEquals(q, Quests.byKey(def.key));
			for (int o = 0; o < def.objectives(); o++) {
				assertTrue(def.count[o] >= 1);
			}
		}
		assertEquals("ch1_q01", Quests.get(Quests.CH1_AWAKENING).key);
		assertEquals("ch1_q06", Quests.get(Quests.CH1_PROMOTION).key);
		// A corrente segue a ordem da história, terminando na promoção.
		int q = Quests.STORY_ORDER[0];
		for (int i = 1; i < Quests.COUNT; i++) {
			assertEquals(Quests.STORY_ORDER[i], Quests.next(q), "depois de " + Quests.get(q).key);
			q = Quests.STORY_ORDER[i];
		}
		assertEquals(Quests.CH1_PROMOTION, q);
		assertEquals(6, Quests.curseCount(Quests.CH1_RUMORS));
	}

	@Test
	void autoStartNeedsOriginAndStory() {
		SorcererData fresh = new SorcererData();
		assertEquals(Quests.NONE, Quests.firstAvailable(fresh), "sem personagem criado");
		SorcererData d = human();
		assertEquals(Quests.CH1_AWAKENING, Quests.firstAvailable(d));
		assertFalse(Quests.start(d, Quests.CH1_MENTOR), "pré-requisito");
		SorcererData curse = human();
		curse.race = Origins.AWAKENED_CURSE;
		assertEquals(Quests.NONE, Quests.firstAvailable(curse), "Maldição Desperta fica fora");
		assertFalse(Quests.forceStart(curse, Quests.CH1_AWAKENING));
	}

	@Test
	void awakeningUnlocksEnergy() {
		SorcererData d = human();
		assertTrue(Quests.start(d, Quests.CH1_AWAKENING));
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.TALK, Quests.NPC_MENTOR));
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.USE_ITEM, 99), "outro item");
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.USE_ITEM, Quests.ITEM_FINGER));
		assertTrue(d.hasFlag(StoryFlags.CE_UNLOCKED));
		assertTrue(Quests.isDone(d, Quests.CH1_AWAKENING));
		assertEquals(Quests.NONE, d.quest);
		assertEquals(Quests.CH1_MENTOR, Quests.next(Quests.CH1_AWAKENING));
		assertTrue(d.xp > 0 || d.level > 1, "XP da missão");
	}

	@Test
	void objectivesAreSequential() {
		SorcererData d = human();
		d.questsDone = 1L;
		assertTrue(Quests.start(d, Quests.CH1_MENTOR));
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.BLOCK, 0), "bloqueio antes de falar não conta");
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL), "NPC errado");
		assertEquals(Quests.OBJECTIVE_DONE, Quests.onEvent(d, Quests.TALK, Quests.NPC_MENTOR));
		assertEquals(1, Quests.objective(d));
		for (int i = 0; i < 4; i++) {
			assertEquals(Quests.PROGRESS, Quests.onEvent(d, Quests.BLOCK, 0));
		}
		assertEquals(Quests.OBJECTIVE_DONE, Quests.onEvent(d, Quests.BLOCK, 0));
		assertEquals(Quests.REINFORCE_HIT, Quests.objectiveType(d));
		for (int i = 0; i < 9; i++) {
			Quests.onEvent(d, Quests.REINFORCE_HIT, 0);
		}
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.REINFORCE_HIT, 0));
		assertEquals(0, d.questProgress[0], "progresso zerado ao concluir");
		assertTrue(Techniques.knows(d, Techniques.DIVERGENT_FIST), "a mentora ensina o Punho Divergente");
	}

	@Test
	void areaAndBossFlow() {
		SorcererData d = human();
		d.questsDone = (1L << Quests.CH1_DETENTION) - 1;
		assertTrue(Quests.start(d, Quests.CH1_DETENTION));
		Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL);
		assertTrue(Quests.needsAnchor(d));
		assertEquals(Quests.NO_CHANGE, Quests.checkState(d, 0, 64, 0), "sem área marcada");
		Quests.setAnchor(d, 100, 64, 0);
		assertFalse(Quests.needsAnchor(d));
		assertEquals(Quests.NO_CHANGE, Quests.checkState(d, 0, 64, 0), "longe");
		assertEquals(Quests.NO_CHANGE, Quests.checkState(d, 100, 120, 0), "muito acima");
		assertEquals(Quests.OBJECTIVE_DONE, Quests.checkState(d, 97, 65, 2));
		assertFalse(d.questAnchorSet);
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.KILL, Quests.TARGET_HOSTILE), "só o chefe conta");
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.KILL, Quests.TARGET_BOSS));
	}

	@Test
	void promotionGivesGrade3AndClosesChapter() {
		SorcererData d = human();
		d.questsDone = ((1L << Quests.COUNT) - 1) & ~(1L << Quests.CH1_PROMOTION);
		assertTrue(Quests.start(d, Quests.CH1_PROMOTION));
		assertEquals(Quests.NO_CHANGE, Quests.checkState(d, 0, 0, 0), "nível baixo");
		Progression.setLevel(d, Quests.PROMOTION_LEVEL);
		int points = d.unspentPoints;
		assertEquals(Quests.OBJECTIVE_DONE, Quests.checkState(d, 0, 0, 0));
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL));
		assertEquals(Grade.GRADE_3, d.grade);
		assertTrue(d.unspentPoints >= points + Progression.POINTS_PER_PROMOTION);
		assertTrue(d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED));
		assertEquals(Quests.NONE, Quests.next(Quests.CH1_PROMOTION));
		assertEquals(Quests.NONE, Quests.firstAvailable(d), "capítulo 1 inteiro concluído");
	}

	@Test
	void resetClearsProgressButKeepsFlags() {
		SorcererData d = human();
		Quests.start(d, Quests.CH1_AWAKENING);
		Quests.onEvent(d, Quests.USE_ITEM, Quests.ITEM_FINGER);
		Quests.reset(d);
		assertEquals(0L, d.questsDone);
		assertTrue(d.hasFlag(StoryFlags.CE_UNLOCKED));
		assertEquals(Quests.CH1_AWAKENING, Quests.firstAvailable(d));
		assertTrue(Quests.forceStart(d, Quests.CH1_BUILDING), "comando de teste ignora pré-requisito");
		assertEquals(Quests.CH1_BUILDING, d.quest);
	}

	@Test
	void copyKeepsQuests() {
		SorcererData d = human();
		d.questsDone = 3L;
		Quests.start(d, Quests.CH1_EVALUATION);
		Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL);
		SorcererData c = new SorcererData();
		c.copyPersistentFrom(d);
		assertEquals(d.quest, c.quest);
		assertEquals(3L, c.questsDone);
		assertEquals(1, c.questProgress[0]);
	}
}
