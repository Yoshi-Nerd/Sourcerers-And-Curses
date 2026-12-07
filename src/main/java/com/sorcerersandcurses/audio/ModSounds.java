package com.sorcerersandcurses.audio;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.AssetCatalog;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Registro de todos os SoundEvent a partir de AssetCatalog.SOUNDS (índices AssetCatalog.SND_*). */
public final class ModSounds {
	private static final SoundEvent[] EVENTS = new SoundEvent[AssetCatalog.SOUNDS.length];

	private ModSounds() {}

	public static void init() {
		for (int i = 0; i < EVENTS.length; i++) {
			ResourceLocation id = SorcerersMod.id(AssetCatalog.SOUNDS[i]);
			EVENTS[i] = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
		}
	}

	public static SoundEvent get(int index) {
		return EVENTS[index];
	}
}
