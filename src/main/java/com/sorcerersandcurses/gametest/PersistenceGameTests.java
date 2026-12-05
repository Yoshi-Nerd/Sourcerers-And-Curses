package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Morte não reseta o personagem; a escolha de raça/clã é permanente mesmo sem a energia desperta. */
public final class PersistenceGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void deathKeepsCharacter(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		check(Origins.createOrigin(d, Origins.AWAKENED_CURSE, Origins.DISASTER, 0.3f, 0.4f, 1f), "cria");
		d.level = 30;
		d.xp = 123;
		d.unspentPoints = 7;
		d.trainingPoints = 55;
		d.attributes[Attr.CTL] = 20;
		d.grade = 2;
		d.sorcererClass = Origins.COMBAT;
		d.classLevel = 10;
		d.treeRanks[0] = 2;
		d.slots[2] = (byte) Techniques.innateTech(d.innate, 0);
		d.masteryXp[Techniques.masteryRoot(Techniques.innateTech(d.innate, 0))] = 999;
		byte innate = d.innate;
		ServerPlayer np = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
		SorcererData n = SorcererAttachments.get(np);
		check(n.race == Origins.AWAKENED_CURSE && n.clan == Origins.DISASTER && n.innate == innate, "raça/tipo/inata");
		check(n.hasFlag(StoryFlags.ORIGIN_CHOSEN) && n.hasFlag(StoryFlags.CE_UNLOCKED), "flags");
		check(n.level == 30 && n.xp == 123 && n.unspentPoints == 7 && n.trainingPoints == 55, "nível, XP, pontos, TP");
		check(n.attributes[Attr.CTL] == d.attributes[Attr.CTL] && n.grade == 2, "atributos e grau");
		check(n.sorcererClass == Origins.COMBAT && n.classLevel == 10 && n.treeRanks[0] == 2, "classe e árvore");
		check(n.slots[2] == d.slots[2] && n.masteryXp[Techniques.masteryRoot(n.slots[2])] == 999, "slots e maestria");
		check(n.energy == n.maxEnergy && n.maxEnergy > 0, "volta da morte com a energia cheia");
		// Volta do End (vivo): a ficha também passa inteira.
		ServerPlayer back = np.server.getPlayerList().respawn(np, true, Entity.RemovalReason.CHANGED_DIMENSION);
		SorcererData b = SorcererAttachments.get(back);
		check(b.level == 30 && b.innate == innate && b.hasFlag(StoryFlags.ORIGIN_CHOSEN), "volta do End mantém a ficha");
		back.server.getPlayerList().remove(back);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void originChoiceIsPermanent(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		check(OriginRules.handleAction(p, d, ActionPayload.CREATE_ORIGIN, Origins.HUMAN, (int) Origins.HIBANA), "primeira escolha");
		check(!d.hasFlag(StoryFlags.CE_UNLOCKED), "energia ainda não desperta");
		int[] attrs = d.attributes.clone();
		OriginRules.handleAction(p, d, ActionPayload.CREATE_ORIGIN, Origins.AWAKENED_CURSE, (int) Origins.DISEASE_TYPE);
		check(d.race == Origins.HUMAN && d.clan == Origins.HIBANA, "segunda escolha recusada");
		check(java.util.Arrays.equals(attrs, d.attributes), "atributos intactos");
		p.server.getPlayerList().remove(p);
		helper.succeed();
	}
}
