package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.CityLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Fila leve de construção em lotes (1 chunk por tick) para a Cidade ser construída sem travar o servidor.
 * Quando vazia, o custo no tick é uma única comparação {@code if (activeJob == null) return;}.
 */
public final class SiteBuildQueue {
	private static final class CityJob {
		final int cityX;
		final int cityY;
		final int cityZ;
		final int minCx;
		final int maxCx;
		final int minCz;
		final int maxCz;
		final Holder<Biome> biome;
		final List<ChunkAccess> painted = new ArrayList<>();
		/** Lotes que cruzam cada chunk, calculado uma única vez por obra. */
		final int[][] lotIndex;
		final int spanZ;
		int nextCx;
		int nextCz;

		CityJob(int cityX, int cityY, int cityZ, Holder<Biome> biome) {
			this.cityX = cityX;
			this.cityY = cityY;
			this.cityZ = cityZ;
			this.biome = biome;
			this.minCx = CityLayout.minChunk(cityX);
			this.maxCx = CityLayout.maxChunk(cityX);
			this.minCz = CityLayout.minChunk(cityZ);
			this.maxCz = CityLayout.maxChunk(cityZ);
			this.spanZ = maxCz - minCz + 1;
			this.lotIndex = CityLayout.chunkIndex(cityX, cityZ);
			this.nextCx = minCx;
			this.nextCz = minCz;
		}

		boolean step(ServerLevel overworld) {
			LevelChunk chunk = CityBuilder.buildChunk(overworld, nextCx, nextCz, cityX, cityY, cityZ, biome,
					lotIndex[(nextCx - minCx) * spanZ + (nextCz - minCz)]);
			painted.add(chunk);
			nextCz++;
			if (nextCz > maxCz) {
				nextCz = minCz;
				nextCx++;
			}
			return nextCx > maxCx;
		}
	}

	private static CityJob activeJob;
	/** Jogadores esperando o fim da obra para serem levados à Cidade (raro: só pelo Ijichi). */
	private static final List<java.util.UUID> PENDING_TELEPORTS = new ArrayList<>();

	/** Leva o jogador à Cidade quando a obra terminar. */
	public static void teleportWhenReady(java.util.UUID player) {
		if (!PENDING_TELEPORTS.contains(player)) {
			PENDING_TELEPORTS.add(player);
		}
	}

	private SiteBuildQueue() {}

	public static boolean isRunning() {
		return activeJob != null;
	}

	/** Enfileira a construção da Cidade (idempotente). */
	public static void enqueueCity(ServerLevel overworld, WorldSitesData data) {
		if (data.cityBuilt || activeJob != null || !data.cityLocated) {
			return;
		}
		Holder<Biome> biome = overworld.registryAccess().registryOrThrow(Registries.BIOME)
				.getHolder(SorcererBiomes.CURSED_CITY).orElse(null);
		activeJob = new CityJob(data.cityX, data.cityY, data.cityZ, biome);
	}

	/** Avança 1 chunk por tick. Zero custo quando vazia. */
	public static void tick(MinecraftServer server) {
		if (activeJob == null) {
			return;
		}
		ServerLevel overworld = server.overworld();
		if (activeJob.step(overworld)) {
			finish(overworld);
		}
	}

	/** Conclui imediatamente todos os chunks restantes (usado por /sc tp city). */
	public static void flushAll(ServerLevel overworld) {
		if (activeJob == null) {
			return;
		}
		while (!activeJob.step(overworld)) {
			// avança todos os chunks restantes na main thread
		}
		finish(overworld);
	}

	private static void finish(ServerLevel overworld) {
		CityJob done = activeJob;
		activeJob = null;
		WorldSitesData data = WorldSitesData.get(overworld);
		// Santuários Selados no centro dos lotes SHRINE (periferia da Cidade).
		for (int i = 0; i < CityLayout.LOTS.length; i++) {
			CityLayout.Lot l = CityLayout.LOTS[i];
			if (l.type == CityLayout.SHRINE) {
				SealedShrineBlock.buildAltar(overworld, done.cityX + l.centerX(), done.cityY + 1, done.cityZ + l.centerZ());
			}
		}
		SiteBiomePainter.resendChunks(overworld, done.painted);
		data.cityBuilt = true;
		data.cityLayoutVersion = CityLayout.LAYOUT_VERSION;
		data.setDirty();
		WorldSites.onCityBuilt(overworld);
		// Quem pediu transporte ao Ijichi enquanto a Cidade era construída vai agora.
		for (int i = 0; i < PENDING_TELEPORTS.size(); i++) {
			net.minecraft.server.level.ServerPlayer sp = overworld.getServer().getPlayerList().getPlayer(PENDING_TELEPORTS.get(i));
			if (sp != null) {
				WorldSites.teleportToCity(sp);
			}
		}
		PENDING_TELEPORTS.clear();
	}

	public static void clear() {
		activeJob = null;
		PENDING_TELEPORTS.clear();
	}
}
