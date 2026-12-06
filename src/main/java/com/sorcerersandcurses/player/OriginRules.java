package com.sorcerersandcurses.player;

import com.sorcerersandcurses.item.CursedTools;
import com.sorcerersandcurses.logic.ClassTree;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.net.DamageNumberPayload;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.technique.ElementTechniques;
import com.sorcerersandcurses.technique.InnateTechniques;
import com.sorcerersandcurses.technique.Zones;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.sorcerersandcurses.technique.Marks;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.TechIndicators;
import com.sorcerersandcurses.logic.Techniques;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

/**
 * Regras de raça, clã e classe que dependem do Minecraft, chamadas de pontos que já existem:
 * passo de 5 ticks do jogador, eventos de dano e de morte, ataque corpo a corpo, bloqueio e Pulso.
 * Nenhuma lógica própria de tick; quando a regra não se aplica, o custo é a leitura de um byte.
 */
public final class OriginRules {
	private static final ResourceLocation STONE_SKIN_ID = SorcerersMod.id("stone_skin_kb");
	private static final AttributeModifier STONE_SKIN_KB = new AttributeModifier(STONE_SKIN_ID, 1.0,
			AttributeModifier.Operation.ADD_VALUE);
	/** Passivo do Espelho Partido: 15% de chance de desviar projéteis. */
	public static final float MIRROR_DEFLECT_CHANCE = 0.15f;
	/** Passivos: Chama +15% em alvos em chamas; Sino +15% em atordoados/silenciados; Fios +10% em ligados. */
	public static final float FLAME_BURNING_BONUS = 1.15f;
	public static final float BELL_CONTROLLED_BONUS = 1.15f;
	public static final float THREAD_LINKED_BONUS = 1.10f;
	/** Passivo do Ferro: +10% de bloqueio. Passivo do Vento: −30% de dano de projéteis. */
	public static final float IRON_BLOCK_BONUS = 0.10f;
	public static final float WIND_PROJECTILE_TAKEN = 0.70f;
	/** Passivo da Forma Mutável: cura 4 ao derrotar um ser. */
	public static final float MUTABLE_KILL_HEAL = 4f;
	/** Passivo da Geada: atacantes corpo a corpo ficam lentos por 2 s. */
	public static final int FROST_ATTACKER_SLOW = 40;

	private OriginRules() {}

	// =====================================================================================
	// Ações do cliente (criação, classe, especialização, slots)
	// =====================================================================================

	/** @return true se a ação era de origem/classe (tratada aqui) */
	public static boolean handleAction(ServerPlayer p, SorcererData d, byte action, byte arg, int amount) {
		switch (action) {
			case ActionPayload.CREATE_ORIGIN -> {
				if (Origins.createOrigin(d, arg, amount, p.getRandom().nextFloat(), p.getRandom().nextFloat(), p.getRandom().nextFloat())) {
					p.displayClientMessage(Component.translatable("message.sorcerers.origin_created",
							Component.translatable("race.sorcerers." + Origins.key(Origins.RACE_KEYS, d.race)),
							Component.translatable("innate.sorcerers." + Origins.innateKey(d.innate))), false);
					PlayerTechniques.fx(p.serverLevel(), FxPayload.ORIGIN, p.getX(), p.getY(0.6), p.getZ());
					p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.8f);
					if (Origins.isHumanityCurse(d)) {
						// Muito rara: aviso próprio, efeito e som marcantes.
						p.displayClientMessage(Component.translatable("message.sorcerers.humanity_born"), false);
						PlayerTechniques.fx(p.serverLevel(), FxPayload.HUMANITY, p.getX(), p.getY(0.6), p.getZ());
						p.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5f, 1.4f);
					}
					onOriginChanged(p, d);
					SorcererAdvancements.grant(p, SorcererAdvancements.ROOT);
					if (d.hasFlag(StoryFlags.CE_UNLOCKED)) {
						SorcererAdvancements.grant(p, SorcererAdvancements.AWAKENED);
					}
				}
			}
			case ActionPayload.CHOOSE_CLASS -> {
				if (Origins.chooseClass(d, arg)) {
					p.displayClientMessage(Component.translatable("message.sorcerers.class_chosen",
							Component.translatable("class.sorcerers." + Origins.key(Origins.CLASS_KEYS, d.sorcererClass))), false);
					PlayerTechniques.fx(p.serverLevel(), FxPayload.ORIGIN, p.getX(), p.getY(0.6), p.getZ());
					SorcererAdvancements.grant(p, SorcererAdvancements.CHOOSE_CLASS);
				}
			}
			case ActionPayload.CHOOSE_SPEC -> {
				if (Origins.chooseSpec(d, arg)) {
					p.displayClientMessage(Component.translatable("message.sorcerers.spec_chosen",
							Component.translatable("spec.sorcerers." + Origins.specKey(d.sorcererClass, d.specialization))), false);
					PlayerTechniques.fx(p.serverLevel(), FxPayload.ORIGIN, p.getX(), p.getY(0.6), p.getZ());
					SorcererAdvancements.grant(p, SorcererAdvancements.CHOOSE_SPEC);
				}
			}
			case ActionPayload.SET_SLOT -> com.sorcerersandcurses.logic.Techniques.setSlot(d, arg, amount);
			case ActionPayload.SPEND_CLASS_NODE -> {
				if (ClassTree.spend(d, arg)) {
					p.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7f, 1.2f);
				}
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	// =====================================================================================
	// Passo de 5 ticks
	// =====================================================================================

	public static void update(ServerPlayer p, SorcererData d, long now) {
		if (d.race == Origins.AWAKENED_CURSE) {
			curseStep(p, d, now);
		}
		if (d.bladeArm) {
			ElementTechniques.updateBlade(p, d, now);
		}
		// Pele de Pedra: sem empurrão enquanto durar (modificador só muda na borda).
		boolean skin = now < d.stoneSkinUntil;
		AttributeInstance kb = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (kb != null && skin != kb.hasModifier(STONE_SKIN_ID)) {
			if (skin) {
				kb.addOrUpdateTransientModifier(STONE_SKIN_KB);
			} else {
				kb.removeModifier(STONE_SKIN_ID);
			}
		}
		// Passivo das Raízes (Fotossíntese): +20% de regeneração de EA sob o céu, de dia.
		if (d.innate == Origins.HUNGRY_ROOTS && d.hasFlag(StoryFlags.CE_UNLOCKED) && d.energy < d.maxEnergy
				&& p.level().isDay() && p.level().canSeeSky(p.blockPosition().above())) {
			d.energy = Math.min(d.maxEnergy, d.energy + d.maxEnergy / 1000);
		}
		// Maldição Desperta: se cura gastando EA, sem precisar da técnica reversa.
		if (d.race == Origins.AWAKENED_CURSE && d.hasFlag(StoryFlags.CE_UNLOCKED) && p.isAlive()
				&& p.getHealth() < p.getMaxHealth()
				&& d.energy > d.maxEnergy * Origins.CURSE_HEAL_MIN_PERCENT / 100 + Origins.CURSE_HEAL_COST) {
			d.energy -= Origins.CURSE_HEAL_COST;
			p.heal(Origins.CURSE_HEAL_PER_STEP);
		}
		// Uma vez por segundo, deslocado pelo id: auras de classe.
		if ((now / 5 + p.getId()) % 4 != 0) {
			return;
		}
		if (d.sorcererClass == Origins.HEALER && d.inCombat(now)) {
			healerAura(p, d);
		}
		if (d.sorcererClass == Origins.BARRIER && d.specialization == 2 && d.blocking) {
			architectCover(p);
		}
	}

	/**
	 * Maldição Desperta, a cada 5 ticks: não sente fome (comida e saturação cheias; o FoodData não roda,
	 * ver FoodDataMixin), não fica com veneno nem wither, e os passivos da origem que dependem do lugar.
	 */
	private static void curseStep(ServerPlayer p, SorcererData d, long now) {
		FoodData food = p.getFoodData();
		if (food.getFoodLevel() < 20) {
			food.setFoodLevel(20);
		}
		if (food.getSaturationLevel() < 5f) {
			food.setSaturation(5f);
		}
		int origin = Origins.curseAspect(d);
		switch (origin) {
			case Origins.FROST -> {
				if (p.getTicksFrozen() > 0) {
					p.setTicksFrozen(0);
				}
			}
			case Origins.VOLCANO -> {
				if (!p.isOnFire() && !p.isInLava()) {
					d.fireExposedSince = -1;
				} else if (d.fireExposedSince < 0) {
					d.fireExposedSince = now;
				}
			}
			case Origins.FOREST -> {
				if (p.isAlive() && p.getHealth() < p.getMaxHealth() && onPlants(p)) {
					p.heal(Origins.FOREST_HEAL_PER_STEP);
				}
			}
			default -> {
			}
		}
	}

	/** Em pé sobre grama, musgo ou folhas, ou dentro de uma planta. */
	private static boolean onPlants(ServerPlayer p) {
		BlockPos feet = p.blockPosition();
		BlockState in = p.level().getBlockState(feet);
		if (in.is(BlockTags.FLOWERS) || in.is(BlockTags.SAPLINGS) || in.is(BlockTags.REPLACEABLE_BY_TREES) || in.is(BlockTags.LEAVES)) {
			return true;
		}
		BlockState below = p.level().getBlockState(feet.below());
		return below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.MOSS_BLOCK) || below.is(BlockTags.LEAVES);
	}

	/** Origem criada ou trocada: limpa estados que dependiam da técnica antiga. */
	public static void onOriginChanged(ServerPlayer p, SorcererData d) {
		if (d.bladeArm && d.innate != Origins.MUTABLE_FORM) {
			ElementTechniques.setBladeArm(p, d, false);
		}
		d.markAttributesDirty();
	}

	/** Maldição Desperta: imune a veneno e wither (o efeito nem entra). */
	public static boolean curseImmune(SorcererData d, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
		return d.race == Origins.AWAKENED_CURSE && d.hasFlag(StoryFlags.ORIGIN_CHOSEN)
				&& (effect.equals(MobEffects.POISON) || effect.equals(MobEffects.WITHER));
	}

	/** Curandeiro em combate: aliados por perto regeneram (Médico de Campo mais forte; Restaurador limpa). */
	private static void healerAura(ServerPlayer p, SorcererData d) {
		List<ServerPlayer> players = p.serverLevel().players();
		double range = Origins.HEALER_AURA_RANGE * (1f + d.classBonus[ClassTree.HEAL_AURA]);
		double r2 = range * range;
		int amp = d.specialization == 1 ? 1 : 0;
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer ally = players.get(i);
			if (ally == p || ally.isSpectator() || !ally.isAlive() || ally.distanceToSqr(p) > r2) {
				continue;
			}
			ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, amp, false, true));
			if (d.specialization == 2) {
				ally.removeEffect(MobEffects.POISON);
				ally.removeEffect(MobEffects.WITHER);
				ally.removeEffect(MobEffects.WEAKNESS);
				ally.removeEffect(MobEffects.BLINDNESS);
				SorcererData ad = SorcererAttachments.get(ally);
				ad.overloadUntil = Math.min(ad.overloadUntil, PlayerSorcerer.now(ally) + 40);
			}
		}
		PlayerTechniques.fx(p.serverLevel(), FxPayload.HEAL_AURA, p.getX(), p.getY(0.1), p.getZ());
	}

	/** Arquiteto bloqueando: Resistência I para aliados por perto (e para si). */
	private static void architectCover(ServerPlayer p) {
		List<ServerPlayer> players = p.serverLevel().players();
		double r2 = Origins.ARCHITECT_RANGE * Origins.ARCHITECT_RANGE;
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer ally = players.get(i);
			if (!ally.isSpectator() && ally.isAlive() && ally.distanceToSqr(p) <= r2) {
				ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, true));
			}
		}
	}

	/** Regeneração de vida fora de combate (Curandeiro ×2, árvore e Karma). */
	public static float healthRegenMultiplier(SorcererData d) {
		return (d.sorcererClass == Origins.HEALER ? Origins.HEALER_REGEN : 1f) * (1f + d.classBonus[ClassTree.REGEN])
				* com.sorcerersandcurses.logic.Karma.healthRegenMult(d);
	}

	// =====================================================================================
	// Dano causado
	// =====================================================================================

	/** Multiplicador de todo dano do jogador (golpes e técnicas): selo do Receptáculo, marca do Caçador e Karma. */
	public static float outgoingMultiplier(ServerPlayer p, SorcererData d, LivingEntity target) {
		float m = com.sorcerersandcurses.logic.Karma.damageDealtMult(d);
		if (d.race == Origins.VESSEL && p.getHealth() < p.getMaxHealth() * Origins.VESSEL_SEAL_HEALTH) {
			m *= Origins.VESSEL_SEAL_DAMAGE;
		}
		if (d.sorcererClass == Origins.MARKSMAN && d.specialization == 1 && Marks.count() > 0
				&& Marks.has(Marks.HUNT, target, p)) {
			m *= Origins.HUNTER_MARK_DAMAGE + d.classBonus[ClassTree.MARK_DMG];
		}
		// Passivos das técnicas inatas que dependem do alvo.
		if (d.innate == Origins.VOTIVE_FLAME && target.isOnFire()) {
			m *= FLAME_BURNING_BONUS;
		} else if (d.innate == Origins.FUNERAL_BELL && controlled(target, p.server.getTickCount())) {
			m *= BELL_CONTROLLED_BONUS;
		}
		if (d.activeVows != 0) {
			boolean lowHp = p.getHealth() < p.getMaxHealth() * com.sorcerersandcurses.logic.BindingVows.LOW_HP_THRESHOLD;
			m *= com.sorcerersandcurses.logic.BindingVows.damageMultiplier(d, false, p.distanceToSqr(target), lowHp);
		}
		return m;
	}

	/** Atordoado (fraqueza forte do stun) ou silenciado (jogador). */
	private static boolean controlled(LivingEntity target, long now) {
		MobEffectInstance weak = target.getEffect(MobEffects.WEAKNESS);
		if (weak != null && weak.getAmplifier() >= 5) {
			return true;
		}
		return target instanceof ServerPlayer sp && now < SorcererAttachments.get(sp).silencedUntil;
	}

	/**
	 * Multiplicador extra de um golpe corpo a corpo (depois de Impacto, crítico e combo): Kurogane com
	 * reforço, Punho de Ferro, ferramentas, Punho Ressonante. Atualiza a sequência de críticos.
	 */
	public static float meleeMultiplier(ServerPlayer p, SorcererData d, LivingEntity target, long now) {
		float m = outgoingMultiplier(p, d, target) * (1f + d.classBonus[ClassTree.MELEE_DMG]);
		if (Origins.clanOf(d) == Origins.KUROGANE && d.reinforcing) {
			m *= Origins.KUROGANE_REINFORCED;
		}
		if (now < d.ironFistUntil) {
			m *= InnateTechniques.IRON_FIST_BONUS;
		}
		if (d.bladeArm) {
			m *= ElementTechniques.BLADE_DAMAGE;
		}
		if (d.innate == Origins.GREY_THREADS && Marks.count() > 0 && Marks.has(Marks.LINK, target, p)) {
			m *= THREAD_LINKED_BONUS;
		}
		if (now < d.staticUntil) {
			d.staticUntil = 0;
			m *= ElementTechniques.STATIC_BONUS;
			PlayerTechniques.fx(p.serverLevel(), FxPayload.STATIC, target.getX(), target.getY(0.5), target.getZ());
		}
		if (now < d.feintUntil) {
			d.feintUntil = 0;
			m *= ElementTechniques.FEINT_MULTIPLIER;
			d.hitStyle = DamageNumberPayload.CRIT;
			p.crit(target);
		}
		ItemStack stack = p.getMainHandItem();
		int tool = CursedTools.toolIndex(stack);
		if (tool >= 0) {
			m *= CursedTools.damageMultiplier(d, stack, tool, now);
		}
		if (d.sorcererClass == Origins.COMBAT && d.specialization == 1) {
			m *= 1f + Origins.RESONANT_CHAIN_STEP * d.critChain;
			boolean crit = d.hitStyle == DamageNumberPayload.CRIT || d.hitStyle == DamageNumberPayload.IMPACT;
			d.critChain = crit ? Math.min(Origins.RESONANT_CHAIN_MAX, d.critChain + 1) : 0;
		}
		return m;
	}

	/** Dano somado a um golpe corpo a corpo: Corpo Absorvente devolve o que guardou (×1,5). */
	public static float meleeFlatBonus(ServerPlayer p, SorcererData d, LivingEntity target, long now) {
		if (d.absorbed <= 0f) {
			return 0f;
		}
		float bonus = d.absorbed * ElementTechniques.ABSORB_RELEASE;
		d.absorbed = 0f;
		d.absorbUntil = 0;
		PlayerTechniques.fx(p.serverLevel(), FxPayload.SOUL_BURST, target.getX(), target.getY(0.5), target.getZ());
		return bonus;
	}

	/** Golpe corpo a corpo (antes do dano): sementes de ferro, efeito da ferramenta e passivos de origem. */
	public static void onMeleeAttack(ServerPlayer p, SorcererData d, LivingEntity target, long now) {
		if (now < d.seedPrimedUntil || now < d.ironFistUntil) {
			d.seedPrimedUntil = 0;
			InnateTechniques.plantSeed(p, d, target, 1, now);
		}
		CursedTools.onHit(p, d, target, now);
		if (d.bladeArm && target instanceof Enemy) {
			PlayerTechniques.grantMastery(p, ElementTechniques.BLADE_ARM, Techniques.xpPerHit(ElementTechniques.BLADE_ARM));
		}
		if (d.innate == Origins.VENOM_MIASMA) {
			com.sorcerersandcurses.technique.DiseaseTechniques.onMelee(p, d, target, now);
		}
		switch (Origins.curseAspect(d)) {
			case Origins.THUNDER -> {
				if (p.getRandom().nextFloat() < Origins.THUNDER_CHANCE) {
					ElementTechniques.bolt(p.serverLevel(), target.getX(), target.getY(), target.getZ());
					InnateTechniques.hurt(p, d, target, Origins.THUNDER_DAMAGE * com.sorcerersandcurses.logic.TechniqueDamage.magic(d), false);
				}
			}
			case Origins.FROST -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Origins.FROST_SLOW_TICKS, 0, false, true));
			case Origins.PLAGUE -> target.addEffect(new MobEffectInstance(MobEffects.POISON, Origins.PLAGUE_POISON_TICKS, 0, false, true));
			default -> {
			}
		}
	}

	/** Esquiva feita: passivo da Maré de Cinzas deixa uma nuvem que cega quem fica nela. */
	public static void onDodge(ServerPlayer p, SorcererData d, long now) {
		if (d.innate == Origins.ASH_TIDE) {
			Zones.add(Zones.ASH, p, p.getX(), p.getY(), p.getZ(), 2.5f, 0f, now + 60, false);
			PlayerTechniques.fx(p.serverLevel(), FxPayload.ASH, p.getX(), p.getY(0.3), p.getZ());
		}
	}

	// ---------- Pulso (Atirador) ----------

	public static float pulseMultiplier(SorcererData d) {
		return Origins.pulseMultiplier(d);
	}

	/** Vida do Pulso em ticks (alcance): Atirador +20%. */
	public static int pulseLifetime(SorcererData d, int base) {
		return d.sorcererClass == Origins.MARKSMAN ? Math.round(base * Origins.MARKSMAN_RANGE) : base;
	}

	/** Pulso acertou: Caçador marca, Artilheiro explode. */
	public static void onPulseHit(ServerPlayer p, LivingEntity target, float damage) {
		TechIndicators.hit(p, target, Techniques.PULSE);
		SorcererData d = SorcererAttachments.get(p);
		if (d.sorcererClass != Origins.MARKSMAN) {
			return;
		}
		long now = PlayerSorcerer.now(p);
		if (d.specialization == 1) {
			Marks.add(Marks.HUNT, target, p, now + Origins.HUNTER_MARK_TICKS, Long.MAX_VALUE, 1, 1, 0f);
		} else if (d.specialization == 2) {
			List<LivingEntity> list = InnateTechniques.hostilesAround(new ArrayList<>(), p, target.getX(), target.getY(0.5),
					target.getZ(), Origins.ARTILLERY_RADIUS);
			for (int i = 0; i < list.size(); i++) {
				if (list.get(i) != target) {
					InnateTechniques.hurt(p, d, list.get(i), damage * Origins.ARTILLERY_RATIO, true);
				}
			}
			PlayerTechniques.fx(p.serverLevel(), FxPayload.FLAME_BURST, target.getX(), target.getY(0.5), target.getZ());
		}
	}

	// =====================================================================================
	// Dano recebido
	// =====================================================================================

	/**
	 * Jogador vai tomar dano (ALLOW_DAMAGE): Reflexo, Contra-Espelho e Espinhos de Ferro.
	 * @return true se o dano deve ser cancelado
	 */
	public static boolean onPlayerHurt(ServerPlayer p, SorcererData d, DamageSource source, float amount, long now) {
		// Dano do ambiente: queda (Corrente Ascendente, Tufão), congelar (Geada), fogo e lava (Vulcão).
		if (source.is(DamageTypeTags.IS_FALL) && (now < d.featherUntil || Origins.curseAspect(d) == Origins.TYPHOON)) {
			return true;
		}
		int origin = Origins.curseAspect(d);
		if (origin == Origins.FROST && source.is(DamageTypeTags.IS_FREEZING)) {
			return true;
		}
		if (origin == Origins.VOLCANO && source.is(DamageTypeTags.IS_FIRE)) {
			if (d.fireExposedSince < 0) {
				d.fireExposedSince = now;
			}
			if (now - d.fireExposedSince < Origins.VOLCANO_FIRE_TICKS) {
				return true;
			}
		}
		Entity direct = source.getDirectEntity();
		if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == p) {
			return false;
		}
		// Passivo do Espelho Partido: 15% de desviar um projétil (sem devolver).
		if (d.innate == Origins.BROKEN_MIRROR && direct instanceof Projectile && p.getRandom().nextFloat() < MIRROR_DEFLECT_CHANCE) {
			direct.discard();
			PlayerTechniques.fx(p.serverLevel(), FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
			return true;
		}
		// Geada: passivo (atacante corpo a corpo fica lento) e Armadura de Gelo (lentidão forte).
		if (direct == attacker) {
			if (now < d.frostArmorUntil) {
				attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true));
				attacker.setTicksFrozen(Math.max(attacker.getTicksFrozen(), 150));
			} else if (d.innate == Origins.PERPETUAL_FROST) {
				attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FROST_ATTACKER_SLOW, 0, false, true));
			}
		}
		// Espelho: reflete o projétil para quem atirou.
		if ((now < d.reflectUntil || now < d.reflectAllUntil) && direct instanceof Projectile) {
			if (now >= d.reflectAllUntil) {
				d.reflectUntil = 0;
			}
			direct.discard();
			InnateTechniques.hurt(p, d, attacker, amount * InnateTechniques.REFLECT_MULTIPLIER, false);
			PlayerTechniques.fx(p.serverLevel(), FxPayload.MIRROR, p.getX(), p.getY(0.6), p.getZ());
			PlayerTechniques.grantMastery(p, InnateTechniques.MIRROR_REFLECT, 10);
			return true;
		}
		boolean melee = direct == attacker;
		if (melee && now < d.counterUntil) {
			d.counterUntil = 0;
			InnateTechniques.hurt(p, d, attacker, amount * InnateTechniques.COUNTER_MULTIPLIER, false);
			InnateTechniques.stun(attacker, Origins.controlTicks(d, 30));
			PlayerTechniques.fx(p.serverLevel(), FxPayload.MIRROR_SHATTER, attacker.getX(), attacker.getY(0.6), attacker.getZ());
			PlayerTechniques.grantMastery(p, InnateTechniques.MIRROR_COUNTER, 12);
			return true;
		}
		if (melee && now < d.thornsUntil) {
			InnateTechniques.plantSeed(p, d, attacker, 1, now);
			InnateTechniques.hurt(p, d, attacker, amount * InnateTechniques.THORNS_REFLECT, false);
			PlayerTechniques.grantMastery(p, InnateTechniques.IRON_THORNS, 6);
		}
		return false;
	}

	/**
	 * Qualquer dano (ALLOW_DAMAGE): invocações não ferem jogadores nem umas às outras, e o dono não
	 * fere as suas; um alvo com vela que ataca faz a vela explodir.
	 * @return true se o dano deve ser cancelado
	 */
	public static boolean onAnyDamage(LivingEntity victim, DamageSource source) {
		Entity attacker = source.getEntity();
		if (attacker == null) {
			return false;
		}
		if (Summons.isTamed(attacker) && (victim instanceof Player || Summons.isTamed(victim))) {
			return true;
		}
		if (attacker instanceof Player && Summons.ownerOf(victim) == attacker) {
			return true;
		}
		if (Marks.count() > 0 && attacker instanceof LivingEntity living && !(attacker instanceof Player)) {
			InnateTechniques.detonateCandle(living);
		}
		return false;
	}

	/** Depois do dano: Teia Compartilhada espalha pelos fios. */
	public static void afterDamage(LivingEntity victim, DamageSource source, float taken) {
		if (victim instanceof ServerPlayer vp && taken > 0f) {
			SorcererData vd = SorcererAttachments.get(vp);
			if (vd.innate == Origins.EXCHANGE) {
				ElementTechniques.tryEscape(vp, vd, PlayerSorcerer.now(vp));
			}
		}
		if (source.getEntity() instanceof ServerPlayer p && p != victim && Marks.count() > 0) {
			SorcererData d = SorcererAttachments.get(p);
			if (d.shareUntil > 0) {
				InnateTechniques.onLinkedDamaged(p, d, victim, taken, PlayerSorcerer.now(p));
			}
		}
	}

	/**
	 * Multiplicador do dano recebido (mixin em Player.actuallyHurt, antes da armadura): reforço (com a força
	 * da raça), Pele de Pedra, passivos do Vento e da Pedra, Terremoto parado e Corpo Absorvente.
	 */
	public static float damageTakenMultiplier(ServerPlayer p, SorcererData d, DamageSource source, float amount, long now) {
		float m = com.sorcerersandcurses.logic.Karma.damageTakenMult(d);
		if (d.reinforcing) {
			m *= com.sorcerersandcurses.logic.EnergyLogic.reinforceDamageTaken(d);
		}
		if (now < d.stoneSkinUntil) {
			m *= ElementTechniques.STONE_SKIN_TAKEN;
		}
		switch (d.innate) {
			case Origins.HOWLING_WIND -> {
				if (source.is(DamageTypeTags.IS_PROJECTILE)) {
					m *= WIND_PROJECTILE_TAKEN;
				}
			}
			case Origins.ANCIENT_STONE -> {
				if (now - d.lastHurtTick >= ElementTechniques.STONE_CALM_TICKS && source.getEntity() != null) {
					m *= ElementTechniques.STONE_CALM_TAKEN;
				}
			}
			default -> {
			}
		}
		d.lastHurtTick = now;
		if (Origins.curseAspect(d) == Origins.EARTHQUAKE && p.getDeltaMovement().horizontalDistanceSqr() < 1.0e-4) {
			m *= Origins.EARTHQUAKE_STILL;
		}
		if (now < d.absorbUntil) {
			float kept = amount * m * ElementTechniques.ABSORB_RATIO;
			d.absorbed = Math.min(ElementTechniques.ABSORB_CAP, d.absorbed + kept);
			m *= 1f - ElementTechniques.ABSORB_RATIO;
		}
		return m;
	}

	// =====================================================================================
	// Morte
	// =====================================================================================

	/** Um ser morreu pelas mãos de um jogador: Maldição Desperta se alimenta, Invocador doma, Lâmina Única conta. */
	public static void onKill(ServerPlayer p, LivingEntity dead) {
		SorcererData d = SorcererAttachments.get(p);
		if (d.race == Origins.AWAKENED_CURSE && d.hasFlag(StoryFlags.CE_UNLOCKED) && feeds(dead)) {
			d.energy = Math.min(d.maxEnergy, d.energy + d.maxEnergy * Origins.curseFeedPercent(d) / 100);
		}
		if (d.sorcererClass == Origins.SUMMONER) {
			Summons.tryTame(p, d, dead);
		}
		if (d.innate == Origins.CONTAGIOUS_FEVER) {
			com.sorcerersandcurses.technique.DiseaseTechniques.onKill(p, dead);
		}
		if (d.innate == Origins.MUTABLE_FORM) {
			ElementTechniques.rememberKill(p, dead);
			if (!Summons.isTamed(dead)) {
				p.heal(MUTABLE_KILL_HEAL); // passivo: a alma do derrotado remenda o corpo
			}
		}
		if (d.sorcererClass == Origins.TOOL_MASTER && d.specialization == 2) {
			ItemStack stack = p.getMainHandItem();
			if (CursedTools.toolIndex(stack) >= 0 && dead instanceof Enemy) {
				CursedTools.addKill(stack);
			}
		}
	}

	/** Humanos hostis e maldições menores alimentam a Maldição Desperta. */
	private static boolean feeds(LivingEntity dead) {
		return dead instanceof AbstractIllager || dead instanceof Witch
				|| (dead instanceof Enemy && dead.getMaxHealth() <= 40f && !Summons.isTamed(dead));
	}

	// =====================================================================================
	// Bloqueio (Guardião, Arquiteto)
	// =====================================================================================

	/** Começou a bloquear: Guardião provoca as maldições por perto; Arquiteto cobre os aliados. */
	public static void onBlockStart(ServerPlayer p, SorcererData d) {
		if (d.sorcererClass == Origins.COMBAT && d.specialization == 2) {
			// Só no começo do bloqueio: uma busca numa caixa de raio 8.
			List<Mob> mobs = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(Origins.GUARDIAN_TAUNT_RANGE));
			for (int i = 0; i < mobs.size(); i++) {
				Mob m = mobs.get(i);
				if (m instanceof Enemy && m.isAlive() && !Summons.isTamed(m)) {
					m.setTarget(p);
				}
			}
		}
		if (d.sorcererClass == Origins.BARRIER && d.specialization == 2) {
			architectCover(p);
		}
	}

	/** Bônus de bloqueio do Guardião (soma à redução, com teto próprio). */
	public static float blockReduction(SorcererData d, float reduction) {
		if (d.innate == Origins.IRON_SEEDS) {
			reduction += IRON_BLOCK_BONUS; // passivo do Ferro
		}
		if (d.sorcererClass == Origins.COMBAT && d.specialization == 2) {
			return Math.min(Origins.GUARDIAN_BLOCK_CAP, reduction + Origins.GUARDIAN_BLOCK_BONUS + d.classBonus[ClassTree.BLOCK]);
		}
		return Math.min(Origins.GUARDIAN_BLOCK_CAP, reduction + d.classBonus[ClassTree.BLOCK]);
	}

	/** Guardião não paga EA para firmar a guarda. */
	public static boolean freeBlock(SorcererData d) {
		return d.sorcererClass == Origins.COMBAT && d.specialization == 2;
	}

	// =====================================================================================
	// Diversos
	// =====================================================================================

	/** Corpo Restringido não usa técnicas de energia. */
	public static boolean blocksTechniques(SorcererData d) {
		return !Origins.usesEnergy(d.race);
	}

	/** Mestre de Ferramentas: trocar de arma não zera a barra de ataque. */
	public static boolean freeWeaponSwap(ServerPlayer p) {
		SorcererData d = p.getAttached(SorcererAttachments.SORCERER_DATA);
		return d != null && d.sorcererClass == Origins.TOOL_MASTER;
	}

	/** Saiu do servidor: limpa marcas, zonas e invocações dele. */
	public static void onDisconnect(ServerPlayer p) {
		ElementTechniques.forget(p);
		Marks.clearOwner(p);
		com.sorcerersandcurses.technique.Zones.clearOwner(p);
		Summons.releaseAll(p);
	}

	/** Efeito visual pontual numa entidade. */
	static void fx(ServerLevel level, byte kind, Entity e) {
		PlayerTechniques.fx(level, kind, e.getX(), e.getY(0.6), e.getZ());
	}
}
