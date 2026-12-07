package com.sorcerersandcurses.technique;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** Base comum das técnicas físicas do Ilimitado (Azul, Vermelho e Vazio Roxo): dono e limpeza. */
public final class LimitlessOrbs {
	/** Entidade de técnica com dono (só no servidor; no cliente devolve null). */
	public interface Owned {
		ServerPlayer orbOwner();
	}

	private LimitlessOrbs() {}

	/** O dono saiu, morreu ou mudou de dimensão: a técnica acaba. */
	static boolean ownerGone(ServerPlayer owner, Entity orb) {
		return owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != orb.level();
	}

	/** Remove Azul, Vermelho e Vazio Roxo de um conjurador (gametests e limpeza). */
	public static void discardOwnedBy(ServerPlayer p) {
		AABB box = p.getBoundingBox().inflate(160.0);
		for (Entity e : p.serverLevel().getEntitiesOfClass(Entity.class, box,
				x -> x instanceof Owned o && o.orbOwner() == p)) {
			e.discard();
		}
	}

	/** Distância horizontal ao quadrado + checagem vertical, como InnateTechniques.hostilesAround. */
	static double distSqr(LivingEntity e, double x, double y, double z) {
		double dx = e.getX() - x, dy = e.getY(0.5) - y, dz = e.getZ() - z;
		return dx * dx + dy * dy + dz * dz;
	}
}
