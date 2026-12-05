package com.sorcerersandcurses.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.sorcerersandcurses.player.OriginRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mestre de Ferramentas troca de arma sem recarga: no servidor, trocar o item da mão não zera a barra
 * de ataque. Custo para os outros: um instanceof e a leitura de um byte quando o item muda.
 */
@Mixin(Player.class)
public abstract class PlayerSwapMixin {
	@WrapWithCondition(method = "tick", require = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;resetAttackStrengthTicker()V"))
	private boolean sorcerers$freeSwap(Player self) {
		return !(self instanceof ServerPlayer sp && OriginRules.freeWeaponSwap(sp));
	}
}
