package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.GeoAssets;
import java.util.function.Consumer;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Ferramenta amaldiçoada com modelo 3D GeckoLib (hoje a Lança Invertida do Céu). Mesmo registro, mesmo índice
 * em {@link CursedTools} e mesmos atributos da {@link CursedToolItem}: só a renderização muda.
 */
public final class GeoCursedToolItem extends CursedToolItem implements GeoItem {
	private final RawAnimation idle;
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public GeoCursedToolItem(int tool, String assetId, Properties properties) {
		super(tool, properties);
		this.idle = RawAnimation.begin().thenLoop(GeoAssets.idle(assetId));
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<GeoCursedToolItem>(this, "idle", 0, state -> state.setAndContinue(idle)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		GeoRenderProvider p = GeoItemHooks.provider(this);
		if (p != null) {
			consumer.accept(p);
		}
	}
}
