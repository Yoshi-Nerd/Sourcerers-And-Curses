package com.sorcerersandcurses.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Primitivas de desenho do mod, no idioma visual "tinta e talismã": fundo preto tinta, painéis com
 * cantos cortados, traços de pincel irregulares, acentos carmesim e energia amaldiçoada azul/roxa,
 * selos de papel (ofuda) e rachaduras.
 *
 * Tudo é feito com fills: o "ruído" do pincel e as rachaduras vêm de tabelas calculadas uma vez.
 * Nenhuma alocação por quadro.
 */
public final class Ui {
	// ---------- Paleta (ARGB) ----------
	public static final int INK = 0xF20B0B10;
	public static final int CRIMSON = 0xFFC8102E;
	public static final int CRIMSON_DARK = 0xFF5E0816;
	public static final int CURSED_VIOLET = 0xFF5B3FD9;
	public static final int CURSED_BLUE = 0xFF3FA9F5;
	public static final int PAPER = 0xFFE9DEC4;
	public static final int PAPER_SHADE = 0xFFBFA982;
	public static final int SEAL_RED = 0xFFB3122B;

	public static final int BG = INK;
	public static final int BG_SOFT = 0xC8171320;
	public static final int BORDER = 0xFF33202A;
	public static final int BORDER_LIGHT = 0xFF5C2C3A;
	public static final int ACCENT = CURSED_BLUE;
	public static final int TEXT = 0xFFF1ECE4;
	public static final int TEXT_DIM = 0xFF968E9C;
	public static final int GOLD = 0xFFF2C14E;
	public static final int RED = 0xFFFF4B5C;
	public static final int GREEN = 0xFF6BE07A;

	/** Ruído do pincel: 64 valores 0..3, determinístico. */
	private static final byte[] NOISE = new byte[64];
	/** Rachaduras: passos (dx, dy) de 3 rachaduras a partir de um canto. */
	private static final int CRACK_STEPS = 14;
	private static final byte[][] CRACK_DX = new byte[3][CRACK_STEPS];
	private static final byte[][] CRACK_DY = new byte[3][CRACK_STEPS];

	static {
		int s = 0x2F6E2B1;
		for (int i = 0; i < NOISE.length; i++) {
			s = s * 1103515245 + 12345;
			NOISE[i] = (byte) ((s >>> 16) & 3);
		}
		for (int c = 0; c < 3; c++) {
			for (int i = 0; i < CRACK_STEPS; i++) {
				s = s * 1103515245 + 12345;
				int r = (s >>> 16) & 7;
				CRACK_DX[c][i] = (byte) (2 + (r & 3));
				CRACK_DY[c][i] = (byte) ((r >> 2) == 0 ? -1 : c == 2 ? 2 : 1);
			}
		}
	}

	private Ui() {}

	public static int noise(int i) {
		return NOISE[i & 63];
	}

	public static void border(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/**
	 * Retângulo com os cantos superior esquerdo e inferior direito cortados em diagonal.
	 * 2 × cut + 1 fills.
	 */
	public static void cutRect(GuiGraphics g, int x, int y, int w, int h, int cut, int color) {
		cut = Math.min(cut, Math.min(w, h) / 2);
		for (int r = 0; r < cut; r++) {
			g.fill(x + cut - r, y + r, x + w, y + r + 1, color);
			g.fill(x, y + h - 1 - r, x + w - cut + r, y + h - r, color);
		}
		g.fill(x, y + cut, x + w, y + h - cut, color);
	}

	/** Painel de cantos cortados com borda de 1 px. */
	public static void cutFrame(GuiGraphics g, int x, int y, int w, int h, int cut, int bg, int border) {
		cutRect(g, x, y, w, h, cut, border);
		cutRect(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, cut - 1), bg);
	}

	/**
	 * Traço de pincel horizontal: espessura varia com o ruído e afina nas pontas, com fiapos de tinta
	 * soltos. Um fill a cada 3 px.
	 */
	public static void brush(GuiGraphics g, int x, int y, int w, int thick, int color, int seed) {
		int seg = 3;
		for (int i = 0, px = x; px < x + w; i++, px += seg) {
			int edge = Math.min(px - x, x + w - px);
			int t = thick - (edge < 8 ? (8 - edge) / 3 : 0) + (noise(seed + i) == 3 ? 1 : 0) - (noise(seed + i * 7) == 0 ? 1 : 0);
			if (t <= 0) {
				continue;
			}
			int off = noise(seed * 3 + i) == 1 ? 1 : 0;
			g.fill(px, y + off, Math.min(px + seg, x + w), y + off + t, color);
		}
		// Fiapos: respingos finos depois do fim do traço.
		int fade = (color & 0x00FFFFFF) | ((color >>> 25) << 24);
		g.fill(x + w, y + thick / 2, x + w + 4, y + thick / 2 + 1, fade);
		g.fill(x + w + 6, y + thick / 2, x + w + 8, y + thick / 2 + 1, fade);
	}

	/** Rachaduras finas saindo do canto inferior direito (x, y) para a esquerda e para cima. */
	public static void cracks(GuiGraphics g, int x, int y, int color, int length) {
		for (int c = 0; c < 3; c++) {
			int px = x;
			int py = y - c * 3;
			int steps = Math.min(CRACK_STEPS, length - c * 3);
			for (int i = 0; i < steps; i++) {
				int dx = CRACK_DX[c][i];
				int dy = -CRACK_DY[c][i];
				g.fill(px - dx, py, px, py + 1, color);
				if (dy != 0) {
					int y0 = Math.min(py, py + dy);
					g.fill(px - dx, y0, px - dx + 1, y0 + Math.abs(dy) + 1, color);
				}
				px -= dx;
				py += dy;
			}
		}
	}

	/**
	 * Painel padrão: cantos cortados, fundo tinta, filete de pincel no topo na cor de destaque e
	 * rachaduras no canto. Usado em toda tela do mod.
	 */
	public static void panel(GuiGraphics g, int x, int y, int w, int h, int bg, int border, int accent) {
		cutFrame(g, x, y, w, h, Math.min(8, Math.min(w, h) / 6), bg, border);
		if (accent != 0) {
			brush(g, x + 6, y + 1, Math.max(4, w / 3), 2, accent, x + y);
		}
		if (w > 120 && h > 60) {
			cracks(g, x + w - 3, y + h - 4, (border & 0x00FFFFFF) | 0x90000000, 12);
		}
	}

	/** Moldura grande das telas do mod (Ficha, Técnicas, Criação). */
	public static void screenFrame(GuiGraphics g, int x, int y, int w, int h, int headerH) {
		// Sombra deslocada, como tinta escorrida atrás do papel.
		cutRect(g, x + 4, y + 4, w, h, 12, 0x70000000);
		cutFrame(g, x, y, w, h, 12, INK, BORDER_LIGHT);
		// Faixa carmesim do cabeçalho com borda de pincel embaixo.
		g.fillGradient(x + 1, y + 1, x + w - 1, y + headerH, 0x40C8102E, 0x10C8102E);
		brush(g, x + 4, y + headerH - 1, w - 16, 2, CRIMSON, 7);
		brush(g, x + w / 2, y + headerH + 2, w / 2 - 20, 1, 0x806E0A1C, 19);
		// Talismã preso no canto superior direito.
		ofuda(g, x + w - 2, y + 40, 11, 34, SEAL_RED, false);
		cracks(g, x + w - 4, y + h - 5, 0x705C2C3A, 14);
		if (com.sorcerersandcurses.client.ClientConfig.anime()) {
			// Estilo novo: contorno branco de mangá por dentro e respingos de tinta nos cantos (ruído fixo).
			border(g, x + 3, y + 3, w - 6, h - 6, 0x46F4F0E8);
			for (int i = 0; i < 10; i++) {
				int n = noise(i * 5 + 1);
				int sx = (i & 1) == 0 ? x + 6 + i * 2 : x + w - 8 - i * 2;
				int sy = (i & 2) == 0 ? y + h - 6 - n * 2 : y + 2 + n;
				g.fill(sx, sy, sx + 1 + (n & 1), sy + 1 + (n >> 1), 0xC0000000);
			}
			g.fill(x + 10, y + h - 3, x + w / 3, y + h - 2, 0x80C8102E);
		}
	}

	/**
	 * Selo de papel (ofuda): papel claro, faixa e círculo de selo na cor dada, e "caligrafia" em tinta.
	 * @param dim desbotado (técnica indisponível)
	 */
	public static void ofuda(GuiGraphics g, int x, int y, int w, int h, int seal, boolean dim) {
		int paper = dim ? 0xFF8C8270 : PAPER;
		int shade = dim ? 0xFF6E6656 : PAPER_SHADE;
		g.fill(x, y, x + w, y + h, paper);
		g.fill(x, y + h - 2, x + w, y + h, shade);
		g.fill(x + w - 1, y, x + w, y + h, shade);
		// Faixa superior e selo.
		g.fill(x + 1, y + 2, x + w - 1, y + 4, seal);
		int cx = x + w / 2;
		int cy = y + 8;
		g.fill(cx - 2, cy - 1, cx + 2, cy + 2, seal);
		g.fill(cx - 1, cy - 2, cx + 1, cy + 3, seal);
		// Traços verticais de caligrafia.
		int ink = dim ? 0xFF4A4438 : 0xFF241A1A;
		for (int i = 0; y + 12 + i * 4 < y + h - 4; i++) {
			int len = 1 + noise(x + i) % 3;
			int off = noise(y + i * 5) - 1;
			g.fill(cx + off - 1, y + 12 + i * 4, cx + off - 1 + len + 1, y + 13 + i * 4, ink);
		}
	}

	/** Título em escala com um traço de pincel embaixo. */
	public static void brushTitle(GuiGraphics g, Font font, Component title, int x, int y, float scale, int color, int underline) {
		int tw = Math.round(font.width(title) * scale);
		brush(g, x - 3, y + Math.round(8 * scale), tw + 8, 3, underline, tw);
		scaledText(g, font, title, x, y, scale, color, true);
	}

	/** Cabeçalho de seção: traço de pincel curto, título e um filete até o fim da coluna. */
	public static void sectionTitle(GuiGraphics g, Font font, Component title, int x, int y, int w, int color) {
		int tw = font.width(title);
		g.fill(x, y + 1, x + 3, y + 8, CRIMSON);
		g.drawString(font, title, x + 6, y, color, false);
		int lx = x + tw + 10;
		if (lx < x + w) {
			g.fill(lx, y + 4, x + w, y + 5, 0x605C2C3A);
			g.fill(lx, y + 4, lx + Math.min(16, x + w - lx), y + 5, (color & 0x00FFFFFF) | 0xA0000000);
		}
	}

	/** Losango cheio de raio r. */
	public static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
		for (int i = 0; i <= r; i++) {
			int half = r - i;
			g.fill(cx - half, cy - i, cx + half + 1, cy - i + 1, color);
			if (i > 0) {
				g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
			}
		}
	}

	/** Texto em escala (ex.: 0,75) mantendo a posição em coordenadas de GUI. */
	public static void scaledText(GuiGraphics g, Font font, String text, float x, float y, float scale, int color,
			boolean shadow) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1f);
		g.drawString(font, text, 0, 0, color, shadow);
		g.pose().popPose();
	}

	public static void scaledText(GuiGraphics g, Font font, Component text, float x, float y, float scale, int color,
			boolean shadow) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1f);
		g.drawString(font, text, 0, 0, color, shadow);
		g.pose().popPose();
	}

	public static void scaledText(GuiGraphics g, Font font, net.minecraft.util.FormattedCharSequence text, float x, float y,
			float scale, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1f);
		g.drawString(font, text, 0, 0, color, false);
		g.pose().popPose();
	}

	/** Mistura duas cores ARGB (t de 0 a 1). */
	public static int lerpColor(int a, int b, float t) {
		int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
				| ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
	}

	/** Mesma cor com outro alfa (0..255). */
	public static int alpha(int color, int a) {
		return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24);
	}
}
