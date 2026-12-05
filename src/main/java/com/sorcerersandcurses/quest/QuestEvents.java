package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Ponte entre os eventos do jogo e a lógica pura de missões (Quests). Abate, conversa, uso de item,
 * técnica, bloqueio e golpe reforçado chegam por evento; área, nível e grau são checados a cada 20 ticks
 * no passo do jogador. O progresso vai ao cliente pelo flush (questDirty), só quando muda.
 */
public final class QuestEvents {
	private QuestEvents() {}

	/** Evento de jogo. Caminho rápido sem missão ativa: uma comparação. @return se a missão mudou */
	public static boolean event(ServerPlayer p, int type, int arg) {
		SorcererData d = SorcererAttachments.get(p);
		if (d.quest == Quests.NONE) {
			return false;
		}
		int q = d.quest;
		int o = Quests.objective(d);
		int r = Quests.onEvent(d, type, arg);
		after(p, d, q, o, r);
		return r != Quests.NO_CHANGE;
	}

	/** Clique direito num NPC: avança o objetivo de conversa e mostra a fala. */
	public static void talk(ServerPlayer p, QuestNpcEntity npc) {
		SorcererData d = SorcererAttachments.get(p);
		int q = d.quest;
		boolean progressed = Quests.objectiveType(d) == Quests.TALK && event(p, Quests.TALK, npc.role());
		String line = progressed ? "quest.sorcerers." + Quests.get(q).key + ".talk"
				: "npc.sorcerers." + Quests.NPC_KEYS[npc.role()] + ".idle";
		p.sendSystemMessage(Component.translatable("npc.sorcerers.says", npc.getName(), Component.translatable(line)));
	}

	/** A cada 20 ticks (dentro do passo de 5 do jogador): começa a primeira missão e checa os objetivos de estado. */
	public static void periodic(ServerPlayer p, SorcererData d) {
		if (d.quest == Quests.NONE) {
			int first = Quests.firstAvailable(d);
			if (first != Quests.NONE) {
				start(p, d, first, false);
			}
			return;
		}
		if (Quests.needsAnchor(d)) {
			prepare(p, d);
		}
		int q = d.quest;
		int o = Quests.objective(d);
		after(p, d, q, o, Quests.checkState(d, p.getX(), p.getY(), p.getZ()));
	}

	public static boolean start(ServerPlayer p, SorcererData d, int q, boolean force) {
		if (!(force ? Quests.forceStart(d, q) : Quests.start(d, q))) {
			return false;
		}
		Quests.Quest def = Quests.get(q);
		p.sendSystemMessage(Component.translatable("message.sorcerers.quest_started", name(q)));
		if (def.startItem == Quests.ITEM_FINGER && !p.getInventory().contains(s -> s.is(SorcererItems.CURSED_FINGER))) {
			ItemStack stack = new ItemStack(SorcererItems.CURSED_FINGER);
			if (!p.getInventory().add(stack)) {
				p.drop(stack, false);
			}
		}
		prepare(p, d);
		return true;
	}

	/** Pula a missão ativa (comando de teste), com as recompensas. */
	public static boolean skip(ServerPlayer p) {
		SorcererData d = SorcererAttachments.get(p);
		int q = d.quest;
		if (Quests.complete(d) == Quests.NONE) {
			return false;
		}
		onCompleted(p, d, q);
		return true;
	}

	public static Component name(int q) {
		return Component.translatable("quest.sorcerers." + Quests.get(q).key);
	}

	/** Prepara o objetivo atual: chama o NPC ou marca a área. */
	private static void prepare(ServerPlayer p, SorcererData d) {
		int o = Quests.objective(d);
		if (o == Quests.NONE) {
			return;
		}
		Quests.Quest def = Quests.get(d.quest);
		if (def.type[o] == Quests.TALK) {
			QuestWorld.ensureNpc(p, def.arg[o]);
		} else if (def.type[o] == Quests.REACH && !d.questAnchorSet) {
			QuestWorld.markArea(p, d);
		}
	}

	private static void after(ServerPlayer p, SorcererData d, int q, int o, int result) {
		if (result == Quests.NO_CHANGE || result == Quests.PROGRESS) {
			return;
		}
		Quests.Quest def = Quests.get(q);
		if (def.type[o] == Quests.REACH) {
			QuestWorld.spawnAtArea(p, d, def.spawn, Quests.curseCount(q));
		}
		if (result == Quests.OBJECTIVE_DONE) {
			p.displayClientMessage(Component.translatable("message.sorcerers.objective_done"), true);
			p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
			prepare(p, d);
		} else {
			onCompleted(p, d, q);
		}
	}

	private static void onCompleted(ServerPlayer p, SorcererData d, int q) {
		Quests.Quest def = Quests.get(q);
		p.sendSystemMessage(Component.translatable("message.sorcerers.quest_done", name(q), def.xp));
		p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1f);
		if (def.flag == StoryFlags.CE_UNLOCKED) {
			EnergyLogic.recomputeDerived(d);
			d.energy = d.maxEnergy;
			p.sendSystemMessage(Component.translatable("message.sorcerers.awakened"));
		}
		if (def.learn != Quests.NONE) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.quest_learned",
					Component.translatable("technique.sorcerers." + com.sorcerersandcurses.logic.Techniques.KEYS[def.learn])));
		}
		if (def.grade != Quests.NONE) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.promoted",
					Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(d.grade)])));
		}
		int next = Quests.next(q);
		if (next != Quests.NONE) {
			start(p, d, next, false);
		}
	}
}
