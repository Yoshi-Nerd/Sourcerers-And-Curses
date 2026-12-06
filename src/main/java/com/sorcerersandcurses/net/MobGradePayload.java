package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: grau de uma criatura hostil (Grade.GRADE_4 .. SPECIAL, ou -1 para limpar).
 * Enviado quando o jogador começa a enxergar a entidade ou quando o grau é atribuído. Sem String.
 */
public record MobGradePayload(int entityId, byte grade) implements CustomPacketPayload {
	public static final Type<MobGradePayload> TYPE = new Type<>(SorcerersMod.id("mob_grade"));
	public static final StreamCodec<FriendlyByteBuf, MobGradePayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeByte(p.grade);
			},
			buf -> new MobGradePayload(buf.readVarInt(), buf.readByte()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
