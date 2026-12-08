package com.sorcerersandcurses.mixin;

import com.sorcerersandcurses.logic.SpawnBoost;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fase Final, item 13: o teto natural de hostis (MONSTER) sobe ×1,4. */
@Mixin(MobCategory.class)
public abstract class MonsterCapMixin {
	@Inject(method = "getMaxInstancesPerChunk", at = @At("RETURN"), cancellable = true)
	private void sorcerers$raiseMonsterCap(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this == MobCategory.MONSTER) {
			cir.setReturnValue(SpawnBoost.monsterCap(cir.getReturnValueI()));
		}
	}
}
