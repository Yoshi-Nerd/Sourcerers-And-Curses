package com.sorcerersandcurses.client.vfx;

import com.sorcerersandcurses.audio.ModSounds;
import com.sorcerersandcurses.logic.AssetCatalog;
import com.sorcerersandcurses.logic.SfxLogic;
import com.sorcerersandcurses.technique.BlueOrbEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Som em laço preso a uma entidade (só cliente): segue a posição, entra em {@link #FADE_TICKS} e para sozinho quando a
 * entidade some. Um objeto por entidade criada (no ENTITY_LOAD), nada por tick. O arquivo tem de fechar o laço sem
 * emenda (tools/sfx_producer gera assim) porque o OpenAL repete o buffer direto.
 */
public final class EntityLoopSound extends AbstractTickableSoundInstance {
	private static final int FADE_TICKS = 5;
	private final Entity entity;
	private final float baseVolume;
	private final float basePitch;
	private int age;

	private EntityLoopSound(Entity entity, int sound, float volumeMul) {
		super(ModSounds.get(sound), SoundSource.PLAYERS, entity.getRandom());
		this.entity = entity;
		int kind = AssetCatalog.SOUND_KIND[sound];
		this.baseVolume = SfxLogic.volume(kind) * volumeMul;
		this.basePitch = SfxLogic.pitch(kind, entity.getRandom().nextFloat(), 0f);
		this.looping = true;
		this.delay = 0;
		this.volume = 0f;
		this.pitch = basePitch;
		this.x = entity.getX();
		this.y = entity.getY(0.5);
		this.z = entity.getZ();
	}

	/** Liga os laços das entidades que têm um (chamado no ENTITY_LOAD do cliente). */
	public static void onEntityLoad(Entity entity) {
		if (entity instanceof BlueOrbEntity) {
			Minecraft.getInstance().getSoundManager().play(new EntityLoopSound(entity, AssetCatalog.SND_LIMITLESS_BLUE_LOOP, 1f));
		}
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}

	@Override
	public void tick() {
		if (entity.isRemoved()) {
			stop();
			return;
		}
		age++;
		float in = Math.min(1f, age / (float) FADE_TICKS);
		// O Azul Máximo é maior: mais alto e uma terça abaixo.
		boolean max = entity instanceof BlueOrbEntity b && b.isMax();
		this.volume = baseVolume * in * (max ? 1.6f : 1f);
		this.pitch = basePitch * (max ? 0.84f : 1f);
		this.x = entity.getX();
		this.y = entity.getY(0.5);
		this.z = entity.getZ();
	}
}
