package com.sorcerersandcurses.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

/**
 * Teclas do mod. Aparecem em Opções > Controles para o jogador remapear.
 *
 * O vanilla guarda uma única ação por tecla: X e C já são das barras de ferramentas salvas e o botão
 * do meio é "escolher bloco", então essas teclas nunca chegariam às nossas KeyMappings. Por isso os
 * slots, o bloqueio e o lock-on leem o estado físico da tecla configurada (borda de descida), sem
 * depender do clique que o vanilla entrega.
 */
public final class SorcererKeys {
	private static final String CATEGORY = "key.categories.sorcerers";

	public static final KeyMapping REINFORCE = new KeyMapping("key.sorcerers.reinforce",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
	public static final KeyMapping CONCENTRATE = new KeyMapping("key.sorcerers.concentrate",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
	public static final KeyMapping SHEET = new KeyMapping("key.sorcerers.sheet",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
	public static final KeyMapping DODGE = new KeyMapping("key.sorcerers.dodge",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, CATEGORY);
	/** Bloqueio: botão direito (só com a mão vazia ou arma corpo a corpo, sem mirar um bloco). */
	public static final KeyMapping BLOCK = new KeyMapping("key.sorcerers.block",
			InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, CATEGORY);
	public static final KeyMapping LOCK_ON = new KeyMapping("key.sorcerers.lock_on",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_TAB, CATEGORY);
	public static final KeyMapping HEAVY = new KeyMapping("key.sorcerers.heavy",
			InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, CATEGORY);
	/** Slots de técnica: Z, X, C, V. */
	/** Diário de Missões (Fase 4). */
	public static final KeyMapping JOURNAL = new KeyMapping("key.sorcerers.journal",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
	/** Mapa da Cidade (sugestão 4 da Fase 5). */
	public static final KeyMapping CITY_MAP = new KeyMapping("key.sorcerers.city_map",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, CATEGORY);
	/** Técnica Reversa (Fase 6.5): segurar F canaliza cura (ou toque com Fluxo Constante); Shift+F = Pulso Positivo. */
	public static final KeyMapping REVERSE = new KeyMapping("key.sorcerers.reverse",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);
	/** Expansão de Domínio (Fase 6.5 Bloco B): tecla dedicada B. */
	public static final KeyMapping DOMAIN = new KeyMapping("key.sorcerers.domain",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
	/** Fase 6A: alterna entre Barra 1 e Barra 2 dos slots Z X C V. */
	public static final KeyMapping SWITCH_BAR = new KeyMapping("key.sorcerers.switch_bar",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
	public static final KeyMapping[] SLOTS = {
			new KeyMapping("key.sorcerers.slot_1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY),
			new KeyMapping("key.sorcerers.slot_2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY),
			new KeyMapping("key.sorcerers.slot_3", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY),
			new KeyMapping("key.sorcerers.slot_4", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY)};

	private static boolean wasConcentrating;
	private static boolean wasBlocking;
	private static boolean wasRct;
	private static boolean rctWasDown;
	private static boolean domainWasDown;
	private static boolean switchBarWasDown;
	private static final boolean[] slotWasDown = new boolean[SLOTS.length];
	private static boolean lockWasDown;
	private static boolean heavyWasDown;
	/** Decidido antes do vanilla processar as teclas (START_CLIENT_TICK). */
	private static boolean wantsBlock;

	private SorcererKeys() {}

	public static void init() {
		KeyBindingHelper.registerKeyBinding(REINFORCE);
		KeyBindingHelper.registerKeyBinding(CONCENTRATE);
		KeyBindingHelper.registerKeyBinding(SHEET);
		KeyBindingHelper.registerKeyBinding(DODGE);
		KeyBindingHelper.registerKeyBinding(BLOCK);
		KeyBindingHelper.registerKeyBinding(LOCK_ON);
		KeyBindingHelper.registerKeyBinding(HEAVY);
		KeyBindingHelper.registerKeyBinding(JOURNAL);
		KeyBindingHelper.registerKeyBinding(CITY_MAP);
		KeyBindingHelper.registerKeyBinding(REVERSE);
		KeyBindingHelper.registerKeyBinding(DOMAIN);
		KeyBindingHelper.registerKeyBinding(SWITCH_BAR);
		for (KeyMapping slot : SLOTS) {
			KeyBindingHelper.registerKeyBinding(slot);
		}
		ClientTickEvents.START_CLIENT_TICK.register(SorcererKeys::beforeVanillaKeys);
		ClientTickEvents.END_CLIENT_TICK.register(SorcererKeys::onClientTick);
	}

	/** A tecla configurada está fisicamente apertada? Funciona mesmo se o vanilla usa a mesma tecla. */
	private static boolean physicallyDown(Minecraft client, KeyMapping mapping) {
		InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(mapping);
		if (key.equals(InputConstants.UNKNOWN)) {
			return false;
		}
		long window = client.getWindow().getWindow();
		if (key.getType() == InputConstants.Type.MOUSE) {
			return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
		}
		return InputConstants.isKeyDown(window, key.getValue());
	}

	/**
	 * Borda de descida da tecla (um disparo por aperto). Também aceita o clique que o vanilla tenha
	 * entregue (toque mais curto que um tick). Com tela aberta, só acompanha o estado.
	 */
	private static boolean pressed(Minecraft client, KeyMapping mapping, boolean wasDown, boolean down) {
		boolean clicked = false;
		while (mapping.consumeClick()) {
			clicked = true;
		}
		return client.screen == null && ((down && !wasDown) || (clicked && !wasDown));
	}

	/**
	 * Antes do vanilla processar as teclas. Decide o bloqueio (botão direito) e, bloqueando, engole o
	 * ataque e o uso, para o botão direito não colocar blocos nem abrir portas.
	 */
	private static void beforeVanillaKeys(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.screen != null || !player.isAlive()) {
			wantsBlock = false;
			return;
		}
		while (BLOCK.consumeClick()) {
			// o bloqueio lê o estado direto do botão
		}
		// Com Técnica Reversa aprendida, se F estiver na mesma tecla que trocar mão secundária, engole a troca.
		if (com.sorcerersandcurses.logic.SkillTree.hasReverseTechnique(ClientSorcererState.mirror())
				&& KeyBindingHelper.getBoundKeyOf(REVERSE).equals(KeyBindingHelper.getBoundKeyOf(client.options.keySwapOffhand))
				&& physicallyDown(client, REVERSE)) {
			while (client.options.keySwapOffhand.consumeClick()) {
				// evita trocar arma de mão ao ativar Técnica Reversa no F
			}
			client.options.keySwapOffhand.setDown(false);
		}
		boolean down = physicallyDown(client, BLOCK);
		if (!down || ClientSorcererState.guardBroken()) {
			wantsBlock = false;
		} else if (!wantsBlock) {
			// Só começa a bloquear em situação de combate; depois de começar, segue enquanto segurar.
			wantsBlock = canStartBlock(client, player);
		}
		// Botão direito e Tab são compartilhados com o vanilla, que guarda uma só ação por tecla.
		// Para o uso de itens e a lista de jogadores não pararem, o estado "segurado" deles vem do botão físico.
		client.options.keyUse.setDown(!wantsBlock && physicallyDown(client, client.options.keyUse));
		client.options.keyPlayerList.setDown(physicallyDown(client, client.options.keyPlayerList));
		if (!wantsBlock) {
			return;
		}
		while (client.options.keyAttack.consumeClick()) {
			// descartado
		}
		while (client.options.keyUse.consumeClick()) {
			// descartado
		}
		client.options.keyUse.setDown(false);
	}

	/**
	 * O botão direito bloqueia por padrão, como um escudo, com a mão vazia ou arma corpo a corpo
	 * (espada, maça; machado só fora de blocos, para não atrapalhar descascar tronco). O uso normal do
	 * vanilla só fica com o que tem uso de verdade: blocos interativos (porta, baú, botão...), entidades
	 * interativas (aldeão, cavalo, barco...) e item na mão secundária para colocar num bloco.
	 * Só roda na borda do aperto, então os instanceof não pesam.
	 */
	private static boolean canStartBlock(Minecraft client, LocalPlayer player) {
		ItemStack main = player.getMainHandItem();
		Item item = main.getItem();
		boolean axe = item instanceof AxeItem;
		if (!main.isEmpty() && !axe && !(item instanceof SwordItem) && !(item instanceof MaceItem)) {
			return false;
		}
		HitResult hit = client.hitResult;
		if (hit == null || hit.getType() == HitResult.Type.MISS) {
			return true;
		}
		if (hit.getType() == HitResult.Type.BLOCK) {
			if (axe || !player.getOffhandItem().isEmpty() || player.isSecondaryUseActive()) {
				return false;
			}
			BlockPos pos = ((BlockHitResult) hit).getBlockPos();
			return !interactiveBlock(client.level, pos);
		}
		return !interactiveEntity(((EntityHitResult) hit).getEntity());
	}

	private static boolean interactiveBlock(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		Block b = state.getBlock();
		return b instanceof com.sorcerersandcurses.world.MissionBoardBlock
				|| b instanceof BaseEntityBlock || b instanceof DoorBlock || b instanceof TrapDoorBlock
				|| b instanceof FenceGateBlock || b instanceof ButtonBlock || b instanceof LeverBlock
				|| b instanceof BedBlock || b instanceof NoteBlock || b instanceof DiodeBlock
				|| b instanceof CakeBlock || b instanceof RespawnAnchorBlock || b instanceof ComposterBlock
				|| b instanceof FlowerPotBlock || b instanceof DragonEggBlock || b instanceof CaveVinesBlock
				|| b instanceof SweetBerryBushBlock || state.getMenuProvider(level, pos) != null;
	}

	private static boolean interactiveEntity(Entity e) {
		return e instanceof com.sorcerersandcurses.quest.QuestNpcEntity
				|| e instanceof com.sorcerersandcurses.technique.TrainingDummyEntity
				|| e instanceof Merchant || e instanceof AbstractHorse || e instanceof VehicleEntity
				|| e instanceof ItemFrame || e instanceof ArmorStand || e instanceof Allay
				|| (e instanceof TamableAnimal t && t.isTame());
	}

	private static void onClientTick(Minecraft client) {
		ClientSorcererState.clientTick++;
		LocalPlayer player = client.player;
		if (player != null && !client.isPaused()) {
			ClientSorcererState.campaignTicks++;
			if (ClientSorcererState.xpBoostTicks > 0) {
				ClientSorcererState.xpBoostTicks--;
			}
		}
		if (player == null) {
			wasConcentrating = false;
			wasBlocking = false;
			LockOn.clear();
			return;
		}
		boolean canSend = ClientPlayNetworking.canSend(ActionPayload.TYPE);
		while (REINFORCE.consumeClick()) {
			if (canSend) {
				ClientPlayNetworking.send(ActionPayload.REINFORCE);
			}
		}
		// Concentração e bloqueio: só manda pacote na borda (apertou / soltou), nunca a cada tick.
		boolean concentrating = CONCENTRATE.isDown() && client.screen == null;
		if (concentrating != wasConcentrating && canSend) {
			ClientPlayNetworking.send(concentrating ? ActionPayload.CONC_START : ActionPayload.CONC_STOP);
		}
		wasConcentrating = concentrating;

		boolean blocking = wantsBlock && client.screen == null && physicallyDown(client, BLOCK) && player.isAlive();
		if (blocking != wasBlocking && canSend) {
			ClientPlayNetworking.send(blocking ? ActionPayload.BLOCK_ON : ActionPayload.BLOCK_OFF);
		}
		wasBlocking = blocking;

		while (REVERSE.consumeClick()) {
			// lida pela borda física para suportar segurar (cura), toque (Fluxo Constante) e Shift+F (pulso positivo)
		}
		boolean rctDown = client.screen == null && physicallyDown(client, REVERSE) && player.isAlive();
		if (rctDown && !rctWasDown && player.isShiftKeyDown() && canSend) {
			ClientPlayNetworking.send(ActionPayload.RCT_PULSE_ACTION);
		} else if (com.sorcerersandcurses.logic.SkillTree.hasConstantFlow(ClientSorcererState.mirror())) {
			// Com Fluxo Constante: um toque alterna ligada/desligada, sem precisar segurar a tecla.
			if (rctDown && !rctWasDown && !player.isShiftKeyDown() && canSend) {
				ClientPlayNetworking.send(ActionPayload.RCT_TOGGLE);
			}
			wasRct = false;
		} else {
			boolean rctChannel = rctDown && !player.isShiftKeyDown();
			if (rctChannel != wasRct && canSend) {
				ClientPlayNetworking.send(rctChannel ? ActionPayload.RCT_ON : ActionPayload.RCT_OFF);
			}
			wasRct = rctChannel;
		}
		rctWasDown = rctDown;

		boolean domainDown = physicallyDown(client, DOMAIN);
		if (pressed(client, DOMAIN, domainWasDown, domainDown) && canSend) {
			ClientPlayNetworking.send(ActionPayload.EXPAND_DOMAIN_ACTION);
		}
		domainWasDown = domainDown;

		boolean switchDown = physicallyDown(client, SWITCH_BAR);
		if (pressed(client, SWITCH_BAR, switchBarWasDown, switchDown) && canSend) {
			ClientPlayNetworking.send(ActionPayload.SWITCH_BAR_ACTION);
			client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
					net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
					(ClientSorcererState.activeBar & 1) == 0 ? 1.3f : 1.0f, 0.45f));
		}
		switchBarWasDown = switchDown;

		for (int s = 0; s < SLOTS.length; s++) {
			boolean down = physicallyDown(client, SLOTS[s]);
			if (pressed(client, SLOTS[s], slotWasDown[s], down) && canSend) {
				ClientPlayNetworking.send(ActionPayload.USE[s]);
			}
			slotWasDown[s] = down;
		}

		boolean lockDown = physicallyDown(client, LOCK_ON);
		if (pressed(client, LOCK_ON, lockWasDown, lockDown)) {
			LockOn.toggle(client, player);
		}
		lockWasDown = lockDown;
		LockOn.tick(player);

		boolean heavyDown = physicallyDown(client, HEAVY);
		if (pressed(client, HEAVY, heavyWasDown, heavyDown) && canSend && !blocking) {
			ClientPlayNetworking.send(ActionPayload.HEAVY);
		}
		heavyWasDown = heavyDown;

		while (DODGE.consumeClick()) {
			if (canSend) {
				tryDodge(player);
			}
		}
		while (SHEET.consumeClick()) {
			if (client.screen == null) {
				client.setScreen(new SorcererSheetScreen());
			}
		}
		while (JOURNAL.consumeClick()) {
			if (client.screen == null) {
				client.setScreen(SorcererTabs.create(SorcererTabs.TAB_QUESTS, true));
			}
		}
		while (CITY_MAP.consumeClick()) {
			if (client.screen == null) {
				client.setScreen(new CityMapScreen());
			}
		}
		ClientFx.tick(client);
	}

	/**
	 * Esquiva: o impulso sai no cliente (o movimento do jogador é decidido por ele, então a resposta é
	 * imediata); o servidor confere a recarga e dá os i-frames. Direção = teclas de movimento; parado, para trás.
	 * Para frente, abre a janela do golpe de investida no servidor.
	 */
	private static void tryDodge(LocalPlayer player) {
		long now = ClientSorcererState.clientTick;
		if (now < ClientSorcererState.cooldownEnd[Techniques.DODGE] || !player.isAlive() || player.isPassenger()
				|| player.getAbilities().flying || player.isSpectator()) {
			return;
		}
		float forward = player.input.forwardImpulse;
		float strafe = player.input.leftImpulse;
		if (forward == 0f && strafe == 0f) {
			forward = -1f;
		}
		if (ClientSorcererState.stamina < com.sorcerersandcurses.logic.Stamina.DODGE_COST) {
			return; // sem estamina para esquivar
		}
		boolean isForward = forward > 0f;
		float len = Mth.sqrt(forward * forward + strafe * strafe);
		forward /= len;
		strafe /= len;
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		float sin = Mth.sin(yaw);
		float cos = Mth.cos(yaw);
		double speed = Techniques.dodgeSpeed(Progression.effective(ClientSorcererState.attributes[Attr.AGI]));
		Vec3 v = player.getDeltaMovement();
		player.setDeltaMovement((strafe * cos - forward * sin) * speed, player.onGround() ? 0.22 : Math.max(v.y, 0.05),
				(forward * cos + strafe * sin) * speed);
		// Previsão local da recarga; o pacote de técnicas do servidor corrige se ele recusar.
		ClientSorcererState.cooldownEnd[Techniques.DODGE] = now
				+ Techniques.cooldown(Techniques.DODGE, ClientSorcererState.masteryLevel(Techniques.DODGE));
		ClientPlayNetworking.send(isForward ? ActionPayload.DODGE_FORWARD : ActionPayload.DODGE_ACTION);
	}
}
