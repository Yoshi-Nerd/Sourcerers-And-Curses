package com.sorcerersandcurses.client;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.quest.SparringEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Renderer dos parceiros de Sparring na Escola Jujutsu (reaproveita as skins 64×64 dos NPCs). */
public final class SparringRenderer extends HumanoidMobRenderer<SparringEntity, HumanoidModel<SparringEntity>> {
	private static final ResourceLocation[] TEXTURES = {
			SorcerersMod.id("textures/entity/npc_mentor.png"),
			SorcerersMod.id("textures/entity/npc_principal.png"),
			SorcerersMod.id("textures/entity/npc_barrier_master.png"),
			SorcerersMod.id("textures/entity/npc_rct_master.png"),
			SorcerersMod.id("textures/entity/npc_domain_master.png"),
			SorcerersMod.id("textures/entity/npc_megumi.png"),
			SorcerersMod.id("textures/entity/npc_nobara.png"),
			SorcerersMod.id("textures/entity/npc_yuji.png"),
			SorcerersMod.id("textures/entity/npc_maki.png"),
			SorcerersMod.id("textures/entity/npc_toge.png"),
			SorcerersMod.id("textures/entity/npc_panda.png"),
			SorcerersMod.id("textures/entity/npc_nanami.png"),
			SorcerersMod.id("textures/entity/npc_ijichi.png"),
			SorcerersMod.id("textures/entity/npc_junpei.png"),
			SorcerersMod.id("textures/entity/npc_kurogane.png"),
			SorcerersMod.id("textures/entity/npc_nezumi.png"),
			SorcerersMod.id("textures/entity/npc_todo.png"),
			SorcerersMod.id("textures/entity/npc_mai.png"),
			SorcerersMod.id("textures/entity/npc_kamo.png"),
			SorcerersMod.id("textures/entity/npc_miwa.png")
	};

	public SparringRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(SparringEntity entity) {
		int r = entity.role();
		return TEXTURES[Math.max(0, Math.min(TEXTURES.length - 1, r))];
	}
}
