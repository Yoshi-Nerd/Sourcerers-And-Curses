package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.world.WorldSites;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Talismã de Retorno: segurar por 3 s fora de combate leva o jogador ao pátio do Instituto dos Feiticeiros.
 * Recarga de 60 s via sistema nativo de ItemCooldowns.
 */
public final class ReturnTalismanItem extends Item {
	public static final int USE_TICKS = 60;
	public static final int COOLDOWN_TICKS = 1200;

	public ReturnTalismanItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp) {
			SorcererData d = SorcererAttachments.get(sp);
			if (d.inCombat(PlayerSorcerer.now(sp))) {
				sp.displayClientMessage(Component.translatable("message.sorcerers.talisman_combat"), true);
				return InteractionResultHolder.fail(stack);
			}
		}
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseTicks) {
		if (!level.isClientSide && (remainingUseTicks % 5 == 0) && user instanceof ServerPlayer sp) {
			if (SorcererAttachments.get(sp).inCombat(PlayerSorcerer.now(sp))) {
				sp.stopUsingItem();
				sp.displayClientMessage(Component.translatable("message.sorcerers.talisman_interrupted"), true);
			}
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		if (user instanceof ServerPlayer sp) {
			SorcererData d = SorcererAttachments.get(sp);
			if (d.inCombat(PlayerSorcerer.now(sp))) {
				sp.displayClientMessage(Component.translatable("message.sorcerers.talisman_combat"), true);
				return stack;
			}
			boolean toCity = sp.isShiftKeyDown();
			if (toCity) {
				WorldSites.teleportToCity(sp);
			} else {
				WorldSites.teleportToInstitute(sp);
			}
			sp.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
			PlayerTechniques.fx(sp.serverLevel(), FxPayload.DODGE, sp.getX(), sp.getY(0.5), sp.getZ());
			sp.playNotifySound(SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.15f);
			sp.displayClientMessage(Component.translatable(
					toCity ? "message.sorcerers.talisman_used_city" : "message.sorcerers.talisman_used"), true);
		}
		return stack;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return USE_TICKS;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.return_talisman.desc").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.sorcerers.return_talisman.city_desc").withStyle(ChatFormatting.AQUA));
	}
}
