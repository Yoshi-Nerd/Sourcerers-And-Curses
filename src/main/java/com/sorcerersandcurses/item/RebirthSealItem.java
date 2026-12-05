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
 * Selo do Renascimento (admin, operador nível 2+): desfaz o personagem (raça, clã, inata, classe,
 * especialização, árvore, atributos, pontos e maestrias) e reabre a criação. Não é consumido.
 */
public final class RebirthSealItem extends Item {
	public RebirthSealItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
			return InteractionResultHolder.success(stack);
		}
		if (!sp.hasPermissions(AdminScrollItem.PERMISSION_LEVEL)) {
			sp.displayClientMessage(Component.translatable("message.sorcerers.admin_only").withStyle(ChatFormatting.RED), true);
			return InteractionResultHolder.fail(stack);
		}
		SorcererData d = SorcererAttachments.get(sp);
		if (d.reinforcing) {
			PlayerSorcerer.setReinforcing(sp, d, false);
		}
		Origins.rebirth(d);
		sp.displayClientMessage(Component.translatable("message.sorcerers.rebirth").withStyle(ChatFormatting.LIGHT_PURPLE), false);
		sp.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6f, 1.3f);
		PlayerTechniques.fx(sp.serverLevel(), FxPayload.ORIGIN, sp.getX(), sp.getY(0.6), sp.getZ());
		PlayerSorcerer.flush(sp, d, PlayerSorcerer.now(sp));
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.rebirth_seal.desc").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.sorcerers.admin_only").withStyle(ChatFormatting.DARK_RED));
	}
}
