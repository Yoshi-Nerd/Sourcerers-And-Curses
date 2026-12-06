package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.TabButton;
import com.sorcerersandcurses.client.gui.Ui;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base das telas do personagem: Ficha, Técnicas e Classe são abas da mesma moldura, trocadas pelos
 * talismãs na lateral esquerda (K abre na Ficha, J nas Técnicas).
 *
 * A moldura é desenhada em coordenadas fixas (W×H) e escalada para caber em qualquer tela; cliques e
 * rolagem são convertidos para essas coordenadas. Ao trocar de aba não há animação de abertura.
 */
public abstract class SorcererTabs extends Screen {
	public static final int TAB_SHEET = 0;
	public static final int TAB_TECHNIQUES = 1;
	public static final int TAB_CLASS = 2;
	/** Diário de Missões (Fase 4, hotfix 1) e sub-aba Mission Board (Fase 4.5). */
	public static final int TAB_QUESTS = 3;
	/** Árvores de Habilidade Completa (Fase 10: Foco, Auras, Reversa, Domínio). */
	public static final int TAB_SKILLS = 4;
	public static int lastQuestSub = 0;
	private static final int TAB_COUNT = 5;
	private static final String[] TAB_KEYS = {"sheet", "techniques", "class", "quests", "skills"};
	private static final int[] TAB_SEALS = {Ui.CRIMSON, Ui.CURSED_BLUE, Ui.GOLD, Ui.CURSED_VIOLET, 0xFF39C48E};

	protected static final int W = 460;
	protected static final int H = 272;
	protected static final int HEADER_H = 28;
	private static final int RAIL_W = 26;
	private static final float OPEN_ANIM_MS = 170f;

	private final int tab;
	private final boolean animate;
	private final long openedAt = Util.getMillis();
	private float fitScale = 1f;
	protected float scale = 1f;
	private boolean drawingScaled;
	protected int left;
	protected int top;
	/** Tooltip pedido durante o desenho do conteúdo (desenhado fora da escala). */
	protected List<Component> tooltip;

	protected SorcererTabs(Component title, int tab, boolean animate) {
		super(title);
		this.tab = tab;
		this.animate = animate;
	}

	/** Cria a tela de uma aba. */
	public static Screen create(int tab, boolean animate) {
		if (tab != TAB_SHEET && !ClientSorcererState.originChosen()) {
			return new OriginScreen();
		}
		if (tab == TAB_QUESTS) {
			return createQuestSub(lastQuestSub, animate);
		}
		if (tab == TAB_SKILLS) {
			return new SkillTreeScreen(animate);
		}
		return tab == TAB_SHEET ? new SorcererSheetScreen(animate) : new PathScreen(tab, animate);
	}

	public int tab() {
		return tab;
	}

	@Override
	protected final void init() {
		fitScale = Math.min(1f, Math.min((width - 16f - 2 * RAIL_W) / W, (height - 16f) / H));
		left = (width - W) / 2 + RAIL_W / 2;
		top = (height - H) / 2;
		for (int i = 0; i < TAB_COUNT; i++) {
			final int target = i;
			TabButton b = addRenderableWidget(new TabButton(left - RAIL_W, top + HEADER_H + 6 + i * 46, RAIL_W, 42,
					Component.translatable("screen.sorcerers.tab." + TAB_KEYS[i]), TAB_SEALS[i], () -> switchTo(target)));
			b.setSelected(i == tab);
		}
		initContent();
	}

	/** Widgets da aba (chamado em init e em rebuildWidgets). */
	protected abstract void initContent();

	private static Screen createQuestSub(int sub, boolean animate) {
		if (sub == 1) {
			return new MissionBoardScreen(animate);
		}
		if (sub == 2) {
			return new SideQuestsScreen(animate);
		}
		return new QuestJournalScreen(animate);
	}

	/** Sub-abas no cabeçalho da aba Missões: História (0), Mission Board (1) e Secundárias (2). */
	protected final void addQuestSubTabs(int activeSub) {
		for (int s = 0; s < 3; s++) {
			final int target = s;
			String key = s == 0 ? "screen.sorcerers.journal.tab.journal"
					: s == 1 ? "screen.sorcerers.journal.tab.board"
					: "screen.sorcerers.journal.tab.side";
			int accent = s == 2 ? 0xFF4CC9FF : Ui.CURSED_VIOLET;
			FlatButton b = addRenderableWidget(new FlatButton(left + W - 324 + s * 80, top + 6, 76, 16,
					Component.translatable(key), accent, () -> {
						if (target != activeSub && minecraft != null) {
							lastQuestSub = target;
							minecraft.setScreen(createQuestSub(target, false));
						}
					}));
			b.setSelected(activeSub == s);
		}
		FlatButton hudBtn = addRenderableWidget(new FlatButton(left + W - 78, top + 6, 70, 16,
				Component.translatable(QuestHud.compactMode ? "screen.sorcerers.hud.compact" : "screen.sorcerers.hud.full"),
				0xFF9A93A8, () -> {
					QuestHud.compactMode = !QuestHud.compactMode;
					rebuildWidgets();
				}));
		hudBtn.setSelected(QuestHud.compactMode);
	}

	/** Painéis de fundo da aba, dentro da escala, antes dos widgets. */
	protected void drawPanels(GuiGraphics g) {
	}

	/** Conteúdo da aba, dentro da escala, depois dos widgets. Pode preencher {@link #tooltip}. */
	protected abstract void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick);

	protected void switchTo(int target) {
		if (target != tab && minecraft != null) {
			minecraft.setScreen(create(target, false));
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (!drawingScaled) {
			super.renderBackground(g, mouseX, mouseY, partialTick);
			return;
		}
		Ui.screenFrame(g, left, top, W, H, HEADER_H);
		drawPanels(g);
	}

	/** Easing com leve "estouro" no fim, para o zoom de abertura. */
	private static float easeOutBack(float t) {
		float c1 = 1.70158f;
		float c3 = c1 + 1f;
		float u = t - 1f;
		return 1f + c3 * u * u * u + c1 * u * u;
	}

	protected float toLocalX(double screenX) {
		return (float) ((screenX - width / 2.0) / scale + width / 2.0);
	}

	protected float toLocalY(double screenY) {
		return (float) ((screenY - height / 2.0) / scale + height / 2.0);
	}

	@Override
	public void render(GuiGraphics g, int realMouseX, int realMouseY, float partialTick) {
		float t = animate ? Math.min(1f, (Util.getMillis() - openedAt) / OPEN_ANIM_MS) : 1f;
		scale = fitScale * (0.82f + 0.18f * easeOutBack(t));

		renderBackground(g, realMouseX, realMouseY, partialTick); // desfoque, sem escala
		g.pose().pushPose();
		g.pose().translate(width / 2f, height / 2f, 0);
		g.pose().scale(scale, scale, 1f);
		g.pose().translate(-width / 2f, -height / 2f, 0);
		int mouseX = (int) toLocalX(realMouseX);
		int mouseY = (int) toLocalY(realMouseY);
		drawingScaled = true;
		super.render(g, mouseX, mouseY, partialTick);
		drawingScaled = false;
		// Título da aba com sublinhado de pincel.
		g.fill(left + 10, top + 9, left + 13, top + 19, Ui.CRIMSON);
		Ui.brushTitle(g, font, title, left + 18, top + 8, 1.25f, Ui.TEXT, Ui.CRIMSON_DARK);
		tooltip = null;
		drawContent(g, mouseX, mouseY, partialTick);
		if (ClientSorcererState.protocolMismatch) {
			g.drawCenteredString(font, Component.translatable("screen.sorcerers.protocol_mismatch"), left + W / 2, top + H - 11, Ui.RED);
		}
		g.pose().popPose();
		if (tooltip != null) {
			g.renderComponentTooltip(font, tooltip, realMouseX, realMouseY);
		}
	}

	// Cliques e rolagem chegam em coordenadas de tela; os widgets vivem nas coordenadas da moldura.
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return super.mouseClicked(toLocalX(mouseX), toLocalY(mouseY), button);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		return super.mouseReleased(toLocalX(mouseX), toLocalY(mouseY), button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		return super.mouseDragged(toLocalX(mouseX), toLocalY(mouseY), button, dragX / scale, dragY / scale);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		return super.mouseScrolled(toLocalX(mouseX), toLocalY(mouseY), scrollX, scrollY);
	}

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		super.mouseMoved(toLocalX(mouseX), toLocalY(mouseY));
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (SorcererKeys.SHEET.matches(keyCode, scanCode)) {
			if (tab == TAB_SHEET) {
				onClose();
			} else {
				switchTo(TAB_SHEET);
			}
			return true;
		}
		if (OriginClient.PATH.matches(keyCode, scanCode)) {
			if (tab == TAB_TECHNIQUES) {
				onClose();
			} else {
				switchTo(TAB_TECHNIQUES);
			}
			return true;
		}
		if (SorcererKeys.JOURNAL.matches(keyCode, scanCode)) {
			if (tab == TAB_QUESTS) {
				onClose();
			} else {
				switchTo(TAB_QUESTS);
			}
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
