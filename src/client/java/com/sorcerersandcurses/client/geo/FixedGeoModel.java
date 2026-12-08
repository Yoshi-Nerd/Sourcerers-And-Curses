package com.sorcerersandcurses.client.geo;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.GeoAssets;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

/** Modelo GeckoLib de caminho fixo (geo, animação e textura de {@link GeoAssets}), resolvidos uma vez só. */
public final class FixedGeoModel<T extends GeoAnimatable> extends GeoModel<T> {
	private final ResourceLocation geo;
	private final ResourceLocation animation;
	private final ResourceLocation texture;

	public FixedGeoModel(String kind, String id) {
		this.geo = SorcerersMod.id(GeoAssets.geo(kind, id));
		this.animation = SorcerersMod.id(GeoAssets.animation(kind, id));
		this.texture = SorcerersMod.id(GeoAssets.texture(kind, id));
	}

	@Override
	public ResourceLocation getModelResource(T animatable) {
		return geo;
	}

	@Override
	public ResourceLocation getTextureResource(T animatable) {
		return texture;
	}

	@Override
	public ResourceLocation getAnimationResource(T animatable) {
		return animation;
	}
}
