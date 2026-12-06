package com.sorcerersandcurses.world;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Pinta o bioma de chunks já carregados (mesmo mecanismo oficial do comando /fillbiome)
 * e sincroniza com os clientes próximos, garantindo que saves antigos também recebam sorcerers:cursed_city.
 */
public final class SiteBiomePainter {
	private SiteBiomePainter() {}

	public static void paintChunk(ServerLevel level, LevelChunk chunk,
			int minQx, int maxQx, int minQz, int maxQz, Holder<Biome> biome) {
		if (biome == null) {
			return;
		}
		BiomeResolver resolver = (qx, qy, qz, sampler) ->
				(qx >= minQx && qx <= maxQx && qz >= minQz && qz <= maxQz) ? biome : chunk.getNoiseBiome(qx, qy, qz);
		chunk.fillBiomesFromNoise(resolver, level.getChunkSource().randomState().sampler());
		chunk.setUnsaved(true);
	}

	public static void resendChunks(ServerLevel level, List<ChunkAccess> chunks) {
		if (!chunks.isEmpty()) {
			level.getChunkSource().chunkMap.resendBiomesForChunks(chunks);
		}
	}
}
