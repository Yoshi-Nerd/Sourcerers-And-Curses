package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.MentorQuests;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.ActionPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Sub-aba "Secundárias" dentro de Missões (N), separada por abas de personagem (igual aos capítulos
 * do Diário):
 * - Visão geral (openNpc == -1): grade dos 11 personagens canônicos; passar o mouse mostra prévia
 *   das missões daquele NPC, clicar abre a aba dele.
 * - Aba do personagem (openNpc >= 0): botão Voltar, lista das missões que o NPC oferece, barra de
 *   progresso, localização exata, recompensas e botão "Rastrear no HUD".
 * Zero alocações por quadro.
 */
public final class SideQuestsScreen extends SorcererTabs {
	private static final int PAD = 10;
	private static final int GRID_COL_W = 109;
	private static final int GRID_GAP = 6;
	private static final int GRID_W = GRID_COL_W * 2 + GRID_GAP; // 224
	private static final int NPC_LIST_W = 166;
	private static final int BLUE_AVAIL = 0xFF4CC9FF;
	private static final int READY_COLOR = 0xFF5CE1E6;
	private static final int ACTIVE_COLOR = 0xFFFFC85A;
	private static final int DONE_COLOR = 0xFF7BD88F;
	private static final int LOCKED_COLOR = 0xFF6F6878;

	/** -1 = lista de personagens; 0..10 = aba aberta do NPC (Quests.NPC_*). */
	private static int openNpc = -1;
	/** Sub-aba da visão geral: false = Escola Jujutsu, true = Renegados (Karma baixo). */
	private static boolean renegadeTab;
	private static final int RENEGADE_COLOR = 0xFFB04CFF;

	private final FlatButton[] npcButtons = new FlatButton[Quests.NPC_KEYS.length];
	private final FlatButton[] questButtons = new FlatButton[MentorQuests.COUNT];
	private final int[] visibleQuestIds = new int[MentorQuests.COUNT];
	private int visibleQuestCount;
	private FlatButton trackBtn;

	private int previewNpc = Quests.NPC_MENTOR;
	private int selected = MentorQuests.GOJO;
	private int builtVersion = -1;
	private int builtOpenNpc = -2;
	private int builtPreviewNpc = -2;
	private int builtSelected = -2;

	// Textos em cache (visão geral de personagens)
	private Component listHeader = Component.empty();
	private Component npcHeaderName = Component.empty();
	private Component npcHeaderTitle = Component.empty();
	private Component npcCountLine = Component.empty();
	private Component npcLocLine = Component.empty();
	private final List<Component> previewQuestLines = new ArrayList<>();
	private final List<Integer> previewQuestColors = new ArrayList<>();
	private final Component clickHint = Component.translatable("screen.sorcerers.side.click_npc");

	// Textos em cache (dentro da aba de um personagem)
	private Component npcBanner = Component.empty();
	private Component titleText = Component.empty();
	private Component categoryText = Component.empty();
	private int categoryColor = BLUE_AVAIL;
	private Component statusText = Component.empty();
	private Component recText = Component.empty();
	private int recLevel = 1;
	private int statusWidth;
	private int statusColor = LOCKED_COLOR;
	private Component progressText = Component.empty();
	private float progressRatio;
	private boolean showProgressBar;
	private Component locationLine = Component.empty();
	private final List<FormattedCharSequence> bodyLines = new ArrayList<>();
	private final List<FormattedCharSequence> reqLines = new ArrayList<>();
	private Component rewardLine = Component.empty();
	private Component unlockLine = Component.empty();

	public SideQuestsScreen(boolean animate) {
		super(Component.translatable("screen.sorcerers.side.title"), TAB_QUESTS, animate);
		SorcererData d = ClientSorcererState.mirror();
		int tracked = MentorQuests.resolvedTracked(d);
		if (tracked != MentorQuests.NONE) {
			this.previewNpc = MentorQuests.NPC_ROLES[tracked];
			this.selected = tracked;
			renegadeTab = MentorQuests.isRenegade(tracked);
		}
	}

	private static int overviewCount() {
		return renegadeTab ? Quests.RENEGADE_NPCS.length : Quests.SIDE_QUEST_NPCS;
	}

	private static int overviewRole(int i) {
		return renegadeTab ? Quests.RENEGADE_NPCS[i] : i;
	}

	private static boolean inOverview(int role) {
		return renegadeTab ? Quests.isRenegade(role) : role >= 0 && role < Quests.SIDE_QUEST_NPCS;
	}

	@Override
	protected void initContent() {
		addQuestSubTabs(2);
		for (int i = 0; i < npcButtons.length; i++) {
			npcButtons[i] = null;
		}
		for (int i = 0; i < questButtons.length; i++) {
			questButtons[i] = null;
		}
		visibleQuestCount = 0;
		trackBtn = null;

		if (openNpc < 0) {
			if (!inOverview(previewNpc)) {
				previewNpc = overviewRole(0);
			}
			// Sub-abas: Escola Jujutsu × Renegados (só oferecem trabalho com Karma <= 40).
			int tabY = top + H - 30;
			addRenderableWidget(new FlatButton(left + PAD, tabY, GRID_COL_W, 18,
					Component.translatable("screen.sorcerers.side.tab_school"), renegadeTab ? LOCKED_COLOR : BLUE_AVAIL, () -> {
						renegadeTab = false;
						rebuildWidgets();
					})).setSelected(!renegadeTab);
			addRenderableWidget(new FlatButton(left + PAD + GRID_COL_W + GRID_GAP, tabY, GRID_COL_W, 18,
					Component.translatable("screen.sorcerers.side.tab_renegade"), renegadeTab ? RENEGADE_COLOR : LOCKED_COLOR, () -> {
						renegadeTab = true;
						rebuildWidgets();
					})).setSelected(renegadeTab);
			int startY = top + HEADER_H + 22;
			for (int i = 0, n = overviewCount(); i < n; i++) {
				final int role = overviewRole(i);
				int r = role;
				int col = i & 1;
				int row = i >> 1;
				int bx = left + PAD + col * (GRID_COL_W + GRID_GAP);
				int by = startY + row * 28;
				npcButtons[r] = addRenderableWidget(new FlatButton(bx, by, GRID_COL_W, 24,
						Component.empty(), LOCKED_COLOR, () -> {
							previewNpc = role;
							openNpc = role;
							selected = firstQuestForNpc(role);
							rebuildWidgets();
						}));
			}
		} else {
			addRenderableWidget(new FlatButton(left + PAD, top + HEADER_H + 7, 74, 16,
					Component.translatable("screen.sorcerers.journal.back"), Ui.CURSED_VIOLET, () -> {
						openNpc = -1;
						rebuildWidgets();
					}));
			int y = top + HEADER_H + 30;
			boolean selectedInNpc = false;
			for (int id = 0; id < MentorQuests.COUNT; id++) {
				if (MentorQuests.NPC_ROLES[id] != openNpc) {
					continue;
				}
				final int qid = id;
				int row = visibleQuestCount;
				visibleQuestIds[visibleQuestCount++] = id;
				if (id == selected) {
					selectedInNpc = true;
				}
				questButtons[id] = addRenderableWidget(new FlatButton(left + PAD, y + row * 25, NPC_LIST_W, 21,
						Component.empty(), LOCKED_COLOR, () -> selected = qid));
			}
			if (!selectedInNpc && visibleQuestCount > 0) {
				selected = visibleQuestIds[0];
			}
			int dx = detailX();
			trackBtn = addRenderableWidget(new FlatButton(dx, top + H - 56, 140, 18,
					Component.empty(), BLUE_AVAIL, this::onToggleTrack));
		}

		builtVersion = -1;
		builtOpenNpc = -2;
		builtPreviewNpc = -2;
		builtSelected = -2;
	}

	private int firstQuestForNpc(int role) {
		int best = MentorQuests.activeOrNextForNpc(ClientSorcererState.mirror(), role);
		return best != MentorQuests.NONE ? best : 0;
	}

	private int detailX() {
		return openNpc < 0 ? (left + PAD + GRID_W + 14) : (left + PAD + NPC_LIST_W + 14);
	}

	private void onToggleTrack() {
		if (!ClientPlayNetworking.canSend(ActionPayload.TYPE) || !MentorQuests.valid(selected)) {
			return;
		}
		SorcererData d = ClientSorcererState.mirror();
		int resolved = MentorQuests.resolvedTracked(d);
		int next = (d.trackedSideQuest == selected || resolved == selected) ? MentorQuests.NONE : selected;
		ClientPlayNetworking.send(new ActionPayload(ActionPayload.TRACK_SIDE_QUEST, (byte) next, 0));
	}

	private static int statusColorFor(int status) {
		return switch (status) {
			case MentorQuests.TALK_COMPLETED -> READY_COLOR;
			case MentorQuests.TALK_STARTED -> BLUE_AVAIL;
			case MentorQuests.TALK_PROGRESS -> ACTIVE_COLOR;
			case MentorQuests.TALK_ALREADY -> DONE_COLOR;
			default -> LOCKED_COLOR;
		};
	}

	private static String prefixFor(int status) {
		return switch (status) {
			case MentorQuests.TALK_COMPLETED -> "! ";
			case MentorQuests.TALK_STARTED -> "! ";
			case MentorQuests.TALK_PROGRESS -> "▶ ";
			case MentorQuests.TALK_ALREADY -> "✔ ";
			default -> "• ";
		};
	}

	private static int npcBestStatus(SorcererData d, int role) {
		boolean anyAvailable = false;
		boolean anyActive = false;
		boolean anyLocked = false;
		boolean anyDone = false;
		for (int id = 0; id < MentorQuests.COUNT; id++) {
			if (MentorQuests.NPC_ROLES[id] != role) {
				continue;
			}
			int st = MentorQuests.peekStatus(d, id);
			if (st == MentorQuests.TALK_COMPLETED) return MentorQuests.TALK_COMPLETED;
			if (st == MentorQuests.TALK_STARTED) anyAvailable = true;
			else if (st == MentorQuests.TALK_PROGRESS) anyActive = true;
			else if (st == MentorQuests.TALK_ALREADY) anyDone = true;
			else anyLocked = true;
		}
		if (anyAvailable) return MentorQuests.TALK_STARTED;
		if (anyActive) return MentorQuests.TALK_PROGRESS;
		if (anyDone && !anyLocked) return MentorQuests.TALK_ALREADY;
		return MentorQuests.TALK_LOCKED;
	}

	private static Component npcLocationText(int role) {
		if (Quests.isRenegade(role)) {
			if (ClientSorcererState.cityLocated) {
				return Component.translatable("screen.sorcerers.side.loc_city_at",
						ClientSorcererState.cityX + SiteLayout.cityNpcOffsetX(role),
						ClientSorcererState.cityY + SiteLayout.cityNpcOffsetY(role),
						ClientSorcererState.cityZ + SiteLayout.cityNpcOffsetZ(role));
			}
			return Component.translatable("screen.sorcerers.side.loc_city");
		}
		if (ClientSorcererState.instBuilt) {
			int nx = ClientSorcererState.instX + SiteLayout.npcOffsetX(role);
			int ny = ClientSorcererState.instY + SiteLayout.npcOffsetY(role);
			int nz = ClientSorcererState.instZ + SiteLayout.npcOffsetZ(role);
			return Component.translatable("screen.sorcerers.side.loc_school_at", nx, ny, nz);
		}
		return Component.translatable("screen.sorcerers.side.loc_school");
	}

	private static Component questLocationText(int id, int st) {
		int role = MentorQuests.NPC_ROLES[id];
		if (st == MentorQuests.TALK_STARTED || st == MentorQuests.TALK_COMPLETED || st == MentorQuests.TALK_LOCKED) {
			return npcLocationText(role);
		}
		byte loc = MentorQuests.locationKind(id);
		if (loc == MentorQuests.LOC_DUMMY) {
			if (ClientSorcererState.instBuilt) {
				return Component.translatable("screen.sorcerers.side.loc_dummy_at",
						ClientSorcererState.instX - 15, ClientSorcererState.instY + 1, ClientSorcererState.instZ + 14);
			}
			return Component.translatable("screen.sorcerers.side.loc_dummy");
		}
		if (loc == MentorQuests.LOC_HIGH_GRADE) {
			if (ClientSorcererState.cityLocated) {
				return Component.translatable("screen.sorcerers.side.loc_city_at",
						ClientSorcererState.cityX, ClientSorcererState.cityY + 1, ClientSorcererState.cityZ);
			}
			return Component.translatable("screen.sorcerers.side.loc_city");
		}
		if (ClientSorcererState.cityLocated) {
			return Component.translatable("screen.sorcerers.side.loc_combat_city",
					ClientSorcererState.cityX, ClientSorcererState.cityY + 1, ClientSorcererState.cityZ);
		}
		return Component.translatable("screen.sorcerers.side.loc_combat");
	}

	private void rebuild() {
		builtVersion = ClientSorcererState.sheetVersion;
		builtOpenNpc = openNpc;
		builtPreviewNpc = previewNpc;
		builtSelected = selected;
		SorcererData d = ClientSorcererState.mirror();

		int totalDone = 0;
		for (int i = 0; i < MentorQuests.COUNT; i++) {
			if (MentorQuests.isDone(d, i)) {
				totalDone++;
			}
		}
		listHeader = Component.translatable("screen.sorcerers.side.chars_header", totalDone, MentorQuests.COUNT);

		if (openNpc < 0) {
			for (int i = 0, n = overviewCount(); i < n; i++) {
				int r = overviewRole(i);
				FlatButton b = npcButtons[r];
				if (b == null) continue;
				int st = npcBestStatus(d, r);
				String roleKey = Quests.NPC_KEYS[r];
				int npcDone = MentorQuests.doneCountForNpc(d, r);
				int npcTotal = MentorQuests.countForNpc(r);
				b.setMessage(Component.literal(prefixFor(st))
						.append(Component.translatable("npc.sorcerers." + roleKey + ".short"))
						.append(Component.literal(" (" + npcDone + "/" + npcTotal + ")")));
				b.setAccent(statusColorFor(st));
				b.setSelected(r == previewNpc);
			}

			int r = inOverview(previewNpc) ? previewNpc : overviewRole(0);
			String roleKey = Quests.NPC_KEYS[r];
			npcHeaderName = Component.translatable("entity.sorcerers.npc_" + roleKey);
			npcHeaderTitle = Component.translatable("npc.sorcerers." + roleKey + ".title");
			npcCountLine = Component.translatable("screen.sorcerers.side.npc_progress",
					MentorQuests.doneCountForNpc(d, r), MentorQuests.countForNpc(r));
			npcLocLine = npcLocationText(r);

			previewQuestLines.clear();
			previewQuestColors.clear();
			for (int id = 0; id < MentorQuests.COUNT; id++) {
				if (MentorQuests.NPC_ROLES[id] != r) continue;
				int st = MentorQuests.peekStatus(d, id);
				int goal = MentorQuests.GOALS[id];
				int prog = st == MentorQuests.TALK_ALREADY ? goal : Math.min(goal, d.mentorProgress[id]);
				Component line = Component.literal(prefixFor(st))
						.append(Component.translatable("mentor.sorcerers." + MentorQuests.KEYS[id] + ".header"));
				if (st == MentorQuests.TALK_PROGRESS) {
					line = line.copy().append(Component.literal(" (" + prog + "/" + goal + ")"));
				}
				previewQuestLines.add(line);
				previewQuestColors.add(statusColorFor(st));
			}
			return;
		}

		// Dentro da aba de um NPC específico
		String openRoleKey = Quests.NPC_KEYS[openNpc];
		npcBanner = Component.translatable("entity.sorcerers.npc_" + openRoleKey)
				.append(Component.literal(" — "))
				.append(Component.translatable("npc.sorcerers." + openRoleKey + ".title"));
		npcLocLine = npcLocationText(openNpc);

		for (int i = 0; i < visibleQuestCount; i++) {
			int id = visibleQuestIds[i];
			FlatButton b = questButtons[id];
			if (b == null) continue;
			int st = MentorQuests.peekStatus(d, id);
			b.setMessage(Component.literal(prefixFor(st))
					.append(Component.translatable("mentor.sorcerers." + MentorQuests.KEYS[id] + ".header")));
			b.setAccent(statusColorFor(st));
			b.setSelected(id == selected);
		}

		int id = MentorQuests.valid(selected) ? selected : visibleQuestIds[0];
		String key = MentorQuests.KEYS[id];
		int st = MentorQuests.peekStatus(d, id);
		int goal = MentorQuests.GOALS[id];
		int prog = st == MentorQuests.TALK_ALREADY ? goal : Math.min(goal, d.mentorProgress[id]);
		int remaining = Math.max(0, goal - prog);
		int textW = left + W - PAD - detailX();

		titleText = Component.translatable("mentor.sorcerers." + key + ".header");
		boolean isMaster = MentorQuests.isMasterTraining(id);
		boolean isRenegade = MentorQuests.isRenegade(id);
		boolean isElite = MentorQuests.isEliteContract(id);
		categoryText = Component.translatable(isElite ? "screen.sorcerers.side.cat_elite"
				: isRenegade ? "screen.sorcerers.side.cat_renegade"
				: isMaster ? "screen.sorcerers.side.cat_master" : "screen.sorcerers.side.cat_ally");
		categoryColor = isElite ? 0xFFFFD873 : isRenegade ? RENEGADE_COLOR : isMaster ? 0xFFE6A8FF : BLUE_AVAIL;

		statusColor = statusColorFor(st);
		statusText = Component.translatable(switch (st) {
			case MentorQuests.TALK_COMPLETED -> "screen.sorcerers.side.status_ready";
			case MentorQuests.TALK_STARTED -> "screen.sorcerers.side.status_available";
			case MentorQuests.TALK_PROGRESS -> "screen.sorcerers.side.status_active";
			case MentorQuests.TALK_ALREADY -> "screen.sorcerers.side.status_done";
			default -> "screen.sorcerers.side.status_locked";
		});
		recLevel = RecLevelLabel.side(id);
		recText = RecLevelLabel.text(recLevel);
		statusWidth = font.width(statusText);

		showProgressBar = (st == MentorQuests.TALK_PROGRESS || st == MentorQuests.TALK_COMPLETED || st == MentorQuests.TALK_ALREADY);
		progressRatio = goal > 0 ? Math.min(1f, prog / (float) goal) : 1f;
		progressText = remaining > 0
				? Component.translatable("screen.sorcerers.side.progress_rem", prog, goal, remaining)
				: Component.translatable("screen.sorcerers.side.progress", prog, goal);

		locationLine = questLocationText(id, st);

		bodyLines.clear();
		bodyLines.addAll(font.split(Component.translatable("mentor.sorcerers." + key + ".obj", goal), textW));

		reqLines.clear();
		if (st == MentorQuests.TALK_LOCKED) {
			reqLines.addAll(font.split(Component.translatable("mentor.sorcerers." + key + ".locked"), textW));
		} else if (st == MentorQuests.TALK_STARTED) {
			reqLines.addAll(font.split(Component.translatable("screen.sorcerers.side.hint_talk",
					Component.translatable("entity.sorcerers.npc_" + openRoleKey)), textW));
		} else if (st == MentorQuests.TALK_COMPLETED) {
			reqLines.addAll(font.split(Component.translatable("screen.sorcerers.side.hint_return",
					Component.translatable("entity.sorcerers.npc_" + openRoleKey)), textW));
		}

		if (trackBtn != null) {
			boolean canTrack = (st == MentorQuests.TALK_PROGRESS || st == MentorQuests.TALK_COMPLETED || st == MentorQuests.TALK_STARTED);
			trackBtn.visible = canTrack;
			trackBtn.active = canTrack;
			if (canTrack) {
				boolean isTracked = MentorQuests.resolvedTracked(d) == id;
				trackBtn.setMessage(Component.translatable(isTracked
						? "screen.sorcerers.side.tracking" : "screen.sorcerers.side.track"));
				trackBtn.setAccent(isTracked ? READY_COLOR : BLUE_AVAIL);
			}
		}

		rewardLine = Component.translatable("screen.sorcerers.side.reward_yen",
				MentorQuests.REWARD_XP[id], MentorQuests.REWARD_TP[id], MentorQuests.REWARD_YEN[id], MentorQuests.REWARD_FAME[id]);
		if (id == MentorQuests.SIMPLE) {
			unlockLine = Component.translatable("screen.sorcerers.side.unlock_simple");
		} else if (id == MentorQuests.RCT) {
			unlockLine = Component.translatable("screen.sorcerers.side.unlock_rct");
		} else if (id == MentorQuests.DOMAIN) {
			unlockLine = Component.translatable("screen.sorcerers.side.unlock_domain");
		} else if (isRenegade) {
			unlockLine = Component.translatable("screen.sorcerers.side.renegade_cost",
					-com.sorcerersandcurses.logic.Karma.VILLAIN_SIDE_QUEST, MentorQuests.RENEGADE_KARMA_MAX);
		} else {
			unlockLine = Component.empty();
		}
	}

	@Override
	protected void drawPanels(GuiGraphics g) {
		int x = detailX() - 7;
		int lineTop = openNpc < 0 ? top + HEADER_H + 8 : top + HEADER_H + 26;
		g.fill(x, lineTop, x + 1, top + H - 10, Ui.BORDER_LIGHT);
	}

	@Override
	protected void drawContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (openNpc < 0) {
			// Atualiza a prévia ao passar o mouse sobre qualquer botão de personagem.
			for (int r = 0; r < npcButtons.length; r++) {
				FlatButton b = npcButtons[r];
				if (b != null && mouseX >= b.getX() && mouseX < b.getX() + b.getWidth()
						&& mouseY >= b.getY() && mouseY < b.getY() + b.getHeight()) {
					if (previewNpc != r) {
						previewNpc = r;
					}
					break;
				}
			}
		}
		if (builtVersion != ClientSorcererState.sheetVersion || builtOpenNpc != openNpc
				|| builtPreviewNpc != previewNpc || builtSelected != selected) {
			rebuild();
		}

		int x = detailX();
		int maxW = left + W - PAD - x;

		if (openNpc < 0) {
			g.drawString(font, listHeader, left + PAD, top + HEADER_H + 8, BLUE_AVAIL);
			int y = top + HEADER_H + 10;
			g.drawString(font, npcHeaderName, x, y, ACTIVE_COLOR);
			y += 12;
			g.drawString(font, npcHeaderTitle, x, y, 0xFFC5BCD4);
			y += 12;
			g.drawString(font, npcCountLine, x, y, DONE_COLOR);
			y += 12;
			Ui.scaledText(g, font, npcLocLine, x, y, 0.85f, 0xFF7AD7F0, false);
			y += 14;
			g.fill(x, y - 3, x + maxW, y - 2, 0xFF342A44);
			for (int i = 0; i < previewQuestLines.size(); i++) {
				g.drawString(font, previewQuestLines.get(i), x, y, previewQuestColors.get(i));
				y += 13;
			}
			g.drawString(font, clickHint, x, top + H - 22, 0xFF9A93A8);
			return;
		}

		// Cabeçalho do personagem (igual ao cabeçalho do capítulo em QuestJournalScreen)
		g.drawString(font, npcBanner, left + PAD + 82, top + HEADER_H + 11, BLUE_AVAIL);
		// Localização do NPC abaixo da lista de missões à esquerda
		int leftInfoY = top + HEADER_H + 34 + visibleQuestCount * 25;
		Ui.scaledText(g, font, npcLocLine, left + PAD, leftInfoY, 0.80f, 0xFF7AD7F0, false);

		int y = top + HEADER_H + 28;
		g.drawString(font, categoryText, x, y, categoryColor);
		y += 11;
		g.drawString(font, titleText, x, y, Ui.TEXT);
		y += 12;
		g.drawString(font, statusText, x, y, statusColor);
		g.drawString(font, recText, x + statusWidth + 8, y, RecLevelLabel.color(recLevel));
		y += 13;
		Ui.scaledText(g, font, locationLine, x, y, 0.85f, 0xFF7AD7F0, false);
		y += 13;

		g.fill(x, y - 3, x + maxW, y - 2, 0xFF342A44);

		for (int i = 0; i < bodyLines.size(); i++) {
			g.drawString(font, bodyLines.get(i), x, y, 0xFFEAE3F2);
			y += 10;
		}
		y += 5;

		if (showProgressBar) {
			int barW = Math.min(200, maxW);
			g.fill(x, y, x + barW, y + 6, 0xFF1A1424);
			g.fill(x, y, x + Math.round(barW * progressRatio), y + 6, statusColor);
			g.renderOutline(x, y, barW, 6, 0xFF473A5C);
			y += 9;
			g.drawString(font, progressText, x, y, statusColor);
			y += 12;
		}

		for (int i = 0; i < reqLines.size(); i++) {
			g.drawString(font, reqLines.get(i), x, y, statusColor == LOCKED_COLOR ? 0xFFFF9B8A : 0xFFAADFFF);
			y += 10;
		}

		int footY = top + H - (unlockLine.getString().isEmpty() ? 22 : 34);
		g.fill(x, footY - 5, x + maxW, footY - 4, 0xFF342A44);
		g.drawString(font, rewardLine, x, footY, 0xFF9FE3FF);
		if (!unlockLine.getString().isEmpty()) {
			g.drawString(font, unlockLine, x, footY + 12, 0xFFFFD873);
		}
	}
}
