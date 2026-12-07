package com.sorcerersandcurses.technique;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Base das técnicas físicas em fases (Meteoro, Fuga, Supernova): dono transitório só no servidor, fase e direção
 * sincronizadas, idade da fase nos dois lados e nada salvo no mundo. A posição da entidade é o centro do efeito; a
 * lógica roda só no servidor e o renderer desenha tudo no cliente.
 */
public abstract class PhasedTechEntity extends Entity implements LimitlessOrbs.Owned {
	private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(PhasedTechEntity.class,
			EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Vector3f> DIR = SynchedEntityData.defineId(PhasedTechEntity.class,
			EntityDataSerializers.VECTOR3);

	protected ServerPlayer owner;
	protected float damage;
	/** Tick (tickCount) em que a fase atual começou neste lado. */
	protected int phaseTick;
	/** Só no cliente: efeitos por tick do renderer. */
	public int clientFxTick = -1;
	public byte clientFxPhase = -1;

	protected PhasedTechEntity(EntityType<? extends PhasedTechEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	public byte phase() {
		return this.entityData.get(PHASE);
	}

	protected void setPhase(byte phase) {
		this.entityData.set(PHASE, phase);
		phaseTick = tickCount;
	}

	public Vector3f dir() {
		return this.entityData.get(DIR);
	}

	protected void setDir(float x, float y, float z) {
		this.entityData.set(DIR, new Vector3f(x, y, z));
	}

	/** Ticks na fase atual (com fração do quadro no cliente). */
	public float phaseAge(float partial) {
		return tickCount - phaseTick + partial;
	}

	/** Coloca a entidade em (x, y, z) sem interpolar do ponto anterior (nascimento). */
	protected void placeAt(double x, double y, double z) {
		setPos(x, y, z);
		xo = x;
		yo = y;
		zo = z;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(PHASE, (byte) 0);
		builder.define(DIR, new Vector3f(0f, 0f, 1f));
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (PHASE.equals(key) && level().isClientSide) {
			phaseTick = tickCount;
		}
	}

	@Override
	public final void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (LimitlessOrbs.ownerGone(owner, this)) {
			discard();
			return;
		}
		serverTick((ServerLevel) level());
	}

	/** Um tick da técnica no servidor (o dono existe e está na mesma dimensão). */
	protected abstract void serverTick(ServerLevel level);

	@Override
	public ServerPlayer orbOwner() {
		return owner;
	}

	@Override
	public boolean isNoGravity() {
		return true;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double dist) {
		return dist < 160.0 * 160.0;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}
}
