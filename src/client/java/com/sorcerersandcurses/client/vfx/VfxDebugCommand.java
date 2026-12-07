package com.sorcerersandcurses.client.vfx;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sorcerersandcurses.client.SorcererAnimations;
import com.sorcerersandcurses.client.InnateFx;
import com.sorcerersandcurses.client.ClientFx;
import com.sorcerersandcurses.logic.AnimTiming;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.net.AnimPayload;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.net.VfxPayload;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Teste de VFX só no cliente (não muda nada no servidor): {@code /scvfx <efeito> [família]},
 * {@code /scvfx tecnica <id do FxPayload>}, {@code /scvfx camera} e {@code /scanim <animação>}.
 * O efeito nasce 3 blocos à frente da mira para dar para ver de fora.
 */
public final class VfxDebugCommand {
	public static final String[] KIND_NAMES = {"selo", "conjurar", "golpe_pesado", "kokusen", "divergente", "dominio", "esquiva",
			"vitoria", "fim_combo", "tecnica_familia"};

	private VfxDebugCommand() {}

	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		var vfx = ClientCommandManager.literal("scvfx").executes(c -> {
			c.getSource().sendFeedback(Component.translatable("message.sorcerers.vfx_help", String.join(", ", KIND_NAMES)));
			return 1;
		});
		vfx.then(ClientCommandManager.literal("camera").executes(c -> {
			LocalPlayer p = Minecraft.getInstance().player;
			if (p != null) {
				DomainCinematic.start(p.getX(), p.getY(), p.getZ());
			}
			return 1;
		}));
		vfx.then(ClientCommandManager.literal("tecnica")
				.then(ClientCommandManager.argument("fx", IntegerArgumentType.integer(0, FxPayload.WARN_FUGA)).executes(c -> {
					Vec3 at = ahead();
					if (at != null) {
						FxPayload p = new FxPayload((byte) IntegerArgumentType.getInteger(c, "fx"), (float) at.x, (float) at.y, (float) at.z);
						if (p.kind() >= FxPayload.INNATE_FIRST) {
							InnateFx.play(p);
						} else {
							ClientFx.play(p);
						}
					}
					return 1;
				})));
		vfx.then(ClientCommandManager.argument("efeito", StringArgumentType.word())
				.suggests((c, b) -> {
					for (String n : KIND_NAMES) {
						b.suggest(n);
					}
					return b.buildFuture();
				})
				.executes(c -> play(c.getSource(), StringArgumentType.getString(c, "efeito"), -1))
				.then(ClientCommandManager.argument("familia", IntegerArgumentType.integer(0, Origins.INNATE_COUNT - 1))
						.executes(c -> play(c.getSource(), StringArgumentType.getString(c, "efeito"),
								IntegerArgumentType.getInteger(c, "familia")))));
		d.register(vfx);

		d.register(ClientCommandManager.literal("scanim")
				.then(ClientCommandManager.argument("animacao", StringArgumentType.word())
						.suggests((c, b) -> {
							for (int i = 0; i < AnimTiming.ID_LIMIT; i++) {
								if (AnimTiming.valid(i)) {
									b.suggest(AnimTiming.NAMES[i]);
								}
							}
							return b.buildFuture();
						})
						.executes(c -> {
							String name = StringArgumentType.getString(c, "animacao");
							LocalPlayer p = Minecraft.getInstance().player;
							for (int i = 0; i < AnimTiming.ID_LIMIT; i++) {
								if (p != null && AnimTiming.valid(i) && AnimTiming.NAMES[i].equals(name)) {
									SorcererAnimations.onPayload(new AnimPayload(p.getId(), (byte) i));
									return 1;
								}
							}
							c.getSource().sendError(Component.translatable("message.sorcerers.vfx_unknown", name));
							return 0;
						})));
	}

	private static Vec3 ahead() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			return null;
		}
		Vec3 look = p.getLookAngle();
		return new Vec3(p.getX() + look.x * 3, p.getEyeY() - 0.3 + look.y * 3, p.getZ() + look.z * 3);
	}

	private static int play(FabricClientCommandSource src, String name, int family) {
		int kind = -1;
		for (int i = 0; i < KIND_NAMES.length; i++) {
			if (KIND_NAMES[i].equals(name)) {
				kind = i;
			}
		}
		Vec3 at = ahead();
		if (kind < 0 || at == null) {
			src.sendError(Component.translatable("message.sorcerers.vfx_unknown", name));
			return 0;
		}
		if (kind == VfxPayload.TECH_HIT && family < 0) {
			family = 0;
		}
		LocalPlayer p = Minecraft.getInstance().player;
		boolean onBody = kind == VfxPayload.DOMAIN || kind == VfxPayload.VICTORY || kind == VfxPayload.DODGE;
		double x = onBody ? p.getX() : at.x, y = onBody ? p.getY() : at.y, z = onBody ? p.getZ() : at.z;
		Vec3 look = p.getLookAngle();
		VfxRenderer.onPayload(new VfxPayload((byte) kind, (byte) family, (byte) 0, (float) x, (float) y, (float) z, (float) look.x,
				(float) look.y, (float) look.z, 1f));
		return 1;
	}
}
