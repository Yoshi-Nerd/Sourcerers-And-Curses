package com.sorcerersandcurses.client;

/**
 * Âncora da mira para o HUD do mod. O vanilla desenha a mira 15×15 em {@code (w - 15) / 2}; o pixel central
 * dela é {@code (w - 15) / 2 + 7}, que difere de {@code w / 2} em 1 pixel de GUI quando a largura (ou altura)
 * escalada é par. Tudo que contorna a mira usa estes valores, e desenhos simétricos ficam centrados no meio
 * desse pixel ({@code crossX + 0.5}).
 *
 * <p>Conferência: w = 960 → vanilla 472 + 7 = 479 (w / 2 = 480, errado); w = 961 → 473 + 7 = 480. Como o vanilla e
 * o mod leem a mesma {@code guiWidth()}, a igualdade vale em qualquer escala de GUI (1–4).
 *
 * <p>Pilha fixa abaixo da mira (deslocamentos a partir de {@code crossY}), para os textos não se sobreporem:
 * anel do Kokusen até +17, texto do Kokusen, aviso de perigo e, por último, o bloco do Lock-on.
 */
public final class HudAnchor {
	public static final int CROSS_SIZE = 15;
	public static final int ROW_KOKUSEN = 19;
	public static final int ROW_DANGER = 27;
	public static final int ROW_LOCK = 36;

	private HudAnchor() {
	}

	/** Coluna do pixel central da mira vanilla. */
	public static int crossX(int guiWidth) {
		return (guiWidth - CROSS_SIZE) / 2 + CROSS_SIZE / 2;
	}

	/** Linha do pixel central da mira vanilla. */
	public static int crossY(int guiHeight) {
		return (guiHeight - CROSS_SIZE) / 2 + CROSS_SIZE / 2;
	}

	/** Centro geométrico (meio do pixel central), para texto centrado com escala fracionária. */
	public static float centerX(int guiWidth) {
		return crossX(guiWidth) + 0.5f;
	}

	public static float centerY(int guiHeight) {
		return crossY(guiHeight) + 0.5f;
	}
}
