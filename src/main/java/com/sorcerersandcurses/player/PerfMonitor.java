package com.sorcerersandcurses.player;

/**
 * Mede o custo por tick do módulo de energia e atributos, sem alocar:
 * anel de 200 amostras em nanossegundos.
 */
public final class PerfMonitor {
	private final long[] samples = new long[200];
	private int index;
	private int count;
	private long sum;
	private long max;

	public void record(long nanos) {
		sum -= samples[index];
		samples[index] = nanos;
		sum += nanos;
		index = (index + 1) % samples.length;
		if (count < samples.length) {
			count++;
		}
		if (nanos > max) {
			max = nanos;
		}
	}

	public double averageMicros() {
		return count == 0 ? 0 : sum / (double) count / 1000.0;
	}

	public double maxMicros() {
		return max / 1000.0;
	}

	public int samples() {
		return count;
	}

	public void reset() {
		for (int i = 0; i < samples.length; i++) {
			samples[i] = 0;
		}
		index = 0;
		count = 0;
		sum = 0;
		max = 0;
	}
}
