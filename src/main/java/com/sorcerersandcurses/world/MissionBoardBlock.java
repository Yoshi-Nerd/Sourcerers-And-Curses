package com.sorcerersandcurses.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Mural físico do Mission Board (colocado no pátio do Instituto e disponível no criativo/Survival).
 * Clique direito (com mão vazia ou segurando item, sem agachar) abre direto a tela do Mission Board no cliente.
 */
public final class MissionBoardBlock extends Block {
	/** Callback registrado pelo cliente em SorcerersClient (mantém src/main livre de imports de cliente). */
	public static Runnable clientOpener;

	public MissionBoardBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide && clientOpener != null) {
			clientOpener.run();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hit) {
		if (player.isSecondaryUseActive()) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (level.isClientSide && clientOpener != null) {
			clientOpener.run();
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}
}
