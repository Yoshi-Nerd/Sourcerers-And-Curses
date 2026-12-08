package com.sorcerersandcurses.logic;

/**
 * Geometria pura (sem Minecraft, testável em JUnit) dos locais fixos da Fase 4.5:
 * Instituto dos Feiticeiros (spawn do mundo e NPCs fixos) e Bioma Metrópole Amaldiçoada.
 */
public final class SiteLayout {
	/** Meia-largura do Instituto (88×88 blocos). */
	public static final int INSTITUTE_HALF = 44;
	/** Versão atual da planta da Escola Jujutsu (3 = Pista de Corrida sem invasão de terreno sobre o muro leste). */
	public static final int INSTITUTE_LAYOUT_VERSION = 3;
	/** Limites relativos (ao centro da Escola) da Pista de Corrida / Campo Atlético (acoplada ao lado Leste). */
	public static final int TRACK_MIN_X = INSTITUTE_HALF + 1; // +45
	public static final int TRACK_MAX_X = 113;                // largura 69 blocos
	public static final int TRACK_MIN_Z = -34;
	public static final int TRACK_MAX_Z = 34;                 // comprimento 69 blocos
	public static final int TRACK_CENTER_X = 79;
	public static final int TRACK_CENTER_Z = 0;
	/** Piso da Pista rebaixado 2 blocos abaixo do pátio da Escola (com talude gramado descendo em degraus). */
	public static final int TRACK_FLOOR_OFFSET_Y = -2;
	/** Passagem aberta no muro leste da Escola (x = +44) ligando o pátio à Pista de Corrida. */
	public static final int TRACK_GATE_Z_MIN = -3;
	public static final int TRACK_GATE_Z_MAX = 3;
	/** Áreas de combate do Capítulo 3 nos arredores da Pista de Corrida (fora da zona segura). */
	public static final int CH3_TOURNAMENT_X = 79;
	public static final int CH3_TOURNAMENT_Z = -48;
	public static final int CH3_INVASION_X = 79;
	public static final int CH3_INVASION_Z = 48;
	public static final int CH3_HANAMI_X = 128;
	public static final int CH3_HANAMI_Z = 0;
	/** Meia-largura da Cidade (257×257 blocos ≈ 18×18 chunks com a borda; obra em 1 chunk/tick). Planta em CityLayout. */
	public static final int CITY_HALF = 128;
	/** Faixa externa de transição suave com o terreno natural. */
	public static final int BLEND_MARGIN = 8;

	/** Distância (blocos) entre o Instituto e o distrito da Cidade. */
	public static final int CITY_MIN_DIST = 350;
	public static final int CITY_MAX_DIST = 650;
	/** Raio (blocos) a partir do qual a fila de construção da Cidade dispara ao se aproximar. */
	public static final int CITY_TRIGGER_RADIUS = 300;

	/** Largura da avenida central em cruz na Cidade (asfalto + calçadas). */
	public static final int CITY_ROAD_HALF = 6;
	public static final int CITY_SIDEWALK_WIDTH = 4;

	private SiteLayout() {}

	// ---------- Spawn do Instituto (pátio central, olhando para o Salão Principal ao Norte) ----------
	public static int spawnOffsetX() {
		return 0;
	}

	public static int spawnOffsetY() {
		return 1;
	}

	public static int spawnOffsetZ() {
		return 14;
	}

	public static float spawnYaw() {
		return 180f;
	}

	// ---------- Posições fixas dos NPCs de história no Instituto ----------
	public static int npcOffsetX(int role) {
		return switch (role) {
			case Quests.NPC_MENTOR -> -12;
			case Quests.NPC_PRINCIPAL -> 0;
			case Quests.NPC_BARRIER_MASTER -> -18;
			case Quests.NPC_RCT_MASTER -> 16;
			case Quests.NPC_DOMAIN_MASTER -> 8;
			case Quests.NPC_MEGUMI -> -10;
			case Quests.NPC_NOBARA -> 10;
			case Quests.NPC_YUJI -> -14;
			case Quests.NPC_MAKI -> -22;
			case Quests.NPC_TOGE -> -12;
			case Quests.NPC_PANDA -> 8;
			case Quests.NPC_NANAMI -> 4;
			case Quests.NPC_IJICHI -> -4;
			// Delegação de Kyoto na Pista de Corrida (lado Leste da Escola)
			case Quests.NPC_TODO -> TRACK_CENTER_X;
			case Quests.NPC_MAI -> 68;
			case Quests.NPC_KAMO -> TRACK_CENTER_X;
			case Quests.NPC_MIWA -> 60;
			default -> 0;
		};
	}

	public static int npcOffsetY(int role) {
		return switch (role) {
			case Quests.NPC_PRINCIPAL -> 3;
			case Quests.NPC_TODO, Quests.NPC_MAI, Quests.NPC_KAMO, Quests.NPC_MIWA -> TRACK_FLOOR_OFFSET_Y + 1;
			default -> 1;
		};
	}

	public static int npcOffsetZ(int role) {
		return switch (role) {
			case Quests.NPC_MENTOR -> 10;
			case Quests.NPC_PRINCIPAL -> -24;
			case Quests.NPC_BARRIER_MASTER -> -4;
			case Quests.NPC_RCT_MASTER -> -9;
			case Quests.NPC_DOMAIN_MASTER -> -8;
			case Quests.NPC_MEGUMI -> 2;
			case Quests.NPC_NOBARA -> 2;
			case Quests.NPC_YUJI -> 14;
			case Quests.NPC_MAKI -> 12;
			case Quests.NPC_TOGE -> -10;
			case Quests.NPC_PANDA -> 14;
			case Quests.NPC_NANAMI -> -10;
			case Quests.NPC_IJICHI -> 22;
			case Quests.NPC_TODO -> 0;
			case Quests.NPC_MAI -> 14;
			case Quests.NPC_KAMO -> -20;
			case Quests.NPC_MIWA -> 0;
			default -> 0;
		};
	}

	public static float npcYaw(int role) {
		return switch (role) {
			case Quests.NPC_MENTOR, Quests.NPC_BARRIER_MASTER, Quests.NPC_YUJI, Quests.NPC_MAKI -> 270f;
			case Quests.NPC_RCT_MASTER, Quests.NPC_TODO, Quests.NPC_MIWA -> 90f;
			case Quests.NPC_PANDA, Quests.NPC_IJICHI, Quests.NPC_MAI -> 180f;
			default -> 0f;
		};
	}

	// ---------- Posto avançado na Cidade (calçadas da avenida sul, perto do ponto de teleporte) ----------
	/** NPCs com segunda presença na Cidade (Arco do Capítulo 2: Nanami e Yuji investigam Mahito, Nobara apoia). */
	public static final int[] CITY_NPC_ROLES = {Quests.NPC_NANAMI, Quests.NPC_YUJI, Quests.NPC_NOBARA, Quests.NPC_IJICHI,
			Quests.NPC_JUNPEI, Quests.NPC_KUROGANE, Quests.NPC_NEZUMI};
	/** Ponto da renegada Mio Nezumi na plataforma oeste do Metrô. */
	public static final int NEZUMI_X = -49;
	public static final int NEZUMI_Z = 7;

	/** Índice do NPC no posto da Cidade, ou -1 se ele só existe na Escola. */
	public static int cityNpcSlot(int role) {
		for (int i = 0; i < CITY_NPC_ROLES.length; i++) {
			if (CITY_NPC_ROLES[i] == role) {
				return i;
			}
		}
		return -1;
	}

	public static int cityNpcOffsetX(int role) {
		return switch (role) {
			case Quests.NPC_NANAMI, Quests.NPC_IJICHI, Quests.NPC_KUROGANE -> 8;
			case Quests.NPC_JUNPEI -> CityEncounters.JUNPEI_X;
			case Quests.NPC_NEZUMI -> NEZUMI_X;
			default -> -8;
		};
	}

	/** Y relativo ao piso da Cidade: a Mio fica na plataforma do Metrô, os demais na rua. */
	public static int cityNpcOffsetY(int role) {
		return role == Quests.NPC_NEZUMI ? CityLayout.PLATFORM_FLOOR + 1 : 1;
	}

	public static int cityNpcOffsetZ(int role) {
		return switch (role) {
			case Quests.NPC_NOBARA -> 15;
			case Quests.NPC_IJICHI -> 16;
			case Quests.NPC_KUROGANE -> 20;
			case Quests.NPC_JUNPEI -> CityEncounters.JUNPEI_Z;
			case Quests.NPC_NEZUMI -> NEZUMI_Z;
			default -> 12;
		};
	}

	/** Nanami (calçada leste) olha para Oeste; Kurogane também; Yuji, Nobara e Junpei olham para Leste. */
	public static float cityNpcYaw(int role) {
		return switch (role) {
			case Quests.NPC_NANAMI, Quests.NPC_IJICHI, Quests.NPC_KUROGANE -> 90f;
			case Quests.NPC_NEZUMI -> 180f;
			default -> 270f;
		};
	}

	// ---------- Mural físico do Mission Board no pátio do Instituto ----------
	public static int boardOffsetX() {
		return 6;
	}

	public static int boardOffsetY() {
		return 1;
	}

	public static int boardOffsetZ() {
		return 16;
	}

	/** Verdadeiro se (x, z) está dentro da Pista de Corrida acoplada a Leste da Escola. */
	public static boolean insideTrack(int x, int z, int instX, int instZ) {
		int rx = x - instX;
		int rz = z - instZ;
		return rx >= TRACK_MIN_X && rx <= TRACK_MAX_X && rz >= TRACK_MIN_Z && rz <= TRACK_MAX_Z;
	}

	/** Verdadeiro se (x, z) está dentro dos muros do Instituto ou da Pista de Corrida (zona segura). */
	public static boolean insideInstitute(int x, int z, int instX, int instZ) {
		return (Math.abs(x - instX) <= INSTITUTE_HALF && Math.abs(z - instZ) <= INSTITUTE_HALF)
				|| insideTrack(x, z, instX, instZ);
	}

	/** Margem de histerese (blocos) para considerar que o jogador SAIU do Instituto. */
	public static final int INSTITUTE_EXIT_MARGIN = 3;

	/**
	 * Como {@link #insideInstitute}, mas com {@code margin} blocos a mais em todos os lados (Instituto e Pista).
	 * Usado para a saída: quem já estava dentro só sai depois de passar a margem.
	 */
	public static boolean insideInstitute(int x, int z, int instX, int instZ, int margin) {
		int rx = x - instX;
		int rz = z - instZ;
		int half = INSTITUTE_HALF + margin;
		return (Math.abs(rx) <= half && Math.abs(rz) <= half)
				|| (rx >= TRACK_MIN_X - margin && rx <= TRACK_MAX_X + margin
						&& rz >= TRACK_MIN_Z - margin && rz <= TRACK_MAX_Z + margin);
	}

	/** Verdadeiro se (x, z) está dentro do perímetro da Metrópole Amaldiçoada. */
	public static boolean insideCity(int x, int z, int cityX, int cityZ) {
		return Math.abs(x - cityX) <= CITY_HALF && Math.abs(z - cityZ) <= CITY_HALF;
	}

	/**
	 * Centro livre do térreo (saguão/cruzamento) na Metrópole Amaldiçoada para missões urbanas dos Capítulos 1 e 2.
	 * Mantém folga >= 5 blocos de todas as paredes para anéis de spawn e para o Domínio de Mahito.
	 */
	public static int cityQuestOffsetX(int questId) {
		return switch (questId) {
			case Quests.CH1_DETENTION -> CityLayout.DETENTION_ARENA_X;
			case Quests.JP_Q01 -> CityEncounters.JUNPEI_X + 6;
			case Quests.JP_Q03 -> CityEncounters.HALL_ANCHOR_X;
			case Quests.JP_Q05 -> CityEncounters.GYM_ANCHOR_X;
			case Quests.CH1_BUILDING, Quests.CH2_Q02, Quests.CH2_Q08 -> -21;
			case Quests.CH2_Q10 -> 0;
			default -> 21;
		};
	}

	public static int cityQuestOffsetZ(int questId) {
		return switch (questId) {
			case Quests.CH1_DETENTION -> CityLayout.DETENTION_ARENA_Z;
			case Quests.JP_Q01 -> CityEncounters.JUNPEI_Z;
			case Quests.JP_Q03 -> CityEncounters.HALL_ANCHOR_Z;
			case Quests.JP_Q05 -> CityEncounters.GYM_ANCHOR_Z;
			case Quests.CH2_Q02, Quests.CH2_Q05 -> -21;
			case Quests.CH2_Q10 -> 0;
			default -> 21;
		};
	}

	/**
	 * Direção cardeal de 8 pontos para um vetor (dx, dz) no Minecraft (N = -Z, L = +X, S = +Z, O = -X).
	 * Ordem: 0=N, 1=NE, 2=L, 3=SE, 4=S, 5=SO, 6=O, 7=NO.
	 */
	public static int cardinalIndex(double dx, double dz) {
		double deg = Math.toDegrees(Math.atan2(dx, -dz));
		if (deg < 0) {
			deg += 360.0;
		}
		return ((int) Math.floor((deg + 22.5) / 45.0)) & 7;
	}

	/**
	 * Seta relativa (0=↑ frente, 1=↗, 2=→ direita, 3=↘, 4=↓ trás, 5=↙, 6=← esquerda, 7=↖)
	 * comparando o vetor (dx, dz) até o alvo com o yaw do jogador (Minecraft: 0=+Z Sul, 90=-X Oeste).
	 */
	public static int relativeArrowIndex(double dx, double dz, float playerYawDeg) {
		double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
		double rel = (targetYaw - playerYawDeg) % 360.0;
		if (rel < 0) {
			rel += 360.0;
		}
		return ((int) Math.floor((rel + 22.5) / 45.0)) & 7;
	}

	// ---------- Spawn de teleporte da Cidade (avenida sul olhando para o cruzamento e Edifício do Relógio) ----------
	public static int citySpawnOffsetX() {
		return 0;
	}

	public static int citySpawnOffsetY() {
		return 1;
	}

	public static int citySpawnOffsetZ() {
		return 18;
	}

	public static float citySpawnYaw() {
		return 180f;
	}

	/** Coordenadas de quart (bloco >> 2) que pertencem ao bioma da Cidade. */
	public static int cityMinQuart(int cityCenter) {
		return (cityCenter - CITY_HALF) >> 2;
	}

	public static int cityMaxQuart(int cityCenter) {
		return (cityCenter + CITY_HALF) >> 2;
	}

	public static boolean containsCityQuart(int qx, int qz, int cityX, int cityZ) {
		return qx >= cityMinQuart(cityX) && qx <= cityMaxQuart(cityX)
				&& qz >= cityMinQuart(cityZ) && qz <= cityMaxQuart(cityZ);
	}

	/**
	 * Transição suave (smoothstep) entre a altura nivelada {@code baseY} e o terreno natural {@code naturalY}
	 * na faixa externa de largura {@code margin}.
	 */
	public static int blendHeight(int baseY, int naturalY, int distOutside, int margin) {
		if (distOutside <= 0 || margin <= 0) {
			return baseY;
		}
		if (distOutside >= margin) {
			return naturalY;
		}
		double t = (double) distOutside / margin;
		double s = t * t * (3.0 - 2.0 * t);
		return (int) Math.round(baseY + (naturalY - baseY) * s);
	}
}
