package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.technique.PlayerTechniques;
import java.util.UUID;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Parceiro de Sparring não-letal na Escola Jujutsu: usa a skin canônica do personagem,
 * possui golpe assinatura telegrafado próprio por personagem, não salva no mundo, não dropa itens
 * e encerra o duelo com segurança sem morte.
 */
public final class SparringEntity extends Monster {
	private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(
			SparringEntity.class, EntityDataSerializers.INT);
	private static final double MAX_RANGE_SQ = 30.0 * 30.0;

	private UUID opponentUuid;
	private int lifeTicks = 2400; // 2 minutos no máximo
	private int sigCooldown = 70;

	/** Recarga do golpe assinatura, para o lock-on (Fase 6B). */
	public int signatureCooldownLeft() {
		return sigCooldown;
	}
	private int telegraphTicks = 0;
	private boolean gojoPullToggle = false;

	public SparringEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 60.0)
				.add(Attributes.MOVEMENT_SPEED, 0.30)
				.add(Attributes.ATTACK_DAMAGE, 5.0)
				.add(Attributes.FOLLOW_RANGE, 30.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ROLE, Quests.NPC_YUJI);
	}

	public int role() {
		return entityData.get(ROLE);
	}

	public void setRole(int role) {
		int r = (role >= 0 && role < Quests.NPC_KEYS.length) ? role : Quests.NPC_YUJI;
		entityData.set(ROLE, r);
	}

	public void setOpponent(ServerPlayer player) {
		this.opponentUuid = player.getUUID();
		setTarget(player);
	}

	public boolean isOpponent(ServerPlayer player) {
		return opponentUuid != null && opponentUuid.equals(player.getUUID());
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.18, true));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		if (!(level() instanceof ServerLevel sl)) {
			return;
		}
		if (--lifeTicks <= 0 || opponentUuid == null) {
			discard();
			return;
		}
		ServerPlayer opp = sl.getServer().getPlayerList().getPlayer(opponentUuid);
		if (opp == null || !opp.isAlive() || opp.serverLevel() != sl || distanceToSqr(opp) > MAX_RANGE_SQ) {
			discard();
			return;
		}
		if (getTarget() != opp) {
			setTarget(opp);
		}
		// Golpe assinatura telegrafado de cada colega de Sparring
		if (telegraphTicks > 0) {
			telegraphTicks--;
			if (telegraphTicks == 0) {
				performSignatureMove(sl, opp);
			}
			return;
		}
		if (sigCooldown > 0) {
			sigCooldown--;
			return;
		}
		if (hasLineOfSight(opp) && distanceToSqr(opp) <= 196.0) {
			telegraphTicks = 14;
			sigCooldown = 85;
			addEffect(new MobEffectInstance(MobEffects.GLOWING, 16, 0, false, false));
			sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.45f, 1.5f);
		}
	}

	private void performSignatureMove(ServerLevel sl, ServerPlayer opp) {
		double dx = opp.getX() - getX();
		double dz = opp.getZ() - getZ();
		double dist = Math.max(0.01, Math.hypot(dx, dz));
		float atk = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);

		switch (role()) {
			case Quests.NPC_YUJI -> {
				// Punho Divergente: investida curta + impacto de energia atrasado
				setDeltaMovement(dx / dist * 0.75, 0.15, dz / dist * 0.75);
				if (dist <= 5.0) {
					opp.hurt(damageSources().mobAttack(this), atk * 1.15f);
					PlayerTechniques.fx(sl, FxPayload.DIVERGENT, opp.getX(), opp.getY(0.6), opp.getZ());
					sl.playSound(null, opp.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55f, 1.4f);
				}
			}
			case Quests.NPC_NOBARA -> {
				// Cravo Ressonante: disparo à distância (até 14 blocos)
				if (dist <= 14.0 && hasLineOfSight(opp)) {
					opp.hurt(damageSources().indirectMagic(this, this), atk * 1.05f);
					PlayerTechniques.fx(sl, FxPayload.PULSE_HIT, opp.getX(), opp.getY(0.6), opp.getZ());
					sl.playSound(null, opp.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5f, 1.6f);
				}
			}
			case Quests.NPC_MAKI -> {
				// Investida Quebra-Guarda: dash rápido com empurrão pesado
				setDeltaMovement(dx / dist * 1.05, 0.18, dz / dist * 1.05);
				PlayerTechniques.fx(sl, FxPayload.DASH_STRIKE, getX(), getY(0.5), getZ());
				if (dist <= 6.0) {
					opp.hurt(damageSources().mobAttack(this), atk * 1.1f);
					opp.push(dx / dist * 0.85, 0.28, dz / dist * 0.85);
					opp.hurtMarked = true;
				}
			}
			case Quests.NPC_MEGUMI -> {
				// Sombra Veloz: velocidade + golpe tático debilitante
				addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false));
				PlayerTechniques.fx(sl, FxPayload.DODGE, getX(), getY(0.5), getZ());
				if (dist <= 6.5) {
					opp.hurt(damageSources().mobAttack(this), atk * 0.95f);
					opp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, true));
				}
			}
			case Quests.NPC_PANDA -> {
				// Impacto do Núcleo Gorila: onda de choque em área que lança para cima
				PlayerTechniques.fx(sl, FxPayload.AURA_SLAM, getX(), getY(0.3), getZ());
				sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.7f, 0.8f);
				if (dist <= 5.5) {
					opp.hurt(damageSources().mobAttack(this), atk * 1.1f);
					opp.push(dx / dist * 0.5, 0.55, dz / dist * 0.5);
					opp.hurtMarked = true;
				}
			}
			case Quests.NPC_MENTOR -> {
				// Gojo — Alterna Atração (Azul) e Repulsão (Vermelho) do Infinito
				gojoPullToggle = !gojoPullToggle;
				double dir = gojoPullToggle ? -0.95 : 1.15;
				opp.push(dx / dist * dir, 0.35, dz / dist * dir);
				opp.hurtMarked = true;
				opp.hurt(damageSources().indirectMagic(this, this), atk * 1.0f);
				PlayerTechniques.fx(sl, gojoPullToggle ? FxPayload.PULSE_HIT : FxPayload.IMPACT,
						opp.getX(), opp.getY(0.6), opp.getZ());
				sl.playSound(null, opp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f,
						gojoPullToggle ? 1.4f : 0.75f);
			}
			case Quests.NPC_NANAMI -> {
				// Kento Nanami — Técnica da Proporção 7:3: avanço preciso + golpe crítico no ponto fraco
				setDeltaMovement(dx / dist * 0.85, 0.14, dz / dist * 0.85);
				if (dist <= 5.5) {
					opp.hurt(damageSources().mobAttack(this), atk * 1.25f);
					opp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0, false, true));
					PlayerTechniques.fx(sl, FxPayload.IMPACT, opp.getX(), opp.getY(0.6), opp.getZ());
					sl.playSound(null, opp.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.85f, 0.9f);
				}
			}
			case Quests.NPC_MIWA -> {
				// Kasumi Miwa — Novo Estilo Sombra (Saque Rápido): avanço veloz e corte certeiro
				setDeltaMovement(dx / dist * 0.95, 0.12, dz / dist * 0.95);
				PlayerTechniques.fx(sl, FxPayload.DASH_STRIKE, getX(), getY(0.5), getZ());
				if (dist <= 5.5) {
					opp.hurt(damageSources().mobAttack(this), atk * 1.1f);
					sl.playSound(null, opp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.35f);
				}
			}
			case Quests.NPC_MAI -> {
				// Mai Zenin — Disparo Amaldiçoado à distância
				if (dist <= 15.0 && hasLineOfSight(opp)) {
					opp.hurt(damageSources().indirectMagic(this, this), atk * 1.1f);
					PlayerTechniques.fx(sl, FxPayload.PULSE_HIT, opp.getX(), opp.getY(0.6), opp.getZ());
					sl.playSound(null, blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.75f, 1.4f);
				}
			}
			case Quests.NPC_KAMO -> {
				// Noritoshi Kamo — Sangue Perfurante: rajada de médio alcance com debilitação
				if (dist <= 12.0 && hasLineOfSight(opp)) {
					opp.hurt(damageSources().indirectMagic(this, this), atk * 1.15f);
					opp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0, false, true));
					PlayerTechniques.fx(sl, FxPayload.IMPACT, opp.getX(), opp.getY(0.6), opp.getZ());
					sl.playSound(null, opp.blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.75f, 0.85f);
				}
			}
			case Quests.NPC_TODO -> {
				// Aoi Todo — Boogie Woogie: palma que troca de posição com o oponente + impacto pesado!
				if (dist <= 14.0 && hasLineOfSight(opp)) {
					double sx = getX(), sy = getY(), sz = getZ();
					double ox = opp.getX(), oy = opp.getY(), oz = opp.getZ();
					teleportTo(ox, oy, oz);
					opp.teleportTo(sl, sx, sy, sz, opp.getYRot(), opp.getXRot());
					PlayerTechniques.fx(sl, FxPayload.AURA_SLAM, ox, oy + 0.5, oz);
					PlayerTechniques.fx(sl, FxPayload.PULSE_HIT, sx, sy + 0.5, sz);
					sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.9f, 1.25f);
					opp.hurt(damageSources().mobAttack(this), atk * 1.2f);
				}
			}
			default -> {
			}
		}
	}

	@Override
	protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
		// Sparring nunca dropa loot.
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.NOTE_BLOCK_BELL.value();
	}
}
