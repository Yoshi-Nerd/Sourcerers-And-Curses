package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.logic.LimitlessOrbLogic;
import com.sorcerersandcurses.technique.BlueOrbEntity;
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
 * Azul procedural em camadas: núcleo azul-escuro/preto (alfa normal, "suga a luz"), borda azul profunda, casca
 * externa ciano brilhante girando (aditivo), halo, anéis de sucção que fecham para dentro, raios finos que entram no
 * núcleo e partículas próprias puxadas em espiral de fora para dentro. Nos últimos ticks a casca colapsa (easeInQuad)
 * e um clarão ciano marca a implosão. Coordenadas relativas à câmera; nenhuma alocação por quadro.
 */
public final class BlueOrbRenderer extends EntityRenderer<BlueOrbEntity> {
	private static final float HALF = BlueOrbEntity.SIZE * 0.5f;
	private static final float SUCTION_PERIOD = 14f;

	public BlueOrbRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0f;
	}

	@Override
	public ResourceLocation getTextureLocation(BlueOrbEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(BlueOrbEntity e, Frustum frustum, double camX, double camY, double camZ) {
		return e.shouldRender(camX, camY, camZ) && frustum.isVisible(e.getBoundingBox().inflate(8.0));
	}

	@Override
	public void render(BlueOrbEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
		double ex = Mth.lerp(partial, e.xo, e.getX());
		double ey = Mth.lerp(partial, e.yo, e.getY());
		double ez = Mth.lerp(partial, e.zo, e.getZ());
		perTick(e, ex, ey + HALF, ez);
		float cx = (float) (ex - cam.x), cy = (float) (ey + HALF - cam.y), cz = (float) (ez - cam.z);
		pose.pushPose();
		pose.translate(-(ex - cam.x), -(ey - cam.y), -(ez - cam.z));
		Matrix4f m = pose.last().pose();
		float t = e.age(partial);
		float sc = LimitlessOrbLogic.blueScale(t);
		int implodeAt = LimitlessOrbLogic.BLUE_TICKS - LimitlessOrbLogic.IMPLODE_TICKS;

		if (sc > 0.001f) {
			// Núcleo escuro (alfa normal).
			VertexConsumer soft = buffers.getBuffer(VfxRenderTypes.SOFT);
			VfxRenderer.sphere(soft, m, cx, cy, cz, 0.62f * sc, 1f, 0x020512, 245, 0.04f, t * 0.3f);
		}
		VertexConsumer vc = buffers.getBuffer(VfxRenderTypes.ADDITIVE);
		if (sc > 0.001f) {
			float pulse = 1f + 0.06f * Mth.sin(t * 0.9f);
			// Borda azul profunda, casca ciano girando e halo.
			VfxRenderer.sphere(vc, m, cx, cy, cz, 0.78f * sc, 1f, 0x1B3FA8, 110, 0.05f, -t * 0.5f);
			VfxRenderer.sphere(vc, m, cx, cy, cz, 1.02f * sc * pulse, 1f, 0x38E0FF, 135, 0.10f, t * 0.7f);
			VfxRenderer.sphere(vc, m, cx, cy, cz, 1.6f * sc, 1f, 0x2A7BFF, 45, 0.12f, -t * 0.35f);
			VfxRenderer.basis(0f, 1f, 0f);
			VfxRenderer.ringRotated(vc, m, cx, cy, cz, 1.3f * sc, 0.14f, t * 0.35f, 0x7FF0FF, 150);
			VfxRenderer.ringRotated(vc, m, cx, cy, cz, 1.45f * sc, 0.1f, -t * 0.5f + 2.1f, 0x3FA8FF, 110);
			// Anéis de sucção: três, fechando de fora para dentro (easeInOutQuad), em planos girando.
			for (int k = 0; k < 3; k++) {
				float ph = ((t + k * SUCTION_PERIOD / 3f) % SUCTION_PERIOD) / SUCTION_PERIOD;
				float r = (1.2f + 5.5f * (1f - Easing.inOutQuad(ph))) * sc;
				int a = Math.round(140f * Easing.flash(ph, 0.7f) * sc);
				VfxRenderer.ringRotated(vc, m, cx, cy, cz, r, 0.08f + 0.18f * (1f - ph), k * 2.1f + t * 0.05f, 0x4FD6FF, a);
			}
			// Raios finos entrando no núcleo: direções novas a cada 3 ticks.
			int seed = e.getId() * 2654435 + ((int) (t / 3f)) * 977;
			VfxRenderer.radialBolts(vc, m, cx, cy, cz, 5, 3.6f * sc, seed, (int) t, 0.03f, 0x9FF4FF, Math.round(170f * sc));
		}
		// Implosão: clarão ciano/branco que estoura no fim.
		if (t >= implodeAt) {
			float u = (t - implodeAt) / LimitlessOrbLogic.IMPLODE_TICKS;
			float flash = Easing.flash(u, 0.6f);
			VfxRenderer.sphere(vc, m, cx, cy, cz, 0.3f + 2.4f * Easing.outExpo(u), 1f, 0xCFFBFF, Math.round(200f * flash), 0f, 0f);
			VfxRenderer.basis(0f, 1f, 0f);
			VfxRenderer.ring(vc, m, cx, cy, cz, VfxRenderer.ux, VfxRenderer.uy, VfxRenderer.uz, VfxRenderer.vx, VfxRenderer.vy,
					VfxRenderer.vz, LimitlessOrbLogic.IMPLODE_RADIUS * Easing.outExpo(u), 0.5f, 0x38E0FF, Math.round(220f * (1f - u)));
		}
		pose.popPose();
	}

	/** Por tick: partículas em espiral para dentro; tremor e estouro na implosão. */
	private static void perTick(BlueOrbEntity e, double x, double y, double z) {
		if (e.clientFxTick == e.tickCount) {
			return;
		}
		e.clientFxTick = e.tickCount;
		RandomSource rnd = e.getRandom();
		int implodeAt = LimitlessOrbLogic.BLUE_TICKS - LimitlessOrbLogic.IMPLODE_TICKS;
		if (e.tickCount == implodeAt) {
			VfxFeel.impact(x, y, z, 2.2f, 32f, 4f, -1, 1f);
			for (int i = 0; i < 24; i++) {
				float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 2f - 1f, nz = rnd.nextFloat() * 2f - 1f;
				float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
				VfxRenderer.spawn((float) x, (float) y, (float) z, nx / l * 0.35f, ny / l * 0.35f, nz / l * 0.35f, 0.09f, 0f, 420,
						i % 3 == 0 ? 0xFFFFFF : 0x38E0FF, VfxRenderer.SPARK);
			}
			return;
		}
		if (e.tickCount >= implodeAt) {
			return;
		}
		if (e.tickCount == 1) {
			VfxFeel.impact(x, y, z, 1.0f, 24f, 0f, -1, 1f);
		}
		// Espiral: nasce a 5-9 blocos, velocidade para o centro + componente tangente no plano horizontal.
		for (int i = 0; i < 4; i++) {
			float ang = rnd.nextFloat() * Mth.TWO_PI;
			float dist = 5f + rnd.nextFloat() * 4f;
			float ox = Mth.cos(ang) * dist, oz = Mth.sin(ang) * dist, oy = (rnd.nextFloat() - 0.5f) * 3f;
			float l = Mth.sqrt(ox * ox + oy * oy + oz * oz);
			float in = 0.32f / l, tan = 0.14f / l;
			VfxRenderer.spawn((float) x + ox, (float) y + oy, (float) z + oz, -ox * in - oz * tan, -oy * in, -oz * in + ox * tan,
					0.06f + rnd.nextFloat() * 0.04f, 0f, Math.round(l / 0.34f * 50f), i % 2 == 0 ? 0x38E0FF : 0x2A5BFF, VfxRenderer.MOTE);
		}
	}
}
