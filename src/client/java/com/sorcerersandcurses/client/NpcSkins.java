package com.sorcerersandcurses.client;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.Quests;
import net.minecraft.resources.ResourceLocation;

/** Skins dos NPCs em textures/entity/npc/&lt;chave&gt;.png (chaves de Quests.NPC_KEYS) e flag de braço Slim (AssetCatalog.NPC_SLIM). */
public final class NpcSkins {
	private static final ResourceLocation[] TEXTURES = new ResourceLocation[Quests.NPC_KEYS.length];

	static {
		for (int i = 0; i < TEXTURES.length; i++) {
			TEXTURES[i] = SorcerersMod.id("textures/entity/npc/" + Quests.NPC_KEYS[i] + ".png");
		}
	}

	private NpcSkins() {}

	private static int clamp(int role) {
		return role < 0 ? 0 : Math.min(role, TEXTURES.length - 1);
	}

	public static ResourceLocation texture(int role) {
		return TEXTURES[clamp(role)];
	}

	/** true = a skin deste NPC tem braços de 3px (modelo Slim). */
	public static boolean slim(int role) {
		return AssetCatalog.NPC_SLIM[clamp(role)];
	}
}
