package com.sorcerersandcurses.mixin;

import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Maldições não sentem fome: o FoodData delas não roda (sem gasto de exaustão, sem fome, sem a cura
 * natural da barra cheia). A comida fica cheia pelo passo de 5 ticks (OriginRules). Custo para os
 * outros: uma leitura do attachment por tick do jogador.
 */
@Mixin(FoodData.class)
public abstract class CurseFoodMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void sorcerers$curseNoHunger(Player player, CallbackInfo ci) {
		if (player instanceof ServerPlayer sp) {
			SorcererData d = sp.getAttached(SorcererAttachments.SORCERER_DATA);
			if (d != null && Origins.isCurse(d)) {
				ci.cancel();
			}
		}
	}
}
