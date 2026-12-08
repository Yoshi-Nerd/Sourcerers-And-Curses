package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.SiteLayout;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.world.WorldSites;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/** Fase Final, Etapa 1: título de região, refresh do Quadro, Permadeath e dificuldade. */
public final class FinalPhaseGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void regionTitleHasCooldownAndHysteresis(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		// 1) Primeiro título marca o tick; o segundo, dentro da recarga, não remarca.
		WorldSites.announceRegion(p, d, 1, now);
		check(d.regionTitleAt[1] == now, "primeiro título registrado");
		WorldSites.announceRegion(p, d, 1, now + 100);
		check(d.regionTitleAt[1] == now, "título não repete dentro de 600 ticks");
		WorldSites.announceRegion(p, d, 1, now + WorldSites.REGION_TITLE_COOLDOWN);
		check(d.regionTitleAt[1] == now + WorldSites.REGION_TITLE_COOLDOWN, "título volta após a recarga");
		// 2) Em combate só a barra de ação: o tick do título não muda.
		long later = now + 5000;
		d.combatUntil = later + 100;
		WorldSites.announceRegion(p, d, 2, later);
		check(d.regionTitleAt[2] < now, "em combate não mostra título");
		d.combatUntil = 0;
		// 3) Histerese: 2 blocos fora ainda conta como dentro para quem já estava dentro; 4 blocos fora não.
		int edge = SiteLayout.INSTITUTE_HALF; // lado oeste (a Pista fica a leste)
		check(!SiteLayout.insideInstitute(-edge - 2, 0, 0, 0), "fora do muro sem margem");
		check(SiteLayout.insideInstitute(-edge - 2, 0, 0, 0, SiteLayout.INSTITUTE_EXIT_MARGIN), "dentro da histerese");
		check(!SiteLayout.insideInstitute(-edge - 4, 0, 0, 0, SiteLayout.INSTITUTE_EXIT_MARGIN), "fora da histerese");
		helper.succeed();
	}
}
