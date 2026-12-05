package com.sorcerersandcurses.player;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.AttrFormulas;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Stamina;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import com.sorcerersandcurses.net.EnergyPayload;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import com.sorcerersandcurses.net.FxPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.network.chat.Component;
import com.sorcerersandcurses.net.SheetPayload;
import com.sorcerersandcurses.net.TechniquePayload;
import com.sorcerersandcurses.technique.PlayerTechniques;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Ponte entre o SorcererData (lógica pura) e o jogador do Minecraft:
 * modificadores de atributo, sincronização e ações vindas do cliente.
 */
public final class PlayerSorcerer {
	// Identificadores fixos dos modificadores: atualizar substitui, nunca duplica.
	private static final ResourceLocation STR_DAMAGE = SorcerersMod.id("str_damage");
	private static final ResourceLocation STR_KNOCKBACK = SorcerersMod.id("str_knockback");
	private static final ResourceLocation RES_HEALTH = SorcerersMod.id("res_health");
	private static final ResourceLocation RES_ARMOR = SorcerersMod.id("res_armor");
	private static final ResourceLocation RES_KB_RESIST = SorcerersMod.id("res_kb_resist");
	private static final ResourceLocation AGI_SPEED = SorcerersMod.id("agi_speed");
	private static final ResourceLocation AGI_ATTACK_SPEED = SorcerersMod.id("agi_attack_speed");
	/** Origens de maldição: Tufão +10% de velocidade, Terremoto sem empurrão. */
	private static final ResourceLocation TYPHOON_SPEED = SorcerersMod.id("typhoon_speed");
	private static final ResourceLocation EARTHQUAKE_KB = SorcerersMod.id("earthquake_kb");

	/** Modificadores de estado são imutáveis e criados uma vez: alternar não aloca. */
	private static final ResourceLocation REINFORCE_ID = SorcerersMod.id("reinforce_damage");
	/** Um modificador por nível de maestria do reforço (I a V). */
	private static final AttributeModifier[] REINFORCE_DAMAGE = new AttributeModifier[Techniques.MAX_MASTERY];
	/** Reforço das maldições (60% da força), também criado uma vez. */
	private static final AttributeModifier[] REINFORCE_DAMAGE_CURSE = new AttributeModifier[Techniques.MAX_MASTERY];

	static {
		for (int i = 0; i < REINFORCE_DAMAGE.length; i++) {
			REINFORCE_DAMAGE[i] = new AttributeModifier(REINFORCE_ID, Techniques.reinforceBonus(i + 1),
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			REINFORCE_DAMAGE_CURSE[i] = new AttributeModifier(REINFORCE_ID,
					Techniques.reinforceBonus(i + 1) * com.sorcerersandcurses.logic.Origins.CURSE_REINFORCE_STRENGTH,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		}
	}

	private static final AttributeModifier CONCENTRATE_ROOT = new AttributeModifier(
			SorcerersMod.id("concentrate_root"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	private static final AttributeModifier BLOCK_SLOW = new AttributeModifier(
			SorcerersMod.id("block_slow"), Techniques.BLOCK_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	private static final AttributeModifier HEAVY_SLOW = new AttributeModifier(
			SorcerersMod.id("heavy_slow"), Techniques.HEAVY_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	private PlayerSorcerer() {}

	public static long now(ServerPlayer player) {
		return player.server.getTickCount();
	}

	/** Passo periódico do jogador (a cada 5 ticks, deslocado pelo id). */
	public static void update(ServerPlayer player, SorcererData d, long now) {
		boolean wasReinforcing = d.reinforcing;
		EnergyLogic.update(d, now);
		regenerateHealth(player, d, now);
		OriginRules.update(player, d, now);
		if (wasReinforcing && !d.reinforcing) {
			removeModifier(player, Attributes.ATTACK_DAMAGE, REINFORCE_ID);
		}
		// Janela do Impacto passou sem acerto: a sequência zera e o Foco cai.
		if (Techniques.expireImpactWindow(d, now)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.focus_lost"), true);
			PlayerTechniques.fx(player.serverLevel(), FxPayload.FOCUS_LOST, player.getX(), player.getY(0.6), player.getZ());
		}
		// Missões (Fase 4): 1 a cada 4 passos = a cada 20 ticks, deslocado pelo id como o passo.
		if ((now + player.getId()) % 20 == 0) {
			com.sorcerersandcurses.quest.QuestEvents.periodic(player, d);
		}
		flush(player, d, now);
	}

	/**
	 * Regeneração leve de vida fora de combate, escalando com RES. Roda no mesmo passo de 5 ticks
	 * da energia; heal() do vanilla já sincroniza a vida com o cliente.
	 */
	private static void regenerateHealth(ServerPlayer player, SorcererData d, long now) {
		if (d.inCombat(now) || !player.isAlive() || player.getHealth() >= player.getMaxHealth()) {
			return;
		}
		float perStep = AttrFormulas.healthRegenPerSecond(d.effective[Attr.RES]) / EnergyLogic.UPDATES_PER_SECOND
				* OriginRules.healthRegenMultiplier(d);
		player.heal(perStep);
	}

	/** Aplica o que estiver sujo e envia o que mudou. Seguro chamar fora do tick. */
	public static void flush(ServerPlayer player, SorcererData d, long now) {
		applyDerived(player, d);
		if (d.sheetDirty) {
			d.sheetDirty = false;
			ServerPlayNetworking.send(player, SheetPayload.of(d));
		}
		if (d.techDirty) {
			d.techDirty = false;
			ServerPlayNetworking.send(player, TechniquePayload.of(d, now));
		}
		if (d.questDirty) {
			d.questDirty = false;
			ServerPlayNetworking.send(player, com.sorcerersandcurses.net.QuestPayload.of(d));
		}
		int state = EnergyLogic.stateBits(d, now);
		if (EnergyLogic.shouldSync(d, now, state)) {
			EnergyLogic.markSent(d, now, state);
			ServerPlayNetworking.send(player, new EnergyPayload(d.energy, d.maxEnergy, d.momentum, state, d.stamina, d.maxStamina));
		}
		int flags = entityFlags(d, now);
		if (flags != d.lastEntityFlags) {
			d.lastEntityFlags = flags;
			sendEntityFlags(player, (byte) flags);
		}
	}

	/** Estado visual que os outros jogadores precisam ver (aura, braços cruzados, punho preparado). */
	public static int entityFlags(SorcererData d, long now) {
		int f = 0;
		if (d.reinforcing) f |= EntityFlagsPayload.REINFORCE;
		if (d.blocking) f |= EntityFlagsPayload.BLOCK;
		if (now < d.fistPrimedUntil) f |= EntityFlagsPayload.FIST;
		if (d.grade == Grade.GRADE_4) f |= EntityFlagsPayload.RED_AURA;
		if (d.race == com.sorcerersandcurses.logic.Origins.AWAKENED_CURSE) f |= EntityFlagsPayload.PURPLE_AURA;
		if (d.bladeArm) f |= EntityFlagsPayload.BLADE;
		return f;
	}

	/** Só quando as flags mudam: para o próprio jogador e para quem o enxerga. */
	private static void sendEntityFlags(ServerPlayer player, byte flags) {
		EntityFlagsPayload payload = new EntityFlagsPayload(player.getId(), flags);
		ServerPlayNetworking.send(player, payload);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
	}

	/** Outro jogador começou a enxergar este: manda o estado visual atual, se houver. */
	public static void onStartTracking(ServerPlayer tracked, ServerPlayer watcher) {
		SorcererData d = tracked.getAttached(SorcererAttachments.SORCERER_DATA);
		if (d != null && d.lastEntityFlags > 0) {
			ServerPlayNetworking.send(watcher, new EntityFlagsPayload(tracked.getId(), (byte) d.lastEntityFlags));
		}
	}

	/** Login e respawn: zera estado de combate, reaplica modificadores e envia tudo. */
	public static void onSpawn(ServerPlayer player, boolean healToFull) {
		SorcererData d = SorcererAttachments.get(player);
		d.resetRuntime();
		d.resetSync();
		removeModifier(player, Attributes.ATTACK_DAMAGE, REINFORCE_ID);
		removeModifier(player, Attributes.MOVEMENT_SPEED, CONCENTRATE_ROOT.id());
		removeModifier(player, Attributes.MOVEMENT_SPEED, BLOCK_SLOW.id());
		removeModifier(player, Attributes.MOVEMENT_SPEED, HEAVY_SLOW.id());
		removeModifier(player, Attributes.ENTITY_INTERACTION_RANGE, SorcerersMod.id("blade_arm_reach"));
		removeModifier(player, Attributes.KNOCKBACK_RESISTANCE, SorcerersMod.id("stone_skin_kb"));
		if (healToFull && d.hasFlag(com.sorcerersandcurses.logic.StoryFlags.CE_UNLOCKED)) {
			com.sorcerersandcurses.logic.EnergyLogic.recomputeDerived(d);
			d.energy = d.maxEnergy; // volta da morte com a reserva cheia
		}
		flush(player, d, now(player));
		if (healToFull) {
			player.setHealth(player.getMaxHealth());
		}
	}

	/** Bônus dos atributos como modificadores do vanilla: o jogo já calcula e sincroniza. */
	private static void applyAttributeModifiers(ServerPlayer p, SorcererData d) {
		float[] e = d.effective;
		set(p, Attributes.ATTACK_DAMAGE, STR_DAMAGE, e[Attr.FOR] * AttrFormulas.FOR_ATTACK_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.ATTACK_KNOCKBACK, STR_KNOCKBACK, e[Attr.FOR] * AttrFormulas.FOR_KNOCKBACK, AttributeModifier.Operation.ADD_VALUE);
		// Vida máxima pela RES sem os pontos do reforço: ligar o reforço não dá vida.
		set(p, Attributes.MAX_HEALTH, RES_HEALTH, d.baseEffectiveRes * AttrFormulas.RES_HEALTH, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.ARMOR, RES_ARMOR, e[Attr.RES] * AttrFormulas.RES_ARMOR, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.KNOCKBACK_RESISTANCE, RES_KB_RESIST, AttrFormulas.knockbackResist(e[Attr.RES]),
				AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.MOVEMENT_SPEED, AGI_SPEED, e[Attr.AGI] * AttrFormulas.AGI_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.ATTACK_SPEED, AGI_ATTACK_SPEED, e[Attr.AGI] * AttrFormulas.AGI_ATTACK_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		int origin = com.sorcerersandcurses.logic.Origins.curseAspect(d);
		set(p, Attributes.MOVEMENT_SPEED, TYPHOON_SPEED, origin == com.sorcerersandcurses.logic.Origins.TYPHOON
				? com.sorcerersandcurses.logic.Origins.TYPHOON_SPEED : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.KNOCKBACK_RESISTANCE, EARTHQUAKE_KB, origin == com.sorcerersandcurses.logic.Origins.EARTHQUAKE ? 1.0 : 0.0,
				AttributeModifier.Operation.ADD_VALUE);
		if (p.getHealth() > p.getMaxHealth()) {
			p.setHealth(p.getMaxHealth());
		}
	}

	/**
	 * Modificadores permanentes são salvos com o jogador e carregados antes da vida,
	 * então a vida extra de RES não é cortada ao relogar.
	 */
	private static void set(ServerPlayer p, Holder<Attribute> attribute, ResourceLocation id, double amount,
			AttributeModifier.Operation op) {
		AttributeInstance inst = p.getAttribute(attribute);
		if (inst == null) {
			return;
		}
		if (amount == 0.0) {
			inst.removeModifier(id);
			return;
		}
		AttributeModifier current = inst.getModifier(id);
		if (current != null && current.amount() == amount && current.operation() == op) {
			return;
		}
		inst.addOrReplacePermanentModifier(new AttributeModifier(id, amount, op));
	}

	private static void removeModifier(ServerPlayer p, Holder<Attribute> attribute, ResourceLocation id) {
		AttributeInstance inst = p.getAttribute(attribute);
		if (inst != null) {
			inst.removeModifier(id);
		}
	}

	private static void addTransient(ServerPlayer p, Holder<Attribute> attribute, AttributeModifier modifier) {
		AttributeInstance inst = p.getAttribute(attribute);
		if (inst != null) {
			inst.addOrUpdateTransientModifier(modifier);
		}
	}

	public static void setReinforcing(ServerPlayer player, SorcererData d, boolean on) {
		// Maldições: o reforço não gasta EA, então liga mesmo com a reserva vazia.
		if (on && (!d.hasFlag(StoryFlags.CE_UNLOCKED) || (d.energy <= 0 && !com.sorcerersandcurses.logic.Origins.freeReinforce(d)))) {
			on = false;
		}
		if (d.reinforcing == on) {
			return;
		}
		d.reinforcing = on;
		if (on) {
			Techniques.onReinforceActivated(d, now(player));
			refreshReinforceModifier(player, d);
			com.sorcerersandcurses.technique.TechIndicators.self(player, Techniques.REINFORCE, 0);
		} else {
			removeModifier(player, Attributes.ATTACK_DAMAGE, REINFORCE_ID);
		}
		// Pontos do reforço em FOR/RES/AGI: recalcula derivados e modificadores na hora.
		d.markAttributesDirty();
		applyDerived(player, d);
	}

	/** Recalcula derivados e reaplica os modificadores do vanilla, se algo mudou. */
	public static void applyDerived(ServerPlayer player, SorcererData d) {
		if (d.derivedDirty) {
			EnergyLogic.recomputeDerived(d);
		}
		if (d.modifiersDirty) {
			applyAttributeModifiers(player, d);
			d.modifiersDirty = false;
		}
	}

	/** Bloqueio (braços cruzados): segurar a tecla deixa mais lento; a redução entra no mixin de dano. */
	public static void setBlocking(ServerPlayer player, SorcererData d, boolean on) {
		if (on && (player.isSpectator() || !Stamina.canBlock(d) || d.heavyCharging())) {
			on = false;
		}
		if (d.blocking == on) {
			return;
		}
		d.blocking = on;
		long now = now(player);
		if (on) {
			Techniques.onBlockStart(d, now);
			addTransient(player, Attributes.MOVEMENT_SPEED, BLOCK_SLOW);
			OriginRules.onBlockStart(player, d);
			if (d.concentrating) {
				setConcentrating(player, d, false);
			}
		} else {
			Techniques.onBlockEnd(d, now);
			removeModifier(player, Attributes.MOVEMENT_SPEED, BLOCK_SLOW.id());
		}
	}

	/**
	 * A estamina zerou bloqueando: a guarda quebra. O bloqueio desliga (só volta com a barra cheia)
	 * e o jogador fica atordoado por 1 s.
	 */
	public static void onGuardBreak(ServerPlayer player, SorcererData d) {
		d.blocking = false;
		Techniques.onBlockEnd(d, now(player));
		removeModifier(player, Attributes.MOVEMENT_SPEED, BLOCK_SLOW.id());
		player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false));
		player.displayClientMessage(Component.translatable("message.sorcerers.guard_broken"), true);
		PlayerTechniques.fx(player.serverLevel(), FxPayload.GUARD_BREAK, player.getX(), player.getY(0.7), player.getZ());
	}

	/** Lentidão durante a preparação do ataque forte. */
	public static void setHeavySlow(ServerPlayer player, boolean on) {
		if (on) {
			addTransient(player, Attributes.MOVEMENT_SPEED, HEAVY_SLOW);
		} else {
			removeModifier(player, Attributes.MOVEMENT_SPEED, HEAVY_SLOW.id());
		}
	}

	/** Reaplica o bônus do reforço conforme a maestria atual (ao ligar ou ao subir de nível). */
	public static void refreshReinforceModifier(ServerPlayer player, SorcererData d) {
		if (d.reinforcing) {
			int level = Techniques.masteryLevel(d, Techniques.REINFORCE) - 1;
			addTransient(player, Attributes.ATTACK_DAMAGE,
					com.sorcerersandcurses.logic.Origins.reinforceStrength(d) < 1f ? REINFORCE_DAMAGE_CURSE[level] : REINFORCE_DAMAGE[level]);
		}
	}

	public static void setConcentrating(ServerPlayer player, SorcererData d, boolean on) {
		if (on && !d.hasFlag(StoryFlags.CE_UNLOCKED)) {
			on = false;
		}
		if (d.concentrating == on) {
			return;
		}
		d.concentrating = on;
		if (on) {
			addTransient(player, Attributes.MOVEMENT_SPEED, CONCENTRATE_ROOT);
		} else {
			removeModifier(player, Attributes.MOVEMENT_SPEED, CONCENTRATE_ROOT.id());
		}
	}

	/** Ação vinda do cliente. O servidor valida tudo; o cliente só pede. */
	public static void handleAction(ServerPlayer player, byte action, byte arg) {
		handleAction(player, action, arg, 1);
	}

	public static void handleAction(ServerPlayer player, byte action, byte arg, int amount) {
		if (!player.isAlive()) {
			return;
		}
		SorcererData d = SorcererAttachments.get(player);
		switch (action) {
			case ActionPayload.TOGGLE_REINFORCE -> setReinforcing(player, d, !d.reinforcing);
			case ActionPayload.CONCENTRATE_START -> setConcentrating(player, d, true);
			case ActionPayload.CONCENTRATE_STOP -> setConcentrating(player, d, false);
			case ActionPayload.ALLOCATE_POINT -> Progression.allocate(d, arg, amount);
			case ActionPayload.BUY_POINT_TP -> Progression.buyWithTp(d, arg, amount);
			case ActionPayload.USE_SLOT -> PlayerTechniques.useSlot(player, d, arg, now(player));
			case ActionPayload.DODGE -> PlayerTechniques.dodge(player, d, now(player), arg == 1);
			case ActionPayload.BLOCK_START -> setBlocking(player, d, true);
			case ActionPayload.BLOCK_STOP -> setBlocking(player, d, false);
			case ActionPayload.HEAVY_ATTACK -> PlayerTechniques.startHeavy(player, d, now(player));
			default -> {
				// Criação do personagem, classe, especialização e slots (Fase 3).
				if (!OriginRules.handleAction(player, d, action, arg, amount)) {
					return;
				}
			}
		}
		flush(player, d, now(player));
	}

	/** Dano dado ou recebido por um jogador: combate, Ímpeto e interrupção da concentração. */
	public static void onCombatHit(ServerPlayer player, boolean dealt) {
		SorcererData d = SorcererAttachments.get(player);
		EnergyLogic.onCombatHit(d, now(player), dealt);
		if (!dealt && d.concentrating) {
			setConcentrating(player, d, false);
		}
	}
}
