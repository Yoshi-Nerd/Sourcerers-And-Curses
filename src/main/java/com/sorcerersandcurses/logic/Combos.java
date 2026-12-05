package com.sorcerersandcurses.logic;

/**
 * Combos: sequências de golpes leves (L) e fortes (F) que acertam. Cada golpe entra num buffer curto
 * (até {@link #MAX_LENGTH}, guardado em bits de um int); se o fim do buffer bater com um combo da tabela,
 * o golpe que fechou a sequência ganha o bônus e o buffer zera. Um intervalo maior que
 * {@link #TIMEOUT} ticks entre golpes também zera.
 *
 * Tabela estática; sem alocação.
 */
public final class Combos {
	public static final int LIGHT = 0;
	public static final int HEAVY = 1;
	public static final int MAX_LENGTH = 4;
	/** 1,5 s entre golpes para continuar a sequência. */
	public static final int TIMEOUT = 30;

	public static final int RUPTURE = 0; // L L F
	public static final int HAMMER = 1; // L F F
	public static final int FLOW = 2; // F L L
	public static final int RISING = 3; // L L L F
	public static final int COUNT = 4;

	/** Chaves de idioma; nunca reordene (o id vai no pacote). */
	public static final String[] KEYS = {"rupture", "hammer", "flow", "rising"};
	/** Sequência de cada combo, do primeiro ao último golpe. */
	private static final int[][] PATTERNS = {
			{LIGHT, LIGHT, HEAVY},
			{LIGHT, HEAVY, HEAVY},
			{HEAVY, LIGHT, LIGHT},
			{LIGHT, LIGHT, LIGHT, HEAVY}};
	/** Multiplicador de dano do golpe que fecha o combo. */
	private static final float[] MULTIPLIER = {1.3f, 1.4f, 1.2f, 1.5f};

	/** Efeitos extras: Martelo atordoa 1 s; Fluxo devolve 20 de estamina; Rajada lança o alvo para cima. */
	public static final int HAMMER_STUN_TICKS = 20;
	public static final int FLOW_STAMINA_REFUND = 2000;
	public static final double RISING_LAUNCH = 0.75;

	private Combos() {}

	public static float multiplier(int combo) {
		return combo >= 0 && combo < COUNT ? MULTIPLIER[combo] : 1f;
	}

	public static int length(int combo) {
		return PATTERNS[combo].length;
	}

	/** Golpe {@code i} (0 = primeiro) do combo. */
	public static int step(int combo, int i) {
		return PATTERNS[combo][i];
	}

	/** Tipo do golpe {@code i} (0 = mais antigo) no buffer. */
	public static int hitAt(int seq, int i) {
		return (seq >>> i) & 1;
	}

	/**
	 * Registra um golpe que acertou. Também conta a sequência de acertos (para a HUD).
	 * @return o id do combo fechado por este golpe, ou -1
	 */
	public static int registerHit(SorcererData d, int type, long now) {
		if (now - d.comboLastTick > TIMEOUT) {
			d.comboSeq = 0;
			d.comboLen = 0;
			d.comboHits = 0;
		}
		d.comboLastTick = now;
		d.comboHits++;
		if (d.comboLen == MAX_LENGTH) {
			// Descarta o golpe mais antigo.
			d.comboSeq >>>= 1;
			d.comboLen--;
		}
		d.comboSeq |= (type & 1) << d.comboLen;
		d.comboLen++;

		int best = -1;
		int bestLen = 0;
		for (int c = 0; c < COUNT; c++) {
			int[] p = PATTERNS[c];
			if (p.length > d.comboLen || p.length <= bestLen) {
				continue;
			}
			int offset = d.comboLen - p.length;
			boolean match = true;
			for (int i = 0; i < p.length; i++) {
				if (hitAt(d.comboSeq, offset + i) != p[i]) {
					match = false;
					break;
				}
			}
			if (match) {
				best = c;
				bestLen = p.length;
			}
		}
		if (best >= 0) {
			d.comboSeq = 0;
			d.comboLen = 0;
		}
		return best;
	}
}
