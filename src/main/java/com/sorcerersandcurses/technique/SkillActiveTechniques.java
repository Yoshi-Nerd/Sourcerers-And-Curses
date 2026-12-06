package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Stamina;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.PlayerSorcerer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Execução no servidor das 7 habilidades ativas das Árvores de Habilidade (Auras, Foco e Controle):
 * combate físico, mobilidade, contra-golpe, vampirismo cross-tree e pulso sensorial.
 *
 * Corpo Restringido paga Estamina nas habilidades físicas/sensoriais em vez de EA.
 * Lista reaproveitada: zero alocação de coleções por uso.
 */
public final class SkillActiveTechniques {
	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final EntityTypeTest<Entity, LivingEntity> LIVING_TEST = EntityTypeTest.forClass(LivingEntity.class);

	private SkillActiveTechniques() {}

	/** Executa uma habilidade ativa da Árvore ({@link Techniques#isSkillArt}). @return true se usada */
	public static boolean use(ServerPlayer player, SorcererData d, int tech, long now) {
		boolean restrictedPhys = d.race == Origins.RESTRICTED && Techniques.isPhysicalSkillArt(tech);
		if (restrictedPhys) {
			if (!Stamina.trySpend(d, Techniques.physicalStaminaCost(tech), now)) {
				player.displayClientMessage(Component.translatable("message.sorcerers.no_stamina"), true);
				return false;
			}
		} else {
			int cost = Techniques.cost(d, tech);
			if (d.energy < cost) {
				player.displayClientMessage(Component.translatable("message.sorcerers.no_energy",
						Component.translatable("technique.sorcerers." + Techniques.KEYS[tech])), true);
				return false;
			}
			if (!EnergyLogic.trySpend(d, cost, now)) {
				return false;
			}
		}

		float potency = Techniques.potency(Techniques.masteryLevel(d, tech)) * EnergyLogic.consumeMomentum(d);
		float atk = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
		ServerLevel level = player.serverLevel();

		return switch (tech) {
			case Techniques.AURA_SLAM -> auraSlam(player, d, level, atk, potency);
			case Techniques.CRIMSON_RUSH -> crimsonRush(player, d, level, atk, potency);
			case Techniques.SIPHON_STRIKE -> {
				d.siphonPrimedUntil = now + 80; // 4 s para acertar o soco vampírico
				TechIndicators.self(player, tech, 80);
				PlayerTechniques.fx(level, FxPayload.FIST_PRIME, player.getX(), player.getY(0.6), player.getZ());
				yield true;
			}
			case Techniques.PHANTOM_STEP -> phantomStep(player, d, level, now);
			case Techniques.KEEN_BARRAGE -> keenBarrage(player, d, level, atk, potency);
			case Techniques.FOCUSED_COUNTER -> {
				d.focusedCounterUntil = now + 40; // postura de 2 s
				TechIndicators.self(player, tech, 40);
				PlayerTechniques.fx(level, FxPayload.COUNTER_STANCE, player.getX(), player.getY(0.5), player.getZ());
				level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.65f, 1.45f);
				yield true;
			}
			case Techniques.SENSE_WAVE -> senseWave(player, d, level);
			default -> false;
		};
	}

	/** Impacto Sísmico (Auras): golpe de chão em área físico + empurrão radial + lentidão breve. */
	private static boolean auraSlam(ServerPlayer player, SorcererData d, ServerLevel level, float atk, float potency) {
		double radius = 4.5 + 0.25 * (Techniques.masteryLevel(d, Techniques.AURA_SLAM) - 1);
		float dmg = (atk * 1.15f + 4f + d.effective[Attr.FOR] * 0.22f) * potency;
		AABB box = player.getBoundingBox().inflate(radius, 2.5, radius);
		SCRATCH.clear();
		level.getEntities(LIVING_TEST, box, e -> e != player && e.isAlive() && !e.isAlliedTo(player), SCRATCH);
		boolean hitHostile = false;
		double rSq = radius * radius;
		for (int i = 0, n = SCRATCH.size(); i < n; i++) {
			LivingEntity e = SCRATCH.get(i);
			if (e.distanceToSqr(player) > rSq) {
				continue;
			}
			hurtSkill(player, d, e, dmg);
			double dx = e.getX() - player.getX();
			double dz = e.getZ() - player.getZ();
			double len = Math.max(0.1, Math.hypot(dx, dz));
			e.push(dx / len * 0.75, 0.35, dz / len * 0.75);
			e.hurtMarked = true;
			e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
			if (e instanceof Enemy) {
				hitHostile = true;
			}
		}
		SCRATCH.clear();
		PlayerTechniques.fx(level, FxPayload.AURA_SLAM, player.getX(), player.getY() + 0.15, player.getZ());
		if (hitHostile) {
			PlayerTechniques.grantMastery(player, Techniques.AURA_SLAM, Techniques.xpPerHit(Techniques.AURA_SLAM));
		}
		return true;
	}

	/** Avanço Rompedor (Auras): investida veloz para frente perfurando inimigos no caminho. */
	private static boolean crimsonRush(ServerPlayer player, SorcererData d, ServerLevel level, float atk, float potency) {
		Vec3 look = player.getLookAngle();
		Vec3 horiz = new Vec3(look.x, 0.0, look.z);
		double hLen = horiz.length();
		Vec3 dir = hLen > 1e-4 ? horiz.scale(1.0 / hLen) : Vec3.directionFromRotation(0f, player.getYRot());
		player.setDeltaMovement(dir.x * 1.65, Math.max(0.18, player.getDeltaMovement().y), dir.z * 1.65);
		player.hurtMarked = true;

		float dmg = (atk * 1.25f + 5f + d.effective[Attr.FOR] * 0.2f) * potency;
		Vec3 end = player.position().add(dir.scale(6.5));
		AABB box = player.getBoundingBox().expandTowards(dir.scale(6.5)).inflate(1.25, 1.0, 1.25);
		SCRATCH.clear();
		level.getEntities(LIVING_TEST, box, e -> e != player && e.isAlive() && !e.isAlliedTo(player), SCRATCH);
		boolean hitHostile = false;
		for (int i = 0, n = SCRATCH.size(); i < n; i++) {
			LivingEntity e = SCRATCH.get(i);
			hurtSkill(player, d, e, dmg);
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, true));
			e.push(dir.x * 0.6, 0.25, dir.z * 0.6);
			e.hurtMarked = true;
			if (e instanceof Enemy) {
				hitHostile = true;
			}
		}
		SCRATCH.clear();
		PlayerTechniques.fx(level, FxPayload.DIVERGENT, end.x, player.getY(0.6), end.z);
		if (hitHostile) {
			PlayerTechniques.grantMastery(player, Techniques.CRIMSON_RUSH, Techniques.xpPerHit(Techniques.CRIMSON_RUSH));
		}
		return true;
	}

	/** Passo Fantasma (Foco): deslocamento instantâneo de até 7 blocos com colisão segura + 6 ticks de i-frames. */
	private static boolean phantomStep(ServerPlayer player, SorcererData d, ServerLevel level, long now) {
		double maxDist = 6.5 + 0.5 * (Techniques.masteryLevel(d, Techniques.PHANTOM_STEP) - 1);
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 target = eye.add(look.scale(maxDist));
		BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 dest = hit.getType() == HitResult.Type.MISS ? target : hit.getLocation().subtract(look.scale(0.6));
		PlayerTechniques.fx(level, FxPayload.DODGE, player.getX(), player.getY(0.5), player.getZ());
		player.teleportTo(dest.x, Math.max(level.getMinBuildHeight() + 1, dest.y - 0.5), dest.z);
		player.resetFallDistance();
		d.dodgeInvulnUntil = Math.max(d.dodgeInvulnUntil, now + 6);
		Techniques.onForwardDodge(d, now); // encadeia com Investida!
		PlayerTechniques.fx(level, FxPayload.DODGE, player.getX(), player.getY(0.5), player.getZ());
		level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.55f, 1.45f);
		PlayerTechniques.grantMastery(player, Techniques.PHANTOM_STEP, Techniques.xpPerHit(Techniques.PHANTOM_STEP));
		return true;
	}

	/** Rajada de Golpes (Foco): 3 golpes rápidos de precisão no alvo à frente com chance dobrada de crítico. */
	private static boolean keenBarrage(ServerPlayer player, SorcererData d, ServerLevel level, float atk, float potency) {
		Vec3 look = player.getLookAngle();
		AABB box = player.getBoundingBox().expandTowards(look.scale(4.5)).inflate(1.2);
		SCRATCH.clear();
		level.getEntities(LIVING_TEST, box, e -> e != player && e.isAlive() && !e.isAlliedTo(player), SCRATCH);
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (int i = 0, n = SCRATCH.size(); i < n; i++) {
			LivingEntity e = SCRATCH.get(i);
			double dSq = e.distanceToSqr(player);
			if (dSq < bestDist) {
				bestDist = dSq;
				best = e;
			}
		}
		SCRATCH.clear();
		if (best == null) {
			PlayerTechniques.fx(level, FxPayload.PULSE_CAST, player.getX() + look.x * 2, player.getEyeY(), player.getZ() + look.z * 2);
			return true;
		}
		float hitDmg = (atk * 0.55f + 2.5f) * potency;
		float critChance = Math.min(0.95f, (d.critChance + 0.15f) * 2f);
		float critMult = Techniques.PER_CRIT_MULTIPLIER + d.skillBonus[SkillTree.CRIT_DAMAGE];
		for (int k = 0; k < 3; k++) {
			float dmg = player.getRandom().nextFloat() < critChance ? hitDmg * critMult : hitDmg;
			if (k == 0) {
				hurtSkill(player, d, best, dmg);
			} else {
				DelayedHits.schedule(player, best, PlayerSorcerer.now(player) + k * 3L, dmg);
			}
		}
		PlayerTechniques.fx(level, FxPayload.PARRY_PUNISH, best.getX(), best.getY(0.6), best.getZ());
		if (best instanceof Enemy) {
			PlayerTechniques.grantMastery(player, Techniques.KEEN_BARRAGE, Techniques.xpPerHit(Techniques.KEEN_BARRAGE));
		}
		return true;
	}

	/** Pulso Sensorial (Controle e Leitura): revela hostis num raio de 24 blocos com Glowing por 6 s. */
	private static boolean senseWave(ServerPlayer player, SorcererData d, ServerLevel level) {
		double radius = 24.0 + 4.0 * (Techniques.masteryLevel(d, Techniques.SENSE_WAVE) - 1);
		AABB box = player.getBoundingBox().inflate(radius, 12.0, radius);
		SCRATCH.clear();
		level.getEntities(LIVING_TEST, box, e -> e != player && e.isAlive() && e instanceof Enemy, SCRATCH);
		int count = SCRATCH.size();
		for (int i = 0; i < count; i++) {
			SCRATCH.get(i).addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
		}
		SCRATCH.clear();
		PlayerTechniques.fx(level, FxPayload.SENSE_WAVE, player.getX(), player.getY(0.5), player.getZ());
		player.displayClientMessage(Component.translatable("message.sorcerers.sense_wave_found", count), true);
		if (count > 0) {
			PlayerTechniques.grantMastery(player, Techniques.SENSE_WAVE, Techniques.xpPerHit(Techniques.SENSE_WAVE));
		}
		return true;
	}

	/**
	 * Postura de Contra-Golpe (Foco + Auras): anula golpe corpo a corpo recebido e devolve contra-ataque crítico.
	 * @return true se contra-atacou (dano recebido deve ser cancelado)
	 */
	public static boolean tryFocusedCounter(ServerPlayer victim, SorcererData d, DamageSource source, long now) {
		if (now >= d.focusedCounterUntil || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !(source.getEntity() instanceof LivingEntity attacker) || attacker == victim) {
			return false;
		}
		d.focusedCounterUntil = 0;
		float potency = Techniques.potency(Techniques.masteryLevel(d, Techniques.FOCUSED_COUNTER));
		float dmg = ((float) victim.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.8f + 5f) * potency;
		hurtSkill(victim, d, attacker, dmg);
		attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, false, true));
		attacker.knockback(0.7, victim.getX() - attacker.getX(), victim.getZ() - attacker.getZ());
		PlayerTechniques.fx(victim.serverLevel(), FxPayload.PARRY_PUNISH, attacker.getX(), attacker.getY(0.6), attacker.getZ());
		victim.serverLevel().playSound(null, victim.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.45f, 1.75f);
		victim.displayClientMessage(Component.translatable("message.sorcerers.focused_counter_hit"), true);
		if (attacker instanceof Enemy) {
			PlayerTechniques.grantMastery(victim, Techniques.FOCUSED_COUNTER, Techniques.xpPerHit(Techniques.FOCUSED_COUNTER));
		}
		return true;
	}

	/**
	 * Punho Vampírico (Auras + Reversa): no acerto corpo a corpo, cura 15% do dano e marca o alvo por 6 s.
	 */
	public static void onMeleeHit(ServerPlayer player, SorcererData d, LivingEntity target, float damage, long now) {
		if (now < d.siphonPrimedUntil) {
			d.siphonPrimedUntil = 0;
			d.siphonTargetId = target.getId();
			d.siphonMarkUntil = now + 120; // 6 s para eliminar e drenar 20% da vida máxima
			player.heal(Math.max(1f, damage * 0.15f));
			PlayerTechniques.fx(player.serverLevel(), FxPayload.SIPHON_MARK, target.getX(), target.getY(0.6), target.getZ());
			if (target instanceof Enemy) {
				PlayerTechniques.grantMastery(player, Techniques.SIPHON_STRIKE, Techniques.xpPerHit(Techniques.SIPHON_STRIKE));
			}
		}
	}

	/** Ao abater um alvo marcado pelo Punho Vampírico, suga 20% da vida máxima dele (teto 24 HP). */
	public static void onSiphonKill(ServerPlayer killer, SorcererData d, LivingEntity dead, long now) {
		if (d.siphonTargetId == dead.getId() && now < d.siphonMarkUntil) {
			d.siphonTargetId = -1;
			d.siphonMarkUntil = 0;
			float heal = Mth.clamp(dead.getMaxHealth() * 0.20f, 2f, 24f);
			killer.heal(heal);
			PlayerTechniques.fx(killer.serverLevel(), FxPayload.SIPHON_MARK, killer.getX(), killer.getY(0.7), killer.getZ());
			killer.serverLevel().playSound(null, killer.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.85f, 1.35f);
			killer.displayClientMessage(Component.translatable("message.sorcerers.siphon_heal", Math.round(heal)), true);
		}
	}

	private static void hurtSkill(ServerPlayer player, SorcererData d, LivingEntity target, float dmg) {
		d.resolvingTechnique = true;
		try {
			target.invulnerableTime = 0;
			target.hurt(player.damageSources().playerAttack(player), dmg);
		} finally {
			d.resolvingTechnique = false;
		}
	}
}
