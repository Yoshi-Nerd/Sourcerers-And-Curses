package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Aura do reforço: uma casca translúcida e brilhante em volta do corpo todo (cabeça, tronco, braços e
 * pernas), com textura rolando, no estilo da carga do creeper. Azul clara; avermelhada no Grau 4.
 *
 * Um modelo extra criado uma vez; fora do reforço o custo é uma consulta num mapa de int.
 */
public final class AuraLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

	private final HumanoidModel<AbstractClientPlayer> shell;

	public AuraLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
		super(parent);
		this.shell = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
			float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		int flags = ClientSorcererState.entityFlags(player.getId());
		// EA zerada: sem casca, só a fumaça do VfxRenderer.
		if ((flags & EntityFlagsPayload.REINFORCE) == 0 || player.isInvisible() || ClientSorcererState.auraTier(player.getId()) == 0) {
			return;
		}
		getParentModel().copyPropertiesTo(shell);
		VertexConsumer vc = buffers.getBuffer(AuraRender.swirl(ageInTicks));
		// Aura que reage ao dano: pisca mais forte e incha um instante quando o jogador leva golpe.
		float hurt = player.hurtTime > 0 && !ClientConfig.reduceMotion ? (player.hurtTime - partialTick) / Math.max(1, player.hurtDuration) : 0f;
		if (hurt > 0f) {
			float k = com.sorcerersandcurses.logic.Easing.outBack(com.sorcerersandcurses.logic.Easing.clamp01(hurt));
			float grow = 1f + 0.07f * k;
			poseStack.pushPose();
			poseStack.scale(grow, 1f + 0.03f * k, grow);
			shell.renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY,
					AuraRender.color(player.getId(), flags, ageInTicks, 1f + 1.2f * hurt * hurt));
			poseStack.popPose();
			return;
		}
		shell.renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, AuraRender.color(player.getId(), flags, ageInTicks, 1f));
	}
}
