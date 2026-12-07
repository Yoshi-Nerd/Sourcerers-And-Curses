package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.function.Predicate;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Pulso: rajada curta de energia bruta. Entidade mínima: sem gravidade, sem física de bloco além do
 * teste de colisão do movimento, vida de {@link Techniques#PULSE_LIFETIME} ticks.
 * No cliente só desenha partículas (o renderer é vazio).
 */
public final class PulseEntity extends Projectile {
	private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.45f, 0.72f, 1f), 1.1f);

	/** Predicado criado uma vez por entidade: o teste de colisão não aloca lambda por tick. */
	private final Predicate<Entity> canHit = this::canHitEntity;
	private float damage;
	private int life;
	/** Vida em ticks (alcance); o Atirador vai mais longe. */
	private int maxLife = Techniques.PULSE_LIFETIME;

	public PulseEntity(EntityType<? extends PulseEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	public static PulseEntity shoot(ServerPlayer owner, float damage) {
		PulseEntity e = new PulseEntity(SorcererEntities.PULSE, owner.level());
		e.setOwner(owner);
		e.damage = damage;
		e.maxLife = OriginRules.pulseLifetime(SorcererAttachments.get(owner), Techniques.PULSE_LIFETIME);
		Vec3 look = owner.getLookAngle();
		e.setPos(owner.getX() + look.x * 0.6, owner.getEyeY() - 0.2 + look.y * 0.6, owner.getZ() + look.z * 0.6);
		e.setDeltaMovement(look.x * Techniques.PULSE_SPEED, look.y * Techniques.PULSE_SPEED, look.z * Techniques.PULSE_SPEED);
		owner.level().addFreshEntity(e);
		return e;
	}

	/** Para testes: dano definido direto. */
	public void setDamage(float damage) {
		this.damage = damage;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = getDeltaMovement();
		Level level = level();
		if (level.isClientSide) {
			// Rastro: duas partículas por tick ao longo do trecho percorrido.
			level.addParticle(TRAIL, getX(), getY() + 0.25, getZ(), 0, 0, 0);
			level.addParticle(TRAIL, getX() + v.x * 0.5, getY() + 0.25 + v.y * 0.5, getZ() + v.z * 0.5, 0, 0, 0);
		} else {
			HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, canHit);
			if (hit.getType() != HitResult.Type.MISS) {
				onHit(hit);
				if (isRemoved()) {
					return;
				}
			}
		}
		setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
		if (++life > maxLife && !level.isClientSide) {
			discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		Entity target = result.getEntity();
		Entity owner = getOwner();
		DamageSource source = damageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null);
		boolean hurt = target.hurt(source, damage);
		if (hurt && owner instanceof ServerPlayer player
				&& (target instanceof Enemy || (target instanceof net.minecraft.world.entity.player.Player op && player.canHarmPlayer(op)))) {
			boolean pvp = target instanceof ServerPlayer || target instanceof com.sorcerersandcurses.quest.SparringEntity;
			PlayerTechniques.grantMastery(player, Techniques.PULSE, Techniques.xpPerHit(Techniques.PULSE), pvp);
		}
		if (hurt && owner instanceof ServerPlayer player && target instanceof LivingEntity living) {
			OriginRules.onPulseHit(player, living, damage); // Caçador e Artilheiro
		}
		if (level() instanceof ServerLevel sl) {
			PlayerTechniques.fx(sl, FxPayload.PULSE_HIT, target.getX(), target.getY(0.6), target.getZ());
		}
		discard();
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		super.onHitBlock(result);
		if (level() instanceof ServerLevel sl) {
			Vec3 at = result.getLocation();
			PlayerTechniques.fx(sl, FxPayload.PULSE_HIT, at.x, at.y, at.z);
		}
		discard();
	}
}
