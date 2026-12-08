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

	/** Evento de jogo. Avança a missão de história e a do quadro de forma independente. @return se alguma mudou */
	public static boolean event(ServerPlayer p, int type, int arg) {
		SorcererData d = SorcererAttachments.get(p);
		boolean board = d.boardActive != com.sorcerersandcurses.logic.MissionBoard.NONE
				&& BoardEvents.event(p, d, type, arg);
		if (d.quest == Quests.NONE) {
			return board;
		}
		int q = d.quest;
		int o = Quests.objective(d);
		int r = Quests.onEvent(d, type, arg);
		after(p, d, q, o, r);
		return r != Quests.NO_CHANGE || board;
	}

	/**
	 * Clique direito num NPC:
	 * - Prioridade 1: se a missão PRINCIPAL atual pede para falar com este NPC, avança a história (diálogo principal).
	 * - Prioridade 2: abre o diálogo interativo avançado (com opção de aceitar/entregar a side-quest do NPC e conversar).
	 */
	public static void talk(ServerPlayer p, QuestNpcEntity npc) {
		SorcererData d = SorcererAttachments.get(p);
		int q = d.quest;
		// Escolha de diálogo com Karma: a da história segura a conversa até o jogador escolher.
		int choice = com.sorcerersandcurses.logic.DialogChoices.pending(d, npc.role());
		boolean progressed = !com.sorcerersandcurses.logic.DialogChoices.blocksTalk(choice)
				&& Quests.objectiveType(d) == Quests.TALK && event(p, Quests.TALK, npc.role());
		com.sorcerersandcurses.player.PlayerSorcerer.flush(p, d, com.sorcerersandcurses.player.PlayerSorcerer.now(p));
		byte dialogQuest = (byte) (progressed ? q : -1);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,
				new com.sorcerersandcurses.net.NpcDialogPayload(npc.getId(), (byte) npc.role(), dialogQuest, (byte) choice));
	}

	/**
	 * Escolha de diálogo com Karma (C2S): valida a proximidade do NPC e o momento, muda o Karma e, se a escolha é de
	 * uma missão, avança a conversa e reabre o diálogo com a fala da missão.
	 */
	public static boolean handleDialogChoice(ServerPlayer p, SorcererData d, int choice, int option) {
		if (!com.sorcerersandcurses.logic.DialogChoices.valid(choice)) {
			return false;
		}
		int role = com.sorcerersandcurses.logic.DialogChoices.ROLE[choice];
		java.util.List<QuestNpcEntity> near = p.serverLevel().getEntitiesOfClass(QuestNpcEntity.class,
				p.getBoundingBox().inflate(8.0), e -> e.isAlive() && e.role() == role);
		if (near.isEmpty()) {
			p.displayClientMessage(Component.translatable("message.sorcerers.npc_too_far"), true);
			return false;
		}
		int q = d.quest;
		int delta = com.sorcerersandcurses.logic.DialogChoices.choose(d, choice, option);
		if (delta == 0) {
			return false;
		}
		p.displayClientMessage(Component.translatable(delta > 0 ? "message.sorcerers.choice_karma_up"
				: "message.sorcerers.choice_karma_down", Math.abs(delta)).withColor(delta > 0 ? 0xFF7BD88F : 0xFFFF8A7A), true);
		p.playNotifySound(delta > 0 ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 0.8f, 1f);
		byte dialogQuest = -1;
		if (com.sorcerersandcurses.logic.DialogChoices.blocksTalk(choice)
				&& Quests.objectiveType(d) == Quests.TALK && event(p, Quests.TALK, role)) {
			dialogQuest = (byte) q;
		}
		com.sorcerersandcurses.player.PlayerSorcerer.flush(p, d, com.sorcerersandcurses.player.PlayerSorcerer.now(p));
		if (dialogQuest >= 0) {
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,
					new com.sorcerersandcurses.net.NpcDialogPayload(near.get(0).getId(), (byte) role, dialogQuest, (byte) -1));
		}
		return true;
	}

	/** Botão de Side-Quest no diálogo avançado do NPC (C2S): aceita ou entrega a side-quest atual/próxima daquele NPC. */
	public static void handleNpcSideQuest(ServerPlayer p, SorcererData d, int npcRole) {
		if (com.sorcerersandcurses.logic.NpcReactions.refusesService(d, npcRole)) {
			p.displayClientMessage(Component.translatable("message.sorcerers.shoko_refuses").withColor(0xFFFF8A7A), true);
			return;
		}
		int sideId = com.sorcerersandcurses.logic.MentorQuests.activeOrNextForNpc(d, npcRole);
		if (sideId < 0) {
			return;
		}
		int res = com.sorcerersandcurses.logic.MentorQuests.talk(d, sideId);
		if (res == com.sorcerersandcurses.logic.MentorQuests.TALK_COMPLETED) {
			p.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
					net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.9f);
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,
					new com.sorcerersandcurses.net.BannerPayload(com.sorcerersandcurses.net.BannerPayload.SIDE_QUEST_DONE, sideId, 0));
			com.sorcerersandcurses.player.SorcererAdvancements.syncProgress(p, d);
		} else if (res == com.sorcerersandcurses.logic.MentorQuests.TALK_STARTED) {
			p.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
					net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.1f);
		}
		com.sorcerersandcurses.player.PlayerSorcerer.flush(p, d, com.sorcerersandcurses.player.PlayerSorcerer.now(p));
	}

	/** Tratamento da Shoko Ieiri (C2S): cura total perto dela; recusa a quem tem Karma Maligno. */
	public static boolean handleShokoTreatment(ServerPlayer p, SorcererData d) {
		int role = Quests.NPC_RCT_MASTER;
		if (p.serverLevel().getEntitiesOfClass(QuestNpcEntity.class, p.getBoundingBox().inflate(8.0),
				e -> e.isAlive() && e.role() == role).isEmpty()) {
			p.displayClientMessage(Component.translatable("message.sorcerers.npc_too_far"), true);
			return false;
		}
		if (com.sorcerersandcurses.logic.NpcReactions.refusesService(d, role)) {
			p.displayClientMessage(Component.translatable("message.sorcerers.shoko_refuses").withColor(0xFFFF8A7A), true);
			return false;
		}
		p.setHealth(p.getMaxHealth());
		p.clearFire();
		p.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
		p.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
		p.removeEffect(net.minecraft.world.effect.MobEffects.WEAKNESS);
		p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
		p.displayClientMessage(Component.translatable("message.sorcerers.shoko_treated").withColor(0xFF7BD88F), true);
		return true;
	}

	/** Fixa ou limpa (id = -1) a side-quest rastreada no HUD do jogador (C2S). */
	public static void handleTrackSideQuest(ServerPlayer p, SorcererData d, int sideId) {
		if (com.sorcerersandcurses.logic.MentorQuests.setTracked(d, sideId)) {
			p.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.45f, 1.15f);
		}
	}

	/** Avança side-quests baseadas em bloqueio/aparada (Kusakabe e Maki). */
	public static void onMentorBlock(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onBlockOrParryMask(d));
	}

	/** Avança side-quests e missões do quadro baseadas em aparada perfeita. */
	public static void onMentorParry(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onParry(d));
		event(p, Quests.PARRY, Quests.ANY);
	}

	/** Avança side-quests e missões do quadro baseadas em esquiva perfeita. */
	public static void onMentorDodge(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onDodge(d));
		event(p, Quests.DODGE, Quests.ANY);
	}

	/** Avança side-quests e missões do quadro baseadas em combos fechados. */
	public static void onMentorCombo(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onCombo(d));
		event(p, Quests.COMBO, Quests.ANY);
	}

	/** Avança side-quests e missões do quadro baseadas em ataques fortes acertados. */
	public static void onMentorHeavyHit(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onHeavyHit(d));
		event(p, Quests.HEAVY_HIT, Quests.ANY);
	}

	/** Avança side-quests e missões do quadro baseadas em Impactos Ressonantes. */
	public static void onMentorImpact(ServerPlayer p, SorcererData d) {
		com.sorcerersandcurses.player.SorcererAdvancements.grant(p, com.sorcerersandcurses.player.SorcererAdvancements.FIRST_KOKUSEN);
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onImpact(d));
		event(p, Quests.IMPACT_HIT, Quests.ANY);
	}

	/** Avança side-quests baseadas em golpes no Boneco de Treino. */
	public static void onMentorDummyHit(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onDummyHit(d));
		event(p, Quests.DUMMY_HIT, Quests.ANY);
	}

	/** Avança side-quests baseadas em abates de hostis (Shoko, Yuki, Megumi, Nobara, Panda, Gojo 3, Yaga 2). */
	public static void onMentorKill(ServerPlayer p, SorcererData d, byte mobGrade) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onKillHostile(d, mobGrade));
	}

	/** Avança side-quests baseadas em uso de técnicas (Gojo e Toge Inumaki). */
	public static void onMentorTechnique(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onTechnique(d));
	}

	/** Avança side-quests baseadas em golpes reforçados (Yuji Itadori). */
	public static void onMentorReinforceHit(ServerPlayer p, SorcererData d) {
		notifySideMask(p, d, com.sorcerersandcurses.logic.MentorQuests.onReinforceHit(d));
	}

	private static void notifySideMask(ServerPlayer p, SorcererData d, long mask) {
		if (mask == 0) {
			return;
		}
		d.sheetDirty = true;
		for (int id = 0; id < com.sorcerersandcurses.logic.MentorQuests.COUNT; id++) {
			if ((mask & (1L << id)) != 0) {
				int prog = d.mentorProgress[id];
				int goal = com.sorcerersandcurses.logic.MentorQuests.GOALS[id];
				String npcKey = "entity.sorcerers.npc_" + Quests.NPC_KEYS[com.sorcerersandcurses.logic.MentorQuests.NPC_ROLES[id]];
				p.displayClientMessage(Component.translatable(
						prog >= goal ? "message.sorcerers.mentor_ready" : "message.sorcerers.mentor_progress",
						Component.translatable(npcKey), prog, goal), true);
			}
		}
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

	/** Prepara o objetivo atual: chama o NPC (e marca sua posição no HUD quando no Instituto) ou marca a área. */
	private static void prepare(ServerPlayer p, SorcererData d) {
		int o = Quests.objective(d);
		if (o == Quests.NONE) {
			return;
		}
		Quests.Quest def = Quests.get(d.quest);
		if (def.type[o] == Quests.TALK || def.type[o] == Quests.SPARRING_WIN) {
			QuestNpcEntity npc = QuestWorld.ensureNpc(p, def.arg[o]);
			com.sorcerersandcurses.world.WorldSitesData sites = com.sorcerersandcurses.world.WorldSitesData.get(p.server.overworld());
			if (Quests.isRenegade(def.arg[o]) && sites.cityLocated) {
				// Renegados ficam na Cidade: o marcador aponta o posto deles mesmo com o chunk descarregado.
				int role = def.arg[o];
				Quests.setAnchor(d, sites.cityX + com.sorcerersandcurses.logic.SiteLayout.cityNpcOffsetX(role),
						sites.cityY + com.sorcerersandcurses.logic.SiteLayout.cityNpcOffsetY(role),
						sites.cityZ + com.sorcerersandcurses.logic.SiteLayout.cityNpcOffsetZ(role));
			} else if (npc != null && sites.instituteBuilt) {
				Quests.setAnchor(d, npc.getBlockX(), npc.getBlockY(), npc.getBlockZ());
			}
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
		p.sendSystemMessage(Component.translatable("message.sorcerers.quest_done", name(q), com.sorcerersandcurses.logic.Progression.scaledXp(d, def.xp), Quests.storyPoints(q)));
		// Só missões que promovem de grau tocam o som de desafio; as demais, um som leve.
		if (def.grade != Quests.NONE) {
			p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1f);
		} else {
			p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1f);
		}
		if (def.flag == StoryFlags.CE_UNLOCKED) {
			EnergyLogic.recomputeDerived(d);
			d.energy = d.maxEnergy;
			p.sendSystemMessage(Component.translatable("message.sorcerers.awakened"));
			com.sorcerersandcurses.player.SorcererAdvancements.grant(p, com.sorcerersandcurses.player.SorcererAdvancements.AWAKENED);
			// Entrega o Talismã de Retorno ao concluir O Despertar (para voltar ao Instituto depois de explorar).
			if (!p.getInventory().contains(s -> s.is(SorcererItems.RETURN_TALISMAN))) {
				ItemStack talisman = new ItemStack(SorcererItems.RETURN_TALISMAN);
				if (!p.getInventory().add(talisman)) {
					p.drop(talisman, false);
				}
			}
		}
		if (def.learn != Quests.NONE) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.quest_learned",
					Component.translatable("technique.sorcerers." + com.sorcerersandcurses.logic.Techniques.KEYS[def.learn])));
		}
		if (def.grade != Quests.NONE) {
			p.sendSystemMessage(Component.translatable("message.sorcerers.promoted",
					Component.translatable("grade.sorcerers." + Grade.KEYS[Grade.clamp(d.grade)])));
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,
					new com.sorcerersandcurses.net.BannerPayload(com.sorcerersandcurses.net.BannerPayload.GRADE_UP, Grade.clamp(d.grade), 0));
			if (d.grade >= Grade.GRADE_3) {
				com.sorcerersandcurses.player.SorcererAdvancements.grant(p, com.sorcerersandcurses.player.SorcererAdvancements.CHAPTER1_DONE);
			}
		}
		com.sorcerersandcurses.player.SorcererAdvancements.syncProgress(p, d);
		if (q == Quests.CH2_PROMOTION) {
			d.gainYen(2000);
			d.markSheetDirty();
			ItemStack cleaver = new ItemStack(SorcererItems.TOOLS[com.sorcerersandcurses.item.CursedTools.CLEAVER]);
			Component cleaverName = cleaver.getHoverName();
			BoardLoot.give(p, cleaver);
			p.sendSystemMessage(Component.translatable("message.sorcerers.ch2_reward", d.scaledYen(2000), cleaverName));
		}
		if (q == Quests.CH3_Q08) {
			if (d.hasFlag(StoryFlags.JUNPEI_REDEEMED)) {
				com.sorcerersandcurses.logic.Fame.grant(d, 25);
				d.markSheetDirty();
			} else if (d.hasFlag(StoryFlags.JUNPEI_FALLEN)) {
				com.sorcerersandcurses.logic.Progression.grantXp(d, 300);
				d.gainYen(400);
				d.markSheetDirty();
			}
		}
		if (q == Quests.CH3_PROMOTION) {
			d.gainYen(3500);
			com.sorcerersandcurses.logic.Fame.grant(d, 120);
			d.markSheetDirty();
			p.sendSystemMessage(Component.translatable("message.sorcerers.ch3_reward", d.scaledYen(3500),
					com.sorcerersandcurses.logic.Fame.scaled(d, 120)));
		}
		int next = Quests.next(q);
		if (next != Quests.NONE) {
			start(p, d, next, false);
		}
	}
}
