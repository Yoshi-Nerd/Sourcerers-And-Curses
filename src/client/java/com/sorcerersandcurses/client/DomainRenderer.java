package com.sorcerersandcurses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcerersandcurses.logic.DomainLogic;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Quests;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Fase 6.5 (Bloco B): renderização 100% no cliente das Expansões de Domínio (cúpula translúcida
 * temática + anel luminoso na base, zero blocos modificados) e do anel 3D da Barreira Simples.
 * Pré-calcula seno/cosseno em tabelas estáticas: zero alocação por quadro.
 */
public final class DomainRenderer {
	private static final int LON = 18;
	private static final int LAT = 8;
	private static final int RING_SEGS = 32;

	private static final float[] COS_LON = new float[LON + 1];
	private static final float[] SIN_LON = new float[LON + 1];
	private static final float[] COS_LAT = new float[LAT + 1];
	private static final float[] SIN_LAT = new float[LAT + 1];
	private static final float[] COS_RING = new float[RING_SEGS + 1];
	private static final float[] SIN_RING = new float[RING_SEGS + 1];

	static {
		for (int i = 0; i <= LON; i++) {
			double a = (i / (double) LON) * Math.PI * 2.0;
			COS_LON[i] = (float) Math.cos(a);
			SIN_LON[i] = (float) Math.sin(a);
		}
		for (int j = 0; j <= LAT; j++) {
			// Hemisfério completo de -0,25*PI a +0,5*PI para cobrir terreno irregular.
			double phi = -Math.PI * 0.20 + (j / (double) LAT) * (Math.PI * 0.70);
			COS_LAT[j] = (float) Math.cos(phi);
			SIN_LAT[j] = (float) Math.sin(phi);
		}
		for (int i = 0; i <= RING_SEGS; i++) {
			double a = (i / (double) RING_SEGS) * Math.PI * 2.0;
			COS_RING[i] = (float) Math.cos(a);
			SIN_RING[i] = (float) Math.sin(a);
		}
	}

	private DomainRenderer() {}

	public static void render(WorldRenderContext context) {
		boolean hasBoardAnchor = ClientBoardState.ready && ClientBoardState.active != MissionBoard.NONE && ClientBoardState.anchorSet;
		boolean hasBarrierRing = hasBoardAnchor
				&& ClientBoardState.type[ClientBoardState.active] == MissionBoard.BARRIER_HOLD
				&& ClientBoardState.stage == 1;
		boolean hasStoryAnchor = ClientQuestState.quest != Quests.NONE && ClientQuestState.anchorSet;
		boolean hasCurtain = ClientCurtainState.active;
		if (ClientDomainState.count <= 0 && !ClientDomainState.simpleActive && !hasBoardAnchor && !hasStoryAnchor && !hasCurtain) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack pose = context.matrixStack();
		if (mc.level == null || mc.player == null || pose == null) {
			return;
		}
		Camera camera = context.camera();
		Vec3 cam = camera.getPosition();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		long now = Util.getMillis();

		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.depthMask(false);
		VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());

		// 1. Expansões de Domínio ativas (esfera translúcida + anel luminoso na base)
		for (int d = 0; d < ClientDomainState.count; d++) {
			int col = DomainLogic.color(ClientDomainState.innate[d]);
			boolean clash = ClientDomainState.clash[d] != 0;
			int r = (col >> 16) & 0xFF;
			int g = (col >> 8) & 0xFF;
			int b = col & 0xFF;
			if (clash && ((now / 150) & 1) == 0) {
				r = Math.min(255, r + 55);
				g = Math.min(255, g + 30);
				b = Math.min(255, b + 55);
			}
			float rad = ClientDomainState.radius[d];
			double dx = ClientDomainState.x[d] - cam.x;
			double dy = ClientDomainState.y[d] - cam.y;
			double dz = ClientDomainState.z[d] - cam.z;

			pose.pushPose();
			pose.translate(dx, dy, dz);
			Matrix4f mat = pose.last().pose();
			// Casca translúcida escura + tinta da família
			drawDome(vc, mat, rad, r / 3, g / 3, b / 3, 72);
			// Anel luminoso de borda no chão
			drawGroundRing(vc, mat, rad, 0.35f, 0.08f, r, g, b, 195);
			pose.popPose();
		}

		// 2. Barreira Simples do jogador local (anel ciano nítido no chão marcando o limite exato)
		if (ClientDomainState.simpleActive) {
			float pulse = 0.85f + 0.15f * Mth.sin(now / 160f);
			int alpha = Math.round(210 * pulse);
			pose.pushPose();
			pose.translate(ClientDomainState.simpleX - cam.x, ClientDomainState.simpleY - cam.y, ClientDomainState.simpleZ - cam.z);
			Matrix4f mat = pose.last().pose();
			drawGroundRing(vc, mat, ClientDomainState.simpleRadius, 0.22f, 0.06f, 110, 224, 255, alpha);
			drawGroundRing(vc, mat, Math.max(0.5f, ClientDomainState.simpleRadius - 0.38f), 0.08f, 0.05f, 180, 245, 255, alpha / 2);
			pose.popPose();
		}

		// 3. Anel 3D da missão Defesa de Barreira (verde-ciano dentro do raio, vermelho-âmbar se sair!)
		if (hasBarrierRing) {
			double ax = ClientBoardState.anchorX + 0.5;
			double ay = ClientBoardState.anchorY + 0.08;
			double az = ClientBoardState.anchorZ + 0.5;
			double pdx = mc.player.getX() - ax;
			double pdz = mc.player.getZ() - az;
			double r = MissionBoard.BARRIER_RADIUS;
			boolean inside = pdx * pdx + pdz * pdz <= r * r
					&& Math.abs(mc.player.getY() - ClientBoardState.anchorY) <= Quests.ANCHOR_HEIGHT;
			float pulse = 0.78f + 0.22f * Mth.sin(now / (inside ? 220f : 110f));
			int cr = inside ? 76 : 255;
			int cg = inside ? 230 : 107;
			int cb = inside ? 184 : 74;
			int alpha = Math.round(215 * pulse);
			pose.pushPose();
			pose.translate(ax - cam.x, ay - cam.y, az - cam.z);
			Matrix4f mat = pose.last().pose();
			drawGroundRing(vc, mat, (float) r, 0.36f, 0.06f, cr, cg, cb, alpha);
			drawGroundRing(vc, mat, (float) r - 0.55f, 0.12f, 0.05f, cr, cg, cb, alpha / 2);
			pose.popPose();
		}

		// 4. Feixe vertical translúcido discreto nas âncoras marcadas (≤ 128 blocos)
		if (hasStoryAnchor) {
			double ax = ClientQuestState.anchorX + 0.5;
			double az = ClientQuestState.anchorZ + 0.5;
			double dx = ax - cam.x, dz = az - cam.z;
			if (dx * dx + dz * dz <= 128.0 * 128.0) {
				pose.pushPose();
				pose.translate(dx, ClientQuestState.anchorY - cam.y, dz);
				drawBeaconPillar(vc, pose.last().pose(), 0.28f, 26f, 255, 208, 88, 72);
				pose.popPose();
			}
		}
		if (hasBoardAnchor && !hasBarrierRing) {
			double ax = ClientBoardState.anchorX + 0.5;
			double az = ClientBoardState.anchorZ + 0.5;
			double dx = ax - cam.x, dz = az - cam.z;
			if (dx * dx + dz * dz <= 128.0 * 128.0) {
				pose.pushPose();
				pose.translate(dx, ClientBoardState.anchorY - cam.y, dz);
				drawBeaconPillar(vc, pose.last().pose(), 0.28f, 26f, 110, 220, 255, 72);
				pose.popPose();
			}
		}

		// 5. Véu / Cortina (Curtain) — cúpula negra translúcida sobre o quarteirão do evento
		if (hasCurtain) {
			pose.pushPose();
			pose.translate(ClientCurtainState.x - cam.x, ClientCurtainState.y - cam.y, ClientCurtainState.z - cam.z);
			Matrix4f mat = pose.last().pose();
			drawDome(vc, mat, ClientCurtainState.radius, 8, 6, 14, 148);
			float pulse = 0.78f + 0.22f * Mth.sin(now / 180f);
			drawGroundRing(vc, mat, ClientCurtainState.radius, 0.45f, 0.08f, 210, 62, 110, Math.round(190 * pulse));
			pose.popPose();
		}

		buffers.endBatch(RenderType.debugQuads());
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
	}

	private static void drawDome(VertexConsumer vc, Matrix4f mat, float radius, int r, int g, int b, int a) {
		for (int j = 0; j < LAT; j++) {
			float y0 = radius * SIN_LAT[j];
			float y1 = radius * SIN_LAT[j + 1];
			float r0 = radius * COS_LAT[j];
			float r1 = radius * COS_LAT[j + 1];
			for (int i = 0; i < LON; i++) {
				float x00 = r0 * COS_LON[i], z00 = r0 * SIN_LON[i];
				float x01 = r0 * COS_LON[i + 1], z01 = r0 * SIN_LON[i + 1];
				float x10 = r1 * COS_LON[i], z10 = r1 * SIN_LON[i];
				float x11 = r1 * COS_LON[i + 1], z11 = r1 * SIN_LON[i + 1];
				vc.addVertex(mat, x00, y0, z00).setColor(r, g, b, a);
				vc.addVertex(mat, x01, y0, z01).setColor(r, g, b, a);
				vc.addVertex(mat, x11, y1, z11).setColor(r, g, b, a);
				vc.addVertex(mat, x10, y1, z10).setColor(r, g, b, a);
			}
		}
	}

	private static void drawGroundRing(VertexConsumer vc, Matrix4f mat, float radius, float thickness, float yOff,
			int r, int g, int b, int a) {
		float inner = Math.max(0.1f, radius - thickness);
		for (int i = 0; i < RING_SEGS; i++) {
			float c0 = COS_RING[i], s0 = SIN_RING[i];
			float c1 = COS_RING[i + 1], s1 = SIN_RING[i + 1];
			vc.addVertex(mat, inner * c0, yOff, inner * s0).setColor(r, g, b, a);
			vc.addVertex(mat, radius * c0, yOff, radius * s0).setColor(r, g, b, a);
			vc.addVertex(mat, radius * c1, yOff, radius * s1).setColor(r, g, b, a);
			vc.addVertex(mat, inner * c1, yOff, inner * s1).setColor(r, g, b, a);
		}
	}

	private static void drawBeaconPillar(VertexConsumer vc, Matrix4f mat, float halfW, float height,
			int r, int g, int b, int a) {
		// 4 faces verticais translúcidas afinando em alpha no topo
		int topA = 0;
		vc.addVertex(mat, -halfW, 0f, -halfW).setColor(r, g, b, a);
		vc.addVertex(mat, halfW, 0f, -halfW).setColor(r, g, b, a);
		vc.addVertex(mat, halfW, height, -halfW).setColor(r, g, b, topA);
		vc.addVertex(mat, -halfW, height, -halfW).setColor(r, g, b, topA);

		vc.addVertex(mat, halfW, 0f, halfW).setColor(r, g, b, a);
		vc.addVertex(mat, -halfW, 0f, halfW).setColor(r, g, b, a);
		vc.addVertex(mat, -halfW, height, halfW).setColor(r, g, b, topA);
		vc.addVertex(mat, halfW, height, halfW).setColor(r, g, b, topA);

		vc.addVertex(mat, -halfW, 0f, halfW).setColor(r, g, b, a);
		vc.addVertex(mat, -halfW, 0f, -halfW).setColor(r, g, b, a);
		vc.addVertex(mat, -halfW, height, -halfW).setColor(r, g, b, topA);
		vc.addVertex(mat, -halfW, height, halfW).setColor(r, g, b, topA);

		vc.addVertex(mat, halfW, 0f, -halfW).setColor(r, g, b, a);
		vc.addVertex(mat, halfW, 0f, halfW).setColor(r, g, b, a);
		vc.addVertex(mat, halfW, height, halfW).setColor(r, g, b, topA);
		vc.addVertex(mat, halfW, height, -halfW).setColor(r, g, b, topA);
	}
}
