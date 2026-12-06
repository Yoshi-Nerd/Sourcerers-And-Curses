package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.SiteLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Busca rápida de planícies para o Instituto e para a Cidade usando apenas amostragem matemática
 * (getBaseHeight + getNoiseBiome), sem carregar nenhum chunk.
 */
public final class SiteLocator {
	private static final int[] SAMPLE_OFFSETS = {-32, 0, 32};
	/** Amostragem 5×5 cobrindo a Cidade 256×256 (só no 1º boot do mundo, sem carregar chunks). */
	private static final int[] CITY_SAMPLE_OFFSETS = {-112, -56, 0, 56, 112};

	private SiteLocator() {}

	public static BlockPos locateInstitute(ServerLevel overworld) {
		ChunkGenerator gen = overworld.getChunkSource().getGenerator();
		RandomState rs = overworld.getChunkSource().randomState();
		BiomeSource biomes = gen.getBiomeSource();
		int sea = overworld.getSeaLevel();

		int bestX = 0;
		int bestZ = 0;
		int bestY = Math.max(sea + 2, gen.getBaseHeight(0, 0, Heightmap.Types.WORLD_SURFACE_WG, overworld, rs));
		int bestScore = Integer.MAX_VALUE;

		// Espiral em passo de 48 blocos até raio 768 ao redor de (0, 0).
		int step = 48;
		int maxRing = 768 / step;
		for (int ring = 0; ring <= maxRing; ring++) {
			int min = -ring * step;
			int max = ring * step;
			for (int x = min; x <= max; x += step) {
				for (int z = min; z <= max; z += step) {
					if (ring > 0 && Math.abs(x) < max && Math.abs(z) < max) {
						continue;
					}
					int score = evaluateCandidate(overworld, gen, rs, biomes, sea, x, z, SAMPLE_OFFSETS);
					if (score < bestScore) {
						bestScore = score;
						bestX = x;
						bestZ = z;
						bestY = averageHeight(overworld, gen, rs, sea, x, z, SAMPLE_OFFSETS);
					}
				}
			}
			// Early-exit: planície excelente perto do spawn já encontrada.
			if (ring * step >= 320 && bestScore <= 12) {
				break;
			}
		}
		return new BlockPos(bestX, bestY, bestZ);
	}

	public static BlockPos locateCity(ServerLevel overworld, int instX, int instZ) {
		ChunkGenerator gen = overworld.getChunkSource().getGenerator();
		RandomState rs = overworld.getChunkSource().randomState();
		BiomeSource biomes = gen.getBiomeSource();
		int sea = overworld.getSeaLevel();

		int bestX = instX + 440;
		int bestZ = instZ;
		int bestY = Math.max(sea + 2, gen.getBaseHeight(bestX, bestZ, Heightmap.Types.WORLD_SURFACE_WG, overworld, rs));
		int bestScore = Integer.MAX_VALUE;

		int[] radii = {380, 460, 540, 620};
		for (int rIdx = 0; rIdx < radii.length; rIdx++) {
			int radius = radii[rIdx];
			for (int a = 0; a < 16; a++) {
				double rad = a * (Math.PI * 2.0 / 16.0);
				int x = instX + (int) Math.round(Math.cos(rad) * radius);
				int z = instZ + (int) Math.round(Math.sin(rad) * radius);
				int score = evaluateCandidate(overworld, gen, rs, biomes, sea, x, z, CITY_SAMPLE_OFFSETS);
				if (score < bestScore) {
					bestScore = score;
					bestX = x;
					bestZ = z;
					bestY = averageHeight(overworld, gen, rs, sea, x, z, CITY_SAMPLE_OFFSETS);
				}
			}
			if (bestScore <= 24) {
				break;
			}
		}
		// Garante distância mínima mesmo em seeds extremos.
		int dx = bestX - instX;
		int dz = bestZ - instZ;
		if (dx * dx + dz * dz < SiteLayout.CITY_MIN_DIST * SiteLayout.CITY_MIN_DIST) {
			bestX = instX + 420;
			bestZ = instZ;
			bestY = averageHeight(overworld, gen, rs, sea, bestX, bestZ, CITY_SAMPLE_OFFSETS);
		}
		return new BlockPos(bestX, bestY, bestZ);
	}

	/** Menor pontuação = terreno mais plano, seco e preferencialmente em planície. */
	private static int evaluateCandidate(ServerLevel level, ChunkGenerator gen, RandomState rs,
			BiomeSource biomes, int sea, int cx, int cz, int[] offsets) {
		int minY = Integer.MAX_VALUE;
		int maxY = Integer.MIN_VALUE;
		for (int ox : offsets) {
			for (int oz : offsets) {
				int y = gen.getBaseHeight(cx + ox, cz + oz, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
				if (y < minY) {
					minY = y;
				}
				if (y > maxY) {
					maxY = y;
				}
			}
		}
		if (minY < sea) {
			return 10_000 + (sea - minY) * 100;
		}
		Holder<Biome> b = biomes.getNoiseBiome(cx >> 2, 16, cz >> 2, rs.sampler());
		if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_DEEP_OCEAN)) {
			return 8_000;
		}
		int spread = maxY - minY;
		int biomePenalty;
		if (b.is(Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS) || b.is(Biomes.MEADOW) || b.is(Biomes.CHERRY_GROVE)) {
			biomePenalty = 0;
		} else if (b.is(Biomes.SAVANNA) || b.is(BiomeTags.IS_FOREST)) {
			biomePenalty = 18;
		} else if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(BiomeTags.IS_BADLANDS)) {
			biomePenalty = 60;
		} else {
			biomePenalty = 35;
		}
		int heightPenalty = maxY > sea + 36 ? (maxY - (sea + 36)) * 2 : 0;
		return spread * 4 + biomePenalty + heightPenalty;
	}

	private static int averageHeight(ServerLevel level, ChunkGenerator gen, RandomState rs, int sea, int cx, int cz,
			int[] offsets) {
		int sum = 0;
		for (int ox : offsets) {
			for (int oz : offsets) {
				sum += gen.getBaseHeight(cx + ox, cz + oz, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
			}
		}
		return Math.max(sea + 2, sum / (offsets.length * offsets.length));
	}
}
