package com.sorcerersandcurses.client;

import com.sorcerersandcurses.net.CurtainPayload;

/** Estado cliente do Evento de Véu/Cortina (Curtain) renderizado em {@link DomainRenderer}. */
public final class ClientCurtainState {
	public static boolean active;
	public static float x, y, z, radius;

	private ClientCurtainState() {}

	public static void apply(CurtainPayload p) {
		active = p.active();
		x = p.x();
		y = p.y();
		z = p.z();
		radius = p.radius();
	}

	public static void clear() {
		active = false;
	}
}
