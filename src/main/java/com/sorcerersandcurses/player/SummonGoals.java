package com.sorcerersandcurses.player;

import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Goals simples das maldições domadas: seguir o dono e atacar o que o dono ataca ou o que o ataca. */
final class SummonGoals {
	private SummonGoals() {}

	/** Segue o dono quando ele se afasta (e larga o alvo se o dono ficou muito longe). */
	static final class Follow extends Goal {
		private final Mob mob;
		private final ServerPlayer owner;
		private int repath;

		Follow(Mob mob, ServerPlayer owner) {
			this.mob = mob;
			this.owner = owner;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			double d2 = mob.distanceToSqr(owner);
			return owner.isAlive() && (d2 > 14 * 14 || (mob.getTarget() == null && d2 > 6 * 6));
		}

		@Override
		public boolean canContinueToUse() {
			return owner.isAlive() && mob.distanceToSqr(owner) > 3 * 3 && !mob.getNavigation().isDone();
		}

		@Override
		public void start() {
			repath = 0;
		}

		@Override
		public void tick() {
			if (--repath <= 0) {
				repath = 10;
				mob.getNavigation().moveTo(owner, 1.25);
			}
		}

		@Override
		public void stop() {
			mob.getNavigation().stop();
		}
	}

	/** Ataca o último alvo do dono, ou quem feriu o dono. Reavaliado a cada 10 ticks. */
	static final class OwnerTarget extends Goal {
		private final Mob mob;
		private final ServerPlayer owner;
		private LivingEntity candidate;
		private int cooldown;

		OwnerTarget(Mob mob, ServerPlayer owner) {
			this.mob = mob;
			this.owner = owner;
			setFlags(EnumSet.of(Flag.TARGET));
		}

		@Override
		public boolean canUse() {
			if (--cooldown > 0) {
				return false;
			}
			cooldown = 10;
			candidate = pick(owner.getLastHurtMob(), owner.tickCount - owner.getLastHurtMobTimestamp() < 200);
			if (candidate == null) {
				candidate = pick(owner.getLastHurtByMob(), true);
			}
			return candidate != null && candidate != mob.getTarget();
		}

		private LivingEntity pick(LivingEntity e, boolean recent) {
			if (e == null || !recent || !e.isAlive() || e == mob || e instanceof Player || Summons.isTamed(e)
					|| e.distanceToSqr(owner) > 20 * 20) {
				return null;
			}
			return e;
		}

		@Override
		public void start() {
			mob.setTarget(candidate);
		}

		@Override
		public boolean canContinueToUse() {
			LivingEntity t = mob.getTarget();
			return t != null && t.isAlive() && t.distanceToSqr(owner) < 24 * 24;
		}

		@Override
		public void stop() {
			mob.setTarget(null);
			candidate = null;
		}
	}
}
