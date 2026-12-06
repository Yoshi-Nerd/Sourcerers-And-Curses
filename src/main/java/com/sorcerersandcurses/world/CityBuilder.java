package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.CityEncounters;
import com.sorcerersandcurses.logic.CityLayout;
import com.sorcerersandcurses.logic.CityLayout.Lot;
import com.sorcerersandcurses.logic.SiteLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Constrói a Cidade Amaldiçoada {@code sorcerers:cursed_city} (256×256) fatia por fatia, 1 chunk por chamada
 * de {@link SiteBuildQueue}. Planta em {@link CityLayout}: ruas em grade, lotes pré-indexados por chunk
 * (cada chunk só visita os lotes que o cruzam), metrô subterrâneo e Centro de Detenção.
 * Roda só na main thread: o MutableBlockPos e os limites do chunk atual são estáticos (zero alocação por bloco).
 */
public final class CityBuilder {
	private static final int F = TerrainGrader.FAST_FLAGS;
	/** Altura limpa acima do piso (prédio mais alto + letreiros e torre do relógio). */
	public static final int CLEAR_HEIGHT = 52;

	private static final BlockPos.MutableBlockPos P = new BlockPos.MutableBlockPos();
	private static ServerLevel level;
	/** Chunk em obra: os blocos vão direto ao LevelChunk (sem o caminho do Level.setBlock). */
	private static LevelChunk chunk;
	private static int minY;
	private static int maxY;
	private static int cMinX;
	private static int cMaxX;
	private static int cMinZ;
	private static int cMaxZ;
	private static int cityX;
	private static int cityY;
	private static int cityZ;

	private static BlockState s(Block b) {
		return b.defaultBlockState();
	}

	private static final BlockState AIR = s(Blocks.AIR);
	private static final BlockState ASPHALT = s(Blocks.GRAY_CONCRETE);
	private static final BlockState ASPHALT_DARK = s(Blocks.BLACK_CONCRETE);
	private static final BlockState WHITE = s(Blocks.WHITE_CONCRETE);
	private static final BlockState SIDEWALK = s(Blocks.SMOOTH_STONE);
	private static final BlockState CURB = s(Blocks.POLISHED_ANDESITE);
	private static final BlockState MANHOLE = s(Blocks.POLISHED_DEEPSLATE);
	private static final BlockState QUARTZ = s(Blocks.SMOOTH_QUARTZ);
	private static final BlockState QUARTZ_PILLAR = s(Blocks.QUARTZ_PILLAR);
	private static final BlockState CALCITE = s(Blocks.CALCITE);
	private static final BlockState DARK_GLASS = s(Blocks.GRAY_STAINED_GLASS);
	private static final BlockState BLUE_GLASS = s(Blocks.LIGHT_BLUE_STAINED_GLASS);
	private static final BlockState CYAN_GLASS = s(Blocks.CYAN_STAINED_GLASS);
	private static final BlockState GLASS = s(Blocks.GLASS);
	private static final BlockState DEEPSLATE = s(Blocks.POLISHED_DEEPSLATE);
	private static final BlockState DEEPSLATE_BRICK = s(Blocks.DEEPSLATE_BRICKS);
	private static final BlockState DEEPSLATE_TILE = s(Blocks.CRACKED_DEEPSLATE_TILES);
	private static final BlockState BLACKSTONE_BRICK = s(Blocks.POLISHED_BLACKSTONE_BRICKS);
	private static final BlockState LIGHT_GRAY = s(Blocks.LIGHT_GRAY_CONCRETE);
	private static final BlockState CYAN_CONCRETE = s(Blocks.CYAN_CONCRETE);
	private static final BlockState BLUE_CONCRETE = s(Blocks.BLUE_CONCRETE);
	private static final BlockState BRICKS = s(Blocks.BRICKS);
	private static final BlockState CYAN_TERRACOTTA = s(Blocks.CYAN_TERRACOTTA);
	private static final BlockState SEA_LANTERN = s(Blocks.SEA_LANTERN);
	private static final BlockState GLOW = s(Blocks.GLOWSTONE);
	private static final BlockState IRON_BLOCK = s(Blocks.IRON_BLOCK);
	private static final BlockState IRON_BARS = s(Blocks.IRON_BARS);
	private static final BlockState IRON_TRAPDOOR = s(Blocks.IRON_TRAPDOOR);
	private static final BlockState ANDESITE_WALL = s(Blocks.ANDESITE_WALL);
	private static final BlockState BLACKSTONE_WALL = s(Blocks.POLISHED_BLACKSTONE_WALL);
	private static final BlockState LIGHTNING_ROD = s(Blocks.LIGHTNING_ROD);
	private static final BlockState RED = s(Blocks.RED_CONCRETE);
	private static final BlockState YELLOW = s(Blocks.YELLOW_CONCRETE);
	private static final BlockState LIME = s(Blocks.LIME_CONCRETE);
	private static final BlockState GRASS = s(Blocks.GRASS_BLOCK);
	private static final BlockState DIRT_PATH = s(Blocks.DIRT_PATH);
	private static final BlockState OAK_LOG = s(Blocks.OAK_LOG);
	private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private static final BlockState CHERRY_LOG = s(Blocks.CHERRY_LOG);
	private static final BlockState CHERRY_LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private static final BlockState STONE_BRICK = s(Blocks.STONE_BRICKS);
	private static final BlockState CRACKED_BRICK = s(Blocks.CRACKED_STONE_BRICKS);
	private static final BlockState MOSSY_BRICK = s(Blocks.MOSSY_STONE_BRICKS);
	private static final BlockState MOSSY_COBBLE = s(Blocks.MOSSY_COBBLESTONE);
	private static final BlockState COBBLE = s(Blocks.COBBLESTONE);
	private static final BlockState STONE_BRICK_WALL = s(Blocks.STONE_BRICK_WALL);
	private static final BlockState COAL_BLOCK = s(Blocks.COAL_BLOCK);
	private static final BlockState SMOOTH_SLAB = s(Blocks.SMOOTH_STONE_SLAB);
	private static final BlockState DARK_TRAPDOOR = s(Blocks.DARK_OAK_TRAPDOOR);
	private static final BlockState LIT_WINDOW = s(Blocks.OCHRE_FROGLIGHT);
	private static final BlockState BARREL = s(Blocks.BARREL);
	private static final BlockState BOOKSHELF = s(Blocks.BOOKSHELF);
	private static final BlockState LANTERN = s(Blocks.LANTERN);
	private static final BlockState WATER = s(Blocks.WATER);
	private static final BlockState PACKED_MUD = s(Blocks.PACKED_MUD);
	private static final BlockState CRYING_OBSIDIAN = s(Blocks.CRYING_OBSIDIAN);
	private static final BlockState BLACK = s(Blocks.BLACK_CONCRETE);
	private static final BlockState POPPY = s(Blocks.POPPY);
	private static final BlockState DANDELION = s(Blocks.DANDELION);
	private static final BlockState RAIL_X = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
	private static final BlockState RAIL_Z = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
	private static final BlockState RED_CAR = RED;
	private static final BlockState WHITE_CAR = WHITE;
	private static final BlockState BLUE_CAR = s(Blocks.LIGHT_BLUE_CONCRETE);
	private static final BlockState SILVER_CAR = LIGHT_GRAY;

	// ---------- Paletas determinísticas (índice = CityLayout.Lot.palette) ----------
	private static final BlockState[] WALL = {WHITE, BRICKS, s(Blocks.WHITE_TERRACOTTA), s(Blocks.SMOOTH_SANDSTONE),
			LIGHT_GRAY, s(Blocks.TERRACOTTA)};
	private static final BlockState[] TRIM = {SIDEWALK, STONE_BRICK, s(Blocks.DARK_OAK_PLANKS), s(Blocks.CUT_SANDSTONE),
			CURB, s(Blocks.SPRUCE_PLANKS)};
	private static final BlockState[] ROOF = {ASPHALT, s(Blocks.NETHER_BRICKS), s(Blocks.DEEPSLATE_TILES),
			s(Blocks.SPRUCE_PLANKS), s(Blocks.BLUE_TERRACOTTA), s(Blocks.POLISHED_BLACKSTONE)};
	private static final BlockState[] AWNING = {s(Blocks.RED_WOOL), s(Blocks.GREEN_WOOL), s(Blocks.BLUE_WOOL),
			s(Blocks.ORANGE_WOOL), s(Blocks.YELLOW_WOOL), s(Blocks.MAGENTA_WOOL)};
	private static final BlockState[] NEON = {SEA_LANTERN, LIT_WINDOW, s(Blocks.PEARLESCENT_FROGLIGHT),
			s(Blocks.VERDANT_FROGLIGHT), s(Blocks.SHROOMLIGHT), GLOW};
	private static final BlockState[] NEON_FRAME = {s(Blocks.MAGENTA_CONCRETE), CYAN_CONCRETE, s(Blocks.PINK_CONCRETE),
			LIME, s(Blocks.ORANGE_CONCRETE), s(Blocks.PURPLE_CONCRETE)};
	private static final BlockState[] KONBINI_A = {s(Blocks.GREEN_CONCRETE), BLUE_CONCRETE, s(Blocks.ORANGE_CONCRETE),
			RED, LIME, BLUE_CONCRETE};
	private static final BlockState[] KONBINI_B = {BLUE_CONCRETE, WHITE, s(Blocks.GREEN_CONCRETE),
			s(Blocks.ORANGE_CONCRETE), BLUE_CONCRETE, RED};
	private static final BlockState[] CARS = {RED_CAR, WHITE_CAR, BLUE_CAR, SILVER_CAR, BLACK, YELLOW};
	// Torres de vidro (7 combinações; 0..6 reproduzem os prédios da cidade antiga)
	private static final BlockState[] TOWER_GLASS = {BLUE_GLASS, CYAN_GLASS, DARK_GLASS, CYAN_GLASS, DARK_GLASS, BLUE_GLASS, BLUE_GLASS};
	private static final BlockState[] TOWER_FRAME = {DEEPSLATE, LIGHT_GRAY, CYAN_TERRACOTTA, LIGHT_GRAY, BRICKS, DEEPSLATE_BRICK, QUARTZ};
	private static final BlockState[] TOWER_SIGN = {BLUE_CONCRETE, CYAN_CONCRETE, WHITE, WHITE, LIGHT_GRAY, BLUE_CONCRETE, CYAN_CONCRETE};

	/** Carros fixos nas ruas: dx, dz, ao longo de Z (1) ou X (0), cor. */
	private static final int[] CAR_TABLE = {
			4, 22, 1, 0, -4, -24, 1, 1, 24, -4, 0, 2, -24, 4, 0, 3,
			62, 30, 1, 4, 66, -40, 1, 1, -62, 84, 1, 2, -66, -30, 1, 0,
			40, 62, 0, 3, -90, -66, 0, 5, 100, 121, 0, 1, -40, -121, 0, 2,
			90, 3, 0, 4, -100, -3, 0, 0, 3, 100, 1, 3, -3, -96, 1, 5,
	};
	/** Máquinas de venda (dx, dz, cor) e bancos (dx, dz, ao longo de Z) nas calçadas. */
	private static final int[] VENDING_TABLE = {-10, -14, 2, 14, -10, 1, 10, 30, 0, -14, 10, 3, 30, -9, 4, -30, 9, 5};
	private static final int[] BENCH_TABLE = {-10, 40, 1, 10, -40, 1, 40, 10, 0, -40, -10, 0, 9, 70, 1, -9, -70, 1};

	private CityBuilder() {}

	/**
	 * Constrói apenas a fatia do chunk (cx, cz). {@code lots} = índices pré-calculados em
	 * {@link CityLayout#chunkIndex} dos lotes que cruzam este chunk.
	 */
	public static LevelChunk buildChunk(ServerLevel lvl, int cx, int cz,
			int cX, int cY, int cZ, Holder<Biome> cityBiome, int[] lots) {
		LevelChunk chunk = lvl.getChunk(cx, cz);
		SiteBiomePainter.paintChunk(lvl, chunk,
				SiteLayout.cityMinQuart(cX), SiteLayout.cityMaxQuart(cX),
				SiteLayout.cityMinQuart(cZ), SiteLayout.cityMaxQuart(cZ),
				cityBiome);
		TerrainGrader.gradeChunkSlice(lvl, cx, cz, cX, cZ, cY,
				SiteLayout.CITY_HALF, SiteLayout.BLEND_MARGIN, CLEAR_HEIGHT);

		level = lvl;
		CityBuilder.chunk = chunk;
		minY = lvl.getMinBuildHeight();
		maxY = lvl.getMaxBuildHeight() - 1;
		cityX = cX;
		cityY = cY;
		cityZ = cZ;
		cMinX = cx << 4;
		cMaxX = cMinX + 15;
		cMinZ = cz << 4;
		cMaxZ = cMinZ + 15;
		try {
			paveStreets();
			carveSubway();
			for (int i = 0; i < lots.length; i++) {
				buildLot(CityLayout.LOTS[lots[i]]);
			}
			buildStreetProps();
			buildNavSigns();
		} finally {
			level = null;
			CityBuilder.chunk = null;
		}
		return chunk;
	}

	// ---------- Utilitários recortados ao chunk atual ----------
	private static boolean inChunk(int x, int z) {
		return x >= cMinX && x <= cMaxX && z >= cMinZ && z <= cMaxZ;
	}

	/**
	 * Sugestão 7: escreve o bloco em P direto no LevelChunk. O chunk já cuida de seção, heightmap, luz e block
	 * entity; pula o rastreio de mudança por bloco do Level.setBlock (o SiteBuildQueue reenvia os chunks inteiros
	 * aos clientes no fim da obra). Blocos com POI (barril, para-raios) seguem pelo Level para registrar o POI.
	 */
	private static void put(BlockState state) {
		int y = P.getY();
		if (y < minY || y > maxY) {
			return;
		}
		if (net.minecraft.world.entity.ai.village.poi.PoiTypes.hasPoi(state)) {
			level.setBlock(P, state, F);
		} else {
			chunk.setBlockState(P, state, false);
		}
	}

	private static void set(int x, int y, int z, BlockState state) {
		if (x >= cMinX && x <= cMaxX && z >= cMinZ && z <= cMaxZ) {
			P.set(x, y, z);
			put(state);
		}
	}

	/** Coordenadas relativas ao centro da Cidade (dy relativo ao piso). */
	private static void rset(int dx, int dy, int dz, BlockState state) {
		set(cityX + dx, cityY + dy, cityZ + dz, state);
	}

	private static void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		int ax = Math.max(x0, cMinX);
		int bx = Math.min(x1, cMaxX);
		int az = Math.max(z0, cMinZ);
		int bz = Math.min(z1, cMaxZ);
		for (int x = ax; x <= bx; x++) {
			for (int z = az; z <= bz; z++) {
				for (int y = y0; y <= y1; y++) {
					P.set(x, y, z);
					put(state);
				}
			}
		}
	}

	private static void rfill(int dx0, int dy0, int dz0, int dx1, int dy1, int dz1, BlockState state) {
		fill(cityX + dx0, cityY + dy0, cityZ + dz0, cityX + dx1, cityY + dy1, cityZ + dz1, state);
	}

	private static int hash(int a, int b) {
		int h = a * 0x27d4eb2d ^ b * 0x165667b1;
		h ^= h >>> 15;
		h *= 0x85ebca6b;
		h ^= h >>> 13;
		return h & 0x7fffffff;
	}

	// ---------- Coordenadas locais do lote (u ao longo da fachada, v para dentro a partir da rua) ----------
	private static int wx(Lot l, int u, int v) {
		return switch (l.facing) {
			case CityLayout.N -> cityX + l.x0 + u;
			case CityLayout.S -> cityX + l.x1 - u;
			case CityLayout.E -> cityX + l.x1 - v;
			default -> cityX + l.x0 + v;
		};
	}

	private static int wz(Lot l, int u, int v) {
		return switch (l.facing) {
			case CityLayout.N -> cityZ + l.z0 + v;
			case CityLayout.S -> cityZ + l.z1 - v;
			case CityLayout.E -> cityZ + l.z0 + u;
			default -> cityZ + l.z1 - u;
		};
	}

	private static int width(Lot l) {
		return (l.facing == CityLayout.N || l.facing == CityLayout.S) ? l.x1 - l.x0 + 1 : l.z1 - l.z0 + 1;
	}

	private static int depth(Lot l) {
		return (l.facing == CityLayout.N || l.facing == CityLayout.S) ? l.z1 - l.z0 + 1 : l.x1 - l.x0 + 1;
	}

	/** Direção mundial de +u (para escadas que sobem ao longo da fachada). */
	private static Direction dirU(Lot l) {
		return switch (l.facing) {
			case CityLayout.N -> Direction.EAST;
			case CityLayout.S -> Direction.WEST;
			case CityLayout.E -> Direction.SOUTH;
			default -> Direction.NORTH;
		};
	}

	private static boolean uAlongX(Lot l) {
		return l.facing == CityLayout.N || l.facing == CityLayout.S;
	}

	private static void lset(Lot l, int u, int v, int dy, BlockState state) {
		set(wx(l, u, v), cityY + dy, wz(l, u, v), state);
	}

	private static boolean lin(Lot l, int u, int v) {
		return inChunk(wx(l, u, v), wz(l, u, v));
	}

	private static void floorLot(Lot l, BlockState state) {
		fill(cityX + l.x0, cityY, cityZ + l.z0, cityX + l.x1, cityY, cityZ + l.z1, state);
	}

	// ---------- 1. Ruas e calçadas ----------
	private static boolean isCenterLine(int d) {
		int a = Math.abs(d);
		return a == 0 || a == CityLayout.STREET_CENTERS[0] || a == CityLayout.STREET_CENTERS[1];
	}

	private static void paveStreets() {
		int half = SiteLayout.CITY_HALF;
		int x0 = Math.max(cMinX, cityX - half);
		int x1 = Math.min(cMaxX, cityX + half);
		int z0 = Math.max(cMinZ, cityZ - half);
		int z1 = Math.min(cMaxZ, cityZ + half);
		for (int x = x0; x <= x1; x++) {
			int dx = x - cityX;
			byte ax = CityLayout.axisStreet(dx);
			for (int z = z0; z <= z1; z++) {
				int dz = z - cityZ;
				byte az = CityLayout.axisStreet(dz);
				BlockState floor;
				if (ax == CityLayout.AXIS_ASPHALT || az == CityLayout.AXIS_ASPHALT) {
					boolean crossNS = ax == CityLayout.AXIS_ASPHALT && (az == CityLayout.AXIS_CURB || az == CityLayout.AXIS_WALK)
							&& (dx & 1) == 0;
					boolean crossEW = az == CityLayout.AXIS_ASPHALT && (ax == CityLayout.AXIS_CURB || ax == CityLayout.AXIS_WALK)
							&& (dz & 1) == 0;
					boolean lineNS = ax == CityLayout.AXIS_ASPHALT && az == CityLayout.AXIS_NONE && isCenterLine(dx)
							&& Math.floorMod(dz, 6) < 3;
					boolean lineEW = az == CityLayout.AXIS_ASPHALT && ax == CityLayout.AXIS_NONE && isCenterLine(dz)
							&& Math.floorMod(dx, 6) < 3;
					boolean manhole = (Math.abs(dx) == 3 && Math.abs(dz) == 3) || (dx == 0 && dz == 0);
					if (crossNS || crossEW || lineNS || lineEW) {
						floor = WHITE;
					} else if (manhole) {
						floor = MANHOLE;
					} else {
						floor = ((x + z) & 7) == 0 ? ASPHALT_DARK : ASPHALT;
					}
				} else if (ax == CityLayout.AXIS_CURB || az == CityLayout.AXIS_CURB) {
					floor = CURB;
				} else if (ax == CityLayout.AXIS_WALK || az == CityLayout.AXIS_WALK) {
					floor = SIDEWALK;
				} else {
					floor = CURB;
				}
				P.set(x, cityY, z);
				put(floor);
			}
		}
	}

	// ---------- 2. Metrô (escavação por coluna, sem depender da ordem dos lotes) ----------
	private static boolean chunkTouchesSubway() {
		int bx0 = cMinX - cityX - 1;
		int bx1 = cMaxX - cityX + 1;
		int bz0 = cMinZ - cityZ - 1;
		int bz1 = cMaxZ - cityZ + 1;
		for (int i = 0; i < CityLayout.UNDERGROUND.length; i++) {
			Lot l = CityLayout.UNDERGROUND[i];
			if (l.x1 >= bx0 && l.x0 <= bx1 && l.z1 >= bz0 && l.z0 <= bz1) {
				return true;
			}
		}
		return false;
	}

	/** Piso relativo da coluna subterrânea, ou Integer.MAX_VALUE se não há escavação (inclui a boca da escada). */
	private static int carvedFloor(int dx, int dz) {
		int idx = CityLayout.undergroundAt(dx, dz);
		if (idx < 0) {
			return Integer.MAX_VALUE;
		}
		int f = CityLayout.undergroundFloor(idx, dx, dz);
		return f < 0 ? f : Integer.MAX_VALUE;
	}

	private static int carvedTop(int dx, int dz) {
		int idx = CityLayout.undergroundAt(dx, dz);
		int c = CityLayout.undergroundCeil(idx, dx, dz);
		return c == Integer.MAX_VALUE ? -1 : c;
	}

	private static final int[] NX = {1, -1, 0, 0};
	private static final int[] NZ = {0, 0, 1, -1};

	private static void carveSubway() {
		if (!chunkTouchesSubway()) {
			return;
		}
		BlockState wall = CURB;
		for (int x = cMinX; x <= cMaxX; x++) {
			int dx = x - cityX;
			for (int z = cMinZ; z <= cMaxZ; z++) {
				int dz = z - cityZ;
				int idx = CityLayout.undergroundAt(dx, dz);
				if (idx >= 0) {
					carveColumn(idx, x, z, dx, dz);
					continue;
				}
				// Parede/casca: coluna vizinha de uma escavação recebe blocos sólidos (isola água e cavernas).
				int lo = Integer.MAX_VALUE;
				int hi = Integer.MIN_VALUE;
				for (int n = 0; n < 4; n++) {
					int f = carvedFloor(dx + NX[n], dz + NZ[n]);
					if (f == Integer.MAX_VALUE) {
						continue;
					}
					lo = Math.min(lo, f);
					hi = Math.max(hi, carvedTop(dx + NX[n], dz + NZ[n]));
				}
				if (lo != Integer.MAX_VALUE) {
					fill(x, cityY + lo, z, x, cityY + hi, z, wall);
				}
			}
		}
	}

	private static void carveColumn(int idx, int x, int z, int dx, int dz) {
		Lot l = CityLayout.UNDERGROUND[idx];
		int floor = CityLayout.undergroundFloor(idx, dx, dz);
		if (floor >= 0) {
			return; // boca da escada: continua sendo o piso do lote
		}
		int ceil = CityLayout.undergroundCeil(idx, dx, dz);
		int top = ceil == Integer.MAX_VALUE ? 0 : ceil - 1;
		BlockState floorState;
		switch (l.type) {
			case CityLayout.STAIR -> {
				int k = CityLayout.stairK(l, dx, dz);
				Direction up = switch (l.facing) {
					case CityLayout.S -> Direction.NORTH;
					case CityLayout.N -> Direction.SOUTH;
					case CityLayout.E -> Direction.WEST;
					default -> Direction.EAST;
				};
				floorState = k <= CityLayout.STAIR_STEPS
						? Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up)
						: STONE_BRICK;
			}
			case CityLayout.PLATFORM -> floorState = Math.abs(dz) == 4 ? YELLOW : QUARTZ;
			case CityLayout.ARENA -> floorState = DEEPSLATE;
			default -> floorState = CURB;
		}
		set(x, cityY + floor, z, floorState);
		for (int y = floor + 1; y <= top; y++) {
			set(x, cityY + y, z, AIR);
		}
		if (ceil != Integer.MAX_VALUE) {
			boolean light = switch (l.type) {
				case CityLayout.TUNNEL -> dz == 0 && Math.floorMod(dx, 8) == 0;
				case CityLayout.PLATFORM -> Math.abs(dz) == 7 && Math.floorMod(dx, 5) == 0;
				case CityLayout.ARENA -> Math.floorMod(dx, 6) == 0 && Math.floorMod(dz, 6) == 0;
				default -> false;
			};
			set(x, cityY + ceil, z, light ? SEA_LANTERN : SIDEWALK);
		}
		// Trilhos contínuos e para-choques nas pontas do túnel.
		if ((l.type == CityLayout.TUNNEL || l.type == CityLayout.ARENA) && Math.abs(dz) == CityLayout.RAIL_Z) {
			boolean end = Math.abs(dx) == CityLayout.UNDERGROUND[CityLayout.UNDERGROUND.length - 1].x1;
			set(x, cityY + floor + 1, z, end ? IRON_BLOCK : RAIL_X);
		}
		if (l.type == CityLayout.ARENA && Math.abs(dz) == 8 && Math.floorMod(dx - 72, 10) == 5) {
			fill(x, cityY + floor + 1, z, x, cityY + ceil - 1, z, DEEPSLATE_BRICK);
		}
		if (l.type == CityLayout.PLATFORM) {
			int back = dz > 0 ? 10 : -10;
			if (Math.abs(dz) == 9 && Math.floorMod(dx, 6) <= 1) {
				Direction toWall = dz > 0 ? Direction.SOUTH : Direction.NORTH;
				set(x, cityY + floor + 1, z, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toWall));
			}
			if (dz == back && Math.floorMod(dx, 8) == 2) {
				placeSign(x, cityY + floor + 3, z, dz > 0 ? Direction.NORTH : Direction.SOUTH,
						"sign.sorcerers.subway.station", "sign.sorcerers.subway.line");
			}
		}
	}

	/** Sugestão 4: placa de direção em cada cruzamento interno (esquina sudeste), voltada para o cruzamento. */
	private static void buildNavSigns() {
		for (int s = 0; s < com.sorcerersandcurses.logic.CityNav.SIGNS.length; s++) {
			int x = cityX + com.sorcerersandcurses.logic.CityNav.SIGNS[s][0];
			int z = cityZ + com.sorcerersandcurses.logic.CityNav.SIGNS[s][1];
			if (!inChunk(x, z)) {
				continue;
			}
			P.set(x, cityY + 1, z);
			level.setBlock(P, Blocks.OAK_SIGN.defaultBlockState()
					.setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, 6), F);
			if (level.getBlockEntity(P) instanceof SignBlockEntity sign) {
				SignText text = new SignText();
				for (int l = 0; l < com.sorcerersandcurses.logic.CityNav.LANDMARKS; l++) {
					int dir = com.sorcerersandcurses.logic.CityNav.signDirection(s, l);
					text = text.setMessage(l, Component.translatable(
							"sign.sorcerers.nav." + com.sorcerersandcurses.logic.CityNav.LANDMARK_KEYS[l],
							Component.translatable("sign.sorcerers.nav.dir." + dir)));
				}
				sign.setText(text, true);
				sign.setWaxed(true);
				sign.setChanged();
			}
		}
	}

	private static void placeSign(int x, int y, int z, Direction facing, String line1, String line2) {
		if (!inChunk(x, z)) {
			return;
		}
		P.set(x, y, z);
		level.setBlock(P, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), F);
		if (level.getBlockEntity(P) instanceof SignBlockEntity sign) {
			SignText text = new SignText()
					.setMessage(1, Component.translatable(line1))
					.setMessage(2, Component.translatable(line2));
			sign.setText(text, true);
			sign.setWaxed(true);
			sign.setChanged();
		}
	}

	// ---------- 3. Lotes ----------
	private static void buildLot(Lot l) {
		switch (l.type) {
			case CityLayout.CLOCK -> buildClockBuilding(l);
			case CityLayout.GLASS_TOWER -> buildGlassTower(l);
			case CityLayout.CORPORATE -> buildDarkCorporate(l);
			case CityLayout.PLAZA -> buildCommercialPlaza(l);
			case CityLayout.RESIDENTIAL -> buildResidential(l);
			case CityLayout.SHOP -> buildShop(l);
			case CityLayout.KONBINI -> buildKonbini(l);
			case CityLayout.APARTMENT -> buildApartment(l);
			case CityLayout.PARKING -> buildParking(l);
			case CityLayout.PARK -> buildPark(l);
			case CityLayout.STATION -> buildStation(l);
			case CityLayout.HOSPITAL -> buildHospital(l);
			case CityLayout.POLICE -> buildPolice(l);
			case CityLayout.DETENTION -> buildDetention(l);
			case CityLayout.ABANDONED_SCHOOL -> buildAbandonedSchool(l);
			case CityLayout.SHRINE -> buildShrinePlot(l);
			case CityLayout.SUBWAY_ENTRANCE -> buildSubwayEntrance(l);
			default -> { } // RESERVED: só o piso nivelado
		}
	}

	/** Edifício Clássico do Relógio: branco, esquina chanfrada voltada ao cruzamento e torre de relógio. */
	private static void buildClockBuilding(Lot l) {
		int x0 = cityX + l.x0, x1 = cityX + l.x1;
		int z0 = cityZ + l.z0, z1 = cityZ + l.z1;
		int height = l.height;
		for (int x = Math.max(cMinX, x0); x <= Math.min(cMaxX, x1); x++) {
			for (int z = Math.max(cMinZ, z0); z <= Math.min(cMaxZ, z1); z++) {
				int cornerDist = (x - x0) + (z1 - z);
				if (cornerDist < 4) {
					continue;
				}
				boolean chamfer = cornerDist == 4;
				boolean edge = chamfer || x == x0 || x == x1 || z == z0 || z == z1;
				for (int dy = 1; dy <= height; dy++) {
					int y = cityY + dy;
					if (dy == height) {
						set(x, y, z, edge ? QUARTZ : CURB);
						if (edge) {
							set(x, y + 1, z, QUARTZ);
						}
						continue;
					}
					if (!edge) {
						if (dy == 5) {
							boolean lamp = ((x - x0) == 6 || (x - x0) == 13) && ((z - z0) == 6 || (z - z0) == 13);
							set(x, y, z, lamp ? SEA_LANTERN : CURB);
						}
						continue;
					}
					if (chamfer && dy <= 4) {
						set(x, y, z, dy == 4 ? QUARTZ : AIR);
						continue;
					}
					if (dy == 5 || dy == 10 || dy == 20 || dy == height - 1) {
						set(x, y, z, CURB);
					} else if (dy <= 4) {
						boolean col = (x - x0) % 4 == 0 || (z1 - z) % 4 == 0;
						set(x, y, z, col ? QUARTZ_PILLAR : DARK_GLASS);
					} else {
						boolean pilaster = chamfer ? ((x + z) & 1) == 0 : ((x - x0) % 2 == 0 && (z == z0 || z == z1))
								|| ((z - z0) % 2 == 0 && (x == x0 || x == x1));
						boolean sill = (dy % 5) == 1;
						set(x, y, z, (pilaster || sill) ? (pilaster ? QUARTZ : CALCITE) : DARK_GLASS);
					}
				}
			}
		}
		int tx = x0 + 5, tz = z1 - 5;
		int baseY = cityY + height + 1;
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
				for (int dy = 0; dy <= 8; dy++) {
					if (!edge && dy < 8) {
						continue;
					}
					boolean clockFace = dy >= 3 && dy <= 5 && ((Math.abs(dx) <= 1 && Math.abs(dz) == 3)
							|| (Math.abs(dz) <= 1 && Math.abs(dx) == 3));
					BlockState st;
					if (dy == 8) {
						st = DEEPSLATE;
					} else if (clockFace) {
						st = (dy == 4 && (dx == 0 || dz == 0)) ? GLOW : SEA_LANTERN;
					} else {
						st = (Math.abs(dx) == 3 && Math.abs(dz) == 3) ? QUARTZ_PILLAR : QUARTZ;
					}
					set(tx + dx, baseY + dy, tz + dz, st);
				}
			}
		}
		set(tx, baseY + 9, tz, IRON_BLOCK);
		for (int k = 10; k <= 13; k++) {
			set(tx, baseY + k, tz, IRON_BARS);
		}
		set(tx, baseY + 14, tz, LIGHTNING_ROD);
	}

	/** Arranha-céu de vidro e aço; letreiro luminoso no topo nas torres altas ou na paleta 0. */
	private static void buildGlassTower(Lot l) {
		int pal = Math.floorMod(l.palette, TOWER_GLASS.length);
		BlockState glass = TOWER_GLASS[pal];
		BlockState frame = TOWER_FRAME[pal];
		int x0 = cityX + l.x0, x1 = cityX + l.x1;
		int z0 = cityZ + l.z0, z1 = cityZ + l.z1;
		int height = l.height;
		int midX = (x0 + x1) / 2;
		int midZ = (z0 + z1) / 2;
		for (int x = Math.max(cMinX, x0); x <= Math.min(cMaxX, x1); x++) {
			for (int z = Math.max(cMinZ, z0); z <= Math.min(cMaxZ, z1); z++) {
				boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
				for (int dy = 1; dy <= height; dy++) {
					int y = cityY + dy;
					if (dy == height) {
						set(x, y, z, edge ? frame : CURB);
						continue;
					}
					if (!edge) {
						if (dy == 5) {
							boolean lamp = ((x - x0) % 6 == 3) && ((z - z0) % 6 == 3);
							set(x, y, z, lamp ? SEA_LANTERN : CURB);
						}
						continue;
					}
					boolean door = dy <= 3 && ((z == z1 && Math.abs(x - midX) <= 1) || (z == z0 && Math.abs(x - midX) <= 1)
							|| (x == x1 && Math.abs(z - midZ) <= 1));
					if (door) {
						set(x, y, z, AIR);
						continue;
					}
					boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
					boolean mullion = ((x - x0) % 3 == 0 && (z == z0 || z == z1))
							|| ((z - z0) % 3 == 0 && (x == x0 || x == x1));
					boolean floorBand = (dy % 5) == 0;
					boolean lit = !corner && !mullion && !floorBand && dy > 5 && isLitWindow(x, y, z);
					set(x, y, z, (corner || mullion || floorBand) ? frame : (lit ? LIT_WINDOW : glass));
				}
			}
		}
		if (pal == 0 || height >= 30) {
			int sy = cityY + height + 1;
			BlockState signColor = TOWER_SIGN[pal];
			for (int x = Math.max(cMinX, x0 + 2); x <= Math.min(cMaxX, x1 - 2); x++) {
				for (int dy = 0; dy <= 3; dy++) {
					boolean border = dy == 0 || dy == 3 || x == x0 + 2 || x == x1 - 2;
					set(x, sy + dy, z1, border ? signColor : SEA_LANTERN);
				}
			}
		}
	}

	/** Edifício corporativo escuro e imponente. */
	private static void buildDarkCorporate(Lot l) {
		int x0 = cityX + l.x0, x1 = cityX + l.x1;
		int z0 = cityZ + l.z0, z1 = cityZ + l.z1;
		int height = l.height;
		int midX = (x0 + x1) / 2;
		for (int x = Math.max(cMinX, x0); x <= Math.min(cMaxX, x1); x++) {
			for (int z = Math.max(cMinZ, z0); z <= Math.min(cMaxZ, z1); z++) {
				boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
				for (int dy = 1; dy <= height; dy++) {
					int y = cityY + dy;
					if (dy == height) {
						set(x, y, z, edge ? BLACKSTONE_BRICK : DEEPSLATE);
						continue;
					}
					if (!edge) {
						if (dy == 6) {
							boolean lamp = ((x - x0) == 6 || (x - x0) == 13) && ((z - z0) == 6 || (z - z0) == 13);
							set(x, y, z, lamp ? SEA_LANTERN : DEEPSLATE);
						}
						continue;
					}
					if (z == z0 && Math.abs(x - midX) <= 2 && dy <= 4) {
						set(x, y, z, AIR);
						continue;
					}
					boolean col = (x == x0 || x == x1 || (x - x0) % 4 == 0) && (z == z0 || z == z1)
							|| (z == z0 || z == z1 || (z - z0) % 4 == 0) && (x == x0 || x == x1);
					boolean band = dy == 5 || dy == 6 || (dy % 5 == 0);
					boolean lit = !col && !band && dy > 6 && isLitWindow(x, y, z);
					set(x, y, z, (col || band) ? (band ? BLACKSTONE_BRICK : DEEPSLATE_BRICK) : (lit ? LIT_WINDOW : DARK_GLASS));
				}
			}
		}
	}

	/** Galeria comercial clara com faixa luminosa vertical. */
	private static void buildCommercialPlaza(Lot l) {
		int x0 = cityX + l.x0, x1 = cityX + l.x1;
		int z0 = cityZ + l.z0, z1 = cityZ + l.z1;
		int height = l.height;
		for (int x = Math.max(cMinX, x0); x <= Math.min(cMaxX, x1); x++) {
			for (int z = Math.max(cMinZ, z0); z <= Math.min(cMaxZ, z1); z++) {
				boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
				for (int dy = 1; dy <= height; dy++) {
					int y = cityY + dy;
					if (dy == height) {
						set(x, y, z, edge ? WHITE : CURB);
						continue;
					}
					if (!edge) {
						if (dy == 5) {
							boolean lamp = ((x - x0) == 6 || (x - x0) == 13) && ((z - z0) == 6 || (z - z0) == 13);
							set(x, y, z, lamp ? SEA_LANTERN : CURB);
						}
						continue;
					}
					if (z == z0 && Math.abs(x - (x1 - 5)) <= 1 && dy <= 3) {
						set(x, y, z, AIR);
						continue;
					}
					if ((x == x1 && z == z0 + 1) || (z == z0 && x == x1 - 1)) {
						set(x, y, z, (dy % 2 == 0) ? SEA_LANTERN : CYAN_CONCRETE);
					} else if (dy % 4 == 0) {
						set(x, y, z, WHITE);
					} else if (dy <= 4) {
						set(x, y, z, ((x + z) % 3 == 0) ? LIGHT_GRAY : BLUE_GLASS);
					} else {
						set(x, y, z, ((x + z) & 1) == 0 ? LIGHT_GRAY : DARK_GLASS);
					}
				}
			}
		}
	}

	/** Casa residencial baixa (2 andares) com jardim, cerca viva e caminho até a porta. */
	private static void buildResidential(Lot l) {
		int w = width(l), d = depth(l);
		int p = l.palette;
		int mid = w / 2;
		int u0 = 2, u1 = w - 3, v0 = Math.min(4, d / 4), v1 = d - 2;
		int h = l.height;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				boolean path = Math.abs(u - mid) <= 1 && v < v0;
				lset(l, u, v, 0, path ? SIDEWALK : GRASS);
				boolean hedge = u == 0 || u == w - 1 || v == d - 1 || (v == 0 && !path);
				if (hedge) {
					lset(l, u, v, 1, OAK_LEAVES);
					continue;
				}
				boolean inHouse = u >= u0 && u <= u1 && v >= v0 && v <= v1;
				if (!inHouse) {
					if (!path && hash(u + l.x0, v + l.z0) % 9 == 0) {
						lset(l, u, v, 1, (hash(u, v) & 1) == 0 ? POPPY : DANDELION);
					}
					continue;
				}
				boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
				boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
				for (int dy = 1; dy <= h; dy++) {
					BlockState st;
					if (!edge) {
						st = dy == 4 ? ((u == (u0 + u1) / 2 && v == (v0 + v1) / 2) ? SEA_LANTERN : TRIM[p]) : null;
					} else if (corner || dy == 4) {
						st = TRIM[p];
					} else if (v == v0 && u == mid && dy <= 2) {
						st = AIR;
					} else {
						int along = (v == v0 || v == v1) ? u : v;
						boolean window = along % 3 == 1 && (dy == 2 || dy == 3 || dy == 6 || dy == 7);
						st = window ? GLASS : WALL[p];
					}
					if (st != null) {
						lset(l, u, v, dy, st);
					}
				}
				lset(l, u, v, h + 1, edge ? TRIM[p] : (u == (u0 + u1) / 2 && v == (v0 + v1) / 2 ? SEA_LANTERN : ROOF[p]));
				if (edge) {
					lset(l, u, v, h + 2, SMOOTH_SLAB);
				}
			}
		}
		// Marquise sobre a porta
		for (int u = mid - 1; u <= mid + 1; u++) {
			lset(l, u, v0 - 1, 3, SMOOTH_SLAB);
		}
	}

	/** Loja de rua com vitrine, toldo listrado e letreiro luminoso (frontal e vertical). */
	private static void buildShop(Lot l) {
		int w = width(l), d = depth(l);
		int p = l.palette;
		int h = l.height;
		int mid = w / 2;
		int vb = 3;
		boolean twoFloors = h >= 7;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				if (v < vb) {
					lset(l, u, v, 0, SIDEWALK);
					if (v >= 1) {
						lset(l, u, v, 4, ((u >> 1) & 1) == 0 ? AWNING[p] : s(Blocks.WHITE_WOOL));
					}
					continue;
				}
				boolean edge = u == 0 || u == w - 1 || v == vb || v == d - 1;
				boolean corner = (u == 0 || u == w - 1) && (v == vb || v == d - 1);
				for (int dy = 1; dy <= h; dy++) {
					BlockState st;
					if (dy == h) {
						st = edge ? TRIM[p] : ROOF[p];
					} else if (!edge) {
						st = (dy == 4 && twoFloors) ? (u == mid && v == (vb + d) / 2 ? SEA_LANTERN : TRIM[p]) : null;
					} else if (corner || dy == 4) {
						st = TRIM[p];
					} else if (v == vb && dy <= 3) {
						st = (Math.abs(u - mid) <= 0 && dy <= 2) ? AIR : GLASS;
					} else if (v == vb && dy >= 5 && dy <= 6 && u >= 2 && u <= w - 3) {
						boolean border = u == 2 || u == w - 3 || dy == 5 && (u & 1) == 0;
						st = border ? NEON_FRAME[p] : NEON[p];
					} else {
						int along = (v == vb || v == d - 1) ? u : v;
						st = (twoFloors && dy >= 5 && along % 2 == 1) ? GLASS : WALL[p];
					}
					if (st != null) {
						lset(l, u, v, dy, st);
					}
				}
				if (!edge && !twoFloors && u == mid && v == (vb + d) / 2) {
					lset(l, u, v, h - 1, SEA_LANTERN);
				}
				if (!edge && v == d - 2 && u % 2 == 1) {
					lset(l, u, v, 1, BARREL);
				}
			}
		}
		// Letreiro vertical (estilo japonês) na lateral, sobre o recuo da calçada.
		if (w >= 6) {
			for (int dy = 5; dy <= Math.max(5, h + 1); dy++) {
				lset(l, 0, 2, dy, (dy & 1) == 0 ? NEON[(p + 1) % NEON.length] : NEON_FRAME[(p + 2) % NEON_FRAME.length]);
			}
		}
		if (!twoFloors) {
			for (int u = 2; u <= w - 3; u++) {
				lset(l, u, vb, h + 1, (u & 1) == 0 ? NEON_FRAME[p] : NEON[p]);
			}
		}
	}

	/** Loja de conveniência (konbini): vitrine total, faixas coloridas, letreiro aceso e máquinas de venda. */
	private static void buildKonbini(Lot l) {
		int w = width(l), d = depth(l);
		int p = l.palette;
		BlockState a = KONBINI_A[p];
		BlockState b = KONBINI_B[p];
		int mid = w / 2;
		int vb = 2;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				if (v < vb || u == 0 || u == w - 1) {
					lset(l, u, v, 0, (v == 0 && u % 3 == 0) ? WHITE : SIDEWALK);
					continue;
				}
				lset(l, u, v, 0, QUARTZ);
				boolean edge = u == 1 || u == w - 2 || v == vb || v == d - 1;
				for (int dy = 1; dy <= 6; dy++) {
					BlockState st;
					if (dy == 6) {
						st = WHITE;
					} else if (!edge) {
						st = dy == 4 ? ((u % 3 == 0 && v % 2 == 0) ? SEA_LANTERN : WHITE) : null;
					} else if (dy == 4) {
						st = a;
					} else if (dy == 5) {
						st = (v == vb && u > 2 && u < w - 3) ? SEA_LANTERN : b;
					} else if (v == vb) {
						st = (Math.abs(u - mid) <= 0 && dy <= 2) ? AIR : (u == 1 || u == w - 2 ? WHITE : GLASS);
					} else {
						st = WHITE;
					}
					if (st != null) {
						lset(l, u, v, dy, st);
					}
				}
				// Prateleiras internas e balcão
				if (!edge && v > vb + 1 && v < d - 2 && u % 3 == 2) {
					lset(l, u, v, 1, BOOKSHELF);
				}
				if (!edge && v == vb + 1 && u < mid - 1 && u > 1) {
					lset(l, u, v, 1, QUARTZ);
				}
			}
		}
		// Máquinas de venda na frente e ar-condicionado no telhado.
		buildVendingLocal(l, 1, 1, a);
		buildVendingLocal(l, w - 2, 1, b);
		lset(l, 3, d - 2, 7, IRON_BLOCK);
		lset(l, 3, d - 2, 8, IRON_TRAPDOOR);
		lset(l, w - 4, d - 2, 7, IRON_BLOCK);
		lset(l, w - 4, d - 2, 8, IRON_TRAPDOOR);
	}

	private static void buildVendingLocal(Lot l, int u, int v, BlockState accent) {
		lset(l, u, v, 1, accent);
		lset(l, u, v, 2, SEA_LANTERN);
		lset(l, u, v, 3, IRON_TRAPDOOR);
	}

	/** Prédio de apartamentos com sacadas por andar e caixa d'água no telhado. */
	private static void buildApartment(Lot l) {
		int w = width(l), d = depth(l);
		int p = l.palette;
		int h = l.height;
		int mid = w / 2;
		int u0 = 1, u1 = w - 2, v0 = 3, v1 = d - 2;
		int cu = (u0 + u1) / 2, cv = (v0 + v1) / 2;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				lset(l, u, v, 0, v < v0 ? SIDEWALK : CURB);
				// Sacadas na fachada (v = 1..2) a cada andar de 3 blocos.
				if (v >= 1 && v < v0 && u > u0 && u < u1) {
					for (int f = 1; f * 3 < h; f++) {
						int base = f * 3;
						lset(l, u, v, base, SIDEWALK);
						if (v == 1) {
							lset(l, u, v, base + 1, (u - u0) % 4 == 0 ? TRIM[p] : IRON_BARS);
						} else if ((u - u0) % 4 == 0) {
							lset(l, u, v, base + 1, TRIM[p]);
							lset(l, u, v, base + 2, TRIM[p]);
						}
					}
					continue;
				}
				if (u < u0 || u > u1 || v < v0 || v > v1) {
					continue;
				}
				boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
				boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
				for (int dy = 1; dy <= h; dy++) {
					BlockState st;
					if (dy == h) {
						st = edge ? TRIM[p] : ROOF[p];
					} else if (!edge) {
						st = (dy % 3 == 0) ? ((u == cu && v == cv) ? SEA_LANTERN : null) : null;
						if (dy == 3) {
							st = (u == cu && v == cv) ? SEA_LANTERN : TRIM[p];
						}
					} else if (corner || dy % 3 == 0) {
						st = TRIM[p];
					} else if (v == v0 && Math.abs(u - mid) <= 0 && dy <= 2) {
						st = AIR;
					} else {
						int along = (v == v0 || v == v1) ? u : v;
						boolean window = along % 2 == 1 && dy % 3 == 2 || along % 2 == 1 && dy % 3 == 1 && dy > 3;
						st = window ? (isLitWindow(wx(l, u, v), dy, wz(l, u, v)) ? LIT_WINDOW : GLASS) : WALL[p];
					}
					if (st != null) {
						lset(l, u, v, dy, st);
					}
				}
				if (edge) {
					lset(l, u, v, h + 1, SMOOTH_SLAB);
				}
			}
		}
		// Caixa d'água 3×3 sobre pilotis no telhado.
		for (int du = -1; du <= 1; du++) {
			for (int dv = -1; dv <= 1; dv++) {
				boolean leg = Math.abs(du) == 1 && Math.abs(dv) == 1;
				if (leg) {
					lset(l, cu + du, cv + dv, h + 1, IRON_BARS);
				}
				lset(l, cu + du, cv + dv, h + 2, BARREL);
				lset(l, cu + du, cv + dv, h + 3, (du == 0 && dv == 0) ? IRON_TRAPDOOR : BARREL);
			}
		}
	}

	/** Estacionamento descoberto: vagas pintadas, carros determinísticos e postes nos cantos. */
	private static void buildParking(Lot l) {
		int w = width(l), d = depth(l);
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				boolean row = v >= 1 && v <= 5 || v >= d - 6 && v <= d - 2;
				boolean stripe = row && u % 4 == 0;
				lset(l, u, v, 0, stripe ? WHITE : (((u + v) & 7) == 0 ? ASPHALT_DARK : ASPHALT));
			}
		}
		boolean alongZ = uAlongX(l);
		for (int u = 2; u + 1 < w; u += 4) {
			if (hash(l.x0 + u, l.z0) % 3 != 0) {
				buildParkedCar(wx(l, u, 3), wz(l, u, 3), alongZ, CARS[hash(u, l.z0) % CARS.length]);
			}
			if (d > 12 && hash(l.x0 + u, l.z1) % 3 != 1) {
				buildParkedCar(wx(l, u, d - 4), wz(l, u, d - 4), alongZ, CARS[hash(u, l.z1) % CARS.length]);
			}
		}
		buildStreetLamp(wx(l, 0, 0), wz(l, 0, 0), 0, 0);
		buildStreetLamp(wx(l, w - 1, d - 1), wz(l, w - 1, d - 1), 0, 0);
	}

	/** Praça/parque: grama, caminhos em cruz, cerca viva, árvores (cerejeiras e carvalhos), fonte central e bancos. */
	private static void buildPark(Lot l) {
		int w = width(l), d = depth(l);
		int cu = w / 2, cv = d / 2;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				int du = u - cu, dv = v - cv;
				int r2 = du * du + dv * dv;
				boolean path = Math.abs(du) <= 1 || Math.abs(dv) <= 1 || (r2 >= 49 && r2 <= 81);
				if (r2 <= 25) {
					// Fonte: borda de pedra, espelho d'água e coluna central iluminada.
					if (r2 >= 17) {
						lset(l, u, v, 0, STONE_BRICK);
						lset(l, u, v, 1, SMOOTH_SLAB);
					} else {
						lset(l, u, v, -1, STONE_BRICK);
						lset(l, u, v, 0, WATER);
					}
					continue;
				}
				lset(l, u, v, 0, path ? DIRT_PATH : GRASS);
				boolean border = u == 0 || u == w - 1 || v == 0 || v == d - 1;
				if (border && !path) {
					lset(l, u, v, 1, OAK_LEAVES);
				} else if (!path && !border && hash(l.x0 + u, l.z0 + v) % 13 == 0) {
					lset(l, u, v, 1, (hash(u, v) & 1) == 0 ? POPPY : DANDELION);
				}
			}
		}
		lset(l, cu, cv, -1, STONE_BRICK);
		for (int dy = 0; dy <= 2; dy++) {
			lset(l, cu, cv, dy, QUARTZ_PILLAR);
		}
		lset(l, cu, cv, 3, SEA_LANTERN);
		lset(l, cu, cv, 4, WATER);
		// Árvores em grade fora dos caminhos e da fonte.
		for (int u = 4; u < w - 3; u += 7) {
			for (int v = 4; v < d - 3; v += 7) {
				int du = u - cu, dv = v - cv;
				int r2 = du * du + dv * dv;
				if (Math.abs(du) <= 2 || Math.abs(dv) <= 2 || r2 <= 100) {
					continue;
				}
				buildCityTree(wx(l, u, v), wz(l, u, v), hash(u + l.x0, v + l.z0) % 3 == 0);
			}
		}
		// Bancos ao redor da fonte e postes nos caminhos.
		buildBench(wx(l, cu, cv - 7), wz(l, cu, cv - 7), !uAlongX(l));
		buildBench(wx(l, cu, cv + 7), wz(l, cu, cv + 7), !uAlongX(l));
		buildBench(wx(l, cu - 7, cv), wz(l, cu - 7, cv), uAlongX(l));
		buildBench(wx(l, cu + 7, cv), wz(l, cu + 7, cv), uAlongX(l));
		for (int k = 6; k < Math.max(w, d) / 2; k += 8) {
			buildStreetLamp(wx(l, cu + 2, cv + k), wz(l, cu + 2, cv + k), 0, 0);
			buildStreetLamp(wx(l, cu - 2, cv - k), wz(l, cu - 2, cv - k), 0, 0);
			buildStreetLamp(wx(l, cu + k, cv - 2), wz(l, cu + k, cv - 2), 0, 0);
			buildStreetLamp(wx(l, cu - k, cv + 2), wz(l, cu - k, cv + 2), 0, 0);
		}
	}

	/** Estação de trem elevada: viaduto com 2 trilhos, plataforma coberta e escadaria desde a rua. */
	private static void buildStation(Lot l) {
		int w = width(l), d = depth(l);
		int deck = 8;
		BlockState rail = uAlongX(l) ? RAIL_X : RAIL_Z;
		Direction up = dirU(l);
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				lset(l, u, v, 0, CURB);
				boolean pillar = u % 8 == 2 && (v == 5 || v == 9 || v == 12 || v == d - 2);
				if (pillar && v >= 4) {
					for (int dy = 1; dy < deck; dy++) {
						lset(l, u, v, dy, LIGHT_GRAY);
					}
				}
				boolean landing = v >= 1 && v <= 3 && u >= 12 && u <= 14;
				if (v >= 4 || landing) {
					BlockState top = v == 9 ? YELLOW : (v >= 10 ? CURB : SIDEWALK);
					lset(l, u, v, deck, top);
				}
				if (v >= 10) {
					if (v == 12 || v == 15) {
						lset(l, u, v, deck + 1, (u == 0 || u == w - 1) ? IRON_BLOCK : rail);
					}
					if (v == d - 1) {
						lset(l, u, v, deck + 1, ANDESITE_WALL);
					}
				}
				if (v == 4) {
					boolean post = u % 8 == 2;
					for (int dy = deck + 1; dy <= deck + 4; dy++) {
						lset(l, u, v, dy, post ? IRON_BARS : (dy <= deck + 2 && !(u >= 12 && u <= 14) ? DARK_GLASS : AIR));
					}
					lset(l, u, v, deck + 4, (u & 1) == 0 ? SEA_LANTERN : BLUE_CONCRETE);
				}
				if (v >= 4 && v <= 9) {
					lset(l, u, v, deck + 5, (v == 7 && u % 5 == 0) ? SEA_LANTERN : ASPHALT);
					if (v == 6 && u % 10 == 5) {
						lset(l, u, v, deck + 1, SMOOTH_SLAB);
					}
				}
			}
		}
		// Escadaria da rua até o patamar (sobe ao longo de +u).
		for (int k = 1; k <= deck; k++) {
			int u = 3 + k;
			for (int v = 1; v <= 3; v++) {
				for (int dy = 1; dy < k; dy++) {
					lset(l, u, v, dy, LIGHT_GRAY);
				}
				lset(l, u, v, k, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up));
			}
		}
	}

	/** Hospital: bloco branco com faixas de janelas, cruz vermelha, marquise, ambulância e heliponto. */
	private static void buildHospital(Lot l) {
		int w = width(l), d = depth(l);
		int h = l.height;
		int u0 = 2, u1 = w - 3, v0 = 5, v1 = d - 3;
		int mid = (u0 + u1) / 2;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				lset(l, u, v, 0, v < v0 ? SIDEWALK : CURB);
				if (u < u0 || u > u1 || v < v0 || v > v1) {
					continue;
				}
				boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
				boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
				int cu = u - mid;
				for (int dy = 1; dy <= h; dy++) {
					BlockState st;
					if (dy == h) {
						boolean hMark = !edge && ((Math.abs(cu) == 3 && Math.abs(v - (v0 + v1) / 2) <= 4)
								|| (Math.abs(cu) <= 3 && v == (v0 + v1) / 2));
						st = edge ? QUARTZ : (hMark ? YELLOW : SIDEWALK);
					} else if (!edge) {
						st = dy == 4 ? ((Math.abs(cu) % 6 == 0 && (v - v0) % 6 == 3) ? SEA_LANTERN : QUARTZ) : null;
					} else if (v == v0 && Math.abs(cu) <= 1 && dy <= 3) {
						st = AIR;
					} else if (v == v0 && dy >= h - 6 && dy <= h - 2 && Math.abs(cu) <= 2
							&& (Math.abs(cu) == 0 || dy == h - 4)) {
						st = RED;
					} else if (corner || dy % 4 == 0) {
						st = QUARTZ;
					} else {
						st = (dy % 4 == 2 || dy % 4 == 3) ? BLUE_GLASS : WHITE;
					}
					if (st != null) {
						lset(l, u, v, dy, st);
					}
				}
			}
		}
		// Marquise da entrada com pilares e luz.
		for (int u = mid - 3; u <= mid + 3; u++) {
			for (int v = 1; v < v0; v++) {
				lset(l, u, v, 4, (u == mid && v == 2) ? SEA_LANTERN : QUARTZ);
			}
		}
		for (int dy = 1; dy <= 3; dy++) {
			lset(l, mid - 3, 1, dy, QUARTZ_PILLAR);
			lset(l, mid + 3, 1, dy, QUARTZ_PILLAR);
		}
		buildParkedCar(wx(l, mid + 7, 2), wz(l, mid + 7, 2), !uAlongX(l), WHITE_CAR);
		lset(l, mid + 7, 2, 3, RED);
	}

	/** Delegacia (koban): dois andares azul e branco, luz vermelha na porta e viatura. */
	private static void buildPolice(Lot l) {
		int w = width(l), d = depth(l);
		int h = l.height;
		int u0 = 2, u1 = w - 3, v0 = 5, v1 = d - 3;
		int mid = (u0 + u1) / 2;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				lset(l, u, v, 0, v < v0 ? SIDEWALK : CURB);
				if (u < u0 || u > u1 || v < v0 || v > v1) {
					continue;
				}
				boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
				boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
				for (int dy = 1; dy <= h; dy++) {
					BlockState st;
					if (dy == h) {
						st = edge ? BLUE_CONCRETE : ASPHALT;
					} else if (!edge) {
						st = dy == 5 ? ((u == mid && (v - v0) % 5 == 2) ? SEA_LANTERN : SIDEWALK) : null;
					} else if (v == v0 && Math.abs(u - mid) <= 1 && dy <= 3) {
						st = AIR;
					} else if (v == v0 && u == mid && dy == 4) {
						st = RED;
					} else if (v == v0 && dy == 6 && Math.abs(u - mid) <= 4) {
						st = (u & 1) == 0 ? SEA_LANTERN : BLUE_CONCRETE;
					} else if (corner || dy == 4 || dy == 5) {
						st = BLUE_CONCRETE;
					} else {
						st = (dy == 2 || dy == 3 || dy == 7 || dy == 8) && (u + v) % 3 != 0 ? BLUE_GLASS : WHITE;
					}
					if (st != null) {
						lset(l, u, v, dy, st);
					}
				}
			}
		}
		lset(l, mid, v0 - 1, 4, SEA_LANTERN);
		buildParkedCar(wx(l, mid + 6, 2), wz(l, mid + 6, 2), !uAlongX(l), WHITE_CAR);
		lset(l, mid + 6, 2, 3, RED);
		// Mastro com bandeira
		for (int dy = 1; dy <= 8; dy++) {
			lset(l, mid - 6, 2, dy, IRON_BARS);
		}
		lset(l, mid - 6, 2, 9, WHITE);
		lset(l, mid - 5, 2, 9, RED);
	}

	/**
	 * Centro de Detenção Juvenil: muro externo com guaritas, portão ao Norte, pátio, bloco de celas
	 * com 2 andares (rompido do lado da arena) e arena circular do chefe (Portador de Dedo).
	 */
	private static void buildDetention(Lot l) {
		int ax = CityLayout.DETENTION_ARENA_X;
		int az = CityLayout.DETENTION_ARENA_Z;
		int r = CityLayout.DETENTION_ARENA_R;
		int gx0 = 31, gx1 = 38;
		for (int dx = l.x0; dx <= l.x1; dx++) {
			for (int dz = l.z0; dz <= l.z1; dz++) {
				if (!inChunk(cityX + dx, cityZ + dz)) {
					continue;
				}
				int ex = dx - ax, ez = dz - az;
				int r2 = ex * ex + ez * ez;
				BlockState floor;
				if (r2 <= r * r) {
					floor = (hash(dx, dz) % 3 == 0) ? DEEPSLATE_TILE : DEEPSLATE;
				} else if (dx >= gx0 && dx <= gx1 && dz < az - r) {
					floor = SIDEWALK;
				} else {
					floor = hash(dx, dz) % 4 == 0 ? COBBLE : PACKED_MUD;
				}
				rset(dx, 0, dz, floor);
				// Restos do Útero Amaldiçoado e entulho no anel da arena.
				if (r2 > r * r && r2 <= (r + 2) * (r + 2)) {
					int hh = hash(dx * 3, dz * 7) % 7;
					if (hh == 0) {
						rset(dx, 1, dz, CRYING_OBSIDIAN);
					} else if (hh == 1) {
						rset(dx, 1, dz, BLACK);
						rset(dx, 2, dz, CRACKED_BRICK);
					} else if (hh == 2) {
						rset(dx, 1, dz, COBBLE);
					}
				}
				// Muro externo (altura 7) com portão ao Norte.
				boolean wall = dx == l.x0 + 1 || dx == l.x1 - 1 || dz == l.z0 + 1 || dz == l.z1 - 1;
				boolean inside = dx > l.x0 && dx < l.x1 && dz > l.z0 && dz < l.z1;
				if (wall && inside) {
					boolean gate = dz == l.z0 + 1 && dx >= gx0 && dx <= gx1;
					for (int dy = 1; dy <= 7; dy++) {
						if (gate && dy <= 5) {
							continue;
						}
						rset(dx, dy, dz, gate ? DEEPSLATE_BRICK : (hash(dx, dz + dy) % 5 == 0 ? CRACKED_BRICK : STONE_BRICK));
					}
					rset(dx, 8, dz, (dx + dz) % 2 == 0 ? IRON_BARS : STONE_BRICK_WALL);
					if (gate && dy6Sign(dx, gx0, gx1)) {
						rset(dx, 6, dz - 1, SEA_LANTERN);
					}
				}
			}
		}
		// Pilares do portão e guaritas nos 4 cantos.
		for (int dy = 1; dy <= 9; dy++) {
			rset(gx0 - 1, dy, l.z0 + 1, DEEPSLATE_BRICK);
			rset(gx1 + 1, dy, l.z0 + 1, DEEPSLATE_BRICK);
		}
		buildWatchtower(l.x0 + 2, l.z0 + 2);
		buildWatchtower(l.x1 - 4, l.z0 + 2);
		buildWatchtower(l.x0 + 2, l.z1 - 4);
		buildWatchtower(l.x1 - 4, l.z1 - 4);
		buildCellBlock(l.x0 + 5, l.z1 - 17, l.x1 - 5, l.z1 - 5);
		// Guarita de entrada (térreo) e postes no pátio.
		rfill(l.x0 + 6, 1, l.z0 + 5, l.x0 + 13, 4, l.z0 + 10, LIGHT_GRAY);
		rfill(l.x0 + 7, 1, l.z0 + 6, l.x0 + 12, 3, l.z0 + 9, AIR);
		rfill(l.x0 + 9, 1, l.z0 + 10, l.x0 + 10, 2, l.z0 + 10, AIR);
		rset(l.x0 + 9, 3, l.z0 + 7, SEA_LANTERN);
		buildStreetLamp(cityX + ax - r - 3, cityZ + az, 1, 0);
		buildStreetLamp(cityX + ax + r + 3, cityZ + az, -1, 0);
		buildStreetLamp(cityX + ax, cityZ + az - r - 3, 0, 1);
	}

	private static boolean dy6Sign(int dx, int gx0, int gx1) {
		return dx == gx0 + 1 || dx == gx1 - 1;
	}

	private static void buildWatchtower(int dx0, int dz0) {
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				for (int dy = 1; dy <= 10; dy++) {
					rset(dx0 + i, dy, dz0 + j, (i == 1 && j == 1) ? STONE_BRICK : DEEPSLATE_BRICK);
				}
				rset(dx0 + i, 11, dz0 + j, SMOOTH_SLAB);
				if (i != 1 || j != 1) {
					rset(dx0 + i, 12, dz0 + j, IRON_BARS);
				}
			}
		}
		rset(dx0 + 1, 12, dz0 + 1, SEA_LANTERN);
	}

	/** Bloco de celas de 2 andares: corredor central, celas com grades, escada interna e rombo do lado da arena. */
	private static void buildCellBlock(int x0, int z0, int x1, int z1) {
		int cz = (z0 + z1) / 2;
		for (int dx = x0; dx <= x1; dx++) {
			for (int dz = z0; dz <= z1; dz++) {
				if (!inChunk(cityX + dx, cityZ + dz)) {
					continue;
				}
				rset(dx, 0, dz, SIDEWALK);
				boolean outer = dx == x0 || dx == x1 || dz == z0 || dz == z1;
				boolean corridor = Math.abs(dz - cz) <= 1;
				boolean cellFront = Math.abs(dz - cz) == 2;
				boolean partition = (dx - x0) % 5 == 0;
				boolean breach = dz == z0 && dx >= x0 + 14 && dx <= x0 + 22;
				boolean stairs = corridor && dx >= x1 - 8 && dx <= x1 - 3;
				for (int dy = 1; dy <= 10; dy++) {
					BlockState st = null;
					if (dy == 10) {
						st = outer ? LIGHT_GRAY : ASPHALT;
					} else if (dy == 5) {
						st = stairs ? AIR : (corridor && (dx - x0) % 6 == 3 ? SEA_LANTERN : SIDEWALK);
					} else if (outer) {
						if (breach && dy <= 4) {
							st = AIR;
						} else if (dx == x0 && corridor && dy <= 3) {
							st = AIR;
						} else {
							boolean window = !corridor && (dy == 3 || dy == 8) && (dx - x0) % 5 == 2;
							st = window ? IRON_BARS : (hash(dx, dz * dy) % 7 == 0 ? CRACKED_BRICK : LIGHT_GRAY);
						}
					} else if (cellFront && !corridor) {
						st = (breach(dx, x0) && dz < cz && dy <= 4) ? AIR : IRON_BARS;
					} else if (partition && !corridor) {
						st = (breach(dx, x0) && dz < cz && dy <= 4) ? AIR : LIGHT_GRAY;
					} else if (!corridor && dy == 1 && (dx - x0) % 5 == 2 && Math.abs(dz - cz) == 4) {
						st = SMOOTH_SLAB; // catre
					}
					if (st != null) {
						rset(dx, dy, dz, st);
					}
				}
				if (stairs) {
					int k = dx - (x1 - 9);
					if (k >= 1 && k <= 5) {
						for (int dy = 1; dy < k; dy++) {
							rset(dx, dy, dz, LIGHT_GRAY);
						}
						rset(dx, k, dz, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
					}
				}
			}
		}
	}

	private static boolean breach(int dx, int x0) {
		return dx >= x0 + 14 && dx <= x0 + 22;
	}

	/**
	 * Escola Abandonada (arco do Junpei): muro rachado com portões a leste, pátio de terra, prédio de 3 andares
	 * degradado (corredor central, salas, escada de mão, janelas quebradas, telhado desabado) e ginásio com
	 * marcas de maldição no piso (área do chefe). Geometria compartilhada com os gatilhos em {@link CityEncounters}.
	 */
	private static void buildAbandonedSchool(Lot l) {
		int ax = Math.max(cMinX, cityX + l.x0), bx = Math.min(cMaxX, cityX + l.x1);
		int az = Math.max(cMinZ, cityZ + l.z0), bz = Math.min(cMaxZ, cityZ + l.z1);
		for (int x = ax; x <= bx; x++) {
			for (int z = az; z <= bz; z++) {
				int dx = x - cityX, dz = z - cityZ;
				int h = hash(dx * 7 + 3, dz * 13 + 1);
				schoolGround(l, x, z, dx, dz, h);
				if (dx >= CityEncounters.MAIN_X0 && dx <= CityEncounters.MAIN_X1
						&& dz >= CityEncounters.MAIN_Z0 && dz <= CityEncounters.MAIN_Z1) {
					schoolMainColumn(x, z, dx, dz);
				} else if (dx >= CityEncounters.GYM_X0 && dx <= CityEncounters.GYM_X1
						&& dz >= CityEncounters.GYM_Z0 && dz <= CityEncounters.GYM_Z1) {
					schoolGymColumn(x, z, dx, dz);
				} else if (dx >= CityEncounters.LINK_X0 && dx <= CityEncounters.LINK_X1
						&& dz > CityEncounters.MAIN_Z1 && dz < CityEncounters.GYM_Z0) {
					boolean post = dx == CityEncounters.LINK_X0 || dx == CityEncounters.LINK_X1;
					set(x, cityY, z, STONE_BRICK);
					for (int y = 1; y <= 3; y++) {
						set(x, cityY + y, z, post && (dz == CityEncounters.MAIN_Z1 + 1 || dz == CityEncounters.GYM_Z0 - 1)
								? STONE_BRICK_WALL : AIR);
					}
					set(x, cityY + 4, z, h % 5 == 0 ? AIR : SMOOTH_SLAB);
				}
			}
		}
	}

	/** Piso do lote, muro perimetral com portões e entulho do pátio. */
	private static void schoolGround(Lot l, int x, int z, int dx, int dz, int h) {
		boolean edge = dx == l.x0 || dx == l.x1 || dz == l.z0 || dz == l.z1;
		boolean frontGate = dx == l.x1 && ((dz >= CityEncounters.HALL_Z0 - 1 && dz <= CityEncounters.HALL_Z1 + 1)
				|| (dz >= -25 && dz <= -20));
		boolean path = dx > CityEncounters.MAIN_X1 && ((dz >= CityEncounters.HALL_Z0 && dz <= CityEncounters.HALL_Z1)
				|| (dz >= -24 && dz <= -21));
		BlockState ground = path ? (h % 3 == 0 ? MOSSY_COBBLE : COBBLE)
				: h % 5 == 0 ? DIRT_PATH : h % 7 == 0 ? s(Blocks.COARSE_DIRT) : GRASS;
		set(x, cityY, z, ground);
		for (int y = 1; y <= 3; y++) {
			set(x, cityY + y, z, AIR);
		}
		if (edge && !frontGate) {
			set(x, cityY + 1, z, h % 4 == 0 ? MOSSY_BRICK : STONE_BRICK);
			if (h % 11 != 0) {
				set(x, cityY + 2, z, h % 3 == 0 ? CRACKED_BRICK : STONE_BRICK);
			}
			if (h % 6 == 0) {
				set(x, cityY + 3, z, s(Blocks.VINE));
			}
			return;
		}
		if (frontGate && (dz == CityEncounters.HALL_Z0 - 1 || dz == CityEncounters.HALL_Z1 + 1 || dz == -25 || dz == -20)) {
			fill(x, cityY + 1, z, x, cityY + 3, z, STONE_BRICK_WALL);
			return;
		}
		// Entulho e mato no pátio, longe dos caminhos e do ponto do Junpei.
		boolean yard = dx > CityEncounters.MAIN_X1 + 1 && !path && !edge
				&& (Math.abs(dx - CityEncounters.JUNPEI_X) > 2 || Math.abs(dz - CityEncounters.JUNPEI_Z) > 2);
		if (yard) {
			int r = h % 29;
			if (r == 0) {
				set(x, cityY + 1, z, COBBLE);
			} else if (r == 1) {
				set(x, cityY + 1, z, s(Blocks.DEAD_BUSH));
			} else if (r < 6) {
				set(x, cityY + 1, z, s(Blocks.SHORT_GRASS));
			}
		}
	}

	/** Coluna do prédio principal: 3 andares de FLOOR_H com corredor central, salas e telhado parcialmente caído. */
	private static void schoolMainColumn(int x, int z, int dx, int dz) {
		final int fh = CityEncounters.FLOOR_H;
		final int top = fh * CityEncounters.FLOORS;
		boolean wall = dx == CityEncounters.MAIN_X0 || dx == CityEncounters.MAIN_X1
				|| dz == CityEncounters.MAIN_Z0 || dz == CityEncounters.MAIN_Z1;
		boolean ladder = dx == CityEncounters.LADDER_X && dz == CityEncounters.LADDER_Z;
		boolean hallWall = dz == CityEncounters.HALL_Z0 - 1 || dz == CityEncounters.HALL_Z1 + 1;
		boolean inHall = dz >= CityEncounters.HALL_Z0 && dz <= CityEncounters.HALL_Z1;
		boolean partition = !inHall && !hallWall
				&& (dx == CityEncounters.PARTITIONS_X[0] || dx == CityEncounters.PARTITIONS_X[1]);
		boolean classDoor = hallWall && (dx == -105 || dx == -104 || dx == -98 || dx == -97 || dx == -90 || dx == -89);
		boolean frontDoor = dx == CityEncounters.MAIN_X1 && inHall;
		boolean linkDoor = dz == CityEncounters.MAIN_Z1 && dx >= CityEncounters.LINK_X0 + 1 && dx <= CityEncounters.LINK_X1 - 1;
		set(x, cityY, z, hash(dx, dz) % 4 == 0 ? CRACKED_BRICK : STONE_BRICK);
		for (int dy = 1; dy <= top; dy++) {
			int y = cityY + dy;
			int h = hash(dx * 31 + dy, dz * 17 - dy);
			int fy = dy % fh;
			if (fy == 0) {
				// Laje entre andares / cobertura: buracos de desabamento e o vão da escada.
				boolean hole = ladder || (!wall && (dy == top ? h % 6 == 0 : h % 23 == 0)
						&& Math.abs(dx - CityEncounters.LADDER_X) > 1);
				set(x, y, z, hole ? (ladder ? ladderState() : AIR) : wall ? CRACKED_BRICK : STONE_BRICK);
				if (dy == top && wall && h % 3 != 0) {
					set(x, y + 1, z, h % 2 == 0 ? STONE_BRICK_WALL : AIR);
				}
				continue;
			}
			if (wall) {
				boolean door = fy <= 3 && dy <= 3 && (frontDoor || linkDoor);
				int along = (dx == CityEncounters.MAIN_X0 || dx == CityEncounters.MAIN_X1) ? dz : dx;
				boolean window = (fy == 2 || fy == 3) && Math.floorMod(along, 3) == 1 && !frontDoor;
				BlockState mat = h % 9 == 0 ? MOSSY_BRICK : h % 4 == 0 ? CRACKED_BRICK : STONE_BRICK;
				if (dy > top - 2 && h % 7 == 0) {
					mat = AIR; // borda do telhado desmoronada
				}
				set(x, y, z, door ? AIR : window ? (h % 3 == 0 ? AIR : DARK_GLASS) : mat);
				continue;
			}
			if (ladder) {
				set(x, y, z, ladderState());
				continue;
			}
			if ((hallWall && !(classDoor && fy <= 2)) || partition) {
				set(x, y, z, h % 13 == 0 ? AIR : h % 3 == 0 ? CRACKED_BRICK : s(Blocks.WHITE_TERRACOTTA));
				continue;
			}
			BlockState fill = AIR;
			if (fy == 1 && !inHall && Math.floorMod(dx, 3) == 0 && Math.floorMod(dz, 3) == 0) {
				fill = h % 4 == 0 ? AIR : h % 4 == 1 ? s(Blocks.SPRUCE_SLAB) : s(Blocks.SPRUCE_TRAPDOOR);
			} else if (fy == 1 && h % 37 == 0) {
				fill = COBBLE;
			} else if (fy == 4 && h % 11 == 0) {
				fill = s(Blocks.COBWEB);
			}
			set(x, y, z, fill);
		}
	}

	private static BlockState ladderState() {
		return Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.EAST);
	}

	/** Coluna do ginásio: quadra de madeira, janelas altas quebradas, telhado com buracos e resíduo amaldiçoado. */
	private static void schoolGymColumn(int x, int z, int dx, int dz) {
		final int gh = CityEncounters.GYM_H;
		boolean wall = dx == CityEncounters.GYM_X0 || dx == CityEncounters.GYM_X1
				|| dz == CityEncounters.GYM_Z0 || dz == CityEncounters.GYM_Z1;
		int cx = (CityEncounters.GYM_X0 + CityEncounters.GYM_X1) / 2;
		int cz = (CityEncounters.GYM_Z0 + CityEncounters.GYM_Z1) / 2;
		int r2 = (dx - cx) * (dx - cx) + (dz - cz) * (dz - cz);
		int h0 = hash(dx * 5 + 11, dz * 3 - 7);
		BlockState floor = wall ? STONE_BRICK
				: (r2 >= 9 && r2 <= 12 && h0 % 3 != 0) ? CRYING_OBSIDIAN
				: (dx == cx || dx == CityEncounters.GYM_X0 + 2 || dx == CityEncounters.GYM_X1 - 2) ? WHITE
				: h0 % 17 == 0 ? s(Blocks.STRIPPED_SPRUCE_LOG) : s(Blocks.SPRUCE_PLANKS);
		set(x, cityY, z, floor);
		boolean northDoor = dz == CityEncounters.GYM_Z0 && dx > CityEncounters.LINK_X0 && dx < CityEncounters.LINK_X1;
		boolean eastDoor = dx == CityEncounters.GYM_X1 && dz >= -24 && dz <= -21;
		for (int dy = 1; dy <= gh; dy++) {
			int y = cityY + dy;
			int h = hash(dx * 19 + dy, dz * 23 + dy);
			if (dy == gh) {
				set(x, y, z, !wall && h % 5 == 0 ? AIR : (h % 4 == 0 ? DARK_GLASS : CRACKED_BRICK));
				continue;
			}
			if (wall) {
				boolean door = (northDoor && dy <= 3) || (eastDoor && dy <= 4);
				int along = (dx == CityEncounters.GYM_X0 || dx == CityEncounters.GYM_X1) ? dz : dx;
				boolean window = (dy == 7 || dy == 8) && Math.floorMod(along, 2) == 0;
				set(x, y, z, door ? AIR : window ? (h % 2 == 0 ? AIR : DARK_GLASS)
						: h % 8 == 0 ? MOSSY_BRICK : h % 3 == 0 ? CRACKED_BRICK : STONE_BRICK);
				continue;
			}
			// Tabela de basquete na cabeceira oeste (a leste fica a porta) e teias no alto.
			boolean hoop = dx == CityEncounters.GYM_X0 + 1 && dz == cz;
			if (hoop && dy <= 5) {
				set(x, y, z, dy == 5 ? IRON_BARS : STONE_BRICK_WALL);
			} else if (dy == gh - 1 && h % 9 == 0) {
				set(x, y, z, s(Blocks.COBWEB));
			} else {
				set(x, y, z, AIR);
			}
		}
	}

	/** Lote do Santuário Selado: gramado, caminho musgoso e lanternas de pedra (o altar entra no fim da obra). */
	private static void buildShrinePlot(Lot l) {
		int w = width(l), d = depth(l);
		int cu = w / 2, cv = d / 2;
		for (int u = 0; u < w; u++) {
			for (int v = 0; v < d; v++) {
				if (!lin(l, u, v)) {
					continue;
				}
				boolean path = Math.abs(u - cu) <= 1 && v <= cv;
				lset(l, u, v, 0, path ? MOSSY_COBBLE : GRASS);
				if ((u == 0 || u == w - 1 || v == d - 1) && hash(u + l.x0, v) % 2 == 0) {
					lset(l, u, v, 1, OAK_LEAVES);
				}
			}
		}
		int[] lu = {2, w - 3, 2, w - 3};
		int[] lv = {2, 2, d - 3, d - 3};
		for (int i = 0; i < 4; i++) {
			lset(l, lu[i], lv[i], 1, STONE_BRICK_WALL);
			lset(l, lu[i], lv[i], 2, LANTERN);
		}
	}

	/** Boca do metrô: guarda-corpo ao redor do vão, cobertura de vidro e totem azul com placa. */
	private static void buildSubwayEntrance(Lot l) {
		for (int dx = l.x0; dx <= l.x1; dx++) {
			for (int dz = l.z0; dz <= l.z1; dz++) {
				if (!inChunk(cityX + dx, cityZ + dz)) {
					continue;
				}
				rset(dx, 0, dz, SIDEWALK);
				if (isStairHole(dx, dz)) {
					rset(dx, 0, dz, AIR);
					rset(dx, 4, dz, BLUE_GLASS);
					continue;
				}
				boolean nearHole = false;
				for (int n = 0; n < 4; n++) {
					if (isStairHole(dx + NX[n], dz + NZ[n])) {
						nearHole = true;
						break;
					}
				}
				if (nearHole && !isStairMouth(dx, dz)) {
					rset(dx, 1, dz, BLACKSTONE_WALL);
					rset(dx, 4, dz, DEEPSLATE);
				}
			}
		}
		// Totem azul "M" com placa na esquina do lote voltada à avenida.
		int tx = l.x0;
		int tz = l.facing == CityLayout.S ? l.z1 : l.z0;
		rset(tx, 1, tz, BLUE_CONCRETE);
		rset(tx, 2, tz, BLUE_CONCRETE);
		rset(tx, 3, tz, SEA_LANTERN);
		rset(tx, 4, tz, BLUE_CONCRETE);
		placeSign(cityX + tx + 1, cityY + 2, cityZ + tz, Direction.EAST,
				"sign.sorcerers.subway.station", "sign.sorcerers.subway.line");
	}

	private static boolean isStairHole(int dx, int dz) {
		int idx = CityLayout.undergroundAt(dx, dz);
		if (idx < 0 || CityLayout.UNDERGROUND[idx].type != CityLayout.STAIR) {
			return false;
		}
		return CityLayout.undergroundFloor(idx, dx, dz) < 0 && CityLayout.undergroundCeil(idx, dx, dz) == Integer.MAX_VALUE;
	}

	private static boolean isStairMouth(int dx, int dz) {
		int idx = CityLayout.undergroundAt(dx, dz);
		return idx >= 0 && CityLayout.UNDERGROUND[idx].type == CityLayout.STAIR
				&& CityLayout.stairK(CityLayout.UNDERGROUND[idx], dx, dz) <= 0;
	}

	// ---------- 4. Mobiliário urbano ----------
	private static boolean outpostZone(int dx, int dz) {
		return Math.abs(dx) <= CityLayout.AVENUE_HALF && dz >= 11 && dz <= 26;
	}

	/** Postes, árvores e semáforos por regra de coluna (inclui âncoras até 2 blocos fora do chunk para copas/braços). */
	private static void buildStreetProps() {
		int half = SiteLayout.CITY_HALF;
		int x0 = Math.max(cMinX - 2, cityX - half);
		int x1 = Math.min(cMaxX + 2, cityX + half);
		int z0 = Math.max(cMinZ - 2, cityZ - half);
		int z1 = Math.min(cMaxZ + 2, cityZ + half);
		for (int x = x0; x <= x1; x++) {
			int dx = x - cityX;
			int adx = Math.abs(dx);
			byte ax = CityLayout.axisStreet(dx);
			for (int z = z0; z <= z1; z++) {
				int dz = z - cityZ;
				int adz = Math.abs(dz);
				byte az = CityLayout.axisStreet(dz);
				if (outpostZone(dx, dz)) {
					continue;
				}
				// Avenida N-S (postes em |dx| = 8, árvores em |dx| = 9)
				if (az == CityLayout.AXIS_NONE && adx <= CityLayout.AVENUE_HALF) {
					if (adx == 8 && Math.floorMod(dz, 16) == 4) {
						buildStreetLamp(x, z, -Integer.signum(dx), 0);
					} else if (adx == 9 && Math.floorMod(dz, 16) == 12) {
						buildCityTree(x, z, false);
					}
				}
				if (ax == CityLayout.AXIS_NONE && adz <= CityLayout.AVENUE_HALF) {
					if (adz == 8 && Math.floorMod(dx, 16) == 4) {
						buildStreetLamp(x, z, 0, -Integer.signum(dz));
					} else if (adz == 9 && Math.floorMod(dx, 16) == 12) {
						buildCityTree(x, z, false);
					}
				}
				// Ruas secundárias: postes na calçada (1 bloco) a cada 24.
				if (az == CityLayout.AXIS_NONE && ax == CityLayout.AXIS_WALK && adx > CityLayout.AVENUE_HALF
						&& Math.floorMod(dz, 24) == 6) {
					int c = nearestStreetCenter(adx);
					if (Math.abs(adx - c) == CityLayout.STREET_HALF) {
						buildStreetLamp(x, z, adx > c ? -Integer.signum(dx) : Integer.signum(dx), 0);
					}
				}
				if (ax == CityLayout.AXIS_NONE && az == CityLayout.AXIS_WALK && adz > CityLayout.AVENUE_HALF
						&& Math.floorMod(dx, 24) == 6) {
					int c = nearestStreetCenter(adz);
					if (Math.abs(adz - c) == CityLayout.STREET_HALF) {
						buildStreetLamp(x, z, 0, adz > c ? -Integer.signum(dz) : Integer.signum(dz));
					}
				}
			}
		}
		// Semáforos nas 4 esquinas do cruzamento central.
		buildTrafficLight(cityX + 8, cityZ + 8, -1, 0);
		buildTrafficLight(cityX - 8, cityZ - 8, 1, 0);
		buildTrafficLight(cityX + 8, cityZ - 8, 0, 1);
		buildTrafficLight(cityX - 8, cityZ + 8, 0, -1);
		for (int i = 0; i < CAR_TABLE.length; i += 4) {
			buildParkedCar(cityX + CAR_TABLE[i], cityZ + CAR_TABLE[i + 1], CAR_TABLE[i + 2] == 1, CARS[CAR_TABLE[i + 3]]);
		}
		for (int i = 0; i < VENDING_TABLE.length; i += 3) {
			int x = cityX + VENDING_TABLE[i], z = cityZ + VENDING_TABLE[i + 1];
			BlockState accent = CARS[VENDING_TABLE[i + 2]];
			set(x, cityY + 1, z, accent);
			set(x, cityY + 2, z, SEA_LANTERN);
			set(x, cityY + 3, z, IRON_TRAPDOOR);
		}
		for (int i = 0; i < BENCH_TABLE.length; i += 3) {
			buildBench(cityX + BENCH_TABLE[i], cityZ + BENCH_TABLE[i + 1], BENCH_TABLE[i + 2] == 1);
		}
	}

	private static int nearestStreetCenter(int a) {
		int best = CityLayout.STREET_CENTERS[0];
		for (int i = 1; i < CityLayout.STREET_CENTERS.length; i++) {
			if (Math.abs(a - CityLayout.STREET_CENTERS[i]) < Math.abs(a - best)) {
				best = CityLayout.STREET_CENTERS[i];
			}
		}
		return best;
	}

	/** Hash determinístico: ~16% das janelas ficam acesas à noite para compor o skyline. */
	private static boolean isLitWindow(int x, int y, int z) {
		int h = (x * 31) ^ ((y / 2) * 17) ^ (z * 13);
		return Math.floorMod(h, 6) == 0;
	}

	private static void buildParkedCar(int cx, int cz, boolean alongZ, BlockState body) {
		int y = cityY;
		if (alongZ) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dx = -1; dx <= 1; dx++) {
					boolean wheel = Math.abs(dz) == 1 && Math.abs(dx) == 1;
					set(cx + dx, y + 1, cz + dz, wheel ? COAL_BLOCK : body);
					if (Math.abs(dz) <= 1) {
						set(cx + dx, y + 2, cz + dz, (Math.abs(dx) == 1 || dz == 0) ? DARK_GLASS : body);
					}
				}
			}
			set(cx - 1, y + 1, cz - 2, SEA_LANTERN);
			set(cx + 1, y + 1, cz - 2, SEA_LANTERN);
			set(cx - 1, y + 1, cz + 2, RED);
			set(cx + 1, y + 1, cz + 2, RED);
		} else {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					boolean wheel = Math.abs(dx) == 1 && Math.abs(dz) == 1;
					set(cx + dx, y + 1, cz + dz, wheel ? COAL_BLOCK : body);
					if (Math.abs(dx) <= 1) {
						set(cx + dx, y + 2, cz + dz, (Math.abs(dz) == 1 || dx == 0) ? DARK_GLASS : body);
					}
				}
			}
			set(cx - 2, y + 1, cz - 1, SEA_LANTERN);
			set(cx - 2, y + 1, cz + 1, SEA_LANTERN);
			set(cx + 2, y + 1, cz - 1, RED);
			set(cx + 2, y + 1, cz + 1, RED);
		}
	}

	private static void buildBench(int x, int z, boolean alongZ) {
		for (int i = -1; i <= 1; i++) {
			int bx = alongZ ? x : x + i;
			int bz = alongZ ? z + i : z;
			set(bx, cityY + 1, bz, SMOOTH_SLAB);
			if (Math.abs(i) == 1) {
				set(bx, cityY + 2, bz, DARK_TRAPDOOR);
			}
		}
	}

	private static void buildTrafficLight(int x, int z, int armDx, int armDz) {
		int y = cityY;
		set(x, y + 1, z, ANDESITE_WALL);
		for (int dy = 2; dy <= 6; dy++) {
			set(x, y + dy, z, IRON_BARS);
		}
		set(x + armDx, y + 6, z + armDz, IRON_BARS);
		set(x + armDx * 2, y + 6, z + armDz * 2, RED);
		set(x + armDx * 3, y + 6, z + armDz * 3, YELLOW);
		set(x + armDx * 4, y + 6, z + armDz * 4, LIME);
		set(x + armDx * 2, y + 7, z + armDz * 2, IRON_TRAPDOOR);
		set(x + armDx * 3, y + 7, z + armDz * 3, IRON_TRAPDOOR);
		set(x + armDx * 4, y + 7, z + armDz * 4, IRON_TRAPDOOR);
	}

	private static void buildStreetLamp(int x, int z, int armDx, int armDz) {
		int y = cityY;
		set(x, y + 1, z, ANDESITE_WALL);
		for (int dy = 2; dy <= 5; dy++) {
			set(x, y + dy, z, IRON_BARS);
		}
		set(x + armDx, y + 5 + (armDx == 0 && armDz == 0 ? 1 : 0), z + armDz, SEA_LANTERN);
		set(x + armDx, y + 6 + (armDx == 0 && armDz == 0 ? 1 : 0), z + armDz, IRON_TRAPDOOR);
	}

	private static void buildCityTree(int x, int z, boolean cherry) {
		BlockState log = cherry ? CHERRY_LOG : OAK_LOG;
		BlockState leaves = cherry ? CHERRY_LEAVES : OAK_LEAVES;
		int y = cityY;
		set(x, y, z, GRASS);
		for (int dy = 1; dy <= 4; dy++) {
			set(x, y + dy, z, log);
		}
		for (int dy = 3; dy <= 5; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dz == 0 && dy < 5) {
						continue;
					}
					if (dy == 5 && Math.abs(dx) == 1 && Math.abs(dz) == 1) {
						continue;
					}
					set(x + dx, y + dy, z + dz, leaves);
				}
			}
		}
	}
}
