package com.sorcerersandcurses.client;

import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;

/**
 * Lock-on (botão do meio): a câmera acompanha um alvo para o combate ficar mais dinâmico.
 *
 * A busca só roda ao apertar a tecla. A mira é ajustada a cada quadro com interpolação exponencial;
 * a trava solta se o alvo morrer, sumir ou passar de 32 blocos. O alvo brilha (mixin em
 * Minecraft.shouldEntityAppearGlowing).
 */
public final class LockOn {
	private static final double SEARCH_RANGE = 24.0;
	private static final double MAX_RANGE_SQ = 32.0 * 32.0;
	/** Só alvos dentro de ~40° do centro da tela (cos 40° ≈ 0,77). */
	private static final double MIN_DOT = 0.77;
	/** Velocidade da interpolação da câmera (por segundo). */
	private static final float SMOOTHING = 14f;

	private static LivingEntity target;
	private static long lastFrameNanos;

	private LockOn() {}

	public static LivingEntity target() {
		return target;
	}

	public static boolean isTarget(Entity entity) {
		return target != null && entity == target;
	}

	public static void clear() {
		target = null;
	}

	/** Botão apertado: trava no alvo mais perto do centro da tela, ou solta se já estiver travado. */
	public static void toggle(Minecraft client, LocalPlayer player) {
		if (target != null) {
			target = null;
			return;
		}
		double lookX = -Mth.sin(player.getYRot() * Mth.DEG_TO_RAD) * Mth.cos(player.getXRot() * Mth.DEG_TO_RAD);
		double lookY = -Mth.sin(player.getXRot() * Mth.DEG_TO_RAD);
		double lookZ = Mth.cos(player.getYRot() * Mth.DEG_TO_RAD) * Mth.cos(player.getXRot() * Mth.DEG_TO_RAD);
		double ex = player.getX();
		double ey = player.getEyeY();
		double ez = player.getZ();
		AABB box = player.getBoundingBox().inflate(SEARCH_RANGE);
		List<LivingEntity> found = player.level().getEntitiesOfClass(LivingEntity.class, box,
				e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand) && !e.isInvisible());
		LivingEntity best = null;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0, n = found.size(); i < n; i++) {
			LivingEntity e = found.get(i);
			double dx = e.getX() - ex;
			double dy = e.getY(0.5) - ey;
			double dz = e.getZ() - ez;
			double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (dist < 1e-3 || dist > SEARCH_RANGE) {
				continue;
			}
			double dot = (dx * lookX + dy * lookY + dz * lookZ) / dist;
			if (dot < MIN_DOT || !player.hasLineOfSight(e)) {
				continue;
			}
			// Prioriza o que está mais no centro; a distância desempata.
			double score = (1.0 - dot) * 40.0 + dist * 0.05;
			if (score < bestScore) {
				bestScore = score;
				best = e;
			}
		}
		target = best;
		lastFrameNanos = Util.getNanos();
	}

	/** Por tick: solta a trava quando o alvo deixa de valer. */
	public static void tick(LocalPlayer player) {
		LivingEntity t = target;
		if (t == null) {
			return;
		}
		if (!player.isAlive() || !t.isAlive() || t.isRemoved() || t.level() != player.level()
				|| t.distanceToSqr(player) > MAX_RANGE_SQ) {
			target = null;
		}
	}

	/** Por quadro: gira a mira na direção do alvo com interpolação exponencial. */
	public static void onFrame() {
		LivingEntity t = target;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		long nowNanos = Util.getNanos();
		float dt = Math.min(0.1f, (nowNanos - lastFrameNanos) / 1.0e9f);
		lastFrameNanos = nowNanos;
		if (t == null || player == null || mc.isPaused()) {
			return;
		}
		float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
		double dx = Mth.lerp(partial, t.xo, t.getX()) - Mth.lerp(partial, player.xo, player.getX());
		double dy = Mth.lerp(partial, t.yo, t.getY()) + t.getBbHeight() * 0.6
				- (Mth.lerp(partial, player.yo, player.getY()) + player.getEyeHeight());
		double dz = Mth.lerp(partial, t.zo, t.getZ()) - Mth.lerp(partial, player.zo, player.getZ());
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		if (horizontal < 1e-4) {
			return;
		}
		float wantYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
		float wantPitch = Mth.clamp((float) -(Mth.atan2(dy, horizontal) * Mth.RAD_TO_DEG), -89f, 89f);
		float alpha = 1f - (float) Math.exp(-SMOOTHING * dt);
		float yaw = player.getYRot() + Mth.wrapDegrees(wantYaw - player.getYRot()) * alpha;
		float pitch = player.getXRot() + (wantPitch - player.getXRot()) * alpha;
		player.setYRot(yaw);
		player.setXRot(pitch);
		// Sem isto a interpolação entre ticks do vanilla puxaria a câmera de volta.
		player.yRotO = yaw;
		player.xRotO = pitch;
		player.setYHeadRot(yaw);
	}
}
