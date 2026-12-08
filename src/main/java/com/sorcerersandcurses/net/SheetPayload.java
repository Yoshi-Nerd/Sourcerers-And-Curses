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
		int yen,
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
		byte[] treeRanks,
		int karma,
		int fame,
		byte activeVows,
		byte[] mentorStage,
		int[] mentorProgress,
		byte trackedSide,
		boolean instBuilt,
		int instX,
		int instY,
		int instZ,
		boolean cityLocated,
		int cityX,
		int cityY,
		int cityZ,
		byte difficulty,
		boolean canChooseDifficulty,
		int xpBoostTicks,
		int campaignSeconds) implements CustomPacketPayload {

	public static final Type<SheetPayload> TYPE = new Type<>(SorcerersMod.id("sheet"));
	public static final StreamCodec<FriendlyByteBuf, SheetPayload> CODEC = StreamCodec.of(SheetPayload::write, SheetPayload::read);

	public static SheetPayload of(SorcererData d) {
		return of(d, null);
	}

	public static SheetPayload of(SorcererData d, com.sorcerersandcurses.world.WorldSitesData sites) {
		boolean ib = sites != null && sites.instituteBuilt;
		int ix = ib ? sites.instituteX : 0;
		int iy = ib ? sites.instituteY : 0;
		int iz = ib ? sites.instituteZ : 0;
		boolean cl = sites != null && sites.cityLocated;
		int cx = cl ? sites.cityX : 0;
		int cy = cl ? sites.cityY : 0;
		int cz = cl ? sites.cityZ : 0;
		return new SheetPayload(ModNetworking.PROTOCOL_VERSION, d.level, d.xp, d.unspentPoints, d.trainingPoints,
				d.yen, d.purchasedPoints, d.attributes.clone(), d.race, d.clan, d.sorcererClass, d.specialization, d.grade,
				d.innate, d.storyFlags, d.classLevel, d.treeRanks.clone(), d.karma, d.fame, d.activeVows,
				d.mentorStage.clone(), d.mentorProgress.clone(), d.trackedSideQuest,
				ib, ix, iy, iz, cl, cx, cy, cz, d.worldDifficulty, d.canChooseDifficulty, d.xpBoostTicks,
				(int) Math.min(Integer.MAX_VALUE, d.campaignTicks / 20L));
	}

	private static void write(FriendlyByteBuf buf, SheetPayload p) {
		buf.writeVarInt(p.protocol);
		buf.writeVarInt(p.level);
		buf.writeVarInt(p.xp);
		buf.writeVarInt(p.unspentPoints);
		buf.writeVarInt(p.trainingPoints);
		buf.writeVarInt(p.yen);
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
		buf.writeVarInt(p.karma);
		buf.writeVarInt(p.fame);
		buf.writeByte(p.activeVows);
		for (int i = 0; i < com.sorcerersandcurses.logic.MentorQuests.COUNT; i++) {
			buf.writeByte(p.mentorStage[i]);
			buf.writeVarInt(p.mentorProgress[i]);
		}
		buf.writeByte(p.trackedSide);
		buf.writeBoolean(p.instBuilt);
		if (p.instBuilt) {
			buf.writeVarInt(p.instX);
			buf.writeVarInt(p.instY);
			buf.writeVarInt(p.instZ);
		}
		buf.writeBoolean(p.cityLocated);
		if (p.cityLocated) {
			buf.writeVarInt(p.cityX);
			buf.writeVarInt(p.cityY);
			buf.writeVarInt(p.cityZ);
		}
		buf.writeByte(p.difficulty);
		buf.writeBoolean(p.canChooseDifficulty);
		buf.writeVarInt(p.xpBoostTicks);
		buf.writeVarInt(p.campaignSeconds);
	}

	private static SheetPayload read(FriendlyByteBuf buf) {
		int protocol = buf.readVarInt();
		int level = buf.readVarInt();
		int xp = buf.readVarInt();
		int unspent = buf.readVarInt();
		int tp = buf.readVarInt();
		int yen = buf.readVarInt();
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
		int karma = buf.readVarInt();
		int fame = buf.readVarInt();
		byte activeVows = buf.readByte();
		byte[] mStage = new byte[com.sorcerersandcurses.logic.MentorQuests.COUNT];
		int[] mProg = new int[com.sorcerersandcurses.logic.MentorQuests.COUNT];
		for (int i = 0; i < mStage.length; i++) {
			mStage[i] = buf.readByte();
			mProg[i] = buf.readVarInt();
		}
		byte trackedSide = buf.readByte();
		boolean instBuilt = buf.readBoolean();
		int instX = instBuilt ? buf.readVarInt() : 0;
		int instY = instBuilt ? buf.readVarInt() : 0;
		int instZ = instBuilt ? buf.readVarInt() : 0;
		boolean cityLocated = buf.readBoolean();
		int cityX = cityLocated ? buf.readVarInt() : 0;
		int cityY = cityLocated ? buf.readVarInt() : 0;
		int cityZ = cityLocated ? buf.readVarInt() : 0;
		byte difficulty = buf.readByte();
		boolean canChoose = buf.readBoolean();
		int boost = buf.readVarInt();
		int campaignSec = buf.readVarInt();
		return new SheetPayload(protocol, level, xp, unspent, tp, yen, purchased, attrs, race, clan, cls, spec, grade, innate,
				flags, classLevel, tree, karma, fame, activeVows, mStage, mProg, trackedSide,
				instBuilt, instX, instY, instZ, cityLocated, cityX, cityY, cityZ, difficulty, canChoose, boost, campaignSec);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
