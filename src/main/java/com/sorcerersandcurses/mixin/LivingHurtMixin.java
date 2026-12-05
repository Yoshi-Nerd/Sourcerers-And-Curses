package com.sorcerersandcurses.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.PlayerTechniques;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Golpe corpo a corpo de um jogador: aplica o crítico do Impacto Ressonante (2,5×) ou o crítico de
 * Percepção (1,5×). O Fabric API do 1.21.1 não tem evento que altere o valor do dano.
 * Custo fora desse caso: um instanceof na fonte do dano.
 */
@Mixin(LivingEntity.class)
public abstract class LivingHurtMixin {
	@ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
	private float sorcerers$meleeMultiplier(float amount, @Local(argsOnly = true) DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() == player
				&& (Object) this != player) {
			SorcererData d = player.getAttached(SorcererAttachments.SORCERER_DATA);
			if (d != null) {
				return PlayerTechniques.modifyMeleeDamage(player, d, (LivingEntity) (Object) this, amount);
			}
		}
		return amount;
	}
}
