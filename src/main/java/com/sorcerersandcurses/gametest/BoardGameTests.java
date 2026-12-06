package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.MobGrades;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.MobGradeEvents;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.SorcererDataNbt;
import com.sorcerersandcurses.quest.BoardEvents;
import com.sorcerersandcurses.quest.BoardLoot;
import com.sorcerersandcurses.quest.QuestEvents;
import com.sorcerersandcurses.quest.QuestWorld;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Fase 4.5: testes no mundo do Quadro de Missões (renovação, exorcismo, caçada, desistência, loot e NBT). */
public final class BoardGameTests implements FabricGameTest {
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
	public void dailyRollAndActiveDelay(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		check(Origins.createOrigin(d, Origins.AWAKENED_CURSE, Origins.DISASTER, 0.3f, 0.4f, 1f), "maldição criada");
		MissionBoard.reset(d);
		long origTime = p.server.overworld().getDayTime();
		try {
			p.server.overworld().setDayTime(1000L);
			BoardEvents.periodic(p, d);
			check(d.boardDay == 0L, "primeiro periodic sorteia dia 0: " + d.boardDay);

			// Avançar 1 dia (amanhecer seguinte) renova quando não há missão ativa.
			p.server.overworld().setDayTime(25000L);
			BoardEvents.periodic(p, d);
			check(d.boardDay == 1L, "virou para dia 1: " + d.boardDay);

			// Com missão ativa, a virada é adiada até desistir/concluir.
			check(BoardEvents.accept(p, d, 0), "aceitou slot 0");
			p.server.overworld().setDayTime(49000L);
			BoardEvents.periodic(p, d);
			check(d.boardDay == 1L && d.boardActive == 0, "virada adiada com missão ativa");
			check(BoardEvents.abandon(p, d), "desistiu");
			check(d.boardState[0] == MissionBoard.SPENT, "cartão ficou gasto");
			BoardEvents.periodic(p, d);
			check(d.boardDay == 2L, "renovou após desistir: " + d.boardDay);
		} finally {
			p.server.overworld().setDayTime(origTime);
			p.server.getPlayerList().remove(p);
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void exorcismRewardsXpTpAndItems(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.grade = Grade.GRADE_4;
		d.boardDay = BoardEvents.currentDay(p);
		d.boardType[0] = MissionBoard.EXORCISM;
		d.boardGrade[0] = Grade.GRADE_4;
		d.boardState[0] = MissionBoard.AVAILABLE;
		d.boardActive = MissionBoard.NONE;
		p.getInventory().clearContent();

		check(BoardEvents.accept(p, d, 0), "aceitou exorcismo");
		int target = MissionBoard.activeStageCount(d);
		for (int i = 0; i < target; i++) {
			check(QuestEvents.event(p, Quests.KILL, Quests.TARGET_HOSTILE), "abate " + i + " conta");
		}
		check(d.boardState[0] == MissionBoard.DONE, "exorcismo concluído");
		check(d.trainingPoints >= MissionBoard.rewardTp(Grade.GRADE_4, MissionBoard.EXORCISM, Grade.GRADE_4), "ganhou TP");
		check(d.level > 1 || d.xp > 0, "ganhou XP");
		int items = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (!p.getInventory().getItem(i).isEmpty()) {
				items++;
			}
		}
		check(items >= 1, "recebeu itens da loot table: " + items);
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void huntSpawnExplosiveNoGriefAndAbandonCleanup(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.grade = Grade.GRADE_3;
		d.boardDay = BoardEvents.currentDay(p);
		d.boardType[0] = MissionBoard.HUNT;
		d.boardGrade[0] = Grade.GRADE_3;
		d.boardMods[0] = (byte) (MissionBoard.MOD_ARMORED | MissionBoard.MOD_EXPLOSIVE);
		d.boardState[0] = MissionBoard.AVAILABLE;
		d.boardType[1] = MissionBoard.HUNT;
		d.boardGrade[1] = Grade.GRADE_4;
		d.boardMods[1] = MissionBoard.MOD_SWIFT;
		d.boardState[1] = MissionBoard.AVAILABLE;
		d.boardActive = MissionBoard.NONE;

		check(BoardEvents.accept(p, d, 0), "aceitou caçada");
		check(d.boardAnchorSet, "área marcada ao aceitar");
		BlockPos here = p.blockPosition();
		BlockPos markerBlock = here.below();
		helper.getLevel().setBlockAndUpdate(markerBlock, Blocks.STONE.defaultBlockState());
		MissionBoard.setAnchor(d, here.getX(), here.getY(), here.getZ());
		BoardEvents.periodic(p, d);
		check(MissionBoard.isInKillPhase(d), "chegou à área da caçada");

		List<com.sorcerersandcurses.technique.CursedSpiritEntity> hunts = helper.getLevel().getEntitiesOfClass(
				com.sorcerersandcurses.technique.CursedSpiritEntity.class, new AABB(here).inflate(8),
				h -> h.getTags().contains(QuestWorld.BOARD_HUNT_TAG));
		check(hunts.size() == 1, "elite da caçada apareceu: " + hunts.size());
		com.sorcerersandcurses.technique.CursedSpiritEntity elite = hunts.get(0);
		check(elite.getMaxHealth() >= MissionBoard.huntHealth(Grade.GRADE_3) - 0.1, "vida de elite");
		check(elite.getTags().contains(QuestWorld.BOARD_MOD_EXPLOSIVE_TAG), "tag explosiva presente");
		elite.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		check(!elite.isAlive(), "elite derrotada");
		check(d.boardState[0] == MissionBoard.DONE, "caçada concluída");
		check(helper.getLevel().getBlockState(markerBlock).is(Blocks.STONE), "explosiva não quebra blocos");

		// Desistir remove os mobs da caçada e deixa o cartão SPENT.
		check(BoardEvents.accept(p, d, 1), "aceitou 2ª caçada");
		MissionBoard.setAnchor(d, here.getX(), here.getY(), here.getZ());
		BoardEvents.periodic(p, d);
		check(QuestWorld.countBoardMobs(helper.getLevel(), d) >= 1, "mob presente antes de desistir");
		check(BoardEvents.abandon(p, d), "desistiu da 2ª caçada");
		check(d.boardState[1] == MissionBoard.SPENT, "cartão 1 SPENT");
		check(QuestWorld.countBoardMobs(helper.getLevel(), d) == 0, "mobs removidos ao desistir");

		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void lootTablesAndNbtRoundTrip(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		for (int g = 0; g < Grade.COUNT; g++) {
			p.getInventory().clearContent();
			List<ItemStack> items = BoardLoot.give(p, g);
			check(!items.isEmpty(), "loot table grade_" + g + " rendeu itens");
		}
		// NBT ida e volta (formato 9) e compatibilidade com formato 7.
		SorcererData d = new SorcererData();
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		MissionBoard.rollDay(d, 42L, 999L, Grade.GRADE_2);
		MissionBoard.accept(d, 1);
		d.boardProgress = 3;
		d.boardRerolls = 2;
		d.karma = 82;
		d.fame = 240;
		CompoundTag tag = SorcererDataNbt.write(d);
		check(tag.getInt("format") == SorcererDataNbt.FORMAT_VERSION, "formato 9");
		SorcererData loaded = SorcererDataNbt.read(tag);
		check(loaded.boardDay == 42L && loaded.boardActive == 1 && loaded.boardProgress == 3 && loaded.boardRerolls == 2,
				"NBT preservou estado do quadro");
		check(loaded.boardGrade[1] == Grade.GRADE_2, "grau do cartão preservado");
		check(loaded.karma == 82 && loaded.fame == 240, "NBT preservou Karma e Fama");

		// Save formato 7 (sem boardDay/karma/fame) carrega com padrões seguros.
		CompoundTag old = SorcererDataNbt.write(d);
		old.putInt("format", 7);
		old.remove("boardDay");
		old.remove("karma");
		old.remove("fame");
		SorcererData fromOld = SorcererDataNbt.read(old);
		check(fromOld.boardDay == -1L && fromOld.boardActive == MissionBoard.NONE, "formato 7 migra limpo");
		check(fromOld.karma == Karma.DEFAULT && fromOld.fame == 0, "formato 7 usa Karma=50 e Fama=0");

		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void diamondResetAndKarmaKillEvents(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.race = Origins.HUMAN;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.karma = Karma.DEFAULT;
		d.fame = 0;
		MissionBoard.rollDay(d, BoardEvents.currentDay(p), 123L, MissionBoard.NONE);
		p.getInventory().clearContent();

		// Sem diamantes falha.
		check(!BoardEvents.resetWithDiamonds(p, d), "sem diamantes não reinicia");
		int nonceBefore = d.boardNonce;
		p.getInventory().add(new ItemStack(Items.DIAMOND, MissionBoard.DIAMOND_RESET_COST + 1));
		check(BoardEvents.resetWithDiamonds(p, d), "com diamantes reinicia o quadro");
		check(d.boardNonce == nonceBefore + 1, "nonce incrementado");
		check(BoardEvents.countDiamonds(p.getInventory()) == 1, "consumiu exatamente o custo em diamantes");

		// Matar aldeão e Iron Golem reduz Karma; abater hostil aumenta Karma.
		Villager v = EntityType.VILLAGER.create(helper.getLevel());
		check(v != null, "aldeão criado");
		v.moveTo(p.getX() + 1, p.getY(), p.getZ());
		helper.getLevel().addFreshEntity(v);
		v.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		check(d.karma == Karma.DEFAULT + Karma.VILLAGER_KILL, "aldeão reduziu Karma: " + d.karma);

		IronGolem g = EntityType.IRON_GOLEM.create(helper.getLevel());
		check(g != null, "golem criado");
		g.moveTo(p.getX() + 1, p.getY(), p.getZ());
		helper.getLevel().addFreshEntity(g);
		g.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		check(d.karma == Karma.DEFAULT + Karma.VILLAGER_KILL + Karma.IRON_GOLEM_KILL,
				"iron golem reduziu Karma: " + d.karma);

		Husk h = EntityType.HUSK.create(helper.getLevel());
		check(h != null, "hostil criado");
		h.moveTo(p.getX() + 1, p.getY(), p.getZ());
		helper.getLevel().addFreshEntity(h);
		h.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		check(d.karma == Karma.DEFAULT + Karma.VILLAGER_KILL + Karma.IRON_GOLEM_KILL + Karma.HOSTILE_KILL,
				"hostil aumentou Karma: " + d.karma);

		// Concluir contrato do quadro concede Fama.
		check(BoardEvents.accept(p, d, 0), "aceitou contrato");
		check(BoardEvents.forceComplete(p, d), "concluiu contrato");
		check(d.fame > 0 && Fame.rank(d.fame) >= 0, "Fama concedida: " + d.fame);

		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void hostileMobGetsGradeStatsAndScaledXp(GameTestHelper helper) {
		ServerPlayer p = player(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.race = Origins.HUMAN;
		d.setFlag(StoryFlags.ORIGIN_CHOSEN, true);
		d.level = 1;
		d.xp = 0;

		// Spawn natural recebe grau 4..1 automaticamente em ENTITY_LOAD.
		Husk natural = EntityType.HUSK.create(helper.getLevel());
		check(natural != null, "husk natural criado");
		natural.moveTo(p.getX() + 2, p.getY(), p.getZ());
		helper.getLevel().addFreshEntity(natural);
		byte ng = MobGradeEvents.get(natural);
		check(MobGrades.valid(ng) && ng <= Grade.GRADE_1, "grau natural válido (4..1): " + ng);
		natural.discard();

		// Grau 1 fica mais forte e rende muito mais XP do que Grau 4.
		Husk g4 = EntityType.HUSK.create(helper.getLevel());
		Husk g1 = EntityType.HUSK.create(helper.getLevel());
		check(g4 != null && g1 != null, "husks criados");
		g4.moveTo(p.getX() + 2, p.getY(), p.getZ());
		g1.moveTo(p.getX() + 3, p.getY(), p.getZ());
		MobGradeEvents.assign(g4, Grade.GRADE_4, true);
		MobGradeEvents.assign(g1, Grade.GRADE_1, true);
		helper.getLevel().addFreshEntity(g4);
		helper.getLevel().addFreshEntity(g1);
		check(g1.getMaxHealth() > g4.getMaxHealth() * 1.9, "Grau 1 tem muito mais vida: " + g1.getMaxHealth() + " vs " + g4.getMaxHealth());

		g4.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		int xpG4 = d.xp;
		d.level = 1;
		d.xp = 0;
		g1.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
		int xpG1 = d.xp;
		check(xpG1 > xpG4 * 2, "Grau 1 dá muito mais XP: " + xpG1 + " vs " + xpG4);

		p.server.getPlayerList().remove(p);
		helper.succeed();
	}
}
