package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.net.BoardPayload;
import net.minecraft.network.chat.Component;

/**
 * Estado do Quadro de Missões no cliente (só exibição). {@link #version} sobe a cada pacote:
 * HUD e tela remontam os textos só quando ela muda.
 */
public final class ClientBoardState {
	public static boolean ready;
	public static final byte[] type = new byte[MissionBoard.OFFERS];
	public static final byte[] grade = new byte[MissionBoard.OFFERS];
	public static final byte[] mods = new byte[MissionBoard.OFFERS];
	public static final byte[] arg = new byte[MissionBoard.OFFERS];
	public static final byte[] state = new byte[MissionBoard.OFFERS];
	public static int active = MissionBoard.NONE;
	public static byte stage;
	public static int progress;
	public static boolean anchorSet;
	public static int anchorX;
	public static int anchorY;
	public static int anchorZ;
	public static int rerolls;
	public static boolean bonus;
	public static int version;

	private ClientBoardState() {}

	public static void apply(BoardPayload p) {
		ready = p.ready();
		System.arraycopy(p.types(), 0, type, 0, MissionBoard.OFFERS);
		System.arraycopy(p.grade(), 0, grade, 0, MissionBoard.OFFERS);
		System.arraycopy(p.mods(), 0, mods, 0, MissionBoard.OFFERS);
		System.arraycopy(p.arg(), 0, arg, 0, MissionBoard.OFFERS);
		System.arraycopy(p.state(), 0, state, 0, MissionBoard.OFFERS);
		active = MissionBoard.validSlot(p.active()) ? p.active() : MissionBoard.NONE;
		stage = p.stage();
		progress = Math.max(0, p.progress());
		anchorSet = p.anchorSet();
		anchorX = p.anchorX();
		anchorY = p.anchorY();
		anchorZ = p.anchorZ();
		rerolls = Math.max(0, p.rerolls());
		bonus = p.bonus();
		version++;
	}

	public static void reset() {
		ready = false;
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			type[i] = 0;
			grade[i] = 0;
			mods[i] = 0;
			arg[i] = 0;
			state[i] = MissionBoard.AVAILABLE;
		}
		active = MissionBoard.NONE;
		stage = 0;
		progress = 0;
		anchorSet = false;
		rerolls = 0;
		bonus = false;
		version++;
	}

	public static Component typeName(int slot) {
		int t = MissionBoard.validType(type[slot]) ? type[slot] : 0;
		return Component.translatable("board.sorcerers.type." + MissionBoard.TYPE_KEYS[t]);
	}

	public static Component gradeName(int slot) {
		return Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(grade[slot])]);
	}

	/** Texto do objetivo do cartão (ou estágio atual se for a missão ativa). Só chamar em rebuild(). */
	public static Component objectiveText(int slot) {
		byte t = type[slot];
		byte g = grade[slot];
		byte a = arg[slot];
		boolean isAct = active == slot;
		int st = isAct ? stage : (MissionBoard.stages(t) - 1);
		int count = MissionBoard.stageCount(t, g, a, st);
		int shown = isAct ? Math.min(progress, count) : (state[slot] == MissionBoard.DONE ? count : 0);
		if (isAct && MissionBoard.stageType(t, a, st) == Quests.REACH) {
			if (anchorSet) {
				return Component.translatable("board.sorcerers.obj.reach.at", anchorX, anchorY, anchorZ);
			}
			return Component.translatable("board.sorcerers.obj.reach");
		}
		return switch (t) {
			case MissionBoard.EXORCISM -> Component.translatable("board.sorcerers.obj.exorcism", shown, count);
			case MissionBoard.HUNT -> Component.translatable("board.sorcerers.obj.hunt", shown, count);
			case MissionBoard.PURIFY -> Component.translatable("board.sorcerers.obj.purify", shown, count);
			case MissionBoard.TRAINING -> Component.translatable(
					a == MissionBoard.TRAIN_REINFORCE ? "board.sorcerers.obj.training.1" : "board.sorcerers.obj.training.0",
					shown, count);
			case MissionBoard.DUEL_MASTERY -> Component.translatable("board.sorcerers.obj.duel." + Math.max(0, Math.min(3, a)), shown, count);
			case MissionBoard.BARRIER_HOLD -> Component.translatable("board.sorcerers.obj.barrier", shown, count);
			case MissionBoard.GRADE_BOUNTY -> Component.translatable("board.sorcerers.obj.bounty",
					Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(a)]), shown, count);
			case MissionBoard.RESONANCE_TRIAL -> Component.translatable("board.sorcerers.obj.resonance." + Math.max(0, Math.min(2, a)), shown, count);
			default -> Component.empty();
		};
	}

	/** Recompensas do card em 4 partes (XP, TP, ienes, Fama), para a grade 2×2 do Quadro. */
	public static final int REWARD_PARTS = 4;

	public static void rewardParts(int slot, Component[] out, int offset) {
		int xp = MissionBoard.rewardXp(grade[slot], type[slot], ClientSorcererState.grade);
		int tp = MissionBoard.rewardTp(grade[slot], type[slot], ClientSorcererState.grade, ClientSorcererState.fame);
		int yen = MissionBoard.rewardYen(grade[slot], type[slot], ClientSorcererState.grade);
		int fame = MissionBoard.rewardFame(grade[slot], type[slot], ClientSorcererState.grade);
		out[offset] = Component.translatable("screen.sorcerers.board.reward_part_xp", xp);
		out[offset + 1] = Component.translatable("screen.sorcerers.board.reward_part_tp", tp);
		out[offset + 2] = Component.translatable("screen.sorcerers.board.reward_part_yen", yen);
		out[offset + 3] = Component.translatable("screen.sorcerers.board.reward_part_fame", fame);
	}
}
