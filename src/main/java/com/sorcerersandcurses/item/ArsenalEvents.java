package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.ArsenalShop;
import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.SorcererData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Executa compras e reforjas em Ienes (¥) no Arsenal da Escola Jujutsu (Maki Zenin). */
public final class ArsenalEvents {
	private ArsenalEvents() {}

	public static ItemStack createStack(int id) {
		return switch (id) {
			case ArsenalShop.KATANA -> new ItemStack(SorcererItems.TOOLS[CursedTools.KATANA]);
			case ArsenalShop.CHAIN -> new ItemStack(SorcererItems.TOOLS[CursedTools.CHAIN]);
			case ArsenalShop.WAR_FAN -> new ItemStack(SorcererItems.TOOLS[CursedTools.WAR_FAN]);
			case ArsenalShop.STAFF -> new ItemStack(SorcererItems.TOOLS[CursedTools.STAFF]);
			case ArsenalShop.SPEAR -> new ItemStack(SorcererItems.TOOLS[CursedTools.SPEAR]);
			case ArsenalShop.HEADBAND -> new ItemStack(SorcererItems.JUJUTSU_HEADBAND);
			case ArsenalShop.JACKET -> new ItemStack(SorcererItems.JUJUTSU_JACKET);
			case ArsenalShop.PANTS -> new ItemStack(SorcererItems.JUJUTSU_PANTS);
			case ArsenalShop.BOOTS -> new ItemStack(SorcererItems.JUJUTSU_BOOTS);
			case ArsenalShop.RETURN_TALISMAN -> new ItemStack(SorcererItems.RETURN_TALISMAN);
			case ArsenalShop.GOLDEN_APPLE -> new ItemStack(Items.GOLDEN_APPLE);
			case ArsenalShop.TRAINING_DUMMY -> new ItemStack(SorcererItems.TRAINING_DUMMY_EGG);
			case ArsenalShop.SLAUGHTER_DEMON -> new ItemStack(SorcererItems.TOOLS[CursedTools.SLAUGHTER_DEMON]);
			case ArsenalShop.RATIO_CLEAVER -> new ItemStack(SorcererItems.TOOLS[CursedTools.CLEAVER]);
			case ArsenalShop.PLAYFUL_CLOUD -> new ItemStack(SorcererItems.TOOLS[CursedTools.PLAYFUL_CLOUD]);
			case ArsenalShop.DRAGON_BONE -> new ItemStack(SorcererItems.TOOLS[CursedTools.DRAGON_BONE]);
			case ArsenalShop.SOUL_KATANA -> new ItemStack(SorcererItems.TOOLS[CursedTools.SOUL_KATANA]);
			default -> ItemStack.EMPTY;
		};
	}

	public static boolean buy(ServerPlayer player, SorcererData d, int id) {
		int reason = ArsenalShop.lockReason(d, id);
		if (reason == ArsenalShop.LOCK_FAME) {
			int reqRank = ArsenalShop.valid(id) ? ArsenalShop.MIN_FAME_RANK[id] : 0;
			player.displayClientMessage(Component.translatable("message.sorcerers.arsenal_need_fame",
					Component.translatable("fame.sorcerers." + Fame.RANK_KEYS[reqRank])), true);
			return false;
		}
		if (reason == ArsenalShop.LOCK_YEN) {
			player.displayClientMessage(Component.translatable("message.sorcerers.arsenal_need_yen",
					ArsenalShop.price(d, id)), true);
			return false;
		}
		int paid = ArsenalShop.price(d, id);
		if (!ArsenalShop.tryPurchase(d, id)) {
			return false;
		}
		ItemStack stack = createStack(id);
		if (!stack.isEmpty() && !player.getInventory().add(stack)) {
			player.drop(stack, false);
		}
		player.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.55f, 1.2f);
		player.displayClientMessage(Component.translatable("message.sorcerers.arsenal_bought_yen",
				Component.translatable(ArsenalShop.ITEM_KEYS[id]), paid), true);
		return true;
	}

	/** Reforja a Ferramenta Amaldiçoada segurada na mão principal (+12% dano por nível, até +4). */
	public static boolean reforgeMainHand(ServerPlayer player, SorcererData d) {
		ItemStack held = player.getMainHandItem();
		if (CursedTools.toolIndex(held) < 0) {
			player.displayClientMessage(Component.translatable("message.sorcerers.reforge_need_tool"), true);
			return false;
		}
		int cur = CursedTools.refineLevel(held);
		if (cur >= CursedTools.MAX_REFINE) {
			player.displayClientMessage(Component.translatable("message.sorcerers.reforge_max"), true);
			return false;
		}
		int cost = ArsenalShop.reforgePrice(d, cur);
		if (!ArsenalShop.tryPayReforge(d, cur)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.arsenal_need_yen", cost), true);
			return false;
		}
		int next = cur + 1;
		CursedTools.setRefineLevel(held, next);
		// Restaura 25% de durabilidade ao reforjar!
		if (held.isDamaged()) {
			held.setDamageValue(Math.max(0, held.getDamageValue() - held.getMaxDamage() / 4));
		}
		player.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7f, 1.35f);
		player.displayClientMessage(Component.translatable("message.sorcerers.reforge_done",
				held.getHoverName(), next, cost), true);
		return true;
	}
}
