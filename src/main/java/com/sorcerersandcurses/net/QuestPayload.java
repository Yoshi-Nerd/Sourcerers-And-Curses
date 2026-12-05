package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: missão ativa, progresso de cada objetivo, missões concluídas e a área marcada.
 * Só índices e números (os textos vêm do registro estático Quests + lang). Enviado só quando muda.
 */
public record QuestPayload(int quest, int[] progress, long done, boolean anchorSet, int anchorX, int anchorY, int anchorZ)
		implements CustomPacketPayload {
	public static final Type<QuestPayload> TYPE = new Type<>(SorcerersMod.id("quest"));
	public static final StreamCodec<FriendlyByteBuf, QuestPayload> CODEC = StreamCodec.of(QuestPayload::write, QuestPayload::read);

	public static QuestPayload of(SorcererData d) {
		return new QuestPayload(d.quest, d.questProgress.clone(), d.questsDone, d.questAnchorSet, d.questAnchorX, d.questAnchorY,
				d.questAnchorZ);
	}

	private static void write(FriendlyByteBuf buf, QuestPayload p) {
		buf.writeVarInt(p.quest + 1);
		for (int i = 0; i < Quests.MAX_OBJECTIVES; i++) {
			buf.writeVarInt(p.progress[i]);
		}
		buf.writeLong(p.done);
		buf.writeBoolean(p.anchorSet);
		if (p.anchorSet) {
			buf.writeVarInt(p.anchorX);
			buf.writeVarInt(p.anchorY);
			buf.writeVarInt(p.anchorZ);
		}
	}

	private static QuestPayload read(FriendlyByteBuf buf) {
		int quest = buf.readVarInt() - 1;
		int[] progress = new int[Quests.MAX_OBJECTIVES];
		for (int i = 0; i < progress.length; i++) {
			progress[i] = buf.readVarInt();
		}
		long done = buf.readLong();
		boolean anchorSet = buf.readBoolean();
		int x = 0;
		int y = 0;
		int z = 0;
		if (anchorSet) {
			x = buf.readVarInt();
			y = buf.readVarInt();
			z = buf.readVarInt();
		}
		return new QuestPayload(quest, progress, done, anchorSet, x, y, z);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
