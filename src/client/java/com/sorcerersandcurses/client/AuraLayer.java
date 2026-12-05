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
		if ((flags & EntityFlagsPayload.REINFORCE) == 0 || player.isInvisible()) {
			return;
		}
		getParentModel().copyPropertiesTo(shell);
		VertexConsumer vc = buffers.getBuffer(AuraRender.swirl(ageInTicks));
		shell.renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, AuraRender.color(flags, ageInTicks, 1f));
	}
}
