package com.sorcerersandcurses.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Acesso aos seletores de goals de um mob, para trocar a IA de uma maldição domada. */
@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("goalSelector")
	GoalSelector sorcerers$goalSelector();

	@Accessor("targetSelector")
	GoalSelector sorcerers$targetSelector();
}
