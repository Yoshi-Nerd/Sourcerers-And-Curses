package com.sorcerersandcurses.mixin;

import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Maldições são imunes a veneno e wither: o efeito é recusado antes de entrar (addEffect consulta
 * canBeAffected). Só roda quando algum efeito é aplicado; para quem não é jogador, um instanceof.
 */
@Mixin(LivingEntity.class)
public abstract class CurseEffectMixin {
	@Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
	private void sorcerers$curseImmunity(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer sp) {
			SorcererData d = sp.getAttached(SorcererAttachments.SORCERER_DATA);
			if (d != null && OriginRules.curseImmune(d, effect.getEffect())) {
				cir.setReturnValue(false);
			}
		}
	}
}
