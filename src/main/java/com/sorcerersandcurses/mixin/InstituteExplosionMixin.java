package com.sorcerersandcurses.mixin;

import com.sorcerersandcurses.world.WorldSites;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Protege os blocos dentro dos muros do Instituto dos Feiticeiros contra destruição por explosões
 * (Creepers, Ghasts, TNT), mantendo explosões normais fora do perímetro. Zero alocação.
 */
@Mixin(Explosion.class)
public final class InstituteExplosionMixin {
	@Shadow
	@Final
	private Level level;

	@Shadow
	@Final
	private ObjectArrayList<BlockPos> toBlow;

	@Inject(method = "finalizeExplosion(Z)V", at = @At("HEAD"))
	private void sorcerers$protectInstituteBlocks(boolean spawnParticles, CallbackInfo ci) {
		if (!(level instanceof ServerLevel sl) || toBlow.isEmpty()) {
			return;
		}
		for (int i = toBlow.size() - 1; i >= 0; i--) {
			BlockPos pos = toBlow.get(i);
			if (WorldSites.isInsideInstitute(sl, pos.getX(), pos.getZ())) {
				toBlow.remove(i);
			}
		}
	}
}
