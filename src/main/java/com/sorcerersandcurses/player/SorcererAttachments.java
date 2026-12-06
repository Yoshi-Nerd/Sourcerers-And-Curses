package com.sorcerersandcurses.player;

import com.mojang.serialization.Codec;
import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.SorcererData;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

/** Registro do attachment SorcererData (Fabric Data Attachment API). */
@SuppressWarnings("UnstableApiUsage")
public final class SorcererAttachments {
	public static final AttachmentType<SorcererData> SORCERER_DATA = AttachmentRegistry.<SorcererData>builder()
			.persistent(SorcererDataNbt.CODEC)
			.copyOnDeath()
			.initializer(SorcererData::new)
			.buildAndRegister(SorcerersMod.id("sorcerer_data"));

	/** Grau persistente de criaturas hostis (sem initializer: só anexado a hostis elegíveis). */
	public static final AttachmentType<Byte> MOB_GRADE = AttachmentRegistry.<Byte>builder()
			.persistent(Codec.BYTE)
			.buildAndRegister(SorcerersMod.id("mob_grade"));

	private SorcererAttachments() {}

	public static void init() {
		// Força o carregamento da classe e o registro do attachment.
	}

	public static SorcererData get(Player player) {
		return player.getAttachedOrCreate(SORCERER_DATA);
	}
}
