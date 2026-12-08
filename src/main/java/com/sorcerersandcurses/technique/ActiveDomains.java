package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.logic.ApexLogic;
import com.sorcerersandcurses.logic.DomainLogic;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SkillTree;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.DomainPayload;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fase 6.5 (Bloco B): gerenciador no servidor de Expansões de Domínio ativas.
 * - Zero blocos modificados no mundo (visual 100% no cliente via {@link DomainPayload}).
 * - Aceita tanto {@link ServerPlayer} quanto {@link LivingEntity}/bosses ou domínios de teste.
 * - Tick leve a cada 10 ticks com lista reaproveitada; acerto garantido das 15 famílias inatas a cada 20 ticks.
 * - Choque de Domínios automático + proteção por Barreira Simples e imunidade de Corpo Restringido.
 */
public final class ActiveDomains {
	public static final int MAX_ACTIVE = 8;

	public static final class Entry {
		public ServerLevel level;
		public UUID ownerUuid; // null para domínio de teste/ambiente
		public int ownerEntityId;
		public byte innate;
		public double x, y, z;
		public float radius;
		public float refinement;
		public float damage;
		public long expiresAt;
		public long nextPulseAt;
		public boolean clashing;
		public boolean playerOwned;
		public boolean openBarrier;
		public boolean warnedEnding;
		public long lastWallFxTick;
		/** IDs das entidades dentro do domínio: ninguém que estiver lá dentro pode sair até o domínio encerrar. */
		public final IntOpenHashSet trappedIds = new IntOpenHashSet();
	}

	private static final List<Entry> DOMAINS = new ArrayList<>(MAX_ACTIVE);
	private static final List<LivingEntity> SCRATCH = new ArrayList<>();
	private static final EntityTypeTest<Entity, LivingEntity> LIVING_TEST = EntityTypeTest.forClass(LivingEntity.class);
	private static boolean dirty;

	private ActiveDomains() {}

	public static int count() {
		return DOMAINS.size();
	}

	public static void clear() {
		DOMAINS.clear();
		dirty = true;
	}

	/** Expande o Domínio de um jogador (tecla B). Validado no servidor. */
	public static boolean expandPlayer(ServerPlayer player, SorcererData d, long now) {
		if (!SkillTree.hasDomainExpansion(d)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.domain_locked"), true);
			return false;
		}
		if (!Origins.hasInnate(d.innate)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.vow_need_innate"), true);
			return false;
		}
		if (d.overloaded(now)) {
			player.displayClientMessage(Component.translatable("message.sorcerers.overloaded"), true);
			return false;
		}
		if (!DomainLogic.canExpand(d, now)) {
			return false;
		}
		if (hasOwnedBy(player.getUUID())) {
			return false;
		}
		int cost = DomainLogic.cost(d);
		if (d.energy < cost) {
			player.displayClientMessage(Component.translatable("message.sorcerers.no_energy",
					Component.translatable("technique.sorcerers.domain_expansion")), true);
			return false;
		}
		if (!EnergyLogic.trySpend(d, cost, now)) {
			return false;
		}
		int dur = DomainLogic.durationTicks(d);
		float radius = DomainLogic.radius(d);
		float ref = DomainLogic.refinement(d);
		float dmg = DomainLogic.sureHitDamage(d);

		Entry e = new Entry();
		e.level = player.serverLevel();
		e.ownerUuid = player.getUUID();
		e.ownerEntityId = player.getId();
		e.innate = d.innate;
		e.x = player.getX();
		e.y = player.getY();
		e.z = player.getZ();
		e.radius = radius;
		e.refinement = ref;
		e.damage = dmg;
		e.expiresAt = now + dur;
		e.nextPulseAt = now + 20;
		e.playerOwned = true;
		e.openBarrier = com.sorcerersandcurses.logic.BindingVows.disablesDomainContainment(d);

		d.domainUntil = e.expiresAt;
		d.cooldownUntil[Techniques.DOMAIN_EXPANSION] = now + DomainLogic.cooldownTicks(d);
		d.techDirty = true;

		if (registerAndResolveClashes(e, now)) {
			PlayerTechniques.fx(e.level, FxPayload.DOMAIN_OPEN, e.x, e.y + 1.0, e.z);
			e.level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.55f, 1.35f);
			broadcastDomainMessage(e.level, e.x, e.z, radius + 16,
					Component.translatable("message.sorcerers.domain_expanded",
							player.getDisplayName(), domainName(e.innate)));
			PlayerTechniques.grantMastery(player, Techniques.DOMAIN_EXPANSION, 10);
			return true;
		}
		// Se foi esmagado imediatamente num choque perdido, ainda pagou custo/recarga.
		return true;
	}

	/**
	 * Cria um Domínio de chefe/entidade (ou domínio rival de teste via `/sc domain test`) sem precisar de SorcererData.
	 */
	public static Entry expandEntityOrTest(ServerLevel level, LivingEntity owner, byte innate,
			double x, double y, double z, float radius, int durationTicks, float refinement, float damage, long now) {
		Entry e = new Entry();
		e.level = level;
		e.ownerUuid = owner != null ? owner.getUUID() : null;
		e.ownerEntityId = owner != null ? owner.getId() : -1;
		e.innate = (innate == DomainLogic.BOSS_DOMAIN_MAHITO || Origins.hasInnate(innate)) ? innate : Origins.DISASTER_FLAMES;
		e.x = x;
		e.y = y;
		e.z = z;
		e.radius = radius;
		e.refinement = refinement;
		e.damage = damage;
		e.expiresAt = now + durationTicks;
		e.nextPulseAt = now + 20;
		e.playerOwned = false;
		if (registerAndResolveClashes(e, now)) {
			PlayerTechniques.fx(level, FxPayload.DOMAIN_OPEN, x, y + 1.0, z);
			return e;
		}
		return null;
	}

	private static boolean hasOwnedBy(UUID uuid) {
		for (int i = 0, n = DOMAINS.size(); i < n; i++) {
			if (uuid.equals(DOMAINS.get(i).ownerUuid)) {
				return true;
			}
		}
		return false;
	}

	/** Registra o domínio e resolve Choque contra quaisquer domínios sobrepostos na mesma dimensão. */
	/** Concede uma conquista ao dono jogador do domínio, se houver. */
	private static void grantOwner(Entry e, net.minecraft.resources.ResourceLocation id) {
		if (e.ownerUuid == null || e.level == null) {
			return;
		}
		ServerPlayer owner = e.level.getServer().getPlayerList().getPlayer(e.ownerUuid);
		if (owner != null) {
			com.sorcerersandcurses.player.SorcererAdvancements.grant(owner, id);
		}
	}

	private static boolean registerAndResolveClashes(Entry added, long now) {
		if (DOMAINS.size() >= MAX_ACTIVE) {
			DOMAINS.remove(0);
		}
		for (int i = DOMAINS.size() - 1; i >= 0; i--) {
			Entry other = DOMAINS.get(i);
			if (other.level != added.level) {
				continue;
			}
			double dx = other.x - added.x;
			double dz = other.z - added.z;
			double sumR = other.radius + added.radius;
			if (dx * dx + dz * dz > sumR * sumR) {
				continue;
			}
			int res = DomainLogic.resolveClash(added.refinement, other.refinement);
			if (res == DomainLogic.CLASH_WIN) {
				grantOwner(added, com.sorcerersandcurses.player.SorcererAdvancements.DOMAIN_CLASH_WIN);
				shatter(other, now);
				DOMAINS.remove(i);
				broadcastDomainMessage(added.level, added.x, added.z, added.radius + 16,
						Component.translatable("message.sorcerers.domain_clash_win"));
			} else if (res == DomainLogic.CLASH_LOSE) {
				grantOwner(other, com.sorcerersandcurses.player.SorcererAdvancements.DOMAIN_CLASH_WIN);
				shatter(added, now);
				broadcastDomainMessage(added.level, added.x, added.z, added.radius + 16,
						Component.translatable("message.sorcerers.domain_clash_lose"));
				dirty = true;
				return false;
			} else {
				added.clashing = true;
				other.clashing = true;
				PlayerTechniques.fx(added.level, FxPayload.DOMAIN_CLASH,
						(added.x + other.x) * 0.5, (added.y + other.y) * 0.5 + 1.0, (added.z + other.z) * 0.5);
				broadcastDomainMessage(added.level, added.x, added.z, added.radius + 16,
						Component.translatable("message.sorcerers.domain_clash_tie"));
			}
		}
		DOMAINS.add(added);
		captureTrapped(added);
		dirty = true;
		return true;
	}

	/** Registra todas as entidades vivas já presentes no interior da esfera no momento da abertura. */
	private static void captureTrapped(Entry e) {
		double r = e.radius;
		double rSq = r * r;
		AABB box = new AABB(e.x - r, e.y - r, e.z - r, e.x + r, e.y + r, e.z + r);
		SCRATCH.clear();
		e.level.getEntities(LIVING_TEST, box, LivingEntity::isAlive, SCRATCH);
		for (int i = 0, n = SCRATCH.size(); i < n; i++) {
			LivingEntity ent = SCRATCH.get(i);
			double dx = ent.getX() - e.x;
			double dy = ent.getY() - e.y;
			double dz = ent.getZ() - e.z;
			if (dx * dx + dy * dy + dz * dz <= rSq && !(ent instanceof com.sorcerersandcurses.quest.QuestNpcEntity)) {
				e.trappedIds.add(ent.getId());
			}
		}
		SCRATCH.clear();
	}

	/**
	 * Barreira de contenção (a cada 2 ticks enquanto houver domínio ativo): impede que qualquer entidade
	 * que esteja dentro do domínio saia pela borda (mesmo usando dash, teleporte ou pulo).
	 */
	public static void containEntities(MinecraftServer server, long now) {
		if (DOMAINS.isEmpty()) {
			return;
		}
		for (int d = 0, dn = DOMAINS.size(); d < dn; d++) {
			Entry e = DOMAINS.get(d);
			if (now >= e.expiresAt || e.openBarrier) {
				continue;
			}
			// Também prende quem caminhar voluntariamente para dentro do domínio.
			captureTrapped(e);
			double limit = Math.max(1.5, e.radius - 0.85);
			double limitSq = limit * limit;
			double clampR = Math.max(1.0, e.radius - 1.15);
			IntIterator it = e.trappedIds.iterator();
			while (it.hasNext()) {
				int id = it.nextInt();
				Entity raw = e.level.getEntity(id);
				if (!(raw instanceof LivingEntity ent) || !ent.isAlive() || ent.isSpectator()
						|| raw instanceof com.sorcerersandcurses.quest.QuestNpcEntity) {
					it.remove();
					continue;
				}
				double dx = ent.getX() - e.x;
				double dy = ent.getY() - e.y;
				double dz = ent.getZ() - e.z;
				double distSq = dx * dx + dy * dy + dz * dz;
				if (distSq <= limitSq) {
					continue;
				}
				double dist = Math.sqrt(distSq);
				double nx = dx / dist;
				double ny = dy / dist;
				double nz = dz / dist;
				double tx = e.x + nx * clampR;
				double ty = Math.max(e.y - 1.0, e.y + ny * clampR);
				double tz = e.z + nz * clampR;
				Vec3 vel = ent.getDeltaMovement();
				double outward = vel.x * nx + vel.y * ny + vel.z * nz;
				if (outward > 0.0) {
					ent.setDeltaMovement(vel.x - nx * outward * 1.2, Math.min(vel.y, 0.05), vel.z - nz * outward * 1.2);
				}
				ent.hurtMarked = true;
				if (ent instanceof ServerPlayer sp && sp.connection != null) {
					sp.connection.teleport(tx, ty, tz, sp.getYRot(), sp.getXRot());
				} else {
					ent.setPos(tx, ty, tz);
				}
				if (now - e.lastWallFxTick >= 8) {
					e.lastWallFxTick = now;
					PlayerTechniques.fx(e.level, FxPayload.DOMAIN_WALL, tx, ty + 1.0, tz);
				}
			}
		}
	}

	private static void shatter(Entry e, long now) {
		PlayerTechniques.fx(e.level, FxPayload.DOMAIN_SHATTER, e.x, e.y + 1.0, e.z);
		if (e.playerOwned && e.ownerUuid != null) {
			ServerPlayer sp = e.level.getServer().getPlayerList().getPlayer(e.ownerUuid);
			if (sp != null) {
				SorcererData d = SorcererAttachments.get(sp);
				d.domainUntil = 0;
				d.domainBurnout = true;
				EnergyLogic.triggerOverload(d, now, DomainLogic.postOverloadCut(d));
			}
		}
	}

	/** Tick chamado a cada 10 ticks no servidor (ServerEvents). */
	public static void tick(MinecraftServer server, long now) {
		if (!DOMAINS.isEmpty()) {
			for (int i = DOMAINS.size() - 1; i >= 0; i--) {
				Entry e = DOMAINS.get(i);
				ServerPlayer ownerPlayer = e.playerOwned && e.ownerUuid != null
						? server.getPlayerList().getPlayer(e.ownerUuid) : null;
				boolean ownerGone = e.playerOwned && (ownerPlayer == null || !ownerPlayer.isAlive() || ownerPlayer.serverLevel() != e.level);
				if (now >= e.expiresAt || ownerGone) {
					DOMAINS.remove(i);
					dirty = true;
					if (ownerPlayer != null) {
						SorcererData d = SorcererAttachments.get(ownerPlayer);
						d.domainUntil = 0;
						d.domainBurnout = true;
						// Sobrecarga pós-domínio (cortada por Mente Inabalável e Restauração Plena).
						EnergyLogic.triggerOverload(d, now, DomainLogic.postOverloadCut(d));
						ownerPlayer.displayClientMessage(Component.translatable("message.sorcerers.domain_ended"), true);
					}
					recomputeClashes();
					continue;
				}
				if (!e.warnedEnding && ownerPlayer != null && e.expiresAt - now <= 60 && e.expiresAt > now) {
					e.warnedEnding = true;
					ownerPlayer.playNotifySound(SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.55f, 0.65f);
					ownerPlayer.displayClientMessage(Component.translatable("message.sorcerers.domain_ending_soon"), true);
				}
				if (!e.clashing && now >= e.nextPulseAt) {
					e.nextPulseAt = now + 20;
					applySureHitPulse(e, ownerPlayer, now);
				}
			}
		}
		if (dirty || now % 20 == 0) {
			dirty = false;
			syncAllPlayers(server, now);
		}
	}

	private static void recomputeClashes() {
		for (int i = 0, n = DOMAINS.size(); i < n; i++) {
			DOMAINS.get(i).clashing = false;
		}
		for (int i = 0, n = DOMAINS.size(); i < n; i++) {
			Entry a = DOMAINS.get(i);
			for (int j = i + 1; j < n; j++) {
				Entry b = DOMAINS.get(j);
				if (a.level != b.level) continue;
				double dx = a.x - b.x, dz = a.z - b.z;
				double sumR = a.radius + b.radius;
				if (dx * dx + dz * dz <= sumR * sumR) {
					a.clashing = true;
					b.clashing = true;
				}
			}
		}
	}

	/** Aplica o acerto garantido temático da família inata nos alvos vulneráveis dentro da esfera. */
	public static void applySureHitPulse(Entry e, ServerPlayer ownerPlayer, long now) {
		double r = e.radius;
		double rSq = r * r;
		AABB box = new AABB(e.x - r, e.y - r, e.z - r, e.x + r, e.y + r, e.z + r);
		SCRATCH.clear();
		e.level.getEntities(LIVING_TEST, box, ent -> ent.isAlive() && ent.getId() != e.ownerEntityId, SCRATCH);

		SorcererData ownerData = ownerPlayer != null ? SorcererAttachments.get(ownerPlayer) : null;
		boolean hitAnyHostile = false;
		for (int i = 0, n = SCRATCH.size(); i < n; i++) {
			LivingEntity target = SCRATCH.get(i);
			if (target instanceof com.sorcerersandcurses.quest.QuestNpcEntity) {
				continue; // NPCs fixos (Escola/posto da Cidade) não são afetados nem empurrados por Domínios.
			}
			double dx = target.getX() - e.x;
			double dy = target.getY() - e.y;
			double dz = target.getZ() - e.z;
			if (dx * dx + dy * dy + dz * dz > rSq) {
				continue;
			}
			// Filtra aliados do dono; se for domínio de teste/boss, atinge jogadores e inimigos.
			if (ownerPlayer != null) {
				if (target == ownerPlayer || target.isAlliedTo(ownerPlayer) || !InnateTechniques.hostile(ownerPlayer, target)) {
					continue;
				}
			}
			// Proteção de jogador: Corpo Restringido (imunidade natural) ou Barreira Simples ativa!
			if (target instanceof ServerPlayer victim) {
				SorcererData vd = SorcererAttachments.get(victim);
				if (DomainLogic.isImmuneToSureHit(vd, victim.getX(), victim.getZ(), now)) {
					if (ApexLogic.isInsideSimpleDomain(vd, victim.getX(), victim.getZ(), now)) {
						PlayerTechniques.grantMastery(victim, Techniques.SIMPLE_DOMAIN, 3);
					}
					continue;
				}
			}
			applyFamilySureHit(e, ownerPlayer, ownerData, target, now);
			if (target instanceof Enemy) {
				hitAnyHostile = true;
			}
		}
		SCRATCH.clear();
		if (hitAnyHostile && ownerPlayer != null) {
			PlayerTechniques.grantMastery(ownerPlayer, Techniques.DOMAIN_EXPANSION, 4);
		}
	}

	private static Component domainName(byte innate) {
		if (innate == DomainLogic.BOSS_DOMAIN_MAHITO) {
			return Component.translatable("domain.sorcerers.mahito_boss");
		}
		return Component.translatable("domain.sorcerers." + Origins.INNATE_KEYS[Math.max(0, Math.min(Origins.INNATE_COUNT - 1, innate))]);
	}

	/** Os 11 acertos garantidos das famílias canônicas + chefe Mahito. */
	private static void applyFamilySureHit(Entry e, ServerPlayer owner, SorcererData ownerData, LivingEntity target, long now) {
		float dmg = e.damage;
		switch (e.innate) {
			case Origins.CURSED_SPEECH -> {
				// Fala Amaldiçoada: silêncio + pulso sônico garantido
				InnateTechniques.silence(target, 30, now);
				dealSureHit(e, owner, ownerData, target, dmg * 0.95f);
			}
			case Origins.PROJECTION -> {
				// Câmara dos 24 Quadros: congelamento em quadro + golpes velozes
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 4, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 1.08f);
			}
			case Origins.LIMITLESS -> {
				// Vazio Ilimitado: sobrecarga sensorial severa + dano garantido
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 4, false, true));
				target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 35, 0, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 1.05f);
			}
			case Origins.BLOOD_MANIPULATION -> {
				// Santuário Carmesim: sangramento contínuo + perfuração
				target.addEffect(new MobEffectInstance(MobEffects.WITHER, 35, 1, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 1.05f);
			}
			case Origins.STRAW_DOLL -> {
				// Palco da Ressonância: crava e ressoa dano espiritual
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 1.10f);
			}
			case Origins.SHRINE -> {
				// Santuário Malevolente: chuva implacável de Desmantelar e Clivar
				dealSureHit(e, owner, ownerData, target, dmg * 1.25f);
				PlayerTechniques.fx(e.level, FxPayload.IMPACT, target.getX(), target.getY(0.6), target.getZ());
			}
			case Origins.RATIO -> {
				// Corte da Proporção: acertos críticos nos pontos 7:3 + quebra de guarda
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 2, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 1.15f);
			}
			case Origins.CONSTRUCTION -> {
				// Forja da Matéria: saraivada perfurante de metal construído
				dealSureHit(e, owner, ownerData, target, dmg * 1.08f);
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, true));
			}
			case Origins.BOOGIE_WOOGIE -> {
				// Palco da Troca: desorientação de giro + golpe inevitável
				target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
				target.setYRot(target.getYRot() + 120f);
				dealSureHit(e, owner, ownerData, target, dmg * 1.05f);
			}
			case Origins.DISASTER_FLAMES -> {
				// Monte do Caixão de Ferro: combustão contínua + calor vulcânico alto
				target.igniteForSeconds(3f);
				dealSureHit(e, owner, ownerData, target, dmg * 1.18f);
			}
			case Origins.DISASTER_PLANTS -> {
				// Jardim Brilhante: raízes + fraqueza + drenagem vital
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4, false, true));
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 0.95f);
				if (owner != null && owner.isAlive()) {
					owner.heal(1.5f);
				}
			}
			case DomainLogic.BOSS_DOMAIN_MAHITO -> {
				// Auto-Encarnação da Perfeição (Mahito): dano espiritual + Wither I e fraqueza
				target.addEffect(new MobEffectInstance(MobEffects.WITHER, 35, com.sorcerersandcurses.logic.EnemyStats.MAHITO_DOMAIN_WITHER_AMP, false, true));
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 2, false, true));
				dealSureHit(e, owner, ownerData, target, dmg * 1.15f);
			}
			default -> dealSureHit(e, owner, ownerData, target, dmg);
		}
	}

	private static void dealSureHit(Entry e, ServerPlayer owner, SorcererData ownerData, LivingEntity target, float dmg) {
		if (owner != null && ownerData != null) {
			InnateTechniques.hurt(owner, ownerData, target, dmg, true);
		} else {
			target.invulnerableTime = 0;
			target.hurt(e.level.damageSources().magic(), dmg);
		}
	}

	private static void broadcastDomainMessage(ServerLevel level, double cx, double cz, double range, Component msg) {
		double rSq = range * range;
		List<ServerPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer sp = players.get(i);
			double dx = sp.getX() - cx;
			double dz = sp.getZ() - cz;
			if (dx * dx + dz * dz <= rSq) {
				sp.displayClientMessage(msg, true);
			}
		}
	}

	/** Sincroniza snapshot leve dos domínios + anel 3D da Barreira Simples para cada jogador. */
	public static void syncPlayer(ServerPlayer sp, long now) {
		SorcererData d = SorcererAttachments.get(sp);
		ServerLevel level = sp.serverLevel();
		int count = 0;
		for (int i = 0, n = DOMAINS.size(); i < n && count < DomainPayload.MAX_SYNCED; i++) {
			Entry e = DOMAINS.get(i);
			if (e.level == level && sp.distanceToSqr(e.x, e.y, e.z) <= 96.0 * 96.0) {
				count++;
			}
		}
		int[] ownerIds = new int[count];
		byte[] innates = new byte[count];
		float[] xs = new float[count];
		float[] ys = new float[count];
		float[] zs = new float[count];
		float[] rs = new float[count];
		int[] lefts = new int[count];
		byte[] clashes = new byte[count];
		int k = 0;
		for (int i = 0, n = DOMAINS.size(); i < n && k < count; i++) {
			Entry e = DOMAINS.get(i);
			if (e.level != level || sp.distanceToSqr(e.x, e.y, e.z) > 96.0 * 96.0) {
				continue;
			}
			ownerIds[k] = e.ownerEntityId;
			innates[k] = e.innate;
			xs[k] = (float) e.x;
			ys[k] = (float) e.y;
			zs[k] = (float) e.z;
			rs[k] = e.radius;
			lefts[k] = (int) Math.max(0L, e.expiresAt - now);
			clashes[k] = (byte) (e.clashing ? 1 : 0);
			k++;
		}
		boolean simpleOn = now < d.simpleDomainUntil;
		float sdx = simpleOn ? (float) d.simpleDomainX : 0f;
		float sdy = simpleOn ? (float) sp.getY() : 0f;
		float sdz = simpleOn ? (float) d.simpleDomainZ : 0f;
		float sdr = simpleOn ? (float) ApexLogic.simpleDomainRadius(d) : 0f;
		ServerPlayNetworking.send(sp, new DomainPayload(count, ownerIds, innates, xs, ys, zs, rs, lefts, clashes,
				simpleOn, sdx, sdy, sdz, sdr));
	}

	private static void syncAllPlayers(MinecraftServer server, long now) {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (int i = 0, n = players.size(); i < n; i++) {
			syncPlayer(players.get(i), now);
		}
	}
}
