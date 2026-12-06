package com.sorcerersandcurses.logic;

/**
 * Fórmulas de dano das técnicas, usadas pelo servidor (dano real) e pelo cliente ("Dano médio" na aba
 * Técnicas). Uma fonte só para os dois nunca divergirem. Lógica pura, sem alocação.
 *
 * Escalas:
 * <ul>
 *   <li>mágica (técnicas inatas): 1 + CTL × 0,045 + RSV × 0,008</li>
 *   <li>física (Sementes de Ferro): 1 + FOR × 0,015 + CTL × 0,006</li>
 *   <li>Pulso: 5 + 0,3 × CTL + 0,05 × RSV</li>
 *   <li>Punho Divergente: segundo impacto = 80% do dano de ataque × (1 + CTL × 0,015)</li>
 * </ul>
 * Os valores efetivos já trazem raça, clã e reforço (recomputeDerived).
 */
public final class TechniqueDamage {
	public static final float MAGIC_PER_CTL = 0.045f;
	public static final float MAGIC_PER_RSV = 0.008f;
	public static final float PHYS_PER_FOR = 0.015f;
	public static final float PHYS_PER_CTL = 0.006f;
	public static final float PULSE_BASE = 5f;
	public static final float PULSE_PER_CTL = 0.3f;
	public static final float PULSE_PER_RSV = 0.05f;
	public static final float FIST_PER_CTL = 0.015f;
	/** Custo de EA cresce com a escala de dano e com Controle: 1 + (escala − 1) × 0,85 + CTL × 0,02, teto ×3,5. */
	public static final float COST_PER_SCALE = 0.85f;
	public static final float COST_PER_CTL = 0.02f;
	public static final float COST_SCALE_CAP = 3.5f;

	/** Sem dano direto (efeito em si mesmo, invocação...). */
	public static final byte NONE = 0;
	/** Golpe único em alvo ou área. */
	public static final byte HIT = 1;
	/** Zona que pulsa a cada {@link #ZONE_PERIOD} ticks (dano por pulso). */
	public static final byte ZONE = 2;
	public static final int ZONE_PERIOD = 10;

	public static final byte MAGIC = 0;
	public static final byte PHYSICAL = 1;

	/** Dano base por técnica (antes da escala), na ordem de Techniques.KEYS. Espelha InnateTechniques. */
	private static final float[] BASE = {
			0f, 0f, 0f, 0f, // fundamentos: fórmulas próprias
			3f, 2f, 4f, 0f, 6f, // Fios: Prisão, Armadilha, Puxão, Teia Compartilhada, Casulo
			1.5f, 1.5f, 5f, 5f, 6f, // Chama: Vela (+5 na explosão), Círculo (pulso), Sopro, Procissão (vela), Pira
			2f, 3f, 0f, 0f, 8f, // Ferro: Semente (por soco), Florescer (2 × 1,5), Punho, Espinhos, Floresta
			4f, 5f, 0.6f, 5f, 14f, // Sino: Badalada, Eco, Réquiem (pulso), Dobre, Sino do Juízo
			0f, 0f, 0f, 7f, 0f, // Espelho: Reflexo, Clone, Contra, Estilhaçar (por clone), Galeria
			0.5f, 0.5f, 5f, 4f, 1.5f, // Cinzas: Passo (rastro), Nuvem (pulso), Investida, Maré, Tempestade (pulso)
			3f, 2f, 5f, 1f, 1.5f, // Vento: Rajada, Corrente Ascendente, Lâmina, Vórtice (pulso), Olho (pulso)
			4f, 4f, 3f, 9f, 5f, // Trovão: Faísca, Arco (1º alvo), Passo Relâmpago, Para-raio, Cabeça de Trovão (raio por pulso)
			4f, 0f, 0.5f, 6f, 10f, // Geada: Estilhaço, Armadura, Chão Congelado (pulso), Estilhaçar, Era Glacial
			5f, 3f, 0f, 5f, 16f, // Pedra: Pilar, Tremor, Pele de Pedra, Fissura, Queda da Montanha
			4f, 1f, 0f, 4f, 1.5f, // Raízes: Seiva, Campo de Espinhos (pulso), Casulo, Estrangular, Árvore (pulso)
			0f, 2f, 0f, 0f, 8f, // Forma Mutável: Braço-Lâmina, Toque (+ 4 × 1,5), Cópia, Corpo Absorvente, Explosão de Almas
			0f, 3f, 2f, 0f, 6f, // Troca: Troca, Pedra, Troca Cruzada, Engodo, Roda
			3f, 0.5f, 1f, 3f, 1.5f, // Miasma: Cuspe, Nuvem (pulso), Sangue Ácido (pulso), Estouro (por acúmulo), Pântano (pulso)
			2f, 2f, 2f, 4f, 6f, // Febre: Toque Febril (+ 5 × 1), Contágio, Delírio, Podridão, Epidemia
			0f, 0f, 0f, // Topo: Barreira Simples, Técnica Reversa, Expansão de Domínio
			5f, 6f, 4f, 0f, 3f, 7f, 0f, // Ativas das Árvores: Slam, Rush, Siphon, Step, Barrage, Counter, SenseWave
	};
	private static final byte[] MODE = {
			HIT, HIT, NONE, HIT,
			HIT, HIT, HIT, NONE, HIT,
			HIT, ZONE, HIT, HIT, HIT,
			HIT, HIT, NONE, NONE, HIT,
			HIT, HIT, ZONE, HIT, HIT,
			NONE, NONE, NONE, HIT, NONE,
			ZONE, ZONE, HIT, HIT, ZONE,
			HIT, HIT, HIT, ZONE, ZONE,
			HIT, HIT, HIT, HIT, ZONE,
			HIT, NONE, ZONE, HIT, HIT,
			HIT, HIT, NONE, HIT, HIT,
			HIT, ZONE, NONE, HIT, ZONE,
			NONE, HIT, NONE, NONE, HIT,
			NONE, HIT, HIT, NONE, HIT,
			HIT, ZONE, ZONE, HIT, ZONE,
			HIT, HIT, HIT, HIT, HIT,
			NONE, NONE, NONE,
			HIT, HIT, HIT, NONE, HIT, HIT, NONE,
	};
	/** Técnicas cujo dano é em área (o bônus de área do Hibana e da árvore vale). */
	private static final boolean[] AREA = {
			false, false, false, false,
			false, true, false, false, true,
			false, true, true, false, true,
			false, false, false, false, true,
			true, true, true, true, true,
			false, false, false, true, false,
			true, true, false, true, true,
			true, true, true, true, true,
			false, false, true, false, false,
			false, false, true, true, true,
			true, true, false, true, true,
			false, true, false, false, true,
			false, false, false, false, true,
			false, false, false, false, false,
			false, true, true, true, true,
			false, true, true, false, true,
			true, false, true,
			true, true, false, false, false, false, true,
	};
	/** Dano extra que chega depois (explosão da vela/semente), somado ao médio. */
	private static final float[] FOLLOW_UP = new float[Techniques.COUNT];

	static {
		if (BASE.length != Techniques.COUNT || MODE.length != Techniques.COUNT || AREA.length != Techniques.COUNT) {
			throw new IllegalStateException("Tabela de dano fora do tamanho de Techniques");
		}
		FOLLOW_UP[9] = 5f; // Vela Votiva: explosão
		FOLLOW_UP[Techniques.byKey("deforming_touch")] = 6f; // Toque Deformante: 4 pulsos de 1,5
		FOLLOW_UP[Techniques.byKey("fever_touch")] = 5f; // Toque Febril: 5 pulsos de 1
	}

	private TechniqueDamage() {}

	public static float base(int tech) {
		return Techniques.valid(tech) ? BASE[tech] : 0f;
	}

	public static byte mode(int tech) {
		return Techniques.valid(tech) ? MODE[tech] : NONE;
	}

	public static boolean area(int tech) {
		return Techniques.valid(tech) && AREA[tech];
	}

	/** Escala usada pela técnica: Sementes de Ferro, Pedra Ancestral e Forma Mutável são físicas, o resto mágica. */
	public static byte scaling(int tech) {
		int f = Techniques.family(tech);
		return f == Origins.IRON_SEEDS || f == Origins.ANCIENT_STONE || f == Origins.MUTABLE_FORM ? PHYSICAL : MAGIC;
	}

	public static float magic(SorcererData d) {
		return 1f + d.effective[Attr.CTL] * MAGIC_PER_CTL + d.effective[Attr.RSV] * MAGIC_PER_RSV;
	}

	public static float physical(SorcererData d) {
		return 1f + d.effective[Attr.FOR] * PHYS_PER_FOR + d.effective[Attr.CTL] * PHYS_PER_CTL;
	}

	public static float pulse(SorcererData d, float potency) {
		return (PULSE_BASE + d.effective[Attr.CTL] * PULSE_PER_CTL + d.effective[Attr.RSV] * PULSE_PER_RSV) * potency;
	}

	/** Multiplicador de dano que os atributos dão a esta técnica (1 = sem escala). */
	public static float attrScale(SorcererData d, int tech) {
		if (tech == Techniques.PULSE) {
			return pulse(d, 1f) / PULSE_BASE;
		}
		if (tech == Techniques.DIVERGENT_FIST) {
			return 1f + d.effective[Attr.CTL] * FIST_PER_CTL;
		}
		if (!Techniques.isInnate(tech) || mode(tech) == NONE) {
			return 1f;
		}
		return scaling(tech) == PHYSICAL ? physical(d) : magic(d);
	}

	/** Fator do custo de EA: técnicas escalam com o dano e com o Controle (exceto Reforço e Esquiva). */
	public static float costScale(SorcererData d, int tech) {
		if (tech == Techniques.REINFORCE || tech == Techniques.DODGE) {
			return 1f;
		}
		float s = attrScale(d, tech);
		float scaleExtra = s > 1f ? (s - 1f) * COST_PER_SCALE : 0f;
		float ctlExtra = d.effective[Attr.CTL] * COST_PER_CTL;
		return Math.min(COST_SCALE_CAP, 1f + scaleExtra + ctlExtra);
	}

	/** Fração do dano de ataque que o segundo impacto do Punho Divergente causa. */
	public static float fistRatio(SorcererData d) {
		return Techniques.FIST_RATIO * (1f + d.effective[Attr.CTL] * FIST_PER_CTL);
	}

	/** Força da Semente de Ferro plantada pelo soco. */
	public static float seedPower(SorcererData d, float potency) {
		return (2f + d.effective[Attr.FOR] * 0.06f) * potency;
	}

	/**
	 * Multiplicador de saída das técnicas que não depende do alvo: classe (árvore) e área (Hibana e
	 * árvore). O selo do Receptáculo e a marca do Caçador dependem da situação e ficam de fora.
	 */
	public static float outgoing(SorcererData d, int tech) {
		float m = 1f + d.classBonus[ClassTree.TECH_DMG];
		if (area(tech)) {
			m *= Origins.areaMultiplier(d);
		}
		return m;
	}

	/**
	 * Dano médio por alvo (por pulso, nas zonas), com raça, clã, classe, árvore, atributos e maestria
	 * atuais. {@code attackDamage} é o dano de ataque do jogador (para o Punho Divergente).
	 * 0 = técnica sem dano direto.
	 */
	public static float average(SorcererData d, int tech, float attackDamage) {
		if (!Techniques.valid(tech)) {
			return 0f;
		}
		float potency = Techniques.potency(Techniques.masteryLevel(d, tech));
		if (tech == Techniques.PULSE) {
			return pulse(d, potency) * Origins.pulseMultiplier(d);
		}
		if (tech == Techniques.DIVERGENT_FIST) {
			return attackDamage * fistRatio(d) * potency;
		}
		if (tech == 14) { // Semente de Ferro: força da semente plantada
			return seedPower(d, potency) * outgoing(d, tech);
		}
		float b = BASE[tech] + FOLLOW_UP[tech];
		if (b <= 0f) {
			return 0f;
		}
		float scale = scaling(tech) == PHYSICAL ? physical(d) : magic(d);
		return b * scale * potency * outgoing(d, tech);
	}

	/** Dano por segundo de uma zona (2 pulsos por segundo), ou 0. */
	public static float perSecond(SorcererData d, int tech, float attackDamage) {
		return mode(tech) == ZONE ? average(d, tech, attackDamage) * (20f / ZONE_PERIOD) : 0f;
	}
}
