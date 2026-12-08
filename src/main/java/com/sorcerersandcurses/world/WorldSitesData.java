package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.Quests;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Estado persistente por mundo (Overworld) dos locais fixos do mod:
 * coordenadas/construção do Instituto dos Feiticeiros, do bioma da Cidade e UUIDs dos NPCs fixos.
 */
public final class WorldSitesData extends SavedData {
	public static final String DATA_NAME = "sorcerers_world_sites";
	public static final int FORMAT_VERSION = 6;

	public static final Factory<WorldSitesData> FACTORY = new Factory<>(WorldSitesData::new, WorldSitesData::load, null);

	public boolean instituteLocated;
	public boolean instituteBuilt;
	public int instituteX;
	public int instituteY;
	public int instituteZ;
	/** Versão da planta da Escola Jujutsu (1 = original 88×88; 2 = inclui Pista de Corrida a Leste). */
	public int instituteLayoutVersion;

	public boolean cityLocated;
	public boolean cityBuilt;
	public int cityX;
	public int cityY;
	public int cityZ;
	/** Versão da planta usada na Cidade construída (0/1 = cidade antiga 104×104; ver CityLayout.LAYOUT_VERSION). */
	public int cityLayoutVersion;

	/** Dificuldade global (Difficulty.*); formato < 6 fica no padrão (Feiticeiro). */
	public byte difficulty = com.sorcerersandcurses.logic.Difficulty.DEFAULT;
	/** O primeiro personagem do mundo já escolheu: travada (op troca por /sc difficulty). */
	public boolean difficultyChosen;

	public final UUID[] npcUuids = new UUID[Quests.NPC_KEYS.length];
	/** UUIDs dos NPCs do posto avançado na Cidade (índice = papel; só os de SiteLayout.CITY_NPC_ROLES). */
	public final UUID[] cityNpcUuids = new UUID[Quests.NPC_KEYS.length];

	public WorldSitesData() {}

	/** Cópia de todos os campos (os gametests guardam e restauram o estado global com isto). */
	public WorldSitesData copy() {
		WorldSitesData c = new WorldSitesData();
		c.copyFrom(this);
		return c;
	}

	public void copyFrom(WorldSitesData o) {
		instituteLocated = o.instituteLocated;
		instituteBuilt = o.instituteBuilt;
		instituteX = o.instituteX;
		instituteY = o.instituteY;
		instituteZ = o.instituteZ;
		instituteLayoutVersion = o.instituteLayoutVersion;
		cityLocated = o.cityLocated;
		cityBuilt = o.cityBuilt;
		cityX = o.cityX;
		cityY = o.cityY;
		cityZ = o.cityZ;
		cityLayoutVersion = o.cityLayoutVersion;
		difficulty = o.difficulty;
		difficultyChosen = o.difficultyChosen;
		System.arraycopy(o.npcUuids, 0, npcUuids, 0, npcUuids.length);
		System.arraycopy(o.cityNpcUuids, 0, cityNpcUuids, 0, cityNpcUuids.length);
	}

	public UUID npcUuid(int role) {
		return role >= 0 && role < npcUuids.length ? npcUuids[role] : null;
	}

	public void setNpcUuid(int role, UUID uuid) {
		if (role >= 0 && role < npcUuids.length) {
			npcUuids[role] = uuid;
			setDirty();
		}
	}

	public static WorldSitesData get(ServerLevel overworld) {
		return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
	}

	private static String uuidKey(int role) {
		return switch (role) {
			case Quests.NPC_MENTOR -> "mentorUuid";
			case Quests.NPC_PRINCIPAL -> "principalUuid";
			default -> "npcUuid_" + role;
		};
	}

	private static WorldSitesData load(CompoundTag tag, HolderLookup.Provider registries) {
		WorldSitesData d = new WorldSitesData();
		d.instituteLocated = tag.getBoolean("instLoc");
		d.instituteBuilt = tag.getBoolean("instBuilt");
		d.instituteX = tag.getInt("instX");
		d.instituteY = tag.getInt("instY");
		d.instituteZ = tag.getInt("instZ");
		d.instituteLayoutVersion = tag.contains("instLayout") ? tag.getInt("instLayout") : (d.instituteBuilt ? 1 : 0);
		d.cityLocated = tag.getBoolean("cityLoc");
		d.cityBuilt = tag.getBoolean("cityBuilt");
		d.cityX = tag.getInt("cityX");
		d.cityY = tag.getInt("cityY");
		d.cityZ = tag.getInt("cityZ");
		// Formato < 4 não tinha planta versionada: cidade construída = planta 1 (antiga).
		d.cityLayoutVersion = tag.contains("cityLayout") ? tag.getInt("cityLayout") : (d.cityBuilt ? 1 : 0);
		d.difficulty = com.sorcerersandcurses.logic.Difficulty.clamp(
				tag.contains("difficulty") ? tag.getByte("difficulty") : com.sorcerersandcurses.logic.Difficulty.DEFAULT);
		d.difficultyChosen = tag.getBoolean("difficultyChosen");
		for (int r = 0; r < d.npcUuids.length; r++) {
			String k = uuidKey(r);
			if (tag.hasUUID(k)) {
				d.npcUuids[r] = tag.getUUID(k);
			}
			if (tag.hasUUID("cityNpcUuid_" + r)) {
				d.cityNpcUuids[r] = tag.getUUID("cityNpcUuid_" + r);
			}
		}
		return d;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putInt("format", FORMAT_VERSION);
		tag.putBoolean("instLoc", instituteLocated);
		tag.putBoolean("instBuilt", instituteBuilt);
		tag.putInt("instX", instituteX);
		tag.putInt("instY", instituteY);
		tag.putInt("instZ", instituteZ);
		tag.putInt("instLayout", instituteLayoutVersion);
		tag.putBoolean("cityLoc", cityLocated);
		tag.putBoolean("cityBuilt", cityBuilt);
		tag.putInt("cityX", cityX);
		tag.putInt("cityY", cityY);
		tag.putInt("cityZ", cityZ);
		tag.putInt("cityLayout", cityLayoutVersion);
		tag.putByte("difficulty", difficulty);
		tag.putBoolean("difficultyChosen", difficultyChosen);
		for (int r = 0; r < npcUuids.length; r++) {
			if (npcUuids[r] != null) {
				tag.putUUID(uuidKey(r), npcUuids[r]);
			}
			if (cityNpcUuids[r] != null) {
				tag.putUUID("cityNpcUuid_" + r, cityNpcUuids[r]);
			}
		}
		return tag;
	}
}
