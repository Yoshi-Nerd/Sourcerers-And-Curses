package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.AnimPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fase 6B, Etapa 3: avisa o próprio jogador e quem o vê que uma animação de corpo começou. No máximo uma
 * a cada 5 ticks por jogador (o Domínio passa sempre). O payload é imutável e por evento, nunca por tick.
 */
public final class PlayerAnims {
	public static final long MIN_GAP_TICKS = 5L;

	private PlayerAnims() {}

	/** Vitória (sparring ou chefe): pose + VFX dourado no tick do punho erguido. */
	public static void victory(ServerPlayer p) {
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		d.lastAnimTick = Long.MIN_VALUE / 2;
		play(p, d, com.sorcerersandcurses.logic.AnimTiming.VICTORY, now);
		Vfx.onBody(p, com.sorcerersandcurses.net.VfxPayload.VICTORY, -1,
				com.sorcerersandcurses.logic.AnimTiming.IMPACT[com.sorcerersandcurses.logic.AnimTiming.VICTORY], 1f);
	}

	public static void play(ServerPlayer p, SorcererData d, byte anim, long now) {
		if (anim != AnimPayload.DOMAIN && now - d.lastAnimTick < MIN_GAP_TICKS) {
			return;
		}
		d.lastAnimTick = now;
		AnimPayload payload = new AnimPayload(p.getId(), anim);
		ServerPlayNetworking.send(p, payload);
		for (ServerPlayer watcher : PlayerLookup.tracking(p)) {
			if (watcher != p) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
	}
}
