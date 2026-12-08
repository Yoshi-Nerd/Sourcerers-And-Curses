package com.sorcerersandcurses.world;

import com.sorcerersandcurses.logic.CityLayout;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.quest.QuestNpcEntity;
import com.sorcerersandcurses.quest.QuestWorld;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.phys.AABB;

/**
 * Orquestrador dos locais fixos da Fase 4.5 (Instituto dos Feiticeiros e Bioma da Cidade):
 * localização em planície, spawn inicial, NPCs fixos sem duplicação, geração em lotes da Cidade
 * e teleportes de comando (/sc tp institute | city).
 */
public final class WorldSites {
	public static final String INSTITUTE_NPC_TAG = "sorcerers_institute_npc";
	/** Raio (blocos) da busca de NPCs fixos já existentes ao redor do ponto fixo (reaproveita e remove duplicatas). */
	private static final double FIXED_NPC_SEARCH = 12.0;
	/**
	 * Folga em volta do ponto fixo para decidir se as entidades "dele" já carregaram. O NPC fixo não anda
	 * (velocidade 0, não empurrável, recolocado no ponto), então basta o chunk do ponto: conferir a caixa
	 * inteira de 12 blocos adiava a recriação sempre que um chunk vizinho ainda não tinha entidades
	 * (causa do GameTest intermitente instituteFixedNpcsDoNotDuplicate).
	 */
	private static final double FIXED_NPC_ANCHOR = 2.0;
	/** Teste: simula entidades do chunk ainda não carregadas (GameTest). */
	static boolean simulateEntitiesUnloaded;

	/** Gancho de teste: finge que as entidades dos chunks ainda não carregaram. */
	public static void setSimulateEntitiesUnloaded(boolean value) {
		simulateEntitiesUnloaded = value;
	}
	/** Verdadeiro depois que os NPCs da Escola/Cidade foram conferidos com as entidades carregadas nesta sessão. */
	/** NPCs ainda não conferidos nesta sessão (bit = papel na Escola / índice em CITY_NPC_ROLES na Cidade). */
	private static int instituteNpcsPending = allInstituteMask();
	private static int cityNpcsPending = allCityMask();
	private static final double CITY_TRIGGER_SQ = (double) SiteLayout.CITY_TRIGGER_RADIUS * SiteLayout.CITY_TRIGGER_RADIUS;

	private WorldSites() {}

	/** Auto-construção no boot só roda em Overworlds normais (protege runGametest em mundo plano). */
	public static boolean isAutoBuildEnabled(ServerLevel overworld) {
		return !overworld.isFlat() && !overworld.isDebug()
				&& overworld.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator;
	}

	public static Holder<Biome> cityBiome(ServerLevel overworld) {
		return overworld.registryAccess().registryOrThrow(Registries.BIOME)
				.getHolder(SorcererBiomes.CURSED_CITY).orElse(null);
	}

	public static void onServerStarted(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		if (!isAutoBuildEnabled(overworld)) {
			CityBiomeOverlay.clear();
			return;
		}
		instituteNpcsPending = allInstituteMask();
		cityNpcsPending = allCityMask();
		CityEncounterEvents.reset();
		WorldSitesData data = WorldSitesData.get(overworld);
		ensureLocated(overworld, data, false);
		CityBiomeOverlay.set(data.cityX, data.cityZ, cityBiome(overworld));
		markOldCityForRebuild(data);

		if (!data.instituteBuilt) {
			buildInstituteNow(overworld, data);
		} else {
			ensureInstituteNpc(overworld, Quests.NPC_MENTOR);
			ensureInstituteNpc(overworld, Quests.NPC_PRINCIPAL);
		}
	}

	private static void ensureLocated(ServerLevel overworld, WorldSitesData data, boolean flatFallback) {
		boolean dirty = false;
		if (!data.instituteLocated) {
			BlockPos pos;
			if (!flatFallback && isAutoBuildEnabled(overworld)) {
				pos = SiteLocator.locateInstitute(overworld);
			} else {
				int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
				pos = new BlockPos(0, Math.max(overworld.getMinBuildHeight() + 4, y), 0);
			}
			data.instituteX = pos.getX();
			data.instituteY = pos.getY();
			data.instituteZ = pos.getZ();
			data.instituteLocated = true;
			dirty = true;
		}
		if (!data.cityLocated) {
			BlockPos pos;
			if (!flatFallback && isAutoBuildEnabled(overworld)) {
				pos = SiteLocator.locateCity(overworld, data.instituteX, data.instituteZ);
			} else {
				int cx = data.instituteX + 420;
				int cz = data.instituteZ;
				int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
				pos = new BlockPos(cx, Math.max(overworld.getMinBuildHeight() + 4, y), cz);
			}
			data.cityX = pos.getX();
			data.cityY = pos.getY();
			data.cityZ = pos.getZ();
			data.cityLocated = true;
			dirty = true;
		}
		if (dirty) {
			data.setDirty();
		}
	}

	/**
	 * Save antigo com a Cidade 104×104: marca para reconstrução (a obra limpa a área até CLEAR_HEIGHT e
	 * reconstrói em lotes de 1 chunk/tick quando alguém se aproxima). Os NPCs do posto são movidos pelo UUID.
	 */
	public static boolean markOldCityForRebuild(WorldSitesData data) {
		if (data.cityBuilt && data.cityLayoutVersion < CityLayout.LAYOUT_VERSION) {
			data.cityBuilt = false;
			data.setDirty();
			return true;
		}
		return false;
	}

	/** Fim da obra da Cidade: coloca/reaproveita o posto e marca se precisa conferir de novo ao entrar. */
	public static void onCityBuilt(ServerLevel overworld) {
		cityNpcsPending = ensureCityNpcs(overworld, allCityMask());
	}

	static int allInstituteMask() {
		int m = (1 << Quests.INSTITUTE_NPCS) - 1;
		for (int role : Quests.KYOTO_NPCS) {
			m |= 1 << role;
		}
		return m;
	}

	static int allCityMask() {
		return (1 << SiteLayout.CITY_NPC_ROLES.length) - 1;
	}

	/** Comando `/sc rebuild city`: reconstrói a Cidade inteira na mesma posição, 1 chunk por tick. */
	public static void rebuildCity(ServerLevel overworld) {
		WorldSitesData data = WorldSitesData.get(overworld);
		ensureLocated(overworld, data, true);
		CityBiomeOverlay.set(data.cityX, data.cityZ, cityBiome(overworld));
		SiteBuildQueue.clear();
		data.cityBuilt = false;
		data.setDirty();
		cityNpcsPending = allCityMask();
		SiteBuildQueue.enqueueCity(overworld, data);
	}

	public static void buildInstituteNow(ServerLevel overworld, WorldSitesData data) {
		ensureLocated(overworld, data, true);
		InstituteBuilder.buildAll(overworld, data.instituteX, data.instituteY, data.instituteZ);
		BlockPos spawn = new BlockPos(
				data.instituteX + SiteLayout.spawnOffsetX(),
				data.instituteY + SiteLayout.spawnOffsetY(),
				data.instituteZ + SiteLayout.spawnOffsetZ());
		overworld.setDefaultSpawnPos(spawn, SiteLayout.spawnYaw());
		data.instituteBuilt = true;
		data.instituteLayoutVersion = SiteLayout.INSTITUTE_LAYOUT_VERSION;
		data.setDirty();
		ensureAllInstituteNpcs(overworld);
	}

	/** Em saves antigos da Escola (planta < 2), constrói apenas a expansão da Pista de Corrida a Leste. */
	public static boolean upgradeInstituteTrackIfNeeded(ServerLevel overworld, WorldSitesData data) {
		if (!data.instituteBuilt || data.instituteLayoutVersion >= SiteLayout.INSTITUTE_LAYOUT_VERSION) {
			return false;
		}
		InstituteBuilder.buildAthleticTrack(overworld, data.instituteX, data.instituteY, data.instituteZ);
		data.instituteLayoutVersion = SiteLayout.INSTITUTE_LAYOUT_VERSION;
		data.setDirty();
		instituteNpcsPending = allInstituteMask();
		return true;
	}

	/** Reconstrói a Escola Jujutsu nas coordenadas atuais (atualiza jardins/prédios em mundos antigos sem duplicar NPCs/Boneco). */
	public static void rebuildInstitute(ServerLevel overworld) {
		WorldSitesData data = WorldSitesData.get(overworld);
		ensureLocated(overworld, data, true);
		double dx = data.instituteX - 15.5;
		double dy = data.instituteY + 1.0;
		double dz = data.instituteZ + 14.5;
		AABB dummyBox = new AABB(dx - 4, dy - 3, dz - 4, dx + 4, dy + 4, dz + 4);
		List<com.sorcerersandcurses.technique.TrainingDummyEntity> dummies = overworld.getEntitiesOfClass(
				com.sorcerersandcurses.technique.TrainingDummyEntity.class, dummyBox);
		for (int i = 0, n = dummies.size(); i < n; i++) {
			dummies.get(i).discard();
		}
		buildInstituteNow(overworld, data);
	}

	/** Garante os NPCs da Escola; devolve verdadeiro se todos foram conferidos (nenhum adiado por chunk sem entidades). */
	public static boolean ensureAllInstituteNpcs(ServerLevel overworld) {
		return ensureInstituteNpcs(overworld, allInstituteMask()) == 0;
	}

	/** Confere só os papéis marcados em {@code pending}; devolve os que continuam pendentes. */
	static int ensureInstituteNpcs(ServerLevel overworld, int pending) {
		for (int role = 0; role < Quests.NPC_KEYS.length; role++) {
			if (!Quests.isInstituteNpc(role)) {
				continue;
			}
			int bit = 1 << role;
			if ((pending & bit) != 0 && ensureInstituteNpc(overworld, role) != null) {
				pending &= ~bit;
			}
		}
		return pending;
	}

	/** No 1º login de um jogador novo, posiciona-o no pátio do Instituto (protege saves antigos). */
	public static void onPlayerJoin(ServerPlayer player) {
		ServerLevel overworld = player.server.overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		if (data.instituteBuilt) {
			upgradeInstituteTrackIfNeeded(overworld, data);
			ensureAllInstituteNpcs(overworld);
		}
		SorcererData d = SorcererAttachments.get(player);
		if (d.hasFlag(StoryFlags.INITIAL_SPAWN_DONE)) {
			return;
		}
		if (data.instituteBuilt && !d.hasFlag(StoryFlags.ORIGIN_CHOSEN)
				&& d.level <= 1 && d.xp == 0 && !d.hasFlag(StoryFlags.CE_UNLOCKED)) {
			player.teleportTo(overworld,
					data.instituteX + SiteLayout.spawnOffsetX() + 0.5,
					data.instituteY + SiteLayout.spawnOffsetY(),
					data.instituteZ + SiteLayout.spawnOffsetZ() + 0.5,
					SiteLayout.spawnYaw(), 0f);
		}
		d.setFlag(StoryFlags.INITIAL_SPAWN_DONE, true);
	}

	/** Verdadeiro se (x, z) está dentro da zona segura do Instituto construído no Overworld. */
	public static boolean isInsideInstitute(ServerLevel level, int x, int z) {
		ServerLevel overworld = level.getServer().overworld();
		if (level != overworld) {
			return false;
		}
		WorldSitesData data = WorldSitesData.get(overworld);
		return data.instituteBuilt && SiteLayout.insideInstitute(x, z, data.instituteX, data.instituteZ);
	}

	/** Chamado a cada 20 ticks no passo do jogador: dispara construção da Cidade e aviso de entrada de região. */
	public static void checkCityProximity(ServerPlayer player) {
		ServerLevel overworld = player.server.overworld();
		if (player.serverLevel() != overworld) {
			return;
		}
		WorldSitesData data = WorldSitesData.get(overworld);
		if (data.cityLocated && !data.cityBuilt && !SiteBuildQueue.isRunning()) {
			double dx = player.getX() - data.cityX;
			double dz = player.getZ() - data.cityZ;
			if (dx * dx + dz * dz <= CITY_TRIGGER_SQ) {
				SiteBuildQueue.enqueueCity(overworld, data);
			}
		}

		// Aviso estilo RPG ao entrar no Instituto ou na Metrópole Amaldiçoada.
		SorcererData d = SorcererAttachments.get(player);
		byte region = 0;
		int instMargin = d.lastRegion == 1 ? SiteLayout.INSTITUTE_EXIT_MARGIN : 0;
		if (data.instituteBuilt && SiteLayout.insideInstitute(player.getBlockX(), player.getBlockZ(),
				data.instituteX, data.instituteZ, instMargin)) {
			region = 1;
			// Confere os NPCs fixos uma vez por sessão, só depois que as entidades dos chunks carregaram.
			// Só os NPCs ainda pendentes (chunk sem entidades) são conferidos de novo.
			if (instituteNpcsPending != 0) {
				instituteNpcsPending = ensureInstituteNpcs(overworld, instituteNpcsPending);
			}
		} else if (data.cityBuilt && SiteLayout.insideCity(player.getBlockX(), player.getBlockZ(), data.cityX, data.cityZ)) {
			if (cityNpcsPending != 0) {
				cityNpcsPending = ensureCityNpcs(overworld, cityNpcsPending);
			}
			// Cenários fixos (Escola Abandonada, arena do Metrô): teste de AABB sem alocação.
			CityEncounterEvents.check(player, data.cityX, data.cityY, data.cityZ);
		}
		if (region != 1 && overworld.getBiome(player.blockPosition()).is(SorcererBiomes.CURSED_CITY)) {
			region = 2;
			com.sorcerersandcurses.quest.CurtainEvents.tryAmbientTrigger(player);
		}
		if (region != d.lastRegion) {
			d.lastRegion = region;
			if (region != 0) {
				announceRegion(player, d, region, PlayerSorcerer.now(player));
			}
		}
	}

	/** Recarga do título grande de região, por região (ticks do servidor). */
	public static final int REGION_TITLE_COOLDOWN = 600;

	/**
	 * Aviso de entrada de região: título só fora de combate e com a recarga da região vencida; em combate só a
	 * linha da barra de ação. A conquista da Cidade é concedida sempre.
	 */
	public static void announceRegion(ServerPlayer player, SorcererData d, int region, long now) {
		if (region == 2) {
			com.sorcerersandcurses.player.SorcererAdvancements.grant(player, com.sorcerersandcurses.player.SorcererAdvancements.CURSED_CITY);
		}
		if (d.inCombat(now)) {
			player.displayClientMessage(Component.translatable(region == 1 ? "region.sorcerers.institute.rest"
					: "region.sorcerers.cursed_city").withColor(region == 1 ? 0xFF7BD88F : 0xFF7AD7F0), true);
			return;
		}
		if (now - d.regionTitleAt[region] < REGION_TITLE_COOLDOWN) {
			return;
		}
		d.regionTitleAt[region] = now;
		if (region == 1) {
			sendRegionTitle(player, "region.sorcerers.institute", "region.sorcerers.institute.sub", 0xFFFFC85A);
			player.displayClientMessage(Component.translatable("region.sorcerers.institute.rest").withColor(0xFF7BD88F), true);
		} else {
			sendRegionTitle(player, "region.sorcerers.cursed_city", "region.sorcerers.cursed_city.sub", 0xFF7AD7F0);
		}
	}

	private static void sendRegionTitle(ServerPlayer player, String titleKey, String subKey, int color) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 45, 15));
		player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(titleKey).withColor(color)));
		player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(subKey).withColor(0xFFCFC6D8)));
		player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.45f, 1.1f);
	}

	/**
	 * Garante exatamente UM NPC fixo na posição dele dentro do Instituto: busca por UUID salvo,
	 * remove duplicatas próximas e só recria se tiver sumido.
	 */
	public static QuestNpcEntity ensureInstituteNpc(ServerLevel overworld, int role) {
		WorldSitesData data = WorldSitesData.get(overworld);
		if (!data.instituteLocated) {
			return null;
		}
		return ensureFixedNpc(overworld, data, data.npcUuids, role,
				data.instituteX + SiteLayout.npcOffsetX(role) + 0.5,
				data.instituteY + SiteLayout.npcOffsetY(role),
				data.instituteZ + SiteLayout.npcOffsetZ(role) + 0.5,
				SiteLayout.npcYaw(role));
	}

	/** Se algum NPC do posto da Cidade ainda não foi colocado (saves antigos), coloca agora. */
	public static boolean cityNpcsMissing(WorldSitesData data) {
		for (int i = 0; i < SiteLayout.CITY_NPC_ROLES.length; i++) {
			if (data.cityNpcUuids[SiteLayout.CITY_NPC_ROLES[i]] == null) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Garante os NPCs do posto avançado na Cidade sem duplicar. Devolve verdadeiro se todos foram conferidos;
	 * falso se algum foi adiado porque as entidades do chunk ainda não carregaram (tenta de novo ao entrar na Cidade).
	 */
	public static boolean ensureCityNpcs(ServerLevel overworld) {
		return ensureCityNpcs(overworld, allCityMask()) == 0;
	}

	/** Confere só os NPCs da Cidade marcados em {@code pending} (bit = índice em CITY_NPC_ROLES); devolve os pendentes. */
	static int ensureCityNpcs(ServerLevel overworld, int pending) {
		WorldSitesData data = WorldSitesData.get(overworld);
		if (!data.cityBuilt) {
			return pending;
		}
		for (int i = 0; i < SiteLayout.CITY_NPC_ROLES.length; i++) {
			int bit = 1 << i;
			if ((pending & bit) == 0) {
				continue;
			}
			int role = SiteLayout.CITY_NPC_ROLES[i];
			if (ensureFixedNpc(overworld, data, data.cityNpcUuids, role,
					data.cityX + SiteLayout.cityNpcOffsetX(role) + 0.5,
					data.cityY + SiteLayout.cityNpcOffsetY(role),
					data.cityZ + SiteLayout.cityNpcOffsetZ(role) + 0.5,
					SiteLayout.cityNpcYaw(role)) != null) {
				pending &= ~bit;
			}
		}
		return pending;
	}

	/** Garante um NPC do posto da Cidade pelo papel (renegados das missões); null se a Cidade não está pronta. */
	public static QuestNpcEntity ensureCityNpc(ServerLevel overworld, int role) {
		WorldSitesData data = WorldSitesData.get(overworld);
		if (!data.cityBuilt) {
			return null;
		}
		return ensureFixedNpc(overworld, data, data.cityNpcUuids, role,
				data.cityX + SiteLayout.cityNpcOffsetX(role) + 0.5,
				data.cityY + SiteLayout.cityNpcOffsetY(role),
				data.cityZ + SiteLayout.cityNpcOffsetZ(role) + 0.5,
				SiteLayout.cityNpcYaw(role));
	}

	/** Entidades dos chunks em volta do ponto fixo já estão no mundo (senão a busca não enxerga o NPC salvo). */
	private static boolean entitiesLoaded(ServerLevel overworld, double tx, double tz) {
		if (simulateEntitiesUnloaded) {
			return false;
		}
		int x0 = ((int) Math.floor(tx - FIXED_NPC_ANCHOR)) >> 4;
		int x1 = ((int) Math.floor(tx + FIXED_NPC_ANCHOR)) >> 4;
		int z0 = ((int) Math.floor(tz - FIXED_NPC_ANCHOR)) >> 4;
		int z1 = ((int) Math.floor(tz + FIXED_NPC_ANCHOR)) >> 4;
		for (int cx = x0; cx <= x1; cx++) {
			for (int cz = z0; cz <= z1; cz++) {
				if (!overworld.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) {
					return false;
				}
			}
		}
		return true;
	}

	private static QuestNpcEntity ensureFixedNpc(ServerLevel overworld, WorldSitesData data, UUID[] uuids, int role,
			double tx, double ty, double tz, float yaw) {

		UUID savedId = uuids[role];
		QuestNpcEntity existing = null;
		if (savedId != null) {
			Entity byId = overworld.getEntity(savedId);
			if (byId instanceof QuestNpcEntity npc && npc.isAlive() && npc.role() == role) {
				existing = npc;
			}
		}
		boolean loaded = entitiesLoaded(overworld, tx, tz);
		if (existing == null && savedId != null && !loaded) {
			// O NPC salvo pode estar num chunk cujas entidades ainda não carregaram: não cria outro agora.
			return null;
		}
		// Só carrega o chunk (blocos) quando vai de fato conferir/criar o NPC.
		overworld.getChunk(((int) Math.floor(tx)) >> 4, ((int) Math.floor(tz)) >> 4);

		double r = FIXED_NPC_SEARCH;
		AABB box = new AABB(tx - r, ty - 6, tz - r, tx + r, ty + 6, tz + r);
		List<QuestNpcEntity> nearby = overworld.getEntitiesOfClass(QuestNpcEntity.class, box, e -> e.role() == role && e.isAlive());
		for (int i = 0, n = nearby.size(); i < n; i++) {
			QuestNpcEntity cand = nearby.get(i);
			if (existing == null) {
				existing = cand;
			} else if (cand != existing) {
				cand.discard();
			}
		}

		if (existing == null) {
			existing = QuestWorld.spawnNpc(overworld, role, tx, ty, tz);
			if (existing == null) {
				return null;
			}
			existing.setYRot(yaw);
			existing.setYHeadRot(yaw);
			existing.addTag(INSTITUTE_NPC_TAG);
		} else {
			if (!existing.getTags().contains(INSTITUTE_NPC_TAG)) {
				existing.addTag(INSTITUTE_NPC_TAG);
			}
			// Se o ponto fixo do NPC foi ajustado (ex.: correção de parede), reposiciona automaticamente em saves antigos.
			if (existing.distanceToSqr(tx, ty, tz) > 2.0) {
				existing.moveTo(tx, ty, tz, yaw, 0f);
				existing.setYHeadRot(yaw);
			}
		}

		if (!existing.getUUID().equals(uuids[role])) {
			uuids[role] = existing.getUUID();
			data.setDirty();
		}
		return existing;
	}

	/** Comando `/sc tp institute`: constrói sob demanda se faltar e teletransporta para o pátio. */
	public static boolean teleportToInstitute(ServerPlayer player) {
		ServerLevel overworld = player.server.overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		if (!data.instituteBuilt) {
			buildInstituteNow(overworld, data);
		} else {
			ensureAllInstituteNpcs(overworld);
		}
		player.teleportTo(overworld,
				data.instituteX + SiteLayout.spawnOffsetX() + 0.5,
				data.instituteY + SiteLayout.spawnOffsetY(),
				data.instituteZ + SiteLayout.spawnOffsetZ() + 0.5,
				SiteLayout.spawnYaw(), 0f);
		return true;
	}

	/** Comando `/sc tp city`: constrói/pinta toda a Cidade imediatamente e teletransporta para a avenida. */
	public static boolean teleportToCity(ServerPlayer player) {
		ServerLevel overworld = player.server.overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		ensureLocated(overworld, data, true);
		CityBiomeOverlay.set(data.cityX, data.cityZ, cityBiome(overworld));
		if (!data.cityBuilt) {
			SiteBuildQueue.enqueueCity(overworld, data);
			SiteBuildQueue.flushAll(overworld);
		}
		ensureCityNpcs(overworld);
		player.teleportTo(overworld,
				data.cityX + SiteLayout.citySpawnOffsetX() + 0.5,
				data.cityY + SiteLayout.citySpawnOffsetY(),
				data.cityZ + SiteLayout.citySpawnOffsetZ() + 0.5,
				SiteLayout.citySpawnYaw(), 0f);
		return true;
	}

	/**
	 * Serviço do Ijichi (botões do diálogo): arg 0 = transporte (Escola → Cidade / Cidade → Escola),
	 * arg 1 = renascimento (no posto da Cidade se estiver nela; senão volta para a Escola).
	 * Valida que o jogador está a até 8 blocos de um Ijichi. Ação rara, sem custo de tick.
	 */
	public static void ijichiService(ServerPlayer player, int arg) {
		ServerLevel level = player.serverLevel();
		if (level != player.server.overworld()) {
			return;
		}
		AABB box = player.getBoundingBox().inflate(8.0);
		if (level.getEntitiesOfClass(QuestNpcEntity.class, box, e -> e.isAlive() && e.role() == Quests.NPC_IJICHI).isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.sorcerers.ijichi_too_far"));
			return;
		}
		WorldSitesData data = WorldSitesData.get(level);
		boolean inCity = data.cityLocated
				&& SiteLayout.insideCity(player.getBlockX(), player.getBlockZ(), data.cityX, data.cityZ);
		if (arg == 0) {
			if (inCity) {
				teleportToInstitute(player);
			} else if (!data.cityBuilt) {
				// Cidade ainda não construída: obra em lotes (1 chunk/tick) e transporte automático ao terminar.
				ensureLocated(level, data, true);
				CityBiomeOverlay.set(data.cityX, data.cityZ, cityBiome(level));
				SiteBuildQueue.enqueueCity(level, data);
				SiteBuildQueue.teleportWhenReady(player.getUUID());
				player.sendSystemMessage(Component.translatable("message.sorcerers.ijichi_city_preparing"));
				return;
			} else {
				teleportToCity(player);
			}
			level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 1.2f);
		} else if (inCity) {
			BlockPos pos = new BlockPos(data.cityX + SiteLayout.citySpawnOffsetX(),
					data.cityY + SiteLayout.citySpawnOffsetY(), data.cityZ + SiteLayout.citySpawnOffsetZ());
			player.setRespawnPosition(level.dimension(), pos, SiteLayout.citySpawnYaw(), true, false);
			player.sendSystemMessage(Component.translatable("message.sorcerers.ijichi_respawn_city"));
		} else {
			// Sem posição salva: renasce no spawn do mundo (pátio da Escola) ou numa cama que ainda dormir.
			player.setRespawnPosition(level.dimension(), null, 0f, false, false);
			player.sendSystemMessage(Component.translatable("message.sorcerers.ijichi_respawn_school"));
		}
	}

	public static Component infoComponent(ServerPlayer player) {
		ServerLevel overworld = player.server.overworld();
		WorldSitesData data = WorldSitesData.get(overworld);
		String biomeId = player.serverLevel().getBiome(player.blockPosition()).unwrapKey()
				.map(k -> k.location().toString()).orElse("unknown");
		return Component.translatable("command.sorcerers.site.info",
				data.instituteX, data.instituteY, data.instituteZ, data.instituteBuilt ? "OK" : "-",
				data.cityX, data.cityY, data.cityZ, data.cityBuilt ? "OK" : (SiteBuildQueue.isRunning() ? "..." : "-"),
				biomeId);
	}
}
