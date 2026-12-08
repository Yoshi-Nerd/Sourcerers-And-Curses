package com.sorcerersandcurses.logic;

/**
 * Itens e armaduras com modelo GeckoLib gerados por {@code tools/asset_producer} (lógica pura: só caminhos).
 *
 * Cada id tem {@code geo/<tipo>/<id>.geo.json}, {@code animations/<tipo>/<id>.animation.json} (com
 * {@code animation.<id>.idle}), {@code textures/<tipo>/<id>.png} e o {@code _glowmask.png} da camada emissiva.
 * O GeoAssetsTest confere todos; acrescente aqui todo preset novo do produtor.
 */
public final class GeoAssets {
	public static final String KIND_ITEM = "item";
	public static final String KIND_ARMOR = "armor";
	/** Efeitos de técnica (GeoFxEntity): geo/<id>.geo.json, animations/<id>.animation.json, textures/fx/<id>.png. */
	public static final String KIND_FX = "fx";

	public static final String INVERTED_SPEAR = "inverted_spear";
	public static final String GOJO_BLINDFOLD = "gojo_blindfold";
	public static final String FORTUNE_TALISMAN = "fortune_talisman";

	/** Itens segurados na mão (GeoItemRenderer). */
	public static final String[] ITEMS = {INVERTED_SPEAR, FORTUNE_TALISMAN};
	/** Peças vestidas (GeoArmorRenderer). */
	public static final String[] ARMOR = {GOJO_BLINDFOLD};
	/** Efeitos das técnicas (GeoFxEntity), mesmos ids de AssetCatalog.MODELS. */
	public static final String[] FX = AssetCatalog.MODELS;

	private GeoAssets() {}

	public static String geo(String kind, String id) {
		return KIND_FX.equals(kind) ? "geo/" + id + ".geo.json" : "geo/" + kind + "/" + id + ".geo.json";
	}

	public static String animation(String kind, String id) {
		return KIND_FX.equals(kind) ? "animations/" + id + ".animation.json" : "animations/" + kind + "/" + id + ".animation.json";
	}

	public static String texture(String kind, String id) {
		return "textures/" + kind + "/" + id + ".png";
	}

	public static String glowmask(String kind, String id) {
		return "textures/" + kind + "/" + id + "_glowmask.png";
	}

	public static String idle(String id) {
		return "animation." + id + ".idle";
	}
}
