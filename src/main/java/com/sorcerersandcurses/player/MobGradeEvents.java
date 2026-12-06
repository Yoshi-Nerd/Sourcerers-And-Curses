package com.sorcerersandcurses.player;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.MobGrades;
import com.sorcerersandcurses.net.MobGradePayload;
import com.sorcerersandcurses.technique.DecoyEntity;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Atribui, aplica modificadores de atributo e sincroniza o grau de criaturas hostis.
 * Tudo por eventos (ENTITY_LOAD e START_TRACKING): zero custo no tick.
 */
public final class MobGradeEvents {
	private static final ResourceLocation MOD_HP = SorcerersMod.id("mob_grade_hp");
	private static final ResourceLocation MOD_DMG = SorcerersMod.id("mob_grade_dmg");
	private static final ResourceLocation MOD_ARMOR = SorcerersMod.id("mob_grade_armor");

	private MobGradeEvents() {}

	public static boolean eligible(Entity e) {
		return e instanceof LivingEntity living && e instanceof Enemy
				&& !(e instanceof Player)
				&& !(e instanceof TrainingDummyEntity)
				&& !(e instanceof DecoyEntity)
				&& !Summons.isTamed(living)
				&& !Summons.isCopy(living);
	}

	/** Grau salvo da entidade, ou MobGrades.NONE se não tiver. */
	public static byte get(LivingEntity e) {
		Byte g = e.getAttached(SorcererAttachments.MOB_GRADE);
		return g != null && MobGrades.valid(g) ? g : MobGrades.NONE;
	}

	/** Atribui um grau específico (ex.: chefes de história ou mobs do Mission Board). */
	public static void assign(LivingEntity e, byte grade, boolean applyStats) {
		assign(e, grade, applyStats, 1);
	}

	public static void assign(LivingEntity e, byte grade, boolean applyStats, int refPlayerLevel) {
		byte clamped = (byte) Grade.clamp(grade);
		e.setAttached(SorcererAttachments.MOB_GRADE, clamped);
		if (applyStats) {
			applyModifiers(e, clamped, refPlayerLevel);
		}
		if (e.level() instanceof ServerLevel) {
			MobGradePayload payload = new MobGradePayload(e.getId(), clamped);
			for (ServerPlayer watcher : PlayerLookup.tracking(e)) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
	}

	/** Chamado em ServerEntityEvents.ENTITY_LOAD: sorteia o grau uma única vez para novos hostis, escalado pelo jogador próximo. */
	public static void onLoad(Entity entity, ServerLevel level) {
		if (!eligible(entity)) {
			return;
		}
		LivingEntity living = (LivingEntity) entity;
		if (living.hasAttached(SorcererAttachments.MOB_GRADE)) {
			return; // já salvo com o chunk ou atribuído por QuestWorld
		}
		int refGrade = Grade.GRADE_4;
		int refLevel = 1;
		java.util.List<ServerPlayer> players = level.players();
		double bestDist = 96.0 * 96.0;
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			double d2 = p.distanceToSqr(living);
			if (d2 < bestDist) {
				bestDist = d2;
				com.sorcerersandcurses.logic.SorcererData sd = SorcererAttachments.get(p);
				refGrade = sd.grade;
				refLevel = sd.level;
			}
		}
		byte grade = MobGrades.rollNaturalForGrade(refGrade, level.random.nextInt(100));
		assign(living, grade, true, refLevel);
	}

	/** Chamado em EntityTrackingEvents.START_TRACKING: envia o grau da criatura ao jogador que passa a vê-la. */
	public static void onStartTracking(Entity tracked, ServerPlayer watcher) {
		if (!(tracked instanceof LivingEntity living)) {
			return;
		}
		byte grade = get(living);
		if (grade != MobGrades.NONE) {
			ServerPlayNetworking.send(watcher, new MobGradePayload(living.getId(), grade));
		}
	}

	private static void applyModifiers(LivingEntity e, int grade, int refPlayerLevel) {
		double hpMult = MobGrades.healthMult(grade) * MobGrades.levelHealthScale(refPlayerLevel);
		double dmgMult = MobGrades.damageMult(grade) * MobGrades.levelDamageScale(refPlayerLevel);
		setMod(e, Attributes.MAX_HEALTH, MOD_HP, hpMult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		setMod(e, Attributes.ATTACK_DAMAGE, MOD_DMG, dmgMult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		setMod(e, Attributes.ARMOR, MOD_ARMOR, MobGrades.armorBonus(grade), AttributeModifier.Operation.ADD_VALUE);
		e.setHealth(e.getMaxHealth());
	}

	private static void setMod(LivingEntity e, Holder<Attribute> attr, ResourceLocation id, double amount,
			AttributeModifier.Operation op) {
		AttributeInstance inst = e.getAttribute(attr);
		if (inst == null) {
			return;
		}
		if (Math.abs(amount) < 1e-6) {
			inst.removeModifier(id);
			return;
		}
		inst.addOrReplacePermanentModifier(new AttributeModifier(id, amount, op));
	}
}
