package com.sorcerersandcurses.logic;

/**
 * Taxa de spawn de hostis (Fase Final, item 13). Lógica pura: o teto de MONSTER sobe ×1,4 (mixin em
 * MobCategory) e um passe leve a cada 200 ticks por jogador, no Overworld e fora da Escola, põe um
 * hostil a mais quando há poucos por perto. Números em docs/BALANCEAMENTO.md.
 */
public final class SpawnBoost {
	/** Multiplicador do teto de criaturas hostis por chunk (vanilla 70 → 98). */
	public static final float MONSTER_CAP_MULT = 1.4f;
	/** Intervalo do passe extra, por jogador (deslocado pelo id). */
	public static final int PASS_INTERVAL = 200;
	/** Raio da contagem de hostis em volta do jogador. */
	public static final double COUNT_RADIUS = 40.0;
	/** Abaixo disto o passe tenta pôr um hostil. */
	public static final int FEW_HOSTILES = 5;
	/** Distância horizontal do ponto de spawn ao jogador. */
	public static final int MIN_DIST = 24;
	public static final int MAX_DIST = 40;
	/** Tentativas de ponto por passe. */
	public static final int ATTEMPTS = 4;
	/** Chance (%) do hostil do passe ser um Espírito Amaldiçoado do mod; senão, um hostil do bioma. */
	public static final int CURSE_CHANCE = 50;

	private SpawnBoost() {}

	public static int monsterCap(int vanilla) {
		return Math.round(vanilla * MONSTER_CAP_MULT);
	}

	/** Este tick é o do passe extra deste jogador? */
	public static boolean passTick(long now, int playerId) {
		return (now + playerId) % PASS_INTERVAL == 0;
	}

	/** Poucos hostis por perto: o passe tenta pôr mais um. */
	public static boolean wantsSpawn(int nearbyHostiles) {
		return nearbyHostiles < FEW_HOSTILES;
	}

	/** Distância do ponto a partir de um sorteio 0..1. */
	public static int distance(float roll01) {
		float r = Math.max(0f, Math.min(1f, roll01));
		return MIN_DIST + Math.round(r * (MAX_DIST - MIN_DIST));
	}

	public static boolean rollCurse(int r0_99) {
		return r0_99 < CURSE_CHANCE;
	}
}
