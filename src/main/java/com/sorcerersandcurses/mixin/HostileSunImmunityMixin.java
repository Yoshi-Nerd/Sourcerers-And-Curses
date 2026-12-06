package com.sorcerersandcurses.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Torna criaturas hostis (zumbis, esqueletos, phantoms, etc.) imunes ao dano solar,
 * permitindo que sobrevivam e lutem normalmente durante o dia.
 */
@Mixin(Mob.class)
public abstract class HostileSunImmunityMixin {
	@Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
	private void sorcerers$immuneToSunlight(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Enemy) {
			cir.setReturnValue(false);
		}
	}
}
