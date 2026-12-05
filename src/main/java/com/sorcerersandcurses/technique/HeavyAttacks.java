package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.minecraft.server.level.ServerPlayer;

/**
 * Ataques fortes em preparação. Fila de tamanho fixo alocada uma vez; o tick custa um teste quando
 * está vazia. Cada jogador tem no máximo um ataque forte pendente.
 */
public final class HeavyAttacks {
	private static final int CAPACITY = 64;
	private static final ServerPlayer[] PLAYERS = new ServerPlayer[CAPACITY];
	private static int count;

	private HeavyAttacks() {}

	/** @return false se a fila estiver cheia (o ataque é recusado) */
	public static boolean add(ServerPlayer player) {
		if (count == CAPACITY) {
			return false;
		}
		PLAYERS[count++] = player;
		return true;
	}

	public static void tick(long now) {
		for (int i = 0; i < count; i++) {
			ServerPlayer p = PLAYERS[i];
			SorcererData d = p.isRemoved() ? null : p.getAttached(SorcererAttachments.SORCERER_DATA);
			if (d == null || !d.heavyCharging()) {
				removeAt(i--);
				continue;
			}
			if (d.heavyDueTick > now) {
				continue;
			}
			removeAt(i--);
			PlayerTechniques.resolveHeavy(p, d, now);
		}
	}

	private static void removeAt(int i) {
		int last = --count;
		PLAYERS[i] = PLAYERS[last];
		PLAYERS[last] = null;
	}

	public static void clear() {
		for (int i = 0; i < count; i++) {
			PLAYERS[i] = null;
		}
		count = 0;
	}
}
