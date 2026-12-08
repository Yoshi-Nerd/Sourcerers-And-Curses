package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.GeoAssets;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Venda do Gojo: capacete cosmético com modelo GeckoLib (faixa preta, pontas que balançam e fendas emissivas). */
public final class GojoBlindfoldItem extends ArmorItem implements GeoItem {
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(GeoAssets.idle(GeoAssets.GOJO_BLINDFOLD));
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public GojoBlindfoldItem(Properties properties) {
		super(SorcererArmorMaterials.GOJO_BLINDFOLD, ArmorItem.Type.HELMET, properties);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<GojoBlindfoldItem>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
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

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.gojo_blindfold.desc").withStyle(ChatFormatting.GRAY));
	}
}
