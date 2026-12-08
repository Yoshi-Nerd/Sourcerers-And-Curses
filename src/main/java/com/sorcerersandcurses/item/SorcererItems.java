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
			Item.Properties props = new Item.Properties().durability(CursedTools.DURABILITY[t]).rarity(Rarity.UNCOMMON)
					.attributes(CursedToolItem.attributes(t));
			// Lança Invertida do Céu: mesmo id e mesma ferramenta, com modelo 3D GeckoLib (tools/asset_producer).
			CursedToolItem item = t == CursedTools.SPEAR
					? new GeoCursedToolItem(t, com.sorcerersandcurses.logic.GeoAssets.INVERTED_SPEAR, props)
					: new CursedToolItem(t, props);
			TOOLS[t] = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id(CursedTools.KEYS[t]), item);
		}
	}

	/** Uniforme da Escola Jujutsu (4 peças com bônus de conjunto em 2 e 4 peças). */
	public static final Item JUJUTSU_HEADBAND = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("jujutsu_headband"),
			new SorcererArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET,
					new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(20)).rarity(Rarity.UNCOMMON)));
	public static final Item JUJUTSU_JACKET = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("jujutsu_jacket"),
			new SorcererArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE,
					new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(20)).rarity(Rarity.UNCOMMON)));
	public static final Item JUJUTSU_PANTS = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("jujutsu_pants"),
			new SorcererArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS,
					new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.LEGGINGS.getDurability(20)).rarity(Rarity.UNCOMMON)));
	public static final Item JUJUTSU_BOOTS = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("jujutsu_boots"),
			new SorcererArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS,
					new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.BOOTS.getDurability(20)).rarity(Rarity.UNCOMMON)));

	/** Venda do Gojo: capacete cosmético com modelo GeckoLib e camada emissiva. */
	public static final Item GOJO_BLINDFOLD = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("gojo_blindfold"),
			new GojoBlindfoldItem(new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(15))
					.rarity(Rarity.RARE)));

	public static final Item DESTINY_DIE = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("destiny_die"),
			new DestinyDieItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

	public static final Item ADMIN_SCROLL = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("admin_scroll"),
			new AdminScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
	public static final Item REBIRTH_SEAL = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("rebirth_seal"),
			new RebirthSealItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

	/** Dedo Amaldiçoado: item da primeira missão (Fase 4). */
	public static final Item CURSED_FINGER = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("cursed_finger"),
			new CursedFingerItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

	/** Talismã de Retorno: teletransporta de volta ao pátio do Instituto (Fase 4.5). */
	/** Talismã da Fortuna: +10 min de XP ×2 por uso (o tempo acumula). */
	public static final Item FORTUNE_TALISMAN = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("fortune_talisman"),
			new FortuneTalismanItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
	public static final Item RETURN_TALISMAN = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("return_talisman"),
			new ReturnTalismanItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

	/** Mural físico do Mission Board (abre o Mission Board ao clicar com o botão direito). */
	public static final Item MISSION_BOARD_ITEM = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("mission_board"),
			new net.minecraft.world.item.BlockItem(com.sorcerersandcurses.world.SorcererBlocks.MISSION_BOARD,
					new Item.Properties().rarity(Rarity.UNCOMMON)) {
				@Override
				public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip,
						net.minecraft.world.item.TooltipFlag flag) {
					tooltip.add(Component.translatable("item.sorcerers.mission_board.desc")
							.withStyle(net.minecraft.ChatFormatting.GRAY));
				}
			});

	/** Santuário Selado: bloco explorável que concede Ienes (¥), TP e loot raro. */
	public static final Item SEALED_SHRINE_ITEM = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("sealed_shrine"),
			new net.minecraft.world.item.BlockItem(com.sorcerersandcurses.world.SorcererBlocks.SEALED_SHRINE,
					new Item.Properties().rarity(Rarity.RARE)) {
				@Override
				public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip,
						net.minecraft.world.item.TooltipFlag flag) {
					tooltip.add(Component.translatable("item.sorcerers.sealed_shrine.desc")
							.withStyle(net.minecraft.ChatFormatting.GRAY));
				}
			});

	/** Ovo do Boneco de Treino (criativo e crafting no Survival). */
	public static final Item TRAINING_DUMMY_EGG = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("training_dummy_spawn_egg"),
			new net.minecraft.world.item.SpawnEggItem(com.sorcerersandcurses.technique.SorcererEntities.TRAINING_DUMMY, 0xC9A55A, 0x6B4A2B,
					new Item.Properties()) {
				@Override
				public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip,
						net.minecraft.world.item.TooltipFlag flag) {
					tooltip.add(Component.translatable("item.sorcerers.training_dummy_spawn_egg.desc")
							.withStyle(net.minecraft.ChatFormatting.GRAY));
				}
			});

	/** Só visuais (fora da aba do criativo): a pedra arremessada pela Troca e a lâmina do Braço-Lâmina. */
	public static final Item SWAP_STONE = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("swap_stone"),
			new Item(new Item.Properties().stacksTo(16)));
	public static final Item FLESH_BLADE = Registry.register(BuiltInRegistries.ITEM, SorcerersMod.id("flesh_blade"),
			new Item(new Item.Properties().stacksTo(1)));

	public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SorcerersMod.id("main"));

	private SorcererItems() {}

	public static void init() {
		SorcererArmorMaterials.init();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricItemGroup.builder()
				.icon(() -> new ItemStack(TOOLS[CursedTools.KATANA]))
				.title(Component.translatable("itemGroup.sorcerers"))
				.displayItems((params, output) -> {
					for (CursedToolItem tool : TOOLS) {
						output.accept(tool);
					}
					output.accept(JUJUTSU_HEADBAND);
					output.accept(JUJUTSU_JACKET);
					output.accept(JUJUTSU_PANTS);
					output.accept(JUJUTSU_BOOTS);
					output.accept(GOJO_BLINDFOLD);
					output.accept(DESTINY_DIE);
					output.accept(FORTUNE_TALISMAN);
					output.accept(ADMIN_SCROLL);
					output.accept(REBIRTH_SEAL);
					output.accept(TRAINING_DUMMY_EGG);
					output.accept(CURSED_FINGER);
					output.accept(RETURN_TALISMAN);
					output.accept(MISSION_BOARD_ITEM);
					output.accept(SEALED_SHRINE_ITEM);
				})
				.build());
	}
}
