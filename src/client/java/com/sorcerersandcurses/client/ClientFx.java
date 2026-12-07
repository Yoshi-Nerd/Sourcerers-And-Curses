package com.sorcerersandcurses.client;

import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

/** Partículas e sons das técnicas, montados no cliente a partir de um único pacote por efeito. */
public final class ClientFx {
	private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.45f, 0.72f, 1f), 1.2f);
	private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.85f, 0.05f, 0.1f), 1.6f);
	private static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.05f, 0.02f, 0.04f), 1.8f);
	/** Aura do reforço: azul clara; no Grau 4, avermelhada (pouco domínio da energia). */
	private static final DustParticleOptions AURA_BLUE = new DustParticleOptions(new Vector3f(0.55f, 0.82f, 1f), 0.7f);
	private static final DustParticleOptions AURA_RED = new DustParticleOptions(new Vector3f(1f, 0.35f, 0.32f), 0.7f);
	private static final DustParticleOptions FP_WISP_BLUE = new DustParticleOptions(new Vector3f(0.5f, 0.8f, 1f), 0.45f);
	private static final DustParticleOptions FP_WISP_RED = new DustParticleOptions(new Vector3f(1f, 0.32f, 0.28f), 0.45f);
	private static final DustParticleOptions FP_HAND_BLUE = new DustParticleOptions(new Vector3f(0.45f, 0.78f, 1f), 0.3f);
	private static final DustParticleOptions FP_HAND_RED = new DustParticleOptions(new Vector3f(1f, 0.38f, 0.3f), 0.3f);
	private static final DustParticleOptions AURA_PURPLE = new DustParticleOptions(new Vector3f(0.7f, 0.4f, 1f), 0.7f);
	private static final DustParticleOptions FP_WISP_PURPLE = new DustParticleOptions(new Vector3f(0.68f, 0.38f, 1f), 0.45f);
	private static final DustParticleOptions FP_HAND_PURPLE = new DustParticleOptions(new Vector3f(0.72f, 0.42f, 1f), 0.3f);
	/** Por tom de AuraRender (azul, vermelho, roxo). */
	private static final DustParticleOptions[] AURA_TONE = {AURA_BLUE, AURA_RED, AURA_PURPLE};
	private static final DustParticleOptions[] FP_WISP_TONE = {FP_WISP_BLUE, FP_WISP_RED, FP_WISP_PURPLE};
	private static final DustParticleOptions[] FP_HAND_TONE = {FP_HAND_BLUE, FP_HAND_RED, FP_HAND_PURPLE};
	private static final DustParticleOptions FIST_GLOW = new DustParticleOptions(new Vector3f(0.35f, 0.65f, 1f), 0.55f);
	private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1f, 0.8f, 0.35f), 1.4f);
	/** Partículas sutis em criaturas hostis de Grau 2, Grau 1 e Especial/Semi-Especial. */
	private static final DustParticleOptions MOB_G2 = new DustParticleOptions(new Vector3f(0.42f, 0.85f, 0.52f), 0.7f);
	private static final DustParticleOptions MOB_G1 = new DustParticleOptions(new Vector3f(1f, 0.76f, 0.25f), 0.9f);
	private static final DustParticleOptions MOB_SPECIAL = new DustParticleOptions(new Vector3f(0.95f, 0.22f, 0.35f), 1.05f);
	/** Feixes de partículas para áreas marcadas (história dourado, Mission Board ciano) e Talismã violeta. */
	private static final DustParticleOptions BEACON_STORY = new DustParticleOptions(new Vector3f(1f, 0.82f, 0.30f), 1.35f);
	private static final DustParticleOptions BEACON_BOARD = new DustParticleOptions(new Vector3f(0.48f, 0.86f, 1f), 1.35f);
	private static final DustParticleOptions TALISMAN_VIOLET = new DustParticleOptions(new Vector3f(0.72f, 0.38f, 1f), 0.95f);
	/** Fiapos verde-dourados sutis em primeira pessoa durante a Técnica Reversa. */
	private static final DustParticleOptions FP_RCT_WISP = new DustParticleOptions(new Vector3f(0.45f, 0.98f, 0.68f), 0.42f);
	private static final DustParticleOptions FP_RCT_HAND = new DustParticleOptions(new Vector3f(0.85f, 1.0f, 0.62f), 0.30f);

	private ClientFx() {}

	public static void play(FxPayload p) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		double x = p.x();
		double y = p.y();
		double z = p.z();
		com.sorcerersandcurses.client.vfx.VfxRenderer.fromFx(p.kind(), x, y, z);
		switch (p.kind()) {
			case FxPayload.PULSE_CAST -> sound(level, x, y, z, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5f, 1.7f);
			case FxPayload.PULSE_HIT -> {
				burst(level, BLUE, x, y, z, 10, 0.35);
				burst(level, ParticleTypes.ENCHANTED_HIT, x, y, z, 5, 0.3);
				sound(level, x, y, z, SoundEvents.AMETHYST_BLOCK_BREAK, 0.8f, 1.4f);
			}
			case FxPayload.IMPACT -> {
				// Impacto Ressonante (super crítico): clarão duplo, onda sônica, dois anéis de choque,
				// espiral de faíscas pretas e vermelhas, estalo e trovão agudo.
				level.addParticle(ParticleTypes.FLASH, x, y, z, 0, 0, 0);
				level.addParticle(ParticleTypes.FLASH, x, y + 0.2, z, 0, 0, 0);
				level.addParticle(ParticleTypes.SONIC_BOOM, x, y, z, 0, 0, 0);
				level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 0, 0, 0);
				shockRing(level, RED, x, y, z, 28, 0.55);
				shockRing(level, BLACK, x, y - 0.3, z, 28, 0.4);
				spiral(level, x, y, z);
				burst(level, ParticleTypes.CRIT, x, y, z, 24, 0.9);
				burst(level, ParticleTypes.ENCHANTED_HIT, x, y, z, 16, 0.8);
				sound(level, x, y, z, SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 1.8f);
				sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, 0.6f);
				sound(level, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.35f, 2.0f);
				sound(level, x, y, z, SoundEvents.ANVIL_LAND, 0.35f, 1.6f);
			}
			case FxPayload.DIVERGENT -> {
				level.addParticle(ParticleTypes.SWEEP_ATTACK, x, y, z, 0, 0, 0);
				burst(level, BLUE, x, y, z, 14, 0.5);
				sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.6f);
			}
			case FxPayload.DODGE -> {
				burst(level, ParticleTypes.CLOUD, x, y, z, 6, 0.3);
				sound(level, x, y, z, SoundEvents.PHANTOM_FLAP, 0.6f, 1.7f);
			}
			case FxPayload.FIST_PRIME -> {
				burst(level, BLUE, x, y, z, 8, 0.4);
				sound(level, x, y, z, SoundEvents.ENCHANTMENT_TABLE_USE, 0.7f, 1.5f);
			}
			case FxPayload.BLOCK_HIT -> {
				burst(level, ParticleTypes.CRIT, x, y, z, 6, 0.6);
				sound(level, x, y, z, SoundEvents.SHIELD_BLOCK, 0.8f, 1.3f);
			}
			case FxPayload.DASH_STRIKE -> {
				// Investida: estouro, anel de poeira dourada e estrondo grave.
				level.addParticle(ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
				ring(level, GOLD, x, y - 0.4, z, 18, 1.1);
				burst(level, ParticleTypes.CRIT, x, y, z, 14, 0.8);
				sound(level, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.6f);
				sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_STRONG, 1f, 0.7f);
			}
			case FxPayload.PARRY -> {
				// Aparada: clarão branco, faíscas e um "clang" metálico agudo.
				level.addParticle(ParticleTypes.FLASH, x, y, z, 0, 0, 0);
				shockRing(level, ParticleTypes.END_ROD, x, y, z, 16, 0.3);
				burst(level, ParticleTypes.ELECTRIC_SPARK, x, y, z, 18, 0.7);
				sound(level, x, y, z, SoundEvents.ANVIL_PLACE, 0.6f, 2.0f);
				sound(level, x, y, z, SoundEvents.BELL_BLOCK, 0.8f, 1.8f);
			}
			case FxPayload.PARRY_PUNISH -> {
				burst(level, ParticleTypes.ELECTRIC_SPARK, x, y, z, 14, 0.8);
				burst(level, RED, x, y, z, 12, 0.6);
				sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.5f);
			}
			case FxPayload.GUARD_BREAK -> {
				burst(level, ParticleTypes.CRIT, x, y, z, 16, 0.8);
				burst(level, ParticleTypes.SMOKE, x, y, z, 10, 0.6);
				sound(level, x, y, z, SoundEvents.SHIELD_BREAK, 1f, 0.8f);
			}
			case FxPayload.HEAVY_HIT -> {
				level.addParticle(ParticleTypes.SWEEP_ATTACK, x, y, z, 0, 0, 0);
				burst(level, ParticleTypes.CRIT, x, y, z, 10, 0.7);
				sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_STRONG, 1f, 0.6f);
			}
			case FxPayload.COMBO_FINISH -> {
				shockRing(level, GOLD, x, y, z, 20, 0.35);
				burst(level, ParticleTypes.ENCHANTED_HIT, x, y, z, 14, 0.8);
				sound(level, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f);
				sound(level, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 0.6f);
			}
			case FxPayload.SHAKE -> startShake(x);
			case FxPayload.FOCUS_LOST -> {
				burst(level, ParticleTypes.SMOKE, x, y, z, 8, 0.5);
				sound(level, x, y, z, SoundEvents.BEACON_DEACTIVATE, 0.5f, 1.8f);
			}
			default -> {
			}
		}
	}

	/**
	 * Por tick do cliente: aura do reforço e brilho do Punho Divergente preparado.
	 * Laço indexado pelos jogadores do mundo; o estado vem de um mapa de int (sem alocação).
	 */
	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer self = mc.player;
		if (level == null || self == null) {
			return;
		}
		long t = ClientSorcererState.clientTick;
		RandomSource r = level.random;
		if ((t & 3L) == 0 && ClientSorcererState.hasMobGrades()) {
			tickRareMobAuras(level, self, r);
		}
		if ((t & 3L) == 0) {
			tickAnchorBeacons(level, self, r);
		}
		if (self.isUsingItem() && self.getUseItem().is(com.sorcerersandcurses.item.SorcererItems.RETURN_TALISMAN)) {
			tickTalismanChannel(level, self, t);
		}
		// Fiapos sutis verde-dourados em primeira pessoa enquanto Técnica Reversa estiver ativa.
		if (ClientSorcererState.has(com.sorcerersandcurses.logic.EnergyLogic.STATE_RCT)
				&& mc.options.getCameraType().isFirstPerson() && (t & 1L) == 0) {
			firstPersonRct(level, self, r);
		}
		if (!ClientSorcererState.hasAnyEntityFlags()) {
			return;
		}
		boolean firstPerson = mc.options.getCameraType().isFirstPerson();
		List<AbstractClientPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			AbstractClientPlayer p = players.get(i);
			int flags = ClientSorcererState.entityFlags(p.getId());
			if (flags == 0 || p.isInvisible() || p.isSpectator()) {
				continue;
			}
			boolean isSelfFp = p == self && firstPerson;
			if ((flags & EntityFlagsPayload.REINFORCE) != 0 && (t & 1) == 0) {
				DustParticleOptions aura = AURA_TONE[AuraRender.tone(flags)];
				int count = isSelfFp ? 1 : 2;
				float maxY = isSelfFp ? 1.1f : p.getBbHeight();
				for (int k = 0; k < count; k++) {
					double a = r.nextDouble() * Math.PI * 2;
					double radius = 0.45 + r.nextDouble() * 0.15;
					level.addParticle(aura, p.getX() + Math.cos(a) * radius, p.getY() + r.nextDouble() * maxY,
							p.getZ() + Math.sin(a) * radius, 0, 0.04, 0);
				}
			}
			if (isSelfFp && (flags & EntityFlagsPayload.REINFORCE) != 0) {
				firstPersonAura(level, p, AuraRender.tone(flags), r);
			}
			if ((flags & EntityFlagsPayload.FIST) != 0) {
				fistGlow(level, p, isSelfFp, r);
			}
		}
	}

	/**
	 * Reforço em primeira pessoa: fiapos de energia entrando pelas bordas do campo de visão (perto da
	 * câmera, nunca no centro) e um brilho na mão. Poucas partículas por tick, e pequenas.
	 */
	private static void firstPersonAura(ClientLevel level, AbstractClientPlayer p, int tone, RandomSource r) {
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		float pitch = p.getXRot() * Mth.DEG_TO_RAD;
		double fx = -Mth.sin(yaw) * Mth.cos(pitch);
		double fy = -Mth.sin(pitch);
		double fz = Mth.cos(yaw) * Mth.cos(pitch);
		double rx = -Mth.cos(yaw);
		double rz = -Mth.sin(yaw);
		// "Cima" da câmera = direita × frente.
		double ux = -rz * fy;
		double uy = rz * fx - rx * fz;
		double uz = rx * fy;
		DustParticleOptions wisp = FP_WISP_TONE[tone];
		double ex = p.getX();
		double ey = p.getEyeY();
		double ez = p.getZ();
		for (int k = 0; k < 2; k++) {
			double side = r.nextBoolean() ? 1 : -1;
			double lat = side * (0.55 + r.nextDouble() * 0.35);
			double up = (r.nextDouble() - 0.5) * 0.9;
			double fwd = 0.8 + r.nextDouble() * 0.5;
			double x = ex + fx * fwd + rx * lat + ux * up;
			double y = ey + fy * fwd + uy * up - 0.1;
			double z = ez + fz * fwd + rz * lat + uz * up;
			// Sobe e puxa de leve para fora da tela, como a energia escorrendo.
			level.addParticle(wisp, x, y, z, rx * lat * 0.03, 0.035 + r.nextDouble() * 0.02, rz * lat * 0.03);
		}
		double hx = ex + fx * 0.55 + rx * 0.32;
		double hy = ey + fy * 0.55 - 0.32;
		double hz = ez + fz * 0.55 + rz * 0.32;
		level.addParticle(FP_HAND_TONE[tone], hx + (r.nextDouble() - 0.5) * 0.16,
				hy + (r.nextDouble() - 0.5) * 0.12, hz + (r.nextDouble() - 0.5) * 0.16, 0, 0.025, 0);
	}

	private static void firstPersonRct(ClientLevel level, LocalPlayer p, RandomSource r) {
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		float pitch = p.getXRot() * Mth.DEG_TO_RAD;
		double fx = -Mth.sin(yaw) * Mth.cos(pitch);
		double fy = -Mth.sin(pitch);
		double fz = Mth.cos(yaw) * Mth.cos(pitch);
		double rx = -Mth.cos(yaw);
		double rz = -Mth.sin(yaw);
		double ex = p.getX();
		double ey = p.getEyeY();
		double ez = p.getZ();
		double side = r.nextBoolean() ? 1 : -1;
		double lat = side * (0.52 + r.nextDouble() * 0.28);
		double fwd = 0.78 + r.nextDouble() * 0.35;
		level.addParticle(FP_RCT_WISP, ex + fx * fwd + rx * lat, ey + fy * fwd + (r.nextDouble() - 0.5) * 0.6,
				ez + fz * fwd + rz * lat, 0, 0.04, 0);
		double hx = ex + fx * 0.55 + rx * 0.30;
		double hy = ey + fy * 0.55 - 0.30;
		double hz = ez + fz * 0.55 + rz * 0.30;
		level.addParticle(FP_RCT_HAND, hx + (r.nextDouble() - 0.5) * 0.14,
				hy + (r.nextDouble() - 0.5) * 0.12, hz + (r.nextDouble() - 0.5) * 0.14, 0, 0.03, 0);
	}

	/** Partículas sutis em mobs Grau 2+ perto do jogador (<=32 blocos), usando fastIterable sem alocar. */
	private static void tickRareMobAuras(ClientLevel level, LocalPlayer self, RandomSource r) {
		for (it.unimi.dsi.fastutil.ints.Int2ByteMap.Entry e : ClientSorcererState.mobGradeEntries()) {
			byte g = e.getByteValue();
			if (g < com.sorcerersandcurses.logic.Grade.GRADE_2) {
				continue;
			}
			net.minecraft.world.entity.Entity mob = level.getEntity(e.getIntKey());
			if (mob == null || !mob.isAlive() || mob.isInvisible() || mob.distanceToSqr(self) > 1024.0) {
				continue;
			}
			DustParticleOptions opt = g == com.sorcerersandcurses.logic.Grade.GRADE_2 ? MOB_G2
					: (g == com.sorcerersandcurses.logic.Grade.GRADE_1 ? MOB_G1 : MOB_SPECIAL);
			int count = g >= com.sorcerersandcurses.logic.Grade.SEMI_SPECIAL ? 2 : 1;
			double rad = mob.getBbWidth() * 0.55;
			for (int k = 0; k < count; k++) {
				double a = r.nextDouble() * Math.PI * 2.0;
				double x = mob.getX() + Math.cos(a) * rad;
				double y = mob.getY() + r.nextDouble() * mob.getBbHeight();
				double z = mob.getZ() + Math.sin(a) * rad;
				level.addParticle(opt, x, y, z, 0, 0.03, 0);
			}
		}
	}

	/** Feixe vertical sutil de partículas nas áreas marcadas (<=64 blocos), ajudando a localizar entradas/saguões. */
	private static void tickAnchorBeacons(ClientLevel level, LocalPlayer self, RandomSource r) {
		if (ClientQuestState.isReachObjective()) {
			spawnAnchorBeacon(level, self, ClientQuestState.anchorX + 0.5, ClientQuestState.anchorY,
					ClientQuestState.anchorZ + 0.5, BEACON_STORY, r);
		}
		if (ClientBoardState.ready && ClientBoardState.active != com.sorcerersandcurses.logic.MissionBoard.NONE
				&& ClientBoardState.anchorSet) {
			spawnAnchorBeacon(level, self, ClientBoardState.anchorX + 0.5, ClientBoardState.anchorY,
					ClientBoardState.anchorZ + 0.5, BEACON_BOARD, r);
		}
	}

	private static void spawnAnchorBeacon(ClientLevel level, LocalPlayer self, double ax, double ay, double az,
			DustParticleOptions color, RandomSource r) {
		double dx = self.getX() - ax;
		double dz = self.getZ() - az;
		if (dx * dx + dz * dz > 64.0 * 64.0) {
			return;
		}
		for (int i = 0; i < 3; i++) {
			double h = 0.4 + r.nextDouble() * 14.0;
			double ox = (r.nextDouble() - 0.5) * 0.5;
			double oz = (r.nextDouble() - 0.5) * 0.5;
			level.addParticle(color, ax + ox, ay + h, az + oz, 0, 0.08, 0);
		}
		level.addParticle(ParticleTypes.END_ROD, ax, ay + 0.6 + r.nextDouble() * 3.0, az, 0, 0.06, 0);
	}

	/** Espiral crescente de partículas violetas + som de carregamento ao segurar o Talismã de Retorno. */
	private static void tickTalismanChannel(ClientLevel level, LocalPlayer self, long t) {
		int total = com.sorcerersandcurses.item.ReturnTalismanItem.USE_TICKS;
		int used = Math.max(0, total - self.getUseItemRemainingTicks());
		float progress = Mth.clamp(used / (float) total, 0f, 1f);
		double radius = 1.05 - progress * 0.5;
		double baseAngle = t * 0.42;
		for (int k = 0; k < 2; k++) {
			double a = baseAngle + k * Math.PI;
			double x = self.getX() + Math.cos(a) * radius;
			double y = self.getY() + 0.25 + progress * 1.45;
			double z = self.getZ() + Math.sin(a) * radius;
			level.addParticle(TALISMAN_VIOLET, x, y, z, 0, 0.05, 0);
		}
		if (used % 10 == 0) {
			level.playLocalSound(self.getX(), self.getY(), self.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
					SoundSource.PLAYERS, 0.45f, 0.85f + progress * 0.75f, false);
		}
	}

	/** Partículas azuis na mão direita enquanto o Punho Divergente estiver preparado. */
	private static void fistGlow(ClientLevel level, AbstractClientPlayer p, boolean firstPerson, RandomSource r) {
		double hx;
		double hy;
		double hz;
		if (firstPerson) {
			// Diante da câmera, embaixo à direita, onde a mão aparece em primeira pessoa.
			float yaw = p.getYRot() * Mth.DEG_TO_RAD;
			float pitch = p.getXRot() * Mth.DEG_TO_RAD;
			double fx = -Mth.sin(yaw) * Mth.cos(pitch);
			double fy = -Mth.sin(pitch);
			double fz = Mth.cos(yaw) * Mth.cos(pitch);
			double rx = -Mth.cos(yaw);
			double rz = -Mth.sin(yaw);
			hx = p.getX() + fx * 0.55 + rx * 0.32;
			hy = p.getEyeY() + fy * 0.55 - 0.32;
			hz = p.getZ() + fz * 0.55 + rz * 0.32;
		} else {
			float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
			double fx = -Mth.sin(yaw);
			double fz = Mth.cos(yaw);
			double rx = -Mth.cos(yaw);
			double rz = -Mth.sin(yaw);
			hx = p.getX() + rx * 0.38 + fx * 0.1;
			hy = p.getY() + p.getBbHeight() * 0.42;
			hz = p.getZ() + rz * 0.38 + fz * 0.1;
		}
		for (int k = 0; k < 2; k++) {
			level.addParticle(FIST_GLOW, hx + (r.nextDouble() - 0.5) * 0.12, hy + (r.nextDouble() - 0.5) * 0.12,
					hz + (r.nextDouble() - 0.5) * 0.12, 0, 0.02, 0);
		}
	}

	// ---------- Tremor de câmera ----------
	// Fase 6B: até 4 tremores somados (pool fixo), duração cresce com a intensidade e tudo é
	// multiplicado pela opção de Tremor do cliente (0% desliga).
	private static final int SHAKES = 4;
	private static final long[] shakeStart = new long[SHAKES];
	private static final float[] shakeIntensity = new float[SHAKES];
	private static final long[] shakeMs = new long[SHAKES];

	/** Tremor disparado pelo próprio cliente (tabela de {@link ClientImpact}). */
	public static void shake(double intensity) {
		startShake(intensity);
	}

	private static void startShake(double intensity) {
		float k = (float) intensity * ClientConfig.shake / 100f;
		if (k <= 0f) {
			return;
		}
		long now = Util.getMillis();
		// Ocupa a vaga livre ou a mais fraca.
		int slot = 0;
		float weakest = Float.MAX_VALUE;
		for (int i = 0; i < SHAKES; i++) {
			float left = remaining(i, now);
			if (left < weakest) {
				weakest = left;
				slot = i;
			}
		}
		shakeStart[slot] = now;
		shakeIntensity[slot] = k;
		shakeMs[slot] = Math.min(520L, 200L + (long) (intensity * 70.0));
	}

	private static float remaining(int i, long now) {
		long dt = now - shakeStart[i];
		if (shakeIntensity[i] <= 0f || dt >= shakeMs[i]) {
			return 0f;
		}
		float t = dt / (float) shakeMs[i];
		return shakeIntensity[i] * (1f - t) * (1f - t);
	}

	public static boolean shaking() {
		return shakeAmount() > 0f;
	}

	private static float shakeAmount() {
		long now = Util.getMillis();
		float sum = 0f;
		for (int i = 0; i < SHAKES; i++) {
			sum += remaining(i, now);
		}
		return Math.min(sum, 6f);
	}

	public static float shakeYaw() {
		return Mth.sin(Util.getMillis() * 0.09f) * shakeAmount();
	}

	public static float shakePitch() {
		return Mth.cos(Util.getMillis() * 0.11f) * shakeAmount();
	}

	/** Anel que se expande na horizontal (onda de choque). */
	private static void shockRing(ClientLevel level, ParticleOptions particle, double x, double y, double z, int count, double speed) {
		count = ClientConfig.particleCount(count, 4);
		for (int i = 0; i < count; i++) {
			double a = i * (Math.PI * 2 / count);
			level.addParticle(particle, x, y, z, Math.cos(a) * speed, 0.01, Math.sin(a) * speed);
		}
	}

	/** Espiral subindo de faíscas pretas e vermelhas. */
	private static void spiral(ClientLevel level, double x, double y, double z) {
		for (int i = 0; i < 24; i++) {
			double a = i * 0.55;
			double r = 0.25 + i * 0.03;
			level.addParticle((i & 1) == 0 ? RED : BLACK, x + Math.cos(a) * r, y - 0.5 + i * 0.05, z + Math.sin(a) * r,
					Math.cos(a) * 0.15, 0.05, Math.sin(a) * 0.15);
		}
	}

	private static void ring(ClientLevel level, ParticleOptions particle, double x, double y, double z, int count, double radius) {
		count = ClientConfig.particleCount(count, 4);
		for (int i = 0; i < count; i++) {
			double a = i * (Math.PI * 2 / count);
			double cx = Math.cos(a);
			double cz = Math.sin(a);
			level.addParticle(particle, x + cx * radius * 0.3, y, z + cz * radius * 0.3, cx * 0.25, 0.02, cz * 0.25);
		}
	}

	private static void burst(ClientLevel level, ParticleOptions particle, double x, double y, double z, int count, double spread) {
		count = ClientConfig.particleCount(count, 1);
		RandomSource r = level.random;
		for (int i = 0; i < count; i++) {
			level.addParticle(particle, x + (r.nextDouble() - 0.5) * spread, y + (r.nextDouble() - 0.5) * spread,
					z + (r.nextDouble() - 0.5) * spread, (r.nextDouble() - 0.5) * 0.3, (r.nextDouble() - 0.5) * 0.3,
					(r.nextDouble() - 0.5) * 0.3);
		}
	}

	private static void sound(ClientLevel level, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
		level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, volume, pitch, false);
	}
}
