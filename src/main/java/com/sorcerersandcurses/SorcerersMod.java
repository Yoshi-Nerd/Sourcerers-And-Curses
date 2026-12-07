package com.sorcerersandcurses;

import com.sorcerersandcurses.command.SorcererCommands;
import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.net.ModNetworking;
import com.sorcerersandcurses.player.ServerEvents;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.SorcererEntities;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SorcerersMod implements ModInitializer {
	public static final String MOD_ID = "sorcerers";
	public static final Logger LOGGER = LoggerFactory.getLogger("Sorcerers and Curses");

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		SorcererAttachments.init();
		com.sorcerersandcurses.world.SorcererGameRules.init();
		com.sorcerersandcurses.world.SorcererBlocks.init();
		com.sorcerersandcurses.audio.ModSounds.init();
		SorcererEntities.init();
		SorcererItems.init();
		ModNetworking.init();
		ServerEvents.init();
		SorcererCommands.init();
		LOGGER.info("Sorcerers and Curses carregado");
	}
}
