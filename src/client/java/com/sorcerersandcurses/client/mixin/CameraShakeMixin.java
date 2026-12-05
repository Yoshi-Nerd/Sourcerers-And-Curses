package com.sorcerersandcurses.client.mixin;

import com.sorcerersandcurses.client.ClientFx;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tremor de câmera curto (Impacto Ressonante de quem bateu). Só visual: a mira do jogador não muda. */
@Mixin(Camera.class)
public abstract class CameraShakeMixin {
	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	public abstract float getXRot();

	@Shadow
	public abstract float getYRot();

	@Inject(method = "setup", at = @At("TAIL"))
	private void sorcerers$shake(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick,
			CallbackInfo ci) {
		if (ClientFx.shaking()) {
			setRotation(getYRot() + ClientFx.shakeYaw(), getXRot() + ClientFx.shakePitch());
		}
	}
}
