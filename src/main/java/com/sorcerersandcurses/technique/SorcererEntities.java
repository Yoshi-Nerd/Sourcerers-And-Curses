package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.SorcerersMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entidades do mod. */
public final class SorcererEntities {
	/** Pulso: projétil leve, sem gravidade, vida de 8 ticks e não salvo no mundo. */
	public static final EntityType<PulseEntity> PULSE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("pulse"),
			EntityType.Builder.<PulseEntity>of(PulseEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.noSave()
					.clientTrackingRange(4)
					.updateInterval(10)
					.build("pulse"));

	/** Clone do Espelho Partido: boneco parado com a pele do dono, não salvo no mundo. */
	public static final EntityType<DecoyEntity> DECOY = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("decoy"),
			EntityType.Builder.<DecoyEntity>of(DecoyEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.8f)
					.noSave()
					.clientTrackingRange(8)
					.build("decoy"));

	/** Pedra de Troca: projétil arremessado, não salvo no mundo. */
	public static final EntityType<SwapStoneEntity> SWAP_STONE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("swap_stone"),
			EntityType.Builder.<SwapStoneEntity>of(SwapStoneEntity::new, MobCategory.MISC)
					.sized(0.25f, 0.25f)
					.noSave()
					.clientTrackingRange(4)
					.updateInterval(10)
					.build("swap_stone"));

	/** Boneco de Treino: alvo parado que nunca morre (salvo no mundo). */
	public static final EntityType<TrainingDummyEntity> TRAINING_DUMMY = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("training_dummy"),
			EntityType.Builder.<TrainingDummyEntity>of(TrainingDummyEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.9f)
					.clientTrackingRange(8)
					.build("training_dummy"));

	/** Efeito visual GeckoLib genérico (projéteis/props das técnicas), não salvo no mundo. */
	public static final EntityType<GeoFxEntity> GEO_FX = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("geo_fx"),
			EntityType.Builder.<GeoFxEntity>of(GeoFxEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.noSave()
					.clientTrackingRange(8)
					.updateInterval(1)
					.build("geo_fx"));

	/** Azul (Ilimitado): esfera parada que puxa, esmaga e implode; não salva no mundo. */
	public static final EntityType<BlueOrbEntity> BLUE_ORB = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("blue_orb"),
			EntityType.Builder.<BlueOrbEntity>of(BlueOrbEntity::new, MobCategory.MISC)
					.sized(1.5f, 1.5f)
					.noSave()
					.fireImmune()
					.clientTrackingRange(8)
					.updateInterval(1)
					.build("blue_orb"));

	/** Vermelho (Ilimitado): carga na mão, disparo e repulsão; não salvo no mundo. */
	public static final EntityType<RedOrbEntity> RED_ORB = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("red_orb"),
			EntityType.Builder.<RedOrbEntity>of(RedOrbEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.noSave()
					.fireImmune()
					.clientTrackingRange(8)
					.updateInterval(1)
					.build("red_orb"));

	/** Vazio Roxo (Ilimitado): carga + voo físico abrindo túnel (hitbox 5×5×5), não salvo no mundo. */
	public static final EntityType<HollowPurpleEntity> HOLLOW_PURPLE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("hollow_purple"),
			EntityType.Builder.<HollowPurpleEntity>of(HollowPurpleEntity::new, MobCategory.MISC)
					.sized(5.0f, 5.0f)
					.noSave()
					.fireImmune()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build("hollow_purple"));

	/** Meteoro (Chamas): queda inclinada do céu, explosão e cratera; não salvo no mundo. */
	public static final EntityType<MeteorEntity> METEOR = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("meteor"),
			EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
					.sized(1.0f, 1.0f)
					.noSave()
					.fireImmune()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build("meteor"));

	/** Fuga (Santuário): arco de chamas na mão, flecha e explosão em chamas; não salvo no mundo. */
	public static final EntityType<FugaArrowEntity> FUGA_ARROW = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("fuga_arrow"),
			EntityType.Builder.<FugaArrowEntity>of(FugaArrowEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.noSave()
					.fireImmune()
					.clientTrackingRange(10)
					.updateInterval(1)
					.build("fuga_arrow"));

	/** Supernova (Sangue): orbes em volta do conjurador que explodem juntos; não salvo no mundo. */
	public static final EntityType<SupernovaEntity> SUPERNOVA = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			SorcerersMod.id("supernova"),
			EntityType.Builder.<SupernovaEntity>of(SupernovaEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f)
					.noSave()
					.fireImmune()
					.clientTrackingRange(8)
					.updateInterval(1)
					.build("supernova"));

	/** NPC de missão (Fase 4): mentor, diretor. Salvo no mundo. */
	public static final EntityType<com.sorcerersandcurses.quest.QuestNpcEntity> QUEST_NPC = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, SorcerersMod.id("quest_npc"),
			EntityType.Builder.<com.sorcerersandcurses.quest.QuestNpcEntity>of(com.sorcerersandcurses.quest.QuestNpcEntity::new,
					MobCategory.MISC)
					.sized(0.6f, 1.8f)
					.clientTrackingRange(8)
					.build("quest_npc"));

	/** Espírito Amaldiçoado próprio (Errante, Elite Marcada e Portador de Dedo). */
	public static final EntityType<CursedSpiritEntity> CURSED_SPIRIT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, SorcerersMod.id("cursed_spirit"),
			EntityType.Builder.<CursedSpiritEntity>of(CursedSpiritEntity::new, MobCategory.MONSTER)
					.sized(0.6f, 1.95f)
					.clientTrackingRange(8)
					.build("cursed_spirit"));

	/** Parceiro de Sparring não-letal na Escola Jujutsu (não salvo no mundo). */
	public static final EntityType<com.sorcerersandcurses.quest.SparringEntity> SPARRING_PARTNER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, SorcerersMod.id("sparring_partner"),
			EntityType.Builder.<com.sorcerersandcurses.quest.SparringEntity>of(
					com.sorcerersandcurses.quest.SparringEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.8f)
					.noSave()
					.clientTrackingRange(8)
					.build("sparring_partner"));

	private SorcererEntities() {}

	public static void init() {
		// Força o carregamento da classe e o registro; atributos do clone.
		FabricDefaultAttributeRegistry.register(DECOY, DecoyEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(TRAINING_DUMMY, TrainingDummyEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(QUEST_NPC, com.sorcerersandcurses.quest.QuestNpcEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(CURSED_SPIRIT, CursedSpiritEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SPARRING_PARTNER, com.sorcerersandcurses.quest.SparringEntity.createAttributes());
		net.minecraft.world.entity.SpawnPlacements.register(CURSED_SPIRIT,
				net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
				net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules);
	}
}
