package com.sorcerersandcurses.technique;

import static com.sorcerersandcurses.technique.InnateTechniques.aimPoint;
import static com.sorcerersandcurses.technique.InnateTechniques.blind;
import static com.sorcerersandcurses.technique.InnateTechniques.cone;
import static com.sorcerersandcurses.technique.InnateTechniques.flatLook;
import static com.sorcerersandcurses.technique.InnateTechniques.fxAhead;
import static com.sorcerersandcurses.technique.InnateTechniques.grantIf;
import static com.sorcerersandcurses.technique.InnateTechniques.hostile;
import static com.sorcerersandcurses.technique.InnateTechniques.hostilesAround;
import static com.sorcerersandcurses.technique.InnateTechniques.hurt;
import static com.sorcerersandcurses.technique.InnateTechniques.root;
import static com.sorcerersandcurses.technique.InnateTechniques.stun;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.TechniqueDamage;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.Summons;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * As 7 famílias do Feedback v3 (35 habilidades) e os passivos que dependem delas, no servidor:
 * Vento Uivante, Trovão Carmesim, Geada Perpétua, Pedra Ancestral, Raízes Famintas (as das origens de
 * maldição), Forma Mutável (Maldição da Humanidade) e Troca (rara, sem clã).
 *
 * Mesmas regras de {@link InnateTechniques}: um switch, listas reaproveitadas, buscas só no uso ou no
 * pulso de zona. Cada habilidade tem um papel diferente (mobilidade, controle, zona, marca/detonação,
 * reforço próprio, invocação, projétil, reposicionamento, contra-ataque, debuff); a tabela está em
 * docs/BALANCEAMENTO.md.
 */
public final class ElementTechniques {
	// ids (Techniques.INNATE_BASE + família × 5 + habilidade); conferidos no bloco estático.
	public static final int GALE_BURST = 34, UPDRAFT = 35, WIND_BLADE = 36, VORTEX = 37, STORM_EYE = 38;
	public static final int SPARK = 39, CHAIN_ARC = 40, FLASH_STEP = 41, LIGHTNING_ROD = 42, THUNDERHEAD = 43;
	public static final int ICE_SHARD = 44, FROST_ARMOR = 45, FROZEN_GROUND = 46, FROST_SHATTER = 47, GLACIAL_AGE = 48;
	public static final int STONE_PILLAR = 49, QUAKE = 50, STONE_SKIN = 51, FISSURE = 52, MOUNTAIN_FALL = 53;
	public static final int SAP_DRAIN = 54, THORN_FIELD = 55, LEAF_COCOON = 56, STRANGLE = 57, ANCESTRAL_TREE = 58;
	public static final int BLADE_ARM = 59, DEFORMING_TOUCH = 60, FLESH_COPY = 61, ABSORBING_BODY = 62, SOUL_BURST = 63;
	public static final int SWAP = 64, SWAP_STONE = 65, CROSS_SWAP = 66, FEINT = 67, EXCHANGE_WHEEL = 68;

	static {
		if (!"gale_burst".equals(Techniques.KEYS[GALE_BURST]) || !"blade_arm".equals(Techniques.KEYS[BLADE_ARM])
				|| !"exchange_wheel".equals(Techniques.KEYS[EXCHANGE_WHEEL])) {
			throw new IllegalStateException("Ids das técnicas novas fora de ordem");
		}
	}

	// ---------- Números ----------
	/** Carga Estática (passivo do Trovão): o próximo golpe até 5 s depois de uma técnica causa +50%. */
	public static final int STATIC_TICKS = 100;
	public static final float STATIC_BONUS = 1.5f;
	/** Braço-Lâmina: +35% no corpo a corpo, +0,5 de alcance, drena 1,5% da EA por segundo. */
	public static final float BLADE_DAMAGE = 1.35f;
	public static final double BLADE_REACH = 0.5;
	public static final int BLADE_DRAIN_BP = 150;
	/** Corpo Absorvente: guarda 40% do dano recebido (até 30) e devolve ×1,5 no próximo golpe. */
	public static final float ABSORB_RATIO = 0.4f;
	public static final float ABSORB_CAP = 30f;
	public static final float ABSORB_RELEASE = 1.5f;
	/** Pele de Pedra: −30% de dano. Passivo da Pedra: o primeiro golpe depois de 10 s calmos −50%. */
	public static final float STONE_SKIN_TAKEN = 0.70f;
	public static final int STONE_CALM_TICKS = 200;
	public static final float STONE_CALM_TAKEN = 0.50f;
	/** Engodo: o próximo golpe é crítico garantido (×1,5). */
	public static final float FEINT_MULTIPLIER = 1.5f;
	/** Fuga Instintiva (passivo da Troca): abaixo de 25% da vida, 32 blocos, recarga de 60 s. */
	public static final float ESCAPE_HEALTH = 0.25f;
	public static final double ESCAPE_RANGE = 32;
	public static final int ESCAPE_COOLDOWN = 1200;
	/** Cópias Deformadas: até 2, por 20 s. */
	public static final int MAX_COPIES = 2;
	public static final int COPY_TICKS = 400;
	public static final double SWAP_RANGE = 24;

	private static final ResourceLocation BLADE_REACH_ID = SorcerersMod.id("blade_arm_reach");
	private static final AttributeModifier BLADE_REACH_MOD = new AttributeModifier(BLADE_REACH_ID, BLADE_REACH,
			AttributeModifier.Operation.ADD_VALUE);

	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final List<LivingEntity> SCRATCH2 = new ArrayList<>();
	private static final List<Mob> MOBS = new ArrayList<>();
	private static final LivingEntity[] CHAIN = new LivingEntity[5];
	private static final EntityTypeTest<Entity, Mob> MOB = EntityTypeTest.forClass(Mob.class);
	private static final EntityTypeTest<Entity, LivingEntity> LIVING = EntityTypeTest.forClass(LivingEntity.class);
	/** Último ser derrotado por quem tem a Forma Mutável (id do jogador → tipo), para a Cópia Deformada. */
	private static final Int2ObjectOpenHashMap<EntityType<?>> LAST_KILL = new Int2ObjectOpenHashMap<>();

	private ElementTechniques() {}

	// =====================================================================================
	// Uso
	// =====================================================================================

	/** Alcance da mira das habilidades que precisam de alvo (0 = não precisa). */
	public static double targetRange(int tech) {
		return switch (tech) {
			case SPARK, LIGHTNING_ROD -> 20;
			case CHAIN_ARC, ICE_SHARD -> 18;
			case SAP_DRAIN, STRANGLE, CROSS_SWAP -> 16;
			case DEFORMING_TOUCH -> 4.5;
			case SWAP -> SWAP_RANGE;
			default -> DiseaseTechniques.targetRange(tech);
		};
	}

	/** Habilidades sem duração que ainda assim mostram o selo instantâneo no HUD. */
	static boolean instantSelf(int tech) {
		return tech == UPDRAFT || tech == FLASH_STEP || tech == SWAP || tech == SWAP_STONE || tech == FLESH_COPY;
	}

	static int execute(ServerPlayer p, SorcererData d, int tech, LivingEntity target, float pot, float range, long now) {
		ServerLevel level = p.serverLevel();
		float mag = TechniqueDamage.magic(d) * pot;
		float phys = TechniqueDamage.physical(d) * pot;
		int hits = 0;
		switch (tech) {
			// ---------- Vento Uivante: empurrão, mobilidade, linha, puxão, olho que repele ----------
			case GALE_BURST -> {
				List<LivingEntity> list = cone(SCRATCH, p, 7 * range, 0.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 3f * mag, true);
					push(e, e.getX() - p.getX(), e.getZ() - p.getZ(), 1.6, 0.45);
				}
				fxAhead(level, FxPayload.WIND, p, 3);
			}
			case UPDRAFT -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 3.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 2f * mag, true);
					e.setDeltaMovement(e.getDeltaMovement().x, 0.9, e.getDeltaMovement().z);
					e.hurtMarked = true;
				}
				Vec3 dir = flatLook(p);
				p.setDeltaMovement(dir.x * 0.9, 1.15, dir.z * 0.9);
				p.hurtMarked = true;
				d.featherUntil = now + 80;
				fx(level, FxPayload.WIND_UP, p);
			}
			case WIND_BLADE -> {
				Vec3 dir = flatLook(p);
				double len = 14 * range;
				List<LivingEntity> list = line(SCRATCH, p, dir, len, 1.2);
				for (int i = 0; i < list.size(); i++) {
					hits += hurt(p, d, list.get(i), 5f * mag, true);
				}
				fxLine(level, FxPayload.WIND, p, dir, len, 4);
			}
			case VORTEX -> {
				Vec3 at = aimPoint(p, 12 * range);
				Zones.add(Zones.VORTEX, p, at.x, at.y, at.z, 5f, 1f * mag, now + 100, false);
				PlayerTechniques.fx(level, FxPayload.VORTEX, at.x, at.y, at.z);
			}
			case STORM_EYE -> {
				Zones.add(Zones.STORM_EYE, p, p.getX(), p.getY(), p.getZ(), (float) (6 * range), 1.5f * mag, now + 160, true);
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1, false, true));
				InnateTechniques.selfBuffUntil = now + 160;
				fx(level, FxPayload.WIND_UP, p);
			}

			// ---------- Trovão Carmesim: atordoar, corrente, piscar, para-raio, tempestade ----------
			case SPARK -> {
				hits += hurt(p, d, target, 4f * mag, false);
				stun(target, Origins.controlTicks(d, 15));
				fx(level, FxPayload.SPARK, target);
			}
			case CHAIN_ARC -> {
				int n = 0;
				LivingEntity cur = target;
				float dmg = 4f * mag;
				while (cur != null && n < CHAIN.length) {
					CHAIN[n++] = cur;
					hits += hurt(p, d, cur, dmg, false);
					fx(level, FxPayload.SPARK, cur);
					dmg *= 0.8f;
					cur = nextInChain(p, cur, n);
				}
				for (int i = 0; i < CHAIN.length; i++) {
					CHAIN[i] = null;
				}
			}
			case FLASH_STEP -> {
				Vec3 dir = flatLook(p);
				double len = 8 * range;
				Vec3 from = new Vec3(p.getX(), p.getY() + 0.5, p.getZ());
				BlockHitResult block = level.clip(new ClipContext(from, from.add(dir.x * len, 0, dir.z * len), ClipContext.Block.COLLIDER,
						ClipContext.Fluid.NONE, p));
				double dist = block.getType() != HitResult.Type.MISS ? Math.max(0, block.getLocation().distanceTo(from) - 0.6) : len;
				List<LivingEntity> list = line(SCRATCH, p, dir, dist, 1.2);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 3f * mag, true);
					stun(e, 8);
				}
				fx(level, FxPayload.FLASH, p);
				p.teleportTo(p.getX() + dir.x * dist, p.getY(), p.getZ() + dir.z * dist);
				p.resetFallDistance();
				fx(level, FxPayload.FLASH, p);
			}
			case LIGHTNING_ROD -> {
				Marks.add(Marks.ROD, target, p, now + 50, now + 40, 1, 1, 9f * mag);
				fx(level, FxPayload.STATIC, target);
				hits++;
			}
			case THUNDERHEAD -> {
				Zones.add(Zones.THUNDERHEAD, p, p.getX(), p.getY(), p.getZ(), (float) (10 * range), 5f * mag, now + 160, true);
				fx(level, FxPayload.STATIC, p);
			}

			// ---------- Geada Perpétua: lentidão, armadura, chão, estilhaçar os lentos, congelar tudo ----------
			case ICE_SHARD -> {
				hits += hurt(p, d, target, 4f * mag, false);
				chill(target, 60, 1);
				fx(level, FxPayload.FROST, target);
			}
			case FROST_ARMOR -> {
				d.frostArmorUntil = now + 160;
				p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, false, true));
				InnateTechniques.selfBuffUntil = d.frostArmorUntil;
				fx(level, FxPayload.FROST, p);
			}
			case FROZEN_GROUND -> {
				Vec3 at = aimPoint(p, 10 * range);
				Zones.add(Zones.FROST, p, at.x, at.y, at.z, 4f, 0.5f * mag, now + 120, false);
				PlayerTechniques.fx(level, FxPayload.FROST_ZONE, at.x, at.y, at.z);
			}
			case FROST_SHATTER -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 10 * range);
				int shattered = 0;
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (!e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && e.getTicksFrozen() <= 0) {
						continue;
					}
					e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
					e.setTicksFrozen(0);
					hits += hurt(p, d, e, 6f * mag * 1.5f, true);
					fx(level, FxPayload.ICE_SHATTER, e);
					shattered++;
				}
				if (shattered == 0) {
					list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 3);
					for (int i = 0; i < list.size(); i++) {
						hits += hurt(p, d, list.get(i), 6f * mag, true);
					}
					fx(level, FxPayload.ICE_SHATTER, p);
				}
			}
			case GLACIAL_AGE -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 8 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 10f * mag, true);
					root(e, Origins.rootTicks(d, 60));
					e.setTicksFrozen(Math.max(e.getTicksFrozen(), 220));
				}
				PlayerTechniques.fx(level, FxPayload.FROST_ZONE, p.getX(), p.getY(), p.getZ());
				fx(level, FxPayload.ICE_SHATTER, p);
			}

			// ---------- Pedra Ancestral (física): lançar, atordoar no chão, pele, fissura, rocha atrasada ----------
			case STONE_PILLAR -> {
				Vec3 at = aimPoint(p, 12 * range);
				List<LivingEntity> list = hostilesAround(SCRATCH, p, at.x, at.y + 0.5, at.z, 2.2);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 5f * phys, true);
					e.setDeltaMovement(e.getDeltaMovement().x * 0.2, 1.0, e.getDeltaMovement().z * 0.2);
					e.hurtMarked = true;
				}
				PlayerTechniques.fx(level, FxPayload.STONE, at.x, at.y, at.z);
			}
			case QUAKE -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 6 * range);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (!e.onGround()) {
						continue; // quem está no ar não sente o tremor
					}
					hits += hurt(p, d, e, 3f * phys, true);
					stun(e, Origins.controlTicks(d, 30));
				}
				PlayerTechniques.fx(level, FxPayload.QUAKE, p.getX(), p.getY(), p.getZ());
			}
			case STONE_SKIN -> {
				d.stoneSkinUntil = now + 160;
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 0, false, true));
				InnateTechniques.selfBuffUntil = d.stoneSkinUntil;
				fx(level, FxPayload.STONE, p);
			}
			case FISSURE -> {
				Vec3 dir = flatLook(p);
				double len = 12 * range;
				List<LivingEntity> list = line(SCRATCH, p, dir, len, 1.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(p, d, e, 5f * phys, true);
					root(e, Origins.rootTicks(d, 50));
				}
				fxLine(level, FxPayload.STONE, p, dir, len, 4);
			}
			case MOUNTAIN_FALL -> {
				LivingEntity aimed = InnateTechniques.rayTarget(p, 20 * range);
				Vec3 at = aimed != null ? aimed.position() : aimPoint(p, 20 * range);
				Zones.add(Zones.BOULDER, p, at.x, at.y, at.z, 4f, 16f * phys, now + 30, false);
				PlayerTechniques.fx(level, FxPayload.BOULDER_WARN, at.x, at.y, at.z);
			}

			// ---------- Raízes Famintas: roubo de vida, campo, cura, estrangular presos, árvore ----------
			case SAP_DRAIN -> {
				float before = target.getHealth();
				hits += hurt(p, d, target, 4f * mag, false);
				float dealt = Math.max(0f, before - target.getHealth());
				p.heal(dealt * 0.5f);
				fx(level, FxPayload.ROOTS, target);
				fx(level, FxPayload.ROOTS, p);
			}
			case THORN_FIELD -> {
				Vec3 at = aimPoint(p, 10 * range);
				Zones.add(Zones.THORN, p, at.x, at.y, at.z, 4f, 1f * mag, now + 120, false);
				PlayerTechniques.fx(level, FxPayload.THORN_ZONE, at.x, at.y, at.z);
			}
			case LEAF_COCOON -> {
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3, false, true));
				InnateTechniques.selfBuffUntil = now + 60;
				fx(level, FxPayload.ROOTS, p);
			}
			case STRANGLE -> {
				boolean held = rooted(target);
				hits += hurt(p, d, target, (held ? 10f : 4f) * mag, false);
				root(target, Origins.rootTicks(d, 60));
				fx(level, FxPayload.ROOTS, target);
			}
			case ANCESTRAL_TREE -> {
				Zones.add(Zones.GROVE, p, p.getX(), p.getY(), p.getZ(), (float) (7 * range), 1.5f * mag, now + 200, false);
				PlayerTechniques.fx(level, FxPayload.THORN_ZONE, p.getX(), p.getY(), p.getZ());
			}

			// ---------- Forma Mutável (física): lâmina, toque que deforma, cópia, absorver, explodir almas ----------
			case BLADE_ARM -> {
				setBladeArm(p, d, true);
				fx(level, FxPayload.FLESH, p);
			}
			case DEFORMING_TOUCH -> {
				hits += hurt(p, d, target, 2f * phys, false);
				Marks.add(Marks.DEFORM, target, p, now + 100, now + 20, 4, 4, 1.5f * phys);
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true));
				fx(level, FxPayload.FLESH, target);
			}
			case FLESH_COPY -> {
				if (Summons.copiesOf(p) >= MAX_COPIES) {
					Summons.releaseOldestCopy(p);
				}
				EntityType<?> type = LAST_KILL.get(p.getId());
				Vec3 dir = flatLook(p);
				Mob copy = Summons.spawnCopy(p, d, type != null ? type : EntityType.ZOMBIE, p.getX() + dir.x * 1.5, p.getY(),
						p.getZ() + dir.z * 1.5, now + COPY_TICKS);
				if (copy != null) {
					fx(level, FxPayload.FLESH, copy);
				}
			}
			case ABSORBING_BODY -> {
				d.absorbUntil = now + 120;
				d.absorbed = 0f;
				InnateTechniques.selfBuffUntil = d.absorbUntil;
				fx(level, FxPayload.FLESH, p);
			}
			case SOUL_BURST -> {
				int burst = 0;
				for (int i = Marks.count() - 1; i >= 0; i--) {
					if (i >= Marks.count() || Marks.kind(i) != Marks.DEFORM || Marks.owner(i) != p) {
						continue;
					}
					LivingEntity e = Marks.target(i);
					float stored = Marks.power(i) * Marks.stacks(i);
					Marks.removeAt(i);
					if (e.distanceToSqr(p) <= 16 * 16) {
						hits += soulBurstAt(p, d, e.getX(), e.getY(0.5), e.getZ(), 8f * phys + stored);
						burst++;
					}
				}
				burst += Summons.detonateCopies(p, d, 8f * phys);
				if (burst == 0) {
					hits += soulBurstAt(p, d, p.getX(), p.getY(0.5), p.getZ(), 8f * phys);
				}
			}

			// ---------- Troca: trocar de lugar, pedra, trocar dois inimigos, engodo, roda ----------
			case SWAP -> {
				fx(level, FxPayload.SWAP, p);
				fx(level, FxPayload.SWAP, target);
				swapPlaces(p, target);
				hits += hostile(p, target) ? 1 : 0;
			}
			case SWAP_STONE -> {
				SwapStoneEntity.throwFrom(p, 3f * mag);
				p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.6f);
			}
			case CROSS_SWAP -> {
				LivingEntity other = farthestOther(p, target, 12 * range);
				Entity second = other != null ? other : p;
				fx(level, FxPayload.SWAP, target);
				fx(level, FxPayload.SWAP, second);
				swapPlaces(target, second);
				hits += hurt(p, d, target, 2f * mag, false);
				stun(target, Origins.controlTicks(d, 20));
				if (other != null) {
					hits += hurt(p, d, other, 2f * mag, false);
					stun(other, Origins.controlTicks(d, 20));
				}
			}
			case FEINT -> {
				MOBS.clear();
				level.getEntities(MOB, p.getBoundingBox().inflate(16 * range), Mob::isAlive, MOBS);
				for (int i = 0; i < MOBS.size(); i++) {
					Mob m = MOBS.get(i);
					if (m.getTarget() == p) {
						m.setTarget(null);
						m.getNavigation().stop();
						hits++;
					}
				}
				MOBS.clear();
				p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
				d.feintUntil = now + 80;
				InnateTechniques.selfBuffUntil = d.feintUntil;
				fx(level, FxPayload.SWAP, p);
			}
			case EXCHANGE_WHEEL -> {
				List<LivingEntity> list = hostilesAround(SCRATCH, p, p.getX(), p.getY(0.5), p.getZ(), 10 * range);
				int n = Math.min(4, list.size());
				if (n == 0) {
					fx(level, FxPayload.SWAP, p);
					break;
				}
				// Cada um vai para o lugar do próximo; o último para o seu; você para o do primeiro.
				// As posições de destino são guardadas antes de mover alguém.
				double fx0 = list.get(0).getX(), fy0 = list.get(0).getY(), fz0 = list.get(0).getZ();
				for (int i = 0; i < n; i++) {
					Entity next = i + 1 < n ? list.get(i + 1) : p;
					SCRATCH_POS[i * 3] = next.getX();
					SCRATCH_POS[i * 3 + 1] = next.getY();
					SCRATCH_POS[i * 3 + 2] = next.getZ();
				}
				for (int i = 0; i < n; i++) {
					LivingEntity e = list.get(i);
					fx(level, FxPayload.SWAP, e);
					e.teleportTo(SCRATCH_POS[i * 3], SCRATCH_POS[i * 3 + 1], SCRATCH_POS[i * 3 + 2]);
					hits += hurt(p, d, e, 6f * mag, false);
					stun(e, Origins.controlTicks(d, 20));
				}
				p.teleportTo(fx0, fy0, fz0);
				p.resetFallDistance();
				fx(level, FxPayload.SWAP, p);
			}
			default -> hits += DiseaseTechniques.execute(p, d, tech, target, pot, range, now);
		}
		return hits;
	}

	private static final double[] SCRATCH_POS = new double[12];

	// =====================================================================================
	// Marcas e zonas
	// =====================================================================================

	static int markTech(byte kind) {
		return kind == Marks.ROD ? LIGHTNING_ROD : kind == Marks.DEFORM ? DEFORMING_TOUCH : DiseaseTechniques.markTech(kind);
	}

	static int zoneTech(byte kind) {
		return switch (kind) {
			case Zones.VORTEX -> VORTEX;
			case Zones.STORM_EYE -> STORM_EYE;
			case Zones.THUNDERHEAD -> THUNDERHEAD;
			case Zones.FROST -> FROZEN_GROUND;
			case Zones.BOULDER -> MOUNTAIN_FALL;
			case Zones.THORN -> THORN_FIELD;
			case Zones.GROVE -> ANCESTRAL_TREE;
			default -> DiseaseTechniques.zoneTech(kind);
		};
	}

	static void onMarkDue(ServerPlayer owner, LivingEntity target, byte kind, int stacks, float power) {
		SorcererData d = SorcererAttachments.get(owner);
		ServerLevel level = owner.serverLevel();
		long now = level.getServer().getTickCount();
		switch (kind) {
			case Marks.ROD -> {
				bolt(level, target.getX(), target.getY(), target.getZ());
				List<LivingEntity> list = hostilesAround(SCRATCH2, owner, target.getX(), target.getY(0.5), target.getZ(), 2.5);
				int hits = 0;
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					hits += hurt(owner, d, e, power, true);
					stun(e, Origins.controlTicks(d, 20));
				}
				grantIf(owner, LIGHTNING_ROD, hits);
			}
			case Marks.DEFORM -> {
				int hit = hurt(owner, d, target, power, false);
				fx(level, FxPayload.FLESH, target);
				if (stacks > 1 && target.isAlive()) {
					int i = Marks.add(Marks.DEFORM, target, owner, now + 100, now + 20, 0, stacks, power);
					if (i >= 0) {
						Marks.setStacks(i, stacks - 1);
					}
				}
				grantIf(owner, DEFORMING_TOUCH, hit);
			}
			default -> DiseaseTechniques.onMarkDue(owner, target, kind, stacks, power);
		}
	}

	static void zonePulse(ServerLevel level, ServerPlayer owner, SorcererData d, byte kind, double x, double y, double z,
			float radius, float power, List<LivingEntity> list, long now) {
		double r2 = radius * radius;
		int hits = 0;
		switch (kind) {
			case Zones.VORTEX -> {
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (!hostile(owner, e) || e.distanceToSqr(x, e.getY(), z) > r2) {
						continue;
					}
					double dx = x - e.getX(), dz = z - e.getZ();
					double len = Math.sqrt(dx * dx + dz * dz);
					if (len > 0.6) {
						e.setDeltaMovement(dx / len * 0.45, Math.max(0.05, e.getDeltaMovement().y), dz / len * 0.45);
						e.hurtMarked = true;
					}
					hits += hurt(owner, d, e, power, true);
				}
				PlayerTechniques.fx(level, FxPayload.VORTEX, x, y, z);
			}
			case Zones.STORM_EYE -> {
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (!hostile(owner, e) || e.distanceToSqr(x, e.getY(), z) > r2) {
						continue;
					}
					push(e, e.getX() - x, e.getZ() - z, 0.8, 0.25);
					hits += hurt(owner, d, e, power, true);
				}
				PlayerTechniques.fx(level, FxPayload.WIND, x, y + 0.5, z);
			}
			case Zones.THUNDERHEAD -> {
				// Um raio por pulso num inimigo sorteado dentro da nuvem.
				int count = 0;
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (hostile(owner, e) && e.distanceToSqr(x, e.getY(), z) <= r2) {
						list.set(count++, e);
					}
				}
				if (count > 0) {
					LivingEntity e = list.get(level.random.nextInt(count));
					bolt(level, e.getX(), e.getY(), e.getZ());
					hits += hurt(owner, d, e, power, false);
					stun(e, 10);
				}
			}
			case Zones.FROST -> {
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (hostile(owner, e) && e.distanceToSqr(x, e.getY(), z) <= r2) {
						chill(e, 20, 2);
						hits += hurt(owner, d, e, power, true);
					}
				}
				PlayerTechniques.fx(level, FxPayload.FROST_ZONE, x, y, z);
			}
			case Zones.BOULDER -> PlayerTechniques.fx(level, FxPayload.BOULDER_WARN, x, y, z);
			case Zones.THORN, Zones.GROVE -> {
				boolean grove = kind == Zones.GROVE;
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (e.distanceToSqr(x, e.getY(), z) > r2) {
						continue;
					}
					if (hostile(owner, e)) {
						hits += hurt(owner, d, e, power, true);
						if (grove) {
							root(e, 15);
						} else {
							e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0, false, true));
						}
					} else if (e instanceof Player ally && !ally.isSpectator()) {
						if (grove) {
							ally.heal(1f);
						} else {
							ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 0, false, true));
						}
					}
				}
				PlayerTechniques.fx(level, FxPayload.THORN_ZONE, x, y, z);
			}
			default -> hits += DiseaseTechniques.zonePulse(level, owner, d, kind, x, y, z, radius, power, list, now);
		}
		grantIf(owner, zoneTech(kind), hits > 0 ? 1 : 0);
	}

	static void zoneEnd(ServerLevel level, ServerPlayer owner, byte kind, double x, double y, double z, float radius, float power) {
		if (kind != Zones.BOULDER) {
			return;
		}
		SorcererData d = SorcererAttachments.get(owner);
		List<LivingEntity> list = hostilesAround(SCRATCH2, owner, x, y + 0.5, z, radius);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			hits += hurt(owner, d, e, power, true);
			stun(e, Origins.controlTicks(d, 40));
		}
		PlayerTechniques.fx(level, FxPayload.QUAKE, x, y, z);
		PlayerTechniques.fx(level, FxPayload.STONE, x, y + 0.5, z);
		grantIf(owner, MOUNTAIN_FALL, hits);
	}

	// =====================================================================================
	// Forma Mutável
	// =====================================================================================

	/** Liga ou desliga o Braço-Lâmina: alcance +0,5 (modificador transitório) e a flag visual. */
	public static void setBladeArm(ServerPlayer p, SorcererData d, boolean on) {
		if (d.bladeArm == on) {
			return;
		}
		d.bladeArm = on;
		AttributeInstance inst = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
		if (inst != null) {
			if (on) {
				inst.addOrUpdateTransientModifier(BLADE_REACH_MOD);
			} else {
				inst.removeModifier(BLADE_REACH_ID);
			}
		}
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), on ? SoundEvents.SLIME_SQUISH : SoundEvents.SLIME_SQUISH_SMALL,
				SoundSource.PLAYERS, 0.8f, on ? 0.6f : 1.2f);
	}

	/** Passo de 5 ticks: o Braço-Lâmina drena EA; sem EA, a lâmina volta a ser braço. */
	public static void updateBlade(ServerPlayer p, SorcererData d, long now) {
		if (!d.bladeArm) {
			return;
		}
		int drain = (int) ((long) d.maxEnergy * BLADE_DRAIN_BP / 10000L / EnergyLogic.UPDATES_PER_SECOND);
		if (d.innate != Origins.MUTABLE_FORM || !EnergyLogic.trySpend(d, drain, now)) {
			setBladeArm(p, d, false);
			p.displayClientMessage(Component.translatable("message.sorcerers.blade_off"), true);
		}
	}

	/** Quem tem a Forma Mutável derrotou um ser: guarda o tipo para a Cópia Deformada. */
	public static void rememberKill(ServerPlayer p, LivingEntity dead) {
		if (dead instanceof Mob && !Summons.isTamed(dead)) {
			LAST_KILL.put(p.getId(), dead.getType());
		}
	}

	public static void forget(ServerPlayer p) {
		LAST_KILL.remove(p.getId());
	}

	private static int soulBurstAt(ServerPlayer p, SorcererData d, double x, double y, double z, float dmg) {
		List<LivingEntity> list = hostilesAround(SCRATCH2, p, x, y, z, 3);
		int hits = 0;
		for (int i = 0; i < list.size(); i++) {
			hits += hurt(p, d, list.get(i), dmg, true);
		}
		PlayerTechniques.fx(p.serverLevel(), FxPayload.SOUL_BURST, x, y, z);
		return hits;
	}

	// =====================================================================================
	// Troca
	// =====================================================================================

	/** Troca duas entidades de lugar (mesma dimensão), sem dano de queda para jogadores. */
	public static void swapPlaces(Entity a, Entity b) {
		double ax = a.getX(), ay = a.getY(), az = a.getZ();
		a.teleportTo(b.getX(), b.getY(), b.getZ());
		b.teleportTo(ax, ay, az);
		a.resetFallDistance();
		b.resetFallDistance();
		a.setDeltaMovement(Vec3.ZERO);
		b.setDeltaMovement(Vec3.ZERO);
		a.hurtMarked = true;
		b.hurtMarked = true;
	}

	/**
	 * Fuga Instintiva (passivo da Troca): depois de um golpe que deixa abaixo de 25% da vida, o jogador
	 * vai para a criatura mais perto (até 32 blocos, pelo menos 4) que não está lutando com ele.
	 * Recarga de 60 s. Uma busca só, no momento do gatilho.
	 * @return true se teleportou
	 */
	public static boolean tryEscape(ServerPlayer p, SorcererData d, long now) {
		if (d.innate != Origins.EXCHANGE || now < d.escapeReadyAt || !p.isAlive()
				|| p.getHealth() >= p.getMaxHealth() * ESCAPE_HEALTH) {
			return false;
		}
		SCRATCH2.clear();
		p.serverLevel().getEntities(LIVING, p.getBoundingBox().inflate(ESCAPE_RANGE), LivingEntity::isAlive, SCRATCH2);
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < SCRATCH2.size(); i++) {
			LivingEntity e = SCRATCH2.get(i);
			double dist = e.distanceToSqr(p);
			if (e == p || e.isSpectator() || e instanceof DecoyEntity || dist < 16 || dist > ESCAPE_RANGE * ESCAPE_RANGE
					|| fighting(p, e) || dist >= bestD) {
				continue;
			}
			best = e;
			bestD = dist;
		}
		SCRATCH2.clear();
		if (best == null) {
			return false;
		}
		d.escapeReadyAt = now + ESCAPE_COOLDOWN;
		fx(p.serverLevel(), FxPayload.ESCAPE, p);
		p.teleportTo(best.getX(), best.getY(), best.getZ());
		p.resetFallDistance();
		fx(p.serverLevel(), FxPayload.ESCAPE, p);
		p.displayClientMessage(Component.translatable("message.sorcerers.escape", best.getDisplayName(), ESCAPE_COOLDOWN / 20), true);
		TechIndicators.self(p, SWAP, 0);
		return true;
	}

	/** A criatura está lutando com o jogador? (mira nele, ou um dos dois bateu no outro há pouco) */
	private static boolean fighting(ServerPlayer p, LivingEntity e) {
		if (e instanceof Mob m && m.getTarget() == p) {
			return true;
		}
		if (e.getLastHurtByMob() == p && e.tickCount - e.getLastHurtByMobTimestamp() < 200) {
			return true;
		}
		return p.getLastHurtByMob() == e && p.tickCount - p.getLastHurtByMobTimestamp() < 200;
	}

	/** Hostil mais longe de você (até {@code r}) que não seja o alvo, para a Troca Cruzada. */
	private static LivingEntity farthestOther(ServerPlayer p, LivingEntity target, double r) {
		List<LivingEntity> list = hostilesAround(SCRATCH2, p, p.getX(), p.getY(0.5), p.getZ(), r);
		LivingEntity best = null;
		double bestD = -1;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			double dist = e.distanceToSqr(target);
			if (e != target && dist > bestD) {
				best = e;
				bestD = dist;
			}
		}
		SCRATCH2.clear();
		return best;
	}

	// =====================================================================================
	// Ferramentas
	// =====================================================================================

	/** Próximo alvo do Arco em Cadeia: hostil mais perto (até 6 blocos) que ainda não foi atingido. */
	private static LivingEntity nextInChain(ServerPlayer p, LivingEntity from, int taken) {
		List<LivingEntity> list = hostilesAround(SCRATCH2, p, from.getX(), from.getY(0.5), from.getZ(), 6);
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < list.size(); i++) {
			LivingEntity e = list.get(i);
			boolean seen = false;
			for (int k = 0; k < taken; k++) {
				seen |= CHAIN[k] == e;
			}
			double dist = e.distanceToSqr(from);
			if (!seen && dist < bestD) {
				best = e;
				bestD = dist;
			}
		}
		SCRATCH2.clear();
		return best;
	}

	/** Hostis numa faixa reta à frente (comprimento {@code len}, meia largura {@code half}). */
	static List<LivingEntity> line(List<LivingEntity> out, ServerPlayer p, Vec3 dir, double len, double half) {
		hostilesAround(out, p, p.getX() + dir.x * len / 2, p.getY(0.5), p.getZ() + dir.z * len / 2, len / 2 + half);
		int n = 0;
		for (int i = 0; i < out.size(); i++) {
			LivingEntity e = out.get(i);
			double rx = e.getX() - p.getX();
			double rz = e.getZ() - p.getZ();
			double along = rx * dir.x + rz * dir.z;
			double side = Math.abs(rx * dir.z - rz * dir.x);
			if (along >= 0 && along <= len && side <= half) {
				out.set(n++, e);
			}
		}
		InnateTechniques.trim(out, n);
		return out;
	}

	/** Preso (raiz): lentidão de nível 10 ou mais. */
	static boolean rooted(LivingEntity e) {
		MobEffectInstance slow = e.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
		return slow != null && slow.getAmplifier() >= 5;
	}

	/** Lentidão e o visual de congelado. */
	static void chill(LivingEntity e, int ticks, int amp) {
		TechIndicators.hit(e);
		e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amp, false, true));
		e.setTicksFrozen(Math.max(e.getTicksFrozen(), 150));
	}

	static void push(LivingEntity e, double dx, double dz, double strength, double up) {
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1e-3) {
			return;
		}
		e.setDeltaMovement(dx / len * strength, up, dz / len * strength);
		e.hurtMarked = true;
	}

	/** Raio só visual (som e clarão para todos; sem fogo nem dano vanilla). */
	public static void bolt(ServerLevel level, double x, double y, double z) {
		LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
		if (b != null) {
			b.moveTo(x, y, z);
			b.setVisualOnly(true);
			level.addFreshEntity(b);
		}
	}

	private static void fx(ServerLevel level, byte kind, Entity e) {
		PlayerTechniques.fx(level, kind, e.getX(), e.getY(0.5), e.getZ());
	}

	private static void fxLine(ServerLevel level, byte kind, ServerPlayer p, Vec3 dir, double len, int points) {
		for (int k = 1; k <= points; k++) {
			double t = len * k / points;
			PlayerTechniques.fx(level, kind, p.getX() + dir.x * t, p.getY(0.5), p.getZ() + dir.z * t);
		}
	}

	public static void clear() {
		SCRATCH.clear();
		SCRATCH2.clear();
		MOBS.clear();
		LAST_KILL.clear();
		DiseaseTechniques.clear();
		for (int i = 0; i < CHAIN.length; i++) {
			CHAIN[i] = null;
		}
	}
}
