package com.sorcerersandcurses.player;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Conquistas (Advancements) do mod disparadas apenas por eventos de jogo (zero custo de tick).
 * Cada JSON em {@code data/sorcerers/advancement/} usa o critério {@code "done"} do tipo {@code minecraft:impossible}.
 */
public final class SorcererAdvancements {
	public static final ResourceLocation ROOT = SorcerersMod.id("root");
	public static final ResourceLocation AWAKENED = SorcerersMod.id("awakened");
	public static final ResourceLocation CURSED_CITY = SorcerersMod.id("cursed_city");
	public static final ResourceLocation CHAPTER1_DONE = SorcerersMod.id("chapter1_done");
	public static final ResourceLocation CHOOSE_CLASS = SorcerersMod.id("choose_class");
	public static final ResourceLocation CHOOSE_SPEC = SorcerersMod.id("choose_spec");
	public static final ResourceLocation BOARD_FIRST = SorcerersMod.id("board_first");
	public static final ResourceLocation BOARD_DAILY_CLEAR = SorcerersMod.id("board_daily_clear");
	public static final ResourceLocation HIGH_GRADE_SLAYER = SorcerersMod.id("high_grade_slayer");
	public static final ResourceLocation KARMA_EXTREME = SorcerersMod.id("karma_extreme");
	public static final ResourceLocation FORTUNE_USED = SorcerersMod.id("fortune_used");

	private static final String CRITERION = "done";

	private SorcererAdvancements() {}

	/** Concede a conquista se o servidor a tiver carregada e o jogador ainda não a possuir. */
	public static void grant(ServerPlayer player, ResourceLocation id) {
		AdvancementHolder holder = player.server.getAdvancements().get(id);
		if (holder == null) {
			return;
		}
		AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
		if (!progress.isDone()) {
			player.getAdvancements().award(holder, CRITERION);
		}
	}

	/** Sincroniza conquistas de estado ao entrar no mundo (útil para saves existentes). */
	public static void syncState(ServerPlayer player, SorcererData d) {
		if (d.hasFlag(StoryFlags.ORIGIN_CHOSEN)) {
			grant(player, ROOT);
		}
		if (d.hasFlag(StoryFlags.CE_UNLOCKED)) {
			grant(player, AWAKENED);
		}
		if (d.grade >= Grade.GRADE_3) {
			grant(player, CHAPTER1_DONE);
		}
		if (d.sorcererClass != Origins.CLASS_NONE) {
			grant(player, CHOOSE_CLASS);
		}
		if (d.specialization != 0) {
			grant(player, CHOOSE_SPEC);
		}
		int tier = Karma.tier(d);
		if (Karma.applies(d) && (tier == Karma.HERO || tier == Karma.EVIL)) {
			grant(player, KARMA_EXTREME);
		}
	}
}
