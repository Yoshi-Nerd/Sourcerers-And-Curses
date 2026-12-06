package com.sorcerersandcurses.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Peça do Uniforme da Escola Jujutsu com tooltip dos bônus de conjunto (2 e 4 peças). */
public final class SorcererArmorItem extends ArmorItem {
	public SorcererArmorItem(ArmorItem.Type type, Properties properties) {
		super(SorcererArmorMaterials.JUJUTSU_UNIFORM, type, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers.uniform.set_2").withStyle(ChatFormatting.AQUA));
		tooltip.add(Component.translatable("item.sorcerers.uniform.set_4").withStyle(ChatFormatting.GOLD));
	}
}
