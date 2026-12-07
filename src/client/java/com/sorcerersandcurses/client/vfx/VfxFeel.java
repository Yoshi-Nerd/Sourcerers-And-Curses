package com.sorcerersandcurses.client.vfx;

import com.sorcerersandcurses.audio.ModSounds;
import com.sorcerersandcurses.client.ClientConfig;
import com.sorcerersandcurses.client.ClientFx;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.logic.SfxLogic;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/**
 * Game feel dos VFX de alto impacto: tremor proporcional à distância da câmera, FOV dinâmico (soco que
 * abre e volta com easeOutBack/easeOutExpo) e som em camadas (som principal com pitch variado + grave).
 */
public final class VfxFeel {
	private static long fovStart;
	private static long fovMs = 1L;
	private static float fovAmount;
	private static final float[] LAST_PITCH = new float[AssetCatalog.SOUNDS.length];

	/** Som: só a camada grave (a técnica já toca o som principal dela). */
	public static final int LOW_ONLY = -2;

	private VfxFeel() {}

	/**
	 * @param shake  intensidade do tremor a 0 blocos
	 * @param radius alcance (blocos) em que tremor e FOV chegam a zero
	 * @param fov    graus de FOV no pico
	 */
	public static void impact(double x, double y, double z, float shake, float radius, float fov, int sound, float volume) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameRenderer == null || mc.level == null) {
			return;
		}
		var cam = mc.gameRenderer.getMainCamera().getPosition();
		double dx = x - cam.x;
		double dy = y - cam.y;
		double dz = z - cam.z;
		float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		float k = (1f - Easing.inQuad(dist / radius)) * ClientConfig.vfxScale();
		if (k > 0f) {
			if (shake > 0f) {
				ClientFx.shake(shake * k);
			}
			if (fov > 0f && !ClientConfig.reduceMotion) {
				fovStart = Util.getMillis();
				fovMs = 520L;
				fovAmount = Math.max(currentFov(), fov * k);
			}
		}
		if (sound == LOW_ONLY && k > 0f) {
			mc.level.playLocalSound(x, y, z, ModSounds.get(AssetCatalog.SND_CE_HIT_HEAVY), SoundSource.PLAYERS,
					0.5f * volume, 0.45f + mc.level.random.nextFloat() * 0.08f, false);
		} else if (sound >= 0) {
			int kind = AssetCatalog.SOUND_KIND[sound];
			float pitch = SfxLogic.pitch(kind, mc.level.random.nextFloat(), LAST_PITCH[sound]);
			LAST_PITCH[sound] = pitch;
			mc.level.playLocalSound(x, y, z, ModSounds.get(sound), SoundSource.PLAYERS, SfxLogic.volume(kind) * volume, pitch, false);
			// Camada grave: o golpe pesado uma oitava abaixo, mais baixo.
			mc.level.playLocalSound(x, y, z, ModSounds.get(AssetCatalog.SND_CE_HIT_HEAVY), SoundSource.PLAYERS,
					0.55f * volume, 0.5f + mc.level.random.nextFloat() * 0.08f, false);
		}
	}

	/** Graus somados ao FOV agora: abre rápido (20%) e volta com easeOutExpo. */
	public static float currentFov() {
		long t = Util.getMillis() - fovStart;
		if (t >= fovMs || fovAmount == 0f) {
			return 0f;
		}
		float u = t / (float) fovMs;
		return u < 0.2f ? fovAmount * Easing.outBack(u / 0.2f) : fovAmount * (1f - Easing.outExpo((u - 0.2f) / 0.8f));
	}
}
