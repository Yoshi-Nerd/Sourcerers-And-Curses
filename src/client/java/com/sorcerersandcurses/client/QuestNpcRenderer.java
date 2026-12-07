package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.quest.QuestNpcEntity;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * NPCs da Escola Jujutsu: skins 64x64 canônicas + marcador "!" dourado (história principal)
 * ou "!" AZUL (missão secundária desbloqueada / pronta para entregar).
 */
public final class QuestNpcRenderer extends HumanoidMobRenderer<QuestNpcEntity, HumanoidModel<QuestNpcEntity>> {
	/** Oculta nameplate e "!" ao renderizar o retrato 3D dentro da tela de diálogo. */
	public static boolean hideLabelsInGui;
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
	private static final Component QUEST_MARK = Component.literal("!");
	private static final int MAIN_MARK_COLOR = 0xFFFFD43B; // Dourado = Missão Principal
	private static final int SIDE_MARK_COLOR = 0xFF4CC9FF; // Azul = Missão Secundária / Side-Quest
	private static final int RENEGADE_MARK_COLOR = 0xFFB04CFF; // Roxo = trabalho da Facção Renegada (Karma baixo)

	public QuestNpcRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(QuestNpcEntity entity) {
		return TEXTURES[Math.min(entity.role(), TEXTURES.length - 1)];
	}

	@Override
	protected boolean shouldShowName(QuestNpcEntity entity) {
		return !hideLabelsInGui && super.shouldShowName(entity);
	}

	@Override
	public void render(QuestNpcEntity entity, float yaw, float partialTick, PoseStack poseStack,
			MultiBufferSource buffer, int packedLight) {
		super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
		if (hideLabelsInGui) {
			return;
		}
		boolean mainMark = ClientQuestState.wantsTalkWith(entity.role());
		boolean sideMark = !mainMark && ClientSorcererState.npcHasSideMarker(entity.role());
		if (!mainMark && !sideMark) {
			return;
		}
		if (entityRenderDispatcher.distanceToSqr(entity) > 48.0 * 48.0) {
			return;
		}
		float bob = Mth.sin(Util.getMillis() * 0.005f) * 0.12f;
		poseStack.pushPose();
		poseStack.translate(0.0, entity.getBbHeight() + 0.92f + bob, 0.0);
		poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
		poseStack.scale(0.055f, -0.055f, 0.055f);
		Font font = getFont();
		float x = -font.width(QUEST_MARK) / 2.0f;
		int color = mainMark ? MAIN_MARK_COLOR : Quests.isRenegade(entity.role()) ? RENEGADE_MARK_COLOR : SIDE_MARK_COLOR;
		font.drawInBatch(QUEST_MARK, x, 0f, color, true,
				poseStack.last().pose(), buffer, Font.DisplayMode.NORMAL, 0x70000000, 0xF000F0);
		poseStack.popPose();
	}
}
