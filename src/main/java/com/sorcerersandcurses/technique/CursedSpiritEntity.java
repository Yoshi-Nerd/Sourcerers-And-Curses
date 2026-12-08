package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.logic.CityEncounters;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Espírito Amaldiçoado próprio do mod (3 variantes visuais e táticas):
 * - 0 (LESSER): Maldição Errante / Resto — ágil em corpo a corpo; nasce naturalmente na Cidade Amaldiçoada.
 * - 1 (ELITE): Maldição Marcada / Caçada — dispara rajada de energia amaldiçoada à média distância.
 * - 2 (FINGER_BEARER): Portador de Dedo — chefe com rajada telegrafada e onda de choque amaldiçoada.
 * Sem alocações por tick; ataques especiais rodam por contador simples em customServerAiStep.
 */
public final class CursedSpiritEntity extends Monster {
	public static final int VARIANT_LESSER = 0;
	public static final int VARIANT_ELITE = 1;
	public static final int VARIANT_FINGER_BEARER = 2;
	public static final int VARIANT_MAHITO = 3;
	public static final int VARIANT_HANAMI = 4;
	public static final int VARIANT_COUNT = 5;

	private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(
			CursedSpiritEntity.class, EntityDataSerializers.INT);

	private int specialCooldown = 60;
	private int telegraphTicks = 0;
	private int domainCooldown = 60;
	/** Maldição de cenário da Cidade: último tick de jogo com jogador por perto (NO_ENCOUNTER = não é de cenário). */
	private static final long NO_ENCOUNTER = Long.MIN_VALUE;
	private long encounterSeen = NO_ENCOUNTER;

	public CursedSpiritEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 8;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 24.0)
				.add(Attributes.MOVEMENT_SPEED, 0.27)
				.add(Attributes.ATTACK_DAMAGE, 4.5)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.ARMOR, 2.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(VARIANT, VARIANT_LESSER);
	}

	/** Recargas para o lock-on (Fase 6B): ticks restantes do golpe especial e do Domínio. */
	public int specialCooldownLeft() {
		return specialCooldown;
	}

	public int domainCooldownLeft() {
		return domainCooldown;
	}

	public boolean hasDomain() {
		int v = variant();
		return v == VARIANT_MAHITO || v == VARIANT_HANAMI;
	}

	public int variant() {
		return entityData.get(VARIANT);
	}

	public void setVariant(int v) {
		int clamped = Math.max(0, Math.min(VARIANT_COUNT - 1, v));
		entityData.set(VARIANT, clamped);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0f));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	/** Marca como maldição de cenário (some depois de {@link CityEncounters#IDLE_DESPAWN_TICKS} sem jogador por perto). */
	public void markEncounter(long gameTime) {
		encounterSeen = gameTime;
	}

	public boolean isEncounter() {
		return encounterSeen != NO_ENCOUNTER;
	}

	/** Maldição de cenário abandonada (vale também logo depois de recarregar o chunk). */
	public boolean encounterExpired(long gameTime) {
		return encounterSeen != NO_ENCOUNTER && CityEncounters.idleExpired(encounterSeen, gameTime);
	}

	/** Checagem de abandono (a cada {@link CityEncounters#IDLE_CHECK_TICKS}): devolve verdadeiro se sumiu. */
	public boolean checkEncounterIdle(ServerLevel s) {
		long now = s.getGameTime();
		if (s.hasNearbyAlivePlayer(getX(), getY(), getZ(), CityEncounters.IDLE_RADIUS)) {
			encounterSeen = now;
			return false;
		}
		if (CityEncounters.idleExpired(encounterSeen, now)) {
			discard();
			return true;
		}
		return false;
	}

	@Override
	protected void customServerAiStep() {
		if (encounterSeen != NO_ENCOUNTER && tickCount % CityEncounters.IDLE_CHECK_TICKS == 0
				&& level() instanceof ServerLevel s && checkEncounterIdle(s)) {
			return;
		}
		super.customServerAiStep();
		int v = variant();
		if (v == VARIANT_LESSER || !(level() instanceof ServerLevel sl)) {
			return;
		}
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
			telegraphTicks = 0;
			return;
		}
		if (domainCooldown > 0) {
			domainCooldown--;
		}
		double distSq = distanceToSqr(target);
		// Mahito expande seu Domínio (Auto-Encarnação da Perfeição) quando abaixo de 75% de vida!
		if (v == VARIANT_MAHITO && domainCooldown <= 0 && getHealth() <= getMaxHealth() * 0.75f && distSq <= 256.0) {
			tryExpandMahitoDomain(sl);
			return;
		}
		// Hanami expande seu Domínio (Jardim Brilhante) quando abaixo de 45% de vida!
		if (v == VARIANT_HANAMI && domainCooldown <= 0 && getHealth() <= getMaxHealth() * 0.45f && distSq <= 256.0) {
			tryExpandHanamiDomain(sl);
			return;
		}
		if (telegraphTicks > 0) {
			telegraphTicks--;
			if (telegraphTicks == 0) {
				unleashSpecial(sl, target, v);
			}
			return;
		}
		if (specialCooldown > 0) {
			specialCooldown--;
			return;
		}
		if (v == VARIANT_ELITE && distSq >= 25.0 && distSq <= 196.0) {
			telegraphTicks = 12;
			specialCooldown = 95;
			addEffect(new MobEffectInstance(MobEffects.GLOWING, 16, 0, false, false));
			sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.55f, 1.6f);
		} else if ((v == VARIANT_FINGER_BEARER || v == VARIANT_MAHITO || v == VARIANT_HANAMI) && distSq <= 256.0) {
			telegraphTicks = v == VARIANT_MAHITO ? 14 : (v == VARIANT_HANAMI ? 15 : com.sorcerersandcurses.logic.EnemyStats.BEARER_TELEGRAPH);
			specialCooldown = v == VARIANT_MAHITO ? com.sorcerersandcurses.logic.EnemyStats.MAHITO_SPECIAL_COOLDOWN
					: (v == VARIANT_HANAMI ? com.sorcerersandcurses.logic.EnemyStats.HANAMI_SPECIAL_COOLDOWN
							: com.sorcerersandcurses.logic.EnemyStats.BEARER_SPECIAL_COOLDOWN);
			addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
			sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 0.55f, 1.5f);
		}
	}

	/** Expande o Domínio inimigo de Hanami (abaixo de 45% HP), ativando defesa de Barreira Simples e Choque. */
	public boolean tryExpandHanamiDomain(ServerLevel sl) {
		long now = sl.getGameTime();
		ActiveDomains.Entry e = ActiveDomains.expandEntityOrTest(sl, this, Origins.DISASTER_PLANTS,
				getX(), getY(), getZ(), 16f, com.sorcerersandcurses.logic.EnemyStats.HANAMI_DOMAIN_DURATION, 6.0f,
				com.sorcerersandcurses.logic.EnemyStats.HANAMI_DOMAIN_DAMAGE, now);
		domainCooldown = com.sorcerersandcurses.logic.EnemyStats.HANAMI_DOMAIN_COOLDOWN;
		if (e == null) {
			return false;
		}
		sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.8f, 0.7f);
		Component msg = Component.translatable("message.sorcerers.hanami_domain");
		java.util.List<ServerPlayer> players = sl.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			if (p.distanceToSqr(this) <= 36.0 * 36.0) {
				p.sendSystemMessage(msg);
			}
		}
		return true;
	}

	/** Expande o Domínio inimigo de Mahito (Auto-Encarnação da Perfeição), ativando defesa de Barreira Simples e Choque. */
	public boolean tryExpandMahitoDomain(ServerLevel sl) {
		long now = sl.getGameTime();
		ActiveDomains.Entry e = ActiveDomains.expandEntityOrTest(sl, this, com.sorcerersandcurses.logic.DomainLogic.BOSS_DOMAIN_MAHITO,
				getX(), getY(), getZ(), 14f, com.sorcerersandcurses.logic.EnemyStats.MAHITO_DOMAIN_DURATION, 5.5f,
				com.sorcerersandcurses.logic.EnemyStats.MAHITO_DOMAIN_DAMAGE, now);
		domainCooldown = com.sorcerersandcurses.logic.EnemyStats.MAHITO_DOMAIN_COOLDOWN;
		if (e == null) {
			return false;
		}
		sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.75f, 0.8f);
		Component msg = Component.translatable("message.sorcerers.mahito_domain");
		java.util.List<ServerPlayer> players = sl.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			if (p.distanceToSqr(this) <= 36.0 * 36.0) {
				p.sendSystemMessage(msg);
			}
		}
		return true;
	}

	private void unleashSpecial(ServerLevel sl, LivingEntity target, int v) {
		double distSq = distanceToSqr(target);
		float atk = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
		if (v == VARIANT_HANAMI) {
			// Raízes Amaldiçoadas (curta distância: enraizamento + impacto) ou Feixe do Botão Floral (longa distância)
			if (distSq <= 42.25) {
				PlayerTechniques.fx(sl, FxPayload.AURA_SLAM, target.getX(), target.getY(0.3), target.getZ());
				sl.playSound(null, target.blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 0.95f, 0.6f);
				target.hurt(damageSources().mobAttack(this), atk * 1.25f);
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, false, true));
			} else if (distSq <= 324.0 && hasLineOfSight(target)) {
				PlayerTechniques.fx(sl, FxPayload.EXORCISE, target.getX(), target.getY(0.6), target.getZ());
				sl.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.85f, 0.7f);
				target.hurt(damageSources().indirectMagic(this, this), atk * 1.15f);
				target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, true));
			}
			return;
		}
		if (v == VARIANT_MAHITO) {
			// Transfiguração Ociosa: impacto sombrio que corrói alma (Wither I + Lentidão I)
			PlayerTechniques.fx(sl, FxPayload.EXORCISE, target.getX(), target.getY(0.6), target.getZ());
			sl.playSound(null, target.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.85f, 0.65f);
			if (distSq <= 25.0) {
				target.hurt(damageSources().mobAttack(this), atk * 1.25f);
				double dx = target.getX() - getX();
				double dz = target.getZ() - getZ();
				double len = Math.max(0.01, Math.hypot(dx, dz));
				target.push(dx / len * 0.75, 0.3, dz / len * 0.75);
				target.hurtMarked = true;
			} else if (distSq <= 289.0 && hasLineOfSight(target)) {
				target.hurt(damageSources().indirectMagic(this, this), atk * 1.05f);
			}
			target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0, false, true));
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, true));
			return;
		}
		if (v == VARIANT_FINGER_BEARER && distSq <= 20.25) {
			// Onda de choque amaldiçoada em curta distância
			PlayerTechniques.fx(sl, FxPayload.EXORCISE, getX(), getY(0.5), getZ());
			sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.7f, 1.15f);
			target.hurt(damageSources().mobAttack(this), atk * com.sorcerersandcurses.logic.EnemyStats.BEARER_WAVE_MULT);
			double dx = target.getX() - getX();
			double dz = target.getZ() - getZ();
			double len = Math.max(0.01, Math.hypot(dx, dz));
			target.push(dx / len * 0.9, 0.35, dz / len * 0.9);
			target.hurtMarked = true;
			return;
		}
		// Rajada de Energia Amaldiçoada telegrafada à distância
		if (distSq <= 289.0 && hasLineOfSight(target)) {
			float dmg = v == VARIANT_FINGER_BEARER ? atk * com.sorcerersandcurses.logic.EnemyStats.BEARER_BLAST_MULT : atk * 0.85f;
			PlayerTechniques.fx(sl, FxPayload.PULSE_HIT, target.getX(), target.getY(0.6), target.getZ());
			sl.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.8f, 0.75f);
			target.hurt(damageSources().indirectMagic(this, this), dmg);
		}
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("CurseVariant", variant());
		if (encounterSeen != NO_ENCOUNTER) {
			tag.putLong("EncounterSeen", encounterSeen);
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains("CurseVariant")) {
			setVariant(tag.getInt("CurseVariant"));
		}
		if (tag.contains("EncounterSeen")) {
			encounterSeen = tag.getLong("EncounterSeen");
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return variant() == VARIANT_FINGER_BEARER ? SoundEvents.WARDEN_AMBIENT : SoundEvents.PHANTOM_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENDERMAN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VEX_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.55f;
	}
}
