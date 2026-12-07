package com.sorcerersandcurses.net;

import com.sorcerersandcurses.SorcerersMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: "efeito aconteceu aqui". O cliente monta partículas e sons a partir do id;
 * nunca um pacote por partícula.
 */
public record FxPayload(byte kind, float x, float y, float z) implements CustomPacketPayload {
	public static final byte PULSE_CAST = 0;
	public static final byte PULSE_HIT = 1;
	public static final byte IMPACT = 2;
	public static final byte DIVERGENT = 3;
	public static final byte DODGE = 4;
	public static final byte FIST_PRIME = 5;
	public static final byte BLOCK_HIT = 6;
	public static final byte DASH_STRIKE = 7;
	public static final byte FOCUS_LOST = 8;
	public static final byte PARRY = 9;
	public static final byte GUARD_BREAK = 10;
	public static final byte HEAVY_HIT = 11;
	public static final byte PARRY_PUNISH = 12;
	public static final byte COMBO_FINISH = 13;
	/** Só para quem bateu: tremor de câmera (x = intensidade). */
	public static final byte SHAKE = 14;

	// Técnicas inatas, classes e ferramentas (Fase 3). O cliente trata a partir de INNATE_FIRST.
	public static final byte INNATE_FIRST = 20;
	public static final byte THREAD = 20;
	public static final byte TRAP_SET = 21;
	public static final byte TRAP_SNAP = 22;
	public static final byte FLAME_BURST = 23;
	public static final byte FLAME_ZONE = 24;
	public static final byte CANDLE = 25;
	public static final byte IRON_SEED = 26;
	public static final byte IRON_BURST = 27;
	public static final byte BELL = 28;
	public static final byte BELL_BIG = 29;
	public static final byte MIRROR = 30;
	public static final byte MIRROR_SHATTER = 31;
	public static final byte ASH = 32;
	public static final byte ASH_ZONE = 33;
	public static final byte DIRGE = 34;
	public static final byte CURSED_TOOL = 35;
	public static final byte TAME = 36;
	public static final byte HEAL_AURA = 37;
	public static final byte SILENCE = 38;
	public static final byte ORIGIN = 39;
	// Feedback v3: famílias novas, passivos e origens de maldição
	public static final byte WIND = 40;
	public static final byte WIND_UP = 41;
	public static final byte SPARK = 42;
	public static final byte FLASH = 43;
	public static final byte FROST = 44;
	public static final byte FROST_ZONE = 45;
	public static final byte ICE_SHATTER = 46;
	public static final byte STONE = 47;
	public static final byte QUAKE = 48;
	public static final byte BOULDER_WARN = 49;
	public static final byte ROOTS = 50;
	public static final byte THORN_ZONE = 51;
	public static final byte FLESH = 52;
	public static final byte SOUL_BURST = 53;
	public static final byte SWAP = 54;
	public static final byte ESCAPE = 55;
	public static final byte VORTEX = 56;
	public static final byte HUMANITY = 57;
	public static final byte STATIC = 58;
	// Feedback v4: doenças e exorcismo
	public static final byte TOXIN = 59;
	public static final byte MIASMA = 60;
	public static final byte FEVER = 61;
	public static final byte DELIRIUM = 62;
	/** Mob hostil eliminado: fumaça escura subindo e brilho roxo se desfazendo. */
	public static final byte EXORCISE = 63;
	// Fase 10: efeitos dedicados das habilidades ativas das Árvores
	public static final byte AURA_SLAM = 64;
	public static final byte SIPHON_MARK = 65;
	public static final byte COUNTER_STANCE = 66;
	public static final byte SENSE_WAVE = 67;
	// Fase 6.5 (Bloco A): Barreira Simples, Técnica Reversa e Votos Vinculantes
	public static final byte SIMPLE_DOMAIN = 68;
	public static final byte RCT_HEAL = 69;
	public static final byte RCT_PULSE = 70;
	public static final byte VOW_BREAK = 71;
	// Fase 6.5 (Bloco B): Expansão de Domínio e Choque
	public static final byte DOMAIN_OPEN = 72;
	public static final byte DOMAIN_CLASH = 73;
	public static final byte DOMAIN_SHATTER = 74;
	public static final byte DOMAIN_WALL = 75;
	/** Fase 6A Etapa 3: círculos de aviso que se fecham (Erupção, Meteoro, Raízes). */
	public static final byte WARN_FIRE = 76;
	public static final byte WARN_METEOR = 77;
	public static final byte WARN_ROOTS = 78;
	/** Reservado (aviso do Roxo antigo; hoje o Roxo é entidade). Não reaproveitar o id. */
	public static final byte WARN_PURPLE = 79;
	public static final byte WARN_FUGA = 80;

	public static final Type<FxPayload> TYPE = new Type<>(SorcerersMod.id("fx"));
	public static final StreamCodec<FriendlyByteBuf, FxPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeByte(p.kind);
				buf.writeFloat(p.x);
				buf.writeFloat(p.y);
				buf.writeFloat(p.z);
			},
			buf -> new FxPayload(buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
