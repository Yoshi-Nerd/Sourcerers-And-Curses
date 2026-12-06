package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: dispara um banner RPG animado no topo da tela para marcos importantes
 * (promoção de Grau, Maestria, Ranque de Fama, Side-Quest concluída, Evento de Cortina, Santuário).
 * Sem Strings: só 1 byte de tipo e 2 VarInts.
 */
public record BannerPayload(byte kind, int arg1, int arg2) implements CustomPacketPayload {
	public static final byte GRADE_UP = 0;
	public static final byte MASTERY_UP = 1;
	public static final byte FAME_UP = 2;
	public static final byte SIDE_QUEST_DONE = 3;
	public static final byte CURTAIN_START = 4;
	public static final byte CURTAIN_CLEAR = 5;
	public static final byte SHRINE_FOUND = 6;

	public static final Type<BannerPayload> TYPE = new Type<>(SorcerersMod.id("banner"));
	public static final StreamCodec<FriendlyByteBuf, BannerPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.kind);
				buf.writeVarInt(p.arg1);
				buf.writeVarInt(p.arg2);
			},
			buf -> new BannerPayload(buf.readByte(), buf.readVarInt(), buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
