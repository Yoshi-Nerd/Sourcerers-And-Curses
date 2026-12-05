package com.sorcerersandcurses.player;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.mixin.MobAccessor;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.technique.PlayerTechniques;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;

/**
 * Invocador: maldições derrotadas podem ser domadas (até 3 ativas, 5 na Legião, +1 para Maldição Desperta).
 *
 * Na 1.0 as maldições do mod ainda não existem: monstros vanilla fazem o papel de "maldições menores".
 * A domada é uma cópia nova do monstro com a IA trocada (segue o dono, ataca o alvo dele). Ela não é
 * salva: se o chunk for salvo com ela, ao carregar de novo ela some (etiqueta sem registro). O passo
 * de 20 ticks solta as que ficaram longe ou sem dono, em vez de manter chunks carregados.
 */
public final class Summons {
	public static final String TAG = "sorcerers_tamed";
	private static final Int2ObjectOpenHashMap<ServerPlayer> OWNER = new Int2ObjectOpenHashMap<>();
	private static final List<Mob> ACTIVE = new ArrayList<>();
	/** Cópias Deformadas (Forma Mutável): id → tick em que somem. Não contam nas vagas do Invocador. */
	private static final Int2LongOpenHashMap COPY_UNTIL = new Int2LongOpenHashMap();
	private static final double LEASH = 48;
	private static final double TELEPORT = 20;

	private Summons() {}

	public static boolean isTamed(Entity e) {
		return !OWNER.isEmpty() && OWNER.containsKey(e.getId());
	}

	public static ServerPlayer ownerOf(Entity e) {
		return OWNER.isEmpty() ? null : OWNER.get(e.getId());
	}

	public static int countOf(ServerPlayer owner) {
		int n = 0;
		for (int i = 0; i < ACTIVE.size(); i++) {
			int id = ACTIVE.get(i).getId();
			if (OWNER.get(id) == owner && !COPY_UNTIL.containsKey(id)) {
				n++;
			}
		}
		return n;
	}

	public static int active() {
		return ACTIVE.size();
	}

	/** Pode ser domada? Monstros comuns; nada de chefes nem creepers. */
	static boolean tamable(LivingEntity dead) {
		return dead instanceof Monster && !(dead instanceof Creeper) && !(dead instanceof WitherBoss)
				&& !(dead instanceof Warden) && !(dead instanceof ElderGuardian) && dead.getMaxHealth() <= 40f
				&& !isTamed(dead) && !dead.getTags().contains(TAG);
	}

	/** Invocador derrotou uma maldição: chance de domá-la. */
	public static void tryTame(ServerPlayer owner, SorcererData d, LivingEntity dead) {
		int slots = Origins.summonSlots(d);
		if (slots <= 0 || !tamable(dead) || countOf(owner) >= slots
				|| owner.getRandom().nextFloat() >= Origins.TAME_CHANCE + d.classBonus[com.sorcerersandcurses.logic.ClassTree.TAME_CHANCE]) {
			return;
		}
		spawnTamed(owner, d, (Mob) dead);
	}

	/** Cria a cópia domada no lugar do monstro derrotado. Público para o comando e os testes. */
	public static Mob spawnTamed(ServerPlayer owner, SorcererData d, Mob template) {
		ServerLevel level = owner.serverLevel();
		Entity created = template.getType().create(level);
		if (!(created instanceof Mob mob)) {
			return null;
		}
		mob.moveTo(template.getX(), template.getY(), template.getZ(), template.getYRot(), 0f);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
		mob.addTag(TAG);
		mob.setCustomName(Component.translatable("entity.sorcerers.tamed", owner.getDisplayName()));
		mob.setCustomNameVisible(false);
		// Sem queimar ao sol nem despawn natural.
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		mob.setPersistenceRequired();
		MobAccessor ai = (MobAccessor) mob;
		ai.sorcerers$targetSelector().removeAllGoals(g -> true);
		ai.sorcerers$targetSelector().addGoal(1, new SummonGoals.OwnerTarget(mob, owner));
		ai.sorcerers$goalSelector().addGoal(1, new SummonGoals.Follow(mob, owner));
		applySpecialization(mob, d);
		OWNER.put(mob.getId(), owner);
		ACTIVE.add(mob);
		level.addFreshEntity(mob);
		PlayerTechniques.fx(level, FxPayload.TAME, mob.getX(), mob.getY(0.5), mob.getZ());
		owner.displayClientMessage(Component.translatable("message.sorcerers.tamed", mob.getType().getDescription()), true);
		return mob;
	}

	// ---------- Cópias Deformadas ----------

	public static boolean isCopy(Entity e) {
		return !COPY_UNTIL.isEmpty() && COPY_UNTIL.containsKey(e.getId());
	}

	public static int copiesOf(ServerPlayer owner) {
		int n = 0;
		for (int i = 0; i < ACTIVE.size(); i++) {
			int id = ACTIVE.get(i).getId();
			if (OWNER.get(id) == owner && COPY_UNTIL.containsKey(id)) {
				n++;
			}
		}
		return n;
	}

	/** Solta a cópia do dono que some primeiro. */
	public static void releaseOldestCopy(ServerPlayer owner) {
		int best = -1;
		long bestUntil = Long.MAX_VALUE;
		for (int i = 0; i < ACTIVE.size(); i++) {
			int id = ACTIVE.get(i).getId();
			if (OWNER.get(id) == owner && COPY_UNTIL.containsKey(id) && COPY_UNTIL.get(id) < bestUntil) {
				best = i;
				bestUntil = COPY_UNTIL.get(id);
			}
		}
		if (best >= 0) {
			release(best);
		}
	}

	/**
	 * Cópia Deformada: um ser do tipo {@code type} (o último derrotado) lutando pelo dono até {@code until}.
	 * Mais fraca que o original (−30% de vida), com o nome da cópia.
	 */
	public static Mob spawnCopy(ServerPlayer owner, SorcererData d, net.minecraft.world.entity.EntityType<?> type, double x, double y,
			double z, long until) {
		ServerLevel level = owner.serverLevel();
		Entity created = type.create(level);
		if (!(created instanceof Mob mob)) {
			return null;
		}
		mob.moveTo(x, y, z, owner.getYRot(), 0f);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
		mob.addTag(TAG);
		mob.setCustomName(Component.translatable("entity.sorcerers.flesh_copy", owner.getDisplayName()));
		mob.setCustomNameVisible(false);
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		mob.setPersistenceRequired();
		MobAccessor ai = (MobAccessor) mob;
		ai.sorcerers$targetSelector().removeAllGoals(g -> true);
		ai.sorcerers$targetSelector().addGoal(1, new SummonGoals.OwnerTarget(mob, owner));
		ai.sorcerers$goalSelector().addGoal(1, new SummonGoals.Follow(mob, owner));
		AttributeInstance inst = mob.getAttribute(Attributes.MAX_HEALTH);
		if (inst != null) {
			inst.addPermanentModifier(new AttributeModifier(SorcerersMod.id("flesh_copy_health"), -0.3,
					AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
		mob.setHealth(mob.getMaxHealth());
		OWNER.put(mob.getId(), owner);
		COPY_UNTIL.put(mob.getId(), until);
		ACTIVE.add(mob);
		level.addFreshEntity(mob);
		return mob;
	}

	/**
	 * Explosão de Almas: as cópias do dono explodem (dano em raio 3 em volta de cada uma) e somem.
	 * @return quantas explodiram
	 */
	public static int detonateCopies(ServerPlayer owner, SorcererData d, float damage) {
		int n = 0;
		for (int i = ACTIVE.size() - 1; i >= 0; i--) {
			Mob mob = ACTIVE.get(i);
			if (OWNER.get(mob.getId()) != owner || !COPY_UNTIL.containsKey(mob.getId())) {
				continue;
			}
			List<LivingEntity> list = com.sorcerersandcurses.technique.InnateTechniques.hostilesAround(new ArrayList<>(), owner,
					mob.getX(), mob.getY(0.5), mob.getZ(), 3);
			for (int k = 0; k < list.size(); k++) {
				com.sorcerersandcurses.technique.InnateTechniques.hurt(owner, d, list.get(k), damage, true);
			}
			PlayerTechniques.fx(owner.serverLevel(), FxPayload.SOUL_BURST, mob.getX(), mob.getY(0.5), mob.getZ());
			release(i);
			n++;
		}
		return n;
	}

	/** Domador: +50% de vida e dano. Legião: −25% de vida. */
	private static void applySpecialization(Mob mob, SorcererData d) {
		float tree = d.classBonus[com.sorcerersandcurses.logic.ClassTree.SUMMON_STATS];
		float health = (d.specialization == 1 ? Origins.TAMER_STATS : d.specialization == 2 ? Origins.LEGION_HEALTH : 0f) + tree;
		if (health != 0f) {
			AttributeInstance inst = mob.getAttribute(Attributes.MAX_HEALTH);
			if (inst != null) {
				inst.addPermanentModifier(new AttributeModifier(SorcerersMod.id("summon_health"), health,
						AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
			}
		}
		if (d.specialization == 1 || tree > 0f) {
			AttributeInstance dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
			if (dmg != null) {
				dmg.addPermanentModifier(new AttributeModifier(SorcerersMod.id("summon_damage"), (d.specialization == 1 ? Origins.TAMER_STATS : 0f) + tree,
						AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
			}
		}
		mob.setHealth(mob.getMaxHealth());
	}

	/** Passo de 20 ticks: solta mortas, sem dono, de outra dimensão ou longe demais; traz as que ficaram para trás. */
	public static void tick(long now) {
		if (ACTIVE.isEmpty() || now % 20 != 0) {
			return;
		}
		for (int i = ACTIVE.size() - 1; i >= 0; i--) {
			Mob mob = ACTIVE.get(i);
			ServerPlayer owner = OWNER.get(mob.getId());
			if (!mob.isAlive() || owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != mob.level()
					|| mob.distanceToSqr(owner) > LEASH * LEASH || (!COPY_UNTIL.isEmpty() && now >= COPY_UNTIL.getOrDefault(mob.getId(), Long.MAX_VALUE))) {
				release(i);
				continue;
			}
			if (mob.distanceToSqr(owner) > TELEPORT * TELEPORT && mob.getTarget() == null) {
				mob.teleportTo(owner.getX(), owner.getY(), owner.getZ());
				mob.getNavigation().stop();
			}
		}
	}

	private static void release(int i) {
		Mob mob = ACTIVE.get(i);
		int last = ACTIVE.size() - 1;
		ACTIVE.set(i, ACTIVE.get(last));
		ACTIVE.remove(last);
		OWNER.remove(mob.getId());
		COPY_UNTIL.remove(mob.getId());
		if (mob.isAlive()) {
			if (mob.level() instanceof ServerLevel sl) {
				PlayerTechniques.fx(sl, FxPayload.TAME, mob.getX(), mob.getY(0.5), mob.getZ());
			}
			mob.discard();
		}
	}

	/** Dono saiu do servidor: as invocações somem junto. */
	public static void releaseAll(ServerPlayer owner) {
		for (int i = ACTIVE.size() - 1; i >= 0; i--) {
			if (OWNER.get(ACTIVE.get(i).getId()) == owner) {
				release(i);
			}
		}
	}

	/** Entidade carregada do disco com a etiqueta e sem registro: era uma domada de outra sessão. */
	public static boolean staleOnLoad(Entity e) {
		return e instanceof Mob && !OWNER.containsKey(e.getId()) && e.getTags().contains(TAG);
	}

	public static void clear() {
		OWNER.clear();
		ACTIVE.clear();
		COPY_UNTIL.clear();
	}
}
