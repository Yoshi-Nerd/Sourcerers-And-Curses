package com.sorcerersandcurses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.net.DamageNumberPayload;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Sensação de impacto só no cliente (Fase 6B, polimento): hitstop, marcador de acerto na mira e o flash do
 * Impacto Ressonante (Kokusen). Disparado quando chega o número de dano de um golpe do próprio jogador
 * ({@link DamageNumbers#add}). Estado em primitivos estáticos; nada é alocado por quadro.
 *
 * <p>Hitstop: por alguns milissegundos o {@code partialTick} da renderização de entidades fica congelado
 * ({@code LevelRendererHitstopMixin}), então tudo "trava" no quadro do golpe. O servidor e o tick do cliente
 * continuam normais, sem dessincronizar o multiplayer.
 */
public final class ClientImpact {
	/** Tipos de tremor, do mais leve ao mais forte (intensidade em graus antes da opção do cliente). */
	public static final int SHAKE_LIGHT = 0;
	public static final int SHAKE_HEAVY = 1;
	public static final int SHAKE_TECHNIQUE = 2;
	public static final int SHAKE_DOMAIN = 3;
	private static final float[] SHAKE_TABLE = {0.35f, 0.9f, 1.3f, 2.4f};
	/** Hitstop (ms) por estilo de dano: normal, crítico, Kokusen, pesado, fraco. */
	private static final long[] HITSTOP_MS = {0L, 60L, 140L, 80L, 0L};
	private static final long MARKER_MS = 220L;
	private static final long KOKUSEN_MS = 420L;
	private static final String KOKUSEN = "黒閃";

	private static long hitstopUntil;
	private static float frozenPartial;
	private static boolean frozen;
	private static long markerStart = -10_000L;
	private static byte markerStyle;
	private static long kokusenStart = -10_000L;

	private ClientImpact() {}

	public static void shake(int kind) {
		ClientFx.shake(SHAKE_TABLE[kind]);
	}

	/** Golpe do jogador local acertou (estilo do número de dano). */
	public static void onHit(byte style) {
		long now = Util.getMillis();
		markerStart = now;
		markerStyle = style;
		long stop = style >= 0 && style < HITSTOP_MS.length ? HITSTOP_MS[style] : 0L;
		if (stop > 0L && ClientConfig.hitstop) {
			hitstopUntil = Math.max(hitstopUntil, now + stop);
		}
		if (style == DamageNumberPayload.IMPACT) {
			kokusenStart = now;
			shake(SHAKE_TECHNIQUE);
		} else if (style == DamageNumberPayload.CRIT || style == DamageNumberPayload.HEAVY) {
			shake(SHAKE_HEAVY);
		}
	}

	/** Hitstop disparado pelo VFX no frame de impacto (golpes de qualquer um por perto). */
	public static void freeze(long ms) {
		if (ms > 0L && ClientConfig.hitstop) {
			hitstopUntil = Math.max(hitstopUntil, Util.getMillis() + ms);
		}
	}

	/** Quadro negativo + kanji do Kokusen (VFX de um Kokusen por perto, mesmo que não seja seu). */
	public static void kokusenFlash() {
		long now = Util.getMillis();
		if (now - kokusenStart > KOKUSEN_MS) {
			kokusenStart = now;
		}
	}

	/** partialTick a usar na renderização de entidades (congelado durante o hitstop). */
	public static float entityPartial(float partial) {
		if (Util.getMillis() < hitstopUntil) {
			if (!frozen) {
				frozen = true;
				frozenPartial = partial;
			}
			return frozenPartial;
		}
		frozen = false;
		return partial;
	}

	/** Marcador de acerto: "X" de tinta na mira; maior e laranja no crítico, dourado no Kokusen. */
	public static void drawMarker(GuiGraphics g, int w, int h) {
		long dt = Util.getMillis() - markerStart;
		if (dt >= MARKER_MS) {
			return;
		}
		float k = 1f - dt / (float) MARKER_MS;
		boolean big = markerStyle == DamageNumberPayload.CRIT || markerStyle == DamageNumberPayload.IMPACT
				|| markerStyle == DamageNumberPayload.HEAVY;
		int color = markerStyle == DamageNumberPayload.IMPACT ? Ui.GOLD
				: markerStyle == DamageNumberPayload.CRIT ? 0xFFFF8A2A
				: markerStyle == DamageNumberPayload.HEAVY ? 0xFFFF2A2A : 0xFFF4F0E8;
		int a = Math.round(k * 255f);
		int c = Ui.alpha(color, a);
		int ink = Ui.alpha(0x070508, a * 3 / 4);
		int cx = w / 2;
		int cy = h / 2;
		int gap = 3;
		int len = (big ? 6 : 4) + Math.round((1f - k) * 2f);
		for (int i = gap; i < gap + len; i++) {
			// Sombra de tinta e traço, nas 4 diagonais.
			g.fill(cx + i, cy + i + 1, cx + i + 2, cy + i + 2, ink);
			g.fill(cx - i - 1, cy + i + 1, cx - i + 1, cy + i + 2, ink);
			g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
			g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, c);
			g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
			g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, c);
		}
	}

	/** Kokusen: quadro de impacto preto e vermelho na tela inteira e o kanji 黒閃 no centro. */
	public static void drawKokusen(GuiGraphics g, Font font, int w, int h) {
		long dt = Util.getMillis() - kokusenStart;
		if (dt >= KOKUSEN_MS) {
			return;
		}
		if (dt < 35L && ClientConfig.screenFlash) {
			// 1º quadro: negativo (tela branca com veios pretos), como no anime.
			g.fill(0, 0, w, h, 0xE8F4F2EE);
			for (int i = 0; i < 9; i++) {
				int y = h * (i * 2 + 1) / 18 + (Ui.noise(i * 5) - 2) * 3;
				g.fill(0, y, w, y + 1 + (Ui.noise(i + 3) & 1), 0xF0050505);
			}
		} else if (dt < 90L && ClientConfig.screenFlash) {
			// Quadros seguintes: tela negra com veios vermelhos (alto contraste de mangá).
			g.fill(0, 0, w, h, 0xC0000000);
			for (int i = 0; i < 9; i++) {
				int y = h * (i * 2 + 1) / 18 + (Ui.noise(i * 7) - 2) * 3;
				g.fill(0, y, w, y + 1 + (Ui.noise(i) & 1), 0xD0C8102E);
			}
		}
		float k = 1f - dt / (float) KOKUSEN_MS;
		float scale = 2.6f + (1f - k) * 0.6f;
		int a = Math.max(8, Math.round(Math.min(1f, k * 1.6f) * 255f));
		float tw = font.width(KOKUSEN) * scale;
		RenderSystem.enableBlend();
		Ui.scaledText(g, font, KOKUSEN, (w - tw) / 2f + 2, h / 2f - 34 + 2, scale, Ui.alpha(0xC8102E, a), false);
		Ui.scaledText(g, font, KOKUSEN, (w - tw) / 2f, h / 2f - 34, scale, Ui.alpha(0x0B0B10, a), false);
	}
}
