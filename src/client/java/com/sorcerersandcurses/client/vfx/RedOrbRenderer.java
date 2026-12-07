package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.logic.LimitlessOrbLogic;
import com.sorcerersandcurses.technique.RedOrbEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Vermelho procedural em camadas: orbe compacto com núcleo branco incandescente e aura vermelha intensa (aditivo).
 * Na carga cresce com easeOutBack e dá um FOV kick leve; no voo deixa um rastro de energia (cone + partículas); no
 * impacto, clarão branco, esfera vermelha de choque, raios e 3 anéis de onda de choque em planos diferentes abrindo
 * com easeOutExpo, com tremor forte proporcional à distância. Coordenadas relativas à câmera; sem alocação por quadro.
 */
public final class RedOrbRenderer extends EntityRenderer<RedOrbEntity> {
	private static final float HALF = RedOrbEntity.SIZE * 0.5f;

	public RedOrbRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0f;
	}

	@Override
	public ResourceLocation getTextureLocation(RedOrbEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(RedOrbEntity e, Frustum frustum, double camX, double camY, double camZ) {
		return e.shouldRender(camX, camY, camZ) && frustum.isVisible(e.getBoundingBox().inflate(10.0));
	}

	@Override
	public void render(RedOrbEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
		double ex = Mth.lerp(partial, e.xo, e.getX());
		double ey = Mth.lerp(partial, e.yo, e.getY());
		double ez = Mth.lerp(partial, e.zo, e.getZ());
		perTick(e, ex, ey + HALF, ez);
		float cx = (float) (ex - cam.x), cy = (float) (ey + HALF - cam.y), cz = (float) (ez - cam.z);
		pose.pushPose();
		pose.translate(-(ex - cam.x), -(ey - cam.y), -(ez - cam.z));
		Matrix4f m = pose.last().pose();
		VertexConsumer vc = buffers.getBuffer(VfxRenderTypes.ADDITIVE);
		float t = e.phaseAge(partial);
		switch (e.phase()) {
			case RedOrbEntity.CHARGING -> orb(vc, m, cx, cy, cz, Easing.outBack(t / LimitlessOrbLogic.RED_CHARGE_TICKS), t);
			case RedOrbEntity.FLYING -> {
				Vector3f d = e.dir();
				VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 4.5f, 0.42f, 0xFF3A1A, 120);
				VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 2.2f, 0.18f, 0xFFD2C0, 150);
				orb(vc, m, cx, cy, cz, 1f, t);
			}
			default -> impact(e, vc, m, cx, cy, cz, t);
		}
		pose.popPose();
	}

	/** Orbe: núcleo branco incandescente, aura vermelha ondulando e halo. */
	private static void orb(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float s, float t) {
		if (s <= 0.001f) {
			return;
		}
		float flicker = 1f + 0.08f * Mth.sin(t * 2.3f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.2f * s, 1f, 0xFFFFFF, 255, 0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.3f * s, 1f, 0xFFE0D0, 200, 0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.46f * s * flicker, 1f, 0xFF2A14, 185, 0.12f, t * 0.9f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.78f * s, 1f, 0xFF4A2A, 60, 0.1f, -t * 0.6f);
	}

	/** Impacto: clarão, esfera de choque, raios e 3 anéis em planos diferentes (easeOutExpo). */
	private static void impact(RedOrbEntity e, VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float t) {
		float u = t / LimitlessOrbLogic.RED_IMPACT_TICKS;
		if (u >= 1f) {
			return;
		}
		float inv = 1f - u;
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.6f + 1.6f * Easing.outExpo(u * 3f), 1f, 0xFFFFFF, Math.round(255f * Easing.flash(u, 0.08f)),
				0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 1f + 3.2f * Easing.outExpo(u * 1.6f), 1f, 0xFF2A14, Math.round(130f * inv * inv), 0.08f, t);
		if (t < 6f) {
			int seed = e.getId() * 4099 + (int) (t / 2f) * 311;
			VfxRenderer.radialBolts(vc, m, cx, cy, cz, 7, 4.5f * Easing.outExpo(t / 3f), seed, (int) t, 0.07f, 0xFFB09A,
					Math.round(230f * (1f - t / 6f)));
		}
		Vector3f d = e.dir();
		for (int k = 0; k < 3; k++) {
			float r = LimitlessOrbLogic.shockRingRadius(k, t);
			if (r <= 0f) {
				continue;
			}
			float local = Easing.clamp01((t - 2f * k) / 10f);
			int a = Math.round(230f * (1f - local) * (1f - local));
			int rgb = k == 0 ? 0xFFF0E8 : 0xFF3A20;
			float thick = 0.25f + 0.55f * (1f - local);
			switch (k) {
				case 0 -> VfxRenderer.basis(d.x, d.y, d.z); // perpendicular ao disparo
				case 1 -> VfxRenderer.basis(0f, 1f, 0f); // chão
				default -> { // inclinado
					float il = Mth.invSqrt(d.z * d.z + 0.49f + d.x * d.x);
					VfxRenderer.basis(d.z * il, 0.7f * il, -d.x * il);
				}
			}
			VfxRenderer.ring(vc, m, cx, cy, cz, VfxRenderer.ux, VfxRenderer.uy, VfxRenderer.uz, VfxRenderer.vx, VfxRenderer.vy,
					VfxRenderer.vz, r, thick, rgb, a);
		}
	}

	/** Por tick: FOV kick na carga e no disparo, rastro de brasas no voo, tremor forte + estouro no impacto. */
	private static void perTick(RedOrbEntity e, double x, double y, double z) {
		byte phase = e.phase();
		if (e.clientFxTick == e.tickCount && e.clientFxPhase == phase) {
			return;
		}
		boolean phaseStart = e.clientFxPhase != phase;
		e.clientFxTick = e.tickCount;
		e.clientFxPhase = phase;
		RandomSource rnd = e.getRandom();
		Vector3f d = e.dir();
		switch (phase) {
			case RedOrbEntity.CHARGING -> {
				if (phaseStart) {
					VfxFeel.impact(x, y, z, 0f, 6f, 2.5f, -1, 1f);
				}
				// Faíscas vermelhas sendo sugadas para o orbe.
				float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 2f - 1f, nz = rnd.nextFloat() * 2f - 1f;
				float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
				nx /= l;
				ny /= l;
				nz /= l;
				VfxRenderer.spawn((float) x + nx * 0.9f, (float) y + ny * 0.9f, (float) z + nz * 0.9f, -nx * 0.09f, -ny * 0.09f,
						-nz * 0.09f, 0.05f, 0f, 220, 0xFF3A20, VfxRenderer.SPARK);
			}
			case RedOrbEntity.FLYING -> {
				if (phaseStart) {
					VfxFeel.impact(x, y, z, 0.6f, 8f, 5f, -1, 1f);
				}
				// Rastro: brasas ao longo do último trecho.
				for (int i = 0; i < 4; i++) {
					float back = rnd.nextFloat() * LimitlessOrbLogic.RED_SPEED;
					VfxRenderer.spawn((float) x - d.x * back, (float) y - d.y * back, (float) z - d.z * back,
							(rnd.nextFloat() - 0.5f) * 0.04f, (rnd.nextFloat() - 0.5f) * 0.04f, (rnd.nextFloat() - 0.5f) * 0.04f,
							0.07f, 0f, 320, i == 0 ? 0xFFE0D0 : 0xFF3A1A, VfxRenderer.EMBER);
				}
			}
			default -> {
				if (!phaseStart) {
					return;
				}
				VfxFeel.impact(x, y, z, 5f, 44f, 8f, -1, 1f);
				for (int i = 0; i < 32; i++) {
					float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 2f - 1f, nz = rnd.nextFloat() * 2f - 1f;
					float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
					VfxRenderer.spawn((float) x, (float) y, (float) z, nx / l * 0.6f, ny / l * 0.6f, nz / l * 0.6f, 0.1f, 4f, 560,
							i % 4 == 0 ? 0xFFFFFF : 0xFF3A20, VfxRenderer.SPARK);
				}
				for (int i = 0; i < 10; i++) {
					VfxRenderer.spawn((float) x + (rnd.nextFloat() - 0.5f) * 3f, (float) y + (rnd.nextFloat() - 0.5f) * 2f,
							(float) z + (rnd.nextFloat() - 0.5f) * 3f, 0f, 0.04f, 0f, 0.5f, -0.6f, 1100, 0x3A2A2A, VfxRenderer.SMOKE);
				}
			}
		}
	}
}
