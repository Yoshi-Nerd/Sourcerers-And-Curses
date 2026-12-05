package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → quem bateu: estado do combo depois de um golpe que acertou (sequência em bits, tamanho,
 * combo fechado ou -1, acertos seguidos).
 */
public record ComboPayload(byte seq, byte length, byte fired, short hits) implements CustomPacketPayload {
	public static final Type<ComboPayload> TYPE = new Type<>(SorcerersMod.id("combo"));
	public static final StreamCodec<FriendlyByteBuf, ComboPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.seq);
				buf.writeByte(p.length);
				buf.writeByte(p.fired);
				buf.writeShort(p.hits);
			},
			buf -> new ComboPayload(buf.readByte(), buf.readByte(), buf.readByte(), buf.readShort()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
