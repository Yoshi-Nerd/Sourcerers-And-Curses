package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.CataclysmLogic;
import com.sorcerersandcurses.logic.LimitlessOrbLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.technique.BlueOrbEntity;
import com.sorcerersandcurses.technique.FugaArrowEntity;
import com.sorcerersandcurses.technique.LimitlessOrbs;
import com.sorcerersandcurses.technique.Marks;
import com.sorcerersandcurses.technique.MeteorEntity;
import com.sorcerersandcurses.technique.SupernovaEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Técnicas máximas físicas: Meteoro (queda e cratera), Fuga (voo e chamas), Supernova (carga e explosão) e Azul Máximo. */
public final class CataclysmGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	/** Conjurador com origem (o dano das técnicas usa a ficha) parado em (x, y, z) relativo. */
	private static ServerPlayer caster(GameTestHelper helper, double x, double y, double z) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		check(Origins.createOrigin(d, Origins.HUMAN, Origins.GOJO, 0f, 0f), "origem");
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		return p;
	}

	private static Zombie still(GameTestHelper helper, double x, double y, double z) {
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(x, y, z));
		zombie.setNoAi(true);
		return zombie;
	}

	private static void done(GameTestHelper helper, ServerPlayer p, Zombie zombie) {
		LimitlessOrbs.discardOwnedBy(p);
		zombie.discard();
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = CataclysmLogic.METEOR_FALL_TICKS + 30)
	public void meteoroCaiExplodeEAbreCratera(GameTestHelper helper) {
		ServerPlayer p = caster(helper, 1.5, 2, 1.5);
		for (int x = 3; x <= 5; x++) {
			for (int z = 5; z <= 7; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		Zombie zombie = still(helper, 4.5, 2, 6.5);
		float before = zombie.getHealth();
		int impacts = MeteorEntity.impacts;
		MeteorEntity m = MeteorEntity.spawn(helper.getLevel(), p, helper.absoluteVec(new Vec3(4.5, 2, 6.5)), 8f);
		check(m.getY() > zombie.getY() + CataclysmLogic.METEOR_HEIGHT - 1, "nasce lá no alto");
		helper.runAfterDelay(CataclysmLogic.METEOR_FALL_TICKS / 2, () -> check(MeteorEntity.impacts == impacts && zombie.getHealth() == before,
				"no meio da queda ainda não explodiu"));
		helper.runAfterDelay(CataclysmLogic.METEOR_FALL_TICKS + 3, () -> {
			check(MeteorEntity.impacts > impacts, "o Meteoro deveria cair");
			check(!zombie.isAlive() || zombie.getHealth() < before, "a explosão fere");
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 6));
			done(helper, p, zombie);
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void fugaVoaEExplodeEmChamas(GameTestHelper helper) {
		ServerPlayer p = caster(helper, 2.5, 2, 0.5);
		Zombie zombie = still(helper, 2.5, 2, 6.5);
		zombie.setNoGravity(true);
		float before = zombie.getHealth();
		int impacts = FugaArrowEntity.impacts;
		Vec3 from = helper.absoluteVec(new Vec3(2.5, 3, 1.5));
		FugaArrowEntity.fired(helper.getLevel(), p, from.x, from.y, from.z, helper.absoluteVec(new Vec3(2.5, 3, 14.5)), 6f);
		helper.runAfterDelay(5, () -> {
			check(FugaArrowEntity.impacts > impacts, "a flecha explode no alvo do caminho");
			check(zombie.getHealth() < before, "a explosão fere");
			check(zombie.getRemainingFireTicks() > 0, "a Fuga incendeia");
			done(helper, p, zombie);
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void supernovaExplodeDepoisDaCarga(GameTestHelper helper) {
		ServerPlayer p = caster(helper, 2.5, 2, 2.5);
		Zombie zombie = still(helper, 2.5, 2, 5.5);
		float before = zombie.getHealth();
		int bursts = SupernovaEntity.bursts;
		SupernovaEntity.spawn(helper.getLevel(), p, 6f, CataclysmLogic.NOVA_RADIUS);
		helper.runAfterDelay(CataclysmLogic.NOVA_CHARGE_TICKS - 3, () -> check(SupernovaEntity.bursts == bursts && zombie.getHealth() == before,
				"na carga os orbes ainda não explodiram"));
		helper.runAfterDelay(CataclysmLogic.NOVA_CHARGE_TICKS + 2, () -> {
			check(SupernovaEntity.bursts > bursts, "a Supernova explode");
			check(zombie.getHealth() < before, "a explosão fere");
			check(Marks.has(Marks.TOXIN, zombie, p), "a explosão deixa Sangramento");
			done(helper, p, zombie);
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = LimitlessOrbLogic.MAX_BLUE_TICKS + 30)
	public void azulMaximoPuxaEImplodeComCratera(GameTestHelper helper) {
		ServerPlayer p = caster(helper, 1.5, 2, 0.5);
		helper.setBlock(new BlockPos(7, 1, 7), Blocks.STONE);
		Vec3 c = helper.absoluteVec(new Vec3(7.5, 3.0, 7.5));
		// Dentro da área do teste (fora dela o mob não é tickado); o raio maior que o comum está no JUnit.
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(7.5, 3, 1.5));
		zombie.setNoGravity(true);
		double d0 = zombie.position().distanceTo(c);
		int implosions = BlueOrbEntity.implosions;
		BlueOrbEntity.spawn(helper.getLevel(), p, c, 2f, true);
		helper.runAfterDelay(10, () -> check(zombie.position().distanceTo(c) < d0 - 0.8, "o Azul Máximo puxa: " + zombie.position().distanceTo(c) + " de " + d0));
		helper.runAfterDelay(LimitlessOrbLogic.MAX_BLUE_TICKS - LimitlessOrbLogic.MAX_IMPLODE_TICKS + 2, () -> {
			check(BlueOrbEntity.implosions > implosions, "o Azul Máximo implode");
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(7, 1, 7));
			done(helper, p, zombie);
		});
	}
}
