package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.quest.BoardEvents;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Sub-aba "Mission Board" dentro da aba Missões da ficha: 3 cartões diários lado a lado,
 * timer de renovação ao amanhecer, reinício via diamantes, ações (Aceitar/Desistir/Trocar)
 * e bônus diário. Todos os textos são montados só em rebuild() ou quando o segundo muda.
 */
public final class MissionBoardScreen extends SorcererTabs {
	private static final int PAD = 10;
	private static final int GAP = 8;
	private static final int CARD_W = (W - PAD * 2 - GAP * 2) / MissionBoard.OFFERS; // 141
	private static final int CARD_H = 184;
	private static final float REWARD_SCALE = 0.82f;
	private static final int REWARD_COL_W = (CARD_W - 16) / 2;
	/** XP, TP, ienes, Fama. */
	private static final int[] REWARD_COLORS = {0xFF9FE3FF, 0xFFB8F5A0, 0xFFFFD65A, 0xFFE0B0FF};
	private static final int DONE_COLOR = 0xFF7BD88F;
	private static final int ACTIVE_COLOR = 0xFFFFC85A;
	private static final int MUTED_COLOR = 0xFF7E768A;
	private static final int DIAMOND_COLOR = 0xFF4EE2EC;
	private static final int[] GRADE_COLORS = {
			0xFFB8B2C4, // Grau 4
			0xFF7AD7F0, // Grau 3
			0xFF7BD88F, // Grau 2
			0xFFFFC85A, // Grau 1
			0xFFE07BF0, // Semi-Especial
			0xFFFF5A5A  // Especial
	};

	private final FlatButton[] primaryBtn = new FlatButton[MissionBoard.OFFERS];
	private final FlatButton[] rerollBtn = new FlatButton[MissionBoard.OFFERS];
	private FlatButton resetDiamondBtn;
	private final Component[] gradeLabels = new Component[MissionBoard.OFFERS];
	private final Component[] recLabels = new Component[MissionBoard.OFFERS];
	private final int[] recLevels = new int[MissionBoard.OFFERS];
	private final int[] gradeWidths = new int[MissionBoard.OFFERS];
	private final Component[] typeLabels = new Component[MissionBoard.OFFERS];
	/** Recompensas em grade 2×2 por card (XP | TP / ¥ | Fama), com a escala já ajustada à coluna. */
	private final Component[] rewardParts = new Component[MissionBoard.OFFERS * ClientBoardState.REWARD_PARTS];
	private final float[] rewardScales = new float[MissionBoard.OFFERS * ClientBoardState.REWARD_PARTS];
	private final Component[] statusLabels = new Component[MissionBoard.OFFERS];
	private final int[] statusColors = new int[MissionBoard.OFFERS];
	private final boolean[] belowGrade = new boolean[MissionBoard.OFFERS];
	@SuppressWarnings("unchecked")
	private final List<FormattedCharSequence>[] objLines = new List[MissionBoard.OFFERS];
	@SuppressWarnings("unchecked")
	private final List<Component>[] modLines = new List[MissionBoard.OFFERS];
	private Component dailyFooter = Component.empty();
	private Component tpFooter = Component.empty();
	private Component timerLabel = Component.empty();
	private int cachedTimerSec = -1;
	private final List<Component> diamondTip = List.of(
			Component.translatable("screen.sorcerers.board.reset_diamonds_tip_title").withColor(DIAMOND_COLOR),
			Component.translatable("screen.sorcerers.board.reset_diamonds_tip", MissionBoard.DIAMOND_RESET_COST).withColor(0xFFB0B8C8));
	private final Component belowLabel = Component.translatable("screen.sorcerers.board.below");
	private final Component loadingLabel = Component.translatable("screen.sorcerers.board.loading");

	private int builtBoardVersion = -1;
	private int builtSheetVersion = -1;

	public MissionBoardScreen(boolean animate) {
		super(Component.translatable("screen.sorcerers.board"), TAB_QUESTS, animate);
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			objLines[i] = new ArrayList<>();
			modLines[i] = new ArrayList<>();
			gradeLabels[i] = Component.empty();
			typeLabels[i] = Component.empty();
			for (int k = 0; k < ClientBoardState.REWARD_PARTS; k++) {
				rewardParts[i * ClientBoardState.REWARD_PARTS + k] = Component.empty();
				rewardScales[i * ClientBoardState.REWARD_PARTS + k] = REWARD_SCALE;
			}
			statusLabels[i] = Component.empty();
		}
	}

	@Override
	protected void initContent() {
		addQuestSubTabs(1);
		int cy = cardY();
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			final int slot = i;
			int cx = cardX(i);
			primaryBtn[i] = addRenderableWidget(new FlatButton(cx + 8, cy + CARD_H - 42, CARD_W - 16, 17,
					Component.translatable("screen.sorcerers.board.accept"), Ui.GOLD, () -> onPrimary(slot)));
			rerollBtn[i] = addRenderableWidget(new FlatButton(cx + 8, cy + CARD_H - 22, CARD_W - 16, 17,
					Component.translatable("screen.sorcerers.board.reroll_free"), Ui.CURSED_BLUE, () -> onReroll(slot)));
		}
		int footY = cy + CARD_H + 8;
		resetDiamondBtn = addRenderableWidget(new FlatButton(left + W - PAD - 126, footY + 7, 126, 19,
				Component.translatable("screen.sorcerers.board.reset_diamonds", MissionBoard.DIAMOND_RESET_COST),
				DIAMOND_COLOR, this::onDiamondReset));
		builtBoardVersion = -1;
		builtSheetVersion = -1;
		cachedTimerSec = -1;
		updateDiamondButton();
	}

	private int cardX(int i) {
		return left + PAD + i * (CARD_W + GAP);
	}

	private int cardY() {
		return top + HEADER_H + 10;
	}

	private void onPrimary(int slot) {
		if (!ClientPlayNetworking.canSend(ActionPayload.TYPE) || !ClientBoardState.ready) {
			return;
		}
		if (ClientBoardState.active == slot) {
			ClientPlayNetworking.send(ActionPayload.BOARD_ABANDON_ACTION);
		} else {
			ClientPlayNetworking.send(ActionPayload.BOARD_ACCEPT_SLOT[slot]);
		}
	}

	private void onReroll(int slot) {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE) && ClientBoardState.ready) {
			ClientPlayNetworking.send(ActionPayload.BOARD_REROLL_SLOT[slot]);
		}
	}

	private void onDiamondReset() {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE) && ClientBoardState.ready) {
			ClientPlayNetworking.send(ActionPayload.BOARD_RESET_DIAMOND_ACTION);
		}
	}

	@Override
	public void tick() {
		updateDiamondButton();
	}

	private void updateDiamondButton() {
		if (resetDiamondBtn == null) {
			return;
		}
		int diamonds = minecraft != null && minecraft.player != null
				? BoardEvents.countDiamonds(minecraft.player.getInventory()) : 0;
		resetDiamondBtn.active = ClientBoardState.ready && diamonds >= MissionBoard.DIAMOND_RESET_COST;
	}

	private void updateTimer() {
		if (minecraft == null || minecraft.level == null) {
			return;
		}
		long remTicks = MissionBoard.TICKS_PER_DAY - Math.floorMod(minecraft.level.getDayTime(), MissionBoard.TICKS_PER_DAY);
		int secs = (int) ((remTicks + 19L) / 20L);
		if (secs != cachedTimerSec) {
			cachedTimerSec = secs;
			timerLabel = Component.translatable("screen.sorcerers.board.renews_in",
					String.format("%02d:%02d", secs / 60, secs % 60));
		}
	}

	private void rebuild() {
		builtBoardVersion = ClientBoardState.version;
		builtSheetVersion = ClientSorcererState.sheetVersion;
		int cost = MissionBoard.rerollCost(ClientSorcererState.grade, ClientBoardState.rerolls, ClientSorcererState.fame);
		Component rerollLabel = cost == 0
				? Component.translatable("screen.sorcerers.board.reroll_free")
				: Component.translatable("screen.sorcerers.board.reroll_cost", cost);
		boolean canAffordReroll = ClientSorcererState.trainingPoints >= cost;

		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			objLines[i].clear();
			modLines[i].clear();
			if (!ClientBoardState.ready) {
				primaryBtn[i].active = false;
				rerollBtn[i].active = false;
				continue;
			}
			byte st = ClientBoardState.state[i];
			boolean isAct = ClientBoardState.active == i;
			gradeLabels[i] = ClientBoardState.gradeName(i);
			recLevels[i] = RecLevelLabel.board(ClientBoardState.grade[i]);
			recLabels[i] = RecLevelLabel.text(recLevels[i]);
			gradeWidths[i] = font.width(gradeLabels[i]);
			typeLabels[i] = ClientBoardState.typeName(i);
			int base = i * ClientBoardState.REWARD_PARTS;
			ClientBoardState.rewardParts(i, rewardParts, base);
			for (int k = 0; k < ClientBoardState.REWARD_PARTS; k++) {
				int w = font.width(rewardParts[base + k]);
				rewardScales[base + k] = w <= 0 ? REWARD_SCALE : Math.min(REWARD_SCALE, (REWARD_COL_W - 2) / (float) w);
			}
			belowGrade[i] = ClientBoardState.grade[i] < ClientSorcererState.grade;

			objLines[i].addAll(font.split(ClientBoardState.objectiveText(i), CARD_W - 16));
			if (ClientBoardState.type[i] == MissionBoard.HUNT) {
				byte mask = ClientBoardState.mods[i];
				for (int m = 0; m < MissionBoard.MOD_COUNT; m++) {
					if ((mask & (1 << m)) != 0) {
						modLines[i].add(Component.literal("• ")
								.append(Component.translatable("board.sorcerers.mod." + MissionBoard.MOD_KEYS[m])));
					}
				}
			}

			if (isAct) {
				statusLabels[i] = Component.translatable("screen.sorcerers.board.active");
				statusColors[i] = ACTIVE_COLOR;
				primaryBtn[i].setMessage(Component.translatable("screen.sorcerers.board.abandon"));
				primaryBtn[i].setAccent(Ui.RED);
				primaryBtn[i].active = true;
			} else if (st == MissionBoard.DONE) {
				statusLabels[i] = Component.translatable("screen.sorcerers.board.done");
				statusColors[i] = DONE_COLOR;
				primaryBtn[i].setMessage(Component.translatable("screen.sorcerers.board.done"));
				primaryBtn[i].setAccent(DONE_COLOR);
				primaryBtn[i].active = false;
			} else if (st == MissionBoard.SPENT) {
				statusLabels[i] = Component.translatable("screen.sorcerers.board.spent");
				statusColors[i] = MUTED_COLOR;
				primaryBtn[i].setMessage(Component.translatable("screen.sorcerers.board.spent"));
				primaryBtn[i].setAccent(MUTED_COLOR);
				primaryBtn[i].active = false;
			} else {
				statusLabels[i] = Component.empty();
				statusColors[i] = Ui.TEXT;
				primaryBtn[i].setMessage(Component.translatable("screen.sorcerers.board.accept"));
				primaryBtn[i].setAccent(Ui.GOLD);
				primaryBtn[i].active = ClientBoardState.active == MissionBoard.NONE;
			}

			rerollBtn[i].setMessage(rerollLabel);
			rerollBtn[i].active = st == MissionBoard.AVAILABLE && canAffordReroll;
		}

		int done = MissionBoard.doneCount(ClientBoardState.state);
		int bonusTp = MissionBoard.dailyBonusTp(ClientSorcererState.grade);
		int bonusYen = MissionBoard.dailyBonusYen(ClientSorcererState.grade);
		int bonusFame = MissionBoard.dailyBonusFame(ClientSorcererState.grade);
		dailyFooter = ClientBoardState.bonus
				? Component.translatable("screen.sorcerers.board.daily_claimed_yen", done, MissionBoard.OFFERS, bonusTp, bonusYen, bonusFame)
				: Component.translatable("screen.sorcerers.board.daily_yen", done, MissionBoard.OFFERS, bonusTp, bonusYen, bonusFame);
		tpFooter = Component.translatable("screen.sorcerers.board.tp_yen", ClientSorcererState.trainingPoints, ClientSorcererState.yen);
		updateDiamondButton();
	}

	@Override
	protected void drawPanels(GuiGraphics g) {
		int cy = cardY();
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			int cx = cardX(i);
			byte st = ClientBoardState.ready ? ClientBoardState.state[i] : MissionBoard.AVAILABLE;
			boolean isAct = ClientBoardState.ready && ClientBoardState.active == i;
			int bg = isAct ? 0xFF1C1624 : (st == MissionBoard.DONE ? 0xFF131D19 : st == MissionBoard.SPENT ? 0xFF120F16 : 0xFF16111D);
			int border = isAct ? ACTIVE_COLOR : (st == MissionBoard.DONE ? DONE_COLOR : st == MissionBoard.SPENT ? 0xFF322A3A : Ui.BORDER_LIGHT);
			Ui.cutFrame(g, cx, cy, CARD_W, CARD_H, 5, bg, border);
			if (ClientBoardState.ready) {
				int gColor = GRADE_COLORS[Grade.clamp(ClientBoardState.grade[i])];
				g.fill(cx + 6, cy + 17, cx + CARD_W - 6, cy + 18, Ui.alpha(gColor, 0x80));
			}
		}
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (builtBoardVersion != ClientBoardState.version || builtSheetVersion != ClientSorcererState.sheetVersion) {
			rebuild();
		}
		updateTimer();
		int cy = cardY();
		if (!ClientBoardState.ready) {
			g.drawCenteredString(font, loadingLabel, left + W / 2, cy + CARD_H / 2 - 4, MUTED_COLOR);
			return;
		}
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			int cx = cardX(i);
			int tx = cx + 8;
			int gColor = GRADE_COLORS[Grade.clamp(ClientBoardState.grade[i])];
			g.drawString(font, gradeLabels[i], tx, cy + 6, gColor);
			if (recLabels[i] != null) {
				g.drawString(font, recLabels[i], tx + gradeWidths[i] + 6, cy + 6, RecLevelLabel.color(recLevels[i]));
			}
			if (!statusLabels[i].getString().isEmpty()) {
				int sw = font.width(statusLabels[i]);
				g.drawString(font, statusLabels[i], cx + CARD_W - 7 - sw, cy + 6, statusColors[i]);
			}
			g.drawString(font, typeLabels[i], tx, cy + 21, Ui.TEXT);

			int y = cy + 33;
			List<FormattedCharSequence> lines = objLines[i];
			for (int l = 0, n = Math.min(3, lines.size()); l < n; l++) {
				g.drawString(font, lines.get(l), tx, y, 0xFFD4CCE0);
				y += 10;
			}

			if (!modLines[i].isEmpty()) {
				y += 1;
				List<Component> mods = modLines[i];
				for (int m = 0, n = mods.size(); m < n; m++) {
					g.drawString(font, mods.get(m), tx, y, 0xFFE58C7A);
					y += 9;
				}
			}

			if (ClientBoardState.active == i) {
				int barY = cy + CARD_H - 81;
				int barW = CARD_W - 16;
				int target = Math.max(1, MissionBoard.stageCount(ClientBoardState.type[i],
						ClientBoardState.grade[i], ClientBoardState.arg[i], ClientBoardState.stage));
				int filled = Math.min(barW, Math.round(barW * (ClientBoardState.progress / (float) target)));
				g.fill(tx, barY, tx + barW, barY + 5, 0xFF2A2233);
				if (filled > 0) {
					g.fill(tx, barY, tx + filled, barY + 5, ACTIVE_COLOR);
				}
			}

			// Grade 2×2: cada recompensa na sua célula, sempre dentro do card (escala reduzida se não couber).
			int rewardY = cy + CARD_H - 72;
			int base = i * ClientBoardState.REWARD_PARTS;
			for (int k = 0; k < ClientBoardState.REWARD_PARTS; k++) {
				float rx = tx + (k & 1) * REWARD_COL_W;
				float ry = rewardY + (k >> 1) * 9;
				Ui.scaledText(g, font, rewardParts[base + k], rx, ry, rewardScales[base + k], REWARD_COLORS[k], false);
			}
			if (belowGrade[i]) {
				Ui.scaledText(g, font, belowLabel, tx, rewardY + 18, 0.78f, 0xFFD4A75A, false);
			}
		}

		int footY = cy + CARD_H + 6;
		g.drawString(font, dailyFooter, left + PAD, footY, 0xFFCFC6D8);
		g.drawString(font, tpFooter, left + PAD, footY + 11, ACTIVE_COLOR);
		g.drawString(font, timerLabel, left + PAD, footY + 22, DIAMOND_COLOR);

		if (resetDiamondBtn != null && mouseX >= resetDiamondBtn.getX()
				&& mouseX < resetDiamondBtn.getX() + resetDiamondBtn.getWidth()
				&& mouseY >= resetDiamondBtn.getY()
				&& mouseY < resetDiamondBtn.getY() + resetDiamondBtn.getHeight()) {
			tooltip = diamondTip;
		}
	}
}
