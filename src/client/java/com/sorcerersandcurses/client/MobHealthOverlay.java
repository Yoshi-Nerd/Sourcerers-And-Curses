package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MobGrades;
import com.sorcerersandcurses.logic.SkillTree;
import it.unimi.dsi.fastutil.ints.Int2ByteMap;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Leitura Vital (árvore Controle e Leitura): quando o jogador adquire o nó {@link SkillTree#NODE_VITAL_SIGHT},
 * exibe naturalmente barra de vida (com cor dinâmica + HP numérico), Grau colorido, linha de visão e
 * fade suave entre 14 e 20 blocos acima da cabeça de criaturas hostis próximas.
 * Custo zero antes de comprar o nó; zero alocação por quadro via cache circular de texto HP.
 */
public final class MobHealthOverlay {
	private static final double RANGE = 20.0;
	private static final double FADE_START = 14.0;
	private static final double RANGE_SQ = RANGE * RANGE;
	private static final Component[] GRADE_LABELS = new Component[Grade.COUNT];

	// Cache fixo de strings "hp/max" por entidade: só formata quando a vida inteira do mob muda.
	private static final int CACHE_SIZE = 32;
	private static final int[] CACHE_ID = new int[CACHE_SIZE];
	private static final int[] CACHE_HP = new int[CACHE_SIZE];
	private static final int[] CACHE_MAX = new int[CACHE_SIZE];
	private static final String[] CACHE_TXT = new String[CACHE_SIZE];

	static {
		for (int g = 0; g < Grade.COUNT; g++) {
			GRADE_LABELS[g] = Component.translatable("grade.sorcerers." + Grade.KEYS[g]);
		}
		for (int i = 0; i < CACHE_SIZE; i++) {
			CACHE_ID[i] = Integer.MIN_VALUE;
		}
	}

	private MobHealthOverlay() {}

	private static String hpText(int entityId, int hp, int max) {
		int slot = Math.floorMod(entityId, CACHE_SIZE);
		if (CACHE_ID[slot] != entityId || CACHE_HP[slot] != hp || CACHE_MAX[slot] != max || CACHE_TXT[slot] == null) {
			CACHE_ID[slot] = entityId;
			CACHE_HP[slot] = hp;
			CACHE_MAX[slot] = max;
			CACHE_TXT[slot] = hp + "/" + max;
		}
		return CACHE_TXT[slot];
	}

	private static int barColor(float frac) {
		if (frac > 0.6f) {
			return 0x55D975;
		}
		if (frac > 0.3f) {
			return 0xF0C24A;
		}
		return 0xE5484D;
	}

	private static int withAlpha(int rgb, int alpha) {
		return (Mth.clamp(alpha, 8, 255) << 24) | (rgb & 0xFFFFFF);
	}

	public static void render(WorldRenderContext context) {
		if (!ClientSorcererState.hasMobGrades() || !SkillTree.hasVitalSight(ClientSorcererState.mirror())) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		PoseStack pose = context.matrixStack();
		if (level == null || pose == null || mc.player == null || mc.options.hideGui) {
			return;
		}
		Camera camera = context.camera();
		Vec3 cam = camera.getPosition();
		Font font = mc.font;
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);

		for (Int2ByteMap.Entry entry : ClientSorcererState.mobGradeEntries()) {
			byte grade = entry.getByteValue();
			if (!MobGrades.valid(grade)) {
				continue;
			}
			Entity e = level.getEntity(entry.getIntKey());
			if (!(e instanceof LivingEntity mob) || !mob.isAlive() || mob.isInvisible()) {
				continue;
			}
			double distSq = mob.distanceToSqr(mc.player);
			if (distSq > RANGE_SQ || !mc.player.hasLineOfSight(mob)) {
				continue;
			}
			double dist = Math.sqrt(distSq);
			float alphaF = dist <= FADE_START ? 1f : Mth.clamp((float) ((RANGE - dist) / (RANGE - FADE_START)), 0f, 1f);
			int alpha = Math.round(alphaF * 255f);
			if (alpha < 14) {
				continue;
			}

			double x = Mth.lerp(partial, mob.xo, mob.getX()) - cam.x;
			double y = Mth.lerp(partial, mob.yo, mob.getY()) + mob.getBbHeight() + 0.58 - cam.y;
			double z = Mth.lerp(partial, mob.zo, mob.getZ()) - cam.z;

			pose.pushPose();
			pose.translate(x, y, z);
			pose.mulPose(camera.rotation());
			pose.scale(0.022f, -0.022f, 0.022f);

			Matrix4f mat = pose.last().pose();
			// Grau colorido centralizado acima da barra
			Component label = GRADE_LABELS[grade];
			float lx = -font.width(label) * 0.5f;
			font.drawInBatch(label, lx, -10f, withAlpha(MobGrades.color(grade), alpha), true, mat, buffers,
					Font.DisplayMode.NORMAL, withAlpha(0x000000, Math.round(alpha * 0.38f)), 0xF000F0);

			// Barra de vida dinâmica (verde > 60%, amarela 30-60%, vermelha < 30%)
			float maxHp = Math.max(1f, mob.getMaxHealth());
			float curHp = Mth.clamp(mob.getHealth(), 0f, maxHp);
			float frac = curHp / maxHp;
			float halfW = 22f;
			float top = 0f;
			float bot = 4f;
			VertexConsumer vc = buffers.getBuffer(RenderType.gui());
			if (ClientConfig.anime()) {
				// Estilo novo: pincelada de tinta com bordas irregulares (ruído fixo) e cauda afinando.
				int ink = withAlpha(0x070508, Math.round(alpha * 0.86f));
				for (int i = -4; i < 52; i += 4) {
					float taper = i > 44 ? (i - 44) * 0.25f : i < 0 ? -i * 0.25f : 0f;
					float t0 = top - 2f + (com.sorcerersandcurses.client.gui.Ui.noise(i + 3) & 1) + taper;
					float b0 = bot + 2f - (com.sorcerersandcurses.client.gui.Ui.noise(i * 3 + 1) & 1) - taper;
					quad(vc, mat, -halfW - 2f + i, t0, -halfW + 2f + i, b0, ink);
				}
				quad(vc, mat, -halfW, top, halfW, bot, withAlpha(0x1C161C, Math.round(alpha * 0.9f)));
				quad(vc, mat, -halfW, top - 2f, halfW - 6f, top - 1.5f, withAlpha(0xF4F0E8, Math.round(alpha * 0.7f)));
			} else {
				quad(vc, mat, -halfW - 1f, top - 1f, halfW + 1f, bot + 1f, withAlpha(0x100C16, Math.round(alpha * 0.72f)));
				quad(vc, mat, -halfW, top, halfW, bot, withAlpha(0x2A1A20, Math.round(alpha * 0.82f)));
			}
			float fillRight = -halfW + (halfW * 2f) * frac;
			if (fillRight > -halfW) {
				quad(vc, mat, -halfW, top, fillRight, bot, withAlpha(barColor(frac), alpha));
			}

			// HP numérico discreto abaixo da barra quando o mob está a <= 15 blocos
			if (dist <= 15.0) {
				String hp = hpText(mob.getId(), Math.max(1, Mth.ceil(curHp)), Math.max(1, Mth.ceil(maxHp)));
				pose.pushPose();
				pose.translate(0f, 5.5f, 0f);
				pose.scale(0.68f, 0.68f, 1f);
				font.drawInBatch(hp, -font.width(hp) * 0.5f, 0f, withAlpha(0xEAE4DC, alpha), true, pose.last().pose(), buffers,
						Font.DisplayMode.NORMAL, 0, 0xF000F0);
				pose.popPose();
			}
			pose.popPose();
		}
		buffers.endBatch();
	}

	private static void quad(VertexConsumer vc, Matrix4f mat, float x0, float y0, float x1, float y1, int argb) {
		int a = (argb >>> 24) & 0xFF;
		int r = (argb >>> 16) & 0xFF;
		int g = (argb >>> 8) & 0xFF;
		int b = argb & 0xFF;
		vc.addVertex(mat, x0, y1, 0f).setColor(r, g, b, a);
		vc.addVertex(mat, x1, y1, 0f).setColor(r, g, b, a);
		vc.addVertex(mat, x1, y0, 0f).setColor(r, g, b, a);
		vc.addVertex(mat, x0, y0, 0f).setColor(r, g, b, a);
	}
}
