package com.sorcerersandcurses.client.mixin;

import com.sorcerersandcurses.client.LockOn;
import com.sorcerersandcurses.client.OriginClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O alvo do lock-on brilha (contorno), só no cliente de quem travou. Narukami ouve maldições a 32 blocos. */
@Mixin(Minecraft.class)
public abstract class MinecraftGlowMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void sorcerers$lockOnGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (LockOn.isTarget(entity) || OriginClient.hears(entity)) {
			cir.setReturnValue(true);
		}
	}
}
