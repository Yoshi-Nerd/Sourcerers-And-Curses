package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/**
 * Teste de carga do critério da Fase 1: roda a lógica de energia de N jogadores virtuais
 * dentro do tick do servidor e mede o custo. Os objetos são criados uma vez, no comando.
 */
public final class EnergyBench {
	private static SorcererData[] virtual = new SorcererData[0];
	private static int ticksLeft;
	private static CommandSourceStack reportTo;
	private static final PerfMonitor MONITOR = new PerfMonitor();

	private EnergyBench() {}

	public static void start(CommandSourceStack source, int players, int seconds) {
		virtual = new SorcererData[players];
		for (int i = 0; i < players; i++) {
			SorcererData d = new SorcererData();
			d.setFlag(StoryFlags.CE_UNLOCKED, true);
			d.attributes[Attr.RSV] = 10 + i % 40;
			d.attributes[Attr.CTL] = i % 60;
			d.reinforcing = (i & 1) == 0;
			d.concentrating = i % 3 == 0;
			EnergyLogic.recomputeDerived(d);
			d.energy = d.maxEnergy / 2;
			virtual[i] = d;
		}
		ticksLeft = seconds * 20;
		reportTo = source;
		MONITOR.reset();
	}

	public static boolean running() {
		return ticksLeft > 0;
	}

	/** Chamado dentro do tick do servidor. Simula o mesmo trabalho de um jogador real. */
	public static void tick(long now) {
		if (ticksLeft <= 0) {
			return;
		}
		long start = System.nanoTime();
		SorcererData[] arr = virtual;
		for (int i = 0; i < arr.length; i++) {
			if ((now + i) % EnergyLogic.UPDATE_INTERVAL != 0) {
				continue;
			}
			SorcererData d = arr[i];
			if ((now + i) % 40 == 0) {
				EnergyLogic.onCombatHit(d, now, true);
				EnergyLogic.trySpend(d, d.maxEnergy / 20, now);
			}
			if (!d.reinforcing && (now + i) % 200 == 0) {
				d.reinforcing = true;
			}
			EnergyLogic.update(d, now);
			int state = EnergyLogic.stateBits(d, now);
			if (EnergyLogic.shouldSync(d, now, state)) {
				EnergyLogic.markSent(d, now, state);
			}
		}
		MONITOR.record(System.nanoTime() - start);
		if (--ticksLeft == 0) {
			report();
		}
	}

	private static void report() {
		CommandSourceStack source = reportTo;
		reportTo = null;
		int n = virtual.length;
		virtual = new SorcererData[0];
		if (source == null) {
			return;
		}
		double avg = MONITOR.averageMicros();
		double max = MONITOR.maxMicros();
		boolean ok = avg < 200.0;
		source.sendSuccess(() -> Component.translatable("command.sorcerers.bench.result", n,
				String.format("%.2f", avg), String.format("%.2f", max),
				Component.translatable(ok ? "command.sorcerers.bench.pass" : "command.sorcerers.bench.fail")), false);
	}
}
