package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.logic.HollowPurpleLogic;
import com.sorcerersandcurses.technique.HollowPurpleEntity;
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
 * Vazio Roxo procedural em camadas (padrão de VFX do projeto), sem textura nem modelo:
 * <ul>
 * <li>Carga: orbe Azul (núcleo escuro + casca ciano) e Vermelho (núcleo branco + aura vermelha) orbitando e
 * convergindo com easing, raio entre os dois e o roxo nascendo no meio.</li>
 * <li>Voo: núcleo branco-roxo, casca roxa girando (esferas onduladas + anéis girados), aura translúcida, rastro em
 * cone, raios 3D novos a cada 2 ticks e anéis de pressão que ficam no ar onde a esfera passou.</li>
 * <li>Por tick: partículas próprias (faíscas da casca, fumaça de detritos, motes em espiral na carga), tremor
 * proporcional à distância a cada 2 ticks e soco de tremor + FOV no disparo.</li>
 * </ul>
 * Coordenadas relativas à câmera (as primitivas do {@link VfxRenderer} esperam isso); nenhuma alocação por quadro.
 */
public final class HollowPurpleRenderer extends EntityRenderer<HollowPurpleEntity> {
	private static final float HALF = HollowPurpleLogic.HITBOX * 0.5f;
	private static final int PRESSURE_EVERY = 3;
	private static final int PRESSURE_RINGS = 6;
	private static final float PRESSURE_LIFE = PRESSURE_EVERY * PRESSURE_RINGS;

	public HollowPurpleRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0f;
	}

	@Override
	public ResourceLocation getTextureLocation(HollowPurpleEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(HollowPurpleEntity e, Frustum frustum, double camX, double camY, double camZ) {
		// Os anéis de pressão ficam até ~16 blocos atrás: culling com folga.
		return e.shouldRender(camX, camY, camZ) && frustum.isVisible(e.getBoundingBox().inflate(16.0));
	}

	@Override
	public void render(HollowPurpleEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
		double ex = Mth.lerp(partial, e.xo, e.getX());
		double ey = Mth.lerp(partial, e.yo, e.getY());
		double ez = Mth.lerp(partial, e.zo, e.getZ());
		perTick(e, ex, ey + HALF, ez);
		float cx = (float) (ex - cam.x), cy = (float) (ey + HALF - cam.y), cz = (float) (ez - cam.z);
		pose.pushPose();
		// A pose chega transladada até a entidade; volta para a câmera para usar coordenadas relativas a ela.
		pose.translate(-(ex - cam.x), -(ey - cam.y), -(ez - cam.z));
		Matrix4f m = pose.last().pose();
		if (e.phase() == HollowPurpleEntity.CHARGING) {
			drawCharge(e, buffers, m, cx, cy, cz, e.tickCount + partial);
		} else {
			drawFlight(e, buffers.getBuffer(VfxRenderTypes.ADDITIVE), m, cx, cy, cz, e.flightAge(partial));
		}
		pose.popPose();
	}

	// ---------------------------------------------------------------------------------------------
	// Carga: Azul + Vermelho convergindo
	// ---------------------------------------------------------------------------------------------

	private static void drawCharge(HollowPurpleEntity e, MultiBufferSource buffers, Matrix4f m, float cx, float cy, float cz,
			float t) {
		float u = Easing.clamp01(t / HollowPurpleLogic.CHARGE_TICKS);
		Vector3f d = e.dir();
		VfxRenderer.basis(d.x, d.y, d.z);
		float ro = HollowPurpleLogic.orbitRadius(u);
		float ang = HollowPurpleLogic.orbitAngle(u);
		float c = Mth.cos(ang), s = Mth.sin(ang);
		float ox = (VfxRenderer.ux * c + VfxRenderer.vx * s) * ro;
		float oy = (VfxRenderer.uy * c + VfxRenderer.vy * s) * ro;
		float oz = (VfxRenderer.uz * c + VfxRenderer.vz * s) * ro;
		float bx = cx + ox, by = cy + oy, bz = cz + oz;
		float rx = cx - ox, ry = cy - oy, rz = cz - oz;
		float pop = Easing.outBack(t / 6f);

		// Camada escura (alfa normal): o núcleo do Azul suga a luz.
		VertexConsumer soft = buffers.getBuffer(VfxRenderTypes.SOFT);
		VfxRenderer.sphere(soft, m, bx, by, bz, 0.26f * pop, 1f, 0x060B26, 235, 0f, 0f);

		VertexConsumer vc = buffers.getBuffer(VfxRenderTypes.ADDITIVE);
		// Azul: casca ciano ondulando + halo.
		VfxRenderer.sphere(vc, m, bx, by, bz, 0.44f * pop, 1f, 0x38D6FF, 150, 0.12f, t * 0.6f);
		VfxRenderer.sphere(vc, m, bx, by, bz, 0.72f * pop, 1f, 0x1D5BFF, 55, 0.08f, -t * 0.4f);
		// Vermelho: núcleo branco incandescente + aura vermelha.
		VfxRenderer.sphere(vc, m, rx, ry, rz, 0.22f * pop, 1f, 0xFFFFFF, 240, 0f, 0f);
		VfxRenderer.sphere(vc, m, rx, ry, rz, 0.42f * pop, 1f, 0xFF2A14, 170, 0.10f, t * 0.7f);
		VfxRenderer.sphere(vc, m, rx, ry, rz, 0.72f * pop, 1f, 0xFF4A2A, 55, 0.08f, -t * 0.5f);
		// Raio entre os dois quando chegam perto.
		if (u > 0.45f) {
			float k = Easing.inOutQuad((u - 0.45f) / 0.55f);
			VfxRenderer.bolt(vc, m, bx, by, bz, rx, ry, rz, 6, 0.3f, e.getId() * 13, (int) t, 0.012f + 0.045f * k, 0xE8C8FF,
					alpha(0.9f * k));
		}
		// O roxo nasce no meio na reta final.
		if (u > 0.6f) {
			float k = (u - 0.6f) / 0.4f;
			VfxRenderer.sphere(vc, m, cx, cy, cz, 1.4f * Easing.outBack(k), 1f, 0xB04DFF, alpha(0.35f * k), 0.08f, t * 0.5f);
			VfxRenderer.sphere(vc, m, cx, cy, cz, 0.5f * Easing.outCubic(k), 1f, 0xF6EDFF, alpha(0.8f * k), 0f, 0f);
		}
	}

	// ---------------------------------------------------------------------------------------------
	// Voo: esfera em 3 camadas, raios, rastro e anéis de pressão
	// ---------------------------------------------------------------------------------------------

	private static void drawFlight(HollowPurpleEntity e, VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float fa) {
		float sc = HollowPurpleLogic.flightScale(fa);
		if (sc <= 0.001f) {
			return;
		}
		float fade = Math.min(1f, sc);
		float r = HollowPurpleLogic.VISUAL_RADIUS * sc;
		Vector3f d = e.dir();

		// Rastro: cone aberto para trás.
		VfxRenderer.cone(vc, m, cx, cy, cz, -d.x, -d.y, -d.z, 7f * sc, r * 0.95f, 0x7A2BD6, alpha(0.28f * fade));
		// Camada 3: aura externa translúcida.
		VfxRenderer.sphere(vc, m, cx, cy, cz, r * 1.45f, 1f, 0x5B1A9E, alpha(0.24f * fade), 0.10f, -fa * 0.25f);
		// Camada 2: casca roxa vibrante girando (duas esferas onduladas em sentidos opostos).
		VfxRenderer.sphere(vc, m, cx, cy, cz, r, 1f, 0xA63CFF, alpha(0.6f * fade), 0.06f, fa * 0.4f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, r * 0.8f, 1f, 0xC77DFF, alpha(0.45f * fade), 0.04f, -fa * 0.6f);
		// Camada 1: núcleo branco-roxo.
		VfxRenderer.sphere(vc, m, cx, cy, cz, r * 0.55f, 1f, 0xF4E8FF, alpha(0.92f * fade), 0f, 0f);
		VfxRenderer.sphere(vc, m, cx, cy, cz, r * 0.32f, 1f, 0xFFFFFF, alpha(fade), 0f, 0f);

		VfxRenderer.basis(d.x, d.y, d.z);
		float ux = VfxRenderer.ux, uy = VfxRenderer.uy, uz = VfxRenderer.uz;
		float vx = VfxRenderer.vx, vy = VfxRenderer.vy, vz = VfxRenderer.vz;
		VfxRenderer.ringRotated(vc, m, cx, cy, cz, r * 1.15f, 0.28f * sc, fa * 0.30f, 0xE0B0FF, alpha(0.66f * fade));
		VfxRenderer.ringRotated(vc, m, cx, cy, cz, r * 1.25f, 0.20f * sc, -fa * 0.45f + 1.7f, 0xB870FF, alpha(0.5f * fade));

		// Raios 3D: direções novas a cada 2 ticks, jitter a cada tick.
		int step = (int) (fa * 0.5f);
		int seed = e.getId() * 7919 + step * 131;
		VfxRenderer.radialBolts(vc, m, cx, cy, cz, 6, r * 1.9f, seed, (int) fa, 0.09f * sc, 0xB25CFF, alpha(0.86f * fade));
		VfxRenderer.radialBolts(vc, m, cx, cy, cz, 3, r * 1.6f, seed ^ 0x5BD1E995, (int) fa, 0.05f * sc, 0xFFFFFF,
				alpha(0.9f * fade));

		// Anéis de pressão: um a cada 3 ticks, parado onde a esfera estava, abrindo com easeOutExpo e sumindo.
		int newest = (int) (fa / PRESSURE_EVERY) * PRESSURE_EVERY;
		for (int k = 0; k < PRESSURE_RINGS; k++) {
			int born = newest - k * PRESSURE_EVERY;
			if (born < 0) {
				break;
			}
			float age = fa - born;
			float a = age / PRESSURE_LIFE;
			if (a >= 1f) {
				continue;
			}
			float back = HollowPurpleLogic.SPEED * age;
			float inv = 1f - a;
			VfxRenderer.ring(vc, m, cx - d.x * back, cy - d.y * back, cz - d.z * back, ux, uy, uz, vx, vy, vz,
					r * (1.05f + 1.3f * Easing.outExpo(a)), (0.6f * inv + 0.12f) * sc, 0xC98BFF, alpha(0.75f * inv * inv * fade));
		}
	}

	// ---------------------------------------------------------------------------------------------
	// Efeitos por tick (não por quadro)
	// ---------------------------------------------------------------------------------------------

	private static void perTick(HollowPurpleEntity e, double x, double y, double z) {
		if (e.clientFxTick == e.tickCount) {
			return;
		}
		e.clientFxTick = e.tickCount;
		RandomSource rnd = e.getRandom();
		Vector3f d = e.dir();
		if (e.phase() == HollowPurpleEntity.CHARGING) {
			// Motes em espiral para dentro, alternando azul e vermelho.
			VfxRenderer.basis(d.x, d.y, d.z);
			for (int i = 0; i < 2; i++) {
				float ang = rnd.nextFloat() * Mth.TWO_PI;
				float c = Mth.cos(ang) * 2.8f, s = Mth.sin(ang) * 2.8f;
				float px = VfxRenderer.ux * c + VfxRenderer.vx * s, py = VfxRenderer.uy * c + VfxRenderer.vy * s;
				float pz = VfxRenderer.uz * c + VfxRenderer.vz * s;
				// Velocidade para o centro com um giro tangente (espiral).
				float tx = -VfxRenderer.ux * s + VfxRenderer.vx * c, ty = -VfxRenderer.uy * s + VfxRenderer.vy * c;
				float tz = -VfxRenderer.uz * s + VfxRenderer.vz * c;
				VfxRenderer.spawn((float) x + px, (float) y + py, (float) z + pz, -px * 0.11f + tx * 0.04f, -py * 0.11f + ty * 0.04f,
						-pz * 0.11f + tz * 0.04f, 0.07f, 0f, 380, (e.tickCount + i) % 2 == 0 ? 0x38D6FF : 0xFF3A20, VfxRenderer.MOTE);
			}
			return;
		}
		int age = (int) e.flightAge(0f);
		float r = HollowPurpleLogic.VISUAL_RADIUS * Math.min(1f, HollowPurpleLogic.flightScale(age));
		if (!e.clientFiredFx) {
			// Disparo: soco de tremor + FOV e estouro de faíscas.
			e.clientFiredFx = true;
			VfxFeel.impact(x, y, z, HollowPurpleLogic.FIRE_SHAKE, HollowPurpleLogic.SHAKE_RANGE, 9f, -1, 1f);
			for (int i = 0; i < 20; i++) {
				float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 2f - 1f, nz = rnd.nextFloat() * 2f - 1f;
				float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
				VfxRenderer.spawn((float) x, (float) y, (float) z, nx / l * 0.45f, ny / l * 0.45f, nz / l * 0.45f, 0.1f, 0f, 520,
						i % 3 == 0 ? 0xFFFFFF : 0xB25CFF, VfxRenderer.SPARK);
			}
		} else if (age % 2 == 0 && age < e.flightTicks() - 6) {
			VfxFeel.impact(x, y, z, HollowPurpleLogic.FLIGHT_SHAKE, HollowPurpleLogic.SHAKE_RANGE, 0f, -1, 1f);
		}
		if (r < 0.2f) {
			return;
		}
		// Faíscas arrancadas da casca, jogadas para trás.
		for (int i = 0; i < 3; i++) {
			float nx = rnd.nextFloat() * 2f - 1f, ny = rnd.nextFloat() * 2f - 1f, nz = rnd.nextFloat() * 2f - 1f;
			float l = Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-4f;
			nx /= l;
			ny /= l;
			nz /= l;
			VfxRenderer.spawn((float) x + nx * r, (float) y + ny * r, (float) z + nz * r, nx * 0.08f - d.x * 0.25f,
					ny * 0.08f - d.y * 0.25f, nz * 0.08f - d.z * 0.25f, 0.08f, 0f, 450, i == 0 ? 0xFFFFFF : 0xC77DFF, VfxRenderer.SPARK);
		}
		// Detrito: fumaça escura no rastro do túnel (só detalhe).
		VfxRenderer.spawn((float) x + (rnd.nextFloat() - 0.5f) * r, (float) y - r * 0.6f, (float) z + (rnd.nextFloat() - 0.5f) * r,
				-d.x * 0.05f, 0.03f, -d.z * 0.05f, 0.35f, -0.5f, 900, 0x3A2F45, VfxRenderer.SMOKE);
	}

	private static int alpha(float a) {
		return Mth.clamp(Math.round(a * 255f), 0, 255);
	}
}
