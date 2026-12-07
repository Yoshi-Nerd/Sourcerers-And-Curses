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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Azul como entidade física (Ilimitado, habilidade 0): surge no ponto da mira e dura
 * {@link LimitlessOrbLogic#BLUE_TICKS}. Todo tick puxa os hostis num raio de 10 para o centro, com força crescente
 * perto do núcleo; a cada {@link LimitlessOrbLogic#CRUSH_INTERVAL} ticks esmaga (e marca para o Vermelho) quem está no
 * núcleo; nos últimos ticks implode. O visual é todo do cliente.
 *
 * Azul Máximo (habilidade 4) é a mesma entidade com {@link #isMax()}: raio 14, núcleo 4,5, esmaga a cada 10 ticks com o
 * dano do pulso e a implosão final abre uma cratera. A posição é a base da hitbox (1,5); o centro fica {@link #HALF}
 * acima. Lista de alvos reaproveitada.
 */
public final class BlueOrbEntity extends Entity implements LimitlessOrbs.Owned {
	public static final float SIZE = 1.5f;
	private static final double HALF = SIZE * 0.5;
	private static final List<LivingEntity> TARGETS = new ArrayList<>();
	private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> MAX = net.minecraft.network.syncher.SynchedEntityData
			.defineId(BlueOrbEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
	/** Implosões feitas desde o boot (gametests). */
	public static int implosions;

	private ServerPlayer owner;
	private float damage;
	/** Só no cliente: último tick dos efeitos por tick do renderer. */
	public int clientFxTick = -1;

	public BlueOrbEntity(EntityType<? extends BlueOrbEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/**
	 * Cria o Azul com centro em {@code at} e já roda o primeiro tick (puxão + esmagamento), para o golpe sair no tick
	 * da conjuração. @return acertos do primeiro tick
	 */
	public static int spawn(ServerLevel level, ServerPlayer owner, Vec3 at, float damage) {
		return spawn(level, owner, at, damage, false);
	}

	/** Azul comum ou Máximo ({@code max}: {@code damage} é o dano de cada pulso). */
	public static int spawn(ServerLevel level, ServerPlayer owner, Vec3 at, float damage, boolean max) {
		BlueOrbEntity e = new BlueOrbEntity(SorcererEntities.BLUE_ORB, level);
		e.owner = owner;
		e.damage = damage;
		e.entityData.set(MAX, max);
		e.setPos(at.x, at.y - HALF, at.z);
		e.xo = e.getX();
		e.yo = e.getY();
		e.zo = e.getZ();
		level.addFreshEntity(e);
		Sfx.play(level, at.x, at.y, at.z, AssetCatalog.SND_LIMITLESS_BLUE_CHARGE, max ? 2.0f : 1.2f);
		return e.act(level, 0);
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
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		builder.define(MAX, false);
	}

	/** Azul Máximo? (sincronizado: o cliente escala o visual) */
	public boolean isMax() {
		return this.entityData.get(MAX);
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
		// tickCount já subiu: o tick 0 rodou no spawn.
		int age = tickCount;
		if (age >= LimitlessOrbLogic.blueTicks(isMax())) {
			discard();
			return;
		}
		act((ServerLevel) level(), age);
	}

	/** Um tick do Azul: puxa todos no raio; esmaga no núcleo ou implode. @return acertos */
	private int act(ServerLevel level, int age) {
		double cx = cx(), cy = cy(), cz = cz();
		boolean max = isMax();
		boolean implode = LimitlessOrbLogic.implodeTick(age, max);
		List<LivingEntity> list = InnateTechniques.hostilesAround(TARGETS, owner, cx, cy, cz, LimitlessOrbLogic.blueRadius(max));
		SorcererData d = SorcererAttachments.get(owner);
		long now = level.getServer().getTickCount();
		int tech = Techniques.innateTech(Origins.LIMITLESS, max ? 4 : 0);
		double core = LimitlessOrbLogic.blueCore(max), core2 = core * core;
		double implodeR = LimitlessOrbLogic.implodeRadius(max), implode2 = implodeR * implodeR;
		boolean crush = LimitlessOrbLogic.crushTick(age, max);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			double dx = cx - e.getX(), dy = cy - e.getY(0.5), dz = cz - e.getZ();
			double dist2 = dx * dx + dy * dy + dz * dz;
			float dist = (float) Math.sqrt(dist2);
			if (implode && dist2 <= implode2) {
				hits += InnateTechniques.hurt(owner, d, e, damage * LimitlessOrbLogic.implodeMult(max), true);
				pull(e, dx, dy, dz, dist, Math.min(LimitlessOrbLogic.IMPLODE_PULL, dist * 0.6f), 0f);
				continue;
			}
			if (crush && dist2 <= core2) {
				hits += InnateTechniques.hurt(owner, d, e, damage * LimitlessOrbLogic.crushMult(max), true);
				if (e.isAlive()) {
					InnateTechniques.markLink(owner, e, now, tech);
				}
			}
			pull(e, dx, dy, dz, dist, LimitlessOrbLogic.pullStrength(dist, max), LimitlessOrbLogic.BLUE_DRAG);
		}
		TARGETS.clear();
		if (implode) {
			implosions++;
			Sfx.play(level, cx, cy, cz, AssetCatalog.SND_LIMITLESS_BLUE_CHARGE, max ? 2.4f : 1.6f);
			if (max) {
				HollowPurpleEntity.carve(level, cx, cy, cz, 0, 0, 0, false, LimitlessOrbLogic.MAX_CRATER_RADIUS);
			}
		}
		if (hits > 0 && age > 0) {
			// O tick 0 devolve os acertos para a conjuração, que já dá a maestria.
			PlayerTechniques.grantMastery(owner, tech, Techniques.xpPerHit(tech));
		}
		return hits;
	}

	/** Velocidade nova = antiga × drag + direção ao centro × força (sem alocar Vec3). */
	private static void pull(LivingEntity e, double dx, double dy, double dz, float dist, float strength, float drag) {
		if (strength <= 0f || dist < 1e-3f || !e.isAlive()) {
			return;
		}
		double k = strength / dist;
		Vec3 v = e.getDeltaMovement();
		e.setDeltaMovement(v.x * drag + dx * k, v.y * drag + dy * k, v.z * drag + dz * k);
		e.hurtMarked = true;
		e.resetFallDistance();
	}

	@Override
	public ServerPlayer orbOwner() {
		return owner;
	}

	/** Idade com fração do quadro (cliente). */
	public float age(float partial) {
		return Mth.clamp(tickCount + partial, 0f, LimitlessOrbLogic.blueTicks(isMax()));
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
