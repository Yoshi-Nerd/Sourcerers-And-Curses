package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: estado de combate que muda com frequência (energia, Ímpeto, estamina e bits de estado).
 * Enviado só quando algo muda mais de 1%, quando o estado muda, ou a cada 20 ticks se mudou pouco.
 */
public record EnergyPayload(int energy, int maxEnergy, int momentum, int state, int stamina, int maxStamina)
		implements CustomPacketPayload {
	public static final Type<EnergyPayload> TYPE = new Type<>(SorcerersMod.id("energy"));
	public static final StreamCodec<FriendlyByteBuf, EnergyPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.energy);
				buf.writeVarInt(p.maxEnergy);
				buf.writeShort(p.momentum);
				buf.writeVarInt(p.state);
				buf.writeVarInt(p.stamina);
				buf.writeVarInt(p.maxStamina);
			},
			buf -> new EnergyPayload(buf.readVarInt(), buf.readVarInt(), buf.readShort(), buf.readVarInt(), buf.readVarInt(),
					buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
