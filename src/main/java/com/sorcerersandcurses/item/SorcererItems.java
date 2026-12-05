package com.sorcerersandcurses.item;

import com.sorcerersandcurses.SorcerersMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Itens do mod: ferramentas amaldiçoadas, o Dado do Destino e os itens de admin, numa aba própria do criativo. */
public final class SorcererItems {
	public static final CursedToolItem[] TOOLS = new CursedToolItem[CursedTools.COUNT];

	static {
		for (int t = 0; t < CursedTools.COUNT; t++) {
			TOOLS[t] = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id(CursedTools.KEYS[t]),
					new CursedToolItem(t, new Item.Properties().durability(CursedTools.DURABILITY[t]).rarity(Rarity.UNCOMMON)
							.attributes(CursedToolItem.attributes(t))));
		}
	}

	public static final Item DESTINY_DIE = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("destiny_die"),
			new DestinyDieItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

	public static final Item ADMIN_SCROLL = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("admin_scroll"),
			new AdminScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
	public static final Item REBIRTH_SEAL = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("rebirth_seal"),
			new RebirthSealItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

	/** Dedo Amaldiçoado: item da primeira missão (Fase 4). */
	public static final Item CURSED_FINGER = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("cursed_finger"),
			new CursedFingerItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

	/** Ovo do Boneco de Treino (aba do criativo). */
	public static final Item TRAINING_DUMMY_EGG = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("training_dummy_spawn_egg"),
			new net.minecraft.world.item.SpawnEggItem(com.sorcerersandcurses.technique.SorcererEntities.TRAINING_DUMMY, 0xC9A55A, 0x6B4A2B,
					new Item.Properties()));

	/** Só visuais (fora da aba do criativo): a pedra arremessada pela Troca e a lâmina do Braço-Lâmina. */
	public static final Item SWAP_STONE = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("swap_stone"),
			new Item(new Item.Properties().stacksTo(16)));
	public static final Item FLESH_BLADE = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("flesh_blade"),
			new Item(new Item.Properties().stacksTo(1)));

	public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SorcerersMod.id("main"));

	private SorcererItems() {}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricItemGroup.builder()
				.icon(() -> new ItemStack(TOOLS[CursedTools.KATANA]))
				.title(Component.translatable("itemGroup.sorcerers"))
				.displayItems((params, output) -> {
					for (CursedToolItem tool : TOOLS) {
						output.accept(tool);
					}
					output.accept(DESTINY_DIE);
					output.accept(ADMIN_SCROLL);
					output.accept(REBIRTH_SEAL);
					output.accept(TRAINING_DUMMY_EGG);
					output.accept(CURSED_FINGER);
				})
				.build());
	}
}
