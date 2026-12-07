package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.audio.Sfx;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.CataclysmLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Meteoro (Chamas, habilidade 5) como entidade física: nasce {@link CataclysmLogic#METEOR_HEIGHT} blocos acima e
 * {@link CataclysmLogic#METEOR_BACK} atrás do ponto mirado e cai inclinado, acelerando, até o chão no tempo do antigo
 * aviso. No impacto explode em chamas (raio 6: dano, Calor e maestria como antes) e abre uma cratera (respeita
 * {@code sorcerersBlockBreaking} e a Escola). Fica parado no impacto enquanto o cliente desenha a bola de fogo.
 */
public final class MeteorEntity extends PhasedTechEntity {
	public static final byte FALLING = 0;
	public static final byte IMPACT = 1;
	/** Impactos desde o boot (gametests). */
	public static int impacts;

	private double sx, sy, sz, tx, ty, tz;

	public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
		super(type, level);
	}

	/** Começa a queda sobre {@code target} (o ponto mirado no chão); {@code power} é o dano da explosão. */
	public static MeteorEntity spawn(ServerLevel level, ServerPlayer owner, Vec3 target, float power) {
		MeteorEntity e = new MeteorEntity(SorcererEntities.METEOR, level);
		e.owner = owner;
		e.damage = power;
		double bx = target.x - owner.getX(), bz = target.z - owner.getZ();
		double bl = Math.sqrt(bx * bx + bz * bz);
		if (bl < 1e-3) {
			bx = 0;
			bz = 1;
			bl = 1;
		}
		e.tx = target.x;
		e.ty = target.y;
		e.tz = target.z;
		e.sx = target.x - bx / bl * CataclysmLogic.METEOR_BACK;
		e.sy = target.y + CataclysmLogic.METEOR_HEIGHT;
		e.sz = target.z - bz / bl * CataclysmLogic.METEOR_BACK;
		double dx = e.tx - e.sx, dy = e.ty - e.sy, dz = e.tz - e.sz;
		double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
		e.setDir((float) (dx / dl), (float) (dy / dl), (float) (dz / dl));
		e.placeAt(e.sx, e.sy, e.sz);
		level.addFreshEntity(e);
		Sfx.play(level, target.x, target.y, target.z, AssetCatalog.SND_JOGO_METEOR_FALL, 1.0f);
		return e;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (phase() == FALLING) {
			int age = tickCount;
			if (age >= CataclysmLogic.METEOR_FALL_TICKS) {
				explode(level);
				return;
			}
			float u = CataclysmLogic.meteorFall(age);
			setPos(sx + (tx - sx) * u, sy + (ty - sy) * u, sz + (tz - sz) * u);
		} else if (tickCount - phaseTick >= CataclysmLogic.METEOR_IMPACT_TICKS) {
			discard();
		}
	}

	private void explode(ServerLevel level) {
		setPos(tx, ty, tz);
		setPhase(IMPACT);
		impacts++;
		Sfx.play(level, tx, ty, tz, AssetCatalog.SND_JOGO_VOLCANO_ERUPT, 2.2f);
		InnateTechniques.onZoneEnd(level, owner, Zones.METEOR, tx, ty, tz, CataclysmLogic.METEOR_RADIUS, damage);
		HollowPurpleEntity.carve(level, tx, ty - 0.5, tz, 0, 0, 0, false, CataclysmLogic.METEOR_CRATER);
	}
}
