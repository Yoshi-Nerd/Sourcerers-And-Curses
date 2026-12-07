package com.sorcerersandcurses.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.client.gui.Ui;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.TechHitPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

/**
 * Indicador de efeito das técnicas.
 *
 * <ul>
 *   <li>Num alvo: o nome da técnica, na cor da família, sobe sobre a cabeça e some em ~1 s; um anel de
 *       partículas marca o chão do alvo.</li>
 *   <li>Em si mesmo: um flash curto nas bordas da tela e um selo no HUD (acima dos slots) com o tempo
 *       restante.</li>
 * </ul>
 * Pools fixos em arrays primitivos; textos por técnica montados uma vez. Por quadro, só aritmética.
 */
public final class TechMarkers {
	private static final int CAPACITY = 24;
	private static final long LIFE_MS = 1050L;
	private static final int SELF_SLOTS = 6;
	private static final long FLASH_MS = 320L;
	private static final ResourceLocation VIGNETTE = SorcerersMod.id("textures/gui/aura_vignette.png");

	/** Cor de cada uma das 11 famílias canônicas de técnica inata. */
	private static final int[] FAMILY_COLORS = {
			0xFFE8C547, // 0: cursed_speech
			0xFF6CD6FF, // 1: projection
			0xFF5A98FF, // 2: limitless
			0xFFD6324A, // 3: blood_manipulation
			0xFFD88A56, // 4: straw_doll
			0xFFC8263A, // 5: shrine
			0xFFE0B44A, // 6: ratio
			0xFF8BE2FF, // 7: construction
			0xFFFFBE46, // 8: boogie_woogie
			0xFFFF6A28, // 9: disaster_flames
			0xFF56C84C  // 10: disaster_plants
	};
	private static final FormattedCharSequence[] NAMES = new FormattedCharSequence[Techniques.COUNT];
	private static final int[] NAME_W = new int[Techniques.COUNT];
	private static final Component[] SHORT = new Component[Techniques.COUNT];
	private static final DustParticleOptions[] DUST = new DustParticleOptions[Techniques.COUNT];

	// Rótulos no mundo
	private static final int[] ENTITY = new int[CAPACITY];
	private static final short[] TECH = new short[CAPACITY];
	private static final long[] START = new long[CAPACITY];
	private static final float[] LX = new float[CAPACITY];
	private static final float[] LY = new float[CAPACITY];
	private static final float[] LZ = new float[CAPACITY];
	private static final boolean[] LIVE = new boolean[CAPACITY];
	/** Acúmulos da marca (0 = rótulo simples). */
	private static final byte[] STACKS = new byte[CAPACITY];
	private static final FormattedCharSequence[] STACK_TEXT = new FormattedCharSequence[10];
	private static final int[] STACK_W = new int[10];
	private static int next;
	private static int alive;

	// Efeitos em si mesmo
	private static final int[] SELF_TECH = new int[SELF_SLOTS];
	private static final long[] SELF_START = new long[SELF_SLOTS];
	private static final long[] SELF_END = new long[SELF_SLOTS];
	private static final int[] SELF_SHOWN = new int[SELF_SLOTS];
	private static final String[] SELF_TEXT = new String[SELF_SLOTS];
	private static final int[] SELF_STACKS = new int[SELF_SLOTS];
	private static long flashStart = -FLASH_MS;
	private static int flashColor;

	// Marcas persistentes do alvo travado (chips): pool fixo, texto montado só quando muda.
	private static final int MARKS = 12;
	private static final int[] MK_ENTITY = new int[MARKS];
	private static final byte[] MK_FAMILY = new byte[MARKS];
	private static final byte[] MK_STACKS = new byte[MARKS];
	private static final long[] MK_UNTIL = new long[MARKS];
	private static final String[] MK_TEXT = new String[MARKS];
	private static int mkNext;
	private static final String[] STACK_DIGITS = {"", "1", "2", "3", "4", "5", "6", "7", "8", "9"};

	private TechMarkers() {}

	private static void trackMark(int entity, int tech, int stacks, int seconds, long now) {
		int family = Techniques.family(tech);
		if (family < 0) {
			return;
		}
		int slot = -1;
		for (int i = 0; i < MARKS; i++) {
			if (MK_UNTIL[i] > now && MK_ENTITY[i] == entity && MK_FAMILY[i] == family) {
				slot = i;
				break;
			}
		}
		if (stacks == 15) {
			if (slot >= 0) {
				MK_UNTIL[slot] = 0;
			}
			return;
		}
		if (stacks <= 0) {
			return;
		}
		if (slot < 0) {
			slot = mkNext;
			mkNext = (mkNext + 1) % MARKS;
		}
		MK_ENTITY[slot] = entity;
		MK_FAMILY[slot] = (byte) family;
		MK_STACKS[slot] = (byte) stacks;
		MK_UNTIL[slot] = now + (seconds > 0 ? seconds : 8) * 1000L;
		MK_TEXT[slot] = Component.translatable("resource.sorcerers." + family + ".name").getString() + " x" + stacks;
	}

	/** Chips das marcas que você pôs no alvo travado (Tab), logo abaixo do topo da tela. Sem alocação por quadro. */
	public static void drawLockMarks(GuiGraphics g, Font font, int centerX, int y) {
		Entity target = LockOn.target();
		if (target == null) {
			return;
		}
		long now = Util.getMillis();
		int id = target.getId();
		int total = 0;
		for (int i = 0; i < MARKS; i++) {
			if (MK_UNTIL[i] > now && MK_ENTITY[i] == id) {
				total += font.width(MK_TEXT[i]) + 8;
			}
		}
		if (total == 0) {
			return;
		}
		int x = centerX - total / 2;
		for (int i = 0; i < MARKS; i++) {
			if (MK_UNTIL[i] > now && MK_ENTITY[i] == id) {
				int w = font.width(MK_TEXT[i]);
				int color = familyColor(MK_FAMILY[i]);
				boolean blink = MK_UNTIL[i] - now < 1000 && (now / 120) % 2 == 0;
				g.fill(x, y, x + w + 6, y + 11, 0xB00B0B10);
				g.fill(x, y + 10, x + w + 6, y + 11, blink ? Ui.alpha(color, 0x60) : color);
				g.drawString(font, MK_TEXT[i], x + 3, y + 2, color, false);
				x += w + 8;
			}
		}
	}

	/** Cor da técnica: família para as inatas, azul amaldiçoado/dourado para os fundamentos. */
	/** Cor de uma família de técnica inata. */
	public static int familyColor(int f) {
		return f >= 0 && f < FAMILY_COLORS.length ? FAMILY_COLORS[f] : Ui.CURSED_BLUE;
	}

	public static int color(int tech) {
		if (Techniques.isInnate(tech)) {
			int f = Techniques.family(tech);
			return f >= 0 && f < Origins.INNATE_COUNT ? FAMILY_COLORS[f] : Ui.CURSED_BLUE;
		}
		return switch (tech) {
			case Techniques.DIVERGENT_FIST -> Ui.GOLD;
			case Techniques.REINFORCE -> 0xFF6FD3FF;
			case Techniques.DODGE -> 0xFFB8C4D8;
			case Techniques.SIMPLE_DOMAIN -> 0xFF7FD9FF;
			case Techniques.REVERSE_TECHNIQUE -> 0xFF66F0A8;
			case Techniques.DOMAIN_EXPANSION -> 0xFFC56BFF;
			case Techniques.AURA_SLAM -> 0xFFE86A42;
			case Techniques.CRIMSON_RUSH -> 0xFFFF5252;
			case Techniques.SIPHON_STRIKE -> 0xFFE05297;
			case Techniques.PHANTOM_STEP -> 0xFF7AE6FF;
			case Techniques.KEEN_BARRAGE -> 0xFFFFCF5C;
			case Techniques.FOCUSED_COUNTER -> 0xFFFFB24A;
			case Techniques.SENSE_WAVE -> 0xFF63D9B5;
			default -> Ui.CURSED_BLUE;
		};
	}

	public static Component shortName(int tech) {
		if (SHORT[tech] == null) {
			SHORT[tech] = Component.translatable("technique.sorcerers." + Techniques.KEYS[tech] + ".short");
		}
		return SHORT[tech];
	}

	public static void handle(TechHitPayload p) {
		Minecraft mc = Minecraft.getInstance();
		int tech = p.tech();
		if (mc.player == null || mc.level == null || !Techniques.valid(tech)) {
			return;
		}
		long now = Util.getMillis();
		if (p.entityId() == mc.player.getId()) {
			addSelf(tech, now, p.ticks());
			return;
		}
		Entity e = mc.level.getEntity(p.entityId());
		if (e == null) {
			return;
		}
		int stacks = p.ticks() & 15;
		int seconds = p.ticks() >> 4;
		trackMark(e.getId(), tech, stacks, seconds, now);
		if (stacks == 15) {
			return;
		}
		// Um golpe e a marca do mesmo alvo no mesmo instante dividem um rótulo só.
		for (int k = 0; k < CAPACITY; k++) {
			if (LIVE[k] && ENTITY[k] == e.getId() && TECH[k] == tech && now - START[k] < 150L) {
				if (stacks > 0) {
					STACKS[k] = (byte) stacks;
				}
				return;
			}
		}
		if (NAMES[tech] == null) {
			int c = color(tech);
			NAMES[tech] = Component.literal("◈ ").append(Component.translatable("technique.sorcerers." + Techniques.KEYS[tech]))
					.getVisualOrderText();
			NAME_W[tech] = mc.font.width(NAMES[tech]);
			DUST[tech] = new DustParticleOptions(new Vector3f(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f), 1.1f);
		}
		int i = next;
		next = (next + 1) % CAPACITY;
		ENTITY[i] = e.getId();
		TECH[i] = (short) tech;
		START[i] = now;
		LX[i] = (float) e.getX();
		LY[i] = (float) (e.getY() + e.getBbHeight());
		LZ[i] = (float) e.getZ();
		LIVE[i] = true;
		STACKS[i] = (byte) stacks;
		alive = CAPACITY;
		// Selo no chão: anel de partículas na cor da técnica.
		double r = e.getBbWidth() * 0.6 + 0.45;
		for (int k = 0; k < 18; k++) {
			double a = k * (Math.PI * 2 / 18);
			mc.level.addParticle(DUST[tech], e.getX() + Math.cos(a) * r, e.getY() + 0.08, e.getZ() + Math.sin(a) * r, 0, 0.01, 0);
		}
	}

	private static void addSelf(int tech, long now, int rawTicks) {
		flashStart = now;
		flashColor = color(tech);
		int ticks = rawTicks & 1023;
		int stacks = rawTicks >> 10;
		if (ticks <= 0) {
			return;
		}
		// Mesma técnica renova; senão ocupa um selo livre ou o que acaba primeiro.
		int slot = -1;
		long soonest = Long.MAX_VALUE;
		int soonestSlot = 0;
		for (int s = 0; s < SELF_SLOTS; s++) {
			if (SELF_END[s] > now && SELF_TECH[s] == tech) {
				slot = s;
				break;
			}
			if (SELF_END[s] <= now && slot < 0) {
				slot = s;
			}
			if (SELF_END[s] < soonest) {
				soonest = SELF_END[s];
				soonestSlot = s;
			}
		}
		if (slot < 0) {
			slot = soonestSlot;
		}
		SELF_TECH[slot] = tech;
		SELF_START[slot] = now;
		SELF_END[slot] = now + ticks * 50L;
		SELF_SHOWN[slot] = -1;
		SELF_STACKS[slot] = stacks;
	}

	/** WorldRenderEvents.AFTER_ENTITIES: rótulos sobre os alvos. */
	public static void render(WorldRenderContext context) {
		if (alive == 0) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack pose = context.matrixStack();
		if (pose == null || mc.level == null) {
			return;
		}
		Camera camera = context.camera();
		var cam = camera.getPosition();
		Font font = mc.font;
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		long now = Util.getMillis();
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		int live = 0;
		for (int i = 0; i < CAPACITY; i++) {
			if (!LIVE[i]) {
				continue;
			}
			float t = (now - START[i]) / (float) LIFE_MS;
			if (t >= 1f) {
				LIVE[i] = false;
				continue;
			}
			live++;
			// Acompanha o alvo enquanto ele existir.
			Entity e = mc.level.getEntity(ENTITY[i]);
			if (e != null) {
				LX[i] = (float) Mth.lerp(partial, e.xOld, e.getX());
				LY[i] = (float) (Mth.lerp(partial, e.yOld, e.getY()) + e.getBbHeight());
				LZ[i] = (float) Mth.lerp(partial, e.zOld, e.getZ());
			}
			int tech = TECH[i];
			float rise = 0.35f + 0.55f * (1f - (1f - t) * (1f - t));
			float pop = t < 0.1f ? 1f + (0.1f - t) / 0.1f * 0.5f : 1f;
			float alpha = t < 0.7f ? 1f : 1f - (t - 0.7f) / 0.3f;
			int a = Mth.clamp(Math.round(alpha * 255f), 8, 255);
			float scale = 0.022f * pop;
			pose.pushPose();
			pose.translate(LX[i] - cam.x, LY[i] + rise - cam.y, LZ[i] - cam.z);
			pose.mulPose(camera.rotation());
			pose.scale(scale, -scale, scale);
			font.drawInBatch8xOutline(NAMES[tech], -NAME_W[tech] / 2f, 0f, (a << 24) | (color(tech) & 0xFFFFFF),
					(a << 24) | 0x140608, pose.last().pose(), buffers, 0xF000F0);
			int st = STACKS[i];
			if (st > 0) {
				if (STACK_TEXT[st] == null) {
					STACK_TEXT[st] = Component.literal("x" + st).getVisualOrderText();
					STACK_W[st] = font.width(STACK_TEXT[st]);
				}
				font.drawInBatch8xOutline(STACK_TEXT[st], -STACK_W[st] / 2f, 11f, (a << 24) | 0xFFFFFF,
						(a << 24) | 0x140608, pose.last().pose(), buffers, 0xF000F0);
			}
			pose.popPose();
		}
		buffers.endBatch();
		alive = live;
	}

	/** Flash nas bordas da tela ao ativar um efeito em si mesmo. */
	public static void drawFlash(GuiGraphics g) {
		long dt = Util.getMillis() - flashStart;
		if (dt >= FLASH_MS || !ClientConfig.screenFlash) {
			return;
		}
		float k = 1f - dt / (float) FLASH_MS;
		int w = g.guiWidth();
		int h = g.guiHeight();
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		RenderSystem.depthMask(false);
		g.setColor(((flashColor >> 16) & 0xFF) / 255f, ((flashColor >> 8) & 0xFF) / 255f, (flashColor & 0xFF) / 255f, 0.55f * k * k);
		g.blit(VIGNETTE, 0, 0, w, h, 0f, 0f, 256, 256, 256, 256);
		g.setColor(1f, 1f, 1f, 1f);
		RenderSystem.depthMask(true);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
	}

	/**
	 * Selos dos efeitos ativos em si mesmo, da direita para a esquerda terminando em {@code right}, com a
	 * base em {@code bottom}. Retorna quantos foram desenhados.
	 */
	public static int drawSelf(GuiGraphics g, Font font, int right, int bottom) {
		long now = Util.getMillis();
		int x = right;
		int count = 0;
		for (int s = 0; s < SELF_SLOTS; s++) {
			if (SELF_END[s] <= now) {
				continue;
			}
			int tech = SELF_TECH[s];
			int color = color(tech);
			long left = SELF_END[s] - now;
			int tenths = (int) ((left + 99) / 100);
			if (tenths != SELF_SHOWN[s]) {
				SELF_SHOWN[s] = tenths;
				SELF_TEXT[s] = tenths >= 100 ? (tenths / 10) + "s" : (tenths / 10) + "." + (tenths % 10);
			}
			int size = 16;
			x -= size;
			int y = bottom - size;
			float frac = (float) left / Math.max(1L, SELF_END[s] - SELF_START[s]);
			// Selo redondo (losango) com a técnica e o tempo embaixo; pisca no último segundo.
			boolean blink = left < 1000 && (now / 120) % 2 == 0;
			Ui.diamond(g, x + size / 2, y + size / 2, size / 2, 0xE00B0B10);
			Ui.diamond(g, x + size / 2, y + size / 2, size / 2 - 1, Ui.alpha(color, blink ? 0x50 : 0xB0));
			Ui.diamond(g, x + size / 2, y + size / 2, size / 2 - 3, 0xF00B0B10);
			// Arco de tempo restante: barra fina embaixo.
			g.fill(x, bottom + 1, x + size, bottom + 2, 0x80000000);
			g.fill(x, bottom + 1, x + Math.round(size * frac), bottom + 2, color);
			Component name = shortName(tech);
			float nw = font.width(name) * 0.5f;
			Ui.scaledText(g, font, name, x + (size - nw) / 2f, y + 6, 0.5f, 0xFFFFFFFF, false);
			if (SELF_STACKS[s] > 0) {
				g.drawString(font, STACK_DIGITS[SELF_STACKS[s]], x + size - 3, y - 4, 0xFFFFFFFF, true);
			}
			String text = SELF_TEXT[s];
			float tw = font.width(text) * 0.5f;
			Ui.scaledText(g, font, text, x + (size - tw) / 2f, bottom + 3, 0.5f, color, true);
			x -= 3;
			count++;
		}
		return count;
	}

	public static void clear() {
		for (int i = 0; i < CAPACITY; i++) {
			LIVE[i] = false;
		}
		for (int s = 0; s < SELF_SLOTS; s++) {
			SELF_END[s] = 0;
		}
		alive = 0;
		flashStart = -FLASH_MS;
	}
}
