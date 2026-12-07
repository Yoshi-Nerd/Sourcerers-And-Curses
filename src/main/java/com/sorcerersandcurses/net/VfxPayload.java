package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C VFX ("S2CVFXPacket" do padrão de VFX do projeto): um efeito em camadas (núcleo aditivo, aura com
 * malha 3D e impacto com anel, raios e partículas próprias) montado no cliente a partir do tipo. Um pacote
 * por efeito, nunca por partícula. {@code delay} = ticks até o impacto da animação que o acompanha.
 * {@code family} = família inata para a cor (-1 = cor do tipo).
 */
public record VfxPayload(byte kind, byte family, byte delay, float x, float y, float z, float dx, float dy, float dz,
		float scale) implements CustomPacketPayload {
	public static final byte SEAL = 0;
	public static final byte CAST = 1;
	public static final byte HEAVY_HIT = 2;
	public static final byte KOKUSEN = 3;
	public static final byte DIVERGENT = 4;
	public static final byte DOMAIN = 5;
	public static final byte DODGE = 6;
	public static final byte VICTORY = 7;
	public static final byte COMBO_FINISH = 8;
	/** Golpe de técnica inata no estilo da família (Etapa 4: substitui a partícula vanilla como efeito principal). */
	public static final byte TECH_HIT = 9;
	public static final int KINDS = 10;
	public static final Type<VfxPayload> TYPE = new Type<>(SorcerersMod.id("vfx"));
	public static final StreamCodec<FriendlyByteBuf, VfxPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.kind);
				buf.writeByte(p.family);
				buf.writeByte(p.delay);
				buf.writeFloat(p.x);
				buf.writeFloat(p.y);
				buf.writeFloat(p.z);
				buf.writeFloat(p.dx);
				buf.writeFloat(p.dy);
				buf.writeFloat(p.dz);
				buf.writeFloat(p.scale);
			},
			buf -> new VfxPayload(buf.readByte(), buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(),
					buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
