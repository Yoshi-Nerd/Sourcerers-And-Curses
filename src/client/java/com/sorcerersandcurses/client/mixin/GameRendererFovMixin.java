package com.sorcerersandcurses.client.mixin;

import com.sorcerersandcurses.client.vfx.VfxFeel;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FOV dinâmico dos VFX de alto impacto (ver {@link VfxFeel#currentFov()}); só na câmera do mundo. */
@Mixin(GameRenderer.class)
public abstract class GameRendererFovMixin {
	/** Durante a câmera do Domínio a mão de primeira pessoa some (o corpo aparece em terceira pessoa). */
	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void sorcerers$hideHandInCinematic(CallbackInfo ci) {
		if (com.sorcerersandcurses.client.vfx.DomainCinematic.active()) {
			ci.cancel();
		}
	}

	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void sorcerers$vfxFov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Double> cir) {
		if (!useFovSetting) {
			return;
		}
		float extra = VfxFeel.currentFov();
		if (extra != 0f) {
			cir.setReturnValue(cir.getReturnValue() + extra);
		}
	}
}
