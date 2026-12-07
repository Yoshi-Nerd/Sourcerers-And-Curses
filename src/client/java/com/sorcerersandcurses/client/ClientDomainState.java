package com.sorcerersandcurses.client;

import com.sorcerersandcurses.logic.DomainLogic;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.net.DomainPayload;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

/**
 * Estado local das Expansões de Domínio ativas (para renderização 3D e HUD) e do anel 3D
 * da Barreira Simples. Arrays fixos primitivos: zero alocação por quadro.
 */
public final class ClientDomainState {
	public static final int MAX = DomainPayload.MAX_SYNCED;
	public static int count;
	public static final int[] ownerId = new int[MAX];
	public static final byte[] innate = new byte[MAX];
	public static final float[] x = new float[MAX];
	public static final float[] y = new float[MAX];
	public static final float[] z = new float[MAX];
	public static final float[] radius = new float[MAX];
	public static final int[] ticksLeft = new int[MAX];
	public static final byte[] clash = new byte[MAX];
	public static long receivedAtMs;

	// Anel 3D da Barreira Simples do jogador local
	public static boolean simpleActive;
	public static float simpleX, simpleY, simpleZ, simpleRadius;

	// Banner dramático no centro da tela ao detectar expansão de um domínio novo
	public static final Component[] DOMAIN_NAMES = new Component[Origins.INNATE_COUNT];
	private static final Component MAHITO_DOMAIN_NAME = Component.translatable("domain.sorcerers.mahito_boss");
	public static Component bannerTitle = Component.empty();
	public static int bannerColor = 0xFFC56BFF;
	public static long bannerUntilMs;
	private static int lastBannerOwner = Integer.MIN_VALUE;

	static {
		for (int i = 0; i < Origins.INNATE_COUNT; i++) {
			DOMAIN_NAMES[i] = Component.translatable("domain.sorcerers." + Origins.INNATE_KEYS[i]);
		}
	}

	private ClientDomainState() {}

	public static void apply(DomainPayload p) {
		long now = Util.getMillis();
		int prevCount = count;
		int n = Math.min(MAX, Math.max(0, p.count()));
		count = n;
		for (int i = 0; i < n; i++) {
			ownerId[i] = p.ownerId()[i];
			innate[i] = p.innate()[i];
			x[i] = p.x()[i];
			y[i] = p.y()[i];
			z[i] = p.z()[i];
			radius[i] = p.radius()[i];
			ticksLeft[i] = p.ticksLeft()[i];
			clash[i] = p.clash()[i];
		}
		receivedAtMs = now;
		simpleActive = p.simpleActive();
		simpleX = p.simpleX();
		simpleY = p.simpleY();
		simpleZ = p.simpleZ();
		simpleRadius = p.simpleRadius();

		// Dispara banner dramático quando um novo domínio entra em cena.
		if (n > prevCount && n > 0) {
			int newest = n - 1;
			if (ownerId[newest] != lastBannerOwner || now > bannerUntilMs) {
				lastBannerOwner = ownerId[newest];
				byte fam = innate[newest];
				bannerTitle = fam == DomainLogic.BOSS_DOMAIN_MAHITO ? MAHITO_DOMAIN_NAME
						: (Origins.hasInnate(fam) ? DOMAIN_NAMES[fam] : Component.translatable("technique.sorcerers.domain_expansion"));
				bannerColor = DomainLogic.color(fam);
				bannerUntilMs = now + 2600L;
				net.minecraft.client.player.LocalPlayer self = net.minecraft.client.Minecraft.getInstance().player;
				if (self != null && ownerId[newest] == self.getId()) {
					CombatExtras.startDomainCinematic(bannerTitle, bannerColor);
				}
			}
		} else if (n == 0) {
			lastBannerOwner = Integer.MIN_VALUE;
		}
	}

	/** Retorna o índice do domínio em que a posição (px, py, pz) está inserida, ou -1. */
	public static int domainContaining(double px, double py, double pz) {
		for (int i = 0; i < count; i++) {
			double dx = px - x[i];
			double dy = py - y[i];
			double dz = pz - z[i];
			double r = radius[i];
			if (dx * dx + dy * dy + dz * dz <= r * r) {
				return i;
			}
		}
		return -1;
	}

	/** Segundos restantes aproximados do domínio {@code i} (interpolados em ms desde o último pacote). */
	public static float secondsLeft(int i) {
		if (i < 0 || i >= count) {
			return 0f;
		}
		float elapsed = (Util.getMillis() - receivedAtMs) / 1000f;
		return Math.max(0f, ticksLeft[i] / 20f - elapsed);
	}

	public static void clear() {
		count = 0;
		simpleActive = false;
		bannerUntilMs = 0L;
		lastBannerOwner = Integer.MIN_VALUE;
	}
}
