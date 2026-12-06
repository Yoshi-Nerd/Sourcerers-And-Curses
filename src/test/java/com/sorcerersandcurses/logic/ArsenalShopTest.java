package com.sorcerersandcurses.logic;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ArsenalShopTest {
	@Test
	void purchaseAndReforgeEnforceFameAndYenCorrectly() {
		SorcererData d = new SorcererData();
		d.yen = 400;
		d.fame = 0;

		// Katana custa 600 ¥, Fama 0: falta Ienes
		assertEquals(ArsenalShop.LOCK_YEN, ArsenalShop.lockReason(d, ArsenalShop.KATANA));
		assertFalse(ArsenalShop.tryPurchase(d, ArsenalShop.KATANA));

		// Talismã custa 250 ¥, Fama 0: compra OK
		assertTrue(ArsenalShop.tryPurchase(d, ArsenalShop.RETURN_TALISMAN));
		assertEquals(150, d.yen);

		// Lança Invertida exige Fama Respeitado (600) e 3500 ¥
		d.addYen(4000);
		assertEquals(ArsenalShop.LOCK_FAME, ArsenalShop.lockReason(d, ArsenalShop.SPEAR));
		assertFalse(ArsenalShop.tryPurchase(d, ArsenalShop.SPEAR));

		d.fame = Fame.THRESHOLDS[3]; // Respeitado: -5% (sem origem escolhida o Karma não pesa)
		int spear = ArsenalShop.price(d, ArsenalShop.SPEAR);
		assertEquals(3325, spear);
		assertEquals(ArsenalShop.OK, ArsenalShop.lockReason(d, ArsenalShop.SPEAR));
		assertTrue(ArsenalShop.tryPurchase(d, ArsenalShop.SPEAR));
		assertEquals(4150 - spear, d.yen);

		// Reforja nível 0 -> 1 custa 500 ¥ (475 com Respeitado)
		assertEquals(475, ArsenalShop.reforgePrice(d, 0));
		assertTrue(ArsenalShop.tryPayReforge(d, 0));
		assertEquals(4150 - spear - 475, d.yen);
		assertFalse(ArsenalShop.tryPayReforge(d, 4), "acima do teto não reforja");

		// Categorias e 17 itens consistentes
		assertEquals(17, ArsenalShop.COUNT);
		assertEquals(ArsenalShop.CAT_WEAPONS, ArsenalShop.categoryOf(ArsenalShop.RATIO_CLEAVER));
		assertEquals(ArsenalShop.CAT_WEAPONS, ArsenalShop.categoryOf(ArsenalShop.SOUL_KATANA));
		assertEquals(ArsenalShop.CAT_UNIFORM, ArsenalShop.categoryOf(ArsenalShop.JACKET));
		assertEquals(ArsenalShop.CAT_ITEMS, ArsenalShop.categoryOf(ArsenalShop.RETURN_TALISMAN));
	}

	@Test
	void uniformSetBonusesScaleAtTwoAndFourPieces() {
		assertEquals(1.0f, UniformBonus.ceRegenMult(1), 1e-5f);
		assertEquals(UniformBonus.CE_REGEN_MULT, UniformBonus.ceRegenMult(2), 1e-5f);
		assertEquals(1.0f, UniformBonus.staminaMaxMult(3), 1e-5f);
		assertEquals(UniformBonus.STAMINA_MAX_MULT, UniformBonus.staminaMaxMult(4), 1e-5f);
		assertEquals(UniformBonus.MAGIC_DAMAGE_MULT, UniformBonus.magicDamageTakenMult(4), 1e-5f);
	}
}
