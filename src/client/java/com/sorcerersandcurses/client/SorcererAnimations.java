package com.sorcerersandcurses.client;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.AnimTiming;
import com.sorcerersandcurses.net.AnimPayload;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Fase 6B, Etapa 3: animações de corpo do jogador com o Player Animation Library (PAL, sucessor do
 * PlayerAnimator). Uma camada por jogador (prioridade 1600). Os golpes chegam do servidor ({@link AnimPayload}
 * com ids de {@link AnimTiming}); os laços seguem as flags já sincronizadas com prioridade
 * guarda &gt; Técnica Reversa &gt; concentração. Selos, conjuração, soco carregado, Domínio e os laços de
 * Reversa/meditação aparecem também em primeira pessoa (braços do modelo de terceira pessoa).
 * Arquivo: {@code assets/sorcerers/player_animations/sorcerers.animation.json}.
 */
public final class SorcererAnimations {
	public static final ResourceLocation LAYER = SorcerersMod.id("body");
	private static final ResourceLocation[] ANIMS = new ResourceLocation[AnimTiming.ID_LIMIT];
	private static final boolean[] FIRST_PERSON = new boolean[AnimTiming.ID_LIMIT];
	private static final byte LOOP_BLOCK = 100;
	private static final byte LOOP_REVERSE = 101;
	private static final byte LOOP_MEDITATE = 102;
	private static final ResourceLocation BLOCK = SorcerersMod.id("block");
	private static final ResourceLocation REVERSE = SorcerersMod.id("reverse");
	private static final ResourceLocation MEDITATE = SorcerersMod.id("meditate");
	private static final byte NONE = -1;
	/** id do jogador → última animação disparada aqui (id de AnimTiming ou laço). */
	private static final Int2ByteOpenHashMap LAST = new Int2ByteOpenHashMap();
	private static final int FADE_TICKS = 3;
	private static final FirstPersonConfiguration FP_CONFIG = new FirstPersonConfiguration(true, true, true, true);

	static {
		LAST.defaultReturnValue(NONE);
		for (int i = 0; i < AnimTiming.ID_LIMIT; i++) {
			if (AnimTiming.valid(i)) {
				ANIMS[i] = SorcerersMod.id(AnimTiming.NAMES[i]);
				FIRST_PERSON[i] = i == AnimTiming.CAST || i == AnimTiming.SEAL || i == AnimTiming.CHARGE || i == AnimTiming.DOMAIN
						|| i >= AnimTiming.SEAL_FAMILY_BASE;
			}
		}
	}

	private SorcererAnimations() {}

	public static void init() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1600, player -> {
			PlayerAnimationController c = new PlayerAnimationController(player, (controller, state, setter) -> PlayState.STOP);
			int id = player.getId();
			c.setFirstPersonModeHandler(ctrl -> ctrl.isActive() && firstPerson(LAST.get(id))
					? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE);
			c.setFirstPersonConfiguration(FP_CONFIG);
			return c;
		});
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(SorcererAnimations::tick);
	}

	private static boolean firstPerson(byte tag) {
		return tag == LOOP_REVERSE || tag == LOOP_MEDITATE || (tag >= 0 && tag < AnimTiming.ID_LIMIT && FIRST_PERSON[tag]);
	}

	private static PlayerAnimationController controller(AbstractClientPlayer player) {
		return PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PlayerAnimationController c ? c : null;
	}

	/** A camada está tocando algo (a pose de guarda do mixin cede para o PAL). */
	public static boolean active(AbstractClientPlayer player) {
		PlayerAnimationController c = controller(player);
		return c != null && c.isActive();
	}

	public static void onPayload(AnimPayload p) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || !AnimTiming.valid(p.anim())) {
			return;
		}
		Entity e = level.getEntity(p.entityId());
		if (e instanceof AbstractClientPlayer player) {
			play(player, ANIMS[p.anim()], p.anim());
			com.sorcerersandcurses.client.vfx.VfxRenderer.onAnim(player.getId(), p.anim());
		}
	}

	private static void play(AbstractClientPlayer player, ResourceLocation id, byte tag) {
		PlayerAnimationController c = controller(player);
		if (c == null) {
			return;
		}
		c.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(FADE_TICKS, EasingType.EASE_IN_OUT_SINE), id);
		LAST.put(player.getId(), tag);
	}

	private static boolean isLoop(byte tag) {
		return tag >= LOOP_BLOCK;
	}

	/** Laços: liga quando a flag sobe (ou quando um golpe termina), troca pelo de maior prioridade, solta ao descer. */
	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null) {
			LAST.clear();
			return;
		}
		List<AbstractClientPlayer> players = level.players();
		for (int i = 0, n = players.size(); i < n; i++) {
			AbstractClientPlayer player = players.get(i);
			int flags = ClientSorcererState.entityFlags(player.getId());
			byte want = (flags & EntityFlagsPayload.BLOCK) != 0 ? LOOP_BLOCK
					: (flags & (EntityFlagsPayload.RCT & 0xFF)) != 0 ? LOOP_REVERSE
					: (flags & EntityFlagsPayload.CONCENTRATE) != 0 ? LOOP_MEDITATE : NONE;
			byte last = LAST.get(player.getId());
			if (want != NONE) {
				PlayerAnimationController c = controller(player);
				if (c == null) {
					continue;
				}
				boolean active = c.isActive();
				// A guarda corta golpes na hora; os outros laços esperam o golpe terminar.
				boolean start = last == NONE || (isLoop(last) && (last != want || !active))
						|| (!isLoop(last) && (!active || want == LOOP_BLOCK));
				if (start) {
					play(player, want == LOOP_BLOCK ? BLOCK : want == LOOP_REVERSE ? REVERSE : MEDITATE, want);
				}
			} else if (isLoop(last)) {
				PlayerAnimationController c = controller(player);
				if (c != null) {
					c.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(FADE_TICKS, EasingType.EASE_IN_OUT_SINE), (ResourceLocation) null);
				}
				LAST.remove(player.getId());
			}
		}
	}
}
