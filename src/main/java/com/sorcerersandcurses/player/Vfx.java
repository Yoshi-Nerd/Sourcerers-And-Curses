package com.sorcerersandcurses.player;

import com.sorcerersandcurses.net.VfxPayload;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Servidor: envia um {@link VfxPayload} a todos os jogadores a até 64 blocos. Um objeto por efeito, criado
 * só se alguém estiver no alcance. {@link #sent} conta envios (usado pelos GameTests).
 */
public final class Vfx {
	private static final double RANGE_SQ = 64.0 * 64.0;
	public static int sent;
	/** Contexto da técnica inata em execução (thread do servidor): família, habilidade e se o modelo já saiu. */
	private static int ctxFamily = -1;
	private static int ctxAbility;
	private static boolean ctxModelSent;
	public static int modelsSpawned;

	private Vfx() {}

	public static void send(ServerLevel level, byte kind, int family, int delay, double x, double y, double z,
			double dx, double dy, double dz, float scale) {
		VfxPayload payload = null;
		List<ServerPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			ServerPlayer p = players.get(i);
			if (p.distanceToSqr(x, y, z) > RANGE_SQ) {
				continue;
			}
			if (payload == null) {
				payload = new VfxPayload(kind, (byte) family, (byte) Math.max(0, Math.min(40, delay)), (float) x, (float) y,
						(float) z, (float) dx, (float) dy, (float) dz, scale);
			}
			ServerPlayNetworking.send(p, payload);
			sent++;
		}
	}

	/** Abre o contexto de uma técnica inata; devolve o anterior empacotado para {@link #end}. */
	public static int begin(int family, int ability) {
		int prev = ctxFamily < 0 ? -1 : (ctxFamily << 8) | (ctxAbility << 1) | (ctxModelSent ? 1 : 0);
		ctxFamily = family;
		ctxAbility = ability;
		ctxModelSent = false;
		return prev;
	}

	public static void end(int prev) {
		if (prev < 0) {
			ctxFamily = -1;
			return;
		}
		ctxFamily = prev >> 8;
		ctxAbility = (prev >> 1) & 0x7F;
		ctxModelSent = (prev & 1) != 0;
	}

	/**
	 * Chamado a cada FxPayload: dentro de uma técnica inata, o efeito genérico (impacto, pulso) vira o golpe
	 * em camadas da família, e o primeiro efeito da conjuração traz o modelo GeckoLib da habilidade.
	 */
	public static void onFx(ServerLevel level, byte fxKind, double x, double y, double z) {
		if (ctxFamily < 0) {
			return;
		}
		if (fxKind < com.sorcerersandcurses.net.FxPayload.INNATE_FIRST && fxKind != com.sorcerersandcurses.net.FxPayload.SHAKE) {
			float scale = fxKind == com.sorcerersandcurses.net.FxPayload.IMPACT ? 1.2f : 1f;
			send(level, VfxPayload.TECH_HIT, ctxFamily, 0, x, y, z, 0, 1, 0, scale);
		}
		if (!ctxModelSent) {
			ctxModelSent = true;
			int model = com.sorcerersandcurses.logic.TechVisuals.model(ctxFamily, ctxAbility);
			if (model >= 0) {
				com.sorcerersandcurses.technique.GeoFxEntity.spawn(level, model, x, y, z, 0, 0, 0,
						com.sorcerersandcurses.logic.TechVisuals.life(model), 1f);
				modelsSpawned++;
			}
		}
	}

	/** Efeito na mão do conjurador (um pouco à frente dos olhos), na direção do olhar. */
	public static void atHands(ServerPlayer p, byte kind, int family, int delay, float scale) {
		Vec3 look = p.getLookAngle();
		send(p.serverLevel(), kind, family, delay, p.getX() + look.x * 0.55, p.getEyeY() - 0.35 + look.y * 0.4,
				p.getZ() + look.z * 0.55, look.x, look.y, look.z, scale);
	}

	/** Efeito no alvo, na direção de quem bateu para o alvo. */
	public static void onTarget(Entity attacker, Entity target, byte kind, int family, float scale) {
		double dx = target.getX() - attacker.getX();
		double dy = target.getY(0.5) - attacker.getEyeY();
		double dz = target.getZ() - attacker.getZ();
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-4) {
			dx = 0;
			dy = 0;
			dz = 1;
			len = 1;
		}
		send((ServerLevel) target.level(), kind, family, 0, target.getX(), target.getY(0.55), target.getZ(),
				dx / len, dy / len, dz / len, scale);
	}

	/** Efeito centrado no corpo do jogador (Domínio, esquiva, vitória). */
	public static void onBody(ServerPlayer p, byte kind, int family, int delay, float scale) {
		send(p.serverLevel(), kind, family, delay, p.getX(), p.getY(), p.getZ(), 0, 1, 0, scale);
	}
}
