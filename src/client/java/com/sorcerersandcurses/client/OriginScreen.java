package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Difficulty;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.net.ActionPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Criação do personagem: raça e (para humano e receptáculo) clã, ou (para a Maldição Desperta) origem.
 * A escolha é permanente.
 *
 * Embaixo, um gráfico compara as raças em cada atributo: a altura da barra é o valor efetivo
 * projetado com os pontos iniciais da raça + 10 pontos investidos (início + escalonamento). A raça
 * selecionada aparece em destaque, colorida por categoria (principal, secundário, fraco).
 *
 * Widgets montados em init(); a descrição é quebrada em linhas só quando a seleção muda; o gráfico é
 * calculado uma vez (tabelas estáticas).
 */
public final class OriginScreen extends Screen {
	private static final int W = 460;
	private static final int H = 336;
	/** Linha da dificuldade (abaixo do gráfico). */
	private static final int DIFF_Y = 284;
	private static final int DIFF_W = 82;
	private static final int HEADER_H = 28;
	private static final int COL_W = 112;
	private static final int[] RACE_COLORS = {0xFF63D3FF, 0xFFE5484D, 0xFFB46BF2, 0xFF6BE07A};
	private static final int[] CLAN_COLORS = {0xFF8C96AC, 0xFFE8C547, 0xFF6CD6FF, 0xFF5A98FF, 0xFFD6324A};
	/** Origens de Receptáculo: Maldição Especial e Sukuna. */
	private static final int[] VESSEL_ORIGIN_COLORS = {0xFFB46BF2, 0xFFE53935};
	/** Sem tipo, Desastre Natural, Doença. */
	private static final int[] CURSE_TYPE_COLORS = {0xFF8C96AC, 0xFFF0913A, 0xFF9CC23A};
	private static final int[] ATTR_COLORS = {0xFFE5484D, 0xFFF0913A, 0xFF46C46B, 0xFF9B6BF2, 0xFF4AA8F0, 0xFFE8C547};
	/** Pontos investidos na projeção do gráfico. */
	private static final int PROJECTED_POINTS = 10;
	private static final float MAIN = 1.15f;

	// Gráfico (calculado uma vez)
	/** [clã][raça][atributo]: pontos projetados × escalonamento (raça + clã escolhido). */
	private static final float[][][] VALUE = new float[Origins.CLAN_COUNT][Origins.RACE_COUNT][Attr.COUNT];
	/** [origem][atributo]: o mesmo para a Maldição Desperta com cada origem. */
	private static final float[][] CURSE_VALUE = new float[Origins.CURSE_TYPE_COUNT][Attr.COUNT];
	/** [origem][atributo]: o mesmo para o Receptáculo com cada origem. */
	private static final float[][] VESSEL_VALUE = new float[Origins.VESSEL_ORIGIN_COUNT][Attr.COUNT];
	private static final String[][] MULT_TEXT = new String[Origins.RACE_COUNT][Attr.COUNT];
	private static float maxValue;
	private static final int CHART_H = 62;
	private static final int BAR_W = 9;
	private static final int BAR_GAP = 2;

	static {
		for (int r = 0; r < Origins.RACE_COUNT; r++) {
			for (int a = 0; a < Attr.COUNT; a++) {
				float mult = Origins.attrMultiplier(r, true, a);
				boolean useless = !Origins.usesEnergy(r) && (a == Attr.RSV || a == Attr.CTL);
				MULT_TEXT[r][a] = useless ? "—" : String.format("×%.2f", mult);
				for (int c = 0; c < Origins.CLAN_COUNT; c++) {
					int clanStart = Origins.canHaveClan(r) ? Origins.CLAN_START[c][a] : 0;
					VALUE[c][r][a] = useless ? 0f : (Origins.RACE_START[r][a] + clanStart + PROJECTED_POINTS) * mult;
					maxValue = Math.max(maxValue, VALUE[c][r][a]);
				}
			}
		}
		int curse = Origins.AWAKENED_CURSE;
		for (int o = 0; o < Origins.CURSE_TYPE_COUNT; o++) {
			for (int a = 0; a < Attr.COUNT; a++) {
				CURSE_VALUE[o][a] = (Origins.RACE_START[curse][a] + Origins.CURSE_TYPE_START[o][a] + PROJECTED_POINTS)
						* Origins.attrMultiplier(curse, true, a);
				maxValue = Math.max(maxValue, CURSE_VALUE[o][a]);
			}
		}
		int vessel = Origins.VESSEL;
		for (int vo = 0; vo < Origins.VESSEL_ORIGIN_COUNT; vo++) {
			for (int a = 0; a < Attr.COUNT; a++) {
				VESSEL_VALUE[vo][a] = (Origins.RACE_START[vessel][a] + Origins.VESSEL_ORIGIN_START[vo][a] + PROJECTED_POINTS)
						* Origins.attrMultiplier(vessel, true, a);
				maxValue = Math.max(maxValue, VESSEL_VALUE[vo][a]);
			}
		}
	}

	private static int race = Origins.HUMAN;
	private static int clan = Origins.CLAN_NONE;
	private static int vesselOrigin = Origins.VESSEL_SPECIAL_CURSE;
	private static int origin = Origins.CURSE_TYPE_NONE;

	private final FlatButton[] raceButtons = new FlatButton[Origins.RACE_COUNT];
	private final FlatButton[] clanButtons = new FlatButton[Origins.CLAN_COUNT];
	private final FlatButton[] vesselButtons = new FlatButton[Origins.VESSEL_ORIGIN_COUNT];
	private final FlatButton[] originButtons = new FlatButton[Origins.CURSE_TYPE_COUNT];
	private FlatButton confirm;
	private final FlatButton[] diffButtons = new FlatButton[Difficulty.COUNT];
	/** Dificuldade marcada na tela (só vale se o mundo ainda deixa escolher). */
	private static int difficultyPick = -1;
	private final List<FormattedCharSequence> lines = new ArrayList<>();
	private final Component[] attrTags = new Component[Attr.COUNT];
	private final Component[] raceNames = new Component[Origins.RACE_COUNT];
	private final Component[] legend = new Component[3];
	private Component chartTitle;
	private int hoverRace = -1;
	private int hoverAttr = -1;
	private int builtRace = -1;
	/** Rolagem da descrição (em linhas) e quantas cabem no painel. */
	private int descScroll;
	private static final int DESC_ROWS = 11;
	private int builtClan = -1;
	private int left;
	private int top;

	public OriginScreen() {
		super(Component.translatable("screen.sorcerers.origin"));
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(4, (height - H) / 2);
		int y = top + HEADER_H + 26;
		for (int r = 0; r < Origins.RACE_COUNT; r++) {
			final int value = r;
			raceNames[r] = Component.translatable("race.sorcerers." + Origins.RACE_KEYS[r]);
			raceButtons[r] = addRenderableWidget(new FlatButton(left + 12, y + r * 22, COL_W, 18,
					raceNames[r], RACE_COLORS[r], () -> race = value));
		}
		for (int k = 0; k < Origins.CLAN_COUNT; k++) {
			final int value = k;
			clanButtons[k] = addRenderableWidget(new FlatButton(left + 22 + COL_W, y + k * 22, COL_W, 18,
					Component.translatable("clan.sorcerers." + Origins.CLAN_KEYS[k]), CLAN_COLORS[k], () -> clan = value));
		}
		for (int vo = 0; vo < Origins.VESSEL_ORIGIN_COUNT; vo++) {
			final int value = vo;
			vesselButtons[vo] = addRenderableWidget(new FlatButton(left + 22 + COL_W, y + vo * 22, COL_W, 18,
					Component.translatable(Origins.originLangKey(Origins.VESSEL, vo)), VESSEL_ORIGIN_COLORS[vo], () -> vesselOrigin = value));
		}
		for (int o = 0; o < Origins.CURSE_TYPE_COUNT; o++) {
			final int value = o;
			originButtons[o] = addRenderableWidget(new FlatButton(left + 22 + COL_W, y + o * 22, COL_W, 18,
					Component.translatable(Origins.originLangKey(Origins.AWAKENED_CURSE, o)), CURSE_TYPE_COLORS[o], () -> origin = value));
		}
		if (difficultyPick < 0) {
			difficultyPick = ClientSorcererState.difficulty;
		}
		for (int i = 0; i < Difficulty.COUNT; i++) {
			final int value = i;
			diffButtons[i] = addRenderableWidget(new FlatButton(left + 84 + i * (DIFF_W + 4), top + DIFF_Y, DIFF_W, 14,
					Component.translatable("difficulty.sorcerers." + Difficulty.KEYS[i]), Difficulty.COLORS[i], () -> difficultyPick = value));
		}
		confirm = addRenderableWidget(new FlatButton(left + W - 166, top + H - 26, 154, 18,
				Component.translatable("screen.sorcerers.origin.confirm"), Ui.GOLD, this::confirm));
		for (int a = 0; a < Attr.COUNT; a++) {
			attrTags[a] = Component.translatable("attribute.sorcerers." + Attr.KEYS[a]);
		}
		legend[0] = Component.translatable("screen.sorcerers.origin.chart.main");
		legend[1] = Component.translatable("screen.sorcerers.origin.chart.secondary");
		legend[2] = Component.translatable("screen.sorcerers.origin.chart.weak");
		chartTitle = Component.translatable("screen.sorcerers.origin.chart", PROJECTED_POINTS);
		builtRace = -1;
		refresh();
	}

	private void confirm() {
		if (ClientSorcererState.originChosen() || !ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			onClose();
			return;
		}
		int sentClan = Origins.canHaveClan(race) ? clan
				: race == Origins.VESSEL ? vesselOrigin
				: race == Origins.AWAKENED_CURSE ? origin : Origins.CLAN_NONE;
		if (ClientSorcererState.canChooseDifficulty && difficultyPick >= 0) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.SET_DIFFICULTY, (byte) difficultyPick, 0));
		}
		ClientPlayNetworking.send(new ActionPayload(ActionPayload.CREATE_ORIGIN, (byte) race, sentClan));
		onClose();
	}

	@Override
	public void tick() {
		refresh();
	}

	private void refresh() {
		boolean locked = ClientSorcererState.originChosen();
		boolean clans = Origins.canHaveClan(race);
		boolean vessel = race == Origins.VESSEL;
		boolean curse = race == Origins.AWAKENED_CURSE;
		for (int r = 0; r < raceButtons.length; r++) {
			raceButtons[r].setSelected(r == race);
			raceButtons[r].active = !locked;
		}
		for (int k = 0; k < clanButtons.length; k++) {
			clanButtons[k].visible = !curse && !vessel;
			clanButtons[k].setSelected(clans && k == clan);
			clanButtons[k].active = clans && !locked;
		}
		for (int vo = 0; vo < vesselButtons.length; vo++) {
			vesselButtons[vo].visible = vessel;
			vesselButtons[vo].setSelected(vessel && vo == vesselOrigin);
			vesselButtons[vo].active = vessel && !locked;
		}
		for (int o = 0; o < originButtons.length; o++) {
			originButtons[o].visible = curse;
			originButtons[o].setSelected(curse && o == origin);
			originButtons[o].active = curse && !locked;
		}
		confirm.active = !locked;
		boolean canPick = ClientSorcererState.canChooseDifficulty && !locked;
		int shownDiff = canPick ? difficultyPick : ClientSorcererState.difficulty;
		for (int i = 0; i < diffButtons.length; i++) {
			diffButtons[i].setSelected(i == shownDiff);
			diffButtons[i].active = canPick;
		}
		int shownClan = clans ? clan : vessel ? 200 + vesselOrigin : curse ? 100 + origin : -1;
		if (race == builtRace && shownClan == builtClan) {
			return;
		}
		builtRace = race;
		builtClan = shownClan;
		descScroll = 0;
		lines.clear();
		int w = descWidth() - 18;
		add(Component.translatable("race.sorcerers." + Origins.RACE_KEYS[race]).withColor(RACE_COLORS[race]), w);
		add(Component.translatable("race.sorcerers." + Origins.RACE_KEYS[race] + ".desc"), w);
		add(Component.translatable("screen.sorcerers.origin.start", startLine(race)).withColor(Ui.GOLD), w);
		lines.add(FormattedCharSequence.EMPTY);
		if (curse) {
			String key = Origins.originLangKey(race, origin);
			add(Component.translatable(key).withColor(CURSE_TYPE_COLORS[origin]), w);
			add(Component.translatable(key + ".desc"), w);
			String bonus = bonusLine(Origins.CURSE_TYPE_START[origin]);
			add((bonus.isEmpty() ? Component.translatable("screen.sorcerers.origin.origin_bonus_none")
					: Component.translatable("screen.sorcerers.origin.clan_bonus", bonus)).withColor(Ui.GOLD), w);
			add(Component.translatable(key + ".passive").withColor(CURSE_TYPE_COLORS[origin]), w);
			add(Component.translatable("screen.sorcerers.origin.pool", poolText(Origins.poolOf(race, origin))).withColor(Ui.GOLD), w);
			if (origin == Origins.CURSE_TYPE_NONE && Origins.HUMANITY_CHANCE > 0f) {
				add(Component.translatable("screen.sorcerers.origin.humanity_chance",
						Math.round(Origins.HUMANITY_CHANCE * 100)).withColor(0xFFB46BF2), w);
			}
		} else if (vessel) {
			String key = Origins.originLangKey(race, vesselOrigin);
			add(Component.translatable(key).withColor(VESSEL_ORIGIN_COLORS[vesselOrigin]), w);
			add(Component.translatable(key + ".desc"), w);
			String bonus = bonusLine(Origins.VESSEL_ORIGIN_START[vesselOrigin]);
			add((bonus.isEmpty() ? Component.translatable("screen.sorcerers.origin.origin_bonus_none")
					: Component.translatable("screen.sorcerers.origin.clan_bonus", bonus)).withColor(Ui.GOLD), w);
			add(Component.translatable(key + ".passive").withColor(VESSEL_ORIGIN_COLORS[vesselOrigin]), w);
			if (vesselOrigin == Origins.VESSEL_SUKUNA) {
				add(Component.translatable("screen.sorcerers.origin.innate",
						Component.translatable("innate.sorcerers." + Origins.INNATE_KEYS[Origins.SHRINE])).withColor(Ui.GOLD), w);
			} else {
				add(Component.translatable("screen.sorcerers.origin.pool", poolText(Origins.POOL_HUMAN)).withColor(Ui.GOLD), w);
			}
		} else if (clans) {
			add(Component.translatable("clan.sorcerers." + Origins.CLAN_KEYS[clan]).withColor(CLAN_COLORS[clan]), w);
			add(Component.translatable("clan.sorcerers." + Origins.CLAN_KEYS[clan] + ".desc"), w);
			String bonus = bonusLine(Origins.CLAN_START[clan]);
			add((bonus.isEmpty() ? Component.translatable("screen.sorcerers.origin.clan_bonus_none")
					: Component.translatable("screen.sorcerers.origin.clan_bonus", bonus)).withColor(Ui.GOLD), w);
			if (clan == Origins.CLAN_NONE) {
				add(Component.translatable("screen.sorcerers.origin.pool", poolText(Origins.POOL_HUMAN)).withColor(Ui.GOLD), w);
			} else {
				add(Component.translatable("clan.sorcerers." + Origins.CLAN_KEYS[clan] + ".passive").withColor(CLAN_COLORS[clan]), w);
			}
			byte innate = Origins.clanInnate(clan);
			if (innate >= 0) {
				add(Component.translatable("screen.sorcerers.origin.innate",
						Component.translatable("innate.sorcerers." + Origins.INNATE_KEYS[innate])).withColor(Ui.GOLD), w);
			}
		} else {
			add(Component.translatable("screen.sorcerers.origin.no_clan").withColor(Ui.TEXT_DIM), w);
		}
	}

	/** Nomes das técnicas inatas que podem sair no sorteio deste pool, separados por vírgula. */
	private static Component poolText(int pool) {
		net.minecraft.network.chat.MutableComponent text = Component.empty();
		boolean first = true;
		for (int i = 0; i < Origins.INNATE_COUNT; i++) {
			if (Origins.rollable(i, pool)) {
				if (!first) {
					text.append(", ");
				}
				text.append(Component.translatable("innate.sorcerers." + Origins.INNATE_KEYS[i]));
				first = false;
			}
		}
		return text;
	}

	/** "CTL +3 · PER +2" com o bônus do clã (vazio se não há). */
	private static String bonusLine(int[] start) {
		StringBuilder b = new StringBuilder();
		for (int a = 0; a < Attr.COUNT; a++) {
			int v = start[a];
			if (v > 0) {
				if (b.length() > 0) {
					b.append(" · ");
				}
				b.append(Attr.KEYS[a].toUpperCase()).append(" +").append(v);
			}
		}
		return b.toString();
	}

	/** "FOR 2 · RES 2 · ..." com os pontos iniciais da raça. */
	private static String startLine(int r) {
		StringBuilder b = new StringBuilder();
		for (int a = 0; a < Attr.COUNT; a++) {
			if (a > 0) {
				b.append(" · ");
			}
			b.append(Attr.KEYS[a].toUpperCase()).append(' ').append(Origins.RACE_START[r][a]);
		}
		return b.toString();
	}

	private int descX() {
		return left + 2 * COL_W + 40;
	}

	private int descWidth() {
		return W - (descX() - left) - 10;
	}

	private void add(Component text, int width) {
		lines.addAll(font.split(text, width));
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.screenFrame(g, left, top, W, H, HEADER_H);
		g.fill(left + 10, top + 9, left + 13, top + 19, Ui.CRIMSON);
		Ui.brushTitle(g, font, title, left + 18, top + 8, 1.25f, Ui.TEXT, Ui.CRIMSON_DARK);
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.origin.hint"), left + 14, top + HEADER_H + 4, 0.75f, Ui.TEXT_DIM, false);
		Ui.sectionTitle(g, font, Component.translatable("screen.sorcerers.origin.race"), left + 12, top + HEADER_H + 14, COL_W, Ui.GOLD);
		Ui.sectionTitle(g, font, Component.translatable(
				race == Origins.AWAKENED_CURSE ? "screen.sorcerers.origin.curse_origin"
				: race == Origins.VESSEL ? "screen.sorcerers.origin.vessel_origin"
				: "screen.sorcerers.origin.clan"), left + 22 + COL_W, top + HEADER_H + 14, COL_W, Ui.GOLD);
		int x = descX();
		int y = top + HEADER_H + 12;
		Ui.panel(g, x - 6, y - 2, descWidth() + 2, 128, Ui.BG_SOFT, Ui.BORDER, RACE_COLORS[race]);
		// Fase 6B: emblema do clã escolhido no canto do cabeçalho.
		if (Origins.canHaveClan(race) && ClanScreen.emblem(clan) != null) {
			g.blit(ClanScreen.emblem(clan), left + W - 32, top + 1, 26, 26, 0f, 0f, 32, 32, 32, 32);
		}
		y += 6;
		int maxScroll = Math.max(0, lines.size() - DESC_ROWS);
		descScroll = Math.min(descScroll, maxScroll);
		for (int i = descScroll; i < lines.size() && i < descScroll + DESC_ROWS; i++, y += 10) {
			g.drawString(font, lines.get(i), x, y, Ui.TEXT, false);
		}
		if (maxScroll > 0) {
			// Barra de rolagem à direita do painel + setas de "tem mais".
			int trackX = x + descWidth() - 9;
			int trackY = top + HEADER_H + 16;
			int trackH = DESC_ROWS * 10 - 2;
			g.fill(trackX, trackY, trackX + 3, trackY + trackH, 0x60FFFFFF);
			int thumbH = Math.max(10, trackH * DESC_ROWS / lines.size());
			int thumbY = trackY + (trackH - thumbH) * descScroll / maxScroll;
			g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, RACE_COLORS[race]);
			if (descScroll < maxScroll) {
				g.drawCenteredString(font, "▼", trackX - 6, trackY + trackH - 8, Ui.GOLD);
			}
			if (descScroll > 0) {
				g.drawCenteredString(font, "▲", trackX - 6, trackY, Ui.GOLD);
			}
		}
		drawChart(g, left + 12, top + 176, W - 24, mouseX, mouseY);
		g.drawString(font, Component.translatable("screen.sorcerers.origin.difficulty"), left + 12, top + DIFF_Y + 3, Ui.GOLD, false);
		boolean canPick = ClientSorcererState.canChooseDifficulty && !ClientSorcererState.originChosen();
		Ui.scaledText(g, font, Component.translatable(canPick ? "screen.sorcerers.origin.difficulty_warning"
				: "screen.sorcerers.origin.difficulty_locked"), left + 12, top + DIFF_Y + 18, 0.7f,
				canPick ? 0xFFFFC85A : Ui.TEXT_DIM, false);
		if (ClientSorcererState.originChosen()) {
			g.drawString(font, Component.translatable("screen.sorcerers.origin.locked"), left + 12, top + H - 20, Ui.RED, false);
		} else {
			g.drawString(font, Component.translatable("screen.sorcerers.origin.permanent"), left + 12, top + H - 20, Ui.TEXT_DIM, false);
		}
	}

	/** Gráfico de barras: 6 grupos (atributos) × 4 barras (raças). */
	/** Clã mostrado no gráfico: o do botão sob o mouse (prévia), senão o escolhido. */
	private int chartClan() {
		for (int k = 0; k < clanButtons.length; k++) {
			if (clanButtons[k] != null && clanButtons[k].visible && clanButtons[k].isHovered()) {
				return k;
			}
		}
		return clan;
	}

	private void drawChart(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
		int h = CHART_H + 40;
		Ui.panel(g, x, y, w, h, Ui.BG_SOFT, Ui.BORDER, Ui.CRIMSON);
		Ui.sectionTitle(g, font, chartTitle, x + 6, y + 5, w / 2, Ui.TEXT);
		// Legenda: categorias e raças.
		int lx = x + w - 6;
		for (int c = 2; c >= 0; c--) {
			float tw = font.width(legend[c]) * 0.7f;
			lx -= Math.round(tw) + 12;
			g.fill(lx, y + 6, lx + 6, y + 12, c == 0 ? Ui.GOLD : c == 1 ? Ui.CURSED_BLUE : 0xFF6E6876);
			Ui.scaledText(g, font, legend[c], lx + 8, y + 6.5f, 0.7f, Ui.TEXT_DIM, false);
		}
		int baseY = y + 18 + CHART_H;
		g.fill(x + 6, baseY, x + w - 6, baseY + 1, 0x805C2C3A);
		int groupW = (w - 12) / Attr.COUNT;
		int barsW = Origins.RACE_COUNT * (BAR_W + BAR_GAP) - BAR_GAP;
		hoverRace = -1;
		hoverAttr = -1;
		for (int a = 0; a < Attr.COUNT; a++) {
			int gx = x + 6 + a * groupW + (groupW - barsW) / 2;
			for (int r = 0; r < Origins.RACE_COUNT; r++) {
				int bx = gx + r * (BAR_W + BAR_GAP);
				float value = r == Origins.AWAKENED_CURSE ? CURSE_VALUE[origin][a]
						: r == Origins.VESSEL ? VESSEL_VALUE[vesselOrigin][a] : VALUE[chartClan()][r][a];
				int bh = Math.max(1, Math.round(value / maxValue * CHART_H));
				int color;
				if (r == race) {
					float m = Origins.attrMultiplier(r, true, a);
					color = value == 0f ? 0xFF3A3440 : m >= MAIN ? Ui.GOLD : m >= 1f ? Ui.CURSED_BLUE : 0xFF6E6876;
				} else {
					color = Ui.alpha(RACE_COLORS[r], 0x48);
				}
				g.fillGradient(bx, baseY - bh, bx + BAR_W, baseY, color, Ui.lerpColor(color, 0xFF0B0B10, 0.45f));
				if (r == race) {
					Ui.border(g, bx - 1, baseY - bh - 1, BAR_W + 2, bh + 1, 0xFFFFFFFF);
					String mt = MULT_TEXT[r][a];
					float mw = font.width(mt) * 0.55f;
					Ui.scaledText(g, font, mt, bx + (BAR_W - mw) / 2f, baseY - bh - 7, 0.55f, color | 0xFF000000, true);
				} else {
					g.fill(bx, baseY - bh, bx + BAR_W, baseY - bh + 1, RACE_COLORS[r]);
				}
				if (mouseX >= bx && mouseX < bx + BAR_W && mouseY >= baseY - CHART_H && mouseY < baseY) {
					hoverRace = r;
					hoverAttr = a;
				}
			}
			float tw = font.width(attrTags[a]) * 0.8f;
			Ui.scaledText(g, font, attrTags[a], gx + (barsW - tw) / 2f, baseY + 4, 0.8f, ATTR_COLORS[a], false);
		}
		// Raças na ordem das barras.
		int rx = x + 8;
		int ry = baseY + 14;
		for (int r = 0; r < Origins.RACE_COUNT; r++) {
			g.fill(rx, ry + 1, rx + 5, ry + 6, RACE_COLORS[r]);
			float nw = font.width(raceNames[r]) * 0.7f;
			Ui.scaledText(g, font, raceNames[r], rx + 8, ry, 0.7f, r == race ? Ui.TEXT : Ui.TEXT_DIM, false);
			rx += 14 + Math.round(nw);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		for (int i = 0; i < diffButtons.length; i++) {
			if (diffButtons[i].isHovered()) {
				g.renderTooltip(font, font.split(Component.translatable("difficulty.sorcerers." + Difficulty.KEYS[i] + ".desc"), 220),
						mouseX, mouseY);
			}
		}
		if (hoverRace >= 0) {
			g.renderTooltip(font, Component.translatable("screen.sorcerers.origin.chart.tip", raceNames[hoverRace],
					Component.translatable("attribute.sorcerers." + Attr.KEYS[hoverAttr] + ".name"),
					Origins.RACE_START[hoverRace][hoverAttr] + (Origins.canHaveClan(hoverRace) ? Origins.CLAN_START[clan][hoverAttr]
						: hoverRace == Origins.VESSEL ? Origins.VESSEL_ORIGIN_START[vesselOrigin][hoverAttr]
						: hoverRace == Origins.AWAKENED_CURSE ? Origins.CURSE_TYPE_START[origin][hoverAttr] : 0), MULT_TEXT[hoverRace][hoverAttr]), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int x = descX() - 6;
		int y = top + HEADER_H + 10;
		if (mouseX >= x && mouseX < x + descWidth() + 2 && mouseY >= y && mouseY < y + 128) {
			int max = Math.max(0, lines.size() - DESC_ROWS);
			descScroll = Math.max(0, Math.min(max, descScroll - (int) Math.signum(scrollY) * 2));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
