package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: técnicas conhecidas, slots, maestria e recargas.
 * Enviado só quando algo disso muda (uso de técnica, XP de maestria, login).
 * Recargas vão como ticks restantes, porque o relógio do cliente é outro.
 */
public record TechniquePayload(int known, short[] slots, byte activeBar, int techniqueTreeMask,
		int[] masteryXp, int[] cooldownLeft) implements CustomPacketPayload {
	public static final Type<TechniquePayload> TYPE = new Type<>(SorcerersMod.id("techniques"));
	public static final StreamCodec<FriendlyByteBuf, TechniquePayload> CODEC = StreamCodec.of(TechniquePayload::write,
			TechniquePayload::read);

	public static TechniquePayload of(SorcererData d, long now) {
		int[] left = new int[Techniques.COUNT];
		for (int i = 0; i < Techniques.COUNT; i++) {
			left[i] = (int) Math.max(0, d.cooldownUntil[i] - now);
		}
		return new TechniquePayload(d.knownTechniques, d.slots.clone(), d.activeBar, d.techniqueTreeMask,
				d.masteryXp.clone(), left);
	}

	private static void write(FriendlyByteBuf buf, TechniquePayload p) {
		buf.writeVarInt(p.known);
		for (int i = 0; i < Techniques.TOTAL_SLOTS; i++) {
			buf.writeShort(p.slots[i]);
		}
		buf.writeByte(p.activeBar);
		buf.writeVarInt(p.techniqueTreeMask);
		for (int i = 0; i < Techniques.COUNT; i++) {
			buf.writeVarInt(p.masteryXp[i]);
			buf.writeVarInt(p.cooldownLeft[i]);
		}
	}

	private static TechniquePayload read(FriendlyByteBuf buf) {
		int known = buf.readVarInt();
		short[] slots = new short[Techniques.TOTAL_SLOTS];
		for (int i = 0; i < slots.length; i++) {
			slots[i] = buf.readShort();
		}
		byte activeBar = buf.readByte();
		int techTreeMask = buf.readVarInt();
		int[] mastery = new int[Techniques.COUNT];
		int[] left = new int[Techniques.COUNT];
		for (int i = 0; i < Techniques.COUNT; i++) {
			mastery[i] = buf.readVarInt();
			left[i] = buf.readVarInt();
		}
		return new TechniquePayload(known, slots, activeBar, techTreeMask, mastery, left);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
