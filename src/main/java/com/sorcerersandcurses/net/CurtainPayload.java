package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor → cliente: estado do Evento de Véu/Cortina (Curtain) na Cidade Amaldiçoada. Sem Strings. */
public record CurtainPayload(boolean active, float x, float y, float z, float radius) implements CustomPacketPayload {
	public static final Type<CurtainPayload> TYPE = new Type<>(SorcerersMod.id("curtain"));
	public static final StreamCodec<FriendlyByteBuf, CurtainPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeBoolean(p.active);
				if (p.active) {
					buf.writeFloat(p.x);
					buf.writeFloat(p.y);
					buf.writeFloat(p.z);
					buf.writeFloat(p.radius);
				}
			},
			buf -> {
				boolean active = buf.readBoolean();
				if (!active) {
					return new CurtainPayload(false, 0f, 0f, 0f, 0f);
				}
				return new CurtainPayload(true, buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
			});

	public static final CurtainPayload CLEAR = new CurtainPayload(false, 0f, 0f, 0f, 0f);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
