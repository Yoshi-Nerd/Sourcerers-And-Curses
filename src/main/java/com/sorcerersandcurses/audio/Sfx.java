package com.sorcerersandcurses.audio;

import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.SfxLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * Gerenciador central de SFX (lado servidor, sem alocação por chamada): variação de pitch por tipo de som,
 * anti-repetição em combos rápidos e alcance pelo volume do tipo. Use sempre os índices AssetCatalog.SND_*.
 * Trocar o áudio = substituir o .ogg; nenhuma linha de Java muda.
 */
public final class Sfx {
	/** Último pitch usado por som (só a thread do servidor escreve). */
	private static final float[] LAST_PITCH = new float[AssetCatalog.SOUNDS.length];

	private Sfx() {}

	/** Toca para todos os jogadores no alcance. Não faz nada no cliente. */
	public static void play(Level level, double x, double y, double z, int sound) {
		play(level, x, y, z, sound, 1.0f);
	}

	public static void play(Level level, double x, double y, double z, int sound, float volumeMul) {
		if (level.isClientSide) {
			return;
		}
		int kind = AssetCatalog.SOUND_KIND[sound];
		float pitch = SfxLogic.pitch(kind, level.getRandom().nextFloat(), LAST_PITCH[sound]);
		LAST_PITCH[sound] = pitch;
		level.playSound(null, x, y, z, ModSounds.get(sound), SoundSource.PLAYERS, SfxLogic.volume(kind) * volumeMul, pitch);
	}

	/** Toca só para um jogador (feedback pessoal: Black Flash sofrido, desbloqueios, etc.). */
	public static void playTo(ServerPlayer player, int sound) {
		int kind = AssetCatalog.SOUND_KIND[sound];
		float pitch = SfxLogic.pitch(kind, player.getRandom().nextFloat(), LAST_PITCH[sound]);
		LAST_PITCH[sound] = pitch;
		player.playNotifySound(ModSounds.get(sound), SoundSource.PLAYERS, SfxLogic.volume(kind), pitch);
	}
}
