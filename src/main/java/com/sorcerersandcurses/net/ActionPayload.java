package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Techniques;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Cliente → servidor: uma ação do jogador (tecla ou botão da Ficha). Três bytes na maioria dos casos.
 * Todas as combinações usadas existem como constantes: apertar uma tecla ou botão não aloca nada.
 */
public record ActionPayload(byte action, byte arg, int amount) implements CustomPacketPayload {
	public static final byte TOGGLE_REINFORCE = 0;
	public static final byte CONCENTRATE_START = 1;
	public static final byte CONCENTRATE_STOP = 2;
	public static final byte ALLOCATE_POINT = 3;
	public static final byte BUY_POINT_TP = 4;
	/** arg = slot (0 a 3: Z, X, C, V). */
	public static final byte USE_SLOT = 5;
	/** arg = 1 quando a esquiva é para frente (abre a janela da investida). */
	public static final byte DODGE = 6;
	public static final byte BLOCK_START = 7;
	public static final byte BLOCK_STOP = 8;
	/** Ataque forte (botão do meio): começa a preparação. */
	public static final byte HEAVY_ATTACK = 9;
	/** Criação do personagem: arg = raça, amount = clã. */
	public static final byte CREATE_ORIGIN = 10;
	/** arg = classe (nível 10). */
	public static final byte CHOOSE_CLASS = 11;
	/** arg = especialização 1 ou 2 (nível 40). */
	public static final byte CHOOSE_SPEC = 12;
	/** Montagem dos slots: arg = slot (0 a 3), amount = técnica (-1 = vazio). */
	public static final byte SET_SLOT = 13;
	/** Árvore de classe: arg = nó (0 a 7). Validado no servidor. */
	public static final byte SPEND_CLASS_NODE = 14;
	/** Quadro de Missões (Fase 4.5): arg = cartão (0 a 2). */
	public static final byte BOARD_ACCEPT = 15;
	public static final byte BOARD_ABANDON = 16;
	public static final byte BOARD_REROLL = 17;
	/** Reinicia as 3 missões diárias gastando diamantes. */
	public static final byte BOARD_RESET_DIAMOND = 18;
	/** Árvore de Habilidades Completa (Fase 10): arg = índice global do nó (0 a 79). */
	public static final byte SPEND_SKILL_NODE = 19;
	/** Redistribui todos os pontos das árvores pagando TP no Survival. */
	public static final byte RESPEC_SKILL_TREE = 20;
	/** Fase 6.5: Técnica Reversa na tecla dedicada H (segurar canaliza; Shift+H dispara Pulso Positivo). */
	public static final byte RCT_START = 21;
	public static final byte RCT_STOP = 22;
	public static final byte RCT_PULSE = 23;
	/** Fase 6.5: alterna um Voto Vinculante (arg = 0..2). */
	public static final byte TOGGLE_VOW = 24;
	/** Fase 6.5 (Bloco B): Expansão de Domínio na tecla dedicada B. */
	public static final byte EXPAND_DOMAIN = 25;
	/** Diálogo avançado com NPC: aceita ou entrega a side-quest daquele NPC (arg = role do NPC). */
	public static final byte NPC_SIDE_QUEST = 26;
	/** Fixa ou desmarca a side-quest rastreada no HUD (arg = id em MentorQuests ou -1 para limpar). */
	public static final byte TRACK_SIDE_QUEST = 27;
	/** Loja do Arsenal (Maki Zenin): arg = itemId em ArsenalShop. */
	public static final byte BUY_ARSENAL = 28;
	/** Inicia um sparring não-letal na Escola Jujutsu com o NPC (arg = role em Quests.NPC_*). */
	public static final byte START_SPARRING = 29;
	/** Reforja a Ferramenta Amaldiçoada na mão principal na Maki Zenin (custa Ienes ¥). */
	public static final byte REFORGE_TOOL = 30;
	/** Serviço do Ijichi (arg 0 = transporte Escola ↔ Cidade, 1 = marcar renascimento aqui). */
	public static final byte IJICHI_SERVICE = 31;
	/** Tratamento da Shoko Ieiri (cura total; recusado a quem é Maligno). */
	public static final byte SHOKO_TREATMENT = 32;
	/** Escolha de diálogo com Karma: arg = escolha (DialogChoices), amount = opção (0 = A, 1 = B). */
	public static final byte DIALOG_CHOICE = 33;
	/** Fase 6A: desbloqueia nó na Árvore da Técnica (arg = nó 1..8). */
	public static final byte UNLOCK_TECH_NODE = 34;
	/** Fase 6A: alterna a barra de slots ativa (0 = alternar, 1 = Barra 1, 2 = Barra 2). */
	public static final byte SWITCH_BAR = 35;
	/** Fase 6A: redistribui pontos da Árvore da Técnica (100 TP no Survival). */
	public static final byte RESPEC_TECH_TREE = 36;
	/** Fase 6B: alvo do lock-on (amount = id da entidade, -1 = solto) para receber as recargas dele. */
	public static final byte LOCK_TARGET = 37;
	/** Fase 6B: desafio do Treino guiado concluído (arg = desafio 0..2, amount = nota 0=S..3=C). */
	public static final byte TRAINING_DONE = 38;
	/** Fase Final: dificuldade escolhida na tela de Origem (arg = Difficulty.*). */
	public static final byte SET_DIFFICULTY = 39;

	/** Quantidades dos botões da Ficha. 0 = máximo possível. */
	public static final int[] BULK_AMOUNTS = {1, 10, 100, 0};

	public static final Type<ActionPayload> TYPE = new Type<>(SorcerersMod.id("action"));
	public static final StreamCodec<FriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.action);
				buf.writeByte(p.arg);
				buf.writeVarInt(p.amount);
			},
			buf -> new ActionPayload(buf.readByte(), buf.readByte(), buf.readVarInt()));

	public static final ActionPayload REINFORCE = new ActionPayload(TOGGLE_REINFORCE, (byte) 0, 0);
	public static final ActionPayload CONC_START = new ActionPayload(CONCENTRATE_START, (byte) 0, 0);
	public static final ActionPayload CONC_STOP = new ActionPayload(CONCENTRATE_STOP, (byte) 0, 0);
	public static final ActionPayload DODGE_ACTION = new ActionPayload(DODGE, (byte) 0, 0);
	public static final ActionPayload DODGE_FORWARD = new ActionPayload(DODGE, (byte) 1, 0);
	public static final ActionPayload BLOCK_ON = new ActionPayload(BLOCK_START, (byte) 0, 0);
	public static final ActionPayload BLOCK_OFF = new ActionPayload(BLOCK_STOP, (byte) 0, 0);
	public static final ActionPayload HEAVY = new ActionPayload(HEAVY_ATTACK, (byte) 0, 0);
	public static final ActionPayload BOARD_ABANDON_ACTION = new ActionPayload(BOARD_ABANDON, (byte) 0, 0);
	public static final ActionPayload BOARD_RESET_DIAMOND_ACTION = new ActionPayload(BOARD_RESET_DIAMOND, (byte) 0, 0);
	public static final ActionPayload RESPEC_SKILL_TREE_ACTION = new ActionPayload(RESPEC_SKILL_TREE, (byte) 0, 0);
	public static final ActionPayload SWITCH_BAR_ACTION = new ActionPayload(SWITCH_BAR, (byte) 0, 0);
	public static final ActionPayload RESPEC_TECH_TREE_ACTION = new ActionPayload(RESPEC_TECH_TREE, (byte) 0, 0);
	public static final ActionPayload RCT_ON = new ActionPayload(RCT_START, (byte) 0, 0);
	public static final ActionPayload RCT_TOGGLE = new ActionPayload(RCT_START, (byte) 1, 0);
	public static final ActionPayload RCT_OFF = new ActionPayload(RCT_STOP, (byte) 0, 0);
	public static final ActionPayload RCT_PULSE_ACTION = new ActionPayload(RCT_PULSE, (byte) 0, 0);
	public static final ActionPayload[] VOW_TOGGLE = {
			new ActionPayload(TOGGLE_VOW, (byte) 0, 0),
			new ActionPayload(TOGGLE_VOW, (byte) 1, 0),
			new ActionPayload(TOGGLE_VOW, (byte) 2, 0),
			new ActionPayload(TOGGLE_VOW, (byte) 3, 0),
			new ActionPayload(TOGGLE_VOW, (byte) 4, 0)
	};
	public static final ActionPayload EXPAND_DOMAIN_ACTION = new ActionPayload(EXPAND_DOMAIN, (byte) 0, 0);
	public static final ActionPayload[] BOARD_ACCEPT_SLOT = new ActionPayload[MissionBoard.OFFERS];
	public static final ActionPayload[] BOARD_REROLL_SLOT = new ActionPayload[MissionBoard.OFFERS];
	public static final ActionPayload[] USE = new ActionPayload[Techniques.SLOT_COUNT];
	/** [atributo][índice em BULK_AMOUNTS] */
	public static final ActionPayload[][] ALLOCATE = new ActionPayload[Attr.COUNT][BULK_AMOUNTS.length];
	public static final ActionPayload[][] BUY = new ActionPayload[Attr.COUNT][BULK_AMOUNTS.length];

	static {
		for (int s = 0; s < USE.length; s++) {
			USE[s] = new ActionPayload(USE_SLOT, (byte) s, 0);
		}
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			BOARD_ACCEPT_SLOT[i] = new ActionPayload(BOARD_ACCEPT, (byte) i, 0);
			BOARD_REROLL_SLOT[i] = new ActionPayload(BOARD_REROLL, (byte) i, 0);
		}
		for (int i = 0; i < Attr.COUNT; i++) {
			for (int m = 0; m < BULK_AMOUNTS.length; m++) {
				ALLOCATE[i][m] = new ActionPayload(ALLOCATE_POINT, (byte) i, BULK_AMOUNTS[m]);
				BUY[i][m] = new ActionPayload(BUY_POINT_TP, (byte) i, BULK_AMOUNTS[m]);
			}
		}
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
