package com.sorcerersandcurses.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.client.AuraRender;
import com.sorcerersandcurses.client.ClientSorcererState;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aura do reforço no braço em primeira pessoa (renderHand só é usado para a mão em primeira pessoa).
 * Redesenha a manga com a energia rolando, uma vez no tamanho normal e outra um pouco maior, como halo.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerHandAuraMixin {
	@Inject(method = "renderHand", at = @At("TAIL"))
	private void sorcerers$handAura(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
		int flags = ClientSorcererState.entityFlags(player.getId());
		if ((flags & EntityFlagsPayload.REINFORCE) == 0) {
			return;
		}
		float age = player.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		VertexConsumer vc = buffers.getBuffer(AuraRender.swirl(age));
		sleeve.render(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, AuraRender.color(player.getId(), flags, age, 1f));
		pose.pushPose();
		pose.translate(sleeve.x / 16f, sleeve.y / 16f, sleeve.z / 16f);
		pose.scale(1.18f, 1.06f, 1.18f);
		pose.translate(-sleeve.x / 16f, -sleeve.y / 16f, -sleeve.z / 16f);
		sleeve.render(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, AuraRender.color(player.getId(), flags, age + 7f, 0.55f));
		pose.popPose();
	}
}
