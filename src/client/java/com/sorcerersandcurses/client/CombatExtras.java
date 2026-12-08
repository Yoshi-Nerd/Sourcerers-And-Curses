package com.sorcerersandcurses.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Combos;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.client.gui.TechIcons;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.net.DamageNumberPayload;
import com.sorcerersandcurses.net.TargetCooldownPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

/**
 * Extras de combate só do cliente (Fase 6B, "rápidas e médias"): nome da técnica ao lançar, contador de
 * combo em tinta, indicador de golpe inimigo carregado, dica contextual, cinemática do Domínio, resumo da
 * luta, Codex (abates) e Treino guiado no Boneco. Tudo por evento (dano recebido do servidor, lançamento
 * detectado pela recarga, domínio novo); o desenho usa textos em cache e nenhuma alocação por quadro.
 */
public final class CombatExtras implements HudRenderCallback {
	// ---------- 1. Nome da técnica ao lançar ----------
	private static final long CALLOUT_MS = 1100L;
	private static final Component[] TECH_NAMES = new Component[Techniques.COUNT];
	private static final long[] lastEnd = new long[Techniques.COUNT];
	private static boolean cooldownsPrimed;
	private static int calloutTech = -1;
	private static long calloutStart;
	private static final String KANJI_TECH = "術式";
	private static final String KANJI_REVERSE = "反転";
	private static final String KANJI_DOMAIN = "領域展開";

	// ---------- 2. Combo em tinta ----------
	private static int shownHits;
	private static String hitsText = "";
	private static long hitPopMs;
	private static final Component TXT_HITS = Component.translatable("hud.sorcerers.combo_hits");

	// ---------- 3. Recargas do alvo travado ----------
	private static int lockSent = -2;
	private static int tcEntity = -1;
	private static int tcCount;
	private static final short[] TC_ICON = new short[TargetCooldownPayload.MAX];
	private static final long[] TC_END = new long[TargetCooldownPayload.MAX];
	private static final int[] TC_TOTAL = new int[TargetCooldownPayload.MAX];
	private static final int[] TC_SHOWN = new int[TargetCooldownPayload.MAX];
	private static final String[] TC_TEXT = new String[TargetCooldownPayload.MAX];
	private static final String KANJI_SPECIAL = "技";
	private static final String KANJI_BOSS_DOMAIN = "領";

	// ---------- 4. Aviso de golpe carregado ----------
	private static final Component TXT_DANGER = Component.translatable("hud.sorcerers.danger");

	// ---------- 6. Dica contextual ----------
	private static final int HINT_MAX = 3;
	private static final long HINT_MS = 4000L;
	private static boolean hintCondition;
	private static long hintUntil;
	private static Component hintText = Component.empty();

	// ---------- 7. Cinemática do Domínio ----------
	private static final long CINE_MS = 1300L;
	private static long cineStart = -1L;
	private static CameraType cineRestore;
	private static boolean cineCameraSet;
	private static Component cineTitle = Component.empty();
	private static int cineColor = 0xFFC56BFF;

	// ---------- 8. Resumo da luta ----------
	private static final long FIGHT_GAP_MS = 6000L;
	private static final long SUMMARY_MS = 5500L;
	private static long fightStart;
	private static long fightLastHit;
	private static float fightTotal;
	private static float fightBiggest;
	private static int fightKokusen;
	private static int fightHits;
	private static boolean fightActive;
	private static long summaryUntil;
	private static final Component[] SUMMARY = new Component[4];
	private static final Component TXT_SUMMARY_TITLE = Component.translatable("hud.sorcerers.fight_title");

	// ---------- 9. Codex: alvos acertados recentemente ----------
	private static final int RECENT = 8;
	private static final int[] RECENT_ID = new int[RECENT];
	private static final long[] RECENT_MS = new long[RECENT];
	private static int recentNext;

	// ---------- 10. Treino guiado ----------
	public static final int CHALLENGES = 3;
	private static final int[] GOAL = {15, 4, 1};
	private static final int[] TIMEOUT_S = {40, 45, 90};
	/** Limites em segundos para S, A, B (acima: C). */
	private static final int[][] LIMITS = {{10, 14, 20}, {10, 16, 24}, {15, 30, 50}};
	private static final String[] LETTERS = {"S", "A", "B", "C"};
	private static final int[] LETTER_COLORS = {0xFFFFD34E, 0xFFFF5A5A, 0xFF6CCBFF, 0xFFB8C4D8};
	private static final Component[] CHALLENGE_NAMES = new Component[CHALLENGES];
	private static int training = -1;
	private static long trainStart;
	private static int trainCount;
	private static int trainDummy = -1;
	private static String trainProgress = "";
	private static int trainShownSec = -1;
	private static String trainTimer = "";
	private static int resultGrade = -1;
	private static long resultUntil;
	private static boolean resultRecord;
	private static final Component TXT_RECORD = Component.translatable("hud.sorcerers.training_record");
	private static final Component TXT_FAILED = Component.translatable("hud.sorcerers.training_failed");

	// ---------- 5. Tela de morte em mangá ----------
	private static final int QUOTES = 6;
	private static Component deathQuote = Component.empty();
	private static final Component TXT_DEATH_SIGN = Component.translatable("death.sorcerers.signature");

	static {
		for (int i = 0; i < Techniques.COUNT; i++) {
			TECH_NAMES[i] = Component.translatable("technique.sorcerers." + Techniques.KEYS[i]);
		}
		for (int i = 0; i < CHALLENGES; i++) {
			CHALLENGE_NAMES[i] = Component.translatable("training.sorcerers.challenge_" + (i + 1));
		}
		for (int i = 0; i < SUMMARY.length; i++) {
			SUMMARY[i] = Component.empty();
		}
	}

	public static void init() {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(CombatExtras::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> onUnload(entity));
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof DeathScreen && ClientConfig.anime()) {
				deathQuote = Component.translatable("death.sorcerers.quote_" + (1 + (int) (Util.getMillis() % QUOTES)));
				net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen)
						.register((s, g, mx, my, d) -> drawDeath(g, mc.font, s.width, s.height));
			}
		});
	}

	// =====================================================================================
	// Ticks e eventos
	// =====================================================================================

	private static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			cooldownsPrimed = false;
			lockSent = -2;
			tcCount = 0;
			training = -1;
			fightActive = false;
			return;
		}
		long now = Util.getMillis();
		detectCasts();
		// Lock-on: informa o servidor quando o alvo muda (para receber as recargas dele).
		LivingEntity lock = LockOn.target();
		int lockId = lock == null ? -1 : lock.getId();
		if (lockId != lockSent) {
			lockSent = lockId;
			tcCount = 0;
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.LOCK_TARGET, (byte) 0, lockId));
		}
		// Dica: Técnica Reversa com a vida baixa (mostrada no máximo HINT_MAX vezes por instalação).
		boolean cond = player.getHealth() < player.getMaxHealth() * 0.3f && player.isAlive()
				&& SkillTree.hasReverseTechnique(ClientSorcererState.mirror());
		if (cond && !hintCondition && ClientConfig.hintReverse < HINT_MAX) {
			ClientConfig.hintReverse++;
			ClientConfig.save();
			hintText = Component.translatable("hud.sorcerers.hint_reverse", SorcererKeys.REVERSE.getTranslatedKeyMessage());
			hintUntil = now + HINT_MS;
		}
		hintCondition = cond;
		// Cinemática: devolve a câmera ao fim.
		if (cineCameraSet && now - cineStart > CINE_MS) {
			if (cineRestore != null) {
				mc.options.setCameraType(cineRestore);
			}
			cineCameraSet = false;
		}
		// Fim de luta: resumo quando passa o intervalo sem golpes.
		if (fightActive && now - fightLastHit > FIGHT_GAP_MS) {
			fightActive = false;
			long dur = fightLastHit - fightStart;
			if (fightHits >= 3 && dur >= 2000L && training < 0) {
				SUMMARY[0] = Component.translatable("hud.sorcerers.fight_damage", Math.round(fightTotal));
				SUMMARY[1] = Component.translatable("hud.sorcerers.fight_biggest", Math.round(fightBiggest));
				SUMMARY[2] = Component.translatable("hud.sorcerers.fight_kokusen", fightKokusen);
				SUMMARY[3] = Component.translatable("hud.sorcerers.fight_time", String.format("%.1f", dur / 1000f));
				summaryUntil = now + SUMMARY_MS;
			}
		}
		// Treino: tempo esgotado.
		if (training >= 0) {
			int sec = (int) ((now - trainStart) / 1000L);
			if (sec != trainShownSec) {
				trainShownSec = sec;
				trainTimer = sec + "s / " + TIMEOUT_S[training] + "s";
			}
			if (sec >= TIMEOUT_S[training]) {
				finishTraining(now, -1);
			}
		}
	}

	/** Lançamento detectado pela recarga: o fim dela salta para frente. */
	private static void detectCasts() {
		long tickNow = ClientSorcererState.clientTick;
		if (!cooldownsPrimed) {
			for (int i = 0; i < Techniques.COUNT; i++) {
				lastEnd[i] = ClientSorcererState.cooldownEnd[i];
			}
			cooldownsPrimed = true;
			return;
		}
		for (int i = 0; i < Techniques.COUNT; i++) {
			long end = ClientSorcererState.cooldownEnd[i];
			// A esquiva não anuncia o nome (é movimento, não técnica lançada).
			if (i != Techniques.DODGE && end > lastEnd[i] + 8 && end - tickNow > 8) {
				calloutTech = i;
				calloutStart = Util.getMillis();
			}
			lastEnd[i] = end;
		}
	}

	/** Chamado por {@link DamageNumbers#add}: golpe do jogador confirmado pelo servidor. */
	public static void onDamage(DamageNumberPayload p) {
		long now = Util.getMillis();
		float amount = p.amount();
		boolean kokusen = p.style() == DamageNumberPayload.IMPACT;
		if (!fightActive || now - fightLastHit > FIGHT_GAP_MS) {
			fightActive = true;
			fightStart = now;
			fightTotal = 0f;
			fightBiggest = 0f;
			fightKokusen = 0;
			fightHits = 0;
		}
		fightLastHit = now;
		fightTotal += amount;
		fightBiggest = Math.max(fightBiggest, amount);
		fightHits++;
		if (kokusen) {
			fightKokusen++;
		}
		summaryUntil = 0L;
		LivingEntity hit = entityAt(p.x(), p.y(), p.z());
		if (hit == null) {
			return;
		}
		RECENT_ID[recentNext] = hit.getId();
		RECENT_MS[recentNext] = now;
		recentNext = (recentNext + 1) % RECENT;
		if (training >= 0 && hit instanceof TrainingDummyEntity) {
			if (trainDummy < 0) {
				trainDummy = hit.getId();
			}
			boolean counts = switch (training) {
				case 0 -> true;
				case 1 -> p.style() == DamageNumberPayload.HEAVY || p.style() == DamageNumberPayload.CRIT || kokusen;
				default -> kokusen;
			};
			if (counts && hit.getId() == trainDummy) {
				trainCount++;
				trainProgress = trainCount + " / " + GOAL[training];
				if (trainCount >= GOAL[training]) {
					int sec = (int) ((now - trainStart) / 1000L);
					int[] lim = LIMITS[training];
					int grade = sec <= lim[0] ? 0 : sec <= lim[1] ? 1 : sec <= lim[2] ? 2 : 3;
					finishTraining(now, grade);
				}
			}
		}
	}

	/** A entidade acertada: a mais próxima do ponto do número de dano (topo da caixa + 0,25). */
	private static LivingEntity entityAt(float x, float y, float z) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return null;
		}
		List<LivingEntity> list = mc.level.getEntitiesOfClass(LivingEntity.class,
				new AABB(x - 0.8, y - 4.0, z - 0.8, x + 0.8, y, z + 0.8), e -> e != mc.player);
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			double dx = e.getX() - x;
			double dz = e.getZ() - z;
			double d = dx * dx + dz * dz;
			if (d < bestD) {
				bestD = d;
				best = e;
			}
		}
		return best;
	}

	private static void onUnload(Entity entity) {
		if (!(entity instanceof LivingEntity le) || !(entity instanceof Enemy) || !le.isDeadOrDying()) {
			return;
		}
		long now = Util.getMillis();
		int id = entity.getId();
		for (int i = 0; i < RECENT; i++) {
			if (RECENT_ID[i] == id && now - RECENT_MS[i] < 15000L) {
				RECENT_MS[i] = 0L;
				CodexStore.kill(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(),
						ClientSorcererState.mobGrade(id));
				return;
			}
		}
	}

	/** Chamado por {@link ClientDomainState} quando o próprio jogador expande um Domínio. */
	public static void startDomainCinematic(Component title, int color) {
		Minecraft mc = Minecraft.getInstance();
		cineStart = Util.getMillis();
		cineTitle = title;
		cineColor = color;
		if (!ClientConfig.reduceMotion && !cineCameraSet && mc.options.getCameraType().isFirstPerson()) {
			cineRestore = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			cineCameraSet = true;
		}
	}

	private static void finishTraining(long now, int grade) {
		int challenge = training;
		training = -1;
		resultGrade = grade;
		resultUntil = now + 3500L;
		resultRecord = false;
		if (grade >= 0) {
			int before = CodexStore.trainingBest[challenge];
			CodexStore.training(challenge, grade);
			resultRecord = before < 0 || grade < before;
			ClientPlayNetworking.send(new ActionPayload(ActionPayload.TRAINING_DONE, (byte) challenge, grade));
		}
	}

	/** {@code /sctreino 1|2|3} inicia um desafio no Boneco de Treino; {@code /sctreino parar} cancela. */
	public static void registerCommand(CommandDispatcher<FabricClientCommandSource> d) {
		com.sorcerersandcurses.client.vfx.VfxDebugCommand.register(d);
		d.register(ClientCommandManager.literal("sctreino")
				.executes(c -> {
					c.getSource().sendFeedback(Component.translatable("message.sorcerers.training_help"));
					return 1;
				})
				.then(ClientCommandManager.literal("parar").executes(c -> {
					training = -1;
					return 1;
				}))
				.then(ClientCommandManager.argument("desafio", IntegerArgumentType.integer(1, CHALLENGES)).executes(c -> {
					int ch = IntegerArgumentType.getInteger(c, "desafio") - 1;
					training = ch;
					trainStart = Util.getMillis();
					trainCount = 0;
					trainDummy = -1;
					trainShownSec = -1;
					trainProgress = "0 / " + GOAL[ch];
					resultUntil = 0L;
					fightActive = false;
					c.getSource().sendFeedback(Component.translatable("message.sorcerers.training_start", CHALLENGE_NAMES[ch]));
					return 1;
				})));
	}

	// =====================================================================================
	// Desenho
	// =====================================================================================

	@Override
	public void onHudRender(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.options.hideGui || player.isSpectator()) {
			return;
		}
		Font font = mc.font;
		int w = g.guiWidth();
		int h = g.guiHeight();
		long now = Util.getMillis();
		drawWarnings(g, font, player, w, h, now);
		drawCallout(g, font, w, h, now);
		drawTargetCooldowns(g, font, w, h);
		if (ClientConfig.anime()) {
			drawInkCombo(g, font, w, h, now);
		}
		drawHint(g, font, w, h, now);
		drawSummary(g, font, w, h, now);
		drawTraining(g, font, w, now);
		drawCinematic(g, font, w, h, now);
	}

	/** Pacote do servidor: recargas do alvo travado (o fim vira tick do cliente; a contagem é local). */
	public static void applyTargetCooldowns(TargetCooldownPayload p) {
		tcEntity = p.entityId();
		tcCount = p.count();
		long tick = ClientSorcererState.clientTick;
		for (int i = 0; i < tcCount; i++) {
			TC_ICON[i] = p.icon()[i];
			TC_END[i] = tick + p.left()[i];
			TC_TOTAL[i] = Math.max(1, p.total()[i]);
			TC_SHOWN[i] = -1;
		}
	}

	/** Ícones pequenos à direita da mira: técnica (ou kanji do chefe), varredura da recarga e segundos. */
	private static void drawTargetCooldowns(GuiGraphics g, Font font, int w, int h) {
		LivingEntity t = LockOn.target();
		if (t == null || tcCount == 0 || t.getId() != tcEntity) {
			return;
		}
		long tick = ClientSorcererState.clientTick;
		int size = 12;
		int x = HudAnchor.crossX(w) + 16;
		int y = HudAnchor.crossY(h) - size / 2;
		for (int i = 0; i < tcCount; i++, x += size + 2) {
			long left = TC_END[i] - tick;
			boolean ready = left <= 0;
			g.fill(x - 1, y - 1, x + size + 1, y + size + 1, ready ? 0xFF6CF08A : 0xFF14101A);
			g.fill(x, y, x + size, y + size, 0xD0201828);
			short icon = TC_ICON[i];
			if (icon >= 0) {
				TechIcons.draw(g, icon, x + 1, y + 1, size - 2);
			} else {
				String k = icon == TargetCooldownPayload.BOSS_DOMAIN ? KANJI_BOSS_DOMAIN : KANJI_SPECIAL;
				Ui.scaledText(g, font, k, x + 2, y + 2, 0.9f, 0xFFFF5A5A, false);
			}
			if (!ready) {
				int fill = Math.round(size * Math.min(1f, left / (float) TC_TOTAL[i]));
				g.fill(x, y + size - fill, x + size, y + size, 0xA0000000);
				int sec = (int) ((left + 19) / 20);
				if (sec != TC_SHOWN[i]) {
					TC_SHOWN[i] = sec;
					TC_TEXT[i] = Integer.toString(sec);
				}
				Ui.scaledText(g, font, TC_TEXT[i], x + 1, y + size - 5, 0.55f, 0xFFFFFFFF, true);
			}
		}
	}

	private static void drawCallout(GuiGraphics g, Font font, int w, int h, long now) {
		if (calloutTech < 0 || now - calloutStart > CALLOUT_MS) {
			return;
		}
		float t = (now - calloutStart) / (float) CALLOUT_MS;
		float a = t < 0.12f ? t / 0.12f : t > 0.75f ? (1f - t) / 0.25f : 1f;
		int alpha = Mth.clamp(Math.round(a * 255), 4, 255);
		Component name = TECH_NAMES[calloutTech];
		String kanji = calloutTech == Techniques.REVERSE_TECHNIQUE ? KANJI_REVERSE
				: calloutTech == Techniques.DOMAIN_EXPANSION ? KANJI_DOMAIN : KANJI_TECH;
		int color = TechMarkers.color(calloutTech);
		float slide = ClientConfig.reduceMotion ? 0f : (1f - Math.min(1f, t / 0.12f)) * 10f;
		float sc = 1.15f;
		float nw = font.width(name) * sc;
		float x = HudAnchor.crossX(w) + 18 + slide;
		float y = HudAnchor.crossY(h) - 26;
		if (ClientConfig.anime()) {
			int bw = Math.round(nw) + 12;
			Ui.brush(g, Math.round(x) - 4, Math.round(y) + 7, bw, 7, Ui.alpha(0xFF14101A, alpha * 3 / 4), 31);
		}
		Ui.scaledText(g, font, kanji, x, y - 1, 0.75f, Ui.alpha(color, alpha), true);
		Ui.scaledText(g, font, name, x, y + 6, sc, Ui.alpha(0xFFF4F0E8, alpha), true);
	}

	private static void drawInkCombo(GuiGraphics g, Font font, int w, int h, long now) {
		long tick = ClientSorcererState.clientTick;
		int hits = ClientSorcererState.comboHits;
		if (tick - ClientSorcererState.comboLastHitTick > Combos.TIMEOUT || hits < 2) {
			shownHits = 0;
			return;
		}
		if (hits != shownHits) {
			shownHits = hits;
			hitsText = Integer.toString(hits);
			hitPopMs = now;
		}
		float pop = Math.max(0f, 1f - (now - hitPopMs) / 160f);
		float shakeX = ClientConfig.reduceMotion ? 0f : Mth.sin(now * 0.09f) * 2.2f * pop;
		float shakeY = ClientConfig.reduceMotion ? 0f : Mth.cos(now * 0.11f) * 1.6f * pop;
		int color = hits >= 10 ? 0xFFFF3B4E : hits >= 5 ? Ui.GOLD : 0xFFF4F0E8;
		float sc = 3.0f + pop * 0.6f;
		float tw = font.width(hitsText) * sc;
		float x = w - 34 - tw + shakeX;
		float y = h / 2f - 70 + shakeY;
		Ui.brush(g, Math.round(x) - 6, Math.round(y + 9 * sc) - 4, Math.round(tw) + 30, 5, 0xC014101A, 17);
		Ui.scaledText(g, font, hitsText, x + 1.5f, y + 1.5f, sc, 0xFF14101A, false);
		Ui.scaledText(g, font, hitsText, x, y, sc, color, false);
		Ui.scaledText(g, font, TXT_HITS, x + tw + 3, y + 8 * sc - 6, 0.8f, color, true);
	}

	/** Seta vermelha na borda apontando para cada golpe carregado marcado no chão (InnateFx). */
	private static void drawWarnings(GuiGraphics g, Font font, LocalPlayer player, int w, int h, long now) {
		boolean any = false;
		boolean inside = false;
		float cx = HudAnchor.centerX(w);
		float cy = HudAnchor.crossY(h);
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		for (int i = 0; i < InnateFx.WARN_CAP; i++) {
			float k = InnateFx.warnFraction(i);
			if (k <= 0f) {
				continue;
			}
			double dx = InnateFx.warnX(i) - player.getX();
			double dz = InnateFx.warnZ(i) - player.getZ();
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > 24.0) {
				continue;
			}
			any = true;
			if (dist <= InnateFx.warnRadius(i)) {
				inside = true;
			}
			// Ângulo relativo à visão: 0 = à frente, positivo = à direita.
			double ang = Math.atan2(dz, dx) - yaw - Math.PI / 2;
			float sx = (float) -Math.sin(ang);
			float sy = (float) -Math.cos(ang);
			float r = Math.min(w, h) * 0.32f;
			int px = Math.round(cx + sx * r);
			int py = Math.round(cy + sy * r);
			int alpha = Math.round((0.55f + 0.45f * Mth.sin(now / 70f)) * 230);
			int col = Ui.alpha(0xFFFF2A3A, alpha);
			// Triângulo (pontas 1 px) apontando para fora.
			for (int s = 0; s < 6; s++) {
				int ox = Math.round(px + sx * s);
				int oy = Math.round(py + sy * s);
				int half = 6 - s;
				int nx = Math.round(-sy * half);
				int ny = Math.round(sx * half);
				g.fill(Math.min(ox - nx, ox + nx), Math.min(oy - ny, oy + ny), Math.max(ox - nx, ox + nx) + 1,
						Math.max(oy - ny, oy + ny) + 1, col);
			}
		}
		if (inside) {
			int a = Math.round((0.35f + 0.25f * Mth.sin(now / 60f)) * 255);
			int c = Ui.alpha(0xFFFF1A2A, a);
			g.fillGradient(0, 0, w, 10, c, 0x00FF1A2A);
			g.fillGradient(0, h - 10, w, h, 0x00FF1A2A, c);
		}
		if (any) {
			float tw = font.width(TXT_DANGER) * 0.8f;
			Ui.scaledText(g, font, TXT_DANGER, cx - tw / 2f, cy + HudAnchor.ROW_DANGER, 0.8f, 0xFFFF5A5A, true);
		}
	}

	private static void drawHint(GuiGraphics g, Font font, int w, int h, long now) {
		if (now > hintUntil) {
			return;
		}
		float tw = font.width(hintText);
		int x = Math.round(w / 2f - tw / 2f);
		int y = h - 74;
		HudStyle.box(g, x - 6, y - 4, x + Math.round(tw) + 6, y + 12, 0xC014101A, 0xFF6CCBFF);
		g.drawString(font, hintText, x, y, 0xFFE8F4FF, false);
	}

	private static void drawSummary(GuiGraphics g, Font font, int w, int h, long now) {
		if (now > summaryUntil) {
			return;
		}
		float t = 1f - (summaryUntil - now) / (float) SUMMARY_MS;
		float a = t < 0.08f ? t / 0.08f : t > 0.85f ? (1f - t) / 0.15f : 1f;
		int alpha = Mth.clamp(Math.round(a * 255), 4, 255);
		int bw = 118;
		int x = w - bw - 8;
		int y = h / 2 - 20;
		HudStyle.box(g, x, y, x + bw, y + 58, Ui.alpha(0xFF14101A, alpha * 3 / 4), Ui.alpha(Ui.CRIMSON, alpha));
		Ui.scaledText(g, font, TXT_SUMMARY_TITLE, x + 6, y + 4, 0.85f, Ui.alpha(Ui.GOLD, alpha), true);
		for (int i = 0; i < SUMMARY.length; i++) {
			Ui.scaledText(g, font, SUMMARY[i], x + 6, y + 16 + i * 10, 0.75f, Ui.alpha(0xFFF4F0E8, alpha), false);
		}
	}

	private static void drawTraining(GuiGraphics g, Font font, int w, long now) {
		if (training >= 0) {
			int x = 8;
			int y = 58;
			HudStyle.box(g, x, y, x + 120, y + 34, 0xC014101A, Ui.GOLD);
			Ui.scaledText(g, font, CHALLENGE_NAMES[training], x + 6, y + 4, 0.8f, Ui.GOLD, true);
			Ui.scaledText(g, font, trainProgress, x + 6, y + 15, 1.0f, 0xFFF4F0E8, true);
			Ui.scaledText(g, font, trainTimer, x + 70, y + 17, 0.7f, Ui.TEXT_DIM, false);
		} else if (now < resultUntil) {
			int cx = w / 2;
			int y = 40;
			if (resultGrade < 0) {
				float tw = font.width(TXT_FAILED) * 1.5f;
				Ui.scaledText(g, font, TXT_FAILED, cx - tw / 2f, y + 10, 1.5f, 0xFFFF5A5A, true);
				return;
			}
			String l = LETTERS[resultGrade];
			float sc = 4f;
			float tw = font.width(l) * sc;
			Ui.brush(g, Math.round(cx - tw), y + 12, Math.round(tw * 2), 8, 0xC014101A, 23);
			Ui.scaledText(g, font, l, cx - tw / 2f + 2, y + 2, sc, 0xFF14101A, false);
			Ui.scaledText(g, font, l, cx - tw / 2f, y, sc, LETTER_COLORS[resultGrade], false);
			if (resultRecord) {
				float rw = font.width(TXT_RECORD) * 0.8f;
				Ui.scaledText(g, font, TXT_RECORD, cx - rw / 2f, y + 36, 0.8f, Ui.GOLD, true);
			}
		}
	}

	/** Nome do Domínio em tela cheia com corte diagonal (1,3 s). */
	private static void drawCinematic(GuiGraphics g, Font font, int w, int h, long now) {
		if (cineStart < 0 || now - cineStart > CINE_MS) {
			return;
		}
		float t = (now - cineStart) / (float) CINE_MS;
		float a = t < 0.1f ? t / 0.1f : t > 0.8f ? (1f - t) / 0.2f : 1f;
		int alpha = Mth.clamp(Math.round(a * 255), 4, 255);
		// Faixas pretas de cinema.
		int bar = Math.round(h * 0.12f * Math.min(1f, t / 0.1f));
		g.fill(0, 0, w, bar, Ui.alpha(0xFF000000, alpha));
		g.fill(0, h - bar, w, h, Ui.alpha(0xFF000000, alpha));
		// Corte diagonal: degraus de 2 px atravessando a tela.
		int band = 26;
		int cy = h / 2;
		int col = Ui.alpha(0xFF0B0810, alpha * 4 / 5);
		for (int x = 0; x < w; x += 2) {
			int off = (x - w / 2) / 6;
			g.fill(x, cy - band / 2 - off, x + 2, cy + band / 2 - off, col);
		}
		int edge = Ui.alpha(cineColor, alpha);
		for (int x = 0; x < w; x += 2) {
			int off = (x - w / 2) / 6;
			g.fill(x, cy - band / 2 - off - 1, x + 2, cy - band / 2 - off, edge);
			g.fill(x, cy + band / 2 - off, x + 2, cy + band / 2 - off + 1, edge);
		}
		float sc = 2.0f;
		float tw = font.width(cineTitle) * sc;
		float slide = ClientConfig.reduceMotion ? 0f : (1f - Math.min(1f, t / 0.15f)) * 40f;
		Ui.scaledText(g, font, KANJI_DOMAIN, w / 2f - font.width(KANJI_DOMAIN) * 0.7f, cy - band / 2f - 12, 1.4f, edge, true);
		Ui.scaledText(g, font, cineTitle, w / 2f - tw / 2f + slide, cy - 8, sc, Ui.alpha(0xFFF4F0E8, alpha), true);
	}

	/** Moldura de mangá na tela de morte: faixas pretas, retícula, carimbo 死 e uma fala de mentor. */
	private static void drawDeath(GuiGraphics g, Font font, int w, int h) {
		int top = Math.round(h * 0.14f);
		int bottom = Math.round(h * 0.80f);
		g.fill(0, 0, w, top, 0xF0000000);
		g.fill(0, bottom, w, h, 0xF0000000);
		// Linhas de velocidade nas faixas (posições fixas).
		for (int i = 0; i < 40; i++) {
			int x = (i * 53) % Math.max(1, w);
			int len = 20 + Ui.noise(i) * 14;
			g.fill(x, top - 2 - Ui.noise(i + 3), x + len, top - 1 - Ui.noise(i + 3), 0x55FFFFFF);
			g.fill(w - x - len, bottom + 1 + Ui.noise(i + 7), w - x, bottom + 2 + Ui.noise(i + 7), 0x55FFFFFF);
		}
		// Contorno de quadro de mangá.
		Ui.border(g, 4, top + 3, w - 8, bottom - top - 6, 0xFFF4F0E8);
		// Retícula nos cantos.
		for (int y = top + 6; y < top + 40; y += 4) {
			for (int x = 8 + ((y >> 2) & 1) * 2; x < 60; x += 4) {
				g.fill(x, y, x + 1, y + 1, 0x60FFFFFF);
				g.fill(w - x - 1, y, w - x, y + 1, 0x60FFFFFF);
			}
		}
		// Carimbo vermelho.
		int sx = w - 54;
		int sy = top + 12;
		g.fill(sx, sy, sx + 34, sy + 34, 0xE0B3001B);
		Ui.border(g, sx + 2, sy + 2, 30, 30, 0xFFF4F0E8);
		Ui.scaledText(g, font, "死", sx + 7, sy + 6, 2.6f, 0xFFF4F0E8, false);
		// Fala do mentor na faixa de baixo.
		float qw = font.width(deathQuote);
		float sc = qw > w - 40 ? (w - 40) / qw : 1f;
		Ui.scaledText(g, font, deathQuote, w / 2f - qw * sc / 2f, bottom + 10, sc, 0xFFF4F0E8, false);
		float sw = font.width(TXT_DEATH_SIGN) * 0.7f;
		Ui.scaledText(g, font, TXT_DEATH_SIGN, w / 2f - sw / 2f, bottom + 22, 0.7f, 0xFF968E9C, false);
	}
}
