package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.RecommendedLevel;
import net.minecraft.network.chat.Component;

/**
 * Rótulo "Nv. rec. N" das missões (Fase Final, item 8): textos em cache por nível (cada um criado uma
 * vez só) e cor verde/amarela/vermelha pelo nível atual do jogador.
 */
public final class RecLevelLabel {
	private static final Component[] CACHE = new Component[Progression.MAX_LEVEL + 1];

	private RecLevelLabel() {}

	public static Component text(int rec) {
		int r = Math.max(1, Math.min(Progression.MAX_LEVEL, rec));
		Component c = CACHE[r];
		if (c == null) {
			c = Component.translatable("screen.sorcerers.rec_level", r);
			CACHE[r] = c;
		}
		return c;
	}

	public static int color(int rec) {
		return RecommendedLevel.color(ClientSorcererState.level, rec);
	}

	public static int story(int quest) {
		return RecommendedLevel.story(ClientSorcererState.difficulty, quest);
	}

	public static int side(int id) {
		return RecommendedLevel.side(ClientSorcererState.difficulty, id);
	}

	public static int board(int grade) {
		return RecommendedLevel.board(ClientSorcererState.difficulty, grade);
	}
}
