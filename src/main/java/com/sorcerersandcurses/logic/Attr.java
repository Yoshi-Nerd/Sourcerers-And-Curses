package com.sorcerersandcurses.logic;

/** Índices fixos dos seis atributos. Usados como índice de array, nunca como chave de Map. */
public final class Attr {
	public static final int FOR = 0; // Força
	public static final int RES = 1; // Resistência
	public static final int AGI = 2; // Agilidade
	public static final int RSV = 3; // Reserva
	public static final int CTL = 4; // Controle
	public static final int PER = 5; // Percepção
	public static final int COUNT = 6;

	/** Chaves curtas usadas em comandos, NBT e arquivos de idioma. */
	public static final String[] KEYS = {"for", "res", "agi", "rsv", "ctl", "per"};

	private Attr() {}

	public static boolean valid(int index) {
		return index >= 0 && index < COUNT;
	}
}
