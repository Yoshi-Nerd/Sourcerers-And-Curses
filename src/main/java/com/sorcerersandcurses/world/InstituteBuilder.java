package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Constrói a Escola Jujutsu de Tóquio (88×88), inspirada na arquitetura tradicional japonesa:
 * muros brancos com telhas escuras e torres de canto, Portão Torii imponente ao Sul, pátio arborizado
 * com canteiros de grama, cerejeiras e bambuzais, Salão Principal com varanda (engawa) e telhado duplo,
 * Pagode iluminado de 3 andares, Grande Pavilhão de Madeira com beirais, Dojo de Treino detalhado,
 * lago koi luminoso com ponte arqueada, pista de treino e quiosque do Quadro de Missões.
 * Usa MutableBlockPos + FAST_FLAGS (zero alocação por bloco).
 */
public final class InstituteBuilder {
	private static final int F = TerrainGrader.FAST_FLAGS;

	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockState GRASS_BLOCK = Blocks.GRASS_BLOCK.defaultBlockState();
	private static final BlockState SHORT_GRASS = Blocks.SHORT_GRASS.defaultBlockState();
	private static final BlockState FERN = Blocks.FERN.defaultBlockState();
	private static final BlockState AZALEA = Blocks.AZALEA.defaultBlockState();
	private static final BlockState FLOWERING_AZALEA = Blocks.FLOWERING_AZALEA.defaultBlockState();
	private static final BlockState OXEYE_DAISY = Blocks.OXEYE_DAISY.defaultBlockState();
	private static final BlockState WHITE_TULIP = Blocks.WHITE_TULIP.defaultBlockState();
	private static final BlockState LILY_VALLEY = Blocks.LILY_OF_THE_VALLEY.defaultBlockState();
	private static final BlockState PINK_PETALS_2 = Blocks.PINK_PETALS.defaultBlockState()
			.setValue(PinkPetalsBlock.AMOUNT, 2);
	private static final BlockState PINK_PETALS_4 = Blocks.PINK_PETALS.defaultBlockState()
			.setValue(PinkPetalsBlock.AMOUNT, 4);
	private static final BlockState BAMBOO_STEM = Blocks.BAMBOO.defaultBlockState();
	private static final BlockState BAMBOO_TOP = Blocks.BAMBOO.defaultBlockState()
			.setValue(BambooStalkBlock.LEAVES, BambooLeaves.LARGE);
	private static final BlockState SUGAR_CANE = Blocks.SUGAR_CANE.defaultBlockState();

	private static final BlockState STONE_BRICK = Blocks.STONE_BRICKS.defaultBlockState();
	private static final BlockState MOSSY_BRICK = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
	private static final BlockState CRACKED_BRICK = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
	private static final BlockState MOSSY_COBBLE = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
	private static final BlockState SMOOTH_STONE = Blocks.SMOOTH_STONE.defaultBlockState();
	private static final BlockState ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
	private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
	private static final BlockState WHITE_WALL = Blocks.WHITE_CONCRETE.defaultBlockState();
	private static final BlockState CALCITE = Blocks.CALCITE.defaultBlockState();
	private static final BlockState DARK_LOG = Blocks.DARK_OAK_LOG.defaultBlockState();
	private static final BlockState STRIPPED_DARK = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
	private static final BlockState DARK_PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
	private static final BlockState DARK_SLAB = Blocks.DARK_OAK_SLAB.defaultBlockState();
	private static final BlockState DARK_FENCE = Blocks.DARK_OAK_FENCE.defaultBlockState();
	private static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
	private static final BlockState SPRUCE_SLAB = Blocks.SPRUCE_SLAB.defaultBlockState();
	private static final BlockState BAMBOO_FLOOR = Blocks.BAMBOO_MOSAIC.defaultBlockState();
	private static final BlockState ROOF_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
	private static final BlockState ROOF_SLAB = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
	private static final BlockState ROOF_TOP_SLAB = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
			.setValue(SlabBlock.TYPE, SlabType.TOP);
	private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
	private static final BlockState RED_TORII = Blocks.RED_CONCRETE.defaultBlockState();
	private static final BlockState RED_TERRACOTTA = Blocks.RED_TERRACOTTA.defaultBlockState();
	private static final BlockState RED_CARPET = Blocks.RED_CARPET.defaultBlockState();
	private static final BlockState GLASS_PANE = Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState();
	private static final BlockState WARM_GLASS = Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
	private static final BlockState SHROOMLIGHT = Blocks.SHROOMLIGHT.defaultBlockState();
	private static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
	private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
	private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true);
	private static final BlockState WALL_STONE = Blocks.STONE_BRICK_WALL.defaultBlockState();
	private static final BlockState BOOKSHELF = Blocks.BOOKSHELF.defaultBlockState();
	private static final BlockState FLOWER_POT_AZALEA = Blocks.POTTED_FLOWERING_AZALEA.defaultBlockState();
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();
	private static final BlockState LILY = Blocks.LILY_PAD.defaultBlockState();
	private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
	private static final BlockState CLAY = Blocks.CLAY.defaultBlockState();
	private static final BlockState PACKED_DIRT = Blocks.COARSE_DIRT.defaultBlockState();
	private static final BlockState PACKED_MUD = Blocks.PACKED_MUD.defaultBlockState();
	private static final BlockState TERRACOTTA = Blocks.TERRACOTTA.defaultBlockState();
	private static final BlockState SAND = Blocks.SAND.defaultBlockState();
	private static final BlockState CHERRY_LOG = Blocks.CHERRY_LOG.defaultBlockState();
	private static final BlockState CHERRY_LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState();
	private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState();
	private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
	private static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
	private static final BlockState OXIDIZED_COPPER = Blocks.OXIDIZED_COPPER.defaultBlockState();
	private static final BlockState LIGHTNING_ROD = Blocks.LIGHTNING_ROD.defaultBlockState();

	private InstituteBuilder() {}

	public static void buildAll(ServerLevel level, int ix, int iy, int iz) {
		// 1. Nivelamento de todos os chunks da pegada (88×88 + margem 8).
		int reach = SiteLayout.INSTITUTE_HALF + SiteLayout.BLEND_MARGIN;
		int minCx = (ix - reach) >> 4;
		int maxCx = (ix + reach) >> 4;
		int minCz = (iz - reach) >> 4;
		int maxCz = (iz + reach) >> 4;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				level.getChunk(cx, cz);
				TerrainGrader.gradeChunkSlice(level, cx, cz, ix, iz, iy,
						SiteLayout.INSTITUTE_HALF, SiteLayout.BLEND_MARGIN, 34);
			}
		}

		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		buildCourtyardAndPaths(level, p, ix, iy, iz);
		buildPerimeterWallsAndGate(level, p, ix, iy, iz);
		buildMainHall(level, p, ix, iy, iz);
		buildPagoda(level, p, ix - 26, iy, iz - 4);
		buildGrandWoodenHall(level, p, ix + 24, iy, iz - 24);
		buildTrainingDojoAndYard(level, p, ix, iy, iz);
		buildKoiPondAndBridge(level, p, ix, iy, iz);
		buildTrackCorner(level, p, ix, iy, iz);
		buildTreesAndLanterns(level, p, ix, iy, iz);
		buildMissionBoardKiosk(level, p, ix + SiteLayout.boardOffsetX(), iy + SiteLayout.boardOffsetY(), iz + SiteLayout.boardOffsetZ());
		buildLushGrassAndGardens(level, p, ix, iy, iz);

		// Boneco de Treino fixo no pátio de treino ao lado de Yuji Itadori.
		TrainingDummyEntity.spawn(level, ix - 15.5, iy + 1.0, iz + 14.5, 270f);

		// Expansão Bloco 3: Pista de Corrida / Campo Atlético acoplada ao lado Leste (Delegação de Kyoto).
		buildAthleticTrack(level, ix, iy, iz);
	}

	/**
	 * Constrói a Pista de Corrida (Campo Atlético) acoplada ao lado Leste da Escola Jujutsu (x: +45..+113, z: -34..+34),
	 * com muro tradicional japonês, talude gramado com escadas de pedra, pista oval em terracota vermelha com faixas
	 * brancas e gramado interno com áreas de treino. Também abre a passagem no muro leste da Escola (x = +44).
	 */
	public static void buildAthleticTrack(ServerLevel level, int ix, int iy, int iz) {
		int minX = ix + SiteLayout.TRACK_MIN_X;
		int maxX = ix + SiteLayout.TRACK_MAX_X;
		int minZ = iz + SiteLayout.TRACK_MIN_Z;
		int maxZ = iz + SiteLayout.TRACK_MAX_Z;
		int trackCx = ix + SiteLayout.TRACK_CENTER_X;
		int trackCz = iz + SiteLayout.TRACK_CENTER_Z;
		int floorY = iy + SiteLayout.TRACK_FLOOR_OFFSET_Y;

		// 1. Nivelamento SOMENTE da pegada da Pista e sua faixa externa (x >= minX, NUNCA invade x <= ix + 44 da Escola).
		int margin = SiteLayout.BLEND_MARGIN;
		int minCx = minX >> 4;
		int maxCx = (maxX + margin) >> 4;
		int minCz = (minZ - margin) >> 4;
		int maxCz = (maxZ + margin) >> 4;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				level.getChunk(cx, cz);
			}
		}

		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		BlockState dirt = Blocks.DIRT.defaultBlockState();
		BlockState stone = Blocks.STONE.defaultBlockState();

		// Faixa externa de transição suave ao Norte, Sul e Leste da Pista (sempre x >= minX).
		int outerMaxX = maxX + margin;
		int outerMinZ = minZ - margin;
		int outerMaxZ = maxZ + margin;
		for (int x = minX; x <= outerMaxX; x++) {
			for (int z = outerMinZ; z <= outerMaxZ; z++) {
				if (x <= maxX && z >= minZ && z <= maxZ) {
					continue;
				}
				int distOut = Math.max(Math.max(0, x - maxX), Math.max(Math.max(0, minZ - z), Math.max(0, z - maxZ)));
				int surfY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
				int targetY = SiteLayout.blendHeight(iy, surfY, distOut, margin);
				int topClear = Math.min(level.getMaxBuildHeight() - 1, Math.max(surfY + 12, targetY + 14));
				for (int y = topClear; y > targetY; y--) {
					p.set(x, y, z);
					if (!level.getBlockState(p).isAir()) {
						level.setBlock(p, AIR, F);
					}
				}
				set(level, p, x, targetY, z, GRASS_BLOCK);
				for (int y = targetY - 1; y >= targetY - 6; y--) {
					set(level, p, x, y, z, y >= targetY - 3 ? dirt : stone);
				}
			}
		}

		// Restaura o muro leste da Escola (x = ix + 44) e limpa eventual terra residual em x = ix + 36..43 (saves da versão 2).
		int gateX = ix + SiteLayout.INSTITUTE_HALF;
		for (int x = gateX - 8; x < gateX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				for (int y = iy + 1; y <= iy + 14; y++) {
					p.set(x, y, z);
					BlockState cur = level.getBlockState(p);
					if (cur.is(Blocks.DIRT) || cur.is(Blocks.GRASS_BLOCK)) {
						level.setBlock(p, AIR, F);
					}
				}
			}
		}
		for (int z = iz - 38; z <= iz + 38; z++) {
			if (z >= iz + SiteLayout.TRACK_GATE_Z_MIN - 1 && z <= iz + SiteLayout.TRACK_GATE_Z_MAX + 1) {
				continue;
			}
			set(level, p, gateX, iy, z, GRASS_BLOCK);
			buildTrackWallColumn(level, p, gateX, iy, z);
			for (int y = iy + 6; y <= iy + 14; y++) {
				set(level, p, gateX, y, z, AIR);
			}
		}
		// Trilha pavimentada ligando o caminho Leste-Oeste da Escola (dx = 25..43, dz = -3..0) até o portão da Pista.
		for (int x = ix + 25; x < gateX; x++) {
			for (int z = iz - 3; z <= iz; z++) {
				set(level, p, x, iy, z, SMOOTH_STONE);
				for (int y = iy + 1; y <= iy + 5; y++) {
					set(level, p, x, y, z, AIR);
				}
			}
		}

		// 2. Piso rebaixado (floorY), talude gramado em 2 degraus ao redor e limpeza aérea.
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				int distWall = Math.min(Math.min(x - minX, maxX - x), Math.min(z - minZ, maxZ - z));
				int targetY;
				if (distWall <= 3) {
					targetY = iy;
				} else if (distWall <= 5) {
					targetY = iy - 1;
				} else {
					targetY = floorY;
				}
				// Base sólida abaixo do terreno para evitar buracos/cavernas abertas
				for (int y = floorY - 3; y < targetY; y++) {
					set(level, p, x, y, z, y < floorY - 1 ? stone : dirt);
				}
				// Limpeza de ar acima do piso/talude
				for (int y = targetY + 1; y <= iy + 14; y++) {
					set(level, p, x, y, z, AIR);
				}

				if (targetY > floorY) {
					// Talude gramado
					set(level, p, x, targetY, z, GRASS_BLOCK);
				} else {
					// Piso do campo atlético: pista oval (cápsula Norte–Sul)
					int dx = x - trackCx;
					int dz = z - trackCz;
					int dzClamped = Math.max(-11, Math.min(11, dz));
					double dist = Math.hypot(dx, dz - dzClamped);
					BlockState top;
					if (dist <= 11.5) {
						// Gramado interno com 2 áreas de treino retangulares em musgo (fiel à referência)
						boolean mainSquare = Math.abs(dx) <= 6 && Math.abs(dz) <= 6;
						boolean northSquare = Math.abs(dx) <= 4 && dz >= -14 && dz <= -9;
						top = (mainSquare || northSquare) ? MOSS : GRASS_BLOCK;
					} else if (dist <= 18.5) {
						// Pista oval vermelha com faixas brancas de raia
						boolean laneLine = dist <= 12.2 || (dist >= 14.9 && dist <= 15.4) || dist >= 17.8;
						top = laneLine ? WHITE_WALL : RED_TERRACOTTA;
					} else {
						// Terra batida / areia compactada nos cantos externos entre a curva e o talude
						int h = ((x * 31) ^ (z * 17)) & 7;
						top = h == 0 ? SAND : (h <= 3 ? PACKED_MUD : PACKED_DIRT);
					}
					set(level, p, x, floorY, z, top);
				}
			}
		}

		// 3. Passagem no muro leste da Escola (x = ix + 44, z = iz - 3..iz + 3) + escada de pedra descendo ao campo.
		for (int z = iz + SiteLayout.TRACK_GATE_Z_MIN; z <= iz + SiteLayout.TRACK_GATE_Z_MAX; z++) {
			set(level, p, gateX, iy, z, STONE_BRICK);
			for (int y = iy + 1; y <= iy + 5; y++) {
				set(level, p, gateX, y, z, AIR);
			}
			// Caminho de pedra até a borda do talude e degraus descendo para floorY
			for (int x = minX; x <= minX + 3; x++) {
				set(level, p, x, iy, z, SMOOTH_STONE);
			}
			for (int x = minX + 4; x <= minX + 5; x++) {
				set(level, p, x, iy - 1, z, SMOOTH_STONE);
			}
			set(level, p, minX + 6, floorY, z, SMOOTH_STONE);
		}
		// Pilares e lanternas do portão leste
		for (int side : new int[]{SiteLayout.TRACK_GATE_Z_MIN - 1, SiteLayout.TRACK_GATE_Z_MAX + 1}) {
			int pz = iz + side;
			for (int y = iy + 1; y <= iy + 5; y++) {
				set(level, p, gateX, y, pz, DARK_LOG);
			}
			set(level, p, gateX, iy + 6, pz, ROOF_TILE);
			set(level, p, gateX + 1, iy + 1, pz, LANTERN);
		}
		for (int z = iz + SiteLayout.TRACK_GATE_Z_MIN - 1; z <= iz + SiteLayout.TRACK_GATE_Z_MAX + 1; z++) {
			set(level, p, gateX, iy + 6, z, ROOF_TILE);
		}

		// 4. Escadinhas de pedra decorativas no talude leste (como na imagem de referência).
		for (int stairCenter : new int[]{-11, 11}) {
			for (int dz = -1; dz <= 1; dz++) {
				int sz = trackCz + stairCenter + dz;
				for (int x = maxX - 3; x <= maxX - 1; x++) {
					set(level, p, x, iy, sz, SMOOTH_STONE);
				}
				for (int x = maxX - 5; x <= maxX - 4; x++) {
					set(level, p, x, iy - 1, sz, SMOOTH_STONE);
				}
			}
		}

		// 5. Muro tradicional japonês cercando a Pista (Norte, Sul e Leste).
		for (int x = minX; x <= maxX; x++) {
			buildTrackWallColumn(level, p, x, iy, minZ);
			buildTrackWallColumn(level, p, x, iy, maxZ);
		}
		for (int z = minZ; z <= maxZ; z++) {
			buildTrackWallColumn(level, p, maxX, iy, z);
		}

		// 6. Iluminação suave nos quatro cantos externos do campo.
		int[][] lamps = {
				{minX + 8, minZ + 8}, {maxX - 8, minZ + 8},
				{minX + 8, maxZ - 8}, {maxX - 8, maxZ - 8}
		};
		for (int[] lamp : lamps) {
			set(level, p, lamp[0], floorY + 1, lamp[1], WALL_STONE);
			set(level, p, lamp[0], floorY + 2, lamp[1], WALL_STONE);
			set(level, p, lamp[0], floorY + 3, lamp[1], LANTERN);
		}
	}

	private static void buildTrackWallColumn(ServerLevel level, BlockPos.MutableBlockPos p, int x, int iy, int z) {
		set(level, p, x, iy + 1, z, STONE_BRICK);
		set(level, p, x, iy + 2, z, WHITE_WALL);
		set(level, p, x, iy + 3, z, WHITE_WALL);
		set(level, p, x, iy + 4, z, ROOF_TILE);
		set(level, p, x, iy + 5, z, ROOF_SLAB);
	}

	private static void set(ServerLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState state) {
		p.set(x, y, z);
		level.setBlock(p, state, F);
	}

	private static void fill(ServerLevel level, BlockPos.MutableBlockPos p,
			int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					p.set(x, y, z);
					level.setBlock(p, state, F);
				}
			}
		}
	}

	private static BlockState roofStair(Direction facing) {
		return Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
				.setValue(StairBlock.FACING, facing)
				.setValue(StairBlock.HALF, Half.BOTTOM);
	}

	private static BlockState darkStair(Direction facing) {
		return Blocks.DARK_OAK_STAIRS.defaultBlockState()
				.setValue(StairBlock.FACING, facing)
				.setValue(StairBlock.HALF, Half.BOTTOM);
	}

	private static BlockState stoneStair(Direction facing) {
		return Blocks.STONE_BRICK_STAIRS.defaultBlockState()
				.setValue(StairBlock.FACING, facing)
				.setValue(StairBlock.HALF, Half.BOTTOM);
	}

	private static int hash2(int x, int z) {
		int h = x * 374761393 + z * 668265263;
		h = (h ^ (h >> 13)) * 1274126177;
		return h ^ (h >> 16);
	}

	/** Retorna true se (dx, dz) está próximo demais de algum NPC, spawn, mural ou boneco para colocar folhagem. */
	private static boolean isProtectedSpot(int dx, int dz) {
		if (Math.abs(dx - SiteLayout.spawnOffsetX()) <= 2 && Math.abs(dz - SiteLayout.spawnOffsetZ()) <= 2) {
			return true;
		}
		if (Math.abs(dx - SiteLayout.boardOffsetX()) <= 2 && Math.abs(dz - SiteLayout.boardOffsetZ()) <= 2) {
			return true;
		}
		if (Math.abs(dx + 15) <= 2 && Math.abs(dz - 14) <= 2) {
			return true;
		}
		for (int r = 0; r < Quests.INSTITUTE_NPCS; r++) {
			if (Math.abs(dx - SiteLayout.npcOffsetX(r)) <= 1 && Math.abs(dz - SiteLayout.npcOffsetZ(r)) <= 1) {
				return true;
			}
		}
		return false;
	}

	/** Pátio central com passeios de pedra polida, pedras de jardim e canteiros gramados simétricos. */
	private static void buildCourtyardAndPaths(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		// Avenida central Sul → Norte (dx ∈ [-4..+4], bordas polidas e lajes naturais)
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -13; dz <= 46; dz++) {
				BlockState floor;
				if (Math.abs(dx) == 4) {
					floor = ((dz & 3) == 0) ? MOSSY_BRICK : ANDESITE;
				} else if (Math.abs(dx) == 0 && (dz & 1) == 0) {
					floor = SMOOTH_STONE;
				} else {
					int h = hash2(dx, dz) & 7;
					floor = h == 0 ? STONE_BRICK : (h == 1 ? MOSSY_BRICK : (h <= 3 ? SMOOTH_STONE : GRAVEL));
				}
				set(level, p, ix + dx, iy, iz + dz, floor);
			}
		}
		// Praça central diante do Salão Principal com dois canteiros gramados zen nas laterais (Yuki em +8,-8 fica livre)
		for (int dx = -14; dx <= 14; dx++) {
			for (int dz = -13; dz <= 4; dz++) {
				boolean inWestGarden = dx >= -13 && dx <= -9 && dz >= -8 && dz <= -5;
				boolean inEastGarden = dx >= 10 && dx <= 13 && dz >= -8 && dz <= -5;
				if (inWestGarden || inEastGarden) {
					boolean curb = dx == -13 || dx == -9 || dx == 10 || dx == 13 || dz == -8 || dz == -5;
					set(level, p, ix + dx, iy, iz + dz, curb ? ANDESITE : (((dx + dz) & 3) == 0 ? MOSS : GRASS_BLOCK));
					continue;
				}
				boolean border = Math.abs(dx) == 14 || dz == -13 || dz == 4;
				int h = hash2(dx, dz) & 7;
				BlockState floor = border ? ANDESITE
						: (h <= 2 ? SMOOTH_STONE : (h == 3 ? STONE_BRICK : GRAVEL));
				set(level, p, ix + dx, iy, iz + dz, floor);
			}
		}
		// Decoração dos dois canteiros zen do pátio central (pedra, lanterna central e arbustos)
		for (int gx : new int[]{-11, 11}) {
			set(level, p, ix + gx, iy + 1, iz - 7, WALL_STONE);
			set(level, p, ix + gx, iy + 2, iz - 7, LANTERN);
			set(level, p, ix + gx, iy + 1, iz - 6, FLOWERING_AZALEA);
			set(level, p, ix + gx + (gx < 0 ? 1 : 1), iy + 1, iz - 7, FERN);
			set(level, p, ix + gx + (gx < 0 ? -1 : 1), iy + 1, iz - 6, MOSSY_COBBLE);
		}
		// Caminho Leste-Oeste ligando Pagode/Dojo ↔ Lago/Ponte ↔ Grande Pavilhão
		for (int dx = -22; dx <= 24; dx++) {
			for (int dz = -4; dz <= -1; dz++) {
				BlockState floor = (dz == -4 || dz == -1) ? ANDESITE : (((dx + dz) & 2) == 0 ? SMOOTH_STONE : GRAVEL);
				set(level, p, ix + dx, iy, iz + dz, floor);
			}
		}
		// Caminho até o Grande Pavilhão (NE)
		for (int dx = 10; dx <= 25; dx++) {
			for (int dz = -13; dz <= -10; dz++) {
				BlockState floor = (dz == -13 || dz == -10) ? ANDESITE : (((dx + dz) & 2) == 0 ? SMOOTH_STONE : GRAVEL);
				set(level, p, ix + dx, iy, iz + dz, floor);
			}
		}
		// Trilha até a escada do Grande Pavilhão
		for (int dx = 22; dx <= 26; dx++) {
			for (int dz = -16; dz <= -13; dz++) {
				set(level, p, ix + dx, iy, iz + dz, (dx == 22 || dx == 26) ? ANDESITE : SMOOTH_STONE);
			}
		}
		// Trilha ligando a avenida ao quiosque do Quadro e à ponte do lago
		for (int dx = 5; dx <= 15; dx++) {
			for (int dz = 11; dz <= 13; dz++) {
				set(level, p, ix + dx, iy, iz + dz, (dz == 11 || dz == 13) ? ANDESITE : SMOOTH_STONE);
			}
		}
	}

	/** Muro tradicional branco/pedra com torres de canto, Portão Sul coberto e grande Portão Torii. */
	private static void buildPerimeterWallsAndGate(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		int w = 41;
		for (int d = -w; d <= w; d++) {
			// Muro Norte
			wallColumn(level, p, ix + d, iy, iz - w, Math.abs(d) % 6 == 0, true);
			// Muro Sul (com abertura para o Portão Principal em dx ∈ [-4..+4])
			if (Math.abs(d) > 4) {
				wallColumn(level, p, ix + d, iy, iz + w, Math.abs(d) % 6 == 0, true);
			}
			// Muro Oeste e Leste
			wallColumn(level, p, ix - w, iy, iz + d, Math.abs(d) % 6 == 0, false);
			wallColumn(level, p, ix + w, iy, iz + d, Math.abs(d) % 6 == 0, false);
		}

		// 4 Torres de canto tradicionais nos vértices do muro
		int[][] corners = {{-w, -w}, {w, -w}, {-w, w}, {w, w}};
		for (int[] c : corners) {
			buildCornerTower(level, p, ix + c[0], iy, iz + c[1]);
		}

		// Portão de madeira coberto (Chūmon) no muro Sul (dz = +41)
		fill(level, p, ix - 5, iy + 1, iz + w - 1, ix - 4, iy + 5, iz + w + 1, DARK_LOG);
		fill(level, p, ix + 4, iy + 1, iz + w - 1, ix + 5, iy + 5, iz + w + 1, DARK_LOG);
		fill(level, p, ix - 5, iy + 1, iz + w, ix - 5, iy + 2, iz + w, STONE_BRICK);
		fill(level, p, ix + 5, iy + 1, iz + w, ix + 5, iy + 2, iz + w, STONE_BRICK);
		fill(level, p, ix - 6, iy + 5, iz + w - 1, ix + 6, iy + 5, iz + w + 1, DARK_PLANKS);
		fill(level, p, ix - 7, iy + 6, iz + w - 2, ix + 7, iy + 6, iz + w + 2, ROOF_TILE);
		for (int dx = -7; dx <= 7; dx++) {
			set(level, p, ix + dx, iy + 6, iz + w - 2, roofStair(Direction.SOUTH));
			set(level, p, ix + dx, iy + 6, iz + w + 2, roofStair(Direction.NORTH));
		}
		fill(level, p, ix - 6, iy + 7, iz + w - 1, ix + 6, iy + 7, iz + w + 1, ROOF_TILE);
		fill(level, p, ix - 5, iy + 8, iz + w, ix + 5, iy + 8, iz + w, ROOF_SLAB);
		set(level, p, ix - 7, iy + 7, iz + w, GOLD);
		set(level, p, ix + 7, iy + 7, iz + w, GOLD);
		set(level, p, ix - 3, iy + 4, iz + w, HANGING_LANTERN);
		set(level, p, ix + 3, iy + 4, iz + w, HANGING_LANTERN);
		set(level, p, ix, iy + 4, iz + w, HANGING_LANTERN);

		// Grande Portão Torii vermelhão (dz = +45) com bases de pedra, travessa dupla e lanternas
		int tz = iz + 45;
		fill(level, p, ix - 4, iy + 1, tz, ix - 4, iy + 8, tz, RED_TORII);
		fill(level, p, ix + 4, iy + 1, tz, ix + 4, iy + 8, tz, RED_TORII);
		fill(level, p, ix - 4, iy + 1, tz, ix - 4, iy + 2, tz, STONE_BRICK);
		fill(level, p, ix + 4, iy + 1, tz, ix + 4, iy + 2, tz, STONE_BRICK);
		fill(level, p, ix - 6, iy + 6, tz, ix + 6, iy + 6, tz, RED_TERRACOTTA);
		fill(level, p, ix - 7, iy + 8, tz, ix + 7, iy + 8, tz, RED_TORII);
		fill(level, p, ix - 8, iy + 9, tz, ix + 8, iy + 9, tz, ROOF_SLAB);
		set(level, p, ix - 8, iy + 9, tz, roofStair(Direction.EAST));
		set(level, p, ix + 8, iy + 9, tz, roofStair(Direction.WEST));
		set(level, p, ix, iy + 7, tz, DARK_PLANKS);
		set(level, p, ix, iy + 9, tz, GOLD);
		// Lanternas Toro flanqueando o Torii
		for (int side : new int[]{-6, 6}) {
			set(level, p, ix + side, iy + 1, tz + 1, STONE_BRICK);
			set(level, p, ix + side, iy + 2, tz + 1, WALL_STONE);
			set(level, p, ix + side, iy + 3, tz + 1, LANTERN);
		}
	}

	private static void buildCornerTower(ServerLevel level, BlockPos.MutableBlockPos p, int cx, int iy, int cz) {
		fill(level, p, cx - 1, iy + 1, cz - 1, cx + 1, iy + 2, cz + 1, STONE_BRICK);
		fill(level, p, cx - 1, iy + 3, cz - 1, cx + 1, iy + 5, cz + 1, WHITE_WALL);
		for (int dx : new int[]{-1, 1}) {
			for (int dz : new int[]{-1, 1}) {
				fill(level, p, cx + dx, iy + 3, cz + dz, cx + dx, iy + 5, cz + dz, DARK_LOG);
			}
		}
		set(level, p, cx, iy + 4, cz, SHROOMLIGHT);
		fill(level, p, cx - 2, iy + 6, cz - 2, cx + 2, iy + 6, cz + 2, ROOF_SLAB);
		fill(level, p, cx - 1, iy + 7, cz - 1, cx + 1, iy + 7, cz + 1, ROOF_TILE);
		set(level, p, cx, iy + 8, cz, GOLD);
	}

	private static void wallColumn(ServerLevel level, BlockPos.MutableBlockPos p,
			int x, int iy, int z, boolean pillar, boolean eastWest) {
		int h = hash2(x, z) & 7;
		set(level, p, x, iy + 1, z, h == 0 ? MOSSY_BRICK : (h == 1 ? CRACKED_BRICK : STONE_BRICK));
		set(level, p, x, iy + 2, z, STONE_BRICK);
		set(level, p, x, iy + 3, z, pillar ? DARK_LOG : WHITE_WALL);
		set(level, p, x, iy + 4, z, pillar ? DARK_LOG : CALCITE);
		set(level, p, x, iy + 5, z, ROOF_TILE);
		if (eastWest) {
			set(level, p, x, iy + 5, z - 1, ROOF_TOP_SLAB);
			set(level, p, x, iy + 5, z + 1, ROOF_TOP_SLAB);
		} else {
			set(level, p, x - 1, iy + 5, z, ROOF_TOP_SLAB);
			set(level, p, x + 1, iy + 5, z, ROOF_TOP_SLAB);
		}
	}

	/** Salão Principal do Diretor Masamichi Yaga (Norte-Centro, varanda engawa, interior tatami e telhado duplo). */
	private static void buildMainHall(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		int x0 = ix - 10, x1 = ix + 10;
		int z0 = iz - 30, z1 = iz - 15;
		// Pódio elevado de pedra + varanda externa (engawa) de madeira escura
		fill(level, p, x0 - 2, iy + 1, z0 - 2, x1 + 2, iy + 2, z1 + 2, STONE_BRICK);
		fill(level, p, x0 - 1, iy + 2, z0 - 1, x1 + 1, iy + 2, z1 + 1, DARK_PLANKS);
		fill(level, p, x0, iy + 2, z0, x1, iy + 2, z1, BAMBOO_FLOOR);

		// Escadaria frontal imponente (Sul) com muretas e lanternas
		for (int dx = -3; dx <= 3; dx++) {
			set(level, p, ix + dx, iy + 1, z1 + 3, stoneStair(Direction.NORTH));
			set(level, p, ix + dx, iy + 2, z1 + 2, stoneStair(Direction.NORTH));
			set(level, p, ix + dx, iy + 2, z1 + 1, DARK_PLANKS);
		}
		for (int side : new int[]{-4, 4}) {
			set(level, p, ix + side, iy + 1, z1 + 3, STONE_BRICK);
			set(level, p, ix + side, iy + 2, z1 + 2, STONE_BRICK);
			set(level, p, ix + side, iy + 3, z1 + 2, WALL_STONE);
			set(level, p, ix + side, iy + 4, z1 + 2, LANTERN);
		}

		// Corrimão e pilares da varanda (engawa) + beiral baixo
		for (int x = x0 - 2; x <= x1 + 2; x++) {
			if (Math.abs(x - ix) > 3) {
				set(level, p, x, iy + 3, z1 + 2, DARK_FENCE);
			}
			set(level, p, x, iy + 3, z0 - 2, DARK_FENCE);
		}
		for (int z = z0 - 2; z <= z1 + 2; z++) {
			set(level, p, x0 - 2, iy + 3, z, DARK_FENCE);
			set(level, p, x1 + 2, iy + 3, z, DARK_FENCE);
		}
		// Pilares de canto da varanda + lanternas pendentes frontais
		int[][] verandaPosts = {
				{x0 - 2, z1 + 2}, {x1 + 2, z1 + 2}, {x0 - 2, z0 - 2}, {x1 + 2, z0 - 2},
				{ix - 5, z1 + 2}, {ix + 5, z1 + 2}
		};
		for (int[] vp : verandaPosts) {
			fill(level, p, vp[0], iy + 3, vp[1], vp[0], iy + 7, vp[1], STRIPPED_DARK);
		}
		// Beiral baixo cobrindo a varanda (y = iy + 8)
		for (int x = x0 - 3; x <= x1 + 3; x++) {
			set(level, p, x, iy + 7, z1 + 3, roofStair(Direction.NORTH));
			set(level, p, x, iy + 7, z0 - 3, roofStair(Direction.SOUTH));
			set(level, p, x, iy + 8, z1 + 2, ROOF_TILE);
			set(level, p, x, iy + 8, z0 - 2, ROOF_TILE);
		}
		for (int z = z0 - 3; z <= z1 + 3; z++) {
			set(level, p, x0 - 3, iy + 7, z, roofStair(Direction.EAST));
			set(level, p, x1 + 3, iy + 7, z, roofStair(Direction.WEST));
			set(level, p, x0 - 2, iy + 8, z, ROOF_TILE);
			set(level, p, x1 + 2, iy + 8, z, ROOF_TILE);
		}
		set(level, p, ix - 3, iy + 6, z1 + 2, HANGING_LANTERN);
		set(level, p, ix + 3, iy + 6, z1 + 2, HANGING_LANTERN);

		// Paredes e pilares do salão (altura 6: iy+3 .. iy+8)
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
				if (!edge) {
					continue;
				}
				boolean frontDoor = z == z1 && Math.abs(x - ix) <= 2;
				boolean pillar = (x == x0 || x == x1) && (z == z0 || z == z1 || (z - z0) % 5 == 0)
						|| (z == z0 || z == z1) && (x - x0) % 5 == 0;
				for (int y = iy + 3; y <= iy + 8; y++) {
					if (frontDoor && y <= iy + 6) {
						set(level, p, x, y, z, AIR);
					} else if (pillar || y == iy + 8) {
						set(level, p, x, y, z, DARK_LOG);
					} else if (y == iy + 3) {
						set(level, p, x, y, z, DARK_PLANKS);
					} else if (y >= iy + 5 && y <= iy + 6 && !frontDoor && ((x + z) % 2 == 0)) {
						set(level, p, x, y, z, GLASS_PANE);
					} else {
						set(level, p, x, y, z, (y == iy + 4) ? WHITE_WALL : CALCITE);
					}
				}
			}
		}
		// Teto interno de madeira com vigas
		fill(level, p, x0 + 1, iy + 8, z0 + 1, x1 - 1, iy + 8, z1 - 1, SPRUCE_SLAB);

		// Interior rico: tapete central, escrivaninha do Diretor Yaga em (0, +3, -24), estantes, vasos e lanternas
		fill(level, p, ix - 1, iy + 3, z0 + 3, ix + 1, iy + 3, z1, RED_CARPET);
		fill(level, p, ix - 2, iy + 3, iz - 22, ix + 2, iy + 3, iz - 22, DARK_PLANKS);
		set(level, p, ix - 2, iy + 4, iz - 22, LANTERN);
		set(level, p, ix + 2, iy + 4, iz - 22, FLOWER_POT_AZALEA);
		fill(level, p, x0 + 2, iy + 3, z0 + 1, ix - 3, iy + 6, z0 + 1, BOOKSHELF);
		fill(level, p, ix + 3, iy + 3, z0 + 1, x1 - 2, iy + 6, z0 + 1, BOOKSHELF);
		// Colunas internas simétricas
		for (int cx : new int[]{ix - 5, ix + 5}) {
			for (int cz : new int[]{iz - 26, iz - 19}) {
				fill(level, p, cx, iy + 3, cz, cx, iy + 7, cz, STRIPPED_DARK);
			}
		}
		set(level, p, ix - 5, iy + 7, iz - 22, HANGING_LANTERN);
		set(level, p, ix + 5, iy + 7, iz - 22, HANGING_LANTERN);
		set(level, p, ix, iy + 7, iz - 18, HANGING_LANTERN);
		set(level, p, ix, iy + 7, iz - 25, HANGING_LANTERN);
		set(level, p, x0 + 1, iy + 3, z1 - 1, DARK_PLANKS);
		set(level, p, x0 + 1, iy + 4, z1 - 1, FLOWER_POT_AZALEA);
		set(level, p, x1 - 1, iy + 3, z1 - 1, DARK_PLANKS);
		set(level, p, x1 - 1, iy + 4, z1 - 1, FLOWER_POT_AZALEA);

		// Telhado japonês principal escalonado com beiral largo e cumeeira dourada
		buildJapaneseRoof(level, p, x0 - 2, z0 - 2, x1 + 2, z1 + 2, iy + 9, 6);
	}

	/** Pagode tradicional iluminado de 3 andares (Oeste) com varandas, shoji e pináculo. */
	private static void buildPagoda(ServerLevel level, BlockPos.MutableBlockPos p, int cx, int iy, int cz) {
		fill(level, p, cx - 6, iy + 1, cz - 6, cx + 6, iy + 1, cz + 6, STONE_BRICK);
		// Escada de entrada voltada a Leste (para o caminho de Kusakabe)
		for (int dz = -1; dz <= 1; dz++) {
			set(level, p, cx + 7, iy + 1, cz + dz, stoneStair(Direction.WEST));
		}
		int y = iy + 2;
		int[] radii = {5, 4, 3};
		int[] heights = {5, 4, 4};
		for (int tier = 0; tier < 3; tier++) {
			int r = radii[tier];
			int h = heights[tier];
			// Luz interna quente em cada andar do pagode
			set(level, p, cx, y + 1, cz, SHROOMLIGHT);
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					boolean edge = Math.abs(dx) == r || Math.abs(dz) == r;
					if (!edge) {
						if (tier == 0) {
							set(level, p, cx + dx, y - 1, cz + dz, BAMBOO_FLOOR);
						}
						continue;
					}
					boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
					boolean door = tier == 0 && dx == r && Math.abs(dz) <= 1;
					boolean midWindow = (dx == 0 || dz == 0) && !door;
					for (int dy = 0; dy < h; dy++) {
						if (door && dy < 3) {
							set(level, p, cx + dx, y + dy, cz + dz, AIR);
						} else if (corner || dy == h - 1) {
							set(level, p, cx + dx, y + dy, cz + dz, DARK_LOG);
						} else if (midWindow && dy >= 1 && dy <= h - 2) {
							set(level, p, cx + dx, y + dy, cz + dz, WARM_GLASS);
						} else {
							set(level, p, cx + dx, y + dy, cz + dz, dy == 0 ? DARK_PLANKS : (dy == 1 ? WHITE_WALL : CALCITE));
						}
					}
				}
			}
			// Varanda de madeira nos andares 2 e 3
			if (tier > 0) {
				int br = r + 1;
				for (int dx = -br; dx <= br; dx++) {
					set(level, p, cx + dx, y, cz - br, DARK_FENCE);
					set(level, p, cx + dx, y, cz + br, DARK_FENCE);
				}
				for (int dz = -br; dz <= br; dz++) {
					set(level, p, cx - br, y, cz + dz, DARK_FENCE);
					set(level, p, cx + br, y, cz + dz, DARK_FENCE);
				}
			}
			// Beiral largo com escadas e pontas arrebitadas
			int er = r + 2;
			for (int dx = -er; dx <= er; dx++) {
				for (int dz = -er; dz <= er; dz++) {
					boolean onN = dz == -er, onS = dz == er, onW = dx == -er, onE = dx == er;
					if (onN || onS || onW || onE) {
						boolean tip = (onN || onS) && (onW || onE);
						if (tip) {
							set(level, p, cx + dx, y + h, cz + dz, ROOF_SLAB);
						} else if (onN) {
							set(level, p, cx + dx, y + h - 1, cz + dz, roofStair(Direction.SOUTH));
						} else if (onS) {
							set(level, p, cx + dx, y + h - 1, cz + dz, roofStair(Direction.NORTH));
						} else if (onW) {
							set(level, p, cx + dx, y + h - 1, cz + dz, roofStair(Direction.EAST));
						} else {
							set(level, p, cx + dx, y + h - 1, cz + dz, roofStair(Direction.WEST));
						}
					} else if (Math.abs(dx) == er - 1 || Math.abs(dz) == er - 1) {
						set(level, p, cx + dx, y + h, cz + dz, ROOF_TILE);
					}
				}
			}
			y += h + 1;
		}
		buildJapaneseRoof(level, p, cx - 4, cz - 4, cx + 4, cz + 4, y - 1, 4);
		int spireY = y + 3;
		set(level, p, cx, spireY, cz, GOLD);
		set(level, p, cx, spireY + 1, cz, OXIDIZED_COPPER);
		for (int s = 2; s <= 4; s++) {
			set(level, p, cx, spireY + s, cz, IRON_BARS);
		}
		set(level, p, cx, spireY + 5, cz, LIGHTNING_ROD);
	}

	/** Grande Pavilhão Elevado de Madeira (NE) com escadaria frontal, beiral intermediário e janelas luminosas. */
	private static void buildGrandWoodenHall(ServerLevel level, BlockPos.MutableBlockPos p, int cx, int iy, int cz) {
		int rx = 9, rz = 8;
		// Base robusta de pedra (altura 3) + escadaria frontal ao Sul
		fill(level, p, cx - rx - 1, iy + 1, cz - rz - 1, cx + rx + 1, iy + 3, cz + rz + 1, STONE_BRICK);
		for (int dx = -2; dx <= 2; dx++) {
			set(level, p, cx + dx, iy + 1, cz + rz + 3, stoneStair(Direction.NORTH));
			set(level, p, cx + dx, iy + 2, cz + rz + 2, stoneStair(Direction.NORTH));
			set(level, p, cx + dx, iy + 3, cz + rz + 1, stoneStair(Direction.NORTH));
		}
		set(level, p, cx - 3, iy + 4, cz + rz + 1, LANTERN);
		set(level, p, cx + 3, iy + 4, cz + rz + 1, LANTERN);

		// 4 andares em treliça de madeira escura com janelas quentes iluminadas por trás
		int base = iy + 4;
		int totalH = 12;
		for (int dx = -rx; dx <= rx; dx++) {
			for (int dz = -rz; dz <= rz; dz++) {
				boolean edge = Math.abs(dx) == rx || Math.abs(dz) == rz;
				if (!edge) {
					continue;
				}
				boolean frontDoor = dz == rz && Math.abs(dx) <= 1;
				boolean col = Math.abs(dx) % 3 == 0 || Math.abs(dz) % 3 == 0;
				for (int dy = 0; dy < totalH; dy++) {
					if (frontDoor && dy < 3) {
						set(level, p, cx + dx, base + dy, cz + dz, AIR);
						continue;
					}
					boolean beam = dy % 3 == 0;
					BlockState s;
					if (col || beam) {
						s = DARK_LOG;
					} else if (dy % 3 == 1 && ((dx + dz) & 1) == 0) {
						s = WARM_GLASS;
						// Luz sutil por trás da janela para brilhar à noite
						int ixIn = dx == -rx ? dx + 1 : (dx == rx ? dx - 1 : dx);
						int izIn = dz == -rz ? dz + 1 : (dz == rz ? dz - 1 : dz);
						set(level, p, cx + ixIn, base + dy, cz + izIn, SHROOMLIGHT);
					} else {
						s = (dy % 3 == 2) ? CALCITE : SPRUCE_PLANKS;
					}
					set(level, p, cx + dx, base + dy, cz + dz, s);
				}
			}
		}
		// Beiral intermediário ao redor do 2º andar para enriquecer a silhueta
		int midY = base + 6;
		for (int dx = -rx - 1; dx <= rx + 1; dx++) {
			set(level, p, cx + dx, midY, cz - rz - 1, roofStair(Direction.SOUTH));
			set(level, p, cx + dx, midY, cz + rz + 1, roofStair(Direction.NORTH));
		}
		for (int dz = -rz - 1; dz <= rz + 1; dz++) {
			set(level, p, cx - rx - 1, midY, cz + dz, roofStair(Direction.EAST));
			set(level, p, cx + rx + 1, midY, cz + dz, roofStair(Direction.WEST));
		}
		// Varanda frontal no topo do 4º andar (voltada para o pátio ao Sul) com lanternas
		fill(level, p, cx - rx + 1, base + totalH - 1, cz + rz + 1, cx + rx - 1, base + totalH - 1, cz + rz + 2, DARK_PLANKS);
		for (int dx = -rx + 1; dx <= rx - 1; dx++) {
			set(level, p, cx + dx, base + totalH, cz + rz + 2, DARK_FENCE);
		}
		set(level, p, cx - rx + 2, base + totalH + 1, cz + rz + 2, LANTERN);
		set(level, p, cx + rx - 2, base + totalH + 1, cz + rz + 2, LANTERN);

		buildJapaneseRoof(level, p, cx - rx - 2, cz - rz - 2, cx + rx + 2, cz + rz + 2, base + totalH, 6);
	}

	/** Dojo de Treino (Oeste-Sul) com interior mobiliado e pátio de areia batida. */
	private static void buildTrainingDojoAndYard(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		// Pátio de treino (dx ∈ [-17..-8], dz ∈ [+5..+18]) com textura natural e lanternas de canto
		for (int dx = -17; dx <= -8; dx++) {
			for (int dz = 5; dz <= 18; dz++) {
				boolean rim = dx == -17 || dx == -8 || dz == 5 || dz == 18;
				if (rim) {
					set(level, p, ix + dx, iy, iz + dz, ((dx + dz) & 3) == 0 ? MOSSY_BRICK : STONE_BRICK);
				} else {
					int h = hash2(dx, dz) & 7;
					set(level, p, ix + dx, iy, iz + dz, h <= 1 ? SAND : (h == 2 ? PACKED_MUD : PACKED_DIRT));
				}
			}
		}
		// Postes com lanterna nos cantos do pátio de treino
		for (int[] c : new int[][]{{-17, 5}, {-8, 5}, {-17, 18}, {-8, 18}}) {
			set(level, p, ix + c[0], iy + 1, iz + c[1], DARK_FENCE);
			set(level, p, ix + c[0], iy + 2, iz + c[1], LANTERN);
		}

		// Dojo coberto (dx ∈ [-33..-19], dz ∈ [+7..+21]) aberto para o pátio (Leste)
		int x0 = ix - 33, x1 = ix - 19;
		int z0 = iz + 7, z1 = iz + 21;
		fill(level, p, x0 - 1, iy, z0 - 1, x1 + 1, iy, z1 + 1, STONE_BRICK);
		fill(level, p, x0, iy, z0, x1, iy, z1, BAMBOO_FLOOR);
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
				if (!edge) {
					continue;
				}
				boolean openEast = x == x1 && Math.abs(z - (iz + 14)) <= 4;
				boolean pillar = (x == x0 || x == x1) && (z == z0 || z == z1 || (z - z0) % 4 == 0)
						|| (z == z0 || z == z1) && (x - x0) % 4 == 0;
				boolean window = !openEast && !pillar && ((x + z) % 2 == 0);
				for (int y = iy + 1; y <= iy + 5; y++) {
					if (openEast && y <= iy + 4) {
						set(level, p, x, y, z, AIR);
					} else if (pillar || y == iy + 5) {
						set(level, p, x, y, z, DARK_LOG);
					} else if (y == iy + 1) {
						set(level, p, x, y, z, DARK_PLANKS);
					} else if (window && (y == iy + 3 || y == iy + 4)) {
						set(level, p, x, y, z, GLASS_PANE);
					} else {
						set(level, p, x, y, z, y == iy + 2 ? WHITE_WALL : CALCITE);
					}
				}
			}
		}
		// Teto e iluminação acolhedora do Dojo
		fill(level, p, x0 + 1, iy + 5, z0 + 1, x1 - 1, iy + 5, z1 - 1, SPRUCE_SLAB);
		set(level, p, ix - 26, iy + 4, iz + 14, HANGING_LANTERN);
		set(level, p, ix - 22, iy + 4, iz + 14, HANGING_LANTERN);
		set(level, p, ix - 26, iy + 4, iz + 10, HANGING_LANTERN);
		set(level, p, ix - 26, iy + 4, iz + 18, HANGING_LANTERN);
		// Alojamento acolhedor no fundo Oeste do Dojo: 2 camas, estantes, tapete e vasos (Maki em -22, 12 fica livre)
		fill(level, p, ix - 29, iy + 1, iz + 13, ix - 24, iy + 1, iz + 15, RED_CARPET);
		placeBed(level, p, ix - 31, iy + 1, iz + 10, Direction.WEST);
		placeBed(level, p, ix - 31, iy + 1, iz + 18, Direction.WEST);
		fill(level, p, ix - 32, iy + 1, iz + 13, ix - 32, iy + 3, iz + 15, BOOKSHELF);
		set(level, p, ix - 32, iy + 1, iz + 8, DARK_PLANKS);
		set(level, p, ix - 32, iy + 2, iz + 8, LANTERN);
		set(level, p, ix - 32, iy + 1, iz + 20, DARK_PLANKS);
		set(level, p, ix - 32, iy + 2, iz + 20, FLOWER_POT_AZALEA);

		buildJapaneseRoof(level, p, x0 - 2, z0 - 2, x1 + 2, z1 + 2, iy + 6, 5);
	}

	private static void placeBed(ServerLevel level, BlockPos.MutableBlockPos p, int footX, int y, int footZ, Direction facing) {
		BlockState foot = Blocks.RED_BED.defaultBlockState()
				.setValue(BedBlock.FACING, facing)
				.setValue(BedBlock.PART, BedPart.FOOT);
		BlockState head = Blocks.RED_BED.defaultBlockState()
				.setValue(BedBlock.FACING, facing)
				.setValue(BedBlock.PART, BedPart.HEAD);
		set(level, p, footX, y, footZ, foot);
		set(level, p, footX + facing.getStepX(), y, footZ + facing.getStepZ(), head);
	}

	/** Lago koi ornamental a Leste com iluminação subaquática, margem verde com juncos e ponte arqueada. */
	private static void buildKoiPondAndBridge(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		int cx = ix + 24;
		int cz = iz + 12;
		for (int dx = -9; dx <= 9; dx++) {
			for (int dz = -10; dz <= 10; dz++) {
				double norm = (dx * dx) / 81.0 + (dz * dz) / 100.0;
				if (norm <= 0.85) {
					boolean lamp = (dx == 0 && Math.abs(dz) == 5) || (Math.abs(dx) == 4 && dz == 0);
					set(level, p, cx + dx, iy - 2, cz + dz, lamp ? SEA_LANTERN : (((dx + dz) & 2) == 0 ? CLAY : SAND));
					set(level, p, cx + dx, iy - 1, cz + dz, WATER);
					set(level, p, cx + dx, iy, cz + dz, WATER);
					if (norm > 0.30 && ((dx * 7 + dz * 13) & 11) == 0 && Math.abs(dz) > 2) {
						set(level, p, cx + dx, iy + 1, cz + dz, LILY);
					}
				} else if (norm <= 1.16) {
					int h = hash2(dx, dz) & 7;
					BlockState bank = h <= 2 ? MOSS : (h <= 4 ? GRASS_BLOCK : (h == 5 ? MOSSY_BRICK : STONE_BRICK));
					set(level, p, cx + dx, iy, cz + dz, bank);
					if (Math.abs(dz) > 2 && norm > 0.90) {
						if (h == 0) {
							set(level, p, cx + dx, iy + 1, cz + dz, SUGAR_CANE);
							set(level, p, cx + dx, iy + 2, cz + dz, SUGAR_CANE);
						} else if (h == 1) {
							set(level, p, cx + dx, iy + 1, cz + dz, FLOWERING_AZALEA);
						} else if (h == 2) {
							set(level, p, cx + dx, iy + 1, cz + dz, FERN);
						} else if (h == 3) {
							set(level, p, cx + dx, iy + 1, cz + dz, SHORT_GRASS);
						}
					}
				}
			}
		}
		// Ponte arqueada Leste-Oeste sobre o lago (dz ∈ [-1..+1])
		for (int dx = -9; dx <= 9; dx++) {
			int arch = Math.abs(dx) <= 3 ? 2 : (Math.abs(dx) <= 6 ? 1 : 0);
			int by = iy + arch;
			for (int dz = -1; dz <= 1; dz++) {
				if (Math.abs(dx) == 7 && arch == 0) {
					set(level, p, cx + dx, iy + 1, cz + dz, darkStair(dx < 0 ? Direction.EAST : Direction.WEST));
				} else if (Math.abs(dx) == 4 && arch == 1) {
					set(level, p, cx + dx, iy + 2, cz + dz, darkStair(dx < 0 ? Direction.EAST : Direction.WEST));
				} else {
					set(level, p, cx + dx, by, cz + dz, arch == 0 ? DARK_PLANKS : DARK_SLAB);
				}
			}
			if (Math.abs(dx) <= 8) {
				set(level, p, cx + dx, by + 1, cz - 2, DARK_FENCE);
				set(level, p, cx + dx, by + 1, cz + 2, DARK_FENCE);
				if (Math.abs(dx) == 0 || Math.abs(dx) == 8) {
					set(level, p, cx + dx, by + 2, cz - 2, LANTERN);
					set(level, p, cx + dx, by + 2, cz + 2, LANTERN);
				}
			}
		}
	}

	/** Pista de corrida/treino no canto Sudeste com gramado no miolo. */
	private static void buildTrackCorner(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		for (int dx = 18; dx <= 37; dx++) {
			for (int dz = 26; dz <= 37; dz++) {
				boolean track = dx <= 21 || dx >= 34 || dz <= 29 || dz >= 34;
				boolean innerRim = !track && (dx == 22 || dx == 33 || dz == 30 || dz == 33);
				set(level, p, ix + dx, iy, iz + dz, track ? TERRACOTTA : (innerRim ? ANDESITE : GRASS_BLOCK));
			}
		}
	}

	/** Árvores ornamentais (cerejeiras reais e carvalhos frondosos), bambuzais e lanternas Toro. */
	private static void buildTreesAndLanterns(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		int[][] lanterns = {
				{-5, 37}, {5, 37}, {-5, 27}, {5, 27}, {-5, 19}, {5, 19},
				{-5, 7}, {5, 7}, {-14, -5}, {14, -5}, {-14, 5}, {14, 5},
				{-18, -1}, {18, -1}
		};
		for (int[] l : lanterns) {
			set(level, p, ix + l[0], iy + 1, iz + l[1], WALL_STONE);
			set(level, p, ix + l[0], iy + 2, iz + l[1], WALL_STONE);
			set(level, p, ix + l[0], iy + 3, iz + l[1], LANTERN);
		}
		int[][] cherryTrees = {
				{-11, 32}, {11, 32}, {-11, 22}, {12, 22},
				{-28, -24}, {-34, -14}, {13, -35}, {-14, -34}, {36, -4},
				{-9, 43}, {9, 43}
		};
		for (int[] t : cherryTrees) {
			buildTree(level, p, ix + t[0], iy + 1, iz + t[1], true);
		}
		int[][] oakTrees = {
				{-35, 32}, {-25, 34}, {35, 20}, {36, -34}, {-36, -34}, {14, 34}, {-35, 2}
		};
		for (int[] t : oakTrees) {
			buildTree(level, p, ix + t[0], iy + 1, iz + t[1], false);
		}
		// Bambuzais decorativos junto aos muros internos (Norte, Noroeste e Leste)
		int[][] bambooClumps = {
				{-38, -36}, {-37, -33}, {-38, -28}, {-22, -38}, {-19, -38},
				{19, -38}, {22, -38}, {38, -26}, {38, -16}, {38, 4}, {-38, 25}
		};
		for (int[] b : bambooClumps) {
			for (int ox = 0; ox <= 1; ox++) {
				for (int oz = 0; oz <= 1; oz++) {
					int bx = ix + b[0] + ox;
					int bz = iz + b[1] + oz;
					int h = 4 + (Math.abs(hash2(bx, bz)) % 4);
					for (int dy = 1; dy <= h; dy++) {
						set(level, p, bx, iy + dy, bz, dy == h ? BAMBOO_TOP : BAMBOO_STEM);
					}
				}
			}
		}
	}

	private static void buildTree(ServerLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, boolean cherry) {
		BlockState trunk = cherry ? CHERRY_LOG : OAK_LOG;
		BlockState leaves = cherry ? CHERRY_LEAVES : OAK_LEAVES;
		int h = cherry ? 5 : 6;
		for (int dy = 0; dy < h; dy++) {
			set(level, p, x, y + dy, z, trunk);
		}
		// Copa mais natural e volumosa
		for (int dy = h - 2; dy <= h + 1; dy++) {
			int r = (dy == h + 1) ? 1 : (dy == h - 1 ? 3 : 2);
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					int dist = Math.abs(dx) + Math.abs(dz);
					if (r == 3 && dist >= 5) {
						continue;
					}
					if (r == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2 && dy != h - 1) {
						continue;
					}
					if (dx == 0 && dz == 0 && dy < h) {
						continue;
					}
					set(level, p, x + dx, y + dy, z + dz, leaves);
				}
			}
		}
		// Pétalas cor-de-rosa sob as cerejeiras
		if (cherry) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (dx == 0 && dz == 0) continue;
					if (Math.abs(dx) + Math.abs(dz) > 3) continue;
					p.set(x + dx, y - 1, z + dz);
					if (level.getBlockState(p).is(Blocks.GRASS_BLOCK)) {
						p.set(x + dx, y, z + dz);
						if (level.getBlockState(p).isAir() && ((hash2(x + dx, z + dz) & 3) != 0)) {
							level.setBlock(p, ((dx + dz) & 1) == 0 ? PINK_PETALS_4 : PINK_PETALS_2, F);
						}
					}
				}
			}
		}
	}

	/** Quiosque tradicional (Kōsatsu) no pátio com o Mural físico do Mission Board. */
	private static void buildMissionBoardKiosk(ServerLevel level, BlockPos.MutableBlockPos p, int bx, int by, int bz) {
		BlockState board = SorcererBlocks.MISSION_BOARD.defaultBlockState();
		fill(level, p, bx - 1, by - 1, bz - 1, bx + 1, by - 1, bz + 1, ANDESITE);
		set(level, p, bx, by, bz, board);
		set(level, p, bx, by + 1, bz, board);
		set(level, p, bx - 1, by, bz, DARK_FENCE);
		set(level, p, bx + 1, by, bz, DARK_FENCE);
		set(level, p, bx - 1, by + 1, bz, DARK_FENCE);
		set(level, p, bx + 1, by + 1, bz, DARK_FENCE);
		set(level, p, bx - 1, by + 2, bz, DARK_LOG);
		set(level, p, bx + 1, by + 2, bz, DARK_LOG);
		set(level, p, bx, by + 2, bz, DARK_PLANKS);
		for (int dx = -2; dx <= 2; dx++) {
			set(level, p, bx + dx, by + 3, bz - 1, roofStair(Direction.SOUTH));
			set(level, p, bx + dx, by + 3, bz + 1, roofStair(Direction.NORTH));
			set(level, p, bx + dx, by + 3, bz, ROOF_TILE);
		}
		fill(level, p, bx - 1, by + 4, bz, bx + 1, by + 4, bz, ROOF_SLAB);
		set(level, p, bx, by + 4, bz, GOLD);
		set(level, p, bx - 1, by + 2, bz - 1, HANGING_LANTERN);
		set(level, p, bx + 1, by + 2, bz - 1, HANGING_LANTERN);
	}

	/**
	 * Semeia grama natural, samambaias, flores discretas e arbustos sobre os gramados abertos
	 * da Escola Jujutsu, preservando caminhos, prédios, NPCs, spawn e pátio de treino.
	 */
	private static void buildLushGrassAndGardens(ServerLevel level, BlockPos.MutableBlockPos p, int ix, int iy, int iz) {
		int lim = 40;
		for (int dx = -lim; dx <= lim; dx++) {
			for (int dz = -lim; dz <= lim; dz++) {
				if (isProtectedSpot(dx, dz)) {
					continue;
				}
				p.set(ix + dx, iy, iz + dz);
				if (!level.getBlockState(p).is(Blocks.GRASS_BLOCK)) {
					continue;
				}
				p.set(ix + dx, iy + 1, iz + dz);
				if (!level.getBlockState(p).isAir()) {
					continue;
				}
				int h = Math.abs(hash2(ix + dx, iz + dz)) % 100;
				BlockState plant = null;
				if (h < 34) {
					plant = SHORT_GRASS;
				} else if (h < 44) {
					plant = FERN;
				} else if (h < 47) {
					plant = OXEYE_DAISY;
				} else if (h < 50) {
					plant = WHITE_TULIP;
				} else if (h < 52) {
					plant = LILY_VALLEY;
				} else if (h == 53 && Math.abs(dx) > 6 && Math.abs(dz) > 6) {
					plant = (dx + dz) % 2 == 0 ? AZALEA : FLOWERING_AZALEA;
				}
				if (plant != null) {
					level.setBlock(p, plant, F);
				}
			}
		}
	}

	/** Telhado japonês escalonado com escadas de ardósia escura e pontas douradas na cumeeira. */
	private static void buildJapaneseRoof(ServerLevel level, BlockPos.MutableBlockPos p,
			int x0, int z0, int x1, int z1, int startY, int layers) {
		int lx0 = x0, lx1 = x1, lz0 = z0, lz1 = z1;
		for (int layer = 0; layer < layers && lx0 <= lx1 && lz0 <= lz1; layer++) {
			int y = startY + layer;
			for (int x = lx0; x <= lx1; x++) {
				for (int z = lz0; z <= lz1; z++) {
					boolean onN = z == lz0, onS = z == lz1, onW = x == lx0, onE = x == lx1;
					if (layer == layers - 1 || lx1 - lx0 <= 1 || lz1 - lz0 <= 1) {
						set(level, p, x, y, z, ROOF_TILE);
						if ((onW || onE) && (z == (lz0 + lz1) / 2)) {
							set(level, p, x, y + 1, z, GOLD);
						}
					} else if (onN && !onW && !onE) {
						set(level, p, x, y, z, roofStair(Direction.SOUTH));
					} else if (onS && !onW && !onE) {
						set(level, p, x, y, z, roofStair(Direction.NORTH));
					} else if (onW && !onN && !onS) {
						set(level, p, x, y, z, roofStair(Direction.EAST));
					} else if (onE && !onN && !onS) {
						set(level, p, x, y, z, roofStair(Direction.WEST));
					} else if (onN || onS || onW || onE) {
						set(level, p, x, y, z, ROOF_TILE);
						// Pontas arrebitadas nos cantos da primeira camada do telhado
						if (layer == 0) {
							set(level, p, x, y + 1, z, ROOF_SLAB);
						}
					}
				}
			}
			lx0++;
			lx1--;
			lz0++;
			lz1--;
		}
	}
}
