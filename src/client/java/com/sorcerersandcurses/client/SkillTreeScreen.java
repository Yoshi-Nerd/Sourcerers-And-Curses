package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.TechIcons;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.BindingVows;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Aba "Árvores" (Fase 10 + 6): 5 árvores de evolução em constelação (Controle e Leitura, Foco,
 * Auras, Energia Reversa e Domínio), 16 nós ramificados por árvore (80 nós totais), com:
 * - Canvas navegável por arrastar (drag), scroll, zoom (+ / - / Ctrl+roda), títulos de galho e hover
 * - Pulo direto para o nó pré-requisito cross-tree na outra árvore
 * - Painel lateral com quebra de linha, custo/recarga real das ativas, botão APRENDER e respec Survival (250 TP)
 * Zero alocação por quadro: rótulos e linhas quebradas cacheados em rebuildCache().
 */
public final class SkillTreeScreen extends SorcererTabs {
	private static final int CANVAS_X = 10;
	private static final int CANVAS_Y = HEADER_H + 8;
	private static final int CANVAS_W = 286;
	private static final int BODY_H = H - HEADER_H - 16;

	private static final int DETAIL_X = CANVAS_X + CANVAS_W + 6;
	private static final int DETAIL_Y = CANVAS_Y;
	private static final int DETAIL_W = W - DETAIL_X - 10;

	private static final int NODE_R = 11;
	private static final int MIN_PAN_X = -210;
	private static final int MAX_PAN_X = 210;
	private static final int MIN_PAN_Y = -250;
	private static final int MAX_PAN_Y = 100;
	private static final float MIN_ZOOM = 0.75f;
	private static final float MAX_ZOOM = 1.25f;

	private static final Component[] NODE_NAMES = new Component[SkillTree.TOTAL_NODES];
	private static final Component[][] BRANCH_NAMES = new Component[SkillTree.TREE_COUNT][3];
	private static final int[] BRANCH_GX = {-142, 0, 142};

	static {
		for (int i = 0; i < SkillTree.TOTAL_NODES; i++) {
			NODE_NAMES[i] = Component.translatable("skilltree.sorcerers.node." + SkillTree.def(i).key());
		}
		for (int t = 0; t < SkillTree.TREE_COUNT; t++) {
			for (int b = 0; b < 3; b++) {
				BRANCH_NAMES[t][b] = Component.translatable("skilltree.sorcerers.branch." + SkillTree.TREE_KEYS[t] + "." + b);
			}
		}
	}

	private static int selectedTree = SkillTree.TREE_CONTROL;
	private static int selectedNode = 0;
	private static boolean vowsMode;

	private float panX = 0f;
	private float panY = 26f;
	private float zoom = 1.0f;
	private boolean dragging;
	private double dragLastX;
	private double dragLastY;

	private long builtSignature = Long.MIN_VALUE;
	private int builtTree = -1;
	private int builtNode = -1;

	private final FlatButton[] treeBtns = new FlatButton[SkillTree.TREE_COUNT];
	private FlatButton vowsTabBtn;
	private final FlatButton[] vowBtns = new FlatButton[BindingVows.COUNT];
	private FlatButton learnBtn;
	private FlatButton crossJumpBtn;
	private FlatButton respecBtn;
	private Component vowsHeader = Component.empty();
	private Component vowsReqLine = Component.empty();
	private int vowsReqColor = Ui.GREEN;
	private final Component[] vowNames = new Component[BindingVows.COUNT];
	@SuppressWarnings("unchecked")
	private final List<FormattedCharSequence>[] vowDescLines = new List[BindingVows.COUNT];
	private final Component vowsWarn = Component.translatable("screen.sorcerers.vows.warn");
	private long respecConfirmUntil;
	private int learnedFlashNode = -1;
	private long learnedFlashUntil;

	private Component spHeader = Component.empty();
	private Component nodeTitle = Component.empty();
	private Component nodeKindBadge = Component.empty();
	private Component nodeRankLine = Component.empty();
	private List<FormattedCharSequence> nodeDescLines = List.of();
	private final List<FormattedCharSequence> detailLines = new ArrayList<>();
	private final int[] detailColors = new int[20];
	private int detailCount;
	private List<FormattedCharSequence> statusLines = List.of();
	private int statusColor = Ui.GOLD;
	private final Component dragHint = Component.translatable("screen.sorcerers.skills.drag_hint");

	public SkillTreeScreen(boolean animate) {
		super(Component.translatable("screen.sorcerers.title.skills"), TAB_SKILLS, animate);
	}

	@Override
	protected void initContent() {
		SorcererData m = ClientSorcererState.mirror();
		// 5 seletores de árvore alinhados à direita + botão Votos à esquerda deles, com folga ampla para o título.
		int btnW = 50;
		int gap = 2;
		int treesTotalW = (btnW + gap) * SkillTree.TREE_COUNT - gap;
		int startX = left + W - treesTotalW - 6;
		int vowsW = 54;
		vowsTabBtn = addRenderableWidget(new FlatButton(startX - vowsW - 6, top + 6, vowsW, 16,
				vowsTabLabel(m), 0xFFD94A6A, () -> {
					vowsMode = !vowsMode;
					respecConfirmUntil = 0L;
					rebuildWidgets();
				}));
		vowsTabBtn.setSelected(vowsMode);

		for (int t = 0; t < SkillTree.TREE_COUNT; t++) {
			final int treeId = t;
			FlatButton b = addRenderableWidget(new FlatButton(startX + t * (btnW + gap), top + 6, btnW, 16,
					treeTabLabel(t),
					SkillTree.TREE_COLORS[t], () -> {
						if (vowsMode || selectedTree != treeId) {
							vowsMode = false;
							selectedTree = treeId;
							selectedNode = 0;
							panX = 0f;
							panY = 26f;
							respecConfirmUntil = 0L;
							rebuildWidgets();
						}
					}));
			b.setSelected(!vowsMode && selectedTree == t);
			treeBtns[t] = b;
		}
		if (vowsMode) {
			learnBtn = null;
			crossJumpBtn = null;
			respecBtn = null;
			int cardX = left + CANVAS_X + 8;
			int cardW = W - 20 - 16;
			int cardY0 = top + CANVAS_Y + 30;
			for (int v = 0; v < BindingVows.COUNT; v++) {
				final int vowId = v;
				vowBtns[v] = addRenderableWidget(new FlatButton(cardX + cardW - 68, cardY0 + v * 38 + 10, 62, 16,
						Component.empty(), 0xFFD94A6A, () -> {
							if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
								ClientPlayNetworking.send(ActionPayload.VOW_TOGGLE[vowId]);
							}
						}));
			}
			rebuildCache();
			return;
		}
		for (int v = 0; v < BindingVows.COUNT; v++) {
			vowBtns[v] = null;
		}
		int accent = SkillTree.TREE_COLORS[selectedTree];
		// Controles de câmera no canto superior esquerdo do canvas: centralizar, zoom-, zoom+
		addRenderableWidget(new FlatButton(left + CANVAS_X + 4, top + CANVAS_Y + 4, 16, 14,
				Component.literal("⊙"), accent, () -> {
					panX = 0f;
					panY = 26f;
					zoom = 1.0f;
				}));
		addRenderableWidget(new FlatButton(left + CANVAS_X + 22, top + CANVAS_Y + 4, 14, 14,
				Component.literal("−"), accent, () -> zoom = Mth.clamp(zoom - 0.125f, MIN_ZOOM, MAX_ZOOM)));
		addRenderableWidget(new FlatButton(left + CANVAS_X + 38, top + CANVAS_Y + 4, 14, 14,
				Component.literal("+"), accent, () -> zoom = Mth.clamp(zoom + 0.125f, MIN_ZOOM, MAX_ZOOM)));

		// Botão de Respec (Survival, confirmação dupla) no canto inferior direito do canvas
		respecBtn = addRenderableWidget(new FlatButton(left + CANVAS_X + CANVAS_W - 84, top + CANVAS_Y + BODY_H - 18, 80, 14,
				Component.translatable("screen.sorcerers.skills.respec", SkillTree.RESPEC_TP_COST), 0xFFD07A54, this::onRespecClick));

		// Botão de pulo direto para o pré-requisito cross-tree no painel lateral
		crossJumpBtn = addRenderableWidget(new FlatButton(left + DETAIL_X + 8, top + DETAIL_Y + BODY_H - 54, DETAIL_W - 16, 14,
				Component.empty(), accent, this::jumpToCrossReq));
		crossJumpBtn.visible = false;

		// Botão APRENDER / EVOLUIR no rodapé do painel de inspeção
		learnBtn = addRenderableWidget(new FlatButton(left + DETAIL_X + 8, top + DETAIL_Y + BODY_H - 22, DETAIL_W - 16, 16,
				Component.translatable("screen.sorcerers.skills.learn"), accent, this::tryLearnSelected));
		rebuildCache();
	}

	private static Component treeTabLabel(int tree) {
		return Component.translatable("skilltree.sorcerers.tree." + SkillTree.TREE_KEYS[tree]);
	}

	private static Component vowsTabLabel(SorcererData m) {
		return Component.translatable("screen.sorcerers.vows.tab", BindingVows.activeCount(m), BindingVows.MAX_ACTIVE);
	}

	private void tryLearnSelected() {
		SorcererData m = ClientSorcererState.mirror();
		if (SkillTree.canSpend(m, selectedTree, selectedNode) && ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			int globalIdx = SkillTree.globalIndex(selectedTree, selectedNode);
			learnedFlashNode = globalIdx;
			learnedFlashUntil = Util.getMillis() + 650L;
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.SPEND_SKILL_NODE, (byte) globalIdx, 0));
		}
	}

	private void jumpToCrossReq() {
		SkillTree.NodeDef n = SkillTree.def(selectedTree, selectedNode);
		if (n.crossReqGlobal() < 0) {
			return;
		}
		SkillTree.NodeDef req = SkillTree.def(n.crossReqGlobal());
		selectedTree = req.tree();
		selectedNode = req.local();
		panX = Mth.clamp(-req.gx() * zoom, MIN_PAN_X, MAX_PAN_X);
		panY = Mth.clamp(70f - req.gy() * zoom, MIN_PAN_Y, MAX_PAN_Y);
		respecConfirmUntil = 0L;
		rebuildWidgets();
	}

	private void onRespecClick() {
		SorcererData m = ClientSorcererState.mirror();
		if (!SkillTree.canRespec(m) || !ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			return;
		}
		long now = Util.getMillis();
		if (now < respecConfirmUntil) {
			respecConfirmUntil = 0L;
			ClientPlayNetworking.send(ActionPayload.RESPEC_SKILL_TREE_ACTION);
		} else {
			respecConfirmUntil = now + 4000L;
			if (respecBtn != null) {
				respecBtn.setMessage(Component.translatable("screen.sorcerers.skills.respec_confirm"));
			}
		}
	}

	private static long signature() {
		long h = ClientSorcererState.sheetVersion * 31L + ClientSorcererState.skillVersion;
		h = h * 31 + ClientSorcererState.level;
		h = h * 31 + ClientSorcererState.trainingPoints;
		h = h * 31 + ClientSorcererState.race;
		h = h * 31 + ClientSorcererState.activeVows;
		h = h * 31 + Long.hashCode(ClientSorcererState.storyFlags);
		return h;
	}

	private void addDetail(Component c, int color) {
		int maxW = Math.round((DETAIL_W - 14) / 0.8f);
		List<FormattedCharSequence> wrapped = font.split(c, maxW);
		for (int i = 0, sz = wrapped.size(); i < sz && detailCount < detailColors.length; i++) {
			detailLines.add(wrapped.get(i));
			detailColors[detailCount++] = color;
		}
	}

	private void rebuildCache() {
		builtSignature = signature();
		builtTree = selectedTree;
		builtNode = selectedNode;
		SorcererData m = ClientSorcererState.mirror();
		if (vowsTabBtn != null) {
			vowsTabBtn.setMessage(vowsTabLabel(m));
		}
		for (int t = 0; t < SkillTree.TREE_COUNT; t++) {
			if (treeBtns[t] != null) {
				treeBtns[t].setMessage(treeTabLabel(t));
			}
		}
		if (vowsMode) {
			int bonusPct = Math.round((BindingVows.powerScale(m) - 1f) * 100f);
			vowsHeader = Component.translatable("screen.sorcerers.vows.header",
					BindingVows.activeCount(m), BindingVows.MAX_ACTIVE, bonusPct);
			boolean unlocked = BindingVows.unlocked(m);
			vowsReqLine = Component.translatable(unlocked ? "screen.sorcerers.vows.unlocked" : "screen.sorcerers.vows.locked_grade");
			vowsReqColor = unlocked ? Ui.GREEN : Ui.RED;
			int descW = Math.round((W - 20 - 16 - 82) / 0.78f);
			for (int v = 0; v < BindingVows.COUNT; v++) {
				vowNames[v] = Component.translatable("vow.sorcerers." + BindingVows.KEYS[v]);
				vowDescLines[v] = font.split(Component.translatable("vow.sorcerers." + BindingVows.KEYS[v] + ".desc"), descW);
				if (vowBtns[v] != null) {
					boolean on = BindingVows.isActive(m, v);
					vowBtns[v].active = BindingVows.canToggle(m, v);
					vowBtns[v].setSelected(on);
					vowBtns[v].setMessage(Component.translatable(on ? "screen.sorcerers.vows.deactivate" : "screen.sorcerers.vows.activate"));
				}
			}
			return;
		}

		int avail = SkillTree.availablePoints(m);
		spHeader = Component.translatable("screen.sorcerers.skills.sp_short", avail, m.trainingPoints);

		SkillTree.NodeDef n = SkillTree.def(selectedTree, selectedNode);
		int rank = SkillTree.rank(m, selectedTree, selectedNode);
		int lock = SkillTree.lockReason(m, selectedTree, selectedNode);

		nodeTitle = NODE_NAMES[SkillTree.globalIndex(selectedTree, selectedNode)];
		if (n.activeTech() >= 0) {
			nodeKindBadge = Component.translatable("screen.sorcerers.skills.badge_active");
		} else if (n.apex()) {
			nodeKindBadge = Component.translatable("screen.sorcerers.skills.badge_apex");
		} else {
			nodeKindBadge = Component.translatable("screen.sorcerers.skills.badge_passive");
		}
		nodeRankLine = Component.translatable("screen.sorcerers.tree.rank", rank, n.maxRank());
		nodeDescLines = font.split(Component.translatable("skilltree.sorcerers.node." + n.key() + ".desc"), DETAIL_W - 14);

		detailLines.clear();
		detailCount = 0;

		// Custo e recarga reais se for habilidade ATIVA
		if (n.activeTech() >= 0) {
			int tech = n.activeTech();
			String cd = String.format(java.util.Locale.ROOT, "%.1f", Techniques.cooldown(m, tech) / 20f);
			if (m.race == Origins.RESTRICTED && Techniques.isPhysicalSkillArt(tech)) {
				addDetail(Component.translatable("screen.sorcerers.path.cost_stamina", Techniques.physicalStaminaCost(tech), cd), 0xFFE6C85A);
			} else {
				int cost = Techniques.cost(m, tech);
				addDetail(cost > 0
						? Component.translatable("screen.sorcerers.path.cost", cost / 100, cd)
						: Component.translatable("screen.sorcerers.path.cost_free", cd), 0xFF8FC8FF);
			}
		}

		if (!SkillTree.isToggleUnlock(n.effect1())) {
			addDetail(Component.translatable("screen.sorcerers.tree.per_rank", formatEffect(n.effect1(), n.val1())), 0xFFB8E0A0);
		}
		if (n.effect2() >= 0 && !SkillTree.isToggleUnlock(n.effect2())) {
			addDetail(Component.translatable("screen.sorcerers.tree.per_rank", formatEffect(n.effect2(), n.val2())), 0xFFB8E0A0);
		}
		if (n.tpCost() > 0) {
			addDetail(Component.translatable("screen.sorcerers.skills.cost_tp", n.tpCost()), 0xFF8FC8FF);
		} else {
			addDetail(Component.translatable("screen.sorcerers.skills.cost_pt"), 0xFF8FC8FF);
		}

		// Requisitos
		if (!SkillTree.raceAllowed(m.race, selectedTree)) {
			addDetail(Component.translatable("screen.sorcerers.skills.req_race_blocked"), Ui.RED);
		} else if (!SkillTree.meetsTreeAttr(m, selectedTree)) {
			addDetail(Component.translatable("skilltree.sorcerers.tree." + SkillTree.TREE_KEYS[selectedTree] + ".req"), Ui.RED);
		}
		if (n.minLevel() > 1) {
			addDetail(Component.translatable("screen.sorcerers.skills.req_level", n.minLevel()),
					m.level >= n.minLevel() ? Ui.GREEN : Ui.RED);
		}
		int mTech = SkillTree.effectiveMasteryTech(m, n);
		if (mTech >= 0) {
			boolean ok = Techniques.masteryLevel(m, mTech) >= n.minMastery();
			addDetail(Component.translatable("screen.sorcerers.skills.req_mastery",
					Techniques.ROMAN[Math.max(0, n.minMastery() - 1)],
					Component.translatable("technique.sorcerers." + Techniques.KEYS[mTech])),
					ok ? Ui.GREEN : Ui.RED);
		}
		if (n.crossReqGlobal() >= 0) {
			SkillTree.NodeDef req = SkillTree.def(n.crossReqGlobal());
			boolean ok = m.skillRanks[n.crossReqGlobal()] > 0;
			addDetail(Component.translatable("screen.sorcerers.skills.req_cross",
					Component.translatable("skilltree.sorcerers.tree." + SkillTree.TREE_KEYS[req.tree()]),
					NODE_NAMES[n.crossReqGlobal()]),
					ok ? Ui.GREEN : SkillTree.TREE_COLORS[req.tree()]);
		}
		if (n.mentorFlag() != 0L) {
			boolean ok = m.hasFlag(n.mentorFlag());
			addDetail(Component.translatable("screen.sorcerers.skills.req_mentor"), ok ? Ui.GREEN : 0xFFD08AFF);
		}

		Component status;
		if (lock == SkillTree.LOCK_MAXED) {
			status = Component.translatable("screen.sorcerers.tree.maxed");
			statusColor = Ui.GOLD;
		} else if (lock == SkillTree.OK) {
			status = Component.translatable("screen.sorcerers.skills.can_learn");
			statusColor = Ui.GOLD;
		} else if (lock == SkillTree.LOCK_POINTS) {
			status = Component.translatable("screen.sorcerers.skills.no_points");
			statusColor = Ui.RED;
		} else if (lock == SkillTree.LOCK_TP) {
			status = Component.translatable("screen.sorcerers.skills.no_tp", n.tpCost());
			statusColor = Ui.RED;
		} else if (lock == SkillTree.LOCK_PARENT) {
			status = Component.translatable("screen.sorcerers.tree.req_parent",
					NODE_NAMES[SkillTree.globalIndex(selectedTree, n.parentLocal())]);
			statusColor = Ui.RED;
		} else if (lock == SkillTree.LOCK_CROSS_TREE) {
			status = Component.translatable("screen.sorcerers.skills.locked_cross");
			statusColor = 0xFFFFB86B;
		} else {
			status = Component.translatable("screen.sorcerers.skills.locked");
			statusColor = Ui.RED;
		}
		statusLines = font.split(status, Math.round((DETAIL_W - 14) / 0.8f));

		if (crossJumpBtn != null) {
			if (n.crossReqGlobal() >= 0) {
				SkillTree.NodeDef req = SkillTree.def(n.crossReqGlobal());
				crossJumpBtn.visible = true;
				crossJumpBtn.active = true;
				crossJumpBtn.setMessage(Component.translatable("screen.sorcerers.skills.jump_cross",
						Component.translatable("skilltree.sorcerers.tree." + SkillTree.TREE_KEYS[req.tree()])));
			} else {
				crossJumpBtn.visible = false;
			}
		}

		if (learnBtn != null) {
			learnBtn.active = lock == SkillTree.OK;
			learnBtn.setMessage(Component.translatable(rank > 0 ? "screen.sorcerers.skills.upgrade" : "screen.sorcerers.skills.learn"));
		}

		if (respecBtn != null) {
			respecBtn.active = SkillTree.canRespec(m);
			if (Util.getMillis() >= respecConfirmUntil) {
				respecBtn.setMessage(Component.translatable("screen.sorcerers.skills.respec", SkillTree.RESPEC_TP_COST));
			}
		}
	}

	@Override
	public void tick() {
		if (respecConfirmUntil > 0L && Util.getMillis() >= respecConfirmUntil) {
			respecConfirmUntil = 0L;
			if (respecBtn != null) {
				respecBtn.setMessage(Component.translatable("screen.sorcerers.skills.respec", SkillTree.RESPEC_TP_COST));
			}
		}
		if (signature() != builtSignature || builtTree != selectedTree || builtNode != selectedNode) {
			rebuildCache();
		}
	}

	@Override
	protected void drawPanels(GuiGraphics g) {
		if (vowsMode) {
			Ui.cutFrame(g, left + CANVAS_X, top + CANVAS_Y, W - 20, BODY_H, 5, 0xFF100A16, 0xFFD94A6A);
			return;
		}
		g.fill(left + CANVAS_X, top + CANVAS_Y, left + CANVAS_X + CANVAS_W, top + CANVAS_Y + BODY_H, 0xFF0A0812);
		Ui.border(g, left + CANVAS_X, top + CANVAS_Y, CANVAS_W, BODY_H, Ui.BORDER_LIGHT);
		Ui.cutFrame(g, left + DETAIL_X, top + DETAIL_Y, DETAIL_W, BODY_H, 4, Ui.BG_SOFT, SkillTree.TREE_COLORS[selectedTree]);
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (vowsMode) {
			drawVowsContent(g);
			return;
		}
		int accent = SkillTree.TREE_COLORS[selectedTree];
		SorcererData m = ClientSorcererState.mirror();
		long nowMs = Util.getMillis();

		// ---------- Canvas interativo constelação (com recorte scissor) ----------
		int cx0 = left + CANVAS_X + 1;
		int cy0 = top + CANVAS_Y + 1;
		int cx1 = left + CANVAS_X + CANVAS_W - 1;
		int cy1 = top + CANVAS_Y + BODY_H - 1;
		int scX1 = (int) Math.floor((cx0 - width / 2.0) * scale + width / 2.0);
		int scY1 = (int) Math.floor((cy0 - height / 2.0) * scale + height / 2.0);
		int scX2 = (int) Math.ceil((cx1 - width / 2.0) * scale + width / 2.0);
		int scY2 = (int) Math.ceil((cy1 - height / 2.0) * scale + height / 2.0);

		int originX = Math.round(left + CANVAS_X + CANVAS_W * 0.5f + panX);
		int originY = Math.round(top + CANVAS_Y + 26 + panY);

		g.enableScissor(scX1, scY1, scX2, scY2);
		// Estrelas de fundo sutis (determinísticas, zero alocação)
		for (int s = 0; s < 36; s++) {
			int sx = cx0 + Math.floorMod(s * 73 + Math.round(panX * 0.25f), CANVAS_W - 4);
			int sy = cy0 + Math.floorMod(s * 41 + Math.round(panY * 0.25f), BODY_H - 4);
			g.fill(sx, sy, sx + 1, sy + 1, (s & 3) == 0 ? Ui.alpha(accent, 0x55) : 0x35FFFFFF);
		}

		// Títulos discretos acima de cada um dos 3 galhos da árvore
		int branchY = Math.round(originY + 94 * zoom);
		for (int b = 0; b < 3; b++) {
			Component bn = BRANCH_NAMES[selectedTree][b];
			int bx = Math.round(originX + BRANCH_GX[b] * zoom);
			float bw = font.width(bn) * 0.72f;
			Ui.scaledText(g, font, bn, bx - bw * 0.5f, branchY, 0.72f, Ui.alpha(accent, 0xA8), false);
		}

		// Conexões pai → filho
		for (int i = 1; i < SkillTree.NODES_PER_TREE; i++) {
			SkillTree.NodeDef n = SkillTree.def(selectedTree, i);
			if (n.parentLocal() < 0) {
				continue;
			}
			SkillTree.NodeDef p = SkillTree.def(selectedTree, n.parentLocal());
			int x1 = Math.round(originX + p.gx() * zoom);
			int y1 = Math.round(originY + p.gy() * zoom);
			int x2 = Math.round(originX + n.gx() * zoom);
			int y2 = Math.round(originY + n.gy() * zoom);
			int rank = SkillTree.rank(m, selectedTree, i);
			boolean can = SkillTree.canSpend(m, selectedTree, i);
			int col = rank > 0 ? Ui.alpha(accent, 0xEE) : (can ? 0xCC7BE8A8 : 0x554E4560);
			drawLine(g, x1, y1, x2, y2, col);
		}

		// Nós da árvore
		int hoveredGlobal = -1;
		int hoveredNx = 0;
		int hoveredNy = 0;
		for (int i = 0; i < SkillTree.NODES_PER_TREE; i++) {
			SkillTree.NodeDef n = SkillTree.def(selectedTree, i);
			int nx = Math.round(originX + n.gx() * zoom);
			int ny = Math.round(originY + n.gy() * zoom);
			int rank = SkillTree.rank(m, selectedTree, i);
			int lock = SkillTree.lockReason(m, selectedTree, i);
			boolean sel = i == selectedNode;
			boolean hovered = mouseX >= cx0 && mouseX < cx1 && mouseY >= cy0 && mouseY < cy1
					&& Math.abs(mouseX - nx) <= NODE_R + 2 && Math.abs(mouseY - ny) <= NODE_R + 2;
			int globalIdx = SkillTree.globalIndex(selectedTree, i);
			if (hovered) {
				hoveredGlobal = globalIdx;
				hoveredNx = nx;
				hoveredNy = ny;
			}

			// Pulso dourado expansivo logo após aprender o nó
			if (globalIdx == learnedFlashNode && nowMs < learnedFlashUntil) {
				float frac = 1f - (learnedFlashUntil - nowMs) / 650f;
				int pad = NODE_R + 2 + Math.round(frac * 9f);
				int a = Math.round((1f - frac) * 230f);
				g.renderOutline(nx - pad, ny - pad, pad * 2, pad * 2, Ui.alpha(Ui.GOLD, a));
			}

			if (rank > 0 || sel) {
				g.fill(nx - NODE_R - 2, ny - NODE_R - 2, nx + NODE_R + 2, ny + NODE_R + 2,
						Ui.alpha(sel ? Ui.GOLD : accent, sel ? 0x45 : 0x28));
			}

			int bg;
			int border;
			if (rank >= n.maxRank()) {
				bg = Ui.alpha(accent, 0x70);
				border = Ui.GOLD;
			} else if (rank > 0) {
				bg = Ui.alpha(accent, 0x40);
				border = accent;
			} else if (lock == SkillTree.OK) {
				bg = 0xFF1A2B25;
				border = Ui.GREEN;
			} else if (lock == SkillTree.LOCK_MENTOR) {
				bg = 0xFF261833;
				border = 0xFFC078F0;
			} else if (lock == SkillTree.LOCK_CROSS_TREE) {
				bg = 0xFF2B1F16;
				border = SkillTree.TREE_COLORS[SkillTree.def(n.crossReqGlobal()).tree()];
			} else {
				bg = 0xFF14101C;
				border = 0xFF423A52;
			}
			if (sel || hovered) {
				border = 0xFFFFFFFF;
			}

			int boxX = nx - NODE_R;
			int boxY = ny - NODE_R;
			int boxS = NODE_R * 2;
			g.fill(boxX, boxY, boxX + boxS, boxY + boxS, bg);
			g.renderOutline(boxX, boxY, boxS, boxS, border);
			if (n.apex()) {
				g.renderOutline(boxX - 2, boxY - 2, boxS + 4, boxS + 4, rank > 0 ? Ui.GOLD : 0x90CFA655);
			}

			if (n.activeTech() >= 0) {
				if (rank > 0 || lock == SkillTree.OK) {
					TechIcons.draw(g, n.activeTech(), nx - 8, ny - 8, 16);
				} else {
					TechIcons.drawDim(g, n.activeTech(), nx - 8, ny - 8, 16, 0.35f);
				}
			} else {
				int starCol = n.apex() ? Ui.GOLD : (rank > 0 ? 0xFFFFFFFF : (lock == SkillTree.OK ? Ui.GREEN : Ui.TEXT_DIM));
				g.drawCenteredString(font, n.apex() ? "★" : "✦", nx, ny - 4, starCol);
			}

			if (n.crossReqGlobal() >= 0) {
				int cCol = SkillTree.TREE_COLORS[SkillTree.def(n.crossReqGlobal()).tree()];
				g.fill(boxX + boxS - 4, boxY - 1, boxX + boxS + 1, boxY + 4, cCol);
			}

			if (n.maxRank() > 1 || rank > 0) {
				String rk = rank + "/" + n.maxRank();
				Ui.scaledText(g, font, rk, nx - font.width(rk) * 0.35f, boxY + boxS + 2, 0.7f,
						rank >= n.maxRank() ? Ui.GOLD : Ui.TEXT_DIM, true);
			}
		}
		g.disableScissor();

		// Rótulo flutuante discreto sobre o nó em hover (sem precisar clicar)
		if (hoveredGlobal >= 0) {
			Component hn = NODE_NAMES[hoveredGlobal];
			int pillW = Math.round(font.width(hn) * 0.8f) + 8;
			int px = Mth.clamp(hoveredNx - pillW / 2, cx0 + 2, cx1 - pillW - 2);
			int py = Math.max(cy0 + 18, hoveredNy - NODE_R - 14);
			g.fill(px, py, px + pillW, py + 11, 0xEE120D1A);
			g.renderOutline(px, py, pillW, 11, accent);
			Ui.scaledText(g, font, hn, px + 4, py + 2.5f, 0.8f, 0xFFF2ECE4, false);
		}

		// Cabeçalho SP/TP e dica de arrastar dentro do canvas
		g.drawString(font, spHeader, left + CANVAS_X + 56, top + CANVAS_Y + 7, Ui.GOLD);
		Ui.scaledText(g, font, dragHint, left + CANVAS_X + 6, top + CANVAS_Y + BODY_H - 10, 0.7f, Ui.TEXT_DIM, false);

		// ---------- Painel lateral de inspeção (à direita) ----------
		int dx = left + DETAIL_X + 7;
		int dy = top + DETAIL_Y + 7;
		g.drawString(font, nodeTitle, dx, dy, accent);
		dy += 11;
		int badgeCol = SkillTree.def(selectedTree, selectedNode).activeTech() >= 0 ? Ui.GOLD : Ui.TEXT_DIM;
		Ui.scaledText(g, font, nodeKindBadge, dx, dy, 0.8f, badgeCol, false);
		Ui.scaledText(g, font, nodeRankLine, left + DETAIL_X + DETAIL_W - 7 - font.width(nodeRankLine) * 0.8f, dy, 0.8f, Ui.TEXT_DIM, false);
		dy += 10;
		g.fill(dx, dy, left + DETAIL_X + DETAIL_W - 7, dy + 1, Ui.alpha(accent, 0x70));
		dy += 4;

		int descLimit = top + DETAIL_Y + 86;
		for (int i = 0, sz = nodeDescLines.size(); i < sz && dy < descLimit; i++, dy += 9) {
			g.drawString(font, nodeDescLines.get(i), dx, dy, Ui.TEXT, false);
		}
		dy += 3;
		int maxDetailY = top + DETAIL_Y + BODY_H - (crossJumpBtn != null && crossJumpBtn.visible ? 58 : 42);
		for (int i = 0; i < detailCount && dy < maxDetailY; i++, dy += 8) {
			Ui.scaledText(g, font, detailLines.get(i), dx, dy, 0.8f, detailColors[i]);
		}
		// Status (com quebra de linha) acima do botão APRENDER
		int sy = top + DETAIL_Y + BODY_H - 38;
		for (int i = 0, sz = Math.min(2, statusLines.size()); i < sz; i++) {
			Ui.scaledText(g, font, statusLines.get(i), dx, sy + i * 8, 0.8f, statusColor);
		}
	}

	private void drawVowsContent(GuiGraphics g) {
		SorcererData m = ClientSorcererState.mirror();
		int px = left + CANVAS_X + 8;
		int py = top + CANVAS_Y + 6;
		int pw = W - 20 - 16;
		g.drawString(font, vowsHeader, px, py, 0xFFFF8FA3);
		g.drawString(font, vowsReqLine, px + pw - font.width(vowsReqLine), py, vowsReqColor);
		Ui.scaledText(g, font, vowsWarn, px, py + 11, 0.78f, Ui.GOLD, false);
		g.fill(px, py + 20, px + pw, py + 21, 0x60D94A6A);

		int cardY0 = top + CANVAS_Y + 30;
		for (int v = 0; v < BindingVows.COUNT; v++) {
			int cy = cardY0 + v * 38;
			boolean on = BindingVows.isActive(m, v);
			Ui.cutFrame(g, px, cy, pw, 35, 3, on ? 0xFF221120 : 0xFF15101D, on ? Ui.GOLD : 0xFF4A384D);
			Ui.scaledText(g, font, vowNames[v], px + 6, cy + 4, 0.88f, on ? Ui.GOLD : 0xFFEAE4DC, false);
			List<FormattedCharSequence> lines = vowDescLines[v];
			if (lines != null) {
				for (int i = 0, sz = Math.min(2, lines.size()); i < sz; i++) {
					Ui.scaledText(g, font, lines.get(i), px + 6, cy + 14 + i * 8, 0.78f, Ui.TEXT);
				}
			}
		}
	}

	private static void drawLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
		int dx = x2 - x1;
		int dy = y2 - y1;
		int steps = Math.max(Math.abs(dx), Math.abs(dy)) / 2;
		if (steps <= 0) {
			return;
		}
		for (int i = 0; i <= steps; i++) {
			int x = x1 + dx * i / steps;
			int y = y1 + dy * i / steps;
			g.fill(x, y, x + 2, y + 2, color);
		}
	}

	private boolean insideCanvas(double mx, double my) {
		return !vowsMode && mx >= left + CANVAS_X && mx < left + CANVAS_X + CANVAS_W
				&& my >= top + CANVAS_Y && my < top + CANVAS_Y + BODY_H;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (super.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}
		if (button != 0) {
			return false;
		}
		double mx = toLocalX(mouseX);
		double my = toLocalY(mouseY);
		if (!insideCanvas(mx, my)) {
			return false;
		}
		int originX = Math.round(left + CANVAS_X + CANVAS_W * 0.5f + panX);
		int originY = Math.round(top + CANVAS_Y + 26 + panY);
		for (int i = 0; i < SkillTree.NODES_PER_TREE; i++) {
			SkillTree.NodeDef n = SkillTree.def(selectedTree, i);
			int nx = Math.round(originX + n.gx() * zoom);
			int ny = Math.round(originY + n.gy() * zoom);
			if (Math.abs(mx - nx) <= NODE_R + 3 && Math.abs(my - ny) <= NODE_R + 3) {
				selectedNode = i;
				rebuildCache();
				if (minecraft != null) {
					minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
							net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.1f));
				}
				return true;
			}
		}
		dragging = true;
		dragLastX = mx;
		dragLastY = my;
		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (dragging && button == 0) {
			double mx = toLocalX(mouseX);
			double my = toLocalY(mouseY);
			panX = Mth.clamp(panX + (float) (mx - dragLastX), MIN_PAN_X, MAX_PAN_X);
			panY = Mth.clamp(panY + (float) (my - dragLastY), MIN_PAN_Y, MAX_PAN_Y);
			dragLastX = mx;
			dragLastY = my;
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (dragging && button == 0) {
			dragging = false;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		double mx = toLocalX(mouseX);
		double my = toLocalY(mouseY);
		if (insideCanvas(mx, my)) {
			if (hasControlDown()) {
				zoom = Mth.clamp(zoom + (scrollY > 0 ? 0.125f : -0.125f), MIN_ZOOM, MAX_ZOOM);
			} else if (hasShiftDown()) {
				panX = Mth.clamp(panX + (float) (scrollY * 24.0), MIN_PAN_X, MAX_PAN_X);
			} else {
				panY = Mth.clamp(panY + (float) (scrollY * 24.0), MIN_PAN_Y, MAX_PAN_Y);
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private static String formatEffect(int effect, float val) {
		String sign = SkillTree.isReduction(effect) ? "−" : "+";
		if (SkillTree.isPercent(effect)) {
			return sign + Math.round(val * 100f) + "%";
		}
		if (val == (int) val) {
			return sign + ((int) val);
		}
		return sign + String.format(java.util.Locale.ROOT, "%.1f", val);
	}
}
