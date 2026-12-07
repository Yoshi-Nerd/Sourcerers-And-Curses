package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.MobGrades;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/**
 * Codex de Maldições (Fase 6B): espécies derrotadas com abates, maior Grau visto e lore. Lista montada ao
 * abrir (textos em cache); rolagem pela roda do mouse. Também mostra as melhores notas do Treino guiado.
 */
public final class CodexScreen extends Screen {
	private static final int W = 340;
	private static final int H = 240;
	private static final int ROW = 30;
	private static final int ROWS = 5;
	private static final String[] GRADE_LETTERS = {"S", "A", "B", "C"};
	private final Screen parent;
	private final List<Component> names = new ArrayList<>();
	private final List<String> counts = new ArrayList<>();
	private final List<Component> grades = new ArrayList<>();
	private final List<Integer> gradeColors = new ArrayList<>();
	private final List<FormattedCharSequence> lore = new ArrayList<>();
	private Component training = Component.empty();
	private int scroll;
	private int left;
	private int top;

	public CodexScreen(Screen parent) {
		super(Component.translatable("screen.sorcerers.codex.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		names.clear();
		counts.clear();
		grades.clear();
		gradeColors.clear();
		lore.clear();
		for (CodexStore.Entry e : CodexStore.sorted()) {
			ResourceLocation id = ResourceLocation.tryParse(e.typeId);
			var type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
			names.add(type != null ? type.getDescription() : Component.literal(e.typeId));
			counts.add(Integer.toString(e.kills));
			boolean graded = MobGrades.valid((byte) e.bestGrade);
			grades.add(graded ? Component.translatable("grade.sorcerers." + com.sorcerersandcurses.logic.Grade.KEYS[
					com.sorcerersandcurses.logic.Grade.clamp(e.bestGrade)]) : Component.empty());
			gradeColors.add(graded ? MobGrades.color((byte) e.bestGrade) : Ui.TEXT_DIM);
			String loreKey = id == null ? "" : "codex.sorcerers." + id.getPath();
			Component l = I18n.exists(loreKey) ? Component.translatable(loreKey) : Component.translatable("codex.sorcerers.generic");
			List<FormattedCharSequence> wrapped = font.split(l, Math.round((W - 70) / 0.7f));
			lore.add(wrapped.isEmpty() ? FormattedCharSequence.EMPTY : wrapped.get(0));
		}
		StringBuilder t = new StringBuilder();
		for (int i = 0; i < CodexStore.trainingBest.length; i++) {
			int gr = CodexStore.trainingBest[i];
			t.append(i == 0 ? "" : "   ").append(i + 1).append(": ").append(gr < 0 ? "—" : GRADE_LETTERS[gr]);
		}
		training = Component.translatable("screen.sorcerers.codex.training", t.toString());
		addRenderableWidget(new FlatButton(left + W - 90, top + 8, 80, 16, Component.translatable("screen.sorcerers.clans.back"),
				Ui.CRIMSON, this::onClose));
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll = Math.max(0, Math.min(Math.max(0, names.size() - ROWS), scroll - (int) Math.signum(sy)));
		return true;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
		super.renderBackground(g, mx, my, partial);
		Ui.screenFrame(g, left, top, W, H, 28);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		g.fill(left + 10, top + 9, left + 13, top + 19, Ui.CRIMSON);
		Ui.brushTitle(g, font, title, left + 18, top + 8, 1.25f, Ui.TEXT, Ui.CRIMSON_DARK);
		int y = top + 36;
		if (names.isEmpty()) {
			g.drawString(font, Component.translatable("screen.sorcerers.codex.empty"), left + 14, y, Ui.TEXT_DIM, false);
		}
		for (int i = scroll; i < names.size() && i < scroll + ROWS; i++, y += ROW) {
			g.fill(left + 10, y - 2, left + W - 10, y + ROW - 4, (i & 1) == 0 ? 0x30C8102E : 0x18FFFFFF);
			Ui.diamond(g, left + 20, y + 8, 5, gradeColors.get(i));
			g.drawString(font, names.get(i), left + 32, y + 1, Ui.TEXT, false);
			Component gr = grades.get(i);
			Ui.scaledText(g, font, gr, left + 32 + font.width(names.get(i)) + 6, y + 2, 0.7f, gradeColors.get(i), false);
			String c = counts.get(i);
			Ui.scaledText(g, font, "×" + c, left + W - 18 - font.width("×" + c) * 1.2f, y, 1.2f, Ui.GOLD, true);
			Ui.scaledText(g, font, lore.get(i), left + 32, y + 13, 0.7f, Ui.TEXT_DIM);
		}
		g.drawString(font, training, left + 14, top + H - 18, 0xFF8FC8FF, false);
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
}
