package com.sorcerersandcurses.logic;

/**
 * Planta pura (sem Minecraft, testável em JUnit) da Cidade Amaldiçoada 256×256 (Fase 5 Bloco 2):
 * grade de ruas (avenidas em cruz + ruas secundárias), tabela estática de lotes de superfície,
 * metrô subterrâneo (túnel, plataformas, escadas e arena reservada) e índice de lotes por chunk.
 * Coordenadas relativas ao centro da Cidade: dx = Leste (+X), dz = Sul (+Z).
 */
public final class CityLayout {
	/** Versão da planta: saves com cidade construída numa versão menor são reconstruídos. */
	public static final int LAYOUT_VERSION = 2;

	// ---------- Ruas ----------
	/** Avenidas centrais em cruz: asfalto |d| <= 6, meio-fio 7, calçada 8..10. */
	public static final int AVENUE_HALF = SiteLayout.CITY_ROAD_HALF + SiteLayout.CITY_SIDEWALK_WIDTH;
	/** Centros das ruas secundárias (espelhados em ±): asfalto |d-c| <= 3, meio-fio 4, calçada 5. */
	public static final int[] STREET_CENTERS = {64, 123};
	public static final int STREET_ASPHALT = 3;
	public static final int STREET_HALF = 5;

	public static final byte AXIS_NONE = 0;
	public static final byte AXIS_ASPHALT = 1;
	public static final byte AXIS_CURB = 2;
	public static final byte AXIS_WALK = 3;

	// ---------- Tipos de lote (formato estável: só acrescentar) ----------
	public static final byte CLOCK = 0;
	public static final byte GLASS_TOWER = 1;
	public static final byte CORPORATE = 2;
	public static final byte PLAZA = 3;
	public static final byte RESIDENTIAL = 4;
	public static final byte SHOP = 5;
	public static final byte KONBINI = 6;
	public static final byte APARTMENT = 7;
	public static final byte PARKING = 8;
	public static final byte PARK = 9;
	public static final byte STATION = 10;
	public static final byte HOSPITAL = 11;
	public static final byte POLICE = 12;
	public static final byte DETENTION = 13;
	public static final byte ABANDONED_SCHOOL = 14;
	public static final byte RESERVED = 15;
	public static final byte SHRINE = 16;
	public static final byte SUBWAY_ENTRANCE = 17;

	// Lotes subterrâneos (metrô)
	public static final byte TUNNEL = 20;
	public static final byte PLATFORM = 21;
	public static final byte ARENA = 22;
	public static final byte STAIR = 23;

	/** Fachada (lado da rua): 0=N, 1=L, 2=S, 3=O. */
	public static final byte N = 0;
	public static final byte E = 1;
	public static final byte S = 2;
	public static final byte W = 3;

	/** Quantidade de paletas por família (o construtor escolhe os blocos). */
	public static final int PALETTES = 6;

	/** Lote imutável: tipo, AABB relativa (inclusiva), altura, paleta e fachada. */
	public static final class Lot {
		public final byte type;
		public final int x0;
		public final int z0;
		public final int x1;
		public final int z1;
		public final int height;
		public final int palette;
		public final byte facing;

		Lot(byte type, int x0, int z0, int x1, int z1, int height, int palette, byte facing) {
			this.type = type;
			this.x0 = x0;
			this.z0 = z0;
			this.x1 = x1;
			this.z1 = z1;
			this.height = height;
			this.palette = palette >= 0 ? palette : paletteFor(x0, z0);
			this.facing = facing;
		}

		public boolean contains(int dx, int dz) {
			return dx >= x0 && dx <= x1 && dz >= z0 && dz <= z1;
		}

		public int centerX() {
			return (x0 + x1) >> 1;
		}

		public int centerZ() {
			return (z0 + z1) >> 1;
		}
	}

	private static Lot lot(byte type, int x0, int z0, int x1, int z1, int h, byte facing) {
		return new Lot(type, x0, z0, x1, z1, h, -1, facing);
	}

	private static Lot lot(byte type, int x0, int z0, int x1, int z1, int h, int palette, byte facing) {
		return new Lot(type, x0, z0, x1, z1, h, palette, facing);
	}

	/** Paleta determinística pelo hash da posição do lote. */
	public static int paletteFor(int x0, int z0) {
		int h = x0 * 73856093 ^ z0 * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return Math.floorMod(h, PALETTES);
	}

	// ---------- Tabela estática dos lotes de superfície (definida uma única vez) ----------
	public static final Lot[] LOTS = {
			// Quarteirão interno NE: Edifício do Relógio + torres de fundo
			lot(CLOCK, 12, -31, 31, -12, 24, S),
			lot(GLASS_TOWER, 34, -32, 48, -12, 26, 1, S),
			lot(GLASS_TOWER, 12, -48, 30, -35, 22, 5, N),
			lot(SUBWAY_ENTRANCE, 50, -24, 56, -11, 0, S),
			lot(SHOP, 50, -40, 57, -28, 7, E),
			lot(APARTMENT, 34, -57, 56, -44, 20, N),
			lot(KONBINI, 12, -57, 30, -51, 6, N),
			// Quarteirão interno NW: arranha-céu azul + torres
			lot(GLASS_TOWER, -31, -31, -12, -12, 35, 0, S),
			lot(GLASS_TOWER, -48, -30, -34, -12, 23, 2, S),
			lot(GLASS_TOWER, -30, -48, -12, -35, 25, 3, N),
			lot(SHOP, -57, -30, -51, -13, 6, W),
			lot(SHOP, -57, -48, -51, -34, 8, W),
			lot(RESIDENTIAL, -48, -57, -34, -44, 8, N),
			lot(KONBINI, -30, -57, -14, -52, 6, N),
			// Quarteirão interno SE: corporativo escuro
			lot(CORPORATE, 12, 12, 31, 31, 28, N),
			lot(GLASS_TOWER, 34, 12, 48, 32, 21, 4, N),
			lot(SUBWAY_ENTRANCE, 50, 11, 56, 24, 0, N),
			lot(SHOP, 50, 28, 57, 40, 7, E),
			lot(APARTMENT, 12, 36, 30, 57, 18, S),
			lot(RESIDENTIAL, 34, 36, 48, 57, 8, S),
			lot(KONBINI, 50, 44, 57, 57, 6, E),
			// Quarteirão interno SW: galeria comercial
			lot(PLAZA, -31, 12, -12, 31, 24, N),
			lot(GLASS_TOWER, -48, 12, -34, 32, 20, 6, N),
			lot(SUBWAY_ENTRANCE, -56, 11, -50, 24, 0, N),
			lot(SHOP, -57, 28, -50, 40, 6, W),
			lot(RESIDENTIAL, -30, 36, -12, 57, 8, S),
			lot(PARKING, -57, 44, -34, 57, 0, S),
			// Anel externo Leste
			lot(HOSPITAL, 72, -56, 115, -14, 16, W),
			lot(POLICE, 72, 13, 95, 36, 10, W),
			lot(PARKING, 99, 13, 116, 56, 0, E),
			lot(RESIDENTIAL, 72, 40, 95, 56, 8, S),
			// Anel externo Oeste: Escola Abandonada (arco do Junpei, etapa 2) e parque
			lot(ABANDONED_SCHOOL, -117, -58, -70, -11, 0, E),
			lot(PARK, -117, 11, -70, 58, 0, E),
			// Anel externo Norte
			lot(STATION, -57, -100, -12, -84, 10, S),
			lot(SHOP, -57, -116, -38, -104, 7, N),
			lot(SHOP, -34, -116, -12, -104, 9, N),
			lot(RESERVED, -57, -80, -12, -71, 0, S),
			lot(APARTMENT, 13, -115, 34, -90, 22, W),
			lot(KONBINI, 38, -84, 57, -72, 6, S),
			lot(RESIDENTIAL, 38, -115, 57, -90, 8, E),
			lot(SHOP, 13, -84, 34, -72, 7, S),
			// Anel externo Sul
			lot(RESIDENTIAL, -57, 72, -38, 92, 8, W),
			lot(RESIDENTIAL, -32, 72, -13, 92, 8, E),
			lot(RESIDENTIAL, -57, 96, -38, 116, 8, W),
			lot(RESIDENTIAL, -32, 96, -13, 116, 8, E),
			lot(DETENTION, 11, 70, 58, 117, 10, N),
			// Cantos
			lot(RESERVED, -116, -116, -96, -72, 0, E),
			lot(SHRINE, -90, -100, -74, -84, 0, S),
			lot(PARKING, -90, -116, -72, -104, 0, N),
			lot(APARTMENT, 72, -115, 93, -90, 24, W),
			lot(APARTMENT, 97, -115, 116, -90, 18, E),
			lot(SHOP, 72, -84, 93, -72, 7, S),
			lot(KONBINI, 97, -84, 116, -72, 6, S),
			lot(RESIDENTIAL, -116, 72, -96, 92, 8, W),
			lot(RESIDENTIAL, -92, 72, -72, 92, 8, E),
			lot(RESERVED, -116, 96, -72, 116, 0, S),
			lot(PARKING, 72, 72, 96, 96, 0, W),
			lot(KONBINI, 100, 72, 116, 92, 6, E),
			lot(SHOP, 72, 100, 96, 116, 8, S),
			lot(SHRINE, 100, 100, 114, 114, 0, N),
	};

	// ---------- Metrô ----------
	/** Níveis relativos a cityY: túnel (piso -9, andar -8), plataforma (piso -8, andar -7). */
	public static final int TUNNEL_FLOOR = -9;
	public static final int TUNNEL_CEIL = -3;
	public static final int PLATFORM_FLOOR = -8;
	public static final int ARENA_CEIL = -2;
	public static final int STAIR_STEPS = 8;
	/** Trilhos em dz = ±RAIL_Z ao longo de todo o túnel. */
	public static final int RAIL_Z = 2;

	public static final Lot[] UNDERGROUND = {
			// Prioridade de busca: escadas > plataformas > arena > túnel.
			lot(STAIR, 52, -20, 54, -11, -20, 0, S),
			lot(STAIR, 52, 11, 54, 20, 20, 0, N),
			lot(STAIR, -54, 11, -52, 20, 20, 0, N),
			lot(PLATFORM, 38, 4, 58, 10, 0, 0, N),
			lot(PLATFORM, 38, -10, 58, -4, 0, 0, S),
			lot(PLATFORM, -58, 4, -48, 10, 0, 0, N),
			lot(ARENA, 72, -12, 112, 12, 0, 0, N),
			lot(TUNNEL, -116, -3, 116, 3, 0, 0, N),
	};

	/** Centro da arena reservada do Túnel do Metrô (etapa 2), andar em cityY + TUNNEL_FLOOR + 1. */
	public static final int SUBWAY_ARENA_X = 92;
	public static final int SUBWAY_ARENA_Z = 0;

	// ---------- Centro de Detenção ----------
	/** Centro da arena do chefe (Portador de Dedo) dentro do lote DETENTION. */
	public static final int DETENTION_ARENA_X = 34;
	public static final int DETENTION_ARENA_Z = 88;
	public static final int DETENTION_ARENA_R = 10;

	private CityLayout() {}

	// ---------- Ruas ----------
	/** Classifica uma coordenada de eixo (dx ou dz) em relação às ruas que correm ao longo do outro eixo. */
	public static byte axisStreet(int d) {
		int a = Math.abs(d);
		if (a <= SiteLayout.CITY_ROAD_HALF) {
			return AXIS_ASPHALT;
		}
		if (a == SiteLayout.CITY_ROAD_HALF + 1) {
			return AXIS_CURB;
		}
		if (a <= AVENUE_HALF) {
			return AXIS_WALK;
		}
		for (int i = 0; i < STREET_CENTERS.length; i++) {
			int off = Math.abs(a - STREET_CENTERS[i]);
			if (off <= STREET_ASPHALT) {
				return AXIS_ASPHALT;
			}
			if (off == STREET_ASPHALT + 1) {
				return AXIS_CURB;
			}
			if (off <= STREET_HALF) {
				return AXIS_WALK;
			}
		}
		return AXIS_NONE;
	}

	public static boolean isStreet(int dx, int dz) {
		return axisStreet(dx) != AXIS_NONE || axisStreet(dz) != AXIS_NONE;
	}

	public static boolean isAsphalt(int dx, int dz) {
		return axisStreet(dx) == AXIS_ASPHALT || axisStreet(dz) == AXIS_ASPHALT;
	}

	/** Lote de superfície em (dx, dz), ou -1. Busca linear: só para lógica rara (âncoras, testes). */
	public static int lotAt(int dx, int dz) {
		for (int i = 0; i < LOTS.length; i++) {
			if (LOTS[i].contains(dx, dz)) {
				return i;
			}
		}
		return -1;
	}

	/** Lote subterrâneo da coluna (dx, dz), ou -1. Zero alocação (≤ 8 comparações). */
	public static int undergroundAt(int dx, int dz) {
		for (int i = 0; i < UNDERGROUND.length; i++) {
			if (UNDERGROUND[i].contains(dx, dz)) {
				return i;
			}
		}
		return -1;
	}

	/** Altura relativa do bloco de piso (o jogador anda em floor + 1). */
	public static int undergroundFloor(int idx, int dx, int dz) {
		Lot l = UNDERGROUND[idx];
		return switch (l.type) {
			case PLATFORM -> PLATFORM_FLOOR;
			case STAIR -> stairWalk(l, dx, dz) - 1;
			default -> TUNNEL_FLOOR;
		};
	}

	/** Teto relativo; Integer.MAX_VALUE = aberto para a superfície (boca da escada). */
	public static int undergroundCeil(int idx, int dx, int dz) {
		Lot l = UNDERGROUND[idx];
		return switch (l.type) {
			case ARENA -> ARENA_CEIL;
			case STAIR -> {
				int top = stairWalk(l, dx, dz) + 4;
				yield top <= 0 ? top : Integer.MAX_VALUE;
			}
			default -> TUNNEL_CEIL;
		};
	}

	/** Andar da escada: desce 1 por passo a partir da boca (height guarda a coordenada da boca). */
	public static int stairWalk(Lot l, int dx, int dz) {
		return 1 - Math.max(0, Math.min(STAIR_STEPS, stairK(l, dx, dz)));
	}

	/** Passos desde a boca da escada (0 = boca na superfície; > STAIR_STEPS = corredor no fundo). */
	public static int stairK(Lot l, int dx, int dz) {
		return switch (l.facing) {
			case S -> dz - l.height;
			case N -> l.height - dz;
			case E -> dx - l.height;
			default -> l.height - dx;
		};
	}

	// ---------- Índice por chunk ----------
	public static int minChunk(int center) {
		return (center - SiteLayout.CITY_HALF - SiteLayout.BLEND_MARGIN) >> 4;
	}

	public static int maxChunk(int center) {
		return (center + SiteLayout.CITY_HALF + SiteLayout.BLEND_MARGIN) >> 4;
	}

	/**
	 * Pré-indexa, uma única vez por construção, os lotes de superfície que cruzam cada chunk.
	 * Resultado [(cx - minCx) * span + (cz - minCz)] = índices em LOTS (array vazio se nenhum).
	 */
	public static int[][] chunkIndex(int cityX, int cityZ) {
		int minCx = minChunk(cityX);
		int minCz = minChunk(cityZ);
		int spanX = maxChunk(cityX) - minCx + 1;
		int spanZ = maxChunk(cityZ) - minCz + 1;
		int[][] out = new int[spanX * spanZ][];
		int[] tmp = new int[LOTS.length];
		for (int i = 0; i < spanX; i++) {
			int bx0 = ((minCx + i) << 4) - cityX;
			int bx1 = bx0 + 15;
			for (int j = 0; j < spanZ; j++) {
				int bz0 = ((minCz + j) << 4) - cityZ;
				int bz1 = bz0 + 15;
				int n = 0;
				for (int l = 0; l < LOTS.length; l++) {
					Lot lot = LOTS[l];
					if (lot.x1 >= bx0 && lot.x0 <= bx1 && lot.z1 >= bz0 && lot.z0 <= bz1) {
						tmp[n++] = l;
					}
				}
				int[] arr = new int[n];
				System.arraycopy(tmp, 0, arr, 0, n);
				out[i * spanZ + j] = arr;
			}
		}
		return out;
	}

	/** Índice do primeiro lote do tipo dado (ou -1). */
	public static int firstOfType(byte type) {
		for (int i = 0; i < LOTS.length; i++) {
			if (LOTS[i].type == type) {
				return i;
			}
		}
		return -1;
	}

	public static int countOfType(byte type) {
		int n = 0;
		for (int i = 0; i < LOTS.length; i++) {
			if (LOTS[i].type == type) {
				n++;
			}
		}
		return n;
	}

	/** Térreo livre (saguão) dos prédios de vidro/escritório: só paredes no perímetro e laje no 5º bloco. */
	public static boolean hasOpenLobby(byte type) {
		return type == CLOCK || type == GLASS_TOWER || type == CORPORATE || type == PLAZA;
	}

	/**
	 * Ponto caminhável para âncoras de missão/NPC: rua (sem asfalto exigido) ou saguão aberto com folga
	 * >= margin das paredes, ou a arena do Centro de Detenção.
	 */
	public static boolean isWalkableAnchor(int dx, int dz, int margin) {
		if (Math.abs(dx) > SiteLayout.CITY_HALF || Math.abs(dz) > SiteLayout.CITY_HALF) {
			return false;
		}
		int li = lotAt(dx, dz);
		if (li < 0) {
			return isStreet(dx, dz);
		}
		Lot l = LOTS[li];
		if (l.type == DETENTION) {
			int ax = dx - DETENTION_ARENA_X;
			int az = dz - DETENTION_ARENA_Z;
			return ax * ax + az * az <= DETENTION_ARENA_R * DETENTION_ARENA_R;
		}
		return hasOpenLobby(l.type) && dx - l.x0 >= margin && l.x1 - dx >= margin
				&& dz - l.z0 >= margin && l.z1 - dz >= margin;
	}
}
