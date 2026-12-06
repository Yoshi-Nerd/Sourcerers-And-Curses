package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: snapshot compacto dos Domínios ativos próximos (renderização 100% no cliente, zero blocos)
 * e do anel 3D da Barreira Simples do jogador local. Zero Strings.
 */
public record DomainPayload(
		int count,
		int[] ownerId,
		byte[] innate,
		float[] x,
		float[] y,
		float[] z,
		float[] radius,
		int[] ticksLeft,
		byte[] clash,
		boolean simpleActive,
		float simpleX,
		float simpleY,
		float simpleZ,
		float simpleRadius) implements CustomPacketPayload {

	public static final int MAX_SYNCED = 8;
	public static final Type<DomainPayload> TYPE = new Type<>(SorcerersMod.id("domains"));
	public static final StreamCodec<FriendlyByteBuf, DomainPayload> CODEC = StreamCodec.of(DomainPayload::write, DomainPayload::read);

	private static void write(FriendlyByteBuf buf, DomainPayload p) {
		int n = Math.min(MAX_SYNCED, Math.max(0, p.count));
		buf.writeByte(n);
		for (int i = 0; i < n; i++) {
			buf.writeVarInt(p.ownerId[i]);
			buf.writeByte(p.innate[i]);
			buf.writeFloat(p.x[i]);
			buf.writeFloat(p.y[i]);
			buf.writeFloat(p.z[i]);
			buf.writeFloat(p.radius[i]);
			buf.writeVarInt(p.ticksLeft[i]);
			buf.writeByte(p.clash[i]);
		}
		buf.writeBoolean(p.simpleActive);
		if (p.simpleActive) {
			buf.writeFloat(p.simpleX);
			buf.writeFloat(p.simpleY);
			buf.writeFloat(p.simpleZ);
			buf.writeFloat(p.simpleRadius);
		}
	}

	private static DomainPayload read(FriendlyByteBuf buf) {
		int n = Math.min(MAX_SYNCED, Math.max(0, buf.readByte()));
		int[] owner = new int[n];
		byte[] innate = new byte[n];
		float[] x = new float[n];
		float[] y = new float[n];
		float[] z = new float[n];
		float[] r = new float[n];
		int[] left = new int[n];
		byte[] clash = new byte[n];
		for (int i = 0; i < n; i++) {
			owner[i] = buf.readVarInt();
			innate[i] = buf.readByte();
			x[i] = buf.readFloat();
			y[i] = buf.readFloat();
			z[i] = buf.readFloat();
			r[i] = buf.readFloat();
			left[i] = buf.readVarInt();
			clash[i] = buf.readByte();
		}
		boolean simpleOn = buf.readBoolean();
		float sx = 0f, sy = 0f, sz = 0f, sr = 0f;
		if (simpleOn) {
			sx = buf.readFloat();
			sy = buf.readFloat();
			sz = buf.readFloat();
			sr = buf.readFloat();
		}
		return new DomainPayload(n, owner, innate, x, y, z, r, left, clash, simpleOn, sx, sy, sz, sr);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
