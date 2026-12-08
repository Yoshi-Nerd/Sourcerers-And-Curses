package com.sorcerersandcurses.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.PlayerTechniques;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * O Fabric API do 1.21.1 não tem evento para alterar o valor do dano, então um @ModifyVariable
 * pequeno aplica a redução do reforço corporal e do bloqueio antes de armadura e absorção.
 */
@Mixin(Player.class)
public abstract class PlayerDamageMixin {
	@ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
	private float sorcerers$damageReduction(float amount, @Local(argsOnly = true) DamageSource source) {
		if ((Object) this instanceof ServerPlayer player) {
			SorcererData d = player.getAttached(SorcererAttachments.SORCERER_DATA);
			if (d != null) {
				float taken = d.classBonus[com.sorcerersandcurses.logic.ClassTree.DMG_TAKEN]
						+ d.skillBonus[com.sorcerersandcurses.logic.SkillTree.DAMAGE_TAKEN];
				if (taken > 0f) {
					amount *= 1f - Math.min(0.5f, taken); // árvore de classe + árvore Auras
				}
				amount *= com.sorcerersandcurses.player.DifficultyRules.damageTakenMult(source);
				long tick = player.server.getTickCount();
				amount *= com.sorcerersandcurses.player.OriginRules.damageTakenMultiplier(player, d, source, amount, tick);
				amount *= com.sorcerersandcurses.technique.ApexTechniques.simpleDomainDamageMultiplier(player, d, source, tick);
				if (d.uniformPieces >= com.sorcerersandcurses.logic.UniformBonus.PIECES_FULL
						&& source.is(net.minecraft.tags.DamageTypeTags.WITCH_RESISTANT_TO)) {
					amount *= com.sorcerersandcurses.logic.UniformBonus.MAGIC_DAMAGE_MULT;
				}
				if (d.blocking) {
					amount *= PlayerTechniques.blockMultiplier(player, d, source, amount);
				}
			}
		}
		return amount;
	}
}
