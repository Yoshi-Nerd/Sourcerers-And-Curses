package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.audio.Sfx;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.LimitlessOrbLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Vermelho como entidade física (Ilimitado, habilidade 3). Carga de {@link LimitlessOrbLogic#RED_CHARGE_TICKS} presa à
 * frente da mão; disparo a {@link LimitlessOrbLogic#RED_SPEED} blocos/tick com colisão amostrada ao longo do trajeto
 * (blocos e entidades). No impacto: repulsão extrema num raio de 5 (consome a marca do Azul, ×1,4), quebra os blocos
 * num raio de 4 (setBlock AIR, sem drop) e, por {@link LimitlessOrbLogic#WALL_WINDOW} ticks, dá dano extra a quem
 * bater numa parede. Fica parado no ponto do impacto enquanto o cliente desenha os anéis de choque.
 *
 * Desempenho: MutableBlockPos e lista de alvos reaproveitados; arrays fixos para os alvos arremessados.
 */
public final class RedOrbEntity extends Entity implements LimitlessOrbs.Owned {
	public static final byte CHARGING = 0;
	public static final byte FLYING = 1;
	public static final byte IMPACT = 2;
	public static final float SIZE = 0.5f;
	private static final double HALF = SIZE * 0.5;
	private static final int MAX_LAUNCHED = 16;

	private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(RedOrbEntity.class,
			EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Vector3f> DIR = SynchedEntityData.defineId(RedOrbEntity.class,
			EntityDataSerializers.VECTOR3);

	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
	private static final List<LivingEntity> TARGETS = new ArrayList<>();
	/** Contadores desde o boot (gametests). */
	public static int impacts;
	public static int wallSlams;

	private ServerPlayer owner;
	private float damage;
	/** Tick (tickCount) em que a fase atual começou neste lado. */
	private int phaseTick;
	private final LivingEntity[] launched = new LivingEntity[MAX_LAUNCHED];
	private final float[] launchDx = new float[MAX_LAUNCHED];
	private final float[] launchDz = new float[MAX_LAUNCHED];
	private int launchedCount;
	/** Só no cliente: efeitos por tick do renderer. */
	public int clientFxTick = -1;
	public byte clientFxPhase = -1;

	public RedOrbEntity(EntityType<? extends RedOrbEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** Começa a carga presa à mão do conjurador. */
	public static RedOrbEntity charge(ServerLevel level, ServerPlayer owner, float damage) {
		RedOrbEntity e = new RedOrbEntity(SorcererEntities.RED_ORB, level);
		e.owner = owner;
		e.damage = damage;
		e.followHand();
		e.xo = e.getX();
		e.yo = e.getY();
		e.zo = e.getZ();
		level.addFreshEntity(e);
		Sfx.play(level, e.cx(), e.cy(), e.cz(), AssetCatalog.SND_LIMITLESS_INFINITY_HUM, 0.8f);
		return e;
	}

	/** Já em voo (gametests): centro em (x, y, z), direção unitária. */
	public static RedOrbEntity fired(ServerLevel level, ServerPlayer owner, double x, double y, double z, float dx, float dy,
			float dz, float damage) {
		RedOrbEntity e = new RedOrbEntity(SorcererEntities.RED_ORB, level);
		e.owner = owner;
		e.damage = damage;
		e.setPos(x, y - HALF, z);
		e.entityData.set(DIR, new Vector3f(dx, dy, dz));
		e.entityData.set(PHASE, FLYING);
		e.phaseTick = 0;
		level.addFreshEntity(e);
		return e;
	}

	public byte phase() {
		return this.entityData.get(PHASE);
	}

	public Vector3f dir() {
		return this.entityData.get(DIR);
	}

	/** Ticks na fase atual (com fração do quadro no cliente). */
	public float phaseAge(float partial) {
		return tickCount - phaseTick + partial;
	}

	public double cx() {
		return getX();
	}

	public double cy() {
		return getY() + HALF;
	}

	public double cz() {
		return getZ();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(PHASE, CHARGING);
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
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			return;
		}
		if (LimitlessOrbs.ownerGone(owner, this)) {
			discard();
			return;
		}
		ServerLevel level = (ServerLevel) level();
		switch (phase()) {
			case CHARGING -> {
				followHand();
				if (tickCount >= LimitlessOrbLogic.RED_CHARGE_TICKS) {
					launch();
				}
			}
			case FLYING -> fly(level, tickCount - phaseTick - 1);
			default -> afterImpact(level, tickCount - phaseTick);
		}
	}

	private void followHand() {
		Vec3 look = owner.getLookAngle();
		double hl = Math.sqrt(look.x * look.x + look.z * look.z);
		double rx = hl < 1e-4 ? 0 : -look.z / hl, rz = hl < 1e-4 ? 0 : look.x / hl;
		double cx = owner.getX() + look.x * 1.1 + rx * 0.35;
		double cy = owner.getEyeY() + look.y * 1.1 - 0.3;
		double cz = owner.getZ() + look.z * 1.1 + rz * 0.35;
		setPos(cx, cy - HALF, cz);
	}

	private void launch() {
		Vec3 look = owner.getLookAngle();
		this.entityData.set(DIR, new Vector3f((float) look.x, (float) look.y, (float) look.z));
		this.entityData.set(PHASE, FLYING);
		phaseTick = tickCount;
		Sfx.play(level(), cx(), cy(), cz(), AssetCatalog.SND_LIMITLESS_RED_BLAST, 0.7f);
	}

	/** Avança o tick inteiro em passos de {@link LimitlessOrbLogic#RED_STEP}; explode no primeiro bloco ou alvo. */
	private void fly(ServerLevel level, int age) {
		if (age >= LimitlessOrbLogic.RED_MAX_FLIGHT) {
			discard();
			return;
		}
		Vector3f d = dir();
		double sx = cx(), sy = cy(), sz = cz();
		float len = LimitlessOrbLogic.RED_SPEED;
		double mx = sx + d.x * len * 0.5, my = sy + d.y * len * 0.5, mz = sz + d.z * len * 0.5;
		List<LivingEntity> near = InnateTechniques.around(TARGETS, level, mx, my, mz, len * 0.5 + 2.0);
		int steps = Mth.ceil(len / LimitlessOrbLogic.RED_STEP);
		double px = sx, py = sy, pz = sz;
		for (int s = 1; s <= steps; s++) {
			double t = Math.min(len, s * LimitlessOrbLogic.RED_STEP);
			double qx = sx + d.x * t, qy = sy + d.y * t, qz = sz + d.z * t;
			POS.set(Mth.floor(qx), Mth.floor(qy), Mth.floor(qz));
			if (!level.isLoaded(POS)) {
				TARGETS.clear();
				discard();
				return;
			}
			BlockState state = level.getBlockState(POS);
			if (!state.isAir() && !state.getCollisionShape(level, POS).isEmpty()) {
				TARGETS.clear();
				explode(level, px, py, pz);
				return;
			}
			for (int i = 0; i < near.size(); i++) {
				LivingEntity e = near.get(i);
				if (InnateTechniques.hostile(owner, e) && touches(e, qx, qy, qz)) {
					TARGETS.clear();
					explode(level, qx, qy, qz);
					return;
				}
			}
			px = qx;
			py = qy;
			pz = qz;
		}
		TARGETS.clear();
		setPos(px, py - HALF, pz);
	}

	private static boolean touches(LivingEntity e, double x, double y, double z) {
		AABB b = e.getBoundingBox();
		double r = LimitlessOrbLogic.RED_HIT_RADIUS;
		return x >= b.minX - r && x <= b.maxX + r && y >= b.minY - r && y <= b.maxY + r && z >= b.minZ - r && z <= b.maxZ + r;
	}

	/** Explosão de repulsão no ponto: empurra, fere (marca do Azul ×1,4), quebra blocos e abre a janela de parede. */
	private void explode(ServerLevel level, double x, double y, double z) {
		setPos(x, y - HALF, z);
		this.entityData.set(PHASE, IMPACT);
		phaseTick = tickCount;
		impacts++;
		Sfx.play(level, x, y, z, AssetCatalog.SND_LIMITLESS_RED_BLAST, 2.0f);
		SorcererData d = SorcererAttachments.get(owner);
		Vector3f dir = dir();
		List<LivingEntity> list = InnateTechniques.hostilesAround(TARGETS, owner, x, y, z, LimitlessOrbLogic.RED_REPEL_RADIUS);
		int hits = 0;
		launchedCount = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			double dx = e.getX() - x, dy = e.getY(0.5) - y, dz = e.getZ() - z;
			float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (dist > LimitlessOrbLogic.RED_REPEL_RADIUS) {
				continue;
			}
			boolean marked = InnateTechniques.consumeMark(Marks.LINK, e, owner) > 0;
			hits += InnateTechniques.hurt(owner, d, e, LimitlessOrbLogic.redDamage(damage, marked), true);
			if (!e.isAlive()) {
				continue;
			}
			double hx = dx, hz = dz;
			double hl = Math.sqrt(hx * hx + hz * hz);
			if (hl < 0.2) { // alvo no centro: empurra na direção do disparo
				hx = dir.x;
				hz = dir.z;
				hl = Math.sqrt(hx * hx + hz * hz) + 1e-6;
			}
			hx /= hl;
			hz /= hl;
			float kb = LimitlessOrbLogic.knockback(dist);
			e.setDeltaMovement(hx * kb, LimitlessOrbLogic.RED_KNOCKBACK_UP, hz * kb);
			e.hurtMarked = true;
			if (launchedCount < MAX_LAUNCHED) {
				launched[launchedCount] = e;
				launchDx[launchedCount] = (float) hx;
				launchDz[launchedCount] = (float) hz;
				launchedCount++;
			}
		}
		TARGETS.clear();
		HollowPurpleEntity.carve(level, x, y, z, 0, 0, 0, false, LimitlessOrbLogic.RED_CARVE_RADIUS);
		if (hits > 0) {
			int tech = Techniques.innateTech(Origins.LIMITLESS, 3);
			PlayerTechniques.grantMastery(owner, tech, Techniques.xpPerHit(tech));
		}
	}

	/** Depois do impacto: quem bater numa parede dentro da janela leva o dano extra (uma vez). */
	private void afterImpact(ServerLevel level, int age) {
		if (age >= LimitlessOrbLogic.RED_IMPACT_TICKS) {
			discard();
			return;
		}
		if (age > LimitlessOrbLogic.WALL_WINDOW || launchedCount == 0) {
			return;
		}
		SorcererData d = null;
		for (int i = 0; i < launchedCount; i++) {
			LivingEntity e = launched[i];
			if (e == null) {
				continue;
			}
			if (!e.isAlive() || e.isRemoved()) {
				launched[i] = null;
				continue;
			}
			if (hitWall(level, e, launchDx[i], launchDz[i])) {
				if (d == null) {
					d = SorcererAttachments.get(owner);
				}
				InnateTechniques.hurt(owner, d, e, damage * LimitlessOrbLogic.WALL_MULT, true);
				wallSlams++;
				launched[i] = null;
				PlayerTechniques.fx(level, com.sorcerersandcurses.net.FxPayload.IMPACT, e.getX(), e.getY(0.5), e.getZ());
			}
		}
	}

	/** Colisão horizontal (mobs) ou bloco sólido logo à frente na direção do arremesso (vale para jogadores). */
	private static boolean hitWall(ServerLevel level, LivingEntity e, float dx, float dz) {
		if (e.horizontalCollision) {
			return true;
		}
		double reach = e.getBbWidth() * 0.5 + 0.35;
		double x = e.getX() + dx * reach, z = e.getZ() + dz * reach;
		for (int k = 0; k < 2; k++) {
			POS.set(Mth.floor(x), Mth.floor(e.getY() + 0.4 + k * 0.9), Mth.floor(z));
			BlockState s = level.getBlockState(POS);
			if (!s.isAir() && !s.getCollisionShape(level, POS).isEmpty()) {
				return true;
			}
		}
		return false;
	}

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
		return dist < 128.0 * 128.0;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}
}
