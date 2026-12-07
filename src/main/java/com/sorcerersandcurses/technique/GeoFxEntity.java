package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.AssetCatalog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Efeito visual genérico com modelo GeckoLib (projéteis e props das técnicas): o índice do modelo
 * (AssetCatalog.MDL_*) é sincronizado, a entidade anda em linha reta, não colide, não é salva e some
 * quando a vida acaba. Arte definitiva = substituir geo/animations/textures em assets/sorcerers.
 */
public final class GeoFxEntity extends Entity implements GeoEntity {
	private static final EntityDataAccessor<Integer> MODEL = SynchedEntityData.defineId(GeoFxEntity.class,
			EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(GeoFxEntity.class,
			EntityDataSerializers.FLOAT);
	public static final int MAX_LIFE = 20 * 30;

	private static final ResourceLocation[] GEO = new ResourceLocation[AssetCatalog.MODELS.length];
	private static final ResourceLocation[] ANIM = new ResourceLocation[AssetCatalog.MODELS.length];
	private static final ResourceLocation[] TEX = new ResourceLocation[AssetCatalog.MODELS.length];
	private static final RawAnimation[] IDLE = new RawAnimation[AssetCatalog.MODELS.length];

	static {
		for (int i = 0; i < AssetCatalog.MODELS.length; i++) {
			String id = AssetCatalog.MODELS[i];
			GEO[i] = SorcerersMod.id("geo/" + id + ".geo.json");
			ANIM[i] = SorcerersMod.id("animations/" + id + ".animation.json");
			TEX[i] = SorcerersMod.id("textures/fx/" + id + ".png");
			IDLE[i] = RawAnimation.begin().thenLoop("animation." + id + ".idle");
		}
	}

	private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int life = 20;

	public GeoFxEntity(EntityType<? extends GeoFxEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** Cria o efeito no servidor: o cliente recebe pelo pacote normal de entidade. */
	public static GeoFxEntity spawn(ServerLevel level, int model, double x, double y, double z, double vx, double vy,
			double vz, int lifeTicks, float scale) {
		GeoFxEntity e = new GeoFxEntity(SorcererEntities.GEO_FX, level);
		e.entityData.set(MODEL, model);
		e.entityData.set(SCALE, scale);
		e.life = Math.max(1, Math.min(MAX_LIFE, lifeTicks));
		e.setPos(x, y, z);
		e.setDeltaMovement(vx, vy, vz);
		level.addFreshEntity(e);
		return e;
	}

	public int modelId() {
		int m = this.entityData.get(MODEL);
		return m < 0 || m >= GEO.length ? 0 : m;
	}

	public float scale() {
		return this.entityData.get(SCALE);
	}

	public static ResourceLocation geo(int model) {
		return GEO[model];
	}

	public static ResourceLocation animation(int model) {
		return ANIM[model];
	}

	public static ResourceLocation texture(int model) {
		return TEX[model];
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(MODEL, 0);
		builder.define(SCALE, 1.0f);
	}

	@Override
	public void tick() {
		super.tick();
		setPos(getX() + getDeltaMovement().x, getY() + getDeltaMovement().y, getZ() + getDeltaMovement().z);
		if (!level().isClientSide && --life <= 0) {
			discard();
		}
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
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<GeoFxEntity>(this, "fx", 0,
				state -> state.setAndContinue(IDLE[((GeoFxEntity) state.getAnimatable()).modelId()])));
	}

	@Override
	public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
