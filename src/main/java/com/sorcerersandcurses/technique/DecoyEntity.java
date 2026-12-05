package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.net.FxPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Clone do Espelho Partido: um boneco parado com a aparência do dono que atrai as maldições.
 * Sem goals, sem drops, não é salvo no mundo e some sozinho depois de alguns segundos.
 * O cliente desenha com a pele do dono (id sincronizado).
 */
public final class DecoyEntity extends PathfinderMob {
	private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(DecoyEntity.class,
			EntityDataSerializers.INT);
	public static final int LIFETIME = 100;

	private ServerPlayer owner;
	private int life;
	private int maxLife = LIFETIME;

	public DecoyEntity(EntityType<? extends DecoyEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	public static DecoyEntity spawn(ServerPlayer owner, double x, double y, double z, int lifetime) {
		DecoyEntity e = new DecoyEntity(SorcererEntities.DECOY, owner.level());
		e.owner = owner;
		e.maxLife = lifetime;
		e.entityData.set(OWNER_ID, owner.getId());
		e.moveTo(x, y, z, owner.getYRot(), 0f);
		e.setYHeadRot(owner.getYHeadRot());
		e.setYBodyRot(owner.getYRot());
		owner.level().addFreshEntity(e);
		return e;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(OWNER_ID, -1);
	}

	public int ownerId() {
		return entityData.get(OWNER_ID);
	}

	public ServerPlayer owner() {
		return owner;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && (++life > maxLife || owner == null || owner.isRemoved() || !owner.isAlive())) {
			vanish();
		}
	}

	/** Some com um estalo de vidro. */
	public void vanish() {
		if (level() instanceof ServerLevel sl) {
			PlayerTechniques.fx(sl, FxPayload.MIRROR_SHATTER, getX(), getY(0.5), getZ());
		}
		discard();
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		vanish();
	}

	@Override
	protected boolean shouldDropLoot() {
		return false;
	}

	@Override
	public boolean shouldDropExperience() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
