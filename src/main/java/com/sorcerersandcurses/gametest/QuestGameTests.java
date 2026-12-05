package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.quest.QuestEvents;
import com.sorcerersandcurses.quest.QuestNpcEntity;
import com.sorcerersandcurses.quest.QuestWorld;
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
		QuestNpcEntity principal = QuestWorld.findNpc(p, Quests.NPC_PRINCIPAL);
		check(principal != null, "o diretor chega");
		QuestEvents.talk(p, principal);
		check(Quests.objectiveType(d) == Quests.REACH && d.questAnchorSet, "área marcada");
		BlockPos here = p.blockPosition();
		Quests.setAnchor(d, here.getX(), here.getY(), here.getZ());
		QuestEvents.periodic(p, d);
		check(Quests.objectiveType(d) == Quests.KILL, "chegou à área");
		List<Husk> bosses = helper.getLevel().getEntitiesOfClass(Husk.class, new AABB(here).inflate(8),
				h -> h.getTags().contains(QuestWorld.BOSS_TAG));
		check(bosses.size() == 1, "um chefe: " + bosses.size());
		Husk boss = bosses.get(0);
		check(boss.getMaxHealth() >= QuestWorld.BOSS_HEALTH - 0.01, "chefe reforçado");
		boss.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		check(!boss.isAlive(), "chefe derrotado");
		check(Quests.isDone(d, Quests.CH1_DETENTION) && d.quest == Quests.CH1_RUMORS, "rumores em seguida: " + d.quest);
		check(QuestEvents.start(p, d, Quests.CH1_PROMOTION, true), "pula para a promoção");
		Progression.setLevel(d, Quests.PROMOTION_LEVEL);
		QuestEvents.periodic(p, d);
		check(Quests.objectiveType(d) == Quests.TALK, "nível atingido");
		QuestEvents.talk(p, principal);
		check(d.grade >= Grade.GRADE_3 && d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED), "Grau 3 e capítulo fechado");
		check(d.quest == Quests.NONE, "sem próxima missão");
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
}
