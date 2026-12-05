package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.PlayerTechniques;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Pergaminho das Técnicas (admin, operador nível 2+): botão direito troca para a próxima técnica inata,
 * agachado para a anterior. A maestria fica por família. Não é consumido.
 */
public final class AdminScrollItem extends Item {
	public static final int PERMISSION_LEVEL = 2;

	public AdminScrollItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
			return InteractionResultHolder.success(stack);
		}
		if (!sp.hasPermissions(PERMISSION_LEVEL)) {
			sp.displayClientMessage(Component.translatable("message.sorcerers.admin_only").withStyle(ChatFormatting.RED), true);
			return InteractionResultHolder.fail(stack);
		}
		SorcererData d = SorcererAttachments.get(sp);
		int step = sp.isShiftKeyDown() ? Origins.INNATE_COUNT - 1 : 1;
		int current = d.innate >= 0 && d.innate < Origins.INNATE_COUNT ? d.innate : (step == 1 ? Origins.INNATE_COUNT - 1 : 0);
		int next = (current + step) % Origins.INNATE_COUNT;
		if (!Origins.setInnate(d, next)) {
			sp.displayClientMessage(Component.translatable("message.sorcerers.scroll_refused").withStyle(ChatFormatting.RED), true);
			return InteractionResultHolder.fail(stack);
		}
		sp.displayClientMessage(Component.translatable("message.sorcerers.scroll_switched",
				Component.translatable("innate.sorcerers." + Origins.innateKey(d.innate))).withStyle(ChatFormatting.GOLD), true);
		sp.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
		PlayerTechniques.fx(sp.serverLevel(), FxPayload.ORIGIN, sp.getX(), sp.getY(0.6), sp.getZ());
		PlayerSorcerer.flush(sp, d, PlayerSorcerer.now(sp));
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.admin_scroll.desc").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.sorcerers.admin_only").withStyle(ChatFormatting.DARK_RED));
	}
}
