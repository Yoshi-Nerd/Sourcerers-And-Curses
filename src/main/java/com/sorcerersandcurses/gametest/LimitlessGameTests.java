package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.technique.BlueOrbEntity;
import com.sorcerersandcurses.technique.HollowPurpleEntity;
import com.sorcerersandcurses.technique.Marks;
import com.sorcerersandcurses.technique.RedOrbEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ilimitado físico: Vazio Roxo (túnel sem drop, dano em pulsos), Azul (puxa, esmaga, implode) e Vermelho (repulsão, marca, parede). */
public final class LimitlessGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void tunelApagaSemDropERespeitaIndestrutivel(GameTestHelper helper) {
		BlockPos c = new BlockPos(3, 3, 3);
		for (int x = -2; x <= 2; x++) {
			for (int y = -2; y <= 2; y++) {
				for (int z = -2; z <= 2; z++) {
					helper.setBlock(c.offset(x, y, z), Blocks.STONE);
				}
			}
		}
		helper.setBlock(c.offset(1, 0, 0), Blocks.BEDROCK);
		BlockPos abs = helper.absolutePos(c);
		int carved = HollowPurpleEntity.carve(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, 0, 0, 0,
				false, 2f);
		check(carved > 20, "a esfera deveria apagar os blocos: " + carved);
		helper.assertBlockPresent(Blocks.AIR, c);
		helper.assertBlockPresent(Blocks.AIR, c.offset(0, 1, 0));
		helper.assertBlockPresent(Blocks.BEDROCK, c.offset(1, 0, 0));
		helper.assertBlockPresent(Blocks.STONE, c.offset(2, 2, 2)); // canto fora do raio
		// Casca frontal: com o centro anterior no mesmo lugar nada mais é testado.
		int again = HollowPurpleEntity.carve(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5,
				abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, true, 2f);
		check(again == 0, "casca frontal parada não apaga nada");
		helper.runAfterDelay(2, () -> {
			AABB box = new AABB(abs).inflate(5.0);
			check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).isEmpty(), "túnel não pode dropar itens");
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void vooFereNaHitboxESome(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 0.5));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		check(Origins.createOrigin(d, Origins.HUMAN, Origins.GOJO, 0f, 0f), "origem Gojo");
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 4.5));
		zombie.setNoAi(true);
		zombie.setNoGravity(true);
		float before = zombie.getHealth();
		Vec3 c = helper.absoluteVec(new Vec3(2.5, 3.0, 2.5));
		HollowPurpleEntity e = HollowPurpleEntity.fired(helper.getLevel(), p, c.x, c.y, c.z, 0f, 0f, 1f, 8f, 4);
		check(e.phase() == HollowPurpleEntity.FLYING, "já em voo");
		helper.runAfterDelay(7, () -> {
			check(e.isRemoved(), "o Roxo some no fim do voo");
			check(zombie.getHealth() < before || !zombie.isAlive(), "o Roxo deveria ferir quem está na hitbox");
			zombie.discard();
			p.server.getPlayerList().remove(p);
			helper.succeed();
		});
	}

	/** Jogador Gojo (Ilimitado) parado em (x, y, z) relativo, olhando para +Z. */
	private static ServerPlayer gojo(GameTestHelper helper, double x, double y, double z) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		check(Origins.createOrigin(d, Origins.HUMAN, Origins.GOJO, 0f, 0f), "origem Gojo");
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		return p;
	}

	private static Zombie floating(GameTestHelper helper, double x, double y, double z) {
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(x, y, z));
		zombie.setNoAi(true);
		zombie.setNoGravity(true);
		return zombie;
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 160)
	public void azulPuxaEsmagaEImplode(GameTestHelper helper) {
		ServerPlayer p = gojo(helper, 6.5, 2, 0.5);
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 6.5));
		Vec3 c = helper.absoluteVec(new Vec3(2.5, 3.0, 1.5));
		float before = zombie.getHealth();
		double startDist = zombie.position().distanceTo(c);
		int implosions = BlueOrbEntity.implosions;
		BlueOrbEntity.spawn(helper.getLevel(), p, c, 4f);
		helper.runAfterDelay(20, () -> {
			check(zombie.position().distanceTo(c) < startDist - 2.0, "o Azul deveria puxar para o centro: "
					+ startDist + " -> " + zombie.position().distanceTo(c));
			check(zombie.getHealth() < before || !zombie.isAlive(), "o núcleo deveria esmagar");
		});
		helper.runAfterDelay(LimitlessOrbLogicTicks.BLUE + 3, () -> {
			check(BlueOrbEntity.implosions > implosions, "o Azul implode no fim");
			check(helper.getLevel().getEntitiesOfClass(BlueOrbEntity.class, new AABB(BlockPos.containing(c)).inflate(4.0)).isEmpty(),
					"o Azul some depois da implosão");
			zombie.discard();
			p.server.getPlayerList().remove(p);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void vermelhoConsomeMarcaDoAzul(GameTestHelper helper) {
		ServerPlayer p = gojo(helper, 2.5, 2, 0.5);
		Zombie marked = floating(helper, 0.5, 3, 4.5);
		Zombie plain = floating(helper, 14.5, 3, 4.5);
		long now = PlayerSorcerer.now(p);
		Marks.add(Marks.LINK, marked, p, now + 60, Long.MAX_VALUE, 1, 1, 0f);
		check(Marks.has(Marks.LINK, marked, p), "marca do Azul posta");
		float m0 = marked.getHealth(), p0 = plain.getHealth();
		Vec3 a = helper.absoluteVec(new Vec3(0.5, 3.9, 1.5));
		Vec3 b = helper.absoluteVec(new Vec3(14.5, 3.9, 1.5));
		int impacts = RedOrbEntity.impacts;
		RedOrbEntity.fired(helper.getLevel(), p, a.x, a.y, a.z, 0f, 0f, 1f, 4f);
		RedOrbEntity.fired(helper.getLevel(), p, b.x, b.y, b.z, 0f, 0f, 1f, 4f);
		helper.runAfterDelay(4, () -> {
			check(RedOrbEntity.impacts >= impacts + 2, "os dois Vermelhos deveriam explodir");
			check(!Marks.has(Marks.LINK, marked, p), "o Vermelho consome a marca do Azul");
			float dm = m0 - marked.getHealth(), dp = p0 - plain.getHealth();
			// O ×1,4 da marca está no JUnit (redDamage): aqui o dano tem variação (crítico), só confere que fere os dois.
			check(dp > 0f && dm > 0f, "o Vermelho fere: " + dm + " / " + dp);
			marked.discard();
			plain.discard();
			p.server.getPlayerList().remove(p);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void vermelhoArremessaContraParede(GameTestHelper helper) {
		ServerPlayer p = gojo(helper, 2.5, 2, 0.5);
		for (int x = -1; x <= 6; x++) {
			for (int y = 1; y <= 6; y++) {
				helper.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
			}
		}
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 4.5));
		Vec3 a = helper.absoluteVec(new Vec3(2.5, 3.0, 1.5));
		int slams = RedOrbEntity.wallSlams;
		RedOrbEntity.fired(helper.getLevel(), p, a.x, a.y, a.z, 0f, 0f, 1f, 1f);
		helper.runAfterDelay(LimitlessOrbLogicTicks.WALL + 2, () -> {
			check(RedOrbEntity.wallSlams > slams, "bater na parede logo depois do arremesso dá dano extra");
			check(zombie.getZ() > a.z + 3.0, "o Vermelho empurra para longe");
			zombie.discard();
			p.server.getPlayerList().remove(p);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void tunelNaoQuebraAEscola(GameTestHelper helper) {
		net.minecraft.server.level.ServerLevel overworld = helper.getLevel().getServer().overworld();
		com.sorcerersandcurses.world.WorldSitesData data = com.sorcerersandcurses.world.WorldSitesData.get(overworld);
		boolean prevBuilt = data.instituteBuilt;
		int prevX = data.instituteX, prevZ = data.instituteZ;
		BlockPos c = new BlockPos(3, 3, 3);
		helper.setBlock(c, Blocks.STONE);
		BlockPos abs = helper.absolutePos(c);
		try {
			data.instituteBuilt = true;
			data.instituteX = abs.getX();
			data.instituteZ = abs.getZ();
			int carved = HollowPurpleEntity.carve(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, 0, 0, 0,
					false, 2f);
			check(carved == 0, "dentro da Escola nada quebra: " + carved);
			helper.assertBlockPresent(Blocks.STONE, c);
		} finally {
			data.instituteBuilt = prevBuilt;
			data.instituteX = prevX;
			data.instituteZ = prevZ;
		}
		helper.succeed();
	}

	/** Atalho para os números usados nos atrasos. */
	private static final class LimitlessOrbLogicTicks {
		static final int BLUE = com.sorcerersandcurses.logic.LimitlessOrbLogic.BLUE_TICKS;
		static final int WALL = com.sorcerersandcurses.logic.LimitlessOrbLogic.WALL_WINDOW;
	}
}
