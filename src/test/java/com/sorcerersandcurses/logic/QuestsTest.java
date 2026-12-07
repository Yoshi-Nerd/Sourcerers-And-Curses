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
		// A corrente segue a ordem da história, terminando na Promoção a Grau 1 do Capítulo 3.
		int q = Quests.STORY_ORDER[0];
		for (int i = 1; i < Quests.COUNT; i++) {
			assertEquals(Quests.STORY_ORDER[i], Quests.next(q), "depois de " + Quests.get(q).key);
			q = Quests.STORY_ORDER[i];
		}
		assertEquals(Quests.CH3_PROMOTION, q);
		assertEquals(6, Quests.curseCount(Quests.CH1_RUMORS));
		assertEquals(12, Quests.chapterCount(2), "Capítulo 2 tem 12 missões");
		assertEquals(6, Quests.chapterCount(Quests.JUNPEI_CHAPTER), "Interlúdio do Arco do Junpei tem 6 missões");
		assertEquals(Quests.CH2_PROMOTION, Quests.get(Quests.JP_Q01).prereq, "o Interlúdio começa depois da Promoção a Grau 2");
		assertTrue(Quests.get(Quests.JP_Q05).major, "chefe do ginásio vale 6 pontos");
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
		assertFalse(Techniques.knows(d, Techniques.DIVERGENT_FIST), "Punho Divergente agora vem da Árvore de Auras");
	}

	@Test
	void areaAndBossFlow() {
		SorcererData d = human();
		d.questsDone = (1L << Quests.CH1_DETENTION) - 1;
		assertTrue(Quests.start(d, Quests.CH1_DETENTION));
		Quests.onEvent(d, Quests.TALK, Quests.NPC_MEGUMI);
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
	void promotionGivesGrade3AndChainsIntoChapter2() {
		SorcererData d = human();
		// Marca todo o Cap 1 exceto CH1_PROMOTION como concluído
		d.questsDone = ((1L << 9) - 1) & ~(1L << Quests.CH1_PROMOTION);
		assertTrue(Quests.start(d, Quests.CH1_PROMOTION));
		assertEquals(Quests.NO_CHANGE, Quests.checkState(d, 0, 0, 0), "nível baixo");
		Progression.setLevel(d, Quests.PROMOTION_LEVEL);
		int points = d.unspentPoints;
		assertEquals(Quests.OBJECTIVE_DONE, Quests.checkState(d, 0, 0, 0));
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL));
		assertEquals(Grade.GRADE_3, d.grade);
		assertTrue(d.unspentPoints >= points + Progression.POINTS_PER_PROMOTION);
		assertTrue(d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED));
		assertEquals(Quests.CH2_Q01, Quests.next(Quests.CH1_PROMOTION));
		assertEquals(Quests.CH2_Q01, Quests.firstAvailable(d), "Capítulo 2 inicia após promoção a Grau 3");
	}

	@Test
	void chapter2DuelsHighGradeAndPromotionWork() {
		SorcererData d = human();
		// Duelo contra Nanami (CH2_Q03)
		assertTrue(Quests.forceStart(d, Quests.CH2_Q03));
		assertEquals(Quests.OBJECTIVE_DONE, Quests.onEvent(d, Quests.TALK, Quests.NPC_NANAMI));
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.SPARRING_WIN, Quests.NPC_MAKI), "NPC errado");
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.SPARRING_WIN, Quests.NPC_NANAMI));

		// Caça de alto grau (CH2_Q07) aceita Grau 2, 1, Semi-Especial, Especial
		assertTrue(Quests.forceStart(d, Quests.CH2_Q07));
		assertEquals(Quests.NO_CHANGE, Quests.onEvent(d, Quests.HIGH_GRADE_KILL, Grade.GRADE_3));
		for (int i = 0; i < 5; i++) {
			assertEquals(Quests.PROGRESS, Quests.onEvent(d, Quests.HIGH_GRADE_KILL, Grade.GRADE_2));
		}
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.HIGH_GRADE_KILL, Grade.GRADE_1));

		// Promoção a Grau 2 (CH2_PROMOTION)
		assertTrue(Quests.forceStart(d, Quests.CH2_PROMOTION));
		Progression.setLevel(d, Quests.CH2_PROMOTION_LEVEL);
		assertEquals(Quests.OBJECTIVE_DONE, Quests.checkState(d, 0, 0, 0));
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL));
		assertEquals(Grade.GRADE_2, d.grade);
		assertTrue(d.hasFlag(StoryFlags.CHAPTER_2_COMPLETED));
		assertEquals(Quests.JP_Q01, Quests.next(Quests.CH2_PROMOTION), "o Interlúdio vem depois");
		assertEquals(Quests.CH3_Q01, Quests.next(Quests.JP_Q06), "o Capítulo 3 vem depois do Interlúdio");
		assertEquals(Quests.NONE, Quests.next(Quests.CH3_PROMOTION));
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

	@Test
	void storyQuestsGrantScaledAttributePoints() {
		int total = 0;
		for (int q = 0; q < Quests.COUNT; q++) {
			int pts = Quests.storyPoints(q);
			assertTrue(pts >= Quests.MIN_STORY_POINTS && pts <= Quests.MAJOR_STORY_POINTS, Quests.get(q).key);
			total += pts;
		}
		assertEquals(1, Quests.storyPoints(Quests.CH1_AWAKENING), "missão fácil = 1");
		assertEquals(2, Quests.storyPoints(Quests.byKey("ch2_q07")), "missão comum difícil = 2");
		assertEquals(6, Quests.storyPoints(Quests.CH1_DETENTION), "chefe Portador de Dedo = 6");
		assertEquals(6, Quests.storyPoints(Quests.CH1_PROMOTION), "promoção Grau 3 = 6");
		assertEquals(6, Quests.storyPoints(Quests.byKey("ch2_q10")), "chefe Mahito = 6");
		assertEquals(6, Quests.storyPoints(Quests.byKey("ch2_q03")), "duelo canônico = 6");
		int ch1 = 0;
		int ch2 = 0;
		for (int q = 0; q < Quests.COUNT; q++) {
			if (Quests.get(q).chapter == 1) {
				ch1 += Quests.storyPoints(q);
			} else if (Quests.get(q).chapter == 2) {
				ch2 += Quests.storyPoints(q);
			}
		}
		// Sugestão 1 (revisão da curva): comuns 1..3, chefes/duelos/promoções 6.
		assertEquals(19, ch1, "total do Capítulo 1");
		assertEquals(40, ch2, "total do Capítulo 2");
		int jp = 0;
		for (int q = Quests.JP_Q01; q <= Quests.JP_Q06; q++) {
			jp += Quests.storyPoints(q);
		}
		assertEquals(16, jp, "total do Interlúdio do Arco do Junpei");
		int ch3 = 0;
		for (int q = Quests.CH3_Q01; q <= Quests.CH3_PROMOTION; q++) {
			ch3 += Quests.storyPoints(q);
		}
		assertEquals(40, ch3, "total do Capítulo 3 (Intercâmbio de Kyoto)");
		assertEquals(115, total, "história inteira");
		SorcererData d = human();
		d.quest = Quests.CH1_AWAKENING;
		int before = d.unspentPoints;
		Quests.complete(d);
		assertTrue(d.unspentPoints >= before + 1);
		assertEquals(1, Quests.storyPointsEarned(d));
		Origins.rebirth(d);
		assertEquals(Progression.defaultPoints(d.level, d.grade) + 1, d.unspentPoints, "renascimento devolve pontos de história");
	}

	@Test
	void chapter3StartsAfterJunpeiAndPromotesToGrade1() {
		SorcererData d = human();
		assertFalse(Quests.canStart(d, Quests.CH3_Q01), "ch3_q01 exige concluir jp_q06");
		d.questsDone |= 1L << Quests.JP_Q06;
		assertTrue(Quests.canStart(d, Quests.CH3_Q01), "ch3_q01 libera depois de jp_q06");
		assertEquals(4, Quests.CHAPTER_COUNT);
		assertEquals(10, Quests.chapterCount(Quests.CHAPTER_3));
		// Promoção a Grau 1 no final do Cap. 3
		Quests.forceStart(d, Quests.CH3_PROMOTION);
		d.level = Quests.CH3_PROMOTION_LEVEL;
		assertEquals(Quests.OBJECTIVE_DONE, Quests.checkState(d, 0, 0, 0));
		assertEquals(Quests.QUEST_DONE, Quests.onEvent(d, Quests.TALK, Quests.NPC_PRINCIPAL));
		assertTrue(d.hasFlag(StoryFlags.CHAPTER_3_COMPLETED));
		assertEquals(Grade.GRADE_1, d.grade);
		// Pista de Corrida faz parte da zona segura da Escola e abriga os 4 NPCs de Kyoto
		assertTrue(SiteLayout.insideTrack(79, 0, 0, 0));
		assertTrue(SiteLayout.insideInstitute(79, 0, 0, 0));
		for (int role : Quests.KYOTO_NPCS) {
			assertTrue(Quests.isInstituteNpc(role));
			assertTrue(SiteLayout.insideTrack(SiteLayout.npcOffsetX(role), SiteLayout.npcOffsetZ(role), 0, 0));
		}
	}
}
