package com.sorcerersandcurses.logic;

/**
 * Cenários de combate fixos da Cidade (Bloco 2, etapa 2), em coordenadas relativas ao centro da Cidade
 * (dy relativo ao piso). Lógica pura (sem Minecraft), compartilhada pelo construtor e pelos gatilhos.
 *
 * <p>Escola Abandonada (arco do Junpei) no lote {@link CityLayout#ABANDONED_SCHOOL}: prédio principal de 3 andares,
 * ginásio ao sul ligado por passarela e pátio de entrada a leste. Arena do Túnel do Metrô no trecho
 * {@link CityLayout#ARENA}. Cada cenário tem uma AABB de gatilho: o jogador que entra nela (checado no passo
 * periódico de 20 ticks do jogador, sem varreduras por tick) desperta as maldições dos pontos fixos.
 *
 * <p>Os índices dos cenários não são salvos (só cooldown em memória), mas mantenha-os estáveis.
 */
public final class CityEncounters {
	// ---------- Escola Abandonada (offsets em relação ao centro da Cidade) ----------
	public static final int MAIN_X0 = -108;
	public static final int MAIN_X1 = -86;
	public static final int MAIN_Z0 = -54;
	public static final int MAIN_Z1 = -34;
	/** Altura de cada andar (piso a piso); 3 andares e laje de cobertura em 3 × FLOOR_H. */
	public static final int FLOOR_H = 5;
	public static final int FLOORS = 3;
	/** Corredor central do térreo (largura 3) ao longo de X. */
	public static final int HALL_Z0 = -45;
	public static final int HALL_Z1 = -43;
	/** Divisórias das salas de aula (paredes em X fixo, com porta para o corredor). */
	public static final int[] PARTITIONS_X = {-101, -94};
	/** Escada de mão do térreo ao 3º andar (encostada na parede oeste). */
	public static final int LADDER_X = -107;
	public static final int LADDER_Z = -53;

	public static final int GYM_X0 = -108;
	public static final int GYM_X1 = -86;
	public static final int GYM_Z0 = -30;
	public static final int GYM_Z1 = -15;
	public static final int GYM_H = 10;
	/** Passarela coberta entre o prédio (sul) e o ginásio (norte). */
	public static final int LINK_X0 = -99;
	public static final int LINK_X1 = -95;

	/** Ponto do Junpei Yoshino: pátio de entrada, diante da porta principal. */
	public static final int JUNPEI_X = -80;
	public static final int JUNPEI_Z = -40;

	/** Âncoras das missões do Arco do Junpei: corredor do térreo (jp_q03) e centro do ginásio (jp_q05). */
	public static final int HALL_ANCHOR_X = -98;
	public static final int HALL_ANCHOR_Z = -44;
	public static final int GYM_ANCHOR_X = -97;
	public static final int GYM_ANCHOR_Z = -22;

	// ---------- Cenários ----------
	public static final int SCHOOL_HALL = 0;
	public static final int SCHOOL_GYM = 1;
	public static final int SUBWAY_ARENA = 2;
	public static final int COUNT = 3;

	/** AABB de gatilho: {dx0, dy0, dz0, dx1, dy1, dz1} (inclusivo). */
	public static final int[][] TRIGGER = {
			{MAIN_X0 + 1, 0, MAIN_Z0 + 1, MAIN_X1 - 1, FLOOR_H - 1, MAIN_Z1 - 1},
			{GYM_X0 + 1, 0, GYM_Z0 + 1, GYM_X1 - 1, GYM_H - 1, GYM_Z1 - 1},
			{CityLayout.SUBWAY_ARENA_X - 18, CityLayout.TUNNEL_FLOOR, -10, CityLayout.SUBWAY_ARENA_X + 18, CityLayout.ARENA_CEIL, 10},
	};
	/** Pontos fixos de spawn {dx, dz} por cenário (o primeiro é o chefe quando {@link #BOSS} é verdadeiro). */
	public static final int[][] SPAWNS = {
			{-104, -44, -98, -44, -92, -44, -104, -50, -91, -38},
			{-97, -20, -104, -27, -90, -27},
			{CityLayout.SUBWAY_ARENA_X, CityLayout.SUBWAY_ARENA_Z, 80, -6, 104, 6, 84, 7},
	};
	/** Y relativo do piso caminhável de cada cenário. */
	public static final int[] FLOOR_DY = {1, 1, CityLayout.TUNNEL_FLOOR + 1};
	public static final boolean[] BOSS = {false, true, true};
	public static final String[] KEYS = {"school_hall", "school_gym", "subway_arena"};

	/** Recarga (ticks) até o mesmo cenário poder despertar de novo: 5 min. */
	public static final long COOLDOWN_TICKS = 6000L;
	/** Vida/dano das maldições comuns (Grau 3) e dos chefes de cenário (Grau 2). */
	public static final double MOB_HEALTH = 40.0;
	public static final double MOB_DAMAGE = 6.0;
	public static final double BOSS_HEALTH = 160.0;
	public static final double BOSS_DAMAGE = 11.0;

	/** Maldições de cenário somem depois de 3 min sem jogador a {@link #IDLE_RADIUS} blocos (libera o cenário). */
	public static final long IDLE_DESPAWN_TICKS = 3600L;
	public static final double IDLE_RADIUS = 48.0;
	/** Intervalo da checagem de abandono em cada maldição de cenário. */
	public static final int IDLE_CHECK_TICKS = 100;

	private CityEncounters() {}

	/** Abandonada: passou {@link #IDLE_DESPAWN_TICKS} desde a última vez que um jogador esteve por perto. */
	public static boolean idleExpired(long lastSeen, long now) {
		return now - lastSeen >= IDLE_DESPAWN_TICKS;
	}

	/** Cenário cuja AABB contém (dx, dy, dz), ou -1. Sem alocação. */
	public static int encounterAt(int dx, int dy, int dz) {
		for (int i = 0; i < COUNT; i++) {
			int[] b = TRIGGER[i];
			if (dx >= b[0] && dx <= b[3] && dy >= b[1] && dy <= b[4] && dz >= b[2] && dz <= b[5]) {
				return i;
			}
		}
		return -1;
	}

	public static int spawnCount(int id) {
		return SPAWNS[id].length / 2;
	}

	/** Pode despertar: nunca disparou ({@code last} &lt; 0) ou a recarga terminou. */
	public static boolean ready(long last, long now) {
		return last < 0 || now - last >= COOLDOWN_TICKS;
	}

	/** Verdadeiro se (dx, dz) está dentro do prédio principal ou do ginásio (paredes incluídas). */
	public static boolean insideSchoolBuilding(int dx, int dz) {
		return (dx >= MAIN_X0 && dx <= MAIN_X1 && dz >= MAIN_Z0 && dz <= MAIN_Z1)
				|| (dx >= GYM_X0 && dx <= GYM_X1 && dz >= GYM_Z0 && dz <= GYM_Z1);
	}
}
