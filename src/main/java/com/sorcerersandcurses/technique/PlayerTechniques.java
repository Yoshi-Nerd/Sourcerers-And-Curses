package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Combos;
import com.sorcerersandcurses.logic.Stamina;
import com.sorcerersandcurses.net.ComboPayload;
import com.sorcerersandcurses.net.DamageNumberPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Execução das técnicas no servidor. O cliente só pede (slot, esquiva); custo, recarga e efeito
 * são decididos aqui.
 */
public final class PlayerTechniques {
	/** Raio em que os jogadores recebem o pacote de efeito visual. */
	private static final double FX_RANGE_SQ = 48 * 48;

	private PlayerTechniques() {}

	/** Tecla de slot (Z, X, C, V). */
	public static void useSlot(ServerPlayer player, SorcererData d, int slot, long now) {
		if (slot < 0 || slot >= Techniques.SLOT_COUNT) {
			return;
		}
		int tech = Techniques.slotAt(d, slot);
		if (!Techniques.valid(tech)) {
			return;
		}
		boolean restrictedPhys = d.race == com.sorcerersandcurses.logic.Origins.RESTRICTED
				&& Techniques.isPhysicalSkillArt(tech);
		if (!restrictedPhys && OriginRules.blocksTechniques(d)) {
			refuse(player, "message.sorcerers.restricted", tech);
			return;
		}
		if (!restrictedPhys && !d.hasFlag(StoryFlags.CE_UNLOCKED)) {
			refuse(player, "message.sorcerers.ce_locked", tech);
			return;
		}
		if (!Techniques.knows(d, tech)) {
			refuse(player, "message.sorcerers.not_learned", tech);
			return;
		}
		if (now < d.cooldownUntil[tech]) {
			return;
		}
		if (!restrictedPhys && d.energy < Techniques.cost(d, tech)) {
			refuse(player, "message.sorcerers.no_energy", tech);
			return;
		}
		switch (tech) {
			case Techniques.PULSE -> {
				if (!pay(d, tech, now)) {
					return;
				}
				float potency = potency(d, tech) * (1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.PULSE_DAMAGE_MULT]);
				PulseEntity.shoot(player, Techniques.pulseDamage(d, potency) * OriginRules.pulseMultiplier(d));
				fx((ServerLevel) player.level(), FxPayload.PULSE_CAST, player.getX(), player.getEyeY() - 0.2, player.getZ());
			}
			case Techniques.DIVERGENT_FIST -> {
				if (now < d.fistPrimedUntil || !pay(d, tech, now)) {
					return;
				}
				d.fistPotency = potency(d, tech);
				d.fistPrimedUntil = now + Techniques.FIST_PRIME_TICKS;
				TechIndicators.self(player, tech, Techniques.FIST_PRIME_TICKS);
				fx((ServerLevel) player.level(), FxPayload.FIST_PRIME, player.getX(), player.getY(0.6), player.getZ());
			}
			case Techniques.SIMPLE_DOMAIN -> {
				if (!ApexTechniques.activateSimpleDomain(player, d, now)) {
					return;
				}
			}
			default -> {
				if (Techniques.isSkillArt(tech)) {
					if (!SkillActiveTechniques.use(player, d, tech, now)) {
						return;
					}
				} else if (!Techniques.isInnate(tech) || !InnateTechniques.use(player, d, tech, now)) {
					return;
				}
			}
		}
		startCooldown(d, tech, now);
		// Fase 6B Etapa 3: animação de corpo + VFX em camadas no tick do impacto da animação.
		boolean innateCast = Techniques.isInnate(tech);
		int family = innateCast ? Techniques.family(tech) : -1;
		byte anim = tech == Techniques.DIVERGENT_FIST ? com.sorcerersandcurses.logic.AnimTiming.CHARGE
				: innateCast ? com.sorcerersandcurses.logic.AnimTiming.sealFor(family) : com.sorcerersandcurses.logic.AnimTiming.CAST;
		com.sorcerersandcurses.player.PlayerAnims.play(player, d, anim, now);
		com.sorcerersandcurses.player.Vfx.atHands(player, innateCast ? com.sorcerersandcurses.net.VfxPayload.SEAL
				: com.sorcerersandcurses.net.VfxPayload.CAST, family,
				tech == Techniques.DIVERGENT_FIST ? 2 : com.sorcerersandcurses.logic.AnimTiming.IMPACT[anim], 1f);
		com.sorcerersandcurses.quest.QuestEvents.event(player, com.sorcerersandcurses.logic.Quests.TECHNIQUE, tech);
		com.sorcerersandcurses.quest.QuestEvents.onMentorTechnique(player, d);
	}

	/** Aviso na barra de ação quando uma técnica é recusada (só ao apertar a tecla). */
	private static void refuse(ServerPlayer player, String key, int tech) {
		player.displayClientMessage(Component.translatable(key,
				Component.translatable("technique.sorcerers." + Techniques.KEYS[tech])), true);
	}

	private static boolean pay(SorcererData d, int tech, long now) {
		return EnergyLogic.trySpend(d, Techniques.cost(d, tech), now);
	}

	/** Maestria × Ímpeto (o Ímpeto cheio é consumido aqui). */
	private static float potency(SorcererData d, int tech) {
		return Techniques.potency(Techniques.masteryLevel(d, tech)) * EnergyLogic.consumeMomentum(d);
	}

	private static void startCooldown(SorcererData d, int tech, long now) {
		d.cooldownUntil[tech] = now + Techniques.cooldown(d, tech);
		d.techDirty = true;
	}

	/** Esquiva Amaldiçoada. O impulso é aplicado no cliente (o movimento do jogador é dele); aqui valem recarga e i-frames. */
	public static void dodge(ServerPlayer player, SorcererData d, long now) {
		dodge(player, d, now, false);
	}

	/** {@code forward}: esquiva para frente, que abre a janela do golpe de investida. */
	public static void dodge(ServerPlayer player, SorcererData d, long now, boolean forward) {
		// 2 ticks de folga: o cliente prevê a recarga e o pacote chega com atraso.
		if (now < d.cooldownUntil[Techniques.DODGE] - 2 || player.isSpectator()) {
			// Recusada: reenviar as recargas corrige a previsão do cliente.
			d.techDirty = true;
			return;
		}
		int dodgeCost = Math.round(Stamina.DODGE_COST * com.sorcerersandcurses.logic.Origins.clanDodgeStaminaMultiplier(d));
		if (!Stamina.trySpend(d, dodgeCost, now)) {
			d.techDirty = true; // corrige a previsão de recarga do cliente
			player.displayClientMessage(Component.translatable("message.sorcerers.no_stamina"), true);
			return;
		}
		d.dodgeInvulnUntil = now + Techniques.DODGE_IFRAMES;
		d.dodgeRewarded = false;
		if (forward) {
			Techniques.onForwardDodge(d, now);
		}
		if (d.concentrating) {
			PlayerSorcerer.setConcentrating(player, d, false);
		}
		startCooldown(d, Techniques.DODGE, now);
		fx((ServerLevel) player.level(), FxPayload.DODGE, player.getX(), player.getY() + 0.1, player.getZ());
		com.sorcerersandcurses.player.PlayerAnims.play(player, d, com.sorcerersandcurses.logic.AnimTiming.DODGE, now);
		com.sorcerersandcurses.player.Vfx.onBody(player, com.sorcerersandcurses.net.VfxPayload.DODGE, d.innate, 0, 1f);
		OriginRules.onDodge(player, d, now);
	}

	/**
	 * Dano recebido durante os i-frames da esquiva é anulado. Dano que ignora invulnerabilidade
	 * (/kill, vazio) passa.
	 * @return true se o dano deve ser cancelado
	 */
	public static boolean dodged(ServerPlayer player, SorcererData d, DamageSource source, long now) {
		if (now >= d.dodgeInvulnUntil || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		if (!d.dodgeRewarded && source.getEntity() instanceof Enemy) {
			d.dodgeRewarded = true;
			grantMastery(player, Techniques.DODGE, Techniques.xpPerHit(Techniques.DODGE));
			com.sorcerersandcurses.quest.QuestEvents.onMentorDodge(player, d);
		}
		return true;
	}

	/**
	 * Golpe corpo a corpo do jogador, antes do dano (AttackEntityCallback).
	 * Decide o Impacto Ressonante e solta o Punho Divergente preparado.
	 */
	public static void onMeleeAttack(ServerPlayer player, SorcererData d, Entity target, long now) {
		if (!(target instanceof LivingEntity living) || !living.isAlive()) {
			return;
		}
		boolean impact = Techniques.tryImpact(d, now);
		if (impact) {
			d.techDirty = true;
			if (target instanceof Enemy) {
				grantMastery(player, Techniques.REINFORCE, Techniques.IMPACT_MASTERY_XP);
				com.sorcerersandcurses.quest.QuestEvents.onMentorImpact(player, d);
			}
			fx((ServerLevel) player.level(), FxPayload.IMPACT, target.getX(), target.getY(0.6), target.getZ());
			// Hit-stop: o alvo congela por um instante; o tremor de câmera vai só para quem bateu.
			living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Techniques.IMPACT_HITSTOP_TICKS, 9, false, false));
			ServerPlayNetworking.send(player, new FxPayload(FxPayload.SHAKE, 1.4f, 0f, 0f));
		}
		// Combo: golpe leve (soco) ou forte (botão do meio).
		registerComboHit(player, d, living, now);
		// Sementes de Ferro e efeito da ferramenta amaldiçoada.
		OriginRules.onMeleeAttack(player, d, living, now);
		// Investida: golpe logo depois de uma esquiva para frente. O bônus entra no mixin de dano.
		if (Techniques.tryDashStrike(d, now)) {
			double dx = target.getX() - player.getX();
			double dz = target.getZ() - player.getZ();
			double len = Math.sqrt(dx * dx + dz * dz);
			if (len > 1e-4) {
				// Empurrão extra na direção do golpe, além do knockback normal.
				living.push(dx / len * 0.6, 0.25, dz / len * 0.6);
				living.hurtMarked = true;
			}
			if (target instanceof Enemy) {
				grantMastery(player, Techniques.DODGE, Techniques.DASH_STRIKE_MASTERY_XP);
			}
			fx((ServerLevel) player.level(), FxPayload.DASH_STRIKE, target.getX(), target.getY(0.5), target.getZ());
		}
		if (now < d.fistPrimedUntil) {
			d.fistPrimedUntil = 0;
			float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * com.sorcerersandcurses.logic.TechniqueDamage.fistRatio(d) * d.fistPotency;
			if (impact) {
				damage *= Techniques.IMPACT_MULTIPLIER; // a energia atrasada também ressoa
			}
			DelayedHits.schedule(player, living, now + Techniques.FIST_DELAY_TICKS, damage);
		}
	}

	/** Segundo impacto do Punho Divergente. */
	public static void resolveDivergent(ServerPlayer player, LivingEntity target, float damage) {
		target.invulnerableTime = 0; // é um golpe novo, não o mesmo punho
		SorcererData d = SorcererAttachments.get(player);
		d.resolvingTechnique = true;
		boolean hurt;
		try {
			hurt = target.hurt(player.damageSources().playerAttack(player), damage);
		} finally {
			d.resolvingTechnique = false;
		}
		if (hurt) {
			TechIndicators.hit(player, target, Techniques.DIVERGENT_FIST);
			double dx = player.getX() - target.getX();
			double dz = player.getZ() - target.getZ();
			target.knockback(0.5, dx, dz);
			if (target instanceof Enemy) {
				grantMastery(player, Techniques.DIVERGENT_FIST, Techniques.xpPerHit(Techniques.DIVERGENT_FIST));
			}
		}
		fx((ServerLevel) target.level(), FxPayload.DIVERGENT, target.getX(), target.getY(0.6), target.getZ());
		com.sorcerersandcurses.player.Vfx.onTarget(player, target, com.sorcerersandcurses.net.VfxPayload.DIVERGENT, -1, 1f);
	}

	/**
	 * Multiplicador de um golpe corpo a corpo (chamado no mixin de dano):
	 * Impacto Ressonante (2,5×) ou crítico de Percepção (1,5×).
	 */
	public static float meleeMultiplier(ServerPlayer player, SorcererData d, Entity target) {
		long now = PlayerSorcerer.now(player);
		float dash = Techniques.consumeDashStrike(d, now)
				? Techniques.DASH_STRIKE_BONUS * (1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.DASH_DAMAGE]) : 0f;
		if (dash > 0f) {
			d.hitStyle = DamageNumberPayload.HEAVY;
		}
		if (Techniques.consumeImpact(d, now)) {
			d.hitStyle = DamageNumberPayload.IMPACT;
			return Techniques.IMPACT_MULTIPLIER * (1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.IMPACT_MULT]) + dash;
		}
		if (d.critChance > 0f && player.getRandom().nextFloat() < d.critChance) {
			player.crit(target);
			d.hitStyle = DamageNumberPayload.CRIT;
			return (Techniques.PER_CRIT_MULTIPLIER + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.CRIT_DAMAGE]) + dash;
		}
		return 1f + dash;
	}

	/**
	 * Dano final de um golpe corpo a corpo do jogador (mixin em LivingEntity.hurt): Impacto, crítico,
	 * investida, punição de aparada e combo; depois paga a estamina (sem estamina, o golpe sai fraco).
	 * Guarda o estilo para o número de dano.
	 */
	public static float modifyMeleeDamage(ServerPlayer player, SorcererData d, LivingEntity target, float amount) {
		if (d.resolvingTechnique) {
			return amount; // segundo impacto do Punho: já calculado, sem estamina
		}
		long now = PlayerSorcerer.now(player);
		d.hitStyle = d.resolvingHeavy ? DamageNumberPayload.HEAVY : DamageNumberPayload.NORMAL;
		float mult = meleeMultiplier(player, d, target);
		if (d.resolvingHeavy) {
			mult *= 1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.HEAVY_DAMAGE];
		}
		if (d.reinforcing) {
			mult *= 1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.REINFORCE_MELEE];
		}
		if (Techniques.consumeParryPunish(d, target.getId(), now)) {
			mult *= Techniques.PARRY_PUNISH_MULTIPLIER * (1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.PARRY_PUNISH]);
			if (d.hitStyle != DamageNumberPayload.IMPACT) {
				d.hitStyle = DamageNumberPayload.HEAVY;
			}
			fx(player.serverLevel(), FxPayload.PARRY_PUNISH, target.getX(), target.getY(0.6), target.getZ());
		}
		if (d.pendingComboTick == now && d.pendingCombo >= 0) {
			mult *= Combos.multiplier(d.pendingCombo) * (1f + d.skillBonus[com.sorcerersandcurses.logic.SkillTree.COMBO_DAMAGE]);
			d.pendingCombo = -1;
			if (d.hitStyle != DamageNumberPayload.IMPACT) {
				d.hitStyle = DamageNumberPayload.HEAVY;
			}
		}
		// Raça, clã, classe e ferramenta (Fase 3).
		mult *= OriginRules.meleeMultiplier(player, d, target, now);
		float damage = amount * mult + OriginRules.meleeFlatBonus(player, d, target, now);
		float paid = Stamina.payMelee(d, damage, d.resolvingHeavy, now);
		if (paid < 1f) {
			damage *= paid;
			d.hitStyle = DamageNumberPayload.WEAK;
		}
		d.hitStyleTick = now;
		SkillActiveTechniques.onMeleeHit(player, d, target, damage, now);
		return damage;
	}

	/** Registra o golpe no combo, aplica os efeitos do combo fechado e manda o estado para a HUD. */
	private static void registerComboHit(ServerPlayer player, SorcererData d, LivingEntity target, long now) {
		int fired = Combos.registerHit(d, d.resolvingHeavy ? Combos.HEAVY : Combos.LIGHT, now);
		if (fired >= 0) {
			d.pendingCombo = fired;
			d.pendingComboTick = now;
			switch (fired) {
				case Combos.HAMMER -> {
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Combos.HAMMER_STUN_TICKS, 4, false, false));
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Combos.HAMMER_STUN_TICKS, 9, false, false));
				}
				case Combos.FLOW -> d.stamina = Math.min(d.maxStamina, d.stamina + Combos.FLOW_STAMINA_REFUND);
				case Combos.RISING -> {
					target.push(0, Combos.RISING_LAUNCH, 0);
					target.hurtMarked = true;
				}
				default -> {
				}
			}
			fx(player.serverLevel(), FxPayload.COMBO_FINISH, target.getX(), target.getY(0.6), target.getZ());
			d.comboFxTick = now;
			com.sorcerersandcurses.player.Vfx.onTarget(player, target, com.sorcerersandcurses.net.VfxPayload.COMBO_FINISH, -1, 1f);
			if (target instanceof Enemy) {
				com.sorcerersandcurses.quest.QuestEvents.onMentorCombo(player, d);
			}
		}
		com.sorcerersandcurses.player.PlayerAnims.play(player, d,
				com.sorcerersandcurses.logic.AnimTiming.comboHit(Math.max(0, d.comboLen - 1), d.resolvingHeavy, fired >= 0), now);
		ServerPlayNetworking.send(player, new ComboPayload((byte) d.comboSeq, (byte) d.comboLen, (byte) fired,
				(short) Math.min(Short.MAX_VALUE, d.comboHits)));
	}

	// ---------- Ataque forte ----------

	/** Botão do meio: começa a preparação do ataque forte. */
	public static void startHeavy(ServerPlayer player, SorcererData d, long now) {
		if (d.heavyCharging() || d.blocking || now < d.heavyCooldownUntil || player.isSpectator()) {
			return;
		}
		if (d.stamina < Stamina.HEAVY_EXTRA) {
			player.displayClientMessage(Component.translatable("message.sorcerers.no_stamina"), true);
			return;
		}
		if (!HeavyAttacks.add(player)) {
			return;
		}
		d.heavyDueTick = now + Techniques.HEAVY_WINDUP;
		com.sorcerersandcurses.player.PlayerAnims.play(player, d, com.sorcerersandcurses.net.AnimPayload.CHARGE, now);
		PlayerSorcerer.setHeavySlow(player, true);
		if (d.concentrating) {
			PlayerSorcerer.setConcentrating(player, d, false);
		}
	}

	/** Fim da preparação: golpeia o que estiver na mira (alcance de ataque + 0,5). */
	public static void resolveHeavy(ServerPlayer player, SorcererData d, long now) {
		d.heavyDueTick = -1;
		d.heavyCooldownUntil = now + Techniques.HEAVY_COOLDOWN;
		PlayerSorcerer.setHeavySlow(player, false);
		if (!player.isAlive()) {
			return;
		}
		player.swing(InteractionHand.MAIN_HAND, true);
		double reach = player.entityInteractionRange() + Techniques.HEAVY_EXTRA_REACH;
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = eye.add(look.x * reach, look.y * reach, look.z * reach);
		AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, box,
				e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.isPickable());
		if (hit == null || !(hit.getEntity() instanceof LivingEntity target)
				|| !player.hasLineOfSight(target)) {
			fx(player.serverLevel(), FxPayload.HEAVY_HIT, end.x, end.y, end.z);
			return;
		}
		float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * Techniques.HEAVY_MULTIPLIER;
		d.resolvingHeavy = true;
		try {
			onMeleeAttack(player, d, target, now);
			target.invulnerableTime = 0; // golpe novo, mesmo logo depois de um soco
			if (target.hurt(player.damageSources().playerAttack(player), damage)) {
				double dx = target.getX() - player.getX();
				double dz = target.getZ() - player.getZ();
				target.knockback(0.9, -dx, -dz);
				if (target instanceof Enemy) {
					com.sorcerersandcurses.quest.QuestEvents.onMentorHeavyHit(player, d);
				}
			}
		} finally {
			d.resolvingHeavy = false;
		}
		player.resetAttackStrengthTicker();
		fx(player.serverLevel(), FxPayload.HEAVY_HIT, target.getX(), target.getY(0.5), target.getZ());
	}

	// ---------- Aparada ----------

	/** Golpe vindo de {@code from} está na frente do jogador? (~80° para cada lado) */
	private static boolean frontal(ServerPlayer player, Vec3 from) {
		double dx = from.x - player.getX();
		double dz = from.z - player.getZ();
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1e-4) {
			return true;
		}
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		return (dx * -Mth.sin(yaw) + dz * Mth.cos(yaw)) / len >= Techniques.BLOCK_FRONT_DOT;
	}

	/**
	 * Aparada: golpe corpo a corpo de frente nos primeiros ticks do bloqueio. O dano é anulado, o atacante
	 * perde a guarda (lento e sem força por 1,5 s) e o próximo golpe do jogador nele causa ×1,5.
	 * @return true se aparou (o dano deve ser cancelado)
	 */
	public static boolean tryParry(ServerPlayer player, SorcererData d, DamageSource source, long now) {
		if (!Techniques.canParry(d, now) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker
				|| attacker == player || !frontal(player, attacker.position())) {
			return false;
		}
		Techniques.onParry(d, attacker.getId(), now);
		float stamRefund = d.skillBonus[com.sorcerersandcurses.logic.SkillTree.PARRY_STAMINA_REFUND];
		if (stamRefund > 0f) {
			d.stamina = Math.min(d.maxStamina, d.stamina + Math.round(d.maxStamina * stamRefund));
		}
		attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Techniques.STAGGER_TICKS, 4, false, true));
		attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Techniques.STAGGER_TICKS, 9, false, true));
		attacker.knockback(0.6, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
		fx(player.serverLevel(), FxPayload.PARRY, attacker.getX(), attacker.getY(0.6), attacker.getZ());
		player.displayClientMessage(Component.translatable("message.sorcerers.parry"), true);
		com.sorcerersandcurses.quest.QuestEvents.onMentorParry(player, d);
		return true;
	}

	/**
	 * Bloqueio: multiplicador do dano recebido (chamado no mixin de dano do jogador).
	 * Só golpes de frente com entidade de origem; custa um pouco de EA quando ela está desperta.
	 */
	public static float blockMultiplier(ServerPlayer player, SorcererData d, DamageSource source) {
		return blockMultiplier(player, d, source, 0f);
	}

	public static float blockMultiplier(ServerPlayer player, SorcererData d, DamageSource source, float incoming) {
		if (!d.blocking || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == null) {
			return 1f;
		}
		Vec3 from = source.getSourcePosition();
		if (from == null) {
			return 1f;
		}
		double dx = from.x - player.getX();
		double dz = from.z - player.getZ();
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len > 1e-4) {
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			double lookX = -Mth.sin(yaw);
			double lookZ = Mth.cos(yaw);
			if ((dx * lookX + dz * lookZ) / len < Techniques.BLOCK_FRONT_DOT) {
				return 1f; // pelas costas ou de lado: não bloqueia
			}
		}
		long now = PlayerSorcerer.now(player);
		float reduction = OriginRules.blockReduction(d, Techniques.blockReduction(d.effective[Attr.RES]));
		if (d.hasFlag(StoryFlags.CE_UNLOCKED) && !OriginRules.freeBlock(d) && !EnergyLogic.trySpend(d, Techniques.BLOCK_HIT_COST, now)) {
			reduction *= 0.5f; // sem EA para firmar a guarda
		}
		// Cada golpe bloqueado gasta estamina; se zerar, a guarda quebra (este golpe ainda é reduzido).
		if (Stamina.blockHit(d, incoming, now)) {
			PlayerSorcerer.onGuardBreak(player, d);
		}
		fx(player.serverLevel(), FxPayload.BLOCK_HIT, player.getX(), player.getY(0.7), player.getZ());
		com.sorcerersandcurses.quest.QuestEvents.event(player, com.sorcerersandcurses.logic.Quests.BLOCK, com.sorcerersandcurses.logic.Quests.ANY);
		com.sorcerersandcurses.quest.QuestEvents.onMentorBlock(player, d);
		return 1f - reduction;
	}

	public static final float PVP_SPARRING_XP_MULT = 1.5f;

	/** Acerto útil de uma técnica: soma maestria/nível com multiplicador de PvP/Sparring quando aplicável. */
	public static void grantMastery(ServerPlayer player, int tech, int xp, boolean pvpOrSparring) {
		grantMastery(player, tech, pvpOrSparring ? Math.max(1, Math.round(xp * PVP_SPARRING_XP_MULT)) : xp);
	}

	/** Acerto útil de uma técnica: soma maestria e avisa quando sobe de nível. */
	public static void grantMastery(ServerPlayer player, int tech, int xp) {
		SorcererData d = SorcererAttachments.get(player);
		if (tech == Techniques.REVERSE_TECHNIQUE) {
			com.sorcerersandcurses.player.SorcererAdvancements.grant(player, com.sorcerersandcurses.player.SorcererAdvancements.FIRST_RCT_HEAL);
		} else if (tech == Techniques.DOMAIN_EXPANSION) {
			com.sorcerersandcurses.player.SorcererAdvancements.grant(player, com.sorcerersandcurses.player.SorcererAdvancements.FIRST_DOMAIN);
		}
		int scaled = Math.max(1, Math.round(xp * com.sorcerersandcurses.logic.Karma.xpMult(d)));
		int newLevel = Techniques.addMasteryXp(d, tech, scaled);
		if (newLevel == 0) {
			return;
		}
		if (tech == Techniques.REINFORCE) {
			PlayerSorcerer.refreshReinforceModifier(player, d);
			d.markAttributesDirty(); // pontos do reforço sobem com a maestria
			PlayerSorcerer.applyDerived(player, d);
		}
		if (Techniques.isInnate(tech)) {
			int fam = Techniques.family(tech);
			player.displayClientMessage(Component.translatable("message.sorcerers.tech_level_up",
					Component.translatable("innate.sorcerers." + com.sorcerersandcurses.logic.Origins.innateKey(fam)),
					newLevel), true);
			player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
			ServerPlayNetworking.send(player, new com.sorcerersandcurses.net.BannerPayload(
					com.sorcerersandcurses.net.BannerPayload.MASTERY_UP, tech, newLevel));
			return;
		}
		player.displayClientMessage(Component.translatable("message.sorcerers.mastery_up",
				Component.translatable("technique.sorcerers." + Techniques.KEYS[tech]), Techniques.ROMAN[newLevel - 1]), true);
		player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
		ServerPlayNetworking.send(player, new com.sorcerersandcurses.net.BannerPayload(
				com.sorcerersandcurses.net.BannerPayload.MASTERY_UP, tech, newLevel));
	}

	/**
	 * Maestria geral da técnica inata subiu: as habilidades recém-descobertas vão sozinhas para um slot
	 * vazio, com mensagem no chat e flash no HUD.
	 */
	public static void discover(ServerPlayer player, SorcererData d) {
		if (d.innate < 0) {
			return;
		}
		for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
			int t = Techniques.innateTech(d.innate, a);
			if (!Techniques.knows(d, t)) {
				continue;
			}
			boolean slotted = false;
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				slotted |= d.slots[s] == t;
			}
			// Só as do nível que acabou de subir: as antigas o jogador pode ter tirado de propósito.
			if (slotted || Techniques.unlockLevel(a) != Techniques.masteryLevel(d, t)) {
				continue;
			}
			for (int s = 0; s < Techniques.SLOT_COUNT; s++) {
				if (d.slots[s] == Techniques.NONE) {
					d.slots[s] = (byte) t;
					d.techDirty = true;
					break;
				}
			}
			player.sendSystemMessage(Component.translatable("message.sorcerers.discovered",
					Techniques.ROMAN[Techniques.unlockLevel(a) - 1], Component.translatable("technique.sorcerers." + Techniques.KEYS[t])).withStyle(net.minecraft.ChatFormatting.GOLD));
			TechIndicators.self(player, t, 0);
		}
	}

	/** Um pacote de efeito para cada jogador perto; laço indexado, sem coleção temporária. */
	public static void fx(ServerLevel level, byte kind, double x, double y, double z) {
		FxPayload payload = null;
		List<ServerPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			if (p.distanceToSqr(x, y, z) > FX_RANGE_SQ) {
				continue;
			}
			if (payload == null) {
				payload = new FxPayload(kind, (float) x, (float) y, (float) z);
			}
			ServerPlayNetworking.send(p, payload);
		}
		com.sorcerersandcurses.player.Vfx.onFx(level, kind, x, y, z);
	}
}
