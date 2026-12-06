package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.item.CursedTools;
import com.sorcerersandcurses.logic.ArsenalShop;
import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Loja do Arsenal Jujutsu (acessada via Maki Zenin): abas de categoria, grade rolável em 2 colunas
 * (roda do mouse + botões ▲/▼ + barra visual) e barra fixa de Reforja de Ferramenta Amaldiçoada.
 * Zero alocação por quadro: textos cacheados por sheetVersion e pool fixo de botões visíveis.
 */
public final class ArsenalScreen extends Screen {
	private static final int W = 468;
	private static final int H = 266;
	private static final int COLS = 2;
	private static final int VISIBLE_ROWS = 5;
	private static final int VISIBLE_SLOTS = COLS * VISIBLE_ROWS;
	private static final int COL_W = 212;
	private static final int COL_GAP = 8;
	private static final int ROW_H = 30;
	private static final int LIST_TOP_OFF = 62;

	private final FlatButton[] catButtons = new FlatButton[ArsenalShop.CAT_COUNT];
	private final FlatButton[] slotButtons = new FlatButton[VISIBLE_SLOTS];
	private final int[] slotItemId = new int[VISIBLE_SLOTS];
	private final int[] filteredIds = new int[ArsenalShop.COUNT];
	private int filteredCount;

	private final Component[] itemNames = new Component[ArsenalShop.COUNT];
	private final Component[] itemDescs = new Component[ArsenalShop.COUNT];
	private final Component[] reqLabels = new Component[ArsenalShop.COUNT];
	private final int[] reqColors = new int[ArsenalShop.COUNT];
	private FlatButton scrollUpBtn;
	private FlatButton scrollDownBtn;
	private FlatButton reforgeBtn;

	private int left;
	private int top;
	private int category = ArsenalShop.CAT_ALL;
	private int scrollRow = 0;
	private int maxScrollRow = 0;
	private int builtVersion = -1;
	private int builtRefine = -2;
	private Component headerInfo = Component.empty();
	private Component reforgeInfo = Component.empty();

	public ArsenalScreen() {
		super(Component.translatable("screen.sorcerers.arsenal.title"));
		for (int i = 0; i < ArsenalShop.COUNT; i++) {
			itemNames[i] = Component.translatable(ArsenalShop.ITEM_KEYS[i]);
			itemDescs[i] = Component.translatable(ArsenalShop.DESC_KEYS[i]);
			reqLabels[i] = Component.empty();
		}
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		// Abas de categoria logo abaixo do cabeçalho.
		int tabX = left + 10;
		int tabY = top + 40;
		int tabW = 78;
		for (int c = 0; c < ArsenalShop.CAT_COUNT; c++) {
			final int cat = c;
			catButtons[c] = addRenderableWidget(new FlatButton(tabX + c * (tabW + 4), tabY, tabW, 16,
					Component.translatable("screen.sorcerers.arsenal.cat." + ArsenalShop.CAT_KEYS[c]),
					Ui.GOLD, () -> selectCategory(cat)));
		}

		// Pool fixo de botões de compra para os 10 slots visíveis (2 colunas × 5 linhas).
		int y0 = top + LIST_TOP_OFF;
		for (int s = 0; s < VISIBLE_SLOTS; s++) {
			final int slot = s;
			int col = s % COLS;
			int row = s / COLS;
			int cx = left + 10 + col * (COL_W + COL_GAP);
			int cy = y0 + row * ROW_H;
			slotButtons[s] = addRenderableWidget(new FlatButton(cx + COL_W - 60, cy + 6, 56, 17,
					Component.empty(), Ui.GOLD, () -> onBuySlot(slot)));
		}

		// Controles de rolagem na lateral direita da lista.
		int sbX = left + W - 22;
		scrollUpBtn = addRenderableWidget(new FlatButton(sbX, y0, 14, 16,
				Component.literal("▲"), Ui.GOLD, () -> scrollBy(-1)));
		scrollDownBtn = addRenderableWidget(new FlatButton(sbX, y0 + VISIBLE_ROWS * ROW_H - 18, 14, 16,
				Component.literal("▼"), Ui.GOLD, () -> scrollBy(1)));

		int footY = top + H - 28;
		reforgeBtn = addRenderableWidget(new FlatButton(left + 10, footY, 178, 18,
				Component.empty(), 0xFF5CE1E6, this::onReforge));
		addRenderableWidget(new FlatButton(left + W - 74, footY, 64, 18,
				Component.translatable("screen.sorcerers.dialog.close"), Ui.CURSED_VIOLET, this::onClose));
		builtVersion = -1;
		builtRefine = -2;
	}

	private void selectCategory(int cat) {
		if (category != cat) {
			category = cat;
			scrollRow = 0;
			builtVersion = -1;
		}
	}

	private void scrollBy(int delta) {
		int next = Math.max(0, Math.min(maxScrollRow, scrollRow + delta));
		if (next != scrollRow) {
			scrollRow = next;
			refreshSlots(ClientSorcererState.mirror());
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (maxScrollRow > 0 && scrollY != 0) {
			scrollBy(scrollY > 0 ? -1 : 1);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void onBuySlot(int slot) {
		int id = slotItemId[slot];
		if (id >= 0 && ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.BUY_ARSENAL, (byte) id, 0));
			if (minecraft != null && minecraft.player != null) {
				minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.1f);
			}
		}
	}

	private void onReforge() {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.REFORGE_TOOL, (byte) 0, 0));
		}
	}

	private int heldRefineState() {
		if (minecraft == null || minecraft.player == null) {
			return -1;
		}
		ItemStack held = minecraft.player.getMainHandItem();
		return CursedTools.toolIndex(held) >= 0 ? CursedTools.refineLevel(held) : -1;
	}

	private void rebuild() {
		builtVersion = ClientSorcererState.sheetVersion;
		int curRefine = heldRefineState();
		builtRefine = curRefine;
		SorcererData d = ClientSorcererState.mirror();
		int rank = Fame.rank(d.fame);
		headerInfo = Component.translatable("screen.sorcerers.arsenal.header_yen",
				d.yen, Component.translatable("fame.sorcerers." + Fame.RANK_KEYS[rank]));

		filteredCount = 0;
		for (int i = 0; i < ArsenalShop.COUNT; i++) {
			if (category == ArsenalShop.CAT_ALL || ArsenalShop.categoryOf(i) == category) {
				filteredIds[filteredCount++] = i;
			}
			int minRank = ArsenalShop.MIN_FAME_RANK[i];
			if (minRank > 0) {
				reqLabels[i] = Component.translatable("screen.sorcerers.arsenal.fame_req",
						Component.translatable("fame.sorcerers." + Fame.RANK_KEYS[minRank]));
				reqColors[i] = rank >= minRank ? 0xFF7BD88F : 0xFFFF8877;
			} else {
				reqLabels[i] = Component.empty();
				reqColors[i] = 0xFF9A93A8;
			}
		}
		int totalRows = (filteredCount + COLS - 1) / COLS;
		maxScrollRow = Math.max(0, totalRows - VISIBLE_ROWS);
		if (scrollRow > maxScrollRow) {
			scrollRow = maxScrollRow;
		}
		for (int c = 0; c < ArsenalShop.CAT_COUNT; c++) {
			if (catButtons[c] != null) {
				catButtons[c].setAccent(c == category ? Ui.GOLD : 0xFF5D5668);
			}
		}
		refreshSlots(d);

		if (reforgeBtn != null) {
			if (curRefine < 0) {
				reforgeBtn.setMessage(Component.translatable("screen.sorcerers.arsenal.reforge_hold"));
				reforgeBtn.active = false;
				reforgeBtn.setAccent(0xFF5D5668);
				reforgeInfo = Component.translatable("screen.sorcerers.arsenal.reforge_tip");
			} else if (curRefine >= CursedTools.MAX_REFINE) {
				reforgeBtn.setMessage(Component.translatable("screen.sorcerers.arsenal.reforge_max"));
				reforgeBtn.active = false;
				reforgeBtn.setAccent(Ui.GOLD);
				reforgeInfo = Component.translatable("screen.sorcerers.arsenal.reforge_tip");
			} else {
				int cost = ArsenalShop.reforgePrice(d, curRefine);
				reforgeBtn.setMessage(Component.translatable("screen.sorcerers.arsenal.reforge_btn", curRefine + 1, cost));
				reforgeBtn.active = d.yen >= cost;
				reforgeBtn.setAccent(d.yen >= cost ? 0xFF5CE1E6 : 0xFF5D5668);
				reforgeInfo = Component.translatable("screen.sorcerers.arsenal.reforge_bonus", curRefine, curRefine + 1);
			}
		}
	}

	private void refreshSlots(SorcererData d) {
		int startIdx = scrollRow * COLS;
		for (int s = 0; s < VISIBLE_SLOTS; s++) {
			int idx = startIdx + s;
			FlatButton b = slotButtons[s];
			if (idx < filteredCount) {
				int id = filteredIds[idx];
				slotItemId[s] = id;
				int reason = ArsenalShop.lockReason(d, id);
				if (b != null) {
					b.visible = true;
					b.setMessage(Component.translatable("screen.sorcerers.arsenal.buy_yen", ArsenalShop.price(d, id)));
					b.active = (reason == ArsenalShop.OK);
					b.setAccent(reason == ArsenalShop.OK ? 0xFF7BE88F : (reason == ArsenalShop.LOCK_FAME ? 0xFF785868 : 0xFF5D5668));
				}
			} else {
				slotItemId[s] = -1;
				if (b != null) {
					b.visible = false;
					b.active = false;
				}
			}
		}
		if (scrollUpBtn != null) {
			scrollUpBtn.visible = maxScrollRow > 0;
			scrollUpBtn.active = scrollRow > 0;
		}
		if (scrollDownBtn != null) {
			scrollDownBtn.visible = maxScrollRow > 0;
			scrollDownBtn.active = scrollRow < maxScrollRow;
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, 0x66000000);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (builtVersion != ClientSorcererState.sheetVersion || builtRefine != heldRefineState()) {
			rebuild();
		}
		renderBackground(g, mouseX, mouseY, partialTick);
		g.fill(left, top, left + W, top + H, 0xF0120E19);
		g.renderOutline(left, top, W, H, Ui.GOLD);
		g.renderOutline(left + 2, top + 2, W - 4, H - 4, 0xFF473A5C);

		g.drawString(font, title, left + 12, top + 10, Ui.GOLD);
		g.drawString(font, headerInfo, left + 12, top + 23, 0xFF7BE88F);
		g.fill(left + 10, top + 36, left + W - 10, top + 37, 0xFF473A5C);

		int y0 = top + LIST_TOP_OFF;
		for (int s = 0; s < VISIBLE_SLOTS; s++) {
			int id = slotItemId[s];
			if (id < 0) {
				continue;
			}
			int col = s % COLS;
			int row = s / COLS;
			int cx = left + 10 + col * (COL_W + COL_GAP);
			int ry = y0 + row * ROW_H;
			g.fill(cx, ry, cx + COL_W, ry + ROW_H - 2, (row & 1) == 0 ? 0x45251D33 : 0x281C1527);
			Ui.scaledText(g, font, itemNames[id], cx + 5, ry + 3, 0.88f, Ui.TEXT, false);
			Ui.scaledText(g, font, itemDescs[id], cx + 5, ry + 15, 0.72f, 0xFFA9A0BA, false);
			if (!reqLabels[id].getString().isEmpty()) {
				Ui.scaledText(g, font, reqLabels[id], cx + COL_W - 60, ry + 1, 0.64f, reqColors[id], false);
			}
		}

		// Barra de rolagem visual entre os botões ▲ e ▼ quando há mais itens.
		if (maxScrollRow > 0) {
			int trackX = left + W - 17;
			int trackTop = y0 + 20;
			int trackBot = y0 + VISIBLE_ROWS * ROW_H - 22;
			int trackH = Math.max(12, trackBot - trackTop);
			g.fill(trackX, trackTop, trackX + 4, trackBot, 0x55473A5C);
			int totalRows = maxScrollRow + VISIBLE_ROWS;
			int thumbH = Math.max(14, trackH * VISIBLE_ROWS / totalRows);
			int thumbY = trackTop + (trackH - thumbH) * scrollRow / maxScrollRow;
			g.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, Ui.GOLD);
		}

		int footY = top + H - 34;
		g.fill(left + 10, footY, left + W - 10, footY + 1, 0xFF473A5C);
		Ui.scaledText(g, font, reforgeInfo, left + 194, top + H - 23, 0.82f, 0xFFC5BCD4, false);

		super.render(g, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
