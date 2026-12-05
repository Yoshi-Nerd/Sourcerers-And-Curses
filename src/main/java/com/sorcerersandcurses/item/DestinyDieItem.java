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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Dado do Destino (recompensa de chefe): novo sorteio da técnica inata de quem não tem clã. */
public final class DestinyDieItem extends Item {
	public DestinyDieItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
			return InteractionResultHolder.success(stack);
		}
		SorcererData d = SorcererAttachments.get(sp);
		if (!Origins.reroll(d, sp.getRandom().nextFloat(), sp.getRandom().nextFloat())) {
			sp.displayClientMessage(Component.translatable("message.sorcerers.die_refused"), true);
			return InteractionResultHolder.fail(stack);
		}
		stack.consume(1, sp);
		sp.displayClientMessage(Component.translatable("message.sorcerers.die_rolled",
				Component.translatable("innate.sorcerers." + Origins.innateKey(d.innate))), false);
		PlayerTechniques.fx(sp.serverLevel(), FxPayload.ORIGIN, sp.getX(), sp.getY(0.6), sp.getZ());
		PlayerSorcerer.flush(sp, d, PlayerSorcerer.now(sp));
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.destiny_die.desc").withStyle(ChatFormatting.GRAY));
	}
}
