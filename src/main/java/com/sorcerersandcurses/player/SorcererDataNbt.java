package com.sorcerersandcurses.player;

import com.mojang.serialization.Codec;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import net.minecraft.nbt.CompoundTag;

/**
 * Conversão do SorcererData para NBT. Só roda ao salvar e carregar o jogador,
 * nunca em tempo de jogo.
 */
public final class SorcererDataNbt {
	/** Versão do formato salvo, para migrações futuras. */
	public static final int FORMAT_VERSION = 7;

	public static final Codec<SorcererData> CODEC = CompoundTag.CODEC.xmap(SorcererDataNbt::read, SorcererDataNbt::write);

	private SorcererDataNbt() {}

	public static CompoundTag write(SorcererData d) {
		CompoundTag t = new CompoundTag();
		t.putInt("format", FORMAT_VERSION);
		t.putInt("level", d.level);
		t.putInt("xp", d.xp);
		t.putInt("unspent", d.unspentPoints);
		t.putInt("tp", d.trainingPoints);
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
		t.putByteArray("slots", d.slots);
		t.putIntArray("mastery", d.masteryXp);
		t.putInt("classLevel", d.classLevel);
		t.putByteArray("tree", d.treeRanks);
		t.putInt("quest", d.quest);
		t.putIntArray("questProg", d.questProgress);
		t.putLong("questsDone", d.questsDone);
		t.putIntArray("questAnchor", new int[] {d.questAnchorX, d.questAnchorY, d.questAnchorZ, d.questAnchorSet ? 1 : 0});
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
		if (!Origins.validOrigin(d.race, d.clan)) {
			d.clan = Origins.CLAN_NONE;
		}
		d.sorcererClass = t.getByte("class");
		d.specialization = t.getByte("spec");
		d.grade = (byte) Grade.clamp(t.getByte("grade"));
		// Formato 3 (Fase 3): técnica inata. Antes disso não havia: fica sem.
		byte innate = t.contains("innate") ? t.getByte("innate") : Origins.INNATE_NONE;
		d.innate = innate >= 0 && innate < Origins.INNATE_COUNT ? innate : Origins.INNATE_NONE;
		d.storyFlags = t.getLong("flags");
		d.energy = Math.max(0, t.getInt("energy"));
		d.momentum = Math.max(0, Math.min(SorcererData.MOMENTUM_MAX, t.getInt("momentum")));
		if (t.contains("stamina")) {
			d.stamina = Math.max(0, t.getInt("stamina"));
		}
		// Formato 1 (Fases 0 e 1) não tinha técnicas: ficam os padrões.
		if (t.contains("known")) {
			d.knownTechniques = t.getInt("known") | Techniques.FUNDAMENTALS;
			byte[] slots = t.getByteArray("slots");
			for (int i = 0; i < Techniques.SLOT_COUNT && i < slots.length; i++) {
				d.slots[i] = Techniques.valid(slots[i]) ? slots[i] : Techniques.NONE;
			}
			int[] mastery = t.getIntArray("mastery");
			for (int i = 0; i < Techniques.COUNT && i < mastery.length; i++) {
				d.masteryXp[i] = Math.max(0, mastery[i]);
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
		d.markAttributesDirty();
		if (format <= 5) {
			Origins.migrateCurse(d);
		}
		return d;
	}
}
