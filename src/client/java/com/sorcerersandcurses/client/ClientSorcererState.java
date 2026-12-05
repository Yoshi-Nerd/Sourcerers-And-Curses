package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ComboPayload;
import com.sorcerersandcurses.net.EnergyPayload;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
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
	public static final byte[] slots = {Techniques.PULSE, Techniques.DIVERGENT_FIST, Techniques.NONE, Techniques.NONE};
	public static final int[] masteryXp = new int[Techniques.COUNT];
	/** Fim de cada recarga no relógio do cliente ({@link #clientTick}). */
	public static final long[] cooldownEnd = new long[Techniques.COUNT];
	/** Ticks do cliente desde que o jogo abriu; avança em END_CLIENT_TICK. */
	public static long clientTick;

	/**
	 * Espelho do SorcererData do servidor, refeito só quando chega Ficha ou Técnicas (nunca por frame).
	 * Permite usar a lógica pura (custos, dano médio, árvore) no cliente com o mesmo resultado do servidor.
	 */
	private static final SorcererData MIRROR = new SorcererData();
	private static boolean mirrorDirty = true;

	private ClientSorcererState() {}

	/** Dados recalculados para a interface. Não alterar. */
	public static SorcererData mirror() {
		if (mirrorDirty) {
			SorcererData d = MIRROR;
			d.level = level;
			d.xp = xp;
			d.unspentPoints = unspentPoints;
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
			d.knownTechniques = knownTechniques;
			System.arraycopy(masteryXp, 0, d.masteryXp, 0, Techniques.COUNT);
			d.reinforcing = false; // valores de referência, sem o reforço
			EnergyLogic.recomputeDerived(d);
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
		System.arraycopy(p.slots(), 0, slots, 0, Techniques.SLOT_COUNT);
		System.arraycopy(p.masteryXp(), 0, masteryXp, 0, Techniques.COUNT);
		for (int i = 0; i < Techniques.COUNT; i++) {
			cooldownEnd[i] = clientTick + p.cooldownLeft()[i];
		}
		mirrorDirty = true;
	}

	public static boolean knows(int tech) {
		if (Techniques.isInnate(tech)) {
			return Techniques.innateUnlocked(innate, grade, masteryXp[Techniques.masteryRoot(tech)], tech);
		}
		return Techniques.valid(tech) && (knownTechniques & Techniques.bit(tech)) != 0;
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
		// Maldições: reforço a 60% (a da Humanidade, inteiro) — mesma regra de Origins.reinforceStrength.
		float strength = race == com.sorcerersandcurses.logic.Origins.AWAKENED_CURSE && innate != com.sorcerersandcurses.logic.Origins.MUTABLE_FORM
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

	public static void applyEntityFlags(EntityFlagsPayload p) {
		int old = ENTITY_FLAGS.get(p.entityId());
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
		return ENTITY_FLAGS.get(entityId);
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

	public static void reset() {
		level = 1;
		xp = 0;
		unspentPoints = 0;
		trainingPoints = 0;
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
		mirrorDirty = true;
		energy = 0;
		maxEnergy = 10000;
		momentum = 0;
		state = 0;
		displayEnergy = 0;
		protocolMismatch = false;
		ENTITY_FLAGS.clear();
		GUARD_CHANGE.clear();
		stamina = maxStamina = 10000;
		displayStamina = 10000;
		comboSeq = comboLength = comboHits = 0;
		comboFired = -1;
		knownTechniques = Techniques.FUNDAMENTALS;
		slots[0] = Techniques.PULSE;
		slots[1] = Techniques.DIVERGENT_FIST;
		slots[2] = Techniques.NONE;
		slots[3] = Techniques.NONE;
		for (int i = 0; i < Techniques.COUNT; i++) {
			masteryXp[i] = 0;
			cooldownEnd[i] = 0;
		}
		sheetVersion++;
	}
}
