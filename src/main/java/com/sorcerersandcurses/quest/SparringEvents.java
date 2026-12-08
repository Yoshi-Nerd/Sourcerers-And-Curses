package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.SorcererEntities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Duelos de treino (Sparring) não-letais contra os colegas da Escola Jujutsu:
 * nunca causam morte nem perda de itens; ao vencer concedem XP e TP (com recarga anti-farm de 45 s).
 */
public final class SparringEvents {
	private static final long REWARD_COOLDOWN_TICKS = 900L; // 45 s
	private static final Map<UUID, Long> LAST_REWARD_TICK = new HashMap<>();

	private SparringEvents() {}

	public static boolean canSpar(int role) {
		return switch (role) {
			case Quests.NPC_MENTOR, Quests.NPC_MEGUMI, Quests.NPC_NOBARA,
					Quests.NPC_YUJI, Quests.NPC_MAKI, Quests.NPC_PANDA, Quests.NPC_NANAMI,
					Quests.NPC_TODO, Quests.NPC_MAI, Quests.NPC_KAMO, Quests.NPC_MIWA -> true;
			default -> false;
		};
	}

	public static double maxHealth(int role) {
		return switch (role) {
			case Quests.NPC_NOBARA -> 75.0;
			case Quests.NPC_MEGUMI -> 105.0;
			case Quests.NPC_YUJI -> 115.0;
			case Quests.NPC_PANDA -> 135.0;
			case Quests.NPC_MAKI -> 155.0;
			case Quests.NPC_MIWA -> 165.0;
			case Quests.NPC_NANAMI -> 175.0;
			case Quests.NPC_MAI -> 185.0;
			case Quests.NPC_KAMO -> 210.0;
			case Quests.NPC_TODO -> 260.0;
			case Quests.NPC_MENTOR -> 280.0;
			default -> 80.0;
		};
	}

	public static double attackDamage(int role) {
		return switch (role) {
			case Quests.NPC_NOBARA -> 5.5;
			case Quests.NPC_MEGUMI -> 7.0;
			case Quests.NPC_YUJI -> 7.5;
			case Quests.NPC_PANDA -> 8.0;
			case Quests.NPC_MAKI -> 9.0;
			case Quests.NPC_MIWA -> 9.5;
			case Quests.NPC_NANAMI -> 10.0;
			case Quests.NPC_MAI -> 10.5;
			case Quests.NPC_KAMO -> 11.5;
			case Quests.NPC_MENTOR -> 13.0;
			case Quests.NPC_TODO -> 13.5;
			default -> 6.0;
		};
	}

	public static int rewardXp(int role) {
		return switch (role) {
			case Quests.NPC_NOBARA -> 140;
			case Quests.NPC_MEGUMI -> 180;
			case Quests.NPC_YUJI -> 200;
			case Quests.NPC_PANDA -> 220;
			case Quests.NPC_MAKI -> 260;
			case Quests.NPC_MIWA -> 280;
			case Quests.NPC_NANAMI -> 320;
			case Quests.NPC_MAI -> 330;
			case Quests.NPC_KAMO -> 380;
			case Quests.NPC_TODO -> 460;
			case Quests.NPC_MENTOR -> 500;
			default -> 120;
		};
	}

	public static int rewardTp(int role) {
		return switch (role) {
			case Quests.NPC_NOBARA -> 25;
			case Quests.NPC_MEGUMI -> 35;
			case Quests.NPC_YUJI -> 38;
			case Quests.NPC_PANDA -> 45;
			case Quests.NPC_MAKI -> 55;
			case Quests.NPC_MIWA -> 60;
			case Quests.NPC_NANAMI -> 70;
			case Quests.NPC_MAI -> 70;
			case Quests.NPC_KAMO -> 82;
			case Quests.NPC_TODO -> 100;
			case Quests.NPC_MENTOR -> 110;
			default -> 20;
		};
	}

	public static int rewardYen(int role) {
		return switch (role) {
			case Quests.NPC_NOBARA -> 160;
			case Quests.NPC_MEGUMI -> 220;
			case Quests.NPC_YUJI -> 250;
			case Quests.NPC_PANDA -> 290;
			case Quests.NPC_MAKI -> 360;
			case Quests.NPC_MIWA -> 380;
			case Quests.NPC_NANAMI -> 450;
			case Quests.NPC_MAI -> 440;
			case Quests.NPC_KAMO -> 520;
			case Quests.NPC_TODO -> 640;
			case Quests.NPC_MENTOR -> 700;
			default -> 120;
		};
	}

	public static boolean start(ServerPlayer player, int role) {
		if (!canSpar(role)) {
			return false;
		}
		ServerLevel level = player.serverLevel();
		// Descarta sparring anterior do mesmo jogador se ainda estiver ativo.
		List<SparringEntity> existing = level.getEntitiesOfClass(SparringEntity.class,
				player.getBoundingBox().inflate(32.0), e -> e.isOpponent(player));
		for (int i = 0, n = existing.size(); i < n; i++) {
			existing.get(i).discard();
		}

		SparringEntity spar = SorcererEntities.SPARRING_PARTNER.create(level);
		if (spar == null) {
			return false;
		}
		spar.setRole(role);
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		double sx = player.getX() - Mth.sin(yaw) * 3.5;
		double sz = player.getZ() + Mth.cos(yaw) * 3.5;
		spar.moveTo(sx, player.getY(), sz, player.getYRot() + 180f, 0f);
		AttributeInstance hp = spar.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) {
			hp.setBaseValue(maxHealth(role));
		}
		AttributeInstance atk = spar.getAttribute(Attributes.ATTACK_DAMAGE);
		if (atk != null) {
			atk.setBaseValue(attackDamage(role));
		}
		spar.setHealth(spar.getMaxHealth());
		Component name = Component.translatable("entity.sorcerers.sparring_name",
				Component.translatable("entity.sorcerers.npc_" + Quests.NPC_KEYS[role]));
		spar.setCustomName(name);
		spar.setCustomNameVisible(true);
		spar.setOpponent(player);
		level.addFreshEntity(spar);
		QuestBossBars.track(spar);

		PlayerTechniques.fx(level, FxPayload.DODGE, sx, player.getY() + 1.0, sz);
		player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7f, 1.0f);
		player.displayClientMessage(Component.translatable("message.sorcerers.sparring_started",
				Component.translatable("entity.sorcerers.npc_" + Quests.NPC_KEYS[role])), true);
		return true;
	}

	/** O jogador atingiria 1 HP ou menos contra o parceiro de sparring: encerra com segurança. */
	public static void onPlayerDefeated(ServerPlayer player, SparringEntity spar) {
		int role = spar.role();
		QuestBossBars.untrack(spar);
		spar.discard();
		player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * 0.6f));
		player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 0.75f);
		player.displayClientMessage(Component.translatable("message.sorcerers.sparring_lost",
				Component.translatable("entity.sorcerers.npc_" + Quests.NPC_KEYS[role])), true);
	}

	/** O jogador venceu o sparring: encerra sem morte e concede XP + TP (respeitando recarga). */
	public static void onSparringWon(ServerPlayer player, SparringEntity spar) {
		int role = spar.role();
		QuestBossBars.untrack(spar);
		PlayerTechniques.fx(player.serverLevel(), FxPayload.COMBO_FINISH, spar.getX(), spar.getY(0.6), spar.getZ());
		spar.discard();
		com.sorcerersandcurses.player.PlayerAnims.victory(player);
		player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * 0.75f));

		long now = PlayerSorcerer.now(player);
		QuestEvents.event(player, Quests.SPARRING_WIN, role);
		long last = LAST_REWARD_TICK.getOrDefault(player.getUUID(), -REWARD_COOLDOWN_TICKS);
		Component npcName = Component.translatable("entity.sorcerers.npc_" + Quests.NPC_KEYS[role]);
		if (now - last >= REWARD_COOLDOWN_TICKS) {
			LAST_REWARD_TICK.put(player.getUUID(), now);
			SorcererData d = SorcererAttachments.get(player);
			int xp = rewardXp(role);
			int tp = rewardTp(role);
			int yen = rewardYen(role);
			Progression.grantXp(d, xp);
			d.trainingPoints += tp;
			d.gainYen(yen);
			d.markSheetDirty();
			PlayerSorcerer.flush(player, d, now);
			player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.75f, 0.95f);
			player.sendSystemMessage(Component.translatable("message.sorcerers.sparring_won_yen", npcName, Progression.scaledXp(d, xp), tp, d.scaledYen(yen)));
		} else {
			player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.3f);
			player.displayClientMessage(Component.translatable("message.sorcerers.sparring_won_cooldown", npcName), true);
		}
	}

	public static void clear() {
		LAST_REWARD_TICK.clear();
	}
}
