package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → quem vê o jogador (e ele mesmo): toca uma animação de corpo (Fase 6B, Etapa 3). Cinco bytes.
 * O cliente traduz o id (AnimTiming.NAMES) para uma animação em {@code assets/sorcerers/player_animations}.
 */
public record AnimPayload(int entityId, byte anim) implements CustomPacketPayload {
	public static final byte CAST = com.sorcerersandcurses.logic.AnimTiming.CAST;
	public static final byte SEAL = com.sorcerersandcurses.logic.AnimTiming.SEAL;
	public static final byte CHARGE = com.sorcerersandcurses.logic.AnimTiming.CHARGE;
	public static final byte DOMAIN = com.sorcerersandcurses.logic.AnimTiming.DOMAIN;
	/** Demais ids (recuo, esquiva, vitória, combo, selos por família) em {@link com.sorcerersandcurses.logic.AnimTiming}. */
	public static final Type<AnimPayload> TYPE = new Type<>(SorcerersMod.id("anim"));
	public static final StreamCodec<FriendlyByteBuf, AnimPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeByte(p.anim);
			},
			buf -> new AnimPayload(buf.readVarInt(), buf.readByte()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
