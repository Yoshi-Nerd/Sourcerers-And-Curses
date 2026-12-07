package com.sorcerersandcurses.technique;

import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Pedra de Troca: arremessada pela técnica Troca. Ao acertar um ser, troca o dono de lugar com ele
 * (com dano leve); ao acertar um bloco, o dono aparece onde a pedra caiu. Não é salva no mundo e
 * some sozinha em 3 s.
 */
public final class SwapStoneEntity extends ThrowableItemProjectile {
	private static final int LIFETIME = 60;
	private float damage;

	public SwapStoneEntity(EntityType<? extends SwapStoneEntity> type, Level level) {
		super(type, level);
	}

	public static void throwFrom(ServerPlayer owner, float damage) {
		SwapStoneEntity stone = new SwapStoneEntity(SorcererEntities.SWAP_STONE, owner.level());
		stone.setOwner(owner);
		stone.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
		stone.damage = damage;
		stone.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0f, 1.7f, 0.4f);
		owner.level().addFreshEntity(stone);
	}

	@Override
	protected Item getDefaultItem() {
		return SorcererItems.SWAP_STONE;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && tickCount > LIFETIME) {
			discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (level().isClientSide || !(getOwner() instanceof ServerPlayer owner) || !(hit.getEntity() instanceof LivingEntity target)
				|| target == owner || target.level() != owner.level()) {
			return;
		}
		SorcererData d = SorcererAttachments.get(owner);
		ServerLevel level = owner.serverLevel();
		PlayerTechniques.fx(level, FxPayload.SWAP, owner.getX(), owner.getY(0.5), owner.getZ());
		PlayerTechniques.fx(level, FxPayload.SWAP, target.getX(), target.getY(0.5), target.getZ());
		int bwStone = com.sorcerersandcurses.logic.Techniques.innateTech(com.sorcerersandcurses.logic.Origins.BOOGIE_WOOGIE, 1);
		InnateTechniques.swapPlaces(owner, target);
		ServerPlayer prevCaster = TechIndicators.currentCaster();
		int prevTech = TechIndicators.current();
		TechIndicators.push(owner, bwStone);
		try {
			InnateTechniques.grantIf(owner, bwStone, InnateTechniques.hurt(owner, d, target, damage, false));
		} finally {
			TechIndicators.pop(prevCaster, prevTech);
		}
		discard();
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		super.onHitBlock(hit);
		if (level().isClientSide || isRemoved() || !(getOwner() instanceof ServerPlayer owner) || owner.level() != level()) {
			discard();
			return;
		}
		// Aparece em cima da face atingida (no chão, um passo para fora da parede).
		Vec3 at = hit.getLocation();
		Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
		double y = n.y > 0 ? at.y : at.y - (n.y < 0 ? 1.8 : 0.5);
		ServerLevel level = owner.serverLevel();
		PlayerTechniques.fx(level, FxPayload.SWAP, owner.getX(), owner.getY(0.5), owner.getZ());
		owner.teleportTo(at.x + n.x * 0.5, y, at.z + n.z * 0.5);
		owner.resetFallDistance();
		PlayerTechniques.fx(level, FxPayload.SWAP, owner.getX(), owner.getY(0.5), owner.getZ());
		TechIndicators.self(owner, com.sorcerersandcurses.logic.Techniques.innateTech(
				com.sorcerersandcurses.logic.Origins.BOOGIE_WOOGIE, 1), 0);
		discard();
	}
}
