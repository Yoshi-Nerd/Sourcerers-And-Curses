package com.sorcerersandcurses.client.geo;

import com.sorcerersandcurses.item.FortuneTalismanItem;
import com.sorcerersandcurses.logic.GeoAssets;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Talismã da Fortuna em 3D: escrita dourada e centro do carimbo emissivos. Uma instância por jogo. */
public final class FortuneTalismanRenderer extends GeoItemRenderer<FortuneTalismanItem> {
	public FortuneTalismanRenderer() {
		super(new FixedGeoModel<>(GeoAssets.KIND_ITEM, GeoAssets.FORTUNE_TALISMAN));
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}
}
