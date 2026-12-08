package com.sorcerersandcurses.client.mixin;

import com.sorcerersandcurses.client.vfx.DomainCinematic;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Câmera da Expansão de Domínio (ver {@link DomainCinematic}): orbita o próprio jogador e mostra o corpo. */
@Mixin(Camera.class)
public abstract class CameraCinematicMixin {
	@Shadow
	private boolean detached;

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Inject(method = "setup", at = @At("TAIL"))
	private void sorcerers$domainCinematic(BlockGetter level, Entity entity, boolean detachedArg, boolean mirrored, float partialTick,
			CallbackInfo ci) {
		if (entity != Minecraft.getInstance().player || !DomainCinematic.active()) {
			return;
		}
		DomainCinematic.compute(level);
		this.detached = true;
		setRotation(DomainCinematic.camYaw, DomainCinematic.camPitch);
		setPosition(DomainCinematic.camX, DomainCinematic.camY, DomainCinematic.camZ);
	}
}
