package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Ponte entre eventos do mundo e a lógica pura do Quadro de Missões (MissionBoard).
 * Renovação diária e chegada à área rodam no ciclo de 20 ticks; combate e ações rodam por evento.
 */
public final class BoardEvents {
	private static final double RECONCILE_RANGE_SQ = 48.0 * 48.0;

	private BoardEvents() {}

	public static long currentDay(ServerPlayer p) {
		return MissionBoard.dayOf(p.server.overworld().getDayTime());
	}

	public static long seed(ServerPlayer p, SorcererData d, long day) {
		UUID id = p.getUUID();
		return MissionBoard.daySeed(p.server.overworld().getSeed(),
				id.getMostSignificantBits(), id.getLeastSignificantBits(), day, d.boardNonce);
	}

	/** Grau novo: re-sorteia as ofertas AVAILABLE no grau novo (sem gastar trocas) e avisa o jogador. */
	public static void refreshForGrade(ServerPlayer p, SorcererData d, long day) {
		d.boardGradeDirty = false;
		d.boardNonce++;
		if (MissionBoard.refreshForGrade(d, seed(p, d, day)) > 0) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.board_grade_refresh").withColor(0xFFFFC85A));
		}
	}

	/** Chamado a cada 20 ticks no passo do jogador, logo após QuestEvents.periodic. */
	public static void periodic(ServerPlayer p, SorcererData d) {
		if (!MissionBoard.available(d)) {
			return;
		}
		long day = currentDay(p);
		if (MissionBoard.shouldRoll(d, day)) {
			boolean hadPrevious = d.boardDay >= 0;
			d.boardGradeDirty = false;
			MissionBoard.rollDay(d, day, seed(p, d, day), MissionBoard.NONE);
			if (hadPrevious) {
				p.sendSystemMessage(Component.translatable("message.sorcerers.board_renewed"));
			}
		} else if (d.boardGradeDirty) {
			refreshForGrade(p, d, day);
		}
		if (d.boardActive == MissionBoard.NONE) {
			return;
		}
		if (MissionBoard.needsAnchor(d)) {
			QuestWorld.markBoardArea(p, d);
		}
		int slot = d.boardActive;
		byte stage = d.boardStage;
		boolean hadAnchor = d.boardAnchorSet;
		int ax = d.boardAnchorX, ay = d.boardAnchorY, az = d.boardAnchorZ;
		int result = MissionBoard.checkState(d, p.getX(), p.getY(), p.getZ());
		if (result == Quests.QUEST_DONE && hadAnchor && d.boardType[slot] == MissionBoard.BARRIER_HOLD) {
			QuestWorld.discardBoardMobsAt(p, ax, ay, az);
		}
		after(p, d, slot, stage, result);

		// Reconciliação 1x a cada 5 s na fase de abate, ou ondas de emboscada a cada 10 s na Defesa de Barreira.
		if ((MissionBoard.isInKillPhase(d) || MissionBoard.isInSurvivePhase(d)) && d.boardAnchorSet) {
			d.boardReconcileTick++;
			int interval = MissionBoard.isInSurvivePhase(d) ? 10 : 5;
			if (d.boardReconcileTick >= interval) {
				d.boardReconcileTick = 0;
				double dx = p.getX() - (d.boardAnchorX + 0.5);
				double dz = p.getZ() - (d.boardAnchorZ + 0.5);
				if (dx * dx + dz * dz <= RECONCILE_RANGE_SQ) {
					int alive = QuestWorld.countBoardMobs(p.serverLevel(), d);
					if (MissionBoard.isInSurvivePhase(d)) {
						if (alive < 3) {
							QuestWorld.spawnBoard(p, d, 2);
						}
					} else if (alive == 0) {
						int remaining = Math.max(1, MissionBoard.activeStageCount(d) - d.boardProgress);
						QuestWorld.spawnBoard(p, d, remaining);
					}
				}
			}
		}
	}

	/** Evento vindo de QuestEvents.event (abate, técnica, golpe reforçado). */
	public static boolean event(ServerPlayer p, SorcererData d, int type, int arg) {
		if (d.boardActive == MissionBoard.NONE) {
			return false;
		}
		int slot = d.boardActive;
		byte stage = d.boardStage;
		int result = MissionBoard.onEvent(d, type, arg);
		after(p, d, slot, stage, result);
		return result != Quests.NO_CHANGE;
	}

	public static boolean accept(ServerPlayer p, SorcererData d, int slot) {
		if (!MissionBoard.accept(d, slot)) {
			return false;
		}
		p.sendSystemMessage(Component.translatable("message.sorcerers.board_accepted",
				typeName(d.boardType[slot]), gradeName(d.boardGrade[slot])));
		if (MissionBoard.needsAnchor(d)) {
			QuestWorld.markBoardArea(p, d);
		}
		return true;
	}

	public static boolean abandon(ServerPlayer p, SorcererData d) {
		if (d.boardActive == MissionBoard.NONE) {
			return false;
		}
		QuestWorld.discardBoardMobs(p, d);
		if (!MissionBoard.abandon(d)) {
			return false;
		}
		p.sendSystemMessage(Component.translatable("message.sorcerers.board_abandoned"));
		return true;
	}

	public static boolean reroll(ServerPlayer p, SorcererData d, int slot, boolean free) {
		int cost = free ? 0 : MissionBoard.rerollCost(d);
		if (!MissionBoard.validSlot(slot) || d.boardState[slot] != MissionBoard.AVAILABLE) {
			return false;
		}
		if (!free && cost > 0 && d.trainingPoints < cost) {
			p.displayClientMessage(Component.translatable("message.sorcerers.board_no_tp", cost), true);
			return false;
		}
		if (free) {
			d.boardNonce++;
		}
		long day = d.boardDay >= 0 ? d.boardDay : currentDay(p);
		if (!MissionBoard.reroll(d, slot, seed(p, d, day), free)) {
			return false;
		}
		p.displayClientMessage(Component.translatable("message.sorcerers.board_rerolled", cost), true);
		return true;
	}

	/** Reinicia todas as 3 missões diárias do quadro gastando diamantes do inventário. */
	public static boolean resetWithDiamonds(ServerPlayer p, SorcererData d) {
		if (!MissionBoard.available(d)) {
			return false;
		}
		int cost = MissionBoard.DIAMOND_RESET_COST;
		if (countDiamonds(p.getInventory()) < cost) {
			p.displayClientMessage(Component.translatable("message.sorcerers.board_no_diamonds", cost), true);
			return false;
		}
		consumeDiamonds(p.getInventory(), cost);
		QuestWorld.discardBoardMobs(p, d);
		d.boardNonce++;
		long day = currentDay(p);
		MissionBoard.rollDay(d, day, seed(p, d, day), MissionBoard.NONE);
		p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.1f);
		p.sendSystemMessage(Component.translatable("message.sorcerers.board_reset_diamonds", cost));
		return true;
	}

	public static int countDiamonds(Inventory inv) {
		int total = 0;
		for (int i = 0, n = inv.items.size(); i < n; i++) {
			ItemStack s = inv.items.get(i);
			if (s.is(Items.DIAMOND)) {
				total += s.getCount();
			}
		}
		for (int i = 0, n = inv.offhand.size(); i < n; i++) {
			ItemStack s = inv.offhand.get(i);
			if (s.is(Items.DIAMOND)) {
				total += s.getCount();
			}
		}
		return total;
	}

	private static void consumeDiamonds(Inventory inv, int remaining) {
		for (int i = 0, n = inv.items.size(); i < n && remaining > 0; i++) {
			ItemStack s = inv.items.get(i);
			if (s.is(Items.DIAMOND)) {
				int take = Math.min(remaining, s.getCount());
				s.shrink(take);
				remaining -= take;
			}
		}
		for (int i = 0, n = inv.offhand.size(); i < n && remaining > 0; i++) {
			ItemStack s = inv.offhand.get(i);
			if (s.is(Items.DIAMOND)) {
				int take = Math.min(remaining, s.getCount());
				s.shrink(take);
				remaining -= take;
			}
		}
		inv.setChanged();
	}

	/** Comando: troca todas as ofertas AVAILABLE de graça. */
	public static boolean rerollAllFree(ServerPlayer p, SorcererData d) {
		if (!MissionBoard.available(d)) {
			return false;
		}
		d.boardNonce++;
		long day = d.boardDay >= 0 ? d.boardDay : currentDay(p);
		long s = seed(p, d, day);
		boolean any = false;
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			if (d.boardState[i] == MissionBoard.AVAILABLE) {
				any |= MissionBoard.reroll(d, i, s, true);
			}
		}
		return any;
	}

	/** Comando: força virada do dia mantendo o boardDay = dia real (nonce garante ofertas novas). */
	public static boolean forceDay(ServerPlayer p, SorcererData d) {
		if (!MissionBoard.available(d)) {
			return false;
		}
		QuestWorld.discardBoardMobs(p, d);
		d.boardNonce++;
		long day = currentDay(p);
		MissionBoard.rollDay(d, day, seed(p, d, day), MissionBoard.NONE);
		p.sendSystemMessage(Component.translatable("message.sorcerers.board_renewed"));
		return true;
	}

	/** Comando: sorteia todas as 3 ofertas num grau específico (0..5). */
	public static boolean forceGrade(ServerPlayer p, SorcererData d, int grade) {
		if (!MissionBoard.available(d)) {
			return false;
		}
		QuestWorld.discardBoardMobs(p, d);
		d.boardNonce++;
		long day = currentDay(p);
		MissionBoard.rollDay(d, day, seed(p, d, day), Grade.clamp(grade));
		return true;
	}

	/** Comando: conclui a missão ativa do quadro com recompensas. */
	public static boolean forceComplete(ServerPlayer p, SorcererData d) {
		int slot = d.boardActive;
		if (!MissionBoard.validSlot(slot)) {
			return false;
		}
		boolean hadBonusBefore = d.boardBonusClaimed;
		QuestWorld.discardBoardMobs(p, d);
		if (MissionBoard.forceComplete(d) == MissionBoard.NONE) {
			return false;
		}
		onCompleted(p, d, slot, !hadBonusBefore && d.boardBonusClaimed);
		return true;
	}

	private static void after(ServerPlayer p, SorcererData d, int slot, byte stage, int result) {
		if (result == Quests.NO_CHANGE || result == Quests.PROGRESS) {
			return;
		}
		byte type = d.boardType[slot];
		if (MissionBoard.stageType(type, d.boardArg[slot], stage) == Quests.REACH) {
			QuestWorld.spawnBoard(p, d, 0);
		}
		if (result == Quests.OBJECTIVE_DONE) {
			p.displayClientMessage(Component.translatable("message.sorcerers.objective_done"), true);
			p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
		} else {
			boolean bonusJustClaimed = d.boardBonusClaimed && MissionBoard.doneCount(d.boardState) == MissionBoard.OFFERS;
			onCompleted(p, d, slot, bonusJustClaimed);
		}
	}

	private static void onCompleted(ServerPlayer p, SorcererData d, int slot, boolean bonusClaimed) {
		byte type = d.boardType[slot];
		byte grade = d.boardGrade[slot];
		int xp = MissionBoard.rewardXp(grade, type, d.grade);
		int tp = MissionBoard.rewardTp(grade, type, d.grade, d.fame);
		int yen = MissionBoard.rewardYen(grade, type, d.grade);
		int fameGain = Fame.scaled(d, MissionBoard.rewardFame(grade, type, d.grade));
		int bonusFame = bonusClaimed ? Fame.scaled(d, MissionBoard.dailyBonusFame(d.grade)) : 0;
		int oldRank = Fame.rank(d.fame - fameGain - bonusFame);
		BoardLoot.give(p, grade);
		p.sendSystemMessage(Component.translatable("message.sorcerers.board_done_yen",
				typeName(type), gradeName(grade), com.sorcerersandcurses.logic.Progression.scaledXp(d, xp), tp, d.scaledYen(yen), fameGain));
		p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.75f, 0.9f);
		com.sorcerersandcurses.player.SorcererAdvancements.grant(p, com.sorcerersandcurses.player.SorcererAdvancements.BOARD_FIRST);
		com.sorcerersandcurses.player.SorcererAdvancements.syncProgress(p, d);
		if (bonusClaimed) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.board_bonus_yen",
					MissionBoard.dailyBonusTp(d.grade), d.scaledYen(MissionBoard.dailyBonusYen(d.grade)), bonusFame));
			com.sorcerersandcurses.player.SorcererAdvancements.grant(p, com.sorcerersandcurses.player.SorcererAdvancements.BOARD_DAILY_CLEAR);
		}
		int newRank = Fame.rank(d.fame);
		if (newRank > oldRank) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.fame_rank_up",
					Component.translatable("fame.sorcerers." + Fame.RANK_KEYS[newRank])));
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,
					new com.sorcerersandcurses.net.BannerPayload(com.sorcerersandcurses.net.BannerPayload.FAME_UP, newRank, 0));
		}
	}

	public static Component typeName(byte type) {
		int t = MissionBoard.validType(type) ? type : 0;
		return Component.translatable("board.sorcerers.type." + MissionBoard.TYPE_KEYS[t]);
	}

	public static Component gradeName(int grade) {
		return Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(grade)]);
	}
}
