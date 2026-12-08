package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Grade;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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
			give(p, items.get(i));
		}
		// Talismã da Fortuna: 2–4% nas missões de Grau 2 para cima.
		int chance = com.sorcerersandcurses.logic.FortuneLogic.boardChancePercent(grade);
		if (chance > 0 && p.getRandom().nextInt(100) < chance) {
			giveFortune(p);
		}
		return items;
	}

	/**
	 * Entrega um item de recompensa do mod com o multiplicador de itens da dificuldade (a fração vira chance;
	 * nunca some: mínimo 1). Não vale para drops vanilla. Inventário cheio: dropa no pé.
	 */
	public static void give(ServerPlayer p, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		float mult = com.sorcerersandcurses.player.SorcererAttachments.get(p).diffItemMult;
		int count = com.sorcerersandcurses.logic.Difficulty.scaleCount(stack.getCount(), mult, p.getRandom().nextFloat());
		stack.setCount(Math.min(stack.getMaxStackSize(), count));
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false);
		}
	}

	/** Um Talismã da Fortuna (fora da escala de itens: é raro e de uso único). */
	public static void giveFortune(ServerPlayer p) {
		ItemStack t = new ItemStack(com.sorcerersandcurses.item.SorcererItems.FORTUNE_TALISMAN);
		if (!p.getInventory().add(t)) {
			p.drop(t, false);
		}
		p.sendSystemMessage(Component.translatable("message.sorcerers.fortune_found").withColor(0xFFFFD65A));
	}

	/** Primeira morte de Mahito ou Hanami pelas mãos do jogador: um Talismã da Fortuna (uma vez cada). */
	public static void onBossKill(ServerPlayer p, net.minecraft.world.entity.LivingEntity dead) {
		java.util.Set<String> tags = dead.getTags();
		if (tags.isEmpty()) {
			return;
		}
		long flag = tags.contains(QuestWorld.MAHITO_TAG) ? com.sorcerersandcurses.logic.StoryFlags.FORTUNE_MAHITO
				: tags.contains(QuestWorld.HANAMI_TAG) ? com.sorcerersandcurses.logic.StoryFlags.FORTUNE_HANAMI : 0L;
		com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
		if (flag == 0L || d.hasFlag(flag)) {
			return;
		}
		d.setFlag(flag, true);
		d.markSheetDirty();
		giveFortune(p);
	}
}
