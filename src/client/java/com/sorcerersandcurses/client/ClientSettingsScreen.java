package com.sorcerersandcurses.client;

import com.mojang.brigadier.CommandDispatcher;
import com.sorcerersandcurses.client.gui.FlatButton;
import com.sorcerersandcurses.client.gui.Ui;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Opções do cliente (Fase 6B): estilo/escala da HUD, tremor, partículas, vinheta, flash e alerta de EA
 * baixa. Cada botão alterna o valor, salva {@link ClientConfig} e reconstrói os rótulos. Também registra o
 * comando de cliente {@code /schud} (alternar estilo, {@code atual}, {@code nova}, {@code opcoes}).
 */
public final class ClientSettingsScreen extends Screen {
	private static final int W = 240;
	private static final int ROW = 20;
	private static final int ROWS = 12;
	private final Screen parent;
	private int left;
	private int top;

	public ClientSettingsScreen(Screen parent) {
		super(Component.translatable("screen.sorcerers.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - (ROWS * ROW + 60)) / 2;
		int y = top + 34;
		row(y, Component.translatable("screen.sorcerers.settings.style",
				Component.translatable(ClientConfig.anime() ? "screen.sorcerers.settings.style_new" : "screen.sorcerers.settings.style_old")),
				() -> ClientConfig.hudStyle = ClientConfig.anime() ? ClientConfig.STYLE_CLASSIC : ClientConfig.STYLE_ANIME);
		y += ROW;
		row(y, Component.translatable("screen.sorcerers.settings.scale", ClientConfig.hudScale),
				() -> ClientConfig.hudScale = ClientConfig.next(ClientConfig.SCALE_STEPS, ClientConfig.hudScale));
		y += ROW;
		row(y, Component.translatable("screen.sorcerers.settings.shake", ClientConfig.shake),
				() -> ClientConfig.shake = ClientConfig.next(ClientConfig.SHAKE_STEPS, ClientConfig.shake));
		y += ROW;
		row(y, Component.translatable("screen.sorcerers.settings.particles", ClientConfig.particles),
				() -> ClientConfig.particles = ClientConfig.next(ClientConfig.PARTICLE_STEPS, ClientConfig.particles));
		y += ROW;
		row(y, Component.translatable("screen.sorcerers.settings.vfx", Component.translatable("screen.sorcerers.settings.vfx." + ClientConfig.vfx)),
				() -> ClientConfig.vfx = (ClientConfig.vfx + 1) % 3);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.vignette", ClientConfig.vignette), () -> ClientConfig.vignette = !ClientConfig.vignette);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.flash", ClientConfig.screenFlash), () -> ClientConfig.screenFlash = !ClientConfig.screenFlash);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.low_energy", ClientConfig.lowEnergyAlert),
				() -> ClientConfig.lowEnergyAlert = !ClientConfig.lowEnergyAlert);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.hitstop", ClientConfig.hitstop), () -> ClientConfig.hitstop = !ClientConfig.hitstop);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.auto_hide", ClientConfig.autoHide), () -> ClientConfig.autoHide = !ClientConfig.autoHide);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.colorblind", ClientConfig.colorblind), () -> ClientConfig.colorblind = !ClientConfig.colorblind);
		y += ROW;
		row(y, onOff("screen.sorcerers.settings.reduce_motion", ClientConfig.reduceMotion),
				() -> ClientConfig.reduceMotion = !ClientConfig.reduceMotion);
		y += ROW + 6;
		addRenderableWidget(new FlatButton(left + W / 2 - 40, y, 80, 16, Component.translatable("screen.sorcerers.clans.back"),
				Ui.CRIMSON, this::onClose));
	}

	private static Component onOff(String key, boolean on) {
		return Component.translatable(key, Component.translatable(on ? "options.on" : "options.off"));
	}

	private void row(int y, Component label, Runnable change) {
		addRenderableWidget(new FlatButton(left + 10, y, W - 20, 16, label, Ui.ACCENT, () -> {
			change.run();
			ClientConfig.save();
			rebuildWidgets();
		}));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		g.drawCenteredString(font, title, width / 2, top + 12, Ui.TEXT);
		Ui.scaledText(g, font, Component.translatable("screen.sorcerers.settings.preview"), left + 10, top + 24, 0.65f, Ui.TEXT_DIM, false);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
		// Sem desfoque no mundo: a HUD real fica visível atrás e serve de pré-visualização das opções.
		if (minecraft == null || minecraft.level == null) {
			super.renderBackground(g, mx, my, partial);
		}
		Ui.screenFrame(g, left, top, W, ROWS * ROW + 64, 28);
	}

	@Override
	public void onClose() {
		if (minecraft != null) {
			minecraft.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** {@code /schud}: alterna o estilo; {@code /schud atual|nova}; {@code /schud opcoes} abre esta tela. */
	public static void registerCommand(CommandDispatcher<FabricClientCommandSource> d) {
		d.register(ClientCommandManager.literal("schud")
				.executes(c -> setStyle(c.getSource(), ClientConfig.anime() ? ClientConfig.STYLE_CLASSIC : ClientConfig.STYLE_ANIME))
				.then(ClientCommandManager.literal("atual").executes(c -> setStyle(c.getSource(), ClientConfig.STYLE_CLASSIC)))
				.then(ClientCommandManager.literal("nova").executes(c -> setStyle(c.getSource(), ClientConfig.STYLE_ANIME)))
				.then(ClientCommandManager.literal("opcoes").executes(c -> {
					Minecraft mc = Minecraft.getInstance();
					// Adia um tick: o chat fecha depois de executar o comando.
					mc.tell(() -> mc.setScreen(new ClientSettingsScreen(null)));
					return 1;
				})));
	}

	private static int setStyle(FabricClientCommandSource src, int style) {
		ClientConfig.hudStyle = style;
		ClientConfig.save();
		src.sendFeedback(Component.translatable(style == ClientConfig.STYLE_ANIME
				? "message.sorcerers.hud_style_new" : "message.sorcerers.hud_style_old"));
		return 1;
	}
}
