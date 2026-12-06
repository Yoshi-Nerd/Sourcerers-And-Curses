package com.sorcerersandcurses.logic;

/**
 * Navegação na Cidade (sugestão 4): placas de direção nos cruzamentos e pontos de referência do mapa.
 * Lógica pura (sem Minecraft), em coordenadas relativas ao centro da Cidade; calculada uma vez (tabelas estáticas).
 */
public final class CityNav {
	// Pontos de referência (ordem = linha da placa e da legenda do mapa).
	public static final int SCHOOL = 0;
	public static final int DETENTION = 1;
	public static final int SUBWAY = 2;
	public static final int OUTPOST = 3;
	public static final int LANDMARKS = 4;
	public static final String[] LANDMARK_KEYS = {"school", "detention", "subway", "outpost"};

	/** Oito direções da bússola: 0 = N (-Z), 2 = L (+X), 4 = S, 6 = O. */
	public static final int DIRECTIONS = 8;

	/** Eixos dos cruzamentos com placa (avenida central e ruas secundárias internas). */
	public static final int[] CROSSINGS = {-64, 0, 64};
	/** Placas: {dx, dz} na esquina sudeste de cada cruzamento (calçada). */
	public static final int[][] SIGNS = new int[CROSSINGS.length * CROSSINGS.length][];
	/** Destino de cada ponto de referência que não depende da placa ({dx, dz}); o Metrô usa a boca mais próxima. */
	public static final int[][] FIXED_TARGETS = new int[LANDMARKS][];

	static {
		int n = 0;
		for (int cx : CROSSINGS) {
			for (int cz : CROSSINGS) {
				SIGNS[n++] = new int[] {cx + halfWidth(cx), cz + halfWidth(cz)};
			}
		}
		CityLayout.Lot school = CityLayout.LOTS[CityLayout.firstOfType(CityLayout.ABANDONED_SCHOOL)];
		FIXED_TARGETS[SCHOOL] = new int[] {school.centerX(), school.centerZ()};
		FIXED_TARGETS[DETENTION] = new int[] {CityLayout.DETENTION_ARENA_X, CityLayout.DETENTION_ARENA_Z};
		FIXED_TARGETS[OUTPOST] = new int[] {SiteLayout.citySpawnOffsetX(), SiteLayout.citySpawnOffsetZ()};
	}

	private CityNav() {}

	/** Meia largura (asfalto + calçada) da rua cujo eixo passa em {@code c}. */
	static int halfWidth(int c) {
		return c == 0 ? CityLayout.AVENUE_HALF : CityLayout.STREET_HALF;
	}

	/** Direção de (fx, fz) até (tx, tz) em 8 setores de 45° (0 = N). Sem alocação. */
	public static int direction(int fx, int fz, int tx, int tz) {
		double angle = Math.toDegrees(Math.atan2(tx - fx, -(tz - fz))); // 0° = norte, 90° = leste
		int sector = (int) Math.floor((angle + 22.5) / 45.0);
		return Math.floorMod(sector, DIRECTIONS);
	}

	/** Centro da boca do Metrô mais próxima de (dx, dz): {x, z} gravado em {@code out}. */
	public static void nearestSubway(int dx, int dz, int[] out) {
		long best = Long.MAX_VALUE;
		for (CityLayout.Lot l : CityLayout.LOTS) {
			if (l.type != CityLayout.SUBWAY_ENTRANCE) {
				continue;
			}
			long ddx = l.centerX() - dx, ddz = l.centerZ() - dz;
			long d2 = ddx * ddx + ddz * ddz;
			if (d2 < best) {
				best = d2;
				out[0] = l.centerX();
				out[1] = l.centerZ();
			}
		}
	}

	/** Direção da placa {@code sign} até o ponto de referência {@code landmark}. */
	public static int signDirection(int sign, int landmark) {
		int sx = SIGNS[sign][0], sz = SIGNS[sign][1];
		if (landmark == SUBWAY) {
			int[] t = new int[2];
			nearestSubway(sx, sz, t);
			return direction(sx, sz, t[0], t[1]);
		}
		int[] t = FIXED_TARGETS[landmark];
		return direction(sx, sz, t[0], t[1]);
	}
}
