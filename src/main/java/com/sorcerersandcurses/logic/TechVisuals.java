package com.sorcerersandcurses.logic;

/**
 * Visual das técnicas inatas no padrão de VFX (Fase 6B, Etapa 4): qual modelo GeckoLib (AssetCatalog.MDL_*)
 * aparece em cada habilidade e por quantos ticks. -1 = só o VFX em camadas, sem modelo.
 */
public final class TechVisuals {
	private static final int N = -1;
	private static final int[] MODEL = {
			// Fala Amaldiçoada: onda de voz em todas
			AssetCatalog.MDL_CURSED_SPEECH_WAVE, AssetCatalog.MDL_CURSED_SPEECH_WAVE, AssetCatalog.MDL_CURSED_SPEECH_WAVE,
			AssetCatalog.MDL_CURSED_SPEECH_WAVE, AssetCatalog.MDL_CURSED_SPEECH_WAVE, AssetCatalog.MDL_CURSED_SPEECH_WAVE,
			// Projeção: quadro
			AssetCatalog.MDL_PROJECTION_FRAME, AssetCatalog.MDL_PROJECTION_FRAME, AssetCatalog.MDL_PROJECTION_FRAME,
			AssetCatalog.MDL_PROJECTION_FRAME, AssetCatalog.MDL_PROJECTION_FRAME, AssetCatalog.MDL_PROJECTION_FRAME,
			// Ilimitado: Azul, Mugen, Teleporte, Vermelho, Azul Máximo, Vazio Roxo
			AssetCatalog.MDL_LIMITLESS_BLUE, N, N, AssetCatalog.MDL_LIMITLESS_RED, AssetCatalog.MDL_LIMITLESS_BLUE,
			AssetCatalog.MDL_LIMITLESS_PURPLE,
			// Sangue: Convergência, Perfurante, Escala, Exorcismo Cortante, Rede, Supernova
			AssetCatalog.MDL_BLOOD_ORB, AssetCatalog.MDL_BLOOD_PIERCING_BEAM, N, AssetCatalog.MDL_BLOOD_BLADE,
			AssetCatalog.MDL_BLOOD_ORB, AssetCatalog.MDL_BLOOD_ORB,
			// Boneco de Palha: pregos, grampo (martelo), ressonância (boneco)
			AssetCatalog.MDL_STRAW_DOLL_NAIL, AssetCatalog.MDL_STRAW_DOLL_NAIL, AssetCatalog.MDL_STRAW_DOLL_HAMMER,
			AssetCatalog.MDL_STRAW_DOLL_NAIL, AssetCatalog.MDL_STRAW_DOLL_PUPPET, AssetCatalog.MDL_STRAW_DOLL_PUPPET,
			// Santuário: cortes e Fuga
			AssetCatalog.MDL_SHRINE_SLASH_ARC, AssetCatalog.MDL_SHRINE_SLASH_ARC, AssetCatalog.MDL_SHRINE_SLASH_ARC,
			AssetCatalog.MDL_SHRINE_SLASH_ARC, AssetCatalog.MDL_SHRINE_SLASH_ARC, AssetCatalog.MDL_FUGA_FLAME_ARROW,
			// Proporção: cutelo e marcador
			AssetCatalog.MDL_RATIO_CLEAVER, AssetCatalog.MDL_RATIO_LINE_MARKER, AssetCatalog.MDL_RATIO_CLEAVER,
			AssetCatalog.MDL_RATIO_CLEAVER, AssetCatalog.MDL_RATIO_CLEAVER, AssetCatalog.MDL_RATIO_CLEAVER,
			// Construção: disparo, barricada, bala oculta, lâmina, estrepes, lança
			AssetCatalog.MDL_CONSTRUCTION_REVOLVER, N, AssetCatalog.MDL_CONSTRUCTION_BULLET, AssetCatalog.MDL_CONSTRUCTION_BLADE,
			N, AssetCatalog.MDL_CONSTRUCTION_BLADE,
			// Boogie Woogie: troca (a pedra já é entidade própria)
			N, N, N, N, N, N,
			// Chamas: insetos, erupção, gêiser, muralha, pira, meteoro
			AssetCatalog.MDL_JOGO_EMBER_INSECT, AssetCatalog.MDL_JOGO_VOLCANO_VENT, AssetCatalog.MDL_JOGO_VOLCANO_VENT, N,
			AssetCatalog.MDL_JOGO_VOLCANO_VENT, AssetCatalog.MDL_JOGO_METEOR,
			// Plantas: raízes, botões, campo de flores, esfera, muralha, feixe
			AssetCatalog.MDL_HANAMI_ROOT_SPIKE, AssetCatalog.MDL_HANAMI_CURSED_BUD, AssetCatalog.MDL_HANAMI_FLOWER_FIELD,
			AssetCatalog.MDL_HANAMI_ROOT_SPIKE, AssetCatalog.MDL_HANAMI_ROOT_SPIKE, N
	};
	/** Ticks que o modelo fica no mundo: golpes rápidos 14, campos e golpes que caem depois 30. */
	public static final int LIFE_SHORT = 14;
	public static final int LIFE_LONG = 30;

	private TechVisuals() {}

	public static int model(int family, int ability) {
		if (family < 0 || family >= Origins.INNATE_COUNT || ability < 0 || ability >= Techniques.ABILITIES_PER_INNATE) {
			return N;
		}
		return MODEL[family * Techniques.ABILITIES_PER_INNATE + ability];
	}

	public static int life(int model) {
		return model == AssetCatalog.MDL_LIMITLESS_PURPLE || model == AssetCatalog.MDL_JOGO_METEOR
				|| model == AssetCatalog.MDL_HANAMI_FLOWER_FIELD || model == AssetCatalog.MDL_JOGO_VOLCANO_VENT ? LIFE_LONG : LIFE_SHORT;
	}

	static int tableSize() {
		return MODEL.length;
	}
}
