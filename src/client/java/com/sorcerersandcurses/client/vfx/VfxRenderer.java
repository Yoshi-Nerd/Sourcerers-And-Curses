package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.client.AuraRender;
import com.sorcerersandcurses.client.ClientConfig;
import com.sorcerersandcurses.client.ClientSorcererState;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.Easing;
import com.sorcerersandcurses.net.AuraPayload;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.logic.AnimTiming;
import com.sorcerersandcurses.client.ClientImpact;
import com.sorcerersandcurses.client.InnateFx;
import com.sorcerersandcurses.net.VfxPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Motor de VFX em camadas (padrão do projeto, Fase 6B Etapa 3). Cada efeito tem núcleo aditivo brilhante,
 * aura com malha 3D (esfera, anel, cilindro torcido, cone) e impacto (anel de choque em easeOutExpo, raios
 * segmentados com jitter por tick e partículas próprias com fade suave). Também desenha os estados
 * contínuos vindos das flags (concentração, Técnica Reversa) e emite as partículas da aura por família.
 *
 * Desempenho: pools de tamanho fixo em arrays paralelos, nenhuma alocação por quadro ou por tick, malhas
 * com seno/cosseno pré-calculados e duas passadas (SOFT e ADDITIVE) para não trocar de buffer no meio.
 */
public final class VfxRenderer {
	// ---------- Efeitos (um por VfxPayload) ----------
	private static final int CAP = 48;
	private static final byte[] KIND = new byte[CAP];
	private static final int[] RGB = new int[CAP];
	private static final long[] START = new long[CAP];
	private static final int[] DUR = new int[CAP];
	private static final float[] X = new float[CAP], Y = new float[CAP], Z = new float[CAP];
	private static final float[] DX = new float[CAP], DY = new float[CAP], DZ = new float[CAP];
	private static final float[] SCALE = new float[CAP];
	private static final int[] SEED = new int[CAP];
	/** 0 = esperando o atraso, 1 = começou (sentido e partículas já disparados), 2 = 2º impacto disparado. */
	private static final byte[] STAGE = new byte[CAP];
	private static int next;
	private static int alive;

	/** Duração (ms) e cor padrão por tipo. */
	private static final int[] KIND_MS = {500, 380, 420, 700, 650, 1500, 320, 1200, 450};
	private static final int[] KIND_RGB = {0x6CCBFF, 0x6CCBFF, 0xFFB050, 0xFF2A3A, 0x7FB2FF, 0xC56BFF, 0xDDEEFF, 0xFFD34E,
			0xFFE7A0};

	/** Família (0..10) do efeito, ou -1: escolhe a partícula da rajada (gotas, brasas, pétalas). */
	private static final byte[] FAM = new byte[CAP];

	// ---------- Estilos internos: técnicas inatas (TECH_HIT) e efeitos antigos migrados (FxPayload) ----------
	static final byte S_BURST = 20;
	static final byte S_ZONE = 21;
	static final byte S_MARK = 22;
	static final byte S_HEAL = 23;
	static final byte S_WAVE = 24;
	static final byte S_SHATTER = 25;
	static final byte S_IMPLODE = 26;
	static final byte S_SLASH = 27;
	private static final int[] STYLE_MS = {450, 900, 500, 900, 700, 550, 600, 380};
	/** Estilo do golpe de cada família: Fala=onda, Projeção=estilhaço, Ilimitado=implosão, Sangue=explosão,
	 * Boneco=marca, Santuário/Proporção=corte, Construção=explosão, Boogie=marca, Chamas/Plantas=explosão. */
	private static final byte[] FAMILY_STYLE = {S_WAVE, S_SHATTER, S_IMPLODE, S_BURST, S_MARK, S_SLASH, S_SLASH, S_BURST, S_MARK,
			S_BURST, S_BURST};
	private static final int FX_COUNT = 81;
	private static final byte[] FX_STYLE = new byte[FX_COUNT];
	private static final int[] FX_RGB = new int[FX_COUNT];
	private static final float[] FX_SCALE = new float[FX_COUNT];
	/** Efeito antigo de alto impacto: ganha tremor, FOV e a camada grave do som. */
	private static final boolean[] FX_HEAVY = new boolean[FX_COUNT];
	/** Família de partícula (como FAM) para os efeitos antigos. */
	private static final byte[] FX_FAM = new byte[FX_COUNT];

	// ---------- Rastro do soco e brilho da carga (por jogador) ----------
	private static final int TCAP = 16;
	private static final int[] T_ENTITY = new int[TCAP];
	private static final byte[] T_ANIM = new byte[TCAP];
	private static final long[] T_START = new long[TCAP];
	private static int tnext;

	// ---------- Decalques de rachadura no chão ----------
	private static final int DCAP = 12;
	private static final float[] DXP = new float[DCAP], DYP = new float[DCAP], DZP = new float[DCAP], DSCALE = new float[DCAP];
	private static final long[] DSTART = new long[DCAP];
	private static final int[] DSEED = new int[DCAP], DRGB = new int[DCAP];
	private static final int DECAL_MS = 3200;
	private static int dnext;
	private static final BlockPos.MutableBlockPos SCAN = new BlockPos.MutableBlockPos();

	// ---------- Linhas de velocidade (HUD do próprio jogador) ----------
	private static long speedStart = -10_000L;
	private static final int SPEED_MS = 220;

	// ---------- Partículas próprias (billboards com fade) ----------
	private static final int PCAP = 384;
	public static final byte SPARK = 0;
	public static final byte EMBER = 1;
	public static final byte PETAL = 2;
	public static final byte MOTE = 3;
	public static final byte DROP = 4;
	public static final byte SMOKE = 5;
	private static final float[] PX = new float[PCAP], PY = new float[PCAP], PZ = new float[PCAP];
	private static final float[] PVX = new float[PCAP], PVY = new float[PCAP], PVZ = new float[PCAP];
	private static final float[] PSIZE = new float[PCAP], PGRAV = new float[PCAP];
	private static final long[] PSTART = new long[PCAP];
	private static final int[] PDUR = new int[PCAP], PRGB = new int[PCAP];
	private static final byte[] PSHAPE = new byte[PCAP];
	private static int pnext;
	private static int palive;

	// ---------- Malhas ----------
	private static final int LON = 16;
	private static final int LAT = 8;
	private static final int SEG = 32;
	private static final float[] COS_LON = new float[LON + 1], SIN_LON = new float[LON + 1];
	private static final float[] COS_LAT = new float[LAT + 1], SIN_LAT = new float[LAT + 1];
	private static final float[] COS_SEG = new float[SEG + 1], SIN_SEG = new float[SEG + 1];
	/** Base do plano perpendicular a uma direção (u e v), preenchida por {@link #basis}. */
	static float ux, uy, uz, vx, vy, vz;
	/** Vetores da câmera (esquerda, cima e frente) do quadro atual. */
	private static float lx, ly, lz, upx, upy, upz, fwx, fwy, fwz;
	private static long seedState = 0x9E3779B97F4A7C15L;
	private static boolean soft;

	static {
		for (int i = 0; i <= LON; i++) {
			float a = (float) (i * Math.PI * 2 / LON);
			COS_LON[i] = Mth.cos(a);
			SIN_LON[i] = Mth.sin(a);
		}
		for (int j = 0; j <= LAT; j++) {
			float a = (float) (-Math.PI / 2 + j * Math.PI / LAT);
			COS_LAT[j] = Mth.cos(a);
			SIN_LAT[j] = Mth.sin(a);
		}
		for (int i = 0; i <= SEG; i++) {
			float a = (float) (i * Math.PI * 2 / SEG);
			COS_SEG[i] = Mth.cos(a);
			SIN_SEG[i] = Mth.sin(a);
		}
		for (int k = 0; k < FX_COUNT; k++) {
			FX_STYLE[k] = -1;
			FX_FAM[k] = -1;
		}
		// Combate (os golpes principais já chegam pelo VfxPayload).
		fx(FxPayload.FIST_PRIME, S_MARK, 0x9CC8FF, 0.6f, false, -1);
		fx(FxPayload.BLOCK_HIT, S_MARK, 0xDDEEFF, 0.7f, false, -1);
		fx(FxPayload.DASH_STRIKE, S_BURST, 0xFFE7A0, 0.9f, false, -1);
		fx(FxPayload.PARRY, S_SHATTER, 0xFFE27A, 0.8f, false, -1);
		fx(FxPayload.GUARD_BREAK, S_SHATTER, 0xFF5A3A, 1.0f, true, -1);
		fx(FxPayload.PARRY_PUNISH, S_BURST, 0xFFD34E, 1.0f, true, -1);
		// Técnicas inatas, classes, ferramentas, Barreira Simples, Reversa, Votos e Domínios.
		fx(FxPayload.THREAD, S_MARK, 0xC8CCD8, 0.6f, false, -1);
		fx(FxPayload.TRAP_SET, S_ZONE, 0xC8CCD8, 1.5f, false, -1);
		fx(FxPayload.TRAP_SNAP, S_BURST, 0xC8CCD8, 0.8f, false, -1);
		fx(FxPayload.FLAME_BURST, S_BURST, 0xFF7A2A, 1.2f, true, 9);
		fx(FxPayload.FLAME_ZONE, S_ZONE, 0xFF7A2A, 4.0f, false, 9);
		fx(FxPayload.CANDLE, S_MARK, 0xFFB050, 0.5f, false, 9);
		fx(FxPayload.IRON_SEED, S_MARK, 0x8A8C96, 0.6f, false, 7);
		fx(FxPayload.IRON_BURST, S_BURST, 0x9A9CA6, 1.0f, false, 7);
		fx(FxPayload.BELL, S_WAVE, 0xF0C060, 0.6f, false, -1);
		fx(FxPayload.BELL_BIG, S_WAVE, 0xF0C060, 1.3f, true, -1);
		fx(FxPayload.MIRROR, S_MARK, 0xC0F2FF, 0.8f, false, -1);
		fx(FxPayload.MIRROR_SHATTER, S_SHATTER, 0xC0F2FF, 1.0f, false, -1);
		fx(FxPayload.ASH, S_BURST, 0x6A6262, 0.8f, false, -1);
		fx(FxPayload.ASH_ZONE, S_ZONE, 0x6A6262, 3.0f, false, -1);
		fx(FxPayload.DIRGE, S_WAVE, 0x8A7AB0, 0.9f, false, -1);
		fx(FxPayload.CURSED_TOOL, S_MARK, 0x9A73FF, 0.6f, false, -1);
		fx(FxPayload.TAME, S_MARK, 0x9A73FF, 0.8f, false, -1);
		fx(FxPayload.HEAL_AURA, S_HEAL, 0x73FF8C, 1.0f, false, -1);
		fx(FxPayload.SILENCE, S_WAVE, 0x8C8CB3, 0.8f, false, -1);
		fx(FxPayload.ORIGIN, S_BURST, 0x9A73FF, 1.0f, false, -1);
		fx(FxPayload.WIND, S_WAVE, 0xD9F8EB, 0.8f, false, -1);
		fx(FxPayload.WIND_UP, S_ZONE, 0xD9F8EB, 1.5f, false, -1);
		fx(FxPayload.SPARK, S_BURST, 0xFF4D59, 0.7f, false, -1);
		fx(FxPayload.FLASH, S_BURST, 0xFFD9E6, 1.2f, true, -1);
		fx(FxPayload.FROST, S_BURST, 0xB3E6FF, 0.9f, false, -1);
		fx(FxPayload.FROST_ZONE, S_ZONE, 0xB3E6FF, 3.5f, false, -1);
		fx(FxPayload.ICE_SHATTER, S_SHATTER, 0xB3E6FF, 1.0f, false, -1);
		fx(FxPayload.STONE, S_BURST, 0x8C7860, 0.9f, false, 7);
		fx(FxPayload.QUAKE, S_WAVE, 0x8C7860, 1.4f, true, 7);
		fx(FxPayload.BOULDER_WARN, S_ZONE, 0xFF6A1A, 2.0f, false, -1);
		fx(FxPayload.ROOTS, S_ZONE, 0x5CBF4D, 2.0f, false, 10);
		fx(FxPayload.THORN_ZONE, S_ZONE, 0x5CBF4D, 3.5f, false, 10);
		fx(FxPayload.FLESH, S_BURST, 0xC76B80, 0.9f, false, 3);
		fx(FxPayload.SOUL_BURST, S_BURST, 0x8C4DD9, 1.1f, false, -1);
		fx(FxPayload.SWAP, S_MARK, 0xFFC75A, 0.9f, false, -1);
		fx(FxPayload.ESCAPE, S_MARK, 0x9A73FF, 0.8f, false, -1);
		fx(FxPayload.VORTEX, S_IMPLODE, 0x6CA8FF, 1.6f, false, -1);
		fx(FxPayload.HUMANITY, S_HEAL, 0xE0D0FF, 1.0f, false, -1);
		fx(FxPayload.STATIC, S_MARK, 0xFF4D59, 0.6f, false, -1);
		fx(FxPayload.TOXIN, S_BURST, 0x8CD933, 0.8f, false, -1);
		fx(FxPayload.MIASMA, S_ZONE, 0x6B8C33, 3.0f, false, -1);
		fx(FxPayload.FEVER, S_MARK, 0xF27340, 0.7f, false, 9);
		fx(FxPayload.DELIRIUM, S_WAVE, 0xB380FF, 0.8f, false, -1);
		fx(FxPayload.EXORCISE, S_BURST, 0xB880FF, 1.1f, true, -1);
		fx(FxPayload.AURA_SLAM, S_WAVE, 0xF27038, 1.2f, true, -1);
		fx(FxPayload.SIPHON_MARK, S_MARK, 0xE0245C, 0.7f, false, 3);
		fx(FxPayload.COUNTER_STANCE, S_MARK, 0xFFC747, 0.8f, false, -1);
		fx(FxPayload.SENSE_WAVE, S_WAVE, 0x59E0BF, 1.6f, false, -1);
		fx(FxPayload.SIMPLE_DOMAIN, S_ZONE, 0x6BD9FF, 2.5f, false, -1);
		fx(FxPayload.RCT_HEAL, S_HEAL, 0x8CFFBD, 1.0f, false, -1);
		fx(FxPayload.RCT_PULSE, S_HEAL, 0xF2FFE0, 1.3f, false, -1);
		fx(FxPayload.VOW_BREAK, S_SHATTER, 0xE61F47, 1.0f, true, -1);
		fx(FxPayload.DOMAIN_OPEN, S_WAVE, 0xC56BFF, 2.0f, false, -1);
		fx(FxPayload.DOMAIN_CLASH, S_SHATTER, 0xFFFFFF, 1.5f, true, -1);
		fx(FxPayload.DOMAIN_SHATTER, S_SHATTER, 0xC56BFF, 2.0f, true, -1);
	}

	private static void fx(byte kind, byte style, int rgb, float scale, boolean heavy, int family) {
		FX_STYLE[kind] = style;
		FX_RGB[kind] = rgb;
		FX_SCALE[kind] = scale;
		FX_HEAVY[kind] = heavy;
		FX_FAM[kind] = (byte) family;
	}

	private VfxRenderer() {}

	public static void init() {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(VfxRenderer::tick);
		net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_TRANSLUCENT.register(VfxRenderer::render);
		net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, delta) -> drawSpeedLines(g));
	}

	public static void onPayload(VfxPayload p) {
		int k = p.kind();
		if (k < 0 || k >= VfxPayload.KINDS) {
			return;
		}
		int fam = p.family();
		if (k == VfxPayload.TECH_HIT) {
			if (fam < 0 || fam >= FAMILY_STYLE.length) {
				return;
			}
			byte style = FAMILY_STYLE[fam];
			add(style, AuraRender.familyRgb(fam), fam, p.delay() * 50L, p.x(), p.y(), p.z(), p.dx(), p.dy(), p.dz(),
					p.scale(), STYLE_MS[style - S_BURST]);
			return;
		}
		add((byte) k, fam >= 0 ? AuraRender.familyRgb(fam) : KIND_RGB[k], fam, p.delay() * 50L, p.x(), p.y(), p.z(), p.dx(),
				p.dy(), p.dz(), p.scale(), KIND_MS[k]);
	}

	/** Efeito antigo (FxPayload) com a camada nova no lugar da partícula vanilla como efeito principal. */
	public static void fromFx(byte kind, double x, double y, double z) {
		if (kind < 0 || kind >= FX_COUNT || FX_STYLE[kind] < 0) {
			return;
		}
		byte style = FX_STYLE[kind];
		int i = add(style, FX_RGB[kind], FX_FAM[kind], 0L, (float) x, (float) y, (float) z, 0f, 1f, 0f, FX_SCALE[kind],
				STYLE_MS[style - S_BURST]);
		if (FX_HEAVY[kind]) {
			STAGE[i] = 3; // marca "alto impacto" para o onStart
		}
	}

	private static int add(byte kind, int rgb, int family, long delayMs, float x, float y, float z, float dx, float dy, float dz,
			float scale, int ms) {
		int i = next;
		next = (next + 1) % CAP;
		KIND[i] = kind;
		RGB[i] = rgb;
		FAM[i] = (byte) family;
		START[i] = Util.getMillis() + delayMs;
		DUR[i] = ms;
		X[i] = x;
		Y[i] = y;
		Z[i] = z;
		float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-4f) {
			DX[i] = 0f;
			DY[i] = 1f;
			DZ[i] = 0f;
		} else {
			DX[i] = dx / len;
			DY[i] = dy / len;
			DZ[i] = dz / len;
		}
		SCALE[i] = scale <= 0f ? 1f : scale;
		SEED[i] = (int) (rndBits() >>> 33);
		STAGE[i] = 0;
		alive = CAP;
		return i;
	}

	/** Animação de golpe começou num jogador: guarda para o rastro do soco e o brilho da carga. */
	public static void onAnim(int entityId, byte anim) {
		if (anim != AnimTiming.JAB_L && anim != AnimTiming.JAB_R && anim != AnimTiming.HOOK && anim != AnimTiming.COMBO_HEAVY
				&& anim != AnimTiming.FINISHER && anim != AnimTiming.CHARGE) {
			return;
		}
		int i = tnext;
		tnext = (tnext + 1) % TCAP;
		T_ENTITY[i] = entityId;
		T_ANIM[i] = anim;
		T_START[i] = Util.getMillis();
	}

	// =====================================================================================
	// Tick: início dos efeitos (sentido + rajada) e partículas contínuas por flag
	// =====================================================================================

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null) {
			alive = 0;
			palive = 0;
			return;
		}
		long now = Util.getMillis();
		if (alive > 0) {
			for (int i = 0; i < CAP; i++) {
				if (DUR[i] == 0 || now < START[i]) {
					continue;
				}
				if (now - START[i] > DUR[i]) {
					DUR[i] = 0;
					continue;
				}
				if (STAGE[i] == 0 || STAGE[i] == 3) {
					boolean heavy = STAGE[i] == 3;
					STAGE[i] = 1;
					onStart(i, heavy);
				} else if (STAGE[i] == 1 && KIND[i] == VfxPayload.DIVERGENT && now - START[i] >= DUR[i] * 0.3f) {
					// Punho Divergente: o segundo impacto (energia atrasada) chega depois do soco.
					STAGE[i] = 2;
					VfxFeel.impact(X[i], Y[i], Z[i], 1.0f, 16f, 3f, AssetCatalog.SND_CE_HIT_HEAVY, 0.8f);
					burst(i, SPARK, 12, 0.09f, 7f, RGB[i], 380);
					ClientImpact.freeze(nearCamera(i, 16f) ? 60L : 0L);
					decal(X[i], Y[i], Z[i], 0.8f, RGB[i]);
				}
			}
		}
		if (mc.player != null) {
			flagParticles(level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
			chargeParticles(level, now);
		}
	}

	private static boolean nearCamera(int i, float range) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameRenderer == null) {
			return false;
		}
		Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
		double dx = X[i] - c.x, dy = Y[i] - c.y, dz = Z[i] - c.z;
		return dx * dx + dy * dy + dz * dz <= range * range;
	}

	private static boolean nearLocal(int i, float range) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return false;
		}
		double dx = X[i] - mc.player.getX(), dz = Z[i] - mc.player.getZ();
		double dy = Y[i] - mc.player.getY();
		return dx * dx + dz * dz <= range * range && Math.abs(dy) < 2.5;
	}

	/** Início do efeito: tremor/FOV/som em camadas (alto impacto) e a rajada de partículas próprias. */
	private static void onStart(int i, boolean heavyFx) {
		int rgb = RGB[i];
		float s = SCALE[i];
		if (KIND[i] >= S_BURST) {
			onStyleStart(i, heavyFx);
			return;
		}
		switch (KIND[i]) {
			case VfxPayload.SEAL -> burst(i, SPARK, 10, 0.07f * s, 3.5f, rgb, 420);
			case VfxPayload.CAST -> burst(i, SPARK, 6, 0.06f * s, 4f, rgb, 360);
			case VfxPayload.HEAVY_HIT -> {
				VfxFeel.impact(X[i], Y[i], Z[i], 1.1f * s, 18f, 4f * s, AssetCatalog.SND_CE_HIT_HEAVY, 0.8f);
				burst(i, SPARK, 14, 0.09f, 7f, rgb, 420);
				if (nearCamera(i, 20f)) {
					ClientImpact.freeze(60L);
				}
				decal(X[i], Y[i], Z[i], 0.7f * s, rgb);
			}
			case VfxPayload.KOKUSEN -> {
				VfxFeel.impact(X[i], Y[i], Z[i], 2.2f, 28f, 7f, AssetCatalog.SND_BLACK_FLASH, 1f);
				burst(i, SPARK, 18, 0.1f, 9f, 0xFF2A3A, 520);
				burst(i, SMOKE, 6, 0.18f, 2f, 0x0A0A0A, 600);
				if (nearCamera(i, 24f)) {
					ClientImpact.freeze(140L);
				}
				if (nearCamera(i, 16f)) {
					ClientImpact.kokusenFlash();
				}
				decal(X[i], Y[i], Z[i], 1.0f, 0xFF2A3A);
			}
			case VfxPayload.DIVERGENT -> {
				VfxFeel.impact(X[i], Y[i], Z[i], 0.5f, 12f, 0f, AssetCatalog.SND_CE_HIT_LIGHT, 0.7f);
				burst(i, SPARK, 6, 0.07f, 5f, rgb, 300);
			}
			case VfxPayload.DOMAIN -> {
				VfxFeel.impact(X[i], Y[i] + 1f, Z[i], 2.4f, 40f, 10f, AssetCatalog.SND_CE_ACTIVATE, 1.2f);
				burst(i, MOTE, 40, 0.12f, 6f, rgb, 1100);
				decal(X[i], Y[i] + 0.5f, Z[i], 2.0f, rgb);
				if (nearLocal(i, 1.5f)) {
					DomainCinematic.start(X[i], Y[i], Z[i]);
				}
			}
			case VfxPayload.DODGE -> {
				burst(i, SPARK, 6, 0.05f, 6f, rgb, 260);
				if (nearLocal(i, 1.5f)) {
					speedStart = Util.getMillis();
				}
			}
			case VfxPayload.VICTORY -> {
				VfxFeel.impact(X[i], Y[i] + 1f, Z[i], 0f, 16f, 2f, AssetCatalog.SND_UI_UNLOCK_NODE, 0.8f);
				burst(i, EMBER, 24, 0.08f, 3.5f, rgb, 1000);
			}
			case VfxPayload.COMBO_FINISH -> {
				VfxFeel.impact(X[i], Y[i], Z[i], 0.7f, 14f, 3f, AssetCatalog.SND_CE_HIT_LIGHT, 0.9f);
				burst(i, SPARK, 12, 0.08f, 6f, rgb, 380);
				if (nearCamera(i, 20f)) {
					ClientImpact.freeze(70L);
				}
			}
			default -> {
			}
		}
	}

	private static void burst(int i, byte shape, int count, float size, float speed, int rgb, int ms) {
		int n = ClientConfig.particleCount(Math.max(1, Math.round(count * ClientConfig.vfxScale())), Math.max(1, count / 4));
		float cy = Y[i] + (KIND[i] == VfxPayload.DOMAIN || KIND[i] == VfxPayload.VICTORY || KIND[i] == VfxPayload.DODGE ? 1f : 0f);
		for (int k = 0; k < n; k++) {
			float ax = rnd() * 2f - 1f;
			float ay = shape == EMBER || shape == MOTE ? rnd() * 0.8f + 0.2f : rnd() * 2f - 1f;
			float az = rnd() * 2f - 1f;
			float l = Mth.sqrt(ax * ax + ay * ay + az * az) + 1e-4f;
			float v = speed * (0.4f + rnd() * 0.6f) / l;
			spawn(X[i], cy, Z[i], ax * v * 0.1f, ay * v * 0.1f, az * v * 0.1f, size * (0.6f + rnd() * 0.8f),
					shape == SPARK ? 0f : (shape == SMOKE ? -0.2f : -0.6f), ms, rgb, shape);
		}
	}

	/** Partículas contínuas: aura por família, fumaça com EA zerada, concentração e Técnica Reversa. */
	private static void flagParticles(ClientLevel level, double cx, double cy, double cz) {
		List<AbstractClientPlayer> players = level.players();
		float density = ClientConfig.particles / 100f;
		for (int i = 0, n = players.size(); i < n; i++) {
			AbstractClientPlayer p = players.get(i);
			if (p.isInvisible() || p.distanceToSqr(cx, cy, cz) > 32.0 * 32.0) {
				continue;
			}
			int flags = ClientSorcererState.entityFlags(p.getId());
			if (flags == 0) {
				continue;
			}
			float px = (float) p.getX();
			float py = (float) p.getY();
			float pz = (float) p.getZ();
			if ((flags & EntityFlagsPayload.REINFORCE) != 0) {
				if (ClientSorcererState.auraTier(p.getId()) == 0) {
					if (rnd() < 0.5f * density) {
						spawn(px + (rnd() - 0.5f) * 0.6f, py + 0.3f + rnd() * 1.4f, pz + (rnd() - 0.5f) * 0.6f,
								0f, 0.015f, 0f, 0.22f, -0.05f, 1400, 0x3A3A44, SMOKE);
					}
				} else if (rnd() < 0.9f * density) {
					familyParticle(p.getId(), flags, px, py, pz);
				}
			}
			if ((flags & EntityFlagsPayload.CONCENTRATE) != 0 && rnd() < 0.8f * density) {
				float a = rnd() * Mth.TWO_PI;
				spawn(px + Mth.cos(a) * 0.8f, py + 0.1f, pz + Mth.sin(a) * 0.8f, 0f, 0.05f + rnd() * 0.03f, 0f, 0.06f, -0.4f,
						1300, AuraRender.rgb(p.getId(), flags), MOTE);
			}
			if ((flags & EntityFlagsPayload.RCT & 0xFF) != 0 && rnd() < 0.9f * density) {
				float a = rnd() * Mth.TWO_PI;
				spawn(px + Mth.cos(a) * 0.45f, py + 0.8f + rnd() * 0.6f, pz + Mth.sin(a) * 0.45f, 0f, 0.03f, 0f, 0.07f, -0.3f,
						900, 0x6CF08A, MOTE);
			}
		}
	}

	/** Brasas nas Chamas, pétalas nas Plantas, faíscas no Infinito, gotas no Sangue, partículas de energia no resto. */
	private static void familyParticle(int id, int flags, float px, float py, float pz) {
		int fam = ClientSorcererState.auraFamily(id);
		int rgb = AuraRender.rgb(id, flags);
		float ox = px + (rnd() - 0.5f) * 0.7f;
		float oy = py + 0.2f + rnd() * 1.6f;
		float oz = pz + (rnd() - 0.5f) * 0.7f;
		boolean tinted = AuraRender.tone(flags) != AuraRender.TONE_BLUE;
		if (!tinted && fam == 9) {
			spawn(ox, oy, oz, (rnd() - 0.5f) * 0.02f, 0.06f + rnd() * 0.04f, (rnd() - 0.5f) * 0.02f, 0.07f, -0.5f, 800, 0xFF7A2A, EMBER);
		} else if (!tinted && fam == 10) {
			spawn(ox, oy + 0.4f, oz, (rnd() - 0.5f) * 0.04f, -0.02f, (rnd() - 0.5f) * 0.04f, 0.08f, 0.15f, 1300, 0x7AE06A, PETAL);
		} else if (!tinted && fam == 2) {
			spawn(ox, oy, oz, (rnd() - 0.5f) * 0.12f, (rnd() - 0.5f) * 0.12f, (rnd() - 0.5f) * 0.12f, 0.05f, 0f, 260, 0x9CC8FF, SPARK);
		} else if (!tinted && fam == 3) {
			spawn(ox, oy, oz, 0f, 0f, 0f, 0.05f, 0.9f, 700, 0xC8102E, DROP);
		} else {
			spawn(ox, oy, oz, 0f, 0.04f + rnd() * 0.03f, 0f, 0.05f, -0.3f, 900, rgb, MOTE);
		}
	}

	/** Partícula com velocidade em blocos/tick e gravidade em blocos/s² (negativa sobe). */
	public static void spawn(float x, float y, float z, float vxTick, float vyTick, float vzTick, float size, float grav,
			int ms, int rgb, byte shape) {
		int i = pnext;
		pnext = (pnext + 1) % PCAP;
		PX[i] = x;
		PY[i] = y;
		PZ[i] = z;
		PVX[i] = vxTick * 20f;
		PVY[i] = vyTick * 20f;
		PVZ[i] = vzTick * 20f;
		PSIZE[i] = size;
		PGRAV[i] = grav;
		PSTART[i] = Util.getMillis();
		PDUR[i] = ms;
		PRGB[i] = rgb;
		PSHAPE[i] = shape;
		palive = PCAP;
	}

	// =====================================================================================
	// Render
	// =====================================================================================

	private static void render(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		PoseStack pose = context.matrixStack();
		if (mc.level == null || pose == null) {
			return;
		}
		Camera camera = context.camera();
		Vec3 cam = camera.getPosition();
		Vector3f left = camera.getLeftVector();
		Vector3f up = camera.getUpVector();
		lx = left.x();
		ly = left.y();
		lz = left.z();
		upx = up.x();
		upy = up.y();
		upz = up.z();
		Vector3f look = camera.getLookVector();
		fwx = look.x();
		fwy = look.y();
		fwz = look.z();
		long now = Util.getMillis();
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Matrix4f mat = pose.last().pose();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		for (int pass = 0; pass < 2; pass++) {
			soft = pass == 0;
			RenderType type = soft ? VfxRenderTypes.SOFT : VfxRenderTypes.ADDITIVE;
			VertexConsumer vc = buffers.getBuffer(type);
			if (alive > 0) {
				for (int i = 0; i < CAP; i++) {
					if (DUR[i] == 0 || now < START[i]) {
						continue;
					}
					long e = now - START[i];
					if (e > DUR[i]) {
						continue;
					}
					float rx = (float) (X[i] - cam.x);
					float ry = (float) (Y[i] - cam.y);
					float rz = (float) (Z[i] - cam.z);
					if (rx * rx + ry * ry + rz * rz > 96f * 96f) {
						continue;
					}
					drawEffect(vc, mat, i, rx, ry, rz, e / (float) DUR[i], e, now);
				}
			}
			drawStates(vc, mat, mc.level, cam, partial, now);
			drawTrails(vc, mat, mc, cam, partial, now);
			drawDecals(vc, mat, cam, now);
			drawWarnings(vc, mat, cam, partial);
			drawParticles(vc, mat, cam, now);
			buffers.endBatch(type);
		}
	}

	private static void drawEffect(VertexConsumer vc, Matrix4f m, int i, float x, float y, float z, float t, long e, long now) {
		int rgb = RGB[i];
		float s = SCALE[i];
		float dx = DX[i], dy = DY[i], dz = DZ[i];
		int tick = (int) (e / 50L);
		int white = mixWhite(rgb, 0.7f);
		switch (KIND[i]) {
			case VfxPayload.SEAL, VfxPayload.CAST -> {
				boolean seal = KIND[i] == VfxPayload.SEAL;
				// Núcleo: clarão quase branco que estoura (easeOutBack) e some (easeOutExpo).
				sphere(vc, m, x, y, z, 0.16f * s * Easing.outBack(Math.min(1f, t * 3f)), 1f, white, alpha(1f - Easing.outExpo(t)), 0f, 0f);
				basis(dx, dy, dz);
				if (seal) {
					// Aura: dois anéis girando em volta da mão + casca que pulsa.
					float r = 0.35f * s * Easing.outExpo(t);
					float rot = t * Mth.TWO_PI;
					ringRotated(vc, m, x, y, z, r, 0.05f, rot, rgb, alpha(0.8f * (1f - Easing.inOutQuad(t))));
					ringRotated(vc, m, x, y, z, r * 0.8f, 0.04f, -rot * 1.5f + 1.2f, rgb, alpha(0.7f * (1f - Easing.inOutQuad(t))));
					sphere(vc, m, x, y, z, 0.3f * s * Easing.outExpo(t), 1f, rgb, alpha(0.35f * (1f - t)), 0.15f, e * 0.01f);
				} else {
					cone(vc, m, x, y, z, dx, dy, dz, 0.9f * s * Easing.outExpo(t), 0.25f * s, rgb, alpha(0.5f * (1f - Easing.inOutQuad(t))));
				}
				// Impacto: anel de choque perpendicular ao olhar, raios e (no tick) as faíscas.
				ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.2f + 1.4f * Easing.outExpo(t)) * s, 0.08f * (1f - t) + 0.01f, rgb,
						alpha(0.85f * (1f - Easing.outExpo(t))));
				radialBolts(vc, m, x, y, z, seal ? 3 : 2, 0.6f * s * Easing.outExpo(Math.min(1f, t * 2f)), SEED[i], tick, 0.025f,
						white, alpha(1f - Easing.inOutQuad(t)));
			}
			case VfxPayload.HEAVY_HIT, VfxPayload.COMBO_FINISH -> {
				boolean finish = KIND[i] == VfxPayload.COMBO_FINISH;
				sphere(vc, m, x, y, z, 0.35f * s * Easing.outBack(Math.min(1f, t * 2.5f)), 1f, white, alpha(Easing.flash(t, 0.08f)), 0f, 0f);
				basis(dx, dy, dz);
				cone(vc, m, x - dx * 0.3f, y - dy * 0.3f, z - dz * 0.3f, dx, dy, dz, 1.2f * s * Easing.outExpo(t), 0.6f * s, rgb,
						alpha(0.45f * (1f - Easing.inOutQuad(t))));
				if (finish) {
					ringRotated(vc, m, x, y, z, 0.6f * s * Easing.outExpo(t), 0.06f, t * 6f, rgb, alpha(0.7f * (1f - t)));
				}
				ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.3f + 1.7f * Easing.outExpo(t)) * s, 0.12f * (1f - t) + 0.01f, rgb,
						alpha(0.9f * (1f - Easing.outExpo(t))));
				ring(vc, m, x, y - 0.5f, z, 1f, 0f, 0f, 0f, 0f, 1f, (0.4f + 1.6f * Easing.outExpo(t)) * s, 0.1f * (1f - t) + 0.01f,
						rgb, alpha(0.5f * (1f - Easing.outExpo(t))));
				radialBolts(vc, m, x, y, z, finish ? 3 : 4, 1.0f * s * Easing.outExpo(Math.min(1f, t * 2f)), SEED[i], tick, 0.035f,
						white, alpha(1f - Easing.inOutQuad(t)));
			}
			case VfxPayload.KOKUSEN -> {
				// Núcleo: clarão branco curto e depois o "raio negro" (esfera escura) com borda vermelha.
				if (t < 0.15f) {
					sphere(vc, m, x, y, z, 0.7f * Easing.outBack(t / 0.15f), 1f, 0xFFFFFF, alpha(1f - Easing.inOutQuad(t / 0.15f)), 0f, 0f);
				}
				float core = 0.45f * Easing.outBack(Math.min(1f, t * 3f)) * (1f - Easing.inQuad(t));
				if (soft) {
					sphere(vc, m, x, y, z, core, 1f, 0x050005, alpha(0.9f * (1f - Easing.inOutQuad(t))), 0.2f, e * 0.02f);
				} else {
					sphere(vc, m, x, y, z, core * 1.25f, 1f, 0xFF1A2A, alpha(0.8f * (1f - Easing.inOutQuad(t))), 0.25f, e * 0.03f);
				}
				// Aura: raios pretos e vermelhos alternados, com jitter novo a cada tick.
				float boltLen = 1.6f * s * Easing.outExpo(Math.min(1f, t * 2f));
				radialBolts(vc, m, x, y, z, 8, boltLen, SEED[i], tick, 0.05f, soft ? 0x000000 : 0xFF2A3A,
						alpha((soft ? 0.95f : 1f) * (1f - Easing.inOutQuad(t))));
				shimmer(vc, m, x, y, z, 2.6f * s, t, e);
				basis(dx, dy, dz);
				if (!soft) {
					ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.3f + 2.3f * Easing.outExpo(t)) * s, 0.14f * (1f - t) + 0.01f,
							0xFF2A3A, alpha(0.95f * (1f - Easing.outExpo(t))));
					float t2 = Easing.clamp01((t - 0.15f) / 0.85f);
					if (t2 > 0f) {
						ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.3f + 2.8f * Easing.outExpo(t2)) * s, 0.08f * (1f - t2) + 0.01f,
								0xFF6070, alpha(0.7f * (1f - Easing.outExpo(t2))));
					}
				}
			}
			case VfxPayload.DIVERGENT -> {
				sphere(vc, m, x, y, z, 0.25f * Easing.outBack(Math.min(1f, t * 4f)), 1f, white, alpha(Easing.flash(t, 0.06f) * 0.7f), 0f, 0f);
				float t2 = Easing.clamp01((t - 0.3f) / 0.7f);
				if (t2 > 0f) {
					// Segundo impacto: a energia atrasada do Punho Divergente.
					sphere(vc, m, x, y, z, 0.55f * Easing.outBack(Math.min(1f, t2 * 3f)), 1f, mixWhite(rgb, 0.4f),
							alpha(1f - Easing.outExpo(t2)), 0.2f, e * 0.02f);
					basis(dx, dy, dz);
					ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.3f + 1.8f * Easing.outExpo(t2)) * s, 0.1f * (1f - t2) + 0.01f, rgb,
							alpha(0.9f * (1f - Easing.outExpo(t2))));
					radialBolts(vc, m, x, y, z, 4, 0.9f * Easing.outExpo(t2), SEED[i], tick, 0.03f, rgb, alpha(1f - t2));
				}
			}
			case VfxPayload.DOMAIN -> {
				float coreT = Easing.outExpo(Math.min(1f, t / 0.4f));
				sphere(vc, m, x, y + 1f, z, 2.4f * s * coreT, 1f, white, alpha(Easing.flash(t, 0.1f) * 0.8f), 0f, 0f);
				cylinder(vc, m, x, y, z, 1.4f * s * Easing.outBack(Math.min(1f, t * 2f)), 7f * s * Easing.outExpo(t), e * 0.004f, 0.18f,
						rgb, alpha(0.65f * (1f - Easing.inOutQuad(t))));
				for (int w = 0; w < 3; w++) {
					float tw = Easing.clamp01((t - w * 0.12f) / (1f - w * 0.12f));
					if (tw > 0f) {
						ring(vc, m, x, y + 0.05f, z, 1f, 0f, 0f, 0f, 0f, 1f, 12f * s * Easing.outExpo(tw), 0.35f * (1f - tw) + 0.02f, rgb,
								alpha(0.8f * (1f - Easing.outExpo(tw))));
					}
				}
				verticalBolts(vc, m, x, y, z, 10, 3.5f * s, 5f * s * Easing.outExpo(Math.min(1f, t * 2f)), SEED[i], tick, 0.06f,
						white, alpha(1f - Easing.inOutQuad(t)));
				// A barreira se fechando: casca que desce de 18 para 10 blocos e some.
				sphere(vc, m, x, y, z, (18f - 8f * Easing.outExpo(t)) * s, 1f, rgb, alpha(0.22f * (1f - Easing.inOutQuad(t))), 0.03f,
						e * 0.004f);
				shimmer(vc, m, x, y + 1f, z, 6f * s, t, e);
			}
			case VfxPayload.DODGE -> {
				sphere(vc, m, x, y + 1f, z, 0.25f * Easing.outBack(Math.min(1f, t * 3f)), 1f, white, alpha(1f - Easing.outExpo(t)), 0f, 0f);
				cylinder(vc, m, x, y, z, 0.35f, 1.9f, e * 0.01f, 0.1f, rgb, alpha(0.4f * (1f - Easing.inOutQuad(t))));
				ring(vc, m, x, y + 0.05f, z, 1f, 0f, 0f, 0f, 0f, 1f, 0.3f + 1.3f * Easing.outExpo(t), 0.08f * (1f - t) + 0.01f, rgb,
						alpha(0.8f * (1f - Easing.outExpo(t))));
			}
			case VfxPayload.VICTORY -> {
				sphere(vc, m, x, y + 1f, z, 0.3f * Easing.outBack(Math.min(1f, t * 2f)), 1f, white, alpha(1f - Easing.inOutQuad(t)), 0f, 0f);
				for (int r = 0; r < 3; r++) {
					float tr = Easing.clamp01((t - r * 0.1f) / (1f - r * 0.1f));
					if (tr > 0f) {
						float h = 2.2f * Easing.inOutQuad(tr);
						ring(vc, m, x, y + h, z, 1f, 0f, 0f, 0f, 0f, 1f, 0.9f - 0.4f * tr, 0.05f, rgb, alpha(0.8f * (1f - Easing.inQuad(tr))));
					}
				}
				ring(vc, m, x, y + 0.05f, z, 1f, 0f, 0f, 0f, 0f, 1f, 0.3f + 2.7f * Easing.outExpo(t), 0.12f * (1f - t) + 0.01f, rgb,
						alpha(0.7f * (1f - Easing.outExpo(t))));
			}
			default -> drawStyle(vc, m, i, x, y, z, t, e, tick, rgb, s, white);
		}
	}

	/** Estados contínuos por flag: coluna de energia (concentração) e núcleo + anéis verdes (Técnica Reversa). */
	private static void drawStates(VertexConsumer vc, Matrix4f m, ClientLevel level, Vec3 cam, float partial, long now) {
		if (soft) {
			return;
		}
		List<AbstractClientPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			AbstractClientPlayer p = players.get(i);
			int flags = ClientSorcererState.entityFlags(p.getId());
			if ((flags & (EntityFlagsPayload.CONCENTRATE | (EntityFlagsPayload.RCT & 0xFF))) == 0 || p.isInvisible()) {
				continue;
			}
			float x = (float) (Mth.lerp(partial, p.xo, p.getX()) - cam.x);
			float y = (float) (Mth.lerp(partial, p.yo, p.getY()) - cam.y);
			float z = (float) (Mth.lerp(partial, p.zo, p.getZ()) - cam.z);
			if (x * x + y * y + z * z > 32f * 32f) {
				continue;
			}
			float wave = 0.5f + 0.5f * Mth.sin(now / 260f + p.getId());
			if ((flags & EntityFlagsPayload.CONCENTRATE) != 0) {
				int rgb = AuraRender.rgb(p.getId(), flags);
				float pulse = Easing.inOutQuad(wave);
				sphere(vc, m, x, y + 0.05f, z, 0.6f, 0.12f, mixWhite(rgb, 0.5f), alpha(0.35f + 0.2f * pulse), 0f, 0f);
				cylinder(vc, m, x, y, z, 0.75f, 2.2f, now * 0.002f, 0.12f, rgb, alpha(0.22f + 0.12f * pulse));
				ring(vc, m, x, y + 0.04f, z, 1f, 0f, 0f, 0f, 0f, 1f, 0.8f + 0.15f * pulse, 0.05f, rgb, alpha(0.5f));
			}
			if ((flags & EntityFlagsPayload.RCT & 0xFF) != 0) {
				float pulse = Easing.inOutQuad(wave);
				sphere(vc, m, x, y + 1.25f, z, 0.18f + 0.06f * pulse, 1f, 0xD8FFE0, alpha(0.6f + 0.3f * pulse), 0f, 0f);
				float rot = now * 0.003f;
				basis(0f, 1f, 0f);
				ringRotated(vc, m, x, y + 1.15f, z, 0.55f, 0.04f, rot, 0x6CF08A, alpha(0.6f));
				basis(Mth.sin(rot), 0.6f, Mth.cos(rot));
				ringRotated(vc, m, x, y + 1.15f, z, 0.5f, 0.035f, -rot * 1.3f, 0x6CF08A, alpha(0.45f));
			}
		}
	}

	private static void drawParticles(VertexConsumer vc, Matrix4f m, Vec3 cam, long now) {
		if (palive == 0) {
			return;
		}
		int live = 0;
		for (int i = 0; i < PCAP; i++) {
			if (PDUR[i] == 0) {
				continue;
			}
			long e = now - PSTART[i];
			if (e > PDUR[i]) {
				PDUR[i] = 0;
				continue;
			}
			live++;
			byte shape = PSHAPE[i];
			if ((shape == SMOKE) != soft) {
				continue;
			}
			float t = e / (float) PDUR[i];
			float sec = e / 1000f;
			// Velocidade com easeOutCubic (perde força) + gravidade; alfa com fade suave.
			float travel = Easing.outCubic(t) * PDUR[i] / 1000f;
			float x = (float) (PX[i] + PVX[i] * travel - cam.x);
			float y = (float) (PY[i] + PVY[i] * travel - 0.5f * PGRAV[i] * sec * sec - cam.y);
			float z = (float) (PZ[i] + PVZ[i] * travel - cam.z);
			float a = shape == SMOKE ? 0.55f * Easing.flash(t, 0.2f) : Easing.flash(t, 0.1f);
			float size = PSIZE[i] * (shape == SMOKE ? 0.6f + 1.4f * Easing.outCubic(t) : (shape == EMBER ? 1f - 0.6f * t : 1f));
			int rgb = PRGB[i];
			if (shape == SPARK) {
				float vlen = Mth.sqrt(PVX[i] * PVX[i] + PVY[i] * PVY[i] + PVZ[i] * PVZ[i]) + 1e-4f;
				float k = size * 3f / vlen;
				bolt(vc, m, x, y, z, x - PVX[i] * k, y - PVY[i] * k, z - PVZ[i] * k, 1, 0f, 0, 0, size * 0.35f, mixWhite(rgb, 0.3f), alpha(a));
			} else {
				float rot = shape == PETAL ? t * 9f + i : 0.785f;
				billboard(vc, m, x, y, z, size, rot, rgb, alpha(a));
			}
		}
		palive = live;
	}

	// =====================================================================================
	// Estilos das técnicas (TECH_HIT) e dos efeitos antigos migrados
	// =====================================================================================

	private static void onStyleStart(int i, boolean heavyFx) {
		int rgb = RGB[i];
		float s = SCALE[i];
		byte shape = familyShape(FAM[i]);
		switch (KIND[i]) {
			case S_BURST -> {
				burst(i, shape, 12, 0.08f, 6f * Math.min(1.5f, s), rgb, 480);
				if (FAM[i] == 9) {
					burst(i, SMOKE, 4, 0.2f, 1.5f, 0x2A2626, 700);
				}
			}
			case S_ZONE -> zoneParticles(i, shape == SPARK ? MOTE : shape, rgb, s);
			case S_MARK -> burst(i, SPARK, 6, 0.05f, 4f, rgb, 320);
			case S_HEAL -> burst(i, MOTE, 14, 0.07f, 2.5f, rgb, 900);
			case S_WAVE -> burst(i, MOTE, 10, 0.07f, 5f * Math.min(2f, s), rgb, 600);
			case S_SHATTER -> burst(i, SPARK, 20, 0.08f, 8f * Math.min(1.5f, s), mixWhite(rgb, 0.3f), 520);
			case S_IMPLODE -> implodeParticles(i, rgb, s);
			case S_SLASH -> burst(i, SPARK, 10, 0.06f, 8f, mixWhite(rgb, 0.4f), 300);
			default -> {
			}
		}
		if (heavyFx) {
			VfxFeel.impact(X[i], Y[i], Z[i], 0.8f * Math.min(2f, s), 20f, 2f * Math.min(2f, s), VfxFeel.LOW_ONLY, 0.8f);
			if (KIND[i] == S_WAVE || KIND[i] == S_SHATTER) {
				decal(X[i], Y[i], Z[i], Math.min(2f, s), rgb);
			}
		}
	}

	/** Partícula própria da família: gotas no Sangue, brasas nas Chamas, pétalas nas Plantas. */
	private static byte familyShape(int fam) {
		return fam == 3 ? DROP : fam == 9 ? EMBER : fam == 10 ? PETAL : SPARK;
	}

	private static void zoneParticles(int i, byte shape, int rgb, float radius) {
		int n = ClientConfig.particleCount(Math.round(Math.min(24f, 6f * radius) * ClientConfig.vfxScale()), 3);
		for (int k = 0; k < n; k++) {
			float a = rnd() * Mth.TWO_PI;
			float r = radius * Mth.sqrt(rnd());
			spawn(X[i] + Mth.cos(a) * r, Y[i] + 0.1f, Z[i] + Mth.sin(a) * r, 0f, 0.04f + rnd() * 0.04f, 0f, 0.07f,
					shape == PETAL ? 0.1f : -0.3f, 900, rgb, shape);
		}
	}

	/** Azul: partículas puxadas para o centro (velocidade apontando para dentro). */
	private static void implodeParticles(int i, int rgb, float s) {
		int n = ClientConfig.particleCount(Math.round(18 * ClientConfig.vfxScale()), 4);
		for (int k = 0; k < n; k++) {
			float ax = rnd() * 2f - 1f, ay = rnd() * 2f - 1f, az = rnd() * 2f - 1f;
			float l = Mth.sqrt(ax * ax + ay * ay + az * az) + 1e-4f;
			float r = 1.6f * s;
			float px = ax / l * r, py = ay / l * r, pz = az / l * r;
			// Chega ao centro em ~0,5 s: velocidade por tick = distância / 10, com easeOutCubic no trajeto.
			spawn(X[i] + px, Y[i] + py, Z[i] + pz, -px / 10f, -py / 10f, -pz / 10f, 0.06f, 0f, 500, mixWhite(rgb, 0.3f), SPARK);
		}
	}

	private static void drawStyle(VertexConsumer vc, Matrix4f m, int i, float x, float y, float z, float t, long e, int tick,
			int rgb, float s, int white) {
		boolean low = ClientConfig.vfx == 0;
		switch (KIND[i]) {
			case S_BURST -> {
				// Núcleo branco que estoura, aura com distorção, anéis de choque e raios.
				sphere(vc, m, x, y, z, 0.3f * s * Easing.outBack(Math.min(1f, t * 3f)), 1f, white, alpha(1f - Easing.outExpo(t)), 0f, 0f);
				sphere(vc, m, x, y, z, 0.8f * s * Easing.outExpo(t), 1f, rgb, alpha(0.4f * (1f - Easing.inOutQuad(t))), 0.18f, e * 0.015f);
				basis(fwx, fwy, fwz);
				ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.3f + 1.6f * Easing.outExpo(t)) * s, 0.1f * (1f - t) + 0.01f, rgb,
						alpha(0.85f * (1f - Easing.outExpo(t))));
				if (!low) {
					ring(vc, m, x, y, z, 1f, 0f, 0f, 0f, 0f, 1f, (0.3f + 1.4f * Easing.outExpo(t)) * s, 0.08f * (1f - t) + 0.01f, rgb,
							alpha(0.6f * (1f - Easing.outExpo(t))));
					radialBolts(vc, m, x, y, z, 4, 0.9f * s * Easing.outExpo(Math.min(1f, t * 2f)), SEED[i], tick, 0.03f, white,
							alpha(1f - Easing.inOutQuad(t)));
				}
			}
			case S_ZONE -> {
				// Anel no chão que se abre até o raio, segundo anel atrasado, cilindro torcido baixo e núcleo.
				float r = s * Easing.outExpo(t * 1.6f);
				ring(vc, m, x, y + 0.06f, z, 1f, 0f, 0f, 0f, 0f, 1f, r, 0.22f, rgb, alpha(0.8f * (1f - Easing.inQuad(t))));
				float t2 = Easing.clamp01((t - 0.15f) / 0.85f);
				if (t2 > 0f && !low) {
					ring(vc, m, x, y + 0.06f, z, 1f, 0f, 0f, 0f, 0f, 1f, s * Easing.outExpo(t2) * 0.7f, 0.12f, white,
							alpha(0.6f * (1f - Easing.inQuad(t2))));
				}
				cylinder(vc, m, x, y, z, Math.max(0.2f, r * 0.9f), 1.2f, e * 0.004f, 0.08f, rgb, alpha(0.25f * (1f - Easing.inOutQuad(t))));
				sphere(vc, m, x, y + 0.2f, z, 0.25f * Easing.outBack(Math.min(1f, t * 3f)), 0.5f, white, alpha(0.8f * (1f - Easing.outExpo(t))),
						0f, 0f);
			}
			case S_MARK -> {
				sphere(vc, m, x, y, z, 0.14f * s * Easing.outBack(Math.min(1f, t * 3f)), 1f, white, alpha(1f - Easing.inOutQuad(t)), 0f, 0f);
				basis(fwx, fwy, fwz);
				float rot = Easing.outExpo(t) * Mth.PI;
				ringRotated(vc, m, x, y, z, 0.45f * s * Easing.outBack(Math.min(1f, t * 2.5f)), 0.04f, rot, rgb,
						alpha(0.85f * (1f - Easing.inOutQuad(t))));
				if (!low) {
					ringRotated(vc, m, x, y, z, 0.32f * s * Easing.outBack(Math.min(1f, t * 2.5f)), 0.03f, -rot * 1.4f + 1f, rgb,
							alpha(0.7f * (1f - Easing.inOutQuad(t))));
				}
			}
			case S_HEAL -> {
				sphere(vc, m, x, y + 0.9f, z, 0.25f * s * Easing.outBack(Math.min(1f, t * 2f)), 1f, white, alpha(0.8f * (1f - Easing.inOutQuad(t))),
						0f, 0f);
				for (int r = 0; r < (low ? 1 : 3); r++) {
					float tr = Easing.clamp01((t - r * 0.15f) / (1f - r * 0.15f));
					if (tr > 0f) {
						ring(vc, m, x, y + 0.1f + 1.8f * Easing.inOutQuad(tr), z, 1f, 0f, 0f, 0f, 0f, 1f, (0.8f - 0.3f * tr) * s, 0.05f, rgb,
								alpha(0.75f * (1f - Easing.inQuad(tr))));
					}
				}
			}
			case S_WAVE -> {
				sphere(vc, m, x, y, z, 0.3f * s * Easing.outBack(Math.min(1f, t * 3f)), 1f, white, alpha(1f - Easing.outExpo(t)), 0f, 0f);
				for (int w = 0; w < (low ? 1 : 3); w++) {
					float tw = Easing.clamp01((t - w * 0.1f) / (1f - w * 0.1f));
					if (tw > 0f) {
						ring(vc, m, x, y + 0.1f, z, 1f, 0f, 0f, 0f, 0f, 1f, 4f * s * Easing.outExpo(tw), 0.2f * (1f - tw) + 0.02f, rgb,
								alpha(0.75f * (1f - Easing.outExpo(tw))));
					}
				}
				basis(fwx, fwy, fwz);
				ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, 2f * s * Easing.outExpo(t), 0.1f * (1f - t) + 0.01f, white,
						alpha(0.5f * (1f - Easing.outExpo(t))));
				if (s >= 1f && !low) {
					shimmer(vc, m, x, y, z, 3f * s, t, e);
				}
			}
			case S_SHATTER -> {
				sphere(vc, m, x, y, z, 0.45f * s * Easing.outBack(Math.min(1f, t * 4f)), 1f, 0xFFFFFF, alpha(Easing.flash(t, 0.06f)), 0f, 0f);
				basis(fwx, fwy, fwz);
				ring(vc, m, x, y, z, ux, uy, uz, vx, vy, vz, (0.3f + 1.8f * Easing.outExpo(t)) * s, 0.12f * (1f - t) + 0.01f, rgb,
						alpha(0.9f * (1f - Easing.outExpo(t))));
				radialBolts(vc, m, x, y, z, low ? 3 : 6, 1.1f * s * Easing.outExpo(Math.min(1f, t * 2f)), SEED[i], tick, 0.035f,
						mixWhite(rgb, 0.5f), alpha(1f - Easing.inOutQuad(t)));
			}
			case S_IMPLODE -> {
				// Azul: anéis que fecham para o centro e esfera que cresce e colapsa.
				float collapse = 1f - Easing.outExpo(t);
				sphere(vc, m, x, y, z, 0.5f * s * Easing.outBack(Math.min(1f, t * 3f)) * (1f - Easing.inQuad(t)), 1f, white,
						alpha(0.9f * (1f - Easing.inQuad(t))), 0.15f, e * 0.03f);
				sphere(vc, m, x, y, z, 1.6f * s * collapse, 1f, rgb, alpha(0.35f * Easing.outCubic(t * 3f) * collapse), 0.2f, -e * 0.02f);
				basis(0f, 1f, 0f);
				ringRotated(vc, m, x, y, z, 1.5f * s * collapse + 0.1f, 0.06f, e * 0.012f, rgb, alpha(0.8f * (1f - Easing.inQuad(t))));
				if (!low) {
					basis(fwx, fwy, fwz);
					ringRotated(vc, m, x, y, z, 1.2f * s * collapse + 0.1f, 0.05f, -e * 0.015f, white, alpha(0.6f * (1f - Easing.inQuad(t))));
				}
			}
			case S_SLASH -> {
				// Santuário / Proporção: cortes em arco cruzados (preto por baixo, brilho por cima).
				int cuts = FAM[i] == 6 ? 1 : (low ? 2 : 3);
				for (int c = 0; c < cuts; c++) {
					float tc = Easing.clamp01((t - c * 0.08f) / 0.6f);
					if (tc <= 0f) {
						continue;
					}
					float fade = 1f - Easing.inQuad(Easing.clamp01((t - c * 0.08f - 0.3f) / 0.6f));
					float ang = hash(SEED[i], c, 0, 9) * Mth.PI;
					if (soft) {
						slashArc(vc, m, x, y, z, 1.0f * s, ang, Easing.outExpo(tc), 0.09f * s, 0x0A0508, alpha(0.8f * fade));
					} else {
						slashArc(vc, m, x, y, z, 1.0f * s, ang, Easing.outExpo(tc), 0.06f * s, rgb, alpha(0.9f * fade));
						slashArc(vc, m, x, y, z, 1.0f * s, ang, Easing.outExpo(tc), 0.022f * s, 0xFFFFFF, alpha(fade));
					}
				}
			}
			default -> {
			}
		}
	}

	/**
	 * Distorção de calor (imitação sem shader): anéis finos virados para a câmera, claros e escuros alternados,
	 * com o raio ondulando a cada quadro. Só na passada SOFT (o escuro precisa de mistura normal).
	 */
	private static void shimmer(VertexConsumer vc, Matrix4f m, float x, float y, float z, float maxR, float t, long e) {
		if (!soft || ClientConfig.vfx == 0 || ClientConfig.reduceMotion) {
			return;
		}
		basis(fwx, fwy, fwz);
		float fade = 1f - Easing.inOutQuad(t);
		for (int k = 0; k < 4; k++) {
			float r = maxR * Easing.outExpo(Easing.clamp01(t * 1.4f - k * 0.08f)) * (0.6f + 0.13f * k);
			if (r <= 0.05f) {
				continue;
			}
			wobbleRing(vc, m, x, y, z, r, 0.07f + 0.03f * k, (k & 1) == 0 ? 0xFFFFFF : 0x000000, alpha(0.14f * fade), e * 0.02f + k);
		}
	}

	private static void wobbleRing(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float r, float thick, int rgb, int a,
			float phase) {
		if (a <= 0) {
			return;
		}
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		for (int i = 0; i < SEG; i++) {
			float c0 = COS_SEG[i], s0 = SIN_SEG[i], c1 = COS_SEG[i + 1], s1 = SIN_SEG[i + 1];
			float w0 = r * (1f + 0.05f * Mth.sin(i * 1.7f + phase));
			float w1 = r * (1f + 0.05f * Mth.sin((i + 1) * 1.7f + phase));
			float o0 = w0 + thick, o1 = w1 + thick;
			vtx(vc, m, cx + (ux * c0 + vx * s0) * w0, cy + (uy * c0 + vy * s0) * w0, cz + (uz * c0 + vz * s0) * w0, cr, cg, cb, 0);
			vtx(vc, m, cx + (ux * c1 + vx * s1) * w1, cy + (uy * c1 + vy * s1) * w1, cz + (uz * c1 + vz * s1) * w1, cr, cg, cb, 0);
			vtx(vc, m, cx + (ux * c1 + vx * s1) * o1, cy + (uy * c1 + vy * s1) * o1, cz + (uz * c1 + vz * s1) * o1, cr, cg, cb, a);
			vtx(vc, m, cx + (ux * c0 + vx * s0) * o0, cy + (uy * c0 + vy * s0) * o0, cz + (uz * c0 + vz * s0) * o0, cr, cg, cb, a);
		}
	}

	/** Corte em arco no plano da tela, girado por ang; progress de 0 a 1 varre 150°; afina nas pontas. */
	private static void slashArc(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float r, float ang, float progress,
			float width, int rgb, int a) {
		if (a <= 0 || progress <= 0f) {
			return;
		}
		basis(fwx, fwy, fwz);
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		int segs = 14;
		float sweep = 2.6f * progress;
		float start = ang - 1.3f;
		// Centro do arco recuado para o corte passar pelo ponto do golpe.
		float ox = cx - (ux * Mth.cos(ang) + vx * Mth.sin(ang)) * r * 0.85f;
		float oy = cy - (uy * Mth.cos(ang) + vy * Mth.sin(ang)) * r * 0.85f;
		float oz = cz - (uz * Mth.cos(ang) + vz * Mth.sin(ang)) * r * 0.85f;
		for (int k = 0; k < segs; k++) {
			float f0 = k / (float) segs, f1 = (k + 1) / (float) segs;
			float a0 = start + sweep * f0, a1 = start + sweep * f1;
			float h0 = width * Mth.sin(f0 * Mth.PI), h1 = width * Mth.sin(f1 * Mth.PI);
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			int al0 = Math.round(a * (0.3f + 0.7f * f0)), al1 = Math.round(a * (0.3f + 0.7f * f1));
			vtx(vc, m, ox + (ux * c0 + vx * s0) * (r - h0), oy + (uy * c0 + vy * s0) * (r - h0), oz + (uz * c0 + vz * s0) * (r - h0), cr, cg, cb, al0);
			vtx(vc, m, ox + (ux * c1 + vx * s1) * (r - h1), oy + (uy * c1 + vy * s1) * (r - h1), oz + (uz * c1 + vz * s1) * (r - h1), cr, cg, cb, al1);
			vtx(vc, m, ox + (ux * c1 + vx * s1) * (r + h1), oy + (uy * c1 + vy * s1) * (r + h1), oz + (uz * c1 + vz * s1) * (r + h1), cr, cg, cb, al1);
			vtx(vc, m, ox + (ux * c0 + vx * s0) * (r + h0), oy + (uy * c0 + vy * s0) * (r + h0), oz + (uz * c0 + vz * s0) * (r + h0), cr, cg, cb, al0);
		}
	}

	// =====================================================================================
	// Rastro do soco e brilho da carga
	// =====================================================================================

	/** Ombro e mão do golpe em coordenadas do mundo (escreve em HX/HY/HZ). u = progresso do soco 0..1. */
	private static float hx, hy, hz;

	private static void handAt(Entity p, float partial, byte anim, float u) {
		float yaw = Mth.lerp(partial, ((net.minecraft.world.entity.LivingEntity) p).yBodyRotO,
				((net.minecraft.world.entity.LivingEntity) p).yBodyRot) * Mth.DEG_TO_RAD;
		float fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
		float rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
		float side = anim == AnimTiming.JAB_L ? -0.36f : 0.36f;
		double px = Mth.lerp(partial, p.xo, p.getX());
		double py = Mth.lerp(partial, p.yo, p.getY()) + 1.35;
		double pz = Mth.lerp(partial, p.zo, p.getZ());
		float fwd, lat, up;
		if (anim == AnimTiming.HOOK) {
			// Gancho: vem de fora para o centro.
			float a = (1f - u) * 1.3f;
			fwd = 0.25f + 0.55f * Mth.cos(a);
			lat = side + 0.55f * Mth.sin(a) * Math.signum(side);
			up = -0.05f;
		} else {
			fwd = -0.1f + 1.0f * u;
			lat = side * (1f - 0.6f * u);
			up = -0.2f + 0.15f * u;
		}
		hx = (float) (px + fx * fwd + rx * lat);
		hy = (float) (py + up);
		hz = (float) (pz + fz * fwd + rz * lat);
	}

	private static boolean hideForFirstPerson(Minecraft mc, Entity e) {
		return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
	}

	private static void drawTrails(VertexConsumer vc, Matrix4f m, Minecraft mc, Vec3 cam, float partial, long now) {
		if (soft || mc.level == null) {
			return;
		}
		for (int i = 0; i < TCAP; i++) {
			if (T_START[i] == 0L) {
				continue;
			}
			byte anim = T_ANIM[i];
			long e = now - T_START[i];
			int impactMs = AnimTiming.IMPACT[anim] * 50;
			if (e > impactMs + 220L) {
				T_START[i] = 0L;
				continue;
			}
			Entity p = mc.level.getEntity(T_ENTITY[i]);
			if (!(p instanceof net.minecraft.world.entity.LivingEntity) || hideForFirstPerson(mc, p)) {
				continue;
			}
			int flags = ClientSorcererState.entityFlags(p.getId());
			int rgb = (flags & EntityFlagsPayload.REINFORCE) != 0 ? AuraRender.rgb(p.getId(), flags) : 0xEAF2FF;
			if (anim == AnimTiming.CHARGE && e < impactMs) {
				// Anticipação: brilho que cresce na mão recuada durante a carga.
				float c = e / (float) impactMs;
				handAt(p, partial, anim, 0f);
				float r = 0.06f + 0.22f * Easing.inQuad(c);
				sphere(vc, m, (float) (hx - cam.x), (float) (hy - cam.y), (float) (hz - cam.z), r, 1f, mixWhite(rgb, 0.6f),
						alpha(0.5f + 0.4f * c), 0.2f, now * 0.02f);
				basis(fwx, fwy, fwz);
				ringRotated(vc, m, (float) (hx - cam.x), (float) (hy - cam.y), (float) (hz - cam.z), r * 2.2f, 0.03f, now * 0.01f, rgb,
						alpha(0.6f * c));
				continue;
			}
			long se = anim == AnimTiming.CHARGE ? e - impactMs + 100L : e;
			int window = anim == AnimTiming.CHARGE ? 100 : Math.max(50, impactMs);
			float u = Easing.outExpo(Easing.clamp01(se / (float) window));
			float fade = e > impactMs ? 1f - Easing.inQuad((e - impactMs) / 220f) : 1f;
			// Fita de 8 amostras atrás da mão, afinando e sumindo no fim.
			float wBase = anim == AnimTiming.FINISHER || anim == AnimTiming.COMBO_HEAVY || anim == AnimTiming.CHARGE ? 0.09f : 0.06f;
			float qx = 0f, qy = 0f, qz = 0f;
			for (int k = 0; k <= 8; k++) {
				float uk = Math.max(0f, u - k * 0.06f);
				handAt(p, partial, anim, uk);
				float cx = (float) (hx - cam.x), cy = (float) (hy - cam.y), cz = (float) (hz - cam.z);
				if (k > 0) {
					float w = wBase * (1f - k / 9f);
					bolt(vc, m, qx, qy, qz, cx, cy, cz, 1, 0f, 0, 0, w, k < 2 ? mixWhite(rgb, 0.6f) : rgb,
							alpha(fade * 0.85f * (1f - k / 9f)));
				}
				qx = cx;
				qy = cy;
				qz = cz;
			}
		}
	}

	/** Partículas sugadas para a mão durante a carga (anticipação). */
	private static void chargeParticles(ClientLevel level, long now) {
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < TCAP; i++) {
			if (T_START[i] == 0L || T_ANIM[i] != AnimTiming.CHARGE) {
				continue;
			}
			long e = now - T_START[i];
			if (e >= AnimTiming.IMPACT[AnimTiming.CHARGE] * 50L) {
				continue;
			}
			Entity p = level.getEntity(T_ENTITY[i]);
			if (!(p instanceof net.minecraft.world.entity.LivingEntity) || hideForFirstPerson(mc, p)) {
				continue;
			}
			handAt(p, 1f, AnimTiming.CHARGE, 0f);
			int flags = ClientSorcererState.entityFlags(p.getId());
			int rgb = (flags & EntityFlagsPayload.REINFORCE) != 0 ? AuraRender.rgb(p.getId(), flags) : 0xEAF2FF;
			for (int k = 0; k < 2; k++) {
				float ax = rnd() * 2f - 1f, ay = rnd() * 2f - 1f, az = rnd() * 2f - 1f;
				float l = Mth.sqrt(ax * ax + ay * ay + az * az) + 1e-4f;
				float ox = ax / l * 0.9f, oy = ay / l * 0.9f, oz = az / l * 0.9f;
				spawn(hx + ox, hy + oy, hz + oz, -ox / 8f, -oy / 8f, -oz / 8f, 0.04f, 0f, 400, rgb, SPARK);
			}
		}
	}

	// =====================================================================================
	// Decalques no chão e avisos de área
	// =====================================================================================

	/** Rachaduras no chão abaixo do ponto (procura o bloco sólido até 3 blocos para baixo). */
	private static void decal(float x, float y, float z, float scale, int rgb) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || ClientConfig.vfx == 0) {
			return;
		}
		int bx = Mth.floor(x), bz = Mth.floor(z);
		int top = Mth.floor(y);
		for (int by = top; by >= top - 3; by--) {
			SCAN.set(bx, by, bz);
			if (!level.getBlockState(SCAN).getCollisionShape(level, SCAN).isEmpty()) {
				int i = dnext;
				dnext = (dnext + 1) % DCAP;
				DXP[i] = x;
				DYP[i] = by + 1.02f;
				DZP[i] = z;
				DSCALE[i] = scale;
				DSTART[i] = Util.getMillis();
				DSEED[i] = (int) (rndBits() >>> 33);
				DRGB[i] = rgb;
				return;
			}
		}
	}

	private static void drawDecals(VertexConsumer vc, Matrix4f m, Vec3 cam, long now) {
		for (int i = 0; i < DCAP; i++) {
			if (DSTART[i] == 0L) {
				continue;
			}
			long e = now - DSTART[i];
			if (e > DECAL_MS) {
				DSTART[i] = 0L;
				continue;
			}
			float x = (float) (DXP[i] - cam.x), y = (float) (DYP[i] - cam.y), z = (float) (DZP[i] - cam.z);
			if (x * x + y * y + z * z > 48f * 48f) {
				continue;
			}
			float t = e / (float) DECAL_MS;
			float grow = Easing.outExpo(Math.min(1f, e / 180f));
			int seed = DSEED[i];
			float s = DSCALE[i];
			if (soft) {
				int a = alpha(0.75f * (1f - Easing.inQuad(Easing.clamp01((t - 0.5f) / 0.5f))));
				crack(vc, m, x, y, z, s * 1.6f * grow, seed, 0x120E0E, a, 0.07f * s);
			} else if (e < 900L) {
				int a = alpha(0.9f * (1f - Easing.outExpo(e / 900f)));
				crack(vc, m, x, y + 0.005f, z, s * 1.6f * grow, seed, mixWhite(DRGB[i], 0.3f), a, 0.03f * s);
			}
		}
	}

	/** 7 rachaduras radiais em zigue-zague (fixas pela semente), deitadas no chão. */
	private static void crack(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float len, int seed, int rgb, int a,
			float width) {
		if (a <= 0 || len <= 0.01f) {
			return;
		}
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		for (int k = 0; k < 7; k++) {
			float ang = k * Mth.TWO_PI / 7f + hash(seed, k, 1, 1) * 0.4f;
			float l = len * (0.6f + 0.4f * (hash(seed, k, 2, 2) * 0.5f + 0.5f));
			float px = cx, pz = cz;
			for (int sgm = 1; sgm <= 4; sgm++) {
				float f = sgm / 4f;
				float a2 = ang + hash(seed, k, sgm, 3) * 0.35f;
				float qx = cx + Mth.cos(a2) * l * f, qz = cz + Mth.sin(a2) * l * f;
				float dxs = qx - px, dzs = qz - pz;
				float dl = Mth.sqrt(dxs * dxs + dzs * dzs) + 1e-5f;
				float w = width * (1f - 0.7f * f);
				float nx = -dzs / dl * w, nz = dxs / dl * w;
				vtx(vc, m, px - nx, cy, pz - nz, cr, cg, cb, a);
				vtx(vc, m, px + nx, cy, pz + nz, cr, cg, cb, a);
				vtx(vc, m, qx + nx, cy, qz + nz, cr, cg, cb, a);
				vtx(vc, m, qx - nx, cy, qz - nz, cr, cg, cb, a);
				px = qx;
				pz = qz;
			}
		}
	}

	/** Avisos de área (Erupção, Meteoro, Raízes, Roxo, Fuga): borda fixa pulsando e anel que se fecha até o golpe. */
	private static void drawWarnings(VertexConsumer vc, Matrix4f m, Vec3 cam, float partial) {
		if (soft) {
			return;
		}
		for (int i = 0; i < InnateFx.WARN_CAP; i++) {
			int left = InnateFx.warnTicksLeft(i);
			if (left <= 0) {
				continue;
			}
			float x = (float) (InnateFx.warnX(i) - cam.x), y = (float) (InnateFx.warnY(i) - cam.y), z = (float) (InnateFx.warnZ(i) - cam.z);
			float r = InnateFx.warnRadius(i);
			int rgb = InnateFx.warnRgb(i);
			float k = Easing.clamp01((left - partial) / InnateFx.warnTicksTotal(i));
			float pulse = 0.5f + 0.5f * Mth.sin(Util.getMillis() / 90f);
			ring(vc, m, x, y, z, 1f, 0f, 0f, 0f, 0f, 1f, r, 0.18f, rgb, alpha(0.55f + 0.35f * pulse));
			ring(vc, m, x, y, z, 1f, 0f, 0f, 0f, 0f, 1f, Math.max(0.05f, r * Easing.inOutQuad(k)), 0.12f, mixWhite(rgb, 0.4f),
					alpha(0.9f));
			// Preenchimento fraco que fica mais forte perto do golpe.
			ring(vc, m, x, y - 0.01f, z, 1f, 0f, 0f, 0f, 0f, 1f, r * 0.5f, r, rgb, alpha(0.08f + 0.18f * (1f - k)));
		}
	}

	// =====================================================================================
	// Linhas de velocidade (esquiva / investida do próprio jogador)
	// =====================================================================================

	private static void drawSpeedLines(GuiGraphics g) {
		long e = Util.getMillis() - speedStart;
		if (e >= SPEED_MS || ClientConfig.reduceMotion || ClientConfig.vfx == 0) {
			return;
		}
		float t = e / (float) SPEED_MS;
		int a = alpha(0.55f * Easing.flash(t, 0.15f));
		if (a <= 0) {
			return;
		}
		int w = g.guiWidth(), h = g.guiHeight();
		float cx = w / 2f, cy = h / 2f;
		float maxR = Mth.sqrt(cx * cx + cy * cy);
		Matrix4f m = g.pose().last().pose();
		VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
		for (int k = 0; k < 28; k++) {
			float ang = k * Mth.TWO_PI / 28f + hash(k, 3, 0, 1) * 0.1f;
			float inner = maxR * (0.55f + 0.2f * (hash(k, 5, 0, 2) * 0.5f + 0.5f)) - 30f * Easing.outExpo(t);
			float c = Mth.cos(ang), s = Mth.sin(ang);
			float half = 2.5f + 2f * (hash(k, 7, 0, 3) * 0.5f + 0.5f);
			float px = -s * half, py = c * half;
			vc.addVertex(m, cx + c * maxR + px, cy + s * maxR + py, 0f).setColor(255, 255, 255, a);
			vc.addVertex(m, cx + c * maxR - px, cy + s * maxR - py, 0f).setColor(255, 255, 255, a);
			vc.addVertex(m, cx + c * inner, cy + s * inner, 0f).setColor(255, 255, 255, 0);
			vc.addVertex(m, cx + c * inner, cy + s * inner, 0f).setColor(255, 255, 255, 0);
		}
		g.flush();
	}

	// =====================================================================================
	// Primitivas (coordenadas já relativas à câmera)
	// =====================================================================================

	/** Esfera (achatada por ySquash) com distorção procedural opcional (wobble) girando com phase. */
	static void sphere(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float r, float ySquash, int rgb, int a,
			float wobble, float phase) {
		if (r <= 0.001f || a <= 0) {
			return;
		}
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		for (int j = 0; j < LAT; j++) {
			for (int i = 0; i < LON; i++) {
				float r00 = r * (1f + wobble * Mth.sin(i * 3f + phase) * COS_LAT[j]);
				float r01 = r * (1f + wobble * Mth.sin((i + 1) * 3f + phase) * COS_LAT[j]);
				float r10 = r * (1f + wobble * Mth.sin(i * 3f + phase) * COS_LAT[j + 1]);
				float r11 = r * (1f + wobble * Mth.sin((i + 1) * 3f + phase) * COS_LAT[j + 1]);
				vtx(vc, m, cx + r00 * COS_LAT[j] * COS_LON[i], cy + r00 * SIN_LAT[j] * ySquash, cz + r00 * COS_LAT[j] * SIN_LON[i], cr, cg, cb, a);
				vtx(vc, m, cx + r01 * COS_LAT[j] * COS_LON[i + 1], cy + r01 * SIN_LAT[j] * ySquash, cz + r01 * COS_LAT[j] * SIN_LON[i + 1], cr, cg, cb, a);
				vtx(vc, m, cx + r11 * COS_LAT[j + 1] * COS_LON[i + 1], cy + r11 * SIN_LAT[j + 1] * ySquash,
						cz + r11 * COS_LAT[j + 1] * SIN_LON[i + 1], cr, cg, cb, a);
				vtx(vc, m, cx + r10 * COS_LAT[j + 1] * COS_LON[i], cy + r10 * SIN_LAT[j + 1] * ySquash, cz + r10 * COS_LAT[j + 1] * SIN_LON[i],
						cr, cg, cb, a);
			}
		}
	}

	/** Anel no plano (u, v), entre r - thick/2 e r + thick/2. */
	static void ring(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float aux, float auy, float auz,
			float avx, float avy, float avz, float r, float thick, int rgb, int a) {
		if (r <= 0.001f || a <= 0) {
			return;
		}
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		float r0 = Math.max(0f, r - thick * 0.5f);
		float r1 = r + thick * 0.5f;
		for (int i = 0; i < SEG; i++) {
			float c0 = COS_SEG[i], s0 = SIN_SEG[i], c1 = COS_SEG[i + 1], s1 = SIN_SEG[i + 1];
			vtx(vc, m, cx + (aux * c0 + avx * s0) * r0, cy + (auy * c0 + avy * s0) * r0, cz + (auz * c0 + avz * s0) * r0, cr, cg, cb, a);
			vtx(vc, m, cx + (aux * c1 + avx * s1) * r0, cy + (auy * c1 + avy * s1) * r0, cz + (auz * c1 + avz * s1) * r0, cr, cg, cb, a);
			vtx(vc, m, cx + (aux * c1 + avx * s1) * r1, cy + (auy * c1 + avy * s1) * r1, cz + (auz * c1 + avz * s1) * r1, cr, cg, cb, 0);
			vtx(vc, m, cx + (aux * c0 + avx * s0) * r1, cy + (auy * c0 + avy * s0) * r1, cz + (auz * c0 + avz * s0) * r1, cr, cg, cb, 0);
		}
	}

	/** Anel no plano (u, v) da base atual, girado em torno do eixo da base e inclinado (rotação procedural). */
	static void ringRotated(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float r, float thick, float rot,
			int rgb, int a) {
		float c = Mth.cos(rot), s = Mth.sin(rot);
		// u' = u*c + v*s ; v' = (v*c - u*s) inclinado para o eixo (u x v) em 35°.
		float au = ux * c + vx * s, auy2 = uy * c + vy * s, auz2 = uz * c + vz * s;
		float bvx = vx * c - ux * s, bvy = vy * c - uy * s, bvz = vz * c - uz * s;
		float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
		float tc = 0.82f, ts = 0.57f;
		ring(vc, m, cx, cy, cz, au, auy2, auz2, bvx * tc + nx * ts, bvy * tc + ny * ts, bvz * tc + nz * ts, r, thick, rgb, a);
	}

	/** Cilindro vertical aberto, torcido e com o raio ondulando (aura procedural); alfa some no topo. */
	private static void cylinder(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float r, float h, float twist,
			float wobble, int rgb, int a) {
		if (r <= 0.001f || h <= 0.001f || a <= 0) {
			return;
		}
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		int rows = 4;
		for (int row = 0; row < rows; row++) {
			float y0 = h * row / rows, y1 = h * (row + 1) / rows;
			int a0 = Math.round(a * (1f - Easing.inQuad(row / (float) rows)));
			int a1 = Math.round(a * (1f - Easing.inQuad((row + 1) / (float) rows)));
			float t0 = twist + row * 0.35f, t1 = twist + (row + 1) * 0.35f;
			for (int i = 0; i < LON; i++) {
				float ang0 = i * Mth.TWO_PI / LON, ang1 = (i + 1) * Mth.TWO_PI / LON;
				float rr00 = r * (1f + wobble * Mth.sin(ang0 * 3f + t0 * 4f));
				float rr01 = r * (1f + wobble * Mth.sin(ang1 * 3f + t0 * 4f));
				float rr10 = r * (1f + wobble * Mth.sin(ang0 * 3f + t1 * 4f));
				float rr11 = r * (1f + wobble * Mth.sin(ang1 * 3f + t1 * 4f));
				vtx(vc, m, cx + Mth.cos(ang0 + t0) * rr00, cy + y0, cz + Mth.sin(ang0 + t0) * rr00, cr, cg, cb, a0);
				vtx(vc, m, cx + Mth.cos(ang1 + t0) * rr01, cy + y0, cz + Mth.sin(ang1 + t0) * rr01, cr, cg, cb, a0);
				vtx(vc, m, cx + Mth.cos(ang1 + t1) * rr11, cy + y1, cz + Mth.sin(ang1 + t1) * rr11, cr, cg, cb, a1);
				vtx(vc, m, cx + Mth.cos(ang0 + t1) * rr10, cy + y1, cz + Mth.sin(ang0 + t1) * rr10, cr, cg, cb, a1);
			}
		}
	}

	/** Cone com ápice em (cx, cy, cz) abrindo na direção (dx, dy, dz); a base some (alfa 0). */
	static void cone(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float dx, float dy, float dz, float len,
			float radius, int rgb, int a) {
		if (len <= 0.001f || a <= 0) {
			return;
		}
		basis(dx, dy, dz);
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		float bx = cx + dx * len, by = cy + dy * len, bz = cz + dz * len;
		float r = radius * Easing.outCubic(Math.min(1f, len));
		for (int i = 0; i < LON; i++) {
			float c0 = COS_LON[i], s0 = SIN_LON[i], c1 = COS_LON[i + 1], s1 = SIN_LON[i + 1];
			vtx(vc, m, cx, cy, cz, cr, cg, cb, a);
			vtx(vc, m, cx, cy, cz, cr, cg, cb, a);
			vtx(vc, m, bx + (ux * c1 + vx * s1) * r, by + (uy * c1 + vy * s1) * r, bz + (uz * c1 + vz * s1) * r, cr, cg, cb, 0);
			vtx(vc, m, bx + (ux * c0 + vx * s0) * r, by + (uy * c0 + vy * s0) * r, bz + (uz * c0 + vz * s0) * r, cr, cg, cb, 0);
		}
	}

	/** Raios a partir do centro em direções sorteadas pela semente (mesmas durante o efeito). */
	static void radialBolts(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, int count, float len, int seed,
			int tick, float width, int rgb, int a) {
		if (len <= 0.01f || a <= 0) {
			return;
		}
		for (int k = 0; k < count; k++) {
			float ax = hash(seed, k, 0, 1), ay = hash(seed, k, 0, 2) * 0.6f, az = hash(seed, k, 0, 3);
			float l = Mth.sqrt(ax * ax + ay * ay + az * az) + 1e-4f;
			bolt(vc, m, cx, cy, cz, cx + ax / l * len, cy + ay / l * len, cz + az / l * len, 6, len * 0.12f, seed + k * 31, tick, width,
					rgb, a);
		}
	}

	/** Raios verticais do chão para cima, num círculo. */
	private static void verticalBolts(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, int count, float radius, float h,
			int seed, int tick, float width, int rgb, int a) {
		if (h <= 0.01f || a <= 0) {
			return;
		}
		for (int k = 0; k < count; k++) {
			float ang = k * Mth.TWO_PI / count + hash(seed, k, 0, 4) * 0.3f;
			float bx = cx + Mth.cos(ang) * radius, bz = cz + Mth.sin(ang) * radius;
			bolt(vc, m, bx, cy, bz, bx, cy + h, bz, 8, 0.35f, seed + k * 17, tick, width, rgb, a);
		}
	}

	/** Raio segmentado: pontos internos com jitter novo a cada tick; fita virada para a câmera (na origem). */
	static void bolt(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, int segs,
			float jitter, int seed, int tick, float width, int rgb, int a) {
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		float px = ax, py = ay, pz = az;
		for (int s = 1; s <= segs; s++) {
			float f = s / (float) segs;
			float qx = ax + (bx - ax) * f, qy = ay + (by - ay) * f, qz = az + (bz - az) * f;
			if (s < segs && jitter > 0f) {
				qx += hash(seed, s, tick, 5) * jitter;
				qy += hash(seed, s, tick, 6) * jitter;
				qz += hash(seed, s, tick, 7) * jitter;
			}
			// Lado = (segmento x vetor até a câmera), normalizado.
			float sx = qx - px, sy = qy - py, sz = qz - pz;
			float wx = sy * pz - sz * py, wy = sz * px - sx * pz, wz = sx * py - sy * px;
			float wl = Mth.sqrt(wx * wx + wy * wy + wz * wz);
			if (wl > 1e-6f) {
				float k = width * (1f - 0.5f * f) / wl;
				wx *= k;
				wy *= k;
				wz *= k;
				vtx(vc, m, px - wx, py - wy, pz - wz, cr, cg, cb, a);
				vtx(vc, m, px + wx, py + wy, pz + wz, cr, cg, cb, a);
				vtx(vc, m, qx + wx, qy + wy, qz + wz, cr, cg, cb, a);
				vtx(vc, m, qx - wx, qy - wy, qz - wz, cr, cg, cb, a);
			}
			px = qx;
			py = qy;
			pz = qz;
		}
	}

	/** Losango virado para a câmera, girado por rot. */
	private static void billboard(VertexConsumer vc, Matrix4f m, float x, float y, float z, float size, float rot, int rgb, int a) {
		if (a <= 0) {
			return;
		}
		int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
		float c = Mth.cos(rot) * size, s = Mth.sin(rot) * size;
		// Dois eixos no plano da tela: e1 = left*c + up*s ; e2 = -left*s + up*c.
		float e1x = lx * c + upx * s, e1y = ly * c + upy * s, e1z = lz * c + upz * s;
		float e2x = -lx * s + upx * c, e2y = -ly * s + upy * c, e2z = -lz * s + upz * c;
		vtx(vc, m, x + e1x, y + e1y, z + e1z, cr, cg, cb, a);
		vtx(vc, m, x + e2x, y + e2y, z + e2z, cr, cg, cb, a);
		vtx(vc, m, x - e1x, y - e1y, z - e1z, cr, cg, cb, a);
		vtx(vc, m, x - e2x, y - e2y, z - e2z, cr, cg, cb, a);
	}

	private static void vtx(VertexConsumer vc, Matrix4f m, float x, float y, float z, int r, int g, int b, int a) {
		vc.addVertex(m, x, y, z).setColor(r, g, b, a);
	}

	/** u e v perpendiculares a (dx, dy, dz) (que deve ser unitário). */
	static void basis(float dx, float dy, float dz) {
		float rx, ry, rz;
		if (Math.abs(dy) > 0.95f) {
			rx = 1f;
			ry = 0f;
			rz = 0f;
		} else {
			rx = 0f;
			ry = 1f;
			rz = 0f;
		}
		// u = normalize(d x r) ; v = d x u
		float ax = dy * rz - dz * ry, ay = dz * rx - dx * rz, az = dx * ry - dy * rx;
		float l = Mth.sqrt(ax * ax + ay * ay + az * az) + 1e-6f;
		ux = ax / l;
		uy = ay / l;
		uz = az / l;
		vx = dy * uz - dz * uy;
		vy = dz * ux - dx * uz;
		vz = dx * uy - dy * ux;
	}

	private static int alpha(float a) {
		return Mth.clamp(Math.round(a * 255f), 0, 255);
	}

	static int mixWhite(int rgb, float k) {
		int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
		r += Math.round((255 - r) * k);
		g += Math.round((255 - g) * k);
		b += Math.round((255 - b) * k);
		return (r << 16) | (g << 8) | b;
	}

	/** Ruído determinístico em -1..1 (sem estado): mesma semente + tick = mesmo jitter no quadro. */
	private static float hash(int seed, int a, int b, int c) {
		int h = seed * 0x27d4eb2d + a * 0x165667b1 + b * 0x9E3779B9 + c * 0x85EBCA6B;
		h ^= h >>> 15;
		h *= 0x2C1B3C6D;
		h ^= h >>> 12;
		h *= 0x297A2D39;
		h ^= h >>> 15;
		return (h & 0xFFFF) / 32767.5f - 1f;
	}

	private static long rndBits() {
		seedState ^= seedState << 13;
		seedState ^= seedState >>> 7;
		seedState ^= seedState << 17;
		return seedState;
	}

	private static float rnd() {
		return (rndBits() >>> 40) / (float) (1L << 24);
	}
}
