package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.CataclysmLogic;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.technique.MeteorEntity;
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
 * Meteoro procedural em camadas: rocha escura irregular (alfa normal), casca de magma girando e halo de calor
 * (aditivos), rastro de fogo em dois cones e brasas/fumaça por tick, com tremor crescendo na chegada. No impacto:
 * clarão branco, bola de fogo (easeOutExpo), dois anéis de choque no chão, jatos de lava e tremor forte pela distância.
 * Coordenadas relativas à câmera; sem alocação por quadro.
 */
public final class MeteorRenderer extends EntityRenderer<MeteorEntity> {
	public MeteorRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0f;
	}

	@Override
	public ResourceLocation getTextureLocation(MeteorEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(MeteorEntity e, Frustum frustum, double camX, double camY, double camZ) {
		return e.shouldRender(camX, camY, camZ) && frustum.isVisible(e.getBoundingBox().inflate(12.0));
	}

	@Override
	public void render(MeteorEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
		double ex = Mth.lerp(partial, e.xo, e.getX());
		double ey = Mth.lerp(partial, e.yo, e.getY());
		double ez = Mth.lerp(partial, e.zo, e.getZ());
		perTick(e, ex, ey, ez);
		float cx = (float) (ex - cam.x), cy = (float) (ey - cam.y), cz = (float) (ez - cam.z);
		pose.pushPose();
		pose.translate(-(ex - cam.x), -(ey - cam.y), -(ez - cam.z));
		Matrix4f m = pose.last().pose();
		float t = e.phaseAge(partial);
		if (e.phase() == MeteorEntity.FALLING) {
			falling(e, buffers, m, cx, cy, cz, t);
		} else {
			impact(e, buffers.getBuffer(VfxRenderTypes.ADDITIVE), m, cx, cy, cz, t);
		}
		pose.popPose();
	}

	private static void falling(MeteorEntity e, MultiBufferSource buffers, Matrix4f m, float cx, float cy, float cz, float t) {
		float s = Easing.outBack(t / 5f) * CataclysmLogic.METEOR_VISUAL_RADIUS;
		if (s <= 0.001f) {
			return;
		}
		Vector3f d = e.dir();
		// Rocha escura (alfa normal, irregular com wobble).
		VfxRenderer.sphere(buffers.getBuffer(VfxRenderTypes.SOFT), m, cx, cy, cz, 0.72f * s, 1f, 0x2A140C, 250, 0.22f, t * 0.25f);
		VertexConsumer vc = buffers.getBuffer(VfxRenderTypes.ADDITIVE);
		float flicker = 1f + 0.07f * Mth.sin(t * 2.1f);
		// Casca de magma girando, halo de calor e núcleo quente na frente da queda.
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.84f * s * flicker, 1f, 0xFF6A1A, 150, 0.2f, -t * 0.6f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 1.5f * s, 1f, 0xFF3A0A, 55, 0.12f, t * 0.4f);
		VfxRenderer.sphere(vc, m, cx + d.x * 0.4f * s, cy + d.y * 0.4f * s, cz + d.z * 0.4f * s, 0.45f * s, 1f, 0xFFE2A0, 170, 0f, 0f);
		// Rastro de fogo: cone externo laranja e interno amarelo-claro, opostos à queda.
		VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 10f, 1.9f * s, 0xFF5A14, 120);
		VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 5.5f, 0.9f * s, 0xFFD27A, 170);
		VfxRenderer.basis(d.x, d.y, d.z);
		VfxRenderer.ringRotated(vc, m, cx, cy, cz, 1.2f * s, 0.12f, t * 0.4f, 0xFF8A3A, 110);
	}

	private static void impact(MeteorEntity e, VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float t) {
		float u = t / CataclysmLogic.METEOR_IMPACT_TICKS;
		if (u >= 1f) {
			return;
		}
		float inv = 1f - u;
		VfxRenderer.sphere(vc, m, cx, cy, cz, 1f + 3f * Easing.outExpo(u * 3f), 1f, 0xFFFFFF, Math.round(255f * Easing.flash(u, 0.07f)), 0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy + 0.5f, cz, 1.5f + 5.5f * Easing.outExpo(u * 1.4f), 0.8f, 0xFF5A14, Math.round(170f * inv * inv),
				0.14f, t * 0.6f);
		VfxRenderer.sphere(vc, m, cx, cy + 0.5f, cz, 1f + 3.5f * Easing.outExpo(u * 1.8f), 0.8f, 0xFFC060, Math.round(140f * inv * inv * inv),
				0.1f, -t * 0.8f);
		VfxRenderer.basis(0f, 1f, 0f);
		for (int k = 0; k < 2; k++) {
			float local = Easing.clamp01((t - 2f * k) / 12f);
			if (local <= 0f || local >= 1f) {
				continue;
			}
			float r = (2f + 1.5f * k) * (1f + 2.6f * Easing.outExpo(local));
			int a = Math.round(220f * (1f - local) * (1f - local));
			VfxRenderer.ring(vc, m, cx, cy + 0.15f, cz, VfxRenderer.ux, VfxRenderer.uy, VfxRenderer.uz, VfxRenderer.vx, VfxRenderer.vy,
					VfxRenderer.vz, r, 0.3f + 0.6f * (1f - local), k == 0 ? 0xFFE0B0 : 0xFF4A10, a);
		}
		if (t < 9f) {
			int seed = e.getId() * 7919 + (int) (t / 2f) * 131;
			VfxRenderer.radialBolts(vc, m, cx, cy + 0.3f, cz, 9, 6f * Easing.outExpo(t / 4f), seed, (int) t, 0.09f, 0xFFB050,
					Math.round(230f * (1f - t / 9f)));
		}
	}

	/** Por tick: brasas e fumaça no rastro, tremor crescendo na chegada; estouro de faíscas e fumaça no impacto. */
	private static void perTick(MeteorEntity e, double x, double y, double z) {
		byte phase = e.phase();
		if (e.clientFxTick == e.tickCount && e.clientFxPhase == phase) {
			return;
		}
		boolean phaseStart = e.clientFxPhase != phase;
		e.clientFxTick = e.tickCount;
		e.clientFxPhase = phase;
		RandomSource rnd = e.getRandom();
		if (phase == MeteorEntity.FALLING) {
			Vector3f d = e.dir();
			for (int i = 0; i < 5; i++) {
				float back = rnd.nextFloat() * 4f;
				VfxRenderer.spawn((float) x - d.x * back + (rnd.nextFloat() - 0.5f), (float) y - d.y * back + (rnd.nextFloat() - 0.5f),
						(float) z - d.z * back + (rnd.nextFloat() - 0.5f), (rnd.nextFloat() - 0.5f) * 0.05f, 0.02f,
						(rnd.nextFloat() - 0.5f) * 0.05f, 0.12f, 0f, 420, i == 0 ? 0xFFE2A0 : 0xFF5A14, VfxRenderer.EMBER);
			}
			VfxRenderer.spawn((float) x - d.x * 2f, (float) y - d.y * 2f, (float) z - d.z * 2f, 0f, 0.03f, 0f, 0.7f, -0.4f, 1300, 0x3A2A22,
					VfxRenderer.SMOKE);
			int left = CataclysmLogic.METEOR_FALL_TICKS - e.tickCount;
			if (left < 10 && left >= 0 && (left & 1) == 0) {
				// Ronco crescendo: o tremor sobe com easeInQuad até o impacto.
				VfxFeel.impact(x, y, z, 1.4f * Easing.inQuad(1f - left / 10f), 48f, 0f, -1, 1f);
			}
			return;
		}
		if (!phaseStart) {
			if (e.tickCount % 3 == 0 && e.phaseAge(0f) < CataclysmLogic.METEOR_IMPACT_TICKS - 6) {
				VfxRenderer.spawn((float) x + (rnd.nextFloat() - 0.5f) * 3f, (float) y + 0.5f, (float) z + (rnd.nextFloat() - 0.5f) * 3f,
						0f, 0.08f, 0f, 1.0f, -0.5f, 1600, 0x2E2420, VfxRenderer.SMOKE);
			}
			return;
		}
		VfxFeel.impact(x, y, z, 6f, 56f, 9f, -1, 1f);
		for (int i = 0; i < 40; i++) {
			float ang = rnd.nextFloat() * Mth.TWO_PI, up = 0.25f + rnd.nextFloat() * 0.6f, out = 0.2f + rnd.nextFloat() * 0.45f;
			VfxRenderer.spawn((float) x, (float) y + 0.3f, (float) z, Mth.cos(ang) * out, up, Mth.sin(ang) * out, 0.12f, 9f, 900,
					i % 4 == 0 ? 0xFFFFFF : i % 2 == 0 ? 0xFFB050 : 0xFF4A10, VfxRenderer.SPARK);
		}
		for (int i = 0; i < 14; i++) {
			VfxRenderer.spawn((float) x + (rnd.nextFloat() - 0.5f) * 5f, (float) y + rnd.nextFloat() * 1.5f,
					(float) z + (rnd.nextFloat() - 0.5f) * 5f, 0f, 0.06f, 0f, 1.1f, -0.5f, 1800, 0x2A2220, VfxRenderer.SMOKE);
		}
	}
}
