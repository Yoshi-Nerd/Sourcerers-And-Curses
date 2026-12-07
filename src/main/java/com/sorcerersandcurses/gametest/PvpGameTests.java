package com.sorcerersandcurses.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.mixin.ServerPlayerAccessor;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.BlueOrbEntity;
import com.sorcerersandcurses.technique.HollowPurpleEntity;
import com.sorcerersandcurses.technique.LimitlessOrbs;
import com.sorcerersandcurses.technique.RedOrbEntity;
import com.sorcerersandcurses.world.SorcererGameRules;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * PvP com dois jogadores de verdade (ServerPlayer em Sobrevivência, sem a proteção de nascimento), a regra
 * {@code sorcerersBlockBreaking} e uma arena cheia como teste de fumaça de TPS.
 */
public final class PvpGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	/**
	 * Jogador de servidor em Sobrevivência: o mock do GameTestHelper é sempre Criativo (imune a dano e ignorado pelas
	 * técnicas), então este monta um igual sem a troca de modo.
	 */
	private static ServerPlayer survivor(GameTestHelper helper, double x, double y, double z, boolean gojo) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "pvp-test"), false);
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer p = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, p, cookie);
		p.setGameMode(GameType.SURVIVAL);
		((ServerPlayerAccessor) p).sorcerers$setSpawnInvulnerableTime(0);
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		if (gojo) {
			check(Origins.createOrigin(d, Origins.HUMAN, Origins.GOJO, 0f, 0f), "origem Gojo");
		}
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		p.setHealth(p.getMaxHealth());
		return p;
	}

	private static void remove(ServerPlayer p) {
		LimitlessOrbs.discardOwnedBy(p);
		p.server.getPlayerList().remove(p);
	}

	private static Vec3 chest(ServerPlayer p) {
		return new Vec3(p.getX(), p.getY(0.5), p.getZ());
	}

	// Duelo: os dois conjuram o Azul um no outro no mesmo tick; os dois se ferem. Com PvP desligado ninguém se fere.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void dueloDeAzulRespeitaPvp(GameTestHelper helper) {
		ServerPlayer a = survivor(helper, 2.5, 2, 1.5, true);
		ServerPlayer b = survivor(helper, 2.5, 2, 6.5, true);
		MinecraftServer server = helper.getLevel().getServer();
		boolean prevPvp = server.isPvpAllowed();
		try {
			server.setPvpAllowed(true);
			float a0 = a.getHealth(), b0 = b.getHealth();
			int hitsOnB = BlueOrbEntity.spawn(helper.getLevel(), a, chest(b), 6f);
			int hitsOnA = BlueOrbEntity.spawn(helper.getLevel(), b, chest(a), 6f);
			check(hitsOnB > 0 && hitsOnA > 0, "os dois Azuis deveriam acertar: " + hitsOnA + " / " + hitsOnB);
			check(a.getHealth() < a0 && b.getHealth() < b0, "os dois jogadores perdem vida");
			LimitlessOrbs.discardOwnedBy(a);
			LimitlessOrbs.discardOwnedBy(b);

			server.setPvpAllowed(false);
			float a1 = a.getHealth(), b1 = b.getHealth();
			check(BlueOrbEntity.spawn(helper.getLevel(), a, chest(b), 6f) == 0, "sem PvP o Azul não acerta jogador");
			check(BlueOrbEntity.spawn(helper.getLevel(), b, chest(a), 6f) == 0, "sem PvP o Azul não acerta jogador");
			check(a.getHealth() == a1 && b.getHealth() == b1, "sem PvP ninguém perde vida");
		} finally {
			server.setPvpAllowed(prevPvp);
			remove(a);
			remove(b);
		}
		helper.succeed();
	}

	// Vermelho contra jogador: explode nele e fere; Criativo é ignorado.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void vermelhoAcertaJogadorEmSobrevivencia(GameTestHelper helper) {
		ServerPlayer a = survivor(helper, 2.5, 2, 0.5, true);
		ServerPlayer b = survivor(helper, 2.5, 2, 5.5, false);
		MinecraftServer server = helper.getLevel().getServer();
		boolean prevPvp = server.isPvpAllowed();
		server.setPvpAllowed(true);
		float b0 = b.getHealth();
		int impacts = RedOrbEntity.impacts;
		Vec3 from = helper.absoluteVec(new Vec3(2.5, 3.0, 1.5));
		RedOrbEntity.fired(helper.getLevel(), a, from.x, from.y, from.z, 0f, 0f, 1f, 4f);
		helper.runAfterDelay(4, () -> {
			try {
				check(RedOrbEntity.impacts > impacts, "o Vermelho explode no jogador");
				check(b.getHealth() < b0, "o jogador em Sobrevivência perde vida: " + b0 + " -> " + b.getHealth());
			} finally {
				server.setPvpAllowed(prevPvp);
				remove(a);
				remove(b);
			}
			helper.succeed();
		});
	}

	// /gamerule sorcerersBlockBreaking false: o túnel do Roxo (e a cratera do Vermelho, que usa o mesmo carve) não quebra nada.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void regraDesligaQuebraDeBlocos(GameTestHelper helper) {
		BlockPos c = new BlockPos(3, 3, 3);
		helper.setBlock(c, Blocks.STONE);
		helper.setBlock(c.above(), Blocks.STONE);
		BlockPos abs = helper.absolutePos(c);
		var rule = helper.getLevel().getGameRules().getRule(SorcererGameRules.BLOCK_BREAKING);
		boolean prev = rule.get();
		try {
			rule.set(false, helper.getLevel().getServer());
			check(!SorcererGameRules.blockBreaking(helper.getLevel()), "regra desligada");
			int carved = HollowPurpleEntity.carve(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, 0, 0, 0,
					false, 2f);
			check(carved == 0, "com a regra desligada nada quebra: " + carved);
			helper.assertBlockPresent(Blocks.STONE, c);
			rule.set(true, helper.getLevel().getServer());
			carved = HollowPurpleEntity.carve(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, 0, 0, 0,
					false, 2f);
			check(carved >= 2, "com a regra ligada volta a quebrar: " + carved);
		} finally {
			rule.set(prev, helper.getLevel().getServer());
		}
		helper.succeed();
	}

	/** Teto da média de tick na arena cheia (ms): folgado porque roda junto dos outros gametests. */
	private static final double ARENA_BUDGET_MS = 50.0;
	private static final int ARENA_MOBS = 40;
	private static final int ARENA_TICKS = 40;

	// Arena cheia: 4 Gojos, 40 zumbis, Azul + Vermelho + Roxo de cada um ao mesmo tempo; mede a média de tick.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = ARENA_TICKS + 40)
	public void arenaCheiaCabeNoOrcamentoDeTick(GameTestHelper helper) {
		ServerPlayer[] casters = new ServerPlayer[4];
		for (int i = 0; i < casters.length; i++) {
			casters[i] = survivor(helper, 0.5 + i * 2.5, 2, 0.5, true);
		}
		Zombie[] mobs = new Zombie[ARENA_MOBS];
		for (int i = 0; i < ARENA_MOBS; i++) {
			mobs[i] = helper.spawn(EntityType.ZOMBIE, new Vec3(0.5 + (i % 8) * 1.2, 2, 4.5 + (i / 8) * 1.0));
			mobs[i].setNoAi(true);
		}
		for (int i = 0; i < 3; i++) {
			for (int x = 0; x < 9; x++) {
				for (int y = 1; y < 5; y++) {
					helper.setBlock(new BlockPos(x, y, 12 + i), Blocks.STONE);
				}
			}
		}
		for (int i = 0; i < casters.length; i++) {
			ServerPlayer p = casters[i];
			Vec3 o = p.getEyePosition();
			BlueOrbEntity.spawn(helper.getLevel(), p, helper.absoluteVec(new Vec3(4.5, 2.5, 6.5)), 2f);
			RedOrbEntity.fired(helper.getLevel(), p, o.x, o.y, o.z + 1.0, 0f, 0f, 1f, 2f);
			// Um Roxo atravessa a parede (custo do túnel); os outros sobem, para não abrir túneis nas áreas vizinhas.
			if (i == 0) {
				HollowPurpleEntity.fired(helper.getLevel(), p, o.x, o.y, o.z + 2.0, 0f, 0f, 1f, 2f, 4);
			} else {
				HollowPurpleEntity.fired(helper.getLevel(), p, o.x, o.y + 3.0, o.z, 0f, 1f, 0f, 2f, 4);
			}
		}
		MinecraftServer server = helper.getLevel().getServer();
		helper.runAfterDelay(ARENA_TICKS, () -> {
			long[] times = server.getTickTimesNanos();
			int n = Math.min(ARENA_TICKS, times.length);
			int start = server.getTickCount() - n;
			long sum = 0, max = 0;
			for (int k = 0; k < n; k++) {
				long t = times[Math.floorMod(start + k, times.length)];
				sum += t;
				max = Math.max(max, t);
			}
			double avgMs = sum / (double) n / 1e6;
			SorcerersMod.LOGGER.info("[arena] média de tick {} ms, pior {} ms ({} mobs, {} conjuradores)",
					String.format("%.2f", avgMs), String.format("%.2f", max / 1e6), ARENA_MOBS, casters.length);
			for (Zombie z : mobs) {
				z.discard();
			}
			for (ServerPlayer p : casters) {
				remove(p);
			}
			check(avgMs < ARENA_BUDGET_MS, "média de tick acima do orçamento: " + avgMs + " ms");
			helper.succeed();
		});
	}
}
