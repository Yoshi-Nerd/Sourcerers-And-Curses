package com.sorcerersandcurses.item;

import com.sorcerersandcurses.SorcerersMod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Ferramenta amaldiçoada: arma com energia própria e um efeito fixo, que escala com FOR (o dano de
 * ataque do jogador já soma a Força). O efeito sai em {@link CursedTools#onHit}; aqui só ficam os
 * atributos do item. Estende SwordItem para valer como arma corpo a corpo (bloqueio, encantamentos).
 * Só {@link GeoCursedToolItem} estende esta classe (mesma ferramenta, modelo 3D GeckoLib).
 */
public class CursedToolItem extends SwordItem {
	private final int tool;

	public CursedToolItem(int tool, Properties properties) {
		super(Tiers.IRON, properties);
		this.tool = tool;
	}

	public int tool() {
		return tool;
	}

	/** Dano e ritmo do item; a lança ganha alcance. */
	public static ItemAttributeModifiers attributes(int tool) {
		ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
						CursedTools.DAMAGE[tool] + Tiers.IRON.getAttackDamageBonus(), AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, CursedTools.SPEED[tool],
						AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		if (CursedTools.REACH[tool] > 0) {
			b.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(SorcerersMod.id("cursed_tool_reach"),
					CursedTools.REACH[tool], AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		}
		return b.build();
	}

	@Override
	public Component getName(ItemStack stack) {
		int refine = CursedTools.refineLevel(stack);
		if (refine > 0) {
			return super.getName(stack).copy().append(Component.literal(" [+" + refine + "]").withStyle(ChatFormatting.GOLD));
		}
		return super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.sorcerers." + CursedTools.KEYS[tool] + ".desc").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.sorcerers.cursed_tool.grade",
				Component.translatable("grade.sorcerers." + com.sorcerersandcurses.logic.Grade.KEYS[CursedTools.MIN_GRADE[tool]]))
				.withStyle(ChatFormatting.DARK_PURPLE));
		int refine = CursedTools.refineLevel(stack);
		if (refine > 0) {
			tooltip.add(Component.translatable("item.sorcerers.cursed_tool.refine", refine, Math.round(refine * CursedTools.REFINE_STEP * 100f))
					.withStyle(ChatFormatting.AQUA));
		}
		int kills = CursedTools.kills(stack);
		if (kills > 0) {
			tooltip.add(Component.translatable("item.sorcerers.cursed_tool.kills", kills).withStyle(ChatFormatting.GOLD));
		}
	}
}
