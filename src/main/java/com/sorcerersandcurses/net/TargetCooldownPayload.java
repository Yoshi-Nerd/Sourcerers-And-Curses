package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → jogador com lock-on: recargas das técnicas do alvo travado (Fase 6B). Enviado só quando o
 * alvo muda ou uma recarga reinicia; o cliente conta o tempo sozinho. {@code icon}: id da técnica
 * (jogador) ou {@link #BOSS_SPECIAL} / {@link #BOSS_DOMAIN}; {@code count} = 0 limpa.
 */
public record TargetCooldownPayload(int entityId, byte count, short[] icon, int[] left, int[] total)
		implements CustomPacketPayload {
	public static final int MAX = 4;
	public static final short BOSS_SPECIAL = -2;
	public static final short BOSS_DOMAIN = -3;
	public static final Type<TargetCooldownPayload> TYPE = new Type<>(SorcerersMod.id("target_cooldown"));
	public static final StreamCodec<FriendlyByteBuf, TargetCooldownPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeByte(p.count);
				for (int i = 0; i < p.count; i++) {
					buf.writeShort(p.icon[i]);
					buf.writeVarInt(p.left[i]);
					buf.writeVarInt(p.total[i]);
				}
			},
			buf -> {
				int id = buf.readVarInt();
				byte n = (byte) Math.min(MAX, Math.max(0, buf.readByte()));
				short[] icon = new short[MAX];
				int[] left = new int[MAX];
				int[] total = new int[MAX];
				for (int i = 0; i < n; i++) {
					icon[i] = buf.readShort();
					left[i] = buf.readVarInt();
					total[i] = buf.readVarInt();
				}
				return new TargetCooldownPayload(id, n, icon, left, total);
			});

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
