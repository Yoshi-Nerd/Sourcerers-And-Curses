package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcerersandcurses.net.DamageNumberPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Números de dano flutuantes (vermelhos) no mundo, voltados para a câmera.
 *
 * Pool fixo de {@link #CAPACITY} entradas em arrays primitivos; o texto é montado uma vez quando o pacote
 * chega. Por quadro só há aritmética e as chamadas de desenho das entradas vivas.
 */
public final class DamageNumbers {
	private static final int CAPACITY = 32;
	private static final long LIFE_MS = 950L;

	private static final float[] X = new float[CAPACITY];
	private static final float[] Y = new float[CAPACITY];
	private static final float[] Z = new float[CAPACITY];
	private static final float[] DRIFT = new float[CAPACITY];
	private static final byte[] STYLE = new byte[CAPACITY];
	private static final long[] START = new long[CAPACITY];
	private static final FormattedCharSequence[] TEXT = new FormattedCharSequence[CAPACITY];
	private static final int[] WIDTH = new int[CAPACITY];
	private static int next;
	private static int alive;

	private DamageNumbers() {}

	public static void add(DamageNumberPayload p) {
		Minecraft mc = Minecraft.getInstance();
		int i = next;
		next = (next + 1) % CAPACITY;
		float amount = p.amount();
		String text = amount >= 10f ? Integer.toString(Math.round(amount)) : String.format("%.1f", amount);
		if (p.style() == DamageNumberPayload.IMPACT) {
			text = text + "!";
		}
		TEXT[i] = Component.literal(text).getVisualOrderText();
		WIDTH[i] = mc.font.width(TEXT[i]);
		X[i] = p.x();
		Y[i] = p.y();
		Z[i] = p.z();
		// Leve desvio lateral para números seguidos não se sobreporem.
		DRIFT[i] = ((i * 37) % 11 - 5) * 0.05f;
		STYLE[i] = p.style();
		START[i] = Util.getMillis();
		alive = CAPACITY;
		ClientImpact.onHit(p.style());
		CombatExtras.onDamage(p);
	}

	private static int color(byte style) {
		return switch (style) {
			case DamageNumberPayload.IMPACT -> 0xFFD23F;
			case DamageNumberPayload.CRIT -> 0xFF8A2A;
			case DamageNumberPayload.HEAVY -> 0xFF2A2A;
			case DamageNumberPayload.WEAK -> 0xB07878;
			default -> 0xFF4545;
		};
	}

	private static float size(byte style) {
		return switch (style) {
			case DamageNumberPayload.IMPACT -> 2.0f;
			case DamageNumberPayload.CRIT -> 1.45f;
			case DamageNumberPayload.HEAVY -> 1.35f;
			case DamageNumberPayload.WEAK -> 0.85f;
			default -> 1.0f;
		};
	}

	/** WorldRenderEvents.AFTER_ENTITIES. */
	public static void render(WorldRenderContext context) {
		if (alive == 0) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack pose = context.matrixStack();
		if (pose == null) {
			return;
		}
		Camera camera = context.camera();
		Vec3 cam = camera.getPosition();
		Font font = mc.font;
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		long now = Util.getMillis();
		int live = 0;
		for (int i = 0; i < CAPACITY; i++) {
			if (TEXT[i] == null) {
				continue;
			}
			float t = (now - START[i]) / (float) LIFE_MS;
			if (t >= 1f) {
				TEXT[i] = null;
				continue;
			}
			live++;
			// Sobe desacelerando; estoura no começo e some no fim.
			float rise = 0.9f * (1f - (1f - t) * (1f - t));
			float pop = t < 0.12f ? 1f + (0.12f - t) / 0.12f * 0.7f : 1f;
			float alpha = t < 0.65f ? 1f : 1f - (t - 0.65f) / 0.35f;
			int a = Mth.clamp(Math.round(alpha * 255f), 8, 255);
			float scale = 0.026f * size(STYLE[i]) * pop;

			pose.pushPose();
			pose.translate(X[i] + DRIFT[i] * t - cam.x, Y[i] + rise - cam.y, Z[i] - cam.z);
			pose.mulPose(camera.rotation());
			pose.scale(scale, -scale, scale);
			int rgb = color(STYLE[i]);
			int outline = (a << 24) | 0x1A0000;
			font.drawInBatch8xOutline(TEXT[i], -WIDTH[i] / 2f, 0f, (a << 24) | rgb, outline, pose.last().pose(), buffers,
					0xF000F0);
			pose.popPose();
		}
		buffers.endBatch();
		alive = live;
	}

	public static void clear() {
		for (int i = 0; i < CAPACITY; i++) {
			TEXT[i] = null;
		}
		alive = 0;
	}
}
