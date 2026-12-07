package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.TechIcons;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.TechniqueDamage;
import com.sorcerersandcurses.logic.TechniqueTree;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Tela "Técnicas e Classe" (J).
 *
 * Aba Técnicas: lista agrupada à esquerda (Fundamentos / Técnica inata), detalhe à direita (ícone,
 * custo, recarga, dano médio, descrição, requisito) com a maestria da técnica inata e seus 5 marcos,
 * e a faixa dos 4 slots embaixo. Escolha uma técnica e clique num slot para montá-lo.
 *
 * Aba Classe: sub-abas "Classe" (escolha de classe e especialização) e "Árvore" (pontos de classe).
 *
 * Valores (custo, dano, árvore) vêm do espelho {@link ClientSorcererState#mirror()} com a mesma lógica
 * do servidor. Textos são refeitos só quando o estado muda (assinatura barata), nunca por frame.
 */
public final class PathScreen extends SorcererTabs {
	private static final int LIST_W = 160;
	private static final int BODY = HEADER_H + 10;
	private static final int[] CLASS_COLORS = {0xFF8C96AC, 0xFFE5484D, 0xFF4AA8F0, 0xFF9B6BF2, 0xFF6BE07A, 0xFFB46BF2, 0xFFF0913A};

	// ---------- Técnicas: geometria ----------
	private static final int LIST_X = 10;
	private static final int LIST_Y = HEADER_H + 6;
	private static final int ROW_H = 16;
	/** Linha do passivo da técnica inata na lista (não é uma técnica: id próprio, negativo). */
	private static final int PASSIVE = -2;
	private static final int GROUP_H = 12;
	private static final int STRIP_H = 26;
	private static final int STRIP_Y = H - STRIP_H - 18;
	private static final int SLOT_GAP = 6;
	private static final int SLOT_W = (W - 20 - 3 * SLOT_GAP) / 4;
	private static final int DETAIL_X = LIST_X + LIST_W + 10;
	private static final int DETAIL_W = W - DETAIL_X - 10;
	private static final int BAND_H = 46;

	// ---------- Árvore: geometria (relativa à moldura) ----------
	private static final int TREE_X = 168;
	private static final int NODE_W = 24;
	private static final int NODE_H = 30;
	private static final int[] NODE_X = {TREE_X + 80, TREE_X + 80, TREE_X + 10, TREE_X + 10, TREE_X + 10, TREE_X + 150, TREE_X + 150, TREE_X + 150};
	private static final int[] NODE_ROW = {0, 1, 2, 3, 4, 2, 3, 4};
	private static final int TREE_TOP = HEADER_H + 8;
	private static final int ROW_STEP = 44;

	private static int selectedTech = -1;
	private static int selectedTreeNode = -1;
	private static int selectedClass = Origins.COMBAT;
	private static int selectedSpec = 1;
	/** Sub-aba da aba Técnicas: 0 = Lista & Slots, 1 = Árvore da Técnica. */
	private static int techSub;
	/** Sub-aba da aba Classe: 0 = Classe, 1 = Árvore. */
	private static int classSub;

	// ---------- Árvore da Técnica Inata: geometria (relativa à moldura) ----------
	private static final int TT_PANEL_X = 154;
	private static final int TT_NODE_SIZE = 24;
	private static final int[] TT_NODE_X = {240, 188, 292, 188, 292, 240, 388, 388, 388};
	private static final int[] TT_NODE_Y = {42, 84, 84, 128, 128, 172, 84, 128, 172};
	/** Nós liberados por cada nó (as ligações de drawTechTree), para o tooltip mostrar o que vem depois. */
	private static final int[][] TT_CHILDREN = {{1, 2, 6}, {3}, {4}, {5}, {5}, {}, {7}, {8}, {}};
	/** Respec da Árvore da Técnica pede um segundo clique em até 3 s. */
	private long respecArmedUntil;
	private FlatButton respecButton;
	private static final String[] TT_NODE_CODES = {"A1", "A2", "A3", "A4", "A5", "A6", "P1", "P2", "P3"};
	@SuppressWarnings("unchecked")
	private final List<Component>[] techTreeTips = new List[TechniqueTree.NODES];

	private final List<FormattedCharSequence> lines = new ArrayList<>();
	/** Técnicas da lista e a linha de cada uma (y relativo à lista, antes do scroll). */
	private static final int LIST_VIEW_H = STRIP_Y - LIST_Y - 6;
	private static final int[] TREE_ACTIVE_TECHS = {
			Techniques.DIVERGENT_FIST, Techniques.AURA_SLAM, Techniques.CRIMSON_RUSH, Techniques.SIPHON_STRIKE,
			Techniques.PHANTOM_STEP, Techniques.KEEN_BARRAGE, Techniques.FOCUSED_COUNTER, Techniques.SENSE_WAVE,
			Techniques.SIMPLE_DOMAIN
	};
	private final int[] listed = new int[3 + TREE_ACTIVE_TECHS.length + Techniques.ABILITIES_PER_INNATE + 1];
	private final int[] listedY = new int[listed.length];
	private int listedCount;
	private int groupTreeY = -1;
	private int groupInnateY = -1;
	private int listContentH;
	private int techScroll;
	private long builtSignature = Long.MIN_VALUE;
	private int builtDetail = Integer.MIN_VALUE;
	private float builtAttack = Float.NaN;
	/** Tooltips por técnica e por nó, montados sob demanda e descartados quando o estado muda. */
	@SuppressWarnings("unchecked")
	private final List<Component>[] techTips = new List[Techniques.COUNT];
	@SuppressWarnings("unchecked")
	private final List<Component>[] nodeTips = new List[ClassTree.NODES];
	private Component damageLine;
	private Component costLine;
	private Component masteryLine;

	public PathScreen(int tab, boolean animate) {
		super(Component.translatable(tab == TAB_CLASS ? "screen.sorcerers.title.class" : "screen.sorcerers.title.techniques"),
				tab == TAB_CLASS ? TAB_CLASS : TAB_TECHNIQUES, animate);
	}

	private boolean techTab() {
		return tab() == TAB_TECHNIQUES;
	}

	private boolean techTreeView() {
		return techTab() && techSub == 1 && Origins.hasInnate(ClientSorcererState.innate);
	}

	private boolean treeView() {
		return !techTab() && classSub == 1 && ClassTree.hasTree(ClientSorcererState.sorcererClass);
	}

	@Override
	protected void initContent() {
		if (techTab()) {
			initTechniques();
		} else {
			initClass();
		}
		builtSignature = signature();
		builtDetail = Integer.MIN_VALUE;
		invalidateTips();
		refreshDetail();
	}

	private void invalidateTips() {
		for (int i = 0; i < techTips.length; i++) {
			techTips[i] = null;
		}
		for (int i = 0; i < nodeTips.length; i++) {
			nodeTips[i] = null;
		}
		for (int i = 0; i < techTreeTips.length; i++) {
			techTreeTips[i] = null;
		}
	}

	// =====================================================================================
	// Técnicas
	// =====================================================================================

	private void initTechniques() {
		int innate = ClientSorcererState.innate;
		if (Origins.hasInnate(innate)) {
			int availPts = TechniqueTree.availablePoints(ClientSorcererState.mirror());
			for (int s = 0; s < 2; s++) {
				final int value = s;
				Component label = s == 0
						? Component.translatable("screen.sorcerers.path.sub_list")
						: (availPts > 0
								? Component.translatable("screen.sorcerers.path.sub_tech_tree_pts", availPts)
								: Component.translatable("screen.sorcerers.path.sub_tech_tree"));
				FlatButton b = addRenderableWidget(new FlatButton(left + W - 178 + s * 84, top + 6, 80, 16,
						label,
						s == 1 && availPts > 0 ? Ui.GOLD : Ui.CURSED_BLUE, () -> {
							techSub = value;
							rebuildWidgets();
						}));
				b.setSelected(techSub == s);
			}
		}
		int barNum = (ClientSorcererState.activeBar & 1) + 1;
		addRenderableWidget(new FlatButton(left + W - 96, top + STRIP_Y + STRIP_H + 2, 86, 13,
				Component.translatable("screen.sorcerers.path.bar_switch", barNum),
				barNum == 1 ? Ui.CURSED_BLUE : Ui.GOLD,
				() -> send(ActionPayload.SWITCH_BAR, 0)));
		if (techTreeView()) {
			boolean canRespec = (ClientSorcererState.techniqueTreeMask & ~1) != 0
					&& (ClientSorcererState.trainingPoints >= TechniqueTree.RESPEC_TP_COST
					|| (minecraft != null && minecraft.player != null && minecraft.player.isCreative()));
			boolean armed = Util.getMillis() < respecArmedUntil;
			FlatButton respec = addRenderableWidget(new FlatButton(left + 16, top + STRIP_Y - 26, 124, 16,
					Component.translatable(armed ? "screen.sorcerers.path.tech_respec_confirm" : "screen.sorcerers.path.tech_respec",
							TechniqueTree.RESPEC_TP_COST),
					Ui.CRIMSON, () -> {
						if (Util.getMillis() < respecArmedUntil) {
							respecArmedUntil = 0L;
							send(ActionPayload.RESPEC_TECH_TREE, 0);
						} else {
							respecArmedUntil = Util.getMillis() + 3000L;
							rebuildWidgets();
						}
					}));
			respec.active = canRespec;
			respecButton = respec;
			return;
		}
		listedCount = 0;
		int y = GROUP_H;
		// Categoria 1: Fundamentos básicos (Reforço, Pulso, Esquiva)
		for (int t = 0; t < 3; t++) {
			listedY[listedCount] = y;
			listed[listedCount++] = t;
			y += ROW_H;
		}
		// Categoria 2: Combate & Árvores (Punho Divergente + 7 ativas das Árvores + Barreira Simples)
		groupTreeY = y + 3;
		y += GROUP_H + 3;
		for (int i = 0; i < TREE_ACTIVE_TECHS.length; i++) {
			listedY[listedCount] = y;
			listed[listedCount++] = TREE_ACTIVE_TECHS[i];
			y += ROW_H;
		}
		// Categoria 3: Técnica Inata (6 habilidades + Passivo)
		groupInnateY = -1;
		if (innate >= 0 && innate < Origins.INNATE_COUNT) {
			groupInnateY = y + 3;
			y += GROUP_H + 3;
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				listedY[listedCount] = y;
				listed[listedCount++] = Techniques.innateTech(innate, a);
				y += ROW_H;
			}
			listedY[listedCount] = y;
			listed[listedCount++] = PASSIVE;
			y += ROW_H;
		}
		listContentH = y + 4;
		techScroll = Mth.clamp(techScroll, 0, Math.max(0, listContentH - LIST_VIEW_H));
		boolean found = false;
		for (int i = 0; i < listedCount; i++) {
			found |= listed[i] == selectedTech;
		}
		if (!found) {
			selectedTech = -1;
		}
	}

	private static boolean slottable(int tech) {
		return tech != Techniques.REINFORCE && tech != Techniques.DODGE
				&& tech != Techniques.REVERSE_TECHNIQUE && tech != Techniques.DOMAIN_EXPANSION;
	}

	/** Monta o slot na barra ativa com a técnica escolhida; botão direito (ou nada escolhido) esvazia. */
	private void assign(int slot, boolean clear) {
		if (!ClientPlayNetworking.canSend(ActionPayload.TYPE) || (!clear && selectedTech == PASSIVE)) {
			return;
		}
		int tech = !clear && selectedTech >= 0 && slottable(selectedTech) && ClientSorcererState.knows(selectedTech)
				? selectedTech : Techniques.NONE;
		int actualSlot = (ClientSorcererState.activeBar & 1) * Techniques.SLOT_COUNT + slot;
		ClientPlayNetworking.send(new ActionPayload(ActionPayload.SET_SLOT, (byte) actualSlot, tech));
	}

	private float attackDamage() {
		return minecraft != null && minecraft.player != null
				? (float) minecraft.player.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1f;
	}

	private static String fmt(float v) {
		return String.format("%.1f", v);
	}

	/** "Dano médio: X" / "X por pulso · Y por segundo" / efeito principal. */
	private Component damageText(int tech) {
		SorcererData m = ClientSorcererState.mirror();
		float atk = attackDamage();
		float avg = TechniqueDamage.average(m, tech, atk);
		if (avg <= 0f) {
			return Component.translatable("screen.sorcerers.path.effect",
					Component.translatable("technique.sorcerers." + Techniques.KEYS[tech] + ".effect")).withColor(0xFFB8E0A0);
		}
		if (TechniqueDamage.mode(tech) == TechniqueDamage.ZONE) {
			return Component.translatable("screen.sorcerers.path.damage_zone", fmt(avg),
					fmt(TechniqueDamage.perSecond(m, tech, atk))).withColor(0xFFFF9A7A);
		}
		return Component.translatable("screen.sorcerers.path.damage", fmt(avg)).withColor(0xFFFF9A7A);
	}

	private Component costText(int tech) {
		SorcererData m = ClientSorcererState.mirror();
		String cd = fmt(Techniques.cooldown(m, tech) / 20f);
		if (m.race == Origins.RESTRICTED && Techniques.isPhysicalSkillArt(tech)) {
			return Component.translatable("screen.sorcerers.path.cost_stamina", Techniques.physicalStaminaCost(tech), cd)
					.withColor(0xFFE6C85A);
		}
		int cost = Techniques.cost(m, tech);
		return cost > 0
				? Component.translatable("screen.sorcerers.path.cost", cost / 100, cd).withColor(0xFF8FC8FF)
				: Component.translatable("screen.sorcerers.path.cost_free", cd).withColor(0xFF8FC8FF);
	}

	/** Requisito de descoberta (null se já conhecida). */
	private static Component requirement(int tech) {
		if (ClientSorcererState.knows(tech)) {
			return null;
		}
		if (!Techniques.isInnate(tech)) {
			return Component.translatable("screen.sorcerers.path.req_learn").withColor(Ui.RED);
		}
		int ability = Techniques.abilityIndex(tech);
		if (ability == TechniqueTree.ULTIMATE_NODE && ClientSorcererState.grade < Grade.GRADE_2) {
			return Component.translatable("screen.sorcerers.path.req_tree_grade2", TechniqueTree.NODE_COST[ability]).withColor(Ui.RED);
		}
		return Component.translatable("screen.sorcerers.path.req_tree", TechniqueTree.NODE_COST[ability]).withColor(Ui.RED);
	}

	private static Component name(int tech) {
		return Component.translatable("technique.sorcerers." + Techniques.KEYS[tech]);
	}

	private List<Component> techTip(int tech) {
		List<Component> tip = techTips[tech];
		if (tip == null) {
			tip = new ArrayList<>(5);
			String lvlTag = Techniques.isInnate(tech)
					? "Nv " + TechniqueTree.level(ClientSorcererState.masteryXp[Techniques.masteryRoot(tech)])
					: Techniques.ROMAN[ClientSorcererState.masteryLevel(tech) - 1];
			tip.add(name(tech).copy().withColor(Ui.GOLD).append(Component.literal(" " + lvlTag).withColor(Ui.TEXT_DIM)));
			tip.add(costText(tech));
			tip.add(damageText(tech));
			Component req = requirement(tech);
			if (req != null) {
				tip.add(req);
			}
			techTips[tech] = tip;
		}
		return tip;
	}

	// =====================================================================================
	// Classe
	// =====================================================================================

	private void initClass() {
		int cls = ClientSorcererState.sorcererClass;
		if (ClassTree.hasTree(cls)) {
			for (int s = 0; s < 2; s++) {
				final int value = s;
				FlatButton b = addRenderableWidget(new FlatButton(left + W - 178 + s * 84, top + 6, 80, 16,
						Component.translatable(s == 0 ? "screen.sorcerers.path.sub_class" : "screen.sorcerers.path.sub_tree"),
						Ui.GOLD, () -> {
							classSub = value;
							rebuildWidgets();
						}));
				b.setSelected(classSub == s);
			}
		}
		if (treeView()) {
			return; // a árvore é desenhada e clicada à mão
		}
		int y = top + BODY + 4;
		if (cls == Origins.CLASS_NONE) {
			for (int k = 1; k < Origins.CLASS_COUNT; k++) {
				final int value = k;
				FlatButton b = addRenderableWidget(new FlatButton(left + 10, y + (k - 1) * 22, LIST_W, 18,
						Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[k]), CLASS_COLORS[k], () -> {
							selectedClass = value;
							rebuildWidgets();
						}));
				b.setSelected(selectedClass == k);
				b.active = Origins.classAllowed(ClientSorcererState.race, k);
			}
			FlatButton choose = addRenderableWidget(new FlatButton(left + W - 166, top + H - 28, 150, 18,
					Component.translatable("screen.sorcerers.path.choose_class"), Ui.GOLD, () -> send(ActionPayload.CHOOSE_CLASS, selectedClass)));
			choose.active = ClientSorcererState.originChosen() && ClientSorcererState.level >= Origins.CLASS_MIN_LEVEL
					&& Origins.classAllowed(ClientSorcererState.race, selectedClass);
			return;
		}
		for (int s = 1; s <= 2; s++) {
			final int value = s;
			FlatButton b = addRenderableWidget(new FlatButton(left + 10, y + 26 + (s - 1) * 22, LIST_W, 18,
					Component.translatable("spec.sorcerers." + Origins.specKey(cls, s)), CLASS_COLORS[cls], () -> {
						selectedSpec = value;
						rebuildWidgets();
					}));
			int spec = ClientSorcererState.specialization;
			b.setSelected(spec == s || (spec == 0 && selectedSpec == s));
			b.active = spec == 0;
		}
		if (ClientSorcererState.specialization == 0) {
			FlatButton choose = addRenderableWidget(new FlatButton(left + W - 166, top + H - 28, 150, 18,
					Component.translatable("screen.sorcerers.path.choose_spec"), Ui.GOLD, () -> send(ActionPayload.CHOOSE_SPEC, selectedSpec)));
			choose.active = ClientSorcererState.level >= Origins.SPEC_MIN_LEVEL;
		}
	}

	private void send(byte action, int arg) {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(action, (byte) arg, 0));
		}
	}

	/** Valor de um nó formatado ("+4%", "−5%", "+1"). */
	private static String nodeValue(int effect, float v) {
		boolean neg = effect == ClassTree.TECH_COST || effect == ClassTree.DMG_TAKEN || effect == ClassTree.COOLDOWN
				|| effect == ClassTree.REINFORCE_DRAIN;
		String n = ClassTree.percent(effect) ? Math.round(v * 100f) + "%" : Integer.toString(Math.round(v));
		return (neg ? "−" : "+") + n;
	}

	private List<Component> nodeTip(int node) {
		List<Component> tip = nodeTips[node];
		if (tip == null) {
			SorcererData m = ClientSorcererState.mirror();
			int cls = m.sorcererClass;
			int effect = ClassTree.effect(cls, node);
			float per = ClassTree.value(cls, node);
			int rank = m.treeRanks[node];
			int max = ClassTree.MAX_RANKS[node];
			tip = new ArrayList<>(7);
			MutableComponent title = Component.translatable("tree.sorcerers.effect." + effect).withColor(Ui.GOLD);
			if (ClassTree.isApex(node)) {
				title = Component.translatable("screen.sorcerers.tree.apex", title).withColor(Ui.GOLD);
			}
			tip.add(title);
			tip.add(Component.translatable("screen.sorcerers.tree.rank", rank, max).withColor(Ui.TEXT_DIM));
			tip.add(Component.translatable("screen.sorcerers.tree.per_rank", nodeValue(effect, per)).withColor(0xFFB8E0A0));
			if (rank > 0) {
				tip.add(Component.translatable("screen.sorcerers.tree.current", nodeValue(effect, per * rank)).withColor(0xFFB8E0A0));
			}
			tip.add(Component.translatable("screen.sorcerers.tree.cost").withColor(0xFF8FC8FF));
			if (rank >= max) {
				tip.add(Component.translatable("screen.sorcerers.tree.maxed").withColor(Ui.GOLD));
			} else if (!ClassTree.unlocked(m.treeRanks, node)) {
				int parent = ClassTree.parent(node);
				if (parent >= 0 && m.treeRanks[parent] <= 0) {
					tip.add(Component.translatable("screen.sorcerers.tree.req_parent",
							Component.translatable("tree.sorcerers.effect." + ClassTree.effect(cls, parent))).withColor(Ui.RED));
				}
				if (ClassTree.isApex(node)) {
					tip.add(Component.translatable("screen.sorcerers.tree.req_apex", ClassTree.APEX_BRANCH_POINTS).withColor(Ui.RED));
				}
			} else if (ClassTree.availablePoints(m) <= 0) {
				tip.add(Component.translatable("screen.sorcerers.tree.no_points").withColor(Ui.RED));
			} else {
				tip.add(Component.translatable("screen.sorcerers.tree.click").withColor(Ui.GREEN));
			}
			nodeTips[node] = tip;
		}
		return tip;
	}

	private static int nodeY(int node) {
		return TREE_TOP + NODE_ROW[node] * ROW_STEP;
	}

	// =====================================================================================
	// Estado
	// =====================================================================================

	/** Assinatura do que a tela mostra: muda quando um pacote do servidor muda algo relevante. */
	private static long signature() {
		long h = ClientSorcererState.innate * 31L + ClientSorcererState.sorcererClass;
		h = h * 31 + ClientSorcererState.specialization;
		h = h * 31 + ClientSorcererState.level;
		h = h * 31 + ClientSorcererState.grade;
		h = h * 31 + ClientSorcererState.knownTechniques;
		h = h * 31 + ClientSorcererState.sheetVersion;
		for (int s = 0; s < Techniques.TOTAL_SLOTS; s++) {
			h = h * 31 + ClientSorcererState.slots[s];
		}
		h = h * 31 + ClientSorcererState.activeBar;
		h = h * 31 + ClientSorcererState.techniqueTreeMask;
		h = h * 31 + ClientSorcererState.trainingPoints;
		for (int t = 0; t < Techniques.COUNT; t++) {
			h = h * 31 + ClientSorcererState.masteryXp[t];
		}
		return h;
	}

	@Override
	public void tick() {
		if (respecButton != null && respecArmedUntil != 0L && Util.getMillis() >= respecArmedUntil) {
			respecArmedUntil = 0L;
			rebuildWidgets();
		}
		if (signature() != builtSignature) {
			rebuildWidgets();
		}
		float atk = attackDamage();
		if (atk != builtAttack) {
			builtAttack = atk;
			builtDetail = Integer.MIN_VALUE;
			invalidateTips();
		}
		refreshDetail();
	}

	/** Texto do painel da direita, refeito só quando a seleção ou o estado muda. */
	private void refreshDetail() {
		int detail = techTab() ? selectedTech : 1000 + (ClientSorcererState.sorcererClass == 0 ? selectedClass : 100 + selectedSpec) + classSub * 10000;
		if (detail == builtDetail) {
			return;
		}
		builtDetail = detail;
		lines.clear();
		damageLine = costLine = masteryLine = null;
		if (techTab()) {
			refreshTechDetail();
			return;
		}
		if (treeView()) {
			return;
		}
		int w = W - LIST_W - 40;
		int cls = ClientSorcererState.sorcererClass;
		if (cls == Origins.CLASS_NONE) {
			add(Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[selectedClass]).withColor(CLASS_COLORS[selectedClass]), w);
			add(Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[selectedClass] + ".desc"), w);
			lines.add(FormattedCharSequence.EMPTY);
			if (!Origins.classAllowed(ClientSorcererState.race, selectedClass)) {
				add(Component.translatable("screen.sorcerers.path.class_race").withColor(Ui.RED), w);
			} else if (ClientSorcererState.level < Origins.CLASS_MIN_LEVEL) {
				add(Component.translatable("screen.sorcerers.path.class_level", Origins.CLASS_MIN_LEVEL).withColor(Ui.RED), w);
			}
			return;
		}
		add(Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[cls]).withColor(CLASS_COLORS[cls]), w);
		add(Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[cls] + ".desc"), w);
		lines.add(FormattedCharSequence.EMPTY);
		int spec = ClientSorcererState.specialization != 0 ? ClientSorcererState.specialization : selectedSpec;
		add(Component.translatable("spec.sorcerers." + Origins.specKey(cls, spec)).withColor(Ui.GOLD), w);
		add(Component.translatable("spec.sorcerers." + Origins.specKey(cls, spec) + ".desc"), w);
		if (ClientSorcererState.specialization == 0 && ClientSorcererState.level < Origins.SPEC_MIN_LEVEL) {
			add(Component.translatable("screen.sorcerers.path.spec_level", Origins.SPEC_MIN_LEVEL).withColor(Ui.RED), w);
		}
		lines.add(FormattedCharSequence.EMPTY);
		add(Component.translatable("screen.sorcerers.path.tree_hint").withColor(Ui.TEXT_DIM), w);
	}

	private void refreshTechDetail() {
		int innate = ClientSorcererState.innate;
		if (innate >= 0 && innate < Origins.INNATE_COUNT) {
			int xp = ClientSorcererState.masteryXp[Techniques.masteryRoot(Techniques.innateTech(innate, 0))];
			int lvl = TechniqueTree.level(xp);
			masteryLine = lvl >= TechniqueTree.MAX_LEVEL
					? Component.translatable("screen.sorcerers.path.tech_level_max", Component.translatable("innate.sorcerers." + Origins.innateKey(innate)), lvl)
					: Component.translatable("screen.sorcerers.path.tech_level", Component.translatable("innate.sorcerers." + Origins.innateKey(innate)),
							lvl, xp, TechniqueTree.xpForLevel(lvl + 1));
		}
		int textW = DETAIL_W - 16;
		if (selectedTech == PASSIVE && innate >= 0) {
			String key = "passive.sorcerers." + Origins.innateKey(innate);
			add(Component.translatable(key + ".desc"), textW);
			lines.add(FormattedCharSequence.EMPTY);
			add(Component.translatable("resource.sorcerers." + innate + ".line").withColor(Ui.GOLD), textW);
			lines.add(FormattedCharSequence.EMPTY);
			add(Component.translatable("screen.sorcerers.path.passive_hint").withColor(Ui.TEXT_DIM), textW);
			return;
		}
		if (selectedTech < 0) {
			add(Component.translatable("screen.sorcerers.path.origin",
					Component.translatable("race.sorcerers." + Origins.key(Origins.RACE_KEYS, ClientSorcererState.race)),
					Component.translatable(Origins.originLangKey(ClientSorcererState.race, ClientSorcererState.clan)),
					Component.translatable("innate.sorcerers." + Origins.innateKey(innate))).withColor(Ui.TEXT_DIM), textW);
			lines.add(FormattedCharSequence.EMPTY);
			add(Component.translatable("screen.sorcerers.path.slots_hint"), textW);
			if (innate >= 0) {
				lines.add(FormattedCharSequence.EMPTY);
				add(Component.translatable("innate.sorcerers." + Origins.innateKey(innate) + ".desc").withColor(Ui.TEXT_DIM), textW);
			}
			return;
		}
		int tech = selectedTech;
		costLine = costText(tech);
		damageLine = damageText(tech);
		add(Component.translatable("technique.sorcerers." + Techniques.KEYS[tech] + ".desc"), textW);
		if (Techniques.isInnate(tech) && Techniques.family(tech) >= 0) {
			add(Component.translatable("resource.sorcerers." + Techniques.family(tech) + ".line").withColor(Ui.GOLD), textW);
		}
		Component req = requirement(tech);
		if (req != null) {
			add(req, textW);
		} else if (!slottable(tech)) {
			add(Component.translatable("screen.sorcerers.path.own_key").withColor(Ui.TEXT_DIM), textW);
		}
	}

	private void add(Component text, int width) {
		lines.addAll(font.split(text, width));
	}

	// =====================================================================================
	// Cliques
	// =====================================================================================

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (techTab()) {
			int mx = Math.round(toLocalX(mouseX)) - left;
			int my = Math.round(toLocalY(mouseY)) - top;
			if (inside(mx, my, LIST_X, LIST_Y, LIST_W + 6, LIST_VIEW_H)) {
				int maxScroll = Math.max(0, listContentH - LIST_VIEW_H);
				techScroll = Mth.clamp(techScroll - (int) Math.round(scrollY * 18.0), 0, maxScroll);
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (super.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}
		int mx = Math.round(toLocalX(mouseX)) - left;
		int my = Math.round(toLocalY(mouseY)) - top;
		if (techTab()) {
			if (!techTreeView() && inside(mx, my, LIST_X, LIST_Y, LIST_W, LIST_VIEW_H)) {
				int relY = my - LIST_Y + techScroll;
				for (int i = 0; i < listedCount; i++) {
					if (relY >= listedY[i] && relY < listedY[i] + ROW_H - 1) {
						selectedTech = selectedTech == listed[i] ? -1 : listed[i];
						click();
						return true;
					}
				}
			} else if (techTreeView()) {
				SorcererData m = ClientSorcererState.mirror();
				for (int n = 0; n < TechniqueTree.NODES; n++) {
					if (inside(mx, my, TT_NODE_X[n], TT_NODE_Y[n], TT_NODE_SIZE, TT_NODE_SIZE)) {
						selectedTreeNode = n;
						if (TechniqueTree.canUnlock(m, n)) {
							send(ActionPayload.UNLOCK_TECH_NODE, n);
							click();
						} else if (n < TechniqueTree.ACTIVES && TechniqueTree.hasNode(m, n)) {
							int t = Techniques.innateTech(ClientSorcererState.innate, n);
							selectedTech = selectedTech == t ? -1 : t;
							click();
						} else {
							click();
						}
						return true;
					}
				}
			}
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				if (inside(mx, my, 10 + s * (SLOT_W + SLOT_GAP), STRIP_Y, SLOT_W, STRIP_H)) {
					assign(s, button == 1);
					click();
					return true;
				}
			}
		} else if (treeView()) {
			for (int n = 0; n < ClassTree.NODES; n++) {
				if (inside(mx, my, NODE_X[n], nodeY(n), NODE_W, NODE_H)) {
					if (ClassTree.canSpend(ClientSorcererState.mirror(), n)) {
						send(ActionPayload.SPEND_CLASS_NODE, n);
						click();
					}
					return true;
				}
			}
		}
		return false;
	}

	private void click() {
		if (minecraft != null) {
			minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
					net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
		}
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// =====================================================================================
	// Desenho
	// =====================================================================================

	@Override
	protected void drawPanels(GuiGraphics g) {
		if (techTreeView()) {
			Ui.panel(g, left + 10, top + LIST_Y, 136, STRIP_Y - LIST_Y - 6, Ui.BG_SOFT, Ui.BORDER, Ui.GOLD);
			Ui.panel(g, left + TT_PANEL_X, top + LIST_Y, W - TT_PANEL_X - 10, STRIP_Y - LIST_Y - 6, Ui.BG_SOFT, Ui.BORDER, Ui.CURSED_BLUE);
			return;
		}
		if (techTab()) {
			Ui.panel(g, left + DETAIL_X, top + LIST_Y, DETAIL_W, STRIP_Y - LIST_Y - 6, Ui.BG_SOFT, Ui.BORDER, Ui.CURSED_BLUE);
			return;
		}
		if (treeView()) {
			Ui.panel(g, left + 10, top + LIST_Y, TREE_X - 18, H - LIST_Y - 26, Ui.BG_SOFT, Ui.BORDER, Ui.GOLD);
			return;
		}
		int x = left + LIST_W + 26;
		int y = top + BODY + 4;
		Ui.panel(g, x - 6, y - 4, W - (x - left) - 10, H - (y - top) - 34, Ui.BG_SOFT, Ui.BORDER, Ui.GOLD);
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int mx = mouseX - left;
		int my = mouseY - top;
		if (techTreeView()) {
			drawTechTree(g, mx, my);
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				drawSlot(g, s, mx, my);
			}
			Ui.scaledText(g, font, Component.translatable("screen.sorcerers.path.bar_label", (ClientSorcererState.activeBar & 1) + 1),
					left + 10, top + STRIP_Y + STRIP_H + 4, 0.75f, Ui.TEXT_DIM, false);
		} else if (techTab()) {
			drawTechniques(g, mx, my);
		} else if (treeView()) {
			drawTree(g, mx, my);
		} else {
			int x = left + LIST_W + 26;
			int y = top + BODY + 8;
			for (int i = 0; i < lines.size() && y < top + H - 44; i++, y += 10) {
				g.drawString(font, lines.get(i), x, y, Ui.TEXT, false);
			}
			if (ClientSorcererState.sorcererClass != Origins.CLASS_NONE) {
				g.drawString(font, Component.translatable("screen.sorcerers.path.your_class",
						Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[ClientSorcererState.sorcererClass])),
						left + 12, top + BODY + 8, Ui.TEXT, false);
			}
		}
		if (!techTab()) {
			Component grade = Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(ClientSorcererState.grade)]);
			g.drawString(font, Component.translatable("screen.sorcerers.path.footer", ClientSorcererState.level, grade),
					left + 12, top + H - 14, Ui.TEXT_DIM, false);
		}
	}

	private void drawTechniques(GuiGraphics g, int mx, int my) {
		// ----- Lista agrupada com scroll + recorte scissor -----
		int scX1 = (int) Math.floor((left + LIST_X - width / 2.0) * scale + width / 2.0);
		int scY1 = (int) Math.floor((top + LIST_Y - height / 2.0) * scale + height / 2.0);
		int scX2 = (int) Math.ceil((left + LIST_X + LIST_W - width / 2.0) * scale + width / 2.0);
		int scY2 = (int) Math.ceil((top + LIST_Y + LIST_VIEW_H - height / 2.0) * scale + height / 2.0);
		boolean inListBox = inside(mx, my, LIST_X, LIST_Y, LIST_W, LIST_VIEW_H);
		int baseListY = top + LIST_Y - techScroll;
		g.enableScissor(scX1, scY1, scX2, scY2);
		Ui.sectionTitle(g, font, Component.translatable("screen.sorcerers.path.group_fund"), left + LIST_X, baseListY + 1, LIST_W - 6, Ui.CURSED_BLUE);
		if (groupTreeY >= 0) {
			Ui.sectionTitle(g, font, Component.translatable("screen.sorcerers.path.group_tree"), left + LIST_X, baseListY + groupTreeY + 1, LIST_W - 6, 0xFF39C48E);
		}
		if (groupInnateY >= 0) {
			Ui.sectionTitle(g, font, Component.translatable("screen.sorcerers.path.group_innate"), left + LIST_X, baseListY + groupInnateY + 1, LIST_W - 6, Ui.GOLD);
		}
		for (int i = 0; i < listedCount; i++) {
			int tech = listed[i];
			int rowLocalY = LIST_Y + listedY[i] - techScroll;
			if (rowLocalY + ROW_H < LIST_Y || rowLocalY > LIST_Y + LIST_VIEW_H) {
				continue;
			}
			int x = left + LIST_X;
			int y = top + rowLocalY;
			boolean hover = inListBox && inside(mx, my, LIST_X, rowLocalY, LIST_W - 6, ROW_H - 1);
			if (tech == PASSIVE) {
				drawPassiveRow(g, x, y, hover);
				continue;
			}
			boolean known = ClientSorcererState.knows(tech);
			boolean sel = tech == selectedTech;
			int accent = TechMarkers.color(tech);
			if (sel || hover) {
				Ui.cutRect(g, x, y, LIST_W - 6, ROW_H - 1, 4, sel ? Ui.alpha(accent, 0x50) : 0x30FFFFFF);
			}
			if (sel) {
				g.fill(x, y + 2, x + 2, y + ROW_H - 3, accent);
			}
			if (known) {
				TechIcons.draw(g, tech, x + 4, y, 16);
			} else {
				TechIcons.drawDim(g, tech, x + 4, y, 16, 0.3f);
			}
			g.drawString(font, name(tech), x + 24, y + 4, known ? Ui.TEXT : 0xFF5A5262, false);
			String lvlTag = !known ? "?"
					: Techniques.isInnate(tech) ? "Nv" + TechniqueTree.level(ClientSorcererState.masteryXp[Techniques.masteryRoot(tech)])
					: Techniques.ROMAN[ClientSorcererState.masteryLevel(tech) - 1];
			g.drawString(font, lvlTag, x + LIST_W - 10 - font.width(lvlTag), y + 4, known ? Ui.GOLD : 0xFF5A5262, false);
			if (hover) {
				tooltip = techTip(tech);
			}
		}
		g.disableScissor();
		// Barra de rolagem fina à direita da lista
		if (listContentH > LIST_VIEW_H) {
			int trackX = left + LIST_X + LIST_W - 3;
			int trackY = top + LIST_Y;
			g.fill(trackX, trackY, trackX + 2, trackY + LIST_VIEW_H, 0x40FFFFFF);
			int thumbH = Math.max(18, LIST_VIEW_H * LIST_VIEW_H / listContentH);
			int maxScroll = listContentH - LIST_VIEW_H;
			int thumbY = trackY + (LIST_VIEW_H - thumbH) * techScroll / Math.max(1, maxScroll);
			g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, Ui.GOLD);
		}

		// ----- Detalhe -----
		int dx = left + DETAIL_X + 8;
		int dy = top + LIST_Y + 6;
		int innate = ClientSorcererState.innate;
		if (masteryLine != null) {
			drawMasteryBand(g, dx, dy, DETAIL_W - 16, innate, mx, my);
			dy += BAND_H;
		}
		int bottom = top + STRIP_Y - 10;
		if (selectedTech == PASSIVE && innate >= 0) {
			int accent = TechMarkers.familyColor(innate);
			g.fill(dx, dy, dx + 36, dy + 36, 0xFF120E16);
			Ui.border(g, dx, dy, 36, 36, accent);
			TechIcons.drawPassive(g, innate, dx + 2, dy + 2, 32);
			Ui.scaledText(g, font, passiveName(innate), dx + 42, dy + 1, 1.15f, Ui.GOLD, true);
			g.drawString(font, Component.translatable("screen.sorcerers.path.passive"), dx + 42, dy + 16, accent, false);
			dy += 42;
		} else if (selectedTech >= 0) {
			int tech = selectedTech;
			boolean known = ClientSorcererState.knows(tech);
			g.fill(dx, dy, dx + 36, dy + 36, 0xFF120E16);
			Ui.border(g, dx, dy, 36, 36, TechMarkers.color(tech));
			if (known) {
				TechIcons.draw(g, tech, dx + 2, dy + 2, 32);
			} else {
				TechIcons.drawDim(g, tech, dx + 2, dy + 2, 32, 0.35f);
			}
			Ui.scaledText(g, font, name(tech), dx + 42, dy + 1, 1.15f, Ui.GOLD, true);
			if (costLine != null) {
				g.drawString(font, costLine, dx + 42, dy + 14, 0xFFFFFFFF, false);
			}
			if (damageLine != null) {
				g.drawString(font, damageLine, dx + 42, dy + 25, 0xFFFFFFFF, false);
			}
			dy += 42;
		}
		for (int i = 0; i < lines.size() && dy + 9 <= bottom; i++, dy += 10) {
			g.drawString(font, lines.get(i), dx, dy, Ui.TEXT, false);
		}

		// ----- Faixa dos slots -----
		for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
			drawSlot(g, s, mx, my);
		}
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.path.slot_hint"), left + 10, top + STRIP_Y + STRIP_H + 4,
				0.75f, Ui.TEXT_DIM, false);
	}

	/** Faixa do nível de técnica inata: barra de XP, pontos disponíveis e os 6 marcos da técnica. */
	private void drawMasteryBand(GuiGraphics g, int x, int y, int w, int innate, int mx, int my) {
		SorcererData m = ClientSorcererState.mirror();
		g.drawString(font, masteryLine, x, y, Ui.TEXT, false);
		int pts = TechniqueTree.availablePoints(m);
		Component ptLabel = Component.translatable("screen.sorcerers.path.tech_points", pts);
		Ui.scaledText(g, font, ptLabel, x + w - font.width(ptLabel) * 0.75f, y + 1, 0.75f, pts > 0 ? Ui.GOLD : Ui.TEXT_DIM, false);
		int xp = ClientSorcererState.masteryXp[Techniques.masteryRoot(Techniques.innateTech(innate, 0))];
		float prog = TechniqueTree.progress(xp);
		int by = y + 11;
		g.fill(x, by, x + w, by + 4, 0xFF1A141E);
		g.fillGradient(x, by, x + Math.round(w * prog), by + 4, 0xFFFFD976, 0xFFC8102E);
		Ui.border(g, x - 1, by - 1, w + 2, 6, 0xFF3A2C36);
		int step = w / Techniques.ABILITIES_PER_INNATE;
		for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
			int tech = Techniques.innateTech(innate, a);
			boolean lit = ClientSorcererState.knows(tech);
			int cx = x + step * a + step / 2;
			int iy = by + 8;
			Ui.diamond(g, cx, by + 2, 3, lit ? Ui.GOLD : 0xFF4A3E50);
			if (lit) {
				g.fill(cx - 10, iy - 1, cx + 10, iy + 19, Ui.alpha(TechMarkers.color(tech), 0x40));
				TechIcons.draw(g, tech, cx - 8, iy + 1, 16);
			} else {
				TechIcons.drawDim(g, tech, cx - 8, iy + 1, 16, 0.25f);
			}
			String costTag = a == 0 ? "1" : TechniqueTree.NODE_COST[a] + "P";
			Ui.scaledText(g, font, costTag, cx + 9, iy + 12, 0.6f, lit ? Ui.GOLD : 0xFF6A6072, false);
			if (inside(mx, my, cx - 10 - left, iy - 1 - top, 20, 20)) {
				tooltip = techTip(tech);
			}
		}
	}

	private void drawTechTree(GuiGraphics g, int mx, int my) {
		SorcererData m = ClientSorcererState.mirror();
		int innate = m.innate;
		if (!Origins.hasInnate(innate)) {
			return;
		}
		int familyColor = TechMarkers.familyColor(innate);
		int px = left + 16;
		int py = top + LIST_Y + 8;
		g.drawString(font, Component.translatable("innate.sorcerers." + Origins.innateKey(innate)), px, py, familyColor, false);
		py += 13;
		int xp = m.masteryXp[Techniques.innateTech(innate, 0)];
		int lvl = TechniqueTree.level(xp);
		Ui.scaledText(g, font, "Nv " + lvl + " / " + TechniqueTree.MAX_LEVEL, px, py, 0.8f, Ui.TEXT, false);
		py += 10;
		g.fill(px, py, px + 124, py + 4, 0xFF1A141E);
		g.fillGradient(px, py, px + Math.round(124 * TechniqueTree.progress(xp)), py + 4, 0xFFFFD976, 0xFFC8102E);
		Ui.border(g, px - 1, py - 1, 126, 6, 0xFF3A2C36);
		py += 11;
		int avail = TechniqueTree.availablePoints(m);
		Ui.scaledText(g, font, Integer.toString(avail), px, py, 1.9f, avail > 0 ? Ui.GOLD : Ui.TEXT_DIM, true);
		g.drawString(font, Component.translatable("screen.sorcerers.path.tech_points", avail), px + 26, py + 4, Ui.TEXT, false);
		py += 20;
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.path.tech_earned",
				TechniqueTree.earnedPoints(m), TechniqueTree.spentPoints(m.techniqueTreeMask)),
				px, py, 0.75f, Ui.TEXT_DIM, false);
		py += 14;
		if (selectedTech >= 0 && Techniques.isInnate(selectedTech)) {
			Ui.scaledText(g, font, name(selectedTech), px, py, 0.8f, Ui.GOLD, false);
			py += 10;
			Ui.scaledText(g, font, Component.translatable("screen.sorcerers.path.slots_hint"), px, py, 0.7f, Ui.TEXT_DIM, false);
		} else if (selectedTreeNode >= 0 && selectedTreeNode < TechniqueTree.NODES) {
			Component nodeTitle = selectedTreeNode < TechniqueTree.ACTIVES
					? name(Techniques.innateTech(innate, selectedTreeNode))
					: selectedTreeNode == TechniqueTree.PASSIVE_BASE
							? passiveName(innate)
							: Component.translatable("technique_tree.sorcerers.passive_" + (selectedTreeNode - TechniqueTree.PASSIVE_BASE + 1));
			Ui.scaledText(g, font, nodeTitle, px, py, 0.75f, Ui.GOLD, false);
			py += 10;
			Component status = TechniqueTree.hasNode(m, selectedTreeNode)
					? Component.translatable("screen.sorcerers.path.tech_unlocked").withColor(Ui.GREEN)
					: Component.translatable("screen.sorcerers.path.tech_cost_pt", TechniqueTree.NODE_COST[selectedTreeNode]).withColor(0xFF8FC8FF);
			Ui.scaledText(g, font, status, px, py, 0.7f, Ui.TEXT, false);
		}

		// ----- Ligações entre os 9 nós -----
		drawTreeLink(g, m, 0, 1, familyColor);
		drawTreeLink(g, m, 0, 2, familyColor);
		drawTreeLink(g, m, 0, 6, Ui.GOLD);
		drawTreeLink(g, m, 1, 3, familyColor);
		drawTreeLink(g, m, 2, 4, familyColor);
		drawTreeLink(g, m, 3, 5, familyColor);
		drawTreeLink(g, m, 4, 5, familyColor);
		drawTreeLink(g, m, 6, 7, Ui.GOLD);
		drawTreeLink(g, m, 7, 8, Ui.GOLD);

		// Rótulo das colunas
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.path.group_innate"), left + TT_PANEL_X + 10, top + LIST_Y + 6, 0.7f, familyColor, false);
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.path.passive"), left + 382, top + LIST_Y + 6, 0.7f, Ui.GOLD, false);

		// ----- 9 Nós (6 ativas + 3 passivas) -----
		long now = Util.getMillis();
		float pulse = 0.5f + 0.5f * Mth.sin(now / 180f);
		for (int n = 0; n < TechniqueTree.NODES; n++) {
			int x = left + TT_NODE_X[n];
			int y = top + TT_NODE_Y[n];
			boolean has = TechniqueTree.hasNode(m, n);
			boolean can = TechniqueTree.canUnlock(m, n);
			boolean isPass = n >= TechniqueTree.PASSIVE_BASE;
			int accent = isPass ? Ui.GOLD : TechMarkers.color(Techniques.innateTech(innate, n));
			g.fill(x, y, x + TT_NODE_SIZE, y + TT_NODE_SIZE, has ? 0xFF1B1520 : 0xFF100C14);
			if (has && selectedTech == Techniques.innateTech(innate, n) && !isPass) {
				Ui.border(g, x - 2, y - 2, TT_NODE_SIZE + 4, TT_NODE_SIZE + 4, 0xFFFFFFFF);
			} else if (has) {
				Ui.border(g, x - 2, y - 2, TT_NODE_SIZE + 4, TT_NODE_SIZE + 4, Ui.alpha(accent, 0x50));
				Ui.border(g, x - 1, y - 1, TT_NODE_SIZE + 2, TT_NODE_SIZE + 2, accent);
			} else if (can) {
				Ui.border(g, x - 2, y - 2, TT_NODE_SIZE + 4, TT_NODE_SIZE + 4, Ui.alpha(canColor(), 0x60 + Math.round(pulse * 0x9F)));
			} else {
				Ui.border(g, x, y, TT_NODE_SIZE, TT_NODE_SIZE, 0xFF3A2C36);
			}
			if (isPass) {
				if (has) {
					TechIcons.drawPassive(g, innate, x + 4, y + 4, 16);
				} else {
					TechIcons.drawPassiveDim(g, innate, x + 4, y + 4, 16, can ? 0.65f : 0.25f);
				}
			} else {
				int tech = Techniques.innateTech(innate, n);
				if (has) {
					TechIcons.draw(g, tech, x + 4, y + 4, 16);
				} else {
					TechIcons.drawDim(g, tech, x + 4, y + 4, 16, can ? 0.65f : 0.25f);
				}
			}
			if (!has && !can) {
				// Cadeado: arco + corpo, no canto inferior direito.
				int lx = x + TT_NODE_SIZE - 7;
				int ly = y + TT_NODE_SIZE - 7;
				g.fill(lx + 1, ly, lx + 4, ly + 1, 0xFF9A93A8);
				g.fill(lx + 1, ly, lx + 2, ly + 3, 0xFF9A93A8);
				g.fill(lx + 3, ly, lx + 4, ly + 3, 0xFF9A93A8);
				g.fill(lx, ly + 2, lx + 5, ly + 6, 0xFF9A93A8);
			} else if (!has) {
				int lx = x + TT_NODE_SIZE - 6;
				int ly = y + 1;
				g.fill(lx + 2, ly, lx + 3, ly + 5, canColor());
				g.fill(lx, ly + 2, lx + 5, ly + 3, canColor());
			}
			String tag = has ? TT_NODE_CODES[n] + " ✓" : TT_NODE_CODES[n] + " · " + TechniqueTree.NODE_COST[n] + "P";
			Ui.scaledText(g, font, tag, x + (TT_NODE_SIZE - font.width(tag) * 0.58f) / 2f, y + TT_NODE_SIZE + 2, 0.58f,
					has ? Ui.GOLD : can ? canColor() : 0xFF6A6072, true);
			if (inside(mx, my, TT_NODE_X[n], TT_NODE_Y[n], TT_NODE_SIZE, TT_NODE_SIZE)) {
				tooltip = techTreeNodeTip(m, n);
			}
		}
	}

	/**
	 * Ligação entre dois nós (Fase 6B): três estados. Liberada (os dois nós aprendidos) = linha cheia na
	 * cor da família com núcleo claro e uma faísca correndo do pai para o filho; disponível (pai aprendido,
	 * filho liberável) = tracejado pulsando que anda em direção ao filho; bloqueada = tracejado apagado.
	 * Caminho em até 3 trechos retos, sem alocação.
	 */
	private void drawTreeLink(GuiGraphics g, SorcererData m, int from, int to, int activeColor) {
		boolean fromHas = TechniqueTree.hasNode(m, from);
		boolean toHas = TechniqueTree.hasNode(m, to);
		boolean open = fromHas && !toHas && TechniqueTree.parentSatisfied(m.techniqueTreeMask, to);
		int x0 = left + TT_NODE_X[from] + TT_NODE_SIZE / 2;
		int y0 = top + TT_NODE_Y[from] + TT_NODE_SIZE;
		int x1 = left + TT_NODE_X[to] + TT_NODE_SIZE / 2;
		int y1 = top + TT_NODE_Y[to];
		int mid = (y0 + y1) / 2;
		long now = Util.getMillis();
		if (fromHas && toHas) {
			linkPath(g, x0, y0, x1, y1, mid, 2, Ui.alpha(activeColor, 0x50), 0, 0);
			linkPath(g, x0, y0, x1, y1, mid, 1, activeColor, 0, 0);
			// Faísca correndo pelo caminho.
			int s1 = Math.abs(mid - y0);
			int s2 = s1 + Math.abs(x1 - x0);
			int total = x0 == x1 ? Math.abs(y1 - y0) : s2 + Math.abs(y1 - mid);
			if (total > 0 && !ClientConfig.reduceMotion) {
				int pos = (int) ((now / 12L + from * 37L + to * 11L) % (total + 40));
				if (pos < total) {
					int px;
					int py;
					if (x0 == x1) {
						px = x0;
						py = y0 + pos;
					} else if (pos < s1) {
						px = x0;
						py = y0 + pos;
					} else if (pos < s2) {
						px = x0 + (x1 > x0 ? 1 : -1) * (pos - s1);
						py = mid;
					} else {
						px = x1;
						py = mid + (pos - s2);
					}
					g.fill(px - 2, py - 2, px + 2, py + 2, Ui.alpha(activeColor, 0x70));
					g.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);
				}
			}
		} else if (open) {
			float pulse = 0.5f + 0.5f * Mth.sin(now / 200f);
			if (ClientConfig.reduceMotion) {
				pulse = 0.7f;
			}
			int color = Ui.alpha(Ui.lerpColor(activeColor, canColor(), 0.5f), 0x70 + Math.round(pulse * 0x8F));
			linkPath(g, x0, y0, x1, y1, mid, 1, color, 4, ClientConfig.reduceMotion ? 0 : (int) (now / 90L));
		} else {
			linkPath(g, x0, y0, x1, y1, mid, 1, 0xFF3A2C36, 3, 0);
		}
	}

	/** Caminho reto ou em Z (desce, cruza, desce) com meia-espessura {@code half}; tracejado se {@code dash > 0}. */
	private static void linkPath(GuiGraphics g, int x0, int y0, int x1, int y1, int mid, int half, int color, int dash, int phase) {
		if (x0 == x1) {
			linkSeg(g, x0, y0, y1, true, half, color, dash, phase);
			return;
		}
		linkSeg(g, x0, y0, mid, true, half, color, dash, phase);
		int run = Math.abs(mid - y0);
		linkSeg(g, mid, x0, x1, false, half, color, dash, phase - run);
		linkSeg(g, x1, mid, y1, true, half, color, dash, phase - run - Math.abs(x1 - x0));
	}

	/**
	 * Trecho reto: vertical (fixo = x, de a até b em y) ou horizontal (fixo = y, de a até b em x). O
	 * tracejado começa no início do trecho e anda com {@code phase}, para o fluxo seguir pai → filho.
	 */
	private static void linkSeg(GuiGraphics g, int fixed, int a, int b, boolean vertical, int half, int color, int dash, int phase) {
		int dir = b >= a ? 1 : -1;
		int len = Math.abs(b - a);
		if (dash <= 0) {
			int lo = Math.min(a, b) - (vertical ? 0 : half);
			int hi = Math.max(a, b) + (vertical ? 0 : half);
			if (vertical) {
				g.fill(fixed - half, lo, fixed + half, hi, color);
			} else {
				g.fill(lo, fixed - half, hi, fixed + half, color);
			}
			return;
		}
		int period = dash * 2;
		int off = Math.floorMod(phase, period);
		for (int t = off - period; t < len; t += period) {
			int t0 = Math.max(0, t);
			int t1 = Math.min(len, t + dash);
			if (t1 <= t0) {
				continue;
			}
			int p0 = a + dir * t0;
			int p1 = a + dir * t1;
			if (vertical) {
				g.fill(fixed - half, Math.min(p0, p1), fixed + half, Math.max(p0, p1), color);
			} else {
				g.fill(Math.min(p0, p1), fixed - half, Math.max(p0, p1), fixed + half, color);
			}
		}
	}

	private List<Component> techTreeNodeTip(SorcererData m, int node) {
		List<Component> tip = techTreeTips[node];
		if (tip == null) {
			tip = new ArrayList<>(6);
			int innate = m.innate;
			if (node < TechniqueTree.ACTIVES) {
				int tech = Techniques.innateTech(innate, node);
				tip.add(name(tech).copy().withColor(Ui.GOLD));
				tip.add(Component.translatable("screen.sorcerers.path.node_active", TT_NODE_CODES[node])
						.withColor(TechMarkers.color(tech)));
				tip.add(costText(tech));
				tip.add(damageText(tech));
				String effectKey = "technique.sorcerers." + Techniques.KEYS[tech] + ".effect";
				if (TechniqueDamage.average(m, tech, attackDamage()) > 0f && I18n.exists(effectKey)) {
					tip.add(Component.translatable("screen.sorcerers.path.tip_effect", Component.translatable(effectKey))
							.withColor(0xFFB8E0A0));
				}
				tip.add(Component.translatable("technique.sorcerers." + Techniques.KEYS[tech] + ".desc").withColor(Ui.TEXT_DIM));
				tip.add(Component.translatable("resource.sorcerers." + innate + ".line").withColor(Ui.GOLD));
			} else if (node == TechniqueTree.PASSIVE_BASE) {
				String key = "passive.sorcerers." + Origins.innateKey(innate);
				tip.add(Component.translatable(key).withColor(Ui.GOLD));
				tip.add(Component.translatable("screen.sorcerers.path.node_passive", TT_NODE_CODES[node]).withColor(Ui.TEXT_DIM));
				tip.add(Component.translatable(key + ".desc").withColor(Ui.TEXT_DIM));
				tip.add(Component.translatable("resource.sorcerers." + innate + ".line").withColor(Ui.GOLD));
			} else {
				int idx = node - TechniqueTree.PASSIVE_BASE + 1; // 2 or 3
				String key = "technique_tree.sorcerers.passive_" + idx;
				tip.add(Component.translatable(key).withColor(Ui.GOLD));
				tip.add(Component.translatable("screen.sorcerers.path.node_passive", TT_NODE_CODES[node]).withColor(Ui.TEXT_DIM));
				tip.add(Component.translatable(key + ".desc").withColor(Ui.TEXT_DIM));
			}
			if (node > 0) {
				tip.add(Component.translatable("screen.sorcerers.path.tech_cost_pt", TechniqueTree.NODE_COST[node]).withColor(0xFF8FC8FF));
			}
			int[] kids = TT_CHILDREN[node];
			if (kids.length > 0) {
				net.minecraft.network.chat.MutableComponent next = Component.empty();
				for (int k = 0; k < kids.length; k++) {
					if (k > 0) {
						next.append(", ");
					}
					next.append(treeNodeName(innate, kids[k]));
				}
				tip.add(Component.translatable("screen.sorcerers.path.tip_unlocks", next).withColor(0xFFB0A8C0));
			}
			if (TechniqueTree.hasNode(m, node)) {
				tip.add(Component.translatable("screen.sorcerers.path.tech_unlocked").withColor(Ui.GOLD));
			} else if (!TechniqueTree.parentSatisfied(m.techniqueTreeMask, node)) {
				tip.add(Component.translatable("screen.sorcerers.path.tech_req_parent").withColor(Ui.RED));
			} else if (!TechniqueTree.meetsGrade(m, node)) {
				tip.add(Component.translatable("screen.sorcerers.path.tech_req_grade2").withColor(Ui.RED));
			} else if (TechniqueTree.availablePoints(m) < TechniqueTree.NODE_COST[node]) {
				tip.add(Component.translatable("screen.sorcerers.path.tech_no_points").withColor(Ui.RED));
			} else {
				tip.add(Component.translatable("screen.sorcerers.path.tech_click_unlock").withColor(Ui.GREEN));
			}
			techTreeTips[node] = tip;
		}
		return tip;
	}

	private static Component treeNodeName(int innate, int node) {
		return node < TechniqueTree.ACTIVES ? name(Techniques.innateTech(innate, node))
				: node == TechniqueTree.PASSIVE_BASE ? passiveName(innate)
						: Component.translatable("technique_tree.sorcerers.passive_" + (node - TechniqueTree.PASSIVE_BASE + 1));
	}

	private static Component passiveName(int innate) {
		return Component.translatable("passive.sorcerers." + Origins.innateKey(innate));
	}

	/** Linha do passivo: sempre ativo, sem nível (o rótulo "Passivo" fica no lugar do numeral). */
	private void drawPassiveRow(GuiGraphics g, int x, int y, boolean hover) {
		int innate = ClientSorcererState.innate;
		int accent = TechMarkers.familyColor(innate);
		boolean sel = selectedTech == PASSIVE;
		if (sel || hover) {
			Ui.cutRect(g, x, y, LIST_W, ROW_H - 1, 4, sel ? Ui.alpha(accent, 0x50) : 0x30FFFFFF);
		}
		if (sel) {
			g.fill(x, y + 2, x + 2, y + ROW_H - 3, accent);
		}
		TechIcons.drawPassive(g, innate, x + 4, y, 16);
		g.drawString(font, passiveName(innate), x + 24, y + 4, Ui.TEXT, false);
		Component tag = Component.translatable("screen.sorcerers.path.passive");
		float tw = font.width(tag) * 0.7f;
		Ui.scaledText(g, font, tag, x + LIST_W - 4 - tw, y + 5, 0.7f, accent, false);
	}

	private void drawSlot(GuiGraphics g, int s, int mx, int my) {
		int rx = 10 + s * (SLOT_W + SLOT_GAP);
		int x = left + rx;
		int y = top + STRIP_Y;
		int tech = ClientSorcererState.slotAt(s);
		boolean hover = inside(mx, my, rx, STRIP_Y, SLOT_W, STRIP_H);
		boolean target = selectedTech >= 0 && slottable(selectedTech) && ClientSorcererState.knows(selectedTech);
		int border = hover ? (target ? Ui.GOLD : Ui.CURSED_BLUE) : Ui.BORDER_LIGHT;
		Ui.cutFrame(g, x, y, SLOT_W, STRIP_H, 6, 0xFF15111A, border);
		// Selo com a tecla.
		Ui.ofuda(g, x + 4, y + 3, 12, STRIP_H - 6, Ui.SEAL_RED, false);
		Component key = SorcererKeys.SLOTS[s].getTranslatedKeyMessage();
		Ui.scaledText(g, font, key, x + 10 - font.width(key) * 0.35f, y + 13, 0.7f, 0xFF1A1014, false);
		if (Techniques.valid(tech)) {
			TechIcons.draw(g, tech, x + 20, y + 5, 16);
			Component n = Component.translatable("technique.sorcerers." + Techniques.KEYS[tech] + ".short");
			g.drawString(font, n, x + 40, y + 9, Ui.TEXT, false);
			if (hover && !target) {
				tooltip = techTip(tech);
			}
		} else {
			g.drawString(font, "—", x + 40, y + 9, 0xFF5A5262, false);
		}
		if (hover && target && Techniques.valid(tech) && tech != selectedTech) {
			tooltip = compareTip(selectedTech, tech);
		}
		if (hover && target) {
			// Mostra o que vai entrar no slot.
			float pulse = 0.5f + 0.5f * Mth.sin(Util.getMillis() / 160f);
			Ui.border(g, x + 19, y + 4, 18, 18, Ui.alpha(Ui.GOLD, 0x60 + Math.round(pulse * 0x9F)));
		}
	}

	private int compareNew = -1;
	private int compareOld = -1;
	private List<Component> compareTipCache;

	/** Comparação lado a lado ao trocar a técnica de um slot (em cache por par). */
	private List<Component> compareTip(int newTech, int oldTech) {
		if (compareTipCache == null || compareNew != newTech || compareOld != oldTech) {
			compareNew = newTech;
			compareOld = oldTech;
			List<Component> tip = new ArrayList<>(7);
			tip.add(Component.translatable("screen.sorcerers.path.compare", name(oldTech), name(newTech)).withColor(Ui.GOLD));
			tip.add(Component.translatable("screen.sorcerers.path.compare_now").withColor(Ui.TEXT_DIM));
			tip.add(costText(oldTech));
			tip.add(damageText(oldTech));
			tip.add(Component.translatable("screen.sorcerers.path.compare_new").withColor(Ui.GREEN));
			tip.add(costText(newTech));
			tip.add(damageText(newTech));
			compareTipCache = tip;
		}
		return compareTipCache;
	}

	/** Cor de "liberável": verde, ou laranja (Okabe-Ito) no modo daltônico. */
	private static int canColor() {
		return ClientConfig.colorblind ? 0xFFE69F00 : Ui.GREEN;
	}

	private void drawTree(GuiGraphics g, int mx, int my) {
		SorcererData m = ClientSorcererState.mirror();
		int cls = m.sorcererClass;
		int classColor = CLASS_COLORS[cls];

		// ----- Painel de pontos -----
		int px = left + 18;
		int py = top + LIST_Y + 8;
		g.drawString(font, Component.translatable("class.sorcerers." + Origins.CLASS_KEYS[cls]), px, py, classColor, false);
		py += 14;
		int avail = ClassTree.availablePoints(m);
		Ui.scaledText(g, font, Integer.toString(avail), px, py, 2f, avail > 0 ? Ui.GOLD : Ui.TEXT_DIM, true);
		g.drawString(font, Component.translatable("screen.sorcerers.tree.points"), px + 8 + font.width(Integer.toString(avail)) * 2, py + 4, Ui.TEXT, false);
		py += 22;
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.tree.earned", ClassTree.earnedPoints(m), ClassTree.spentPoints(m)),
				px, py, 0.75f, Ui.TEXT_DIM, false);
		py += 9;
		int next = m.classLevel + (ClassTree.earnedPoints(m) + 1) * ClassTree.LEVELS_PER_POINT;
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.tree.next", next), px, py, 0.75f, Ui.TEXT_DIM, false);
		py += 16;
		for (int b = 1; b <= 2; b++) {
			int color = b == 1 ? 0xFFE5484D : 0xFF4AA8F0;
			g.fill(px, py + 1, px + 3, py + 8, color);
			Ui.scaledText(g, font, Component.translatable(b == 1 ? "screen.sorcerers.tree.branch_a" : "screen.sorcerers.tree.branch_b"),
					px + 6, py, 0.75f, color, false);
			py += 9;
			Ui.scaledText(g, font, Component.translatable("spec.sorcerers." + Origins.specKey(cls, b)), px + 6, py, 0.75f, Ui.TEXT, false);
			py += 13;
		}
		py += 4;
		for (FormattedCharSequence line : font.split(Component.translatable("screen.sorcerers.tree.hint"), Math.round((TREE_X - 34) / 0.75f))) {
			if (py > top + H - 40) {
				break;
			}
			Ui.scaledText(g, font, line, px, py, 0.75f, Ui.TEXT_DIM);
			py += 8;
		}

		// ----- Ligações (pincel) -----
		for (int n = 1; n < ClassTree.NODES; n++) {
			int parent = ClassTree.parent(n);
			boolean lit = ClassTree.unlocked(m.treeRanks, n) || m.treeRanks[n] > 0;
			int color = lit ? (ClassTree.branch(n) == 2 ? 0xFF4AA8F0 : ClassTree.branch(n) == 1 ? 0xFFE5484D : Ui.GOLD) : 0xFF3A2C36;
			int x0 = left + NODE_X[parent] + NODE_W / 2;
			int y0 = top + nodeY(parent) + NODE_H;
			int x1 = left + NODE_X[n] + NODE_W / 2;
			int y1 = top + nodeY(n);
			if (x0 == x1) {
				g.fill(x0 - 1, y0, x0 + 2, y1, color);
			} else {
				int mid = (y0 + y1) / 2;
				g.fill(x0 - 1, y0, x0 + 2, mid, color);
				Ui.brush(g, Math.min(x0, x1) - 1, mid - 1, Math.abs(x1 - x0) + 3, 3, color, n * 13);
				g.fill(x1 - 1, mid, x1 + 2, y1, color);
			}
		}

		// ----- Nós (talismãs) -----
		long now = Util.getMillis();
		float pulse = 0.5f + 0.5f * Mth.sin(now / 180f);
		for (int n = 0; n < ClassTree.NODES; n++) {
			int x = left + NODE_X[n];
			int y = top + nodeY(n);
			int rank = m.treeRanks[n];
			int max = ClassTree.MAX_RANKS[n];
			boolean open = ClassTree.unlocked(m.treeRanks, n);
			boolean can = ClassTree.canSpend(m, n);
			int seal = ClassTree.branch(n) == 2 ? 0xFF4AA8F0 : ClassTree.branch(n) == 1 ? 0xFFE5484D : Ui.GOLD;
			if (rank > 0) {
				Ui.border(g, x - 2, y - 2, NODE_W + 4, NODE_H + 4, Ui.alpha(Ui.GOLD, 0xC0));
			} else if (can) {
				Ui.border(g, x - 2, y - 2, NODE_W + 4, NODE_H + 4, Ui.alpha(Ui.GREEN, 0x50 + Math.round(pulse * 0xAF)));
			}
			Ui.ofuda(g, x, y, NODE_W, NODE_H, seal, !open && rank == 0);
			if (ClassTree.isApex(n)) {
				Ui.diamond(g, x + NODE_W / 2, y + NODE_H - 7, 3, rank > 0 ? Ui.GOLD : 0xFF6E6656);
			}
			String r = rank + "/" + max;
			Ui.scaledText(g, font, r, x + (NODE_W - font.width(r) * 0.7f) / 2f, y + NODE_H + 2, 0.7f, rank >= max ? Ui.GOLD : Ui.TEXT, true);
			// Rótulo curto ao lado: efeito por ranque.
			int effect = ClassTree.effect(cls, n);
			Ui.scaledText(g, font, Component.translatable("tree.sorcerers.effect." + effect), x + NODE_W + 5, y + 6, 0.65f,
					open || rank > 0 ? Ui.TEXT : 0xFF6A6072, false);
			Ui.scaledText(g, font, nodeValue(effect, ClassTree.value(cls, n)) + (max > 1 ? " ×" + max : ""), x + NODE_W + 5, y + 15, 0.65f,
					open || rank > 0 ? 0xFFB8E0A0 : 0xFF5A5262, false);
			if (inside(mx, my, NODE_X[n], nodeY(n), NODE_W, NODE_H)) {
				tooltip = nodeTip(n);
			}
		}
	}
}
