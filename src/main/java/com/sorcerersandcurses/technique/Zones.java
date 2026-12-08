package com.sorcerersandcurses.technique;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Zonas no chão criadas por técnicas inatas: círculo de chamas, armadilha de fios, nuvem e rastro de
 * cinzas, e as zonas que acompanham o dono (Ressonância Fúnebre, Tempestade de Cinzas).
 *
 * Nada é colocado no mundo: a zona é um centro, um raio e um prazo em arrays fixos. Cada zona age a
 * cada 10 ticks, deslocada pelo índice para não caírem todas no mesmo tick.
 */
public final class Zones {
	public static final byte FLAME = 0;
	public static final byte TRAP = 1;
	public static final byte ASH = 2;
	public static final byte DIRGE = 3;
	public static final byte ASH_STORM = 4;
	// Feedback v3
	// 5: reservado (era o Azul Máximo em zona; hoje é a BlueOrbEntity). Não reaproveitar o id.
	public static final byte STORM_EYE = 6;
	public static final byte THUNDERHEAD = 7;
	public static final byte FROST = 8;
	/** Queda da Montanha: só avisa nos pulsos; o dano cai quando a zona acaba. */
	public static final byte BOULDER = 9;
	public static final byte THORN = 10;
	public static final byte GROVE = 11;
	// Feedback v4: doenças
	public static final byte MIASMA = 12;
	public static final byte ACID = 13;
	public static final byte SWAMP = 14;
	/** Fase 6A Etapa 3: zonas de aviso que só agem no fim (Erupção, Meteoro, Raízes). */
	public static final byte ERUPTION = 15;
	public static final byte METEOR = 16;
	public static final byte SPROUT = 17;
	// 18: reservado (era o Roxo com aviso; hoje é a HollowPurpleEntity). Não reaproveitar o id.
	/** Fase 6A Etapa 5: Fuga (Santuário) cai depois do aviso; Estrepes (Construção) pulsam. */
	public static final byte FUGA = 19;
	public static final byte CALTROPS = 20;

	public static final int PERIOD = 10;
	private static final int CAPACITY = 128;
	private static final ServerLevel[] LEVEL = new ServerLevel[CAPACITY];
	private static final ServerPlayer[] OWNER = new ServerPlayer[CAPACITY];
	private static final byte[] KIND = new byte[CAPACITY];
	private static final double[] X = new double[CAPACITY];
	private static final double[] Y = new double[CAPACITY];
	private static final double[] Z = new double[CAPACITY];
	private static final float[] RADIUS = new float[CAPACITY];
	private static final float[] POWER = new float[CAPACITY];
	private static final long[] UNTIL = new long[CAPACITY];
	private static final boolean[] FOLLOW = new boolean[CAPACITY];
	private static int count;

	private Zones() {}

	public static int count() {
		return count;
	}

	/** Cria uma zona. Lotado: a mais antiga do mesmo dono e tipo é substituída. */
	public static void add(byte kind, ServerPlayer owner, double x, double y, double z, float radius, float power,
			long until, boolean follow) {
		int i = count < CAPACITY ? count++ : oldest(kind, owner);
		if (i < 0) {
			return;
		}
		LEVEL[i] = owner.serverLevel();
		OWNER[i] = owner;
		KIND[i] = kind;
		X[i] = x;
		Y[i] = y;
		Z[i] = z;
		RADIUS[i] = radius;
		POWER[i] = power;
		UNTIL[i] = until;
		FOLLOW[i] = follow;
	}

	/** Quantas zonas de um tipo o dono tem (limite de armadilhas). */
	public static int countOf(byte kind, ServerPlayer owner) {
		int n = 0;
		for (int i = 0; i < count; i++) {
			if (KIND[i] == kind && OWNER[i] == owner) {
				n++;
			}
		}
		return n;
	}

	/** Zona mais perto de acabar de um tipo e dono (para substituir), ou -1. */
	public static int oldest(byte kind, ServerPlayer owner) {
		int best = -1;
		for (int i = 0; i < count; i++) {
			if (KIND[i] == kind && OWNER[i] == owner && (best < 0 || UNTIL[i] < UNTIL[best])) {
				best = i;
			}
		}
		return best;
	}

	public static void removeAt(int i) {
		int last = --count;
		LEVEL[i] = LEVEL[last];
		OWNER[i] = OWNER[last];
		KIND[i] = KIND[last];
		X[i] = X[last];
		Y[i] = Y[last];
		Z[i] = Z[last];
		RADIUS[i] = RADIUS[last];
		POWER[i] = POWER[last];
		UNTIL[i] = UNTIL[last];
		FOLLOW[i] = FOLLOW[last];
		LEVEL[last] = null;
		OWNER[last] = null;
	}

	public static void tick(long now) {
		for (int i = 0; i < count; i++) {
			ServerPlayer owner = OWNER[i];
			if (owner.isRemoved() || !owner.isAlive() || owner.serverLevel() != LEVEL[i]) {
				removeAt(i--);
				continue;
			}
			if (now >= UNTIL[i]) {
				byte kind = KIND[i];
				ServerLevel level = LEVEL[i];
				double x = X[i], y = Y[i], z = Z[i];
				float radius = RADIUS[i], power = POWER[i];
				removeAt(i--);
				if (kind == BOULDER || kind >= ERUPTION) {
					InnateTechniques.onZoneEnd(level, owner, kind, x, y, z, radius, power);
				}
				continue;
			}
			if ((now + i) % PERIOD != 0) {
				continue;
			}
			if (FOLLOW[i]) {
				X[i] = owner.getX();
				Y[i] = owner.getY();
				Z[i] = owner.getZ();
			}
			// A zona pode se consumir (armadilha disparada).
			if (InnateTechniques.onZonePulse(LEVEL[i], owner, KIND[i], X[i], Y[i], Z[i], RADIUS[i], POWER[i])) {
				removeAt(i--);
			}
		}
	}

	public static void clearOwner(ServerPlayer owner) {
		for (int i = 0; i < count; i++) {
			if (OWNER[i] == owner) {
				removeAt(i--);
			}
		}
	}

	public static void clear() {
		for (int i = 0; i < count; i++) {
			LEVEL[i] = null;
			OWNER[i] = null;
		}
		count = 0;
	}
}
