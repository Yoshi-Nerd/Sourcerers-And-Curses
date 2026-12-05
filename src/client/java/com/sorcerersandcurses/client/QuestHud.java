package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Quests;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Objetivo atual da missão no canto superior direito. Textos e larguras em cache, remontados só quando
 * chega um QuestPayload (ClientQuestState.version): nenhum quadro aloca.
 */
public final class QuestHud implements HudRenderCallback {
	private static final int MARGIN = 6;
	private static final int TITLE_COLOR = 0xFFFFC85A;
	private static final int TEXT_COLOR = 0xFFF1ECE4;
	private static final int BG = 0x90000000;

	private int cachedVersion = -1;
	private Component title = Component.empty();
	private Component line = Component.empty();
	private int titleWidth;
	private int lineWidth;
	private final Component hint = Component.translatable("hud.sorcerers.quest_hint");
	private int hintWidth = -1;

	@Override
	public void onHudRender(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()
				|| ClientQuestState.quest == Quests.NONE) {
			return;
		}
		Font font = mc.font;
		if (cachedVersion != ClientQuestState.version) {
			rebuild(font);
		}
		if (hintWidth < 0) {
			hintWidth = font.width(hint);
		}
		int width = Math.max(Math.max(titleWidth, lineWidth), hintWidth);
		int right = g.guiWidth() - MARGIN;
		int left = right - width;
		int y = MARGIN;
		g.fill(left - 4, y - 3, right + 3, y + 31, BG);
		g.drawString(font, title, right - titleWidth, y, TITLE_COLOR);
		g.drawString(font, line, right - lineWidth, y + 11, TEXT_COLOR);
		g.drawString(font, hint, right - hintWidth, y + 22, 0xFF9A93A8);
	}

	private void rebuild(Font font) {
		cachedVersion = ClientQuestState.version;
		int q = ClientQuestState.quest;
		if (q == Quests.NONE) {
			return;
		}
		int o = ClientQuestState.objective();
		title = ClientQuestState.name(q);
		line = ClientQuestState.objectiveText(q, o, ClientQuestState.progress[o]);
		titleWidth = font.width(title);
		lineWidth = font.width(line);
	}
}
