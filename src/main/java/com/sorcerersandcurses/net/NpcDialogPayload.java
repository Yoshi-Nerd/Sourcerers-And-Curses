package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: abre a tela de diálogo RPG ao interagir com um NPC de história.
 * Sem String: leva apenas o id da entidade (para renderizar o NPC 3D), o papel, o id da missão (-1 = fala ociosa)
 * e a escolha de diálogo com Karma pendente (DialogChoices, -1 = nenhuma).
 */
public record NpcDialogPayload(int entityId, byte role, byte questId, byte choice) implements CustomPacketPayload {
	public static final Type<NpcDialogPayload> TYPE = new Type<>(SorcerersMod.id("npc_dialog"));

	public static final StreamCodec<RegistryFriendlyByteBuf, NpcDialogPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.entityId);
				buf.writeByte(p.role);
				buf.writeByte(p.questId);
				buf.writeByte(p.choice);
			},
			buf -> new NpcDialogPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readByte()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
