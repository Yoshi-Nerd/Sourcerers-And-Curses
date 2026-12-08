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
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public final class SorcerersClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Itens GeckoLib (Lança Invertida do Céu, Venda do Gojo): renderers criados só na primeira renderização.
		com.sorcerersandcurses.client.geo.GeoItemRenderers.init();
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
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.VfxPayload.TYPE,
				(payload, context) -> com.sorcerersandcurses.client.vfx.VfxRenderer.onPayload(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.AnimPayload.TYPE,
				(payload, context) -> SorcererAnimations.onPayload(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.AuraPayload.TYPE,
				(payload, context) -> ClientSorcererState.applyAura(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.TargetCooldownPayload.TYPE,
				(payload, context) -> CombatExtras.applyTargetCooldowns(payload));
		ClientPlayNetworking.registerGlobalReceiver(DamageNumberPayload.TYPE, (payload, context) -> DamageNumbers.add(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.TechHitPayload.TYPE,
				(payload, context) -> TechMarkers.handle(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.QuestPayload.TYPE,
				(payload, context) -> ClientQuestState.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.BoardPayload.TYPE,
				(payload, context) -> ClientBoardState.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(EntityFlagsPayload.TYPE,
				(payload, context) -> ClientSorcererState.applyEntityFlags(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.MobGradePayload.TYPE,
				(payload, context) -> ClientSorcererState.applyMobGrade(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.NpcDialogPayload.TYPE,
				(payload, context) -> net.minecraft.client.Minecraft.getInstance().setScreen(new NpcDialogScreen(payload)));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.SkillTreePayload.TYPE,
				(payload, context) -> ClientSorcererState.applySkillTree(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.DomainPayload.TYPE,
				(payload, context) -> ClientDomainState.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.BannerPayload.TYPE,
				(payload, context) -> RpgBannerHud.show(payload));
		ClientPlayNetworking.registerGlobalReceiver(com.sorcerersandcurses.net.CurtainPayload.TYPE,
				(payload, context) -> ClientCurtainState.apply(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientSorcererState.reset();
			ClientQuestState.reset();
			ClientBoardState.reset();
			ClientDomainState.clear();
			ClientCurtainState.clear();
			RpgBannerHud.reset();
			DamageNumbers.clear();
			TechMarkers.clear();
			LockOn.clear();
		});

		SorcererKeys.init();
		InnateFx.init();
		com.sorcerersandcurses.world.MissionBoardBlock.clientOpener = () -> {
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			if (mc.player != null) {
				SorcererTabs.lastQuestSub = 1;
				mc.setScreen(new MissionBoardScreen(true));
			}
		};
		ClientConfig.load();
		net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register(
				(dispatcher, registryAccess) -> {
					ClientSettingsScreen.registerCommand(dispatcher);
					CombatExtras.registerCommand(dispatcher);
				});
		CombatExtras.init();
		SorcererAnimations.init();
		com.sorcerersandcurses.client.vfx.VfxRenderer.init();
		HudRenderCallback.EVENT.register(new SorcererHud());
		HudRenderCallback.EVENT.register(new CombatExtras());
		HudRenderCallback.EVENT.register(new QuestHud());
		HudRenderCallback.EVENT.register(new RpgBannerHud());
		// Lock-on: a mira acompanha o alvo a cada quadro, com interpolação.
		WorldRenderEvents.START.register(context -> LockOn.onFrame());
		// Laços de som presos a entidades (Azul): um SoundInstance por entidade criada.
		ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> com.sorcerersandcurses.client.vfx.EntityLoopSound.onEntityLoad(entity));
		WorldRenderEvents.AFTER_ENTITIES.register(DamageNumbers::render);
		WorldRenderEvents.AFTER_ENTITIES.register(TechMarkers::render);
		WorldRenderEvents.AFTER_ENTITIES.register(MobHealthOverlay::render);
		WorldRenderEvents.AFTER_TRANSLUCENT.register(DomainRenderer::render);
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
		EntityRendererRegistry.register(SorcererEntities.GEO_FX, GeoFxRenderer::new);
		EntityRendererRegistry.register(SorcererEntities.HOLLOW_PURPLE, com.sorcerersandcurses.client.vfx.HollowPurpleRenderer::new);
		EntityRendererRegistry.register(SorcererEntities.BLUE_ORB, com.sorcerersandcurses.client.vfx.BlueOrbRenderer::new);
		EntityRendererRegistry.register(SorcererEntities.RED_ORB, com.sorcerersandcurses.client.vfx.RedOrbRenderer::new);
		EntityRendererRegistry.register(SorcererEntities.METEOR, com.sorcerersandcurses.client.vfx.MeteorRenderer::new);
		EntityRendererRegistry.register(SorcererEntities.FUGA_ARROW, com.sorcerersandcurses.client.vfx.FugaArrowRenderer::new);
		EntityRendererRegistry.register(SorcererEntities.SUPERNOVA, com.sorcerersandcurses.client.vfx.SupernovaRenderer::new);
		// Espíritos Amaldiçoados próprios (Errante, Elite, Portador de Dedo).
		EntityRendererRegistry.register(SorcererEntities.CURSED_SPIRIT, CursedSpiritRenderer::new);
		// Parceiros de Sparring não-letal na Escola Jujutsu.
		EntityRendererRegistry.register(SorcererEntities.SPARRING_PARTNER, SparringRenderer::new);
		// Criação do personagem, tela de técnicas e classe (J), audição do Narukami.
		OriginClient.init();
	}
}
