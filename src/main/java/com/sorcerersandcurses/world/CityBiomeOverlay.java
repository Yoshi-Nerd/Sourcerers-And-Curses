package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.SiteLayout;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/**
 * Estado imutável e thread-safe para o MultiNoiseBiomeSourceMixin injetar o bioma da Cidade
 * no Overworld sem alocação e sem locks (lido por worker threads de worldgen).
 */
public final class CityBiomeOverlay {
	public record State(int minQx, int maxQx, int minQz, int maxQz, Holder<Biome> biome) {}

	private static volatile State active;

	private CityBiomeOverlay() {}

	public static void set(int cityX, int cityZ, Holder<Biome> biome) {
		if (biome == null) {
			active = null;
			return;
		}
		active = new State(
				SiteLayout.cityMinQuart(cityX), SiteLayout.cityMaxQuart(cityX),
				SiteLayout.cityMinQuart(cityZ), SiteLayout.cityMaxQuart(cityZ),
				biome);
	}

	public static void clear() {
		active = null;
	}

	/** Retorna o bioma da Cidade se (qx, qz) estiver dentro do distrito, ou null. Zero alocação. */
	public static Holder<Biome> resolve(int qx, int qz) {
		State s = active;
		if (s == null) {
			return null;
		}
		if (qx >= s.minQx && qx <= s.maxQx && qz >= s.minQz && qz <= s.maxQz) {
			return s.biome;
		}
		return null;
	}
}
