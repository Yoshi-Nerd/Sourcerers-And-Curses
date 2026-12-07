package com.sorcerersandcurses.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sorcerersandcurses.client.AuraRender;
import com.sorcerersandcurses.client.ClientSorcererState;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Primeira pessoa:
 * - Guarda: de mão vazia, os dois braços sobem e cruzam na frente da câmera; com arma, a arma vira na
 *   horizontal diante do rosto. Entrada e saída interpoladas pelo mesmo progresso da pose de 3ª pessoa.
 * - Aura do reforço na arma: o item é desenhado de novo com a energia rolando por cima.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Shadow
	@Final
	private EntityRenderDispatcher entityRenderDispatcher;

	@Unique
	private boolean sorcerers$guardPushed;

	@Shadow
	protected abstract void renderArmWithItem(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
			float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose, MultiBufferSource buffers, int light);

	/** Braço-Lâmina em primeira pessoa: a mão principal mostra a lâmina no lugar do que estiver segurando. */
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
	private void sorcerers$bladeArm(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
			float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose, MultiBufferSource buffers,
			int light, CallbackInfo ci) {
		if (hand != InteractionHand.MAIN_HAND || stack == com.sorcerersandcurses.client.BladeLayer.stack()
				|| (ClientSorcererState.entityFlags(player.getId()) & EntityFlagsPayload.BLADE) == 0) {
			return;
		}
		renderArmWithItem(player, partialTicks, pitch, hand, swingProgress, com.sorcerersandcurses.client.BladeLayer.stack(),
				equippedProgress, pose, buffers, light);
		ci.cancel();
	}

	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
	private void sorcerers$guardHead(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
			float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose, MultiBufferSource buffers,
			int light, CallbackInfo ci) {
		sorcerers$guardPushed = false;
		float g = ClientSorcererState.guardProgress(player.getId());
		if (g <= 0f || player.isScoping()) {
			return;
		}
		boolean main = hand == InteractionHand.MAIN_HAND;
		HumanoidArm side = main ? player.getMainArm() : player.getMainArm().getOpposite();
		if (stack.isEmpty()) {
			if (main && !player.isInvisible()) {
				sorcerers$guardArm(pose, buffers, light, player, equippedProgress, side, g);
				if (player.getOffhandItem().isEmpty()) {
					sorcerers$guardArm(pose, buffers, light, player, equippedProgress, side.getOpposite(), g);
				}
			}
			ci.cancel();
			return;
		}
		if (!main) {
			return;
		}
		// Arma deitada na frente do rosto, girando em volta do ponto onde a mão segura.
		float f = side == HumanoidArm.RIGHT ? 1f : -1f;
		pose.pushPose();
		sorcerers$guardPushed = true;
		pose.translate(f * 0.56f, -0.52f, -0.72f);
		pose.translate(-f * 0.30f * g, 0.30f * g, 0.06f * g);
		pose.mulPose(Axis.ZP.rotationDegrees(f * 58f * g));
		pose.mulPose(Axis.YP.rotationDegrees(f * -18f * g));
		pose.translate(-f * 0.56f, 0.52f, 0.72f);
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	private void sorcerers$guardTail(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
			float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose, MultiBufferSource buffers,
			int light, CallbackInfo ci) {
		if (sorcerers$guardPushed) {
			pose.popPose();
			sorcerers$guardPushed = false;
		}
	}

	/** Igual ao braço vazio do vanilla (renderPlayerArm), com o braço girado para o centro e erguido. */
	@Unique
	private void sorcerers$guardArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float equippedProgress, HumanoidArm side, float g) {
		boolean right = side == HumanoidArm.RIGHT;
		float f = right ? 1f : -1f;
		pose.pushPose();
		pose.translate(f * (0.64f - 0.34f * g), -0.6f + 0.24f * g + equippedProgress * -0.6f, -0.72f + 0.04f * g);
		pose.mulPose(Axis.YP.rotationDegrees(f * (45f + 38f * g)));
		pose.mulPose(Axis.ZP.rotationDegrees(f * -16f * g));
		pose.mulPose(Axis.XP.rotationDegrees((right ? -10f : -4f) * g));
		pose.translate(f * -1f, 3.6f, 3.5f);
		pose.mulPose(Axis.ZP.rotationDegrees(f * 120f));
		pose.mulPose(Axis.XP.rotationDegrees(200f));
		pose.mulPose(Axis.YP.rotationDegrees(f * -135f));
		pose.translate(f * 5.6f, 0f, 0f);
		PlayerRenderer renderer = (PlayerRenderer) entityRenderDispatcher.<AbstractClientPlayer>getRenderer(player);
		if (right) {
			renderer.renderRightHand(pose, buffers, light, player);
		} else {
			renderer.renderLeftHand(pose, buffers, light, player);
		}
		pose.popPose();
	}

	@WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
	private void sorcerers$itemAura(ItemInHandRenderer self, LivingEntity entity, ItemStack stack, ItemDisplayContext ctx,
			boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> original) {
		original.call(self, entity, stack, ctx, leftHand, pose, buffers, light);
		int flags = ClientSorcererState.entityFlags(entity.getId());
		if ((flags & EntityFlagsPayload.REINFORCE) == 0 || stack.isEmpty()) {
			return;
		}
		float age = entity.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		original.call(self, entity, stack, ctx, leftHand, pose,
				AuraRender.itemBuffers(buffers, age, AuraRender.color(entity.getId(), flags, age, 0.85f)), light);
	}
}
