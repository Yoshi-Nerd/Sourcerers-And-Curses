package com.sorcerersandcurses.logic;

/** Graus de feiticeiro, guardados como byte (0 = Grau 4 ... 5 = Especial). */
public final class Grade {
	public static final byte GRADE_4 = 0;
	public static final byte GRADE_3 = 1;
	public static final byte GRADE_2 = 2;
	public static final byte GRADE_1 = 3;
	public static final byte SEMI_SPECIAL = 4;
	public static final byte SPECIAL = 5;
	public static final int COUNT = 6;

	public static final String[] KEYS = {"grade_4", "grade_3", "grade_2", "grade_1", "semi_special", "special"};
	/** Nível mínimo para cada grau, na ordem acima. */
	private static final int[] MIN_LEVEL = {1, 15, 30, 50, 70, 90};

	private Grade() {}

	public static int minLevel(int grade) {
		return MIN_LEVEL[clamp(grade)];
	}

	public static int clamp(int grade) {
		return grade < 0 ? 0 : Math.min(grade, COUNT - 1);
	}
}
