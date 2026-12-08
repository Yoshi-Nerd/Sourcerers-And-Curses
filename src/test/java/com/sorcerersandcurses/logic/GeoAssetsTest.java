package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Regras do tools/asset_producer conferidas nos arquivos do jar: UV, glowmask, ossos e animação idle. */
class GeoAssetsTest {
	private static InputStream open(String path) {
		InputStream in = GeoAssetsTest.class.getResourceAsStream("/assets/sorcerers/" + path);
		assertNotNull(in, "falta " + path);
		return in;
	}

	private static JsonObject json(String path) throws Exception {
		try (InputStream in = open(path)) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static BufferedImage png(String path) throws Exception {
		try (InputStream in = open(path)) {
			return ImageIO.read(in);
		}
	}

	@Test
	void itensEArmadurasConferem() throws Exception {
		for (String id : GeoAssets.ITEMS) {
			check(GeoAssets.KIND_ITEM, id);
		}
		for (String id : GeoAssets.ARMOR) {
			check(GeoAssets.KIND_ARMOR, id);
		}
		for (String id : GeoAssets.FX) {
			check(GeoAssets.KIND_FX, id);
		}
	}

	private static void check(String kind, String id) throws Exception {
		JsonObject geo = json(GeoAssets.geo(kind, id)).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		JsonObject desc = geo.getAsJsonObject("description");
		int tw = desc.get("texture_width").getAsInt();
		int th = desc.get("texture_height").getAsInt();
		BufferedImage tex = png(GeoAssets.texture(kind, id));
		BufferedImage mask = png(GeoAssets.glowmask(kind, id));
		assertEquals(tw, tex.getWidth(), id + ": largura da textura difere do .geo.json");
		assertEquals(th, tex.getHeight(), id + ": altura da textura difere do .geo.json");
		assertEquals(tex.getWidth(), mask.getWidth(), id + ": glowmask com largura diferente");
		assertEquals(tex.getHeight(), mask.getHeight(), id + ": glowmask com altura diferente");

		// Glowmask: ao menos um pixel (o GeckoLib recusa vazio) e todos sobre pixel opaco da base.
		int glow = 0;
		for (int y = 0; y < th; y++) {
			for (int x = 0; x < tw; x++) {
				if ((mask.getRGB(x, y) >>> 24) != 0) {
					glow++;
					assertEquals(255, tex.getRGB(x, y) >>> 24, id + ": glowmask fora de pixel opaco em " + x + "," + y);
				}
			}
		}
		assertTrue(glow > 0, id + ": glowmask vazio");

		// UV por face dentro da textura e sem sobreposição.
		boolean[] used = new boolean[tw * th];
		Set<String> bones = new HashSet<>();
		int cubes = 0;
		for (JsonElement be : geo.getAsJsonArray("bones")) {
			JsonObject bone = be.getAsJsonObject();
			bones.add(bone.get("name").getAsString());
			if (!bone.has("cubes")) {
				continue;
			}
			for (JsonElement ce : bone.getAsJsonArray("cubes")) {
				cubes++;
				JsonObject uv = ce.getAsJsonObject().getAsJsonObject("uv");
				assertNotNull(uv, id + ": cubo sem UV por face");
				for (Map.Entry<String, JsonElement> face : uv.entrySet()) {
					JsonArray at = face.getValue().getAsJsonObject().getAsJsonArray("uv");
					JsonArray sz = face.getValue().getAsJsonObject().getAsJsonArray("uv_size");
					int u = at.get(0).getAsInt();
					int v = at.get(1).getAsInt();
					int w = sz.get(0).getAsInt();
					int h = sz.get(1).getAsInt();
					assertTrue(u >= 0 && v >= 0 && w > 0 && h > 0 && u + w <= tw && v + h <= th, id + ": UV fora em " + face.getKey());
					for (int y = v; y < v + h; y++) {
						for (int x = u; x < u + w; x++) {
							assertTrue(!used[y * tw + x], id + ": UV sobreposta em " + face.getKey());
							used[y * tw + x] = true;
							assertEquals(255, tex.getRGB(x, y) >>> 24, id + ": face com furo na textura");
						}
					}
				}
			}
		}
		assertTrue(cubes > 0 && cubes <= 64, id + ": cubos fora do orçamento (1..64): " + cubes);
		if (GeoAssets.KIND_ARMOR.equals(kind)) {
			assertTrue(bones.contains("armorHead"), id + ": armadura sem osso armorHead");
		}

		JsonObject anims = json(GeoAssets.animation(kind, id)).getAsJsonObject("animations");
		JsonObject idle = anims.getAsJsonObject(GeoAssets.idle(id));
		assertNotNull(idle, id + ": falta " + GeoAssets.idle(id));
		assertTrue(idle.get("loop").getAsBoolean(), id + ": idle tem de ser laço");
		for (String b : idle.getAsJsonObject("bones").keySet()) {
			assertTrue(bones.contains(b), id + ": animação cita osso inexistente " + b);
		}
	}
}
