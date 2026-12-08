package com.sorcerersandcurses.client.geo;

import com.sorcerersandcurses.item.CursedTools;
import com.sorcerersandcurses.item.GeoItemHooks;
import com.sorcerersandcurses.item.SorcererItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

/** Liga cada item GeckoLib ao seu renderer (uma instância por jogo, criada na primeira vez que aparece). */
public final class GeoItemRenderers {
	private GeoItemRenderers() {}

	public static void init() {
		GeoItemHooks.setFactory(item -> {
			if (item == SorcererItems.TOOLS[CursedTools.SPEAR]) {
				return new GeoRenderProvider() {
					private InvertedSpearRenderer renderer;

					@Override
					public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
						if (renderer == null) {
							renderer = new InvertedSpearRenderer();
						}
						return renderer;
					}
				};
			}
			if (item == SorcererItems.FORTUNE_TALISMAN) {
				return new GeoRenderProvider() {
					private FortuneTalismanRenderer renderer;

					@Override
					public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
						if (renderer == null) {
							renderer = new FortuneTalismanRenderer();
						}
						return renderer;
					}
				};
			}
			if (item == SorcererItems.GOJO_BLINDFOLD) {
				return new GeoRenderProvider() {
					private GojoBlindfoldRenderer renderer;

					@Override
					public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(@Nullable T livingEntity, ItemStack itemStack,
							@Nullable EquipmentSlot equipmentSlot, @Nullable HumanoidModel<T> original) {
						if (renderer == null) {
							renderer = new GojoBlindfoldRenderer();
						}
						return renderer;
					}
				};
			}
			return null;
		});
	}
}
