package com.sorcerersandcurses.client.vfx;

import com.sorcerersandcurses.client.ClientConfig;
import com.sorcerersandcurses.logic.Easing;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;

/**
 * Expansão de Domínio do próprio jogador: a câmera sai do corpo e orbita o conjurador por 1,4 s
 * (easeInOutQuad no ângulo, easeOutExpo na aproximação) olhando para o peito, e volta. Só visual: a mira
 * e o servidor não mudam. Desligado com "reduzir movimento". Aplicado pelo {@code CameraCinematicMixin}.
 * A órbita encurta quando há bloco entre o peito e a câmera (raycast por voxel, sem alocação por quadro).
 */
public final class DomainCinematic {
	private static final long MS = 1400L;
	private static long start = -10_000L;
	private static double cx, cy, cz;
	private static float baseYaw;
	/** Saída do quadro atual (preenchida por {@link #compute}). */
	public static double camX, camY, camZ;
	public static float camYaw, camPitch;
	/** Distância mínima da câmera ao peito e folga antes da parede. */
	private static final double MIN_DIST = 0.6;
	private static final double WALL_GAP = 0.3;
	private static final BlockPos.MutableBlockPos CELL = new BlockPos.MutableBlockPos();

	private DomainCinematic() {}

	public static void start(double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		if (ClientConfig.reduceMotion || mc.player == null) {
			return;
		}
		start = Util.getMillis();
		cx = x;
		cy = y;
		cz = z;
		baseYaw = mc.player.getYRot();
	}

	public static boolean active() {
		return Util.getMillis() - start < MS;
	}

	/** Calcula posição e rotação da câmera para agora. */
	public static void compute() {
		compute(null);
	}

	/** Igual a {@link #compute()}, mas encurta a órbita até o primeiro bloco sólido entre o peito e a câmera. */
	public static void compute(BlockGetter level) {
		float t = (Util.getMillis() - start) / (float) MS;
		// Entra e sai suave: peso 0 → 1 → 0 nas pontas para não "pular" da primeira pessoa.
		float ang = (baseYaw + 150f + 60f * Easing.inOutQuad(t)) * Mth.DEG_TO_RAD;
		float radius = 4.6f - 1.2f * Easing.outExpo(t);
		double ox = cx - Mth.sin(ang) * radius;
		double oz = cz + Mth.cos(ang) * radius;
		double oy = cy + 1.9 - 0.4 * Easing.inOutQuad(t);
		double tx = cx, ty = cy + 1.2, tz = cz;
		if (level != null) {
			double full = Math.sqrt((ox - tx) * (ox - tx) + (oy - ty) * (oy - ty) + (oz - tz) * (oz - tz));
			double free = freeDistance(level, tx, ty, tz, ox, oy, oz, full);
			if (free < full) {
				double k = Math.max(MIN_DIST, free - WALL_GAP) / full;
				ox = tx + (ox - tx) * k;
				oy = ty + (oy - ty) * k;
				oz = tz + (oz - tz) * k;
			}
		}
		double dx = tx - ox, dy = ty - oy, dz = tz - oz;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		camX = ox;
		camY = oy;
		camZ = oz;
		camYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
		camPitch = (float) (-(Mth.atan2(dy, horiz) * Mth.RAD_TO_DEG));
	}

	/**
	 * Percorre os voxels de (ax, ay, az) até (bx, by, bz) (Amanatides-Woo) e devolve a distância até o primeiro
	 * bloco com colisão; {@code len} se o caminho estiver livre. Pura aritmética + um MutableBlockPos reaproveitado.
	 */
	static double freeDistance(BlockGetter level, double ax, double ay, double az, double bx, double by, double bz, double len) {
		if (len < 1e-4) {
			return len;
		}
		double ux = (bx - ax) / len, uy = (by - ay) / len, uz = (bz - az) / len;
		int x = Mth.floor(ax), y = Mth.floor(ay), z = Mth.floor(az);
		int sx = ux > 0 ? 1 : -1, sy = uy > 0 ? 1 : -1, sz = uz > 0 ? 1 : -1;
		double tdx = ux == 0 ? Double.MAX_VALUE : Math.abs(1.0 / ux);
		double tdy = uy == 0 ? Double.MAX_VALUE : Math.abs(1.0 / uy);
		double tdz = uz == 0 ? Double.MAX_VALUE : Math.abs(1.0 / uz);
		double tmx = ux == 0 ? Double.MAX_VALUE : ((ux > 0 ? x + 1 - ax : ax - x) * tdx);
		double tmy = uy == 0 ? Double.MAX_VALUE : ((uy > 0 ? y + 1 - ay : ay - y) * tdy);
		double tmz = uz == 0 ? Double.MAX_VALUE : ((uz > 0 ? z + 1 - az : az - z) * tdz);
		double t = 0;
		for (int guard = 0; guard < 32 && t <= len; guard++) {
			if (guard > 0 && solid(level, x, y, z)) {
				return t;
			}
			if (tmx < tmy && tmx < tmz) {
				t = tmx;
				tmx += tdx;
				x += sx;
			} else if (tmy < tmz) {
				t = tmy;
				tmy += tdy;
				y += sy;
			} else {
				t = tmz;
				tmz += tdz;
				z += sz;
			}
		}
		return len;
	}

	private static boolean solid(BlockGetter level, int x, int y, int z) {
		CELL.set(x, y, z);
		return !level.getBlockState(CELL).getCollisionShape(level, CELL).isEmpty();
	}
}
