package com.sorcerersandcurses.player;

import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.DamageNumberPayload;
import com.sorcerersandcurses.technique.DelayedHits;
import com.sorcerersandcurses.technique.HeavyAttacks;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.InnateTechniques;
import com.sorcerersandcurses.technique.Marks;
import com.sorcerersandcurses.technique.Zones;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Enemy;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Ganchos do servidor: tick espalhado, dano, ataque corpo a corpo, login e respawn. */
public final class ServerEvents {
	/** Custo medido do módulo de energia e atributos com jogadores reais. */
	public static final PerfMonitor PERF = new PerfMonitor();
	private static final float MIN_ATTACK_STRENGTH = 0.85f;

	private ServerEvents() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ServerEvents::onServerTick);

		// Marca combate e Ímpeto; cancela só o dano que cai nos i-frames da esquiva. Evento, não polling.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			// Invocações amigas e velas (Fase 3).
			if (OriginRules.onAnyDamage(entity, source)) {
				return false;
			}
			// Sparring não-letal: protege o jogador contra morte e encerra o duelo ao zerar o parceiro.
			if (entity instanceof com.sorcerersandcurses.quest.SparringEntity spar) {
				if (!(source.getEntity() instanceof ServerPlayer attackerPlayer) || !spar.isOpponent(attackerPlayer)) {
					return false;
				}
				if (spar.getHealth() - amount <= 1.0f) {
					com.sorcerersandcurses.quest.SparringEvents.onSparringWon(attackerPlayer, spar);
					return false;
				}
			}
			if (entity instanceof ServerPlayer victim) {
				SorcererData d = SorcererAttachments.get(victim);
				long now = PlayerSorcerer.now(victim);
				if (PlayerTechniques.dodged(victim, d, source, now) || PlayerTechniques.tryParry(victim, d, source, now)
						|| com.sorcerersandcurses.technique.SkillActiveTechniques.tryFocusedCounter(victim, d, source, now)
						|| OriginRules.onPlayerHurt(victim, d, source, amount, now)) {
					return false;
				}
				if (source.getEntity() instanceof com.sorcerersandcurses.quest.SparringEntity spar
						&& victim.getHealth() - amount <= 1.0f) {
					com.sorcerersandcurses.quest.SparringEvents.onPlayerDefeated(victim, spar);
					return false;
				}
				PlayerSorcerer.onCombatHit(victim, false);
			}
			Entity attacker = source.getEntity();
			if (attacker instanceof ServerPlayer player && attacker != entity) {
				PlayerSorcerer.onCombatHit(player, true);
				// Maestria do reforço: golpes corpo a corpo reforçados em alvos hostis ou PvP.
				if (source.getDirectEntity() == player
						&& (entity instanceof Enemy || (entity instanceof net.minecraft.world.entity.player.Player op && player.canHarmPlayer(op)))) {
					SorcererData d = SorcererAttachments.get(player);
					if (d.reinforcing && !d.resolvingTechnique) {
						boolean pvp = entity instanceof ServerPlayer || entity instanceof com.sorcerersandcurses.quest.SparringEntity;
						PlayerTechniques.grantMastery(player, Techniques.REINFORCE, Techniques.xpPerHit(Techniques.REINFORCE), pvp);
						com.sorcerersandcurses.quest.QuestEvents.event(player, com.sorcerersandcurses.logic.Quests.REINFORCE_HIT,
								com.sorcerersandcurses.logic.Quests.ANY);
						com.sorcerersandcurses.quest.QuestEvents.onMentorReinforceHit(player, d);
					}
				}
			}
			return true;
		});

		// Golpe corpo a corpo, antes do dano: Impacto Ressonante e Punho Divergente.
		// Só conta golpe com a barra de ataque quase cheia (spam de clique não ressoa).
		AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
			if (!world.isClientSide() && player instanceof ServerPlayer sp && !sp.isSpectator()) {
				SorcererData d = SorcererAttachments.get(sp);
				if (d.blocking) {
					return InteractionResult.FAIL; // braços cruzados não atacam
				}
				if (sp.getAttackStrengthScale(0.5f) >= MIN_ATTACK_STRENGTH) {
					PlayerTechniques.onMeleeAttack(sp, d, target, PlayerSorcerer.now(sp));
				}
			}
			return InteractionResult.PASS;
		});

		ServerLifecycleEvents.SERVER_STARTED.register(com.sorcerersandcurses.world.WorldSites::onServerStarted);
		ServerLifecycleEvents.SERVER_STARTED.register(DifficultyRules::onServerStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DelayedHits.clear();
			HeavyAttacks.clear();
			Marks.clear();
			Zones.clear();
			Summons.clear();
			InnateTechniques.clear();
			com.sorcerersandcurses.technique.TechIndicators.clear();
			com.sorcerersandcurses.world.SiteBuildQueue.clear();
			com.sorcerersandcurses.world.CityBiomeOverlay.clear();
			com.sorcerersandcurses.quest.QuestBossBars.clear();
			com.sorcerersandcurses.technique.ActiveDomains.clear();
			com.sorcerersandcurses.quest.SparringEvents.clear();
			com.sorcerersandcurses.quest.CurtainEvents.clear(null);
		});

		// Número de dano flutuante para quem bateu, com o dano que realmente entrou.
		// Morte por um jogador: Maldição Desperta se alimenta, Invocador doma, Lâmina Única conta.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (source.getEntity() instanceof ServerPlayer player && player != entity) {
				OriginRules.onKill(player, entity);
				com.sorcerersandcurses.quest.BoardLoot.onBossKill(player, entity);
				// Fase 6B Etapa 3: pose de vitória ao derrubar um chefe (Portador de Dedo, Mahito, Hanami).
				if (entity instanceof com.sorcerersandcurses.technique.CursedSpiritEntity boss
						&& boss.variant() >= com.sorcerersandcurses.technique.CursedSpiritEntity.VARIANT_FINGER_BEARER) {
					PlayerAnims.victory(player);
				}
			}
			// Mob hostil eliminado: XP de personagem e fumaça do exorcismo.
			KillRewards.onDeath(entity, source);
			// Modificador Explosiva do Quadro de Missões, Evento de Cortina e limpeza de Boss Bar.
			com.sorcerersandcurses.quest.QuestWorld.onBoardMobDeath(entity);
			com.sorcerersandcurses.quest.CurtainEvents.onDeath(entity, source);
			com.sorcerersandcurses.quest.QuestBossBars.untrack(entity);
		});

		// Maldição domada salva com o chunk numa sessão anterior: some ao carregar.
		// Zona segura do Instituto: bloqueia hostis naturais dentro dos muros.
		// Criatura hostil nova ganha um grau (Grau 4..1) uma única vez.
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (Summons.staleOnLoad(entity)) {
				entity.discard();
				return;
			}
			if (entity instanceof com.sorcerersandcurses.quest.SparringEntity) {
				return;
			}
			if (MobGradeEvents.eligible(entity) && !com.sorcerersandcurses.quest.QuestWorld.isMissionMob(entity)
					&& com.sorcerersandcurses.world.WorldSites.isInsideInstitute(world, entity.getBlockX(), entity.getBlockZ())) {
				entity.discard();
				return;
			}
			MobGradeEvents.onLoad(entity, world);
			DifficultyRules.onEntityLoad(entity);
			if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
				com.sorcerersandcurses.quest.QuestBossBars.track(living);
			}
		});

		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseTaken, taken, blocked) -> {
			OriginRules.afterDamage(entity, source, taken);
			if (taken > 0f && source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker && attacker != entity) {
				com.sorcerersandcurses.quest.QuestWorld.onBoardMobDamage(attacker, taken);
			}
			com.sorcerersandcurses.quest.QuestBossBars.onDamage(entity);
			if (entity instanceof com.sorcerersandcurses.technique.TrainingDummyEntity dummy) {
				dummy.record(taken);
				if (taken > 0f && source.getEntity() instanceof ServerPlayer player) {
					com.sorcerersandcurses.quest.QuestEvents.onMentorDummyHit(player, SorcererAttachments.get(player));
				}
			}
			if (taken > 0f && source.getEntity() instanceof ServerPlayer player && player != entity) {
				SorcererData d = SorcererAttachments.get(player);
				byte style = d.hitStyleTick == PlayerSorcerer.now(player) ? d.hitStyle : DamageNumberPayload.NORMAL;
				ServerPlayNetworking.send(player, new DamageNumberPayload((float) entity.getX(),
						(float) (entity.getY() + entity.getBbHeight() + 0.25), (float) entity.getZ(), taken, style));
				// Fase 6B Etapa 3: VFX de impacto em camadas e recuo de quem leva golpe forte.
				boolean comboFx = d.comboFxTick == PlayerSorcerer.now(player);
				if (style == DamageNumberPayload.IMPACT) {
					Vfx.onTarget(player, entity, com.sorcerersandcurses.net.VfxPayload.KOKUSEN, -1, 1f);
				} else if (!comboFx && (style == DamageNumberPayload.HEAVY || style == DamageNumberPayload.CRIT)) {
					Vfx.onTarget(player, entity, com.sorcerersandcurses.net.VfxPayload.HEAVY_HIT, -1,
							style == DamageNumberPayload.CRIT ? 0.7f : 1f);
				}
				if ((style == DamageNumberPayload.IMPACT || style == DamageNumberPayload.HEAVY) && entity instanceof ServerPlayer victim) {
					PlayerAnims.play(victim, SorcererAttachments.get(victim),
							com.sorcerersandcurses.logic.AnimTiming.hitFrom(victim.getYRot(), player.getX() - victim.getX(),
									player.getZ() - victim.getZ()), PlayerSorcerer.now(victim));
				}
			}
		});

		// Quem passa a enxergar um jogador recebe a aura / bloqueio dele; quem vê um hostil recebe o grau dele.
		EntityTrackingEvents.START_TRACKING.register((tracked, watcher) -> {
			if (tracked instanceof ServerPlayer sp) {
				PlayerSorcerer.onStartTracking(sp, watcher);
			} else {
				MobGradeEvents.onStartTracking(tracked, watcher);
			}
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> OriginRules.onDisconnect(handler.player));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			PlayerSorcerer.onSpawn(handler.player, false);
			com.sorcerersandcurses.world.WorldSites.onPlayerJoin(handler.player);
			com.sorcerersandcurses.quest.CurtainEvents.syncTo(handler.player);
		});
		// Morte e volta do End: o novo jogador recebe o MESMO objeto da ficha já aqui. O Fabric só transfere os
		// attachments copyOnDeath num ouvinte de AFTER_RESPAWN, cuja ordem relativa ao nosso varia: sem isto, o
		// Permadeath zerava uma cópia temporária (o cliente via a ficha nova) e o Fabric devolvia a ficha antiga.
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			SorcererData old = oldPlayer.getAttached(SorcererAttachments.SORCERER_DATA);
			if (old != null) {
				newPlayer.setAttached(SorcererAttachments.SORCERER_DATA, old);
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			// O Mais Honrado: quem morreu recomeça (ficha nova, inventário limpo, volta à tela de Origem).
			boolean permadeath = !alive && DifficultyRules.onRespawnAfterDeath(newPlayer);
			PlayerSorcerer.onSpawn(newPlayer, !alive);
			if (permadeath) {
				SorcererData nd = SorcererAttachments.get(newPlayer);
				nd.markAttributesDirty();
				OriginRules.onOriginChanged(newPlayer, nd);
			}
		});
	}

	private static void onServerTick(MinecraftServer server) {
		long start = System.nanoTime();
		long now = server.getTickCount();
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		// Laço indexado: sem iterador. Cada jogador só é processado 1 tick a cada 5, deslocado pelo id.
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer player = players.get(i);
			if ((now + player.getId()) % EnergyLogic.UPDATE_INTERVAL != 0) {
				continue;
			}
			PlayerSorcerer.update(player, SorcererAttachments.get(player), now);
			// Passe extra de spawn: 1 a cada 200 ticks por jogador (múltiplo de 5, mesmo deslocamento).
			com.sorcerersandcurses.world.ExtraSpawns.tick(player, now);
		}
		DelayedHits.tick(now);
		HeavyAttacks.tick(now);
		// Fase 3: marcas a cada 5 ticks, zonas espalhadas em 10, invocações a cada 20. Vazias = um teste.
		if (now % EnergyLogic.UPDATE_INTERVAL == 0 && Marks.count() > 0) {
			Marks.tick(now);
		}
		if (Zones.count() > 0) {
			Zones.tick(now);
		}
		Summons.tick(now);
		com.sorcerersandcurses.world.SiteBuildQueue.tick(server);
		if (now % 10 == 0 && com.sorcerersandcurses.quest.QuestBossBars.hasActive()) {
			com.sorcerersandcurses.quest.QuestBossBars.tick(server);
		}
		if (now % 2 == 0 && com.sorcerersandcurses.technique.ActiveDomains.count() > 0) {
			com.sorcerersandcurses.technique.ActiveDomains.containEntities(server, now);
		}
		if (now % 10 == 0) {
			com.sorcerersandcurses.technique.ActiveDomains.tick(server, now);
		}
		if (now % 20 == 0 && com.sorcerersandcurses.quest.CurtainEvents.isActive()) {
			com.sorcerersandcurses.quest.CurtainEvents.tick(server, now);
		}
		PERF.record(System.nanoTime() - start);
		EnergyBench.tick(now);
	}
}
