package com.sorcerersandcurses.logic;

/**
 * Estado de RPG de um jogador. Um único objeto por jogador, guardado como attachment do Fabric.
 *
 * Só campos primitivos e arrays de tamanho fixo, alocados uma vez. Esta classe não depende do
 * Minecraft para poder ser testada com JUnit puro; a conversão para NBT fica em
 * {@code player.SorcererDataNbt}.
 *
 * Energia em centésimos (int): 100 de energia = 10000.
 * Ímpeto em décimos (int): 0..1000.
 */
public final class SorcererData {
	public static final int MOMENTUM_MAX = 1000;

	// ---------- persistente ----------
	public int level = 1;
	public int xp;
	public int unspentPoints = Progression.STARTING_POINTS;
	public int trainingPoints;
	public int yen;
	public int purchasedPoints;
	public final int[] attributes = new int[Attr.COUNT];
	public byte race;
	public byte clan;
	public byte sorcererClass;
	public byte specialization;
	public byte grade;
	/** Técnica inata (família em Origins), ou -1. Definida pelo clã ou sorteada na criação. */
	public byte innate = Origins.INNATE_NONE;
	/** Nível em que a classe foi escolhida (0 = sem classe). Pontos de classe contam a partir dele. */
	public int classLevel;
	/** Ranques comprados na árvore de classe (8 nós). */
	public final byte[] treeRanks = new byte[ClassTree.NODES];
	/** Árvore de Habilidades Completa (Fase 10): pontos bônus e ranques dos 44 nós (4 árvores × 11). */
	public int bonusSkillPoints;
	public final byte[] skillRanks = new byte[SkillTree.TOTAL_NODES];
	public long storyFlags;
	public int energy;
	public int momentum;
	/** Estamina em centésimos (100 = 10000). */
	public int stamina = Stamina.BASE_MAX;
	/** Técnicas conhecidas (bit = id em Techniques). Fundamentos sempre ligados. */
	public int knownTechniques = Techniques.FUNDAMENTALS;
	/** Técnica em cada slot (Barra 1: Z, X, C, V; Barra 2: Z, X, C, V); Techniques.NONE = vazio. */
	public final short[] slots = {
			Techniques.PULSE, Techniques.DIVERGENT_FIST, Techniques.NONE, Techniques.NONE,
			Techniques.NONE, Techniques.NONE, Techniques.NONE, Techniques.NONE
	};
	/** Barra de slots ativa (0 ou 1). */
	public byte activeBar;
	/** Árvore da técnica inata ativa (bitmask de nós desbloqueados; bit 0 = habilidade inicial). */
	public int techniqueTreeMask = 1;
	/** Máscara da árvore por família inata (preserva desbloqueios ao trocar pelo Pergaminho). */
	public final short[] techniqueTreeMasks = new short[Origins.INNATE_COUNT];
	{
		java.util.Arrays.fill(techniqueTreeMasks, (short) 1);
	}
	/** XP de maestria por técnica. */
	public final int[] masteryXp = new int[Techniques.COUNT];
	/** Missões (Fase 4): ativa (Quests.NONE = nenhuma), contador por objetivo e concluídas (bit = índice). */
	public int quest = Quests.NONE;
	public final int[] questProgress = new int[Quests.MAX_OBJECTIVES];
	public long questsDone;
	/** Área marcada do objetivo "chegar a" atual. */
	public int questAnchorX;
	public int questAnchorY;
	public int questAnchorZ;
	public boolean questAnchorSet;

	/** Quadro de Missões (Fase 4.5): 3 missões diárias em slot separado da história. */
	public long boardDay = -1L;
	public int boardNonce;
	public final byte[] boardType = new byte[MissionBoard.OFFERS];
	public final byte[] boardGrade = new byte[MissionBoard.OFFERS];
	public final byte[] boardMods = new byte[MissionBoard.OFFERS];
	public final byte[] boardArg = new byte[MissionBoard.OFFERS];
	public final byte[] boardState = new byte[MissionBoard.OFFERS];
	public int boardActive = MissionBoard.NONE;
	public byte boardStage;
	public int boardProgress;
	public int boardAnchorX;
	public int boardAnchorY;
	public int boardAnchorZ;
	public boolean boardAnchorSet;
	public int boardRerolls;
	public boolean boardBonusClaimed;
	/** Alinhamento do feiticeiro (0 = Maligno .. 50 = Neutro .. 100 = Herói) e Reconhecimento (Fama). */
	public int karma = Karma.DEFAULT;
	public int fame;
	/** Fase 6.5: bitmask dos Votos Vinculantes ativos (máx. 2, Grau 2+). */
	public byte activeVows;
	/** Missões Secundárias independentes dos NPCs da Escola Jujutsu + slot rastreado no HUD (-1 = auto). */
	public final byte[] mentorStage = new byte[MentorQuests.COUNT];
	public final int[] mentorProgress = new int[MentorQuests.COUNT];
	public byte trackedSideQuest = MentorQuests.NONE;
	/** Escolhas de diálogo com Karma (DialogChoices): bit c = feita; bit 16 + c = escolheu a opção B. */
	public int dialogChoices;

	// ---------- tempo de execução (não salvo) ----------
	/** Fase 6.5: Barreira Simples (anel defensivo), Técnica Reversa (F), Domínio (B) e Votos. */
	public long simpleDomainUntil;
	public double simpleDomainX;
	public double simpleDomainZ;
	public long domainUntil;
	/** Verdadeiro durante a exaustão/recarga pós-Domínio (acelerável por Fluxo Constante). */
	public boolean domainBurnout;
	public boolean rctChanneling;
	public long rctAutoHealCooldownUntil;
	public long rctPulseCooldownUntil;
	public float rctHealMasteryAcc;
	public long vowRevealAnnouncedUntil;
	/** Peças do Uniforme da Escola Jujutsu equipadas agora (0..4, atualizado no passo de 5 ticks, não salvo). */
	public byte uniformPieces;
	/** Atualizado no passo de 5 ticks pelo servidor: verdadeiro se vida < 30% (para Pacto do Último Fôlego). */
	public boolean lowHp;
	/** Tick em que cada técnica sai da recarga. */
	public final long[] cooldownUntil = new long[Techniques.COUNT];
	/** Impacto Ressonante: tick em que o reforço foi ligado e se a janela já foi usada. */
	public long reinforceActivatedTick;
	public boolean impactUsed = true;
	public int impactStreak;
	/** Tick em que o golpe marcado como Impacto deve receber o crítico (-1 = nenhum). */
	public long pendingImpactTick = -1;
	public long focusUntil;
	/** Punho Divergente preparado até este tick, com a potência do momento do uso. */
	public long fistPrimedUntil;
	public float fistPotency = 1f;
	/** Punho Vampírico (Auras + Reversa): preparado até este tick; marca de abate para sugar vida. */
	public long siphonPrimedUntil;
	public int siphonTargetId = -1;
	public long siphonMarkUntil;
	/** Postura de Contra-Golpe (Foco + Auras): ativa até este tick. */
	public long focusedCounterUntil;
	/** Esquiva: invulnerável até este tick; XP de maestria dado uma vez por esquiva. */
	public long dodgeInvulnUntil;
	public boolean dodgeRewarded;
	public boolean reinforcing;
	public boolean concentrating;
	/** Bloqueio (braços cruzados), enquanto a tecla estiver segurada. */
	public boolean blocking;
	/** Investida: golpe forte até este tick depois de uma esquiva para frente. */
	public long dashStrikeUntil;
	/** Tick do golpe marcado como investida (-1 = nenhum). */
	public long pendingDashTick = -1;
	/** Pontos que o reforço soma a FOR, RES e AGI (cada um), calculado em recomputeDerived. */
	public int reinforceAttrBonus;
	/** RES efetiva sem os pontos do reforço: a vida máxima usa esta (o reforço não dá vida). */
	public float baseEffectiveRes;

	// Estamina, guarda e aparada
	public long staminaUsedTick;
	/** Guarda quebrada: não bloqueia até a estamina encher. */
	public boolean guardBroken;
	public long blockStartTick;
	public long lastBlockEndTick = -1000;
	/** Este bloqueio ainda pode aparar (não foi um re-aperto rápido demais). */
	public boolean parryArmed;
	/** Alvo que perdeu a guarda numa aparada e até quando o próximo golpe nele é punição. */
	public int parryTargetId = -1;
	public long parryPunishUntil;

	// Ataque forte (botão do meio)
	/** Tick em que o ataque forte carregado sai (-1 = nenhum). */
	public long heavyDueTick = -1;
	public long heavyCooldownUntil;
	/** O golpe em andamento é o ataque forte (para combos e custo). */
	public boolean resolvingHeavy;
	/** O dano em andamento é de técnica (segundo impacto do Punho): não gasta estamina nem conta combo. */
	public boolean resolvingTechnique;

	// Combos
	public int comboSeq;
	public int comboLen;
	public long comboLastTick = -1000;
	public int comboHits;
	/** Combo fechado neste tick (bônus aplicado no mixin de dano). */
	public int pendingCombo = -1;
	public long pendingComboTick = -1;

	/** Estilo do último golpe (para o número de dano) e o tick em que foi decidido. */
	public byte hitStyle;
	public long hitStyleTick = -1;
	/** Fase 6B: alvo do lock-on informado pelo cliente (-1 = nenhum) e assinatura das recargas já enviadas. */
	public int lockTargetId = -1;
	public long lockSentSig = Long.MIN_VALUE;
	/** Fase 6B Etapa 3: tick da última animação de corpo enviada (limite de 1 a cada 5 ticks). */
	public long lastAnimTick = Long.MIN_VALUE / 2;
	/** Última chave de aura enviada (AuraPayload.key); -1 = nunca. */
	public int lastAuraKey = -1;
	/** Tick em que um combo fechou (o VFX do combo substitui o do golpe pesado nesse tick). */
	public long comboFxTick = Long.MIN_VALUE;
	// Origens, classes e técnicas inatas (Fase 3)
	/** Silenciado (Sino Fúnebre): sem técnicas até este tick. */
	public long silencedUntil;
	/** Espelho Partido: reflete o próximo projétil até este tick; {@code reflectAllUntil} reflete todos. */
	public long reflectUntil;
	public long reflectAllUntil;
	/** Contra-Espelho: o próximo golpe corpo a corpo recebido volta para o atacante. */
	public long counterUntil;
	/** Fios: dano em alvo ligado se espalha para os outros ligados. */
	public long shareUntil;
	/** Construção: bônus corpo a corpo com arma reforçada. */
	public long ironFistUntil;
	/** Punho Ressonante: críticos seguidos. */
	public int critChain;
	/** Arsenal: ferramentas diferentes usadas (bits) e até quando contam. */
	public int arsenalMask;
	public long arsenalUntil;
	/** Último aviso de ferramenta sem grau (para não repetir a cada golpe). */
	public long toolWarnTick = -1000;

	// Estados de técnicas canônicas e passivos
	/** Pedra / Barreira / Armadura (Pele de Pedra: −30% dano, sem empurrão). */
	public long stoneSkinUntil;
	/** Último dano recebido (em combate). */
	public long lastHurtTick = -10000;
	/** Boogie Woogie: Engodo (próximo golpe crítico garantido) até este tick. */
	public long feintUntil;
	/** Boogie Woogie (passivo Fuga Instintiva): pronta de novo neste tick. */
	public long escapeReadyAt;
	/** Fala Amaldiçoada (Durma!): dormindo até este tick; acorda ao receber dano. Só em memória. */
	public long sleepUntil;
	public long sleepImmuneUntil;
	/** Boogie Woogie: acúmulos de Ritmo e validade. Só em memória. */
	public int bwRhythm;
	public long bwRhythmUntil;
	/** Projeção: Quadros e validade; Sangue: sangue comprimido até. Só em memória. */
	public int projFrames;
	public long projFramesUntil;
	public long bloodChargedUntil;
	/** Vulcão (Desastre): tick em que começou a exposição ao fogo atual (-1 = fora do fogo). */
	public long fireExposedSince = -1;
	/** PvP Diminishing Returns por categoria de controle (CrowdControlLogic), só em memória. */
	public final byte[] ccDrStage = new byte[CrowdControlLogic.CAT_COUNT];
	public final long[] ccDrResetAt = new long[CrowdControlLogic.CAT_COUNT];

	/** Tick (do servidor) em que o estado de combate termina. */
	public long combatUntil;
	/** Sobrecarga: técnica inata travada até este tick. */
	public long overloadUntil;
	/** Sobrecarga: regeneração pela metade até este tick. */
	public long regenPenaltyUntil;

	/** Janela de 10 s de gasto, em baldes de 1 s, para detectar Sobrecarga sem alocar. */
	final int[] spendBuckets = new int[10];
	long bucketSecond;
	/** Fração de regeneração acumulada entre passos (ponto fixo não perde precisão). */
	float regenCarry;

	// ---------- valores derivados em cache ----------
	public final float[] effective = new float[Attr.COUNT];
	/** Energia máxima em centésimos. */
	public int maxEnergy = 10000;
	/** Estamina máxima em centésimos. */
	public int maxStamina = Stamina.BASE_MAX;
	/** Redução de custo de técnicas em pontos-base (4500 = 45%). */
	public int costReductionBp;
	public float regenMultiplier = 1f;
	public float critChance;
	/** Bônus da árvore de classe por efeito (ClassTree), somados em recomputeDerived. */
	public final float[] classBonus = new float[ClassTree.EFFECT_COUNT];
	/** Bônus da árvore de habilidades completa (SkillTree), somados em recomputeDerived. */
	public final float[] skillBonus = new float[SkillTree.EFFECT_COUNT];

	// ---------- flags dirty ----------
	/** Atributos mudaram: recalcular derivados e modificadores. */
	public boolean derivedDirty = true;
	/** Modificadores de atributo do vanilla precisam ser reaplicados. */
	public boolean modifiersDirty = true;
	/** Ficha (nível, pontos, atributos, flags...) precisa ser enviada ao cliente. */
	public boolean sheetDirty = true;
	/** Técnicas (conhecidas, slots, maestria, recargas) precisam ser enviadas ao cliente. */
	public boolean techDirty = true;
	/** Missão ativa ou progresso mudou: enviar QuestPayload. */
	public boolean questDirty = true;
	/** Quadro de missões mudou: enviar BoardPayload. */
	public boolean boardDirty = true;
	/** Árvore de habilidades completa mudou: enviar SkillTreePayload. */
	public boolean skillDirty = true;
	/** Contador de ciclos de 20 ticks para reconciliar mobs do quadro a cada 5 s (não salvo). */
	public int boardReconcileTick;
	/** Última região visitada (0=nenhuma, 1=Instituto, 2=Cidade), para aviso ao entrar (não salvo). */
	public byte lastRegion;
	/** Multiplicadores da dificuldade do mundo em cache (aplicados por Difficulty.apply; não salvos). */
	public float diffXpMult = 1f;
	public float diffYenMult = 1f;
	public float diffFameMult = 1f;
	public float diffItemMult = 1f;
	/** Ticks restantes do bônus de XP do Talismã da Fortuna (×2); só desce com o jogador no mundo. Salvo. */
	public int xpBoostTicks;
	/** Tempo de campanha em ticks com o jogador no mundo (+5 no passo de 5 ticks). Salvo; só zera no Permadeath. */
	public long campaignTicks;
	/** Dificuldade do mundo em cache (Difficulty.*), para a ficha; não salvo (vem do WorldSitesData). */
	public byte worldDifficulty = Difficulty.DEFAULT;
	/** A tela de Origem pode escolher a dificuldade (mundo sem escolha ou renascido no Permadeath); não salvo. */
	public boolean canChooseDifficulty;
	/** Grau mudou: o Quadro re-sorteia as ofertas disponíveis no próximo passo (não salvo). */
	public boolean boardGradeDirty;
	/** Tick do servidor do último título de região mostrado, por região (índice = lastRegion; não salvo). */
	public final long[] regionTitleAt = {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2};
	/** Rastreadores de runtime para avisos de nível 10/40 e pontos da Árvore de Classe/Habilidades (não salvos). */
	public int lastNotifiedLevel = -1;
	public int lastNotifiedTreeEarned = -1;
	public int lastNotifiedSkillEarned = -1;

	// ---------- controle de sincronização de energia ----------
	public int lastSentEnergy = -1;
	public int lastSentMax = -1;
	public int lastSentMomentum = -1;
	public int lastSentState = -1;
	public long lastSentTick;
	public int lastSentStamina = -1;
	public int lastSentMaxStamina = -1;
	/** Últimas flags visuais enviadas aos jogadores por perto (aura, bloqueio, punho). */
	public int lastEntityFlags = -1;

	public boolean hasFlag(long flag) {
		return (storyFlags & flag) != 0;
	}

	public void setFlag(long flag, boolean value) {
		long next = value ? storyFlags | flag : storyFlags & ~flag;
		if (next != storyFlags) {
			storyFlags = next;
			sheetDirty = true;
		}
	}

	public void markSheetDirty() {
		sheetDirty = true;
	}

	public void markAttributesDirty() {
		derivedDirty = true;
		sheetDirty = true;
	}

	/** Soma (ou subtrai) Ienes (¥) com limite seguro [0 .. 999.999.999]. */
	/** Ienes de recompensa de jogo, com o multiplicador da dificuldade (só ganhos positivos). */
	public void gainYen(int amount) {
		if (amount > 0) {
			addYen(scaledYen(amount));
		}
	}

	public int scaledYen(int amount) {
		return amount <= 0 ? amount : Math.max(1, Math.round(amount * diffYenMult));
	}

	public void addYen(int delta) {
		long next = (long) yen + delta;
		int clamped = (int) Math.max(0L, Math.min(999_999_999L, next));
		if (clamped != yen) {
			yen = clamped;
			sheetDirty = true;
		}
	}

	public boolean inCombat(long now) {
		return now < combatUntil;
	}

	public boolean heavyCharging() {
		return heavyDueTick >= 0;
	}

	public boolean overloaded(long now) {
		return now < overloadUntil;
	}

	/** Força reenvio completo na próxima atualização (login, respawn). */
	public void resetSync() {
		lastSentEnergy = -1;
		lastSentMax = -1;
		lastSentMomentum = -1;
		lastSentState = -1;
		lastSentStamina = -1;
		lastSentMaxStamina = -1;
		lastEntityFlags = -1;
		derivedDirty = true;
		modifiersDirty = true;
		sheetDirty = true;
		techDirty = true;
		questDirty = true;
		boardDirty = true;
		skillDirty = true;
	}

	/** Zera estado de combate que não sobrevive a login ou respawn. */
	public void resetRuntime() {
		boolean wasReinforcing = reinforcing;
		reinforcing = false;
		concentrating = false;
		blocking = false;
		guardBroken = false;
		parryArmed = false;
		parryTargetId = -1;
		heavyDueTick = -1;
		heavyCooldownUntil = 0;
		resolvingHeavy = false;
		resolvingTechnique = false;
		comboSeq = 0;
		comboLen = 0;
		comboHits = 0;
		pendingCombo = -1;
		dashStrikeUntil = 0;
		pendingDashTick = -1;
		combatUntil = 0;
		if (wasReinforcing) {
			markAttributesDirty();
		}
		for (int i = 0; i < spendBuckets.length; i++) {
			spendBuckets[i] = 0;
		}
		for (int i = 0; i < cooldownUntil.length; i++) {
			cooldownUntil[i] = 0;
		}
		reinforceActivatedTick = 0;
		impactUsed = true;
		impactStreak = 0;
		pendingImpactTick = -1;
		focusUntil = 0;
		fistPrimedUntil = 0;
		siphonPrimedUntil = 0;
		siphonTargetId = -1;
		siphonMarkUntil = 0;
		focusedCounterUntil = 0;
		simpleDomainUntil = 0;
		simpleDomainX = 0;
		simpleDomainZ = 0;
		domainUntil = 0;
		domainBurnout = false;
		rctChanneling = false;
		rctAutoHealCooldownUntil = 0;
		rctPulseCooldownUntil = 0;
		rctHealMasteryAcc = 0f;
		vowRevealAnnouncedUntil = 0;
		lowHp = false;
		dodgeInvulnUntil = 0;
		silencedUntil = 0;
		reflectUntil = 0;
		reflectAllUntil = 0;
		counterUntil = 0;
		shareUntil = 0;
		ironFistUntil = 0;
		critChain = 0;
		arsenalMask = 0;
		arsenalUntil = 0;
		stoneSkinUntil = 0;
		lastHurtTick = -10000;
		feintUntil = 0;
		escapeReadyAt = 0;
		sleepUntil = 0;
		sleepImmuneUntil = 0;
		bwRhythm = 0;
		bwRhythmUntil = 0;
		projFrames = 0;
		projFramesUntil = 0;
		bloodChargedUntil = 0;
		fireExposedSince = -1;
		CrowdControlLogic.reset(this);
	}

	/** Copia os campos persistentes de outro objeto (usado pelo comando de reset e testes). */
	public void copyPersistentFrom(SorcererData o) {
		xpBoostTicks = o.xpBoostTicks;
		campaignTicks = o.campaignTicks;
		level = o.level;
		xp = o.xp;
		unspentPoints = o.unspentPoints;
		trainingPoints = o.trainingPoints;
		yen = o.yen;
		purchasedPoints = o.purchasedPoints;
		System.arraycopy(o.attributes, 0, attributes, 0, Attr.COUNT);
		race = o.race;
		clan = o.clan;
		sorcererClass = o.sorcererClass;
		specialization = o.specialization;
		grade = o.grade;
		innate = o.innate;
		classLevel = o.classLevel;
		System.arraycopy(o.treeRanks, 0, treeRanks, 0, treeRanks.length);
		bonusSkillPoints = o.bonusSkillPoints;
		System.arraycopy(o.skillRanks, 0, skillRanks, 0, skillRanks.length);
		storyFlags = o.storyFlags;
		energy = o.energy;
		momentum = o.momentum;
		stamina = o.stamina;
		knownTechniques = o.knownTechniques;
		System.arraycopy(o.slots, 0, slots, 0, slots.length);
		activeBar = o.activeBar;
		techniqueTreeMask = o.techniqueTreeMask;
		System.arraycopy(o.techniqueTreeMasks, 0, techniqueTreeMasks, 0, techniqueTreeMasks.length);
		System.arraycopy(o.masteryXp, 0, masteryXp, 0, masteryXp.length);
		quest = o.quest;
		System.arraycopy(o.questProgress, 0, questProgress, 0, questProgress.length);
		questsDone = o.questsDone;
		questAnchorX = o.questAnchorX;
		questAnchorY = o.questAnchorY;
		questAnchorZ = o.questAnchorZ;
		questAnchorSet = o.questAnchorSet;
		boardDay = o.boardDay;
		boardNonce = o.boardNonce;
		System.arraycopy(o.boardType, 0, boardType, 0, boardType.length);
		System.arraycopy(o.boardGrade, 0, boardGrade, 0, boardGrade.length);
		System.arraycopy(o.boardMods, 0, boardMods, 0, boardMods.length);
		System.arraycopy(o.boardArg, 0, boardArg, 0, boardArg.length);
		System.arraycopy(o.boardState, 0, boardState, 0, boardState.length);
		boardActive = o.boardActive;
		boardStage = o.boardStage;
		boardProgress = o.boardProgress;
		boardAnchorX = o.boardAnchorX;
		boardAnchorY = o.boardAnchorY;
		boardAnchorZ = o.boardAnchorZ;
		boardAnchorSet = o.boardAnchorSet;
		boardRerolls = o.boardRerolls;
		boardBonusClaimed = o.boardBonusClaimed;
		karma = o.karma;
		fame = o.fame;
		activeVows = o.activeVows;
		System.arraycopy(o.mentorStage, 0, mentorStage, 0, MentorQuests.COUNT);
		System.arraycopy(o.mentorProgress, 0, mentorProgress, 0, MentorQuests.COUNT);
		trackedSideQuest = o.trackedSideQuest;
		dialogChoices = o.dialogChoices;
		questDirty = true;
		boardDirty = true;
		skillDirty = true;
		techDirty = true;
		markAttributesDirty();
	}
}
