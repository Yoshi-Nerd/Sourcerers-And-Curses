package com.sorcerersandcurses.logic;

/**
 * Fase 6A, Etapa 3: identidade PvP das 4 famílias reaproveitadas (Fala Amaldiçoada, Boogie Woogie,
 * Chamas e Plantas da Calamidade). Só constantes e fórmulas puras (sem Minecraft, sem alocação),
 * usadas por InnateTechniques no servidor e cobertas por InnateKitsTest.
 */
public final class InnateKits {
	private InnateKits() {}

	// ---------- Fala Amaldiçoada: Eco ----------
	/** Marca Eco: cada comando acerta +1 (máx. 3), dura 8 s. */
	public static final int ECHO_MAX = 3;
	public static final int ECHO_TICKS = 160;
	/** Torça!/Morra!: +20% de dano por Eco consumido. */
	public static final float ECHO_BONUS_PER_STACK = 0.20f;
	/** Pare!: atordoa 1,5 s (antes silenciava 2 s). */
	public static final int HALT_STUN_TICKS = 30;
	/** Exploda!: empurrão horizontal. */
	public static final double BLAST_KNOCKBACK = 0.9;
	/** Despenque!: alvo no ar leva ×1,5 e é cravado no chão. */
	public static final float PLUMMET_AIRBORNE_MULT = 1.5f;
	public static final double PLUMMET_SLAM_VELOCITY = -1.4;
	/** Durma!: 3 s de sono, que acorda ao receber dano (contra-jogo: o aliado do alvo acorda ele). */
	public static final int SLEEP_TICKS = 60;
	/** Morra!: recuo base + 1,5 por jogador atingido; voz rouca (auto-silêncio) por 2 s. */
	public static final float DIE_RECOIL_BASE = 4.0f;
	public static final float DIE_RECOIL_PER_PLAYER = 1.5f;
	public static final int DIE_HOARSE_TICKS = 40;

	public static float echoMultiplier(int stacks) {
		return 1f + ECHO_BONUS_PER_STACK * Math.max(0, Math.min(ECHO_MAX, stacks));
	}

	public static float dieRecoil(int playersHit, float clanScale) {
		return (DIE_RECOIL_BASE + DIE_RECOIL_PER_PLAYER * Math.max(0, playersHit)) * clanScale;
	}

	// ---------- Boogie Woogie: Ritmo ----------
	/** Ritmo: +1 por troca/finta (máx. 3), some após 5 s sem trocar. */
	public static final int RHYTHM_MAX = 3;
	public static final int RHYTHM_TICKS = 100;
	/** Vibraslap: +25% por Ritmo consumido; troca com até 1 + Ritmo alvos (máx. 3) num raio de 8. */
	public static final float RHYTHM_BONUS_PER_STACK = 0.25f;
	public static final double VIBRASLAP_RADIUS = 8.0;
	public static final int VIBRASLAP_MAX_TARGETS = 3;
	/** Troca Cruzada: mobs atordoados 1 s (jogadores têm a câmera virada 180°). */
	public static final int CROSS_STUN_TICKS = 20;
	/** Combo da Troca: lança o alvo para cima. */
	public static final double COMBO_LAUNCH = 0.75;

	public static int addRhythm(int current, long until, long now) {
		int base = now < until ? current : 0;
		return Math.min(RHYTHM_MAX, base + 1);
	}

	public static int rhythm(int current, long until, long now) {
		return now < until ? current : 0;
	}

	public static float rhythmMultiplier(int stacks) {
		return 1f + RHYTHM_BONUS_PER_STACK * Math.max(0, Math.min(RHYTHM_MAX, stacks));
	}

	public static int vibraslapTargets(int rhythm) {
		return Math.min(VIBRASLAP_MAX_TARGETS, 1 + Math.max(0, rhythm));
	}

	// ---------- Chamas da Calamidade: Calor ----------
	/** Calor: +1 por acerto de chama (máx. 5), dura 6 s, some na água. */
	public static final int HEAT_MAX = 5;
	public static final int HEAT_TICKS = 120;
	/** Pira: dano por acúmulo detonado (× escala mágica e potência). */
	public static final float PYRE_PER_STACK = 2.5f;
	public static final double PYRE_RADIUS = 8.0;
	/** Erupção (0,75 s) e Meteoro (1,5 s) explodem depois do aviso; o atraso paga ×1,25 de dano. */
	public static final int ERUPTION_DELAY = 15;
	public static final int METEOR_DELAY = 30;
	public static final float TELEGRAPH_MULT = 1.25f;
	/** Gêiser: fuga vertical do conjurador. */
	public static final double GEYSER_LAUNCH = 1.15;
	public static final int GEYSER_SLOW_FALL = 50;

	public static float pyreDamage(int stacks, float scale) {
		return PYRE_PER_STACK * Math.max(0, Math.min(HEAT_MAX, stacks)) * scale;
	}

	// ---------- Plantas da Calamidade: Semente Parasita ----------
	/** Raízes brotam 0,5 s depois do aviso (dá para sair do círculo). */
	public static final int ROOT_DELAY = 10;
	/** Semente: +1 por acerto (máx. 3), floresce em 3 s: dano × acúmulos e cura 50% ao dono. */
	public static final int SEED_MAX = 3;
	public static final int SEED_BLOOM_TICKS = 60;
	public static final float SEED_BLOOM_PER_STACK = 2.5f;
	public static final float SEED_HEAL_RATIO = 0.5f;
	/** Campo de Flores: cura 1 HP por pulso ao dono dentro do campo. */
	public static final float FIELD_HEAL = 1.0f;
	/** Esfera de Madeira: ×1,3 em alvos presos/lentos; empurrão forte. */
	public static final float BALL_ROOTED_MULT = 1.3f;
	public static final double BALL_KNOCKBACK = 1.3;
	/** Feixe Solar: linha de 20 blocos (largura 1,5); ×1,25 de dia sob o céu. */
	public static final double BEAM_LENGTH = 20.0;
	public static final double BEAM_WIDTH = 1.5;
	public static final float BEAM_SUN_MULT = 1.25f;

	public static float seedBloom(int stacks, float scale) {
		return SEED_BLOOM_PER_STACK * Math.max(0, Math.min(SEED_MAX, stacks)) * scale;
	}

	public static float seedHeal(float damageDealt) {
		return Math.max(0f, damageDealt) * SEED_HEAL_RATIO;
	}

	/** Distância² do ponto (px,py,pz) ao segmento que sai de (ox,oy,oz) na direção unitária (dx,dy,dz). */
	public static double lineDist2(double ox, double oy, double oz, double dx, double dy, double dz, double len,
			double px, double py, double pz) {
		double t = (px - ox) * dx + (py - oy) * dy + (pz - oz) * dz;
		if (t < 0 || t > len) {
			return Double.MAX_VALUE;
		}
		double cx = ox + dx * t - px;
		double cy = oy + dy * t - py;
		double cz = oz + dz * t - pz;
		return cx * cx + cy * cy + cz * cz;
	}

	// ---------- Sinergias com a Passiva I (Nó 6 da Árvore da Técnica) ----------
	/** Eco Implacável: o Eco dura o dobro. */
	public static int echoTicks(boolean passive) {
		return passive ? ECHO_TICKS * 2 : ECHO_TICKS;
	}

	/** Núcleo Vulcânico: a primeira aplicação de Calor num alvo já entra com 2 acúmulos. */
	public static int heatFirstStacks(boolean passive, boolean alreadyMarked) {
		return passive && !alreadyMarked ? 2 : 1;
	}

	/** Fotossíntese: sob o sol, a Semente floresce em 2 s em vez de 3 s. */
	public static final int SEED_BLOOM_SUN_TICKS = 40;

	public static int seedBloomTicks(boolean passive, boolean sunlit) {
		return passive && sunlit ? SEED_BLOOM_SUN_TICKS : SEED_BLOOM_TICKS;
	}

	/** Imunidade de Durma! depois de acordar (evita encadear sono). */
	public static final int SLEEP_IMMUNITY_TICKS = 60;

	// =====================================================================================
	// Etapa 4: técnicas de clã (Projeção, Ilimitado, Manipulação de Sangue)
	// =====================================================================================

	/** Acúmulo genérico no conjurador: +1 até {@code max}; recomeça do 1 depois de vencer. */
	public static int addStack(int current, long until, long now, int max) {
		return Math.min(max, (now < until ? current : 0) + 1);
	}

	public static int stacks(int current, long until, long now) {
		return now < until ? current : 0;
	}

	// ---------- Projeção: Quadros ----------
	/** Quadros: +1 por avanço que acerta (máx. 3), duram 5 s (8 s com a Passiva I). */
	public static final int FRAMES_MAX = 3;
	public static final int FRAMES_TICKS = 100;
	public static final int FRAMES_TICKS_PASSIVE = 160;
	/** Regra dos 24 quadros: avanço que não acerta ninguém trava o conjurador por 0,5 s. */
	public static final int MISS_ROOT_TICKS = 10;
	/** Congelar: 0,75 s + 0,5 s por Quadro consumido; alvo jogador em Reforço sofre metade. */
	public static final int FREEZE_BASE = 15;
	public static final int FREEZE_PER_FRAME = 10;
	/** Ricochete: até 3 alvos, +15% por Quadro (não consome). Mach: +25% por Quadro (consome). */
	public static final int RICOCHET_TARGETS = 3;
	public static final float RICOCHET_PER_FRAME = 0.15f;
	public static final float MACH_PER_FRAME = 0.25f;

	public static int framesTicks(boolean passive) {
		return passive ? FRAMES_TICKS_PASSIVE : FRAMES_TICKS;
	}

	public static int freezeTicks(int frames, boolean reinforced) {
		int t = FREEZE_BASE + FREEZE_PER_FRAME * Math.max(0, Math.min(FRAMES_MAX, frames));
		return reinforced ? t / 2 : t;
	}

	public static float framesMultiplier(int frames, float perFrame) {
		return 1f + perFrame * Math.max(0, Math.min(FRAMES_MAX, frames));
	}

	// ---------- Ilimitado ----------
	/** Infinito: golpes não-projéteis chegam com 50%; cada ponto de vida bloqueado custa 1,5 EA (−25% com a Passiva I). */
	public static final float INFINITY_TAKEN = 0.5f;
	public static final float INFINITY_EA_PER_HP = 1.5f;
	public static final float INFINITY_PASSIVE_DRAIN = 0.75f;
	/** Azul marca por 3 s; Vermelho num alvo marcado faz ×1,4 e consome. */
	public static final int BLUE_MARK_TICKS = 60;
	public static final float RED_ON_BLUE_MULT = 1.4f;
	/** Azul Máximo: vórtice de 3 s que puxa a cada pulso. */
	public static final int MAX_BLUE_TICKS = 60;
	public static final double MAX_BLUE_PULL = 0.35;
	/** Roxo: aviso de 1 s antes do impacto. */
	public static final int PURPLE_DELAY = 20;

	/** EA (centésimos) que o Infinito gasta para bloquear {@code blockedHp} de vida. */
	public static int infinityDrain(float blockedHp, boolean passive) {
		float ea = Math.max(0f, blockedHp) * INFINITY_EA_PER_HP * (passive ? INFINITY_PASSIVE_DRAIN : 1f);
		return Math.round(ea * 100f);
	}

	// ---------- Manipulação de Sangue: Sangramento ----------
	/** Convergência e Escala Vermelha custam vida (o sangue é o próprio recurso). */
	public static final float CONVERGENCE_HP = 2f;
	public static final float SCALE_HP = 3f;
	public static final int CHARGE_TICKS = 100;
	/** Sangue comprimido: o próximo Perfurante/Supernova faz ×1,35. */
	public static final float CHARGED_MULT = 1.35f;
	/** Sangramento: máx. 5, a cada 1 s causa 0,6 × acúmulos × escala e perde 1 acúmulo. */
	public static final int BLEED_MAX = 5;
	public static final int BLEED_PERIOD = 20;
	public static final float BLEED_PER_STACK = 0.6f;
	/** Passiva I de Kamo: o sangramento que você causa te cura em 20%. */
	public static final float BLEED_LIFESTEAL = 0.2f;
	/** Sangue Perfurante: linha de 18 blocos, largura 1. */
	public static final double PIERCE_WIDTH = 1.0;

	public static float bleedTick(int stacks, float scale) {
		return BLEED_PER_STACK * Math.max(0, Math.min(BLEED_MAX, stacks)) * scale;
	}

	/** Dano total de um sangramento com {@code stacks} acúmulos até acabar. */
	public static float bleedTotal(int stacks, float scale) {
		float sum = 0f;
		for (int s = Math.min(BLEED_MAX, stacks); s > 0; s--) {
			sum += bleedTick(s, scale);
		}
		return sum;
	}

	// =====================================================================================
	// Etapa 5: sem clã e Receptáculo (Boneco de Palha, Santuário, Proporção, Construção)
	// =====================================================================================

	// ---------- Boneco de Palha: Pregos ----------
	/** Prego (marca CANDLE, máx. 5): dura 10 s (15 s com a Passiva I); ao vencer explode com metade da força. */
	public static final int NAIL_MAX = 5;
	public static final int NAIL_TICKS = 200;
	public static final int NAIL_TICKS_PASSIVE = 300;
	/** Ressonância: atinge seus alvos marcados até 32 blocos, mesmo atrás de paredes; +25% por Prego consumido. */
	public static final double RESONANCE_RANGE = 32.0;
	public static final float RESONANCE_PER_NAIL = 0.25f;
	/** Ressonância Máxima: silencia 1 s cada alvo ressoado. */
	public static final int GRAND_RESONANCE_SILENCE = 20;

	public static int nailTicks(boolean passive) {
		return passive ? NAIL_TICKS_PASSIVE : NAIL_TICKS;
	}

	public static float resonanceMultiplier(int nails) {
		return 1f + RESONANCE_PER_NAIL * Math.max(0, Math.min(NAIL_MAX, nails));
	}

	// ---------- Santuário ----------
	/** Clivar: +6% da vida máxima do alvo (teto +12), melhor contra alvos resistentes. */
	public static final float CLEAVE_MAX_HP_PCT = 0.06f;
	public static final float CLEAVE_BONUS_CAP = 12f;
	/** Investida: ×1,3 em alvos abaixo de 30% de vida (execução). */
	public static final float RUSH_EXECUTE_HP = 0.30f;
	public static final float RUSH_EXECUTE_MULT = 1.3f;
	/** Receptáculo do Sukuna: técnicas do Santuário ×1,15. */
	public static final float SUKUNA_SHRINE_MULT = 1.15f;
	/** Fuga: aviso de 0,75 s antes da explosão de chamas. */
	public static final int FUGA_DELAY = 15;
	/** Malha: zona de 3 s de lâminas (raio 3,5). */
	public static final int NET_TICKS = 60;

	public static float cleaveBonus(float targetMaxHp) {
		return Math.min(CLEAVE_BONUS_CAP, Math.max(0f, targetMaxHp) * CLEAVE_MAX_HP_PCT);
	}

	public static float rushMultiplier(float health, float maxHealth) {
		return maxHealth > 0f && health < maxHealth * RUSH_EXECUTE_HP ? RUSH_EXECUTE_MULT : 1f;
	}

	// ---------- Proporção: Ponto 7:3 ----------
	/** Ponto 7:3 (marca ROD): 5 s (8 s com a Passiva I). Golpe ou técnica no alvo marcado: crítico ×1,5 e consome. */
	public static final int RATIO_MARK_TICKS = 100;
	public static final int RATIO_MARK_TICKS_PASSIVE = 160;
	public static final float RATIO_CRIT_MULT = 1.5f;

	public static int ratioMarkTicks(boolean passive) {
		return passive ? RATIO_MARK_TICKS_PASSIVE : RATIO_MARK_TICKS;
	}

	// ---------- Construção ----------
	/** Bala Oculta: ×1,5 se o alvo não está olhando para você (flanco). */
	public static final float HIDDEN_FLANK_MULT = 1.5f;
	/** Estrepes: zona de 5 s (raio 3) que fere e deixa lento. */
	public static final int CALTROPS_TICKS = 100;
	/** Barricada: 4 s (6 s com a Passiva I). */
	public static final int BARRICADE_TICKS = 80;
	public static final int BARRICADE_TICKS_PASSIVE = 120;

	/** Flanco: o alvo olha para longe de quem atira (produto escalar do olhar com a direção até o atirador ≤ 0). */
	public static boolean flanked(double lookX, double lookZ, double toShooterX, double toShooterZ) {
		return lookX * toShooterX + lookZ * toShooterZ <= 0.0;
	}

	public static int barricadeTicks(boolean passive) {
		return passive ? BARRICADE_TICKS_PASSIVE : BARRICADE_TICKS;
	}
}
