package com.sorcerersandcurses.player;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Difficulty;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.quest.QuestWorld;
import com.sorcerersandcurses.world.WorldSitesData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

/**
 * Dificuldade global do mundo no servidor (Fase Final, item 15): guarda a escolha no WorldSitesData, copia os
 * multiplicadores para o cache de cada jogador, aplica vida aos hostis no ENTITY_LOAD e o dano recebido no
 * PlayerDamageMixin (valores estáticos, sem lookup por golpe), e o Permadeath de O Mais Honrado.
 */
public final class DifficultyRules {
	public static final ResourceLocation HP_MOD = SorcerersMod.id("difficulty_hp");
	private static byte current = Difficulty.DEFAULT;
	private static final List<LivingEntity> REUSABLE_MOBS = new ArrayList<>();

	private DifficultyRules() {}

	public static byte current() {
		return current;
	}

	/** Início do servidor: lê a dificuldade salva para o cache estático. */
	public static void onServerStarted(MinecraftServer server) {
		current = Difficulty.clamp(WorldSitesData.get(server.overworld()).difficulty);
	}

	/** Login, respawn e troca: multiplicadores no cache do jogador e se a tela de Origem pode escolher. */
	public static void applyTo(ServerPlayer p, SorcererData d) {
		WorldSitesData data = WorldSitesData.get(p.server.overworld());
		current = Difficulty.clamp(data.difficulty);
		Difficulty.apply(d, current);
		d.worldDifficulty = current;
		d.canChooseDifficulty = !d.hasFlag(StoryFlags.ORIGIN_CHOSEN)
				&& (!data.difficultyChosen || d.hasFlag(StoryFlags.DIFFICULTY_REPICK));
		d.markSheetDirty();
	}

	public static void applyAll(MinecraftServer server) {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			SorcererData d = SorcererAttachments.get(p);
			applyTo(p, d);
			PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		}
	}

	/** Escolha na tela de Origem (C2S): só antes da origem e se o mundo ainda não escolheu (ou Permadeath). */
	public static boolean choose(ServerPlayer p, SorcererData d, int id) {
		if (!d.canChooseDifficulty || d.hasFlag(StoryFlags.ORIGIN_CHOSEN) || id < 0 || id >= Difficulty.COUNT) {
			return false;
		}
		set(p.server, (byte) id);
		return true;
	}

	/** Grava a dificuldade do mundo e trava a escolha (também usado por /sc difficulty). */
	public static void set(MinecraftServer server, byte id) {
		WorldSitesData data = WorldSitesData.get(server.overworld());
		data.difficulty = Difficulty.clamp(id);
		data.difficultyChosen = true;
		data.setDirty();
		current = data.difficulty;
		applyAll(server);
	}

	/** Multiplicador do dano que o jogador recebe: fonte hostil (golpe, projétil ou Domínio de chefe). */
	public static float damageTakenMult(DamageSource source) {
		if (current == Difficulty.SORCERER) {
			return 1f;
		}
		Entity attacker = source.getEntity();
		Entity direct = source.getDirectEntity();
		if (attacker instanceof Enemy || direct instanceof Enemy) {
			return Difficulty.ENEMY_DAMAGE[current];
		}
		return 1f;
	}

	/** ENTITY_LOAD: vida dos hostis elegíveis e chefes (mantém a fração de vida atual). */
	public static void onEntityLoad(Entity entity) {
		if (!(entity instanceof LivingEntity living) || !MobGradeEvents.eligible(entity)) {
			return;
		}
		applyHealth(living, Difficulty.ENEMY_HP[current]);
	}

	public static void applyHealth(LivingEntity living, float mult) {
		AttributeInstance inst = living.getAttribute(Attributes.MAX_HEALTH);
		if (inst == null) {
			return;
		}
		double amount = mult - 1.0;
		AttributeModifier old = inst.getModifier(HP_MOD);
		if (old == null ? Math.abs(amount) < 1e-6 : Math.abs(old.amount() - amount) < 1e-6) {
			return;
		}
		float frac = living.getMaxHealth() > 0f ? living.getHealth() / living.getMaxHealth() : 1f;
		if (Math.abs(amount) < 1e-6) {
			inst.removeModifier(HP_MOD);
		} else {
			inst.addOrReplacePermanentModifier(new AttributeModifier(HP_MOD, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		living.setHealth(Math.max(1f, living.getMaxHealth() * frac));
	}

	/**
	 * AFTER_RESPAWN depois de morrer: em O Mais Honrado, o personagem que morreu recomeça do zero (ficha nova,
	 * inventário limpo, mobs de missão e do Quadro dele descartados) e volta à tela de Origem, onde pode escolher
	 * outra dificuldade. O mundo construído fica; só quem morreu reseta.
	 * @return true se o Permadeath foi aplicado
	 */
	public static boolean onRespawnAfterDeath(ServerPlayer p) {
		// Lê a dificuldade salva do mundo (fonte da verdade), não só o cache estático.
		if (!Difficulty.permadeath(WorldSitesData.get(p.server.overworld()).difficulty)) {
			return false;
		}
		SorcererData d = SorcererAttachments.get(p);
		if (!d.hasFlag(StoryFlags.ORIGIN_CHOSEN)) {
			return false;
		}
		ServerLevel level = p.serverLevel();
		if (d.questAnchorSet) {
			discardMissionMobsAt(level, d.questAnchorX, d.questAnchorY, d.questAnchorZ);
		}
		if (d.boardAnchorSet) {
			discardMissionMobsAt(level, d.boardAnchorX, d.boardAnchorY, d.boardAnchorZ);
		}
		resetCharacter(d);
		p.getInventory().clearContent();
		p.displayClientMessage(Component.translatable("message.sorcerers.permadeath").withColor(0xFFFF5A5A), false);
		p.playNotifySound(SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.5f, 0.6f);
		return true;
	}

	/** Reset explícito da ficha (o attachment tem copyOnDeath): ficha nova com a dificuldade liberada. */
	public static void resetCharacter(SorcererData d) {
		d.copyPersistentFrom(new SorcererData());
		d.setFlag(StoryFlags.DIFFICULTY_REPICK, true);
		d.markSheetDirty();
		d.techDirty = true;
		d.questDirty = true;
		d.boardDirty = true;
		d.skillDirty = true;
	}

	private static void discardMissionMobsAt(ServerLevel level, int x, int y, int z) {
		AABB box = new AABB(x - 48, y - 16, z - 48, x + 49, y + 17, z + 49);
		REUSABLE_MOBS.clear();
		level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(LivingEntity.class), box,
				e -> e.isAlive() && QuestWorld.isMissionMob(e), REUSABLE_MOBS, 64);
		for (int i = 0, n = REUSABLE_MOBS.size(); i < n; i++) {
			LivingEntity m = REUSABLE_MOBS.get(i);
			com.sorcerersandcurses.quest.QuestBossBars.untrack(m);
			m.discard();
		}
		REUSABLE_MOBS.clear();
	}
}
