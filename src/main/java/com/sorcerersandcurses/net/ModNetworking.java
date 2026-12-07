package com.sorcerersandcurses.net;

import com.sorcerersandcurses.player.PlayerSorcerer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Registro dos payloads: ação do jogador (C2S); ficha, energia e técnicas (estado, S2C);
 * e efeito visual (S2C, um pacote por efeito com id e posição).
 */
public final class ModNetworking {
	/** Suba este número a cada mudança incompatível no formato dos payloads. */
	public static final int PROTOCOL_VERSION = 31;

	private ModNetworking() {}

	public static void init() {
		PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SheetPayload.TYPE, SheetPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(EnergyPayload.TYPE, EnergyPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(TechniquePayload.TYPE, TechniquePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(FxPayload.TYPE, FxPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(EntityFlagsPayload.TYPE, EntityFlagsPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DamageNumberPayload.TYPE, DamageNumberPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ComboPayload.TYPE, ComboPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(TechHitPayload.TYPE, TechHitPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(QuestPayload.TYPE, QuestPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BoardPayload.TYPE, BoardPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MobGradePayload.TYPE, MobGradePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(NpcDialogPayload.TYPE, NpcDialogPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SkillTreePayload.TYPE, SkillTreePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DomainPayload.TYPE, DomainPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BannerPayload.TYPE, BannerPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(CurtainPayload.TYPE, CurtainPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(TargetCooldownPayload.TYPE, TargetCooldownPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(AnimPayload.TYPE, AnimPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(AuraPayload.TYPE, AuraPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(VfxPayload.TYPE, VfxPayload.CODEC);

		// No 1.21 o Fabric já executa este handler na thread do servidor.
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
				(payload, context) -> PlayerSorcerer.handleAction(context.player(), payload.action(), payload.arg(), payload.amount()));
	}
}
