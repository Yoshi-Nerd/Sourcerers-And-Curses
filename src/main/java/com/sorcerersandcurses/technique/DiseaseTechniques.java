package com.sorcerersandcurses.technique;

import static com.sorcerersandcurses.technique.InnateTechniques.aimPoint;
import static com.sorcerersandcurses.technique.InnateTechniques.cone;
import static com.sorcerersandcurses.technique.InnateTechniques.grantIf;
import static com.sorcerersandcurses.technique.InnateTechniques.hostile;
import static com.sorcerersandcurses.technique.InnateTechniques.hostilesAround;
import static com.sorcerersandcurses.technique.InnateTechniques.hurt;
import static com.sorcerersandcurses.technique.InnateTechniques.stun;

import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.TechniqueDamage;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * As duas famílias da maldição de Doença (Feedback v4), no servidor: Miasma Venenoso (toxina que se
 * acumula e estoura) e Febre Contagiosa (dano por segundo que pula de um alvo para outro).
 *
 * Mesmas regras de {@link ElementTechniques}: um switch, listas reaproveitadas, buscas só no uso ou no
 * pulso de zona; marcas e zonas nos arrays fixos de {@link Marks} e {@link Zones}.
 */
public final class DiseaseTechniques {
	public static final int TOXIC_SPIT = 69, MIASMA_CLOUD = 70, ACID_BLOOD = 71, VENOM_BURST = 72, PUTRID_SWAMP = 73;
	public static final int FEVER_TOUCH = 74, CONTAGION = 75, DELIRIUM = 76, ROT = 77, EPIDEMIC = 78;

	static {
		if (!"toxic_spit".equals(Techniques.KEYS[TOXIC_SPIT]) || !"fever_touch".equals(Techniques.KEYS[FEVER_TOUCH])
				|| !"epidemic".equals(Techniques.KEYS[EPIDEMIC]) || Techniques.INNATE_END != EPIDEMIC + 1) {
			throw new IllegalStateException("Ids das técnicas de doença fora de ordem");
		}
	}

	// ---------- Números ----------
	/** Toxina: até 5 acúmulos por alvo, somem 10 s depois do último. */
	public static final int TOXIN_MAX = 5;
	public static final int TOXIN_TICKS = 200;
	/** Glândulas de Veneno (passivo): a cada 4 golpes corpo a corpo, um acúmulo de toxina. */
	public static final int GLAND_HITS = 4;
	/** Febre: 5 pulsos, um por segundo. */
	public static final int FEVER_PULSES = 5;
	public static final int FEVER_PERIOD = 20;
	/** Contágio Latente (passivo): a febre de quem morre pula para o inimigo mais perto até 6 blocos. */
	public static final double LATENT_RANGE = 6;
	public static final double CONTAGION_RADIUS = 5;

	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final List<LivingEntity> SCRATCH2 = new ArrayList<>();

	private DiseaseTechniques() {}

	static double targetRange(int tech) {
		return switch (tech) {
			case TOXIC_SPIT -> 18;
			case CONTAGION -> 16;
			case ROT -> 12;
			case FEVER_TOUCH -> 4.5;
			default -> 0;
		};
	}

	static int execute(ServerPlayer p, SorcererData d, int tech, LivingEntity target, float pot, float range, long now) {
		ServerLevel level = p.serverLevel();
		float mag = TechniqueDamage.magic(d) * pot;
		int hits = 0;
		switch (tech) {
			// ---------- Miasma Venenoso: cuspe, nuvem, aura, estouro, pântano ----------
			case TOXIC_SPIT -> {
				hits += hurt(p, d, target, 3f * mag, false);
				addToxin(p, target, 1, now);
				fx(level, FxPayload.TOXIN, target);
			}
			case MIASMA_CLOUD -> {
				Vec3 at = aimPoint(p, 12 * range);
				Zones.add(Zones.MIASMA, p, at.x, at.y, at.z, 4f, 0.5f * mag, now + 120, false);
				PlayerTechniques.fx(level, FxPayload.MIASMA, at.x, at.y, at.z);
			}
			case ACID_BLOOD -> {
				Zones.add(Zones.ACID, p, p.getX(), p.getY(), p.getZ(), 2.5f, 1f * mag, now + 160, true);
				InnateTechniques.selfBuffUntil = now + 160;
				fx(level, FxPayload.TOXIN, p);
			}
			case VENOM_BURST -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 16 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					int m = Marks.find(Marks.TOXIN, e, p);
					if (m < 0) {
						continue;
					}
					int stacks = Marks.stacks(m);
					Marks.removeAt(m);
					hits += hurt(p, d, e, 3f * mag * stacks, true);
					fx(level, FxPayload.TOXIN, e);
				}
			}
			case PUTRID_SWAMP -> {
				Zones.add(Zones.SWAMP, p, p.getX(), p.getY(), p.getZ(), (float) (8 * range), 1.5f * mag, now + 200, false);
				PlayerTechniques.fx(level, FxPayload.MIASMA, p.getX(), p.getY(), p.getZ());
			}

			// ---------- Febre Contagiosa: toque, contágio, delírio, podridão, epidemia ----------
			case FEVER_TOUCH -> {
				hits += hurt(p, d, target, 2f * mag, false);
				addFever(p, target, FEVER_PULSES, 1f * mag, now);
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true));
				fx(level, FxPayload.FEVER, target);
			}
			case CONTAGION -> {
				// Sem febre no alvo, ele pega uma curta; depois o que ele tem passa para quem está perto.
				if (Marks.find(Marks.FEVER, target, p) < 0) {
					addFever(p, target, 3, 1f * mag, now);
				}
				hits += hurt(p, d, target, 2f * mag, false);
				int fi = Marks.find(Marks.FEVER, target, p);
				int fever = fi >= 0 ? Marks.stacks(fi) : 0;
				float feverPower = fi >= 0 ? Marks.power(fi) : 0f;
				int ti = Marks.find(Marks.TOXIN, target, p);
				int toxin = ti >= 0 ? Marks.stacks(ti) : 0;
				List<LivingEntity> list = hostilesAround(SCRATCH, p, target.getX(), target.getY(0.5), target.getZ(), CONTAGION_RADIUS);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (e == target) {
						continue;
					}
					hits += hurt(p, d, e, 2f * mag, true);
					if (fever > 0) {
						addFever(p, e, Math.max(fever, 3), feverPower, now);
					}
					if (toxin > 0) {
						addToxin(p, e, toxin, now);
					}
					fx(level, FxPayload.FEVER, e);
				}
				fx(level, FxPayload.FEVER, target);
			}
			case DELIRIUM -> {
				List<LivingEntity> list = cone(SCRATCH, p, 6 * range, 0.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 2f * mag, true);
					e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, true));
					if (e instanceof Mob m) {
						m.setTarget(null);
					}
					stun(e, Origins.controlTicks(d, 20));
					fx(level, FxPayload.DELIRIUM, e);
				}
				InnateTechniques.fxAhead(level, FxPayload.DELIRIUM, p, 3);
			}
			case ROT -> {
				float dmg = 4f * mag * (Marks.find(Marks.FEVER, target, p) >= 0 ? 2f : 1f);
				hits += hurt(p, d, target, dmg, false);
				target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0, false, true));
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, true));
				fx(level, FxPayload.FEVER, target);
			}
			case EPIDEMIC -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 10 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 6f * mag, true);
					addFever(p, e, FEVER_PULSES, 1f * mag, now);
					fx(level, FxPayload.FEVER, e);
				}
				PlayerTechniques.fx(level, FxPayload.MIASMA, p.getX(), p.getY(), p.getZ());
			}
			default -> {
			}
		}
		return hits;
	}

	// =====================================================================================
	// Marcas e zonas
	// =====================================================================================

	static int markTech(byte kind) {
		return kind == Marks.FEVER ? FEVER_TOUCH : kind == Marks.TOXIN ? TOXIC_SPIT : -1;
	}

	static int zoneTech(byte kind) {
		return switch (kind) {
			case Zones.MIASMA -> MIASMA_CLOUD;
			case Zones.ACID -> ACID_BLOOD;
			case Zones.SWAMP -> PUTRID_SWAMP;
			default -> -1;
		};
	}

	/** Um acúmulo de toxina: também envenena por 3 s. */
	public static void addToxin(ServerPlayer owner, LivingEntity target, int stacks, long now) {
		if (!target.isAlive()) {
			return;
		}
		Marks.add(Marks.TOXIN, target, owner, now + TOXIN_TICKS, Long.MAX_VALUE, stacks, TOXIN_MAX, 0f);
		target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, true));
	}

	/** Febre: {@code pulses} pulsos de {@code power}, um por segundo. */
	public static void addFever(ServerPlayer owner, LivingEntity target, int pulses, float power, long now) {
		if (!target.isAlive()) {
			return;
		}
		Marks.add(Marks.FEVER, target, owner, now + (pulses + 1L) * FEVER_PERIOD, now + FEVER_PERIOD, pulses, FEVER_PULSES, power);
	}

	static void onMarkDue(ServerPlayer owner, LivingEntity target, byte kind, int stacks, float power) {
		if (kind != Marks.FEVER) {
			return;
		}
		SorcererData d = SorcererAttachments.get(owner);
		ServerLevel level = owner.serverLevel();
		long now = level.getServer().getTickCount();
		int hit = hurt(owner, d, target, power, false);
		target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 0, false, true));
		fx(level, FxPayload.FEVER, target);
		if (stacks > 1 && target.isAlive()) {
			int i = Marks.add(Marks.FEVER, target, owner, now + (long) stacks * FEVER_PERIOD, now + FEVER_PERIOD, 0, stacks, power);
			if (i >= 0) {
				Marks.setStacks(i, stacks - 1);
			}
		}
		grantIf(owner, FEVER_TOUCH, hit);
	}

	/** @return acertos úteis no pulso */
	static int zonePulse(ServerLevel level, ServerPlayer owner, SorcererData d, byte kind, double x, double y, double z,
			float radius, float power, List<LivingEntity> list, long now) {
		double r2 = radius * radius;
		int hits = 0;
		switch (kind) {
			case Zones.MIASMA, Zones.ACID, Zones.SWAMP -> {
				boolean swamp = kind == Zones.SWAMP;
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (!hostile(owner, e) || e.distanceToSqr(x, e.getY(), z) > r2) {
						continue;
					}
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, swamp ? 1 : 0, false, true));
					if (swamp) {
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, true));
						// Um acúmulo de toxina por segundo no pântano (pulsos alternados).
						if (((now / Zones.PERIOD) & 1) == 0) {
							Marks.add(Marks.TOXIN, e, owner, now + TOXIN_TICKS, Long.MAX_VALUE, 1, TOXIN_MAX, 0f);
						}
					}
					hits += hurt(owner, d, e, power, true);
				}
				if (kind != Zones.ACID || hits > 0) {
					PlayerTechniques.fx(level, kind == Zones.ACID ? FxPayload.TOXIN : FxPayload.MIASMA, x, y + (kind == Zones.ACID ? 1 : 0), z);
				}
			}
			default -> {
			}
		}
		return hits;
	}

	// =====================================================================================
	// Passivos
	// =====================================================================================

	/** Glândulas de Veneno: conta os golpes corpo a corpo; a cada {@link #GLAND_HITS}, um acúmulo de toxina. */
	public static void onMelee(ServerPlayer p, SorcererData d, LivingEntity target, long now) {
		if (!hostile(p, target)) {
			return;
		}
		if (++d.venomHits >= GLAND_HITS) {
			d.venomHits = 0;
			addToxin(p, target, 1, now);
			fx(p.serverLevel(), FxPayload.TOXIN, target);
		}
	}

	/** Contágio Latente: a febre de quem morreu pula para o inimigo mais perto (até 6 blocos). */
	public static void onKill(ServerPlayer p, LivingEntity dead) {
		int i = Marks.find(Marks.FEVER, dead, p);
		if (i < 0) {
			return;
		}
		int stacks = Math.max(Marks.stacks(i), 3);
		float power = Marks.power(i);
		List<LivingEntity> list = hostilesAround(SCRATCH2, p, dead.getX(), dead.getY(0.5), dead.getZ(), LATENT_RANGE);
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (int k = 0; k < list.size(); k++) {
			LivingEntity e = list.get(k);
			double dist = e.distanceToSqr(dead);
			if (e != dead && dist < bestDist) {
				best = e;
				bestDist = dist;
			}
		}
		SCRATCH2.clear();
		if (best != null) {
			addFever(p, best, stacks, power, p.serverLevel().getServer().getTickCount());
			fx(p.serverLevel(), FxPayload.FEVER, best);
		}
	}

	private static void fx(ServerLevel level, byte kind, Entity e) {
		PlayerTechniques.fx(level, kind, e.getX(), e.getY(0.5), e.getZ());
	}

	public static void clear() {
		SCRATCH.clear();
		SCRATCH2.clear();
	}
}
