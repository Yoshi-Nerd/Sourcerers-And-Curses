package com.sorcerersandcurses.technique;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Boneco de Treino: alvo parado para testar técnicas e dano. Sem IA, não ataca, não é empurrado e
 * nunca morre (a vida volta ao máximo depois de cada golpe). Mostra no painel acima da cabeça o último
 * golpe, o maior golpe, o dano total e o DPS dos últimos 5 s; clique direito zera, agachado remove.
 *
 * Não é {@link net.minecraft.world.entity.monster.Enemy}: as técnicas o atingem (ver
 * {@link InnateTechniques#hostile}), mas não dá maestria nem XP de personagem.
 *
 * Custo: o DPS só é recalculado uma vez por segundo enquanto houve golpe nos últimos 6 s.
 */
public final class TrainingDummyEntity extends Mob {
	private static final EntityDataAccessor<Float> LAST = SynchedEntityData.defineId(TrainingDummyEntity.class,
			EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> MAX = SynchedEntityData.defineId(TrainingDummyEntity.class,
			EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> TOTAL = SynchedEntityData.defineId(TrainingDummyEntity.class,
			EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DPS = SynchedEntityData.defineId(TrainingDummyEntity.class,
			EntityDataSerializers.FLOAT);

	/** Janela do DPS: 5 baldes de 1 s. */
	public static final int WINDOW_SECONDS = 5;
	private final float[] bucket = new float[WINDOW_SECONDS];
	private final long[] bucketSecond = new long[WINDOW_SECONDS];
	private long lastHitTick = Long.MIN_VALUE / 2;

	public TrainingDummyEntity(EntityType<? extends TrainingDummyEntity> type, Level level) {
		super(type, level);
		setNoAi(true);
		setPersistenceRequired();
		for (int i = 0; i < WINDOW_SECONDS; i++) {
			bucketSecond[i] = Long.MIN_VALUE;
		}
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LAST, 0f);
		builder.define(MAX, 0f);
		builder.define(TOTAL, 0f);
		builder.define(DPS, 0f);
	}

	/** Tick de jogo do último golpe que entrou (servidor). */
	public long lastHitTick() {
		return lastHitTick;
	}

	public float lastHit() {
		return entityData.get(LAST);
	}

	public float maxHit() {
		return entityData.get(MAX);
	}

	public float totalDamage() {
		return entityData.get(TOTAL);
	}

	public float dps() {
		return entityData.get(DPS);
	}

	// ---------- Dano ----------

	/** Dano que entrou (evento depois do dano, no servidor). */
	public void record(float taken) {
		if (taken <= 0f || level().isClientSide) {
			return;
		}
		long now = level().getGameTime();
		long second = now / 20;
		int i = (int) (second % WINDOW_SECONDS);
		if (bucketSecond[i] != second) {
			bucketSecond[i] = second;
			bucket[i] = 0f;
		}
		bucket[i] += taken;
		lastHitTick = now;
		entityData.set(LAST, taken);
		entityData.set(MAX, Math.max(maxHit(), taken));
		entityData.set(TOTAL, totalDamage() + taken);
		entityData.set(DPS, windowDps(second));
	}

	private float windowDps(long second) {
		float sum = 0f;
		for (int i = 0; i < WINDOW_SECONDS; i++) {
			if (second - bucketSecond[i] < WINDOW_SECONDS) {
				sum += bucket[i];
			}
		}
		return sum / WINDOW_SECONDS;
	}

	/** Zera o painel. */
	public void resetStats() {
		for (int i = 0; i < WINDOW_SECONDS; i++) {
			bucket[i] = 0f;
			bucketSecond[i] = Long.MIN_VALUE;
		}
		entityData.set(LAST, 0f);
		entityData.set(MAX, 0f);
		entityData.set(TOTAL, 0f);
		entityData.set(DPS, 0f);
	}

	@Override
	protected void actuallyHurt(DamageSource source, float amount) {
		super.actuallyHurt(source, amount);
		// Nunca morre: a vida volta ao máximo antes da checagem de morte.
		setHealth(getMaxHealth());
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide) {
			long now = level().getGameTime();
			if (now - lastHitTick <= 20L * (WINDOW_SECONDS + 1) && now % 20 == 0) {
				entityData.set(DPS, windowDps(now / 20));
			}
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (!level().isClientSide) {
			if (player.isShiftKeyDown()) {
				discard();
			} else {
				resetStats();
				level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_STAND_HIT, SoundSource.NEUTRAL, 0.8f, 1.2f);
			}
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	/** Cria um boneco virado para {@code yaw}. */
	public static TrainingDummyEntity spawn(ServerLevel level, double x, double y, double z, float yaw) {
		TrainingDummyEntity e = new TrainingDummyEntity(SorcererEntities.TRAINING_DUMMY, level);
		e.moveTo(x, y, z, yaw, 0f);
		e.setYHeadRot(yaw);
		e.setYBodyRot(yaw);
		level.addFreshEntity(e);
		return e;
	}

	// ---------- Imóvel ----------

	@Override
	public void aiStep() {
		// Técnicas que empurram mexem na velocidade: o boneco só cai, nunca anda.
		net.minecraft.world.phys.Vec3 v = getDeltaMovement();
		if (v.x != 0 || v.z != 0) {
			setDeltaMovement(0, Math.min(0, v.y), 0);
		}
		super.aiStep();
	}

	@Override
	public void knockback(double strength, double x, double z) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	public void push(double x, double y, double z) {
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public void kill() {
		discard();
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
