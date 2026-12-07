package com.sorcerersandcurses.technique;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Marcas que as técnicas inatas deixam nos alvos: fio (ligação), vela, semente de ferro, eco e a marca
 * do Caçador. Arrays de tamanho fixo alocados uma vez, sem coleção nem objeto por marca.
 *
 * O passo ({@link #tick}) roda a cada 5 ticks e só olha as marcas com horário (sementes, ecos, velas
 * vencidas); quando não há marcas, custa um teste.
 */
public final class Marks {
	public static final byte LINK = 0;
	public static final byte CANDLE = 1;
	public static final byte SEED = 2;
	public static final byte ECHO = 3;
	public static final byte HUNT = 4;
	/** Trovão Carmesim: Para-raio (o raio cai quando a marca chega na hora). */
	public static final byte ROD = 5;
	/** Forma Mutável: Toque Deformante (dano por segundo; cada pulso renova a marca com um acúmulo a menos). */
	public static final byte DEFORM = 6;
	/** Miasma Venenoso: acúmulos de toxina (até 5), detonados pelo Estouro de Veneno. */
	public static final byte TOXIN = 7;
	/** Febre Contagiosa: dano por segundo (cada pulso renova a marca com um acúmulo a menos). */
	public static final byte FEVER = 8;

	private static final int CAPACITY = 512;
	private static final LivingEntity[] TARGET = new LivingEntity[CAPACITY];
	private static final ServerPlayer[] OWNER = new ServerPlayer[CAPACITY];
	private static final byte[] KIND = new byte[CAPACITY];
	/** Fim da marca (tick). */
	private static final long[] UNTIL = new long[CAPACITY];
	/** Quando a marca age sozinha (semente cresce, eco ressoa); Long.MAX_VALUE = só expira. */
	private static final long[] DUE = new long[CAPACITY];
	private static final int[] STACKS = new int[CAPACITY];
	/** Dano guardado na marca (vela, semente, eco). */
	private static final float[] POWER = new float[CAPACITY];
	private static int count;

	private Marks() {}

	public static int count() {
		return count;
	}

	/** Índice da marca de um dono num alvo, ou -1. */
	public static int find(byte kind, LivingEntity target, ServerPlayer owner) {
		for (int i = 0; i < count; i++) {
			if (KIND[i] == kind && TARGET[i] == target && (owner == null || OWNER[i] == owner)) {
				return i;
			}
		}
		return -1;
	}

	public static boolean has(byte kind, LivingEntity target, ServerPlayer owner) {
		return find(kind, target, owner) >= 0;
	}

	/**
	 * Põe ou renova uma marca. Se já existe, soma acúmulos até {@code maxStacks} e renova a duração.
	 * @return o índice da marca, ou -1 se não coube
	 */
	public static int add(byte kind, LivingEntity target, ServerPlayer owner, long until, long due, int stacks,
			int maxStacks, float power) {
		int i = find(kind, target, owner);
		if (i >= 0) {
			STACKS[i] = Math.min(maxStacks, STACKS[i] + stacks);
			UNTIL[i] = Math.max(UNTIL[i], until);
			if (due != Long.MAX_VALUE) {
				DUE[i] = due;
			}
			POWER[i] = Math.max(POWER[i], power);
			return i;
		}
		if (count == CAPACITY) {
			return -1;
		}
		i = count++;
		TARGET[i] = target;
		OWNER[i] = owner;
		KIND[i] = kind;
		UNTIL[i] = until;
		DUE[i] = due;
		STACKS[i] = Math.min(maxStacks, stacks);
		POWER[i] = power;
		return i;
	}

	public static LivingEntity target(int i) {
		return TARGET[i];
	}

	public static ServerPlayer owner(int i) {
		return OWNER[i];
	}

	public static byte kind(int i) {
		return KIND[i];
	}

	public static int stacks(int i) {
		return STACKS[i];
	}

	public static float power(int i) {
		return POWER[i];
	}

	public static void setStacks(int i, int stacks) {
		STACKS[i] = stacks;
	}

	/** Quantas marcas de um tipo o dono tem. */
	public static int countOf(byte kind, ServerPlayer owner) {
		int n = 0;
		for (int i = 0; i < count; i++) {
			if (KIND[i] == kind && OWNER[i] == owner) {
				n++;
			}
		}
		return n;
	}

	public static void removeAt(int i) {
		int last = --count;
		TARGET[i] = TARGET[last];
		OWNER[i] = OWNER[last];
		KIND[i] = KIND[last];
		UNTIL[i] = UNTIL[last];
		DUE[i] = DUE[last];
		STACKS[i] = STACKS[last];
		POWER[i] = POWER[last];
		TARGET[last] = null;
		OWNER[last] = null;
	}

	/**
	 * Passo a cada 5 ticks: marcas vencidas, alvos mortos e donos que saíram somem; sementes e ecos
	 * chegam na hora. Velas que vencem explodem com metade da força.
	 */
	public static void tick(long now) {
		for (int i = 0; i < count; i++) {
			LivingEntity target = TARGET[i];
			ServerPlayer owner = OWNER[i];
			if (!target.isAlive() || owner.isRemoved() || owner.level() != target.level()) {
				removeAt(i--);
				continue;
			}
			byte kind = KIND[i];
			// Calor (Chamas da Calamidade) apaga na água ou na chuva: contra-jogo.
			if (kind == FEVER && target.isInWaterOrRain()) {
				removeAt(i--);
				continue;
			}
			if (now >= DUE[i]) {
				int stacks = STACKS[i];
				float power = POWER[i];
				removeAt(i--);
				InnateTechniques.onMarkDue(owner, target, kind, stacks, power, false);
				continue;
			}
			if (now >= UNTIL[i]) {
				int stacks = STACKS[i];
				float power = POWER[i];
				removeAt(i--);
				if (kind == CANDLE) {
					InnateTechniques.onMarkDue(owner, target, kind, stacks, power * 0.5f, false);
				}
			}
		}
	}

	/** Purificação (Técnica Reversa): tira Eco, Azul, Calor, Semente e Sangramento do alvo, de qualquer dono. */
	public static boolean cleanse(LivingEntity target) {
		boolean removed = false;
		for (int i = 0; i < count; i++) {
			byte k = KIND[i];
			if (TARGET[i] == target && (k == ECHO || k == LINK || k == FEVER || k == SEED || k == TOXIN || k == CANDLE || k == ROD)) {
				removeAt(i--);
				removed = true;
			}
		}
		return removed;
	}

	/** Remove todas as marcas de um tipo de um dono (ex.: Pira detona todas as velas). */
	public static void clearOwner(ServerPlayer owner) {
		for (int i = 0; i < count; i++) {
			if (OWNER[i] == owner) {
				removeAt(i--);
			}
		}
	}

	public static void clear() {
		for (int i = 0; i < count; i++) {
			TARGET[i] = null;
			OWNER[i] = null;
		}
		count = 0;
	}
}
