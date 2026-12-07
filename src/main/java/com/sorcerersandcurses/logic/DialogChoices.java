package com.sorcerersandcurses.logic;

/**
 * Escolhas de diálogo que mudam o Karma (sugestão 2 da Fase 5). Lógica pura (sem Minecraft).
 *
 * <p>Cada escolha pertence a um NPC e a um momento: as ligadas a uma missão de história aparecem quando o objetivo
 * atual é falar com aquele NPC (a conversa só avança depois de escolher); as livres aparecem ao conversar, uma vez.
 * A opção A é a do lado da Escola (Karma sobe); a B é a do lado renegado (Karma desce). O resultado fica em
 * {@link SorcererData#dialogChoices} (bit c = feita, bit 16 + c = escolheu B).
 *
 * <p>Os índices são formato salvo: NUNCA reordene, só acrescente no fim (no máximo 16).
 */
public final class DialogChoices {
	public static final int NONE = -1;
	public static final int A = 0;
	public static final int B = 1;

	/** Cap. 1, missão do Centro de Detenção: Megumi pergunta como entrar. */
	public static final int MEGUMI_CIVILIANS = 0;
	/** Cap. 2, antes de Mahito: Nanami pergunta por que você luta. */
	public static final int NANAMI_MAHITO = 1;
	/** Livre (depois do Cap. 1): Kurogane oferece um trabalho sujo. */
	public static final int KUROGANE_OFFER = 2;
	/** Interlúdio, jp_q02: o primeiro encontro com Junpei. */
	public static final int JUNPEI_FIRST = 3;
	/** Interlúdio, jp_q06: o desfecho do arco (Junpei volta para a luz ou segue a vingança). */
	public static final int JUNPEI_FINAL = 4;
	/** Cap. 3, ch3_q01: Todo pergunta qual é o seu estilo/convicção em combate. */
	public static final int TODO_QUESTION = 5;
	/** Cap. 3, ch3_q04: Maki e o peso do clã Zenin antes do duelo contra Mai. */
	public static final int ZENIN_PRIDE = 6;
	public static final int COUNT = 7;

	public static final String[] KEYS = {"megumi_civilians", "nanami_mahito", "kurogane_offer", "junpei_first",
			"junpei_final", "todo_question", "zenin_pride"};
	/** Missão de história em que a escolha aparece (NONE = livre). */
	public static final int[] QUEST = {Quests.CH1_DETENTION, Quests.CH2_Q10, Quests.NONE, Quests.JP_Q02, Quests.JP_Q06,
			Quests.CH3_Q01, Quests.CH3_Q04};
	public static final int[] ROLE = {Quests.NPC_MEGUMI, Quests.NPC_NANAMI, Quests.NPC_KUROGANE, Quests.NPC_JUNPEI,
			Quests.NPC_JUNPEI, Quests.NPC_TODO, Quests.NPC_MAKI};
	/** Variação de Karma: {opção A, opção B}. */
	public static final int[][] KARMA = {{6, -6}, {6, -6}, {8, -10}, {5, -5}, {12, -12}, {5, -5}, {6, -6}};

	static {
		if (COUNT > 16 || KEYS.length != COUNT || QUEST.length != COUNT || ROLE.length != COUNT || KARMA.length != COUNT) {
			throw new IllegalStateException("tabela de escolhas inconsistente");
		}
	}

	private DialogChoices() {}

	public static boolean valid(int c) {
		return c >= 0 && c < COUNT;
	}

	public static boolean made(SorcererData d, int c) {
		return (d.dialogChoices & (1 << c)) != 0;
	}

	/** Escolheu a opção B (renegada). Só faz sentido quando {@link #made}. */
	public static boolean pickedB(SorcererData d, int c) {
		return (d.dialogChoices & (1 << (16 + c))) != 0;
	}

	/** Escolha que este NPC oferece agora, ou {@link #NONE}. Sem alocação (chamado ao conversar). */
	public static int pending(SorcererData d, int role) {
		for (int c = 0; c < COUNT; c++) {
			if (ROLE[c] != role || made(d, c)) {
				continue;
			}
			if (QUEST[c] == Quests.NONE ? freeAvailable(d, c) : questMoment(d, c)) {
				return c;
			}
		}
		return NONE;
	}

	/** Escolha ligada a uma missão: a conversa com o NPC só avança depois dela. */
	public static boolean blocksTalk(int c) {
		return valid(c) && QUEST[c] != Quests.NONE;
	}

	private static boolean questMoment(SorcererData d, int c) {
		if (d.quest != QUEST[c]) {
			return false;
		}
		int o = Quests.objective(d);
		Quests.Quest q = Quests.get(d.quest);
		return o != Quests.NONE && q.type[o] == Quests.TALK && q.arg[o] == ROLE[c];
	}

	private static boolean freeAvailable(SorcererData d, int c) {
		return c == KUROGANE_OFFER && d.hasFlag(StoryFlags.CHAPTER_1_COMPLETED);
	}

	/**
	 * Aplica a escolha se ela está disponível para o NPC agora: muda o Karma e marca como feita. No desfecho do
	 * Arco do Junpei também marca a flag de história do resultado.
	 * @return a variação de Karma aplicada, ou 0 se a escolha não estava disponível
	 */
	public static int choose(SorcererData d, int c, int option) {
		if (!valid(c) || (option != A && option != B) || pending(d, ROLE[c]) != c) {
			return 0;
		}
		int delta = KARMA[c][option];
		d.dialogChoices |= 1 << c;
		if (option == B) {
			d.dialogChoices |= 1 << (16 + c);
		}
		Karma.add(d, delta);
		if (c == JUNPEI_FINAL) {
			d.setFlag(option == A ? StoryFlags.JUNPEI_REDEEMED : StoryFlags.JUNPEI_FALLEN, true);
		}
		d.markSheetDirty();
		return delta;
	}
}
