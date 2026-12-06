package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.SiteLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Nivelamento de terreno de alto desempenho (zero alocação por bloco via MutableBlockPos).
 * Limpa de cima para baixo com FAST_FLAGS (sem drops nem cascata de atualização) e constrói fundação
 * + transição suave nas bordas para nenhuma estrutura flutuar nem gerar paredões.
 */
public final class TerrainGrader {
	public static final int FAST_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	private static final int MAX_FOUNDATION_DEPTH = 24;

	private TerrainGrader() {}

	public static void gradeChunkSlice(ServerLevel level, int cx, int cz,
			int centerX, int centerZ, int baseY, int innerHalf, int margin, int clearHeight) {
		int minX = cx << 4;
		int maxX = minX + 15;
		int minZ = cz << 4;
		int maxZ = minZ + 15;
		int outer = innerHalf + margin;
		int minBuild = level.getMinBuildHeight();
		int maxBuild = level.getMaxBuildHeight() - 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
		BlockState dirt = Blocks.DIRT.defaultBlockState();
		BlockState stone = Blocks.STONE.defaultBlockState();

		for (int x = minX; x <= maxX; x++) {
			int adx = Math.abs(x - centerX);
			if (adx > outer) {
				continue;
			}
			for (int z = minZ; z <= maxZ; z++) {
				int adz = Math.abs(z - centerZ);
				if (adz > outer) {
					continue;
				}
				int cheb = Math.max(adx, adz);
				int distOut = Math.max(0, cheb - innerHalf);
				int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
				int targetY = SiteLayout.blendHeight(baseY, surfY, distOut, margin);

				// Limpa de cima para baixo (reduz recálculo de luz e remove árvores/folhagem).
				int topClear = Math.min(maxBuild, Math.max(surfY + 12, targetY + (distOut == 0 ? clearHeight : 14)));
				for (int y = topClear; y > targetY; y--) {
					pos.set(x, y, z);
					if (!level.getBlockState(pos).isAir()) {
						level.setBlock(pos, air, FAST_FLAGS);
					}
				}

				// Superfície nivelada + fundação até encontrar solo sólido (máx. 24 blocos).
				pos.set(x, targetY, z);
				level.setBlock(pos, grass, FAST_FLAGS);
				int floorLimit = Math.max(minBuild, targetY - MAX_FOUNDATION_DEPTH);
				for (int y = targetY - 1; y >= floorLimit; y--) {
					pos.set(x, y, z);
					BlockState existing = level.getBlockState(pos);
					if (y < targetY - 3 && existing.isSolidRender(level, pos)) {
						break;
					}
					level.setBlock(pos, y >= targetY - 3 ? dirt : stone, FAST_FLAGS);
				}
			}
		}
	}
}
