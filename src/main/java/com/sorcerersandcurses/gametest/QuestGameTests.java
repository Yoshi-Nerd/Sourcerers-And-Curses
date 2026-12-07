package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MentorQuests;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.quest.QuestBossBars;
import com.sorcerersandcurses.quest.QuestEvents;
import com.sorcerersandcurses.quest.QuestNpcEntity;
import com.sorcerersandcurses.quest.QuestWorld;
import com.sorcerersandcurses.quest.SparringEntity;
import com.sorcerersandcurses.quest.SparringEvents;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Fase 4: fluxo do capítulo 1 no mundo (início automático, item, NPC, área, chefe e promoção). */
public final class QuestGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
		p.teleportTo(pos.x, pos.y, pos.z);
		return p;
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void chapterOneStartsAndAwakens(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, false);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		Quests.reset(d);
		QuestEvents.periodic(p, d);
		check(d.quest == Quests.CH1_AWAKENING, "missão 1 começa sozinha: " + d.quest);
		check(p.getInventory().contains(s -> s.is(SorcererItems.CURSED_FINGER)), "recebe o Dedo Amaldiçoado");
		check(QuestEvents.event(p, Quests.USE_ITEM, Quests.ITEM_FINGER), "consumir o dedo conta");
		check(d.hasFlag(StoryFlags.CE_UNLOCKED), "energia desperta");
		check(d.quest == Quests.CH1_MENTOR, "missão 2 em seguida: " + d.quest);
		QuestNpcEntity mentor = QuestWorld.findNpc(p, Quests.NPC_MENTOR);
		check(mentor != null, "o mentor chega");
		// Clique direito de verdade (Mob.interact -> mobInteract), como o cliente manda.
		check(mentor.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(), "o NPC aceita a interação");
		check(Quests.objectiveType(d) == Quests.BLOCK, "falar com o mentor avança");
		check(!QuestEvents.event(p, Quests.KILL, Quests.TARGET_HOSTILE), "abate fora do objetivo não conta");
		mentor.discard();
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void detentionBossAndPromotion(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		Quests.reset(d);
		check(QuestEvents.start(p, d, Quests.CH1_DETENTION, true), "começa a missão do chefe");
		QuestNpcEntity megumi = QuestWorld.findNpc(p, Quests.NPC_MEGUMI);
		check(megumi != null, "Megumi chega");
		QuestEvents.talk(p, megumi);
		check(Quests.objectiveType(d) == Quests.TALK, "escolha de Karma da Megumi segura a conversa");
		check(chooseNear(p, d, megumi, com.sorcerersandcurses.logic.DialogChoices.MEGUMI_CIVILIANS), "escolha da Megumi");
		check(Quests.objectiveType(d) == Quests.REACH && d.questAnchorSet, "área marcada");
		BlockPos here = p.blockPosition();
		Quests.setAnchor(d, here.getX(), here.getY(), here.getZ());
		QuestEvents.periodic(p, d);
		check(Quests.objectiveType(d) == Quests.KILL, "chegou à área");
		List<com.sorcerersandcurses.technique.CursedSpiritEntity> bosses = helper.getLevel().getEntitiesOfClass(
				com.sorcerersandcurses.technique.CursedSpiritEntity.class, new AABB(here).inflate(8),
				h -> h.getTags().contains(QuestWorld.BOSS_TAG));
		check(bosses.size() == 1, "um chefe: " + bosses.size());
		com.sorcerersandcurses.technique.CursedSpiritEntity boss = bosses.get(0);
		check(boss.getMaxHealth() >= QuestWorld.BOSS_HEALTH - 0.01, "chefe reforçado");
		boss.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		check(!boss.isAlive(), "chefe derrotado");
		check(Quests.isDone(d, Quests.CH1_DETENTION) && d.quest == Quests.CH1_RUMORS, "rumores em seguida: " + d.quest);
		check(QuestEvents.start(p, d, Quests.CH1_PROMOTION, true), "pula para a promoção");
		Progression.setLevel(d, Quests.PROMOTION_LEVEL);
		QuestEvents.periodic(p, d);
		check(Quests.objectiveType(d) == Quests.TALK, "nível atingido");
		QuestNpcEntity principal = QuestWorld.findNpc(p, Quests.NPC_PRINCIPAL);
		check(principal != null, "o diretor chega");
		QuestEvents.talk(p, principal);
		check(d.grade >= Grade.GRADE_3 && d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED), "Grau 3 e capítulo fechado");
		check(d.quest == Quests.CH2_Q01, "Capítulo 2 inicia em seguida: " + d.quest);
		QuestNpcEntity nanami = QuestWorld.findNpc(p, Quests.NPC_NANAMI);
		if (nanami != null) {
			nanami.discard();
		}
		megumi.discard();
		principal.discard();
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void awakenedCurseSkipsStory(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		check(Origins.createOrigin(d, Origins.AWAKENED_CURSE, Origins.DISASTER, 0.3f, 0.4f, 1f), "cria maldição");
		Quests.reset(d);
		QuestEvents.periodic(p, d);
		check(d.quest == Quests.NONE, "maldição não começa a história");
		check(!QuestEvents.start(p, d, Quests.CH1_AWAKENING, true), "nem por comando");
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void canonicalSideQuestAcceptProgressAndComplete(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		d.mentorStage[MentorQuests.YUJI] = MentorQuests.STAGE_NONE;
		d.mentorProgress[MentorQuests.YUJI] = 0;

		// Aceita a side-quest de Yuji Itadori via diálogo avançado (NPC_SIDE_QUEST)
		QuestEvents.handleNpcSideQuest(p, d, Quests.NPC_YUJI);
		check(d.mentorStage[MentorQuests.YUJI] == MentorQuests.STAGE_ACTIVE, "side-quest de Yuji aceita");

		for (int i = 0; i < MentorQuests.GOALS[MentorQuests.YUJI]; i++) {
			QuestEvents.onMentorReinforceHit(p, d);
		}
		check(d.mentorProgress[MentorQuests.YUJI] >= MentorQuests.GOALS[MentorQuests.YUJI], "progresso completo");
		int fameBefore = d.fame;
		QuestEvents.handleNpcSideQuest(p, d, Quests.NPC_YUJI);
		check(d.mentorStage[MentorQuests.YUJI] == MentorQuests.STAGE_DONE, "side-quest entregue");
		check(d.fame >= fameBefore + MentorQuests.REWARD_FAME[MentorQuests.YUJI], "fama entregue");
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void chapter2SparringMahitoDomainAndNewWeapons(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		Progression.setLevel(d, 20);
		Progression.setGrade(d, Grade.GRADE_3);

		// 1. Duelo da história contra Kento Nanami (ch2_q03)
		check(QuestEvents.start(p, d, Quests.CH2_Q03, true), "inicia ch2_q03");
		QuestNpcEntity nanami = QuestWorld.findNpc(p, Quests.NPC_NANAMI);
		check(nanami != null, "Nanami spawnado para ch2_q03");
		QuestEvents.talk(p, nanami);
		check(Quests.objectiveType(d) == Quests.SPARRING_WIN, "objetivo agora é vencer sparring contra Nanami");
		check(SparringEvents.start(p, Quests.NPC_NANAMI), "inicia sparring com Nanami");
		List<SparringEntity> spars = helper.getLevel().getEntitiesOfClass(SparringEntity.class,
				p.getBoundingBox().inflate(16), e -> e.isOpponent(p));
		check(spars.size() == 1, "um parceiro Nanami ativo");
		SparringEvents.onSparringWon(p, spars.get(0));
		check(Quests.isDone(d, Quests.CH2_Q03), "vencer sparring com Nanami conclui ch2_q03");

		// 2. Chefe Mahito com Expansão de Domínio inimiga + conclusão de ch2_q10
		check(QuestEvents.start(p, d, Quests.CH2_Q10, true), "inicia ch2_q10");
		QuestEvents.talk(p, nanami);
		check(chooseNear(p, d, nanami, com.sorcerersandcurses.logic.DialogChoices.NANAMI_MAHITO), "escolha da Nanami antes de Mahito");
		BlockPos here = helper.absolutePos(new BlockPos(4, 2, 4));
		Quests.setAnchor(d, here.getX(), here.getY(), here.getZ());
		p.teleportTo(here.getX() + 0.5, here.getY(), here.getZ() + 0.5);
		QuestEvents.periodic(p, d);
		List<com.sorcerersandcurses.technique.CursedSpiritEntity> mahitos = helper.getLevel().getEntitiesOfClass(
				com.sorcerersandcurses.technique.CursedSpiritEntity.class, new AABB(here).inflate(10),
				h -> h.getTags().contains(QuestWorld.MAHITO_TAG));
		check(mahitos.size() == 1, "Mahito spawnado: " + mahitos.size());
		com.sorcerersandcurses.technique.CursedSpiritEntity mahito = mahitos.get(0);
		try {
			check(mahito.getMaxHealth() >= QuestWorld.MAHITO_HEALTH - 0.1, "Mahito tem vida de chefe");
			check(mahito.tryExpandMahitoDomain(helper.getLevel()), "Mahito expande Domínio inimigo");
			check(com.sorcerersandcurses.technique.ActiveDomains.count() > 0, "Domínio de Mahito ativo");
			mahito.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
			check(!mahito.isAlive(), "Mahito derrotado");
			check(Quests.isDone(d, Quests.CH2_Q10), "ch2_q10 concluída");
		} finally {
			com.sorcerersandcurses.technique.ActiveDomains.clear();
			QuestBossBars.untrack(mahito);
		}

		// 3. Promoção a Grau 2 entrega Ienes + Cutelo 7:3 e novas armas do Arsenal
		check(QuestEvents.start(p, d, Quests.CH2_PROMOTION, true), "inicia promoção Grau 2");
		int yenBefore = d.yen;
		QuestEvents.periodic(p, d);
		QuestNpcEntity principal = QuestWorld.findNpc(p, Quests.NPC_PRINCIPAL);
		check(principal != null, "Diretor Yaga pronto");
		QuestEvents.talk(p, principal);
		check(d.grade >= Grade.GRADE_2 && d.hasFlag(StoryFlags.CHAPTER_2_COMPLETED), "Grau 2 e Capítulo 2 concluído");
		check(d.yen >= yenBefore + 2000, "recebeu 2000 ¥");
		check(p.getInventory().contains(s -> s.is(com.sorcerersandcurses.item.SorcererItems.TOOLS[com.sorcerersandcurses.item.CursedTools.CLEAVER])),
				"recebeu Cutelo da Proporção 7:3");
		check(com.sorcerersandcurses.item.CursedTools.COUNT == 10, "10 ferramentas amaldiçoadas registradas");

		nanami.discard();
		principal.discard();
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	/** Bloco 3: Intercâmbio de Kyoto (duelo com Todo, aviso de Junpei em ch3_q08, chefe Hanami + Domínio e Promoção Grau 1). */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void chapter3KyotoHanamiAndGrade1(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.setFlag(StoryFlags.CHAPTER_1_COMPLETED, true);
		d.setFlag(StoryFlags.CHAPTER_2_COMPLETED, true);
		d.setFlag(StoryFlags.JUNPEI_ARC_COMPLETED, true);
		d.setFlag(StoryFlags.JUNPEI_REDEEMED, true);
		Progression.setLevel(d, 30);
		Progression.setGrade(d, Grade.GRADE_2);

		// 1. Duelo canônico contra Aoi Todo (ch3_q07)
		check(QuestEvents.start(p, d, Quests.CH3_Q07, true), "inicia ch3_q07");
		QuestNpcEntity todo = QuestWorld.findNpc(p, Quests.NPC_TODO);
		check(todo != null, "Aoi Todo spawnado para ch3_q07");
		QuestEvents.talk(p, todo);
		check(Quests.objectiveType(d) == Quests.SPARRING_WIN, "objetivo agora é vencer sparring contra Todo");
		check(SparringEvents.start(p, Quests.NPC_TODO), "inicia sparring com Todo");
		List<SparringEntity> spars = helper.getLevel().getEntitiesOfClass(SparringEntity.class,
				p.getBoundingBox().inflate(16), e -> e.isOpponent(p));
		check(spars.size() == 1, "um parceiro Todo ativo");
		SparringEvents.onSparringWon(p, spars.get(0));
		check(Quests.isDone(d, Quests.CH3_Q07), "vencer sparring com Todo conclui ch3_q07");

		// 2. Chefe Hanami com Expansão de Domínio inimiga + conclusão de ch3_q09
		check(QuestEvents.start(p, d, Quests.CH3_Q09, true), "inicia ch3_q09");
		QuestEvents.talk(p, todo);
		BlockPos here = helper.absolutePos(new BlockPos(4, 2, 4));
		Quests.setAnchor(d, here.getX(), here.getY(), here.getZ());
		p.teleportTo(here.getX() + 0.5, here.getY(), here.getZ() + 0.5);
		QuestEvents.periodic(p, d);
		List<com.sorcerersandcurses.technique.CursedSpiritEntity> hanamis = helper.getLevel().getEntitiesOfClass(
				com.sorcerersandcurses.technique.CursedSpiritEntity.class, new AABB(here).inflate(10),
				h -> h.getTags().contains(QuestWorld.HANAMI_TAG));
		check(hanamis.size() == 1, "Hanami spawnado: " + hanamis.size());
		com.sorcerersandcurses.technique.CursedSpiritEntity hanami = hanamis.get(0);
		try {
			check(hanami.getMaxHealth() >= QuestWorld.HANAMI_HEALTH - 0.1, "Hanami tem vida de chefe");
			check(hanami.tryExpandHanamiDomain(helper.getLevel()), "Hanami expande Domínio inimigo");
			check(com.sorcerersandcurses.technique.ActiveDomains.count() > 0, "Domínio de Hanami ativo");
			hanami.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
			check(!hanami.isAlive(), "Hanami derrotado");
			check(Quests.isDone(d, Quests.CH3_Q09), "ch3_q09 concluída");
		} finally {
			com.sorcerersandcurses.technique.ActiveDomains.clear();
			QuestBossBars.untrack(hanami);
		}

		// 3. Promoção a Grau 1 entrega Ienes + Fama + flag CHAPTER_3_COMPLETED
		check(QuestEvents.start(p, d, Quests.CH3_PROMOTION, true), "inicia promoção Grau 1");
		int yenBefore = d.yen;
		int fameBefore = d.fame;
		QuestEvents.periodic(p, d);
		QuestNpcEntity principal = QuestWorld.findNpc(p, Quests.NPC_PRINCIPAL);
		check(principal != null, "Diretor Yaga pronto");
		QuestEvents.talk(p, principal);
		check(d.grade >= Grade.GRADE_1 && d.hasFlag(StoryFlags.CHAPTER_3_COMPLETED), "Grau 1 e Capítulo 3 concluído");
		check(d.yen >= yenBefore + 3500, "recebeu 3500 ¥");
		check(d.fame >= fameBefore + 120, "recebeu 120 Fama");

		todo.discard();
		principal.discard();
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	/** Escolha de diálogo (opção A) de perto do NPC, voltando o jogador ao lugar de onde saiu. */
	private static boolean chooseNear(ServerPlayer p, SorcererData d, QuestNpcEntity npc, int choice) {
		double x = p.getX(), y = p.getY(), z = p.getZ();
		p.teleportTo(npc.getX(), npc.getY(), npc.getZ());
		boolean ok = QuestEvents.handleDialogChoice(p, d, choice, com.sorcerersandcurses.logic.DialogChoices.A);
		p.teleportTo(x, y, z);
		return ok;
	}
}
