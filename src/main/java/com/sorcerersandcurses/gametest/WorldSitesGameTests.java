package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.CityEncounters;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.player.KillRewards;
import com.sorcerersandcurses.quest.QuestBossBars;
import com.sorcerersandcurses.quest.QuestNpcEntity;
import com.sorcerersandcurses.quest.QuestWorld;
import com.sorcerersandcurses.world.CityBiomeOverlay;
import com.sorcerersandcurses.world.SiteBiomePainter;
import com.sorcerersandcurses.world.SorcererBiomes;
import com.sorcerersandcurses.world.WorldSites;
import com.sorcerersandcurses.world.WorldSitesData;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/** Fase 4.5 (parte 2): testes do bioma sorcerers:cursed_city, SavedData e NPCs fixos do Instituto. */
public final class WorldSitesGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void cityBiomeRegisteredAndPaintable(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		Holder<Biome> city = WorldSites.cityBiome(overworld);
		check(city != null, "bioma sorcerers:cursed_city registrado no data pack");

		BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
		int cx = pos.getX() >> 4;
		int cz = pos.getZ() >> 4;
		int qx = pos.getX() >> 2;
		int qz = pos.getZ() >> 2;
		// Pinta vizinhança 3×3 quarts (cobrindo o jitter Voronoi de level.getBiome em qualquer seed).
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				LevelChunk chunk = helper.getLevel().getChunk(cx + dx, cz + dz);
				SiteBiomePainter.paintChunk(helper.getLevel(), chunk, qx - 1, qx + 1, qz - 1, qz + 1, city);
			}
		}
		check(helper.getLevel().getBiome(pos).is(SorcererBiomes.CURSED_CITY),
				"bioma pintado detectável por level.getBiome(pos).is(CURSED_CITY)");

		// Overlay thread-safe resolve dentro da caixa e retorna null após clear().
		CityBiomeOverlay.set(420, -160, city);
		check(CityBiomeOverlay.resolve(420 >> 2, -160 >> 2) == city, "overlay resolve dentro da Cidade");
		check(CityBiomeOverlay.resolve(0, 0) == null, "overlay null fora da Cidade");
		CityBiomeOverlay.clear();
		check(CityBiomeOverlay.resolve(420 >> 2, -160 >> 2) == null, "overlay limpo após clear");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void instituteFixedNpcsDoNotDuplicate(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		boolean prevBuilt = data.instituteBuilt;
		boolean prevLocated = data.instituteLocated;
		int prevX = data.instituteX, prevY = data.instituteY, prevZ = data.instituteZ;
		try {
			// O NPC precisa nascer dentro da área do teste (chunk com entidades carregadas); senão o ensure adia e
			// devolve null de forma intermitente. A base da Escola é calculada a partir do ponto do NPC.
			// Centro do chunk que contém a área do teste: a folga do ponto fixo nunca cai num chunk sem entidades.
			BlockPos inside = helper.absolutePos(new BlockPos(3, 2, 3));
			BlockPos npcAt = new BlockPos((inside.getX() & ~15) + 8, inside.getY(), (inside.getZ() & ~15) + 8);
			BlockPos base = npcAt.offset(-SiteLayout.npcOffsetX(Quests.NPC_MENTOR), 0, -SiteLayout.npcOffsetZ(Quests.NPC_MENTOR));
			data.instituteLocated = true;
			data.instituteX = base.getX();
			data.instituteY = base.getY();
			data.instituteZ = base.getZ();
			data.setNpcUuid(Quests.NPC_MENTOR, null);
			data.setNpcUuid(Quests.NPC_PRINCIPAL, null);

			QuestNpcEntity m1 = WorldSites.ensureInstituteNpc(overworld, Quests.NPC_MENTOR);
			QuestNpcEntity m2 = WorldSites.ensureInstituteNpc(overworld, Quests.NPC_MENTOR);
			check(m1 != null && m1 == m2, "chamar ensureInstituteNpc 2x retorna o mesmo NPC sem duplicar");
			check(m1.getTags().contains(WorldSites.INSTITUTE_NPC_TAG), "tag de NPC fixo presente");
			check(m1.getBlockX() == base.getX() + SiteLayout.npcOffsetX(Quests.NPC_MENTOR), "posição X fixa da Mentora");

			// Se sumir/for descartado, recria exatamente 1 novo e atualiza o UUID salvo.
			m1.discard();
			QuestNpcEntity m3 = WorldSites.ensureInstituteNpc(overworld, Quests.NPC_MENTOR);
			check(m3 != null && m3 != m1 && m3.isAlive(), "recria NPC fixo se sumir");
			check(m3.getUUID().equals(data.npcUuid(Quests.NPC_MENTOR)), "UUID atualizado no SavedData");
			m3.discard();
		} finally {
			data.instituteBuilt = prevBuilt;
			data.instituteLocated = prevLocated;
			data.instituteX = prevX;
			data.instituteY = prevY;
			data.instituteZ = prevZ;
			data.setNpcUuid(Quests.NPC_MENTOR, null);
			data.setNpcUuid(Quests.NPC_PRINCIPAL, null);
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void instituteSafeZoneBlocksHostilesAndExplosions(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		boolean prevBuilt = data.instituteBuilt;
		boolean prevLocated = data.instituteLocated;
		int prevX = data.instituteX, prevY = data.instituteY, prevZ = data.instituteZ;
		try {
			BlockPos center = helper.absolutePos(new BlockPos(4, 2, 4));
			data.instituteLocated = true;
			data.instituteBuilt = true;
			data.instituteX = center.getX();
			data.instituteY = center.getY();
			data.instituteZ = center.getZ();

			// Hostil natural dentro da zona segura é descartado em ENTITY_LOAD.
			Husk h = EntityType.HUSK.create(overworld);
			check(h != null, "husk criado");
			h.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
			overworld.addFreshEntity(h);
			check(!h.isAlive(), "hostil natural bloqueado na zona segura do Instituto");

			// Explosão dentro do Instituto não destrói blocos.
			BlockPos testBlock = center.below();
			overworld.setBlockAndUpdate(testBlock, Blocks.STONE_BRICKS.defaultBlockState());
			overworld.explode(null, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
					3.0f, Level.ExplosionInteraction.MOB);
			check(overworld.getBlockState(testBlock).is(Blocks.STONE_BRICKS),
					"explosão não destrói blocos do Instituto");
		} finally {
			data.instituteBuilt = prevBuilt;
			data.instituteLocated = prevLocated;
			data.instituteX = prevX;
			data.instituteY = prevY;
			data.instituteZ = prevZ;
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void missionMobsSpawnInsideBuildingGroundFloorNotRoof(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = helper.absolutePos(new BlockPos(4, 2, 4));
		// Constrói um prédio simples com piso em base.y e teto sólido em base.y + 5 (4 blocos livres no térreo).
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				level.setBlockAndUpdate(base.offset(dx, 0, dz), Blocks.STONE_BRICKS.defaultBlockState());
				for (int dy = 1; dy <= 4; dy++) {
					level.setBlockAndUpdate(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
				}
				level.setBlockAndUpdate(base.offset(dx, 5, dz), Blocks.SMOOTH_QUARTZ.defaultBlockState());
				level.setBlockAndUpdate(base.offset(dx, 6, dz), Blocks.AIR.defaultBlockState());
			}
		}
		int expectedFloorY = base.getY() + 1;
		int roofY = base.getY() + 6;
		com.sorcerersandcurses.technique.CursedSpiritEntity curse = QuestWorld.spawnCurse(level, null, base.getX() + 0.5, expectedFloorY, base.getZ() + 0.5,
				base.getX() + 0.5, base.getZ() + 0.5, false);
		check(curse != null, "maldição de missão criada");
		check(curse.getBlockY() == expectedFloorY,
				"maldição deve spawnar no térreo (" + expectedFloorY + "), não no telhado (" + roofY + "), veio " + curse.getBlockY());
		curse.discard();

		// Chefe da história também deve spawnar dentro do térreo e ativar Boss Bar.
		com.sorcerersandcurses.technique.CursedSpiritEntity boss = QuestWorld.spawnCurse(level, null, base.getX() + 0.5, expectedFloorY, base.getZ() + 0.5,
				base.getX() + 0.5, base.getZ() + 0.5, true);
		check(boss != null, "chefe da história criado");
		check(boss.getBlockY() == expectedFloorY, "chefe deve spawnar no térreo, veio " + boss.getBlockY());
		check(QuestBossBars.hasActive(), "Boss Bar ativada para o chefe");
		QuestBossBars.untrack(boss);
		boss.discard();
		check(!QuestBossBars.hasActive(), "Boss Bar limpa ao remover chefe");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void spawnerMobTagReducesXpAndGrantsNoKarma(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos p = helper.absolutePos(new BlockPos(2, 2, 2));
		Husk spawnerMob = EntityType.HUSK.create(level);
		check(spawnerMob != null, "husk criado");
		spawnerMob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		spawnerMob.finalizeSpawn(level, level.getCurrentDifficultyAt(p),
				net.minecraft.world.entity.MobSpawnType.SPAWNER, null);
		check(spawnerMob.getTags().contains(KillRewards.SPAWNER_TAG),
				"MobSpawnerTagMixin deve marcar mobs nascidos de SPAWNER");
		spawnerMob.discard();
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void skillTreePersistsInNbtAndAppliesDerivedBonuses(GameTestHelper helper) {
		com.sorcerersandcurses.logic.SorcererData d = new com.sorcerersandcurses.logic.SorcererData();
		d.race = com.sorcerersandcurses.logic.Origins.HUMAN;
		d.level = 30;
		d.attributes[com.sorcerersandcurses.logic.Attr.PER] = 15;
		d.attributes[com.sorcerersandcurses.logic.Attr.RSV] = 25;
		d.trainingPoints = 500;
		d.bonusSkillPoints = 2;

		int ctrlRoot = com.sorcerersandcurses.logic.SkillTree.globalIndex(com.sorcerersandcurses.logic.SkillTree.TREE_CONTROL, 0);
		int focusRoot = com.sorcerersandcurses.logic.SkillTree.globalIndex(com.sorcerersandcurses.logic.SkillTree.TREE_FOCUS, 0);
		int domRoot = com.sorcerersandcurses.logic.SkillTree.globalIndex(com.sorcerersandcurses.logic.SkillTree.TREE_DOMAIN, 0);
		int domTrunk = com.sorcerersandcurses.logic.SkillTree.globalIndex(com.sorcerersandcurses.logic.SkillTree.TREE_DOMAIN, 1);
		int simpleDom = com.sorcerersandcurses.logic.SkillTree.globalIndex(com.sorcerersandcurses.logic.SkillTree.TREE_DOMAIN, 2);

		check(com.sorcerersandcurses.logic.SkillTree.spend(d, ctrlRoot), "compra raiz Controle");
		check(com.sorcerersandcurses.logic.SkillTree.spend(d, com.sorcerersandcurses.logic.SkillTree.NODE_VITAL_SIGHT), "compra Leitura Vital");
		check(com.sorcerersandcurses.logic.SkillTree.spend(d, focusRoot), "compra raiz Foco");
		check(com.sorcerersandcurses.logic.SkillTree.spend(d, domRoot), "compra raiz Domínio");
		check(com.sorcerersandcurses.logic.SkillTree.spend(d, domTrunk), "compra tronco Domínio");
		check(!com.sorcerersandcurses.logic.SkillTree.spend(d, simpleDom), "Domínio Simples bloqueado sem flag de mentor");
		d.setFlag(com.sorcerersandcurses.logic.StoryFlags.SIMPLE_DOMAIN_LEARNED, true);
		check(com.sorcerersandcurses.logic.SkillTree.spend(d, simpleDom), "Domínio Simples liberado com flag de mentor");

		net.minecraft.nbt.CompoundTag tag = com.sorcerersandcurses.player.SorcererDataNbt.write(d);
		com.sorcerersandcurses.logic.SorcererData loaded = com.sorcerersandcurses.player.SorcererDataNbt.read(tag);
		com.sorcerersandcurses.logic.EnergyLogic.recomputeDerived(loaded);
		check(loaded.bonusSkillPoints == 2, "bonusSkillPoints preservado no NBT");
		check(loaded.skillRanks[focusRoot] == 1, "nó Foco preservado no NBT");
		check(com.sorcerersandcurses.logic.SkillTree.hasVitalSight(loaded), "Leitura Vital preservada no NBT");
		check(com.sorcerersandcurses.logic.Techniques.knows(loaded, com.sorcerersandcurses.logic.Techniques.SIMPLE_DOMAIN),
				"Barreira Simples conhecida após carregar NBT");
		check(loaded.skillBonus[com.sorcerersandcurses.logic.SkillTree.IMPACT_WINDOW] == 1f, "bônus derivado recalculado");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void skillTreeActiveSkillsWorkForPhysicalAndSorcererBuilds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		net.minecraft.world.phys.Vec3 pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2.0, 3.5));
		p.teleportTo(pos.x, pos.y, pos.z);
		com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
		d.race = com.sorcerersandcurses.logic.Origins.RESTRICTED;
		d.level = 30;
		d.attributes[com.sorcerersandcurses.logic.Attr.FOR] = 15;
		d.attributes[com.sorcerersandcurses.logic.Attr.PER] = 15;
		d.trainingPoints = 1000;
		com.sorcerersandcurses.logic.EnergyLogic.recomputeDerived(d);
		d.stamina = d.maxStamina;
		long now = level.getServer().getTickCount();

		Husk target = EntityType.HUSK.create(level);
		check(target != null, "husk alvo criado");
		target.moveTo(pos.x + 2.0, pos.y, pos.z);
		level.addFreshEntity(target);
		float hpBefore = target.getHealth();
		int stamBefore = d.stamina;

		// Corpo Restringido paga Estamina em habilidades físicas (Impacto Sísmico e Pulso Sensorial) sem precisar de EA.
		check(com.sorcerersandcurses.technique.SkillActiveTechniques.use(p, d, com.sorcerersandcurses.logic.Techniques.AURA_SLAM, now),
				"Corpo Restringido usa Impacto Sísmico com estamina");
		check(d.stamina < stamBefore, "estamina descontada no Impacto Sísmico");
		check(target.getHealth() < hpBefore, "Impacto Sísmico causou dano no alvo próximo");

		d.stamina = d.maxStamina;
		check(com.sorcerersandcurses.technique.SkillActiveTechniques.use(p, d, com.sorcerersandcurses.logic.Techniques.SENSE_WAVE, now),
				"Pulso Sensorial ativa");
		check(target.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "Pulso Sensorial aplica Glowing nos hostis próximos");

		// Punho Vampírico marca no golpe e cura ao abater.
		p.setHealth(10f);
		d.siphonPrimedUntil = now + 80;
		com.sorcerersandcurses.technique.SkillActiveTechniques.onMeleeHit(p, d, target, 10f, now);
		float afterHitHp = p.getHealth();
		check(afterHitHp > 10f && d.siphonTargetId == target.getId(), "Punho Vampírico cura no acerto e marca o alvo");
		com.sorcerersandcurses.technique.SkillActiveTechniques.onSiphonKill(p, d, target, now + 5);
		check(p.getHealth() > afterHitHp, "Punho Vampírico drena vida máxima ao abater alvo marcado");

		target.discard();
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void simpleDomainReverseTechniqueAndBindingVowsWorkInWorld(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		net.minecraft.world.phys.Vec3 pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2.0, 3.5));
		p.teleportTo(pos.x, pos.y, pos.z);
		com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
		d.race = com.sorcerersandcurses.logic.Origins.HUMAN;
		d.grade = com.sorcerersandcurses.logic.Grade.GRADE_2;
		d.innate = com.sorcerersandcurses.logic.Origins.DISASTER_FLAMES;
		d.setFlag(com.sorcerersandcurses.logic.StoryFlags.CE_UNLOCKED, true);
		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.NODE_SIMPLE_DOMAIN] = 1;
		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.NODE_RCT_AWAKEN] = 1;
		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.globalIndex(com.sorcerersandcurses.logic.SkillTree.TREE_REVERSE, 7)] = 1; // Purificação
		com.sorcerersandcurses.logic.EnergyLogic.recomputeDerived(d);
		d.energy = d.maxEnergy;
		long now = level.getServer().getTickCount();

		// 1) Barreira Simples ativa, protege dentro do anel e desfaz se o jogador sair.
		check(com.sorcerersandcurses.technique.ApexTechniques.activateSimpleDomain(p, d, now), "Barreira Simples ativa");
		check(com.sorcerersandcurses.logic.ApexLogic.isInsideSimpleDomain(d, p.getX(), p.getZ(), now), "jogador dentro do anel");
		float red = com.sorcerersandcurses.technique.ApexTechniques.simpleDomainDamageMultiplier(p, d, level.damageSources().magic(), now);
		check(red < 0.85f, "Barreira Simples reduz dano mágico/técnica");
		p.teleportTo(pos.x + 12.0, pos.y, pos.z);
		com.sorcerersandcurses.technique.ApexTechniques.tickSimpleDomain(p, d, now + 5);
		check(d.simpleDomainUntil == 0, "Barreira Simples desfeita ao sair do anel");
		p.teleportTo(pos.x, pos.y, pos.z);

		// 2) Técnica Reversa (F): cura, purifica Veneno, Fluxo Constante alterna com toque e Pulso Positivo acerta morto-vivo.
		p.setHealth(10f);
		p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100, 0));
		com.sorcerersandcurses.technique.ApexTechniques.setRctChanneling(p, d, true);
		com.sorcerersandcurses.technique.ApexTechniques.tickRct(p, d, now + 10);
		check(p.getHealth() > 10f, "Técnica Reversa curou o jogador");
		check(!p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "Purificação removeu Veneno");
		com.sorcerersandcurses.technique.ApexTechniques.setRctChanneling(p, d, false);

		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.NODE_RCT_CONSTANT_FLOW] = 1;
		com.sorcerersandcurses.logic.EnergyLogic.recomputeDerived(d);
		com.sorcerersandcurses.technique.ApexTechniques.toggleRctConstantFlow(p, d);
		check(d.rctChanneling, "Fluxo Constante liga Técnica Reversa com um toque");
		com.sorcerersandcurses.technique.ApexTechniques.toggleRctConstantFlow(p, d);
		check(!d.rctChanneling, "Fluxo Constante desliga Técnica Reversa no segundo toque");

		Husk husk = EntityType.HUSK.create(level);
		check(husk != null, "husk criado");
		husk.moveTo(pos.x + 2.0, pos.y, pos.z);
		level.addFreshEntity(husk);
		float huskHp = husk.getHealth();
		check(com.sorcerersandcurses.technique.ApexTechniques.pulseRct(p, d, now + 15), "Pulso Positivo disparado");
		check(husk.getHealth() < huskHp, "Pulso Positivo causou dano em morto-vivo");
		husk.discard();

		// 3) Voto Vinculante persiste no NBT e quebra em combate gera Sobrecarga.
		com.sorcerersandcurses.technique.ApexTechniques.toggleVow(p, d, com.sorcerersandcurses.logic.BindingVows.LAST_BREATH, now + 20);
		check(com.sorcerersandcurses.logic.BindingVows.isActive(d, com.sorcerersandcurses.logic.BindingVows.LAST_BREATH), "voto ativado");
		net.minecraft.nbt.CompoundTag tag = com.sorcerersandcurses.player.SorcererDataNbt.write(d);
		com.sorcerersandcurses.logic.SorcererData loaded = com.sorcerersandcurses.player.SorcererDataNbt.read(tag);
		check(com.sorcerersandcurses.logic.BindingVows.isActive(loaded, com.sorcerersandcurses.logic.BindingVows.LAST_BREATH), "voto salvo no NBT");
		d.combatUntil = now + 200;
		com.sorcerersandcurses.technique.ApexTechniques.toggleVow(p, d, com.sorcerersandcurses.logic.BindingVows.LAST_BREATH, now + 25);
		check(d.overloaded(now + 25), "quebrar voto em combate gera Sobrecarga");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void domainExpansionSureHitImmunityClashAndMentorQuestsWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		net.minecraft.world.phys.Vec3 pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2.0, 4.5));
		p.teleportTo(pos.x, pos.y, pos.z);
		com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
		d.race = com.sorcerersandcurses.logic.Origins.HUMAN;
		d.level = 55;
		d.attributes[com.sorcerersandcurses.logic.Attr.RSV] = 30;
		d.attributes[com.sorcerersandcurses.logic.Attr.CTL] = 35;
		d.innate = com.sorcerersandcurses.logic.Origins.DISASTER_FLAMES;
		d.setFlag(com.sorcerersandcurses.logic.StoryFlags.CE_UNLOCKED, true);
		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.NODE_DOMAIN_EXPANSION] = 1;
		com.sorcerersandcurses.logic.EnergyLogic.recomputeDerived(d);
		d.energy = d.maxEnergy;
		long now = level.getServer().getTickCount();

		com.sorcerersandcurses.technique.ActiveDomains.clear();
		Husk target = EntityType.HUSK.create(level);
		check(target != null, "husk criado");
		target.moveTo(pos.x + 3.0, pos.y, pos.z);
		level.addFreshEntity(target);
		float hpBefore = target.getHealth();

		// 1) Expandir domínio do jogador, prender entidades lá dentro e disparar pulso de acerto garantido no Husk.
		check(com.sorcerersandcurses.technique.ActiveDomains.expandPlayer(p, d, now), "Domínio expandido");
		check(com.sorcerersandcurses.technique.ActiveDomains.count() == 1, "1 domínio ativo");
		target.setPos(pos.x + 25.0, pos.y, pos.z); // tenta escapar para fora da esfera (r=12)
		com.sorcerersandcurses.technique.ActiveDomains.containEntities(level.getServer(), now + 2);
		check(target.distanceToSqr(pos.x, pos.y, pos.z) <= 12.0 * 12.0, "entidade presa não consegue sair do domínio");
		com.sorcerersandcurses.technique.ActiveDomains.tick(level.getServer(), now + 20);
		check(target.getHealth() < hpBefore, "acerto garantido do domínio atingiu o hostil interno");

		// 2) Choque de Domínios: domínio rival com refinamento muito maior esmaga o domínio do jogador!
		com.sorcerersandcurses.technique.ActiveDomains.Entry rival = com.sorcerersandcurses.technique.ActiveDomains
				.expandEntityOrTest(level, null, com.sorcerersandcurses.logic.Origins.SHRINE,
						pos.x, pos.y, pos.z, 12f, 200, 99f, 5f, now + 25);
		check(rival != null && com.sorcerersandcurses.technique.ActiveDomains.count() == 1, "domínio mais refinado esmagou o rival");
		check(d.overloaded(now + 25) && d.domainBurnout, "perdedor do choque sofreu Sobrecarga e exaustão pós-Domínio");

		// 2b) Fluxo Constante acelera exaustão pós-Domínio e recarga do Domínio gastando EA extra.
		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.NODE_RCT_AWAKEN] = 1;
		d.skillRanks[com.sorcerersandcurses.logic.SkillTree.NODE_RCT_CONSTANT_FLOW] = 1;
		d.energy = d.maxEnergy;
		d.rctChanneling = true;
		long overloadBefore = d.overloadUntil;
		long domainCdBefore = d.cooldownUntil[com.sorcerersandcurses.logic.Techniques.DOMAIN_EXPANSION];
		int energyBefore = d.energy;
		com.sorcerersandcurses.technique.ApexTechniques.tickRct(p, d, now + 26);
		check(d.overloadUntil < overloadBefore, "Fluxo Constante acelerou a exaustão pós-Domínio");
		check(d.cooldownUntil[com.sorcerersandcurses.logic.Techniques.DOMAIN_EXPANSION] < domainCdBefore,
				"Fluxo Constante acelerou a recarga do Domínio");
		check(d.energy < energyBefore, "aceleração pós-Domínio consumiu EA extra");
		d.rctChanneling = false;

		// 3) Imunidade de Corpo Restringido ao acerto garantido de domínio rival.
		d.race = com.sorcerersandcurses.logic.Origins.RESTRICTED;
		p.setHealth(p.getMaxHealth());
		float pHp = p.getHealth();
		com.sorcerersandcurses.technique.ActiveDomains.applySureHitPulse(rival, null, now + 30);
		check(p.getHealth() == pHp, "Corpo Restringido imune ao acerto garantido de domínio inimigo");

		// 4) Side-quest de Professor + persistência NBT v13.
		d.race = com.sorcerersandcurses.logic.Origins.HUMAN;
		check(com.sorcerersandcurses.logic.MentorQuests.talk(d, com.sorcerersandcurses.logic.MentorQuests.SIMPLE)
				== com.sorcerersandcurses.logic.MentorQuests.TALK_STARTED, "treino de Barreira Simples iniciado");
		com.sorcerersandcurses.logic.MentorQuests.onBlockOrParry(d);
		net.minecraft.nbt.CompoundTag tag = com.sorcerersandcurses.player.SorcererDataNbt.write(d);
		com.sorcerersandcurses.logic.SorcererData loaded = com.sorcerersandcurses.player.SorcererDataNbt.read(tag);
		check(loaded.mentorStage[com.sorcerersandcurses.logic.MentorQuests.SIMPLE] == com.sorcerersandcurses.logic.MentorQuests.STAGE_ACTIVE
				&& loaded.mentorProgress[com.sorcerersandcurses.logic.MentorQuests.SIMPLE] == 1, "progresso de mentor salvo no NBT v13");

		com.sorcerersandcurses.technique.ActiveDomains.clear();
		target.discard();
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void hostilesSpawnInDaylightAndAreImmuneToSunburn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long prevTime = level.getDayTime();
		level.setDayTime(6000L); // meio-dia
		// Eleva +24 blocos acima dos beacons da grade do GameTest (luz de bloco 0, luz do céu 15).
		BlockPos ground = helper.absolutePos(new BlockPos(4, 26, 4));
		level.setBlockAndUpdate(ground.below(), Blocks.GRASS_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(ground, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(ground.above(), Blocks.AIR.defaultBlockState());

		int blockLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, ground);
		int skyLight = level.getBrightness(net.minecraft.world.level.LightLayer.SKY, ground);
		// 1) Spawn diurno permitido sem luz de bloco (tochas).
		check(net.minecraft.world.entity.monster.Monster.isDarkEnoughToSpawn(level, ground, level.random),
				"hostis devem poder nascer durante o dia em área aberta sem tochas (blockLight=" + blockLight + ", skyLight=" + skyLight + ")");

		// 2) Zumbi e Esqueleto sob o sol do meio-dia não pegam fogo (HostileSunImmunityMixin).
		net.minecraft.world.entity.monster.Zombie zombie = EntityType.ZOMBIE.create(level);
		net.minecraft.world.entity.monster.Skeleton skeleton = EntityType.SKELETON.create(level);
		check(zombie != null && skeleton != null, "zumbi e esqueleto criados");
		zombie.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5);
		skeleton.moveTo(ground.getX() + 1.5, ground.getY(), ground.getZ() + 0.5);
		level.addFreshEntity(zombie);
		level.addFreshEntity(skeleton);
		for (int t = 0; t < 10; t++) {
			zombie.aiStep();
			skeleton.aiStep();
		}
		check(!zombie.isOnFire(), "zumbi deve ser imune ao sol");
		check(!skeleton.isOnFire(), "esqueleto deve ser imune ao sol");
		zombie.discard();
		skeleton.discard();

		// 3) Coloca tocha e aguarda o motor de luz assíncrono propagar para validar proteção por luz de bloco.
		level.setBlockAndUpdate(ground, Blocks.TORCH.defaultBlockState());
		helper.succeedWhen(() -> {
			check(!net.minecraft.world.entity.monster.Monster.isDarkEnoughToSpawn(level, ground, level.random),
					"tocha/luz de bloco deve continuar impedindo spawn");
			level.setBlockAndUpdate(ground, Blocks.AIR.defaultBlockState());
			level.setDayTime(prevTime);
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void cursedSpiritArsenalAndNonLethalSparringWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		net.minecraft.world.phys.Vec3 pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2.0, 3.5));
		p.teleportTo(pos.x, pos.y, pos.z);
		com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);

		// 1) Espírito Amaldiçoado: variante sincronizada e salva em NBT.
		com.sorcerersandcurses.technique.CursedSpiritEntity spirit = com.sorcerersandcurses.technique.SorcererEntities.CURSED_SPIRIT.create(level);
		check(spirit != null, "CursedSpiritEntity criado");
		spirit.setVariant(com.sorcerersandcurses.technique.CursedSpiritEntity.VARIANT_FINGER_BEARER);
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		spirit.addAdditionalSaveData(tag);
		com.sorcerersandcurses.technique.CursedSpiritEntity loadedSpirit = com.sorcerersandcurses.technique.SorcererEntities.CURSED_SPIRIT.create(level);
		check(loadedSpirit != null, "segundo CursedSpiritEntity criado");
		loadedSpirit.readAdditionalSaveData(tag);
		check(loadedSpirit.variant() == com.sorcerersandcurses.technique.CursedSpiritEntity.VARIANT_FINGER_BEARER,
				"variante do Espírito Amaldiçoado preservada no NBT");

		// 2) Loja do Arsenal em Ienes (¥): compra + reforja de Ferramenta Amaldiçoada.
		d.yen = 1200;
		d.fame = 0;
		check(!com.sorcerersandcurses.item.ArsenalEvents.buy(p, d, com.sorcerersandcurses.logic.ArsenalShop.WAR_FAN),
				"Leque exige Fama Promissor");
		check(com.sorcerersandcurses.item.ArsenalEvents.buy(p, d, com.sorcerersandcurses.logic.ArsenalShop.KATANA),
				"Katana comprada por 600 ¥");
		check(d.yen == 600, "Ienes descontados na compra");
		check(p.getInventory().contains(s -> s.is(com.sorcerersandcurses.item.SorcererItems.TOOLS[com.sorcerersandcurses.item.CursedTools.KATANA])),
				"Katana entregue no inventário");
		p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
				new net.minecraft.world.item.ItemStack(com.sorcerersandcurses.item.SorcererItems.TOOLS[com.sorcerersandcurses.item.CursedTools.KATANA]));
		check(com.sorcerersandcurses.item.ArsenalEvents.reforgeMainHand(p, d), "Katana reforjada para +1 por 500 ¥");
		check(d.yen == 100 && com.sorcerersandcurses.item.CursedTools.refineLevel(p.getMainHandItem()) == 1,
				"nível de reforja +1 e saldo 100 ¥");

		// 3) Sparring não-letal: derrota do jogador nunca mata; derrota do parceiro concede XP + TP sem morte.
		p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		p.getAbilities().invulnerable = false;
		com.sorcerersandcurses.quest.SparringEvents.clear();
		com.sorcerersandcurses.quest.SparringEntity spar = null;
		com.sorcerersandcurses.quest.SparringEntity spar2 = null;
		try {
			check(com.sorcerersandcurses.quest.SparringEvents.start(p, com.sorcerersandcurses.logic.Quests.NPC_YUJI),
					"Sparring com Yuji iniciado");
			java.util.List<com.sorcerersandcurses.quest.SparringEntity> list = level.getEntitiesOfClass(
					com.sorcerersandcurses.quest.SparringEntity.class, p.getBoundingBox().inflate(16.0));
			check(list.size() == 1, "exatamente 1 parceiro de sparring spawnado");
			spar = list.get(0);
			p.setHealth(2.0f);
			// Golpe que seria fatal do parceiro de sparring é anulado e restaura vida do jogador.
			net.minecraft.world.damagesource.DamageSource fatalSpar = new net.minecraft.world.damagesource.DamageSource(
					level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
							.getHolderOrThrow(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL),
					spar, spar);
			p.hurt(fatalSpar, 50.0f);
			check(p.isAlive() && p.getHealth() > 2.0f, "Sparring é não-letal e restaura vida ao terminar");
			check(!spar.isAlive(), "parceiro removido após fim do sparring");

			// Vitória do jogador no sparring concede TP + XP.
			check(com.sorcerersandcurses.quest.SparringEvents.start(p, com.sorcerersandcurses.logic.Quests.NPC_NOBARA),
					"Sparring com Nobara iniciado");
			java.util.List<com.sorcerersandcurses.quest.SparringEntity> list2 = level.getEntitiesOfClass(
					com.sorcerersandcurses.quest.SparringEntity.class, p.getBoundingBox().inflate(16.0));
			check(list2.size() == 1, "Nobara de sparring spawnada");
			spar2 = list2.get(0);
			int tpBefore = d.trainingPoints;
			spar2.hurt(level.damageSources().playerAttack(p), 999.0f);
			check(d.trainingPoints == tpBefore + com.sorcerersandcurses.quest.SparringEvents.rewardTp(com.sorcerersandcurses.logic.Quests.NPC_NOBARA),
					"vitória no sparring concedeu TP");
			check(!spar2.isAlive(), "parceiro removido após vitória");
		} finally {
			if (spar != null) {
				QuestBossBars.untrack(spar);
				if (spar.isAlive()) spar.discard();
			}
			if (spar2 != null) {
				QuestBossBars.untrack(spar2);
				if (spar2.isAlive()) spar2.discard();
			}
			com.sorcerersandcurses.quest.SparringEvents.clear();
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curtainEventShrineAndYenPersistenceWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		net.minecraft.world.phys.Vec3 pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2.0, 3.5));
		p.teleportTo(pos.x, pos.y, pos.z);
		com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);

		// 1) Persistência de Ienes (¥) no NBT v16.
		d.addYen(1250);
		net.minecraft.nbt.CompoundTag tag = com.sorcerersandcurses.player.SorcererDataNbt.write(d);
		com.sorcerersandcurses.logic.SorcererData loaded = com.sorcerersandcurses.player.SorcererDataNbt.read(tag);
		check(loaded.yen == 1250, "Ienes preservados no NBT v16");

		// 2) Santuário Selado: abrir remove o bloco e concede Ienes + TP.
		BlockPos shrinePos = helper.absolutePos(new BlockPos(5, 2, 5));
		com.sorcerersandcurses.world.SealedShrineBlock.buildAltar(level, shrinePos.getX(), shrinePos.getY(), shrinePos.getZ());
		check(level.getBlockState(shrinePos).is(com.sorcerersandcurses.world.SorcererBlocks.SEALED_SHRINE), "Santuário erguido");
		int yenBefore = d.yen;
		int tpBefore = d.trainingPoints;
		com.sorcerersandcurses.world.SealedShrineBlock.openShrine(level, shrinePos, p);
		check(level.getBlockState(shrinePos).isAir(), "bloco do Santuário consumido ao abrir");
		check(d.yen > yenBefore && d.trainingPoints > tpBefore, "Santuário concedeu Ienes e TP");
		// Limpa possíveis guardiões de emboscada na área do teste.
		for (com.sorcerersandcurses.technique.CursedSpiritEntity g : level.getEntitiesOfClass(
				com.sorcerersandcurses.technique.CursedSpiritEntity.class, new net.minecraft.world.phys.AABB(shrinePos).inflate(8))) {
			g.discard();
		}

		// 3) Evento de Cortina: iniciar invoca chefe, matar chefe dissipa cortina e paga Ienes.
		try {
			check(com.sorcerersandcurses.quest.CurtainEvents.startAt(p), "Cortina iniciada");
			check(com.sorcerersandcurses.quest.CurtainEvents.isActive(), "Cortina ativa");
			java.util.List<com.sorcerersandcurses.technique.CursedSpiritEntity> bosses = level.getEntitiesOfClass(
					com.sorcerersandcurses.technique.CursedSpiritEntity.class, p.getBoundingBox().inflate(16),
					e -> e.getTags().contains(com.sorcerersandcurses.quest.CurtainEvents.CURTAIN_BOSS_TAG));
			check(bosses.size() == 1, "chefe da Cortina spawnado");
			int yenPreCurtain = d.yen;
			bosses.get(0).hurt(level.damageSources().playerAttack(p), Float.MAX_VALUE);
			check(!com.sorcerersandcurses.quest.CurtainEvents.isActive(), "Cortina dissipada ao abater o chefe");
			check(d.yen > yenPreCurtain, "Cortina pagou Ienes ao abater o chefe");
			// Limpa escoltas remanescentes
			for (com.sorcerersandcurses.technique.CursedSpiritEntity e : level.getEntitiesOfClass(
					com.sorcerersandcurses.technique.CursedSpiritEntity.class, p.getBoundingBox().inflate(16))) {
				e.discard();
			}
		} finally {
			com.sorcerersandcurses.quest.CurtainEvents.clear(level.getServer());
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void cityOutpostNpcsSpawnOnceWithNanami(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		boolean prevBuilt = data.cityBuilt;
		int prevX = data.cityX, prevY = data.cityY, prevZ = data.cityZ;
		java.util.UUID[] prevIds = data.cityNpcUuids.clone();
		java.util.List<QuestNpcEntity> spawned = new java.util.ArrayList<>();
		try {
			BlockPos base = helper.absolutePos(new BlockPos(2, 1, 2));
			data.cityBuilt = true;
			data.cityX = base.getX();
			data.cityY = base.getY();
			data.cityZ = base.getZ();
			java.util.Arrays.fill(data.cityNpcUuids, null);
			check(WorldSites.cityNpcsMissing(data), "save antigo sem posto detecta falta");

			WorldSites.ensureCityNpcs(overworld);
			java.util.UUID nanamiId = data.cityNpcUuids[Quests.NPC_NANAMI];
			check(nanamiId != null, "Nanami colocada na Cidade");
			check(!WorldSites.cityNpcsMissing(data), "todos os NPCs do posto colocados");
			WorldSites.ensureCityNpcs(overworld);
			check(nanamiId.equals(data.cityNpcUuids[Quests.NPC_NANAMI]), "segunda chamada não recria");

			for (int role : SiteLayout.CITY_NPC_ROLES) {
				if (role == Quests.NPC_JUNPEI || role == Quests.NPC_NEZUMI) {
					continue; // longe do posto (conferidos no teste da Cidade inteira)
				}
				net.minecraft.world.entity.Entity e = overworld.getEntity(data.cityNpcUuids[role]);
				check(e instanceof QuestNpcEntity npc && npc.role() == role, "papel certo no posto: " + role);
				spawned.add((QuestNpcEntity) e);
				check(e.getBlockX() == base.getX() + SiteLayout.cityNpcOffsetX(role)
						&& e.getBlockZ() == base.getZ() + SiteLayout.cityNpcOffsetZ(role), "posição fixa do posto");
			}
			net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(base).inflate(24);
			int nanamis = overworld.getEntitiesOfClass(QuestNpcEntity.class, box,
					e -> e.isAlive() && e.role() == Quests.NPC_NANAMI).size();
			check(nanamis == 1, "exatamente 1 Nanami no posto, achou " + nanamis);
		} finally {
			for (int i = 0; i < spawned.size(); i++) {
				spawned.get(i).discard();
			}
			data.cityBuilt = prevBuilt;
			data.cityX = prevX;
			data.cityY = prevY;
			data.cityZ = prevZ;
			System.arraycopy(prevIds, 0, data.cityNpcUuids, 0, prevIds.length);
		}
		helper.succeed();
	}

	/**
	 * Feedback: "toda vez que eu entro na cidade os NPCs se multiplicam". Entrar 5 vezes, duplicatas antigas e
	 * chunks com entidades ainda não carregadas mantêm exatamente 1 NPC por papel no posto.
	 */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200, batch = "sites_city_npcs")
	public void cityNpcsNeverMultiplyOnReentryOrUnloadedChunks(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		boolean prevBuilt = data.cityBuilt;
		int prevX = data.cityX, prevY = data.cityY, prevZ = data.cityZ;
		java.util.UUID[] prevIds = data.cityNpcUuids.clone();
		BlockPos base = helper.absolutePos(new BlockPos(2, 1, 2));
		net.minecraft.world.phys.AABB all = new net.minecraft.world.phys.AABB(base).inflate(130);
		try {
			data.cityBuilt = true;
			data.cityX = base.getX();
			data.cityY = base.getY();
			data.cityZ = base.getZ();
			java.util.Arrays.fill(data.cityNpcUuids, null);
			for (int i = 0; i < 5; i++) {
				WorldSites.ensureCityNpcs(overworld);
			}
			for (int role : SiteLayout.CITY_NPC_ROLES) {
				if (role == Quests.NPC_JUNPEI || role == Quests.NPC_NEZUMI) {
					continue; // chunks distantes sem entidades carregadas no gametest
				}
				int n = overworld.getEntitiesOfClass(QuestNpcEntity.class, all, e -> e.isAlive() && e.role() == role).size();
				check(n == 1, "5 entradas: 1 NPC do papel " + role + ", achou " + n);
			}
			// Duplicata antiga ao lado do posto: some na próxima conferência.
			QuestWorld.spawnNpc(overworld, Quests.NPC_NANAMI, base.getX() + SiteLayout.cityNpcOffsetX(Quests.NPC_NANAMI) + 1.5,
					base.getY() + 1, base.getZ() + SiteLayout.cityNpcOffsetZ(Quests.NPC_NANAMI) + 0.5);
			WorldSites.ensureCityNpcs(overworld);
			int nanamis = overworld.getEntitiesOfClass(QuestNpcEntity.class, all, e -> e.isAlive() && e.role() == Quests.NPC_NANAMI).size();
			check(nanamis == 1, "duplicata removida: " + nanamis);

			// Entidades do chunk ainda não carregadas: o UUID salvo não é achado, mas NÃO cria outro.
			net.minecraft.world.entity.Entity yuji = overworld.getEntity(data.cityNpcUuids[Quests.NPC_YUJI]);
			check(yuji != null, "Yuji no posto");
			yuji.discard();
			WorldSites.setSimulateEntitiesUnloaded(true);
			check(!WorldSites.ensureCityNpcs(overworld), "conferência adiada com chunk sem entidades");
			int yujis = overworld.getEntitiesOfClass(QuestNpcEntity.class, all, e -> e.isAlive() && e.role() == Quests.NPC_YUJI).size();
			check(yujis == 0, "não recriou com entidades descarregadas: " + yujis);
			WorldSites.setSimulateEntitiesUnloaded(false);
			WorldSites.ensureCityNpcs(overworld); // Junpei/Mio ficam adiados: chunks distantes no gametest
			yujis = overworld.getEntitiesOfClass(QuestNpcEntity.class, all, e -> e.isAlive() && e.role() == Quests.NPC_YUJI).size();
			check(yujis == 1, "recriou exatamente 1 Yuji: " + yujis);
		} finally {
			WorldSites.setSimulateEntitiesUnloaded(false);
			java.util.List<QuestNpcEntity> spawned = overworld.getEntitiesOfClass(QuestNpcEntity.class, all, e -> true);
			for (int i = 0; i < spawned.size(); i++) {
				spawned.get(i).discard();
			}
			data.cityBuilt = prevBuilt;
			data.cityX = prevX;
			data.cityY = prevY;
			data.cityZ = prevZ;
			System.arraycopy(prevIds, 0, data.cityNpcUuids, 0, prevIds.length);
		}
		helper.succeed();
	}

	/** Etapa 5: o preço da Maki muda com o Karma e a Shoko recusa tratamento a quem é Maligno. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void karmaChangesMakiPriceAndShokoRefusesEvil(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		QuestNpcEntity shoko = null;
		try {
			com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
			d.race = com.sorcerersandcurses.logic.Origins.HUMAN;
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN, true);
			d.fame = 0;
			int katana = com.sorcerersandcurses.logic.ArsenalShop.KATANA;
			d.karma = 5;
			d.yen = 10_000;
			check(com.sorcerersandcurses.item.ArsenalEvents.buy(p, d, katana), "compra com Karma Maligno");
			check(d.yen == 10_000 - 750, "Maligno pagou +25%: " + d.yen);
			d.karma = 90;
			d.yen = 10_000;
			check(com.sorcerersandcurses.item.ArsenalEvents.buy(p, d, katana), "compra com Karma Herói");
			check(d.yen == 10_000 - 540, "Herói pagou −10%: " + d.yen);

			BlockPos base = helper.absolutePos(new BlockPos(2, 1, 2));
			p.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
			shoko = QuestWorld.spawnNpc(overworld, Quests.NPC_RCT_MASTER, base.getX() + 2.5, base.getY(), base.getZ() + 0.5);
			check(shoko != null, "Shoko existe");
			p.setHealth(4f);
			d.karma = 5;
			check(!com.sorcerersandcurses.quest.QuestEvents.handleShokoTreatment(p, d), "Shoko recusa o Maligno");
			check(p.getHealth() == 4f, "sem cura");
			d.karma = 50;
			check(com.sorcerersandcurses.quest.QuestEvents.handleShokoTreatment(p, d), "Shoko trata o Neutro");
			check(p.getHealth() == p.getMaxHealth(), "vida cheia");
		} finally {
			if (shoko != null) {
				shoko.discard();
			}
			p.server.getPlayerList().remove(p);
		}
		helper.succeed();
	}

	/** Etapa 3: os renegados só oferecem trabalho com Karma baixo, e entregar custa Karma. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void renegadesOnlyHireLowKarmaPlayers(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		try {
			com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
			d.race = com.sorcerersandcurses.logic.Origins.HUMAN;
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN, true);
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.CHAPTER_1_COMPLETED, true);
			d.karma = 70;
			com.sorcerersandcurses.quest.QuestEvents.handleNpcSideQuest(p, d, Quests.NPC_KUROGANE);
			check(d.mentorStage[com.sorcerersandcurses.logic.MentorQuests.KUROGANE_1] == 0, "Karma alto: Kurogane recusa");
			d.karma = 25;
			com.sorcerersandcurses.quest.QuestEvents.handleNpcSideQuest(p, d, Quests.NPC_KUROGANE);
			check(d.mentorStage[com.sorcerersandcurses.logic.MentorQuests.KUROGANE_1]
					== com.sorcerersandcurses.logic.MentorQuests.STAGE_ACTIVE, "Karma baixo: contrato aceito");
			for (int i = 0; i < com.sorcerersandcurses.logic.MentorQuests.GOALS[com.sorcerersandcurses.logic.MentorQuests.KUROGANE_1]; i++) {
				com.sorcerersandcurses.quest.QuestEvents.onMentorHeavyHit(p, d);
			}
			com.sorcerersandcurses.quest.QuestEvents.handleNpcSideQuest(p, d, Quests.NPC_KUROGANE);
			check(com.sorcerersandcurses.logic.MentorQuests.isDone(d, com.sorcerersandcurses.logic.MentorQuests.KUROGANE_1), "entregue");
			check(d.karma == 25 + com.sorcerersandcurses.logic.Karma.VILLAIN_SIDE_QUEST, "custou Karma: " + d.karma);
		} finally {
			p.server.getPlayerList().remove(p);
		}
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void ijichiSetsRespawnAtCityOutpostAndBack(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		boolean prevLocated = data.cityLocated;
		int prevX = data.cityX, prevY = data.cityY, prevZ = data.cityZ;
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		BlockPos base = helper.absolutePos(new BlockPos(2, 1, 2));
		p.teleportTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5);
		QuestNpcEntity ijichi = null;
		try {
			data.cityLocated = true;
			data.cityX = base.getX();
			data.cityY = base.getY();
			data.cityZ = base.getZ();
			// Sem Ijichi por perto: nada muda.
			WorldSites.ijichiService(p, 1);
			check(p.getRespawnPosition() == null, "longe do Ijichi não marca renascimento");

			ijichi = QuestWorld.spawnNpc(overworld, Quests.NPC_IJICHI, base.getX() + 2.5, base.getY() + 1, base.getZ() + 0.5);
			check(ijichi != null, "Ijichi existe");
			WorldSites.ijichiService(p, 1);
			BlockPos expected = new BlockPos(base.getX() + SiteLayout.citySpawnOffsetX(),
					base.getY() + SiteLayout.citySpawnOffsetY(), base.getZ() + SiteLayout.citySpawnOffsetZ());
			check(expected.equals(p.getRespawnPosition()) && p.isRespawnForced(), "renascimento no posto da Cidade");

			// Fora da Cidade, o mesmo botão devolve o renascimento para a Escola (spawn do mundo).
			data.cityX = base.getX() + 400;
			WorldSites.ijichiService(p, 1);
			check(p.getRespawnPosition() == null, "renascimento voltou para a Escola");
		} finally {
			if (ijichi != null) {
				ijichi.discard();
			}
			data.cityLocated = prevLocated;
			data.cityX = prevX;
			data.cityY = prevY;
			data.cityZ = prevZ;
		}
		helper.succeed();
	}

	/**
	 * Fase 5 Bloco 2: a Cidade 256×256 é construída inteira (fila de lotes) sem exceção, a reconstrução de save
	 * antigo não duplica os NPCs do posto e o chefe do Centro de Detenção (ch1_q05) aparece na arena.
	 */
	// Lote próprio (batch): muda o WorldSitesData global por vários ticks; nenhum outro teste roda junto.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200, batch = "sites_full_city")
	public void fullCityBuildsDetentionBossAndOutpostWithoutDuplicates(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		boolean prevLocated = data.cityLocated, prevBuilt = data.cityBuilt;
		int prevX = data.cityX, prevY = data.cityY, prevZ = data.cityZ, prevLayout = data.cityLayoutVersion;
		java.util.UUID[] prevIds = data.cityNpcUuids.clone();
		java.util.List<net.minecraft.world.entity.Entity> cleanup = new java.util.ArrayList<>();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		try {
			BlockPos base = helper.absolutePos(BlockPos.ZERO);
			int cx = (base.getX() & ~15) + 4000 + 7;
			int cy = 0;
			int cz = base.getZ();
			data.cityLocated = true;
			data.cityBuilt = false;
			data.cityX = cx;
			data.cityY = cy;
			data.cityZ = cz;
			java.util.Arrays.fill(data.cityNpcUuids, null);
			com.sorcerersandcurses.world.SiteBuildQueue.clear();
			// Ijichi na Escola com a Cidade ainda não construída: enfileira a obra e leva o jogador ao terminar.
			p.teleportTo(base.getX() + 0.5, base.getY() + 2, base.getZ() + 0.5);
			QuestNpcEntity schoolIjichi = QuestWorld.spawnNpc(overworld, Quests.NPC_IJICHI, base.getX() + 1.5, base.getY() + 2, base.getZ() + 0.5);
			cleanup.add(schoolIjichi);
			WorldSites.ijichiService(p, 0);
			check(com.sorcerersandcurses.world.SiteBuildQueue.isRunning(), "Ijichi enfileirou a obra da Cidade");
			com.sorcerersandcurses.world.SiteBuildQueue.flushAll(overworld);
			check(SiteLayout.insideCity(p.getBlockX(), p.getBlockZ(), cx, cz), "Ijichi levou o jogador à Cidade recém-construída");
			check(data.cityBuilt && data.cityLayoutVersion == com.sorcerersandcurses.logic.CityLayout.LAYOUT_VERSION,
					"cidade concluída na planta atual");
			check(!overworld.getBlockState(new BlockPos(cx, cy, cz)).isAir(), "asfalto no cruzamento central");
			check(overworld.getBlockState(new BlockPos(cx, cy + 1, cz + 20)).isAir(), "avenida sul livre");
			check(overworld.getBlockState(new BlockPos(cx + 30, cy - 8, cz + com.sorcerersandcurses.logic.CityLayout.RAIL_Z))
					.is(Blocks.RAIL), "trilho do metrô no túnel");
			check(overworld.getBlockState(new BlockPos(cx + 45, cy - 7, cz + 6)).isAir(), "plataforma do metrô escavada");
			check(overworld.getBlockState(new BlockPos(cx + 53, cy - 7, cz + 12)).isAir(), "escada do metrô chega à plataforma");

			// Save antigo (planta 1): marca para reconstrução e reconstrói sem duplicar o posto.
			java.util.UUID nanamiId = data.cityNpcUuids[Quests.NPC_NANAMI];
			check(nanamiId != null, "posto da Cidade colocado ao fim da obra");
			data.cityLayoutVersion = 1;
			check(WorldSites.markOldCityForRebuild(data) && !data.cityBuilt, "cidade antiga marcada para reconstrução");
			com.sorcerersandcurses.world.SiteBuildQueue.enqueueCity(overworld, data);
			com.sorcerersandcurses.world.SiteBuildQueue.flushAll(overworld);
			WorldSites.ensureCityNpcs(overworld);
			check(nanamiId.equals(data.cityNpcUuids[Quests.NPC_NANAMI]), "Nanami preservada pelo UUID");
			net.minecraft.world.phys.AABB outpost = new net.minecraft.world.phys.AABB(new BlockPos(cx, cy, cz)).inflate(130);
			for (int role : SiteLayout.CITY_NPC_ROLES) {
				int n = overworld.getEntitiesOfClass(QuestNpcEntity.class, outpost, e -> e.isAlive() && e.role() == role).size();
				check(n == 1, "exatamente 1 NPC do posto por papel (" + role + "): " + n);
				cleanup.add(overworld.getEntity(data.cityNpcUuids[role]));
			}

			// Sugestão 4: placa de direção em cada cruzamento, com o texto do ponto de referência.
			for (int[] s : com.sorcerersandcurses.logic.CityNav.SIGNS) {
				BlockPos signPos = new BlockPos(cx + s[0], cy + 1, cz + s[1]);
				check(overworld.getBlockState(signPos).is(Blocks.OAK_SIGN), "placa no cruzamento " + s[0] + "," + s[1]);
				check(overworld.getBlockEntity(signPos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign
						&& sign.getFrontText().getMessage(0, false).getContents()
						instanceof net.minecraft.network.chat.contents.TranslatableContents t
						&& t.getKey().equals("sign.sorcerers.nav.school"), "texto da placa " + s[0] + "," + s[1]);
			}
			// Etapa 2: Escola Abandonada (3 andares + ginásio) e gatilhos dos cenários fixos.
			check(overworld.getBlockState(new BlockPos(cx + CityEncounters.LADDER_X, cy + 7, cz + CityEncounters.LADDER_Z))
					.is(Blocks.LADDER), "escada de mão até o 3º andar");
			check(overworld.getBlockState(new BlockPos(cx - 98, cy + 1, cz - 44)).isAir(), "corredor do térreo livre");
			check(!overworld.getBlockState(new BlockPos(cx + CityEncounters.MAIN_X0, cy + 12, cz - 40)).isAir()
					|| !overworld.getBlockState(new BlockPos(cx + CityEncounters.MAIN_X0, cy + 11, cz - 40)).isAir(), "parede do 3º andar");
			com.sorcerersandcurses.world.CityEncounterEvents.reset();
			p.teleportTo(cx - 97 + 0.5, cy + 1, cz - 22 + 0.5);
			check(com.sorcerersandcurses.world.CityEncounterEvents.check(p, cx, cy, cz) == CityEncounters.SCHOOL_GYM, "ginásio desperta");
			check(com.sorcerersandcurses.world.CityEncounterEvents.check(p, cx, cy, cz) == -1, "recarga impede despertar de novo");
			net.minecraft.world.phys.AABB gym = new net.minecraft.world.phys.AABB(cx + CityEncounters.GYM_X0, cy - 2,
					cz + CityEncounters.GYM_Z0, cx + CityEncounters.GYM_X1 + 1, cy + 12, cz + CityEncounters.GYM_Z1 + 1);
			java.util.List<com.sorcerersandcurses.technique.CursedSpiritEntity> gymMobs = overworld.getEntitiesOfClass(
					com.sorcerersandcurses.technique.CursedSpiritEntity.class, gym, h -> h.getTags().contains(QuestWorld.ENCOUNTER_TAG));
			check(gymMobs.size() == CityEncounters.spawnCount(CityEncounters.SCHOOL_GYM), "maldições do ginásio: " + gymMobs.size());
			cleanup.addAll(gymMobs);
			p.teleportTo(cx + com.sorcerersandcurses.logic.CityLayout.SUBWAY_ARENA_X + 0.5, cy - 8,
					cz + com.sorcerersandcurses.logic.CityLayout.SUBWAY_ARENA_Z + 0.5);
			check(com.sorcerersandcurses.world.CityEncounterEvents.check(p, cx, cy, cz) == CityEncounters.SUBWAY_ARENA, "arena do metrô desperta");
			java.util.List<com.sorcerersandcurses.technique.CursedSpiritEntity> tunnelMobs = overworld.getEntitiesOfClass(
					com.sorcerersandcurses.technique.CursedSpiritEntity.class,
					new net.minecraft.world.phys.AABB(cx + 70, cy - 12, cz - 14, cx + 114, cy, cz + 14),
					h -> h.getTags().contains(QuestWorld.ENCOUNTER_TAG));
			check(tunnelMobs.size() == CityEncounters.spawnCount(CityEncounters.SUBWAY_ARENA), "maldições do túnel: " + tunnelMobs.size());
			cleanup.addAll(tunnelMobs);
			com.sorcerersandcurses.world.CityEncounterEvents.reset();

			// Etapa 3: renegados nos pontos fixos (Junpei na Escola Abandonada, Mio na plataforma do Metrô).
			net.minecraft.world.entity.Entity junpei = overworld.getEntity(data.cityNpcUuids[Quests.NPC_JUNPEI]);
			check(junpei != null && junpei.getBlockX() == cx + CityEncounters.JUNPEI_X, "Junpei no pátio da Escola Abandonada");
			net.minecraft.world.entity.Entity nezumi = overworld.getEntity(data.cityNpcUuids[Quests.NPC_NEZUMI]);
			check(nezumi != null && nezumi.getBlockY() == cy + com.sorcerersandcurses.logic.CityLayout.PLATFORM_FLOOR + 1,
					"Mio na plataforma do Metrô");

			// Ijichi do posto leva de volta à Escola (Escola de teste temporária, para não construir a real).
			boolean prevInstBuilt = data.instituteBuilt, prevInstLocated = data.instituteLocated;
			int prevIx = data.instituteX, prevIy = data.instituteY, prevIz = data.instituteZ;
			java.util.UUID[] prevInstIds = data.npcUuids.clone();
			try {
				data.instituteLocated = true;
				data.instituteBuilt = true;
				data.instituteX = cx;
				data.instituteY = cy;
				data.instituteZ = cz + 400;
				p.teleportTo(cx + 8.5, cy + 1, cz + 14.5);
				WorldSites.ijichiService(p, 0);
				check(!SiteLayout.insideCity(p.getBlockX(), p.getBlockZ(), cx, cz)
						&& SiteLayout.insideInstitute(p.getBlockX(), p.getBlockZ(), cx, cz + 400), "Ijichi do posto levou de volta à Escola");
			} finally {
				java.util.List<QuestNpcEntity> inst = overworld.getEntitiesOfClass(QuestNpcEntity.class,
						new net.minecraft.world.phys.AABB(new BlockPos(cx, cy, cz + 400)).inflate(60), e -> true);
				for (int i = 0; i < inst.size(); i++) {
					inst.get(i).discard();
				}
				data.instituteBuilt = prevInstBuilt;
				data.instituteLocated = prevInstLocated;
				data.instituteX = prevIx;
				data.instituteY = prevIy;
				data.instituteZ = prevIz;
				System.arraycopy(prevInstIds, 0, data.npcUuids, 0, prevInstIds.length);
			}

			// Centro de Detenção: a âncora do ch1_q05 é a arena e o chefe aparece nela.
			com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN, true);
			Quests.reset(d);
			p.teleportTo(cx + 0.5, cy + 1, cz + 30.5);
			check(com.sorcerersandcurses.quest.QuestEvents.start(p, d, Quests.CH1_DETENTION, true), "começa a missão do chefe");
			QuestNpcEntity megumi = QuestWorld.findNpc(p, Quests.NPC_MEGUMI);
			check(megumi != null, "Megumi chega");
			cleanup.add(megumi);
			com.sorcerersandcurses.quest.QuestEvents.talk(p, megumi);
			p.teleportTo(megumi.getX(), megumi.getY(), megumi.getZ());
			check(com.sorcerersandcurses.quest.QuestEvents.handleDialogChoice(p, d,
					com.sorcerersandcurses.logic.DialogChoices.MEGUMI_CIVILIANS, com.sorcerersandcurses.logic.DialogChoices.A),
					"escolha de Karma da Megumi");
			int arenaX = cx + com.sorcerersandcurses.logic.CityLayout.DETENTION_ARENA_X;
			int arenaZ = cz + com.sorcerersandcurses.logic.CityLayout.DETENTION_ARENA_Z;
			check(d.questAnchorSet && d.questAnchorX == arenaX && d.questAnchorZ == arenaZ, "área marcada na arena do Centro de Detenção");
			p.teleportTo(arenaX + 0.5, cy + 1, arenaZ + 0.5);
			com.sorcerersandcurses.quest.QuestEvents.periodic(p, d);
			check(Quests.objectiveType(d) == Quests.KILL, "chegou à arena");
			int r = com.sorcerersandcurses.logic.CityLayout.DETENTION_ARENA_R;
			java.util.List<com.sorcerersandcurses.technique.CursedSpiritEntity> bosses = overworld.getEntitiesOfClass(
					com.sorcerersandcurses.technique.CursedSpiritEntity.class,
					new net.minecraft.world.phys.AABB(arenaX - r, cy - 2, arenaZ - r, arenaX + r + 1, cy + 8, arenaZ + r + 1),
					h -> h.getTags().contains(QuestWorld.BOSS_TAG));
			check(bosses.size() == 1, "um chefe na arena: " + bosses.size());
			cleanup.addAll(bosses);
		} finally {
			for (int i = 0; i < cleanup.size(); i++) {
				if (cleanup.get(i) != null) {
					if (cleanup.get(i) instanceof com.sorcerersandcurses.technique.CursedSpiritEntity c) {
						QuestBossBars.untrack(c);
					}
					cleanup.get(i).discard();
				}
			}
			p.server.getPlayerList().remove(p);
			data.cityLocated = prevLocated;
			data.cityBuilt = prevBuilt;
			data.cityX = prevX;
			data.cityY = prevY;
			data.cityZ = prevZ;
			data.cityLayoutVersion = prevLayout;
			System.arraycopy(prevIds, 0, data.cityNpcUuids, 0, prevIds.length);
		}
		helper.succeed();
	}

	/** Sugestão 5: maldição de cenário abandonada (3 min sem jogador) some; a recente fica. Lote próprio: sem jogadores perto. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "sites_encounter_idle")
	public void abandonedEncounterCursesDespawn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long now = level.getGameTime();
		com.sorcerersandcurses.technique.CursedSpiritEntity old = helper.spawn(
				com.sorcerersandcurses.technique.SorcererEntities.CURSED_SPIRIT, new BlockPos(1, 2, 1));
		old.markEncounter(now - CityEncounters.IDLE_DESPAWN_TICKS - 1);
		com.sorcerersandcurses.technique.CursedSpiritEntity recent = helper.spawn(
				com.sorcerersandcurses.technique.SorcererEntities.CURSED_SPIRIT, new BlockPos(3, 2, 3));
		recent.markEncounter(now + 1000);
		check(old.encounterExpired(now) && !recent.encounterExpired(now), "abandono calculado pelo tempo de jogo");
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		old.addAdditionalSaveData(tag);
		check(tag.contains("EncounterSeen"), "marca de cenário salva no NBT");
		// Jogadores simulados de outros testes podem estar a menos de 48 blocos: a checagem vê a posição de cada
		// maldição, então as duas são afastadas (só para a conta) de qualquer jogador.
		old.setPos(old.getX() + 30000, 300, old.getZ());
		recent.setPos(recent.getX() + 30000, 300, recent.getZ());
		check(old.checkEncounterIdle(level) && old.isRemoved(), "maldição abandonada sumiu");
		check(!recent.checkEncounterIdle(level) && recent.isAlive(), "maldição recente continua");
		recent.discard();
		helper.succeed();
	}

	/** Sugestões 2 e 3: a escolha de Karma segura a conversa da história, muda o Karma e então avança o Arco do Junpei. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void dialogChoiceChangesKarmaAndAdvancesJunpeiArc(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.server.level.ServerPlayer p = helper.makeMockServerPlayerInLevel();
		BlockPos base = helper.absolutePos(new BlockPos(2, 1, 2));
		p.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
		QuestNpcEntity junpei = QuestWorld.spawnNpc(level, Quests.NPC_JUNPEI, base.getX() + 2.5, base.getY(), base.getZ() + 0.5);
		// Sem Cidade localizada nesta conta (síncrona): a próxima missão marca a área à frente em vez de enfileirar a obra.
		WorldSitesData data = WorldSitesData.get(level.getServer().overworld());
		WorldSitesData saved = data.copy();
		data.cityLocated = false;
		data.cityBuilt = false;
		try {
			com.sorcerersandcurses.logic.SorcererData d = com.sorcerersandcurses.player.SorcererAttachments.get(p);
			d.setFlag(com.sorcerersandcurses.logic.StoryFlags.ORIGIN_CHOSEN, true);
			Quests.reset(d);
			check(Quests.forceStart(d, Quests.JP_Q02), "começa jp_q02");
			int karma = d.karma;
			com.sorcerersandcurses.quest.QuestEvents.talk(p, junpei);
			check(d.quest == Quests.JP_Q02 && d.questProgress[0] == 0, "conversa segurada até escolher");
			check(!com.sorcerersandcurses.quest.QuestEvents.handleDialogChoice(p, d,
					com.sorcerersandcurses.logic.DialogChoices.KUROGANE_OFFER, 0), "escolha de outro NPC recusada");
			check(com.sorcerersandcurses.quest.QuestEvents.handleDialogChoice(p, d,
					com.sorcerersandcurses.logic.DialogChoices.JUNPEI_FIRST, com.sorcerersandcurses.logic.DialogChoices.B), "escolha aceita");
			check(d.karma == karma - 5 + com.sorcerersandcurses.logic.Karma.STORY_QUEST,
					"Karma -5 da escolha e +8 da missão: " + d.karma);
			check(Quests.isDone(d, Quests.JP_Q02), "jp_q02 concluída depois da escolha");
			check(d.quest == Quests.JP_Q03, "segue para jp_q03: " + d.quest);
			check(!com.sorcerersandcurses.quest.QuestEvents.handleDialogChoice(p, d,
					com.sorcerersandcurses.logic.DialogChoices.JUNPEI_FIRST, 0), "não escolhe duas vezes");
		} finally {
			data.copyFrom(saved);
			junpei.discard();
			p.server.getPlayerList().remove(p);
		}
		helper.succeed();
	}
}
