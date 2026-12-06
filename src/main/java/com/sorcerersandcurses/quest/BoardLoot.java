package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Grade;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Recompensas em itens do Quadro de Missões (data-driven via data/sorcerers/loot_table/board/grade_N.json).
 * Só roda na conclusão de uma missão do quadro.
 */
public final class BoardLoot {
	@SuppressWarnings("unchecked")
	public static final ResourceKey<LootTable>[] TABLES = new ResourceKey[Grade.COUNT];

	static {
		for (int g = 0; g < Grade.COUNT; g++) {
			TABLES[g] = ResourceKey.create(Registries.LOOT_TABLE, SorcerersMod.id("board/grade_" + g));
		}
	}

	private BoardLoot() {}

	/** Entrega os itens da loot table do grau ao jogador (inventário ou dropa no pé se cheio). */
	public static List<ItemStack> give(ServerPlayer p, int grade) {
		ServerLevel level = p.serverLevel();
		LootTable table = p.server.reloadableRegistries().getLootTable(TABLES[Grade.clamp(grade)]);
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.THIS_ENTITY, p)
				.withParameter(LootContextParams.ORIGIN, p.position())
				.create(LootContextParamSets.GIFT);
		List<ItemStack> items = table.getRandomItems(params);
		for (int i = 0, n = items.size(); i < n; i++) {
			ItemStack stack = items.get(i);
			if (!stack.isEmpty() && !p.getInventory().add(stack)) {
				p.drop(stack, false);
			}
		}
		return items;
	}
}
