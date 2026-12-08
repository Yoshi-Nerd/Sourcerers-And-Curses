package com.sorcerersandcurses.client.geo;

import com.sorcerersandcurses.item.GojoBlindfoldItem;
import com.sorcerersandcurses.logic.GeoAssets;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Venda do Gojo vestida: faixa no osso {@code armorHead} (segue a cabeça) e fendas azuis emissivas
 * ({@code gojo_blindfold_glowmask.png}). Os outros ossos de armadura do .geo.json são vazios.
 */
public final class GojoBlindfoldRenderer extends GeoArmorRenderer<GojoBlindfoldItem> {
	public GojoBlindfoldRenderer() {
		super(new FixedGeoModel<>(GeoAssets.KIND_ARMOR, GeoAssets.GOJO_BLINDFOLD));
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}
}
