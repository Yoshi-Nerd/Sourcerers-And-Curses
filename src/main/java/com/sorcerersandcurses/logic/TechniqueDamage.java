package com.sorcerersandcurses.logic;

/**
 * Fórmulas de dano das técnicas, usadas pelo servidor (dano real) e pelo cliente ("Dano médio" na aba
 * Técnicas). Uma fonte só para os dois nunca divergirem. Lógica pura, sem alocação.
 *
 * Escalas:
 * <ul>
 *   <li>mágica (técnicas inatas): 1 + CTL × 0,045 + RSV × 0,008</li>
 *   <li>física (Proporção, Boogie Woogie): 1 + FOR × 0,035 + AGI × 0,012 — sem termo de CTL</li>
 *   <li>física da Projeção: 1 + FOR × 0,025 + AGI × 0,022</li>
 *   <li>Pulso: 5 + 0,3 × CTL + 0,05 × RSV</li>
 *   <li>Punho Divergente: segundo impacto = 80% do dano de ataque × (1 + FOR × 0,015)</li>
 * </ul>
 * Os valores efetivos já trazem raça, clã e reforço (recomputeDerived).
 */
public final class TechniqueDamage {
	public static final float MAGIC_PER_CTL = 0.045f;
	public static final float MAGIC_PER_RSV = 0.008f;
	public static final float PHYS_PER_FOR = 0.035f;
	public static final float PHYS_PER_AGI = 0.012f;
	public static final float PROJ_PER_FOR = 0.025f;
	public static final float PROJ_PER_AGI = 0.022f;
	public static final float PULSE_BASE = 5f;
	public static final float PULSE_PER_CTL = 0.3f;
	public static final float PULSE_PER_RSV = 0.05f;
	public static final float FIST_PER_FOR = 0.015f;
	/** Custo de EA cresce com a escala de dano e com o atributo de escala: 1 + (escala − 1) × 0,85 + atributo × 0,02, teto ×3,5. */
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

	/** Dano base por técnica (antes da escala), na ordem de Techniques.KEYS (80 técnicas). */
	private static final float[] BASE = {
			0f, 0f, 0f, 0f, // fundamentos: fórmulas próprias
			3f, 4.5f, 4f, 5f, 0f, 12f, // 0: Fala Amaldiçoada
			3f, 3.5f, 4.5f, 5f, 0f, 9f, // 1: Projeção
			2f, 0f, 0f, 7f, 2f, 14f, // 2: Ilimitado
			0f, 6.5f, 0f, 5f, 3f, 9f, // 3: Manipulação de Sangue
			3f, 4.5f, 5f, 3f, 6.5f, 10f, // 4: Boneco de Palha
			4f, 6f, 5f, 2f, 5.5f, 13f, // 5: Santuário
			4f, 0f, 6.5f, 4.5f, 5.5f, 9.5f, // 6: Proporção
			3.5f, 0f, 4.5f, 4f, 3f, 10f, // 7: Construção
			0f, 3f, 0f, 4f, 5.5f, 8.5f, // 8: Boogie Woogie
			2f, 5f, 4.5f, 1.5f, 6f, 13f, // 9: Chamas da Calamidade
			3f, 4.5f, 0.8f, 5.5f, 0f, 12f, // 10: Plantas da Calamidade
			0f, 0f, 0f, // Topo: Barreira Simples, Técnica Reversa, Expansão de Domínio
			5f, 6f, 4f, 0f, 3f, 7f, 0f, // Ativas das Árvores: Slam, Rush, Siphon, Step, Barrage, Counter, SenseWave
	};
	private static final byte[] MODE = {
			HIT, HIT, NONE, HIT,
			HIT, HIT, HIT, HIT, NONE, HIT,
			HIT, HIT, HIT, HIT, NONE, HIT,
			ZONE, NONE, NONE, HIT, ZONE, HIT,
			NONE, HIT, NONE, HIT, HIT, HIT,
			HIT, HIT, HIT, HIT, HIT, HIT,
			HIT, HIT, HIT, ZONE, HIT, HIT,
			HIT, NONE, HIT, HIT, HIT, HIT,
			HIT, NONE, HIT, HIT, ZONE, HIT,
			NONE, HIT, NONE, HIT, HIT, HIT,
			HIT, HIT, HIT, ZONE, HIT, HIT,
			HIT, HIT, ZONE, HIT, NONE, HIT,
			NONE, NONE, NONE,
			HIT, HIT, HIT, NONE, HIT, HIT, NONE,
	};
	/** Técnicas cujo dano é em área. */
	private static final boolean[] AREA = {
			false, false, false, false,
			true, true, true, false, true, true,
			false, false, false, true, false, true,
			true, false, false, true, true, true,
			false, false, false, true, false, true,
			false, false, true, true, false, true,
			false, false, true, true, true, true,
			false, false, true, false, false, true,
			false, false, false, false, true, false,
			false, false, false, false, false, true,
			false, true, true, true, true, true,
			false, false, true, false, false, true,
			true, false, true,
			true, true, false, false, false, false, true,
	};
	/** Dano extra que chega depois (explosão secundária), somado ao médio. */
	private static final float[] FOLLOW_UP = new float[Techniques.COUNT];

	static {
		if (BASE.length != Techniques.COUNT || MODE.length != Techniques.COUNT || AREA.length != Techniques.COUNT) {
			throw new IllegalStateException("Tabela de dano fora do tamanho de Techniques");
		}
		FOLLOW_UP[Techniques.byKey("sd_hairpin")] = 4f;
		FOLLOW_UP[Techniques.byKey("df_ember")] = 3.5f;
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

	/** Escala usada pela técnica: Projeção, Proporção e Boogie Woogie são físicas; demais são mágicas. */
	public static byte scaling(int tech) {
		return physicalFamily(Techniques.family(tech)) ? PHYSICAL : MAGIC;
	}

	public static boolean physicalFamily(int family) {
		return family == Origins.PROJECTION || family == Origins.RATIO || family == Origins.BOOGIE_WOOGIE;
	}

	/** Atributo que escala a família: AGI na Projeção, FOR nas outras físicas, CTL nas mágicas (custo e Refinamento). */
	public static int scalingAttr(int family) {
		if (family == Origins.PROJECTION) {
			return Attr.AGI;
		}
		return physicalFamily(family) ? Attr.FOR : Attr.CTL;
	}

	public static float magic(SorcererData d) {
		return 1f + d.effective[Attr.CTL] * MAGIC_PER_CTL + d.effective[Attr.RSV] * MAGIC_PER_RSV;
	}

	public static float physical(SorcererData d, int family) {
		if (family == Origins.PROJECTION) {
			return 1f + d.effective[Attr.FOR] * PROJ_PER_FOR + d.effective[Attr.AGI] * PROJ_PER_AGI;
		}
		return 1f + d.effective[Attr.FOR] * PHYS_PER_FOR + d.effective[Attr.AGI] * PHYS_PER_AGI;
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
			return 1f + d.effective[Attr.FOR] * FIST_PER_FOR;
		}
		if (!Techniques.isInnate(tech) || mode(tech) == NONE) {
			return 1f;
		}
		return scaling(tech) == PHYSICAL ? physical(d, Techniques.family(tech)) : magic(d);
	}

	/** Fator do custo de EA: técnicas escalam com o dano e com o Controle (exceto Reforço e Esquiva). */
	public static float costScale(SorcererData d, int tech) {
		if (tech == Techniques.REINFORCE || tech == Techniques.DODGE) {
			return 1f;
		}
		float s = attrScale(d, tech);
		float scaleExtra = s > 1f ? (s - 1f) * COST_PER_SCALE : 0f;
		int attr = Techniques.isInnate(tech) ? scalingAttr(Techniques.family(tech))
				: tech == Techniques.DIVERGENT_FIST ? Attr.FOR : Attr.CTL;
		float attrExtra = d.effective[attr] * COST_PER_CTL;
		return Math.min(COST_SCALE_CAP, 1f + scaleExtra + attrExtra);
	}

	/** Fração do dano de ataque que o segundo impacto do Punho Divergente causa. */
	public static float fistRatio(SorcererData d) {
		return Techniques.FIST_RATIO * (1f + d.effective[Attr.FOR] * FIST_PER_FOR);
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
		float potency = Techniques.isInnate(tech)
				? TechniqueTree.potency(TechniqueTree.level(d.masteryXp[Techniques.masteryRoot(tech)])) * TechniqueTree.innateDamageMultiplier(d)
				: Techniques.potency(Techniques.masteryLevel(d, tech));
		if (tech == Techniques.PULSE) {
			return pulse(d, potency) * Origins.pulseMultiplier(d);
		}
		if (tech == Techniques.DIVERGENT_FIST) {
			return attackDamage * fistRatio(d) * potency;
		}
		float b = BASE[tech] + FOLLOW_UP[tech];
		if (b <= 0f) {
			return 0f;
		}
		float scale = scaling(tech) == PHYSICAL ? physical(d, Techniques.family(tech)) : magic(d);
		return b * scale * potency * outgoing(d, tech);
	}

	/** Dano por segundo de uma zona (2 pulsos por segundo), ou 0. */
	public static float perSecond(SorcererData d, int tech, float attackDamage) {
		return mode(tech) == ZONE ? average(d, tech, attackDamage) * (20f / ZONE_PERIOD) : 0f;
	}
}
