package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.MentorQuests;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.logic.SorcererData;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Objetivo atual das missões (História + Quadro + Secundária rastreada) no canto superior direito,
 * com progresso, quanto falta e seta + distância em blocos até a localização.
 * Textos e larguras em cache: zero alocação enquanto estado e distância não mudam.
 */
public final class QuestHud implements HudRenderCallback {
	private static final int MARGIN = 6;
	private static final int TITLE_COLOR = 0xFFFFC85A;
	private static final int SIDE_COLOR = 0xFF4CC9FF;
	private static final int SIDE_READY_COLOR = 0xFF5CE1E6;
	private static final int TEXT_COLOR = 0xFFF1ECE4;
	private static final int DIST_COLOR = 0xFF7AD7F0;
	private static final int BG = 0x90000000;

	/** Alterna entre HUD de missões completo e compacto (1 linha por missão ativa). */
	public static boolean compactMode = false;

	private int cachedVersion = -1;
	private Component title = Component.empty();
	private Component line = Component.empty();
	private int titleWidth;
	private Component recText = Component.empty();
	private int recLevel = 1;
	private int titleRowWidth;
	private int lineWidth;
	private int cachedStoryDist = -1;
	private int cachedStoryDir = -1;
	private int cachedStoryArrow = -1;
	private Component storyDistLine = Component.empty();
	private int storyDistWidth;

	private int cachedBoardVersion = -1;
	private Component boardTitle = Component.empty();
	private Component boardLine = Component.empty();
	private int boardTitleWidth;
	private int boardLineWidth;
	private int cachedBoardDist = -1;
	private int cachedBoardDir = -1;
	private int cachedBoardArrow = -1;
	private Component boardDistLine = Component.empty();
	private int boardDistWidth;

	private int cachedSideVersion = -1;
	private int cachedSideId = MentorQuests.NONE;
	private int cachedSideStatus = -1;
	private Component sideTitle = Component.empty();
	private Component sideLine = Component.empty();
	private int sideTitleWidth;
	private int sideLineWidth;
	private int sideTitleColor = SIDE_COLOR;
	private float sideRatio;
	private boolean sideShowBar;
	private int cachedSideDist = -1;
	private int cachedSideDir = -1;
	private int cachedSideArrow = -1;
	private int cachedSideTargetKind = -1;
	private Component sideDistLine = Component.empty();
	private int sideDistWidth;

	private static final String[] DIR_KEYS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
	private static final Component[] DIR_LABELS = new Component[8];
	static {
		for (int i = 0; i < 8; i++) {
			DIR_LABELS[i] = Component.translatable("hud.sorcerers.dir." + DIR_KEYS[i]);
		}
	}

	private final Component hint = Component.translatable("hud.sorcerers.quest_hint");
	private int hintWidth = -1;

	@Override
	public void onHudRender(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		boolean hasStory = ClientQuestState.quest != Quests.NONE;
		boolean hasBoard = ClientBoardState.ready && ClientBoardState.active != MissionBoard.NONE;
		SorcererData mirror = ClientSorcererState.mirror();
		int sideId = MentorQuests.resolvedTracked(mirror);
		boolean hasSide = sideId != MentorQuests.NONE;
		if (!hasStory && !hasBoard && !hasSide) {
			return;
		}
		Font font = mc.font;
		if (hasStory && cachedVersion != ClientQuestState.version) {
			rebuild(font);
		}
		if (hasBoard && cachedBoardVersion != ClientBoardState.version) {
			rebuildBoard(font);
		}
		if (hasSide && (cachedSideVersion != ClientSorcererState.sheetVersion || cachedSideId != sideId)) {
			rebuildSide(font, mirror, sideId);
		}
		if (hintWidth < 0) {
			hintWidth = font.width(hint);
		}

		double px = mc.player.getX();
		double pz = mc.player.getZ();
		float pyaw = mc.player.getYRot();
		int right = g.guiWidth() - MARGIN;
		int y = MARGIN;

		if (compactMode) {
			renderCompact(g, font, hasStory, hasBoard, hasSide, sideId, px, pz, pyaw, right, y);
			return;
		}

		if (hasStory) {
			boolean isLast = !hasBoard && !hasSide;
			boolean showDist = ClientQuestState.anchorSet;
			int tx = ClientQuestState.anchorX;
			int tz = ClientQuestState.anchorZ;
			if (!showDist && storyNpcTarget(px, pz)) {
				showDist = true;
				tx = npcTargetX;
				tz = npcTargetZ;
			}
			if (showDist) {
				double dx = tx + 0.5 - px;
				double dz = tz + 0.5 - pz;
				int dist = blocksTo(px, pz, tx, tz);
				int dir = SiteLayout.cardinalIndex(dx, dz);
				int arrow = SiteLayout.relativeArrowIndex(dx, dz, pyaw);
				if (dist != cachedStoryDist || dir != cachedStoryDir || arrow != cachedStoryArrow) {
					cachedStoryDist = dist;
					cachedStoryDir = dir;
					cachedStoryArrow = arrow;
					storyDistLine = Component.translatable("hud.sorcerers.distance_arrow", ARROWS[arrow], dist, DIR_LABELS[dir]);
					storyDistWidth = font.width(storyDistLine);
				}
			}
			int width = Math.max(titleRowWidth, lineWidth);
			if (showDist) {
				width = Math.max(width, storyDistWidth);
			}
			if (isLast) {
				width = Math.max(width, hintWidth);
			}
			int extra = (showDist ? 10 : 0) + (isLast ? 10 : 0);
			int bottom = y + 22 + extra;
			HudStyle.box(g, right - width - 4, y - 3, right + 3, bottom, BG, TITLE_COLOR);
			g.drawString(font, recText, right - titleRowWidth, y, RecLevelLabel.color(recLevel));
			g.drawString(font, title, right - titleWidth, y, TITLE_COLOR);
			g.drawString(font, line, right - lineWidth, y + 11, TEXT_COLOR);
			int ny = y + 22;
			if (showDist) {
				g.drawString(font, storyDistLine, right - storyDistWidth, ny, DIST_COLOR);
				ny += 10;
			}
			if (isLast) {
				g.drawString(font, hint, right - hintWidth, ny, 0xFF9A93A8);
			}
			y = bottom + 4;
		}

		if (hasBoard) {
			boolean isLast = !hasSide;
			boolean showDist = ClientBoardState.anchorSet;
			if (showDist) {
				double dx = ClientBoardState.anchorX + 0.5 - px;
				double dz = ClientBoardState.anchorZ + 0.5 - pz;
				int dist = blocksTo(px, pz, ClientBoardState.anchorX, ClientBoardState.anchorZ);
				int dir = SiteLayout.cardinalIndex(dx, dz);
				int arrow = SiteLayout.relativeArrowIndex(dx, dz, pyaw);
				if (dist != cachedBoardDist || dir != cachedBoardDir || arrow != cachedBoardArrow) {
					cachedBoardDist = dist;
					cachedBoardDir = dir;
					cachedBoardArrow = arrow;
					boardDistLine = Component.translatable("hud.sorcerers.distance_arrow", ARROWS[arrow], dist, DIR_LABELS[dir]);
					boardDistWidth = font.width(boardDistLine);
				}
			}
			int width = Math.max(boardTitleWidth, boardLineWidth);
			if (showDist) {
				width = Math.max(width, boardDistWidth);
			}
			if (isLast) {
				width = Math.max(width, hintWidth);
			}
			int extra = (showDist ? 10 : 0) + (isLast ? 10 : 0);
			int bottom = y + 22 + extra;
			HudStyle.box(g, right - width - 4, y - 3, right + 3, bottom, BG, 0xFF9FE3FF);
			g.drawString(font, boardTitle, right - boardTitleWidth, y, 0xFF9FE3FF);
			g.drawString(font, boardLine, right - boardLineWidth, y + 11, TEXT_COLOR);
			int ny = y + 22;
			if (showDist) {
				g.drawString(font, boardDistLine, right - boardDistWidth, ny, DIST_COLOR);
				ny += 10;
			}
			if (isLast) {
				g.drawString(font, hint, right - hintWidth, ny, 0xFF9A93A8);
			}
			y = bottom + 4;
		}

		if (hasSide) {
			renderSideBox(g, font, sideId, px, pz, pyaw, right, y);
		}
	}

	private void renderCompact(GuiGraphics g, Font font, boolean hasStory, boolean hasBoard, boolean hasSide,
			int sideId, double px, double pz, float pyaw, int right, int y) {
		if (hasStory) {
			int w = lineWidth + 14;
			g.fill(right - w - 3, y - 2, right + 3, y + 10, BG);
			g.fill(right - w - 3, y - 2, right - w - 1, y + 10, TITLE_COLOR);
			g.drawString(font, line, right - lineWidth, y, TEXT_COLOR);
			y += 14;
		}
		if (hasBoard) {
			int w = boardLineWidth + 14;
			g.fill(right - w - 3, y - 2, right + 3, y + 10, BG);
			g.fill(right - w - 3, y - 2, right - w - 1, y + 10, 0xFF9FE3FF);
			g.drawString(font, boardLine, right - boardLineWidth, y, TEXT_COLOR);
			y += 14;
		}
		if (hasSide) {
			int w = sideLineWidth + 14;
			g.fill(right - w - 3, y - 2, right + 3, y + 10, BG);
			g.fill(right - w - 3, y - 2, right - w - 1, y + 10, sideTitleColor);
			g.drawString(font, sideLine, right - sideLineWidth, y, TEXT_COLOR);
		}
	}

	private void renderSideBox(GuiGraphics g, Font font, int sideId, double px, double pz, float pyaw, int right, int y) {
		int ax = 0;
		int az = 0;
		int targetKind = 0; // 0 = sem âncora, 1 = NPC, 2 = Boneco, 3 = Portão Sul, 4 = Cidade
		int pbx = (int) Math.floor(px);
		int pbz = (int) Math.floor(pz);
		if (cachedSideStatus == MentorQuests.TALK_COMPLETED || cachedSideStatus == MentorQuests.TALK_STARTED) {
			int role = MentorQuests.NPC_ROLES[sideId];
			if (ClientSorcererState.cityLocated && SiteLayout.cityNpcSlot(role) >= 0
					&& SiteLayout.insideCity(pbx, pbz, ClientSorcererState.cityX, ClientSorcererState.cityZ)) {
				// Dentro da Cidade, aponta para o posto avançado (Nanami/Yuji/Nobara) em vez da Escola.
				ax = ClientSorcererState.cityX + SiteLayout.cityNpcOffsetX(role);
				az = ClientSorcererState.cityZ + SiteLayout.cityNpcOffsetZ(role);
				targetKind = 1;
			} else if (ClientSorcererState.instBuilt) {
				ax = ClientSorcererState.instX + SiteLayout.npcOffsetX(role);
				az = ClientSorcererState.instZ + SiteLayout.npcOffsetZ(role);
				targetKind = 1;
			}
		} else if (cachedSideStatus == MentorQuests.TALK_PROGRESS) {
			byte loc = MentorQuests.locationKind(sideId);
			if (loc == MentorQuests.LOC_DUMMY && ClientSorcererState.instBuilt) {
				ax = ClientSorcererState.instX - 15;
				az = ClientSorcererState.instZ + 14;
				targetKind = 2;
			} else if (loc == MentorQuests.LOC_HIGH_GRADE && ClientSorcererState.cityLocated) {
				if (!SiteLayout.insideCity(pbx, pbz, ClientSorcererState.cityX, ClientSorcererState.cityZ)) {
					ax = ClientSorcererState.cityX;
					az = ClientSorcererState.cityZ;
					targetKind = 4;
				}
			} else if (ClientSorcererState.instBuilt
					&& SiteLayout.insideInstitute(pbx, pbz, ClientSorcererState.instX, ClientSorcererState.instZ)) {
				ax = ClientSorcererState.instX;
				az = ClientSorcererState.instZ + 52;
				targetKind = 3;
			} else if (ClientSorcererState.cityLocated
					&& !SiteLayout.insideCity(pbx, pbz, ClientSorcererState.cityX, ClientSorcererState.cityZ)) {
				ax = ClientSorcererState.cityX;
				az = ClientSorcererState.cityZ;
				targetKind = 4;
			}
		}

		boolean showDist = targetKind != 0;
		if (showDist) {
			double dx = ax + 0.5 - px;
			double dz = az + 0.5 - pz;
			int dist = blocksTo(px, pz, ax, az);
			int dir = SiteLayout.cardinalIndex(dx, dz);
			int arrow = SiteLayout.relativeArrowIndex(dx, dz, pyaw);
			if (dist != cachedSideDist || dir != cachedSideDir || arrow != cachedSideArrow || targetKind != cachedSideTargetKind) {
				cachedSideDist = dist;
				cachedSideDir = dir;
				cachedSideArrow = arrow;
				cachedSideTargetKind = targetKind;
				String locKey = switch (targetKind) {
					case 1 -> "hud.sorcerers.side_loc_npc";
					case 2 -> "hud.sorcerers.side_loc_dummy";
					case 3 -> "hud.sorcerers.side_loc_gate";
					default -> "hud.sorcerers.side_loc_city";
				};
				sideDistLine = Component.translatable("hud.sorcerers.side_distance",
						ARROWS[arrow], dist, DIR_LABELS[dir], Component.translatable(locKey));
				sideDistWidth = font.width(sideDistLine);
			}
		}

		int width = Math.max(Math.max(sideTitleWidth, sideLineWidth), hintWidth);
		if (showDist) {
			width = Math.max(width, sideDistWidth);
		}
		int extra = (sideShowBar ? 6 : 0) + (showDist ? 10 : 0) + 10;
		int bottom = y + 22 + extra;
		HudStyle.box(g, right - width - 4, y - 3, right + 3, bottom, BG, sideTitleColor);
		g.drawString(font, sideTitle, right - sideTitleWidth, y, sideTitleColor);
		g.drawString(font, sideLine, right - sideLineWidth, y + 11, TEXT_COLOR);
		int ny = y + 22;
		if (sideShowBar) {
			int barW = Math.min(width, 130);
			int bx = right - barW;
			g.fill(bx, ny, right, ny + 3, 0xFF1A1424);
			g.fill(bx, ny, bx + Math.round(barW * sideRatio), ny + 3, sideTitleColor);
			ny += 6;
		}
		if (showDist) {
			g.drawString(font, sideDistLine, right - sideDistWidth, ny, DIST_COLOR);
			ny += 10;
		}
		g.drawString(font, hint, right - hintWidth, ny, 0xFF9A93A8);
	}

	private int npcTargetX;
	private int npcTargetZ;

	/**
	 * Objetivo atual de falar/duelar com um NPC: escolhe o mais próximo entre a Escola e o posto da Cidade.
	 * Sem alocação (só campos int); retorna false se o objetivo não envolve NPC.
	 */
	private boolean storyNpcTarget(double px, double pz) {
		int q = ClientQuestState.quest;
		if (!Quests.valid(q)) {
			return false;
		}
		Quests.Quest def = Quests.get(q);
		int o = def.objectives() - 1;
		for (int i = 0; i < def.objectives(); i++) {
			if (ClientQuestState.progress[i] < def.count[i]) {
				o = i;
				break;
			}
		}
		int type = def.type[o];
		if (type != Quests.TALK && type != Quests.SPARRING_WIN) {
			return false;
		}
		int role = def.arg[o];
		boolean found = false;
		double best = Double.MAX_VALUE;
		if (ClientSorcererState.instBuilt) {
			npcTargetX = ClientSorcererState.instX + SiteLayout.npcOffsetX(role);
			npcTargetZ = ClientSorcererState.instZ + SiteLayout.npcOffsetZ(role);
			double dx = npcTargetX - px;
			double dz = npcTargetZ - pz;
			best = dx * dx + dz * dz;
			found = true;
		}
		if (ClientSorcererState.cityLocated && SiteLayout.cityNpcSlot(role) >= 0) {
			int cx = ClientSorcererState.cityX + SiteLayout.cityNpcOffsetX(role);
			int cz = ClientSorcererState.cityZ + SiteLayout.cityNpcOffsetZ(role);
			double dx = cx - px;
			double dz = cz - pz;
			if (dx * dx + dz * dz < best) {
				npcTargetX = cx;
				npcTargetZ = cz;
				found = true;
			}
		}
		return found;
	}

	private static int blocksTo(double px, double pz, int ax, int az) {
		double dx = px - (ax + 0.5);
		double dz = pz - (az + 0.5);
		return (int) Math.round(Math.hypot(dx, dz));
	}

	private void rebuild(Font font) {
		cachedVersion = ClientQuestState.version;
		cachedStoryDist = -1;
		cachedStoryDir = -1;
		cachedStoryArrow = -1;
		int q = ClientQuestState.quest;
		if (q == Quests.NONE) {
			return;
		}
		int o = ClientQuestState.objective();
		title = ClientQuestState.name(q);
		line = ClientQuestState.objectiveText(q, o, ClientQuestState.progress[o]);
		titleWidth = font.width(title);
		lineWidth = font.width(line);
		recLevel = RecLevelLabel.story(q);
		recText = RecLevelLabel.text(recLevel);
		titleRowWidth = titleWidth + 6 + font.width(recText);
	}

	private void rebuildBoard(Font font) {
		cachedBoardVersion = ClientBoardState.version;
		cachedBoardDist = -1;
		cachedBoardDir = -1;
		cachedBoardArrow = -1;
		int slot = ClientBoardState.active;
		if (!ClientBoardState.ready || slot == MissionBoard.NONE) {
			return;
		}
		boardTitle = Component.translatable("hud.sorcerers.board_title",
				ClientBoardState.gradeName(slot), ClientBoardState.typeName(slot));
		boardLine = ClientBoardState.objectiveText(slot);
		boardTitleWidth = font.width(boardTitle);
		boardLineWidth = font.width(boardLine);
	}

	private void rebuildSide(Font font, SorcererData mirror, int sideId) {
		cachedSideVersion = ClientSorcererState.sheetVersion;
		cachedSideId = sideId;
		cachedSideDist = -1;
		cachedSideDir = -1;
		cachedSideArrow = -1;
		cachedSideTargetKind = -1;
		int st = MentorQuests.peekStatus(mirror, sideId);
		cachedSideStatus = st;
		String key = MentorQuests.KEYS[sideId];
		int role = MentorQuests.NPC_ROLES[sideId];
		String roleKey = Quests.NPC_KEYS[role];
		Component npcName = Component.translatable("entity.sorcerers.npc_" + roleKey);
		int goal = MentorQuests.GOALS[sideId];
		int prog = Math.min(goal, ClientSorcererState.mentorProgress[sideId]);
		int remaining = Math.max(0, goal - prog);

		sideTitleColor = st == MentorQuests.TALK_COMPLETED ? SIDE_READY_COLOR : SIDE_COLOR;
		sideTitle = Component.translatable("hud.sorcerers.side_title",
				Component.translatable("mentor.sorcerers." + key + ".header"));

		if (st == MentorQuests.TALK_COMPLETED) {
			sideShowBar = false;
			sideRatio = 1f;
			if (ClientSorcererState.instBuilt) {
				int nx = ClientSorcererState.instX + SiteLayout.npcOffsetX(role);
				int ny = ClientSorcererState.instY + SiteLayout.npcOffsetY(role);
				int nz = ClientSorcererState.instZ + SiteLayout.npcOffsetZ(role);
				sideLine = Component.translatable("hud.sorcerers.side_return_at", npcName, nx, ny, nz);
			} else {
				sideLine = Component.translatable("hud.sorcerers.side_return", npcName);
			}
		} else if (st == MentorQuests.TALK_STARTED) {
			sideShowBar = false;
			sideRatio = 0f;
			if (ClientSorcererState.instBuilt) {
				int nx = ClientSorcererState.instX + SiteLayout.npcOffsetX(role);
				int ny = ClientSorcererState.instY + SiteLayout.npcOffsetY(role);
				int nz = ClientSorcererState.instZ + SiteLayout.npcOffsetZ(role);
				sideLine = Component.translatable("hud.sorcerers.side_talk_at", npcName, nx, ny, nz);
			} else {
				sideLine = Component.translatable("hud.sorcerers.side_talk", npcName);
			}
		} else {
			sideShowBar = true;
			sideRatio = goal > 0 ? Math.min(1f, prog / (float) goal) : 1f;
			sideLine = Component.translatable("hud.sorcerers.side_progress",
					Component.translatable("mentor.sorcerers." + key + ".short"), prog, goal, remaining);
		}
		sideTitleWidth = font.width(sideTitle);
		sideLineWidth = font.width(sideLine);
	}
}
