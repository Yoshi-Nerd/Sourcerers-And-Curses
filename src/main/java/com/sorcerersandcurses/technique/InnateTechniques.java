package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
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
 * As 6 técnicas inatas da 1.0 (30 habilidades), executadas no servidor. As 7 famílias do Feedback v3
 * ficam em {@link ElementTechniques}; este arquivo só as encaminha.
 *
 * Cada habilidade é um caso do switch: sem objeto por habilidade, sem reflexão. Buscas de alvo só no
 * uso (ou no pulso de 10 ticks de uma zona), numa caixa justa, para listas reaproveitadas. Os números
 * de cada habilidade estão em docs/BALANCEAMENTO.md.
 */
public final class InnateTechniques {
	// ids (Techniques.INNATE_BASE + família × 5 + habilidade); conferidos no bloco estático.
	public static final int THREAD_BIND = 4, THREAD_TRAP = 5, THREAD_PULL = 6, THREAD_SHARE = 7, THREAD_COCOON = 8;
	public static final int VOTIVE_CANDLE = 9, FLAME_CIRCLE = 10, VOTIVE_BREATH = 11, PROCESSION = 12, PYRE = 13;
	public static final int IRON_SEED = 14, IRON_BLOOM = 15, IRON_FIST = 16, IRON_THORNS = 17, IRON_FOREST = 18;
	public static final int FUNERAL_TOLL = 19, ECHO = 20, DIRGE = 21, DOUBLE_TOLL = 22, JUDGMENT_BELL = 23;
	public static final int MIRROR_REFLECT = 24, MIRROR_CLONE = 25, MIRROR_COUNTER = 26, MIRROR_SHATTER = 27, MIRROR_GALLERY = 28;
	public static final int ASH_STEP = 29, ASH_CLOUD = 30, ASH_BLADES = 31, ASH_WAVE = 32, ASH_STORM = 33;

	static {
		if (!"thread_bind".equals(Techniques.KEYS[THREAD_BIND]) || !"ash_storm".equals(Techniques.KEYS[ASH_STORM])
				|| !"funeral_toll".equals(Techniques.KEYS[FUNERAL_TOLL]) || ElementTechniques.GALE_BURST != ASH_STORM + 1) {
			throw new IllegalStateException("Ids das técnicas inatas fora de ordem");
		}
	}

	// ---------- Números (ticks, blocos, dano base antes da escala) ----------
	static final double RAY_RANGE = 16;
	static final double CANDLE_RANGE = 20;
	static final int LINK_TICKS = 160;
	static final int MAX_TRAPS = 3;
	static final int MAX_DECOYS = 3;
	public static final float SHARE_RATIO = 0.4f;
	public static final float IRON_FIST_BONUS = 1.3f;
	public static final float THORNS_REFLECT = 0.3f;
	public static final float REFLECT_MULTIPLIER = 1.2f;
	public static final float COUNTER_MULTIPLIER = 1.5f;

	/** Listas reaproveitadas (só a thread do servidor usa). A segunda serve a explosões dentro de um laço. */
	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final List<LivingEntity> SCRATCH2 = new ArrayList<>();
	private static final List<DecoyEntity> DECOYS = new ArrayList<>();
	private static final List<Mob> MOBS = new ArrayList<>();
	private static final EntityTypeTest<Entity, LivingEntity> LIVING = EntityTypeTest.forClass(LivingEntity.class);
	private static final EntityTypeTest<Entity, Mob> MOB = EntityTypeTest.forClass(Mob.class);
	private static final Predicate<LivingEntity> ALIVE = LivingEntity::isAlive;
	private static final Predicate<Mob> MOB_ALIVE = Mob::isAlive;
	private static final Predicate<Entity> RAY_FILTER = e -> e instanceof LivingEntity le && le.isAlive() && !e.isSpectator()
			&& e.isPickable() && !(e instanceof DecoyEntity);
	/** Evita que o dano espalhado pelos fios se espalhe de novo. */
	private static boolean sharing;
	/** Efeito em si mesmo das famílias novas (até quando), para o selo do HUD. Zerado a cada uso. */
	static long selfBuffUntil;

	private InnateTechniques() {}

	// =====================================================================================
	// Uso
	// =====================================================================================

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
		float range = Origins.rangeMultiplier(d);
		LivingEntity target = null;
		// Habilidades com alvo: sem alvo, nada é gasto.
		switch (tech) {
			case THREAD_BIND, ECHO, ASH_BLADES -> target = rayTarget(p, RAY_RANGE * range);
			case VOTIVE_CANDLE -> target = rayTarget(p, CANDLE_RANGE * range);
			case IRON_BLOOM -> {
				target = rayTarget(p, RAY_RANGE * range);
				if (target != null && !Marks.has(Marks.SEED, target, p)) {
					target = null;
				}
			}
			case THREAD_PULL -> {
				if (!hasMarks(Marks.LINK, p)) {
					refuse(p, "message.sorcerers.no_links");
					return false;
				}
			}
			default -> {
			}
		}
		double need = ElementTechniques.targetRange(tech);
		if (need > 0) {
			target = rayTarget(p, need * range);
		}
		if ((tech == THREAD_BIND || tech == ECHO || tech == VOTIVE_CANDLE || tech == IRON_BLOOM || tech == ASH_BLADES || need > 0)
				&& target == null) {
			refuse(p, "message.sorcerers.no_target");
			return false;
		}
		// Braço-Lâmina: desligar é de graça.
		if (tech == ElementTechniques.BLADE_ARM && d.bladeArm) {
			ElementTechniques.setBladeArm(p, d, false);
			TechIndicators.self(p, tech, 0);
			return true;
		}
		if (!EnergyLogic.trySpend(d, Techniques.cost(d, tech), now)) {
			return false;
		}
		float potency = Techniques.potency(Techniques.masteryLevel(d, tech)) * EnergyLogic.consumeMomentum(d);
		// Efeitos em si mesmo: o que a habilidade estender aqui vira um selo no HUD com o tempo restante.
		long share = d.shareUntil, seed = d.seedPrimedUntil, fist = d.ironFistUntil, thorns = d.thornsUntil;
		long reflect = d.reflectUntil, counter = d.counterUntil, reflectAll = d.reflectAllUntil;
		ServerPlayer prevCaster = TechIndicators.currentCaster();
		int prevTech = TechIndicators.current();
		TechIndicators.push(p, tech);
		int hits;
		selfBuffUntil = 0L;
		try {
			hits = Techniques.family(tech) >= Origins.HOWLING_WIND
					? ElementTechniques.execute(p, d, tech, target, potency, range, now)
					: execute(p, d, tech, target, potency, range, now);
			// Passivo do Trovão Carmesim: cada técnica da família carrega o próximo golpe.
			if (d.innate == Origins.CRIMSON_THUNDER) {
				d.staticUntil = now + ElementTechniques.STATIC_TICKS;
			}
		} finally {
			TechIndicators.pop(prevCaster, prevTech);
		}
		long selfUntil = Math.max(Math.max(grew(share, d.shareUntil), grew(seed, d.seedPrimedUntil)),
				Math.max(Math.max(grew(fist, d.ironFistUntil), grew(thorns, d.thornsUntil)),
						Math.max(grew(reflect, d.reflectUntil), Math.max(grew(counter, d.counterUntil), grew(reflectAll, d.reflectAllUntil)))));
		selfUntil = Math.max(selfUntil, selfBuffUntil);
		if (selfUntil > now) {
			TechIndicators.self(p, tech, selfUntil - now);
		} else if (tech == ASH_STEP || tech == MIRROR_CLONE || ElementTechniques.instantSelf(tech)) {
			TechIndicators.self(p, tech, 0);
		}
		if (hits > 0) {
			PlayerTechniques.grantMastery(p, tech, Techniques.xpPerHit(tech));
		}
		return true;
	}

	/** Novo "até" se a habilidade estendeu o campo, senão 0. */
	private static long grew(long before, long after) {
		return after > before ? after : 0L;
	}

	private static int execute(ServerPlayer p, SorcererData d, int tech, LivingEntity target, float pot, float range, long now) {
		ServerLevel level = p.serverLevel();
		float mag = magic(d) * pot;
		float phys = physical(d) * pot;
		int hits = 0;
		switch (tech) {
			// ---------- Fios Cinzentos ----------
			case THREAD_BIND -> {
				hits += hurt(p, d, target, 3f * mag, false);
				root(target, Origins.rootTicks(d, 40));
				Marks.add(Marks.LINK, target, p, now + LINK_TICKS, Long.MAX_VALUE, 1, 1, 0f);
				fxLine(level, FxPayload.THREAD, p, target);
			}
			case THREAD_TRAP -> {
				Vec3 at = aimPoint(p, 12 * range);
				if (Zones.countOf(Zones.TRAP, p) >= MAX_TRAPS) {
					Zones.removeAt(Zones.oldest(Zones.TRAP, p));
				}
				Zones.add(Zones.TRAP, p, at.x, at.y, at.z, 2.5f, 2f * mag, now + 300, false);
				PlayerTechniques.fx(level, FxPayload.TRAP_SET, at.x, at.y, at.z);
			}
			case THREAD_PULL -> {
				for (int i = 0; i < Marks.count(); i++) {
					if (Marks.kind(i) != Marks.LINK || Marks.owner(i) != p) {
						continue;
					}
					LivingEntity e = Marks.target(i);
					if (!e.isAlive() || e.distanceToSqr(p) > 24 * 24 * range * range) {
						continue;
					}
					Vec3 dir = p.position().subtract(e.position());
					double dist = dir.length();
					if (dist > 1.5) {
						double s = Math.min(1.8, dist * 0.22) / dist;
						e.setDeltaMovement(dir.x * s, 0.3, dir.z * s);
						e.hurtMarked = true;
					}
					hits += hurt(p, d, e, 4f * mag, false);
					stun(e, 10);
					PlayerTechniques.fx(level, FxPayload.THREAD, e.getX(), e.getY(0.5), e.getZ());
				}
			}
			case THREAD_SHARE -> {
				d.shareUntil = now + 200;
				PlayerTechniques.fx(level, FxPayload.THREAD, p.getX(), p.getY(0.6), p.getZ());
			}
			case THREAD_COCOON -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 6 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 6f * mag, true);
					root(e, Origins.rootTicks(d, 80));
					Marks.add(Marks.LINK, e, p, now + 200, Long.MAX_VALUE, 1, 1, 0f);
				}
				PlayerTechniques.fx(level, FxPayload.TRAP_SNAP, p.getX(), p.getY(0.5), p.getZ());
			}

			// ---------- Chama Votiva ----------
			case VOTIVE_CANDLE -> {
				hits += hurt(p, d, target, 1.5f * mag, false);
				Marks.add(Marks.CANDLE, target, p, now + 200, Long.MAX_VALUE, 1, 3, 5f * mag);
				PlayerTechniques.fx(level, FxPayload.CANDLE, target.getX(), target.getY(1.0), target.getZ());
			}
			case FLAME_CIRCLE -> {
				Vec3 at = aimPoint(p, 10 * range);
				Zones.add(Zones.FLAME, p, at.x, at.y, at.z, 4f, 1.5f * mag, now + 100, false);
				PlayerTechniques.fx(level, FxPayload.FLAME_ZONE, at.x, at.y, at.z);
			}
			case VOTIVE_BREATH -> {
				List<LivingEntity> list = cone(SCRATCH, p, 6 * range, 0.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 5f * mag, true);
					e.igniteForSeconds(4f);
					detonateCandle(e);
				}
				fxAhead(level, FxPayload.FLAME_BURST, p, 3);
			}
			case PROCESSION -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 8 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					Marks.add(Marks.CANDLE, e, p, now + 200, Long.MAX_VALUE, 1, 3, 5f * mag);
					PlayerTechniques.fx(level, FxPayload.CANDLE, e.getX(), e.getY(1.0), e.getZ());
					hits++;
				}
			}
			case PYRE -> {
				int detonated = 0;
				for (int i = Marks.count() - 1; i >= 0; i--) {
					if (i >= Marks.count() || Marks.kind(i) != Marks.CANDLE || Marks.owner(i) != p) {
						continue;
					}
					LivingEntity e = Marks.target(i);
					int stacks = Marks.stacks(i);
					float power = Marks.power(i);
					Marks.removeAt(i);
					hits += explodeCandle(p, e, stacks, power * 2f);
					Zones.add(Zones.FLAME, p, e.getX(), e.getY(), e.getZ(), 2.5f, 1.5f * mag, now + 60, false);
					detonated++;
				}
				if (detonated == 0) {
					List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 4 * range);
					for (int i = 0; i < list.size(); i++) {
						hits += hurt(p, d, list.get(i), 6f * mag, true);
						list.get(i).igniteForSeconds(4f);
					}
					PlayerTechniques.fx(level, FxPayload.FLAME_BURST, p.getX(), p.getY(0.5), p.getZ());
				}
			}

			// ---------- Sementes de Ferro ----------
			case IRON_SEED -> {
				d.seedPrimedUntil = now + 60;
				PlayerTechniques.fx(level, FxPayload.IRON_SEED, p.getX(), p.getY(0.6), p.getZ());
			}
			case IRON_BLOOM -> {
				int i = Marks.find(Marks.SEED, target, p);
				int stacks = i >= 0 ? Marks.stacks(i) : 1;
				float power = i >= 0 ? Marks.power(i) : 2f * phys;
				if (i >= 0) {
					Marks.removeAt(i);
				}
				hits += burstSeed(p, target, stacks, power * 1.5f);
				root(target, Origins.rootTicks(d, 30));
			}
			case IRON_FIST -> {
				d.ironFistUntil = now + 120;
				PlayerTechniques.fx(level, FxPayload.IRON_SEED, p.getX(), p.getY(0.6), p.getZ());
			}
			case IRON_THORNS -> {
				d.thornsUntil = now + 160;
				PlayerTechniques.fx(level, FxPayload.IRON_SEED, p.getX(), p.getY(0.6), p.getZ());
			}
			case IRON_FOREST -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 5 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 8f * phys, true);
					e.push(0, 0.6, 0);
					e.hurtMarked = true;
					plantSeed(p, d, e, 2, now);
				}
				PlayerTechniques.fx(level, FxPayload.IRON_BURST, p.getX(), p.getY(), p.getZ());
			}

			// ---------- Sino Fúnebre ----------
			case FUNERAL_TOLL -> {
				List<LivingEntity> list = cone(SCRATCH, p, 8 * range, 0.42);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 4f * mag, true);
					silence(e, Origins.silenceTicks(d, 40), now);
				}
				fxAhead(level, FxPayload.BELL, p, 2);
			}
			case ECHO -> {
				Marks.add(Marks.ECHO, target, p, now + 60, now + 30, 1, 1, 5f * mag);
				PlayerTechniques.fx(level, FxPayload.SILENCE, target.getX(), target.getY(1.0), target.getZ());
				hits++;
			}
			case DIRGE -> {
				Zones.add(Zones.DIRGE, p, p.getX(), p.getY(), p.getZ(), (float) (6 * range), 0.6f * mag, now + 120, true);
				PlayerTechniques.fx(level, FxPayload.DIRGE, p.getX(), p.getY(0.5), p.getZ());
			}
			case DOUBLE_TOLL -> {
				// Dobre Duplo: cada Eco seu ressoa duas vezes agora (com silêncio). Sem ecos, uma badalada curta em volta.
				int rung = 0;
				for (int i = Marks.count() - 1; i >= 0; i--) {
					if (i >= Marks.count() || Marks.kind(i) != Marks.ECHO || Marks.owner(i) != p) {
						continue;
					}
					LivingEntity e = Marks.target(i);
					float power = Math.max(Marks.power(i), 5f * mag);
					Marks.removeAt(i);
					hits += echoBurst(p, d, e, power, now) + echoBurst(p, d, e, power, now);
					rung++;
				}
				if (rung == 0) {
					List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 4 * range);
					for (int i = 0; i < list.size(); i++) {
						LivingEntity e = list.get(i);
						hits += hurt(p, d, e, 5f * mag, true);
						silence(e, Origins.silenceTicks(d, 40), now);
					}
				}
				PlayerTechniques.fx(level, FxPayload.BELL_BIG, p.getX(), p.getY(0.5), p.getZ());
			}
			case JUDGMENT_BELL -> {
				LivingEntity aimed = rayTarget(p, 20 * range);
				Vec3 at = aimed != null ? aimed.position() : aimPoint(p, 20 * range);
				List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 4);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 14f * mag, true);
					silence(e, Origins.silenceTicks(d, 60), now);
				}
				PlayerTechniques.fx(level, FxPayload.BELL_BIG, at.x, at.y + 0.5, at.z);
			}

			// ---------- Espelho Partido ----------
			case MIRROR_REFLECT -> {
				d.reflectUntil = now + 80;
				PlayerTechniques.fx(level, FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
			}
			case MIRROR_CLONE -> {
				List<DecoyEntity> decoys = decoysOf(p);
				if (decoys.size() >= MAX_DECOYS) {
					decoys.get(0).vanish();
				}
				DecoyEntity decoy = DecoyEntity.spawn(p, p.getX(), p.getY(), p.getZ(), DecoyEntity.LIFETIME);
				p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
				hits += retarget(p, decoy, 16 * range);
				PlayerTechniques.fx(level, FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
			}
			case MIRROR_COUNTER -> {
				d.counterUntil = now + 20;
				PlayerTechniques.fx(level, FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
			}
			case MIRROR_SHATTER -> {
				List<DecoyEntity> decoys = decoysOf(p);
				if (decoys.isEmpty()) {
					hits += shatterAt(p, d, p.getX(), p.getY(0.5), p.getZ(), 3, 5f * mag);
				}
				for (int i = 0; i < decoys.size(); i++) {
					DecoyEntity decoy = decoys.get(i);
					hits += shatterAt(p, d, decoy.getX(), decoy.getY(0.5), decoy.getZ(), 4, 7f * mag);
					decoy.discard();
				}
			}
			case MIRROR_GALLERY -> {
				DecoyEntity first = null;
				for (int k = 0; k < 3; k++) {
					double a = k * (Math.PI * 2 / 3) + p.getYRot() * Math.PI / 180;
					DecoyEntity decoy = DecoyEntity.spawn(p, p.getX() + Math.cos(a) * 2, p.getY(), p.getZ() + Math.sin(a) * 2,
							DecoyEntity.LIFETIME);
					if (first == null) {
						first = decoy;
					}
				}
				p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
				d.reflectAllUntil = now + 100;
				hits += retarget(p, first, 16 * range);
				PlayerTechniques.fx(level, FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
			}

			// ---------- Maré de Cinzas ----------
			case ASH_STEP -> {
				Vec3 dir = flatLook(p);
				p.setDeltaMovement(dir.x * 1.6, 0.15, dir.z * 1.6);
				p.hurtMarked = true; // o servidor manda o impulso ao cliente
				ashTrail(p, dir, 0.5f * mag, now);
			}
			case ASH_CLOUD -> {
				Zones.add(Zones.ASH, p, p.getX(), p.getY(), p.getZ(), 4f, 0.5f * mag, now + 120, false);
				PlayerTechniques.fx(level, FxPayload.ASH_ZONE, p.getX(), p.getY(), p.getZ());
			}
			case ASH_BLADES -> {
				// Investida de Cinzas: atravessa até o alvo mirado, corta e cega; deixa cinzas no caminho.
				Vec3 from = p.position();
				Vec3 to = target.position();
				Vec3 dir = to.subtract(from);
				double dist = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
				if (dist > 1.6) {
					double k = (dist - 1.2) / dist;
					p.teleportTo(from.x + dir.x * k, to.y, from.z + dir.z * k);
					p.resetFallDistance();
				}
				hits += hurt(p, d, target, 5f * mag, false);
				blind(target, Origins.controlTicks(d, 60));
				Zones.add(Zones.ASH, p, (from.x + to.x) / 2, from.y, (from.z + to.z) / 2, 2f, 0.5f * mag, now + 60, false);
				PlayerTechniques.fx(level, FxPayload.ASH, target.getX(), target.getY(0.5), target.getZ());
			}
			case ASH_WAVE -> {
				Vec3 dir = flatLook(p);
				double len = 10 * range;
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX() + dir.x * len / 2, p.getY(0.5),
						p.getZ() + dir.z * len / 2, len / 2 + 1);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					double rx = e.getX() - p.getX();
					double rz = e.getZ() - p.getZ();
					double along = rx * dir.x + rz * dir.z;
					double side = Math.abs(rx * dir.z - rz * dir.x);
					if (along < 0 || along > len || side > 2.0) {
						continue;
					}
					e.setDeltaMovement(dir.x * 1.2, 0.3, dir.z * 1.2);
					e.hurtMarked = true;
					blind(e, Origins.controlTicks(d, 60));
					hits += hurt(p, d, e, 4f * mag, true);
				}
				ashTrail(p, dir, 0.5f * mag, now);
				fxAhead(level, FxPayload.ASH, p, 4);
			}
			case ASH_STORM -> {
				Zones.add(Zones.ASH_STORM, p, p.getX(), p.getY(), p.getZ(), (float) (8 * range), 1.5f * mag, now + 160, true);
				PlayerTechniques.fx(level, FxPayload.ASH_ZONE, p.getX(), p.getY(), p.getZ());
			}
			default -> {
			}
		}
		return hits;
	}

	// =====================================================================================
	// Marcas e zonas
	// =====================================================================================

	/** Uma marca chegou na hora (semente cresce, eco ressoa) ou a vela venceu. */
	static void onMarkDue(ServerPlayer owner, LivingEntity target, byte kind, int stacks, float power, boolean triggered) {
		ServerPlayer prevCaster = TechIndicators.currentCaster();
		int prevTech = TechIndicators.current();
		TechIndicators.push(owner, kind == Marks.SEED ? IRON_BLOOM : kind == Marks.CANDLE ? VOTIVE_CANDLE : kind == Marks.ECHO ? ECHO
				: ElementTechniques.markTech(kind));
		try {
			markDue(owner, target, kind, stacks, power);
		} finally {
			TechIndicators.pop(prevCaster, prevTech);
		}
	}

	private static void markDue(ServerPlayer owner, LivingEntity target, byte kind, int stacks, float power) {
		switch (kind) {
			case Marks.SEED -> burstSeed(owner, target, stacks, power);
			case Marks.CANDLE -> explodeCandle(owner, target, stacks, power);
			case Marks.ECHO -> {
				SorcererData d = SorcererAttachments.get(owner);
				if (echoBurst(owner, d, target, power, owner.serverLevel().getServer().getTickCount()) > 0) {
					PlayerTechniques.grantMastery(owner, ECHO, Techniques.xpPerHit(ECHO));
				}
			}
			default -> ElementTechniques.onMarkDue(owner, target, kind, stacks, power);
		}
	}

	/** O eco ressoa num raio de 3 em volta do alvo: dano e silêncio curto. */
	private static int echoBurst(ServerPlayer owner, SorcererData d, LivingEntity target, float power, long now) {
		List<LivingEntity> list = hostilesAround(SCRATCH2, owner, target.getX(), target.getY(0.5), target.getZ(), 3);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			hits += hurt(owner, d, e, power, true);
			silence(e, Origins.silenceTicks(d, 20), now);
		}
		PlayerTechniques.fx(owner.serverLevel(), FxPayload.BELL, target.getX(), target.getY(0.5), target.getZ());
		return hits;
	}

	/** Uma zona com efeito no fim (Queda da Montanha) acabou. */
	static void onZoneEnd(ServerLevel level, ServerPlayer owner, byte kind, double x, double y, double z, float radius, float power) {
		ServerPlayer prevCaster = TechIndicators.currentCaster();
		int prevTech = TechIndicators.current();
		TechIndicators.push(owner, ElementTechniques.zoneTech(kind));
		try {
			ElementTechniques.zoneEnd(level, owner, kind, x, y, z, radius, power);
		} finally {
			TechIndicators.pop(prevCaster, prevTech);
		}
	}

	/**
	 * Pulso de uma zona (a cada 10 ticks).
	 * @return true se a zona se consumiu (armadilha disparada)
	 */
	static boolean onZonePulse(ServerLevel level, ServerPlayer owner, byte kind, double x, double y, double z, float radius,
			float power) {
		ServerPlayer prevCaster = TechIndicators.currentCaster();
		int prevTech = TechIndicators.current();
		TechIndicators.push(owner, kind == Zones.FLAME ? FLAME_CIRCLE : kind == Zones.TRAP ? THREAD_TRAP : kind == Zones.ASH ? ASH_CLOUD
				: kind == Zones.DIRGE ? DIRGE : kind == Zones.ASH_STORM ? ASH_STORM : ElementTechniques.zoneTech(kind));
		try {
			return zonePulse(level, owner, kind, x, y, z, radius, power);
		} finally {
			TechIndicators.pop(prevCaster, prevTech);
		}
	}

	private static boolean zonePulse(ServerLevel level, ServerPlayer owner, byte kind, double x, double y, double z, float radius,
			float power) {
		SorcererData d = SorcererAttachments.get(owner);
		long now = level.getServer().getTickCount();
		List<LivingEntity> list = around(SCRATCH, level, x, y + 0.5, z, kind == Zones.TRAP ? 3.0 : radius);
		int hits = 0;
		switch (kind) {
			case Zones.TRAP -> {
				boolean triggered = false;
				double r2 = radius * radius;
				for (int i = 0; i < list.size(); i++) {
					if (hostile(owner, list.get(i)) && list.get(i).distanceToSqr(x, y, z) <= r2) {
						triggered = true;
						break;
					}
				}
				if (!triggered) {
					return false;
				}
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (hostile(owner, e)) {
						hits += hurt(owner, d, e, power, true);
						root(e, Origins.rootTicks(d, 60));
						Marks.add(Marks.LINK, e, owner, now + LINK_TICKS, Long.MAX_VALUE, 1, 1, 0f);
					}
				}
				PlayerTechniques.fx(level, FxPayload.TRAP_SNAP, x, y + 0.3, z);
				grantIf(owner, THREAD_TRAP, hits);
				return true;
			}
			case Zones.FLAME -> {
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (hostile(owner, e)) {
						hits += hurt(owner, d, e, power, true);
						if (e.getRemainingFireTicks() < 40) {
							e.setRemainingFireTicks(40);
						}
					}
				}
				PlayerTechniques.fx(level, FxPayload.FLAME_ZONE, x, y, z);
				grantIf(owner, FLAME_CIRCLE, hits > 0 ? 1 : 0);
			}
			case Zones.ASH, Zones.ASH_STORM -> {
				boolean storm = kind == Zones.ASH_STORM;
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (hostile(owner, e)) {
						blind(e, 40);
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, true));
						if (power > 0f) {
							hits += hurt(owner, d, e, power, true);
						}
					} else if (e instanceof Player ally && !ally.isSpectator()) {
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, storm ? 1 : 0, false, true));
						if (storm) {
							e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, false, true));
						}
					}
				}
				PlayerTechniques.fx(level, FxPayload.ASH_ZONE, x, y, z);
				grantIf(owner, storm ? ASH_STORM : ASH_CLOUD, hits > 0 ? 1 : 0);
			}
			case Zones.DIRGE -> {
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (hostile(owner, e)) {
						hits += hurt(owner, d, e, power, true);
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, true));
						e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
					}
				}
				PlayerTechniques.fx(level, FxPayload.DIRGE, x, y + 0.5, z);
				grantIf(owner, DIRGE, hits > 0 ? 1 : 0);
			}
			default -> ElementTechniques.zonePulse(level, owner, d, kind, x, y, z, radius, power, list, now);
		}
		return false;
	}

	static void grantIf(ServerPlayer owner, int tech, int hits) {
		if (hits > 0) {
			PlayerTechniques.grantMastery(owner, tech, Techniques.xpPerHit(tech));
		}
	}

	// ---------- Velas ----------

	/** Alvo com vela atacou (gastou energia): a vela explode. */
	public static void detonateCandle(LivingEntity e) {
		int i = Marks.find(Marks.CANDLE, e, null);
		if (i < 0) {
			return;
		}
		ServerPlayer owner = Marks.owner(i);
		int stacks = Marks.stacks(i);
		float power = Marks.power(i);
		Marks.removeAt(i);
		explodeCandle(owner, e, stacks, power);
	}

	private static int explodeCandle(ServerPlayer owner, LivingEntity at, int stacks, float power) {
		SorcererData d = SorcererAttachments.get(owner);
		List<LivingEntity> list = hostilesAround(SCRATCH2, owner, at.getX(), at.getY(0.5), at.getZ(), 3);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			hits += hurt(owner, d, e, power * stacks, true);
			e.igniteForSeconds(2f);
		}
		PlayerTechniques.fx(owner.serverLevel(), FxPayload.FLAME_BURST, at.getX(), at.getY(0.6), at.getZ());
		grantIf(owner, VOTIVE_CANDLE, hits);
		return hits;
	}

	// ---------- Sementes ----------

	/** Soco com a Semente preparada ou com o Punho de Ferro ativo planta uma semente. */
	public static void plantSeed(ServerPlayer p, SorcererData d, LivingEntity target, int stacks, long now) {
		float power = com.sorcerersandcurses.logic.TechniqueDamage.seedPower(d, Techniques.potency(Techniques.masteryLevel(d, IRON_SEED)));
		Marks.add(Marks.SEED, target, p, now + 80, now + 60, stacks, 5, power);
		PlayerTechniques.fx(p.serverLevel(), FxPayload.IRON_SEED, target.getX(), target.getY(0.6), target.getZ());
	}

	private static int burstSeed(ServerPlayer owner, LivingEntity target, int stacks, float power) {
		SorcererData d = SorcererAttachments.get(owner);
		int hit = hurt(owner, d, target, power * stacks, false);
		target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, true));
		PlayerTechniques.fx(owner.serverLevel(), FxPayload.IRON_BURST, target.getX(), target.getY(0.6), target.getZ());
		grantIf(owner, IRON_SEED, hit);
		return hit;
	}

	// ---------- Fios ----------

	/**
	 * Teia Compartilhada: dano que o dono causou num alvo ligado se espalha (40%) para os outros ligados.
	 * Chamado depois do dano; não se propaga de novo.
	 */
	public static void onLinkedDamaged(ServerPlayer p, SorcererData d, LivingEntity victim, float taken, long now) {
		if (sharing || now >= d.shareUntil || taken <= 0f || !Marks.has(Marks.LINK, victim, p)) {
			return;
		}
		sharing = true;
		int hits = 0;
		try {
			for (int i = 0; i < Marks.count(); i++) {
				if (Marks.kind(i) != Marks.LINK || Marks.owner(i) != p) {
					continue;
				}
				LivingEntity other = Marks.target(i);
				if (other != victim && other.isAlive() && other.distanceToSqr(victim) < 24 * 24) {
					hits += hurt(p, d, other, taken * SHARE_RATIO, false);
					PlayerTechniques.fx(p.serverLevel(), FxPayload.THREAD, other.getX(), other.getY(0.5), other.getZ());
				}
			}
		} finally {
			sharing = false;
		}
		grantIf(p, THREAD_SHARE, hits);
	}

	private static boolean hasMarks(byte kind, ServerPlayer owner) {
		for (int i = 0; i < Marks.count(); i++) {
			if (Marks.kind(i) == kind && Marks.owner(i) == owner) {
				return true;
			}
		}
		return false;
	}

	// ---------- Espelho ----------

	private static int shatterAt(ServerPlayer p, SorcererData d, double x, double y, double z, double r, float dmg) {
		List<LivingEntity> list = hostilesAround(SCRATCH2, p, x, y, z, r);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			hits += hurt(p, d, e, dmg, true);
			blind(e, Origins.controlTicks(d, 60));
		}
		PlayerTechniques.fx(p.serverLevel(), FxPayload.MIRROR_SHATTER, x, y, z);
		return hits;
	}

	/** Maldições que miravam o dono passam a mirar o clone. */
	private static int retarget(ServerPlayer p, DecoyEntity decoy, double r) {
		MOBS.clear();
		p.level().getEntities(MOB, p.getBoundingBox().inflate(r), MOB_ALIVE, MOBS);
		int n = 0;
		for (int i = 0; i < MOBS.size(); i++) {
			Mob m = MOBS.get(i);
			if (m.getTarget() == p) {
				m.setTarget(decoy);
				n++;
			}
		}
		MOBS.clear();
		return n;
	}

	private static List<DecoyEntity> decoysOf(ServerPlayer p) {
		DECOYS.clear();
		p.level().getEntities(SorcererEntities.DECOY, p.getBoundingBox().inflate(48), e -> e.owner() == p, DECOYS);
		return DECOYS;
	}

	// ---------- Cinzas ----------

	private static void ashTrail(ServerPlayer p, Vec3 dir, float power, long now) {
		for (int k = 0; k < 3; k++) {
			Zones.add(Zones.ASH, p, p.getX() + dir.x * 3 * k, p.getY(), p.getZ() + dir.z * 3 * k, 2f, power, now + 80, false);
		}
		PlayerTechniques.fx(p.serverLevel(), FxPayload.ASH, p.getX(), p.getY(0.3), p.getZ());
	}

	// =====================================================================================
	// Ferramentas comuns
	// =====================================================================================

	/** Escala mágica: Controle e Reserva. */
	static float magic(SorcererData d) {
		return com.sorcerersandcurses.logic.TechniqueDamage.magic(d);
	}

	/** Escala física (Sementes de Ferro): Força e um pouco de Controle. */
	static float physical(SorcererData d) {
		return com.sorcerersandcurses.logic.TechniqueDamage.physical(d);
	}

	/**
	 * Dano de técnica: atribuído ao jogador, sem os multiplicadores de soco (marca de técnica ligada),
	 * com os bônus de origem e classe. @return 1 se acertou um alvo hostil, senão 0
	 */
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
		}
		return hurt && target instanceof Enemy ? 1 : 0;
	}

	/** Alvo hostil para técnicas: maldições (Enemy) ou quem está mirando o jogador. Nunca jogadores, clones ou invocações. */
	public static boolean hostile(ServerPlayer p, LivingEntity e) {
		if (e == p || !e.isAlive() || e instanceof Player || e instanceof DecoyEntity || Summons.isTamed(e)) {
			return false;
		}
		if (e instanceof TrainingDummyEntity) {
			return true; // o boneco de treino recebe as técnicas (sem XP nem maestria: não é Enemy)
		}
		return e instanceof Enemy || (e instanceof Mob m && m.getTarget() == p);
	}

	public static void root(LivingEntity e, int ticks) {
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, true));
		Vec3 v = e.getDeltaMovement();
		e.setDeltaMovement(0, Math.min(0, v.y), 0);
	}

	public static void stun(LivingEntity e, int ticks) {
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 5, false, true));
		e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 9, false, true));
	}

	/** Silêncio: jogadores ficam sem técnicas; maldições ficam atordoadas. */
	public static void silence(LivingEntity e, int ticks, long now) {
		TechIndicators.hit(e);
		if (e instanceof ServerPlayer sp) {
			SorcererData d = SorcererAttachments.get(sp);
			d.silencedUntil = Math.max(d.silencedUntil, now + ticks);
		} else {
			stun(e, ticks);
		}
		if (e.level() instanceof ServerLevel sl) {
			PlayerTechniques.fx(sl, FxPayload.SILENCE, e.getX(), e.getY(1.0), e.getZ());
		}
	}

	public static void blind(LivingEntity e, int ticks) {
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, true));
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 0, false, true));
	}

	static List<LivingEntity> around(List<LivingEntity> out, ServerLevel level, double x, double y, double z, double r) {
		out.clear();
		level.getEntities(LIVING, new AABB(x - r, y - r, z - r, x + r, y + r, z + r), ALIVE, out);
		return out;
	}

	/** Hostis numa esfera (filtra a caixa por distância ao quadrado, sem raiz). */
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

	/** Hostis num cone à frente do olhar ({@code minDot} = cosseno do meio ângulo). */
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
			// dentro do cone: dot ≥ minDot × |d| (comparado ao quadrado, sem raiz); muito perto sempre conta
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

	/** Primeiro ser vivo na mira (parado por blocos). */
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

	/** Ponto mirado no chão (bloco atingido ou o fim do alcance). */
	static Vec3 aimPoint(ServerPlayer p, double range) {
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

	private static void fxLine(ServerLevel level, byte kind, ServerPlayer p, LivingEntity target) {
		PlayerTechniques.fx(level, kind, target.getX(), target.getY(0.5), target.getZ());
	}

	static void refuse(ServerPlayer p, String key) {
		p.displayClientMessage(Component.translatable(key), true);
	}

	public static void clear() {
		SCRATCH.clear();
		SCRATCH2.clear();
		DECOYS.clear();
		MOBS.clear();
		sharing = false;
		ElementTechniques.clear();
	}
}
