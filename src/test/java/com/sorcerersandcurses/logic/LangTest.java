package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** pt_br e en_us têm as mesmas chaves e cobrem técnicas, famílias, passivos e origens. */
class LangTest {
	private static final Pattern KEY = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:", Pattern.MULTILINE);

	private static Set<String> keys(String lang) throws IOException {
		try (InputStream in = LangTest.class.getResourceAsStream("/assets/sorcerers/lang/" + lang + ".json")) {
			assertNotNull(in, lang);
			Matcher m = KEY.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			Set<String> out = new HashSet<>();
			while (m.find()) {
				assertTrue(out.add(m.group(1)), "chave repetida em " + lang + ": " + m.group(1));
			}
			return out;
		}
	}

	@Test
	void languagesMatchAndCoverEverything() throws IOException {
		Set<String> pt = keys("pt_br");
		Set<String> en = keys("en_us");
		assertEquals(pt, en);
		for (int t = 0; t < Techniques.COUNT; t++) {
			String k = "technique.sorcerers." + Techniques.KEYS[t];
			assertTrue(pt.contains(k) && pt.contains(k + ".desc"), k);
			if (t >= Techniques.FUNDAMENTAL_COUNT) {
				assertTrue(pt.contains(k + ".short"), k + ".short");
			}
			if (TechniqueDamage.mode(t) == TechniqueDamage.NONE || TechniqueDamage.base(t) <= 0f && t >= Techniques.FUNDAMENTAL_COUNT) {
				assertTrue(pt.contains(k + ".effect"), k + ".effect");
			}
		}
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			String key = Origins.INNATE_KEYS[f];
			for (String k : new String[] {"innate.sorcerers." + key, "innate.sorcerers." + key + ".desc",
					"passive.sorcerers." + key, "passive.sorcerers." + key + ".desc"}) {
				assertTrue(pt.contains(k), k);
			}
		}
		for (int o = 0; o < Origins.CURSE_TYPE_COUNT; o++) {
			String k = Origins.originLangKey(Origins.AWAKENED_CURSE, o);
			assertTrue(pt.contains(k) && pt.contains(k + ".desc") && pt.contains(k + ".passive"), k);
		}
		for (int v = 0; v < Origins.VESSEL_ORIGIN_COUNT; v++) {
			String k = Origins.originLangKey(Origins.VESSEL, v);
			assertTrue(pt.contains(k) && pt.contains(k + ".desc") && pt.contains(k + ".passive"), k);
		}
		for (int c = 1; c < Origins.CLAN_COUNT; c++) {
			assertTrue(pt.contains("clan.sorcerers." + Origins.CLAN_KEYS[c] + ".passive"), Origins.CLAN_KEYS[c]);
		}
		for (String k : new String[] {"screen.sorcerers.origin.pool", "screen.sorcerers.origin.vessel_origin",
				"screen.sorcerers.path.sub_tech_tree_pts",
				"technique_tree.sorcerers.passive_2", "technique_tree.sorcerers.passive_2.desc",
				"technique_tree.sorcerers.passive_3", "technique_tree.sorcerers.passive_3.desc",
				"hud.sorcerers.xp_gain", "entity.sorcerers.training_dummy",
				"item.sorcerers.training_dummy_spawn_egg", "screen.sorcerers.dummy.last", "screen.sorcerers.dummy.max",
				"screen.sorcerers.dummy.total", "screen.sorcerers.dummy.dps", "message.sorcerers.story_blocked_curse",
				"message.sorcerers.story_available", "message.sorcerers.dummy_spawned"}) {
			assertTrue(pt.contains(k), k);
		}
	}
}
