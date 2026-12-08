package com.sorcerersandcurses.client;

import com.sorcerersandcurses.client.gui.TechIcons;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Combos;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * HUD do mod, no canto superior esquerdo:
 * <pre>
 *   Nv 12 · Grau 4
 *   [██████████ vida ░░]  18 / 24  ⛨ 6
 *   [████████ EA ░░░░|]  156 / 220
 *   REFORÇO · SOBRECARGA
 * </pre>
 * mais o anel de Ímpeto em volta da mira e, no canto inferior direito, os slots de técnica
 * (R reforço, Alt esquiva | Z X C V) com recarga radial, custo e maestria.
 *
 * Sem alocação por quadro: só primitivos; textos refeitos só quando o número exibido muda;
 * o anel usa uma tabela calculada uma vez.
 */
public final class SorcererHud implements HudRenderCallback {
	private static final int X = 6;
	private static final int Y = 6;
	private static final int BAR_W = 112;
	private static final int HP_H = 9;
	private static final int CE_H = 7;
	private static final int ST_H = 5;
	// Estamina
	private static final int ST_TOP = 0xFFFFE08A;
	private static final int ST_BOTTOM = 0xFFD99A1E;
	private static final int ST_BROKEN_TOP = 0xFFFF9A7A;
	private static final int ST_BROKEN_BOTTOM = 0xFFB4402A;
	private static final int GAP = 3;
	private static final float SMALL = 0.75f;

	// Vida
	private static final int HP_TOP = 0xFF7BEA86;
	private static final int HP_BOTTOM = 0xFF2C9A48;
	private static final int HP_POISON_TOP = 0xFFC2D63A;
	private static final int HP_POISON_BOTTOM = 0xFF7C8E1E;
	private static final int HP_WITHER_TOP = 0xFF5A5A62;
	private static final int HP_WITHER_BOTTOM = 0xFF26262C;
	private static final int HP_FROZEN_TOP = 0xFFBDEBFF;
	private static final int HP_FROZEN_BOTTOM = 0xFF5FA8D6;
	private static final ResourceLocation AURA_VIGNETTE = SorcerersMod.id("textures/gui/aura_vignette.png");
	private static final int HP_TRAIL = 0xFF8B0000; // rastro vermelho escuro (nunca branco)
	private static final int HP_ABSORB = 0xCCFFD24A;
	// Energia
	private static final int CE_TOP = 0xFF6CCBFF;
	private static final int CE_BOTTOM = 0xFF5B3FD9;
	private static final int CE_REIN_TOP = 0xFFA6F2FF;
	private static final int CE_REIN_BOTTOM = 0xFF2A9FC9;
	/** Maldição Desperta: energia roxa (#7B2FD9 → #B266FF). */
	private static final int CE_CURSE_TOP = 0xFFB266FF;
	private static final int CE_CURSE_BOTTOM = 0xFF7B2FD9;
	private static final int CE_CURSE_REIN_TOP = 0xFFDDB8FF;
	private static final int CE_CURSE_REIN_BOTTOM = 0xFF9B4DFF;
	private static final int CE_OVER_TOP = 0xFFFF7A7A;
	private static final int CE_OVER_BOTTOM = 0xFFB42828;
	private static final int BAR_BG = 0xE00B0B10;
	private static final int BAR_EMPTY = 0xFF1A1420;

	private static final int RING_POINTS = 24;
	private static final int[] RING_X = new int[RING_POINTS];
	private static final int[] RING_Y = new int[RING_POINTS];

	static {
		for (int i = 0; i < RING_POINTS; i++) {
			double a = -Math.PI / 2 + i * (2 * Math.PI / RING_POINTS);
			RING_X[i] = (int) Math.round(Math.cos(a) * 10);
			RING_Y[i] = (int) Math.round(Math.sin(a) * 10);
		}
	}

	private static final Component TAG_REINFORCE = Component.translatable("hud.sorcerers.reinforcing");
	private static final Component TAG_CONCENTRATE = Component.translatable("hud.sorcerers.concentrating");
	private static final Component TAG_OVERLOAD = Component.translatable("hud.sorcerers.overload");
	private static final Component TAG_FOCUS = Component.translatable("hud.sorcerers.focus");
	private static final Component TAG_FIST = Component.translatable("hud.sorcerers.fist_primed");
	private static final Component TAG_BLOCK = Component.translatable("hud.sorcerers.blocking");
	private static final Component TAG_GUARD_BROKEN = Component.translatable("hud.sorcerers.guard_broken");
	private static final Component TAG_RCT = Component.translatable("hud.sorcerers.rct");
	private static final Component TAG_SIMPLE_DOMAIN = Component.translatable("hud.sorcerers.simple_domain");
	private static final Component TAG_DOMAIN = Component.translatable("hud.sorcerers.domain");
	private static final Component TAG_RCT_BURNOUT = Component.translatable("hud.sorcerers.rct_burnout");
	private static final Component TXT_DOMAIN_CLASH = Component.translatable("hud.sorcerers.domain_clash");
	private static final Component TXT_DOMAIN_SUB = Component.translatable("hud.sorcerers.domain_banner_sub");
	private int cachedDomainTenths = -1;
	private String domainTimeText = "";
	private static final Component[] COMBO_NAMES = new Component[Combos.COUNT];
	private static final Component TXT_LIGHT = Component.translatable("hud.sorcerers.combo.light");
	private static final Component TXT_HEAVY = Component.translatable("hud.sorcerers.combo.heavy");
	private static final Component LOCK_VITAL_HINT = Component.translatable("hud.sorcerers.vital_sight_hint");

	static {
		for (int i = 0; i < Combos.COUNT; i++) {
			COMBO_NAMES[i] = Component.translatable("combo.sorcerers." + Combos.KEYS[i]);
		}
	}

	// Slots de técnica (canto inferior direito): R e Alt (fundamentos) | Z X C V.
	private static final int SLOT = 20;
	private static final int SLOT_H = 26;
	private static final int SLOT_GAP = 3;
	private static final int BOXES = 2 + Techniques.SLOT_COUNT;
	private static final int SLOT_SEPARATOR = 7;

	private static final int[] cachedCostInit = null;
	private static final String[] TECH_LEVEL_LABELS = new String[com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL + 1];
	private static final String[] BAR_LABELS = {"B1", "B2"};
	static {
		for (int i = 0; i < TECH_LEVEL_LABELS.length; i++) {
			TECH_LEVEL_LABELS[i] = Integer.toString(i);
		}
	}
	private int lastHudBar = -1;
	// ---- Polimento 2 (Fase 6B): lote do bloco esquerdo, fade fora de combate e rastros ----
	private final Runnable leftBlockTask = this::drawLeftBlock;
	private GuiGraphics lbG;
	private Font lbFont;
	private LocalPlayer lbPlayer;
	private float lbDt;
	private float hudAlpha = 1f;
	private long lastCombatMs;
	private float ceTrail = -1f;
	private long ceTrailHold;
	private float stTrail = -1f;
	private long stTrailHold;
	// ---- Fase 6B: estilo novo (tinta / anime), escala e alertas ----
	/** Posição e largura da barra sendo desenhada (o estilo novo desloca as barras para a direita do hanko). */
	private int curX = X;
	private int curW = BAR_W;
	private static final String[] KANJI = {"体", "呪", "気", "経"};
	private static final int KANJI_HP = 0;
	private static final int KANJI_CE = 1;
	private static final int KANJI_ST = 2;
	private static final int[] KANJI_COLORS = {0xFFFF4A5E, 0xFF6CCBFF, 0xFFFFD976, 0xFFFFD976};
	private static final int ANIME_CE_TOP = 0xFF8FDBFF;
	private static final int ANIME_CE_BOTTOM = 0xFF2A1A92;
	private static final int INK = 0xEC070508;
	// Paleta para daltonismo (Okabe-Ito): vida azul-céu, EA roxo-avermelhado, estamina amarela, rastro laranja escuro.
	private static final int CB_HP_TOP = 0xFF8CD3FF;
	private static final int CB_HP_BOTTOM = 0xFF2F7FB8;
	private static final int CB_TRAIL = 0xFF8A4A00;
	private static final int CB_CE_TOP = 0xFFE7A6CC;
	private static final int CB_CE_BOTTOM = 0xFF8E3F6E;
	private static final int CB_ST_TOP = 0xFFF5EC6A;
	private static final int CB_ST_BOTTOM = 0xFFB8A800;
	private int cachedHankoLevel = -1;
	private String hankoLevel = "";
	private int cachedHankoGrade = -1;
	private Component hankoGrade = Component.empty();
	/** Slot pronto: brilho curto quando a recarga termina (ms de fim por caixa) e recarga do quadro anterior. */
	private final long[] readyUntilMs = new long[BOXES];
	private final boolean[] wasCooling = new boolean[BOXES];
	// Fase 6B: barra de Maestria (nível da técnica inata) e gasto de EA.
	/**
	 * Rastro genérico (EA e estamina): ao cair, espera 120 ms e desce a pelo menos 8% do máximo por tick;
	 * ao subir, acompanha na hora. {@code ce} escolhe qual temporizador de espera usar.
	 */
	private float trail(float trail, int value, int max, float dt, long now, boolean ce) {
		if (trail < 0f || value >= trail) {
			return value;
		}
		long hold = ce ? ceTrailHold : stTrailHold;
		if (hold == 0L) {
			hold = now + TRAIL_HOLD_MS;
			if (ce) {
				ceTrailHold = hold;
			} else {
				stTrailHold = hold;
			}
		}
		if (now < hold) {
			return trail;
		}
		float next = trail - Math.max((trail - value) * Math.min(1f, dt * 0.5f), max * 0.08f * dt);
		if (next <= value) {
			if (ce) {
				ceTrailHold = 0L;
			} else {
				stTrailHold = 0L;
			}
			return value;
		}
		return next;
	}

	/** Rótulo curto da tecla por caixa (ex.: "Left Alt" → "LAlt"), refeito só quando o atalho muda. */
	private final String[] keyLabelSrc = new String[BOXES + 2];
	private final String[] keyLabel = new String[BOXES + 2];
	private int cachedMasteryLevel = -1;
	private int cachedMasteryInnate = -2;
	private Component masteryText = Component.empty();
	private long masteryFlashUntilMs;
	private int lastEnergyRaw = -1;
	private long spendFlashUntilMs;
	/** Texto dos segundos de recarga por slot (refeito só quando o décimo/segundo mostrado muda). */
	private final int[] cachedCdShown = new int[BOXES];
	private final String[] cdText = new String[BOXES];
	private long barFlashUntilMs;
	private final int[] cachedCost = new int[BOXES];
	private final String[] costText = new String[BOXES];

	// Estado de animação (primitivos)
	private float shownHealth = -1f;
	private float trailHealth = -1f;
	private long trailHoldUntil;
	private float lastHealth = -1f;
	private static final long TRAIL_HOLD_MS = 120L;

	// Textos em cache
	private int cachedHp = Integer.MIN_VALUE;
	private int cachedMaxHp = Integer.MIN_VALUE;
	private int cachedArmor = Integer.MIN_VALUE;
	private String hpText = "";
	private String armorText = "";
	private int cachedCe = Integer.MIN_VALUE;
	private int cachedMaxCe = Integer.MIN_VALUE;
	private String ceText = "";
	private int cachedLevel = -1;
	private int cachedGrade = -1;
	private Component levelText = Component.empty();
	private int cachedReinforceBonus = -1;
	private String reinforceBonusText = "";
	private LivingEntity cachedLockTarget;
	private int cachedStamina = Integer.MIN_VALUE;
	private int cachedMaxStamina = Integer.MIN_VALUE;
	private String staminaText = "";
	private int cachedComboHits = -1;
	private String comboHitsText = "";
	private Component lockName = Component.empty();
	private static final Component[] LOCK_GRADE_LABELS = new Component[com.sorcerersandcurses.logic.Grade.COUNT];
	static {
		for (int g = 0; g < LOCK_GRADE_LABELS.length; g++) {
			LOCK_GRADE_LABELS[g] = Component.translatable("grade.sorcerers." + com.sorcerersandcurses.logic.Grade.KEYS[g]);
		}
	}
	// Barra de XP do personagem (ao lado esquerdo da hotbar)
	private static final int XP_W = 96;
	private static final int XP_H = 5;
	private static final int XP_TOP = 0xFFFFD976;
	private static final int XP_BOTTOM = 0xFFC8102E;
	private int cachedXpLevel = -1;
	private int cachedXp = -1;
	private String xpLevelText = "";
	private String xpLeftText = "";
	private float xpFrac;
	private float shownXpFrac = -1f;
	// Animação de ganho (Feedback v4): "+N XP" que sobe e some; ganhos seguidos (até 1 s) se somam.
	private static final float GAIN_MERGE_TICKS = 20f;
	private static final float GAIN_LIFE_TICKS = 50f;
	private static final float LEVEL_FLASH_TICKS = 24f;
	private int gainTotal;
	private String gainText = "";
	private float gainAge = GAIN_LIFE_TICKS;
	/** Subiu de nível: a barra enche até o fim antes de recomeçar do zero. */
	private boolean xpWrap;
	private float levelFlash;

	@Override
	public void onHudRender(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.options.hideGui || player.isSpectator() || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		Font font = mc.font;
		float dt = Math.min(delta.getRealtimeDeltaTicks(), 5f);
		int selfFlags = ClientSorcererState.entityFlags(player.getId());
		if (ClientConfig.vignette && (selfFlags & EntityFlagsPayload.REINFORCE) != 0 && mc.options.getCameraType().isFirstPerson()) {
			drawAuraVignette(g, selfFlags, player.tickCount + delta.getGameTimeDeltaPartialTick(false));
		}

		TechMarkers.drawFlash(g);
		// Bloco esquerdo (nível, barras, tags) desenhado em lote (um flush) e com alfa global fora de combate.
		updateHudAlpha(player, dt);
		lbG = g;
		lbFont = font;
		lbPlayer = player;
		lbDt = dt;
		g.setColor(1f, 1f, 1f, hudAlpha);
		g.drawManaged(leftBlockTask);
		g.setColor(1f, 1f, 1f, 1f);
		lbG = null;
		lbPlayer = null;
		if (ClientSorcererState.ceUnlocked()) {
			drawMomentumRing(g, g.guiWidth(), g.guiHeight());
			if (ClientSorcererState.has(EnergyLogic.STATE_FIST_PRIMED)) {
				drawFistReticle(g, g.guiWidth(), g.guiHeight());
			}
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_HEAVY_CHARGING)) {
			drawHeavyCharge(g, g.guiWidth(), g.guiHeight());
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_IMPACT_WINDOW)) {
			drawImpactWindow(g, font, g.guiWidth(), g.guiHeight());
		}
		drawLockOn(g, font, g.guiWidth(), g.guiHeight());
		ClientImpact.drawMarker(g, g.guiWidth(), g.guiHeight());
		ClientImpact.drawKokusen(g, font, g.guiWidth(), g.guiHeight());
		drawDomainOverlay(g, font, player, g.guiWidth(), g.guiHeight());
		drawXpBar(g, font, g.guiWidth(), g.guiHeight(), dt);
		int gw = g.guiWidth();
		int gh = g.guiHeight();
		float hs = ClientConfig.hudScaleF();
		boolean scaled = hs != 1f;
		if (scaled) {
			// Slots escalados a partir do canto inferior direito, que fica parado.
			g.pose().pushPose();
			g.pose().translate(gw, gh, 0f);
			g.pose().scale(hs, hs, 1f);
			g.pose().translate(-gw, -gh, 0f);
		}
		drawSlots(g, font, gw, gh, delta.getGameTimeDeltaPartialTick(false));
		if (scaled) {
			g.pose().popPose();
		}
		TechMarkers.drawLockMarks(g, font, gw / 2, 26);
	}

	private void drawLeftBlock() {
		GuiGraphics g = lbG;
		Font font = lbFont;
		LocalPlayer player = lbPlayer;
		float dt = lbDt;
		Minecraft mc = Minecraft.getInstance();
		boolean anime = ClientConfig.anime();
		float hs = ClientConfig.hudScaleF();
		boolean scaled = hs != 1f;
		if (scaled) {
			g.pose().pushPose();
			g.pose().scale(hs, hs, 1f);
		}
		boolean hurtable = mc.gameMode != null && mc.gameMode.canHurtPlayer();
		int y;
		if (anime) {
			// Estilo novo (tinta / anime): carimbo hanko com o nível e barras de pincel à direita.
			drawHanko(g, font);
			curX = X + 34;
			y = Y + 2;
		} else {
			int blockH = 10 + (hurtable ? HP_H + GAP + ST_H + GAP : 0) + (ClientSorcererState.ceUnlocked() ? CE_H + GAP : 0);
			drawBackdrop(g, blockH);
			y = Y;
			drawLevel(g, font, y);
			y += 10;
			curX = X;
		}

		if (hurtable) {
			curW = BAR_W;
			drawHealth(g, font, player, y, dt);
			y += HP_H + GAP;
		}
		if (ClientSorcererState.ceUnlocked()) {
			curW = anime ? BAR_W - 10 : BAR_W;
			drawEnergy(g, font, y, dt);
			y += CE_H + GAP;
		}
		if (hurtable) {
			curW = anime ? BAR_W - 26 : BAR_W;
			drawStamina(g, font, y, dt);
			y += ST_H + GAP;
		}
		if (anime) {
			y = Math.max(y + 2, Y + 38);
		}
		drawTags(g, font, y);
		if (scaled) {
			g.pose().popPose();
		}
	}

	/**
	 * HUD some fora de combate: com vida, EA e estamina cheias, sem alvo travado, sem Reforço e sem dano por
	 * 3 s, o bloco esquerdo vai a 35% de opacidade. Qualquer mudança volta a 100% rapidamente.
	 */
	private void updateHudAlpha(LocalPlayer player, float dt) {
		long now = Util.getMillis();
		boolean calm = player.getHealth() >= player.getMaxHealth()
				&& ClientSorcererState.energy >= ClientSorcererState.maxEnergy
				&& ClientSorcererState.stamina >= ClientSorcererState.maxStamina
				&& LockOn.target() == null
				&& !ClientSorcererState.has(EnergyLogic.STATE_REINFORCING)
				&& player.hurtTime == 0;
		if (!calm || !ClientConfig.autoHide || Minecraft.getInstance().screen instanceof ClientSettingsScreen) {
			lastCombatMs = now;
		}
		float target = now - lastCombatMs > 3000L ? 0.35f : 1f;
		float rate = target > hudAlpha ? 0.5f : 0.04f;
		hudAlpha += (target - hudAlpha) * Math.min(1f, dt * rate);
	}

	/** Slots de técnica com recarga em varredura radial, custo e maestria. */
	private void drawSlots(GuiGraphics g, Font font, int w, int h, float partial) {
		boolean unlocked = ClientSorcererState.ceUnlocked();
		int total = BOXES * SLOT + (BOXES - 1) * SLOT_GAP + SLOT_SEPARATOR;
		int x = w - 6 - total;
		int y = h - 8 - SLOT_H;
		if (x < w / 2 + 91 + 4) {
			// Tela estreita: sobe acima da barra de fome para não cobrir a hotbar.
			y -= 44;
		}
		for (int b = 0; b < BOXES; b++) {
			int bx = x + b * (SLOT + SLOT_GAP) + (b >= 2 ? SLOT_SEPARATOR : 0);
			int tech;
			KeyMapping key;
			if (b == 0) {
				tech = Techniques.REINFORCE;
				key = SorcererKeys.REINFORCE;
			} else if (b == 1) {
				tech = Techniques.DODGE;
				key = SorcererKeys.DODGE;
			} else {
				tech = ClientSorcererState.slotAt(b - 2);
				key = SorcererKeys.SLOTS[b - 2];
			}
			// Antes de despertar a energia só a esquiva e as habilidades físicas de Corpo Restringido existem.
			boolean restrictedPhys = ClientSorcererState.race == com.sorcerersandcurses.logic.Origins.RESTRICTED
					&& Techniques.isPhysicalSkillArt(tech);
			if (!unlocked && tech != Techniques.DODGE && !restrictedPhys) {
				continue;
			}
			drawSlot(g, font, b, bx, y, ClientSorcererState.knows(tech) ? tech : -1, key, partial);
		}
		if (unlocked) {
			int bar = ClientSorcererState.activeBar & 1;
			long nowMs = Util.getMillis();
			if (lastHudBar >= 0 && lastHudBar != bar) {
				barFlashUntilMs = nowMs + 350L;
			}
			lastHudBar = bar;
			boolean flashing = nowMs < barFlashUntilMs;
			int barX = x + 2 * (SLOT + SLOT_GAP) + SLOT_SEPARATOR;
			int barY = y - 11;
			int barBorder = flashing ? 0xFFFFFFFF : (bar == 0 ? Ui.CURSED_BLUE : Ui.GOLD);
			g.fill(barX, barY, barX + 58, barY + 9, flashing ? 0xE0262030 : 0xC00B0B10);
			Ui.border(g, barX, barY, 58, 9, barBorder);
			Ui.scaledText(g, font, BAR_LABELS[bar], barX + 3, barY + 2, 0.6f, bar == 0 ? 0xFF8FC8FF : Ui.GOLD, false);
			Ui.scaledText(g, font, SorcererKeys.SWITCH_BAR.getTranslatedKeyMessage(), barX + 16, barY + 2, 0.55f, Ui.TEXT_DIM, false);
			int otherBar = (bar + 1) & 1;
			int dotBaseX = barX + 35;
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				short ot = ClientSorcererState.slots[otherBar * Techniques.SLOT_COUNT + s];
				int dc;
				if (!Techniques.valid(ot) || !ClientSorcererState.knows(ot)) {
					dc = 0x703A2C36;
				} else if (ClientSorcererState.cooldownFraction(ot, partial) > 0f) {
					dc = 0xFF5A5262;
				} else {
					dc = otherBar == 0 ? 0xFF6CCBFF : Ui.GOLD;
				}
				g.fill(dotBaseX + s * 5, barY + 3, dotBaseX + s * 5 + 3, barY + 6, dc);
			}
			drawMasteryBar(g, font, x, barY - 11, total, nowMs);
		}
		// Talismãs dedicados à esquerda de R: Técnica Reversa (F) e Expansão de Domínio (B), somente após aprender.
		int leftSlotX = x - SLOT - SLOT_SEPARATOR;
		if (unlocked && com.sorcerersandcurses.logic.SkillTree.hasReverseTechnique(ClientSorcererState.mirror())) {
			drawReverseSlot(g, font, leftSlotX, y, partial);
			leftSlotX -= SLOT + SLOT_GAP;
		}
		if (unlocked && com.sorcerersandcurses.logic.SkillTree.hasDomainExpansion(ClientSorcererState.mirror())) {
			drawDomainSlot(g, font, leftSlotX, y, partial);
		}
		// Efeitos ativos em si mesmo, acima dos talismãs.
		TechMarkers.drawSelf(g, font, w - 6, y - 10);
	}

	/**
	 * Barra de Maestria (Fase 6B): nível da técnica inata (1..16) e progresso até o próximo, na cor da
	 * família. Texto refeito só quando o nível muda; ao subir de nível a moldura pisca.
	 */
	private void drawMasteryBar(GuiGraphics g, Font font, int x, int y, int mw, long nowMs) {
		int innate = ClientSorcererState.innate;
		if (!Origins.hasInnate(innate)) {
			return;
		}
		int xp = ClientSorcererState.masteryXp[Techniques.innateTech(innate, 0)];
		int lvl = com.sorcerersandcurses.logic.TechniqueTree.level(xp);
		boolean maxed = lvl >= com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL;
		if (lvl != cachedMasteryLevel || innate != cachedMasteryInnate) {
			if (innate == cachedMasteryInnate && lvl > cachedMasteryLevel) {
				masteryFlashUntilMs = nowMs + 700L;
			}
			cachedMasteryLevel = lvl;
			cachedMasteryInnate = innate;
			masteryText = maxed ? Component.translatable("hud.sorcerers.mastery_max")
					: Component.translatable("hud.sorcerers.mastery", TECH_LEVEL_LABELS[lvl]);
		}
		int family = TechMarkers.familyColor(innate);
		boolean flash = nowMs < masteryFlashUntilMs;
		g.fill(x, y, x + mw, y + 9, flash ? 0xE0262030 : 0xC00B0B10);
		Ui.border(g, x, y, mw, 9, flash ? 0xFFFFFFFF : Ui.alpha(family, 0xC0));
		Ui.scaledText(g, font, masteryText, x + 3, y + 2, 0.55f, maxed ? Ui.GOLD : 0xFFEAE4DC, false);
		int bx = x + 50;
		int bw = mw - 53;
		g.fill(bx, y + 3, bx + bw, y + 6, 0xFF1A141E);
		float prog = maxed ? 1f : com.sorcerersandcurses.logic.TechniqueTree.progress(xp);
		int fw = Math.round(bw * prog);
		if (fw > 0) {
			g.fillGradient(bx, y + 3, bx + fw, y + 6, Ui.lerpColor(family, 0xFFFFFFFF, 0.35f), family);
			if (!maxed) {
				shine(g, bx - 1, y + 2, 5, fw, nowMs, 3600L, 900L);
			}
		}
	}

	/** Talismã dedicado da Técnica Reversa (F): pulsa verde-dourado ao canalizar, mostra maestria e recarga do Pulso. */
	private void drawReverseSlot(GuiGraphics g, Font font, int x, int y, float partial) {
		g.fill(x + 2, y + 2, x + SLOT + 2, y + SLOT_H + 2, 0x70000000);
		boolean active = ClientSorcererState.has(EnergyLogic.STATE_RCT);
		boolean affordable = ClientSorcererState.energy >= 200;
		int seal = TechMarkers.color(Techniques.REVERSE_TECHNIQUE);
		long now = Util.getMillis();
		if (active) {
			float pulse = (Mth.sin(now / 120f) + 1f) * 0.5f;
			int glow = Ui.alpha(seal, 0x70 + Math.round(pulse * 0x88));
			Ui.border(g, x - 2, y - 2, SLOT + 4, SLOT_H + 4, glow);
			Ui.border(g, x - 1, y - 1, SLOT + 2, SLOT_H + 2, Ui.alpha(glow, 0xFF));
		}
		slotFace(g, x, y, affordable, seal);
		if (affordable) {
			TechIcons.draw(g, Techniques.REVERSE_TECHNIQUE, x + (SLOT - 16) / 2, y + 7, 16);
		} else {
			TechIcons.drawDim(g, Techniques.REVERSE_TECHNIQUE, x + (SLOT - 16) / 2, y + 7, 16, 0.45f);
		}
		Ui.scaledText(g, font, keyLabel(font, BOXES, SorcererKeys.REVERSE), x + 1.5f, y + 4.5f, 0.5f, keyInk(), false);
		String roman = Techniques.ROMAN[ClientSorcererState.masteryLevel(Techniques.REVERSE_TECHNIQUE) - 1];
		Ui.scaledText(g, font, roman, x + SLOT - 2 - font.width(roman) * 0.5f, y + 4.5f, 0.5f, romanInk(), false);
		float cd = ClientSorcererState.cooldownFraction(Techniques.REVERSE_TECHNIQUE, partial);
		if (cd > 0f) {
			int sq = SLOT - 2;
			sweep(g, x + 1, y + (SLOT_H - sq) / 2, sq, cd, 0xC00B0B10);
		}
		int barW = Math.round((SLOT - 2) * Techniques.masteryProgress(ClientSorcererState.masteryXp[Techniques.REVERSE_TECHNIQUE]));
		if (barW > 0) {
			g.fill(x + 1, y + SLOT_H - 2, x + 1 + barW, y + SLOT_H - 1, 0xFF38C984);
		}
	}

	/** Talismã dedicado da Expansão de Domínio (B): pulsa violeta enquanto ativa, mostra recarga e maestria. */
	private void drawDomainSlot(GuiGraphics g, Font font, int x, int y, float partial) {
		g.fill(x + 2, y + 2, x + SLOT + 2, y + SLOT_H + 2, 0x70000000);
		boolean active = ClientSorcererState.has(EnergyLogic.STATE_DOMAIN);
		int cost = com.sorcerersandcurses.logic.DomainLogic.cost(ClientSorcererState.mirror());
		boolean affordable = ClientSorcererState.energy >= cost && !ClientSorcererState.overloaded();
		int seal = TechMarkers.color(Techniques.DOMAIN_EXPANSION);
		long now = Util.getMillis();
		if (active) {
			float pulse = (Mth.sin(now / 120f) + 1f) * 0.5f;
			int glow = Ui.alpha(seal, 0x70 + Math.round(pulse * 0x88));
			Ui.border(g, x - 2, y - 2, SLOT + 4, SLOT_H + 4, glow);
			Ui.border(g, x - 1, y - 1, SLOT + 2, SLOT_H + 2, Ui.alpha(glow, 0xFF));
		}
		slotFace(g, x, y, affordable, seal);
		if (affordable) {
			TechIcons.draw(g, Techniques.DOMAIN_EXPANSION, x + (SLOT - 16) / 2, y + 7, 16);
		} else {
			TechIcons.drawDim(g, Techniques.DOMAIN_EXPANSION, x + (SLOT - 16) / 2, y + 7, 16, 0.45f);
		}
		Ui.scaledText(g, font, keyLabel(font, BOXES + 1, SorcererKeys.DOMAIN), x + 1.5f, y + 4.5f, 0.5f, keyInk(), false);
		String roman = Techniques.ROMAN[ClientSorcererState.masteryLevel(Techniques.DOMAIN_EXPANSION) - 1];
		Ui.scaledText(g, font, roman, x + SLOT - 2 - font.width(roman) * 0.5f, y + 4.5f, 0.5f, romanInk(), false);
		float cd = ClientSorcererState.cooldownFraction(Techniques.DOMAIN_EXPANSION, partial);
		if (cd > 0f) {
			int sq = SLOT - 2;
			sweep(g, x + 1, y + (SLOT_H - sq) / 2, sq, cd, 0xC00B0B10);
		}
		int barW = Math.round((SLOT - 2) * Techniques.masteryProgress(ClientSorcererState.masteryXp[Techniques.DOMAIN_EXPANSION]));
		if (barW > 0) {
			g.fill(x + 1, y + SLOT_H - 2, x + 1 + barW, y + SLOT_H - 1, 0xFFC56BFF);
		}
	}

	/** Clima atmosférico interno, barra de duração/Choque e banner dramático da Expansão de Domínio. */
	private void drawDomainOverlay(GuiGraphics g, Font font, LocalPlayer player, int w, int h) {
		int inside = ClientDomainState.domainContaining(player.getX(), player.getY(), player.getZ());
		if (inside >= 0) {
			int col = com.sorcerersandcurses.logic.DomainLogic.color(ClientDomainState.innate[inside]);
			// Tingimento atmosférico sutil para quem está dentro da cúpula
			g.fill(0, 0, w, h, Ui.alpha(col, 0x1E));
			int bw = 140;
			int bx = (w - bw) / 2;
			int by = 10;
			float sec = ClientDomainState.secondsLeft(inside);
			int tenths = Math.round(sec * 10f);
			if (tenths != cachedDomainTenths) {
				cachedDomainTenths = tenths;
				domainTimeText = (tenths / 10) + "." + (tenths % 10) + "s";
			}
			byte fam = ClientDomainState.innate[inside];
			Component title = Origins.hasInnate(fam) ? ClientDomainState.DOMAIN_NAMES[fam] : TAG_DOMAIN;
			g.fill(bx - 4, by - 2, bx + bw + 4, by + 20, 0xB80E0A16);
			Ui.border(g, bx - 4, by - 2, bw + 8, 22, col);
			g.drawCenteredString(font, title, w / 2, by, col);
			Ui.scaledText(g, font, domainTimeText, bx + bw - font.width(domainTimeText) * SMALL, by + 11, SMALL, 0xFFEAE4DC, true);
			if (ClientDomainState.clash[inside] != 0) {
				Ui.scaledText(g, font, TXT_DOMAIN_CLASH, bx, by + 11, SMALL, 0xFFFF7A5A, true);
			}
		}
		long now = Util.getMillis();
		if (now < ClientDomainState.bannerUntilMs) {
			long leftMs = ClientDomainState.bannerUntilMs - now;
			float alpha = leftMs > 2200L ? (2600L - leftMs) / 400f : (leftMs < 500L ? leftMs / 500f : 1f);
			int a = Mth.clamp(Math.round(alpha * 255f), 16, 255);
			int cy = h / 3 - 10;
			int col = Ui.alpha(ClientDomainState.bannerColor, a);
			if (ClientConfig.anime()) {
				HudStyle.banner(g, w / 2 - 110, cy - 4, 220, 30, a, ClientDomainState.bannerColor);
			} else {
				g.fill(w / 2 - 110, cy - 4, w / 2 + 110, cy + 26, (Math.round(alpha * 165f) << 24) | 0x0B0712);
				g.fill(w / 2 - 110, cy - 4, w / 2 + 110, cy - 3, col);
				g.fill(w / 2 - 110, cy + 25, w / 2 + 110, cy + 26, col);
			}
			float sw = font.width(TXT_DOMAIN_SUB) * SMALL;
			Ui.scaledText(g, font, TXT_DOMAIN_SUB, w / 2f - sw / 2f, cy, SMALL, Ui.alpha(0xDDD4E6, a), false);
			g.drawCenteredString(font, ClientDomainState.bannerTitle, w / 2, cy + 10, col);
		}
	}

	/**
	 * Slot como talismã (ofuda): papel com faixa e selo na cor da técnica, nome em tinta, tecla e
	 * maestria nos cantos, custo embaixo. Recarga em varredura radial por cima; ativo brilha.
	 */
	private void drawSlot(GuiGraphics g, Font font, int box, int x, int y, int tech, KeyMapping key, float partial) {
		g.fill(x + 2, y + 2, x + SLOT + 2, y + SLOT_H + 2, 0x70000000); // sombra
		if (tech < 0) {
			g.fill(x, y, x + SLOT, y + SLOT_H, 0x900B0B10);
			Ui.border(g, x, y, SLOT, SLOT_H, 0xFF3A2C36);
			Ui.scaledText(g, font, key.getTranslatedKeyMessage(), x + 2, y + 2, 0.5f, 0xFF6A6072, false);
			return;
		}
		boolean restrictedPhys = ClientSorcererState.race == com.sorcerersandcurses.logic.Origins.RESTRICTED
				&& Techniques.isPhysicalSkillArt(tech);
		int cost = restrictedPhys ? Techniques.physicalStaminaCost(tech) : Techniques.cost(ClientSorcererState.mirror(), tech);
		boolean affordable = restrictedPhys ? ClientSorcererState.stamina >= cost : ClientSorcererState.energy >= cost;
		boolean active = (tech == Techniques.REINFORCE && ClientSorcererState.has(EnergyLogic.STATE_REINFORCING))
				|| (tech == Techniques.DIVERGENT_FIST && ClientSorcererState.has(EnergyLogic.STATE_FIST_PRIMED))
				|| (tech == Techniques.SIMPLE_DOMAIN && ClientSorcererState.has(EnergyLogic.STATE_SIMPLE_DOMAIN));
		int seal = TechMarkers.color(tech);
		long now = Util.getMillis();

		if (key.isDown() && !active) {
			// Seleção: a tecla do slot está pressionada.
			Ui.border(g, x - 1, y - 1, SLOT + 2, SLOT_H + 2, 0xFFFFFFFF);
		}
		if (active) {
			// Aura em volta do talismã, pulsando.
			float pulse = (Mth.sin(now / 140f) + 1f) * 0.5f;
			int glow = Ui.alpha(tech == Techniques.REINFORCE ? CE_REIN_TOP : Ui.GOLD, 0x60 + Math.round(pulse * 0x80));
			Ui.border(g, x - 2, y - 2, SLOT + 4, SLOT_H + 4, glow);
			Ui.border(g, x - 1, y - 1, SLOT + 2, SLOT_H + 2, Ui.alpha(glow, 0xFF));
		}
		slotFace(g, x, y, affordable, seal);

		// Ícone da técnica no centro do talismã (apagado sem energia).
		if (affordable) {
			TechIcons.draw(g, tech, x + (SLOT - 16) / 2, y + 7, 16);
		} else {
			TechIcons.drawDim(g, tech, x + (SLOT - 16) / 2, y + 7, 16, 0.45f);
		}
		Ui.scaledText(g, font, keyLabel(font, box, key), x + 1.5f, y + 4.5f, 0.5f, keyInk(), false);
		int root = Techniques.masteryRoot(tech);
		boolean innate = Techniques.isInnate(tech);
		String roman = innate
				? TECH_LEVEL_LABELS[com.sorcerersandcurses.logic.TechniqueTree.level(ClientSorcererState.masteryXp[root])]
				: Techniques.ROMAN[ClientSorcererState.masteryLevel(tech) - 1];
		Ui.scaledText(g, font, roman, x + SLOT - 2 - font.width(roman) * 0.5f, y + 4.5f, 0.5f, romanInk(), false);

		// Varredura da recarga por cima do conteúdo (quadrado central do talismã).
		float cd = ClientSorcererState.cooldownFraction(tech, partial);
		if (cd > 0f) {
			wasCooling[box] = true;
		} else if (wasCooling[box]) {
			wasCooling[box] = false;
			readyUntilMs[box] = now + 450L;
		}
		if (now < readyUntilMs[box]) {
			// Slot pronto: contorno claro que se expande e some.
			float k = (readyUntilMs[box] - now) / 450f;
			int e = Math.round((1f - k) * 3f);
			Ui.border(g, x - 1 - e, y - 1 - e, SLOT + 2 + 2 * e, SLOT_H + 2 + 2 * e, Ui.alpha(0xFFFFFF, Math.round(k * 230f)));
		}
		if (cd > 0f) {
			int sq = SLOT - 2;
			sweep(g, x + 1, y + (SLOT_H - sq) / 2, sq, cd, 0xC00B0B10);
			// Segundos restantes (décimos abaixo de 10 s), em cache por slot.
			float left = cd * Techniques.cooldown(ClientSorcererState.mirror(), tech) / 20f;
			int shownCd = left < 10f ? -Math.max(1, (int) Math.ceil(left * 10f)) : (int) Math.ceil(left);
			if (cdText[box] == null || cachedCdShown[box] != shownCd) {
				cachedCdShown[box] = shownCd;
				cdText[box] = shownCd < 0 ? (-shownCd / 10) + "." + (-shownCd % 10) : Integer.toString(shownCd);
			}
			String ct = cdText[box];
			Ui.scaledText(g, font, ct, x + (SLOT - font.width(ct) * 0.6f) / 2f, y + 13, 0.6f, 0xFFFFFFFF, true);
		}

		// Barra de maestria / XP da técnica (1 px) na base do talismã.
		float progress = innate
				? com.sorcerersandcurses.logic.TechniqueTree.progress(ClientSorcererState.masteryXp[root])
				: Techniques.masteryProgress(ClientSorcererState.masteryXp[root]);
		int barW = Math.round((SLOT - 2) * progress);
		if (barW > 0) {
			g.fill(x + 1, y + SLOT_H - 2, x + 1 + barW, y + SLOT_H - 1, 0xFFC8102E);
		}

		// Custo embaixo do talismã: Estamina (amarelo) para Corpo Restringido ou EA (azul) para feiticeiros.
		if (cost > 0) {
			int shown = restrictedPhys ? cost : cost / 100;
			if (costText[box] == null || cachedCost[box] != shown) {
				cachedCost[box] = shown;
				costText[box] = Integer.toString(shown);
			}
			String text = costText[box];
			int costColor = affordable ? (restrictedPhys ? 0xFFE6C85A : 0xFF8FC8FF) : Ui.RED;
			Ui.scaledText(g, font, text, x + SLOT - 1 - font.width(text) * 0.5f, y + SLOT_H + 1, 0.5f, costColor, true);
		}
	}

	/**
	 * Setor escuro da recarga: cobre o ângulo de (1 − frac) × 360° até 360°, em sentido horário a partir do topo.
	 * Em cada coluna o setor é um trecho contínuo, então basta um fill por coluna (no máximo SLOT fills).
	 */
	private static void sweep(GuiGraphics g, int x, int y, int size, float frac, int color) {
		if (frac >= 0.999f) {
			g.fill(x, y, x + size, y + size, color);
			return;
		}
		double a = (1.0 - frac) * Math.PI * 2.0; // início do setor
		double tan = Math.tan(a);
		float half = size / 2f;
		for (int i = 0; i < size; i++) {
			double dx = i + 0.5 - half;
			int from;
			int to;
			if (dx > 0) {
				// Metade direita: ângulo cresce de cima (0°) para baixo (180°).
				if (a >= Math.PI) {
					continue;
				}
				double dy0 = -dx / tan;
				from = clampRow(Math.ceil(dy0 + half - 0.5), size);
				to = size;
			} else {
				// Metade esquerda: ângulo cresce de baixo (180°) para cima (360°).
				if (a <= Math.PI) {
					from = 0;
					to = size;
				} else {
					double dy0 = -dx / tan;
					from = 0;
					to = clampRow(Math.floor(dy0 + half - 0.5) + 1, size);
				}
			}
			if (to > from) {
				g.fill(x + i, y + from, x + i + 1, y + to, color);
			}
		}
	}

	private static int clampRow(double v, int size) {
		if (!(v > 0)) {
			return 0;
		}
		return v >= size ? size : (int) v;
	}

	/**
	 * Barra de XP do personagem, à esquerda da hotbar (deixando a vaga da mão secundária): nível, barra e
	 * quanto falta para o próximo. Textos refeitos só quando o nível ou o XP mudam. Em tela estreita,
	 * sobe para o lugar dos corações do vanilla (escondidos pelo mod).
	 */
	private void drawXpBar(GuiGraphics g, Font font, int w, int h, float dt) {
		int level = ClientSorcererState.level;
		int xp = ClientSorcererState.xp;
		if (level != cachedXpLevel || xp != cachedXp) {
			int gained = cachedXpLevel < 0 ? 0 : xpGained(cachedXpLevel, cachedXp, level, xp);
			boolean leveled = cachedXpLevel > 0 && level > cachedXpLevel;
			cachedXpLevel = level;
			cachedXp = xp;
			int need = com.sorcerersandcurses.logic.Progression.xpToNext(level);
			xpLevelText = Component.translatable("hud.sorcerers.xp_level", level).getString();
			xpLeftText = need <= 0 ? Component.translatable("hud.sorcerers.xp_max").getString()
					: Component.translatable("hud.sorcerers.xp_left", Math.max(0, need - xp)).getString();
			xpFrac = need <= 0 ? 1f : Mth.clamp(xp / (float) need, 0f, 1f);
			if (leveled) {
				xpWrap = true; // enche até o fim, pisca e recomeça
			} else if (shownXpFrac < 0f || xpFrac < shownXpFrac) {
				shownXpFrac = xpFrac; // entrou agora ou perdeu XP (comando): sem animar para trás
			}
			if (gained > 0) {
				gainTotal = gainAge < GAIN_MERGE_TICKS ? gainTotal + gained : gained;
				gainAge = 0f;
				gainText = Component.translatable("hud.sorcerers.xp_gain", gainTotal).getString();
			}
		}
		float target = xpWrap ? 1f : xpFrac;
		shownXpFrac += (target - shownXpFrac) * Math.min(1f, dt * 0.2f);
		if (xpWrap && shownXpFrac > 0.985f) {
			xpWrap = false;
			shownXpFrac = 0f;
			levelFlash = LEVEL_FLASH_TICKS;
		}
		gainAge += dt;
		levelFlash = Math.max(0f, levelFlash - dt);
		int right = w / 2 - 91 - 32;
		int x = right - XP_W;
		int y = h - 21;
		if (x < 4) {
			x = w / 2 - 91;
			y = h - 41;
		}
		// Fundo de tinta atrás do bloco.
		if (!ClientConfig.anime()) {
			g.fill(x - 4, y - 2, x + XP_W + 6, y + 19, 0x900B0B10);
		}
		Ui.brush(g, x - 2, y + 18, XP_W - 6, 1, 0xC0C8102E, 7);
		Ui.diamond(g, x + 2, y + 4, 2, Ui.GOLD);
		float flash = levelFlash / LEVEL_FLASH_TICKS;
		if (flash > 0f) {
			// O número do nível pulsa ao subir.
			float scale = 1f + 0.35f * flash * (float) Math.abs(Math.sin(flash * Math.PI * 2));
			g.pose().pushPose();
			g.pose().translate(x + 7, y + 4, 0);
			g.pose().scale(scale, scale, 1f);
			g.drawString(font, xpLevelText, 0, -4, 0xFFFFF2C0, true);
			g.pose().popPose();
		} else {
			g.drawString(font, xpLevelText, x + 7, y, Ui.GOLD, true);
		}
		float lw = font.width(xpLeftText) * SMALL;
		Ui.scaledText(g, font, xpLeftText, x + XP_W - lw, y + 1.5f, SMALL, Ui.TEXT_DIM, true);
		int by = y + 11;
		if (ClientConfig.anime()) {
			barFrame(g, font, 3, x, by, XP_W, XP_H, Ui.BORDER_LIGHT);
		} else {
			frame(g, x, by, XP_W, XP_H, 0xFF5A4630);
		}
		int fillW = Math.round((XP_W - 2) * shownXpFrac);
		if (fillW > 0) {
			slant(g, x, by, XP_H, 1, XP_H - 1, 1, 1 + fillW, XP_TOP, XP_BOTTOM);
		}
		// Brilho na ponta enquanto a barra anda.
		if (Math.abs(target - shownXpFrac) > 0.002f || gainAge < GAIN_MERGE_TICKS) {
			int tip = x + 1 + fillW;
			int a = (int) (110 + 80 * Math.sin(gainAge * 0.5f));
			g.fill(tip - 3, by - 1, tip + 2, by + XP_H + 1, (a / 3) << 24 | 0xFFE08A);
			g.fill(tip - 1, by, tip + 1, by + XP_H, a << 24 | 0xFFF6D0);
		}
		if (flash > 0f) {
			g.fill(x + 1, by + 1, x + XP_W - 1, by + XP_H - 1, ((int) (150 * flash)) << 24 | 0xFFFFFF);
		}
		drawFortuneBoost(g, font, x, y - 24);
		// "+N XP" logo acima da barra: sobe e some.
		if (gainAge < GAIN_LIFE_TICKS && !gainText.isEmpty()) {
			float t = gainAge / GAIN_LIFE_TICKS;
			int alpha = Math.max(8, (int) (255 * (t < 0.4f ? 1f : 1f - (t - 0.4f) / 0.6f)));
			float rise = 10f * t;
			int tw = font.width(gainText);
			g.pose().pushPose();
			g.pose().translate(0, -rise, 0);
			g.drawString(font, gainText, x + XP_W / 2 - tw / 2, y - 11, alpha << 24 | 0x7CF29A, true);
			g.pose().popPose();
		}
	}

	/** XP ganho entre duas leituras (atravessa níveis). Negativo ou zero: nada a mostrar. */
	static int xpGained(int fromLevel, int fromXp, int toLevel, int toXp) {
		if (toLevel == fromLevel) {
			return toXp - fromXp;
		}
		if (toLevel < fromLevel) {
			return 0;
		}
		long sum = com.sorcerersandcurses.logic.Progression.xpToNext(fromLevel) - (long) fromXp;
		for (int l = fromLevel + 1; l < toLevel; l++) {
			sum += com.sorcerersandcurses.logic.Progression.xpToNext(l);
		}
		sum += toXp;
		return (int) Math.min(Integer.MAX_VALUE, Math.max(0, sum));
	}

	private void drawLevel(GuiGraphics g, Font font, int y) {
		int level = ClientSorcererState.level;
		int grade = ClientSorcererState.grade;
		if (level != cachedLevel || grade != cachedGrade) {
			cachedLevel = level;
			cachedGrade = grade;
			levelText = Component.translatable("hud.sorcerers.level", level,
					Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(grade)]));
		}
		Ui.diamond(g, X + 3, y + 4, 3, Ui.CRIMSON);
		g.drawString(font, levelText, X + 9, y, Ui.TEXT, true);
	}

	/**
	 * Aura do reforço em primeira pessoa: energia nas bordas da tela, pulsando, em duas camadas que
	 * respiram em ritmos diferentes. Centro livre para a mira. Render aditivo; sem alocação.
	 */
	private static void drawAuraVignette(GuiGraphics g, int flags, float age) {
		int w = g.guiWidth();
		int h = g.guiHeight();
		int tone = AuraRender.tone(flags);
		float r = tone == AuraRender.TONE_RED ? 1f : tone == AuraRender.TONE_PURPLE ? 0.62f : 0.33f;
		float gr = tone == AuraRender.TONE_RED ? 0.30f : tone == AuraRender.TONE_PURPLE ? 0.28f : 0.68f;
		float b = tone == AuraRender.TONE_RED ? 0.24f : 1f;
		float pulse = 0.5f + 0.5f * Mth.sin(age * 0.22f);
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		RenderSystem.depthMask(false);
		g.setColor(r, gr, b, 0.38f + 0.14f * pulse);
		g.blit(AURA_VIGNETTE, 0, 0, w, h, 0f, 0f, 256, 256, 256, 256);
		// Segunda camada: um pouco maior e espelhada, desencontrada da primeira, para a borda "tremular".
		float s = 1.04f + 0.03f * Mth.sin(age * 0.37f + 1.3f);
		g.pose().pushPose();
		g.pose().translate(w / 2f, h / 2f, 0f);
		g.pose().scale(-s, s, 1f);
		g.pose().translate(-w / 2f, -h / 2f, 0f);
		g.setColor(r, gr, b, 0.22f + 0.12f * (1f - pulse));
		g.blit(AURA_VIGNETTE, 0, 0, w, h, 0f, 0f, 256, 256, 256, 256);
		g.pose().popPose();
		g.setColor(1f, 1f, 1f, 1f);
		RenderSystem.depthMask(true);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
	}

	private void drawHealth(GuiGraphics g, Font font, LocalPlayer player, int y, float dt) {
		float max = Math.max(1f, player.getMaxHealth());
		float health = Mth.clamp(player.getHealth(), 0f, max);
		long now = Util.getMillis();

		// Barra principal acompanha rápido; o "rastro" vermelho escuro espera um instante e desce devagar.
		if (shownHealth < 0f) {
			shownHealth = trailHealth = lastHealth = health;
		}
		if (health < lastHealth - 0.01f) {
			// Dano novo: o rastro começa de onde a barra estava e espera só um instante.
			if (trailHealth < shownHealth) {
				trailHealth = shownHealth;
			}
			trailHoldUntil = now + TRAIL_HOLD_MS;
		}
		lastHealth = health;
		shownHealth += (health - shownHealth) * Math.min(1f, dt * 0.6f);
		if (Math.abs(health - shownHealth) < 0.02f) {
			shownHealth = health;
		}
		if (now > trailHoldUntil) {
			// Desce a uma velocidade mínima (8% da vida máxima por tick) além do amortecimento, para não "pendurar".
			float step = Math.max((trailHealth - shownHealth) * Math.min(1f, dt * 0.5f), max * 0.08f * dt);
			trailHealth = Math.max(shownHealth, trailHealth - step);
		}
		if (trailHealth < shownHealth) {
			trailHealth = shownHealth;
		}

		int top;
		int bottom;
		if (player.hasEffect(MobEffects.WITHER)) {
			top = HP_WITHER_TOP;
			bottom = HP_WITHER_BOTTOM;
		} else if (player.hasEffect(MobEffects.POISON)) {
			top = HP_POISON_TOP;
			bottom = HP_POISON_BOTTOM;
		} else if (player.isFullyFrozen()) {
			top = HP_FROZEN_TOP;
			bottom = HP_FROZEN_BOTTOM;
		} else if (ClientConfig.colorblind) {
			top = CB_HP_TOP;
			bottom = CB_HP_BOTTOM;
		} else {
			top = HP_TOP;
			bottom = HP_BOTTOM;
		}

		int x = curX;
		int border = Ui.BORDER_LIGHT;
		if (health / max <= 0.25f) {
			// Vida baixa: borda pulsa em vermelho.
			float pulse = (Mth.sin(now / 160f) + 1f) * 0.5f;
			border = Ui.lerpColor(Ui.BORDER_LIGHT, Ui.RED, pulse);
		}
		barFrame(g, font, KANJI_HP, x, y, curW, HP_H, border);
		int inner = curW - 2;
		int trailW = Math.round(trailHealth / max * inner);
		int fillW = Math.round(shownHealth / max * inner);
		if (trailW > fillW) {
			int trailC = ClientConfig.colorblind ? CB_TRAIL : HP_TRAIL;
			slant(g, x, y, HP_H, 1, HP_H - 1, 1 + fillW, 1 + trailW, trailC, trailC);
		}
		if (fillW > 0) {
			slant(g, x, y, HP_H, 1, HP_H - 1, 1, 1 + fillW, top, bottom);
			slant(g, x, y, HP_H, 1, 2, 1, 1 + fillW, 0x40FFFFFF, 0x40FFFFFF); // brilho
			shine(g, x, y, HP_H, fillW, now, 4200L, 0L);
		}
		float absorption = player.getAbsorptionAmount();
		if (absorption > 0f) {
			int absW = Math.min(inner, Math.round(absorption / max * inner));
			slant(g, x, y, HP_H, HP_H - 3, HP_H - 1, 1, 1 + absW, HP_ABSORB, HP_ABSORB);
		}

		int hp = Mth.ceil(health + absorption);
		int maxHp = Mth.ceil(max);
		int armor = player.getArmorValue();
		if (hp != cachedHp || maxHp != cachedMaxHp) {
			cachedHp = hp;
			cachedMaxHp = maxHp;
			hpText = hp + " / " + maxHp;
		}
		if (armor != cachedArmor) {
			cachedArmor = armor;
			armorText = armor > 0 ? "◈ " + armor : "";
		}
		float tx = x + curW + 4 + HP_H / 2;
		Ui.scaledText(g, font, hpText, tx, y + 2, SMALL, Ui.TEXT, true);
		if (!armorText.isEmpty()) {
			Ui.scaledText(g, font, armorText, tx + font.width(hpText) * SMALL + 5, y + 2, SMALL, 0xFFB8C4D8, true);
		}
	}

	private void drawEnergy(GuiGraphics g, Font font, int y, float dt) {
		int max = ClientSorcererState.maxEnergy;
		int energy = Math.min(ClientSorcererState.energy, max);
		ClientSorcererState.displayEnergy += (energy - ClientSorcererState.displayEnergy) * Math.min(1f, dt * 0.35f);
		if (ClientSorcererState.displayEnergy > max) {
			ClientSorcererState.displayEnergy = max;
		}

		boolean overloaded = ClientSorcererState.overloaded();
		boolean reinforcing = ClientSorcererState.has(EnergyLogic.STATE_REINFORCING);
		boolean curse = ClientSorcererState.race == Origins.AWAKENED_CURSE;
		int top = overloaded ? CE_OVER_TOP : reinforcing ? (curse ? CE_CURSE_REIN_TOP : CE_REIN_TOP) : curse ? CE_CURSE_TOP : CE_TOP;
		int bottom = overloaded ? CE_OVER_BOTTOM
				: reinforcing ? (curse ? CE_CURSE_REIN_BOTTOM : CE_REIN_BOTTOM) : curse ? CE_CURSE_BOTTOM : CE_BOTTOM;
		if (ClientConfig.colorblind && !overloaded) {
			top = CB_CE_TOP;
			bottom = CB_CE_BOTTOM;
		} else if (ClientConfig.anime() && !overloaded && !reinforcing && !curse) {
			top = ANIME_CE_TOP;
			bottom = ANIME_CE_BOTTOM;
		}

		int x = curX;
		long now = Util.getMillis();
		boolean full = energy >= max && max > 0;
		if (lastEnergyRaw >= 0 && energy < lastEnergyRaw - Math.max(1, max / 100)) {
			spendFlashUntilMs = now + 260L;
		}
		lastEnergyRaw = energy;
		boolean spendFlash = now < spendFlashUntilMs;
		int border = overloaded ? CE_OVER_BOTTOM : spendFlash ? 0xFFE6F6FF : Ui.BORDER_LIGHT;
		boolean low = ClientConfig.lowEnergyAlert && !overloaded && max > 0 && energy * 5 < max;
		if (low && !spendFlash) {
			float pulse = (Mth.sin(now / 150f) + 1f) * 0.5f;
			border = Ui.lerpColor(Ui.BORDER_LIGHT, Ui.RED, pulse);
		}
		if (full && !overloaded) {
			// Energia cheia: a moldura pulsa em azul amaldiçoado e solta um halo.
			float pulse = (Mth.sin(now / 260f) + 1f) * 0.5f;
			border = Ui.lerpColor(Ui.CURSED_VIOLET, Ui.CURSED_BLUE, pulse);
			slant(g, x - 2, y - 2, CE_H + 4, 0, CE_H + 4, 0, curW + 4, Ui.alpha(Ui.CURSED_BLUE, Math.round(0x18 + pulse * 0x38)),
					Ui.alpha(Ui.CURSED_VIOLET, Math.round(0x18 + pulse * 0x38)));
		}
		barFrame(g, font, KANJI_CE, x, y, curW, CE_H, border);
		int inner = curW - 2;
		int shownW = Mth.clamp(Math.round(ClientSorcererState.displayEnergy / max * inner), 0, inner);
		int realW = Mth.clamp(Math.round((float) energy / max * inner), 0, inner);
		// Gastando: a parte cheia já mostra o valor real e o trecho gasto brilha e encolhe (rastro claro).
		int fillW = Math.min(shownW, realW);
		ceTrail = trail(ceTrail, energy, max, dt, now, true);
		int trailW = Mth.clamp(Math.round(ceTrail / max * inner), 0, inner);
		if (trailW > realW) {
			// Rastro no tom escuro da própria barra; clareia no instante do gasto.
			int dark = Ui.lerpColor(bottom, 0xFF000000, 0.55f);
			slant(g, x, y, CE_H, 1, CE_H - 1, 1 + realW, 1 + trailW, spendFlash ? 0xFFE6F6FF : dark, dark);
		}
		if (fillW > 0) {
			slant(g, x, y, CE_H, 1, CE_H - 1, 1, 1 + fillW, top, bottom);
			// Idle: a energia "respira" (brilho pulsando) e um reflexo atravessa a barra.
			float breath = ClientConfig.reduceMotion ? 0.5f : (Mth.sin(now / 520f) + 1f) * 0.5f;
			int glowAlpha = 0x18 + Math.round(breath * 0x30);
			slant(g, x, y, CE_H, 1, 3, 1, 1 + fillW, (glowAlpha << 24) | 0xFFFFFF, (glowAlpha << 24) | 0xFFFFFF);
			shine(g, x, y, CE_H, fillW, now, 3100L, 1300L);
		}
		// Segmentos a cada 10% da reserva (1 px escuro sobre a parte cheia).
		for (int s = 1; s < 10; s++) {
			int sx = 1 + inner * s / 10;
			if (sx < 1 + Math.max(fillW, shownW)) {
				slant(g, x, y, CE_H, 1, CE_H - 1, sx, sx + 1, 0x55000000, 0x55000000);
			}
		}
		// Marca dos 80%: gastar além disso em 10 s causa Sobrecarga.
		int mark = 1 + inner * EnergyLogic.OVERLOAD_THRESHOLD_PERCENT / 100;
		slant(g, x, y, CE_H, 1, CE_H - 1, mark, mark + 1, 0xCCFFFFFF, 0xCCFFFFFF);

		int shown = energy / 100;
		int shownMax = max / 100;
		if (shown != cachedCe || shownMax != cachedMaxCe) {
			cachedCe = shown;
			cachedMaxCe = shownMax;
			ceText = shown + " / " + shownMax;
		}
		Ui.scaledText(g, font, ceText, x + curW + 4 + CE_H / 2, y + 1, SMALL, overloaded || low ? Ui.RED : 0xFFA9C4FF, true);
	}

	private void drawTags(GuiGraphics g, Font font, int y) {
		float x = X;
		if (ClientSorcererState.ceUnlocked() && ClientSorcererState.has(EnergyLogic.STATE_REINFORCING)) {
			// "+N" dourado: total de pontos que o reforço soma em FOR, RES e AGI.
			int total = ClientSorcererState.reinforceAttrBonus() * 3;
			if (total != cachedReinforceBonus) {
				cachedReinforceBonus = total;
				reinforceBonusText = "+" + total;
			}
			x = tag(g, font, TAG_REINFORCE, reinforceBonusText, x, y, CE_REIN_BOTTOM);
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_RCT_BURNOUT)) {
			x = tag(g, font, TAG_RCT_BURNOUT, x, y, 0xFFE6B84A);
		} else if (ClientSorcererState.has(EnergyLogic.STATE_RCT)) {
			x = tag(g, font, TAG_RCT, x, y, 0xFF42C984);
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_SIMPLE_DOMAIN)) {
			x = tag(g, font, TAG_SIMPLE_DOMAIN, x, y, 0xFF56BFE6);
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_DOMAIN)) {
			x = tag(g, font, TAG_DOMAIN, x, y, 0xFFB05AE6);
		}
		if (ClientSorcererState.blocking()) {
			x = tag(g, font, TAG_BLOCK, x, y, 0xFF8A9BB8);
		}
		if (ClientSorcererState.guardBroken()) {
			x = tag(g, font, TAG_GUARD_BROKEN, x, y, ST_BROKEN_BOTTOM);
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_CONCENTRATING)) {
			x = tag(g, font, TAG_CONCENTRATE, x, y, 0xFF7A5BD6);
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_FOCUS)) {
			x = tag(g, font, TAG_FOCUS, x, y, 0xFFE5484D);
		}
		if (ClientSorcererState.has(EnergyLogic.STATE_FIST_PRIMED)) {
			x = tag(g, font, TAG_FIST, x, y, 0xFFC9A227);
		}
		if (ClientSorcererState.overloaded()) {
			tag(g, font, TAG_OVERLOAD, x, y, CE_OVER_BOTTOM);
		}
	}

	/** Etiqueta pequena colorida. Retorna o x para a próxima. */
	private static float tag(GuiGraphics g, Font font, Component text, float x, int y, int color) {
		return tag(g, font, text, null, x, y, color);
	}

	/** Etiqueta com um número dourado opcional depois do texto. */
	private static float tag(GuiGraphics g, Font font, Component text, String gold, float x, int y, int color) {
		float textW = font.width(text) * SMALL;
		float goldW = gold != null ? font.width(gold) * SMALL + 3 : 0;
		int w = Math.round(textW + goldW) + 6;
		int ix = Math.round(x);
		Ui.cutRect(g, ix, y, w, 9, 2, (color & 0x00FFFFFF) | 0xC0000000);
		g.fill(ix, y + 2, ix + 2, y + 9, Ui.CRIMSON);
		Ui.scaledText(g, font, text, ix + 3.5f, y + 2, SMALL, 0xFFFFFFFF, false);
		if (gold != null) {
			Ui.scaledText(g, font, gold, ix + 3.5f + textW + 3, y + 2, SMALL, Ui.GOLD, true);
		}
		return x + w + 3;
	}

	/** Barra de estamina, abaixo da EA, na mesma linguagem visual. Vermelha com a guarda quebrada. */
	private void drawStamina(GuiGraphics g, Font font, int y, float dt) {
		int max = Math.max(1, ClientSorcererState.maxStamina);
		int value = Math.min(ClientSorcererState.stamina, max);
		ClientSorcererState.displayStamina += (value - ClientSorcererState.displayStamina) * Math.min(1f, dt * 0.5f);
		boolean broken = ClientSorcererState.guardBroken();
		int x = curX;
		int border = Ui.BORDER_LIGHT;
		if (broken) {
			float pulse = (Mth.sin(Util.getMillis() / 140f) + 1f) * 0.5f;
			border = Ui.lerpColor(Ui.BORDER_LIGHT, Ui.RED, pulse);
		}
		barFrame(g, font, KANJI_ST, x, y, curW, ST_H, border);
		int inner = curW - 2;
		int stTop = broken ? ST_BROKEN_TOP : ClientConfig.colorblind ? CB_ST_TOP : ST_TOP;
		int stBottom = broken ? ST_BROKEN_BOTTOM : ClientConfig.colorblind ? CB_ST_BOTTOM : ST_BOTTOM;
		int realW = Mth.clamp(Math.round((float) value / max * inner), 0, inner);
		int fillW = Math.min(realW, Mth.clamp(Math.round(ClientSorcererState.displayStamina / max * inner), 0, inner));
		stTrail = trail(stTrail, value, max, dt, Util.getMillis(), false);
		int trailW = Mth.clamp(Math.round(stTrail / max * inner), 0, inner);
		if (trailW > fillW) {
			int dark = Ui.lerpColor(stBottom, 0xFF000000, 0.55f);
			slant(g, x, y, ST_H, 1, ST_H - 1, 1 + fillW, 1 + trailW, dark, dark);
		}
		if (fillW > 0) {
			slant(g, x, y, ST_H, 1, ST_H - 1, 1, 1 + fillW, stTop, stBottom);
		}
		int shown = value / 100;
		int shownMax = max / 100;
		if (shown != cachedStamina || shownMax != cachedMaxStamina) {
			cachedStamina = shown;
			cachedMaxStamina = shownMax;
			staminaText = shown + " / " + shownMax;
		}
		Ui.scaledText(g, font, staminaText, x + curW + 4 + ST_H / 2, y, SMALL, broken ? Ui.RED : 0xFFFFD98A, true);
	}

	/** Talismã da Fortuna ativo: ofuda pequeno (papel, faixas vermelhas, traço dourado) e "×2 MM:SS" em cache. */
	private static int fortuneShownSec = -1;
	private static String fortuneText = "";

	private static void drawFortuneBoost(GuiGraphics g, Font font, int x, int y) {
		int ticks = ClientSorcererState.xpBoostTicks;
		if (ticks <= 0) {
			fortuneShownSec = -1;
			return;
		}
		int sec = (ticks + 19) / 20;
		if (sec != fortuneShownSec) {
			fortuneShownSec = sec;
			fortuneText = sec >= 3600
					? "×2 " + (sec / 3600) + ":" + twoDigits((sec / 60) % 60) + ":" + twoDigits(sec % 60)
					: "×2 " + (sec / 60) + ":" + twoDigits(sec % 60);
		}
		float pulse = (Mth.sin(Util.getMillis() / 300f) + 1f) * 0.5f;
		g.fill(x - 1, y - 1, x + 8, y + 11, 0xFF3A2A1C);
		g.fill(x, y, x + 7, y + 10, 0xFFE6D3A8);
		g.fill(x, y, x + 7, y + 2, 0xFFA8262F);
		g.fill(x, y + 8, x + 7, y + 10, 0xFFA8262F);
		g.fill(x + 3, y + 2, x + 4, y + 8, Ui.lerpColor(0xFFC9A227, 0xFFFFE89A, pulse));
		g.fill(x + 2, y + 4, x + 5, y + 5, Ui.lerpColor(0xFFC9A227, 0xFFFFE89A, pulse));
		Ui.scaledText(g, font, fortuneText, x + 11, y + 2, SMALL, 0xFFFFD65A, true);
	}

	private static String twoDigits(int v) {
		return v < 10 ? "0" + v : Integer.toString(v);
	}

	/** Janela de Impacto Ressonante (Kokusen): anel pulsante negro-carmesim em volta da mira. */
	private static final Component TXT_KOKUSEN = Component.translatable("hud.sorcerers.kokusen_window");

	private static void drawImpactWindow(GuiGraphics g, Font font, int w, int h) {
		int cx = HudAnchor.crossX(w);
		int cy = HudAnchor.crossY(h);
		float pulse = (Mth.sin(Util.getMillis() / 45f) + 1f) * 0.5f;
		int crimson = Ui.lerpColor(0xFFE01830, 0xFFFF5A5A, pulse);
		for (int i = 0; i < RING_POINTS; i++) {
			int px = cx + RING_X[i] * 16 / 10;
			int py = cy + RING_Y[i] * 16 / 10;
			g.fill(px - 1, py - 1, px + 2, py + 2, (i & 1) == 0 ? 0xE00A060C : crimson);
		}
		int tw = font.width(TXT_KOKUSEN);
		Ui.scaledText(g, font, TXT_KOKUSEN, HudAnchor.centerX(w) - tw * 0.375f, cy + HudAnchor.ROW_KOKUSEN, 0.75f, crimson, true);
	}

	/** Preparação do ataque forte: arco que fecha em volta da mira. */
	private static void drawHeavyCharge(GuiGraphics g, int w, int h) {
		int cx = HudAnchor.crossX(w);
		int cy = HudAnchor.crossY(h);
		float pulse = (Mth.sin(Util.getMillis() / 60f) + 1f) * 0.5f;
		int color = Ui.lerpColor(0xFFFF8A3A, 0xFFFFE0A0, pulse);
		for (int i = 0; i < RING_POINTS; i++) {
			int px = cx + RING_X[i] * 14 / 10;
			int py = cy + RING_Y[i] * 14 / 10;
			// Ponto em cruz 3×3 centrado no pixel (um 2×2 ficaria meio pixel deslocado).
			g.fill(px - 1, py, px + 2, py + 1, color);
			g.fill(px, py - 1, px + 1, py + 2, color);
		}
	}

	/**
	 * Combo (só com o lock-on): golpes da sequência atual (L/F), acertos seguidos e o nome do combo
	 * quando ele fecha.
	 */
	private void drawCombo(GuiGraphics g, Font font, int cx, int y) {
		long now = ClientSorcererState.clientTick;
		boolean recent = now - ClientSorcererState.comboLastHitTick <= Combos.TIMEOUT;
		boolean fired = now - ClientSorcererState.comboFiredTick <= 30 && ClientSorcererState.comboFired >= 0;
		if (!recent && !fired) {
			return;
		}
		if (recent) {
			int len = ClientSorcererState.comboLength;
			int box = 9;
			int total = len * (box + 2) - 2;
			int x = cx - total / 2;
			for (int i = 0; i < len; i++) {
				boolean heavy = Combos.hitAt(ClientSorcererState.comboSeq, i) == Combos.HEAVY;
				int bx = x + i * (box + 2);
				g.fill(bx, y, bx + box, y + box, heavy ? 0xE0B4402A : 0xE0303A52);
				Ui.border(g, bx, y, box, box, heavy ? 0xFFFF8A3A : 0xFFB8C4D8);
				Component t = heavy ? TXT_HEAVY : TXT_LIGHT;
				Ui.scaledText(g, font, t, bx + (box - font.width(t) * 0.6f) / 2f + 0.5f, y + 2, 0.6f, 0xFFFFFFFF, false);
			}
			int hits = ClientSorcererState.comboHits;
			if (hits != cachedComboHits) {
				cachedComboHits = hits;
				comboHitsText = hits + "x";
			}
			if (hits > 1 && !ClientConfig.anime()) {
				Ui.scaledText(g, font, comboHitsText, cx + total / 2f + 4, y + 1, 0.75f, Ui.GOLD, true);
			}
		}
		if (fired) {
			Component name = COMBO_NAMES[ClientSorcererState.comboFired];
			float sc = 1.0f;
			float nw = font.width(name) * sc;
			Ui.scaledText(g, font, name, cx - nw / 2f, y + 12, sc, Ui.GOLD, true);
		}
	}

	/** Punho Divergente preparado: cantos dourados pulsando em volta da mira. */
	private static void drawFistReticle(GuiGraphics g, int w, int h) {
		int cx = HudAnchor.crossX(w);
		int cy = HudAnchor.crossY(h);
		float pulse = (Mth.sin(Util.getMillis() / 120f) + 1f) * 0.5f;
		int d = 13 + Math.round(pulse * 2);
		int color = Ui.lerpColor(0xFFC9A227, 0xFFFFF2A8, pulse);
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sy = -1; sy <= 1; sy += 2) {
				int px = cx + sx * d;
				int py = cy + sy * d;
				// Canto em L apontando para o centro.
				g.fill(Math.min(px, px - sx * 4), py, Math.max(px, px - sx * 4) + 1, py + 1, color);
				g.fill(px, Math.min(py, py - sy * 4), px + 1, Math.max(py, py - sy * 4) + 1, color);
			}
		}
	}

	/** Lock-on: losango vermelho em volta da mira, nome e vida do alvo logo abaixo. */
	private void drawLockOn(GuiGraphics g, Font font, int w, int h) {
		LivingEntity t = LockOn.target();
		if (t == null) {
			cachedLockTarget = null;
			return;
		}
		if (t != cachedLockTarget) {
			cachedLockTarget = t;
			lockName = t.getDisplayName();
		}
		int cx = HudAnchor.crossX(w);
		int cy = HudAnchor.crossY(h);
		float fcx = HudAnchor.centerX(w);
		int color = ClientConfig.anime() ? 0xFFF4F0E8 : 0xFFFF5A5A;
		int r = 7;
		for (int i = 0; i <= r; i++) {
			// Quatro lados do losango, 1 px cada passo.
			g.fill(cx - r + i, cy - i, cx - r + i + 1, cy - i + 1, color);
			g.fill(cx + r - i, cy - i, cx + r - i + 1, cy - i + 1, color);
			g.fill(cx - r + i, cy + i, cx - r + i + 1, cy + i + 1, color);
			g.fill(cx + r - i, cy + i, cx + r - i + 1, cy + i + 1, color);
		}
		int ty = cy + HudAnchor.ROW_LOCK;
		float nw = font.width(lockName) * SMALL;
		Ui.scaledText(g, font, lockName, fcx - nw / 2f, ty, SMALL, 0xFFFFD0D0, true);
		int comboY = ty + 10;
		// Barra de vida e Grau só aparecem no Lock-on após comprar "Leitura Vital" (árvore Controle e Leitura).
		if (com.sorcerersandcurses.logic.SkillTree.hasVitalSight(ClientSorcererState.mirror())) {
			int barW = 40;
			float frac = Mth.clamp(t.getHealth() / Math.max(1f, t.getMaxHealth()), 0f, 1f);
			int bx = cx - barW / 2;
			int by = ty + 8;
			if (ClientConfig.anime()) {
				inkStroke(g, bx, by, barW, 2, 9);
				g.fill(bx, by, bx + barW, by + 2, 0xFF1C161C);
			} else {
				g.fill(bx - 1, by - 1, bx + barW + 1, by + 3, BAR_BG);
			}
			g.fill(bx, by, bx + Math.round(barW * frac), by + 2, ClientConfig.colorblind ? CB_HP_TOP : 0xFFE5484D);
			byte mobGrade = ClientSorcererState.mobGrade(t.getId());
			comboY = by + 7;
			if (com.sorcerersandcurses.logic.MobGrades.valid(mobGrade)) {
				Component gLabel = LOCK_GRADE_LABELS[mobGrade];
				float gw = font.width(gLabel) * SMALL;
				Ui.scaledText(g, font, gLabel, fcx - gw / 2f, by + 5, SMALL, com.sorcerersandcurses.logic.MobGrades.color(mobGrade), true);
				comboY = by + 14;
			}
		} else {
			float hw = font.width(LOCK_VITAL_HINT) * SMALL;
			Ui.scaledText(g, font, LOCK_VITAL_HINT, fcx - hw / 2f, ty + 8, SMALL, 0xFF90889C, true);
			comboY = ty + 17;
		}
		drawCombo(g, font, cx, comboY);
	}

	/**
	 * Reflexo que atravessa a parte cheia da barra de tempos em tempos (idle). Três faixas de alfa
	 * crescente/decrescente, inclinadas como a barra; sem alocação.
	 */
	private static void shine(GuiGraphics g, int x, int y, int h, int fillW, long now, long period, long offset) {
		if (fillW < 6 || ClientConfig.reduceMotion) {
			return;
		}
		float p = ((now + offset) % period) / (float) period;
		final float sweep = 0.4f; // fração do período em que o reflexo está passando
		if (p > sweep) {
			return;
		}
		int band = 16;
		int center = 1 - band / 2 + Math.round(p / sweep * (fillW + band));
		strip(g, x, y, h, center - 8, center - 3, fillW, 0x14FFFFFF);
		strip(g, x, y, h, center - 3, center + 3, fillW, 0x38FFFFFF);
		strip(g, x, y, h, center + 3, center + 8, fillW, 0x14FFFFFF);
	}

	private static void strip(GuiGraphics g, int x, int y, int h, int from, int to, int fillW, int color) {
		int a = Math.max(from, 1);
		int b = Math.min(to, 1 + fillW);
		if (b > a) {
			slant(g, x, y, h, 1, h - 1, a, b, color, color);
		}
	}

	/** Deslocamento horizontal da linha {@code row} numa barra inclinada de altura {@code h}. */
	private static int lean(int h, int row) {
		return (h - 1 - row) / 2;
	}

	/**
	 * Preenche as linhas [rowFrom, rowTo) de uma barra inclinada, de {@code from} a {@code to} (relativos a x),
	 * com degradê vertical de {@code top} para {@code bottom}. Um fill por linha.
	 */
	private static void slant(GuiGraphics g, int x, int y, int h, int rowFrom, int rowTo, int from, int to, int top, int bottom) {
		int span = Math.max(1, h - 1);
		for (int r = rowFrom; r < rowTo; r++) {
			int o = lean(h, r);
			int c = top == bottom ? top : Ui.lerpColor(top, bottom, (float) r / span);
			g.fill(x + o + from, y + r, x + o + to, y + r + 1, c);
		}
	}

	/** Moldura inclinada: fundo tinta, borda de 1 px e miolo vazio, com um corte carmesim na ponta. */
	private static void frame(GuiGraphics g, int x, int y, int w, int h, int border) {
		for (int r = -1; r <= h; r++) {
			int o = lean(h, Math.max(0, Math.min(h - 1, r)));
			g.fill(x + o - 1, y + r, x + o + w + 1, y + r + 1, BAR_BG);
		}
		for (int r = 0; r < h; r++) {
			int o = lean(h, r);
			if (r == 0 || r == h - 1) {
				g.fill(x + o, y + r, x + o + w, y + r + 1, border);
			} else {
				g.fill(x + o, y + r, x + o + 1, y + r + 1, border);
				g.fill(x + o + 1, y + r, x + o + w - 1, y + r + 1, BAR_EMPTY);
				g.fill(x + o + w - 1, y + r, x + o + w, y + r + 1, border);
			}
		}
		g.fill(x + lean(h, 0) + w + 2, y, x + lean(h, 0) + w + 4, y + 2, Ui.CRIMSON);
	}

	/** Mancha de tinta atrás do bloco de barras (canto superior esquerdo), com um traço carmesim. */
	/**
	 * Rótulo da tecla que cabe no canto do talismã (metade da largura, escala 0,5). Teclas de várias palavras
	 * viram iniciais + última palavra ("Left Alt" → "LAlt"); se ainda não couber, corta. Em cache por caixa.
	 */
	private String keyLabel(Font font, int slot, KeyMapping key) {
		String src = key.saveString();
		if (src != keyLabelSrc[slot]) {
			keyLabelSrc[slot] = src;
			String text = key.getTranslatedKeyMessage().getString();
			int maxW = (SLOT - 9) * 2; // largura em pixels de fonte (escala 0,5)
			if (font.width(text) > maxW) {
				String[] words = text.split(" ");
				if (words.length > 1) {
					StringBuilder b = new StringBuilder();
					for (int i = 0; i < words.length - 1; i++) {
						if (!words[i].isEmpty()) {
							b.append(Character.toUpperCase(words[i].charAt(0)));
						}
					}
					text = b.append(words[words.length - 1]).toString();
				}
				while (text.length() > 1 && font.width(text) > maxW) {
					text = text.substring(0, text.length() - 1);
				}
			}
			keyLabel[slot] = text;
		}
		return keyLabel[slot];
	}

	/** Cor da tecla no canto do slot (tinta escura no papel; branca no estilo novo). */
	private static int keyInk() {
		return ClientConfig.anime() ? 0xFFE8E2D8 : 0xFF5A4A40;
	}

	private static int romanInk() {
		return ClientConfig.anime() ? Ui.GOLD : 0xFF9A6A10;
	}

	/**
	 * Fundo do slot. Clássico: talismã de papel com faixa do selo. Novo: placa de tinta preta com contorno
	 * branco de mangá, corte triangular na cor da técnica no canto e faixa fina embaixo.
	 */
	private static void slotFace(GuiGraphics g, int x, int y, boolean affordable, int seal) {
		if (ClientConfig.anime()) {
			g.fill(x, y, x + SLOT, y + SLOT_H, affordable ? 0xF2121016 : 0xF2262028);
			Ui.border(g, x, y, SLOT, SLOT_H, affordable ? 0xFFF4F0E8 : 0xFF6A6072);
			for (int i = 0; i < 6; i++) {
				g.fill(x + SLOT - 1 - (6 - i), y + 1 + i, x + SLOT - 1, y + 2 + i, seal);
			}
			g.fill(x + 1, y + SLOT_H - 3, x + SLOT - 1, y + SLOT_H - 2, seal);
			return;
		}
		g.fill(x, y, x + SLOT, y + SLOT_H, affordable ? Ui.PAPER : 0xFF9C9080);
		g.fill(x, y + SLOT_H - 2, x + SLOT, y + SLOT_H, Ui.PAPER_SHADE);
		g.fill(x + SLOT - 1, y, x + SLOT, y + SLOT_H, Ui.PAPER_SHADE);
		g.fill(x, y, x + SLOT, y + 3, seal);
		g.fill(x + SLOT / 2 - 1, y + 3, x + SLOT / 2 + 1, y + 5, Ui.SEAL_RED);
	}

	/**
	 * Moldura da barra. Clássico: moldura inclinada. Novo: pincelada de tinta preta com bordas irregulares e
	 * cauda afinando, trilho escuro, contorno de alerta (se a borda não for a padrão) e selo com o kanji
	 * (体 vida, 呪 energia, 気 estamina) à esquerda. Ruído fixo de {@link Ui#noise}: nada aleatório por quadro.
	 */
	private static void barFrame(GuiGraphics g, Font font, int kind, int x, int y, int w, int h, int border) {
		if (!ClientConfig.anime()) {
			frame(g, x, y, w, h, border);
			return;
		}
		inkStroke(g, x, y, w, h, kind * 17 + 5);
		slant(g, x, y, h, 0, h, 0, w, 0xFF1C161C, 0xFF0E0A0E);
		if (border != Ui.BORDER_LIGHT) {
			slant(g, x, y, h, 0, 1, 0, w, border, border);
			slant(g, x, y, h, h - 1, h, 0, w, border, border);
		}
		int cx = x - 8;
		int cy = y + h / 2;
		Ui.diamond(g, cx, cy, 7, 0xFFF4F0E8);
		Ui.diamond(g, cx, cy, 6, 0xFF0B0B10);
		String k = KANJI[kind];
		float kw = font.width(k) * 0.6f;
		Ui.scaledText(g, font, k, cx - kw / 2f + 0.5f, cy - 2.5f, 0.6f, border != Ui.BORDER_LIGHT ? border : KANJI_COLORS[kind], false);
	}

	/** Pincelada de tinta preta com bordas irregulares (ruído fixo) e cauda afinando à direita. */
	private static void inkStroke(GuiGraphics g, int x, int y, int w, int h, int seed) {
		int lean0 = (h - 1) / 4;
		for (int i = -4; i < w + 12; i += 2) {
			int taper = i > w ? (i - w) / 2 + 1 : i < 0 ? (-i) / 2 : 0;
			int t = y - 2 + (Ui.noise(i + seed) >> 1) + taper;
			int b = y + h + 2 - (Ui.noise(i * 3 + seed + 7) >> 1) - taper;
			if (b > t) {
				g.fill(x + lean0 + i, t, x + lean0 + i + 2, b, INK);
			}
		}
	}

	/**
	 * Carimbo hanko (estilo novo): quadrado vermelho levemente girado com o nível em branco, falhas de tinta
	 * fixas e o Grau embaixo. Textos refeitos só quando nível ou Grau mudam.
	 */
	private void drawHanko(GuiGraphics g, Font font) {
		int level = ClientSorcererState.level;
		int grade = ClientSorcererState.grade;
		if (level != cachedHankoLevel) {
			cachedHankoLevel = level;
			hankoLevel = Integer.toString(level);
		}
		if (grade != cachedHankoGrade) {
			cachedHankoGrade = grade;
			hankoGrade = Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(grade)]);
		}
		int s = 24;
		int half = s / 2;
		g.pose().pushPose();
		g.pose().translate(X + half, Y + half, 0f);
		g.pose().mulPose(Axis.ZP.rotationDegrees(-6f));
		g.fill(-half + 2, -half + 2, half + 2, half + 2, 0x90000000);
		g.fill(-half, -half, half, half, 0xFFC8102E);
		Ui.border(g, -half + 2, -half + 2, s - 4, s - 4, 0xFFF6D8D8);
		// Falhas do carimbo (fixas) na moldura interna.
		for (int i = 0; i < 6; i++) {
			int n = Ui.noise(i * 5 + 3);
			int fx = -half + 3 + i * 3 + (n & 1);
			int fy = (n & 2) == 0 ? -half + 2 : half - 3;
			g.fill(fx, fy, fx + 2, fy + 1, 0xFFC8102E);
		}
		float sc = hankoLevel.length() >= 3 ? 1.0f : 1.35f;
		float tw = font.width(hankoLevel) * sc;
		Ui.scaledText(g, font, hankoLevel, -tw / 2f + 0.5f, -3.5f * sc, sc, 0xFFFFFFFF, false);
		g.pose().popPose();
		Ui.scaledText(g, font, hankoGrade, X, Y + s + 4, 0.6f, 0xFFF4F0E8, true);
	}

	private static void drawBackdrop(GuiGraphics g, int blockH) {
		int w = BAR_W + 64;
		for (int r = -3; r < blockH + 2; r++) {
			int fade = Ui.noise(r + 11) * 3;
			int right = X + w - (r + 3) / 2 - fade;
			int a = r < 0 ? 0x40 : r > blockH - 2 ? 0x40 : 0x78;
			g.fill(0, Y + r, right, Y + r + 1, Ui.alpha(0xFF0B0B10, a));
		}
		Ui.brush(g, X - 2, Y + blockH + 2, BAR_W - 10, 2, 0xC0C8102E, 3);
	}

	private static void drawMomentumRing(GuiGraphics g, int w, int h) {
		int momentum = ClientSorcererState.momentum;
		if (momentum <= 0) {
			return;
		}
		int cx = HudAnchor.crossX(w);
		int cy = HudAnchor.crossY(h);
		boolean full = momentum >= SorcererData.MOMENTUM_MAX;
		int lit = momentum * RING_POINTS / SorcererData.MOMENTUM_MAX;
		int on = full ? 0xFFFFF0A0 : Ui.lerpColor(Ui.CRIMSON, Ui.GOLD, momentum / (float) SorcererData.MOMENTUM_MAX);
		for (int i = 0; i < RING_POINTS; i++) {
			int color = full || i < lit ? on : 0x40FFFFFF;
			int px = cx + RING_X[i];
			int py = cy + RING_Y[i];
			g.fill(px, py, px + 1, py + 1, color);
		}
	}
}
