package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.audio.Sfx;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.HollowPurpleLogic;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Vazio Roxo como entidade física (Ilimitado, habilidade 5). Fase de carga ({@link HollowPurpleLogic#CHARGE_TICKS})
 * presa à frente do conjurador com Lentidão leve; depois voa em linha reta na mira por
 * {@link HollowPurpleLogic#FLIGHT_TICKS}, apaga os blocos na casca frontal da esfera e fere em pulsos quem está
 * na hitbox 5×5×5. O visual (camadas aditivas, raios, anéis e tremor) é todo do cliente.
 *
 * A posição da entidade é a base da hitbox; o centro da esfera fica {@link #HALF} acima.
 * Desempenho: um MutableBlockPos e uma lista de alvos reaproveitados (thread do servidor), nada salvo no mundo.
 */
public final class HollowPurpleEntity extends Entity implements LimitlessOrbs.Owned {
	public static final byte CHARGING = 0;
	public static final byte FLYING = 1;
	private static final double HALF = HollowPurpleLogic.HITBOX * 0.5;

	private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(HollowPurpleEntity.class,
			EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Vector3f> DIR = SynchedEntityData.defineId(HollowPurpleEntity.class,
			EntityDataSerializers.VECTOR3);

	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
	private static final List<LivingEntity> TARGETS = new ArrayList<>();
	/** Blocos apagados desde o boot (gametests). */
	public static int carvedTotal;

	private ServerPlayer owner;
	private float damage;
	/** Tick (tickCount) em que o voo começou neste lado; -1 = ainda carregando. */
	private int fireTick = -1;
	private int flightTicks = HollowPurpleLogic.FLIGHT_TICKS;
	private double prevCx, prevCy, prevCz;
	private boolean hasPrev;
	/** Teto de pulsos por alvo (HollowPurpleLogic.MAX_HITS_PER_TARGET): ids e contagem num pool fixo por Roxo. */
	private static final int HIT_SLOTS = 48;
	private final int[] hitIds = new int[HIT_SLOTS];
	private final byte[] hitCounts = new byte[HIT_SLOTS];
	private int hitUsed;
	/** Só no cliente: último tick em que o renderer disparou os efeitos por tick (tremor, partículas). */
	public int clientFxTick = -1;
	/** Só no cliente: o soco de tremor/FOV do disparo já saiu. */
	public boolean clientFiredFx;

	public HollowPurpleEntity(EntityType<? extends HollowPurpleEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** Começa a carga à frente do conjurador. {@code damage} = dano da técnica (cada pulso usa uma fração). */
	public static HollowPurpleEntity charge(ServerLevel level, ServerPlayer owner, float damage) {
		HollowPurpleEntity e = new HollowPurpleEntity(SorcererEntities.HOLLOW_PURPLE, level);
		e.owner = owner;
		e.damage = damage;
		Vec3 look = owner.getLookAngle();
		e.entityData.set(DIR, new Vector3f((float) look.x, (float) look.y, (float) look.z));
		e.followOwner();
		e.xo = e.getX();
		e.yo = e.getY();
		e.zo = e.getZ();
		owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HollowPurpleLogic.CHARGE_TICKS,
				HollowPurpleLogic.CHARGE_SLOW_AMP, false, false));
		level.addFreshEntity(e);
		Sfx.play(level, e.cx(), e.cy(), e.cz(), AssetCatalog.SND_LIMITLESS_PURPLE_CHARGE, 1.4f);
		return e;
	}

	/** Já em voo (gametests e comandos): centro em (x, y, z), direção unitária (dx, dy, dz). */
	public static HollowPurpleEntity fired(ServerLevel level, ServerPlayer owner, double x, double y, double z, float dx,
			float dy, float dz, float damage, int flightTicks) {
		HollowPurpleEntity e = new HollowPurpleEntity(SorcererEntities.HOLLOW_PURPLE, level);
		e.owner = owner;
		e.damage = damage;
		e.flightTicks = Math.max(1, Math.min(HollowPurpleLogic.FLIGHT_TICKS, flightTicks));
		e.setPos(x, y - HALF, z);
		e.entityData.set(DIR, new Vector3f(dx, dy, dz));
		e.entityData.set(PHASE, FLYING);
		e.fireTick = 0;
		level.addFreshEntity(e);
		return e;
	}

	public byte phase() {
		return this.entityData.get(PHASE);
	}

	public Vector3f dir() {
		return this.entityData.get(DIR);
	}

	/** Ticks de voo (com fração do quadro no cliente); negativo durante a carga. */
	public float flightAge(float partial) {
		return fireTick < 0 ? -1f : tickCount - fireTick + partial;
	}

	public int flightTicks() {
		return flightTicks;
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
		if (PHASE.equals(key) && level().isClientSide && phase() == FLYING && fireTick < 0) {
			fireTick = tickCount;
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
		if (fireTick < 0) {
			followOwner();
			if (tickCount >= HollowPurpleLogic.CHARGE_TICKS) {
				fire();
			}
			return;
		}
		int age = tickCount - fireTick - 1; // 0 no primeiro tick de voo
		if (age >= flightTicks) {
			discard();
			return;
		}
		Vector3f d = dir();
		double cx = cx() + d.x * HollowPurpleLogic.SPEED;
		double cy = cy() + d.y * HollowPurpleLogic.SPEED;
		double cz = cz() + d.z * HollowPurpleLogic.SPEED;
		setPos(cx, cy - HALF, cz);
		ServerLevel level = (ServerLevel) level();
		int r = Mth.ceil(HollowPurpleLogic.CARVE_RADIUS);
		if (!level.hasChunksAt(Mth.floor(cx) - r, Mth.floor(cy) - r, Mth.floor(cz) - r, Mth.floor(cx) + r, Mth.floor(cy) + r,
				Mth.floor(cz) + r)) {
			discard(); // chegou na borda do mundo carregado: não força carregar chunk
			return;
		}
		carvedTotal += carve(level, cx, cy, cz, prevCx, prevCy, prevCz, hasPrev, HollowPurpleLogic.CARVE_RADIUS);
		prevCx = cx;
		prevCy = cy;
		prevCz = cz;
		hasPrev = true;
		if (HollowPurpleLogic.pulseTick(age)) {
			hurtInside(level, cx, cy, cz);
		}
	}

	private void followOwner() {
		Vec3 look = owner.getLookAngle();
		double cx = owner.getX() + look.x * HollowPurpleLogic.CHARGE_DISTANCE;
		double cy = owner.getEyeY() + look.y * HollowPurpleLogic.CHARGE_DISTANCE;
		double cz = owner.getZ() + look.z * HollowPurpleLogic.CHARGE_DISTANCE;
		setPos(cx, cy - HALF, cz);
		Vector3f d = dir();
		// Só sincroniza a mira quando muda de verdade (evita um Vector3f novo por tick).
		if (d.x * look.x + d.y * look.y + d.z * look.z < 0.9995) {
			this.entityData.set(DIR, new Vector3f((float) look.x, (float) look.y, (float) look.z));
		}
	}

	private void fire() {
		Vec3 look = owner.getLookAngle();
		this.entityData.set(DIR, new Vector3f((float) look.x, (float) look.y, (float) look.z));
		this.entityData.set(PHASE, FLYING);
		fireTick = tickCount;
		Sfx.play(level(), cx(), cy(), cz(), AssetCatalog.SND_LIMITLESS_PURPLE_FIRE, 2.0f);
	}

	/**
	 * Apaga os blocos na casca frontal da esfera (dentro da atual, fora da anterior): setBlock(AIR, 2), sem drop e sem
	 * partícula vanilla, pulando ar, indestrutíveis, a Escola Jujutsu e tudo com /gamerule sorcerersBlockBreaking false. Um MutableBlockPos para tudo; para no teto por tick.
	 * @return blocos apagados
	 */
	public static int carve(ServerLevel level, double cx, double cy, double cz, double px, double py, double pz,
			boolean hasPrev, float radius) {
		if (!com.sorcerersandcurses.world.SorcererGameRules.blockBreaking(level)) {
			return 0;
		}
		int minX = Mth.floor(cx - radius), maxX = Mth.floor(cx + radius);
		int minY = Math.max(level.getMinBuildHeight(), Mth.floor(cy - radius));
		int maxY = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(cy + radius));
		int minZ = Mth.floor(cz - radius), maxZ = Mth.floor(cz + radius);
		double r2 = (double) radius * radius;
		// Escola Jujutsu (e Pista) protegida: lê o SavedData uma vez por chamada, a checagem por bloco é só aritmética.
		boolean guard = false;
		int instX = 0, instZ = 0;
		if (level == level.getServer().overworld()) {
			com.sorcerersandcurses.world.WorldSitesData sites = com.sorcerersandcurses.world.WorldSitesData.get(level);
			if (sites.instituteBuilt) {
				guard = true;
				instX = sites.instituteX;
				instZ = sites.instituteZ;
			}
		}
		int count = 0;
		for (int x = minX; x <= maxX; x++) {
			double dx = x + 0.5 - cx;
			double dx2 = dx * dx;
			if (dx2 > r2) {
				continue;
			}
			for (int y = minY; y <= maxY; y++) {
				double dy = y + 0.5 - cy;
				double dxy2 = dx2 + dy * dy;
				if (dxy2 > r2) {
					continue;
				}
				for (int z = minZ; z <= maxZ; z++) {
					if (!HollowPurpleLogic.carves(x, y, z, cx, cy, cz, px, py, pz, hasPrev, radius)
							|| guard && com.sorcerersandcurses.logic.SiteLayout.insideInstitute(x, z, instX, instZ)) {
						continue;
					}
					POS.set(x, y, z);
					BlockState state = level.getBlockState(POS);
					if (state.isAir() || state.getDestroySpeed(level, POS) < 0f) {
						continue;
					}
					level.setBlock(POS, AIR, 2);
					if (++count >= HollowPurpleLogic.MAX_CARVE_PER_TICK) {
						return count;
					}
				}
			}
		}
		return count;
	}

	private void hurtInside(ServerLevel level, double cx, double cy, double cz) {
		SorcererData d = SorcererAttachments.get(owner);
		List<LivingEntity> list = InnateTechniques.hostilesAround(TARGETS, owner, cx, cy, cz, HALF);
		float dmg = HollowPurpleLogic.pulseDamage(damage);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			if (takeHit(e.getId())) {
				hits += InnateTechniques.hurt(owner, d, e, dmg, true);
			}
		}
		TARGETS.clear();
		if (hits > 0) {
			int tech = Techniques.innateTech(Origins.LIMITLESS, 5);
			PlayerTechniques.grantMastery(owner, tech, Techniques.xpPerHit(tech));
		}
	}

	/** Conta um pulso no alvo; false se ele já levou o teto. Pool cheio: o alvo novo não tem teto (raro). */
	private boolean takeHit(int id) {
		for (int i = 0; i < hitUsed; i++) {
			if (hitIds[i] == id) {
				if (hitCounts[i] >= HollowPurpleLogic.MAX_HITS_PER_TARGET) {
					return false;
				}
				hitCounts[i]++;
				return true;
			}
		}
		if (hitUsed < HIT_SLOTS) {
			hitIds[hitUsed] = id;
			hitCounts[hitUsed] = 1;
			hitUsed++;
		}
		return true;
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
		return dist < 160.0 * 160.0;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}
}
