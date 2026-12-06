package com.sorcerersandcurses.mixin;

import com.sorcerersandcurses.world.WorldSites;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Permite que criaturas hostis nasçam naturalmente durante o dia também (ignorando luz do céu),
 * preservando a proteção por luz de blocos (tochas/lanternas) e a zona segura da Escola Jujutsu.
 */
@Mixin(Monster.class)
public abstract class HostileDaySpawnMixin {
	@Inject(method = "isDarkEnoughToSpawn", at = @At("HEAD"), cancellable = true)
	private static void sorcerers$allowDaytimeSpawn(ServerLevelAccessor level, BlockPos pos, RandomSource random,
			CallbackInfoReturnable<Boolean> cir) {
		if (level instanceof ServerLevel sl && WorldSites.isInsideInstitute(sl, pos.getX(), pos.getZ())) {
			cir.setReturnValue(false);
			return;
		}
		int maxBlockLight = level.dimensionType().monsterSpawnBlockLightLimit();
		cir.setReturnValue(level.getBrightness(LightLayer.BLOCK, pos) <= maxBlockLight);
	}
}
