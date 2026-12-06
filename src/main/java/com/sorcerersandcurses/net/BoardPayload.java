package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.SorcererData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: estado completo do Quadro de Missões (3 cartões, ativa, estágio, progresso,
 * âncora, trocas e bônus diário). Sem String; enviado só quando boardDirty está ligado.
 */
public record BoardPayload(boolean ready, byte[] types, byte[] grade, byte[] mods, byte[] arg, byte[] state,
		int active, byte stage, int progress, boolean anchorSet, int anchorX, int anchorY, int anchorZ,
		int rerolls, boolean bonus) implements CustomPacketPayload {
	public static final Type<BoardPayload> TYPE = new Type<>(SorcerersMod.id("board"));
	public static final StreamCodec<FriendlyByteBuf, BoardPayload> CODEC = StreamCodec.of(BoardPayload::write, BoardPayload::read);

	public static BoardPayload of(SorcererData d) {
		return new BoardPayload(d.boardDay >= 0, d.boardType.clone(), d.boardGrade.clone(), d.boardMods.clone(),
				d.boardArg.clone(), d.boardState.clone(), d.boardActive, d.boardStage, d.boardProgress,
				d.boardAnchorSet, d.boardAnchorX, d.boardAnchorY, d.boardAnchorZ, d.boardRerolls, d.boardBonusClaimed);
	}

	private static void write(FriendlyByteBuf buf, BoardPayload p) {
		buf.writeBoolean(p.ready);
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			buf.writeByte(p.types[i]);
			buf.writeByte(p.grade[i]);
			buf.writeByte(p.mods[i]);
			buf.writeByte(p.arg[i]);
			buf.writeByte(p.state[i]);
		}
		buf.writeVarInt(p.active + 1);
		buf.writeByte(p.stage);
		buf.writeVarInt(p.progress);
		buf.writeBoolean(p.anchorSet);
		if (p.anchorSet) {
			buf.writeVarInt(p.anchorX);
			buf.writeVarInt(p.anchorY);
			buf.writeVarInt(p.anchorZ);
		}
		buf.writeVarInt(p.rerolls);
		buf.writeBoolean(p.bonus);
	}

	private static BoardPayload read(FriendlyByteBuf buf) {
		boolean ready = buf.readBoolean();
		byte[] type = new byte[MissionBoard.OFFERS];
		byte[] grade = new byte[MissionBoard.OFFERS];
		byte[] mods = new byte[MissionBoard.OFFERS];
		byte[] arg = new byte[MissionBoard.OFFERS];
		byte[] state = new byte[MissionBoard.OFFERS];
		for (int i = 0; i < MissionBoard.OFFERS; i++) {
			type[i] = buf.readByte();
			grade[i] = buf.readByte();
			mods[i] = buf.readByte();
			arg[i] = buf.readByte();
			state[i] = buf.readByte();
		}
		int active = buf.readVarInt() - 1;
		byte stage = buf.readByte();
		int progress = buf.readVarInt();
		boolean anchorSet = buf.readBoolean();
		int x = 0;
		int y = 0;
		int z = 0;
		if (anchorSet) {
			x = buf.readVarInt();
			y = buf.readVarInt();
			z = buf.readVarInt();
		}
		int rerolls = buf.readVarInt();
		boolean bonus = buf.readBoolean();
		return new BoardPayload(ready, type, grade, mods, arg, state, active, stage, progress, anchorSet, x, y, z, rerolls, bonus);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
