package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.net.QuestPayload;
import net.minecraft.network.chat.Component;

/**
 * Missões vistas pelo cliente (só exibição). {@link #version} sobe a cada pacote: HUD e diário remontam
 * os textos só quando ela muda.
 */
public final class ClientQuestState {
	public static int quest = Quests.NONE;
	public static final int[] progress = new int[Quests.MAX_OBJECTIVES];
	public static long done;
	public static boolean anchorSet;
	public static int anchorX;
	public static int anchorY;
	public static int anchorZ;
	public static int version;

	private ClientQuestState() {}

	public static void apply(QuestPayload p) {
		quest = Quests.valid(p.quest()) ? p.quest() : Quests.NONE;
		System.arraycopy(p.progress(), 0, progress, 0, Quests.MAX_OBJECTIVES);
		done = p.done();
		anchorSet = p.anchorSet();
		anchorX = p.anchorX();
		anchorY = p.anchorY();
		anchorZ = p.anchorZ();
		version++;
	}

	public static void reset() {
		quest = Quests.NONE;
		for (int i = 0; i < progress.length; i++) {
			progress[i] = 0;
		}
		done = 0L;
		anchorSet = false;
		version++;
	}

	public static boolean isDone(int q) {
		return (done & (1L << q)) != 0;
	}

	/** Objetivo atual da missão ativa (primeiro incompleto). */
	public static int objective() {
		if (!Quests.valid(quest)) {
			return Quests.NONE;
		}
		Quests.Quest def = Quests.get(quest);
		for (int i = 0; i < def.objectives(); i++) {
			if (progress[i] < def.count[i]) {
				return i;
			}
		}
		return def.objectives() - 1;
	}

	/** Texto de um objetivo. Monta um Component novo: só chamar quando os dados mudam (cache de quem usa). */
	public static Component objectiveText(int q, int o, int shownProgress) {
		Quests.Quest def = Quests.get(q);
		String key = "quest.sorcerers." + def.key + ".o" + (o + 1);
		if (def.type[o] == Quests.REACH && quest == q && anchorSet) {
			return Component.translatable(key + ".at", anchorX, anchorY, anchorZ);
		}
		return Component.translatable(key, Math.min(shownProgress, def.count[o]), def.count[o]);
	}

	public static Component name(int q) {
		return Component.translatable("quest.sorcerers." + Quests.get(q).key);
	}

	/** Verdadeiro se o objetivo atual da história pede conversar ou duelar com o NPC deste papel (desenha "!" dourado). */
	public static boolean wantsTalkWith(int role) {
		if (!Quests.valid(quest)) {
			return false;
		}
		int o = objective();
		if (o < 0) {
			return false;
		}
		Quests.Quest def = Quests.get(quest);
		return (def.type[o] == Quests.TALK || def.type[o] == Quests.SPARRING_WIN) && def.arg[o] == role;
	}

	/** Verdadeiro se o objetivo atual da história é chegar a uma área marcada (mostra feixe de partículas). */
	public static boolean isReachObjective() {
		if (!Quests.valid(quest) || !anchorSet) {
			return false;
		}
		int o = objective();
		return o >= 0 && Quests.get(quest).type[o] == Quests.REACH;
	}
}
