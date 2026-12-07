package com.sorcerersandcurses.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcerersandcurses.SorcerersMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Preferências só do cliente (Fase 6B): estilo e escala da HUD, tremor, partículas, vinheta, flash e
 * alerta de EA baixa. Fica em {@code config/sorcerers-client.json}; lido uma vez ao iniciar e salvo a cada
 * mudança na tela de opções ou no comando {@code /schud}. Campos estáticos primitivos: a HUD lê sem custo.
 */
public final class ClientConfig {
	public static final int STYLE_CLASSIC = 0;
	public static final int STYLE_ANIME = 1;

	public static final int[] SCALE_STEPS = {75, 90, 100, 110, 125, 150};
	public static final int[] SHAKE_STEPS = {0, 25, 50, 75, 100};
	public static final int[] PARTICLE_STEPS = {25, 50, 75, 100};

	/** Estilo da HUD: 0 = atual (clássico), 1 = novo (tinta / anime). */
	public static int hudStyle = STYLE_ANIME;
	/** Escala da HUD em %. */
	public static int hudScale = 100;
	/** Intensidade do tremor de câmera em % (0 desliga). */
	public static int shake = 100;
	/** Densidade das partículas de técnica em %. */
	public static int particles = 100;
	public static boolean vignette = true;
	public static boolean screenFlash = true;
	public static boolean lowEnergyAlert = true;
	/** Hitstop visual nos golpes fortes. */
	public static boolean hitstop = true;
	/** Barras ficam translúcidas fora de combate. */
	public static boolean autoHide = true;
	/** Paleta para daltonismo (Okabe-Ito) na vida, energia, estamina e árvore. */
	public static boolean colorblind = false;
	/** Desliga pulsos, reflexos e faíscas decorativas. */
	public static boolean reduceMotion = false;
	/** Intensidade dos efeitos em camadas (VFX): 0 baixa, 1 média, 2 alta. */
	public static int vfx = 2;
	private static final float[] VFX_SCALE = {0.45f, 0.75f, 1f};
	/** Quantas vezes a dica da Técnica Reversa já apareceu (some depois de 3). */
	public static int hintReverse;

	private ClientConfig() {}

	public static boolean anime() {
		return hudStyle == STYLE_ANIME;
	}

	public static float hudScaleF() {
		return hudScale / 100f;
	}

	/** Quantidade de partículas aplicando a densidade (nunca abaixo de {@code min}). */
	/** Multiplicador da intensidade dos efeitos (tremor, FOV, partículas próprias e camadas extras). */
	public static float vfxScale() {
		return VFX_SCALE[vfx < 0 || vfx > 2 ? 2 : vfx];
	}

	public static int particleCount(int count, int min) {
		return particles >= 100 ? count : Math.max(min, count * particles / 100);
	}

	/** Próximo valor de uma lista de passos (volta ao início no fim). */
	public static int next(int[] steps, int current) {
		for (int i = 0; i < steps.length; i++) {
			if (steps[i] == current) {
				return steps[(i + 1) % steps.length];
			}
		}
		return steps[steps.length - 1];
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("sorcerers-client.json");
	}

	public static void load() {
		Path p = file();
		if (!Files.exists(p)) {
			save();
			return;
		}
		try {
			JsonObject o = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
			hudStyle = o.has("hudStyle") ? (o.get("hudStyle").getAsInt() == STYLE_CLASSIC ? STYLE_CLASSIC : STYLE_ANIME) : hudStyle;
			hudScale = clamp(o, "hudScale", hudScale, 50, 200);
			shake = clamp(o, "shake", shake, 0, 100);
			particles = clamp(o, "particles", particles, 10, 100);
			vignette = o.has("vignette") ? o.get("vignette").getAsBoolean() : vignette;
			screenFlash = o.has("screenFlash") ? o.get("screenFlash").getAsBoolean() : screenFlash;
			lowEnergyAlert = o.has("lowEnergyAlert") ? o.get("lowEnergyAlert").getAsBoolean() : lowEnergyAlert;
			hitstop = o.has("hitstop") ? o.get("hitstop").getAsBoolean() : hitstop;
			autoHide = o.has("autoHide") ? o.get("autoHide").getAsBoolean() : autoHide;
			colorblind = o.has("colorblind") ? o.get("colorblind").getAsBoolean() : colorblind;
			reduceMotion = o.has("reduceMotion") ? o.get("reduceMotion").getAsBoolean() : reduceMotion;
			hintReverse = clamp(o, "hintReverse", hintReverse, 0, 99);
			vfx = clamp(o, "vfx", vfx, 0, 2);
		} catch (RuntimeException | IOException e) {
			SorcerersMod.LOGGER.warn("sorcerers-client.json inválido, usando padrões: {}", e.toString());
		}
	}

	public static void save() {
		JsonObject o = new JsonObject();
		o.addProperty("hudStyle", hudStyle);
		o.addProperty("hudScale", hudScale);
		o.addProperty("shake", shake);
		o.addProperty("particles", particles);
		o.addProperty("vignette", vignette);
		o.addProperty("screenFlash", screenFlash);
		o.addProperty("lowEnergyAlert", lowEnergyAlert);
		o.addProperty("hitstop", hitstop);
		o.addProperty("autoHide", autoHide);
		o.addProperty("colorblind", colorblind);
		o.addProperty("reduceMotion", reduceMotion);
		o.addProperty("hintReverse", hintReverse);
		o.addProperty("vfx", vfx);
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), o.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			SorcerersMod.LOGGER.warn("não foi possível salvar sorcerers-client.json: {}", e.toString());
		}
	}

	private static int clamp(JsonObject o, String key, int def, int min, int max) {
		return o.has(key) ? Math.max(min, Math.min(max, o.get(key).getAsInt())) : def;
	}
}
