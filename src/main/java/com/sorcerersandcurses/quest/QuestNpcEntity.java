package com.sorcerersandcurses.quest;

import com.sorcerersandcurses.logic.Quests;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * NPC de missão (mentor, diretor): fica parado, olha para quem chega perto, não toma dano e não some.
 * Sem IA de caminhada: só dois objetivos de olhar. Clique direito = conversar (evento TALK).
 */
public final class QuestNpcEntity extends PathfinderMob {
	private static final EntityDataAccessor<Byte> ROLE = SynchedEntityData.defineId(QuestNpcEntity.class, EntityDataSerializers.BYTE);
	/** Nomes criados uma vez (sem alocar ao renderizar o nome). */
	private static final Component[] NAMES = new Component[Quests.NPC_KEYS.length];

	static {
		for (int i = 0; i < NAMES.length; i++) {
			NAMES[i] = Component.translatable("entity.sorcerers.npc_" + Quests.NPC_KEYS[i]);
		}
	}

	public QuestNpcEntity(EntityType<? extends QuestNpcEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		setInvulnerable(true);
		setCustomNameVisible(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ROLE, (byte) 0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f));
		goalSelector.addGoal(2, new RandomLookAroundGoal(this));
	}

	public int role() {
		int r = entityData.get(ROLE);
		return r >= 0 && r < NAMES.length ? r : 0;
	}

	public void setRole(int role) {
		entityData.set(ROLE, (byte) role);
	}

	@Override
	public Component getName() {
		return hasCustomName() && getCustomName() != null ? getCustomName() : NAMES[role()];
	}

	@Override
	public boolean shouldShowName() {
		return true;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer sp) {
			QuestEvents.talk(sp, this);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putByte("Role", (byte) role());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		setRole(tag.getByte("Role"));
	}
}
