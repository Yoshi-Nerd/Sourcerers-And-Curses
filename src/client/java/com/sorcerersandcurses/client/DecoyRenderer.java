package com.sorcerersandcurses.client;

import com.sorcerersandcurses.technique.DecoyEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Clone do Espelho Partido: modelo de jogador com a pele do dono (busca pelo id sincronizado). */
public final class DecoyRenderer extends LivingEntityRenderer<DecoyEntity, PlayerModel<DecoyEntity>> {
	public DecoyRenderer(EntityRendererProvider.Context context) {
		super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(DecoyEntity decoy) {
		Entity owner = decoy.level().getEntity(decoy.ownerId());
		if (owner instanceof AbstractClientPlayer player) {
			return player.getSkin().texture();
		}
		return DefaultPlayerSkin.getDefaultTexture();
	}

	@Override
	protected boolean shouldShowName(DecoyEntity decoy) {
		return false;
	}
}
