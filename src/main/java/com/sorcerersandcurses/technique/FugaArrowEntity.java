package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.audio.Sfx;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.CataclysmLogic;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Fuga (Santuário, habilidade 5) como entidade física: o arco de chamas se forma na mão por
 * {@link CataclysmLogic#FUGA_CHARGE_TICKS} (o antigo aviso), depois a flecha voa reto até o ponto mirado com colisão
 * amostrada (bloco ou alvo explodem antes) e explode em chamas num raio de 5,5 (dano e fogo como antes). Não quebra
 * blocos. Lista de alvos e MutableBlockPos reaproveitados.
 */
public final class FugaArrowEntity extends PhasedTechEntity {
	public static final byte CHARGING = 0;
	public static final byte FLYING = 1;
	public static final byte IMPACT = 2;
	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();
	private static final List<LivingEntity> TARGETS = new ArrayList<>();
	/** Explosões desde o boot (gametests). */
	public static int impacts;

	private double tx, ty, tz;
	private float targetDist;
	private float travelled;

	public FugaArrowEntity(EntityType<? extends FugaArrowEntity> type, Level level) {
		super(type, level);
	}

	/** Começa a carga na mão; dispara depois em direção a {@code target}. */
	public static FugaArrowEntity charge(ServerLevel level, ServerPlayer owner, Vec3 target, float power) {
		FugaArrowEntity e = new FugaArrowEntity(SorcererEntities.FUGA_ARROW, level);
		e.owner = owner;
		e.damage = power;
		e.tx = target.x;
		e.ty = target.y + 0.5;
		e.tz = target.z;
		e.followHand();
		e.placeAt(e.getX(), e.getY(), e.getZ());
		level.addFreshEntity(e);
		Sfx.play(level, e.getX(), e.getY(), e.getZ(), AssetCatalog.SND_SHRINE_FUGA_IGNITE, 1.0f);
		return e;
	}

	/** Já em voo (gametests): de (x, y, z) até {@code target}. */
	public static FugaArrowEntity fired(ServerLevel level, ServerPlayer owner, double x, double y, double z, Vec3 target, float power) {
		FugaArrowEntity e = new FugaArrowEntity(SorcererEntities.FUGA_ARROW, level);
		e.owner = owner;
		e.damage = power;
		e.tx = target.x;
		e.ty = target.y;
		e.tz = target.z;
		e.placeAt(x, y, z);
		e.aim();
		e.setPhase(FLYING);
		level.addFreshEntity(e);
		return e;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		switch (phase()) {
			case CHARGING -> {
				followHand();
				if (tickCount >= CataclysmLogic.FUGA_CHARGE_TICKS) {
					aim();
					setPhase(FLYING);
					Sfx.play(level, getX(), getY(), getZ(), AssetCatalog.SND_SHRINE_FUGA_IGNITE, 1.6f);
				}
			}
			case FLYING -> fly(level, tickCount - phaseTick - 1);
			default -> {
				if (tickCount - phaseTick >= CataclysmLogic.FUGA_IMPACT_TICKS) {
					discard();
				}
			}
		}
	}

	private void followHand() {
		Vec3 look = owner.getLookAngle();
		double hl = Math.sqrt(look.x * look.x + look.z * look.z);
		double rx = hl < 1e-4 ? 0 : -look.z / hl, rz = hl < 1e-4 ? 0 : look.x / hl;
		setPos(owner.getX() + look.x * 1.0 - rx * 0.3, owner.getEyeY() + look.y * 1.0 - 0.25, owner.getZ() + look.z * 1.0 - rz * 0.3);
		setDir((float) look.x, (float) look.y, (float) look.z);
	}

	/** Direção e distância até o alvo a partir da posição atual. */
	private void aim() {
		double dx = tx - getX(), dy = ty - getY(), dz = tz - getZ();
		double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (dl < 1e-3) {
			dx = 0;
			dy = 0;
			dz = 1;
			dl = 1;
		}
		setDir((float) (dx / dl), (float) (dy / dl), (float) (dz / dl));
		targetDist = (float) dl;
		travelled = 0f;
	}

	/** Avança em passos de {@link CataclysmLogic#FUGA_STEP}; explode no primeiro bloco, alvo ou no ponto mirado. */
	private void fly(ServerLevel level, int age) {
		Vector3f d = dir();
		double sx = getX(), sy = getY(), sz = getZ();
		float len = Math.min(CataclysmLogic.FUGA_SPEED, Math.max(0f, targetDist - travelled));
		double mx = sx + d.x * len * 0.5, my = sy + d.y * len * 0.5, mz = sz + d.z * len * 0.5;
		List<LivingEntity> near = InnateTechniques.around(TARGETS, level, mx, my, mz, len * 0.5 + 2.0);
		int steps = Math.max(1, Mth.ceil(len / CataclysmLogic.FUGA_STEP));
		double px = sx, py = sy, pz = sz;
		for (int s = 1; s <= steps; s++) {
			double t = Math.min(len, s * CataclysmLogic.FUGA_STEP);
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
		travelled += len;
		setPos(px, py, pz);
		if (CataclysmLogic.fugaArrived(travelled, targetDist, age)) {
			explode(level, px, py, pz);
		}
	}

	private static boolean touches(LivingEntity e, double x, double y, double z) {
		AABB b = e.getBoundingBox();
		double r = CataclysmLogic.FUGA_HIT_RADIUS;
		return x >= b.minX - r && x <= b.maxX + r && y >= b.minY - r && y <= b.maxY + r && z >= b.minZ - r && z <= b.maxZ + r;
	}

	private void explode(ServerLevel level, double x, double y, double z) {
		setPos(x, y, z);
		setPhase(IMPACT);
		impacts++;
		Sfx.play(level, x, y, z, AssetCatalog.SND_SHRINE_FUGA_EXPLOSION, 2.0f);
		// onZoneEnd mira em y + 0,5: compensa para o centro da explosão ficar no ponto do impacto.
		InnateTechniques.onZoneEnd(level, owner, Zones.FUGA, x, y - 0.5, z, CataclysmLogic.FUGA_RADIUS, damage);
	}
}
