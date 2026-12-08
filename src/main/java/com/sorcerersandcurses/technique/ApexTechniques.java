package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.ApexLogic;
import com.sorcerersandcurses.logic.BindingVows;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

/**
 * Fase 6.5 (Bloco A): execução no servidor da Barreira Simples (slots Z X C V),
 * Técnica Reversa (tecla dedicada H, com os 3 galhos) e Votos Vinculantes.
 * Lista reaproveitada; lógica periódica acoplada ao passo de 5 ticks do jogador.
 */
public final class ApexTechniques {
	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final EntityTypeTest<Entity, LivingEntity> LIVING_TEST = EntityTypeTest.forClass(LivingEntity.class);

	private ApexTechniques() {}

	// ==================== BARREIRA SIMPLES (slot Z X C V) ====================

	public static boolean activateSimpleDomain(ServerPlayer player, SorcererData d, long now) {
		if (!SkillTree.hasSimpleDomain(d)) {
			return false;
		}
		int cost = Techniques.cost(d, Techniques.SIMPLE_DOMAIN);
		if (!EnergyLogic.trySpend(d, cost, now)) {
			return false;
		}
		int dur = ApexLogic.simpleDomainDurationTicks(d);
		d.simpleDomainUntil = now + dur;
		// A Barreira Simples limpa as marcas de técnica e o sono que estejam em você.
		Marks.cleanse(player);
		InnateTechniques.wake(player, d, now);
		d.simpleDomainX = player.getX();
		d.simpleDomainZ = player.getZ();
		TechIndicators.self(player, Techniques.SIMPLE_DOMAIN, dur);
		ServerLevel level = player.serverLevel();
		PlayerTechniques.fx(level, FxPayload.SIMPLE_DOMAIN, d.simpleDomainX, player.getY() + 0.1, d.simpleDomainZ);
		level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.5f);
		if (d.inCombat(now)) {
			PlayerTechniques.grantMastery(player, Techniques.SIMPLE_DOMAIN, Techniques.xpPerHit(Techniques.SIMPLE_DOMAIN));
		}
		ActiveDomains.syncPlayer(player, now);
		return true;
	}

	/** Atualização no passo de 5 ticks: mantém anel móvel ou cancela se o jogador sair do raio. */
	public static void tickSimpleDomain(ServerPlayer player, SorcererData d, long now) {
		if (now >= d.simpleDomainUntil) {
			return;
		}
		if (ApexLogic.isMobileSimpleDomain(d)) {
			d.simpleDomainX = player.getX();
			d.simpleDomainZ = player.getZ();
		} else if (!ApexLogic.isInsideSimpleDomain(d, player.getX(), player.getZ(), now)) {
			d.simpleDomainUntil = 0;
			ActiveDomains.syncPlayer(player, now);
			player.displayClientMessage(Component.translatable("message.sorcerers.simple_domain_broken"), true);
			return;
		}
		if ((now + player.getId()) % 10 == 0) {
			PlayerTechniques.fx(player.serverLevel(), FxPayload.SIMPLE_DOMAIN, d.simpleDomainX, player.getY() + 0.1, d.simpleDomainZ);
			if (ApexLogic.isMobileSimpleDomain(d)) {
				ActiveDomains.syncPlayer(player, now);
			}
		}
	}

	/**
	 * Redução de dano dentro da Barreira Simples (técnicas, projéteis e magia; também usado pelo Domínio no Bloco B).
	 */
	public static float simpleDomainDamageMultiplier(ServerPlayer victim, SorcererData d, DamageSource source, long now) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !ApexLogic.isInsideSimpleDomain(d, victim.getX(), victim.getZ(), now)) {
			return 1f;
		}
		// Protege contra técnicas, projéteis, magia e ataques de maldições (redução menor no melee comum).
		boolean techOrMagic = source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(DamageTypeTags.IS_PROJECTILE)
				|| (source.getEntity() instanceof ServerPlayer sp && SorcererAttachments.get(sp).resolvingTechnique);
		float red = ApexLogic.simpleDomainReduction(d);
		if (!techOrMagic) {
			red *= 0.5f;
		}
		PlayerTechniques.grantMastery(victim, Techniques.SIMPLE_DOMAIN, 2);
		return 1f - red;
	}

	// ==================== TÉCNICA REVERSA (tecla dedicada H) ====================

	public static void setRctChanneling(ServerPlayer player, SorcererData d, boolean on) {
		if (on && (!SkillTree.hasReverseTechnique(d) || d.energy <= 0 || player.isSpectator())) {
			if (!SkillTree.hasReverseTechnique(d)) {
				player.displayClientMessage(Component.translatable("message.sorcerers.rct_locked"), true);
			}
			on = false;
		}
		if (d.rctChanneling == on) {
			return;
		}
		d.rctChanneling = on;
		if (on) {
			player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.55f, 1.65f);
		}
	}

	/** Fluxo Constante: alterna Técnica Reversa ligada/desligada com um toque (sem precisar segurar). */
	public static void toggleRctConstantFlow(ServerPlayer player, SorcererData d) {
		if (!SkillTree.hasReverseTechnique(d)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.rct_locked"), true);
			return;
		}
		if (!SkillTree.hasConstantFlow(d)) {
			return;
		}
		boolean target = !d.rctChanneling;
		setRctChanneling(player, d, target);
		if (d.rctChanneling == target) {
			player.displayClientMessage(Component.translatable(
					target ? "message.sorcerers.rct_constant_on" : "message.sorcerers.rct_constant_off"), true);
		}
	}

	/** Passo de 5 ticks: auto-cura do ápice Corpo Imortal + canalização contínua de Energia Positiva (H). */
	public static void tickRct(ServerPlayer player, SorcererData d, long now) {
		if (!player.isAlive()) {
			d.rctChanneling = false;
			return;
		}
		float maxHp = Math.max(1f, player.getMaxHealth());
		float hpFrac = player.getHealth() / maxHp;

		// Ápice Corpo Imortal (RCT_AUTO_HEAL): cura de emergência automática abaixo de 25% de vida (45 s recarga).
		if (ApexLogic.rctCanAutoHeal(d, hpFrac, now)) {
			float burstHeal = Math.max(4f, maxHp * 0.25f);
			int cost = Math.round(burstHeal * ApexLogic.rctCostPerHp(d) * 0.6f);
			if (EnergyLogic.trySpend(d, Math.min(d.energy, cost), now)) {
				player.heal(burstHeal);
				d.rctAutoHealCooldownUntil = now + ApexLogic.RCT_AUTO_HEAL_COOLDOWN_TICKS;
				PlayerTechniques.fx(player.serverLevel(), FxPayload.RCT_HEAL, player.getX(), player.getY(0.6), player.getZ());
				player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.45f, 1.55f);
				player.displayClientMessage(Component.translatable("message.sorcerers.rct_auto_heal"), true);
				PlayerTechniques.grantMastery(player, Techniques.REVERSE_TECHNIQUE, 6);
			}
		}

		if (!d.rctChanneling) {
			return;
		}
		if (!SkillTree.hasReverseTechnique(d) || d.energy <= 0 || player.isSpectator()) {
			d.rctChanneling = false;
			return;
		}

		float heal = ApexLogic.rctHealPerStep(d, hpFrac);
		boolean needsSelfHeal = player.getHealth() < maxHp;
		boolean cleansed = false;
		if (ApexLogic.rctCanCleanse(d)) {
			cleansed = cleanseDebuffs(player);
		}

		// Projeção Positiva em aliados próximos (galho Purificação)
		boolean healedAlly = false;
		double allyRange = ApexLogic.rctAllyRange(d);
		if (allyRange > 0.0) {
			double rSq = allyRange * allyRange;
			List<ServerPlayer> players = player.serverLevel().players();
			for (int i = 0, n = players.size(); i < n; i++) {
				ServerPlayer ally = players.get(i);
				if (ally == player || !ally.isAlive() || ally.isSpectator() || ally.distanceToSqr(player) > rSq) {
					continue;
				}
				if (ally.getHealth() < ally.getMaxHealth()) {
					ally.heal(heal * 0.85f);
					healedAlly = true;
				}
				if (ApexLogic.rctCanCleanse(d) && cleanseDebuffs(ally)) {
					healedAlly = true;
				}
			}
		}

		boolean constantFlow = ApexLogic.isConstantFlowActive(d);
		// Fluxo Constante: durante exaustão pós-Domínio, acelera a exaustão (3×) e a recarga do Domínio (4×) gastando muita EA!
		boolean acceleratedBurnout = false;
		if (constantFlow && d.domainBurnout) {
			boolean stillOverloaded = now < d.overloadUntil;
			boolean stillDomainCd = now < d.cooldownUntil[Techniques.DOMAIN_EXPANSION];
			if (stillOverloaded || stillDomainCd) {
				int burnCost = ApexLogic.rctBurnoutRecoveryCostPerStep(d);
				if (d.energy < burnCost) {
					d.rctChanneling = false;
					player.displayClientMessage(Component.translatable("message.sorcerers.no_energy",
							Component.translatable("technique.sorcerers.reverse_technique")), true);
					return;
				}
				if (EnergyLogic.trySpend(d, burnCost, now)) {
					acceleratedBurnout = true;
					if (stillOverloaded) {
						d.overloadUntil = Math.max(now, d.overloadUntil - ApexLogic.RCT_BURNOUT_OVERLOAD_ACCEL);
					}
					if (now < d.regenPenaltyUntil) {
						d.regenPenaltyUntil = Math.max(now, d.regenPenaltyUntil - ApexLogic.RCT_BURNOUT_OVERLOAD_ACCEL);
					}
					if (stillDomainCd) {
						d.cooldownUntil[Techniques.DOMAIN_EXPANSION] = Math.max(now,
								d.cooldownUntil[Techniques.DOMAIN_EXPANSION] - ApexLogic.RCT_BURNOUT_DOMAIN_CD_ACCEL);
						if ((now + player.getId()) % 10 == 0) {
							d.techDirty = true;
						}
					}
					if ((now + player.getId()) % 10 == 0) {
						PlayerTechniques.fx(player.serverLevel(), FxPayload.RCT_HEAL, player.getX(), player.getY(0.6), player.getZ());
					}
				}
			} else {
				d.domainBurnout = false;
			}
		}

		if (!needsSelfHeal && !cleansed && !healedAlly) {
			if (constantFlow && !acceleratedBurnout) {
				int maint = ApexLogic.rctConstantMaintenanceCostPerStep(d);
				if (d.energy < maint || !EnergyLogic.trySpend(d, maint, now)) {
					d.rctChanneling = false;
					player.displayClientMessage(Component.translatable("message.sorcerers.no_energy",
							Component.translatable("technique.sorcerers.reverse_technique")), true);
					return;
				}
				if ((now + player.getId()) % 15 == 0) {
					PlayerTechniques.fx(player.serverLevel(), FxPayload.RCT_HEAL, player.getX(), player.getY(0.6), player.getZ());
				}
			}
			return;
		}

		float effectiveHeal = (needsSelfHeal ? heal : 0f) + (healedAlly ? heal * 0.5f : 0f) + (cleansed ? 0.5f : 0f);
		int cost = Math.max(50, Math.round(effectiveHeal * ApexLogic.rctCostPerHp(d)));
		if (d.energy < cost) {
			d.rctChanneling = false;
			player.displayClientMessage(Component.translatable("message.sorcerers.no_energy",
					Component.translatable("technique.sorcerers.reverse_technique")), true);
			return;
		}
		if (!EnergyLogic.trySpend(d, cost, now)) {
			d.rctChanneling = false;
			return;
		}
		if (needsSelfHeal) {
			player.heal(heal);
		}
		if (d.inCombat(now) || healedAlly) {
			d.rctHealMasteryAcc += effectiveHeal;
			if (d.rctHealMasteryAcc >= 3.0f) {
				int grants = (int) (d.rctHealMasteryAcc / 3.0f);
				d.rctHealMasteryAcc -= grants * 3.0f;
				PlayerTechniques.grantMastery(player, Techniques.REVERSE_TECHNIQUE, grants * 3);
			}
		}
		if ((now + player.getId()) % 10 == 0) {
			PlayerTechniques.fx(player.serverLevel(), FxPayload.RCT_HEAL, player.getX(), player.getY(0.6), player.getZ());
		}
	}

	private static boolean cleanseDebuffs(ServerPlayer target) {
		boolean removed = false;
		if (target.removeEffect(MobEffects.POISON)) removed = true;
		if (target.removeEffect(MobEffects.WITHER)) removed = true;
		if (target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN)) removed = true;
		if (target.removeEffect(MobEffects.WEAKNESS)) removed = true;
		if (Marks.cleanse(target)) removed = true;
		return removed;
	}

	/** Pulso de Energia Positiva anti-maldição (Shift + H). */
	public static boolean pulseRct(ServerPlayer player, SorcererData d, long now) {
		if (!SkillTree.hasReverseTechnique(d)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.rct_locked"), true);
			return false;
		}
		if (now < d.rctPulseCooldownUntil) {
			return false;
		}
		int cost = ApexLogic.rctPulseCost(d);
		if (d.energy < cost) {
			player.displayClientMessage(Component.translatable("message.sorcerers.no_energy",
					Component.translatable("technique.sorcerers.reverse_technique")), true);
			return false;
		}
		if (!EnergyLogic.trySpend(d, cost, now)) {
			return false;
		}
		d.rctPulseCooldownUntil = now + ApexLogic.RCT_PULSE_COOLDOWN_TICKS;
		d.cooldownUntil[Techniques.REVERSE_TECHNIQUE] = d.rctPulseCooldownUntil;
		d.techDirty = true;
		double radius = ApexLogic.rctPulseRadius(d);
		double rSq = radius * radius;
		ServerLevel level = player.serverLevel();
		AABB box = player.getBoundingBox().inflate(radius, 3.0, radius);
		SCRATCH.clear();
		level.getEntities(LIVING_TEST, box, e -> e != player && e.isAlive() && !e.isAlliedTo(player), SCRATCH);
		boolean hitHostile = false;
		boolean stun = ApexLogic.rctStunsCurses(d);
		for (int i = 0, n = SCRATCH.size(); i < n; i++) {
			LivingEntity e = SCRATCH.get(i);
			if (e.distanceToSqr(player) > rSq) {
				continue;
			}
			boolean curseOrUndead = e.getType().is(EntityTypeTags.UNDEAD) || e instanceof Enemy
					|| (e instanceof ServerPlayer sp && SorcererAttachments.get(sp).race == Origins.AWAKENED_CURSE);
			float dmg = ApexLogic.rctPulseDamage(d, curseOrUndead);
			d.resolvingTechnique = true;
			try {
				e.invulnerableTime = 0;
				e.hurt(player.damageSources().magic(), dmg);
			} finally {
				d.resolvingTechnique = false;
			}
			if (curseOrUndead) {
				e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 1, false, true));
				if (stun) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ApexLogic.RCT_CURSE_STUN_TICKS, 4, false, true));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ApexLogic.RCT_CURSE_STUN_TICKS, 9, false, true));
				}
				if (e instanceof Enemy) {
					hitHostile = true;
				}
			}
		}
		SCRATCH.clear();
		PlayerTechniques.fx(level, FxPayload.RCT_PULSE, player.getX(), player.getY(0.5), player.getZ());
		if (hitHostile) {
			PlayerTechniques.grantMastery(player, Techniques.REVERSE_TECHNIQUE, 8);
		}
		return true;
	}

	// ==================== VOTOS VINCULANTES ====================

	public static void toggleVow(ServerPlayer player, SorcererData d, int vow, long now) {
		int res = BindingVows.toggle(d, vow, now);
		if (res == BindingVows.TOGGLE_DENIED) {
			if (!BindingVows.unlocked(d)) {
				player.displayClientMessage(Component.translatable("message.sorcerers.vow_need_grade"), true);
			} else if (vow == BindingVows.REVEAL_TECH && !Origins.hasInnate(d.innate)) {
				player.displayClientMessage(Component.translatable("message.sorcerers.vow_need_innate"), true);
			} else if (vow == BindingVows.OPEN_BARRIER && !SkillTree.hasDomainExpansion(d)) {
				player.displayClientMessage(Component.translatable("message.sorcerers.domain_locked"), true);
			} else {
				player.displayClientMessage(Component.translatable("message.sorcerers.vow_limit"), true);
			}
			return;
		}
		Component name = Component.translatable("vow.sorcerers." + BindingVows.KEYS[vow]);
		if (res == BindingVows.TOGGLE_ON) {
			com.sorcerersandcurses.player.SorcererAdvancements.grant(player, com.sorcerersandcurses.player.SorcererAdvancements.FIRST_VOW);
			player.displayClientMessage(Component.translatable("message.sorcerers.vow_on", name), true);
			player.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.65f, 1.35f);
		} else if (res == BindingVows.TOGGLE_OFF) {
			player.displayClientMessage(Component.translatable("message.sorcerers.vow_off", name), true);
		} else if (res == BindingVows.TOGGLE_BROKEN) {
			player.displayClientMessage(Component.translatable("message.sorcerers.vow_broken", name), true);
			PlayerTechniques.fx(player.serverLevel(), FxPayload.VOW_BREAK, player.getX(), player.getY(0.6), player.getZ());
		}
	}

	/** Anuncia a técnica inata em área (<=24 blocos) ao iniciar combate com o voto Revelar a Técnica ativo. */
	public static void onCombatStartVows(ServerPlayer player, SorcererData d, long now) {
		if (!BindingVows.isActive(d, BindingVows.REVEAL_TECH) || !Origins.hasInnate(d.innate)
				|| now < d.vowRevealAnnouncedUntil) {
			return;
		}
		d.vowRevealAnnouncedUntil = now + 400; // 20 s
		Component msg = Component.translatable("message.sorcerers.vow_reveal_announce",
				player.getDisplayName(), Component.translatable("innate.sorcerers." + Origins.INNATE_KEYS[d.innate]));
		List<ServerPlayer> players = player.serverLevel().players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer other = players.get(i);
			if (other.distanceToSqr(player) <= 24.0 * 24.0) {
				other.displayClientMessage(msg, true);
			}
		}
	}
}
