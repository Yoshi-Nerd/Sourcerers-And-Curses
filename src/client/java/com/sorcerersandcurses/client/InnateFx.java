package com.sorcerersandcurses.client;

import com.sorcerersandcurses.net.FxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

/**
 * Partículas e sons das técnicas inatas, classes e ferramentas (Fase 3), montados no cliente a partir
 * de um pacote por efeito. Padrão de VFX (Etapa 4): o efeito principal é a camada do {@code VfxRenderer};
 * as partículas vanilla daqui ficaram como detalhe secundário (contagem reduzida).
 */
public final class InnateFx {
	private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.78f, 0.8f, 0.85f), 0.8f);
	private static final DustParticleOptions IRON = new DustParticleOptions(new Vector3f(0.32f, 0.33f, 0.36f), 1.3f);
	private static final DustParticleOptions RUST = new DustParticleOptions(new Vector3f(0.6f, 0.25f, 0.12f), 1.0f);
	private static final DustParticleOptions BELL = new DustParticleOptions(new Vector3f(0.9f, 0.75f, 0.35f), 1.1f);
	private static final DustParticleOptions MIRROR = new DustParticleOptions(new Vector3f(0.75f, 0.95f, 1f), 0.9f);
	private static final DustParticleOptions ASH = new DustParticleOptions(new Vector3f(0.25f, 0.24f, 0.24f), 1.6f);
	private static final DustParticleOptions HEAL = new DustParticleOptions(new Vector3f(0.45f, 1f, 0.55f), 1.0f);
	private static final DustParticleOptions ORIGIN = new DustParticleOptions(new Vector3f(0.6f, 0.45f, 1f), 1.2f);
	private static final DustParticleOptions SILENCE = new DustParticleOptions(new Vector3f(0.55f, 0.55f, 0.7f), 0.9f);
	// Feedback v3
	private static final DustParticleOptions WIND = new DustParticleOptions(new Vector3f(0.85f, 0.97f, 0.92f), 1.0f);
	private static final DustParticleOptions THUNDER = new DustParticleOptions(new Vector3f(1f, 0.3f, 0.35f), 1.0f);
	private static final DustParticleOptions THUNDER_CORE = new DustParticleOptions(new Vector3f(1f, 0.85f, 0.9f), 0.7f);
	private static final DustParticleOptions FROST = new DustParticleOptions(new Vector3f(0.7f, 0.9f, 1f), 1.1f);
	private static final DustParticleOptions STONE = new DustParticleOptions(new Vector3f(0.55f, 0.47f, 0.38f), 1.5f);
	private static final DustParticleOptions LEAF = new DustParticleOptions(new Vector3f(0.36f, 0.75f, 0.3f), 1.1f);
	private static final DustParticleOptions FLESH = new DustParticleOptions(new Vector3f(0.78f, 0.42f, 0.5f), 1.1f);
	private static final DustParticleOptions SOUL = new DustParticleOptions(new Vector3f(0.55f, 0.3f, 0.85f), 1.4f);
	private static final DustParticleOptions SWAP = new DustParticleOptions(new Vector3f(1f, 0.78f, 0.35f), 1.0f);
	// Feedback v4
	private static final DustParticleOptions VENOM = new DustParticleOptions(new Vector3f(0.55f, 0.85f, 0.2f), 1.1f);
	private static final DustParticleOptions MIASMA = new DustParticleOptions(new Vector3f(0.42f, 0.55f, 0.2f), 1.8f);
	private static final DustParticleOptions FEVER = new DustParticleOptions(new Vector3f(0.95f, 0.45f, 0.25f), 1.0f);
	private static final DustParticleOptions EXORCISE_GLOW = new DustParticleOptions(new Vector3f(0.72f, 0.5f, 1f), 0.9f);
	private static final DustParticleOptions EXORCISE_LIGHT = new DustParticleOptions(new Vector3f(0.95f, 0.92f, 1f), 0.6f);
	// Fase 10: habilidades ativas das árvores
	private static final DustParticleOptions SLAM_ORANGE = new DustParticleOptions(new Vector3f(0.95f, 0.44f, 0.22f), 1.45f);
	private static final DustParticleOptions SIPHON_CRIMSON = new DustParticleOptions(new Vector3f(0.88f, 0.14f, 0.36f), 0.95f);
	private static final DustParticleOptions COUNTER_GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.78f, 0.28f), 0.85f);
	private static final DustParticleOptions SENSE_TEAL = new DustParticleOptions(new Vector3f(0.35f, 0.88f, 0.75f), 1.05f);
	// Fase 6.5 (Bloco A): Barreira Simples, Técnica Reversa e Votos
	private static final DustParticleOptions SIMPLE_CYAN = new DustParticleOptions(new Vector3f(0.42f, 0.85f, 1.0f), 0.95f);
	private static final DustParticleOptions RCT_GOLD = new DustParticleOptions(new Vector3f(0.55f, 1.0f, 0.74f), 0.9f);
	private static final DustParticleOptions RCT_WHITE = new DustParticleOptions(new Vector3f(0.95f, 1.0f, 0.88f), 1.35f);
	private static final DustParticleOptions VOW_RED = new DustParticleOptions(new Vector3f(0.90f, 0.12f, 0.28f), 1.3f);

	// Círculos de aviso que se fecham (Erupção, Meteoro, Raízes): pool fixo, sem alocar por tick.
	public static final int WARN_CAP = 8;
	private static final double[] WX = new double[WARN_CAP];
	private static final double[] WY = new double[WARN_CAP];
	private static final double[] WZ = new double[WARN_CAP];
	private static final float[] WR = new float[WARN_CAP];
	private static final int[] WLEFT = new int[WARN_CAP];
	private static final int[] WTOTAL = new int[WARN_CAP];
	private static final ParticleOptions[] WTYPE = new ParticleOptions[WARN_CAP];
	private static final int[] WRGB = new int[WARN_CAP];
	private static final DustParticleOptions WARN_ORANGE = new DustParticleOptions(new Vector3f(1f, 0.42f, 0.1f), 1.0f);
	private static final DustParticleOptions WARN_PURPLE = new DustParticleOptions(new Vector3f(0.7f, 0.3f, 1f), 1.2f);
	private static final DustParticleOptions WARN_GREEN = new DustParticleOptions(new Vector3f(0.4f, 0.9f, 0.3f), 1.0f);
	private static int warnNext;

	private InnateFx() {}

	public static void init() {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> tickWarnings(mc));
	}

	private static void addWarning(double x, double y, double z, float radius, int ticks, ParticleOptions type) {
		int i = warnNext;
		warnNext = (warnNext + 1) % WARN_CAP;
		WX[i] = x;
		WY[i] = y + 0.12;
		WZ[i] = z;
		WR[i] = radius;
		WLEFT[i] = ticks;
		WTOTAL[i] = ticks;
		WTYPE[i] = type;
		WRGB[i] = type == WARN_PURPLE ? 0xB34DFF : type == WARN_GREEN ? 0x66E64D : 0xFF6A1A;
	}

	/** Fração restante do aviso {@code i} (0 = inativo). Leitura para o indicador de borda da HUD. */
	public static float warnFraction(int i) {
		return WLEFT[i] <= 0 ? 0f : WLEFT[i] / (float) WTOTAL[i];
	}

	public static double warnX(int i) {
		return WX[i];
	}

	public static double warnZ(int i) {
		return WZ[i];
	}

	public static float warnRadius(int i) {
		return WR[i];
	}

	public static double warnY(int i) {
		return WY[i];
	}

	public static int warnTicksLeft(int i) {
		return WLEFT[i];
	}

	public static int warnTicksTotal(int i) {
		return WTOTAL[i];
	}

	public static int warnRgb(int i) {
		return WRGB[i];
	}

	/** Vanilla só como detalhe: ~40% da contagem original, escalada pela opção de partículas. */
	private static int secondary(int count) {
		return Math.max(1, ClientConfig.particleCount(count * 2 / 5, 1));
	}

	/** Borda externa fixa (a cada 2 ticks) e anel interno que encolhe até o centro quando o golpe cai. */
	private static void tickWarnings(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null) {
			return;
		}
		for (int i = 0; i < WARN_CAP; i++) {
			if (WLEFT[i] <= 0) {
				continue;
			}
			WLEFT[i]--;
			// Os anéis principais (borda e o que se fecha) são desenhados pelo VfxRenderer; aqui só faíscas na borda.
			if ((WLEFT[i] & 3) == 0) {
				ring(level, WTYPE[i], WX[i], WY[i], WZ[i], WR[i], 20);
			}
		}
	}

	public static void play(FxPayload p) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		double x = p.x();
		double y = p.y();
		double z = p.z();
		RandomSource r = level.random;
		com.sorcerersandcurses.client.vfx.VfxRenderer.fromFx(p.kind(), x, y, z);
		switch (p.kind()) {
			case FxPayload.WARN_FIRE -> {
				addWarning(x, y, z, 4.0f, 15, WARN_ORANGE);
				sound(level, x, y, z, SoundEvents.FIRECHARGE_USE, 0.7f, 0.8f);
			}
			case FxPayload.WARN_METEOR -> {
				addWarning(x, y, z, 6.0f, 30, WARN_ORANGE);
				sound(level, x, y, z, SoundEvents.BLAZE_AMBIENT, 1f, 0.5f);
			}
			case FxPayload.WARN_FUGA -> {
				addWarning(x, y, z, 5.5f, 15, WARN_ORANGE);
				sound(level, x, y, z, SoundEvents.BLAZE_SHOOT, 1f, 0.5f);
			}
			case FxPayload.WARN_PURPLE -> {
				addWarning(x, y, z, 5.5f, 20, WARN_PURPLE);
				sound(level, x, y, z, SoundEvents.BEACON_POWER_SELECT, 1f, 0.6f);
			}
			case FxPayload.WARN_ROOTS -> {
				addWarning(x, y, z, 4.5f, 10, WARN_GREEN);
				sound(level, x, y, z, SoundEvents.ROOTS_PLACE, 0.8f, 0.8f);
			}
			case FxPayload.THREAD -> {
				burst(level, r, THREAD, x, y, z, 14, 0.6);
				sound(level, x, y, z, SoundEvents.TRIPWIRE_ATTACH, 0.8f, 1.4f);
			}
			case FxPayload.TRAP_SET -> {
				ring(level, THREAD, x, y + 0.1, z, 2.5, 16);
				sound(level, x, y, z, SoundEvents.TRIPWIRE_CLICK_ON, 0.8f, 1.0f);
			}
			case FxPayload.TRAP_SNAP -> {
				ring(level, THREAD, x, y + 0.2, z, 3.0, 24);
				burst(level, r, THREAD, x, y + 0.6, z, 20, 1.5);
				sound(level, x, y, z, SoundEvents.TRIPWIRE_CLICK_OFF, 1f, 0.6f);
			}
			case FxPayload.FLAME_BURST -> {
				burst(level, r, ParticleTypes.FLAME, x, y, z, 22, 1.2);
				burst(level, r, ParticleTypes.LARGE_SMOKE, x, y, z, 6, 0.8);
				sound(level, x, y, z, SoundEvents.BLAZE_SHOOT, 0.8f, 0.9f);
			}
			case FxPayload.FLAME_ZONE -> {
				ring(level, ParticleTypes.FLAME, x, y + 0.1, z, 4.0, 18);
				burst(level, r, ParticleTypes.SMALL_FLAME, x, y + 0.2, z, 8, 2.5);
				if (r.nextInt(3) == 0) {
					sound(level, x, y, z, SoundEvents.FIRE_AMBIENT, 0.6f, 1f);
				}
			}
			case FxPayload.CANDLE -> {
				burst(level, r, ParticleTypes.SMALL_FLAME, x, y, z, 6, 0.2);
				sound(level, x, y, z, SoundEvents.CANDLE_HIT, 1f, 1.2f);
			}
			case FxPayload.IRON_SEED -> {
				burst(level, r, IRON, x, y, z, 8, 0.4);
				sound(level, x, y, z, SoundEvents.CHAIN_PLACE, 0.7f, 1.4f);
			}
			case FxPayload.IRON_BURST -> {
				burst(level, r, IRON, x, y, z, 20, 1.2);
				burst(level, r, RUST, x, y, z, 10, 1.0);
				burst(level, r, ParticleTypes.CRIT, x, y, z, 10, 1.0);
				sound(level, x, y, z, SoundEvents.ANVIL_LAND, 0.5f, 1.5f);
			}
			case FxPayload.BELL -> {
				ring(level, BELL, x, y, z, 2.0, 18);
				sound(level, x, y, z, SoundEvents.BELL_BLOCK, 1f, 0.8f);
			}
			case FxPayload.BELL_BIG -> {
				ring(level, BELL, x, y, z, 4.0, 32);
				ring(level, BELL, x, y + 0.6, z, 2.5, 20);
				level.addParticle(ParticleTypes.SONIC_BOOM, x, y + 0.5, z, 0, 0, 0);
				sound(level, x, y, z, SoundEvents.BELL_BLOCK, 1.5f, 0.5f);
				sound(level, x, y, z, SoundEvents.BELL_RESONATE, 1f, 0.7f);
			}
			case FxPayload.DIRGE -> {
				ring(level, BELL, x, y + 0.2, z, 5.5, 20);
				if (r.nextInt(4) == 0) {
					sound(level, x, y, z, SoundEvents.BELL_RESONATE, 0.4f, 0.6f);
				}
			}
			case FxPayload.SILENCE -> {
				burst(level, r, SILENCE, x, y, z, 8, 0.3);
				level.addParticle(ParticleTypes.NOTE, x, y + 0.4, z, 0, 0, 0);
			}
			case FxPayload.MIRROR -> {
				burst(level, r, MIRROR, x, y, z, 16, 0.8);
				burst(level, r, ParticleTypes.END_ROD, x, y, z, 6, 0.6);
				sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.4f);
			}
			case FxPayload.MIRROR_SHATTER -> {
				burst(level, r, MIRROR, x, y, z, 24, 1.4);
				sound(level, x, y, z, SoundEvents.GLASS_BREAK, 0.9f, 1.2f);
			}
			case FxPayload.ASH -> {
				burst(level, r, ASH, x, y, z, 18, 1.2);
				burst(level, r, ParticleTypes.ASH, x, y, z, 20, 1.5);
				sound(level, x, y, z, SoundEvents.SAND_BREAK, 0.8f, 0.7f);
			}
			case FxPayload.ASH_ZONE -> {
				burst(level, r, ParticleTypes.ASH, x, y + 0.5, z, 24, 3.0);
				burst(level, r, ASH, x, y + 0.5, z, 10, 3.0);
			}
			case FxPayload.CURSED_TOOL -> burst(level, r, ORIGIN, x, y, z, 6, 0.4);
			case FxPayload.TAME -> {
				burst(level, r, ORIGIN, x, y, z, 18, 0.7);
				burst(level, r, ParticleTypes.SOUL, x, y, z, 6, 0.5);
				sound(level, x, y, z, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.4f, 1.6f);
			}
			case FxPayload.HEAL_AURA -> ring(level, HEAL, x, y, z, 2.0, 10);
			case FxPayload.ORIGIN -> {
				burst(level, r, ORIGIN, x, y, z, 30, 1.0);
				ring(level, ORIGIN, x, y - 0.5, z, 1.5, 20);
				sound(level, x, y, z, SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.2f);
			}
			// ---------- Feedback v3 ----------
			case FxPayload.WIND -> {
				burst(level, r, WIND, x, y, z, 14, 1.4);
				burst(level, r, ParticleTypes.CLOUD, x, y, z, 6, 1.2);
				sound(level, x, y, z, SoundEvents.BREEZE_SHOOT, 0.6f, 1.2f);
			}
			case FxPayload.WIND_UP -> {
				ring(level, WIND, x, y - 0.4, z, 1.6, 16);
				burst(level, r, ParticleTypes.CLOUD, x, y - 0.5, z, 10, 1.0);
				sound(level, x, y, z, SoundEvents.BREEZE_JUMP, 0.8f, 1.0f);
			}
			case FxPayload.VORTEX -> {
				ring(level, WIND, x, y + 0.2, z, 4.5, 18);
				ring(level, WIND, x, y + 0.9, z, 2.5, 12);
				ring(level, WIND, x, y + 1.6, z, 1.0, 8);
				if (r.nextInt(3) == 0) {
					sound(level, x, y, z, SoundEvents.BREEZE_IDLE_GROUND, 0.6f, 0.7f);
				}
			}
			case FxPayload.SPARK -> {
				burst(level, r, THUNDER, x, y, z, 12, 0.9);
				burst(level, r, THUNDER_CORE, x, y, z, 6, 0.5);
				burst(level, r, ParticleTypes.ELECTRIC_SPARK, x, y, z, 10, 0.8);
				sound(level, x, y, z, SoundEvents.TRIDENT_THUNDER.value(), 0.25f, 1.8f);
			}
			case FxPayload.FLASH -> {
				burst(level, r, THUNDER, x, y, z, 18, 0.8);
				burst(level, r, ParticleTypes.ELECTRIC_SPARK, x, y, z, 14, 1.0);
				sound(level, x, y, z, SoundEvents.ENDERMAN_TELEPORT, 0.5f, 1.7f);
			}
			case FxPayload.STATIC -> {
				burst(level, r, ParticleTypes.ELECTRIC_SPARK, x, y, z, 8, 0.7);
				burst(level, r, THUNDER_CORE, x, y, z, 4, 0.4);
				sound(level, x, y, z, SoundEvents.COPPER_BULB_TURN_ON, 0.6f, 1.6f);
			}
			case FxPayload.FROST -> {
				burst(level, r, FROST, x, y, z, 14, 0.8);
				burst(level, r, ParticleTypes.SNOWFLAKE, x, y, z, 10, 0.8);
				sound(level, x, y, z, SoundEvents.POWDER_SNOW_STEP, 1f, 0.8f);
			}
			case FxPayload.FROST_ZONE -> {
				ring(level, FROST, x, y + 0.1, z, 4.0, 20);
				burst(level, r, ParticleTypes.SNOWFLAKE, x, y + 0.4, z, 12, 4.0);
				if (r.nextInt(3) == 0) {
					sound(level, x, y, z, SoundEvents.POWDER_SNOW_PLACE, 0.5f, 0.7f);
				}
			}
			case FxPayload.ICE_SHATTER -> {
				burst(level, r, FROST, x, y, z, 22, 1.4);
				burst(level, r, ParticleTypes.SNOWFLAKE, x, y, z, 14, 1.2);
				sound(level, x, y, z, SoundEvents.GLASS_BREAK, 0.8f, 0.6f);
			}
			case FxPayload.STONE -> {
				burst(level, r, STONE, x, y, z, 22, 1.4);
				burst(level, r, ParticleTypes.POOF, x, y, z, 6, 1.0);
				sound(level, x, y, z, SoundEvents.STONE_BREAK, 1f, 0.6f);
			}
			case FxPayload.QUAKE -> {
				ring(level, STONE, x, y + 0.1, z, 2.0, 14);
				ring(level, STONE, x, y + 0.1, z, 4.0, 22);
				ring(level, STONE, x, y + 0.1, z, 6.0, 30);
				sound(level, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 0.5f);
			}
			case FxPayload.BOULDER_WARN -> {
				ring(level, STONE, x, y + 0.1, z, 4.0, 22);
				burst(level, r, STONE, x, y + 5, z, 8, 2.5);
				sound(level, x, y, z, SoundEvents.GRAVEL_FALL, 0.8f, 0.6f);
			}
			case FxPayload.ROOTS -> {
				burst(level, r, LEAF, x, y, z, 14, 0.9);
				burst(level, r, ParticleTypes.COMPOSTER, x, y, z, 8, 0.8);
				sound(level, x, y, z, SoundEvents.ROOTS_BREAK, 1f, 0.8f);
			}
			case FxPayload.THORN_ZONE -> {
				ring(level, LEAF, x, y + 0.1, z, 4.0, 18);
				burst(level, r, ParticleTypes.SPORE_BLOSSOM_AIR, x, y + 0.5, z, 6, 4.0);
				if (r.nextInt(3) == 0) {
					sound(level, x, y, z, SoundEvents.SWEET_BERRY_BUSH_PLACE, 0.5f, 0.8f);
				}
			}
			case FxPayload.FLESH -> {
				burst(level, r, FLESH, x, y, z, 16, 0.8);
				burst(level, r, SOUL, x, y, z, 6, 0.6);
				sound(level, x, y, z, SoundEvents.SLIME_SQUISH, 0.7f, 0.6f);
			}
			case FxPayload.SOUL_BURST -> {
				burst(level, r, SOUL, x, y, z, 26, 1.6);
				burst(level, r, ParticleTypes.SOUL, x, y, z, 10, 1.2);
				sound(level, x, y, z, SoundEvents.WARDEN_SONIC_BOOM, 0.3f, 1.6f);
			}
			case FxPayload.SWAP -> {
				burst(level, r, SWAP, x, y, z, 14, 0.9);
				burst(level, r, ParticleTypes.REVERSE_PORTAL, x, y, z, 10, 0.8);
				sound(level, x, y, z, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.6f, 1.3f);
			}
			case FxPayload.ESCAPE -> {
				burst(level, r, SWAP, x, y, z, 24, 1.2);
				ring(level, SWAP, x, y - 0.4, z, 1.4, 18);
				sound(level, x, y, z, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 0.8f);
			}
			case FxPayload.TOXIN -> {
				burst(level, r, VENOM, x, y, z, 12, 0.7);
				burst(level, r, ParticleTypes.ITEM_SLIME, x, y, z, 5, 0.5);
				sound(level, x, y, z, SoundEvents.SLIME_SQUISH_SMALL, 0.7f, 1.4f);
			}
			case FxPayload.MIASMA -> {
				ring(level, MIASMA, x, y + 0.2, z, 3.5, 16);
				burst(level, r, MIASMA, x, y + 0.6, z, 10, 3.5);
				if (r.nextInt(3) == 0) {
					sound(level, x, y, z, SoundEvents.BREWING_STAND_BREW, 0.3f, 0.6f);
				}
			}
			case FxPayload.FEVER -> {
				burst(level, r, FEVER, x, y, z, 12, 0.8);
				rise(level, r, ParticleTypes.SMOKE, x, y + 0.3, z, 4, 0.5, 0.05);
				sound(level, x, y, z, SoundEvents.FIRE_EXTINGUISH, 0.3f, 1.6f);
			}
			case FxPayload.DELIRIUM -> {
				burst(level, r, EXORCISE_GLOW, x, y, z, 10, 1.2);
				burst(level, r, ParticleTypes.WITCH, x, y, z, 10, 1.0);
				sound(level, x, y, z, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5f, 0.7f);
			}
			case FxPayload.EXORCISE -> {
				// Fumaça escura subindo e brilho claro/roxo que se desfaz para cima.
				rise(level, r, ParticleTypes.LARGE_SMOKE, x, y, z, 10, 0.6, 0.07);
				rise(level, r, ParticleTypes.SMOKE, x, y + 0.3, z, 8, 0.7, 0.1);
				rise(level, r, EXORCISE_GLOW, x, y + 0.2, z, 10, 0.8, 0.12);
				rise(level, r, EXORCISE_LIGHT, x, y + 0.5, z, 6, 0.6, 0.16);
				sound(level, x, y, z, SoundEvents.SOUL_ESCAPE.value(), 0.8f, 0.9f);
			}
			case FxPayload.HUMANITY -> {
				burst(level, r, SOUL, x, y, z, 50, 2.0);
				burst(level, r, FLESH, x, y, z, 30, 1.6);
				ring(level, SOUL, x, y - 0.5, z, 2.5, 32);
				burst(level, r, ParticleTypes.SCULK_SOUL, x, y, z, 12, 1.5);
			}
			case FxPayload.AURA_SLAM -> {
				ring(level, SLAM_ORANGE, x, y + 0.1, z, 1.6, 14);
				ring(level, STONE, x, y + 0.12, z, 3.2, 22);
				ring(level, SLAM_ORANGE, x, y + 0.14, z, 4.6, 28);
				burst(level, r, ParticleTypes.POOF, x, y + 0.25, z, 10, 1.6);
				sound(level, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.55f, 0.65f);
				sound(level, x, y, z, SoundEvents.ANVIL_LAND, 0.35f, 0.75f);
			}
			case FxPayload.SIPHON_MARK -> {
				ring(level, SIPHON_CRIMSON, x, y, z, 0.65, 10);
				rise(level, r, SIPHON_CRIMSON, x, y, z, 5, 0.55, 0.06);
			}
			case FxPayload.COUNTER_STANCE -> {
				ring(level, COUNTER_GOLD, x, y + 0.15, z, 0.95, 14);
				burst(level, r, ParticleTypes.ELECTRIC_SPARK, x, y + 0.3, z, 4, 0.6);
			}
			case FxPayload.SENSE_WAVE -> {
				ring(level, SENSE_TEAL, x, y + 0.1, z, 2.0, 18);
				ring(level, SENSE_TEAL, x, y + 0.2, z, 4.5, 28);
				ring(level, SENSE_TEAL, x, y + 0.3, z, 7.0, 36);
				sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f, 1.35f);
			}
			case FxPayload.SIMPLE_DOMAIN -> {
				ring(level, SIMPLE_CYAN, x, y + 0.08, z, 3.5, 28);
				ring(level, ParticleTypes.END_ROD, x, y + 0.15, z, 3.5, 8);
			}
			case FxPayload.RCT_HEAL -> {
				rise(level, r, RCT_GOLD, x, y, z, 8, 0.75, 0.08);
				burst(level, r, ParticleTypes.END_ROD, x, y + 0.2, z, 3, 0.6);
			}
			case FxPayload.RCT_PULSE -> {
				ring(level, RCT_WHITE, x, y + 0.15, z, 2.2, 20);
				ring(level, RCT_GOLD, x, y + 0.25, z, 4.0, 28);
				burst(level, r, ParticleTypes.END_ROD, x, y + 0.3, z, 14, 1.4);
				sound(level, x, y, z, SoundEvents.BEACON_POWER_SELECT, 0.85f, 1.65f);
			}
			case FxPayload.VOW_BREAK -> {
				ring(level, VOW_RED, x, y + 0.2, z, 1.5, 20);
				burst(level, r, VOW_RED, x, y + 0.4, z, 18, 1.0);
				sound(level, x, y, z, SoundEvents.GLASS_BREAK, 0.9f, 0.55f);
				sound(level, x, y, z, SoundEvents.ANVIL_LAND, 0.45f, 0.6f);
			}
			case FxPayload.DOMAIN_OPEN -> {
				ring(level, ORIGIN, x, y, z, 4.0, 28);
				ring(level, ORIGIN, x, y + 0.5, z, 8.0, 36);
				burst(level, r, ParticleTypes.END_ROD, x, y + 1.0, z, 24, 3.0);
				sound(level, x, y, z, SoundEvents.BEACON_ACTIVATE, 1.0f, 0.65f);
			}
			case FxPayload.DOMAIN_CLASH -> {
				burst(level, r, ParticleTypes.FLASH, x, y + 0.5, z, 2, 0.4);
				burst(level, r, ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z, 26, 2.4);
				sound(level, x, y, z, SoundEvents.TRIDENT_THUNDER.value(), 0.7f, 1.2f);
			}
			case FxPayload.DOMAIN_SHATTER -> {
				ring(level, VOW_RED, x, y + 0.5, z, 5.0, 28);
				burst(level, r, ParticleTypes.EXPLOSION, x, y + 0.8, z, 4, 2.0);
				sound(level, x, y, z, SoundEvents.GLASS_BREAK, 1.0f, 0.5f);
				sound(level, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 0.7f);
			}
			case FxPayload.DOMAIN_WALL -> {
				ring(level, ORIGIN, x, y, z, 0.9, 12);
				burst(level, r, ParticleTypes.ELECTRIC_SPARK, x, y, z, 8, 0.7);
				sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_HIT, 0.75f, 0.75f);
			}
			default -> {
			}
		}
	}

	private static void burst(ClientLevel level, RandomSource r, ParticleOptions type, double x, double y, double z, int count,
			double spread) {
		count = secondary(count);
		for (int i = 0; i < count; i++) {
			level.addParticle(type, x + (r.nextDouble() - 0.5) * spread, y + (r.nextDouble() - 0.5) * spread,
					z + (r.nextDouble() - 0.5) * spread, (r.nextDouble() - 0.5) * 0.1, r.nextDouble() * 0.08,
					(r.nextDouble() - 0.5) * 0.1);
		}
	}

	/** Partículas que sobem (velocidade vertical fixa e leve espalhamento). */
	private static void rise(ClientLevel level, RandomSource r, ParticleOptions type, double x, double y, double z, int count,
			double spread, double up) {
		count = secondary(count);
		for (int i = 0; i < count; i++) {
			level.addParticle(type, x + (r.nextDouble() - 0.5) * spread, y + r.nextDouble() * spread,
					z + (r.nextDouble() - 0.5) * spread, (r.nextDouble() - 0.5) * 0.02, up * (0.6 + r.nextDouble() * 0.8),
					(r.nextDouble() - 0.5) * 0.02);
		}
	}

	private static void ring(ClientLevel level, ParticleOptions type, double x, double y, double z, double radius, int count) {
		count = secondary(count);
		for (int i = 0; i < count; i++) {
			double a = i * (Math.PI * 2 / count);
			level.addParticle(type, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 0, 0.02, 0);
		}
	}

	private static void sound(ClientLevel level, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
		level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, volume, pitch, false);
	}

	private static void sound(ClientLevel level, double x, double y, double z,
			net.minecraft.core.Holder<SoundEvent> sound, float volume, float pitch) {
		level.playLocalSound(x, y, z, sound.value(), SoundSource.PLAYERS, volume, pitch, false);
	}
}
