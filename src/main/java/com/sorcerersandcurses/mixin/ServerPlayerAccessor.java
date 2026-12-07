package com.sorcerersandcurses.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Zera a proteção de nascimento (60 ticks) de jogadores de teste, que não são tickados pela rede. */
@Mixin(ServerPlayer.class)
public interface ServerPlayerAccessor {
	@Accessor("spawnInvulnerableTime")
	void sorcerers$setSpawnInvulnerableTime(int ticks);
}
