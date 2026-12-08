package com.sorcerersandcurses.player;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Difficulty;
import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.MentorQuests;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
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
	// Fase Final, item 2
	public static final ResourceLocation CHAPTER2_DONE = SorcerersMod.id("chapter2_done");
	public static final ResourceLocation CHAPTER3_DONE = SorcerersMod.id("chapter3_done");
	public static final ResourceLocation MAHITO_DEFEATED = SorcerersMod.id("mahito_defeated");
	public static final ResourceLocation HANAMI_DEFEATED = SorcerersMod.id("hanami_defeated");
	public static final ResourceLocation FIRST_DOMAIN = SorcerersMod.id("first_domain");
	public static final ResourceLocation DOMAIN_CLASH_WIN = SorcerersMod.id("domain_clash_win");
	public static final ResourceLocation FIRST_KOKUSEN = SorcerersMod.id("first_kokusen");
	public static final ResourceLocation FIRST_VOW = SorcerersMod.id("first_vow");
	public static final ResourceLocation FIRST_RCT_HEAL = SorcerersMod.id("first_rct_heal");
	public static final ResourceLocation FIRST_CURTAIN = SorcerersMod.id("first_curtain");
	public static final ResourceLocation MASTERS_DONE = SorcerersMod.id("masters_done");
	public static final ResourceLocation MAX_FAME = SorcerersMod.id("max_fame");
	public static final ResourceLocation HONORED_STORY = SorcerersMod.id("honored_story");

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
		syncProgress(player, d);
		if (d.masteryXp[Techniques.DOMAIN_EXPANSION] > 0) {
			grant(player, FIRST_DOMAIN);
		}
		if (d.masteryXp[Techniques.REVERSE_TECHNIQUE] > 0) {
			grant(player, FIRST_RCT_HEAL);
		}
		if (d.activeVows != 0) {
			grant(player, FIRST_VOW);
		}
	}

	/**
	 * Conquistas de progresso derivadas do estado salvo (capítulos, chefes, Mestres, Fama, história no
	 * O Mais Honrado). Chamado ao entrar e ao concluir missões/contratos (eventos, nunca no tick).
	 */
	public static void syncProgress(ServerPlayer player, SorcererData d) {
		if (d.hasFlag(StoryFlags.CHAPTER_2_COMPLETED)) {
			grant(player, CHAPTER2_DONE);
		}
		boolean ch3 = d.hasFlag(StoryFlags.CHAPTER_3_COMPLETED);
		if (ch3) {
			grant(player, CHAPTER3_DONE);
			if (d.worldDifficulty == Difficulty.HONORED) {
				grant(player, HONORED_STORY);
			}
		}
		if ((d.questsDone & (1L << Quests.CH2_Q10)) != 0L) {
			grant(player, MAHITO_DEFEATED);
		}
		if ((d.questsDone & (1L << Quests.CH3_Q09)) != 0L) {
			grant(player, HANAMI_DEFEATED);
		}
		if (MentorQuests.isDone(d, MentorQuests.SIMPLE) && MentorQuests.isDone(d, MentorQuests.RCT)
				&& MentorQuests.isDone(d, MentorQuests.DOMAIN)) {
			grant(player, MASTERS_DONE);
		}
		if (Fame.rank(d.fame) == Fame.RANK_COUNT - 1) {
			grant(player, MAX_FAME);
		}
	}
}
