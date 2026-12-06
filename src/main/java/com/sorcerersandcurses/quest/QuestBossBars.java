package com.sorcerersandcurses.quest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;

/**
 * Boss Bars leves para o Chefe do Centro de Detenção e Elites de Caçada do Mission Board.
 * Custo zero quando não há chefes vivos (lista vazia = um único teste isEmpty).
 * Atualiza vida por evento de dano e jogadores próximos a cada 10 ticks.
 */
public final class QuestBossBars {
	private static final double RANGE_SQ = 40.0 * 40.0;
	private static final List<Entry> ACTIVE = new ArrayList<>();

	private record Entry(LivingEntity mob, ServerBossEvent bar) {}

	private QuestBossBars() {}

	public static boolean hasActive() {
		return !ACTIVE.isEmpty();
	}

	/** Registra Boss Bar se a entidade for chefe da história ou elite de Caçada. Idempotente. */
	public static void track(LivingEntity mob) {
		if (!mob.isAlive() || !(mob.level() instanceof ServerLevel)) {
			return;
		}
		Set<String> tags = mob.getTags();
		if (tags.isEmpty()) {
			return;
		}
		boolean storyBoss = tags.contains(QuestWorld.BOSS_TAG);
		boolean boardHunt = !storyBoss && tags.contains(QuestWorld.BOARD_HUNT_TAG);
		if (!storyBoss && !boardHunt) {
			return;
		}
		for (int i = 0, n = ACTIVE.size(); i < n; i++) {
			if (ACTIVE.get(i).mob == mob) {
				return;
			}
		}
		Component name = mob.getDisplayName();
		BossEvent.BossBarColor color = storyBoss ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED;
		BossEvent.BossBarOverlay overlay = storyBoss ? BossEvent.BossBarOverlay.NOTCHED_10 : BossEvent.BossBarOverlay.NOTCHED_6;
		ServerBossEvent bar = new ServerBossEvent(name, color, overlay);
		bar.setProgress(progressOf(mob));
		ACTIVE.add(new Entry(mob, bar));
		syncPlayers(ACTIVE.get(ACTIVE.size() - 1));
	}

	/** Evento AFTER_DAMAGE: atualiza apenas a barra da entidade atingida. */
	public static void onDamage(LivingEntity mob) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		for (int i = 0, n = ACTIVE.size(); i < n; i++) {
			Entry e = ACTIVE.get(i);
			if (e.mob == mob) {
				e.bar.setProgress(progressOf(mob));
				return;
			}
		}
	}

	/** Evento AFTER_DEATH ou descarte manual: remove imediatamente a barra. */
	public static void untrack(LivingEntity mob) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		for (int i = ACTIVE.size() - 1; i >= 0; i--) {
			Entry e = ACTIVE.get(i);
			if (e.mob == mob) {
				e.bar.removeAllPlayers();
				ACTIVE.remove(i);
				return;
			}
		}
	}

	/** Chamado a cada 10 ticks apenas quando há ao menos 1 chefe ativo. */
	public static void tick(MinecraftServer server) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		for (int i = ACTIVE.size() - 1; i >= 0; i--) {
			Entry e = ACTIVE.get(i);
			if (!e.mob.isAlive() || e.mob.isRemoved()) {
				e.bar.removeAllPlayers();
				ACTIVE.remove(i);
				continue;
			}
			e.bar.setProgress(progressOf(e.mob));
			syncPlayers(e);
		}
	}

	private static void syncPlayers(Entry e) {
		if (!(e.mob.level() instanceof ServerLevel level)) {
			return;
		}
		List<ServerPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			if (p.distanceToSqr(e.mob) <= RANGE_SQ) {
				e.bar.addPlayer(p);
			} else {
				e.bar.removePlayer(p);
			}
		}
		// Remove quem mudou de dimensão ou desconectou.
		if (!e.bar.getPlayers().isEmpty()) {
			List<ServerPlayer> current = new ArrayList<>(e.bar.getPlayers());
			for (int i = 0, n = current.size(); i < n; i++) {
				ServerPlayer p = current.get(i);
				if (p.isRemoved() || p.serverLevel() != level || p.distanceToSqr(e.mob) > RANGE_SQ) {
					e.bar.removePlayer(p);
				}
			}
		}
	}

	private static float progressOf(LivingEntity mob) {
		float max = mob.getMaxHealth();
		return max <= 0f ? 0f : Mth.clamp(mob.getHealth() / max, 0f, 1f);
	}

	public static void clear() {
		for (int i = 0, n = ACTIVE.size(); i < n; i++) {
			ACTIVE.get(i).bar.removeAllPlayers();
		}
		ACTIVE.clear();
	}
}
