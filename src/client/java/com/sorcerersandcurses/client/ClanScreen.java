package com.sorcerersandcurses.client;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Origins;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Tela dos 4 clãs canônicos (Fase 6B, Etapa 2): emblema, técnica herdada, bônus e lore de cada clã,
 * com o clã do jogador em destaque. Só leitura (o clã é escolhido na criação). Textos quebrados em
 * {@link #init()} e reaproveitados a cada quadro; desenho em coordenadas fixas escaladas para caber.
 */
public final class ClanScreen extends Screen {
	private static final int CLANS = Origins.CLAN_COUNT - 1; // 1..4 (sem "sem clã")
	private static final int CARD_W = 104;
	private static final int CARD_H = 206;
	private static final int GAP = 8;
	private static final int W = CLANS * CARD_W + (CLANS - 1) * GAP + 24;
	private static final int H = CARD_H + 60;
	private static final int EMBLEM = 48;
	private static final float INTRO_MS = 380f;
	/** Cores de destaque por clã (índice = id do clã), as mesmas da tela de criação. */
	static final int[] CLAN_COLORS = {0xFF8C96AC, 0xFFE8C547, 0xFF6CD6FF, 0xFF5A98FF, 0xFFD6324A};
	private static final ResourceLocation[] EMBLEMS = new ResourceLocation[Origins.CLAN_COUNT];
	static {
		for (int c = 1; c < Origins.CLAN_COUNT; c++) {
			EMBLEMS[c] = SorcerersMod.id("textures/gui/clan/" + Origins.CLAN_KEYS[c] + ".png");
		}
	}

	private final Screen parent;
	private final long openedAt = Util.getMillis();
	private final Component[] names = new Component[Origins.CLAN_COUNT];
	private final Component[] innates = new Component[Origins.CLAN_COUNT];
	/** Bônus de atributos iniciais do clã (comparação lado a lado). */
	private final String[] attrs = new String[Origins.CLAN_COUNT];
	@SuppressWarnings("unchecked")
	private final List<FormattedCharSequence>[] bonus = new List[Origins.CLAN_COUNT];
	@SuppressWarnings("unchecked")
	private final List<FormattedCharSequence>[] lore = new List[Origins.CLAN_COUNT];
	@SuppressWarnings("unchecked")
	private final List<Component>[] tips = new List[Origins.CLAN_COUNT];
	private Component yours;
	private Component subtitle;
	private float scale = 1f;
	private FlatButton back;
	private int left;
	private int top;

	public ClanScreen(Screen parent) {
		super(Component.translatable("screen.sorcerers.clans.title"));
		this.parent = parent;
	}

	/** Emblema do clã (null para "sem clã"); usado também por outras telas. */
	public static ResourceLocation emblem(int clan) {
		return clan > 0 && clan < EMBLEMS.length ? EMBLEMS[clan] : null;
	}

	@Override
	protected void init() {
		scale = Math.min(1f, Math.min((width - 12f) / W, (height - 12f) / H));
		left = (width - W) / 2;
		top = (height - H) / 2;
		yours = Component.translatable("screen.sorcerers.clans.yours");
		subtitle = Component.translatable("screen.sorcerers.clans.subtitle");
		int textW = CARD_W - 12;
		for (int c = 1; c < Origins.CLAN_COUNT; c++) {
			String key = "clan.sorcerers." + Origins.CLAN_KEYS[c];
			names[c] = Component.translatable(key);
			StringBuilder b = new StringBuilder();
			for (int a = 0; a < com.sorcerersandcurses.logic.Attr.COUNT; a++) {
				int v = Origins.CLAN_START[c][a];
				if (v > 0) {
					b.append(b.length() > 0 ? " " : "").append(com.sorcerersandcurses.logic.Attr.KEYS[a].toUpperCase()).append('+').append(v);
				}
			}
			attrs[c] = b.toString();
			innates[c] = Component.translatable("innate.sorcerers." + Origins.innateKey(Origins.clanInnate(c)));
			bonus[c] = font.split(Component.translatable(key + ".passive"), Math.round(textW / 0.7f));
			lore[c] = font.split(Component.translatable(key + ".lore"), Math.round(textW / 0.7f));
			List<Component> tip = new ArrayList<>(3);
			tip.add(names[c].copy().withColor(CLAN_COLORS[c]));
			tip.add(Component.translatable(key + ".desc").withColor(Ui.TEXT_DIM));
			tips[c] = tip;
		}
		int bw = 80;
		back = addRenderableWidget(new FlatButton(left + W - bw - 12, top + 8, bw, 16,
				Component.translatable("screen.sorcerers.clans.back"), Ui.CRIMSON, this::onClose));
	}

	@Override
	public void onClose() {
		if (minecraft != null) {
			minecraft.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private float lx(double sx) {
		return (float) ((sx - width / 2.0) / scale + width / 2.0);
	}

	private float ly(double sy) {
		return (float) ((sy - height / 2.0) / scale + height / 2.0);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		return super.mouseClicked(lx(mx), ly(my), button);
	}

	@Override
	public void render(GuiGraphics g, int realX, int realY, float partial) {
		renderBackground(g, realX, realY, partial);
		g.pose().pushPose();
		g.pose().translate(width / 2f, height / 2f, 0);
		g.pose().scale(scale, scale, 1f);
		g.pose().translate(-width / 2f, -height / 2f, 0);
		int mx = (int) lx(realX);
		int my = (int) ly(realY);
		Ui.screenFrame(g, left, top, W, H, 28);
		g.fill(left + 10, top + 9, left + 13, top + 19, Ui.CRIMSON);
		Ui.brushTitle(g, font, title, left + 18, top + 8, 1.25f, Ui.TEXT, Ui.CRIMSON_DARK);
		Ui.scaledText(g, font, subtitle, left + 14, top + 34, 0.75f, Ui.TEXT_DIM, false);
		back.render(g, mx, my, partial);

		long now = Util.getMillis();
		float age = now - openedAt;
		int mine = Origins.canHaveClan(ClientSorcererState.race) ? ClientSorcererState.clan : Origins.CLAN_NONE;
		List<Component> tooltip = null;
		int cy = top + 48;
		for (int i = 0; i < CLANS; i++) {
			int c = i + 1;
			// Entrada escalonada: cada carta sobe e aparece 70 ms depois da anterior.
			float t = Mth.clamp((age - i * 70f) / INTRO_MS, 0f, 1f);
			float ease = 1f - (1f - t) * (1f - t) * (1f - t);
			int a = Math.round(ease * 255f);
			if (a < 8) {
				continue;
			}
			int cx = left + 12 + i * (CARD_W + GAP);
			int y = cy + Math.round((1f - ease) * 18f);
			boolean hover = mx >= cx && mx < cx + CARD_W && my >= y && my < y + CARD_H;
			drawCard(g, c, cx, y, a, hover, c == mine, now);
			if (hover && t >= 1f) {
				tooltip = tips[c];
			}
		}
		g.pose().popPose();
		if (tooltip != null) {
			g.renderComponentTooltip(font, tooltip, realX, realY);
		}
	}

	private void drawCard(GuiGraphics g, int c, int x, int y, int a, boolean hover, boolean mine, long now) {
		int accent = CLAN_COLORS[c];
		int border = mine ? Ui.GOLD : hover ? accent : Ui.alpha(accent, 0x90);
		Ui.cutFrame(g, x, y, CARD_W, CARD_H, 6, Ui.alpha(0x120E18, Math.min(a, 0xE8)), Ui.alpha(border, a));
		// Faixa superior em degradê na cor do clã.
		g.fillGradient(x + 6, y + 1, x + CARD_W - 6, y + 34, Ui.alpha(accent, a * 0x50 / 255), 0x00000000);
		if (mine || hover) {
			float pulse = 0.5f + 0.5f * Mth.sin(now / 260f);
			int glow = Ui.alpha(mine ? Ui.GOLD : accent, Math.round((0x30 + pulse * 0x50) * a / 255f));
			Ui.border(g, x - 2, y - 2, CARD_W + 4, CARD_H + 4, glow);
		}
		// Emblema com halo.
		int ex = x + (CARD_W - EMBLEM) / 2;
		int ey = y + 10;
		g.fill(ex + 6, ey + EMBLEM - 2, ex + EMBLEM - 6, ey + EMBLEM + 1, Ui.alpha(0x000000, a / 3));
		g.setColor(1f, 1f, 1f, a / 255f);
		g.blit(EMBLEMS[c], ex, ey, EMBLEM, EMBLEM, 0f, 0f, 32, 32, 32, 32);
		g.setColor(1f, 1f, 1f, 1f);
		int ty = ey + EMBLEM + 6;
		g.drawCenteredString(font, names[c], x + CARD_W / 2, ty, Ui.alpha(accent, a));
		ty += 11;
		float iw = font.width(innates[c]) * 0.7f;
		Ui.scaledText(g, font, innates[c], x + (CARD_W - iw) / 2f, ty, 0.7f, Ui.alpha(Ui.TEXT, a), false);
		ty += 9;
		float aw = font.width(attrs[c]) * 0.6f;
		Ui.scaledText(g, font, attrs[c], x + (CARD_W - aw) / 2f, ty, 0.6f, Ui.alpha(0xFF8FC8FF, a), false);
		ty += 9;
		if (mine) {
			float yw = font.width(yours) * 0.65f;
			g.fill(x + (CARD_W - Math.round(yw)) / 2 - 3, ty - 1, x + (CARD_W + Math.round(yw)) / 2 + 3, ty + 7, Ui.alpha(Ui.GOLD, a));
			Ui.scaledText(g, font, yours, x + (CARD_W - yw) / 2f, ty, 0.65f, Ui.alpha(0x1A1208, a), false);
		}
		ty += 11;
		g.fill(x + 8, ty, x + CARD_W - 8, ty + 1, Ui.alpha(accent, a / 2));
		ty += 4;
		List<FormattedCharSequence> b = bonus[c];
		for (int l = 0; l < b.size(); l++) {
			Ui.scaledText(g, font, b.get(l), x + 6, ty, 0.7f, Ui.alpha(Ui.GOLD, a));
			ty += 7;
		}
		ty += 4;
		List<FormattedCharSequence> lr = lore[c];
		int bottom = y + CARD_H - 6;
		for (int l = 0; l < lr.size() && ty + 7 <= bottom; l++) {
			Ui.scaledText(g, font, lr.get(l), x + 6, ty, 0.7f, Ui.alpha(Ui.TEXT_DIM, a));
			ty += 7;
		}
	}
}
