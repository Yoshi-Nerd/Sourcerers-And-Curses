package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Avisos de marcos de progressão disparados uma única vez ao subir de nível:
 * nível 10 (desbloqueio de Classe), nível 40 (Especialização) e pontos da Árvore de Classe.
 */
public final class ProgressionAlerts {
	private ProgressionAlerts() {}

	/** Inicializa os rastreadores de runtime ao entrar no mundo (evita alertas repetidos no login). */
	public static void syncBaseline(SorcererData d) {
		d.lastNotifiedLevel = d.level;
		d.lastNotifiedTreeEarned = ClassTree.earnedPoints(d);
		d.lastNotifiedSkillEarned = com.sorcerersandcurses.logic.SkillTree.earnedPoints(d);
	}

	/** Conferido dentro de PlayerSorcerer.flush quando sheetDirty é true (custo zero fora de mudanças). */
	public static void check(ServerPlayer player, SorcererData d) {
		int curLevel = d.level;
		int curTree = ClassTree.earnedPoints(d);
		int curSkill = com.sorcerersandcurses.logic.SkillTree.earnedPoints(d);
		if (d.lastNotifiedLevel < 0) {
			d.lastNotifiedLevel = curLevel;
			d.lastNotifiedTreeEarned = curTree;
			d.lastNotifiedSkillEarned = curSkill;
			return;
		}
		int oldLevel = d.lastNotifiedLevel;
		int oldTree = d.lastNotifiedTreeEarned;
		int oldSkill = d.lastNotifiedSkillEarned;
		if (curLevel > oldLevel) {
			if (oldLevel < Origins.CLASS_MIN_LEVEL && curLevel >= Origins.CLASS_MIN_LEVEL && d.sorcererClass == Origins.CLASS_NONE) {
				player.sendSystemMessage(Component.translatable("message.sorcerers.class_unlocked").withColor(0xFFFFD866));
				player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.15f);
			}
			if (oldLevel < Origins.SPEC_MIN_LEVEL && curLevel >= Origins.SPEC_MIN_LEVEL
					&& d.sorcererClass != Origins.CLASS_NONE && d.specialization == 0) {
				player.sendSystemMessage(Component.translatable("message.sorcerers.spec_unlocked").withColor(0xFFFFD866));
				player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.75f, 1.2f);
			}
			if (curTree > oldTree && d.sorcererClass != Origins.CLASS_NONE) {
				int gained = curTree - oldTree;
				player.sendSystemMessage(Component.translatable("message.sorcerers.tree_point_gained", gained).withColor(0xFF9BE0FF));
				player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65f, 1.25f);
			}
			if (curSkill > oldSkill) {
				int gained = curSkill - oldSkill;
				player.sendSystemMessage(Component.translatable("message.sorcerers.skill_point_gained", gained).withColor(0xFF7BE8B8));
				player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65f, 1.35f);
			}
		}
		d.lastNotifiedLevel = curLevel;
		d.lastNotifiedTreeEarned = curTree;
		d.lastNotifiedSkillEarned = curSkill;
	}
}
