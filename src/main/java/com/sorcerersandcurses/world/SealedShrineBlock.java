package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.BannerPayload;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.MobGradeEvents;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.SorcererEntities;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Santuário Selado: caixa amaldiçoada selada com talismã. Ao abrir com botão direito,
 * concede Ienes (¥), TP, XP e um item raro — com 50% de chance de despertar 2 Espíritos guardiões!
 */
public final class SealedShrineBlock extends Block {
	public SealedShrineBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide) {
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			openShrine(sl, pos, sp);
		}
		return InteractionResult.CONSUME;
	}

	public static void openShrine(ServerLevel sl, BlockPos pos, ServerPlayer sp) {
		sl.removeBlock(pos, false);
		RandomSource r = sl.random;
		int yen = 350 + r.nextInt(451); // 350..800 ¥
		int tp = 40 + r.nextInt(51);    // 40..90 TP
		int xp = 200;

		SorcererData d = SorcererAttachments.get(sp);
		Progression.grantXp(d, xp);
		d.trainingPoints += tp;
		d.gainYen(yen);
		d.markSheetDirty();
		PlayerSorcerer.flush(sp, d, PlayerSorcerer.now(sp));

		// Item raro bônus
		ItemStack loot;
		int roll = r.nextInt(4);
		if (roll == 0) {
			loot = new ItemStack(Items.GOLDEN_APPLE, 1);
		} else if (roll == 1) {
			loot = new ItemStack(Items.DIAMOND, 1);
		} else if (roll == 2) {
			loot = new ItemStack(Items.GOLD_INGOT, 2 + r.nextInt(3));
		} else {
			loot = new ItemStack(Items.AMETHYST_SHARD, 3 + r.nextInt(4));
		}
		com.sorcerersandcurses.quest.BoardLoot.give(sp, loot);

		PlayerTechniques.fx(sl, FxPayload.EXORCISE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5);
		sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85f, 1.15f);
		ServerPlayNetworking.send(sp, new BannerPayload(BannerPayload.SHRINE_FOUND, yen, 0));
		sp.sendSystemMessage(Component.translatable("message.sorcerers.shrine_opened", d.scaledYen(yen), tp));

		// 50% de chance de emboscada por 2 Espíritos Amaldiçoados guardiões!
		if (r.nextBoolean()) {
			byte mobGrade = (byte) Math.min(Grade.GRADE_2, Math.max(Grade.GRADE_4, d.grade));
			for (int i = 0; i < 2; i++) {
				CursedSpiritEntity guard = SorcererEntities.CURSED_SPIRIT.create(sl);
				if (guard != null) {
					guard.setVariant(i == 0 ? CursedSpiritEntity.VARIANT_ELITE : CursedSpiritEntity.VARIANT_LESSER);
					guard.moveTo(pos.getX() + 0.5 + (i == 0 ? -2.5 : 2.5), pos.getY(), pos.getZ() + 0.5, 0f, 0f);
					guard.setTarget(sp);
					MobGradeEvents.assign(guard, mobGrade, false);
					sl.addFreshEntity(guard);
				}
			}
			sp.displayClientMessage(Component.translatable("message.sorcerers.shrine_ambush"), true);
		}
	}

	/** Constrói um pequeno altar japonês (pedestal de pedra, lanternas e caixa selada) em (x, y, z). */
	public static void buildAltar(ServerLevel level, int x, int y, int z) {
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				p.set(x + dx, y - 1, z + dz);
				level.setBlock(p, Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), TerrainGrader.FAST_FLAGS);
			}
		}
		p.set(x, y, z);
		level.setBlock(p, SorcererBlocks.SEALED_SHRINE.defaultBlockState(), TerrainGrader.FAST_FLAGS);
		p.set(x - 1, y, z - 1);
		level.setBlock(p, Blocks.STONE_BRICK_WALL.defaultBlockState(), TerrainGrader.FAST_FLAGS);
		p.set(x - 1, y + 1, z - 1);
		level.setBlock(p, Blocks.LANTERN.defaultBlockState(), TerrainGrader.FAST_FLAGS);
		p.set(x + 1, y, z - 1);
		level.setBlock(p, Blocks.STONE_BRICK_WALL.defaultBlockState(), TerrainGrader.FAST_FLAGS);
		p.set(x + 1, y + 1, z - 1);
		level.setBlock(p, Blocks.LANTERN.defaultBlockState(), TerrainGrader.FAST_FLAGS);
	}
}
