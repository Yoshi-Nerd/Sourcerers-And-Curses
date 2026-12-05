package com.sorcerersandcurses.client.gui;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * Aba vertical na lateral esquerda das telas do mod, em forma de talismã: a aba ativa é papel claro
 * colado na moldura; as outras são tinta escura com o selo apagado. O texto corre de baixo para cima.
 */
public final class TabButton extends AbstractButton {
	private final Runnable action;
	private final int seal;
	private boolean selected;

	public TabButton(int x, int y, int w, int h, Component label, int seal, Runnable action) {
		super(x, y, w, h, label);
		this.seal = seal;
		this.action = action;
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	@Override
	public void onPress() {
		action.run();
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int w = getWidth();
		int h = getHeight();
		boolean hover = active && isHoveredOrFocused();
		// A aba ativa encosta na moldura; as outras ficam recuadas e avançam no hover.
		int x = getX() + (selected ? 3 : hover ? 1 : 4);
		int y = getY();
		int ww = w - (selected ? 3 : hover ? 1 : 4);
		if (selected) {
			g.fill(x + 2, y + 2, x + ww + 2, y + h + 2, 0x60000000);
			g.fill(x, y, x + ww, y + h, Ui.PAPER);
			g.fill(x, y + h - 2, x + ww, y + h, Ui.PAPER_SHADE);
			g.fill(x, y, x + 2, y + h, seal);
			g.fill(x + ww - 4, y + 4, x + ww - 2, y + 9, Ui.SEAL_RED);
		} else {
			g.fill(x, y, x + ww, y + h, hover ? 0xF0201822 : 0xE015111A);
			Ui.border(g, x, y, ww, h, hover ? seal : Ui.BORDER_LIGHT);
			g.fill(x + 1, y + 1, x + 3, y + h - 1, Ui.alpha(seal, hover ? 0xFF : 0x70));
		}
		Font font = Minecraft.getInstance().font;
		Component label = getMessage();
		int tw = font.width(label);
		int color = !active ? 0xFF5A5262 : selected ? 0xFF1A1014 : hover ? 0xFFFFFFFF : Ui.TEXT_DIM;
		g.pose().pushPose();
		g.pose().translate(x + ww / 2f - 4f + 1, y + h / 2f + tw / 2f, 0f);
		g.pose().mulPose(Axis.ZP.rotationDegrees(-90f));
		g.drawString(font, label, 0, 0, color, false);
		g.pose().popPose();
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
