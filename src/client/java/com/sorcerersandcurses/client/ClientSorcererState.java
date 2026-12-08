package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.MobGrades;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ComboPayload;
import com.sorcerersandcurses.net.EnergyPayload;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import com.sorcerersandcurses.net.MobGradePayload;
import com.sorcerersandcurses.net.SkillTreePayload;
import it.unimi.dsi.fastutil.ints.Int2ByteMap;
import it.unimi.dsi.fastutil.ints.Int2ByteMaps;
import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterable;
import com.sorcerersandcurses.net.ModNetworking;
import com.sorcerersandcurses.net.SheetPayload;
import com.sorcerersandcurses.net.TechniquePayload;

/**
 * Cópia do estado do jogador local, só com primitivos. O HUD e a Ficha leem daqui
 * sem alocar. Os contadores de versão avisam quando um texto em cache precisa ser refeito.
 */
public final class ClientSorcererState {
	public static int level = 1;
	public static int xp;
	public static int unspentPoints;
	public static int trainingPoints;
	public static int yen;
	public static int purchasedPoints;
	public static final int[] attributes = new int[Attr.COUNT];
	public static byte race;
	public static byte clan;
	public static byte sorcererClass;
	public static byte specialization;
	public static byte grade;
	/** Técnica inata (família em Origins), ou -1. */
	public static byte innate = -1;
	public static long storyFlags;
	public static int classLevel;
	public static final byte[] treeRanks = new byte[ClassTree.NODES];
	public static int bonusSkillPoints;
	public static final byte[] skillRanks = new byte[SkillTree.TOTAL_NODES];
	public static int skillVersion;
	public static int karma = Karma.DEFAULT;
	public static int fame;
	public static byte activeVows;
	public static final byte[] mentorStage = new byte[com.sorcerersandcurses.logic.MentorQuests.COUNT];
	public static final int[] mentorProgress = new int[com.sorcerersandcurses.logic.MentorQuests.COUNT];
	public static byte trackedSideQuest = com.sorcerersandcurses.logic.MentorQuests.NONE;
	public static boolean instBuilt;
	public static int instX;
	public static int instY;
	public static int instZ;
	public static boolean cityLocated;
	public static int cityX;
	public static int cityY;
	public static int cityZ;
	public static int sheetVersion;
	public static boolean protocolMismatch;

	public static int energy;
	public static int maxEnergy = 10000;
	public static int momentum;
	public static int state;
	public static int stamina = 10000;
	public static int maxStamina = 10000;
	public static float displayStamina = 10000;

	// ---------- Combo (só para a HUD) ----------
	public static int comboSeq;
	public static int comboLength;
	public static int comboHits;
	/** Último combo fechado e quando (relógio do cliente). */
	public static int comboFired = -1;
	public static long comboFiredTick = -1000;
	public static long comboLastHitTick = -1000;
	/** Energia exibida, interpolada entre pacotes para a barra não pular. */
	public static float displayEnergy;

	// ---------- Técnicas ----------
	public static int knownTechniques = Techniques.FUNDAMENTALS;
	public static final short[] slots = {
			Techniques.PULSE, Techniques.DIVERGENT_FIST, Techniques.NONE, Techniques.NONE,
			Techniques.NONE, Techniques.NONE, Techniques.NONE, Techniques.NONE
	};
	public static byte activeBar;
	public static int techniqueTreeMask = 1;
	public static final int[] masteryXp = new int[Techniques.COUNT];
	/** Fim de cada recarga no relógio do cliente ({@link #clientTick}). */
	public static final long[] cooldownEnd = new long[Techniques.COUNT];
	/** Ticks do cliente desde que o jogo abriu; avança em END_CLIENT_TICK. */
	public static long clientTick;
	/** Fase Final: dificuldade do mundo, se a tela de Origem pode escolher, bônus de XP e tempo de campanha. */
	public static byte difficulty = com.sorcerersandcurses.logic.Difficulty.DEFAULT;
	public static boolean canChooseDifficulty;
	/** Extrapolados a cada tick do cliente fora de pausa (SorcererKeys), refeitos a cada SheetPayload. */
	public static int xpBoostTicks;
	public static long campaignTicks;

	/**
	 * Espelho do SorcererData do servidor, refeito só quando chega Ficha ou Técnicas (nunca por frame).
	 * Permite usar a lógica pura (custos, dano médio, árvore) no cliente com o mesmo resultado do servidor.
	 */
	private static final SorcererData MIRROR = new SorcererData();
	private static boolean mirrorDirty = true;
	/** "!" azul/roxo por papel de NPC (bit = Quests.NPC_*), recalculado só quando a Ficha muda (não a cada quadro). */
	private static int npcSideMarkers;

	private ClientSorcererState() {}

	/** Dados recalculados para a interface. Não alterar. */
	/** O NPC tem side-quest a oferecer ou entregar (cache da última atualização da Ficha). */
	public static boolean npcHasSideMarker(int role) {
		mirror();
		return (npcSideMarkers & (1 << role)) != 0;
	}

	public static SorcererData mirror() {
		if (mirrorDirty) {
			SorcererData d = MIRROR;
			d.level = level;
			d.xp = xp;
			d.unspentPoints = unspentPoints;
			d.trainingPoints = trainingPoints;
			d.yen = yen;
			System.arraycopy(attributes, 0, d.attributes, 0, Attr.COUNT);
			d.race = race;
			d.clan = clan;
			d.sorcererClass = sorcererClass;
			d.specialization = specialization;
			d.grade = grade;
			d.innate = innate;
			d.storyFlags = storyFlags;
			d.classLevel = classLevel;
			System.arraycopy(treeRanks, 0, d.treeRanks, 0, ClassTree.NODES);
			d.bonusSkillPoints = bonusSkillPoints;
			System.arraycopy(skillRanks, 0, d.skillRanks, 0, SkillTree.TOTAL_NODES);
			d.karma = karma;
			d.fame = fame;
			d.activeVows = activeVows;
			System.arraycopy(mentorStage, 0, d.mentorStage, 0, mentorStage.length);
			System.arraycopy(mentorProgress, 0, d.mentorProgress, 0, mentorProgress.length);
			d.trackedSideQuest = trackedSideQuest;
			d.knownTechniques = knownTechniques;
			System.arraycopy(slots, 0, d.slots, 0, Techniques.TOTAL_SLOTS);
			d.activeBar = activeBar;
			d.techniqueTreeMask = techniqueTreeMask;
			System.arraycopy(masteryXp, 0, d.masteryXp, 0, Techniques.COUNT);
			d.reinforcing = false; // valores de referência, sem o reforço
			EnergyLogic.recomputeDerived(d);
			int markers = 0;
			for (int role = 0; role < com.sorcerersandcurses.logic.Quests.NPC_KEYS.length; role++) {
				if (com.sorcerersandcurses.logic.MentorQuests.hasNpcMarker(d, role)) {
					markers |= 1 << role;
				}
			}
			npcSideMarkers = markers;
			mirrorDirty = false;
		}
		return MIRROR;
	}

	public static void applySheet(SheetPayload p) {
		protocolMismatch = p.protocol() != ModNetworking.PROTOCOL_VERSION;
		level = p.level();
		xp = p.xp();
		unspentPoints = p.unspentPoints();
		trainingPoints = p.trainingPoints();
		yen = p.yen();
		purchasedPoints = p.purchasedPoints();
		System.arraycopy(p.attributes(), 0, attributes, 0, Attr.COUNT);
		race = p.race();
		clan = p.clan();
		sorcererClass = p.sorcererClass();
		specialization = p.specialization();
		grade = p.grade();
		innate = p.innate();
		storyFlags = p.storyFlags();
		classLevel = p.classLevel();
		System.arraycopy(p.treeRanks(), 0, treeRanks, 0, ClassTree.NODES);
		karma = p.karma();
		fame = p.fame();
		activeVows = p.activeVows();
		System.arraycopy(p.mentorStage(), 0, mentorStage, 0, mentorStage.length);
		System.arraycopy(p.mentorProgress(), 0, mentorProgress, 0, mentorProgress.length);
		trackedSideQuest = p.trackedSide();
		instBuilt = p.instBuilt();
		instX = p.instX();
		instY = p.instY();
		instZ = p.instZ();
		cityLocated = p.cityLocated();
		cityX = p.cityX();
		cityY = p.cityY();
		cityZ = p.cityZ();
		difficulty = p.difficulty();
		canChooseDifficulty = p.canChooseDifficulty();
		xpBoostTicks = p.xpBoostTicks();
		campaignTicks = p.campaignSeconds() * 20L;
		mirrorDirty = true;
		sheetVersion++;
	}

	public static void applyEnergy(EnergyPayload p) {
		energy = Math.min(p.energy(), Math.max(1, p.maxEnergy()));
		maxEnergy = Math.max(1, p.maxEnergy());
		momentum = p.momentum();
		state = p.state();
		maxStamina = Math.max(1, p.maxStamina());
		stamina = Math.min(p.stamina(), maxStamina);
	}

	public static void applyCombo(ComboPayload p) {
		comboSeq = p.seq() & 0xFF;
		comboLength = p.length();
		comboHits = p.hits();
		comboLastHitTick = clientTick;
		if (p.fired() >= 0) {
			comboFired = p.fired();
			comboFiredTick = clientTick;
		}
	}

	public static void applyTechniques(TechniquePayload p) {
		knownTechniques = p.known();
		System.arraycopy(p.slots(), 0, slots, 0, Math.min(slots.length, p.slots().length));
		activeBar = (byte) (p.activeBar() & 1);
		techniqueTreeMask = p.techniqueTreeMask();
		System.arraycopy(p.masteryXp(), 0, masteryXp, 0, Techniques.COUNT);
		for (int i = 0; i < Techniques.COUNT; i++) {
			cooldownEnd[i] = clientTick + p.cooldownLeft()[i];
		}
		mirrorDirty = true;
	}

	public static short slotAt(int visibleIndex) {
		return (visibleIndex >= 0 && visibleIndex < Techniques.SLOT_COUNT)
				? slots[(activeBar & 1) * Techniques.SLOT_COUNT + visibleIndex] : Techniques.NONE;
	}

	public static boolean knows(int tech) {
		return Techniques.knows(mirror(), tech);
	}

	/** Maestria (a das técnicas inatas é da família). */
	public static int masteryLevel(int tech) {
		return Techniques.masteryLevel(masteryXp[Techniques.masteryRoot(tech)]);
	}

	public static boolean originChosen() {
		return (storyFlags & StoryFlags.ORIGIN_CHOSEN) != 0;
	}

	/** Recarga restante de 0 a 1 (com o tick parcial, para a varredura ficar suave). */
	public static float cooldownFraction(int tech, float partialTick) {
		float left = cooldownEnd[tech] - clientTick - partialTick;
		if (left <= 0f) {
			return 0f;
		}
		int total = Techniques.cooldown(mirror(), tech);
		return total <= 0 ? 0f : Math.min(1f, left / total);
	}

	/** Redução de custo do Controle, com a mesma fórmula do servidor. */
	public static int costReductionBp() {
		return mirror().costReductionBp;
	}

	public static boolean ceUnlocked() {
		return (storyFlags & StoryFlags.CE_UNLOCKED) != 0;
	}

	public static boolean has(int stateBit) {
		return (state & stateBit) != 0;
	}

	public static boolean overloaded() {
		return has(EnergyLogic.STATE_OVERLOADED);
	}

	public static boolean blocking() {
		return has(EnergyLogic.STATE_BLOCKING);
	}

	public static boolean guardBroken() {
		return has(EnergyLogic.STATE_GUARD_BROKEN);
	}

	/** Pontos que o reforço soma a cada um de FOR, RES e AGI agora (0 sem reforço). Mesma fórmula do servidor. */
	public static int reinforceAttrBonus() {
		if (!has(EnergyLogic.STATE_REINFORCING)) {
			return 0;
		}
		// Maldições: reforço a 60% — mesma regra de Origins.reinforceStrength.
		float strength = race == com.sorcerersandcurses.logic.Origins.AWAKENED_CURSE
				? com.sorcerersandcurses.logic.Origins.CURSE_REINFORCE_STRENGTH : 1f;
		return Math.round(Techniques.reinforceAttrBonus(masteryLevel(Techniques.REINFORCE), Progression.effective(attributes[Attr.CTL])) * strength);
	}

	// ---------- Estado visual dos jogadores por perto (aura, bloqueio, punho) ----------
	/** id da entidade → flags de EntityFlagsPayload. Só muda quando chega um pacote. */
	private static final Int2ByteOpenHashMap ENTITY_FLAGS = new Int2ByteOpenHashMap();

	/** id da entidade → instante (ms) em que a guarda subiu ou desceu, para interpolar a pose. */
	private static final Int2LongOpenHashMap GUARD_CHANGE = new Int2LongOpenHashMap();
	/** Entrada e saída da pose de guarda: ~3 ticks. */
	public static final float GUARD_MS = 150f;

	/** id da entidade → aura (família+1 | clã<<8 | faixa de EA<<16), de AuraPayload. */
	private static final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap AURA = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();
	/** id da entidade → instante (ms) em que o reforço ligou, para o pulso de entrada da aura. */
	private static final Int2LongOpenHashMap REINFORCE_START = new Int2LongOpenHashMap();

	public static void applyAura(com.sorcerersandcurses.net.AuraPayload p) {
		AURA.put(p.entityId(), com.sorcerersandcurses.net.AuraPayload.key(p.family(), p.clan(), p.tier()));
	}

	/** Família inata do jogador (-1 = nenhuma ou desconhecida). */
	public static int auraFamily(int entityId) {
		int k = AURA.getOrDefault(entityId, 0);
		return (k & 0xFF) - 1;
	}

	public static int auraClan(int entityId) {
		return (AURA.getOrDefault(entityId, 0) >> 8) & 0xFF;
	}

	/** Faixa de EA 0..4 (4 se ainda não chegou pacote). */
	public static int auraTier(int entityId) {
		int k = AURA.getOrDefault(entityId, -1);
		return k < 0 ? 4 : (k >> 16) & 0xFF;
	}

	public static long reinforceStart(int entityId) {
		return REINFORCE_START.getOrDefault(entityId, Long.MIN_VALUE);
	}

	public static void applyEntityFlags(EntityFlagsPayload p) {
		int old = ENTITY_FLAGS.get(p.entityId());
		if ((p.flags() & ~old & EntityFlagsPayload.REINFORCE) != 0) {
			REINFORCE_START.put(p.entityId(), net.minecraft.Util.getMillis());
		}
		if (((old ^ p.flags()) & EntityFlagsPayload.BLOCK) != 0) {
			GUARD_CHANGE.put(p.entityId(), net.minecraft.Util.getMillis());
		}
		if (p.flags() == 0) {
			ENTITY_FLAGS.remove(p.entityId());
		} else {
			ENTITY_FLAGS.put(p.entityId(), p.flags());
		}
	}

	public static int entityFlags(int entityId) {
		return ENTITY_FLAGS.get(entityId) & 0xFF;
	}

	/** 0 = pose normal, 1 = guarda completa; suavizado na entrada e na saída. */
	public static float guardProgress(int entityId) {
		boolean up = (ENTITY_FLAGS.get(entityId) & EntityFlagsPayload.BLOCK) != 0;
		long changed = GUARD_CHANGE.getOrDefault(entityId, Long.MIN_VALUE);
		if (changed == Long.MIN_VALUE) {
			return up ? 1f : 0f;
		}
		float t = (net.minecraft.Util.getMillis() - changed) / GUARD_MS;
		if (t >= 1f) {
			return up ? 1f : 0f;
		}
		float e = t * t * (3f - 2f * t);
		return up ? e : 1f - e;
	}

	public static boolean hasAnyEntityFlags() {
		return !ENTITY_FLAGS.isEmpty();
	}

	private static final Int2ByteOpenHashMap MOB_GRADES = new Int2ByteOpenHashMap();
	static {
		MOB_GRADES.defaultReturnValue(MobGrades.NONE);
	}

	public static void applyMobGrade(MobGradePayload p) {
		if (p.grade() == MobGrades.NONE) {
			MOB_GRADES.remove(p.entityId());
		} else {
			MOB_GRADES.put(p.entityId(), p.grade());
		}
	}

	public static byte mobGrade(int entityId) {
		return MOB_GRADES.get(entityId);
	}

	public static boolean hasMobGrades() {
		return !MOB_GRADES.isEmpty();
	}

	public static ObjectIterable<Int2ByteMap.Entry> mobGradeEntries() {
		return Int2ByteMaps.fastIterable(MOB_GRADES);
	}

	public static void applySkillTree(SkillTreePayload p) {
		bonusSkillPoints = p.bonusSkillPoints();
		System.arraycopy(p.ranks(), 0, skillRanks, 0, SkillTree.TOTAL_NODES);
		mirrorDirty = true;
		skillVersion++;
		sheetVersion++;
	}

	public static void reset() {
		level = 1;
		xp = 0;
		unspentPoints = 0;
		trainingPoints = 0;
		yen = 0;
		purchasedPoints = 0;
		for (int i = 0; i < Attr.COUNT; i++) {
			attributes[i] = 0;
		}
		race = clan = sorcererClass = specialization = grade = 0;
		innate = -1;
		storyFlags = 0;
		classLevel = 0;
		for (int i = 0; i < ClassTree.NODES; i++) {
			treeRanks[i] = 0;
		}
		bonusSkillPoints = 0;
		for (int i = 0; i < SkillTree.TOTAL_NODES; i++) {
			skillRanks[i] = 0;
		}
		skillVersion++;
		karma = Karma.DEFAULT;
		fame = 0;
		activeVows = 0;
		for (int i = 0; i < mentorStage.length; i++) {
			mentorStage[i] = 0;
			mentorProgress[i] = 0;
		}
		trackedSideQuest = com.sorcerersandcurses.logic.MentorQuests.NONE;
		instBuilt = false;
		instX = instY = instZ = 0;
		cityLocated = false;
		cityX = cityY = cityZ = 0;
		mirrorDirty = true;
		energy = 0;
		maxEnergy = 10000;
		momentum = 0;
		state = 0;
		displayEnergy = 0;
		protocolMismatch = false;
		ENTITY_FLAGS.clear();
		GUARD_CHANGE.clear();
		AURA.clear();
		REINFORCE_START.clear();
		MOB_GRADES.clear();
		stamina = maxStamina = 10000;
		displayStamina = 10000;
		comboSeq = comboLength = comboHits = 0;
		comboFired = -1;
		knownTechniques = Techniques.FUNDAMENTALS;
		slots[0] = Techniques.PULSE;
		slots[1] = Techniques.DIVERGENT_FIST;
		for (int i = 2; i < slots.length; i++) {
			slots[i] = Techniques.NONE;
		}
		activeBar = 0;
		techniqueTreeMask = 1;
		for (int i = 0; i < Techniques.COUNT; i++) {
			masteryXp[i] = 0;
			cooldownEnd[i] = 0;
		}
		sheetVersion++;
	}
}
