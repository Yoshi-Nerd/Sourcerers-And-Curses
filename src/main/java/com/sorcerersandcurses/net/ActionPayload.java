package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Attr;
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
	public static final ActionPayload[] USE = new ActionPayload[Techniques.SLOT_COUNT];
	/** [atributo][índice em BULK_AMOUNTS] */
	public static final ActionPayload[][] ALLOCATE = new ActionPayload[Attr.COUNT][BULK_AMOUNTS.length];
	public static final ActionPayload[][] BUY = new ActionPayload[Attr.COUNT][BULK_AMOUNTS.length];

	static {
		for (int s = 0; s < USE.length; s++) {
			USE[s] = new ActionPayload(USE_SLOT, (byte) s, 0);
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
