package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.world.WorldSites;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/** Fase Final, Etapa 1: título de região, refresh do Quadro, Permadeath e dificuldade. */
public final class FinalPhaseGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void regionTitleHasCooldownAndHysteresis(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		// 1) Primeiro título marca o tick; o segundo, dentro da recarga, não remarca.
		WorldSites.announceRegion(p, d, 1, now);
		check(d.regionTitleAt[1] == now, "primeiro título registrado");
		WorldSites.announceRegion(p, d, 1, now + 100);
		check(d.regionTitleAt[1] == now, "título não repete dentro de 600 ticks");
		WorldSites.announceRegion(p, d, 1, now + WorldSites.REGION_TITLE_COOLDOWN);
		check(d.regionTitleAt[1] == now + WorldSites.REGION_TITLE_COOLDOWN, "título volta após a recarga");
		// 2) Em combate só a barra de ação: o tick do título não muda.
		long later = now + 5000;
		d.combatUntil = later + 100;
		WorldSites.announceRegion(p, d, 2, later);
		check(d.regionTitleAt[2] < now, "em combate não mostra título");
		d.combatUntil = 0;
		// 3) Histerese: 2 blocos fora ainda conta como dentro para quem já estava dentro; 4 blocos fora não.
		int edge = SiteLayout.INSTITUTE_HALF; // lado oeste (a Pista fica a leste)
		check(!SiteLayout.insideInstitute(-edge - 2, 0, 0, 0), "fora do muro sem margem");
		check(SiteLayout.insideInstitute(-edge - 2, 0, 0, 0, SiteLayout.INSTITUTE_EXIT_MARGIN), "dentro da histerese");
		check(!SiteLayout.insideInstitute(-edge - 4, 0, 0, 0, SiteLayout.INSTITUTE_EXIT_MARGIN), "fora da histerese");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "final_difficulty_a")
	public void difficultyPermadeathResetsOnlyTheDeadCharacter(GameTestHelper helper) {
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		com.sorcerersandcurses.world.WorldSitesData data = com.sorcerersandcurses.world.WorldSitesData.get(level.getServer().overworld());
		com.sorcerersandcurses.world.WorldSitesData saved = data.copy();
		try {
			ServerPlayer p = helper.makeMockServerPlayerInLevel();
			SorcererData d = SorcererAttachments.get(p);
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN, true);
			d.level = 12;
			d.yen = 5000;
			d.xpBoostTicks = 1000;
			d.campaignTicks = 72_000L;
			// 1) Dificuldade grava, trava e chega ao cache do jogador.
			com.sorcerersandcurses.player.DifficultyRules.set(level.getServer(), com.sorcerersandcurses.logic.Difficulty.HONORED);
			check(data.difficultyChosen && data.difficulty == com.sorcerersandcurses.logic.Difficulty.HONORED, "dificuldade salva");
			check(Math.abs(d.diffXpMult - 0.8f) < 1e-4 && d.worldDifficulty == com.sorcerersandcurses.logic.Difficulty.HONORED, "cache aplicado");
			check(!d.canChooseDifficulty, "travada para quem já tem origem");
			// 2) Tempo de campanha e bônus vão e voltam do NBT.
			SorcererData loaded = com.sorcerersandcurses.player.SorcererDataNbt.read(com.sorcerersandcurses.player.SorcererDataNbt.write(d));
			check(loaded.xpBoostTicks == 1000 && loaded.campaignTicks == 72_000L, "xpBoost e campaignTicks salvos");
			// 3) Vida dos hostis ×1,4 e dano recebido ×1,35.
			net.minecraft.world.phys.Vec3 pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2.0, 4.5));
			net.minecraft.world.entity.monster.Husk husk = net.minecraft.world.entity.EntityType.HUSK.create(level);
			check(husk != null, "husk");
			husk.moveTo(pos.x, pos.y, pos.z);
			husk.addTag(com.sorcerersandcurses.quest.QuestWorld.CURSE_TAG);
			level.addFreshEntity(husk);
			check(husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
					.getModifier(com.sorcerersandcurses.player.DifficultyRules.HP_MOD) != null, "modificador de vida aplicado");
			check(Math.abs(com.sorcerersandcurses.player.DifficultyRules.damageTakenMult(level.damageSources().mobAttack(husk)) - 1.35f) < 1e-4,
					"dano hostil ×1,35");
			check(com.sorcerersandcurses.player.DifficultyRules.damageTakenMult(level.damageSources().fall()) == 1f, "queda não muda");
			// 4) Permadeath: ficha nova, inventário limpo, mobs de missão dele descartados, dificuldade liberada.
			d.questAnchorSet = true;
			d.questAnchorX = (int) pos.x;
			d.questAnchorY = (int) pos.y;
			d.questAnchorZ = (int) pos.z;
			p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
			check(com.sorcerersandcurses.player.DifficultyRules.onRespawnAfterDeath(p), "Permadeath aplicado");
			check(d.level == 1 && d.yen == 0 && !d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN), "ficha zerada");
			check(d.xpBoostTicks == 0 && d.campaignTicks == 0L, "bônus e tempo zerados");
			check(p.getInventory().isEmpty(), "inventário limpo");
			check(husk.isRemoved(), "mob de missão descartado");
			com.sorcerersandcurses.player.DifficultyRules.applyTo(p, d);
			check(d.canChooseDifficulty, "pode escolher outra dificuldade");
			check(com.sorcerersandcurses.player.DifficultyRules.choose(p, d, com.sorcerersandcurses.logic.Difficulty.ROOKIE), "escolheu Calouro");
			check(data.difficulty == com.sorcerersandcurses.logic.Difficulty.ROOKIE, "mundo agora em Calouro");
			check(!com.sorcerersandcurses.player.DifficultyRules.onRespawnAfterDeath(p), "sem Permadeath fora de O Mais Honrado");
		} finally {
			data.copyFrom(saved);
			com.sorcerersandcurses.player.DifficultyRules.onServerStarted(level.getServer());
			com.sorcerersandcurses.player.DifficultyRules.applyAll(level.getServer());
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void boardRefreshesAvailableOffersOnPromotion(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN, true);
		d.setFlag(com.sorcerersandcurses.logic.StoryFlags.CE_UNLOCKED, true);
		d.grade = com.sorcerersandcurses.logic.Grade.GRADE_4;
		com.sorcerersandcurses.quest.BoardEvents.periodic(p, d);
		check(d.boardDay >= 0, "Quadro sorteado");
		d.boardState[1] = com.sorcerersandcurses.logic.MissionBoard.DONE;
		byte doneType = d.boardType[1];
		int nonce = d.boardNonce;
		int rerolls = d.boardRerolls;
		com.sorcerersandcurses.logic.Progression.setGrade(d, com.sorcerersandcurses.logic.Grade.GRADE_2);
		check(d.boardGradeDirty, "promoção marca o Quadro");
		d.boardDirty = false;
		com.sorcerersandcurses.quest.BoardEvents.periodic(p, d);
		check(!d.boardGradeDirty, "flag consumida");
		check(d.boardNonce == nonce + 1, "nonce incrementado");
		check(d.boardRerolls == rerolls, "trocas intactas");
		check(d.boardType[1] == doneType && d.boardState[1] == com.sorcerersandcurses.logic.MissionBoard.DONE, "DONE intacta");
		check(d.boardDirty, "payload reenviado");
		boolean hasGrade = false;
		for (int i = 0; i < com.sorcerersandcurses.logic.MissionBoard.OFFERS; i++) {
			hasGrade |= d.boardState[i] == com.sorcerersandcurses.logic.MissionBoard.AVAILABLE
					&& d.boardGrade[i] == com.sorcerersandcurses.logic.Grade.GRADE_2;
		}
		check(hasGrade, "ao menos 1 oferta no grau novo");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void monsterCapIsRaisedAndProgressAdvancementsSync(GameTestHelper helper) {
		check(net.minecraft.world.entity.MobCategory.MONSTER.getMaxInstancesPerChunk()
				== com.sorcerersandcurses.logic.SpawnBoost.monsterCap(70), "teto de MONSTER x1,4 (mixin)");
		check(net.minecraft.world.entity.MobCategory.CREATURE.getMaxInstancesPerChunk() == 10, "outras categorias intactas");
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		d.questsDone |= 1L << com.sorcerersandcurses.logic.Quests.CH2_Q10;
		d.fame = com.sorcerersandcurses.logic.Fame.THRESHOLDS[com.sorcerersandcurses.logic.Fame.RANK_COUNT - 1];
		com.sorcerersandcurses.player.SorcererAdvancements.syncProgress(p, d);
		check(done(p, com.sorcerersandcurses.player.SorcererAdvancements.MAHITO_DEFEATED), "Mahito retroativo");
		check(done(p, com.sorcerersandcurses.player.SorcererAdvancements.MAX_FAME), "Fama máxima");
		check(!done(p, com.sorcerersandcurses.player.SorcererAdvancements.HANAMI_DEFEATED), "Hanami ainda não");
		helper.succeed();
	}

	private static boolean done(ServerPlayer p, net.minecraft.resources.ResourceLocation id) {
		net.minecraft.advancements.AdvancementHolder h = p.server.getAdvancements().get(id);
		return h != null && p.getAdvancements().getOrStartProgress(h).isDone();
	}

	/** Fluxo real: morte em O Mais Honrado → respawn do PlayerList → nova origem/dificuldade → Talismã. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "final_difficulty_b")
	public void permadeathRespawnStartsAFreshRunAndStaysReset(GameTestHelper helper) {
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		net.minecraft.server.MinecraftServer server = level.getServer();
		com.sorcerersandcurses.world.WorldSitesData data = com.sorcerersandcurses.world.WorldSitesData.get(server.overworld());
		com.sorcerersandcurses.world.WorldSitesData saved = data.copy();
		try {
			ServerPlayer p = helper.makeMockServerPlayerInLevel();
			SorcererData d = SorcererAttachments.get(p);
			check(com.sorcerersandcurses.logic.Origins.createOrigin(d, com.sorcerersandcurses.logic.Origins.HUMAN, com.sorcerersandcurses.logic.Origins.CLAN_NONE, 0.1f, 0.1f),
					"origem inicial");
			com.sorcerersandcurses.player.DifficultyRules.set(server, com.sorcerersandcurses.logic.Difficulty.HONORED);
			d.level = 15;
			d.yen = 9000;
			d.questsDone = 0b111L;
			d.quest = com.sorcerersandcurses.logic.Quests.CH1_BUILDING;
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.CE_UNLOCKED, true);
			p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			p.die(level.damageSources().generic());
			ServerPlayer np = server.getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
			SorcererData nd = SorcererAttachments.get(np);
			// Causa-raiz: o Fabric transfere o attachment num AFTER_RESPAWN de ordem variável; o reset tem que cair
			// no objeto que fica com o jogador novo, não numa cópia temporária.
			check(nd == d, "jogador novo usa o mesmo objeto da ficha");
			check(nd.level == 1 && nd.yen == 0 && nd.questsDone == 0L, "ficha zerada no jogador novo (level " + nd.level + ")");
			check(!nd.hasFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN), "origem liberada");
			check(nd.canChooseDifficulty, "dificuldade liberada");
			// Escolhe outra dificuldade e origem pelo mesmo caminho do pacote C2S.
			com.sorcerersandcurses.player.OriginRules.handleAction(np, nd, com.sorcerersandcurses.net.ActionPayload.SET_DIFFICULTY,
					com.sorcerersandcurses.logic.Difficulty.VETERAN, 0);
			check(data.difficulty == com.sorcerersandcurses.logic.Difficulty.VETERAN, "trocou para Veterano");
			com.sorcerersandcurses.player.OriginRules.handleAction(np, nd, com.sorcerersandcurses.net.ActionPayload.CREATE_ORIGIN,
					com.sorcerersandcurses.logic.Origins.HUMAN, com.sorcerersandcurses.logic.Origins.CLAN_NONE);
			check(nd.hasFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN), "nova origem criada");
			check(nd.questsDone == 0L, "nenhuma missão concluída na ficha nova");
			com.sorcerersandcurses.quest.QuestEvents.periodic(np, nd);
			check(nd.quest == com.sorcerersandcurses.logic.Quests.CH1_AWAKENING,
					"história recomeça na primeira missão (missão " + nd.quest + ")");
			// Talismã numa ficha nova: só soma tempo.
			np.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.item.ItemStack(com.sorcerersandcurses.item.SorcererItems.FORTUNE_TALISMAN));
			np.getMainHandItem().use(level, np, net.minecraft.world.InteractionHand.MAIN_HAND);
			SorcererData after = SorcererAttachments.get(np);
			check(after == nd && after.level == 1 && after.yen == 0 && after.questsDone == 0L, "Talismã não restaura a ficha antiga");
			check(after.xpBoostTicks == com.sorcerersandcurses.logic.FortuneLogic.BOOST_TICKS, "Talismã somou o tempo");
		} finally {
			data.copyFrom(saved);
			com.sorcerersandcurses.player.DifficultyRules.onServerStarted(server);
			com.sorcerersandcurses.player.DifficultyRules.applyAll(server);
		}
		helper.succeed();
	}
}
