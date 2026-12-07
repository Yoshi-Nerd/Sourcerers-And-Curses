package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → quem usou a técnica (e o alvo, se for jogador): "a técnica {@code tech} fez efeito na
 * entidade {@code entityId}". Se a entidade é o próprio jogador, é um efeito em si mesmo que dura
 * {@code ticks} (0 = instantâneo). Só ids e números: nada de String na rede.
 */
public record TechHitPayload(int entityId, short tech, short ticks) implements CustomPacketPayload {
	public static final Type<TechHitPayload> TYPE = new Type<>(SorcerersMod.id("tech_hit"));
	public static final StreamCodec<FriendlyByteBuf, TechHitPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeShort(p.tech);
				buf.writeShort(p.ticks);
			},
			buf -> new TechHitPayload(buf.readVarInt(), buf.readShort(), buf.readShort()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
