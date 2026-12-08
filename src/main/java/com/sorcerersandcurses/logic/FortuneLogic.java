package com.sorcerersandcurses.logic;

/**
 * Talismã da Fortuna (Fase Final, item 14): XP ×{@link Progression#XP_BOOST_MULT} enquanto houver tempo.
 * O acumulável é o TEMPO: cada uso soma {@link #BOOST_TICKS}; ele só desce com o jogador no mundo (passo de
 * 5 ticks), nunca offline. Independente da dificuldade (multiplicação separada). Lógica PURA.
 */
public final class FortuneLogic {
	/** +10 min por uso. */
	public static final int BOOST_TICKS = 12_000;

	private FortuneLogic() {}

	/** Soma o tempo de um uso (satura em Integer.MAX_VALUE). */
	public static void use(SorcererData d) {
		d.xpBoostTicks = (int) Math.min(Integer.MAX_VALUE, (long) Math.max(0, d.xpBoostTicks) + BOOST_TICKS);
		d.markSheetDirty();
	}

	/**
	 * Desconta {@code dt} ticks do bônus (só chamado com o jogador no mundo).
	 * @return true se o bônus acabou agora
	 */
	public static boolean tick(SorcererData d, int dt) {
		if (d.xpBoostTicks <= 0) {
			return false;
		}
		d.xpBoostTicks = Math.max(0, d.xpBoostTicks - dt);
		if (d.xpBoostTicks == 0) {
			d.markSheetDirty();
			return true;
		}
		return false;
	}

	/** Chance (%) de o Talismã sair no loot do Quadro: grau 2 → 2%, grau 1 → 3%, Semi-Especial e acima → 4%. */
	public static int boardChancePercent(int missionGrade) {
		int g = Grade.clamp(missionGrade);
		if (g < Grade.GRADE_2) {
			return 0;
		}
		return Math.min(4, 2 + (g - Grade.GRADE_2));
	}
}
