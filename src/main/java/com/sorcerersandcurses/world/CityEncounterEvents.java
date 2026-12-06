package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.CityEncounters;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.quest.QuestWorld;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;

/**
 * Gatilhos dos cenários fixos da Cidade (Escola Abandonada e arena do Túnel do Metrô). Chamado só pelo passo periódico
 * do jogador (a cada 20 ticks, dentro da Cidade): um teste de AABB pré-calculada sem alocação; a busca de entidades e
 * os spawns só acontecem quando um cenário desperta (no máximo uma vez a cada {@link CityEncounters#COOLDOWN_TICKS}).
 */
public final class CityEncounterEvents {
	private static final long[] LAST = new long[CityEncounters.COUNT];
	private static final Component[] NAMES = new Component[CityEncounters.COUNT];
	private static final Component[] BOSS_NAMES = new Component[CityEncounters.COUNT];
	private static final Component[] MESSAGES = new Component[CityEncounters.COUNT];

	static {
		for (int i = 0; i < CityEncounters.COUNT; i++) {
			String k = CityEncounters.KEYS[i];
			NAMES[i] = Component.translatable("entity.sorcerers.encounter." + k);
			BOSS_NAMES[i] = Component.translatable("entity.sorcerers.encounter." + k + ".boss");
			MESSAGES[i] = Component.translatable("message.sorcerers.encounter." + k).withColor(0xFFB070F0);
		}
		reset();
	}

	private CityEncounterEvents() {}

	/** Ao iniciar o servidor (e nos testes): todos os cenários prontos para despertar. */
	public static void reset() {
		for (int i = 0; i < LAST.length; i++) {
			LAST[i] = -1L;
		}
	}

	/**
	 * Se o jogador está na AABB de um cenário pronto, desperta as maldições dos pontos fixos.
	 * Devolve o cenário despertado ou -1.
	 */
	public static int check(ServerPlayer p, int cityX, int cityY, int cityZ) {
		int id = CityEncounters.encounterAt(p.getBlockX() - cityX, p.getBlockY() - cityY, p.getBlockZ() - cityZ);
		if (id < 0) {
			return -1;
		}
		// Durante o Arco do Junpei a própria missão povoa a Escola Abandonada: sem cenário por cima.
		if (Quests.isJunpeiArc(com.sorcerersandcurses.player.SorcererAttachments.get(p).quest) && id != CityEncounters.SUBWAY_ARENA) {
			return -1;
		}
		ServerLevel level = p.serverLevel();
		long now = level.getGameTime();
		if (!CityEncounters.ready(LAST[id], now)) {
			return -1;
		}
		LAST[id] = now;
		int[] b = CityEncounters.TRIGGER[id];
		AABB box = new AABB(cityX + b[0], cityY + b[1], cityZ + b[2], cityX + b[3] + 1, cityY + b[4] + 1, cityZ + b[5] + 1);
		// Não empilha: maldições do despertar anterior ainda vivas seguram o cenário. As abandonadas (chunk recarregado
		// depois de mais de 3 min sem jogador) somem aqui mesmo e liberam o cenário.
		java.util.List<CursedSpiritEntity> old = level.getEntitiesOfClass(CursedSpiritEntity.class, box,
				e -> e.isAlive() && e.isEncounter());
		boolean held = false;
		for (int i = 0, n = old.size(); i < n; i++) {
			CursedSpiritEntity e = old.get(i);
			if (e.encounterExpired(now)) {
				e.discard();
			} else {
				held = true;
			}
		}
		if (held) {
			return -1;
		}
		int[] pts = CityEncounters.SPAWNS[id];
		int y = cityY + CityEncounters.FLOOR_DY[id];
		for (int i = 0; i < pts.length; i += 2) {
			boolean boss = i == 0 && CityEncounters.BOSS[id];
			QuestWorld.spawnEncounter(level, p, cityX + pts[i] + 0.5, y, cityZ + pts[i + 1] + 0.5, boss,
					boss ? BOSS_NAMES[id] : NAMES[id]);
		}
		p.displayClientMessage(MESSAGES[id], true);
		p.playNotifySound(SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 0.7f, 0.8f);
		return id;
	}
}
