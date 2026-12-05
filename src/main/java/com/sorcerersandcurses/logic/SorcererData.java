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
	public long storyFlags;
	public int energy;
	public int momentum;
	/** Estamina em centésimos (100 = 10000). */
	public int stamina = Stamina.BASE_MAX;
	/** Técnicas conhecidas (bit = id em Techniques). Fundamentos sempre ligados. */
	public int knownTechniques = Techniques.FUNDAMENTALS;
	/** Técnica em cada slot (Z, X, C, V); Techniques.NONE = vazio. */
	public final byte[] slots = {Techniques.PULSE, Techniques.DIVERGENT_FIST, Techniques.NONE, Techniques.NONE};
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

	// ---------- tempo de execução (não salvo) ----------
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
	/** Sementes de Ferro: próximo soco planta semente; Punho de Ferro; Espinhos. */
	public long seedPrimedUntil;
	public long ironFistUntil;
	public long thornsUntil;
	/** Punho Ressonante: críticos seguidos. */
	public int critChain;
	/** Arsenal: ferramentas diferentes usadas (bits) e até quando contam. */
	public int arsenalMask;
	public long arsenalUntil;
	/** Último aviso de ferramenta sem grau (para não repetir a cada golpe). */
	public long toolWarnTick = -1000;

	// Feedback v3: famílias novas, passivos e origens de maldição
	/** Trovão Carmesim (passivo Carga Estática): o próximo golpe corpo a corpo até este tick causa +50%. */
	public long staticUntil;
	/** Geada Perpétua: Armadura de Gelo (atacantes ficam lentos). */
	public long frostArmorUntil;
	/** Pedra Ancestral: Pele de Pedra (−30% de dano, sem empurrão). */
	public long stoneSkinUntil;
	/** Último dano recebido (passivo da Pedra: o primeiro golpe depois de 10 s calmos −50%). */
	public long lastHurtTick = -10000;
	/** Miasma Venenoso (passivo Glândulas de Veneno): golpes corpo a corpo desde o último acúmulo. */
	public int venomHits;
	/** Forma Mutável: Braço-Lâmina ligado. */
	public boolean bladeArm;
	/** Forma Mutável: Corpo Absorvente até este tick e o dano guardado para o próximo golpe. */
	public long absorbUntil;
	public float absorbed;
	/** Troca: Engodo (o próximo golpe é crítico garantido) até este tick. */
	public long feintUntil;
	/** Troca (passivo Fuga Instintiva): pronta de novo neste tick. */
	public long escapeReadyAt;
	/** Vento Uivante: sem dano de queda até este tick (Corrente Ascendente). */
	public long featherUntil;
	/** Vulcão: tick em que começou a exposição ao fogo atual (-1 = fora do fogo). */
	public long fireExposedSince = -1;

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
		dodgeInvulnUntil = 0;
		silencedUntil = 0;
		reflectUntil = 0;
		reflectAllUntil = 0;
		counterUntil = 0;
		shareUntil = 0;
		seedPrimedUntil = 0;
		ironFistUntil = 0;
		thornsUntil = 0;
		critChain = 0;
		arsenalMask = 0;
		arsenalUntil = 0;
		staticUntil = 0;
		frostArmorUntil = 0;
		stoneSkinUntil = 0;
		lastHurtTick = -10000;
		bladeArm = false;
		absorbUntil = 0;
		absorbed = 0f;
		feintUntil = 0;
		escapeReadyAt = 0;
		featherUntil = 0;
		fireExposedSince = -1;
	}

	/** Copia os campos persistentes de outro objeto (usado pelo comando de reset e testes). */
	public void copyPersistentFrom(SorcererData o) {
		level = o.level;
		xp = o.xp;
		unspentPoints = o.unspentPoints;
		trainingPoints = o.trainingPoints;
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
		storyFlags = o.storyFlags;
		energy = o.energy;
		momentum = o.momentum;
		stamina = o.stamina;
		knownTechniques = o.knownTechniques;
		System.arraycopy(o.slots, 0, slots, 0, slots.length);
		System.arraycopy(o.masteryXp, 0, masteryXp, 0, masteryXp.length);
		quest = o.quest;
		System.arraycopy(o.questProgress, 0, questProgress, 0, questProgress.length);
		questsDone = o.questsDone;
		questAnchorX = o.questAnchorX;
		questAnchorY = o.questAnchorY;
		questAnchorZ = o.questAnchorZ;
		questAnchorSet = o.questAnchorSet;
		questDirty = true;
		techDirty = true;
		markAttributesDirty();
	}
}
