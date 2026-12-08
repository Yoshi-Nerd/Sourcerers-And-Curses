package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.BannerPayload;
import com.sorcerersandcurses.net.CurtainPayload;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.MobGradeEvents;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.CursedSpiritEntity;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.SorcererEntities;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Evento dinâmico de Véu / Cortina (Curtain) na Cidade Amaldiçoada:
 * abaixa uma cúpula negra translúcida de raio 24 (zero blocos alterados), invoca um Espírito
 * de Grau Especial/Alto + escoltas e recompensa com Ienes (¥), TP, Fama e XP ao dissipar o Véu.
 */
public final class CurtainEvents {
	public static final String CURTAIN_BOSS_TAG = "sorcerers_curtain_boss";
	public static final float RADIUS = 24.0f;
	private static final long DURATION_TICKS = 4800L; // 4 minutos
	private static final long COOLDOWN_TICKS = 9600L; // 8 minutos entre eventos naturais

	private static boolean active;
	private static ServerLevel level;
	private static double cx, cy, cz;
	private static int grade;
	private static UUID bossUuid;
	private static long expiresAt;
	private static long nextAllowedAt;
	private static int ambientCounter;

	private CurtainEvents() {}

	public static boolean isActive() {
		return active;
	}

	/** Checagem ambiental leve chamada quando o jogador está no bioma Cidade Amaldiçoada (a cada 20 ticks). */
	public static void tryAmbientTrigger(ServerPlayer player) {
		if (active || player.isSpectator()) {
			return;
		}
		long now = PlayerSorcerer.now(player);
		if (now < nextAllowedAt) {
			return;
		}
		if (++ambientCounter < 20) { // ~1 tentativa a cada 20 s dentro da Cidade
			return;
		}
		ambientCounter = 0;
		if (player.getRandom().nextFloat() < 0.14f) {
			startAt(player);
		}
	}

	/** Inicia um Evento de Cortina centrado no jogador (usado no ambiental e em `/sc curtain start`). */
	public static boolean startAt(ServerPlayer player) {
		ServerLevel sl = player.serverLevel();
		if (active) {
			clear(sl.getServer());
		}
		SorcererData d = SorcererAttachments.get(player);
		int g = Math.max(Grade.GRADE_3, Math.min(Grade.SPECIAL, d.grade + 1));
		cx = player.getX();
		cy = player.getY();
		cz = player.getZ();
		grade = g;
		level = sl;
		long now = PlayerSorcerer.now(player);
		expiresAt = now + DURATION_TICKS;
		nextAllowedAt = now + COOLDOWN_TICKS;
		active = true;

		// Invoca o Chefe da Cortina + 2 escoltas errantes
		CursedSpiritEntity boss = SorcererEntities.CURSED_SPIRIT.create(sl);
		if (boss != null) {
			boss.setVariant(CursedSpiritEntity.VARIANT_FINGER_BEARER);
			boss.moveTo(cx + 6.0, cy, cz, 0f, 0f);
			boss.setPersistenceRequired();
			boss.addTag(CURTAIN_BOSS_TAG);
			setBase(boss, Attributes.MAX_HEALTH, 90.0 + g * 45.0);
			setBase(boss, Attributes.ATTACK_DAMAGE, 6.0 + g * 2.0);
			setBase(boss, Attributes.SCALE, 1.55);
			setBase(boss, Attributes.KNOCKBACK_RESISTANCE, 0.5);
			boss.setHealth(boss.getMaxHealth());
			boss.setCustomName(Component.translatable("entity.sorcerers.curtain_boss"));
			boss.setCustomNameVisible(true);
			boss.setTarget(player);
			MobGradeEvents.assign(boss, (byte) g, false);
			sl.addFreshEntity(boss);
			QuestBossBars.track(boss);
			bossUuid = boss.getUUID();
		}
		for (int i = 0; i < 2; i++) {
			CursedSpiritEntity escort = SorcererEntities.CURSED_SPIRIT.create(sl);
			if (escort != null) {
				escort.setVariant(CursedSpiritEntity.VARIANT_LESSER);
				escort.moveTo(cx + (i == 0 ? -5.0 : 5.0), cy, cz + 5.0, 0f, 0f);
				escort.setTarget(player);
				MobGradeEvents.assign(escort, (byte) Math.max(Grade.GRADE_4, g - 1), false);
				sl.addFreshEntity(escort);
			}
		}

		CurtainPayload payload = new CurtainPayload(true, (float) cx, (float) cy, (float) cz, RADIUS);
		BannerPayload banner = new BannerPayload(BannerPayload.CURTAIN_START, g, 0);
		List<ServerPlayer> players = sl.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer sp = players.get(i);
			ServerPlayNetworking.send(sp, payload);
			if (sp.distanceToSqr(cx, cy, cz) <= 64.0 * 64.0) {
				ServerPlayNetworking.send(sp, banner);
				sp.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5f, 0.7f);
			}
		}
		return true;
	}

	/** Sincroniza cortina ativa quando um jogador entra no servidor. */
	public static void syncTo(ServerPlayer player) {
		if (active && level == player.serverLevel()) {
			ServerPlayNetworking.send(player, new CurtainPayload(true, (float) cx, (float) cy, (float) cz, RADIUS));
		}
	}

	/** Checa expiração a cada 20 ticks (custo de um único boolean quando inativo). */
	public static void tick(MinecraftServer server, long now) {
		if (!active) {
			return;
		}
		if (now >= expiresAt || level == null) {
			clear(server);
		}
	}

	/** Detecta morte do Chefe da Cortina, dissipa o Véu e premia participantes próximos. */
	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (!active || dead.getTags().isEmpty() || !dead.getTags().contains(CURTAIN_BOSS_TAG)) {
			return;
		}
		if (bossUuid != null && !bossUuid.equals(dead.getUUID())) {
			return;
		}
		int g = grade;
		int yen = 800 + 400 * g;
		int tp = 80 + 30 * g;
		int fame = 40 + 20 * g;
		int xp = 600 + 300 * g;

		if (level != null) {
			PlayerTechniques.fx(level, FxPayload.DOMAIN_SHATTER, cx, cy + 2.0, cz);
			List<ServerPlayer> players = level.players();
			BannerPayload banner = new BannerPayload(BannerPayload.CURTAIN_CLEAR, yen, 0);
			for (int i = 0, n = players.size(); i < n; i++) {
				ServerPlayer sp = players.get(i);
				if (sp.distanceToSqr(cx, cy, cz) <= 48.0 * 48.0 || source.getEntity() == sp) {
					SorcererData d = SorcererAttachments.get(sp);
					Progression.grantXp(d, xp);
					d.trainingPoints += tp;
					d.gainYen(yen);
					Fame.grant(d, fame);
					d.markSheetDirty();
					PlayerSorcerer.flush(sp, d, PlayerSorcerer.now(sp));
					ServerPlayNetworking.send(sp, banner);
					sp.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.9f);
					com.sorcerersandcurses.player.SorcererAdvancements.grant(sp, com.sorcerersandcurses.player.SorcererAdvancements.FIRST_CURTAIN);
					com.sorcerersandcurses.player.SorcererAdvancements.syncProgress(sp, d);
					sp.sendSystemMessage(Component.translatable("message.sorcerers.curtain_cleared", Progression.scaledXp(d, xp), tp, d.scaledYen(yen), Fame.scaled(d, fame)));
				}
			}
			clear(level.getServer());
		} else {
			active = false;
		}
	}

	public static void clear(MinecraftServer server) {
		if (active && level != null && bossUuid != null) {
			net.minecraft.world.entity.Entity e = level.getEntity(bossUuid);
			if (e instanceof LivingEntity living && living.isAlive()) {
				QuestBossBars.untrack(living);
				living.discard();
			}
		}
		active = false;
		bossUuid = null;
		level = null;
		if (server != null) {
			List<ServerPlayer> players = server.getPlayerList().getPlayers();
			for (int i = 0, n = players.size(); i < n; i++) {
				ServerPlayNetworking.send(players.get(i), CurtainPayload.CLEAR);
			}
		}
	}

	private static void setBase(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double val) {
		AttributeInstance inst = e.getAttribute(attr);
		if (inst != null) {
			inst.setBaseValue(val);
		}
	}
}
