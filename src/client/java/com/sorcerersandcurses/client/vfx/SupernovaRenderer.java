package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.CataclysmLogic;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.technique.SupernovaEntity;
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

/**
 * Supernova procedural em camadas: na carga, orbes de sangue comprimido (núcleo escuro em alfa normal, brilho vermelho
 * e halo aditivos) abrindo com easeOutBack e girando cada vez mais rápido em volta do conjurador, ligados por um anel
 * fino; na explosão, clarão, onda de choque vermelha (easeOutExpo), os orbes viram estilhaços voando até o raio e raios
 * escuros, com tremor pela distância. Coordenadas relativas à câmera; sem alocação por quadro.
 */
public final class SupernovaRenderer extends EntityRenderer<SupernovaEntity> {
	public SupernovaRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0f;
	}

	@Override
	public ResourceLocation getTextureLocation(SupernovaEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(SupernovaEntity e, Frustum frustum, double camX, double camY, double camZ) {
		return e.shouldRender(camX, camY, camZ) && frustum.isVisible(e.getBoundingBox().inflate(7.0));
	}

	@Override
	public void render(SupernovaEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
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
		VertexConsumer soft = buffers.getBuffer(VfxRenderTypes.SOFT);
		if (e.phase() == SupernovaEntity.CHARGING) {
			float r = CataclysmLogic.novaOrbit(t);
			for (int k = 0; k < CataclysmLogic.NOVA_ORBS; k++) {
				float a = CataclysmLogic.novaAngle(k, t);
				float ox = cx + Mth.cos(a) * r, oz = cz + Mth.sin(a) * r, oy = cy + 0.25f * Mth.sin(a * 2f + t * 0.4f);
				VfxRenderer.sphere(soft, m, ox, oy, oz, 0.24f, 1f, 0x3A0006, 240, 0.08f, t + k);
			}
			VertexConsumer vc = buffers.getBuffer(VfxRenderTypes.ADDITIVE);
			for (int k = 0; k < CataclysmLogic.NOVA_ORBS; k++) {
				float a = CataclysmLogic.novaAngle(k, t);
				float ox = cx + Mth.cos(a) * r, oz = cz + Mth.sin(a) * r, oy = cy + 0.25f * Mth.sin(a * 2f + t * 0.4f);
				VfxRenderer.sphere(vc, m, ox, oy, oz, 0.38f, 1f, 0xD01020, 150, 0.14f, -t * 0.7f + k);
				VfxRenderer.sphere(vc, m, ox, oy, oz, 0.66f, 1f, 0xFF3040, 45, 0.1f, t * 0.5f);
			}
			VfxRenderer.basis(0f, 1f, 0f);
			VfxRenderer.ringRotated(vc, m, cx, cy, cz, r, 0.05f, t * 0.2f, 0xA00010, Math.round(110f * Easing.clamp01(t / 4f)));
		} else {
			burst(e, soft, buffers.getBuffer(VfxRenderTypes.ADDITIVE), m, cx, cy, cz, t);
		}
		pose.popPose();
	}

	private static void burst(SupernovaEntity e, VertexConsumer soft, VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float t) {
		float u = t / CataclysmLogic.NOVA_BURST_TICKS;
		if (u >= 1f) {
			return;
		}
		float inv = 1f - u;
		float dist = CataclysmLogic.novaShrapnel(t, CataclysmLogic.NOVA_RADIUS);
		float sz = 0.3f * inv;
		for (int k = 0; k < CataclysmLogic.NOVA_ORBS; k++) {
			float a = CataclysmLogic.novaAngle(k, CataclysmLogic.NOVA_CHARGE_TICKS);
			float ox = cx + Mth.cos(a) * dist, oz = cz + Mth.sin(a) * dist;
			VfxRenderer.sphere(soft, m, ox, cy, oz, sz, 1f, 0x3A0006, Math.round(240f * inv), 0f, 0f);
			VfxRenderer.sphere(vc, m, ox, cy, oz, sz * 1.8f, 1f, 0xFF2030, Math.round(170f * inv), 0.1f, t);
		}
		VfxRenderer.sphere(vc, m, cx, cy, cz, 0.6f + 2.2f * Easing.outExpo(u * 3f), 1f, 0xFFD0D0, Math.round(255f * Easing.flash(u, 0.08f)), 0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, 1f + CataclysmLogic.NOVA_RADIUS * 0.7f * Easing.outExpo(u * 1.5f), 1f, 0xC00818,
				Math.round(140f * inv * inv), 0.12f, t * 0.5f);
		VfxRenderer.basis(0f, 1f, 0f);
		VfxRenderer.ring(vc, m, cx, cy - 0.6f, cz, VfxRenderer.ux, VfxRenderer.uy, VfxRenderer.uz, VfxRenderer.vx, VfxRenderer.vy, VfxRenderer.vz,
				CataclysmLogic.NOVA_RADIUS * Easing.outExpo(u * 1.2f), 0.35f + 0.5f * inv, 0xFF3040, Math.round(220f * inv * inv));
		if (t < 6f) {
			int seed = e.getId() * 6151 + (int) (t / 2f) * 89;
			VfxRenderer.radialBolts(vc, m, cx, cy, cz, 6, 4f * Easing.outExpo(t / 3f), seed, (int) t, 0.06f, 0xFF4050,
					Math.round(220f * (1f - t / 6f)));
		}
	}

	/** Por tick: gotas sugadas para os orbes na carga; tremor, faíscas e gotas espirrando na explosão. */
	private static void perTick(SupernovaEntity e, double x, double y, double z) {
		byte phase = e.phase();
		if (e.clientFxTick == e.tickCount && e.clientFxPhase == phase) {
			return;
		}
		boolean phaseStart = e.clientFxPhase != phase;
		e.clientFxTick = e.tickCount;
		e.clientFxPhase = phase;
		RandomSource rnd = e.getRandom();
		if (phase == SupernovaEntity.CHARGING) {
			for (int i = 0; i < 2; i++) {
				float ang = rnd.nextFloat() * Mth.TWO_PI, dist = 2.2f + rnd.nextFloat();
				float ox = Mth.cos(ang) * dist, oz = Mth.sin(ang) * dist;
				VfxRenderer.spawn((float) x + ox, (float) y + (rnd.nextFloat() - 0.5f), (float) z + oz, -ox * 0.07f, 0f, -oz * 0.07f, 0.06f,
						0f, 300, 0xC8102E, VfxRenderer.MOTE);
			}
			return;
		}
		if (!phaseStart) {
			return;
		}
		VfxFeel.impact(x, y, z, 3.2f, 32f, 5f, -1, 1f);
		for (int i = 0; i < 36; i++) {
			float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 1.2f - 0.4f, nz = rnd.nextFloat() * 2f - 1f;
			float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
			VfxRenderer.spawn((float) x, (float) y, (float) z, nx / l * 0.5f, ny / l * 0.5f, nz / l * 0.5f, 0.09f, 6f, 600,
					i % 4 == 0 ? 0xFFD0D0 : 0xD01020, i % 2 == 0 ? VfxRenderer.SPARK : VfxRenderer.DROP);
		}
	}
}
