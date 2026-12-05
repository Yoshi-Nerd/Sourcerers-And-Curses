package com.sorcerersandcurses.technique;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Segundo impacto do Punho Divergente, que chega alguns ticks depois do punho.
 * Arrays de tamanho fixo alocados uma vez; o tick custa um teste quando não há nada pendente.
 */
public final class DelayedHits {
	private static final int CAPACITY = 64;
	private static final ServerPlayer[] ATTACKERS = new ServerPlayer[CAPACITY];
	private static final LivingEntity[] TARGETS = new LivingEntity[CAPACITY];
	private static final long[] DUE = new long[CAPACITY];
	private static final float[] DAMAGE = new float[CAPACITY];
	private static int count;

	private DelayedHits() {}

	public static void schedule(ServerPlayer attacker, LivingEntity target, long due, float damage) {
		if (count == CAPACITY) {
			// Lotado (improvável): resolve na hora em vez de crescer.
			PlayerTechniques.resolveDivergent(attacker, target, damage);
			return;
		}
		ATTACKERS[count] = attacker;
		TARGETS[count] = target;
		DUE[count] = due;
		DAMAGE[count] = damage;
		count++;
	}

	public static void tick(long now) {
		for (int i = 0; i < count; i++) {
			if (DUE[i] > now) {
				continue;
			}
			ServerPlayer attacker = ATTACKERS[i];
			LivingEntity target = TARGETS[i];
			float damage = DAMAGE[i];
			removeAt(i);
			i--;
			if (target.isAlive() && !attacker.isRemoved() && attacker.level() == target.level()) {
				PlayerTechniques.resolveDivergent(attacker, target, damage);
			}
		}
	}

	private static void removeAt(int i) {
		int last = --count;
		ATTACKERS[i] = ATTACKERS[last];
		TARGETS[i] = TARGETS[last];
		DUE[i] = DUE[last];
		DAMAGE[i] = DAMAGE[last];
		ATTACKERS[last] = null;
		TARGETS[last] = null;
	}

	public static int pending() {
		return count;
	}

	/** Servidor parando: solta as referências. */
	public static void clear() {
		for (int i = 0; i < count; i++) {
			ATTACKERS[i] = null;
			TARGETS[i] = null;
		}
		count = 0;
	}
}
