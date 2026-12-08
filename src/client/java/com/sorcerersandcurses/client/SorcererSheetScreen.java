package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.AttrFormulas;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.Stamina;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Ficha do Feiticeiro (tecla K).
 *
 * Três colunas: retrato e progresso | atributos com distribuição em lote | estatísticas derivadas.
 * Widgets montados uma vez em init(); textos refeitos só quando a ficha, a vida ou a armadura mudam.
 */
public final class SorcererSheetScreen extends SorcererTabs {

	private static final int LEFT_W = 112;
	private static final int MID_W = 170;
	private static final int RIGHT_W = 146;
	private static final int ROW_H = 19;

	/** Cor de cada atributo, na ordem de Attr. */
	private static final int[] ATTR_COLORS = {0xFFE5484D, 0xFFF0913A, 0xFF46C46B, 0xFF9B6BF2, 0xFF4AA8F0, 0xFFE8C547};
	private static final int[] BOX_COLORS = {0xFFE5484D, 0xFFF0913A, 0xFF4AA8F0, 0xFFE8C547};

	private static final Component TXT_KEYS = Component.translatable("screen.sorcerers.keys");
	private static final Component TXT_ATTRIBUTES = Component.translatable("screen.sorcerers.attributes");
	private static final Component TXT_STATS = Component.translatable("screen.sorcerers.stats");
	private static final Component TXT_COL_ATTR = Component.translatable("screen.sorcerers.col.attr");
	private static final Component TXT_COL_VALUE = Component.translatable("screen.sorcerers.col.value");
	private static final Component TXT_PROTOCOL = Component.translatable("screen.sorcerers.protocol_mismatch");

	/** Condições mostradas na Ficha: bit de estado, chave de idioma e cor, na ordem de exibição. */
	private static final int[] COND_BITS = {EnergyLogic.STATE_REINFORCING, EnergyLogic.STATE_RCT,
			EnergyLogic.STATE_RCT_BURNOUT, EnergyLogic.STATE_SIMPLE_DOMAIN, EnergyLogic.STATE_DOMAIN, EnergyLogic.STATE_BLOCKING,
			EnergyLogic.STATE_GUARD_BROKEN, EnergyLogic.STATE_FOCUS,
			EnergyLogic.STATE_FIST_PRIMED, EnergyLogic.STATE_CONCENTRATING, EnergyLogic.STATE_OVERLOADED,
			EnergyLogic.STATE_REGEN_PENALTY, EnergyLogic.STATE_IN_COMBAT};
	private static final String[] COND_KEYS = {"reinforce", "rct", "rct_burnout", "simple_domain", "domain", "block", "guard_broken", "focus", "fist",
			"concentrate", "overload", "regen_penalty", "combat"};
	private static final int[] COND_COLORS = {0xFF2A9FC9, 0xFF42C984, 0xFFE6B84A, 0xFF56BFE6, 0xFFB05AE6, 0xFF8A9BB8, 0xFFB4402A, 0xFFE5484D,
			0xFFC9A227, 0xFF7A5BD6, 0xFFB42828, 0xFFB4642A, 0xFF9C6B6B};
	private static final int COND_COUNT = COND_BITS.length;
	private static final Component TXT_CONDITIONS = Component.translatable("screen.sorcerers.conditions");
	private static final Component TXT_NO_CONDITIONS = Component.translatable("screen.sorcerers.conditions.none");

	private static final int MODE_POINTS = 0;
	private static final int MODE_TP = 1;
	/** Lembrados entre aberturas da Ficha. */
	private static int mode = MODE_POINTS;
	private static int bulkIndex = 0;

	private final FlatButton[] plusButtons = new FlatButton[Attr.COUNT];
	private final FlatButton[] modeButtons = new FlatButton[2];
	private final FlatButton[] bulkButtons = new FlatButton[ActionPayload.BULK_AMOUNTS.length];

	// Textos em cache
	private final Component[] attrNames = new Component[Attr.COUNT];
	private final Component[] attrTags = new Component[Attr.COUNT];
	private final String[] attrValues = new String[Attr.COUNT];
	private final String[] attrEffective = new String[Attr.COUNT];
	/** "+N" dourado dos pontos do reforço em cada atributo ("" sem reforço). */
	private final String[] attrBonus = new String[Attr.COUNT];
	private final Component[] condLabels = new Component[COND_COUNT];
	@SuppressWarnings("unchecked")
	private final List<Component>[] condTooltips = new List[COND_COUNT];
	private String reinforceTotalText = "";
	private int builtState = -1;
	private int builtReinforceMastery = -1;
	@SuppressWarnings("unchecked")
	private final List<Component>[] attrTooltips = new List[Attr.COUNT];
	private final Component[] boxTitles = new Component[4];
	private final Component[][] statLabels = new Component[4][3];
	private final String[][] statValues = new String[4][3];
	private Component headerName = Component.empty();
	private Component headerSub = Component.empty();
	private String chipPoints = "";
	private String chipTp = "";
	private Component availableLine = Component.empty();
	private Component xpLine = Component.empty();
	private Component gradeLine = Component.empty();
	private float xpProgress;
	private Component fameLine = Component.empty();
	private int fameColor = 0xFF9A93A8;
	private Component yenLine = Component.empty();
	/** Fase Final: dificuldade do mundo e tempo de campanha (refeito só quando o segundo muda). */
	private Component difficultyLine = Component.empty();
	private int difficultyColor = Ui.TEXT_DIM;
	private Component campaignLine = Component.empty();
	private long campaignShownSec = -1;
	/** Escala das duas linhas do rodapé da coluna esquerda: 0,75 ou menos para caber em LEFT_W (ex.: 100:00:00). */
	private float difficultyScale = FOOT_SCALE;
	private float campaignScale = FOOT_SCALE;
	private static final float FOOT_SCALE = 0.75f;
	/** Linhas próprias entre a barra de Karma e os botões Clãs/Codex/Opções (H - 34). */
	private static final int DIFFICULTY_ROW = 50;
	private static final int CAMPAIGN_ROW = 42;
	private List<Component> fameTooltip = List.of();
	private Component karmaTierLabel = Component.empty();
	private int karmaTierColor = 0xFFC8C2D0;
	private List<Component> karmaTooltip = List.of();
	private static final Component TXT_KARMA_ZERO = Component.literal("0");
	private static final Component TXT_KARMA_MAX = Component.literal("100");
	private static final Component TXT_KARMA_CURSE = Component.translatable("screen.sorcerers.karma.curse");
	private static final int KARMA_BAR_STEPS = 28;
	private static final int[] KARMA_BAR_COLORS = new int[KARMA_BAR_STEPS];
	static {
		for (int i = 0; i < KARMA_BAR_STEPS; i++) {
			float t = i / (float) (KARMA_BAR_STEPS - 1);
			KARMA_BAR_COLORS[i] = t < 0.5f
					? Ui.lerpColor(0xFFD93030, 0xFF8A8890, t * 2f)
					: Ui.lerpColor(0xFF8A8890, 0xFF34D96A, (t - 0.5f) * 2f);
		}
	}

	private int builtVersion = -1;
	private float builtMaxHealth = -1f;
	private int builtArmor = -1;
	private int builtMode = -1;
	/** Multiplicador da raça em cada atributo ("×1,25"; "" quando é 1) e a cor dele. */
	private final String[] attrMult = new String[Attr.COUNT];
	private final int[] attrMultColor = new int[Attr.COUNT];

	public SorcererSheetScreen() {
		this(true);
	}

	public SorcererSheetScreen(boolean animate) {
		super(Component.translatable("screen.sorcerers.sheet"), TAB_SHEET, animate);
	}

	@Override
	protected void initContent() {

		for (int i = 0; i < Attr.COUNT; i++) {
			attrNames[i] = Component.translatable("attribute.sorcerers." + Attr.KEYS[i] + ".name");
			attrTags[i] = Component.translatable("attribute.sorcerers." + Attr.KEYS[i]);
			attrTooltips[i] = List.of(
					Component.translatable("attribute.sorcerers." + Attr.KEYS[i] + ".name").withColor(ATTR_COLORS[i]),
					Component.translatable("attribute.sorcerers." + Attr.KEYS[i] + ".desc").withColor(0xFFB0B8C8));
		}
		for (int b = 0; b < 4; b++) {
			boxTitles[b] = Component.translatable("screen.sorcerers.box." + b);
			for (int l = 0; l < 3; l++) {
				statLabels[b][l] = Component.translatable("screen.sorcerers.stat." + b + "." + l);
			}
		}

		int midX = left + 8 + LEFT_W + 10;
		int y = top + HEADER_H + 8 + 12;
		int half = (MID_W - 4) / 2;
		modeButtons[MODE_POINTS] = addRenderableWidget(new FlatButton(midX, y, half, 14,
				Component.translatable("screen.sorcerers.mode.points"), Ui.ACCENT, () -> setMode(MODE_POINTS)));
		modeButtons[MODE_TP] = addRenderableWidget(new FlatButton(midX + half + 4, y, half, 14,
				Component.translatable("screen.sorcerers.mode.tp"), Ui.GOLD, () -> setMode(MODE_TP)));

		y += 17;
		int bw = (MID_W - 3 * 3) / 4;
		for (int m = 0; m < bulkButtons.length; m++) {
			final int index = m;
			int amount = ActionPayload.BULK_AMOUNTS[m];
			Component label = amount == 0 ? Component.translatable("screen.sorcerers.bulk.max") : Component.literal("+" + amount);
			bulkButtons[m] = addRenderableWidget(new FlatButton(midX + m * (bw + 3), y, bw, 13, label, Ui.ACCENT,
					() -> bulkIndex = index));
		}

		int rowsY = rowsTop();
		for (int i = 0; i < Attr.COUNT; i++) {
			final int attr = i;
			plusButtons[i] = addRenderableWidget(new FlatButton(midX + MID_W - 15, rowsY + i * ROW_H + 1, 15, 15,
					Component.literal("+"), ATTR_COLORS[i], () -> spend(attr)));
		}

		// Fase 6B: Clãs e Opções na coluna esquerda (fora do cabeçalho, que já tem título, chips e nome).
		addRenderableWidget(new FlatButton(left + 8, top + H - 34, 36, 14,
				Component.translatable("screen.sorcerers.clans.open"), 0xFFE8C547,
				() -> minecraft.setScreen(new ClanScreen(this))));
		addRenderableWidget(new FlatButton(left + 46, top + H - 34, 36, 14,
				Component.translatable("screen.sorcerers.codex.open"), 0xFFC8102E,
				() -> minecraft.setScreen(new CodexScreen(this))));
		addRenderableWidget(new FlatButton(left + 84, top + H - 34, 36, 14,
				Component.translatable("screen.sorcerers.settings.open"), 0xFF9A93A8,
				() -> minecraft.setScreen(new ClientSettingsScreen(this))));
		builtVersion = -1;
		refresh();
	}

	private int rowsTop() {
		return top + HEADER_H + 8 + 66;
	}

	private void setMode(int newMode) {
		mode = newMode;
	}

	private void spend(int attr) {
		ActionPayload payload = mode == MODE_TP ? ActionPayload.BUY[attr][bulkIndex] : ActionPayload.ALLOCATE[attr][bulkIndex];
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(payload);
		}
	}

	private float fitScale(Component line) {
		int w = font.width(line);
		return w <= 0 ? FOOT_SCALE : Math.min(FOOT_SCALE, LEFT_W / (float) w);
	}

	@Override
	public void tick() {
		refresh();
		long sec = ClientSorcererState.campaignTicks / 20L;
		if (sec != campaignShownSec) {
			campaignShownSec = sec;
			campaignLine = Component.translatable("screen.sorcerers.sheet.campaign",
					String.format("%02d:%02d:%02d", sec / 3600L, (sec / 60L) % 60L, sec % 60L));
			campaignScale = fitScale(campaignLine);
		}
	}

	/** Refaz textos só quando algo exibido mudou. */
	private void refresh() {
		LocalPlayer player = minecraft != null ? minecraft.player : null;
		float maxHealth = player != null ? player.getMaxHealth() : 20f;
		int armor = player != null ? player.getArmorValue() : 0;

		for (int m = 0; m < bulkButtons.length; m++) {
			bulkButtons[m].setSelected(m == bulkIndex);
		}
		modeButtons[MODE_POINTS].setSelected(mode == MODE_POINTS);
		modeButtons[MODE_TP].setSelected(mode == MODE_TP);

		int cost = Progression.tpCostForNext(ClientSorcererState.purchasedPoints);
		int affordable = Progression.affordablePoints(ClientSorcererState.trainingPoints, ClientSorcererState.purchasedPoints);
		boolean canSpend = mode == MODE_TP ? affordable > 0 : ClientSorcererState.unspentPoints > 0;
		for (int i = 0; i < Attr.COUNT; i++) {
			plusButtons[i].active = canSpend;
			plusButtons[i].setAccent(mode == MODE_TP ? Ui.GOLD : ATTR_COLORS[i]);
		}

		int state = ClientSorcererState.state;
		int reinforceMastery = ClientSorcererState.masteryLevel(Techniques.REINFORCE);
		if (builtVersion == ClientSorcererState.sheetVersion && builtMaxHealth == maxHealth && builtArmor == armor
				&& builtMode == mode && builtState == state && builtReinforceMastery == reinforceMastery) {
			return;
		}
		builtVersion = ClientSorcererState.sheetVersion;
		builtMaxHealth = maxHealth;
		builtArmor = armor;
		builtMode = mode;
		builtState = state;
		builtReinforceMastery = reinforceMastery;

		// Reforço: pontos temporários em FOR/RES/AGI, somados antes do retorno decrescente (igual ao servidor).
		int bonus = ClientSorcererState.reinforceAttrBonus();
		float[] eff = new float[Attr.COUNT];
		boolean chosen = ClientSorcererState.originChosen();
		for (int i = 0; i < Attr.COUNT; i++) {
			int points = ClientSorcererState.attributes[i];
			int extra = Techniques.reinforcedAttr(i) ? bonus : 0;
			float mult = Origins.attrMultiplier(ClientSorcererState.race, chosen, i);
			eff[i] = Progression.effective(points + extra) * mult;
			attrValues[i] = Integer.toString(points);
			attrEffective[i] = Math.abs(eff[i] - (points + extra)) >= 0.5f ? String.format("≈%.0f", eff[i]) : "";
			attrBonus[i] = extra > 0 ? "+" + extra : "";
			attrMult[i] = Math.abs(mult - 1f) < 1e-4f ? "" : String.format("×%.2f", mult);
			attrMultColor[i] = mult > 1f ? Ui.GOLD : 0xFF8A8494;
		}
		reinforceTotalText = "+" + bonus * 3;
		buildConditions(bonus, eff);

		String name = player != null ? player.getGameProfile().getName() : "";
		int level = ClientSorcererState.level;
		headerName = Component.translatable("screen.sorcerers.header.name", name, level);
		Component grade = Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(ClientSorcererState.grade)]);
		headerSub = Component.translatable("screen.sorcerers.header.sub",
				Component.translatable("race.sorcerers." + Origins.key(Origins.RACE_KEYS, ClientSorcererState.race)),
				Component.translatable(Origins.originLangKey(ClientSorcererState.race, ClientSorcererState.clan)),
				Component.translatable("class.sorcerers." + Origins.key(Origins.CLASS_KEYS, ClientSorcererState.sorcererClass)),
				grade);
		chipPoints = Integer.toString(ClientSorcererState.unspentPoints);
		chipTp = Integer.toString(ClientSorcererState.trainingPoints);
		yenLine = Component.translatable("screen.sorcerers.sheet.yen", ClientSorcererState.yen);
		int diff = com.sorcerersandcurses.logic.Difficulty.clamp(ClientSorcererState.difficulty);
		difficultyColor = com.sorcerersandcurses.logic.Difficulty.COLORS[diff];
		difficultyLine = Component.translatable("screen.sorcerers.sheet.difficulty",
				Component.translatable("difficulty.sorcerers." + com.sorcerersandcurses.logic.Difficulty.KEYS[diff]));
		difficultyScale = fitScale(difficultyLine);

		availableLine = mode == MODE_TP
				? Component.translatable("screen.sorcerers.available.tp", cost, affordable)
				: Component.translatable("screen.sorcerers.available.points", ClientSorcererState.unspentPoints,
						Quests.storyPointsFor(ClientQuestState.done));

		int next = Progression.xpToNext(level);
		xpProgress = next > 0 ? Math.min(1f, ClientSorcererState.xp / (float) next) : 1f;
		xpLine = next > 0
				? Component.translatable("screen.sorcerers.xp", ClientSorcererState.xp, next)
				: Component.translatable("screen.sorcerers.xp_max");
		int nextGrade = Grade.clamp(ClientSorcererState.grade + 1);
		gradeLine = nextGrade > ClientSorcererState.grade
				? Component.translatable("screen.sorcerers.next_exam", Grade.minLevel(nextGrade))
				: Component.translatable("screen.sorcerers.top_grade");

		// Reconhecimento (Fama) e Karma.
		int fRank = Fame.rank(ClientSorcererState.fame);
		fameColor = Fame.RANK_COLORS[fRank];
		Component fRankName = Component.translatable("fame.sorcerers." + Fame.RANK_KEYS[fRank]);
		fameLine = Component.translatable("screen.sorcerers.fame", ClientSorcererState.fame, fRankName);
		int nextFame = Fame.nextThreshold(ClientSorcererState.fame);
		Component perkLine = Component.translatable(fRank >= 4 ? "screen.sorcerers.fame.perk_high"
				: fRank >= 2 ? "screen.sorcerers.fame.perk_mid" : "screen.sorcerers.fame.perk_none").withColor(0xFF9FE3FF);
		fameTooltip = nextFame > 0
				? List.of(
						Component.translatable("screen.sorcerers.fame.title", fRankName).withColor(fameColor),
						Component.translatable("screen.sorcerers.fame.next", ClientSorcererState.fame, nextFame).withColor(0xFFB0B8C8),
						perkLine)
				: List.of(
						Component.translatable("screen.sorcerers.fame.title", fRankName).withColor(fameColor),
						Component.translatable("screen.sorcerers.fame.max", ClientSorcererState.fame).withColor(0xFFB0B8C8),
						perkLine);

		int kTier = Karma.tier(ClientSorcererState.karma);
		karmaTierColor = Karma.TIER_COLORS[kTier];
		String kKey = "karma.sorcerers." + Karma.TIER_KEYS[kTier];
		karmaTierLabel = Component.translatable(kKey);
		karmaTooltip = List.of(
				Component.translatable("screen.sorcerers.karma.title", karmaTierLabel, ClientSorcererState.karma).withColor(karmaTierColor),
				Component.translatable(kKey + ".desc").withColor(0xFFB0B8C8));

		// Estatísticas: mesmas fórmulas do servidor (AttrFormulas / EnergyLogic).
		float maxEnergy = (100f + 12f * eff[Attr.RSV]) * (chosen ? Origins.reserveMultiplier(ClientSorcererState.race) : 1f);
		float costReduction = ClientSorcererState.costReductionBp() / 100f;
		float regen = maxEnergy * (EnergyLogic.REGEN_OUT_OF_COMBAT_BP / 10000f) * (1f + eff[Attr.CTL] * 0.005f);
		statValues[0][0] = String.format("%.1f", 1.0 + eff[Attr.FOR] * AttrFormulas.FOR_ATTACK_DAMAGE);
		statValues[0][1] = String.format("+%.0f%%", eff[Attr.AGI] * AttrFormulas.AGI_ATTACK_SPEED * 100);
		statValues[0][2] = String.format("+%.2f", eff[Attr.FOR] * AttrFormulas.FOR_KNOCKBACK);
		statValues[1][0] = String.format("%.1f", maxHealth);
		statValues[1][1] = Integer.toString(armor);
		statValues[1][2] = String.format("%.2f/s", AttrFormulas.healthRegenPerSecond(eff[Attr.RES]));
		statValues[2][0] = String.format("%.0f", maxEnergy);
		statValues[2][1] = String.format("%.1f/s", regen);
		statValues[2][2] = String.format("-%.0f%%", costReduction);
		statValues[3][0] = String.format("%.1f%%", Math.min(50f, eff[Attr.PER] * 0.2f));
		statValues[3][1] = String.format("+%.0f%%", eff[Attr.AGI] * AttrFormulas.AGI_SPEED * 100);
		statValues[3][2] = String.format("%.0f", Stamina.max(eff[Attr.AGI], eff[Attr.RES]) / 100f);
	}

	/** Rótulos e tooltips das condições (só quando o estado ou os valores mudam). */
	private void buildConditions(int bonus, float[] eff) {
		for (int c = 0; c < COND_COUNT; c++) {
			String key = "condition.sorcerers." + COND_KEYS[c];
			condLabels[c] = Component.translatable(key);
			Component name = Component.translatable(key + ".name").withColor(COND_COLORS[c]);
			Component desc;
			int bit = COND_BITS[c];
			if (bit == EnergyLogic.STATE_REINFORCING) {
				int level = ClientSorcererState.masteryLevel(Techniques.REINFORCE);
				desc = Component.translatable(key + ".desc", bonus, bonus * 3,
						Math.round(Techniques.reinforceBonus(level) * 100),
						Math.round((1f - EnergyLogic.REINFORCE_DAMAGE_TAKEN) * 100));
			} else if (bit == EnergyLogic.STATE_BLOCKING) {
				desc = Component.translatable(key + ".desc", Math.round(Techniques.blockReduction(eff[Attr.RES]) * 100),
						Math.round(Techniques.BLOCK_CAP * 100), Techniques.BLOCK_HIT_COST / 100);
			} else {
				desc = Component.translatable(key + ".desc");
			}
			condTooltips[c] = List.of(name, desc.copy().withColor(0xFFB0B8C8));
		}
	}

	@Override
	protected void drawPanels(GuiGraphics g) {
		int bodyY = top + HEADER_H + 8;
		int leftX = left + 8;
		Ui.panel(g, leftX, bodyY, LEFT_W, 102, Ui.BG_SOFT, Ui.BORDER, 0);
		int midX = leftX + LEFT_W + 10;
		int rightX = midX + MID_W + 10;
		// Linhas alternadas dos atributos
		int rowsY = rowsTop();
		for (int i = 0; i < Attr.COUNT; i++) {
			int ry = rowsY + i * ROW_H;
			g.fill(midX, ry, midX + MID_W, ry + ROW_H - 2, (i & 1) == 0 ? 0x26C8102E : 0x12FFFFFF);
		}
		// Caixas de estatísticas
		int boxH = 44;
		for (int b = 0; b < 4; b++) {
			Ui.panel(g, rightX, bodyY + 14 + b * (boxH + 4), RIGHT_W, boxH, Ui.BG_SOFT, Ui.BORDER, BOX_COLORS[b]);
		}
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// ---------- Cabeçalho ----------
		int hx = left + 8;

		g.drawString(font, headerName, left + W - 10 - font.width(headerName), top + 5, Ui.ACCENT, true);
		Ui.scaledText(g, font, headerSub, left + W - 10 - font.width(headerSub) * 0.75f, top + 17, 0.75f, Ui.TEXT_DIM, false);
		// Chips logo depois do título, sem disputar espaço com o nome.
		int chipX = hx + 14 + Math.round(font.width(title) * 1.25f);
		chipX = chip(g, "PTS", chipPoints, chipX, top + 8, Ui.ACCENT);
		chip(g, "TP", chipTp, chipX + 4, top + 8, Ui.GOLD);

		int bodyY = top + HEADER_H + 8;
		int leftX = left + 8;
		int midX = leftX + LEFT_W + 10;
		int rightX = midX + MID_W + 10;

		// ---------- Coluna esquerda: retrato, progresso, Fama e Karma ----------
		if (minecraft != null && minecraft.player != null) {
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, leftX + 1, bodyY + 1, leftX + LEFT_W - 1,
					bodyY + 101, 40, 0.0625f, mouseX, mouseY, minecraft.player);
		}
		int py = bodyY + 106;
		g.drawString(font, xpLine, leftX, py, Ui.TEXT, false);
		py += 10;
		g.fill(leftX, py, leftX + LEFT_W, py + 4, 0xFF1C2232);
		g.fillGradient(leftX, py, leftX + Math.round(LEFT_W * xpProgress), py + 4, 0xFF9CF59A, 0xFF3FAF5A);
		py += 8;
		Ui.scaledText(g, font, gradeLine, leftX, py, 0.75f, Ui.TEXT_DIM, false);
		py += 10;

		// Reconhecimento (Fama) e Ienes (¥)
		int fameY = py;
		Ui.scaledText(g, font, fameLine, leftX, fameY, 0.8f, fameColor, false);
		boolean hoverFame = mouseX >= leftX && mouseX < leftX + LEFT_W && mouseY >= fameY && mouseY < fameY + 10;
		py += 10;
		Ui.scaledText(g, font, yenLine, leftX, py, 0.8f, 0xFF7BE88F, false);
		py += 11;

		// Barra de Karma (só para feiticeiros)
		boolean hoverKarma = false;
		if (Karma.applies(ClientSorcererState.race, ClientSorcererState.originChosen())) {
			int karmaTop = py;
			g.drawCenteredString(font, karmaTierLabel, leftX + LEFT_W / 2, py, karmaTierColor);
			py += 10;
			Ui.scaledText(g, font, TXT_KARMA_ZERO, leftX, py, 0.75f, 0xFFE05A5A, false);
			float maxW = font.width(TXT_KARMA_MAX) * 0.75f;
			Ui.scaledText(g, font, TXT_KARMA_MAX, leftX + LEFT_W - maxW, py, 0.75f, 0xFF5AE08A, false);
			py += 8;
			int barH = 8;
			for (int s = 0; s < KARMA_BAR_STEPS; s++) {
				int sx0 = leftX + s * LEFT_W / KARMA_BAR_STEPS;
				int sx1 = leftX + (s + 1) * LEFT_W / KARMA_BAR_STEPS;
				g.fill(sx0, py, sx1, py + barH, KARMA_BAR_COLORS[s]);
			}
			Ui.border(g, leftX, py, LEFT_W, barH, 0xFF2B2433);
			int markerX = leftX + 1 + Math.round((ClientSorcererState.karma / 100f) * (LEFT_W - 4));
			g.fill(markerX - 1, py - 2, markerX + 3, py + barH + 2, 0xFF14101A);
			g.fill(markerX, py - 1, markerX + 2, py + barH + 1, 0xFFB8BDC7);
			hoverKarma = mouseX >= leftX && mouseX < leftX + LEFT_W && mouseY >= karmaTop && mouseY < py + barH + 3;
		} else if (ClientSorcererState.originChosen()) {
			Ui.scaledText(g, font, TXT_KARMA_CURSE, leftX, py + 4, 0.75f, Ui.TEXT_DIM, false);
		}
		Ui.scaledText(g, font, difficultyLine, leftX, top + H - DIFFICULTY_ROW, difficultyScale, difficultyColor, false);
		Ui.scaledText(g, font, campaignLine, leftX, top + H - CAMPAIGN_ROW, campaignScale, Ui.TEXT_DIM, false);
		Ui.scaledText(g, font, TXT_KEYS, leftX, top + H - 15, 0.75f, Ui.TEXT_DIM, false);

		// ---------- Coluna do meio: atributos ----------
		Ui.sectionTitle(g, font, TXT_ATTRIBUTES, midX, bodyY, MID_W, Ui.ACCENT);
		g.drawString(font, availableLine, midX, bodyY + 48, mode == MODE_TP ? Ui.GOLD : Ui.TEXT, false);
		int rowsY = rowsTop();
		Ui.scaledText(g, font, TXT_COL_ATTR, midX + 2, rowsY - 9, 0.75f, Ui.TEXT_DIM, false);
		Ui.scaledText(g, font, TXT_COL_VALUE, midX + MID_W - 60, rowsY - 9, 0.75f, Ui.TEXT_DIM, false);
		int hovered = -1;
		for (int i = 0; i < Attr.COUNT; i++) {
			int ry = rowsY + i * ROW_H;
			int color = ATTR_COLORS[i];
			// Etiqueta colorida (FOR, RES...)
			g.fill(midX + 3, ry + 3, midX + 27, ry + 14, (color & 0x00FFFFFF) | 0x55000000);
			Ui.border(g, midX + 3, ry + 3, 24, 11, color);
			g.drawCenteredString(font, attrTags[i], midX + 15, ry + 5, 0xFFFFFFFF);
			g.drawString(font, attrNames[i], midX + 31, ry + 5, color, false);
			String value = attrValues[i];
			int valueX = midX + MID_W - 22 - font.width(value);
			g.drawString(font, value, valueX, ry + 5, Ui.TEXT, true);
			float leftOfValue = valueX - 3;
			if (!attrBonus[i].isEmpty()) {
				// Pontos do reforço, em dourado, à esquerda do valor.
				float bw = font.width(attrBonus[i]) * 0.75f;
				Ui.scaledText(g, font, attrBonus[i], leftOfValue - bw, ry + 6, 0.75f, Ui.GOLD, true);
				leftOfValue -= bw + 3;
			}
			if (!attrMult[i].isEmpty()) {
				// Escalonamento da raça: dourado quando favorece, cinza quando atrapalha.
				float mw = font.width(attrMult[i]) * 0.65f;
				Ui.scaledText(g, font, attrMult[i], leftOfValue - mw, ry + 7, 0.65f, attrMultColor[i], false);
				leftOfValue -= mw + 3;
			}
			if (!attrEffective[i].isEmpty()) {
				// Valor efetivo (retorno decrescente) em letra menor, encostado à esquerda do valor.
				float effW = font.width(attrEffective[i]) * 0.7f;
				Ui.scaledText(g, font, attrEffective[i], leftOfValue - effW, ry + 6.5f, 0.7f, Ui.TEXT_DIM, false);
			}
			if (mouseX >= midX && mouseX < midX + MID_W - 17 && mouseY >= ry && mouseY < ry + ROW_H - 2) {
				hovered = i;
			}
		}

		// ---------- Coluna direita: estatísticas ----------
		Ui.sectionTitle(g, font, TXT_STATS, rightX, bodyY, RIGHT_W, Ui.ACCENT);
		int boxH = 44;
		for (int b = 0; b < 4; b++) {
			int by = bodyY + 14 + b * (boxH + 4);
			g.drawString(font, boxTitles[b], rightX + 5, by + 5, BOX_COLORS[b], true);
			for (int l = 0; l < 3; l++) {
				int ly = by + 16 + l * 9;
				Ui.scaledText(g, font, statLabels[b][l], rightX + 6, ly, 0.75f, Ui.TEXT_DIM, false);
				String v = statValues[b][l];
				float vw = font.width(v) * 0.75f;
				Ui.scaledText(g, font, v, rightX + RIGHT_W - 6 - vw, ly, 0.75f, Ui.TEXT, false);
			}
		}

		// ---------- Condições ativas (abaixo dos atributos) ----------
		int condY = rowsY + Attr.COUNT * ROW_H + 4;
		Ui.sectionTitle(g, font, TXT_CONDITIONS, midX, condY, MID_W, Ui.TEXT_DIM);
		int hoveredCond = drawConditions(g, midX, condY + 12, mouseX, mouseY);

		if (hovered >= 0) {
			tooltip = attrTooltips[hovered];
		} else if (hoveredCond >= 0) {
			tooltip = condTooltips[hoveredCond];
		} else if (hoverKarma) {
			tooltip = karmaTooltip;
		} else if (hoverFame) {
			tooltip = fameTooltip;
		}
	}

	/**
	 * Etiquetas das condições ligadas, quebrando linha dentro da coluna. Retorna o índice da condição
	 * sob o mouse, ou -1.
	 */
	private int drawConditions(GuiGraphics g, int x0, int y0, int mouseX, int mouseY) {
		int state = ClientSorcererState.state;
		int x = x0;
		int y = y0;
		int shown = 0;
		int hovered = -1;
		for (int c = 0; c < COND_COUNT; c++) {
			if ((state & COND_BITS[c]) == 0 || condLabels[c] == null) {
				continue;
			}
			boolean reinforce = COND_BITS[c] == EnergyLogic.STATE_REINFORCING;
			float textW = font.width(condLabels[c]) * 0.75f;
			float goldW = reinforce ? font.width(reinforceTotalText) * 0.75f + 3 : 0;
			int w = Math.round(textW + goldW) + 8;
			if (x + w > x0 + MID_W && x > x0) {
				x = x0;
				y += 12;
			}
			int color = COND_COLORS[c];
			boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 10;
			g.fill(x, y, x + w, y + 10, (color & 0x00FFFFFF) | (hover ? 0xF0000000 : 0xB0000000));
			Ui.border(g, x, y, w, 10, hover ? 0xFFFFFFFF : color);
			Ui.scaledText(g, font, condLabels[c], x + 4, y + 2, 0.75f, 0xFFFFFFFF, false);
			if (reinforce) {
				Ui.scaledText(g, font, reinforceTotalText, x + 4 + textW + 3, y + 2, 0.75f, Ui.GOLD, true);
			}
			if (hover) {
				hovered = c;
			}
			shown++;
			x += w + 3;
		}
		if (shown == 0) {
			Ui.scaledText(g, font, TXT_NO_CONDITIONS, x0 + 2, y0 + 2, 0.75f, Ui.TEXT_DIM, false);
		}
		return hovered;
	}

	/** Chip "RÓTULO valor" começando em {@code x}. Retorna o x à direita dele. */
	private int chip(GuiGraphics g, String label, String value, int x, int y, int color) {
		int w = font.width(label) + font.width(value) + 12;
		g.fill(x, y, x + w, y + 13, 0xC0101420);
		Ui.border(g, x, y, w, 13, color);
		g.drawString(font, label, x + 4, y + 3, color, false);
		g.drawString(font, value, x + 8 + font.width(label), y + 3, Ui.TEXT, false);
		return x + w;
	}
}
