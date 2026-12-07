package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.CataclysmLogic;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.technique.FugaArrowEntity;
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
 * Fuga procedural em camadas: na carga, um arco de chamas (anel perpendicular) e a flecha crescendo na mão com
 * easeOutBack; no voo, flecha de núcleo branco-amarelo com chama laranja e rastro em dois cones; no impacto, clarão,
 * bola de fogo, coluna de chamas subindo e três anéis de choque (easeOutExpo), com tremor forte pela distância.
 * Coordenadas relativas à câmera; sem alocação por quadro.
 */
public final class FugaArrowRenderer extends EntityRenderer<FugaArrowEntity> {
	private static final float ARROW = 2.4f;

	public FugaArrowRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0f;
	}

	@Override
	public ResourceLocation getTextureLocation(FugaArrowEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(FugaArrowEntity e, Frustum frustum, double camX, double camY, double camZ) {
		return e.shouldRender(camX, camY, camZ) && frustum.isVisible(e.getBoundingBox().inflate(10.0));
	}

	@Override
	public void render(FugaArrowEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
		double ex = Mth.lerp(partial, e.xo, e.getX());
		double ey = Mth.lerp(partial, e.yo, e.getY());
		double ez = Mth.lerp(partial, e.zo, e.getZ());
		perTick(e, ex, ey, ez);
		float cx = (float) (ex - cam.x), cy = (float) (ey - cam.y), cz = (float) (ez - cam.z);
		pose.pushPose();
		pose.translate(-(ex - cam.x), -(ey - cam.y), -(ez - cam.z));
		Matrix4f m = pose.last().pose();
		VertexConsumer vc = buffers.getBuffer(VfxRenderTypes.ADDITIVE);
		float t = e.phaseAge(partial);
		Vector3f d = e.dir();
		switch (e.phase()) {
			case FugaArrowEntity.CHARGING -> {
				float draw = CataclysmLogic.fugaDraw(t);
				// Arco de chamas perpendicular à mira, abrindo com easeOutBack e girando.
				VfxRenderer.basis(d.x, d.y, d.z);
				VfxRenderer.ringRotated(vc, m, cx - d.x * 0.3f, cy - d.y * 0.3f, cz - d.z * 0.3f, 0.95f * draw, 0.09f, t * 0.5f, 0xFF7A2A,
						Math.round(190f * Easing.clamp01(draw)));
				VfxRenderer.basis(d.x, d.y, d.z);
				VfxRenderer.ringRotated(vc, m, cx - d.x * 0.3f, cy - d.y * 0.3f, cz - d.z * 0.3f, 0.7f * draw, 0.05f, -t * 0.8f, 0xFFE08A,
						Math.round(160f * Easing.clamp01(draw)));
				arrow(vc, m, cx, cy, cz, d, draw, t);
			}
			case FugaArrowEntity.FLYING -> {
				VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 7f, 0.7f, 0xFF4A10, 120);
				VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 3.5f, 0.28f, 0xFFE08A, 170);
				arrow(vc, m, cx, cy, cz, d, 1f, t);
			}
			default -> impact(e, vc, m, cx, cy, cz, t);
		}
		pose.popPose();
	}

	/** Flecha: ponta brilhante à frente, corpo em dois cones para trás (núcleo claro, chama laranja) e brasa na ponta. */
	private static void arrow(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, Vector3f d, float s, float t) {
		if (s <= 0.001f) {
			return;
		}
		float len = ARROW * s, half = len * 0.5f;
		float tx = cx + d.x * half, ty = cy + d.y * half, tz = cz + d.z * half;
		float flicker = 1f + 0.1f * Mth.sin(t * 3.1f);
		VfxRenderer.cone(vc, m, tx, ty, tz, -d.x, -d.y, -d.z, len, 0.5f * s * flicker, 0xFF5A14, 150);
		VfxRenderer.cone(vc, m, tx, ty, tz, -d.x, -d.y, -d.z, len * 0.9f, 0.2f * s, 0xFFF0C0, 230);
		VfxRenderer.sphere(vc, m, tx, ty, tz, 0.22f * s, 1f, 0xFFFFFF, 230, 0f, 0f);
		VfxRenderer.sphere(vc, m, tx, ty, tz, 0.45f * s * flicker, 1f, 0xFF8A2A, 120, 0.15f, t);
	}

	private static void impact(FugaArrowEntity e, VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float t) {
		float u = t / CataclysmLogic.FUGA_IMPACT_TICKS;
		if (u >= 1f) {
			return;
		}
		float inv = 1f - u;
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.8f + 2.6f * Easing.outExpo(u * 3f), 1f, 0xFFFFFF, Math.round(255f * Easing.flash(u, 0.07f)), 0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 1.2f + 4.3f * Easing.outExpo(u * 1.5f), 1f, 0xFF5A14, Math.round(160f * inv * inv), 0.15f, t * 0.7f);
		// Coluna de chamas: cone com ápice no impacto abrindo para cima, crescendo e sumindo.
		float h = 9f * Easing.outExpo(u * 2f);
		VfxRenderer.cone(vc, m, cx, cy - 0.5f, cz, 0f, 1f, 0f, h, 2.6f, 0xFF4A10, Math.round(150f * inv));
		VfxRenderer.cone(vc, m, cx, cy - 0.5f, cz, 0f, 1f, 0f, h * 0.8f, 1.1f, 0xFFE08A, Math.round(190f * inv * inv));
		VfxRenderer.basis(0f, 1f, 0f);
		for (int k = 0; k < 3; k++) {
			float local = Easing.clamp01((t - 2f * k) / 11f);
			if (local <= 0f || local >= 1f) {
				continue;
			}
			float r = CataclysmLogic.FUGA_RADIUS * (0.3f + 0.7f * Easing.outExpo(local)) * (1f + 0.15f * k);
			int a = Math.round(220f * (1f - local) * (1f - local));
			VfxRenderer.ringRotated(vc, m, cx, cy - 0.3f + k * 0.6f, cz, r, 0.25f + 0.5f * (1f - local), k * 1.7f, k == 0 ? 0xFFF0C0 : 0xFF5A14, a);
		}
		if (t < 7f) {
			int seed = e.getId() * 4421 + (int) (t / 2f) * 197;
			VfxRenderer.radialBolts(vc, m, cx, cy, cz, 8, 5f * Easing.outExpo(t / 3f), seed, (int) t, 0.08f, 0xFFC070,
					Math.round(220f * (1f - t / 7f)));
		}
	}

	/** Por tick: brasas sugadas para a mão na carga, FOV no disparo, rastro no voo e estouro no impacto. */
	private static void perTick(FugaArrowEntity e, double x, double y, double z) {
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
			case FugaArrowEntity.CHARGING -> {
				if (phaseStart) {
					VfxFeel.impact(x, y, z, 0f, 6f, 2f, -1, 1f);
				}
				for (int i = 0; i < 2; i++) {
					float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 2f - 1f, nz = rnd.nextFloat() * 2f - 1f;
					float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
					nx /= l;
					ny /= l;
					nz /= l;
					VfxRenderer.spawn((float) x + nx * 1.2f, (float) y + ny * 1.2f, (float) z + nz * 1.2f, -nx * 0.1f, -ny * 0.1f, -nz * 0.1f,
							0.07f, 0f, 260, i == 0 ? 0xFFE08A : 0xFF5A14, VfxRenderer.EMBER);
				}
			}
			case FugaArrowEntity.FLYING -> {
				if (phaseStart) {
					VfxFeel.impact(x, y, z, 0.8f, 10f, 5f, -1, 1f);
				}
				for (int i = 0; i < 5; i++) {
					float back = rnd.nextFloat() * CataclysmLogic.FUGA_SPEED;
					VfxRenderer.spawn((float) x - d.x * back, (float) y - d.y * back, (float) z - d.z * back, (rnd.nextFloat() - 0.5f) * 0.05f,
							0.03f, (rnd.nextFloat() - 0.5f) * 0.05f, 0.09f, -0.2f, 380, i == 0 ? 0xFFF0C0 : 0xFF5A14, VfxRenderer.EMBER);
				}
			}
			default -> {
				if (!phaseStart) {
					return;
				}
				VfxFeel.impact(x, y, z, 4.5f, 48f, 7f, -1, 1f);
				for (int i = 0; i < 36; i++) {
					float ang = rnd.nextFloat() * Mth.TWO_PI, out = 0.15f + rnd.nextFloat() * 0.4f;
					VfxRenderer.spawn((float) x, (float) y, (float) z, Mth.cos(ang) * out, 0.1f + rnd.nextFloat() * 0.5f, Mth.sin(ang) * out,
							0.1f, 4f, 700, i % 3 == 0 ? 0xFFF0C0 : 0xFF5A14, VfxRenderer.SPARK);
				}
				for (int i = 0; i < 18; i++) {
					VfxRenderer.spawn((float) x + (rnd.nextFloat() - 0.5f) * 4f, (float) y - 0.5f, (float) z + (rnd.nextFloat() - 0.5f) * 4f, 0f,
							0.08f + rnd.nextFloat() * 0.1f, 0f, 0.18f, -0.8f, 1100, 0xFF7A2A, VfxRenderer.EMBER);
				}
				for (int i = 0; i < 8; i++) {
					VfxRenderer.spawn((float) x + (rnd.nextFloat() - 0.5f) * 3f, (float) y, (float) z + (rnd.nextFloat() - 0.5f) * 3f, 0f, 0.05f,
							0f, 0.8f, -0.5f, 1500, 0x2E2420, VfxRenderer.SMOKE);
				}
			}
		}
	}
}
