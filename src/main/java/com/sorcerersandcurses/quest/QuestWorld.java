package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.technique.SorcererEntities;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Lado do mundo das missões: NPCs, área marcada e as maldições que aparecem nela. Tudo roda só em
 * eventos (começo de objetivo, chegada à área), nunca no tick.
 */
public final class QuestWorld {
	public static final String CURSE_TAG = "sorcerers_quest_curse";
	public static final String BOSS_TAG = "sorcerers_quest_boss";
	/** Raio de busca de um NPC já existente antes de chamar outro. */
	public static final double NPC_SEARCH = 48;

	// Chefe do Centro de Detenção (números em docs/BALANCEAMENTO.md).
	public static final double BOSS_HEALTH = 150;
	public static final double BOSS_DAMAGE = 9;
	public static final double BOSS_SCALE = 1.8;
	public static final double BOSS_KB_RESIST = 0.6;
	public static final double BOSS_SPEED = 0.26;

	private static final Component CURSE_NAME = Component.translatable("entity.sorcerers.quest_curse");
	private static final Component BOSS_NAME = Component.translatable("entity.sorcerers.quest_boss");

	private QuestWorld() {}

	/** Alvo de abate para o objetivo KILL: chefe, maldição da missão ou hostil comum. */
	public static int killTarget(LivingEntity dead) {
		Set<String> tags = dead.getTags();
		if (tags.isEmpty()) {
			return Quests.TARGET_HOSTILE;
		}
		if (tags.contains(BOSS_TAG)) {
			return Quests.TARGET_BOSS;
		}
		return tags.contains(CURSE_TAG) ? Quests.TARGET_QUEST_CURSE : Quests.TARGET_HOSTILE;
	}

	public static QuestNpcEntity findNpc(ServerPlayer p, int role) {
		List<QuestNpcEntity> found = p.serverLevel().getEntitiesOfClass(QuestNpcEntity.class,
				p.getBoundingBox().inflate(NPC_SEARCH), e -> e.role() == role);
		return found.isEmpty() ? null : found.get(0);
	}

	/** Garante que o NPC do objetivo está por perto; se não estiver, ele chega na frente do jogador. */
	public static QuestNpcEntity ensureNpc(ServerPlayer p, int role) {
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

	/** Marca a área do objetivo atual a ANCHOR_DISTANCE blocos na direção em que o jogador olha, na superfície. */
	public static void markArea(ServerPlayer p, SorcererData d) {
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		int x = Mth.floor(p.getX() - Mth.sin(yaw) * Quests.ANCHOR_DISTANCE);
		int z = Mth.floor(p.getZ() + Mth.cos(yaw) * Quests.ANCHOR_DISTANCE);
		int y = p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		Quests.setAnchor(d, x, y, z);
		p.displayClientMessage(Component.translatable("message.sorcerers.area_marked", x, y, z), false);
	}

	/** O jogador chegou à área: aparecem as maldições da missão (se houver). */
	public static void spawnAtArea(ServerPlayer p, SorcererData d, byte spawn, int count) {
		ServerLevel level = p.serverLevel();
		if (spawn == Quests.SPAWN_CURSES) {
			for (int i = 0; i < count; i++) {
				double a = i * (Math.PI * 2 / count);
				spawnCurse(level, p, d.questAnchorX + 0.5 + Math.cos(a) * 4, d.questAnchorZ + 0.5 + Math.sin(a) * 4, false);
			}
			p.displayClientMessage(Component.translatable("message.sorcerers.curses_appear"), true);
		} else if (spawn == Quests.SPAWN_BOSS) {
			spawnCurse(level, p, d.questAnchorX + 0.5, d.questAnchorZ + 0.5, true);
			p.displayClientMessage(Component.translatable("message.sorcerers.boss_appears"), true);
		}
	}

	public static Husk spawnCurse(ServerLevel level, ServerPlayer target, double x, double z, boolean boss) {
		Husk h = EntityType.HUSK.create(level);
		if (h == null) {
			return null;
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
		h.moveTo(x, y, z, level.random.nextFloat() * 360f, 0f);
		h.finalizeSpawn(level, level.getCurrentDifficultyAt(h.blockPosition()), MobSpawnType.EVENT, null);
		h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
		h.setBaby(false);
		h.setPersistenceRequired();
		h.addTag(boss ? BOSS_TAG : CURSE_TAG);
		h.setCustomName(boss ? BOSS_NAME : CURSE_NAME);
		h.setCustomNameVisible(boss);
		if (boss) {
			base(h, Attributes.MAX_HEALTH, BOSS_HEALTH);
			base(h, Attributes.ATTACK_DAMAGE, BOSS_DAMAGE);
			base(h, Attributes.SCALE, BOSS_SCALE);
			base(h, Attributes.KNOCKBACK_RESISTANCE, BOSS_KB_RESIST);
			base(h, Attributes.MOVEMENT_SPEED, BOSS_SPEED);
			h.setHealth(h.getMaxHealth());
		}
		h.setTarget(target);
		level.addFreshEntity(h);
		return h;
	}

	private static void base(LivingEntity e, Holder<Attribute> attr, double value) {
		AttributeInstance inst = e.getAttribute(attr);
		if (inst != null) {
			inst.setBaseValue(value);
		}
	}
}
