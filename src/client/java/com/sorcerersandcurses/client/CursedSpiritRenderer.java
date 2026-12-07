package com.sorcerersandcurses.client;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Renderer das 5 variantes de Espírito Amaldiçoado (Errante, Elite Marcada, Portador de Dedo, Mahito e Hanami). */
public final class CursedSpiritRenderer extends HumanoidMobRenderer<CursedSpiritEntity, HumanoidModel<CursedSpiritEntity>> {
	private static final ResourceLocation[] TEXTURES = {
			SorcerersMod.id("textures/entity/curse_lesser.png"),
			SorcerersMod.id("textures/entity/curse_elite.png"),
			SorcerersMod.id("textures/entity/curse_finger_bearer.png"),
			SorcerersMod.id("textures/entity/curse_mahito.png"),
			SorcerersMod.id("textures/entity/curse_hanami.png")
	};

	public CursedSpiritRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(CursedSpiritEntity entity) {
		int v = entity.variant();
		return TEXTURES[Math.max(0, Math.min(TEXTURES.length - 1, v))];
	}
}
