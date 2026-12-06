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
