package com.sorcerersandcurses.world;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Blocos funcionais do mod. */
public final class SorcererBlocks {
	public static final Block MISSION_BOARD = Registry.register(BuiltInRegistries.BLOCK, SorcerersMod.id("mission_board"),
			new MissionBoardBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.WOOD)
					.strength(2.5f, 3600000f)
					.sound(SoundType.WOOD)));

	public static final Block SEALED_SHRINE = Registry.register(BuiltInRegistries.BLOCK, SorcerersMod.id("sealed_shrine"),
			new SealedShrineBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BROWN)
					.strength(2.0f, 12f)
					.sound(SoundType.WOOD)));

	private SorcererBlocks() {}

	public static void init() {
		// Força carregamento da classe e registro dos blocos.
	}
}
