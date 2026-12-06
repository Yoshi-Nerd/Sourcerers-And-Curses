package com.sorcerersandcurses.item;

import com.sorcerersandcurses.SorcerersMod;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** Material de armadura do Uniforme da Escola Jujutsu (defesa de ferro reforçado + tenacidade leve). */
public final class SorcererArmorMaterials {
	public static final Holder<ArmorMaterial> JUJUTSU_UNIFORM = Registry.registerForHolder(
			BuiltInRegistries.ARMOR_MATERIAL,
			SorcerersMod.id("jujutsu_uniform"),
			new ArmorMaterial(
					Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
						m.put(ArmorItem.Type.BOOTS, 2);
						m.put(ArmorItem.Type.LEGGINGS, 5);
						m.put(ArmorItem.Type.CHESTPLATE, 6);
						m.put(ArmorItem.Type.HELMET, 2);
						m.put(ArmorItem.Type.BODY, 5);
					}),
					14,
					SoundEvents.ARMOR_EQUIP_LEATHER,
					() -> Ingredient.of(Items.LEATHER),
					List.of(new ArmorMaterial.Layer(SorcerersMod.id("jujutsu_uniform"))),
					1.0f,
					0.05f));

	private SorcererArmorMaterials() {}

	public static void init() {
		// Força inicialização estática e registro do material.
	}
}
