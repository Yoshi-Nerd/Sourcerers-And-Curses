package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.audio.Sfx;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.CataclysmLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Supernova (Sangue, habilidade 5) como entidade física: {@link CataclysmLogic#NOVA_ORBS} orbes de sangue comprimido
 * giram em volta do conjurador por {@link CataclysmLogic#NOVA_CHARGE_TICKS} e explodem juntos onde ele estiver: dano
 * em área e 3 de Sangramento no raio (o ×1,35 do sangue comprimido já vem no dano). Depois fica parada no ponto da
 * explosão enquanto o cliente desenha os estilhaços.
 */
public final class SupernovaEntity extends PhasedTechEntity {
	public static final byte CHARGING = 0;
	public static final byte BURST = 1;
	/** Explosões desde o boot (gametests). */
	public static int bursts;

	private float radius;

	public SupernovaEntity(EntityType<? extends SupernovaEntity> type, Level level) {
		super(type, level);
	}

	/** Começa a carga em volta de {@code owner}; explode com {@code damage} num raio de {@code radius}. */
	public static SupernovaEntity spawn(ServerLevel level, ServerPlayer owner, float damage, float radius) {
		SupernovaEntity e = new SupernovaEntity(SorcererEntities.SUPERNOVA, level);
		e.owner = owner;
		e.damage = damage;
		e.radius = radius;
		e.placeAt(owner.getX(), owner.getY(0.5), owner.getZ());
		level.addFreshEntity(e);
		Sfx.play(level, owner.getX(), owner.getY(0.5), owner.getZ(), AssetCatalog.SND_BLOOD_CONDENSE, 1.4f);
		return e;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (phase() == CHARGING) {
			setPos(owner.getX(), owner.getY(0.5), owner.getZ());
			if (tickCount >= CataclysmLogic.NOVA_CHARGE_TICKS) {
				setPhase(BURST);
				bursts++;
				Sfx.play(level, getX(), getY(), getZ(), AssetCatalog.SND_BLOOD_SPLASH, 2.0f);
				InnateTechniques.supernovaBurst(level, owner, getX(), getY(), getZ(), radius, damage);
			}
		} else if (tickCount - phaseTick >= CataclysmLogic.NOVA_BURST_TICKS) {
			discard();
		}
	}
}
