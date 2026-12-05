package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.SorcererData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: a Ficha do Feiticeiro (dados que mudam raramente).
 * Enviada no login, no respawn e quando algo da ficha muda.
 */
public record SheetPayload(
		int protocol,
		int level,
		int xp,
		int unspentPoints,
		int trainingPoints,
		int purchasedPoints,
		int[] attributes,
		byte race,
		byte clan,
		byte sorcererClass,
		byte specialization,
		byte grade,
		byte innate,
		long storyFlags,
		int classLevel,
		byte[] treeRanks) implements CustomPacketPayload {

	public static final Type<SheetPayload> TYPE = new Type<>(SorcerersMod.id("sheet"));
	public static final StreamCodec<FriendlyByteBuf, SheetPayload> CODEC = StreamCodec.of(SheetPayload::write, SheetPayload::read);

	public static SheetPayload of(SorcererData d) {
		return new SheetPayload(ModNetworking.PROTOCOL_VERSION, d.level, d.xp, d.unspentPoints, d.trainingPoints,
				d.purchasedPoints, d.attributes.clone(), d.race, d.clan, d.sorcererClass, d.specialization, d.grade,
				d.innate, d.storyFlags, d.classLevel, d.treeRanks.clone());
	}

	private static void write(FriendlyByteBuf buf, SheetPayload p) {
		buf.writeVarInt(p.protocol);
		buf.writeVarInt(p.level);
		buf.writeVarInt(p.xp);
		buf.writeVarInt(p.unspentPoints);
		buf.writeVarInt(p.trainingPoints);
		buf.writeVarInt(p.purchasedPoints);
		for (int i = 0; i < Attr.COUNT; i++) {
			buf.writeVarInt(p.attributes[i]);
		}
		buf.writeByte(p.race);
		buf.writeByte(p.clan);
		buf.writeByte(p.sorcererClass);
		buf.writeByte(p.specialization);
		buf.writeByte(p.grade);
		buf.writeByte(p.innate);
		buf.writeLong(p.storyFlags);
		buf.writeVarInt(p.classLevel);
		for (int i = 0; i < ClassTree.NODES; i++) {
			buf.writeByte(p.treeRanks[i]);
		}
	}

	private static SheetPayload read(FriendlyByteBuf buf) {
		int protocol = buf.readVarInt();
		int level = buf.readVarInt();
		int xp = buf.readVarInt();
		int unspent = buf.readVarInt();
		int tp = buf.readVarInt();
		int purchased = buf.readVarInt();
		int[] attrs = new int[Attr.COUNT];
		for (int i = 0; i < Attr.COUNT; i++) {
			attrs[i] = buf.readVarInt();
		}
		byte race = buf.readByte();
		byte clan = buf.readByte();
		byte cls = buf.readByte();
		byte spec = buf.readByte();
		byte grade = buf.readByte();
		byte innate = buf.readByte();
		long flags = buf.readLong();
		int classLevel = buf.readVarInt();
		byte[] tree = new byte[ClassTree.NODES];
		for (int i = 0; i < ClassTree.NODES; i++) {
			tree[i] = buf.readByte();
		}
		return new SheetPayload(protocol, level, xp, unspent, tp, purchased, attrs, race, clan, cls, spec, grade, innate,
				flags, classLevel, tree);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
