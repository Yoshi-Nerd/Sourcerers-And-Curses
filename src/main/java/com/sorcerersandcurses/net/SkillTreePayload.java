package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: estado da Árvore de Habilidades Completa (Fase 10) — pontos bônus + 44 bytes de ranques.
 * Enviado só quando {@code skillDirty} (compra de nó, reset, login). Sem String.
 */
public record SkillTreePayload(int bonusSkillPoints, byte[] ranks) implements CustomPacketPayload {
	public static final Type<SkillTreePayload> TYPE = new Type<>(SorcerersMod.id("skill_tree"));
	public static final StreamCodec<FriendlyByteBuf, SkillTreePayload> CODEC = StreamCodec.of(
			SkillTreePayload::write, SkillTreePayload::read);

	public static SkillTreePayload of(SorcererData d) {
		return new SkillTreePayload(d.bonusSkillPoints, d.skillRanks.clone());
	}

	private static void write(FriendlyByteBuf buf, SkillTreePayload p) {
		buf.writeVarInt(p.bonusSkillPoints);
		for (int i = 0; i < SkillTree.TOTAL_NODES; i++) {
			buf.writeByte(p.ranks[i]);
		}
	}

	private static SkillTreePayload read(FriendlyByteBuf buf) {
		int bonus = buf.readVarInt();
		byte[] ranks = new byte[SkillTree.TOTAL_NODES];
		for (int i = 0; i < SkillTree.TOTAL_NODES; i++) {
			ranks[i] = buf.readByte();
		}
		return new SkillTreePayload(bonus, ranks);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
