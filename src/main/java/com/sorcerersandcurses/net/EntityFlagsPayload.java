package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → clientes por perto: estado visual de um jogador (aura do reforço, braços cruzados,
 * punho preparado). Enviado só quando muda e quando outro jogador começa a enxergá-lo.
 */
public record EntityFlagsPayload(int entityId, byte flags) implements CustomPacketPayload {
	public static final byte REINFORCE = 1;
	public static final byte BLOCK = 1 << 1;
	public static final byte FIST = 1 << 2;
	/** Grau 4: a aura do reforço sai avermelhada (pouco domínio da energia). */
	public static final byte RED_AURA = 1 << 3;
	/** Maldição Desperta: energia amaldiçoada roxa (tem prioridade sobre a vermelha). */
	public static final byte PURPLE_AURA = 1 << 4;
	/** Forma Mutável: o braço virou lâmina (todos veem). */
	public static final byte BLADE = 1 << 5;
	/** Fase 6B Etapa 3: concentrando (pose de meditação + coluna de energia). */
	public static final byte CONCENTRATE = 1 << 6;
	/** Fase 6B Etapa 3: canalizando a Técnica Reversa. Bit do sinal: leia sempre com {@code & 0xFF}. */
	public static final byte RCT = (byte) 0x80;

	public static final Type<EntityFlagsPayload> TYPE = new Type<>(SorcerersMod.id("entity_flags"));
	public static final StreamCodec<FriendlyByteBuf, EntityFlagsPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeByte(p.flags);
			},
			buf -> new EntityFlagsPayload(buf.readVarInt(), buf.readByte()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
