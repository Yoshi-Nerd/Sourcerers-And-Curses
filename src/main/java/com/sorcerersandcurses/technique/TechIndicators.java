package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.TechHitPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Avisa o cliente de que uma técnica fez efeito (num alvo ou no próprio jogador).
 *
 * A técnica em resolução fica num "contexto" estático (só a thread do servidor usa): os auxiliares
 * de dano e controle ({@code hurt}, {@code root}, {@code stun}...) chamam {@link #hit} sem precisar
 * saber qual técnica os chamou. Um anel de 16 entradas evita repetir o mesmo alvo e técnica no mesmo
 * tick (dano + atordoar = um aviso só). Sem alocação além do próprio pacote.
 */
public final class TechIndicators {
	private static final int RING = 16;
	private static final int[] RING_ENTITY = new int[RING];
	private static final int[] RING_TECH = new int[RING];
	private static final long[] RING_TICK = new long[RING];
	private static int ringNext;

	private static int tech = -1;
	private static ServerPlayer caster;

	private TechIndicators() {}

	/** Técnica em resolução agora (-1 = nenhuma). */
	public static int current() {
		return tech;
	}

	public static ServerPlayer currentCaster() {
		return caster;
	}

	/** Abre o contexto; guarde {@link #current()} e {@link #currentCaster()} antes para restaurar com {@link #pop}. */
	public static void push(ServerPlayer p, int t) {
		caster = p;
		tech = t;
	}

	public static void pop(ServerPlayer previousCaster, int previousTech) {
		caster = previousCaster;
		tech = previousTech;
	}

	/** A técnica do contexto atingiu {@code target}. */
	public static void hit(LivingEntity target) {
		if (tech >= 0 && caster != null) {
			hit(caster, target, tech);
		}
	}

	/** {@code t} atingiu {@code target}: avisa o dono (e o alvo, se for outro jogador). */
	public static void hit(ServerPlayer owner, LivingEntity target, int t) {
		if (owner == null || target == null || target == owner || !Techniques.valid(t)) {
			return;
		}
		long now = owner.serverLevel().getServer().getTickCount();
		int id = target.getId();
		for (int i = 0; i < RING; i++) {
			if (RING_ENTITY[i] == id && RING_TECH[i] == t && RING_TICK[i] == now) {
				return;
			}
		}
		RING_ENTITY[ringNext] = id;
		RING_TECH[ringNext] = t;
		RING_TICK[ringNext] = now;
		ringNext = (ringNext + 1) % RING;
		TechHitPayload payload = new TechHitPayload(id, (byte) t, (short) 0);
		send(owner, payload);
		if (target instanceof ServerPlayer sp) {
			send(sp, payload);
		}
	}

	/** {@code t} fez efeito no próprio jogador por {@code ticks} (0 = instantâneo). */
	public static void self(ServerPlayer p, int t, long ticks) {
		if (p == null || !Techniques.valid(t)) {
			return;
		}
		send(p, new TechHitPayload(p.getId(), (byte) t, (short) Math.max(0, Math.min(Short.MAX_VALUE, ticks))));
	}

	private static void send(ServerPlayer p, TechHitPayload payload) {
		if (ServerPlayNetworking.canSend(p, TechHitPayload.TYPE)) {
			ServerPlayNetworking.send(p, payload);
		}
	}

	public static void clear() {
		tech = -1;
		caster = null;
		for (int i = 0; i < RING; i++) {
			RING_ENTITY[i] = 0;
			RING_TICK[i] = -1;
		}
	}
}
