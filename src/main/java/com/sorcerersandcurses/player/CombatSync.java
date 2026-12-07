package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.logic.TrainingRewards;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.net.TargetCooldownPayload;
import com.sorcerersandcurses.quest.SparringEntity;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Fase 6B: recargas do alvo travado (PvP e chefes) e recompensa do Treino guiado. Roda no passo de 5 ticks
 * do jogador e só envia quando a assinatura das recargas muda (alvo novo ou recarga reiniciada).
 */
public final class CombatSync {
	/** Distância máxima (ao quadrado) para seguir o alvo travado. */
	private static final double LOCK_RANGE_SQ = 48.0 * 48.0;
	/** O Boneco precisa estar a até 8 blocos e ter levado golpe nos últimos 5 s. */
	private static final double DUMMY_RANGE = 8.0;
	private static final long DUMMY_RECENT_TICKS = 100L;
	private static final int SPECIAL_TOTAL = 100;
	private static final int DOMAIN_TOTAL = 380;
	private static final int SPARRING_TOTAL = 85;
	private static final TargetCooldownPayload CLEAR = new TargetCooldownPayload(-1, (byte) 0,
			new short[TargetCooldownPayload.MAX], new int[TargetCooldownPayload.MAX], new int[TargetCooldownPayload.MAX]);

	private CombatSync() {}

	public static void handleAction(ServerPlayer p, SorcererData d, byte action, byte arg, int amount) {
		if (action == ActionPayload.LOCK_TARGET) {
			d.lockTargetId = amount < 0 ? -1 : amount;
			d.lockSentSig = Long.MIN_VALUE;
			if (d.lockTargetId < 0) {
				ServerPlayNetworking.send(p, CLEAR);
			}
		} else if (action == ActionPayload.TRAINING_DONE) {
			if (!nearRecentlyHitDummy(p)) {
				return;
			}
			int tp = TrainingRewards.claim(d, arg, amount);
			if (tp > 0) {
				d.markSheetDirty();
				p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.4f);
				p.displayClientMessage(Component.translatable("message.sorcerers.training_reward", tp), false);
			}
		}
	}

	private static boolean nearRecentlyHitDummy(ServerPlayer p) {
		List<TrainingDummyEntity> list = p.serverLevel().getEntitiesOfClass(TrainingDummyEntity.class,
				p.getBoundingBox().inflate(DUMMY_RANGE));
		long now = p.serverLevel().getGameTime();
		for (int i = 0; i < list.size(); i++) {
			if (now - list.get(i).lastHitTick() <= DUMMY_RECENT_TICKS) {
				return true;
			}
		}
		return false;
	}

	/** Passo de 5 ticks: reenvia as recargas do alvo travado quando mudam. */
	public static void update(ServerPlayer p, SorcererData d, long now) {
		if (d.lockTargetId < 0) {
			return;
		}
		Entity e = p.serverLevel().getEntity(d.lockTargetId);
		if (e == null || !e.isAlive() || e.distanceToSqr(p) > LOCK_RANGE_SQ) {
			if (d.lockSentSig != 0L) {
				d.lockSentSig = 0L;
				ServerPlayNetworking.send(p, CLEAR);
			}
			return;
		}
		long gameTime = p.serverLevel().getGameTime();
		if (e instanceof ServerPlayer tp) {
			SorcererData td = SorcererAttachments.get(tp);
			long tNow = PlayerSorcerer.now(tp);
			int base = (td.activeBar & 1) * Techniques.SLOT_COUNT;
			long sig = 17L;
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				short tech = td.slots[base + s];
				long end = tech >= 0 ? td.cooldownUntil[tech] : 0L;
				sig = sig * 31L + tech * 7L + (end > tNow ? end : 0L);
			}
			if (sig == d.lockSentSig) {
				return;
			}
			d.lockSentSig = sig;
			short[] icon = new short[TargetCooldownPayload.MAX];
			int[] left = new int[TargetCooldownPayload.MAX];
			int[] total = new int[TargetCooldownPayload.MAX];
			byte n = 0;
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				short tech = td.slots[base + s];
				if (tech < 0) {
					continue;
				}
				icon[n] = tech;
				left[n] = (int) Math.max(0L, td.cooldownUntil[tech] - tNow);
				total[n] = Math.max(1, Techniques.cooldown(td, tech));
				n++;
			}
			ServerPlayNetworking.send(p, new TargetCooldownPayload(e.getId(), n, icon, left, total));
		} else if (e instanceof CursedSpiritEntity cs) {
			int special = cs.specialCooldownLeft();
			int domain = cs.hasDomain() ? cs.domainCooldownLeft() : -1;
			// Fim absoluto em ticks de jogo (estável enquanto a recarga só desce), arredondado ao passo de 5.
			long sig = 31L * ((gameTime + special) / 5L) + (domain < 0 ? -1L : (gameTime + domain) / 5L);
			if (sig == d.lockSentSig) {
				return;
			}
			d.lockSentSig = sig;
			short[] icon = new short[TargetCooldownPayload.MAX];
			int[] left = new int[TargetCooldownPayload.MAX];
			int[] total = new int[TargetCooldownPayload.MAX];
			icon[0] = TargetCooldownPayload.BOSS_SPECIAL;
			left[0] = special;
			total[0] = SPECIAL_TOTAL;
			byte n = 1;
			if (domain >= 0) {
				icon[1] = TargetCooldownPayload.BOSS_DOMAIN;
				left[1] = domain;
				total[1] = DOMAIN_TOTAL;
				n = 2;
			}
			ServerPlayNetworking.send(p, new TargetCooldownPayload(e.getId(), n, icon, left, total));
		} else if (e instanceof SparringEntity sp) {
			int sigLeft = sp.signatureCooldownLeft();
			long sig = (gameTime + sigLeft) / 5L;
			if (sig == d.lockSentSig) {
				return;
			}
			d.lockSentSig = sig;
			short[] icon = new short[TargetCooldownPayload.MAX];
			int[] left = new int[TargetCooldownPayload.MAX];
			int[] total = new int[TargetCooldownPayload.MAX];
			icon[0] = TargetCooldownPayload.BOSS_SPECIAL;
			left[0] = sigLeft;
			total[0] = SPARRING_TOTAL;
			ServerPlayNetworking.send(p, new TargetCooldownPayload(e.getId(), (byte) 1, icon, left, total));
		} else if (d.lockSentSig != 0L) {
			d.lockSentSig = 0L;
			ServerPlayNetworking.send(p, CLEAR);
		}
	}
}
