package com.sorcerersandcurses.client.mixin;

import com.sorcerersandcurses.client.ClientSorcererState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bloqueio: guarda de lutador, antebraços cruzados em X na altura do rosto, cabeça baixa atrás da guarda
 * e um leve balanço de respiração. A pose entra e sai interpolada (~3 ticks), sem saltar.
 *
 * Roda no fim de setupAnim do HumanoidModel; o PlayerModel copia os braços para as mangas logo depois.
 * Custo fora do bloqueio: um instanceof e duas consultas em mapas de int.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
	@Shadow
	@Final
	public ModelPart rightArm;

	@Shadow
	@Final
	public ModelPart leftArm;

	@Shadow
	@Final
	public ModelPart head;

	@Shadow
	@Final
	public ModelPart hat;

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void sorcerers$guardPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
			float netHeadYaw, float headPitch, CallbackInfo ci) {
		if (!(entity instanceof Player)) {
			return;
		}
		// Fase 6B Etapa 3: com animação PAL tocando, a guarda vem do arquivo de animação (sem briga pelos braços).
		if (entity instanceof net.minecraft.client.player.AbstractClientPlayer acp
				&& com.sorcerersandcurses.client.SorcererAnimations.active(acp)) {
			return;
		}
		float p = ClientSorcererState.guardProgress(entity.getId());
		if (p <= 0f) {
			return;
		}
		float breath = Mth.sin(ageInTicks * 0.16f) * 0.035f;
		// Braços erguidos à frente, cotovelos para fora, punhos cruzando diante do rosto.
		rightArm.xRot = Mth.lerp(p, rightArm.xRot, -1.95f + breath);
		rightArm.yRot = Mth.lerp(p, rightArm.yRot, -0.62f);
		rightArm.zRot = Mth.lerp(p, rightArm.zRot, 0.28f);
		leftArm.xRot = Mth.lerp(p, leftArm.xRot, -2.05f - breath);
		leftArm.yRot = Mth.lerp(p, leftArm.yRot, 0.62f);
		leftArm.zRot = Mth.lerp(p, leftArm.zRot, -0.28f);
		// Queixo baixo atrás da guarda.
		head.xRot = Mth.lerp(p, head.xRot, Math.max(head.xRot, 0.22f));
		hat.copyFrom(head);
	}
}
