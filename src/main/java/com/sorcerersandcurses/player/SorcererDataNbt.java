package com.sorcerersandcurses.player;

import com.mojang.serialization.Codec;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import net.minecraft.nbt.CompoundTag;

/**
 * Conversão do SorcererData para NBT. Só roda ao salvar e carregar o jogador,
 * nunca em tempo de jogo.
 */
public final class SorcererDataNbt {
	/** Versão do formato salvo, para migrações futuras. */
	public static final int FORMAT_VERSION = 21;

	public static final Codec<SorcererData> CODEC = CompoundTag.CODEC.xmap(SorcererDataNbt::read, SorcererDataNbt::write);

	private SorcererDataNbt() {}

	public static CompoundTag write(SorcererData d) {
		CompoundTag t = new CompoundTag();
		t.putInt("format", FORMAT_VERSION);
		t.putInt("level", d.level);
		t.putInt("xp", d.xp);
		t.putInt("unspent", d.unspentPoints);
		t.putInt("tp", d.trainingPoints);
		t.putInt("yen", d.yen);
		t.putInt("purchased", d.purchasedPoints);
		t.putIntArray("attrs", d.attributes);
		t.putByte("race", d.race);
		t.putByte("clan", d.clan);
		t.putByte("class", d.sorcererClass);
		t.putByte("spec", d.specialization);
		t.putByte("grade", d.grade);
		t.putByte("innate", d.innate);
		t.putLong("flags", d.storyFlags);
		t.putInt("energy", d.energy);
		t.putInt("momentum", d.momentum);
		t.putInt("stamina", d.stamina);
		t.putInt("known", d.knownTechniques);
		int[] slotsV2 = new int[Techniques.TOTAL_SLOTS];
		for (int i = 0; i < Techniques.TOTAL_SLOTS; i++) {
			slotsV2[i] = d.slots[i];
		}
		t.putIntArray("slots_v2", slotsV2);
		t.putByte("activeBar", d.activeBar);
		t.putInt("techTreeMask", d.techniqueTreeMask);
		int[] masks = new int[Origins.INNATE_COUNT];
		for (int i = 0; i < Origins.INNATE_COUNT; i++) {
			masks[i] = d.techniqueTreeMasks[i] & 0xFFFF;
		}
		t.putIntArray("techTreeMasks", masks);
		t.putIntArray("mastery", d.masteryXp);
		t.putInt("classLevel", d.classLevel);
		t.putByteArray("tree", d.treeRanks);
		t.putInt("quest", d.quest);
		t.putIntArray("questProg", d.questProgress);
		t.putLong("questsDone", d.questsDone);
		t.putIntArray("questAnchor", new int[] {d.questAnchorX, d.questAnchorY, d.questAnchorZ, d.questAnchorSet ? 1 : 0});
		t.putLong("boardDay", d.boardDay);
		t.putInt("boardNonce", d.boardNonce);
		t.putInt("xpBoost", d.xpBoostTicks);
		t.putLong("campaignTicks", d.campaignTicks);
		byte[] offers = new byte[MissionBoard.OFFERS * 4];
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			offers[i * 4] = d.boardType[i];
			offers[i * 4 + 1] = d.boardGrade[i];
			offers[i * 4 + 2] = d.boardMods[i];
			offers[i * 4 + 3] = d.boardArg[i];
		}
		t.putByteArray("boardOffers", offers);
		t.putByteArray("boardState", d.boardState);
		t.putIntArray("boardProg", new int[] {d.boardActive, d.boardStage, d.boardProgress});
		t.putIntArray("boardAnchor", new int[] {d.boardAnchorX, d.boardAnchorY, d.boardAnchorZ, d.boardAnchorSet ? 1 : 0});
		t.putInt("boardRerolls", d.boardRerolls);
		t.putBoolean("boardBonus", d.boardBonusClaimed);
		t.putInt("karma", d.karma);
		t.putInt("fame", d.fame);
		t.putInt("bonusSkillPts", d.bonusSkillPoints);
		t.putByteArray("skillRanks", d.skillRanks);
		t.putByte("activeVows", d.activeVows);
		t.putByteArray("mentorStage", d.mentorStage);
		t.putIntArray("mentorProg", d.mentorProgress);
		t.putByte("trackedSide", d.trackedSideQuest);
		t.putInt("dialogChoices", d.dialogChoices);
		return t;
	}

	public static SorcererData read(CompoundTag t) {
		SorcererData d = new SorcererData();
		if (!t.contains("format")) {
			return d; // jogador novo ou dado vazio
		}
		d.level = Math.max(1, Math.min(Progression.MAX_LEVEL, t.getInt("level")));
		d.xp = Math.max(0, t.getInt("xp"));
		d.unspentPoints = Math.max(0, t.getInt("unspent"));
		d.trainingPoints = Math.max(0, t.getInt("tp"));
		d.yen = Math.max(0, t.getInt("yen"));
		d.purchasedPoints = Math.max(0, t.getInt("purchased"));
		int[] attrs = t.getIntArray("attrs");
		for (int i = 0; i < Attr.COUNT && i < attrs.length; i++) {
			d.attributes[i] = Math.max(0, attrs[i]);
		}
		d.race = t.getByte("race");
		int format = t.getInt("format");
		d.clan = t.getByte("clan");
		// Formato 5: para a Maldição Desperta, "clan" era uma de 8 origens; no 6 é um de 3 tipos.
		if (format <= 5 && d.race == Origins.AWAKENED_CURSE) {
			d.clan = Origins.migrateCurseOrigin(d.clan);
		}
		if (format < 20 && Origins.canHaveClan(d.race)) {
			d.clan = Origins.migrateLegacyClan(d.clan);
		}
		if (!Origins.validOrigin(d.race, d.clan)) {
			d.clan = Origins.CLAN_NONE;
		}
		d.sorcererClass = t.getByte("class");
		d.specialization = t.getByte("spec");
		d.grade = (byte) Grade.clamp(t.getByte("grade"));
		// Formato 3 (Fase 3): técnica inata. Antes disso não havia: fica sem.
		byte rawInnate = t.contains("innate") ? t.getByte("innate") : Origins.INNATE_NONE;
		if (format < 20) {
			d.innate = Origins.migrateLegacyInnate(rawInnate);
		} else {
			d.innate = rawInnate >= 0 && rawInnate < Origins.INNATE_COUNT ? rawInnate : Origins.INNATE_NONE;
		}
		if (d.race == Origins.VESSEL && !Origins.validVesselOrigin(t.getByte("clan"))) {
			d.clan = d.innate == Origins.SHRINE ? Origins.VESSEL_SUKUNA : Origins.VESSEL_SPECIAL_CURSE;
		}
		d.storyFlags = t.getLong("flags");
		d.energy = Math.max(0, t.getInt("energy"));
		d.momentum = Math.max(0, Math.min(SorcererData.MOMENTUM_MAX, t.getInt("momentum")));
		if (t.contains("stamina")) {
			d.stamina = Math.max(0, t.getInt("stamina"));
		}
		// Formato 1 (Fases 0 e 1) não tinha técnicas: ficam os padrões.
		if (t.contains("known")) {
			d.knownTechniques = t.getInt("known") | Techniques.FUNDAMENTALS;
			if (format >= 20 && t.contains("slots_v2")) {
				int[] slots = t.getIntArray("slots_v2");
				for (int i = 0; i < Techniques.TOTAL_SLOTS && i < slots.length; i++) {
					d.slots[i] = Techniques.valid(slots[i]) ? (short) slots[i] : Techniques.NONE;
				}
				d.activeBar = (byte) (t.getByte("activeBar") & 1);
				d.techniqueTreeMask = t.contains("techTreeMask") ? (t.getInt("techTreeMask") | 1) : 1;
				if (t.contains("techTreeMasks")) {
					int[] masks = t.getIntArray("techTreeMasks");
					for (int i = 0; i < Origins.INNATE_COUNT && i < masks.length; i++) {
						d.techniqueTreeMasks[i] = (short) (masks[i] | 1);
					}
				} else if (Origins.hasInnate(d.innate)) {
					d.techniqueTreeMasks[d.innate] = (short) d.techniqueTreeMask;
				}
				if (Origins.hasInnate(d.innate)) {
					d.techniqueTreeMask = (d.techniqueTreeMasks[d.innate] & 0xFFFF) | 1;
				}
				int[] mastery = t.getIntArray("mastery");
				for (int i = 0; i < Techniques.COUNT && i < mastery.length; i++) {
					d.masteryXp[i] = Math.max(0, mastery[i]);
				}
			} else {
				// Migração de formato < 20: mantém apenas fundamentos nos slots e migra XP da família antiga.
				byte[] oldSlots = t.getByteArray("slots");
				for (int i = 0; i < Techniques.SLOT_COUNT && i < oldSlots.length; i++) {
					d.slots[i] = (oldSlots[i] >= 0 && oldSlots[i] < Techniques.FUNDAMENTAL_COUNT) ? oldSlots[i] : Techniques.NONE;
				}
				for (int i = Techniques.SLOT_COUNT; i < Techniques.TOTAL_SLOTS; i++) {
					d.slots[i] = Techniques.NONE;
				}
				d.activeBar = 0;
				d.techniqueTreeMask = 1;
				int[] oldMastery = t.getIntArray("mastery");
				for (int i = 0; i < Techniques.FUNDAMENTAL_COUNT && i < oldMastery.length; i++) {
					d.masteryXp[i] = Math.max(0, oldMastery[i]);
				}
				if (rawInnate >= 0 && d.innate >= 0) {
					int oldRoot = 4 + rawInnate * 5;
					if (oldRoot < oldMastery.length && oldMastery[oldRoot] > 0) {
						d.masteryXp[Techniques.innateTech(d.innate, 0)] = Math.max(0, oldMastery[oldRoot]);
					}
				}
				if (d.innate >= 0) {
					Techniques.replaceInnateSlots(d, Origins.INNATE_NONE);
				}
			}
		}
		// Formato 4: nível da escolha da classe e árvore. Saves antigos com classe contam do nível mínimo.
		if (t.contains("classLevel")) {
			d.classLevel = Math.max(0, t.getInt("classLevel"));
			byte[] tree = t.getByteArray("tree");
			for (int i = 0; i < ClassTree.NODES && i < tree.length; i++) {
				d.treeRanks[i] = (byte) Math.max(0, Math.min(ClassTree.MAX_RANKS[i], tree[i]));
			}
		}
		if (d.sorcererClass != Origins.CLASS_NONE && d.classLevel <= 0) {
			d.classLevel = Math.min(d.level, Origins.CLASS_MIN_LEVEL);
		}
		// Formato 7 (Fase 4): missões. Antes disso não havia: começa sem nenhuma.
		if (t.contains("quest")) {
			int quest = t.getInt("quest");
			d.quest = Quests.valid(quest) ? quest : Quests.NONE;
			int[] prog = t.getIntArray("questProg");
			for (int i = 0; i < Quests.MAX_OBJECTIVES && i < prog.length; i++) {
				d.questProgress[i] = Math.max(0, prog[i]);
			}
			d.questsDone = t.getLong("questsDone");
			int[] anchor = t.getIntArray("questAnchor");
			if (anchor.length == 4) {
				d.questAnchorX = anchor[0];
				d.questAnchorY = anchor[1];
				d.questAnchorZ = anchor[2];
				d.questAnchorSet = anchor[3] != 0;
			}
		}
		// Formato 21 (Fase Final): bônus do Talismã da Fortuna e tempo de campanha (saves antigos: 0).
		d.xpBoostTicks = Math.max(0, t.getInt("xpBoost"));
		d.campaignTicks = Math.max(0L, t.getLong("campaignTicks"));
		// Formato 8 (Fase 4.5): quadro de missões. Formato anterior fica com boardDay = -1 e sorteia no próximo passo.
		if (t.contains("boardDay")) {
			d.boardDay = t.getLong("boardDay");
			d.boardNonce = t.getInt("boardNonce");
			byte[] offers = t.getByteArray("boardOffers");
			byte[] states = t.getByteArray("boardState");
			int[] bProg = t.getIntArray("boardProg");
			boolean valid = offers.length == MissionBoard.OFFERS * 4 && states.length == MissionBoard.OFFERS && bProg.length == 3;
			if (valid) {
				for (int i = 0; i < MissionBoard.OFFERS; i++) {
					byte type = offers[i * 4];
					byte grade = offers[i * 4 + 1];
					byte mods = offers[i * 4 + 2];
					byte arg = offers[i * 4 + 3];
					byte st = states[i];
					if (!MissionBoard.validType(type) || !MissionBoard.validState(st)) {
						valid = false;
						break;
					}
					d.boardType[i] = type;
					d.boardGrade[i] = (byte) Grade.clamp(grade);
					d.boardMods[i] = (byte) (mods & 0x0F);
					d.boardArg[i] = arg;
					d.boardState[i] = st;
				}
			}
			if (valid) {
				int active = bProg[0];
				if (active != MissionBoard.NONE && (!MissionBoard.validSlot(active) || d.boardState[active] != MissionBoard.ACTIVE)) {
					valid = false;
				} else {
					d.boardActive = active;
					d.boardStage = (byte) Math.max(0, Math.min(1, bProg[1]));
					d.boardProgress = Math.max(0, bProg[2]);
				}
			}
			if (valid) {
				int[] bAnchor = t.getIntArray("boardAnchor");
				if (bAnchor.length == 4) {
					d.boardAnchorX = bAnchor[0];
					d.boardAnchorY = bAnchor[1];
					d.boardAnchorZ = bAnchor[2];
					d.boardAnchorSet = bAnchor[3] != 0;
				}
				d.boardRerolls = Math.max(0, t.getInt("boardRerolls"));
				d.boardBonusClaimed = t.getBoolean("boardBonus");
			} else {
				MissionBoard.reset(d);
			}
		}
		// Formato 9 (Fase 4.5 v1): Karma (padrão 50 Neutro) e Fama/Reconhecimento (padrão 0).
		d.karma = t.contains("karma") ? Karma.clamp(t.getInt("karma")) : Karma.DEFAULT;
		d.fame = Fame.clamp(t.getInt("fame"));
		// Formato 10 (Fase 10): Árvore de Habilidades Completa (44 nós + pontos bônus).
		d.bonusSkillPoints = Math.max(0, t.getInt("bonusSkillPts"));
		byte[] skills = t.getByteArray("skillRanks");
		for (int i = 0; i < SkillTree.TOTAL_NODES && i < skills.length; i++) {
			d.skillRanks[i] = (byte) Math.max(0, Math.min(SkillTree.def(i).maxRank(), skills[i]));
		}
		// Formato 12 (Fase 6.5): bitmask de Votos Vinculantes ativos.
		d.activeVows = (byte) (t.getByte("activeVows") & ((1 << com.sorcerersandcurses.logic.BindingVows.COUNT) - 1));
		// Formato 13 (Fase 6.5 Bloco B): progresso independente das 3 side-quests de Professores NPC.
		byte[] mStage = t.getByteArray("mentorStage");
		int[] mProg = t.getIntArray("mentorProg");
		for (int i = 0; i < com.sorcerersandcurses.logic.MentorQuests.COUNT; i++) {
			if (i < mStage.length) {
				d.mentorStage[i] = (byte) Math.max(0, Math.min(com.sorcerersandcurses.logic.MentorQuests.STAGE_DONE, mStage[i]));
			}
			if (i < mProg.length) {
				d.mentorProgress[i] = Math.max(0, mProg[i]);
			}
		}
		if (t.contains("trackedSide")) {
			byte tr = t.getByte("trackedSide");
			d.trackedSideQuest = com.sorcerersandcurses.logic.MentorQuests.valid(tr) ? tr : com.sorcerersandcurses.logic.MentorQuests.NONE;
		}
		d.dialogChoices = t.getInt("dialogChoices"); // formato 18; saves antigos = nenhuma escolha feita
		d.markAttributesDirty();
		if (format <= 5) {
			Origins.migrateCurse(d);
		}
		return d;
	}
}
