package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.quest.QuestEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Dedo Amaldiçoado (Fase 4): consumido na primeira missão, desperta a energia amaldiçoada.
 * Fora do objetivo certo não pode ser consumido (a mensagem explica).
 */
public final class CursedFingerItem extends Item {
	public static final int USE_TICKS = 40;

	public CursedFingerItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp && Quests.objectiveType(SorcererAttachments.get(sp)) != Quests.USE_ITEM) {
			sp.displayClientMessage(Component.translatable("message.sorcerers.finger_inert"), true);
			return InteractionResultHolder.fail(stack);
		}
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		if (user instanceof ServerPlayer sp && QuestEvents.event(sp, Quests.USE_ITEM, Quests.ITEM_FINGER)) {
			stack.consume(1, sp);
		}
		return stack;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return USE_TICKS;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.EAT;
	}
}
