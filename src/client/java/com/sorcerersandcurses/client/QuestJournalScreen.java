package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Quests;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Aba Missões (sub-aba Diário): separada por capítulos da história.
 * - Tela inicial (openChapter == 0): escolhe o capítulo (Capítulo 1 e futuros capítulos).
 * - Dentro de um capítulo (openChapter >= 1): botão voltar, lista de missões e detalhes à direita.
 * Textos só são montados ao trocar seleção/capítulo ou quando chega um QuestPayload.
 */
public final class QuestJournalScreen extends SorcererTabs {
	private static final int LIST_W = 158;
	private static final int PAD = 12;
	private static final int DONE_COLOR = 0xFF7BD88F;
	private static final int ACTIVE_COLOR = 0xFFFFC85A;
	private static final int LOCKED_COLOR = 0xFF6F6878;

	/** 0 = lista de capítulos; 1..CHAPTER_COUNT = dentro do capítulo escolhido. */
	private static int openChapter = 0;

	private final FlatButton[] questButtons = new FlatButton[Quests.COUNT];
	private final FlatButton[] chapterButtons = new FlatButton[Quests.CHAPTER_COUNT];
	private int selected;
	private int selectedChapter = 1;
	private int builtVersion = -1;
	private int builtSelected = -1;
	private int builtChapter = -1;
	private final List<FormattedCharSequence> desc = new ArrayList<>();
	private final List<Component> objectives = new ArrayList<>();
	private final List<Integer> objectiveColors = new ArrayList<>();
	private Component name = Component.empty();
	private Component status = Component.empty();
	private Component recText = Component.empty();
	private int recLevel = 1;
	private int statusWidth;
	private int statusColor;
	private Component reward = Component.empty();
	private Component chapterBanner = Component.empty();
	private Component chapterTitle = Component.empty();
	private Component chapterProgress = Component.empty();
	private final List<FormattedCharSequence> chapterDesc = new ArrayList<>();
	private final Component chaptersHeader = Component.translatable("screen.sorcerers.journal.chapters");
	private final Component comingSoonLabel = Component.translatable("screen.sorcerers.journal.ch3_soon");

	public QuestJournalScreen(boolean animate) {
		super(Component.translatable("screen.sorcerers.journal"), TAB_QUESTS, animate);
		selected = Quests.valid(ClientQuestState.quest) ? ClientQuestState.quest : 0;
	}

	@Override
	protected void initContent() {
		addQuestSubTabs(0);
		for (int q = 0; q < Quests.COUNT; q++) {
			questButtons[q] = null;
		}
		for (int c = 0; c < Quests.CHAPTER_COUNT; c++) {
			chapterButtons[c] = null;
		}

		if (openChapter == 0) {
			int y = top + HEADER_H + 26;
			for (int c = 0; c < Quests.CHAPTER_COUNT; c++) {
				final int ch = c + 1;
				chapterButtons[c] = addRenderableWidget(new FlatButton(left + PAD, y + c * 32, LIST_W, 26,
						Component.translatable("chapter.sorcerers." + Quests.CHAPTER_KEYS[c]),
						chapterColor(ch), () -> {
							selectedChapter = ch;
							openChapter = ch;
							rebuildWidgets();
						}));
			}
			// Espaço reservado para o próximo capítulo do roadmap.
			FlatButton soon = addRenderableWidget(new FlatButton(left + PAD, y + Quests.CHAPTER_COUNT * 32, LIST_W, 24,
					comingSoonLabel, LOCKED_COLOR, () -> {}));
			soon.active = false;
		} else {
			addRenderableWidget(new FlatButton(left + PAD, top + HEADER_H + 7, 74, 16,
					Component.translatable("screen.sorcerers.journal.back"), Ui.CURSED_VIOLET, () -> {
						openChapter = 0;
						rebuildWidgets();
					}));
			int y = top + HEADER_H + 26;
			int chapterTotal = Quests.chapterCount(openChapter);
			int rowStep = chapterTotal > 9 ? 16 : 21;
			int btnH = chapterTotal > 9 ? 15 : 18;
			int row = 0;
			int firstInChapter = -1;
			boolean selectedInChapter = false;
			for (int i = 0; i < Quests.COUNT; i++) {
				final int q = Quests.STORY_ORDER[i];
				if (Quests.get(q).chapter != openChapter) {
					continue;
				}
				if (firstInChapter < 0) {
					firstInChapter = q;
				}
				if (q == selected) {
					selectedInChapter = true;
				}
				questButtons[q] = addRenderableWidget(new FlatButton(left + PAD, y + row * rowStep, LIST_W, btnH,
						label(q), color(q), () -> selected = q));
				row++;
			}
			if (!selectedInChapter && firstInChapter >= 0) {
				selected = firstInChapter;
			}
		}
		builtVersion = -1;
		builtChapter = -1;
	}

	private static boolean known(int q) {
		return ClientQuestState.isDone(q) || ClientQuestState.quest == q;
	}

	private static Component label(int q) {
		return known(q) ? ClientQuestState.name(q) : Component.translatable("screen.sorcerers.journal.locked");
	}

	private static int color(int q) {
		if (ClientQuestState.isDone(q)) {
			return DONE_COLOR;
		}
		return ClientQuestState.quest == q ? ACTIVE_COLOR : LOCKED_COLOR;
	}

	private static int chapterDoneCount(int chapter) {
		int done = 0;
		for (int q = 0; q < Quests.COUNT; q++) {
			if (Quests.get(q).chapter == chapter && ClientQuestState.isDone(q)) {
				done++;
			}
		}
		return done;
	}

	private static int chapterColor(int chapter) {
		int total = Quests.chapterCount(chapter);
		int done = chapterDoneCount(chapter);
		if (total > 0 && done >= total) {
			return DONE_COLOR;
		}
		if (Quests.valid(ClientQuestState.quest) && Quests.get(ClientQuestState.quest).chapter == chapter) {
			return ACTIVE_COLOR;
		}
		return done > 0 ? ACTIVE_COLOR : Ui.CURSED_VIOLET;
	}

	private int detailX() {
		return left + PAD + LIST_W + 14;
	}

	private void rebuild() {
		builtVersion = ClientQuestState.version;
		builtSelected = selected;
		builtChapter = openChapter;
		int textW = left + W - PAD - detailX();

		if (openChapter == 0) {
			int ch = Math.max(1, Math.min(Quests.CHAPTER_COUNT, selectedChapter));
			String key = Quests.CHAPTER_KEYS[ch - 1];
			int done = chapterDoneCount(ch);
			int total = Quests.chapterCount(ch);
			for (int c = 0; c < Quests.CHAPTER_COUNT; c++) {
				if (chapterButtons[c] != null) {
					chapterButtons[c].setAccent(chapterColor(c + 1));
					chapterButtons[c].setSelected(ch == c + 1);
				}
			}
			chapterTitle = Component.translatable("chapter.sorcerers." + key);
			chapterProgress = Component.translatable("screen.sorcerers.journal.chapter_progress", done, total);
			chapterDesc.clear();
			chapterDesc.addAll(font.split(Component.translatable("chapter.sorcerers." + key + ".desc"), textW));
			return;
		}

		chapterBanner = Component.translatable("chapter.sorcerers." + Quests.CHAPTER_KEYS[openChapter - 1]);
		for (int q = 0; q < Quests.COUNT; q++) {
			if (questButtons[q] != null) {
				questButtons[q].setMessage(label(q));
				questButtons[q].setAccent(color(q));
				questButtons[q].setSelected(q == selected);
			}
		}
		desc.clear();
		objectives.clear();
		objectiveColors.clear();
		Quests.Quest def = Quests.get(selected);
		boolean isDone = ClientQuestState.isDone(selected);
		boolean active = ClientQuestState.quest == selected;
		name = label(selected);
		statusColor = color(selected);
		status = Component.translatable(isDone ? "screen.sorcerers.journal.done"
				: active ? "screen.sorcerers.journal.active" : "screen.sorcerers.journal.locked");
		recLevel = RecLevelLabel.story(selected);
		recText = RecLevelLabel.text(recLevel);
		statusWidth = font.width(status);
		reward = Component.translatable("screen.sorcerers.journal.reward", def.xp);
		if (!isDone && !active) {
			return;
		}
		desc.addAll(font.split(Component.translatable("quest.sorcerers." + def.key + ".desc"), textW));
		int current = active ? ClientQuestState.objective() : def.objectives();
		for (int o = 0; o < def.objectives(); o++) {
			boolean objDone = isDone || o < current;
			int shown = objDone ? def.count[o] : active && o == current ? ClientQuestState.progress[o] : 0;
			objectives.add(Component.literal(objDone ? "✔ " : o == current ? "▶ " : "• ")
					.append(ClientQuestState.objectiveText(selected, o, shown)));
			objectiveColors.add(objDone ? DONE_COLOR : o == current ? Ui.TEXT : LOCKED_COLOR);
		}
	}

	@Override
	protected void drawPanels(GuiGraphics g) {
		int x = detailX() - 8;
		int lineTop = openChapter == 0 ? top + HEADER_H + 8 : top + HEADER_H + 26;
		g.fill(x, lineTop, x + 1, top + H - 10, Ui.BORDER_LIGHT);
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (openChapter == 0) {
			for (int c = 0; c < Quests.CHAPTER_COUNT; c++) {
				FlatButton b = chapterButtons[c];
				if (b != null && mouseX >= b.getX() && mouseX < b.getX() + b.getWidth()
						&& mouseY >= b.getY() && mouseY < b.getY() + b.getHeight()) {
					if (selectedChapter != c + 1) {
						selectedChapter = c + 1;
						builtVersion = -1;
					}
					break;
				}
			}
		}
		if (builtVersion != ClientQuestState.version || builtSelected != selected || builtChapter != openChapter) {
			rebuild();
		}
		int x = detailX();
		if (openChapter == 0) {
			g.drawString(font, chaptersHeader, left + PAD, top + HEADER_H + 11, ACTIVE_COLOR);
			int y = top + HEADER_H + 12;
			g.drawString(font, chapterTitle, x, y, ACTIVE_COLOR);
			y += 12;
			g.drawString(font, chapterProgress, x, y, DONE_COLOR);
			y += 16;
			for (int i = 0; i < chapterDesc.size(); i++) {
				g.drawString(font, chapterDesc.get(i), x, y, 0xFFCFC6D8);
				y += 10;
			}
			return;
		}

		// Cabeçalho do capítulo abaixo da barra do topo (sem sobrepor o título da tela nem as sub-abas).
		g.drawString(font, chapterBanner, left + PAD + 82, top + HEADER_H + 11, ACTIVE_COLOR);
		int y = top + HEADER_H + 28;
		g.drawString(font, name, x, y, ACTIVE_COLOR);
		y += 11;
		g.drawString(font, status, x, y, statusColor);
		g.drawString(font, recText, x + statusWidth + 8, y, RecLevelLabel.color(recLevel));
		y += 14;
		for (int i = 0; i < desc.size(); i++) {
			g.drawString(font, desc.get(i), x, y, 0xFFCFC6D8);
			y += 10;
		}
		y += 8;
		for (int i = 0; i < objectives.size(); i++) {
			g.drawString(font, objectives.get(i), x, y, objectiveColors.get(i));
			y += 12;
		}
		g.drawString(font, reward, x, top + H - 22, 0xFF9FE3FF);
	}
}
