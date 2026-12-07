package com.sorcerersandcurses.client.mixin;

import com.sorcerersandcurses.client.ClientImpact;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hitstop visual (Fase 6B): congela o partialTick das entidades por alguns ms após um golpe forte. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererHitstopMixin {
	@ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float sorcerers$hitstop(float partialTick) {
		return ClientImpact.entityPartial(partialTick);
	}
}
