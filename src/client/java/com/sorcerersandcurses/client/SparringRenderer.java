package com.sorcerersandcurses.client;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.quest.SparringEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Renderer dos parceiros de Sparring na Escola Jujutsu (reaproveita as skins 64×64 dos NPCs). */
public final class SparringRenderer extends HumanoidMobRenderer<SparringEntity, HumanoidModel<SparringEntity>> {

	private final HumanoidModel<SparringEntity> wideModel;
	private final HumanoidModel<SparringEntity> slimModel;

	public SparringRenderer(EntityRendererProvider.Context context) {
		super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
		this.wideModel = this.model;
		this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
	}

	@Override
	public void render(SparringEntity entity, float yaw, float partialTick, com.mojang.blaze3d.vertex.PoseStack poseStack,
			net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
		this.model = NpcSkins.slim(entity.role()) ? slimModel : wideModel;
		super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
	}

	@Override
	public ResourceLocation getTextureLocation(SparringEntity entity) {
		return NpcSkins.texture(entity.role());
	}
}
