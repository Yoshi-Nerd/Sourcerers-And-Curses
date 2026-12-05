package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Boneco de Treino: modelo humanoide de braços abertos (espantalho) com textura de palha e madeira, e o
 * painel de dano acima da cabeça (último, máximo, total, DPS de 5 s). Os textos só são remontados
 * quando um valor muda (cache no próprio renderer, por entidade da última vez desenhada).
 */
public final class TrainingDummyRenderer extends MobRenderer<TrainingDummyEntity, HumanoidModel<TrainingDummyEntity>> {
	private static final ResourceLocation TEXTURE = SorcerersMod.id("textures/entity/training_dummy.png");
	private static final double PANEL_RANGE_SQ = 20 * 20;
	private static final int LINES = 4;
	private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFC85A, 0xFF9FE3FF, 0xFFFF7A6B};

	/** Cache por boneco: id da entidade e os valores com que os textos foram montados. */
	private int cachedId = -1;
	private final float[] cachedValue = new float[LINES];
	private final Component[] text = new Component[LINES];
	private final int[] width = new int[LINES];

	public TrainingDummyRenderer(EntityRendererProvider.Context context) {
		super(context, new ScarecrowModel(context.bakeLayer(ModelLayers.ZOMBIE)), 0.4f);
	}

	@Override
	public ResourceLocation getTextureLocation(TrainingDummyEntity entity) {
		return TEXTURE;
	}

	@Override
	protected boolean shouldShowName(TrainingDummyEntity entity) {
		return false;
	}

	@Override
	public void render(TrainingDummyEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
		super.render(entity, yaw, partialTick, pose, buffers, light);
		if (entityRenderDispatcher.distanceToSqr(entity) > PANEL_RANGE_SQ) {
			return;
		}
		Font font = getFont();
		refresh(entity, font);
		pose.pushPose();
		pose.translate(0, entity.getBbHeight() + 0.55, 0);
		pose.mulPose(entityRenderDispatcher.cameraOrientation());
		pose.scale(0.022f, -0.022f, 0.022f);
		Matrix4f matrix = pose.last().pose();
		int background = 0x50000000;
		for (int i = 0; i < LINES; i++) {
			float y = (i - LINES) * 10f;
			font.drawInBatch(text[i], -width[i] / 2f, y, COLORS[i], false, matrix, buffers, Font.DisplayMode.NORMAL, background, light);
		}
		pose.popPose();
	}

	private void refresh(TrainingDummyEntity e, Font font) {
		float last = e.lastHit(), max = e.maxHit(), total = e.totalDamage(), dps = e.dps();
		if (cachedId == e.getId() && cachedValue[0] == last && cachedValue[1] == max && cachedValue[2] == total
				&& cachedValue[3] == dps) {
			return;
		}
		cachedId = e.getId();
		cachedValue[0] = last;
		cachedValue[1] = max;
		cachedValue[2] = total;
		cachedValue[3] = dps;
		text[0] = Component.translatable("screen.sorcerers.dummy.last", fmt(last));
		text[1] = Component.translatable("screen.sorcerers.dummy.max", fmt(max));
		text[2] = Component.translatable("screen.sorcerers.dummy.total", fmt(total));
		text[3] = Component.translatable("screen.sorcerers.dummy.dps", fmt(dps));
		for (int i = 0; i < LINES; i++) {
			width[i] = font.width(text[i]);
		}
	}

	private static String fmt(float v) {
		return String.format(java.util.Locale.ROOT, "%.1f", v);
	}

	/** Humanoide parado de braços abertos. */
	private static final class ScarecrowModel extends HumanoidModel<TrainingDummyEntity> {
		ScarecrowModel(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(TrainingDummyEntity e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
			super.setupAnim(e, 0f, 0f, 0f, 0f, 0f);
			rightArm.xRot = 0f;
			leftArm.xRot = 0f;
			rightArm.zRot = 1.45f;
			leftArm.zRot = -1.45f;
			rightLeg.xRot = 0f;
			leftLeg.xRot = 0f;
			head.zRot = 0.12f;
			// Balança um pouco ao levar golpe.
			float wobble = e.hurtTime > 0 ? (float) Math.sin(e.hurtTime * 1.6f) * 0.08f * e.hurtTime / 10f : 0f;
			body.zRot = wobble;
			head.zRot += wobble;
		}
	}
}
