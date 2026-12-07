package com.sorcerersandcurses.client.vfx;

import com.sorcerersandcurses.client.ClientConfig;
import com.sorcerersandcurses.logic.Easing;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Expansão de Domínio do próprio jogador: a câmera sai do corpo e orbita o conjurador por 1,4 s
 * (easeInOutQuad no ângulo, easeOutExpo na aproximação) olhando para o peito, e volta. Só visual: a mira
 * e o servidor não mudam. Desligado com "reduzir movimento". Aplicado pelo {@code CameraCinematicMixin}.
 */
public final class DomainCinematic {
	private static final long MS = 1400L;
	private static long start = -10_000L;
	private static double cx, cy, cz;
	private static float baseYaw;
	/** Saída do quadro atual (preenchida por {@link #compute}). */
	public static double camX, camY, camZ;
	public static float camYaw, camPitch;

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
		float t = (Util.getMillis() - start) / (float) MS;
		// Entra e sai suave: peso 0 → 1 → 0 nas pontas para não "pular" da primeira pessoa.
		float ang = (baseYaw + 150f + 60f * Easing.inOutQuad(t)) * Mth.DEG_TO_RAD;
		float radius = 4.6f - 1.2f * Easing.outExpo(t);
		double ox = cx - Mth.sin(ang) * radius;
		double oz = cz + Mth.cos(ang) * radius;
		double oy = cy + 1.9 - 0.4 * Easing.inOutQuad(t);
		double tx = cx, ty = cy + 1.2, tz = cz;
		double dx = tx - ox, dy = ty - oy, dz = tz - oz;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		camX = ox;
		camY = oy;
		camZ = oz;
		camYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
		camPitch = (float) (-(Mth.atan2(dy, horiz) * Mth.RAD_TO_DEG));
	}
}
