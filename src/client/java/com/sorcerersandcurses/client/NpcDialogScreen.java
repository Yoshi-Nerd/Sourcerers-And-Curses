package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.MentorQuests;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.net.NpcDialogPayload;
import com.sorcerersandcurses.quest.QuestNpcEntity;
import com.sorcerersandcurses.technique.SorcererEntities;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

/**
 * Interface de diálogo RPG avançada ao interagir com os NPCs da Escola Jujutsu:
 * - Esquerda: modelo 3D ao vivo do NPC (sem blur/nameplate) + nome e título abaixo.
 * - Direita: fala com digitação suave + opções interativas:
 *   - Missão Principal (quando o objetivo atual pede conversa com este NPC)
 *   - Side-Quest própria do NPC (aceitar, ver progresso ou entregar recompensa!) quando sem objetivo principal pendente
 *   - Conversar (cicla falas de lore/conselhos do personagem) e Fechar.
 */
public final class NpcDialogScreen extends Screen {
	private static final int PANEL_W = 424;
	private static final int PANEL_H = 162;
	private static final int PORTRAIT_W = 136;
	private static final int BG_SCRIM = 0x55000000;
	private static final int BG_OUTER = 0xF0120E19;
	private static final int BG_PORTRAIT = 0xE61C1627;
	private static final int BORDER_GOLD = 0xFFCFA655;
	private static final int BORDER_BLUE = 0xFF4CC9FF;
	private static final int BORDER_INNER = 0xFF473A5C;
	private static final int TEXT_MAIN = 0xFFF3EFE6;
	private static final int TEXT_GOLD = 0xFFFFD46B;
	private static final int TEXT_BLUE = 0xFF6DD6FF;
	private static final int TEXT_SUB = 0xFFA9A0BA;
	private static final long MS_PER_CHAR = 16L;

	private final int role;
	private final String roleKey;
	private final int questId;
	/** Escolha de diálogo com Karma pendente (DialogChoices), ou -1. */
	private final int choice;
	private final Component npcName;
	private final Component npcTitle;
	private final Component hintText;

	private Component headerText;
	private int headerColor;
	private String fullText;
	private long openedAt;
	private boolean revealAll;
	private int chatToggle;
	private int syncedSheetVersion = -1;

	private LivingEntity previewNpc;
	private Button sideBtn;
	private final Button[] dialogButtons = new Button[8];
	private int dialogButtonCount;
	private boolean hasUpperRow;
	private int left;
	private int top;
	private List<FormattedCharSequence> wrappedFull = List.of();
	private int lastChars = -1;
	private List<FormattedCharSequence> wrappedShown = List.of();

	public NpcDialogScreen(NpcDialogPayload payload) {
		super(Component.translatable("screen.sorcerers.dialog"));
		int r = payload.role();
		this.role = (r >= 0 && r < Quests.NPC_KEYS.length) ? r : 0;
		this.roleKey = Quests.NPC_KEYS[this.role];
		this.questId = Quests.valid(payload.questId()) ? payload.questId() : Quests.NONE;
		this.choice = com.sorcerersandcurses.logic.DialogChoices.valid(payload.choice()) ? payload.choice() : -1;
		this.npcName = Component.translatable("entity.sorcerers.npc_" + roleKey);
		this.npcTitle = Component.translatable("npc.sorcerers." + roleKey + ".title");
		this.hintText = Component.translatable("screen.sorcerers.dialog.hint");

		if (this.choice >= 0) {
			String k = com.sorcerersandcurses.logic.DialogChoices.KEYS[this.choice];
			setSpeech(Component.translatable("screen.sorcerers.dialog.choice"), TEXT_GOLD,
					Component.translatable("dialog.sorcerers.choice." + k + ".prompt").getString());
		} else if (this.questId != Quests.NONE) {
			Quests.Quest def = Quests.get(this.questId);
			String talkKey = "quest.sorcerers." + def.key + ".talk";
			if (this.questId == Quests.CH3_Q02) {
				com.sorcerersandcurses.logic.SorcererData mirror = ClientSorcererState.mirror();
				if (mirror.hasFlag(com.sorcerersandcurses.logic.StoryFlags.JUNPEI_REDEEMED)) {
					talkKey = "quest.sorcerers.ch3_q02.talk_redeemed";
				} else if (mirror.hasFlag(com.sorcerersandcurses.logic.StoryFlags.JUNPEI_FALLEN)) {
					talkKey = "quest.sorcerers.ch3_q02.talk_fallen";
				}
			}
			setSpeech(Component.translatable("quest.sorcerers." + def.key), TEXT_GOLD,
					Component.translatable(talkKey).getString());
		} else {
			String react = reactiveKey();
			String key = react != null ? react : ("npc.sorcerers." + roleKey + ".idle");
			setSpeech(Component.translatable("screen.sorcerers.dialog.idle"), react != null ? TEXT_GOLD : TEXT_SUB,
					Component.translatable(key).getString());
		}
	}

	/** Escolhe uma fala reativa ao Grau, Fama, Karma ou técnicas de ápice do jogador (zero custo no tick). */
	private String reactiveKey() {
		com.sorcerersandcurses.logic.SorcererData d = ClientSorcererState.mirror();
		boolean evil = com.sorcerersandcurses.logic.Karma.applies(d.race, ClientSorcererState.originChosen())
				&& com.sorcerersandcurses.logic.Karma.tier(d) == com.sorcerersandcurses.logic.Karma.EVIL;
		boolean hero = com.sorcerersandcurses.logic.Karma.applies(d.race, ClientSorcererState.originChosen())
				&& com.sorcerersandcurses.logic.Karma.tier(d) == com.sorcerersandcurses.logic.Karma.HERO;
		int fameRank = com.sorcerersandcurses.logic.Fame.rank(d.fame);
		// Etapa 5: saudação por faixa extrema de Karma (Escola) ou desconfiança/Fama (renegados), em cache.
		String reaction = com.sorcerersandcurses.logic.NpcReactions.greetingKey(role, d);
		if (reaction != null) {
			return reaction;
		}
		if (Quests.isRenegade(role)) {
			return evil ? "npc.sorcerers." + roleKey + ".react_evil" : null;
		}
		return switch (role) {
			case Quests.NPC_MENTOR -> d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.DOMAIN_LEARNED)
					? "npc.sorcerers.mentor.react_domain"
					: (d.grade >= com.sorcerersandcurses.logic.Grade.GRADE_1 ? "npc.sorcerers.mentor.react_grade" : null);
			case Quests.NPC_PRINCIPAL -> evil ? "npc.sorcerers.principal.react_evil"
					: hero ? "npc.sorcerers.principal.react_hero"
					: (fameRank >= 4 ? "npc.sorcerers.principal.react_fame" : null);
			case Quests.NPC_BARRIER_MASTER -> d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.SIMPLE_DOMAIN_LEARNED)
					? "npc.sorcerers.barrier_master.react_simple" : null;
			case Quests.NPC_RCT_MASTER -> d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.RCT_LEARNED)
					? "npc.sorcerers.rct_master.react_rct" : null;
			case Quests.NPC_DOMAIN_MASTER -> d.race == com.sorcerersandcurses.logic.Origins.RESTRICTED
					? "npc.sorcerers.domain_master.react_restricted"
					: (d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.DOMAIN_LEARNED) ? "npc.sorcerers.domain_master.react_domain" : null);
			default -> evil ? ("npc.sorcerers." + roleKey + ".react_evil")
					: ((d.grade >= com.sorcerersandcurses.logic.Grade.GRADE_2 || fameRank >= 3)
							? ("npc.sorcerers." + roleKey + ".react_strong") : null);
		};
	}

	private int currentSideId() {
		return MentorQuests.activeOrNextForNpc(ClientSorcererState.mirror(), this.role);
	}

	private void setSpeech(Component header, int color, String text) {
		this.headerText = header;
		this.headerColor = color;
		this.fullText = text;
		this.openedAt = Util.getMillis();
		this.revealAll = false;
		this.lastChars = -1;
		if (font != null) {
			this.wrappedFull = font.split(Component.literal(fullText), PANEL_W - PORTRAIT_W - 28);
		}
	}

	private Button addDialogBtn(Button btn) {
		Button added = addRenderableWidget(btn);
		if (dialogButtonCount < dialogButtons.length) {
			dialogButtons[dialogButtonCount++] = added;
		}
		return added;
	}

	@Override
	protected void init() {
		left = (width - PANEL_W) / 2;
		top = Math.max(20, height - PANEL_H - 26);
		wrappedFull = font.split(Component.literal(fullText), PANEL_W - PORTRAIT_W - 28);
		lastChars = -1;
		createPreviewNpc();
		dialogButtonCount = 0;
		hasUpperRow = false;

		int btnY = top + PANEL_H - 26;
		int dLeft = left + PORTRAIT_W + 12;
		int dRight = left + PANEL_W - 12;
		if (choice >= 0) {
			// Duas respostas em linhas próprias (A = lado da Escola, B = lado renegado); Esc fecha sem escolher.
			sideBtn = null;
			hasUpperRow = true;
			String k = com.sorcerersandcurses.logic.DialogChoices.KEYS[choice];
			int w = dRight - dLeft;
			addDialogBtn(Button.builder(Component.translatable("dialog.sorcerers.choice." + k + ".a"),
					b -> onChoice(com.sorcerersandcurses.logic.DialogChoices.A)).bounds(dLeft, btnY - 22, w, 18).build());
			addDialogBtn(Button.builder(Component.translatable("dialog.sorcerers.choice." + k + ".b"),
					b -> onChoice(com.sorcerersandcurses.logic.DialogChoices.B)).bounds(dLeft, btnY, w, 18).build());
		} else if (questId != Quests.NONE) {
			sideBtn = null;
			addDialogBtn(Button.builder(Component.translatable("screen.sorcerers.dialog.continue"),
					b -> advanceOrClose()).bounds(dRight - 84, btnY, 84, 18).build());
		} else {
			int x = dLeft;
			if (currentSideId() >= 0) {
				sideBtn = addDialogBtn(Button.builder(sideButtonLabel(), b -> onSideQuestClick())
						.bounds(x, btnY, 118, 18).build());
				x += 122;
			} else {
				sideBtn = null;
			}
			addDialogBtn(Button.builder(Component.translatable("screen.sorcerers.dialog.chat"),
					b -> onChatClick()).bounds(x, btnY, 72, 18).build());
			x += 76;
			// Ijichi: botão próprio de transporte, separado de Conversar (Escola → Cidade / posto → Escola).
			if (role == Quests.NPC_IJICHI && minecraft != null && minecraft.player != null) {
				boolean inCityNow = ClientSorcererState.cityLocated && SiteLayout.insideCity(minecraft.player.getBlockX(),
						minecraft.player.getBlockZ(), ClientSorcererState.cityX, ClientSorcererState.cityZ);
				addDialogBtn(Button.builder(Component.translatable(inCityNow
						? "screen.sorcerers.dialog.ijichi_go_school" : "screen.sorcerers.dialog.ijichi_go_city"),
						b -> onIjichiClick(0)).bounds(x, btnY, 110, 18).build());
			}
			addDialogBtn(Button.builder(Component.translatable("screen.sorcerers.dialog.close"),
					b -> onClose()).bounds(dRight - 64, btnY, 64, 18).build());

			// Linha superior opcional: Sparring não-letal (colegas de combate), Arsenal (Maki), Shoko e Ijichi
			int subY = btnY - 22;
			int sx = dLeft;
			if (com.sorcerersandcurses.quest.SparringEvents.canSpar(role)) {
				addDialogBtn(Button.builder(Component.translatable("screen.sorcerers.dialog.sparring"),
						b -> onSparringClick()).bounds(sx, subY, 94, 18).build());
				sx += 98;
				hasUpperRow = true;
			}
			if (role == Quests.NPC_MAKI) {
				addDialogBtn(Button.builder(Component.translatable("screen.sorcerers.dialog.arsenal"),
						b -> onArsenalClick()).bounds(sx, subY, 88, 18).build());
				hasUpperRow = true;
			}
			if (role == Quests.NPC_RCT_MASTER) {
				addDialogBtn(Button.builder(Component.translatable("screen.sorcerers.dialog.shoko_treat"),
						b -> onShokoTreat()).bounds(sx, subY, 110, 18).build());
				hasUpperRow = true;
			}
			if (role == Quests.NPC_IJICHI && minecraft != null && minecraft.player != null) {
				boolean inCity = ClientSorcererState.cityLocated && SiteLayout.insideCity(minecraft.player.getBlockX(),
						minecraft.player.getBlockZ(), ClientSorcererState.cityX, ClientSorcererState.cityZ);
				addDialogBtn(Button.builder(Component.translatable(inCity
						? "screen.sorcerers.dialog.ijichi_respawn_city" : "screen.sorcerers.dialog.ijichi_respawn_school"),
						b -> onIjichiClick(1)).bounds(sx, subY, 110, 18).build());
				hasUpperRow = true;
			}
		}
		syncedSheetVersion = ClientSorcererState.sheetVersion;
		if (minecraft != null && minecraft.player != null) {
			minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.55f, 1.05f);
		}
	}

	private void onChoice(int option) {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.DIALOG_CHOICE, (byte) choice, option));
		}
		onClose();
	}

	private void onShokoTreat() {
		if (com.sorcerersandcurses.logic.NpcReactions.refusesService(ClientSorcererState.mirror(), role)) {
			setSpeech(npcName, TEXT_SUB, Component.translatable("npc.sorcerers.rct_master.refuse").getString());
			return;
		}
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.SHOKO_TREATMENT, (byte) 0, 0));
		}
		onClose();
	}

	private void onIjichiClick(int service) {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.IJICHI_SERVICE, (byte) service, 0));
		}
		onClose();
	}

	private Component sideButtonLabel() {
		int sideId = currentSideId();
		if (sideId < 0) {
			return Component.empty();
		}
		int st = MentorQuests.peekStatus(ClientSorcererState.mirror(), sideId);
		return switch (st) {
			case MentorQuests.TALK_STARTED -> Component.translatable("screen.sorcerers.dialog.side_accept");
			case MentorQuests.TALK_COMPLETED -> Component.translatable("screen.sorcerers.dialog.side_complete");
			case MentorQuests.TALK_PROGRESS -> Component.translatable("screen.sorcerers.dialog.side_progress",
					ClientSorcererState.mentorProgress[sideId], MentorQuests.GOALS[sideId]);
			case MentorQuests.TALK_ALREADY -> Component.translatable("screen.sorcerers.dialog.side_done");
			default -> Component.translatable("screen.sorcerers.dialog.side_locked");
		};
	}

	private void onSideQuestClick() {
		int sideId = currentSideId();
		if (sideId < 0) {
			return;
		}
		String mKey = MentorQuests.KEYS[sideId];
		Component hdr = Component.translatable("mentor.sorcerers." + mKey + ".header");
		int st = MentorQuests.peekStatus(ClientSorcererState.mirror(), sideId);
		int prog = ClientSorcererState.mentorProgress[sideId];
		int goal = MentorQuests.GOALS[sideId];
		if (st == MentorQuests.TALK_STARTED || st == MentorQuests.TALK_COMPLETED) {
			if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
				ClientPlayNetworking.send(new ActionPayload(ActionPayload.NPC_SIDE_QUEST, (byte) role, 0));
			}
			if (st == MentorQuests.TALK_STARTED) {
				setSpeech(hdr, TEXT_BLUE, Component.translatable("mentor.sorcerers." + mKey + ".start", goal).getString());
			} else {
				setSpeech(hdr, TEXT_GOLD, Component.translatable("mentor.sorcerers." + mKey + ".complete").getString());
			}
		} else if (st == MentorQuests.TALK_PROGRESS) {
			setSpeech(hdr, TEXT_BLUE, Component.translatable("mentor.sorcerers." + mKey + ".progress", prog, goal).getString());
		} else if (st == MentorQuests.TALK_ALREADY) {
			setSpeech(hdr, TEXT_GOLD, Component.translatable("mentor.sorcerers." + mKey + ".already").getString());
		} else {
			setSpeech(hdr, TEXT_SUB, Component.translatable("mentor.sorcerers." + mKey + ".locked").getString());
		}
		if (minecraft != null && minecraft.player != null) {
			minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.55f, 1.15f);
		}
	}

	private void onChatClick() {
		String react = reactiveKey();
		int modes = react != null ? 3 : 2;
		chatToggle = (chatToggle + 1) % modes;
		String key = chatToggle == 1 ? ("npc.sorcerers." + roleKey + ".chat")
				: (chatToggle == 2 && react != null ? react : ("npc.sorcerers." + roleKey + ".idle"));
		setSpeech(Component.translatable("screen.sorcerers.dialog.idle"),
				chatToggle == 2 && react != null ? TEXT_GOLD : TEXT_SUB,
				Component.translatable(key).getString());
		if (minecraft != null && minecraft.player != null) {
			minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.45f, 1.1f);
		}
	}

	private void onSparringClick() {
		if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.START_SPARRING, (byte) role, 0));
		}
		onClose();
	}

	private void onArsenalClick() {
		if (minecraft != null) {
			minecraft.setScreen(new ArsenalScreen());
		}
	}

	@Override
	public void tick() {
		if (sideBtn != null && syncedSheetVersion != ClientSorcererState.sheetVersion) {
			syncedSheetVersion = ClientSorcererState.sheetVersion;
			sideBtn.setMessage(sideButtonLabel());
		}
	}

	private void createPreviewNpc() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			previewNpc = null;
			return;
		}
		QuestNpcEntity dummy = SorcererEntities.QUEST_NPC.create(mc.level);
		if (dummy != null) {
			dummy.setRole(role);
			dummy.setCustomNameVisible(false);
			dummy.setYRot(0f);
			dummy.setXRot(0f);
			dummy.yBodyRot = 0f;
			dummy.yHeadRot = 0f;
			previewNpc = dummy;
		}
	}

	private void advanceOrClose() {
		if (!revealAll && shownCharCount() < fullText.length()) {
			revealAll = true;
			lastChars = -1;
			return;
		}
		onClose();
	}

	private int shownCharCount() {
		if (revealAll) {
			return fullText.length();
		}
		long elapsed = Math.max(0L, Util.getMillis() - openedAt);
		return (int) Math.min(fullText.length(), 1 + elapsed / MS_PER_CHAR);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, BG_SCRIM);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		renderBackground(g, mouseX, mouseY, partialTick);

		int right = left + PANEL_W;
		int bottom = top + PANEL_H;
		boolean sideHighlight = questId == Quests.NONE
				&& ClientSorcererState.npcHasSideMarker(role);
		int outerBorder = sideHighlight ? BORDER_BLUE : BORDER_GOLD;
		g.fill(left, top, right, bottom, BG_OUTER);
		g.renderOutline(left, top, PANEL_W, PANEL_H, outerBorder);
		g.renderOutline(left + 2, top + 2, PANEL_W - 4, PANEL_H - 4, BORDER_INNER);

		// Coluna esquerda: retrato 3D do NPC + nome e cargo abaixo.
		int pLeft = left + 8;
		int pTop = top + 8;
		int pRight = left + PORTRAIT_W;
		int pBoxBottom = top + PANEL_H - 36;
		g.fill(pLeft, pTop, pRight, pBoxBottom, BG_PORTRAIT);
		g.renderOutline(pLeft, pTop, pRight - pLeft, pBoxBottom - pTop, BORDER_INNER);

		if (previewNpc != null) {
			float lookX = (pLeft + pRight) * 0.5f + 16f;
			float lookY = (pTop + pBoxBottom) * 0.5f;
			QuestNpcRenderer.hideLabelsInGui = true;
			try {
				InventoryScreen.renderEntityInInventoryFollowsMouse(g, pLeft + 3, pTop + 3, pRight - 3, pBoxBottom - 3,
						38, 0.0625f, lookX, lookY, previewNpc);
			} finally {
				QuestNpcRenderer.hideLabelsInGui = false;
			}
		}

		int nameCenterX = (pLeft + pRight) / 2;
		int maxNameW = pRight - pLeft - 4;
		int nameW = font.width(npcName);
		if (nameW <= maxNameW) {
			g.drawCenteredString(font, npcName, nameCenterX, pBoxBottom + 6, TEXT_GOLD);
		} else {
			float s = maxNameW / (float) nameW;
			g.pose().pushPose();
			g.pose().translate(nameCenterX, pBoxBottom + 7, 0);
			g.pose().scale(s, s, 1f);
			g.drawCenteredString(font, npcName, 0, 0, TEXT_GOLD);
			g.pose().popPose();
		}
		int titleW = font.width(npcTitle);
		if (titleW <= maxNameW) {
			g.drawCenteredString(font, npcTitle, nameCenterX, pBoxBottom + 19, TEXT_SUB);
		} else {
			float s = maxNameW / (float) titleW;
			g.pose().pushPose();
			g.pose().translate(nameCenterX, pBoxBottom + 19, 0);
			g.pose().scale(s, s, 1f);
			g.drawCenteredString(font, npcTitle, 0, 0, TEXT_SUB);
			g.pose().popPose();
		}

		// Coluna direita: cabeçalho + fala com digitação suave.
		int dLeft = pRight + 12;
		int dRight = right - 12;
		g.drawString(font, headerText, dLeft, top + 12, headerColor);
		g.fill(dLeft, top + 24, dRight, top + 25, (outerBorder & 0x00FFFFFF) | 0x80000000);

		int chars = shownCharCount();
		if (chars != lastChars) {
			lastChars = chars;
			if (chars >= fullText.length()) {
				wrappedShown = wrappedFull;
			} else {
				wrappedShown = font.split(Component.literal(fullText.substring(0, chars)), dRight - dLeft);
			}
		}

		int ty = top + 33;
		int maxLines = hasUpperRow ? 6 : 8;
		for (int i = 0, n = Math.min(maxLines, wrappedShown.size()); i < n; i++) {
			g.drawString(font, wrappedShown.get(i), dLeft, ty + i * 11, TEXT_MAIN);
		}

		if (questId != Quests.NONE) {
			g.drawString(font, hintText, dLeft, bottom - 20, 0xFF7D748E);
		}

		for (int i = 0; i < dialogButtonCount; i++) {
			dialogButtons[i].render(g, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (super.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}
		if (button == 0) {
			if (!revealAll && shownCharCount() < fullText.length()) {
				revealAll = true;
				lastChars = -1;
				return true;
			}
			if (questId != Quests.NONE) {
				onClose();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
			if (!revealAll && shownCharCount() < fullText.length()) {
				revealAll = true;
				lastChars = -1;
			} else if (questId != Quests.NONE) {
				onClose();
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
