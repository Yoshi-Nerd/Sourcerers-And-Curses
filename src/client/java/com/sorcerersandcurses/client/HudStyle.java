package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.Ui;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Peças de desenho compartilhadas do estilo novo da HUD (tinta / anime), usadas pela caixa de missões, pelos
 * banners e pelo banner do Domínio. No estilo atual cada método cai no desenho antigo (fundo liso), para o
 * {@code /schud} alternar tudo junto. Bordas irregulares vêm do ruído fixo de {@link Ui#noise}: nada
 * aleatório nem alocado por quadro.
 */
public final class HudStyle {
	private static final int INK = 0x070508;

	private HudStyle() {}

	/**
	 * Caixa de painel. Novo: tinta preta com a borda esquerda rasgada, filete branco no topo e um corte na
	 * cor de destaque; {@code bg} só empresta o alfa. Atual: retângulo liso de {@code bg}.
	 */
	public static void box(GuiGraphics g, int x0, int y0, int x1, int y1, int bg, int accent) {
		if (!ClientConfig.anime()) {
			g.fill(x0, y0, x1, y1, bg);
			return;
		}
		int a = Math.max(0xB0, bg >>> 24);
		int ink = (a << 24) | INK;
		g.fill(x0 + 3, y0, x1, y1, ink);
		for (int y = y0; y < y1; y++) {
			int cut = Ui.noise(y * 3 + x0) ; // 0..3 px de "pincel" na borda esquerda
			g.fill(x0 + 3 - cut, y, x0 + 3, y + 1, ink);
		}
		g.fill(x0 + 4, y0, x1 - 6, y0 + 1, 0xC0F4F0E8);
		g.fill(x0 + 1, y0 + 2, x0 + 3, y1 - 2, Ui.alpha(accent, 0xFF));
	}

	/**
	 * Faixa de banner centrada (títulos de marcos e do Domínio). Novo: faixa de tinta em paralelogramo com
	 * filetes brancos e um corte diagonal na cor de destaque. Atual: caixa com filetes em cima e embaixo.
	 */
	public static void banner(GuiGraphics g, int x0, int y0, int w, int h, int alpha, int accent) {
		int accentA = Ui.alpha(accent, alpha);
		if (!ClientConfig.anime()) {
			g.fill(x0, y0, x0 + w, y0 + h, (Math.round(alpha * 0xCC / 255f) << 24) | 0x120E19);
			g.fill(x0, y0, x0 + w, y0 + 2, accentA);
			g.fill(x0, y0 + h - 1, x0 + w, y0 + h, accentA);
			return;
		}
		int ink = (Math.round(alpha * 0xE6 / 255f) << 24) | INK;
		int white = Ui.alpha(0xF4F0E8, alpha * 3 / 4);
		// Paralelogramo: cada linha desloca 1 px a cada 2, com pontas de pincel irregulares.
		for (int r = 0; r < h; r++) {
			int o = (h - r) / 2;
			int l = x0 + o - 6 - Ui.noise(r + 5) * 2;
			int rr = x0 + w + o - 6 + Ui.noise(r + 19) * 2;
			g.fill(l, y0 + r, rr, y0 + r + 1, ink);
		}
		g.fill(x0 + h / 2, y0 + 1, x0 + w - 10, y0 + 2, white);
		g.fill(x0 + 4, y0 + h - 2, x0 + w - h / 2, y0 + h - 1, white);
		// Corte diagonal na cor de destaque à esquerda.
		for (int r = 0; r < h; r++) {
			int o = (h - r) / 2;
			g.fill(x0 + o - 2, y0 + r, x0 + o + 2, y0 + r + 1, accentA);
		}
	}
}
