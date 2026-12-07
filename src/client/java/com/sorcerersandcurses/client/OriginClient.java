package com.sorcerersandcurses.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Origins;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import org.lwjgl.glfw.GLFW;

/**
 * Cliente da Fase 3: tecla J (Técnicas e Classe), abertura automática da criação de personagem na
 * primeira entrada e a audição do Narukami (contorno nas maldições a 32 blocos enquanto concentra).
 */
public final class OriginClient {
	public static final KeyMapping PATH = new KeyMapping("key.sorcerers.path", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_J, "key.categories.sorcerers");

	/** A criação já foi oferecida nesta conexão (fechar com Esc não reabre sozinho; J ou a Ficha reabrem). */
	private static boolean prompted;
	private static int sheetVersionAtJoin = -1;
	private static final double HEARING_SQ = Origins.GOJO_SIX_EYES_RANGE * Origins.GOJO_SIX_EYES_RANGE;

	private OriginClient() {}

	/** Origem escolhida no tick anterior (para perceber o renascimento). */
	private static boolean wasChosen;

	public static void init() {
		KeyBindingHelper.registerKeyBinding(PATH);
		ClientTickEvents.END_CLIENT_TICK.register(OriginClient::onTick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			prompted = false;
			wasChosen = false;
			sheetVersionAtJoin = ClientSorcererState.sheetVersion;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> prompted = false);
	}

	private static void onTick(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		while (PATH.consumeClick()) {
			if (mc.screen == null) {
				mc.setScreen(SorcererTabs.create(SorcererTabs.TAB_TECHNIQUES, true));
			}
		}
		// Selo do Renascimento: a origem foi desfeita, volta para a criação.
		boolean chosen = ClientSorcererState.originChosen();
		if (wasChosen && !chosen && !ClientSorcererState.protocolMismatch) {
			prompted = true;
			mc.setScreen(new OriginScreen());
		}
		wasChosen = chosen;
		// Primeira entrada: a ficha chegou e a origem ainda não foi escolhida.
		if (!prompted && mc.screen == null && ClientSorcererState.sheetVersion != sheetVersionAtJoin
				&& !ClientSorcererState.protocolMismatch && !ClientSorcererState.originChosen()) {
			prompted = true;
			mc.setScreen(new OriginScreen());
		}
	}

	/**
	 * Seis Olhos do clã Gojo concentrando (segurando G): maldições a até 32 blocos ganham contorno, só para ele.
	 * Chamado pelo vanilla por entidade ao desenhar; fora desse caso custa a leitura de um byte.
	 */
	public static boolean hears(Entity entity) {
		if (ClientSorcererState.clan != Origins.GOJO || !ClientSorcererState.has(EnergyLogic.STATE_CONCENTRATING)
				|| !(entity instanceof Enemy)) {
			return false;
		}
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && entity.distanceToSqr(player) <= HEARING_SQ;
	}
}
