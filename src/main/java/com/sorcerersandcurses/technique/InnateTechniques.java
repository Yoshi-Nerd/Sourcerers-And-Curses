package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.InnateKits;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.LimitlessOrbLogic;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.TechniqueDamage;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.Summons;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Execução base das 11 técnicas inatas canônicas (66 habilidades ativas).
 * Etapa 3 (Fase 6A): Fala Amaldiçoada, Boogie Woogie, Chamas e Plantas têm kits PvP próprios (números em InnateKits);
 * as Etapas 4 e 5 farão o mesmo para as técnicas de clã, sem clã e Sukuna.
 */
public final class InnateTechniques {
	private static final double RAY_RANGE = 16;
	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final List<LivingEntity> SCRATCH2 = new ArrayList<>();
	private static final EntityTypeTest<Entity, LivingEntity> LIVING = EntityTypeTest.forClass(LivingEntity.class);
	private static final Predicate<LivingEntity> ALIVE = LivingEntity::isAlive;
	private static final Predicate<Entity> RAY_FILTER = e -> e instanceof LivingEntity le && le.isAlive() && !e.isSpectator()
			&& e.isPickable() && !(e instanceof DecoyEntity);
	private static boolean lastCastPvpOrSparring;

	private InnateTechniques() {}

	/**
	 * Usa uma habilidade inata. O chamador já conferiu energia liberada, conhecimento, recarga e custo.
	 * @return true se a habilidade saiu (paga); o chamador inicia a recarga
	 */
	public static boolean use(ServerPlayer p, SorcererData d, int tech, long now) {
		if (d.overloaded(now)) {
			refuse(p, "message.sorcerers.overloaded");
			return false;
		}
		if (now < d.silencedUntil) {
			refuse(p, "message.sorcerers.silenced");
			return false;
		}
		if (com.sorcerersandcurses.logic.BindingVows.blocksInnate(d)) {
			refuse(p, "message.sorcerers.vow_silent_blocked");
			return false;
		}
		int family = Techniques.family(tech);
		int ability = Techniques.abilityIndex(tech);
		if (family < 0 || ability < 0) {
			return false;
		}
		if (!EnergyLogic.trySpend(d, Techniques.cost(d, tech), now)) {
			return false;
		}
		float potency = com.sorcerersandcurses.logic.TechniqueTree.potency(
						com.sorcerersandcurses.logic.TechniqueTree.level(d.masteryXp[Techniques.masteryRoot(tech)]))
				* com.sorcerersandcurses.logic.TechniqueTree.innateDamageMultiplier(d)
				* EnergyLogic.consumeMomentum(d);
		float range = Origins.rangeMultiplier(d);
		ServerPlayer prevCaster = TechIndicators.currentCaster();
		int prevTech = TechIndicators.current();
		boolean prevPvp = lastCastPvpOrSparring;
		lastCastPvpOrSparring = false;
		TechIndicators.push(p, tech);
		int prevVfx = com.sorcerersandcurses.player.Vfx.begin(family, ability);
		int hits = 0;
		boolean pvpHit = false;
		try {
			hits = executeBase(p, d, tech, family, ability, potency, range, now);
			pvpHit = lastCastPvpOrSparring;
		} finally {
			lastCastPvpOrSparring = prevPvp;
			TechIndicators.pop(prevCaster, prevTech);
			com.sorcerersandcurses.player.Vfx.end(prevVfx);
		}
		if (hits > 0) {
			PlayerTechniques.grantMastery(p, tech, Techniques.xpPerHit(tech), pvpHit);
		}
		return true;
	}

	private static int executeBase(ServerPlayer p, SorcererData d, int tech, int family, int ability,
			float potency, float range, long now) {
		ServerLevel level = p.serverLevel();
		float base = TechniqueDamage.base(tech);
		float scale = TechniqueDamage.scaling(tech) == TechniqueDamage.PHYSICAL ? physical(d) : magic(d);
		float dmg = Math.max(1f, base) * scale * potency;
		boolean area = TechniqueDamage.area(tech);
		int hits = 0;

		switch (family) {
			case Origins.CURSED_SPEECH -> hits = cursedSpeech(p, d, level, ability, base > 0f ? dmg : 0f, area, range, now);
			case Origins.PROJECTION -> hits = projection(p, d, level, tech, ability, base > 0f ? dmg : 0f, area, range, now);
			case Origins.LIMITLESS -> hits = limitless(p, d, level, tech, ability, dmg, base * scale * potency, range, now);
			case Origins.BLOOD_MANIPULATION -> hits = bloodManipulation(p, d, level, tech, ability, dmg, range, now);
			case Origins.STRAW_DOLL -> hits = strawDoll(p, d, level, tech, ability, dmg, scale * potency, range, now);
			case Origins.SHRINE -> hits = shrine(p, d, level, tech, ability, dmg, base * scale * potency, range, now);
			case Origins.RATIO -> hits = ratio(p, d, level, tech, ability, dmg, range, now);
			case Origins.CONSTRUCTION -> hits = construction(p, d, level, tech, ability, dmg, base * scale * potency, range, now);
			case Origins.BOOGIE_WOOGIE -> hits = boogieWoogie(p, d, level, tech, ability, base > 0f ? dmg : 0f, range, now);
			case Origins.DISASTER_FLAMES -> hits = disasterFlames(p, d, level, ability, dmg, base * scale * potency, scale * potency, range, now);
			case Origins.DISASTER_PLANTS -> hits = disasterPlants(p, d, level, tech, ability, dmg, base * scale * potency, scale * potency, range, now);
			default -> {
			}
		}
		return hits;
	}

	// =====================================================================================
	// Fase 6A, Etapa 5: sem clã e Receptáculo (números em logic/InnateKits)
	// =====================================================================================

	/** Boneco de Palha: Pregos marcam; Grampo detona; Ressonância atinge alvos marcados mesmo atrás de paredes. */
	private static int strawDoll(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg, float scale,
			float range, long now) {
		boolean passive = com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0);
		long until = now + InnateKits.nailTicks(passive);
		float nailPower = 3f * scale;
		int hits = 0;
		switch (ability) {
			case 0 -> {
				LivingEntity t = rayTarget(p, 18 * range);
				if (t != null && hostile(p, t)) {
					hits += hurt(p, d, t, dmg, false);
					addMark(p, Marks.CANDLE, t, until, Long.MAX_VALUE, 1, InnateKits.NAIL_MAX, nailPower, tech);
					PlayerTechniques.fx(level, FxPayload.PULSE_HIT, t.getX(), t.getY(0.5), t.getZ());
				}
			}
			case 1 -> {
				List<LivingEntity> list = lineTargets(SCRATCH, p, level, 18 * range, 1.0);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, dmg, false);
					addMark(p, Marks.CANDLE, e, until, Long.MAX_VALUE, 1, InnateKits.NAIL_MAX, nailPower, tech);
				}
				fxAhead(level, FxPayload.PULSE_HIT, p, 2.0);
			}
			case 3 -> {
				List<LivingEntity> list = cone(SCRATCH, p, 8 * range, 0.45);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, dmg, true);
					addMark(p, Marks.CANDLE, e, until, Long.MAX_VALUE, 1, InnateKits.NAIL_MAX, nailPower, tech);
				}
				fxAhead(level, FxPayload.PULSE_HIT, p, 2.5);
			}
			default -> {
				// 2 Grampo: detona todos os Pregos. 4 Ressonância: o alvo marcado mais próximo. 5: todos, +silêncio.
				double r2 = InnateKits.RESONANCE_RANGE * InnateKits.RESONANCE_RANGE;
				int best = -1;
				double bestD = Double.MAX_VALUE;
				for (int i = Marks.count() - 1; i >= 0; i--) {
					if (i >= Marks.count() || Marks.kind(i) != Marks.CANDLE || Marks.owner(i) != p) {
						continue;
					}
					LivingEntity mt = Marks.target(i);
					double dist = mt.distanceToSqr(p);
					if (dist > r2) {
						continue;
					}
					if (ability == 4) {
						if (dist < bestD) {
							bestD = dist;
							best = i;
						}
						continue;
					}
					int nails = Marks.stacks(i);
					float pwr = ability == 2 ? Marks.power(i) * nails : dmg * InnateKits.resonanceMultiplier(nails);
					Marks.removeAt(i);
					hits += hurt(p, d, mt, pwr, false);
					if (ability == 5) {
						silence(mt, InnateKits.GRAND_RESONANCE_SILENCE, now);
					}
					PlayerTechniques.fx(level, FxPayload.IMPACT, mt.getX(), mt.getY(0.5), mt.getZ());
				}
				if (best >= 0) {
					LivingEntity mt = Marks.target(best);
					int nails = Marks.stacks(best);
					Marks.removeAt(best);
					hits += hurt(p, d, mt, dmg * InnateKits.resonanceMultiplier(nails), false);
					PlayerTechniques.fx(level, FxPayload.SOUL_BURST, mt.getX(), mt.getY(0.5), mt.getZ());
				}
				PlayerTechniques.fx(level, FxPayload.CANDLE, p.getX(), p.getY(0.8), p.getZ());
			}
		}
		return hits;
	}

	/** Santuário: Desmantelar rápido, Clivar escala com a vida do alvo, Investida executa; Receptáculo do Sukuna ×1,15. */
	private static int shrine(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg, float pulse,
			float range, long now) {
		if (Origins.isSukunaVessel(d)) {
			dmg *= InnateKits.SUKUNA_SHRINE_MULT;
			pulse *= InnateKits.SUKUNA_SHRINE_MULT;
		}
		int hits = 0;
		switch (ability) {
			case 1 -> {
				LivingEntity t = rayTarget(p, 10 * range);
				if (t != null && hostile(p, t)) {
					hits += hurt(p, d, t, dmg + InnateKits.cleaveBonus(t.getMaxHealth()), false);
					PlayerTechniques.fx(level, FxPayload.IMPACT, t.getX(), t.getY(0.5), t.getZ());
				}
			}
			case 2 -> {
				Vec3 at = aimPoint(p, 14 * range);
				List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 4.0);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, dmg, true);
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
				}
				PlayerTechniques.fx(level, FxPayload.THREAD, at.x, at.y + 0.3, at.z);
			}
			case 3 -> {
				Vec3 at = aimPoint(p, 14 * range);
				Zones.add(Zones.THORN, p, at.x, at.y, at.z, 3.5f, pulse, now + InnateKits.NET_TICKS, false);
				PlayerTechniques.fx(level, FxPayload.THREAD, at.x, at.y + 0.3, at.z);
				return 0;
			}
			case 4 -> {
				Vec3 dir = flatLook(p);
				p.setDeltaMovement(dir.x * 1.6, 0.15, dir.z * 1.6);
				p.hurtMarked = true;
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX() + dir.x * 2.5, p.getY(0.5), p.getZ() + dir.z * 2.5, 3.5 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, dmg * InnateKits.rushMultiplier(e.getHealth(), e.getMaxHealth()), false);
				}
				PlayerTechniques.fx(level, FxPayload.DASH_STRIKE, p.getX(), p.getY(0.5), p.getZ());
			}
			case 5 -> {
				// Fuga física: o arco se forma na mão e a flecha voa até o ponto mirado (FugaArrowEntity).
				Vec3 at = aimPoint(p, 20 * range);
				FugaArrowEntity.charge(level, p, at, dmg * InnateKits.TELEGRAPH_MULT);
				PlayerTechniques.fx(level, FxPayload.WARN_FUGA, at.x, at.y, at.z);
				return 0;
			}
			default -> {
				List<LivingEntity> list = cone(SCRATCH, p, 8 * range, 0.45);
				for (int i = 0; i < list.size(); i++) {
					hits += hurt(p, d, list.get(i), dmg, false);
				}
				fxAhead(level, FxPayload.IMPACT, p, 3.0);
			}
		}
		return hits;
	}

	/** Proporção: Ponto 7:3 marca; técnica ou golpe no ponto vira crítico ×1,5; Quebra-Guarda desfaz defesas. */
	private static int ratio(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg, float range,
			long now) {
		int hits = 0;
		if (ability == 1 || ability == 0 || ability == 3) {
			LivingEntity t = rayTarget(p, (ability == 3 ? 12 : 8) * range);
			if (t == null || !hostile(p, t)) {
				return 0;
			}
			if (ability == 3) {
				Vec3 back = t.position().subtract(p.position()).normalize();
				p.teleportTo(t.getX() - back.x * 1.2, t.getY(), t.getZ() - back.z * 1.2);
				face(p, t);
			}
			if (ability == 1) {
				t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true));
				addMark(p, Marks.ROD, t, now + InnateKits.ratioMarkTicks(com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0)),
						Long.MAX_VALUE, 1, 1, 0f, tech);
				PlayerTechniques.fx(level, FxPayload.FOCUS_LOST, t.getX(), t.getY(0.6), t.getZ());
				return 0;
			}
			hits += hurt(p, d, t, dmg * ratioPoint(p, t), false);
			t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, true));
			PlayerTechniques.fx(level, FxPayload.IMPACT, t.getX(), t.getY(0.5), t.getZ());
			return hits;
		}
		List<LivingEntity> list = cone(SCRATCH, p, (ability == 5 ? 7 : 6) * range, 0.45);
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			hits += hurt(p, d, e, dmg * ratioPoint(p, e), true);
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, true));
			if (ability == 4) {
				breakGuard(e);
			}
		}
		fxAhead(level, ability == 4 ? FxPayload.GUARD_BREAK : FxPayload.IMPACT, p, 2.5);
		return hits;
	}

	/** Ponto 7:3: ×1,5 e consome a marca; marca o golpe como crítico. */
	public static float ratioPoint(ServerPlayer p, LivingEntity target) {
		if (consumeMark(Marks.ROD, target, p) > 0) {
			p.crit(target);
			return InnateKits.RATIO_CRIT_MULT;
		}
		return 1f;
	}

	/** Quebra-Guarda: desfaz Pele de Pedra/Barricada/Muralha, Infinito e escudo erguido do alvo jogador. */
	private static void breakGuard(LivingEntity e) {
		if (e instanceof ServerPlayer sp) {
			SorcererData td = SorcererAttachments.get(sp);
			td.stoneSkinUntil = 0;
			td.reflectUntil = 0;
			if (sp.isBlocking()) {
				sp.disableShield();
			}
		}
	}

	/** Construção: tiros que custam caro; Bala Oculta pune quem não olha; Estrepes negam área; Perfurador rompe defesa. */
	private static int construction(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg, float pulse,
			float range, long now) {
		boolean passive = com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0);
		switch (ability) {
			case 1 -> {
				int t = InnateKits.barricadeTicks(passive);
				d.stoneSkinUntil = now + t;
				TechIndicators.self(p, tech, t);
				PlayerTechniques.fx(level, FxPayload.MIRROR, p.getX(), p.getY(0.5), p.getZ());
				return 0;
			}
			case 3 -> {
				d.ironFistUntil = now + 120;
				TechIndicators.self(p, tech, 120);
				PlayerTechniques.fx(level, FxPayload.IRON_SEED, p.getX(), p.getY(0.5), p.getZ());
				return 0;
			}
			case 4 -> {
				Vec3 at = aimPoint(p, 20 * range);
				Zones.add(Zones.CALTROPS, p, at.x, at.y, at.z, 3f, pulse, now + InnateKits.CALTROPS_TICKS, false);
				PlayerTechniques.fx(level, FxPayload.IRON_BURST, at.x, at.y + 0.2, at.z);
				return 0;
			}
			case 5 -> {
				int hits = 0;
				List<LivingEntity> list = lineTargets(SCRATCH, p, level, 24 * range, 1.0);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					breakGuard(e);
					hits += hurt(p, d, e, dmg, false);
				}
				fxAhead(level, FxPayload.IRON_BURST, p, 2.0);
				return hits;
			}
			default -> {
				LivingEntity t = rayTarget(p, (ability == 2 ? 24 : 20) * range);
				if (t == null || !hostile(p, t)) {
					return 0;
				}
				float mult = 1f;
				if (ability == 2) {
					Vec3 look = t.getLookAngle();
					if (InnateKits.flanked(look.x, look.z, p.getX() - t.getX(), p.getZ() - t.getZ())) {
						mult = InnateKits.HIDDEN_FLANK_MULT;
						p.crit(t);
					}
				}
				int hits = hurt(p, d, t, dmg * mult, false);
				PlayerTechniques.fx(level, FxPayload.PULSE_HIT, t.getX(), t.getY(0.5), t.getZ());
				return hits;
			}
		}
	}

	// =====================================================================================
	// Fase 6A, Etapa 4: kits PvP das técnicas de clã (números em logic/InnateKits)
	// =====================================================================================

	/** Projeção: avanços que acertam geram Quadros; errar trava (regra dos 24 quadros); Congelar e Mach consomem. */
	private static int projection(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg,
			boolean area, float range, long now) {
		if (ability == 4) {
			// Sobrecarga: Velocidade II por 4 s e Quadros no máximo.
			p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, true));
			d.projFrames = InnateKits.FRAMES_MAX;
			d.projFramesUntil = now + InnateKits.framesTicks(com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0));
			TechIndicators.self(p, tech, 80);
			PlayerTechniques.fx(level, FxPayload.DASH_STRIKE, p.getX(), p.getY(0.5), p.getZ());
			return 0;
		}
		int frames = InnateKits.stacks(d.projFrames, d.projFramesUntil, now);
		int hits = 0;
		if (ability == 3) {
			Vec3 at = aimPoint(p, 12 * range);
			List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 6.0 * range);
			int n = Math.min(list.size(), InnateKits.RICOCHET_TARGETS);
			nearestFirst(list, p, n);
			float mult = InnateKits.framesMultiplier(frames, InnateKits.RICOCHET_PER_FRAME);
			for (int i = 0; i < n; i++) {
				LivingEntity e = list.get(i);
				hits += hurt(p, d, e, dmg * mult, true);
				PlayerTechniques.fx(level, FxPayload.DASH_STRIKE, e.getX(), e.getY(0.5), e.getZ());
			}
			if (n > 0) {
				gainFrame(p, d, now, tech);
			}
			return hits;
		}
		Vec3 dir = flatLook(p);
		double speed = ability == 2 || ability == 5 ? 1.8 : 1.3;
		p.setDeltaMovement(dir.x * speed, 0.15, dir.z * speed);
		p.hurtMarked = true;
		double rad = (ability == 5 ? 4.5 : 3.5) * range;
		List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX() + dir.x * 2.5, p.getY(0.5), p.getZ() + dir.z * 2.5, rad);
		float mult = ability == 5 ? InnateKits.framesMultiplier(frames, InnateKits.MACH_PER_FRAME) : 1f;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			if (dmg > 0f) {
				hits += hurt(p, d, e, dmg * mult, area);
			}
			if (ability == 1) {
				boolean reinforced = e instanceof ServerPlayer sp && SorcererAttachments.get(sp).reinforcing;
				stun(e, Origins.controlTicks(d, InnateKits.freezeTicks(frames, reinforced)));
			}
		}
		if (list.isEmpty() && ability <= 2) {
			// Quebrou o ritmo dos quadros: o próprio conjurador trava por um instante.
			p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, InnateKits.MISS_ROOT_TICKS, 9, false, true));
			p.displayClientMessage(Component.translatable("message.sorcerers.proj_miss"), true);
		} else if (ability == 1 || ability == 5) {
			d.projFrames = 0;
		} else if (!list.isEmpty()) {
			gainFrame(p, d, now, tech);
		}
		PlayerTechniques.fx(level, FxPayload.DASH_STRIKE, p.getX(), p.getY(0.5), p.getZ());
		return hits;
	}

	private static void gainFrame(ServerPlayer p, SorcererData d, long now, int tech) {
		int ticks = InnateKits.framesTicks(com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0));
		d.projFrames = InnateKits.addStack(d.projFrames, d.projFramesUntil, now, InnateKits.FRAMES_MAX);
		d.projFramesUntil = now + ticks;
		TechIndicators.self(p, tech, ticks, d.projFrames);
		p.displayClientMessage(Component.translatable("message.sorcerers.proj_frames", d.projFrames), true);
	}

	/** Ilimitado: Azul, Azul Máximo, Vermelho e Roxo são entidades físicas (Blue/Red/HollowPurpleEntity). */
	private static int limitless(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg, float pulse,
			float range, long now) {
		switch (ability) {
			case 1 -> {
				d.reflectUntil = now + 80;
				TechIndicators.self(p, tech, 80);
				PlayerTechniques.fx(level, FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
				return 0;
			}
			case 2 -> {
				Vec3 at = aimPoint(p, 14 * range);
				PlayerTechniques.fx(level, FxPayload.SWAP, p.getX(), p.getY(0.5), p.getZ());
				p.teleportTo(at.x, at.y + 0.5, at.z);
				p.resetFallDistance();
				PlayerTechniques.fx(level, FxPayload.SWAP, at.x, at.y + 0.5, at.z);
				return 0;
			}
			case 4 -> {
				// Azul Máximo físico: o Azul em escala maior, esmagando com o dano do pulso e abrindo cratera no fim.
				Vec3 at = aimPoint(p, 16 * range);
				return BlueOrbEntity.spawn(level, p, new Vec3(at.x, at.y + 1.5, at.z), pulse, true);
			}
			case 5 -> {
				// Vazio Roxo físico: carga à frente do conjurador e depois voo abrindo túnel (HollowPurpleEntity).
				HollowPurpleEntity.charge(level, p, dmg);
				return 0;
			}
			case 3 -> {
				// Vermelho físico: carga presa à mão e depois disparo com repulsão (RedOrbEntity).
				RedOrbEntity.charge(level, p, dmg);
				return 0;
			}
			default -> {
				// Azul físico: surge na mira, puxa num raio de 10, esmaga no núcleo e implode (BlueOrbEntity).
				Vec3 at = aimPoint(p, LimitlessOrbLogic.BLUE_RANGE * range);
				return BlueOrbEntity.spawn(level, p, new Vec3(at.x, at.y + 1.0, at.z), dmg);
			}
		}
	}

	/** Manipulação de Sangue: vida como recurso, sangue comprimido (×1,35) e Sangramento que perde 1 acúmulo por segundo. */
	private static int bloodManipulation(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg,
			float range, long now) {
		if (ability == 0 || ability == 2) {
			p.hurt(level.damageSources().magic(), ability == 0 ? InnateKits.CONVERGENCE_HP : InnateKits.SCALE_HP);
			d.focusUntil = Math.max(d.focusUntil, now + InnateKits.CHARGE_TICKS);
			if (ability == 0) {
				d.bloodChargedUntil = now + InnateKits.CHARGE_TICKS;
			} else {
				p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, InnateKits.CHARGE_TICKS, 0, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, InnateKits.CHARGE_TICKS, 0, false, true));
			}
			TechIndicators.self(p, tech, InnateKits.CHARGE_TICKS);
			PlayerTechniques.fx(level, FxPayload.FIST_PRIME, p.getX(), p.getY(0.6), p.getZ());
			return 0;
		}
		boolean charged = now < d.bloodChargedUntil && (ability == 1 || ability == 5);
		float mult = charged ? InnateKits.CHARGED_MULT : 1f;
		if (charged) {
			d.bloodChargedUntil = 0;
		}
		int hits = 0;
		if (ability == 1) {
			List<LivingEntity> list = lineTargets(SCRATCH, p, level, 18 * range, InnateKits.PIERCE_WIDTH);
			for (int i = 0; i < list.size(); i++) {
				LivingEntity e = list.get(i);
				hits += hurt(p, d, e, dmg * mult, false);
				addBleed(p, d, e, 1, now, tech);
			}
			fxAhead(level, FxPayload.IMPACT, p, 2.0);
			return hits;
		}
		if (ability == 5) {
			// Supernova física: orbes giram em volta e explodem juntos depois da carga (SupernovaEntity).
			SupernovaEntity.spawn(level, p, dmg * mult, com.sorcerersandcurses.logic.CataclysmLogic.NOVA_RADIUS * range);
			return 0;
		}
		LivingEntity target = rayTarget(p, 18 * range);
		if (target != null && hostile(p, target)) {
			hits += hurt(p, d, target, dmg, false);
			if (ability == 4) {
				root(target, Origins.rootTicks(d, 40));
			}
			addBleed(p, d, target, ability == 3 ? 2 : 1, now, tech);
			PlayerTechniques.fx(level, FxPayload.IMPACT, target.getX(), target.getY(0.5), target.getZ());
		} else if (ability == 3) {
			List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 5 * range);
			for (int i = 0; i < list.size(); i++) {
				hits += hurt(p, d, list.get(i), dmg, true);
				addBleed(p, d, list.get(i), 1, now, tech);
			}
			PlayerTechniques.fx(level, FxPayload.IMPACT, p.getX(), p.getY(0.5), p.getZ());
		}
		return hits;
	}

	/** Explosão da Supernova em (x, y, z): dano em área, 3 de Sangramento e maestria. */
	static int supernovaBurst(ServerLevel level, ServerPlayer p, double x, double y, double z, float radius, float damage) {
		SorcererData d = SorcererAttachments.get(p);
		long now = level.getServer().getTickCount();
		int tech = Techniques.innateTech(Origins.BLOOD_MANIPULATION, 5);
		List<LivingEntity> list = hostilesAround(SCRATCH, p, x, y, z, radius);
		int hits = 0;
		boolean prevPvp = lastCastPvpOrSparring;
		lastCastPvpOrSparring = false;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			hits += hurt(p, d, e, damage, true);
			addBleed(p, d, e, 3, now, tech);
		}
		SCRATCH.clear();
		boolean pvpHit = lastCastPvpOrSparring;
		lastCastPvpOrSparring = prevPvp;
		if (hits > 0) {
			PlayerTechniques.grantMastery(p, tech, Techniques.xpPerHit(tech), pvpHit);
		}
		return hits;
	}

	/** Sangramento: soma acúmulos; o tique de 1 s só é agendado na primeira aplicação (reaplicar não atrasa). */
	private static void addBleed(ServerPlayer p, SorcererData d, LivingEntity e, int stacks, long now, int tech) {
		if (!e.isAlive()) {
			return;
		}
		boolean had = Marks.count() > 0 && Marks.has(Marks.TOXIN, e, p);
		addMark(p, Marks.TOXIN, e, now + InnateKits.BLEED_PERIOD * (InnateKits.BLEED_MAX + 2),
				had ? Long.MAX_VALUE : now + InnateKits.BLEED_PERIOD, stacks, InnateKits.BLEED_MAX,
				InnateKits.BLEED_PER_STACK * magic(d), tech);
	}

	/** Inimigos ao longo de uma linha a partir dos olhos (para no primeiro bloco). Reaproveita {@code out}. */
	static List<LivingEntity> lineTargets(List<LivingEntity> out, ServerPlayer p, ServerLevel level, double length, double width) {
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		double len = length;
		Vec3 end = eye.add(look.x * len, look.y * len, look.z * len);
		BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		if (block.getType() != HitResult.Type.MISS) {
			len = block.getLocation().distanceTo(eye);
		}
		double half = len * 0.5;
		around(out, level, eye.x + look.x * half, eye.y + look.y * half, eye.z + look.z * half, half + width);
		double w2 = width * width;
		int n = 0;
		for (int i = 0; i < out.size(); i++) {
			LivingEntity e = out.get(i);
			if (hostile(p, e) && InnateKits.lineDist2(eye.x, eye.y, eye.z, look.x, look.y, look.z, len,
					e.getX(), e.getY(0.5), e.getZ()) <= w2) {
				out.set(n++, e);
			}
		}
		trim(out, n);
		return out;
	}

	// =====================================================================================
	// Fase 6A, Etapa 3: kits PvP das 4 famílias reaproveitadas (números em logic/InnateKits)
	// =====================================================================================

	/** Fala Amaldiçoada: comandos precisam de linha de visão, empilham Eco e cobram recuo vocal. */
	private static int cursedSpeech(ServerPlayer p, SorcererData d, ServerLevel level, int ability, float dmg, boolean area,
			float range, long now) {
		float clanScale = Origins.clanOf(d) == Origins.INUMAKI ? Origins.INUMAKI_BACKLASH_SCALE : 1f;
		int hits = 0;
		if (ability == 3) {
			// Torça!: comando focado que consome o Eco do alvo.
			LivingEntity t = rayTarget(p, 10 * range);
			if (t != null && hostile(p, t)) {
				int echo = consumeMark(Marks.ECHO, t, p);
				hits += hurt(p, d, t, dmg * InnateKits.echoMultiplier(echo), false);
				PlayerTechniques.fx(level, FxPayload.BELL_BIG, t.getX(), t.getY(0.6), t.getZ());
			}
			p.hurt(level.damageSources().magic(), 2.0f * clanScale);
			return hits;
		}
		double rad = (ability >= 4 ? 8.0 : 6.0) * range;
		List<LivingEntity> list = cone(SCRATCH, p, rad, 0.35);
		Vec3 look = flatLook(p);
		int players = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			if (!p.hasLineOfSight(e)) {
				continue; // a voz não atravessa paredes
			}
			if (e instanceof Player) {
				players++;
			}
			float mult = 1f;
			if (ability == 2 && !e.onGround()) {
				mult = InnateKits.PLUMMET_AIRBORNE_MULT;
			} else if (ability == 5) {
				mult = InnateKits.echoMultiplier(consumeMark(Marks.ECHO, e, p));
			}
			if (dmg > 0f) {
				hits += hurt(p, d, e, dmg * mult, area);
			}
			switch (ability) {
				case 0 -> stun(e, Origins.controlTicks(d, InnateKits.HALT_STUN_TICKS));
				case 1 -> {
					e.push(look.x * InnateKits.BLAST_KNOCKBACK, 0.25, look.z * InnateKits.BLAST_KNOCKBACK);
					e.hurtMarked = true;
				}
				case 2 -> {
					Vec3 v = e.getDeltaMovement();
					e.setDeltaMovement(v.x * 0.3, InnateKits.PLUMMET_SLAM_VELOCITY, v.z * 0.3);
					e.hurtMarked = true;
				}
				case 4 -> sleep(e, Origins.silenceTicks(d, InnateKits.SLEEP_TICKS), now);
				case 5 -> silence(e, Origins.silenceTicks(d, 60), now);
				default -> {
				}
			}
			if (ability != 5 && e.isAlive()) {
				addMark(p, Marks.ECHO, e, now + InnateKits.echoTicks(com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0)),
						Long.MAX_VALUE, 1, InnateKits.ECHO_MAX, 0f, TechIndicators.current());
			}
		}
		if (ability == 1) {
			p.hurt(level.damageSources().magic(), 1.5f * clanScale);
		} else if (ability == 5) {
			p.hurt(level.damageSources().magic(), InnateKits.dieRecoil(players, clanScale));
			d.silencedUntil = Math.max(d.silencedUntil, now + InnateKits.DIE_HOARSE_TICKS);
		}
		fxAhead(level, ability == 5 ? FxPayload.BELL_BIG : FxPayload.BELL, p, 2.5);
		return hits;
	}

	/** Boogie Woogie: trocas geram Ritmo; Cruzada vira a câmera do alvo; Vibraslap gasta o Ritmo. */
	private static int boogieWoogie(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg,
			float range, long now) {
		if (ability == 1) {
			SwapStoneEntity.throwFrom(p, Math.max(1f, dmg));
			gainRhythm(p, d, now, tech);
			return 0;
		}
		if (ability == 2) {
			// Palma Finta: a palma soa e brilha, mas ninguém troca. O próximo golpe é crítico.
			d.feintUntil = now + 80;
			TechIndicators.self(p, tech, 80);
			PlayerTechniques.fx(level, FxPayload.SWAP, p.getX(), p.getY(0.5), p.getZ());
			level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.6f);
			gainRhythm(p, d, now, tech);
			return 0;
		}
		int hits = 0;
		if (ability == 5) {
			int rhythm = InnateKits.rhythm(d.bwRhythm, d.bwRhythmUntil, now);
			float mult = InnateKits.rhythmMultiplier(rhythm);
			d.bwRhythm = 0;
			List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), InnateKits.VIBRASLAP_RADIUS * range);
			int n = Math.min(list.size(), InnateKits.vibraslapTargets(rhythm));
			nearestFirst(list, p, n);
			for (int i = 0; i < n; i++) {
				LivingEntity e = list.get(i);
				swapPlaces(p, e);
				hits += hurt(p, d, e, dmg * mult, false);
				PlayerTechniques.fx(level, FxPayload.SWAP, e.getX(), e.getY(0.5), e.getZ());
			}
			if (n > 0) {
				level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 0.8f);
			}
			return hits;
		}
		LivingEntity target = rayTarget(p, RAY_RANGE * range);
		if (target == null) {
			return 0;
		}
		swapPlaces(p, target);
		boolean enemy = hostile(p, target);
		if (enemy && dmg > 0f) {
			hits += hurt(p, d, target, dmg, false);
		}
		if (ability == 3 || ability == 4) {
			face(p, target);
		}
		if (enemy && ability == 3) {
			if (target instanceof ServerPlayer sp) {
				// Desorientação: a vítima fica de costas para quem trocou com ela.
				sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY(), sp.getZ(), sp.getYRot() + 180f, sp.getXRot());
			} else {
				stun(target, Origins.controlTicks(d, InnateKits.CROSS_STUN_TICKS));
			}
		} else if (enemy && ability == 4 && target.isAlive()) {
			Vec3 v = target.getDeltaMovement();
			target.setDeltaMovement(v.x, InnateKits.COMBO_LAUNCH, v.z);
			target.hurtMarked = true;
		}
		gainRhythm(p, d, now, tech);
		PlayerTechniques.fx(level, FxPayload.SWAP, target.getX(), target.getY(0.5), target.getZ());
		return hits;
	}

	private static void gainRhythm(ServerPlayer p, SorcererData d, long now, int tech) {
		d.bwRhythm = InnateKits.addRhythm(d.bwRhythm, d.bwRhythmUntil, now);
		d.bwRhythmUntil = now + InnateKits.RHYTHM_TICKS;
		TechIndicators.self(p, tech, InnateKits.RHYTHM_TICKS, d.bwRhythm);
		p.displayClientMessage(Component.translatable("message.sorcerers.bw_rhythm", d.bwRhythm), true);
	}

	/** Chamas: Calor empilha; Erupção e Meteoro avisam no chão antes de explodir; Pira detona o Calor. */
	private static int disasterFlames(ServerPlayer p, SorcererData d, ServerLevel level, int ability, float dmg, float pulse,
			float scale, float range, long now) {
		int hits = 0;
		switch (ability) {
			case 1 -> {
				Vec3 at = aimPoint(p, 16 * range);
				Zones.add(Zones.ERUPTION, p, at.x, at.y, at.z, 4f, dmg * InnateKits.TELEGRAPH_MULT, now + InnateKits.ERUPTION_DELAY, false);
				PlayerTechniques.fx(level, FxPayload.WARN_FIRE, at.x, at.y, at.z);
				return 0;
			}
			case 5 -> {
				// Meteoro físico: cai do céu, inclinado, no tempo do aviso (MeteorEntity).
				Vec3 at = aimPoint(p, 20 * range);
				MeteorEntity.spawn(level, p, at, dmg * InnateKits.TELEGRAPH_MULT);
				PlayerTechniques.fx(level, FxPayload.WARN_METEOR, at.x, at.y, at.z);
				return 0;
			}
			case 2 -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 3.0 * range);
				for (int i = 0; i < list.size(); i++) {
					hits += burn(p, d, list.get(i), dmg, 3f, now, Techniques.innateTech(Origins.DISASTER_FLAMES, 2));
				}
				Vec3 v = p.getDeltaMovement();
				p.setDeltaMovement(v.x, InnateKits.GEYSER_LAUNCH, v.z);
				p.hurtMarked = true;
				p.resetFallDistance();
				p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, InnateKits.GEYSER_SLOW_FALL, 0, false, false));
				PlayerTechniques.fx(level, FxPayload.FLAME_BURST, p.getX(), p.getY(), p.getZ());
				return hits;
			}
			case 3 -> {
				Vec3 at = aimPoint(p, 12 * range);
				Zones.add(Zones.FLAME, p, at.x, at.y, at.z, 4.5f, pulse, now + 100, false);
				PlayerTechniques.fx(level, FxPayload.FLAME_ZONE, at.x, at.y, at.z);
				return 0;
			}
			case 4 -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), InnateKits.PYRE_RADIUS * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					int heat = consumeMark(Marks.FEVER, e, p);
					if (heat > 0) {
						hits += hurt(p, d, e, dmg * 0.5f + InnateKits.pyreDamage(heat, scale), true);
						PlayerTechniques.fx(level, FxPayload.FLAME_BURST, e.getX(), e.getY(0.5), e.getZ());
					}
				}
				return hits;
			}
			default -> {
				Vec3 at = aimPoint(p, 16 * range);
				List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 4.0);
				for (int i = 0; i < list.size(); i++) {
					hits += burn(p, d, list.get(i), dmg, 4f, now, Techniques.innateTech(Origins.DISASTER_FLAMES, ability));
				}
				PlayerTechniques.fx(level, FxPayload.FLAME_BURST, at.x, at.y + 0.5, at.z);
				return hits;
			}
		}
	}

	/** Dano de chama + fogo + 1 Calor. */
	private static int burn(ServerPlayer p, SorcererData d, LivingEntity e, float dmg, float fireSeconds, long now, int tech) {
		int hit = hurt(p, d, e, dmg, true);
		if (e.isAlive()) {
			e.igniteForSeconds(fireSeconds);
			addHeat(p, d, e, 0, now, tech);
		}
		return hit;
	}

	/** Calor: 1 acúmulo (+{@code extra}); Núcleo Vulcânico (Passiva I) abre com 2 num alvo ainda sem Calor. */
	private static void addHeat(ServerPlayer p, SorcererData d, LivingEntity e, int extra, long now, int tech) {
		int n = InnateKits.heatFirstStacks(com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0),
				Marks.count() > 0 && Marks.has(Marks.FEVER, e, p)) + extra;
		addMark(p, Marks.FEVER, e, now + InnateKits.HEAT_TICKS, Long.MAX_VALUE, n, InnateKits.HEAT_MAX, 0f, tech);
	}

	/** Põe a marca empilhável e avisa o cliente do número de acúmulos (rótulo ×N). */
	private static void addMark(ServerPlayer owner, byte kind, LivingEntity target, long until, long due, int stacks, int max,
			float power, int tech) {
		if (target instanceof ServerPlayer sp && SorcererAttachments.get(sp).race == Origins.RESTRICTED) {
			return; // Corpo Restringido é imune a marcas de técnica
		}
		int i = Marks.add(kind, target, owner, until, due, stacks, max, power);
		if (i >= 0) {
			long now = owner.server.getTickCount();
			TechIndicators.mark(owner, target, tech, Marks.stacks(i), (int) Math.max(1, (until - now) / 20));
		}
	}

	/** Plantas: raízes com atraso, sementes que florescem e curam, campo que sustenta, feixe em linha. */
	private static int disasterPlants(ServerPlayer p, SorcererData d, ServerLevel level, int tech, int ability, float dmg,
			float pulse, float scale, float range, long now) {
		int hits = 0;
		switch (ability) {
			case 0 -> {
				Vec3 at = aimPoint(p, 16 * range);
				Zones.add(Zones.SPROUT, p, at.x, at.y, at.z, 4.5f, dmg, now + InnateKits.ROOT_DELAY, false);
				PlayerTechniques.fx(level, FxPayload.WARN_ROOTS, at.x, at.y, at.z);
				return 0;
			}
			case 1 -> {
				Vec3 at = aimPoint(p, 16 * range);
				List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 4.5);
				float bloom = InnateKits.SEED_BLOOM_PER_STACK * scale;
				int bloomTicks = InnateKits.seedBloomTicks(com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0),
						level.isDay() && level.canSeeSky(p.blockPosition().above()));
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, dmg, true);
					if (e.isAlive()) {
						addMark(p, Marks.SEED, e, now + bloomTicks + 20, now + bloomTicks, 1, InnateKits.SEED_MAX, bloom, tech);
					}
				}
				PlayerTechniques.fx(level, FxPayload.THORN_ZONE, at.x, at.y + 0.3, at.z);
				return hits;
			}
			case 2 -> {
				Zones.add(Zones.GROVE, p, p.getX(), p.getY(), p.getZ(), 5f, pulse, now + 120, false);
				PlayerTechniques.fx(level, FxPayload.DIRGE, p.getX(), p.getY(0.4), p.getZ());
				return 0;
			}
			case 3 -> {
				Vec3 at = aimPoint(p, 16 * range);
				List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 2.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					float mult = e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) ? InnateKits.BALL_ROOTED_MULT : 1f;
					hits += hurt(p, d, e, dmg * mult, false);
					Vec3 push = e.position().subtract(p.position()).normalize().scale(InnateKits.BALL_KNOCKBACK);
					e.push(push.x, 0.3, push.z);
					e.hurtMarked = true;
				}
				PlayerTechniques.fx(level, FxPayload.AURA_SLAM, at.x, at.y + 0.3, at.z);
				return hits;
			}
			case 4 -> {
				// Muralha de Madeira: rompe raízes/atordoamento, −30% de dano e sem empurrão, mas fica lento.
				p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, false, true));
				d.stoneSkinUntil = now + 80;
				TechIndicators.self(p, tech, 80);
				PlayerTechniques.fx(level, FxPayload.STONE, p.getX(), p.getY(0.5), p.getZ());
				return 0;
			}
			default -> {
				return solarBeam(p, d, level, dmg, range);
			}
		}
	}

	private static int solarBeam(ServerPlayer p, SorcererData d, ServerLevel level, float dmg, float range) {
		float mult = level.isDay() && level.canSeeSky(p.blockPosition().above()) ? InnateKits.BEAM_SUN_MULT : 1f;
		List<LivingEntity> list = lineTargets(SCRATCH, p, level, InnateKits.BEAM_LENGTH * range, InnateKits.BEAM_WIDTH);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			hits += hurt(p, d, list.get(i), dmg * mult, true);
		}
		fxAhead(level, FxPayload.FLASH, p, 1.5);
		fxAhead(level, FxPayload.FLASH, p, InnateKits.BEAM_LENGTH * range * 0.6);
		return hits;
	}

	/** Durma!: CC longo que termina se o alvo jogador sofrer dano (OriginRules.afterDamage → wake). */
	public static void sleep(LivingEntity e, int ticks, long now) {
		int eff = pvpCcTicks(e, com.sorcerersandcurses.logic.CrowdControlLogic.CAT_STUN, ticks, now);
		if (eff <= 0) {
			return;
		}
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, eff, 9, false, true));
		e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, eff, 0, false, true));
		if (e instanceof ServerPlayer sp) {
			SorcererData d = SorcererAttachments.get(sp);
			if (now < d.sleepImmuneUntil) {
				return; // acabou de acordar: imune a novo sono
			}
			d.sleepUntil = now + eff;
			d.silencedUntil = Math.max(d.silencedUntil, now + eff);
		} else {
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, eff, 9, false, true));
		}
		if (e.level() instanceof ServerLevel sl) {
			PlayerTechniques.fx(sl, FxPayload.SILENCE, e.getX(), e.getY(1.0), e.getZ());
		}
	}

	/** Acorda um jogador adormecido por Durma! ao sofrer dano. */
	public static void wake(ServerPlayer p, SorcererData d, long now) {
		if (now >= d.sleepUntil) {
			return;
		}
		if (d.silencedUntil <= d.sleepUntil) {
			d.silencedUntil = now;
		}
		d.sleepUntil = 0;
		d.sleepImmuneUntil = now + InnateKits.SLEEP_IMMUNITY_TICKS;
		p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.8f);
		p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
		p.removeEffect(MobEffects.BLINDNESS);
	}

	/** Marca do Azul (LINK) para o Vermelho consumir: usada pelas entidades físicas do Ilimitado. */
	static void markLink(ServerPlayer owner, LivingEntity target, long now, int tech) {
		addMark(owner, Marks.LINK, target, now + InnateKits.BLUE_MARK_TICKS, Long.MAX_VALUE, 1, 1, 0f, tech);
	}

	/** Remove a marca e devolve os acúmulos (0 se não havia). */
	static int consumeMark(byte kind, LivingEntity target, ServerPlayer owner) {
		if (Marks.count() == 0) {
			return 0;
		}
		int i = Marks.find(kind, target, owner);
		if (i < 0) {
			return 0;
		}
		int stacks = Marks.stacks(i);
		Marks.removeAt(i);
		TechIndicators.clearMark(owner, target, Techniques.innateTech(markFamily(kind), 0));
		return stacks;
	}

	/** Família dona de cada marca (para o chip do alvo no cliente). */
	static int markFamily(byte kind) {
		return switch (kind) {
			case Marks.ECHO -> Origins.CURSED_SPEECH;
			case Marks.LINK -> Origins.LIMITLESS;
			case Marks.TOXIN -> Origins.BLOOD_MANIPULATION;
			case Marks.CANDLE -> Origins.STRAW_DOLL;
			case Marks.ROD -> Origins.RATIO;
			case Marks.FEVER -> Origins.DISASTER_FLAMES;
			default -> Origins.DISASTER_PLANTS;
		};
	}

	/** Ordena os {@code n} primeiros pela distância ao jogador (seleção parcial, sem alocar). */
	static void nearestFirst(List<LivingEntity> list, ServerPlayer p, int n) {
		for (int i = 0; i < n; i++) {
			int best = i;
			double bestD = list.get(i).distanceToSqr(p);
			for (int j = i + 1; j < list.size(); j++) {
				double dj = list.get(j).distanceToSqr(p);
				if (dj < bestD) {
					best = j;
					bestD = dj;
				}
			}
			if (best != i) {
				LivingEntity tmp = list.get(i);
				list.set(i, list.get(best));
				list.set(best, tmp);
			}
		}
	}

	/** Vira o jogador para olhar o alvo (depois de uma troca). */
	static void face(ServerPlayer p, LivingEntity target) {
		double dx = target.getX() - p.getX();
		double dz = target.getZ() - p.getZ();
		float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
		p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), yaw, p.getXRot());
	}

	/** Troca a posição do jogador com o alvo, preservando a dimensão. */
	public static void swapPlaces(ServerPlayer p, LivingEntity target) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		p.teleportTo(target.getX(), target.getY(), target.getZ());
		p.resetFallDistance();
		target.teleportTo(px, py, pz);
		target.resetFallDistance();
	}

	/** Passivo de escape de Boogie Woogie (< 25% HP, recarga de 60 s). */
	public static boolean tryEscape(ServerPlayer p, SorcererData d, long now) {
		if (now < d.escapeReadyAt || p.getHealth() > p.getMaxHealth() * 0.25f) {
			return false;
		}
		d.escapeReadyAt = now + OriginRules.ESCAPE_COOLDOWN;
		Vec3 back = flatLook(p).scale(-5.0);
		p.teleportTo(p.getX() + back.x, p.getY(), p.getZ() + back.z);
		p.resetFallDistance();
		PlayerTechniques.fx(p.serverLevel(), FxPayload.SWAP, p.getX(), p.getY(0.5), p.getZ());
		p.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.3f);
		gainRhythm(p, d, now, Techniques.innateTech(Origins.BOOGIE_WOOGIE, 0));
		return true;
	}

	// =====================================================================================
	// Hooks de Marcas e Zonas
	// =====================================================================================

	static void onMarkDue(ServerPlayer owner, LivingEntity target, byte kind, int stacks, float power, boolean triggered) {
		if (kind == Marks.CANDLE && target.isAlive()) {
			SorcererData d = SorcererAttachments.get(owner);
			hurt(owner, d, target, power * stacks, false);
			PlayerTechniques.fx(owner.serverLevel(), FxPayload.FLAME_BURST, target.getX(), target.getY(0.6), target.getZ());
		} else if (kind == Marks.TOXIN && target.isAlive()) {
			// Sangramento: tique de 1 s; perde 1 acúmulo por tique; Passiva I de Kamo cura 20% do dano.
			SorcererData d = SorcererAttachments.get(owner);
			float before = target.getHealth();
			hurt(owner, d, target, power * stacks, false);
			float taken = before - Math.max(0f, target.getHealth());
			if (taken > 0f && d.innate == Origins.BLOOD_MANIPULATION && com.sorcerersandcurses.logic.TechniqueTree.hasPassive(d, 0)) {
				owner.heal(taken * InnateKits.BLEED_LIFESTEAL);
			}
			if (stacks > 1 && target.isAlive()) {
				long now = owner.server.getTickCount();
				Marks.add(Marks.TOXIN, target, owner, now + InnateKits.BLEED_PERIOD * (InnateKits.BLEED_MAX + 2),
						now + InnateKits.BLEED_PERIOD, stacks - 1, InnateKits.BLEED_MAX, power);
				TechIndicators.mark(owner, target, Techniques.innateTech(Origins.BLOOD_MANIPULATION, 1), stacks - 1,
						InnateKits.BLEED_PERIOD * (stacks - 1) / 20 + 1);
			}
			PlayerTechniques.fx(owner.serverLevel(), FxPayload.IMPACT, target.getX(), target.getY(0.6), target.getZ());
		} else if (kind == Marks.SEED && target.isAlive()) {
			// Semente Parasita floresce: dano por acúmulo e cura metade ao dono.
			SorcererData d = SorcererAttachments.get(owner);
			float dealt = power * stacks;
			float before = target.getHealth();
			hurt(owner, d, target, dealt, false);
			float taken = before - Math.max(0f, target.getHealth());
			if (taken > 0f) {
				owner.heal(InnateKits.seedHeal(taken));
			}
			PlayerTechniques.fx(owner.serverLevel(), FxPayload.THORN_ZONE, target.getX(), target.getY(0.6), target.getZ());
		}
	}

	/** Fim de zona: Erupção/Meteoro explodem e Raízes brotam depois do aviso no chão. */
	static void onZoneEnd(ServerLevel level, ServerPlayer owner, byte kind, double x, double y, double z, float radius, float power) {
		if (kind != Zones.ERUPTION && kind != Zones.METEOR && kind != Zones.SPROUT && kind != Zones.FUGA) {
			return;
		}
		SorcererData d = SorcererAttachments.get(owner);
		long now = level.getServer().getTickCount();
		List<LivingEntity> list = hostilesAround(SCRATCH, owner, x, y + 0.5, z, radius);
		int hits = 0;
		boolean prevPvp = lastCastPvpOrSparring;
		lastCastPvpOrSparring = false;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			if (kind == Zones.SPROUT) {
				hits += hurt(owner, d, e, power, false);
				root(e, Origins.rootTicks(d, 40));
			} else if (kind == Zones.FUGA) {
				hits += hurt(owner, d, e, power, true);
				if (e.isAlive()) {
					e.igniteForSeconds(5f);
				}
			} else {
				hits += burn(owner, d, e, power, 4f, now, Techniques.innateTech(Origins.DISASTER_FLAMES, kind == Zones.METEOR ? 5 : 1));
				if (kind == Zones.METEOR && e.isAlive()) {
					addHeat(owner, d, e, 1, now, Techniques.innateTech(Origins.DISASTER_FLAMES, 5));
				} else if (e.isAlive()) {
					Vec3 v = e.getDeltaMovement();
					e.setDeltaMovement(v.x, 0.55, v.z);
					e.hurtMarked = true;
				}
			}
		}
		boolean pvpHit = lastCastPvpOrSparring;
		lastCastPvpOrSparring = prevPvp;
		PlayerTechniques.fx(level, kind == Zones.SPROUT ? FxPayload.ROOTS : FxPayload.FLAME_BURST, x, y + 0.5, z);
		if (hits > 0) {
			int tech = kind == Zones.FUGA ? Techniques.innateTech(Origins.SHRINE, 5)
					: kind == Zones.SPROUT ? Techniques.innateTech(Origins.DISASTER_PLANTS, 0)
					: Techniques.innateTech(Origins.DISASTER_FLAMES, kind == Zones.METEOR ? 5 : 1);
			PlayerTechniques.grantMastery(owner, tech, Techniques.xpPerHit(tech), pvpHit);
		}
	}

	static boolean onZonePulse(ServerLevel level, ServerPlayer owner, byte kind, double x, double y, double z, float radius,
			float power) {
		if (kind == Zones.ERUPTION || kind == Zones.METEOR || kind == Zones.SPROUT || kind == Zones.FUGA) {
			return false; // o aviso é o círculo do cliente (WARN_*); só age no fim
		}
		SorcererData d = SorcererAttachments.get(owner);
		long now = level.getServer().getTickCount();
		if (kind == Zones.GROVE && owner.distanceToSqr(x, y, z) <= radius * radius) {
			owner.heal(InnateKits.FIELD_HEAL);
		}
		List<LivingEntity> list = around(SCRATCH, level, x, y + 0.5, z, radius);
		int hits = 0;
		boolean prevPvp = lastCastPvpOrSparring;
		lastCastPvpOrSparring = false;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			if (hostile(owner, e)) {
				if (power > 0f) {
					hits += hurt(owner, d, e, power, true);
				}
				if (kind == Zones.FLAME) {
					e.igniteForSeconds(2f);
					if (e.isAlive()) {
						addHeat(owner, d, e, 0, now, Techniques.innateTech(Origins.DISASTER_FLAMES, 3));
					}
				} else if (kind == Zones.VORTEX && e.isAlive()) {
					double dx = x - e.getX(), dz = z - e.getZ();
					double len = Math.sqrt(dx * dx + dz * dz);
					if (len > 0.5) {
						e.push(dx / len * InnateKits.MAX_BLUE_PULL, 0.05, dz / len * InnateKits.MAX_BLUE_PULL);
						e.hurtMarked = true;
					}
				} else if (kind == Zones.CALTROPS) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, true));
				} else if (kind == Zones.GROVE) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 0, false, true));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, true));
				}
			}
		}
		boolean pvpHit = lastCastPvpOrSparring;
		lastCastPvpOrSparring = prevPvp;
		PlayerTechniques.fx(level, kind == Zones.FLAME ? FxPayload.FLAME_ZONE : kind == Zones.VORTEX ? FxPayload.VORTEX
				: kind == Zones.THORN ? FxPayload.THREAD : kind == Zones.CALTROPS ? FxPayload.IRON_BURST : FxPayload.DIRGE, x, y, z);
		if (hits > 0 && d.innate >= 0) {
			PlayerTechniques.grantMastery(owner, Techniques.innateTech(d.innate, 0), 4, pvpHit);
		}
		return false;
	}

	static void grantIf(ServerPlayer owner, int tech, int hits) {
		if (hits > 0) {
			PlayerTechniques.grantMastery(owner, tech, Techniques.xpPerHit(tech));
		}
	}

	// =====================================================================================
	// Ferramentas comuns
	// =====================================================================================

	static float magic(SorcererData d) {
		return TechniqueDamage.magic(d);
	}

	static float physical(SorcererData d) {
		return TechniqueDamage.physical(d);
	}

	public static int hurt(ServerPlayer p, SorcererData d, LivingEntity target, float amount, boolean area) {
		if (!target.isAlive() || target == p) {
			return 0;
		}
		float dmg = amount * OriginRules.outgoingMultiplier(p, d, target) * (area ? Origins.areaMultiplier(d) : 1f)
				* (1f + d.classBonus[com.sorcerersandcurses.logic.ClassTree.TECH_DMG]);
		if (com.sorcerersandcurses.logic.BindingVows.isActive(d, com.sorcerersandcurses.logic.BindingVows.REVEAL_TECH)) {
			dmg *= 1f + com.sorcerersandcurses.logic.BindingVows.REVEAL_INNATE_BONUS
					* com.sorcerersandcurses.logic.BindingVows.powerScale(d);
		}
		target.invulnerableTime = 0;
		boolean was = d.resolvingTechnique;
		d.resolvingTechnique = true;
		boolean hurt;
		try {
			hurt = target.hurt(p.damageSources().playerAttack(p), dmg);
		} finally {
			d.resolvingTechnique = was;
		}
		if (hurt) {
			TechIndicators.hit(target);
			if (target instanceof ServerPlayer || target instanceof com.sorcerersandcurses.quest.SparringEntity) {
				lastCastPvpOrSparring = true;
			}
		}
		return hurt && (target instanceof Enemy || (target instanceof Player op && p.canHarmPlayer(op))) ? 1 : 0;
	}

	public static boolean hostile(ServerPlayer p, LivingEntity e) {
		if (e == p || !e.isAlive() || e instanceof DecoyEntity || Summons.isTamed(e)) {
			return false;
		}
		if (e instanceof Player other) {
			return !other.isSpectator() && !other.isCreative() && p.canHarmPlayer(other);
		}
		if (e instanceof TrainingDummyEntity) {
			return true;
		}
		return e instanceof Enemy || (e instanceof Mob m && m.getTarget() == p);
	}

	private static int pvpCcTicks(LivingEntity e, int category, int baseTicks, long now) {
		if (!(e instanceof ServerPlayer sp)) {
			return baseTicks;
		}
		int eff = com.sorcerersandcurses.logic.CrowdControlLogic.apply(SorcererAttachments.get(sp), category, baseTicks, now);
		if (eff <= 0) {
			sp.displayClientMessage(Component.translatable("message.sorcerers.cc_immune"), true);
		}
		return eff;
	}

	private static long serverTick(LivingEntity e) {
		return e.level().getServer() != null ? e.level().getServer().getTickCount() : 0L;
	}

	public static void root(LivingEntity e, int ticks) {
		int eff = pvpCcTicks(e, com.sorcerersandcurses.logic.CrowdControlLogic.CAT_ROOT, ticks, serverTick(e));
		if (eff <= 0) {
			return;
		}
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, eff, 9, false, true));
		Vec3 v = e.getDeltaMovement();
		e.setDeltaMovement(0, Math.min(0, v.y), 0);
	}

	public static void stun(LivingEntity e, int ticks) {
		int eff = pvpCcTicks(e, com.sorcerersandcurses.logic.CrowdControlLogic.CAT_STUN, ticks, serverTick(e));
		if (eff <= 0) {
			return;
		}
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, eff, 5, false, true));
		e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, eff, 9, false, true));
	}

	public static void silence(LivingEntity e, int ticks, long now) {
		int eff = pvpCcTicks(e, com.sorcerersandcurses.logic.CrowdControlLogic.CAT_SILENCE, ticks, now);
		if (eff <= 0) {
			return;
		}
		TechIndicators.hit(e);
		if (e instanceof ServerPlayer sp) {
			SorcererData d = SorcererAttachments.get(sp);
			d.silencedUntil = Math.max(d.silencedUntil, now + eff);
		} else {
			stun(e, eff);
		}
		if (e.level() instanceof ServerLevel sl) {
			PlayerTechniques.fx(sl, FxPayload.SILENCE, e.getX(), e.getY(1.0), e.getZ());
		}
	}

	public static void blind(LivingEntity e, int ticks) {
		int eff = pvpCcTicks(e, com.sorcerersandcurses.logic.CrowdControlLogic.CAT_SILENCE, ticks, serverTick(e));
		if (eff <= 0) {
			return;
		}
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, eff, 0, false, true));
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, eff, 0, false, true));
	}

	static List<LivingEntity> around(List<LivingEntity> out, ServerLevel level, double x, double y, double z, double r) {
		out.clear();
		level.getEntities(LIVING, new AABB(x - r, y - r, z - r, x + r, y + r, z + r), ALIVE, out);
		return out;
	}

	public static List<LivingEntity> hostilesAround(List<LivingEntity> out, ServerPlayer p, double x, double y, double z, double r) {
		around(out, p.serverLevel(), x, y, z, r);
		double r2 = r * r;
		int n = 0;
		for (int i = 0; i < out.size(); i++) {
			LivingEntity e = out.get(i);
			double dx = e.getX() - x;
			double dz = e.getZ() - z;
			if (hostile(p, e) && dx * dx + dz * dz <= r2 && Math.abs(e.getY(0.5) - y) <= r) {
				out.set(n++, e);
			}
		}
		trim(out, n);
		return out;
	}

	public static List<LivingEntity> cone(List<LivingEntity> out, ServerPlayer p, double range, double minDot) {
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		around(out, p.serverLevel(), eye.x, eye.y, eye.z, range);
		int n = 0;
		for (int i = 0; i < out.size(); i++) {
			LivingEntity e = out.get(i);
			if (!hostile(p, e)) {
				continue;
			}
			double dx = e.getX() - eye.x;
			double dy = e.getY(0.5) - eye.y;
			double dz = e.getZ() - eye.z;
			double dist2 = dx * dx + dy * dy + dz * dz;
			if (dist2 > range * range) {
				continue;
			}
			double dot = dx * look.x + dy * look.y + dz * look.z;
			if (dist2 < 2.25 || (dot > 0 && dot * dot >= minDot * minDot * dist2)) {
				out.set(n++, e);
			}
		}
		trim(out, n);
		return out;
	}

	static void trim(List<LivingEntity> list, int size) {
		for (int i = list.size() - 1; i >= size; i--) {
			list.remove(i);
		}
	}

	public static LivingEntity rayTarget(ServerPlayer p, double range) {
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		Vec3 end = eye.add(look.x * range, look.y * range, look.z * range);
		BlockHitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		if (block.getType() != HitResult.Type.MISS) {
			end = block.getLocation();
		}
		AABB box = p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, box, RAY_FILTER);
		return hit != null && hit.getEntity() instanceof LivingEntity le ? le : null;
	}

	static Vec3 aimPoint(ServerPlayer p, double range) {
		LivingEntity hit = rayTarget(p, range);
		if (hit != null) {
			return hit.position();
		}
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		Vec3 end = eye.add(look.x * range, look.y * range, look.z * range);
		BlockHitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		return block.getType() != HitResult.Type.MISS ? block.getLocation() : end;
	}

	static Vec3 flatLook(ServerPlayer p) {
		Vec3 look = p.getLookAngle();
		double len = Math.sqrt(look.x * look.x + look.z * look.z);
		return len < 1e-4 ? new Vec3(0, 0, 1) : new Vec3(look.x / len, 0, look.z / len);
	}

	static void fxAhead(ServerLevel level, byte kind, ServerPlayer p, double dist) {
		Vec3 look = p.getLookAngle();
		PlayerTechniques.fx(level, kind, p.getX() + look.x * dist, p.getEyeY() - 0.3 + look.y * dist, p.getZ() + look.z * dist);
	}

	static void refuse(ServerPlayer p, String key) {
		p.displayClientMessage(Component.translatable(key), true);
	}

	public static void clear() {
		SCRATCH.clear();
		SCRATCH2.clear();
	}
}
