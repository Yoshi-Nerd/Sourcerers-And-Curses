package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.MobGrades;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.technique.DecoyEntity;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/**
 * Abate de mob hostil (Feedback v4): XP de personagem e a fumaça do exorcismo. Vale para corpo a corpo,
 * técnicas, pulso e para as invocações do jogador; não vale para o Boneco de Treino, clones, cópias e
 * invocações. Um evento por morte, sem varredura.
 */
public final class KillRewards {
	/** Tag para futuros NPCs feiticeiros aliados da escola (abater reduz Karma). */
	public static final String ALLY_SORCERER_TAG = "sorcerers_school_ally";
	/** Tag aplicada em Mob.finalizeSpawn para mobs vindos de Mob Spawner (XP reduzido e sem Karma). */
	public static final String SPAWNER_TAG = "sorcerers_from_spawner";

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
				|| dead instanceof com.sorcerersandcurses.quest.SparringEntity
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
		if (killer == null) {
			return;
		}
		SorcererData d = SorcererAttachments.get(killer);
		// Penalidades de Karma ao matar aldeões, iron golems ou futuros feiticeiros aliados da escola.
		int penalty = karmaPenalty(dead);
		if (penalty < 0) {
			applyKarma(killer, d, penalty);
			return;
		}
		if (!worthXp(killer, dead)) {
			return;
		}
		boolean boss = isBoss(dead);
		boolean fromSpawner = !dead.getTags().isEmpty() && dead.getTags().contains(SPAWNER_TAG);
		byte mobGrade = MobGradeEvents.get(dead);
		int xp = Math.max(1, Math.round(Progression.killXp(dead.getMaxHealth(), boss, fromSpawner)
				* MobGrades.xpMult(mobGrade) * Karma.xpMult(d)));
		Progression.grantXp(d, xp);
		com.sorcerersandcurses.technique.SkillActiveTechniques.onSiphonKill(killer, d, dead, PlayerSorcerer.now(killer));
		if (!fromSpawner) {
			applyKarma(killer, d, boss ? Karma.BOSS_KILL : Karma.HOSTILE_KILL);
			com.sorcerersandcurses.quest.QuestEvents.onMentorKill(killer, d, mobGrade);
			com.sorcerersandcurses.quest.QuestEvents.event(killer, com.sorcerersandcurses.logic.Quests.HIGH_GRADE_KILL, mobGrade);
			int bonusTp = MobGrades.bonusTp(mobGrade);
			if (bonusTp > 0) {
				d.trainingPoints += bonusTp;
				dropRareMobLoot(dead, mobGrade);
				killer.sendSystemMessage(Component.translatable("message.sorcerers.rare_mob_tp",
						bonusTp, Component.translatable("grade.sorcerers." + com.sorcerersandcurses.logic.Grade.KEYS[mobGrade]))
						.withColor(MobGrades.color(mobGrade)));
			}
		}
		if (mobGrade >= com.sorcerersandcurses.logic.Grade.GRADE_1) {
			SorcererAdvancements.grant(killer, SorcererAdvancements.HIGH_GRADE_SLAYER);
		}
		d.markSheetDirty();
		PlayerTechniques.fx(killer.serverLevel(), FxPayload.EXORCISE, dead.getX(), dead.getY(0.4), dead.getZ());
		com.sorcerersandcurses.quest.QuestEvents.event(killer, com.sorcerersandcurses.logic.Quests.KILL,
				com.sorcerersandcurses.quest.QuestWorld.killTarget(dead));
	}

	private static int karmaPenalty(LivingEntity dead) {
		if (dead instanceof AbstractVillager) {
			return Karma.VILLAGER_KILL;
		}
		if (dead instanceof IronGolem) {
			return Karma.IRON_GOLEM_KILL;
		}
		if (!dead.getTags().isEmpty() && dead.getTags().contains(ALLY_SORCERER_TAG)) {
			return Karma.ALLY_SORCERER_KILL;
		}
		return 0;
	}

	/** Drop extra de recurso ao abater mobs raros (Grau 2: 25% ametista/ouro; Grau 1+: 45% diamante/ouro). */
	private static void dropRareMobLoot(LivingEntity dead, byte mobGrade) {
		net.minecraft.util.RandomSource r = dead.getRandom();
		if (mobGrade == com.sorcerersandcurses.logic.Grade.GRADE_2) {
			if (r.nextFloat() < 0.25f) {
				net.minecraft.world.item.ItemStack drop = r.nextBoolean()
						? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD, 1 + r.nextInt(2))
						: new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 1);
				dead.spawnAtLocation(drop);
			}
		} else if (mobGrade >= com.sorcerersandcurses.logic.Grade.GRADE_1) {
			if (r.nextFloat() < 0.45f) {
				net.minecraft.world.item.ItemStack drop = r.nextFloat() < 0.35f
						? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 1)
						: new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 2);
				dead.spawnAtLocation(drop);
			}
		}
	}

	private static void applyKarma(ServerPlayer p, SorcererData d, int delta) {
		int oldTier = Karma.tier(d);
		if (!Karma.add(d, delta)) {
			return;
		}
		if (Karma.tier(d) != oldTier) {
			int newTier = Karma.tier(d);
			p.displayClientMessage(Component.translatable("message.sorcerers.karma_tier_changed",
					Component.translatable("karma.sorcerers." + Karma.TIER_KEYS[newTier])), true);
			if (newTier == Karma.HERO || newTier == Karma.EVIL) {
				SorcererAdvancements.grant(p, SorcererAdvancements.KARMA_EXTREME);
			}
		} else if (delta > 0) {
			p.displayClientMessage(Component.translatable("message.sorcerers.karma_gain", delta).withColor(0xFF6BD48A), true);
		} else {
			p.displayClientMessage(Component.translatable("message.sorcerers.karma_loss", -delta).withColor(0xFFE05A5A), true);
		}
	}
}
