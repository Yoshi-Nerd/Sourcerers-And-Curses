package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → o jogador e quem o vê: tom e força da aura (Fase 6B, Etapa 3). Só quando muda: família inata
 * (-1 = nenhuma), clã e faixa de EA (0..4, em quartos). Seis bytes.
 */
public record AuraPayload(int entityId, byte family, byte clan, byte tier) implements CustomPacketPayload {
	public static final int TIERS = 4;
	public static final Type<AuraPayload> TYPE = new Type<>(SorcerersMod.id("aura"));
	public static final StreamCodec<FriendlyByteBuf, AuraPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeByte(p.family);
				buf.writeByte(p.clan);
				buf.writeByte(p.tier);
			},
			buf -> new AuraPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readByte()));

	/** Faixa de EA: 0 vazia, 4 cheia (arredonda para cima, então qualquer EA conta como 1). */
	public static byte tier(int energy, int maxEnergy) {
		if (energy <= 0 || maxEnergy <= 0) {
			return 0;
		}
		return (byte) Math.min(TIERS, (energy * TIERS + maxEnergy - 1) / maxEnergy);
	}

	/** Chave compacta para comparar com o último envio sem alocar. */
	public static int key(int family, int clan, int tier) {
		return ((family + 1) & 0xFF) | ((clan & 0xFF) << 8) | ((tier & 0xFF) << 16);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
