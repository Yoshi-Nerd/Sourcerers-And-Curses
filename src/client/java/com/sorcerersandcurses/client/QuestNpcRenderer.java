package com.sorcerersandcurses.client;

import com.sorcerersandcurses.quest.QuestNpcEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** NPC de missão: modelo humano com uma das peles padrão do jogo, uma por papel (mentor, diretor). */
public final class QuestNpcRenderer extends HumanoidMobRenderer<QuestNpcEntity, HumanoidModel<QuestNpcEntity>> {
	private static final ResourceLocation[] TEXTURES = {
			ResourceLocation.withDefaultNamespace("textures/entity/player/wide/kai.png"),
			ResourceLocation.withDefaultNamespace("textures/entity/player/wide/makena.png")};

	public QuestNpcRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(QuestNpcEntity entity) {
		return TEXTURES[Math.min(entity.role(), TEXTURES.length - 1)];
	}
}
