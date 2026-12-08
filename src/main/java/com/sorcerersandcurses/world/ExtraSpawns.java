package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.SpawnBoost;
import com.sorcerersandcurses.quest.QuestWorld;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import com.sorcerersandcurses.technique.SorcererEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Passe extra de spawn (Fase Final, item 13): a cada 200 ticks por jogador, no Overworld e fora da
 * Escola Jujutsu, se há poucos hostis por perto, põe um hostil a 24–40 blocos — metade das vezes um
 * Espírito Amaldiçoado comum (grau sorteado por MobGradeEvents no ENTITY_LOAD), senão um hostil do
 * bioma com as regras de spawn vanilla. Nunca carrega chunk; lista de contagem reaproveitada.
 */
public final class ExtraSpawns {
	private static final List<Mob> NEARBY = new ArrayList<>();
	private static final EntityTypeTest<Entity, Mob> MOB_TEST = EntityTypeTest.forClass(Mob.class);
	private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

	private ExtraSpawns() {}

	public static void tick(ServerPlayer p, long now) {
		if (!SpawnBoost.passTick(now, p.getId()) || p.isSpectator()) {
			return;
		}
		ServerLevel level = p.serverLevel();
		if (level != level.getServer().overworld() || level.getDifficulty() == Difficulty.PEACEFUL
				|| !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
			return;
		}
		int px = p.getBlockX();
		int pz = p.getBlockZ();
		if (WorldSites.isInsideInstitute(level, px, pz)) {
			return;
		}
		double r = SpawnBoost.COUNT_RADIUS;
		NEARBY.clear();
		level.getEntities(MOB_TEST, new AABB(p.getX() - r, p.getY() - 24, p.getZ() - r, p.getX() + r, p.getY() + 24, p.getZ() + r),
				e -> e instanceof Enemy && e.isAlive(), NEARBY, SpawnBoost.FEW_HOSTILES);
		int nearby = NEARBY.size();
		NEARBY.clear();
		if (!SpawnBoost.wantsSpawn(nearby)) {
			return;
		}
		for (int attempt = 0; attempt < SpawnBoost.ATTEMPTS; attempt++) {
			double angle = level.random.nextDouble() * Math.PI * 2;
			int dist = SpawnBoost.distance(level.random.nextFloat());
			int x = px + (int) Math.round(Math.cos(angle) * dist);
			int z = pz + (int) Math.round(Math.sin(angle) * dist);
			if (!level.hasChunk(x >> 4, z >> 4) || WorldSites.isInsideInstitute(level, x, z)) {
				continue; // nunca força carregar chunk; a Escola segue segura
			}
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (!QuestWorld.isWalkableSpot(level, x, y, z, 2)) {
				continue;
			}
			POS.set(x, y, z);
			if (level.getBrightness(LightLayer.BLOCK, POS) > level.dimensionType().monsterSpawnBlockLightLimit()) {
				continue;
			}
			if (SpawnBoost.rollCurse(level.random.nextInt(100)) ? spawnCurse(level, x, y, z) : spawnBiomeHostile(level, x, y, z)) {
				return;
			}
		}
	}

	private static boolean spawnCurse(ServerLevel level, int x, int y, int z) {
		CursedSpiritEntity h = SorcererEntities.CURSED_SPIRIT.create(level);
		if (h == null) {
			return false;
		}
		h.setVariant(CursedSpiritEntity.VARIANT_LESSER);
		h.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360f, 0f);
		if (!level.noCollision(h)) {
			return false;
		}
		h.finalizeSpawn(level, level.getCurrentDifficultyAt(POS), MobSpawnType.NATURAL, null);
		return level.addFreshEntity(h);
	}

	private static boolean spawnBiomeHostile(ServerLevel level, int x, int y, int z) {
		WeightedRandomList<MobSpawnSettings.SpawnerData> list = level.getChunkSource().getGenerator().getMobsAt(
				level.getBiome(POS), level.structureManager(), MobCategory.MONSTER, POS);
		MobSpawnSettings.SpawnerData data = list.getRandom(level.random).orElse(null);
		if (data == null) {
			return false;
		}
		EntityType<?> type = data.type;
		if (!SpawnPlacements.isSpawnPositionOk(type, level, POS)
				|| !SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, POS, level.random)) {
			return false;
		}
		Entity e = type.create(level);
		if (!(e instanceof Mob mob)) {
			return false;
		}
		mob.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360f, 0f);
		if (!mob.checkSpawnObstruction(level) || !level.noCollision(mob)) {
			return false;
		}
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(POS), MobSpawnType.NATURAL, null);
		return level.addFreshEntity(mob);
	}
}
