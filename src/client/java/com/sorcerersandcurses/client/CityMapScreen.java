package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.CityLayout;
import com.sorcerersandcurses.logic.CityNav;
import com.sorcerersandcurses.logic.SiteLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Mapa da Cidade (sugestão 4, tecla M): ruas, lotes por tipo, pontos de referência e a posição do jogador.
 * Desenhado a partir do CityLayout. Os retângulos em pixels são calculados só em init() (abrir ou redimensionar);
 * render() só faz fill e drawString de Components em cache, sem alocação por quadro.
 */
public final class CityMapScreen extends Screen {
	private static final int H = SiteLayout.CITY_HALF;
	private static final int SPAN = 2 * H + 1;
	private static final int BG = 0xE0101418;
	private static final int BORDER = 0xFF6F6878;
	private static final int GROUND = 0xFF2A2F2A;
	private static final int ASPHALT = 0xFF4A4A50;
	private static final int PLAYER = 0xFFFFFFFF;
	/** Cor por tipo de lote (índice = CityLayout tipo de superfície). */
	private static final int[] LOT_COLORS = {
			0xFF8A7F6A, 0xFF5E8FB8, 0xFF3D4452, 0xFFB8B0A0, 0xFF9C8C78, 0xFFB86F5E, 0xFF5EB878, 0xFF7C8496,
			0xFF55585C, 0xFF4F8F4A, 0xFF6A7FA0, 0xFFE8E8F0, 0xFF3F5FB0, 0xFFB04A4A, 0xFFB070F0, 0xFF3A3A3A,
			0xFFE0B050, 0xFF4CC9FF};
	private static final int[] LANDMARK_COLORS = {0xFFB070F0, 0xFFFF6A6A, 0xFF4CC9FF, 0xFFFFD43B};
	private static final Component TITLE = Component.translatable("screen.sorcerers.city_map");
	private static final Component UNKNOWN = Component.translatable("screen.sorcerers.city_map.unknown");
	private static final Component HINT = Component.translatable("screen.sorcerers.city_map.hint");
	private static final Component YOU = Component.translatable("screen.sorcerers.city_map.you");
	private static final Component[] LEGEND = new Component[CityNav.LANDMARKS];

	static {
		for (int i = 0; i < CityNav.LANDMARKS; i++) {
			LEGEND[i] = Component.translatable("screen.sorcerers.city_map." + CityNav.LANDMARK_KEYS[i]);
		}
	}

	private static final int[] STREET_CENTERS = {0, 64, -64, 123, -123};
	private final int[] lotRects = new int[CityLayout.LOTS.length * 4];
	private final int[] streetRects = new int[STREET_CENTERS.length * 8];
	private final int[] markX = new int[CityLayout.LOTS.length + CityNav.LANDMARKS];
	private final int[] markY = new int[markX.length];
	private final int[] markColor = new int[markX.length];
	private int marks;
	private int left;
	private int top;
	private int size;
	private float scale;

	public CityMapScreen() {
		super(TITLE);
	}

	@Override
	protected void init() {
		size = Math.max(64, Math.min(width - 150, height - 50));
		left = (width - size - 110) / 2;
		top = 28;
		scale = size / (float) SPAN;
		for (int i = 0; i < CityLayout.LOTS.length; i++) {
			CityLayout.Lot l = CityLayout.LOTS[i];
			lotRects[i * 4] = px(l.x0);
			lotRects[i * 4 + 1] = py(l.z0);
			lotRects[i * 4 + 2] = Math.max(px(l.x1 + 1), lotRects[i * 4] + 1);
			lotRects[i * 4 + 3] = Math.max(py(l.z1 + 1), lotRects[i * 4 + 1] + 1);
		}
		for (int i = 0; i < STREET_CENTERS.length; i++) {
			int c = STREET_CENTERS[i];
			int h = c == 0 ? SiteLayout.CITY_ROAD_HALF : CityLayout.STREET_ASPHALT;
			int a0 = px(c - h), a1 = Math.max(px(c + h + 1), a0 + 1);
			int b0 = py(c - h), b1 = Math.max(py(c + h + 1), b0 + 1);
			int o = i * 8;
			streetRects[o] = a0; // rua N-S
			streetRects[o + 1] = top;
			streetRects[o + 2] = a1;
			streetRects[o + 3] = top + size;
			streetRects[o + 4] = left; // rua L-O
			streetRects[o + 5] = b0;
			streetRects[o + 6] = left + size;
			streetRects[o + 7] = b1;
		}
		marks = 0;
		for (int l = 0; l < CityNav.LANDMARKS; l++) {
			if (l == CityNav.SUBWAY) {
				for (CityLayout.Lot lot : CityLayout.LOTS) {
					if (lot.type == CityLayout.SUBWAY_ENTRANCE) {
						addMark(lot.centerX(), lot.centerZ(), LANDMARK_COLORS[l]);
					}
				}
			} else {
				addMark(CityNav.FIXED_TARGETS[l][0], CityNav.FIXED_TARGETS[l][1], LANDMARK_COLORS[l]);
			}
		}
	}

	private void addMark(int dx, int dz, int color) {
		markX[marks] = px(dx);
		markY[marks] = py(dz);
		markColor[marks] = color;
		marks++;
	}

	private int px(int dx) {
		return left + (int) ((dx + H) * scale);
	}

	private int py(int dz) {
		return top + (int) ((dz + H) * scale);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		renderBackground(g, mouseX, mouseY, partialTick);
		g.fill(left - 6, top - 22, left + size + 116, top + size + 18, BG);
		g.renderOutline(left - 6, top - 22, size + 122, size + 40, BORDER);
		g.drawString(font, TITLE, left, top - 16, 0xFFFFC85A, true);
		if (!ClientSorcererState.cityLocated) {
			g.drawCenteredString(font, UNKNOWN, left + size / 2, top + size / 2, 0xFFCFC6D8);
			return;
		}
		g.fill(left, top, left + size, top + size, GROUND);
		for (int i = 0; i < STREET_CENTERS.length; i++) {
			int o = i * 8;
			g.fill(streetRects[o], streetRects[o + 1], streetRects[o + 2], streetRects[o + 3], ASPHALT);
			g.fill(streetRects[o + 4], streetRects[o + 5], streetRects[o + 6], streetRects[o + 7], ASPHALT);
		}
		for (int i = 0; i < CityLayout.LOTS.length; i++) {
			int o = i * 4;
			g.fill(lotRects[o], lotRects[o + 1], lotRects[o + 2], lotRects[o + 3], LOT_COLORS[CityLayout.LOTS[i].type]);
		}
		for (int i = 0; i < marks; i++) {
			g.fill(markX[i] - 3, markY[i] - 3, markX[i] + 3, markY[i] + 3, 0xFF000000);
			g.fill(markX[i] - 2, markY[i] - 2, markX[i] + 2, markY[i] + 2, markColor[i]);
		}
		g.renderOutline(left, top, size, size, BORDER);
		// Jogador (preso à borda quando está fora da Cidade).
		if (minecraft != null && minecraft.player != null) {
			int dx = (int) Math.floor(minecraft.player.getX()) - ClientSorcererState.cityX;
			int dz = (int) Math.floor(minecraft.player.getZ()) - ClientSorcererState.cityZ;
			int x = Math.max(left, Math.min(left + size - 1, px(dx)));
			int y = Math.max(top, Math.min(top + size - 1, py(dz)));
			g.fill(x - 3, y - 3, x + 4, y + 4, 0xFF000000);
			g.fill(x - 2, y - 2, x + 3, y + 3, PLAYER);
		}
		// Legenda à direita.
		int lx = left + size + 10;
		int ly = top + 4;
		for (int l = 0; l < CityNav.LANDMARKS; l++) {
			g.fill(lx, ly + 1, lx + 6, ly + 7, LANDMARK_COLORS[l]);
			g.drawString(font, LEGEND[l], lx + 10, ly, 0xFFE6E0EC, false);
			ly += 14;
		}
		g.fill(lx, ly + 1, lx + 6, ly + 7, PLAYER);
		g.drawString(font, YOU, lx + 10, ly, 0xFFE6E0EC, false);
		g.drawString(font, HINT, left, top + size + 6, 0xFF8A8494, false);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (SorcererKeys.CITY_MAP.matches(keyCode, scanCode)) {
			onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
