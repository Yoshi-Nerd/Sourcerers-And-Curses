package com.sorcerersandcurses.client;

import com.sorcerersandcurses.net.ComboPayload;
import com.sorcerersandcurses.net.DamageNumberPayload;
import com.sorcerersandcurses.net.EnergyPayload;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.sorcerersandcurses.net.EntityFlagsPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.net.TechniquePayload;
import com.sorcerersandcurses.technique.SorcererEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.NoopRenderer;
import com.sorcerersandcurses.net.SheetPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public final class SorcerersClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Handlers já rodam na thread do cliente no 1.21.
		ClientPlayNetworking.registerGlobalReceiver(SheetPayload.TYPE, (payload, context) -> ClientSorcererState.applySheet(payload));
		ClientPlayNetworking.registerGlobalReceiver(EnergyPayload.TYPE, (payload, context) -> ClientSorcererState.applyEnergy(payload));
		ClientPlayNetworking.registerGlobalReceiver(TechniquePayload.TYPE, (payload, context) -> ClientSorcererState.applyTechniques(payload));
		ClientPlayNetworking.registerGlobalReceiver(FxPayload.TYPE, (payload, context) -> {
			if (payload.kind() >= FxPayload.INNATE_FIRST) {
				InnateFx.play(payload); // técnicas inatas, classes e ferramentas (Fase 3)
			} else {
				ClientFx.play(payload);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ComboPayload.TYPE, (payload, context) -> ClientSorcererState.applyCombo(payload));
		ClientPlayNetworking.registerGlobalReceiver(DamageNumberPayload.TYPE, (payload, context) -> DamageNumbers.add(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.TechHitPayload.TYPE,
				(payload, context) -> TechMarkers.handle(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.QuestPayload.TYPE,
				(payload, context) -> ClientQuestState.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(EntityFlagsPayload.TYPE,
				(payload, context) -> ClientSorcererState.applyEntityFlags(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientSorcererState.reset();
			ClientQuestState.reset();
			DamageNumbers.clear();
			TechMarkers.clear();
			LockOn.clear();
		});

		SorcererKeys.init();
		HudRenderCallback.EVENT.register(new SorcererHud());
		HudRenderCallback.EVENT.register(new QuestHud());
		// Lock-on: a mira acompanha o alvo a cada quadro, com interpolação.
		WorldRenderEvents.START.register(context -> LockOn.onFrame());
		WorldRenderEvents.AFTER_ENTITIES.register(DamageNumbers::render);
		WorldRenderEvents.AFTER_ENTITIES.register(TechMarkers::render);
		// Aura do reforço: casca translúcida em volta do corpo todo.
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerRenderer playerRenderer) {
				helper.register(new AuraLayer(playerRenderer, context.getModelSet()));
				helper.register(new BladeLayer(playerRenderer, context.getItemInHandRenderer()));
			}
		});
		// O Pulso não tem modelo: a entidade só emite partículas no próprio tick.
		EntityRendererRegistry.register(SorcererEntities.PULSE, NoopRenderer::new);
		// Clone do Espelho Partido, com a pele do dono.
		EntityRendererRegistry.register(SorcererEntities.DECOY, DecoyRenderer::new);
		// Pedra da Troca: item arremessado comum.
		EntityRendererRegistry.register(SorcererEntities.SWAP_STONE, net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
		// Boneco de Treino: espantalho com painel de dano.
		EntityRendererRegistry.register(SorcererEntities.TRAINING_DUMMY, TrainingDummyRenderer::new);
		// NPCs de missão (Fase 4).
		EntityRendererRegistry.register(SorcererEntities.QUEST_NPC, QuestNpcRenderer::new);
		// Criação do personagem, tela de técnicas e classe (J), audição do Narukami.
		OriginClient.init();
	}
}
