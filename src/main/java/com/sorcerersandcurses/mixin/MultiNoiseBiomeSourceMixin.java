package com.sorcerersandcurses.mixin;

import com.mojang.datafixers.util.Either;
import com.sorcerersandcurses.world.CityBiomeOverlay;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Injeta o bioma compacto {@code sorcerers:cursed_city} apenas no Overworld (preset OVERWORLD),
 * usando checagem O(1) sem alocação e thread-safe em {@link CityBiomeOverlay}.
 */
@Mixin(MultiNoiseBiomeSource.class)
public final class MultiNoiseBiomeSourceMixin {
	@Shadow
	@Final
	private Either<Climate.ParameterList<Holder<Biome>>, Holder<MultiNoiseBiomeSourceParameterList>> parameters;

	/** 0 = ainda não verificado, 1 = Overworld, -1 = outra dimensão (Nether etc.). */
	@Unique
	private byte sorcerers$overworldFlag;

	@Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
			at = @At("HEAD"), cancellable = true)
	private void sorcerers$overrideCityBiome(int x, int y, int z, Climate.Sampler sampler,
			CallbackInfoReturnable<Holder<Biome>> cir) {
		byte flag = sorcerers$overworldFlag;
		if (flag == 0) {
			boolean overworld = parameters.right()
					.filter(h -> h.is(MultiNoiseBiomeSourceParameterLists.OVERWORLD))
					.isPresent();
			flag = overworld ? (byte) 1 : (byte) -1;
			sorcerers$overworldFlag = flag;
		}
		if (flag != 1) {
			return;
		}
		Holder<Biome> override = CityBiomeOverlay.resolve(x, z);
		if (override != null) {
			cir.setReturnValue(override);
		}
	}
}
