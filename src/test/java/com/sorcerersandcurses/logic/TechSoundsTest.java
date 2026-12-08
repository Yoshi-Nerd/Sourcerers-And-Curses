package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TechSoundsTest {
	@Test
	void everyFamilyHasSixAbilitiesAndValidSounds() {
		assertEquals(Origins.INNATE_COUNT, TechSounds.families());
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			for (int a = 0; a < TechSounds.ABILITIES; a++) {
				int s = TechSounds.cast(f, a);
				assertTrue(s == TechSounds.NONE || (s >= 0 && s < AssetCatalog.SOUNDS.length), "cast " + f + "/" + a);
			}
			int h = TechSounds.hit(f);
			assertTrue(h == TechSounds.NONE || (h >= 0 && h < AssetCatalog.SOUNDS.length), "hit " + f);
		}
	}

	@Test
	void techniquesWithOwnEntitySoundsStaySilentOnCast() {
		assertEquals(TechSounds.NONE, TechSounds.cast(Origins.LIMITLESS, 0));
		assertEquals(TechSounds.NONE, TechSounds.cast(Origins.LIMITLESS, 5));
		assertEquals(TechSounds.NONE, TechSounds.cast(Origins.BLOOD_MANIPULATION, 5));
		assertEquals(TechSounds.NONE, TechSounds.cast(Origins.SHRINE, 5));
		assertEquals(TechSounds.NONE, TechSounds.cast(Origins.DISASTER_FLAMES, 5));
		assertEquals(AssetCatalog.SND_BLOOD_CONDENSE, TechSounds.cast(Origins.BLOOD_MANIPULATION, 0));
	}

	@Test
	void outOfRangeIsSilent() {
		assertEquals(TechSounds.NONE, TechSounds.cast(-1, 0));
		assertEquals(TechSounds.NONE, TechSounds.cast(0, 6));
		assertEquals(TechSounds.NONE, TechSounds.hit(11));
	}
}
