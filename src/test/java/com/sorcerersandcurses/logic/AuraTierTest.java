package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.sorcerersandcurses.net.AuraPayload;
import org.junit.jupiter.api.Test;

class AuraTierTest {
	@Test
	void tiersByQuarter() {
		assertEquals(0, AuraPayload.tier(0, 10000));
		assertEquals(1, AuraPayload.tier(1, 10000));
		assertEquals(1, AuraPayload.tier(2500, 10000));
		assertEquals(2, AuraPayload.tier(2501, 10000));
		assertEquals(4, AuraPayload.tier(10000, 10000));
		assertEquals(0, AuraPayload.tier(50, 0));
	}

	@Test
	void keyChangesWithEachField() {
		int k = AuraPayload.key(-1, 0, 4);
		assertNotEquals(k, AuraPayload.key(0, 0, 4));
		assertNotEquals(k, AuraPayload.key(-1, 1, 4));
		assertNotEquals(k, AuraPayload.key(-1, 0, 3));
	}
}
