package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → quem bateu: número de dano flutuante (posição, valor e estilo). Um pacote por golpe que acerta.
 */
public record DamageNumberPayload(float x, float y, float z, float amount, byte style) implements CustomPacketPayload {
	public static final byte NORMAL = 0;
	/** Crítico de Percepção. */
	public static final byte CRIT = 1;
	/** Impacto Ressonante: maior e dourado. */
	public static final byte IMPACT = 2;
	/** Ataque forte, investida, combo ou punição de aparada: um pouco maior. */
	public static final byte HEAVY = 3;
	/** Golpe exausto (sem estamina). */
	public static final byte WEAK = 4;

	public static final Type<DamageNumberPayload> TYPE = new Type<>(SorcerersMod.id("damage_number"));
	public static final StreamCodec<FriendlyByteBuf, DamageNumberPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeFloat(p.x);
				buf.writeFloat(p.y);
				buf.writeFloat(p.z);
				buf.writeFloat(p.amount);
				buf.writeByte(p.style);
			},
			buf -> new DamageNumberPayload(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
