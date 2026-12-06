package com.sorcerersandcurses.world;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** Chaves de registro dos biomas do mod (definidos via data/sorcerers/worldgen/biome/*.json). */
public final class SorcererBiomes {
	/** Bioma urbano moderno (Metrópole Amaldiçoada) para futuras missões e exploração. */
	public static final ResourceKey<Biome> CURSED_CITY = ResourceKey.create(Registries.BIOME, SorcerersMod.id("cursed_city"));

	private SorcererBiomes() {}
}
