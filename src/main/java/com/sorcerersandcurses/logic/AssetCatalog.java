package com.sorcerersandcurses.logic;

/**
 * GERADO por tools/gen_asset_pipeline.py: NÃO edite à mão (edite as tabelas do script e rode-o de novo).
 * Catálogo dos sons e modelos GeckoLib externos. Os índices são apenas locais (não vão para o disco nem para a rede).
 */
public final class AssetCatalog {
	public static final byte K_UI = 0;
	public static final byte K_LIGHT = 1;
	public static final byte K_HEAVY = 2;
	public static final byte K_CAST = 3;
	public static final byte K_AMBIENT = 4;
	public static final byte K_EXPLOSION = 5;
	public static final byte K_BIG = 6;

	/** Id de cada SoundEvent (registrado como sorcerers:id; arquivo em sounds/GRUPO/id.ogg). */
	public static final String[] SOUNDS = {
		"ce_activate",
		"ce_hit_light",
		"ce_hit_heavy",
		"black_flash",
		"ui_unlock_node",
		"ui_select_skill",
		"speech_cast_echo",
		"speech_impact_stun",
		"speech_throat_recoil",
		"projection_dash",
		"projection_freeze_glass",
		"projection_shatter",
		"limitless_infinity_hum",
		"limitless_blue_pull",
		"limitless_red_blast",
		"limitless_purple_fire",
		"limitless_blue_charge",
		"limitless_blue_loop",
		"limitless_red_charge",
		"limitless_red_impact",
		"limitless_purple_charge",
		"blood_condense",
		"blood_piercing_shot",
		"blood_splash",
		"nobara_hammer_hit",
		"nobara_nail_fly",
		"nobara_hairpin_explode",
		"nobara_resonance",
		"shrine_dismantle",
		"shrine_cleave_multi",
		"shrine_fuga_ignite",
		"shrine_fuga_explosion",
		"ratio_mark_lock",
		"ratio_crit_slash",
		"construction_materialize",
		"construction_gunshot",
		"construction_reload",
		"boogie_clap",
		"boogie_swap_whoosh",
		"jogo_fire_burst",
		"jogo_volcano_erupt",
		"jogo_insect_buzz",
		"jogo_meteor_fall",
		"hanami_roots_emerge",
		"hanami_bud_hit",
		"hanami_pollen_calm"
	};
	/** Pasta dentro de sounds/ de cada som. */
	public static final String[] SOUND_GROUP = {
		"general",
		"general",
		"general",
		"general",
		"general",
		"general",
		"speech",
		"speech",
		"speech",
		"projection",
		"projection",
		"projection",
		"limitless",
		"limitless",
		"limitless",
		"limitless",
		"limitless",
		"limitless",
		"limitless",
		"limitless",
		"limitless",
		"blood",
		"blood",
		"blood",
		"nobara",
		"nobara",
		"nobara",
		"nobara",
		"shrine",
		"shrine",
		"shrine",
		"shrine",
		"ratio",
		"ratio",
		"construction",
		"construction",
		"construction",
		"boogie",
		"boogie",
		"jogo",
		"jogo",
		"jogo",
		"jogo",
		"hanami",
		"hanami",
		"hanami"
	};
	/** Tipo (K_*) de cada som: define volume, alcance e variação de pitch em SfxLogic. */
	public static final byte[] SOUND_KIND = {3, 1, 2, 6, 0, 0, 3, 2, 1, 3, 1, 2, 4, 3, 5, 5, 3, 4, 3, 5, 3, 3, 3, 1, 2, 1, 5, 3, 3, 2, 3, 5, 1, 2, 3, 2, 1, 2, 3, 5, 5, 4, 5, 3, 1, 4};
	/** Ids dos modelos GeckoLib (geo/id.geo.json, animations/id.animation.json, textures/fx/id.png). */
	public static final String[] MODELS = {
		"cursed_speech_wave",
		"projection_frame",
		"limitless_blue",
		"limitless_red",
		"limitless_purple",
		"blood_orb",
		"blood_piercing_beam",
		"blood_blade",
		"straw_doll_hammer",
		"straw_doll_nail",
		"straw_doll_puppet",
		"shrine_slash_arc",
		"fuga_flame_arrow",
		"ratio_cleaver",
		"ratio_line_marker",
		"construction_revolver",
		"construction_bullet",
		"construction_blade",
		"jogo_ember_insect",
		"jogo_volcano_vent",
		"jogo_meteor",
		"hanami_root_spike",
		"hanami_cursed_bud",
		"hanami_flower_field"
	};
	/** Por NPC (mesma ordem de Quests.NPC_KEYS): true = skin com braços Slim (3px). */
	public static final boolean[] NPC_SLIM = {false, false, false, true, true, false, true, false, true, false, false, false, false, false, false, true, false, true, false, true};

	public static final int SND_CE_ACTIVATE = 0;
	public static final int SND_CE_HIT_LIGHT = 1;
	public static final int SND_CE_HIT_HEAVY = 2;
	public static final int SND_BLACK_FLASH = 3;
	public static final int SND_UI_UNLOCK_NODE = 4;
	public static final int SND_UI_SELECT_SKILL = 5;
	public static final int SND_SPEECH_CAST_ECHO = 6;
	public static final int SND_SPEECH_IMPACT_STUN = 7;
	public static final int SND_SPEECH_THROAT_RECOIL = 8;
	public static final int SND_PROJECTION_DASH = 9;
	public static final int SND_PROJECTION_FREEZE_GLASS = 10;
	public static final int SND_PROJECTION_SHATTER = 11;
	public static final int SND_LIMITLESS_INFINITY_HUM = 12;
	public static final int SND_LIMITLESS_BLUE_PULL = 13;
	public static final int SND_LIMITLESS_RED_BLAST = 14;
	public static final int SND_LIMITLESS_PURPLE_FIRE = 15;
	public static final int SND_LIMITLESS_BLUE_CHARGE = 16;
	public static final int SND_LIMITLESS_BLUE_LOOP = 17;
	public static final int SND_LIMITLESS_RED_CHARGE = 18;
	public static final int SND_LIMITLESS_RED_IMPACT = 19;
	public static final int SND_LIMITLESS_PURPLE_CHARGE = 20;
	public static final int SND_BLOOD_CONDENSE = 21;
	public static final int SND_BLOOD_PIERCING_SHOT = 22;
	public static final int SND_BLOOD_SPLASH = 23;
	public static final int SND_NOBARA_HAMMER_HIT = 24;
	public static final int SND_NOBARA_NAIL_FLY = 25;
	public static final int SND_NOBARA_HAIRPIN_EXPLODE = 26;
	public static final int SND_NOBARA_RESONANCE = 27;
	public static final int SND_SHRINE_DISMANTLE = 28;
	public static final int SND_SHRINE_CLEAVE_MULTI = 29;
	public static final int SND_SHRINE_FUGA_IGNITE = 30;
	public static final int SND_SHRINE_FUGA_EXPLOSION = 31;
	public static final int SND_RATIO_MARK_LOCK = 32;
	public static final int SND_RATIO_CRIT_SLASH = 33;
	public static final int SND_CONSTRUCTION_MATERIALIZE = 34;
	public static final int SND_CONSTRUCTION_GUNSHOT = 35;
	public static final int SND_CONSTRUCTION_RELOAD = 36;
	public static final int SND_BOOGIE_CLAP = 37;
	public static final int SND_BOOGIE_SWAP_WHOOSH = 38;
	public static final int SND_JOGO_FIRE_BURST = 39;
	public static final int SND_JOGO_VOLCANO_ERUPT = 40;
	public static final int SND_JOGO_INSECT_BUZZ = 41;
	public static final int SND_JOGO_METEOR_FALL = 42;
	public static final int SND_HANAMI_ROOTS_EMERGE = 43;
	public static final int SND_HANAMI_BUD_HIT = 44;
	public static final int SND_HANAMI_POLLEN_CALM = 45;

	public static final int MDL_CURSED_SPEECH_WAVE = 0;
	public static final int MDL_PROJECTION_FRAME = 1;
	public static final int MDL_LIMITLESS_BLUE = 2;
	public static final int MDL_LIMITLESS_RED = 3;
	public static final int MDL_LIMITLESS_PURPLE = 4;
	public static final int MDL_BLOOD_ORB = 5;
	public static final int MDL_BLOOD_PIERCING_BEAM = 6;
	public static final int MDL_BLOOD_BLADE = 7;
	public static final int MDL_STRAW_DOLL_HAMMER = 8;
	public static final int MDL_STRAW_DOLL_NAIL = 9;
	public static final int MDL_STRAW_DOLL_PUPPET = 10;
	public static final int MDL_SHRINE_SLASH_ARC = 11;
	public static final int MDL_FUGA_FLAME_ARROW = 12;
	public static final int MDL_RATIO_CLEAVER = 13;
	public static final int MDL_RATIO_LINE_MARKER = 14;
	public static final int MDL_CONSTRUCTION_REVOLVER = 15;
	public static final int MDL_CONSTRUCTION_BULLET = 16;
	public static final int MDL_CONSTRUCTION_BLADE = 17;
	public static final int MDL_JOGO_EMBER_INSECT = 18;
	public static final int MDL_JOGO_VOLCANO_VENT = 19;
	public static final int MDL_JOGO_METEOR = 20;
	public static final int MDL_HANAMI_ROOT_SPIKE = 21;
	public static final int MDL_HANAMI_CURSED_BUD = 22;
	public static final int MDL_HANAMI_FLOWER_FIELD = 23;

	private AssetCatalog() {}
}
