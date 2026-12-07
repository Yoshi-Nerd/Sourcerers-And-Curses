package com.sorcerersandcurses.client;

import com.sorcerersandcurses.audio.ModSounds;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.SfxLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/** Sons de interface (cliente): HUD e telas. Mesma variação de pitch do servidor, sem alocar além da instância de som. */
public final class UiSfx {
	private static final float[] LAST_PITCH = new float[AssetCatalog.SOUNDS.length];
	private static final java.util.Random RANDOM = new java.util.Random();

	private UiSfx() {}

	public static void play(int sound) {
		float pitch = SfxLogic.pitch(AssetCatalog.SOUND_KIND[sound], RANDOM.nextFloat(), LAST_PITCH[sound]);
		LAST_PITCH[sound] = pitch;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.get(sound), pitch,
				SfxLogic.volume(AssetCatalog.SOUND_KIND[sound])));
	}
}
