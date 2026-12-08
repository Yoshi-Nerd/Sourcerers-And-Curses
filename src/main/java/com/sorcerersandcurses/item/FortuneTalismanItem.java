package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.FortuneLogic;
import com.sorcerersandcurses.logic.GeoAssets;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.List;
import java.util.function.Consumer;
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
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Talismã da Fortuna: usar soma +10 min de XP ×2 (o tempo acumula; só corre com o jogador no mundo).
 * Modelo 3D GeckoLib com a escrita dourada emissiva (fortune_talisman).
 */
public final class FortuneTalismanItem extends Item implements GeoItem {
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(GeoAssets.idle(GeoAssets.FORTUNE_TALISMAN));
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public FortuneTalismanItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp) {
			SorcererData d = SorcererAttachments.get(sp);
			FortuneLogic.use(d);
			stack.consume(1, sp);
			sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.3f);
			sp.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
			sp.displayClientMessage(Component.translatable("message.sorcerers.fortune_used", (d.xpBoostTicks + 1199) / 1200)
					.withColor(0xFFFFD65A), true);
			com.sorcerersandcurses.player.SorcererAdvancements.grant(sp, com.sorcerersandcurses.player.SorcererAdvancements.FORTUNE_USED);
			PlayerSorcerer.flush(sp, d, PlayerSorcerer.now(sp));
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.fortune_talisman.tooltip").withStyle(ChatFormatting.GOLD));
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<FortuneTalismanItem>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		GeoRenderProvider p = GeoItemHooks.provider(this);
		if (p != null) {
			consumer.accept(p);
		}
	}
}
