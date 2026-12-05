package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.technique.DecoyEntity;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

/**
 * Abate de mob hostil (Feedback v4): XP de personagem e a fumaça do exorcismo. Vale para corpo a corpo,
 * técnicas, pulso e para as invocações do jogador; não vale para o Boneco de Treino, clones, cópias e
 * invocações. Um evento por morte, sem varredura.
 */
public final class KillRewards {
	private KillRewards() {}

	/** Quem leva o crédito: o jogador que causou o dano ou o dono da invocação que matou. */
	public static ServerPlayer killerOf(DamageSource source) {
		Entity e = source.getEntity();
		if (e instanceof ServerPlayer p) {
			return p;
		}
		return e != null ? Summons.ownerOf(e) : null;
	}

	/** Mob hostil que rende XP: maldição/monstro (Enemy) ou mob que mirava o jogador; nunca boneco, clone ou invocação. */
	public static boolean worthXp(ServerPlayer killer, LivingEntity dead) {
		if (dead == killer || dead instanceof Player || dead instanceof TrainingDummyEntity || dead instanceof DecoyEntity
				|| Summons.isTamed(dead) || Summons.isCopy(dead)) {
			return false;
		}
		return dead instanceof Enemy || (dead instanceof Mob m && m.getTarget() == killer);
	}

	public static boolean isBoss(LivingEntity dead) {
		return dead instanceof WitherBoss || dead instanceof EnderDragon || dead instanceof Warden || dead instanceof ElderGuardian;
	}

	public static void onDeath(LivingEntity dead, DamageSource source) {
		ServerPlayer killer = killerOf(source);
		if (killer == null || !worthXp(killer, dead)) {
			return;
		}
		SorcererData d = SorcererAttachments.get(killer);
		Progression.addXp(d, Progression.killXp(dead.getMaxHealth(), isBoss(dead)));
		d.markSheetDirty();
		PlayerTechniques.fx(killer.serverLevel(), FxPayload.EXORCISE, dead.getX(), dead.getY(0.4), dead.getZ());
		com.sorcerersandcurses.quest.QuestEvents.event(killer, com.sorcerersandcurses.logic.Quests.KILL,
				com.sorcerersandcurses.quest.QuestWorld.killTarget(dead));
	}
}
