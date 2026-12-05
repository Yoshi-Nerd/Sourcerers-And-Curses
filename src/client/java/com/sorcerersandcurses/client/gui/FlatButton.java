package com.sorcerersandcurses.client.gui;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * Botão do mod: placa de tinta com cantos cortados e um corte carmesim à esquerda. No hover a borda
 * acende na cor de destaque e o conteúdo desliza 2 px; selecionado, o fundo ganha a cor e um losango.
 */
public final class FlatButton extends AbstractButton {
	private final Runnable action;
	private int accent;
	private boolean selected;
	/** Animação do hover (0..1), suavizada por tempo real. */
	private float hoverAnim;
	private long lastFrame;

	public FlatButton(int x, int y, int w, int h, Component label, int accent, Runnable action) {
		super(x, y, w, h, label);
		this.accent = accent;
		this.action = action;
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public void setAccent(int accent) {
		this.accent = accent;
	}

	@Override
	public void onPress() {
		action.run();
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		boolean hover = active && isHoveredOrFocused();
		long now = Util.getMillis();
		float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		hoverAnim += ((hover ? 1f : 0f) - hoverAnim) * Math.min(1f, dt * 14f);
		int shift = Math.round(hoverAnim * 2f);
		int cut = Math.min(5, h / 3);

		int bg = !active ? 0x80100C14 : selected ? Ui.lerpColor(0xFF120E16, accent, 0.32f) : Ui.lerpColor(0xFF15111A, 0xFF22182A, hoverAnim);
		int border = !active ? 0xFF2A2230 : selected ? accent : Ui.lerpColor(Ui.BORDER_LIGHT, accent, hoverAnim);
		Ui.cutFrame(g, x, y, w, h, cut, bg, border);
		if (active) {
			// Corte carmesim à esquerda (cresce no hover).
			int barH = h - 2 * cut + Math.round(hoverAnim * (cut - 1) * 2);
			int by = y + (h - barH) / 2;
			g.fill(x + 2, by, x + 4, by + barH, selected ? 0xFFFFFFFF : Ui.CRIMSON);
		}
		if (selected) {
			Ui.diamond(g, x + w - 7, y + h / 2, 2, 0xFFFFFFFF);
			g.fill(x + cut, y + h - 2, x + w - 1, y + h - 1, Ui.alpha(accent, 0xC0));
		} else if (hoverAnim > 0.05f) {
			// Brilho da borda no hover.
			g.fill(x + cut, y + 1, x + w - 1, y + 2, Ui.alpha(accent, Math.round(hoverAnim * 0x90)));
		}
		Font font = Minecraft.getInstance().font;
		int color = !active ? 0xFF5A5262 : selected ? 0xFFFFFFFF : Ui.lerpColor(Ui.TEXT, accent | 0xFF000000, hoverAnim * 0.7f);
		g.drawCenteredString(font, getMessage(), x + w / 2 + shift, y + (h - 8) / 2, color);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
