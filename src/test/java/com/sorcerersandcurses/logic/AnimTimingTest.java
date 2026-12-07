package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** O JSON do PAL bate com AnimTiming: toda animação existe, a duração confere e há keyframe no tick do impacto. */
class AnimTimingTest {
	private static JsonObject animations() throws IOException {
		try (InputStream in = AnimTimingTest.class.getResourceAsStream(
				"/assets/sorcerers/player_animations/sorcerers.animation.json")) {
			assertNotNull(in);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
					.getAsJsonObject("animations");
		}
	}

	private static boolean hasKeyframeAt(JsonObject anim, float sec) {
		for (Map.Entry<String, com.google.gson.JsonElement> bone : anim.getAsJsonObject("bones").entrySet()) {
			for (Map.Entry<String, com.google.gson.JsonElement> channel : bone.getValue().getAsJsonObject().entrySet()) {
				for (String key : channel.getValue().getAsJsonObject().keySet()) {
					if (Math.abs(Float.parseFloat(key) - sec) < 0.026f) {
						return true;
					}
				}
			}
		}
		return false;
	}

	@Test
	void jsonMatchesTiming() throws IOException {
		JsonObject all = animations();
		int seals = 0;
		for (int id = 0; id < AnimTiming.ID_LIMIT; id++) {
			if (!AnimTiming.valid(id)) {
				continue;
			}
			String name = AnimTiming.NAMES[id];
			assertTrue(all.has(name), name);
			JsonObject a = all.getAsJsonObject(name);
			assertEquals(AnimTiming.LENGTH[id], Math.round(a.get("animation_length").getAsFloat() * 20f), name);
			assertTrue(AnimTiming.IMPACT[id] < AnimTiming.LENGTH[id], name);
			if (AnimTiming.IMPACT[id] > 0) {
				assertTrue(hasKeyframeAt(a, AnimTiming.IMPACT[id] / 20f), "keyframe no impacto: " + name);
			}
			if (id >= AnimTiming.SEAL_FAMILY_BASE) {
				seals++;
			}
		}
		assertEquals(Origins.INNATE_COUNT, seals);
		assertTrue(all.has("block") && all.has("meditate") && all.has("reverse"));
	}

	@Test
	void comboHitsAndSeals() {
		assertEquals(AnimTiming.FINISHER, AnimTiming.comboHit(2, true, true));
		assertEquals(AnimTiming.COMBO_HEAVY, AnimTiming.comboHit(1, true, false));
		assertEquals(AnimTiming.JAB_L, AnimTiming.comboHit(0, false, false));
		assertEquals(AnimTiming.JAB_R, AnimTiming.comboHit(1, false, false));
		assertEquals(AnimTiming.HOOK, AnimTiming.comboHit(2, false, false));
		assertEquals(AnimTiming.JAB_L, AnimTiming.comboHit(3, false, false));
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			assertTrue(AnimTiming.valid(AnimTiming.sealFor(f)));
		}
		assertEquals(AnimTiming.SEAL, AnimTiming.sealFor(-1));
	}

	@Test
	void directionalRecoil() {
		// Yaw 0 olha para +Z; a direita é -X.
		assertEquals(AnimTiming.HIT, AnimTiming.hitFrom(0f, 0, 5));
		assertEquals(AnimTiming.HIT, AnimTiming.hitFrom(0f, 0, -5));
		assertEquals(AnimTiming.HIT_L, AnimTiming.hitFrom(0f, 5, 0));
		assertEquals(AnimTiming.HIT_R, AnimTiming.hitFrom(0f, -5, 0));
		// Yaw 90 olha para -X; a direita é -Z.
		assertEquals(AnimTiming.HIT_R, AnimTiming.hitFrom(90f, 0, -5));
		assertEquals(AnimTiming.HIT, AnimTiming.hitFrom(90f, 0, 0));
	}
}
