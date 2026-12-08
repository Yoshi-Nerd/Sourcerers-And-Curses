package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcerersandcurses.technique.GeoFxEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Renderer GeckoLib dos efeitos GeoFxEntity: o modelo, a animação e a textura (com glowmask) vêm do índice sincronizado. */
public final class GeoFxRenderer extends GeoEntityRenderer<GeoFxEntity> {
	public GeoFxRenderer(EntityRendererProvider.Context context) {
		super(context, new Model());
		this.shadowRadius = 0.0f;
		// Energia amaldiçoada emissiva: textures/fx/<id>_glowmask.png (todo modelo de efeito tem o seu).
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}

	@Override
	public void render(GeoFxEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
			MultiBufferSource bufferSource, int packedLight) {
		float s = entity.scale();
		poseStack.pushPose();
		poseStack.scale(s, s, s);
		super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
		poseStack.popPose();
	}

	private static final class Model extends GeoModel<GeoFxEntity> {
		@Override
		public ResourceLocation getModelResource(GeoFxEntity entity) {
			return GeoFxEntity.geo(entity.modelId());
		}

		@Override
		public ResourceLocation getTextureResource(GeoFxEntity entity) {
			return GeoFxEntity.texture(entity.modelId());
		}

		@Override
		public ResourceLocation getAnimationResource(GeoFxEntity entity) {
			return GeoFxEntity.animation(entity.modelId());
		}
	}
}
