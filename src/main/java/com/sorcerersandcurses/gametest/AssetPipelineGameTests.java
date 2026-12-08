package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.audio.ModSounds;
import com.sorcerersandcurses.audio.Sfx;
import com.sorcerersandcurses.item.CursedTools;
import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.technique.GeoFxEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoItem;

/** Fase 6B: pipeline de assets (SoundEvents registrados e efeito GeckoLib genérico no mundo). */
public final class AssetPipelineGameTests implements FabricGameTest {
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void todosOsSonsRegistradosETocam(GameTestHelper helper) {
		Vec3 p = helper.absoluteVec(new Vec3(1, 2, 1));
		for (int i = 0; i < AssetCatalog.SOUNDS.length; i++) {
			if (!BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.get(i).getLocation())) {
				throw new GameTestAssertException("som não registrado: " + AssetCatalog.SOUNDS[i]);
			}
			Sfx.play(helper.getLevel(), p.x, p.y, p.z, i);
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void efeitoGeoFxNasceAndandaESome(GameTestHelper helper) {
		Vec3 p = helper.absoluteVec(new Vec3(1, 2, 1));
		GeoFxEntity e = GeoFxEntity.spawn(helper.getLevel(), AssetCatalog.MDL_LIMITLESS_BLUE, p.x, p.y, p.z, 0.1, 0, 0, 5, 1.0f);
		if (e.modelId() != AssetCatalog.MDL_LIMITLESS_BLUE) {
			throw new GameTestAssertException("modelo não sincronizado");
		}
		helper.runAfterDelay(10, () -> {
			if (!e.isRemoved()) {
				throw new GameTestAssertException("o efeito deveria ter sumido após a vida acabar");
			}
			helper.succeed();
		});
	}

	/** Itens GeckoLib do asset_producer: a Lança segue sendo a mesma ferramenta e a Venda veste na cabeça. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void itensGeckoLibMantemRegistroEVestem(GameTestHelper helper) {
		ItemStack spear = new ItemStack(SorcererItems.TOOLS[CursedTools.SPEAR]);
		if (!(spear.getItem() instanceof GeoItem) || CursedTools.toolIndex(spear) != CursedTools.SPEAR
				|| !BuiltInRegistries.ITEM.getKey(spear.getItem()).getPath().equals("inverted_spear")) {
			throw new GameTestAssertException("Lança Invertida perdeu o registro, o índice ou o modelo GeckoLib");
		}
		ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, 1, 2, 1);
		ItemStack blindfold = new ItemStack(SorcererItems.GOJO_BLINDFOLD);
		if (!(blindfold.getItem() instanceof GeoItem) || stand.getEquipmentSlotForItem(blindfold) != EquipmentSlot.HEAD) {
			throw new GameTestAssertException("Venda do Gojo deveria ser GeoItem de cabeça");
		}
		stand.setItemSlot(EquipmentSlot.HEAD, blindfold);
		helper.runAfterDelay(2, () -> {
			if (stand.getArmorValue() < 1) {
				throw new GameTestAssertException("Venda do Gojo sem defesa vestida: " + stand.getArmorValue());
			}
			helper.succeed();
		});
	}
}
