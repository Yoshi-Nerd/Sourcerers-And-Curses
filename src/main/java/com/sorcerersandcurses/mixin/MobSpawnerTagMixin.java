package com.sorcerersandcurses.mixin;

import com.sorcerersandcurses.player.KillRewards;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Marca mobs criados por Mob Spawner para reduzir XP e zerar ganho de Karma (anti-farm). */
@Mixin(Mob.class)
public abstract class MobSpawnerTagMixin {
	@Inject(method = "finalizeSpawn", at = @At("HEAD"))
	private void sorcerers$tagSpawnerMob(ServerLevelAccessor level, DifficultyInstance difficulty,
			MobSpawnType spawnType, SpawnGroupData spawnData, CallbackInfoReturnable<SpawnGroupData> cir) {
		if (spawnType == MobSpawnType.SPAWNER) {
			((Mob) (Object) this).addTag(KillRewards.SPAWNER_TAG);
		}
	}
}
