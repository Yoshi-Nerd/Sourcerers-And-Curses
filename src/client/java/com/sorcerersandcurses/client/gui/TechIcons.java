package com.sorcerersandcurses.client.gui;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Techniques;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Ícones 16×16 das técnicas (gerados por tools/gen_technique_icons.py). Locations criadas uma vez. */
public final class TechIcons {
	private static final ResourceLocation[] ICONS = new ResourceLocation[Techniques.COUNT];
	/** Um passivo por família de técnica inata. */
	private static final ResourceLocation[] PASSIVES = new ResourceLocation[Origins.INNATE_COUNT];

	static {
		for (int i = 0; i < Techniques.COUNT; i++) {
			ICONS[i] = SorcerersMod.id("textures/gui/technique/" + Techniques.KEYS[i] + ".png");
		}
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			PASSIVES[f] = SorcerersMod.id("textures/gui/passive/" + Origins.innateKey(f) + ".png");
		}
	}

	private TechIcons() {}

	/** Desenha o ícone em {@code size}×{@code size}. */
	public static void draw(GuiGraphics g, int tech, int x, int y, int size) {
		if (Techniques.valid(tech)) {
			g.blit(ICONS[tech], x, y, size, size, 0f, 0f, 16, 16, 16, 16);
		}
	}

	/** Ícone do passivo da família {@code innate}. */
	public static void drawPassive(GuiGraphics g, int innate, int x, int y, int size) {
		if (innate >= 0 && innate < PASSIVES.length) {
			g.blit(PASSIVES[innate], x, y, size, size, 0f, 0f, 16, 16, 16, 16);
		}
	}

	/** Versão apagada (bloqueada, sem energia). */
	public static void drawDim(GuiGraphics g, int tech, int x, int y, int size, float bright) {
		g.setColor(bright, bright, bright, 1f);
		draw(g, tech, x, y, size);
		g.setColor(1f, 1f, 1f, 1f);
	}

	/** Versão apagada do ícone passivo (bloqueado na árvore da técnica). */
	public static void drawPassiveDim(GuiGraphics g, int innate, int x, int y, int size, float bright) {
		g.setColor(bright, bright, bright, 1f);
		drawPassive(g, innate, x, y, size);
		g.setColor(1f, 1f, 1f, 1f);
	}
}
