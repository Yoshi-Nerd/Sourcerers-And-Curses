package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MentorQuests;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.BannerPayload;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Banner RPG animado no topo central da tela para marcos de progressão e eventos mundiais.
 * Textos resolvidos uma única vez ao receber {@link BannerPayload}: zero alocação por quadro.
 */
public final class RpgBannerHud implements HudRenderCallback {
	private static final long FADE_IN_MS = 280L;
	private static final long HOLD_MS = 2600L;
	private static final long FADE_OUT_MS = 620L;
	private static final long TOTAL_MS = FADE_IN_MS + HOLD_MS + FADE_OUT_MS;

	private static long shownAt = -TOTAL_MS;
	private static Component title = Component.empty();
	private static Component subtitle = Component.empty();
	private static int accent = 0xFFFFC85A;
	private static int titleW = -1;
	private static int subW = -1;

	public static void show(BannerPayload p) {
		shownAt = Util.getMillis();
		titleW = -1;
		subW = -1;
		switch (p.kind()) {
			case BannerPayload.GRADE_UP -> {
				accent = 0xFFFFC85A;
				title = Component.translatable("banner.sorcerers.grade_up.title");
				subtitle = Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(p.arg1())]);
			}
			case BannerPayload.MASTERY_UP -> {
				accent = 0xFF7AD7F0;
				if (Techniques.isInnate(p.arg1())) {
					title = Component.translatable("banner.sorcerers.tech_level_up.title");
					int fam = Techniques.family(p.arg1());
					subtitle = Component.translatable("banner.sorcerers.tech_level_up.sub",
							Component.translatable("innate.sorcerers." + com.sorcerersandcurses.logic.Origins.innateKey(fam)),
							Math.max(1, p.arg2()));
				} else {
					title = Component.translatable("banner.sorcerers.mastery_up.title");
					String techKey = Techniques.valid(p.arg1()) ? Techniques.KEYS[p.arg1()] : "pulse";
					int lvl = Math.max(1, Math.min(Techniques.ROMAN.length, p.arg2()));
					subtitle = Component.translatable("banner.sorcerers.mastery_up.sub",
							Component.translatable("technique.sorcerers." + techKey), Techniques.ROMAN[lvl - 1]);
				}
			}
			case BannerPayload.FAME_UP -> {
				int r = Math.max(0, Math.min(Fame.RANK_COUNT - 1, p.arg1()));
				accent = Fame.RANK_COLORS[r];
				title = Component.translatable("banner.sorcerers.fame_up.title");
				subtitle = Component.translatable("fame.sorcerers." + Fame.RANK_KEYS[r]);
			}
			case BannerPayload.SIDE_QUEST_DONE -> {
				accent = 0xFF5CE1E6;
				title = Component.translatable("banner.sorcerers.side_done.title");
				String key = MentorQuests.valid(p.arg1()) ? MentorQuests.KEYS[p.arg1()] : "gojo";
				subtitle = Component.translatable("mentor.sorcerers." + key + ".header");
			}
			case BannerPayload.CURTAIN_START -> {
				accent = 0xFFD94A64;
				title = Component.translatable("banner.sorcerers.curtain_start.title");
				subtitle = Component.translatable("banner.sorcerers.curtain_start.sub");
			}
			case BannerPayload.CURTAIN_CLEAR -> {
				accent = 0xFF7BE88F;
				title = Component.translatable("banner.sorcerers.curtain_clear.title");
				subtitle = Component.translatable("banner.sorcerers.curtain_clear.sub", p.arg1());
			}
			case BannerPayload.SHRINE_FOUND -> {
				accent = 0xFFFFD46B;
				title = Component.translatable("banner.sorcerers.shrine.title");
				subtitle = Component.translatable("banner.sorcerers.shrine.sub", p.arg1());
			}
			default -> shownAt = -TOTAL_MS;
		}
	}

	public static void reset() {
		shownAt = -TOTAL_MS;
	}

	@Override
	public void onHudRender(GuiGraphics g, DeltaTracker delta) {
		long elapsed = Util.getMillis() - shownAt;
		if (elapsed < 0 || elapsed >= TOTAL_MS) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) {
			return;
		}
		float alpha;
		if (elapsed < FADE_IN_MS) {
			alpha = elapsed / (float) FADE_IN_MS;
		} else if (elapsed < FADE_IN_MS + HOLD_MS) {
			alpha = 1f;
		} else {
			alpha = 1f - (elapsed - FADE_IN_MS - HOLD_MS) / (float) FADE_OUT_MS;
		}
		int a = Math.max(8, Math.min(255, Math.round(alpha * 255f)));
		Font font = mc.font;
		if (titleW < 0) {
			titleW = font.width(title);
			subW = font.width(subtitle);
		}
		int boxW = Math.max(150, Math.max(titleW, subW) + 28);
		int boxH = 32;
		int cx = g.guiWidth() / 2;
		int x0 = cx - boxW / 2;
		int y0 = 20 - Math.round((1f - Math.min(1f, elapsed / (float) FADE_IN_MS)) * 6f);

		int bg = (Math.round(alpha * 0xCC) << 24) | 0x120E19;
		int border = (a << 24) | (accent & 0x00FFFFFF);
		int textCol = (a << 24) | 0xF3EFE6;
		g.fill(x0, y0, x0 + boxW, y0 + boxH, bg);
		g.fill(x0, y0, x0 + boxW, y0 + 2, border);
		g.fill(x0, y0 + boxH - 1, x0 + boxW, y0 + boxH, border);
		g.drawString(font, title, cx - titleW / 2, y0 + 6, border, true);
		g.drawString(font, subtitle, cx - subW / 2, y0 + 18, textCol, true);
	}
}
