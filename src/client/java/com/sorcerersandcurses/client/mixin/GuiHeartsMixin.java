package com.sorcerersandcurses.client.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Esconde os corações e a armadura do vanilla: a vida passa a ser a barra verde do mod
 * no canto superior esquerdo (a armadura aparece como número nela).
 */
@Mixin(Gui.class)
public abstract class GuiHeartsMixin {
	@Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true)
	private void sorcerers$hideHearts(GuiGraphics graphics, Player player, int x, int y, int height,
			int offsetHeartIndex, float maxHealth, int currentHealth, int displayHealth, int absorptionAmount,
			boolean renderHighlight, CallbackInfo ci) {
		ci.cancel();
	}

	/** Maldições não comem: a barra de fome some (o servidor mantém a comida cheia). */
	@Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
	private void sorcerers$hideFood(GuiGraphics graphics, Player player, int y, int x, CallbackInfo ci) {
		if (com.sorcerersandcurses.client.ClientSorcererState.race == com.sorcerersandcurses.logic.Origins.AWAKENED_CURSE
				&& com.sorcerersandcurses.client.ClientSorcererState.originChosen()) {
			ci.cancel();
		}
	}

	// No 1.21.1 a armadura tem método próprio (estático), então o handler também é estático.
	@Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
	private static void sorcerers$hideArmor(GuiGraphics graphics, Player player, int y, int heartRows, int height,
			int x, CallbackInfo ci) {
		ci.cancel();
	}
}
