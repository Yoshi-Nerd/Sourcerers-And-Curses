package com.sorcerersandcurses.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Peças compartilhadas da aura do reforço (corpo, braço e arma em primeira pessoa).
 *
 * O {@link RenderType#energySwirl} cria um RenderType novo a cada chamada; aqui os deslocamentos da
 * textura são quantizados em {@link #STEPS} passos e criados uma vez só, então desenhar a aura não aloca.
 */
public final class AuraRender {
	public static final ResourceLocation TEXTURE = SorcerersMod.id("textures/entity/aura.png");
	public static final int BLUE = 0x4FA8FF;
	public static final int RED = 0xFF4A3A;
	public static final int PURPLE = 0x9B4DFF;
	public static final int TONE_BLUE = 0;
	public static final int TONE_RED = 1;
	public static final int TONE_PURPLE = 2;

	/** Tom da aura pelas flags: roxo (Maldição Desperta) > vermelho (Grau 4) > azul. */
	public static int tone(int flags) {
		if ((flags & EntityFlagsPayload.PURPLE_AURA) != 0) {
			return TONE_PURPLE;
		}
		return (flags & EntityFlagsPayload.RED_AURA) != 0 ? TONE_RED : TONE_BLUE;
	}

	private static final int[] TONE_RGB = {BLUE, RED, PURPLE};
	private static final int STEPS = 64;
	private static final RenderType[] SWIRL = new RenderType[STEPS];

	private AuraRender() {}

	/** RenderType da aura com a textura rolando conforme o tempo (ticks com fração). */
	public static RenderType swirl(float ageInTicks) {
		int i = Math.floorMod((int) (ageInTicks * 0.012f * STEPS), STEPS);
		RenderType t = SWIRL[i];
		if (t == null) {
			float u = i / (float) STEPS;
			t = RenderType.energySwirl(TEXTURE, u, (u * 0.7f) % 1f);
			SWIRL[i] = t;
		}
		return t;
	}

	/** Cor ARGB da aura com pulso (render aditivo: a cor é a intensidade). */
	public static int color(int flags, float ageInTicks, float strength) {
		float pulse = (0.75f + 0.25f * Mth.sin(ageInTicks * 0.25f)) * strength;
		int rgb = TONE_RGB[tone(flags)];
		int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * pulse));
		int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * pulse));
		int b = Math.min(255, Math.round((rgb & 0xFF) * pulse));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static final VertexConsumer NOOP = new VertexConsumer() {
		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}
	};

	// ---------- Itens em primeira pessoa: redesenha o modelo do item com a aura ----------
	private static MultiBufferSource target;
	private static RenderType itemType;
	private static final TintedConsumer TINTED = new TintedConsumer();
	/** Qualquer RenderType pedido pelo ItemRenderer vira a aura, com a cor trocada pela da aura. */
	public static final MultiBufferSource ITEM_BUFFERS = type -> isGlint(type) ? NOOP : TINTED.wrap(target.getBuffer(itemType));

	/** O brilho de encantamento vem junto num VertexMultiConsumer; mandar os dois para o mesmo buffer quebraria os vértices. */
	private static boolean isGlint(RenderType type) {
		return type == RenderType.glint() || type == RenderType.glintTranslucent() || type == RenderType.entityGlint()
				|| type == RenderType.entityGlintDirect() || type == RenderType.armorEntityGlint();
	}


	public static MultiBufferSource itemBuffers(MultiBufferSource buffers, float ageInTicks, int argb) {
		target = buffers;
		itemType = swirl(ageInTicks);
		TINTED.r = (argb >> 16) & 0xFF;
		TINTED.g = (argb >> 8) & 0xFF;
		TINTED.b = argb & 0xFF;
		return ITEM_BUFFERS;
	}

	/** Repassa os vértices trocando a cor e forçando luz cheia. Uma instância só, reaproveitada. */
	private static final class TintedConsumer implements VertexConsumer {
		private VertexConsumer delegate;
		int r;
		int g;
		int b;

		VertexConsumer wrap(VertexConsumer d) {
			this.delegate = d;
			return this;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			delegate.addVertex(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setColor(int red, int green, int blue, int alpha) {
			delegate.setColor(r, g, b, 255);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			delegate.setUv(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			delegate.setUv1(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			delegate.setUv2(0xF0, 0xF0);
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			delegate.setNormal(x, y, z);
			return this;
		}
	}
}
