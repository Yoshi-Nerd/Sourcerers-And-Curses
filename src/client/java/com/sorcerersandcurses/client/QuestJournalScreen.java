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
 * Aba Missões da tela do personagem (tecla N ou talismã na lateral): lista do capítulo à esquerda,
 * detalhes da missão escolhida à direita (descrição, objetivos com progresso e recompensa). Os textos
 * só são montados ao escolher uma missão ou quando chega um QuestPayload.
 */
public final class QuestJournalScreen extends SorcererTabs {
	private static final int LIST_W = 150;
	private static final int PAD = 12;
	private static final int DONE_COLOR = 0xFF7BD88F;
	private static final int ACTIVE_COLOR = 0xFFFFC85A;
	private static final int LOCKED_COLOR = 0xFF6F6878;

	private final FlatButton[] buttons = new FlatButton[Quests.COUNT];
	private int selected;
	private int builtVersion = -1;
	private int builtSelected = -1;
	private final List<FormattedCharSequence> desc = new ArrayList<>();
	private final List<Component> objectives = new ArrayList<>();
	private final List<Integer> objectiveColors = new ArrayList<>();
	private Component name = Component.empty();
	private Component status = Component.empty();
	private int statusColor;
	private Component reward = Component.empty();

	public QuestJournalScreen(boolean animate) {
		super(Component.translatable("screen.sorcerers.journal"), TAB_QUESTS, animate);
		selected = Quests.valid(ClientQuestState.quest) ? ClientQuestState.quest : 0;
	}

	@Override
	protected void initContent() {
		int y = top + HEADER_H + 10;
		// Na ordem da história; o índice da missão continua sendo o do registro.
		for (int i = 0; i < Quests.COUNT; i++) {
			final int q = Quests.STORY_ORDER[i];
			buttons[q] = addRenderableWidget(new FlatButton(left + PAD, y + i * 23, LIST_W, 20, label(q), color(q),
					() -> selected = q));
		}
		builtVersion = -1;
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

	private int detailX() {
		return left + PAD + LIST_W + 14;
	}

	private void rebuild() {
		builtVersion = ClientQuestState.version;
		builtSelected = selected;
		for (int q = 0; q < Quests.COUNT; q++) {
			buttons[q].setMessage(label(q));
			buttons[q].setAccent(color(q));
			buttons[q].setSelected(q == selected);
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
		reward = Component.translatable("screen.sorcerers.journal.reward", def.xp);
		if (!isDone && !active) {
			return;
		}
		int textW = left + W - PAD - detailX();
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
		g.fill(x, top + HEADER_H + 8, x + 1, top + H - 10, Ui.BORDER_LIGHT);
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (builtVersion != ClientQuestState.version || builtSelected != selected) {
			rebuild();
		}
		int x = detailX();
		int y = top + HEADER_H + 10;
		g.drawString(font, name, x, y, ACTIVE_COLOR);
		y += 11;
		g.drawString(font, status, x, y, statusColor);
		y += 15;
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
