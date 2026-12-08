package com.sorcerersandcurses.logic;

import static com.sorcerersandcurses.logic.AssetCatalog.*;

/**
 * Som de cada técnica inata (lógica pura): conjuração por (família, habilidade) e impacto por família.
 * {@link #NONE} = a entidade da técnica já toca o próprio som (orbes do Ilimitado, Supernova, Fuga, Meteoro),
 * ou o golpe já soa pelo VFX do cliente. Índices = AssetCatalog.SND_*.
 */
public final class TechSounds {
	public static final int NONE = -1;
	public static final int ABILITIES = 6;

	/** [família][habilidade], na ordem de Techniques.KEYS. */
	private static final int[][] CAST = {
			// Fala Amaldiçoada: halt, blast, plummet, twist, sleep, die
			{SND_SPEECH_CAST_ECHO, SND_SPEECH_CAST_ECHO, SND_SPEECH_CAST_ECHO, SND_SPEECH_CAST_ECHO, SND_SPEECH_CAST_ECHO, SND_SPEECH_THROAT_RECOIL},
			// Projeção: trace, freeze, blitz, ricochet, overdrive, mach
			{SND_PROJECTION_DASH, SND_PROJECTION_FREEZE_GLASS, SND_PROJECTION_DASH, SND_PROJECTION_DASH, SND_PROJECTION_DASH, SND_PROJECTION_DASH},
			// Ilimitado: blue, infinity, warp, red, max_blue, purple (orbes tocam o próprio som)
			{NONE, SND_LIMITLESS_INFINITY_HUM, SND_LIMITLESS_BLUE_PULL, NONE, NONE, NONE},
			// Manipulação de Sangue: convergence, piercing, scale, slicing, binding, supernova
			{SND_BLOOD_CONDENSE, SND_BLOOD_PIERCING_SHOT, SND_BLOOD_CONDENSE, SND_BLOOD_SPLASH, SND_BLOOD_CONDENSE, NONE},
			// Boneco de Palha: nail, volley, hairpin, trap_nails, resonance, grand_resonance
			{SND_NOBARA_NAIL_FLY, SND_NOBARA_NAIL_FLY, SND_NOBARA_HAIRPIN_EXPLODE, SND_NOBARA_HAMMER_HIT, SND_NOBARA_RESONANCE, SND_NOBARA_RESONANCE},
			// Santuário: dismantle, cleave, spiderweb, net, rush, fuga
			{SND_SHRINE_DISMANTLE, SND_SHRINE_CLEAVE_MULTI, SND_SHRINE_CLEAVE_MULTI, SND_SHRINE_DISMANTLE, SND_SHRINE_CLEAVE_MULTI, NONE},
			// Proporção: strike, mark, collapse, dash, guard_break, overtime_cleave
			{SND_RATIO_CRIT_SLASH, SND_RATIO_MARK_LOCK, SND_RATIO_CRIT_SLASH, SND_PROJECTION_DASH, SND_RATIO_CRIT_SLASH, SND_RATIO_CRIT_SLASH},
			// Construção: shot, barricade, hidden_round, blade, caltrops, piercer
			{SND_CONSTRUCTION_GUNSHOT, SND_CONSTRUCTION_MATERIALIZE, SND_CONSTRUCTION_RELOAD, SND_CONSTRUCTION_MATERIALIZE, SND_CONSTRUCTION_MATERIALIZE, SND_CONSTRUCTION_GUNSHOT},
			// Boogie Woogie: clap, stone, feint, cross, combo, vibraslap
			{SND_BOOGIE_CLAP, SND_BOOGIE_CLAP, SND_BOOGIE_SWAP_WHOOSH, SND_BOOGIE_CLAP, SND_BOOGIE_CLAP, SND_BOOGIE_CLAP},
			// Chamas da Calamidade: ember, eruption, geyser, flame_wall, pyre, meteor
			{SND_JOGO_INSECT_BUZZ, SND_JOGO_VOLCANO_ERUPT, SND_JOGO_VOLCANO_ERUPT, SND_JOGO_FIRE_BURST, SND_JOGO_FIRE_BURST, NONE},
			// Plantas da Calamidade: roots, seeds, flower_field, wooden_ball, wooden_wall, solar_beam
			{SND_HANAMI_ROOTS_EMERGE, SND_HANAMI_BUD_HIT, SND_HANAMI_POLLEN_CALM, SND_HANAMI_ROOTS_EMERGE, SND_HANAMI_ROOTS_EMERGE, SND_CE_ACTIVATE}
	};

	/** Impacto por família (um por técnica e tick, no alvo). */
	private static final int[] HIT = {
			SND_SPEECH_IMPACT_STUN, SND_PROJECTION_SHATTER, NONE, SND_BLOOD_SPLASH, SND_NOBARA_HAMMER_HIT,
			NONE, NONE, NONE, NONE, NONE, SND_HANAMI_BUD_HIT
	};

	private TechSounds() {}

	public static int families() {
		return CAST.length;
	}

	/** Som de conjuração, ou {@link #NONE}. */
	public static int cast(int family, int ability) {
		if (family < 0 || family >= CAST.length || ability < 0 || ability >= ABILITIES) {
			return NONE;
		}
		return CAST[family][ability];
	}

	/** Som de impacto da família, ou {@link #NONE}. */
	public static int hit(int family) {
		return family < 0 || family >= HIT.length ? NONE : HIT[family];
	}
}
