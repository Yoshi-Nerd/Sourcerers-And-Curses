package com.sorcerersandcurses.client.geo;

import com.sorcerersandcurses.item.GeoCursedToolItem;
import com.sorcerersandcurses.logic.GeoAssets;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Lança Invertida do Céu em 3D: modelo GeckoLib + sulco de runas emissivo (AutoGlowingGeoLayer lê o
 * {@code inverted_spear_glowmask.png}). Uma instância só por jogo, criada na primeira renderização.
 */
public final class InvertedSpearRenderer extends GeoItemRenderer<GeoCursedToolItem> {
	public InvertedSpearRenderer() {
		super(new FixedGeoModel<>(GeoAssets.KIND_ITEM, GeoAssets.INVERTED_SPEAR));
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}
}
