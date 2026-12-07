package com.sorcerersandcurses.world;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.world.level.GameRules;

/**
 * Regras de jogo do mod (/gamerule). {@code sorcerersBlockBreaking} (padrão true): falsa desliga toda quebra de blocos
 * das técnicas (túnel do Vazio Roxo, cratera do Vermelho e as próximas), útil em servidores de PvP e mapas prontos.
 */
public final class SorcererGameRules {
	public static GameRules.Key<GameRules.BooleanValue> BLOCK_BREAKING;

	private SorcererGameRules() {}

	public static void init() {
		BLOCK_BREAKING = GameRuleRegistry.register("sorcerersBlockBreaking", GameRules.Category.MISC,
				GameRuleFactory.createBooleanRule(true));
	}

	/** As técnicas podem quebrar blocos neste mundo? */
	public static boolean blockBreaking(net.minecraft.server.level.ServerLevel level) {
		return level.getGameRules().getBoolean(BLOCK_BREAKING);
	}
}
