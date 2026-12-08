package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import com.sorcerersandcurses.technique.SorcererEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Lado do mundo das missões: NPCs, área marcada e as maldições que aparecem nela. Tudo roda só em
 * eventos (começo de objetivo, chegada à área), nunca no tick.
 */
public final class QuestWorld {
	public static final String CURSE_TAG = "sorcerers_quest_curse";
	public static final String BOSS_TAG = "sorcerers_quest_boss";
	public static final String MAHITO_TAG = "sorcerers_quest_mahito";
	public static final String HANAMI_TAG = "sorcerers_quest_hanami";
	public static final String BOARD_HUNT_TAG = "sorcerers_board_hunt";
	public static final String BOARD_CURSE_TAG = "sorcerers_board_curse";
	public static final String BOARD_MOD_SWIFT_TAG = "sorcerers_board_mod_swift";
	public static final String BOARD_MOD_ARMORED_TAG = "sorcerers_board_mod_armored";
	public static final String BOARD_MOD_VAMPIRIC_TAG = "sorcerers_board_mod_vampiric";
	public static final String BOARD_MOD_EXPLOSIVE_TAG = "sorcerers_board_mod_explosive";
	private static final String[] BOARD_GRADE_TAGS = {
			"sorcerers_board_g_0", "sorcerers_board_g_1", "sorcerers_board_g_2",
			"sorcerers_board_g_3", "sorcerers_board_g_4", "sorcerers_board_g_5"
	};
	/** Raio de busca de um NPC já existente antes de chamar outro. */
	public static final double NPC_SEARCH = 48;

	// Chefe do Centro de Detenção e Chefe do Capítulo 2: Mahito (números em docs/BALANCEAMENTO.md).
	// Números dos chefes em logic/EnemyStats (fonte única com o Nível Recomendado).
	public static final double BOSS_HEALTH = com.sorcerersandcurses.logic.EnemyStats.BEARER_HEALTH;
	public static final double BOSS_DAMAGE = com.sorcerersandcurses.logic.EnemyStats.BEARER_DAMAGE;
	public static final double BOSS_SCALE = 1.8;
	public static final double BOSS_KB_RESIST = 0.6;
	public static final double BOSS_SPEED = com.sorcerersandcurses.logic.EnemyStats.BEARER_SPEED;
	public static final double MAHITO_HEALTH = com.sorcerersandcurses.logic.EnemyStats.MAHITO_HEALTH;
	public static final double MAHITO_DAMAGE = com.sorcerersandcurses.logic.EnemyStats.MAHITO_DAMAGE;
	public static final double MAHITO_ARMOR = com.sorcerersandcurses.logic.EnemyStats.MAHITO_ARMOR;
	public static final double MAHITO_KB_RESIST = 0.7;
	public static final double MAHITO_SPEED = 0.30;
	// Chefe do Capítulo 3: Hanami [Grau Especial] (números em docs/BALANCEAMENTO.md).
	public static final double HANAMI_HEALTH = com.sorcerersandcurses.logic.EnemyStats.HANAMI_HEALTH;
	public static final double HANAMI_DAMAGE = com.sorcerersandcurses.logic.EnemyStats.HANAMI_DAMAGE;
	public static final double HANAMI_ARMOR = com.sorcerersandcurses.logic.EnemyStats.HANAMI_ARMOR;
	public static final double HANAMI_KB_RESIST = 0.8;
	public static final double HANAMI_SPEED = 0.28;

	private static final Component CURSE_NAME = Component.translatable("entity.sorcerers.quest_curse");
	private static final Component BOSS_NAME = Component.translatable("entity.sorcerers.quest_boss");
	private static final Component MAHITO_NAME = Component.translatable("entity.sorcerers.mahito_boss");
	private static final Component HANAMI_NAME = Component.translatable("entity.sorcerers.hanami_boss");
	private static final Component BOARD_HUNT_NAME = Component.translatable("entity.sorcerers.board_hunt");
	private static final Component BOARD_REMNANT_NAME = Component.translatable("entity.sorcerers.board_remnant");
	private static final List<Monster> REUSABLE_BOARD_MOBS = new ArrayList<>();
	private static final EntityTypeTest<net.minecraft.world.entity.Entity, Monster> MONSTER_TEST = EntityTypeTest.forClass(Monster.class);
	private static final int[] SPAWN_Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3, 4};

	private QuestWorld() {}

	/** Alvo de abate para o objetivo KILL: chefe, maldição da missão, quadro ou hostil comum. */
	public static int killTarget(LivingEntity dead) {
		Set<String> tags = dead.getTags();
		if (tags.isEmpty()) {
			return Quests.TARGET_HOSTILE;
		}
		if (tags.contains(MAHITO_TAG)) {
			return Quests.TARGET_MAHITO;
		}
		if (tags.contains(HANAMI_TAG)) {
			return Quests.TARGET_HANAMI;
		}
		if (tags.contains(BOSS_TAG)) {
			return Quests.TARGET_BOSS;
		}
		if (tags.contains(BOARD_HUNT_TAG)) {
			return Quests.TARGET_BOARD_HUNT;
		}
		if (tags.contains(BOARD_CURSE_TAG)) {
			return Quests.TARGET_BOARD_CURSE;
		}
		return tags.contains(CURSE_TAG) ? Quests.TARGET_QUEST_CURSE : Quests.TARGET_HOSTILE;
	}

	/** Verdadeiro se a entidade é maldição/chefe de missão ou do Mission Board (não bloqueada por zona segura). */
	public static boolean isMissionMob(net.minecraft.world.entity.Entity e) {
		Set<String> tags = e.getTags();
		return !tags.isEmpty() && (tags.contains(CURSE_TAG) || tags.contains(BOSS_TAG) || tags.contains(MAHITO_TAG)
				|| tags.contains(HANAMI_TAG) || tags.contains(BOARD_HUNT_TAG) || tags.contains(BOARD_CURSE_TAG));
	}

	private static boolean isBoardMob(Monster e) {
		Set<String> tags = e.getTags();
		return !tags.isEmpty() && (tags.contains(BOARD_HUNT_TAG) || tags.contains(BOARD_CURSE_TAG));
	}

	public static QuestNpcEntity findNpc(ServerPlayer p, int role) {
		List<QuestNpcEntity> found = p.serverLevel().getEntitiesOfClass(QuestNpcEntity.class,
				p.getBoundingBox().inflate(NPC_SEARCH), e -> e.role() == role);
		return found.isEmpty() ? null : found.get(0);
	}

	/**
	 * Garante o NPC do objetivo: com o Instituto construído, usa o NPC fixo na escola (nunca duplica)
	 * e informa as coordenadas se o jogador estiver longe; sem Instituto (ex.: gametest), spawna perto.
	 */
	public static QuestNpcEntity ensureNpc(ServerPlayer p, int role) {
		ServerLevel overworld = p.server.overworld();
		com.sorcerersandcurses.world.WorldSitesData sites = com.sorcerersandcurses.world.WorldSitesData.get(overworld);
		if (Quests.isRenegade(role) && sites.cityLocated) {
			// Renegados só existem no posto fixo da Cidade (Junpei na Escola Abandonada, Mio no Metrô).
			if (!sites.cityBuilt) {
				com.sorcerersandcurses.world.SiteBuildQueue.enqueueCity(overworld, sites);
			}
			QuestNpcEntity npc = com.sorcerersandcurses.world.WorldSites.ensureCityNpc(overworld, role);
			if (npc == null || p.serverLevel() != overworld || p.distanceToSqr(npc) > NPC_SEARCH * NPC_SEARCH) {
				p.displayClientMessage(Component.translatable("message.sorcerers.npc_in_city",
						Component.translatable("entity.sorcerers.npc_" + Quests.NPC_KEYS[role]),
						sites.cityX + com.sorcerersandcurses.logic.SiteLayout.cityNpcOffsetX(role),
						sites.cityY + com.sorcerersandcurses.logic.SiteLayout.cityNpcOffsetY(role),
						sites.cityZ + com.sorcerersandcurses.logic.SiteLayout.cityNpcOffsetZ(role)), false);
			}
			return npc;
		}
		if (sites.instituteBuilt) {
			QuestNpcEntity npc = com.sorcerersandcurses.world.WorldSites.ensureInstituteNpc(overworld, role);
			if (npc != null && (p.serverLevel() != overworld || p.distanceToSqr(npc) > NPC_SEARCH * NPC_SEARCH)) {
				p.displayClientMessage(Component.translatable("message.sorcerers.npc_at_institute",
						npc.getName(), npc.getBlockX(), npc.getBlockY(), npc.getBlockZ()), false);
			}
			return npc;
		}
		QuestNpcEntity npc = findNpc(p, role);
		if (npc != null) {
			return npc;
		}
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		npc = spawnNpc(p.serverLevel(), role, p.getX() - Mth.sin(yaw) * 3, p.getY(), p.getZ() + Mth.cos(yaw) * 3);
		if (npc != null) {
			p.displayClientMessage(Component.translatable("message.sorcerers.npc_arrived", npc.getName()), false);
		}
		return npc;
	}

	public static QuestNpcEntity spawnNpc(ServerLevel level, int role, double x, double y, double z) {
		QuestNpcEntity npc = SorcererEntities.QUEST_NPC.create(level);
		if (npc == null) {
			return null;
		}
		npc.setRole(role);
		npc.moveTo(x, y, z, 0f, 0f);
		level.addFreshEntity(npc);
		return npc;
	}

	private static int areaX(ServerPlayer p, float yawDeg, int distance) {
		return Mth.floor(p.getX() - Mth.sin(yawDeg * Mth.DEG_TO_RAD) * distance);
	}

	private static int areaZ(ServerPlayer p, float yawDeg, int distance) {
		return Mth.floor(p.getZ() + Mth.cos(yawDeg * Mth.DEG_TO_RAD) * distance);
	}

	/**
	 * Marca a área do objetivo atual: missões urbanas do Capítulo 1 (Missão em Dupla, Centro de Detenção e Rumores)
	 * apontam para pontos reais na Metrópole Amaldiçoada quando ela existe; demais usam 40 blocos à frente.
	 */
	public static void markArea(ServerPlayer p, SorcererData d) {
		ServerLevel overworld = p.server.overworld();
		com.sorcerersandcurses.world.WorldSitesData sites = com.sorcerersandcurses.world.WorldSitesData.get(overworld);
		if (p.serverLevel() == overworld && sites.instituteBuilt
				&& (d.quest == Quests.CH3_Q05 || d.quest == Quests.CH3_Q08 || d.quest == Quests.CH3_Q09)) {
			int ox = d.quest == Quests.CH3_Q09 ? com.sorcerersandcurses.logic.SiteLayout.CH3_HANAMI_X
					: (d.quest == Quests.CH3_Q08 ? com.sorcerersandcurses.logic.SiteLayout.CH3_INVASION_X
							: com.sorcerersandcurses.logic.SiteLayout.CH3_TOURNAMENT_X);
			int oz = d.quest == Quests.CH3_Q09 ? com.sorcerersandcurses.logic.SiteLayout.CH3_HANAMI_Z
					: (d.quest == Quests.CH3_Q08 ? com.sorcerersandcurses.logic.SiteLayout.CH3_INVASION_Z
							: com.sorcerersandcurses.logic.SiteLayout.CH3_TOURNAMENT_Z);
			int x = sites.instituteX + ox;
			int z = sites.instituteZ + oz;
			int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			Quests.setAnchor(d, x, y, z);
			p.displayClientMessage(Component.translatable("message.sorcerers.area_marked", x, y, z), false);
			return;
		}
		if (p.serverLevel() == overworld && sites.cityLocated && isCityQuest(d.quest)) {
			int x = sites.cityX + com.sorcerersandcurses.logic.SiteLayout.cityQuestOffsetX(d.quest);
			int z = sites.cityZ + com.sorcerersandcurses.logic.SiteLayout.cityQuestOffsetZ(d.quest);
			int y = sites.cityY + 1;
			if (!sites.cityBuilt) {
				com.sorcerersandcurses.world.SiteBuildQueue.enqueueCity(overworld, sites);
			}
			Quests.setAnchor(d, x, y, z);
			p.displayClientMessage(Component.translatable("message.sorcerers.area_marked_city", x, y, z), false);
			return;
		}
		int x = areaX(p, p.getYRot(), Quests.ANCHOR_DISTANCE);
		int z = areaZ(p, p.getYRot(), Quests.ANCHOR_DISTANCE);
		int y = surfaceOrCityGroundY(p.serverLevel(), sites, x, z, 3);
		Quests.setAnchor(d, x, y, z);
		p.displayClientMessage(Component.translatable("message.sorcerers.area_marked", x, y, z), false);
	}

	/** Marca a área de Caçada/Purificação do quadro, tentando ±90° se a superfície for fluido (e evitando telhados da Cidade). */
	public static void markBoardArea(ServerPlayer p, SorcererData d) {
		ServerLevel level = p.serverLevel();
		com.sorcerersandcurses.world.WorldSitesData sites = com.sorcerersandcurses.world.WorldSitesData.get(p.server.overworld());
		float baseYaw = p.getYRot();
		int chosenX = areaX(p, baseYaw, MissionBoard.ANCHOR_DISTANCE);
		int chosenZ = areaZ(p, baseYaw, MissionBoard.ANCHOR_DISTANCE);
		int chosenY = surfaceOrCityGroundY(level, sites, chosenX, chosenZ, 3);
		for (int attempt = 0; attempt < 3; attempt++) {
			float yaw = baseYaw + (attempt == 1 ? 90f : attempt == 2 ? -90f : 0f);
			int x = areaX(p, yaw, MissionBoard.ANCHOR_DISTANCE);
			int z = areaZ(p, yaw, MissionBoard.ANCHOR_DISTANCE);
			int y = surfaceOrCityGroundY(level, sites, x, z, 3);
			BlockPos below = new BlockPos(x, Math.max(level.getMinBuildHeight(), y - 1), z);
			if (level.getFluidState(below).isEmpty()) {
				chosenX = x;
				chosenY = y;
				chosenZ = z;
				break;
			}
		}
		MissionBoard.setAnchor(d, chosenX, chosenY, chosenZ);
		p.displayClientMessage(Component.translatable("message.sorcerers.area_marked", chosenX, chosenY, chosenZ), false);
	}

	/** Se o ponto cair dentro da Cidade, usa o nível térreo/rua quando caminhável em vez do telhado. */
	private static int surfaceOrCityGroundY(ServerLevel level, com.sorcerersandcurses.world.WorldSitesData sites,
			int x, int z, int clearance) {
		if (level == level.getServer().overworld() && sites.cityLocated
				&& com.sorcerersandcurses.logic.SiteLayout.insideCity(x, z, sites.cityX, sites.cityZ)) {
			int ground = sites.cityY + 1;
			if (!sites.cityBuilt || isWalkableSpot(level, x, ground, z, clearance)) {
				return ground;
			}
		}
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	private static boolean isCityQuest(int q) {
		return q == Quests.CH1_BUILDING || q == Quests.CH1_DETENTION || q == Quests.CH1_RUMORS
				|| q == Quests.CH2_Q02 || q == Quests.CH2_Q05 || q == Quests.CH2_Q08 || q == Quests.CH2_Q10
				|| q == Quests.JP_Q01 || q == Quests.JP_Q03 || q == Quests.JP_Q05;
	}

	/** O jogador chegou à área: aparecem as maldições da missão (respeitando interior de prédios). */
	public static void spawnAtArea(ServerPlayer p, SorcererData d, byte spawn, int count) {
		ServerLevel level = p.serverLevel();
		double cx = d.questAnchorX + 0.5;
		double cz = d.questAnchorZ + 0.5;
		int prefY = d.questAnchorY;
		if (spawn == Quests.SPAWN_CURSES) {
			boolean ch2 = Quests.valid(d.quest) && Quests.get(d.quest).chapter >= 2;
			int total = count;
			if (d.quest == Quests.CH3_Q08) {
				if (d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.JUNPEI_REDEEMED)) {
					p.setHealth(p.getMaxHealth());
					d.energy = d.maxEnergy;
					d.markSheetDirty();
					p.addEffect(new net.minecraft.world.effect.MobEffectInstance(
							net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 300, 0, false, true));
					p.sendSystemMessage(Component.translatable("message.sorcerers.ch3_junpei_warning"));
				} else if (d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.JUNPEI_FALLEN)) {
					total += 2;
					p.sendSystemMessage(Component.translatable("message.sorcerers.ch3_junpei_ambush"));
				}
			}
			for (int i = 0; i < total; i++) {
				double a = i * (Math.PI * 2 / total);
				CursedSpiritEntity c = spawnCurse(level, p, cx + Math.cos(a) * 4, prefY, cz + Math.sin(a) * 4, cx, cz, false);
				if (c != null && ch2) {
					boolean ch3 = Quests.isChapter3(d.quest);
					base(c, Attributes.MAX_HEALTH, ch3 ? com.sorcerersandcurses.logic.EnemyStats.CH3_WAVE_HEALTH : com.sorcerersandcurses.logic.EnemyStats.CH2_WAVE_HEALTH);
					base(c, Attributes.ATTACK_DAMAGE, ch3 ? com.sorcerersandcurses.logic.EnemyStats.CH3_WAVE_DAMAGE : com.sorcerersandcurses.logic.EnemyStats.CH2_WAVE_DAMAGE);
					base(c, Attributes.ARMOR, ch3 ? com.sorcerersandcurses.logic.EnemyStats.CH3_WAVE_ARMOR : com.sorcerersandcurses.logic.EnemyStats.CH2_WAVE_ARMOR);
					c.setHealth(c.getMaxHealth());
					com.sorcerersandcurses.player.MobGradeEvents.assign(c, ch3 && i % 3 == 0 ? Grade.GRADE_1 : Grade.GRADE_2, false);
				}
			}
			p.displayClientMessage(Component.translatable("message.sorcerers.curses_appear"), true);
		} else if (spawn == Quests.SPAWN_BOSS) {
			spawnCurse(level, p, cx, prefY, cz, cx, cz, true);
			p.displayClientMessage(Component.translatable("message.sorcerers.boss_appears"), true);
		} else if (spawn == Quests.SPAWN_GYM_BOSS) {
			spawnGymBoss(level, p, cx, prefY, cz);
			p.displayClientMessage(Component.translatable("message.sorcerers.gym_boss_appears"), true);
		} else if (spawn == Quests.SPAWN_MAHITO) {
			spawnMahito(level, p, cx, prefY, cz);
			p.displayClientMessage(Component.translatable("message.sorcerers.mahito_appears"), true);
		} else if (spawn == Quests.SPAWN_HANAMI) {
			spawnHanami(level, p, cx, prefY, cz);
			p.displayClientMessage(Component.translatable("message.sorcerers.hanami_appears"), true);
		}
	}

	/** Chefe do ginásio da Escola Abandonada (jp_q05): conta como TARGET_BOSS. Números em docs/BALANCEAMENTO.md. */
	public static final double GYM_BOSS_HEALTH = com.sorcerersandcurses.logic.EnemyStats.GYM_HEALTH;
	public static final double GYM_BOSS_DAMAGE = com.sorcerersandcurses.logic.EnemyStats.GYM_DAMAGE;
	private static final Component GYM_BOSS_NAME = Component.translatable("entity.sorcerers.quest_gym_boss");

	public static CursedSpiritEntity spawnGymBoss(ServerLevel level, ServerPlayer target, double x, int preferredY, double z) {
		CursedSpiritEntity h = spawnTagged(level, target, x, preferredY, z, x, z, 4, BOSS_TAG, GYM_BOSS_NAME, true,
				CursedSpiritEntity.VARIANT_ELITE);
		if (h == null) {
			return null;
		}
		base(h, Attributes.MAX_HEALTH, GYM_BOSS_HEALTH);
		base(h, Attributes.ATTACK_DAMAGE, GYM_BOSS_DAMAGE);
		base(h, Attributes.SCALE, BOSS_SCALE);
		base(h, Attributes.KNOCKBACK_RESISTANCE, BOSS_KB_RESIST);
		h.setHealth(h.getMaxHealth());
		com.sorcerersandcurses.player.MobGradeEvents.assign(h, Grade.GRADE_1, false);
		level.addFreshEntity(h);
		QuestBossBars.track(h);
		return h;
	}

	/** Invoca o chefe do Capítulo 2 (Mahito — Grau Especial, com Expansão de Domínio inimiga). */
	public static CursedSpiritEntity spawnMahito(ServerLevel level, ServerPlayer target, double x, int preferredY, double z) {
		CursedSpiritEntity h = spawnTagged(level, target, x, preferredY, z, x, z, 3,
				MAHITO_TAG, MAHITO_NAME, true, CursedSpiritEntity.VARIANT_MAHITO);
		if (h == null) {
			return null;
		}
		base(h, Attributes.MAX_HEALTH, MAHITO_HEALTH);
		base(h, Attributes.ATTACK_DAMAGE, MAHITO_DAMAGE);
		base(h, Attributes.ARMOR, MAHITO_ARMOR);
		base(h, Attributes.KNOCKBACK_RESISTANCE, MAHITO_KB_RESIST);
		base(h, Attributes.MOVEMENT_SPEED, MAHITO_SPEED);
		h.setHealth(h.getMaxHealth());
		com.sorcerersandcurses.player.MobGradeEvents.assign(h, Grade.SPECIAL, false);
		level.addFreshEntity(h);
		QuestBossBars.track(h);
		return h;
	}

	/** Invoca o chefe do Capítulo 3 (Hanami — Grau Especial, com Raízes, Feixe Floral e Domínio inimigo). */
	public static CursedSpiritEntity spawnHanami(ServerLevel level, ServerPlayer target, double x, int preferredY, double z) {
		CursedSpiritEntity h = spawnTagged(level, target, x, preferredY, z, x, z, 4,
				HANAMI_TAG, HANAMI_NAME, true, CursedSpiritEntity.VARIANT_HANAMI);
		if (h == null) {
			return null;
		}
		base(h, Attributes.MAX_HEALTH, HANAMI_HEALTH);
		base(h, Attributes.ATTACK_DAMAGE, HANAMI_DAMAGE);
		base(h, Attributes.ARMOR, HANAMI_ARMOR);
		base(h, Attributes.SCALE, 1.35);
		base(h, Attributes.KNOCKBACK_RESISTANCE, HANAMI_KB_RESIST);
		base(h, Attributes.MOVEMENT_SPEED, HANAMI_SPEED);
		h.setHealth(h.getMaxHealth());
		com.sorcerersandcurses.player.MobGradeEvents.assign(h, Grade.SPECIAL, false);
		level.addFreshEntity(h);
		QuestBossBars.track(h);
		return h;
	}

	public static CursedSpiritEntity spawnCurse(ServerLevel level, ServerPlayer target, double x, double z, boolean boss) {
		return spawnCurse(level, target, x, Integer.MIN_VALUE, z, x, z, boss);
	}

	public static CursedSpiritEntity spawnCurse(ServerLevel level, ServerPlayer target, double x, int preferredY, double z,
			double fallbackX, double fallbackZ, boolean boss) {
		CursedSpiritEntity h = spawnTagged(level, target, x, preferredY, z, fallbackX, fallbackZ,
				boss ? 4 : 2, boss ? BOSS_TAG : CURSE_TAG, boss ? BOSS_NAME : CURSE_NAME, boss,
				boss ? CursedSpiritEntity.VARIANT_FINGER_BEARER : CursedSpiritEntity.VARIANT_LESSER);
		if (h == null) {
			return null;
		}
		if (boss) {
			base(h, Attributes.MAX_HEALTH, BOSS_HEALTH);
			base(h, Attributes.ATTACK_DAMAGE, BOSS_DAMAGE);
			base(h, Attributes.SCALE, BOSS_SCALE);
			base(h, Attributes.KNOCKBACK_RESISTANCE, BOSS_KB_RESIST);
			base(h, Attributes.MOVEMENT_SPEED, BOSS_SPEED);
			h.setHealth(h.getMaxHealth());
		}
		com.sorcerersandcurses.player.MobGradeEvents.assign(h, boss ? Grade.GRADE_1 : Grade.GRADE_4, false);
		level.addFreshEntity(h);
		if (boss) {
			QuestBossBars.track(h);
		}
		return h;
	}

	/** Maldição de cenário fixo da Cidade (Escola Abandonada / Túnel do Metrô): conta como hostil comum. */
	public static final String ENCOUNTER_TAG = "sorcerers_encounter";

	public static CursedSpiritEntity spawnEncounter(ServerLevel level, ServerPlayer target, double x, int preferredY, double z,
			boolean boss, Component name) {
		CursedSpiritEntity h = spawnTagged(level, target, x, preferredY, z, x, z, boss ? 4 : 2, ENCOUNTER_TAG, name, boss,
				boss ? CursedSpiritEntity.VARIANT_ELITE : CursedSpiritEntity.VARIANT_LESSER);
		if (h == null) {
			return null;
		}
		base(h, Attributes.MAX_HEALTH, boss ? com.sorcerersandcurses.logic.CityEncounters.BOSS_HEALTH
				: com.sorcerersandcurses.logic.CityEncounters.MOB_HEALTH);
		base(h, Attributes.ATTACK_DAMAGE, boss ? com.sorcerersandcurses.logic.CityEncounters.BOSS_DAMAGE
				: com.sorcerersandcurses.logic.CityEncounters.MOB_DAMAGE);
		if (boss) {
			base(h, Attributes.SCALE, BOSS_SCALE);
			base(h, Attributes.KNOCKBACK_RESISTANCE, BOSS_KB_RESIST);
		}
		h.setHealth(h.getMaxHealth());
		h.markEncounter(level.getGameTime());
		com.sorcerersandcurses.player.MobGradeEvents.assign(h, boss ? Grade.GRADE_2 : Grade.GRADE_3, false);
		level.addFreshEntity(h);
		if (boss) {
			QuestBossBars.track(h);
		}
		return h;
	}

	/** Verifica se (bx, y, bz) tem piso sólido abaixo e {@code clearance} blocos livres acima (sem fluido). */
	public static boolean isWalkableSpot(ServerLevel level, int bx, int y, int bz, int clearance) {
		if (y <= level.getMinBuildHeight() + 1 || y + clearance >= level.getMaxBuildHeight()) {
			return false;
		}
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(bx, y - 1, bz);
		net.minecraft.world.level.block.state.BlockState floor = level.getBlockState(p);
		if (floor.getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) {
			return false;
		}
		for (int dy = 0; dy < clearance; dy++) {
			p.setY(y + dy);
			net.minecraft.world.level.block.state.BlockState body = level.getBlockState(p);
			if (!body.getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/** Procura um Y caminhável perto de {@code preferredY} (evita subir para telhados de prédios). */
	public static int findNearbySpawnY(ServerLevel level, int bx, int bz, int preferredY, int clearance) {
		if (preferredY <= level.getMinBuildHeight()) {
			return Integer.MIN_VALUE;
		}
		for (int i = 0; i < SPAWN_Y_OFFSETS.length; i++) {
			int y = preferredY + SPAWN_Y_OFFSETS[i];
			if (isWalkableSpot(level, bx, y, bz, clearance)) {
				return y;
			}
		}
		return Integer.MIN_VALUE;
	}

	private static CursedSpiritEntity spawnTagged(ServerLevel level, ServerPlayer target, double x, int preferredY, double z,
			double fallbackX, double fallbackZ, int clearance, String tag, Component name, boolean nameVisible, int variant) {
		CursedSpiritEntity h = SorcererEntities.CURSED_SPIRIT.create(level);
		if (h == null) {
			return null;
		}
		double sx = x;
		double sz = z;
		int y = findNearbySpawnY(level, Mth.floor(sx), Mth.floor(sz), preferredY, clearance);
		if (y == Integer.MIN_VALUE && (fallbackX != x || fallbackZ != z)) {
			// Se o ponto do anel caiu dentro de parede/pilar, recua para o centro da âncora.
			int fy = findNearbySpawnY(level, Mth.floor(fallbackX), Mth.floor(fallbackZ), preferredY, clearance);
			if (fy != Integer.MIN_VALUE) {
				sx = fallbackX;
				sz = fallbackZ;
				y = fy;
			}
		}
		if (y == Integer.MIN_VALUE) {
			y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(sx), Mth.floor(sz));
		}
		h.setVariant(variant);
		h.moveTo(sx, y, sz, level.random.nextFloat() * 360f, 0f);
		h.finalizeSpawn(level, level.getCurrentDifficultyAt(h.blockPosition()), MobSpawnType.EVENT, null);
		h.setPersistenceRequired();
		h.addTag(tag);
		h.setCustomName(name);
		h.setCustomNameVisible(nameVisible);
		h.setTarget(target);
		return h;
	}

	/** Invoca o elite da Caçada ou os restos da Purificação na âncora do quadro. countOverride <= 0 usa o total do estágio. */
	public static void spawnBoard(ServerPlayer p, SorcererData d, int countOverride) {
		if (!MissionBoard.validSlot(d.boardActive)) {
			return;
		}
		int slot = d.boardActive;
		byte type = d.boardType[slot];
		int grade = Grade.clamp(d.boardGrade[slot]);
		byte mods = d.boardMods[slot];
		ServerLevel level = p.serverLevel();
		double cx = d.boardAnchorX + 0.5;
		double cz = d.boardAnchorZ + 0.5;
		int prefY = d.boardAnchorY;
		if (type == MissionBoard.HUNT) {
			Component huntName = huntDisplayName(mods);
			CursedSpiritEntity h = spawnTagged(level, p, cx, prefY, cz, cx, cz, 3,
					BOARD_HUNT_TAG, huntName, true, CursedSpiritEntity.VARIANT_ELITE);
			if (h != null) {
				h.addTag(BOARD_GRADE_TAGS[grade]);
				base(h, Attributes.MAX_HEALTH, MissionBoard.huntHealth(grade));
				base(h, Attributes.ATTACK_DAMAGE, MissionBoard.huntDamage(grade));
				base(h, Attributes.SCALE, MissionBoard.HUNT_SCALE);
				if ((mods & MissionBoard.MOD_SWIFT) != 0) {
					h.addTag(BOARD_MOD_SWIFT_TAG);
					AttributeInstance spd = h.getAttribute(Attributes.MOVEMENT_SPEED);
					if (spd != null) {
						spd.setBaseValue(spd.getBaseValue() * MissionBoard.SWIFT_SPEED_MULT);
					}
				}
				if ((mods & MissionBoard.MOD_ARMORED) != 0) {
					h.addTag(BOARD_MOD_ARMORED_TAG);
					base(h, Attributes.ARMOR, MissionBoard.armoredArmor(grade));
					base(h, Attributes.KNOCKBACK_RESISTANCE, MissionBoard.ARMORED_KB_RESIST);
				}
				if ((mods & MissionBoard.MOD_VAMPIRIC) != 0) {
					h.addTag(BOARD_MOD_VAMPIRIC_TAG);
				}
				if ((mods & MissionBoard.MOD_EXPLOSIVE) != 0) {
					h.addTag(BOARD_MOD_EXPLOSIVE_TAG);
				}
				h.setHealth(h.getMaxHealth());
				com.sorcerersandcurses.player.MobGradeEvents.assign(h, (byte) grade, false);
				level.addFreshEntity(h);
				QuestBossBars.track(h);
			}
			if (countOverride <= 0) {
				p.displayClientMessage(Component.translatable("message.sorcerers.board_hunt_appears"), true);
			}
		} else if (type == MissionBoard.PURIFY || type == MissionBoard.BARRIER_HOLD) {
			int count = countOverride > 0 ? countOverride
					: (type == MissionBoard.BARRIER_HOLD ? Math.min(4, 2 + grade / 2)
							: MissionBoard.stageCount(type, (byte) grade, d.boardArg[slot], 1));
			for (int i = 0; i < count; i++) {
				double a = i * (Math.PI * 2 / Math.max(1, count));
				CursedSpiritEntity h = spawnTagged(level, p, cx + Math.cos(a) * 5, prefY, cz + Math.sin(a) * 5,
						cx, cz, 2, BOARD_CURSE_TAG, BOARD_REMNANT_NAME, false, CursedSpiritEntity.VARIANT_LESSER);
				if (h != null) {
					base(h, Attributes.MAX_HEALTH, MissionBoard.remnantHealth(grade));
					base(h, Attributes.ATTACK_DAMAGE, MissionBoard.remnantDamage(grade));
					h.setHealth(h.getMaxHealth());
					com.sorcerersandcurses.player.MobGradeEvents.assign(h, (byte) grade, false);
					level.addFreshEntity(h);
				}
			}
			if (countOverride <= 0) {
				p.displayClientMessage(Component.translatable(
						type == MissionBoard.BARRIER_HOLD ? "message.sorcerers.board_barrier_start" : "message.sorcerers.board_curses_appear"), true);
			}
		}
	}

	/** Conta mobs do quadro vivos perto da âncora (usa lista estática reaproveitada). */
	public static int countBoardMobs(ServerLevel level, SorcererData d) {
		if (!d.boardAnchorSet) {
			return 0;
		}
		AABB box = new AABB(d.boardAnchorX - 48, d.boardAnchorY - 16, d.boardAnchorZ - 48,
				d.boardAnchorX + 49, d.boardAnchorY + 17, d.boardAnchorZ + 49);
		REUSABLE_BOARD_MOBS.clear();
		level.getEntities(MONSTER_TEST, box, e -> e.isAlive() && isBoardMob(e), REUSABLE_BOARD_MOBS, 32);
		int count = REUSABLE_BOARD_MOBS.size();
		REUSABLE_BOARD_MOBS.clear();
		return count;
	}

	/** Remove mobs persistentes do quadro perto da âncora (ao desistir, concluir barreira ou forçar virada do dia). */
	public static void discardBoardMobs(ServerPlayer p, SorcererData d) {
		if (!d.boardAnchorSet) {
			return;
		}
		discardBoardMobsAt(p, d.boardAnchorX, d.boardAnchorY, d.boardAnchorZ);
	}

	public static void discardBoardMobsAt(ServerPlayer p, int ax, int ay, int az) {
		AABB box = new AABB(ax - 48, ay - 16, az - 48, ax + 49, ay + 17, az + 49);
		REUSABLE_BOARD_MOBS.clear();
		p.serverLevel().getEntities(MONSTER_TEST, box, e -> e.isAlive() && isBoardMob(e), REUSABLE_BOARD_MOBS, 32);
		for (int i = 0, n = REUSABLE_BOARD_MOBS.size(); i < n; i++) {
			Monster m = REUSABLE_BOARD_MOBS.get(i);
			QuestBossBars.untrack(m);
			m.discard();
		}
		REUSABLE_BOARD_MOBS.clear();
	}

	/** Modificador Vampírica: cura 25% do dano causado. Custo: um teste isEmpty em mobs comuns. */
	public static void onBoardMobDamage(LivingEntity attacker, float taken) {
		if (taken <= 0f || !attacker.isAlive()) {
			return;
		}
		Set<String> tags = attacker.getTags();
		if (!tags.isEmpty() && tags.contains(BOARD_MOD_VAMPIRIC_TAG)) {
			attacker.heal(taken * MissionBoard.VAMPIRIC_HEAL_FRAC);
		}
	}

	/** Modificador Explosiva: explode ao morrer sem quebrar blocos. */
	public static void onBoardMobDeath(LivingEntity dead) {
		Set<String> tags = dead.getTags();
		if (tags.isEmpty() || !tags.contains(BOARD_MOD_EXPLOSIVE_TAG)) {
			return;
		}
		if (!(dead.level() instanceof ServerLevel level)) {
			return;
		}
		int grade = 0;
		for (int g = 0; g < BOARD_GRADE_TAGS.length; g++) {
			if (tags.contains(BOARD_GRADE_TAGS[g])) {
				grade = g;
				break;
			}
		}
		level.explode(dead, dead.getX(), dead.getY(0.5), dead.getZ(),
				MissionBoard.explosivePower(grade), Level.ExplosionInteraction.NONE);
	}

	/** Monta o nome do elite da Caçada incluindo seus modificadores ativos (ex.: "Maldição Marcada [Veloz · Explosiva]"). */
	private static Component huntDisplayName(byte mods) {
		if (mods == 0) {
			return BOARD_HUNT_NAME;
		}
		net.minecraft.network.chat.MutableComponent full = Component.translatable("entity.sorcerers.board_hunt").append(" [");
		boolean first = true;
		for (int m = 0; m < MissionBoard.MOD_KEYS.length; m++) {
			if ((mods & (1 << m)) != 0) {
				if (!first) {
					full.append(" · ");
				}
				full.append(Component.translatable("board.sorcerers.mod." + MissionBoard.MOD_KEYS[m]));
				first = false;
			}
		}
		full.append("]");
		return full;
	}

	private static void base(LivingEntity e, Holder<Attribute> attr, double value) {
		AttributeInstance inst = e.getAttribute(attr);
		if (inst != null) {
			inst.setBaseValue(value);
		}
	}
}
