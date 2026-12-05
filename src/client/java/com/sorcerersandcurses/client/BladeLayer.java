package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Braço-Lâmina (Forma Mutável) em terceira pessoa: uma lâmina de carne sai do braço principal, visível
 * para todos (flag BLADE). Quando a flag está desligada, custa uma leitura de int por jogador.
 */
public final class BladeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static ItemStack blade;
	private final ItemInHandRenderer items;

	public BladeLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ItemInHandRenderer items) {
		super(parent);
		this.items = items;
	}

	/** A pilha da lâmina, criada uma vez (os itens já estão registrados quando o jogo desenha). */
	public static ItemStack stack() {
		if (blade == null) {
			blade = new ItemStack(SorcererItems.FLESH_BLADE);
		}
		return blade;
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
			float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		if ((ClientSorcererState.entityFlags(player.getId()) & EntityFlagsPayload.BLADE) == 0 || player.isInvisible()) {
			return;
		}
		HumanoidArm arm = player.getMainArm();
		boolean left = arm == HumanoidArm.LEFT;
		pose.pushPose();
		getParentModel().translateToHand(arm, pose);
		pose.mulPose(Axis.XP.rotationDegrees(-90f));
		pose.mulPose(Axis.YP.rotationDegrees(180f));
		// A lâmina nasce do punho e segue o antebraço, um pouco maior que uma espada.
		pose.translate((left ? -1f : 1f) / 16f, 0.125f, -0.55f);
		pose.scale(1.15f, 1.15f, 1.15f);
		items.renderItem(player, stack(), left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
				left, pose, buffers, light);
		pose.popPose();
	}
}
