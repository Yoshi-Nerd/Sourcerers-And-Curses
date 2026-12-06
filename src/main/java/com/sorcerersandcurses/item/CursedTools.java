package com.sorcerersandcurses.item;

import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.net.FxPayload;
import com.sorcerersandcurses.technique.InnateTechniques;
import com.sorcerersandcurses.technique.PlayerTechniques;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

/**
 * Ferramentas amaldiçoadas: tabela estática (dano, ritmo, alcance, grau mínimo) e o efeito fixo de cada
 * uma, aplicado no golpe corpo a corpo (evento de ataque, nunca por tick).
 *
 * Corpo Restringido e Mestre de Ferramentas usam qualquer uma; os outros precisam do grau mínimo para
 * o efeito sair (o dano do item vale sempre).
 */
public final class CursedTools {
	public static final int KATANA = 0;
	public static final int CHAIN = 1;
	public static final int WAR_FAN = 2;
	public static final int STAFF = 3;
	public static final int SPEAR = 4;
	public static final int CLEAVER = 5;
	public static final int PLAYFUL_CLOUD = 6;
	public static final int DRAGON_BONE = 7;
	public static final int SOUL_KATANA = 8;
	public static final int SLAUGHTER_DEMON = 9;
	public static final int COUNT = 10;

	public static final String[] KEYS = {
			"cursed_katana", "cursed_chain", "war_fan", "cursed_staff", "inverted_spear",
			"ratio_cleaver", "playful_cloud", "dragon_bone", "soul_katana", "slaughter_demon"
	};
	/** Dano extra do item (soma ao bônus do ferro, como uma espada). */
	static final int[] DAMAGE = {3, 2, 2, 4, 5, 5, 6, 6, 7, 2};
	static final float[] SPEED = {-2.0f, -2.6f, -2.2f, -3.0f, -2.9f, -2.4f, -2.5f, -2.3f, -1.9f, -1.4f};
	static final double[] REACH = {0, 1.0, 0, 0, 1.5, 0, 1.0, 0.5, 0.5, 0};
	static final int[] DURABILITY = {750, 600, 600, 700, 900, 850, 1100, 1050, 1300, 650};
	/** Grau mínimo para o efeito (0 = Grau 4). */
	public static final int[] MIN_GRADE = {0, 0, 1, 1, 2, 2, 3, 3, 4, 0};

	/** Katana: sangramento (Wither I por 2 s). */
	public static final int KATANA_BLEED_TICKS = 40;
	/** Corrente: puxa o alvo. */
	public static final double CHAIN_PULL = 0.9;
	/** Leque: rajada atinge outros alvos à frente com 50% do dano e deixa lentos. */
	public static final float FAN_SPLASH = 0.5f;
	/** Cajado: arremessa para cima e atordoa. */
	public static final double STAFF_LAUNCH = 0.55;
	/** Lança Invertida: +20% de dano (fura a armadura) e anula efeitos benéficos do alvo. */
	public static final float SPEAR_PIERCE = 1.2f;
	/** Cutelo 7:3: +15% base + 30% de chance de corte no ponto fraco (+45% extra + Fraqueza I). */
	public static final float CLEAVER_BASE = 1.15f;
	/** Nuvem Brincalhona: +25% dano físico puro + grande repulsão. */
	public static final float PLAYFUL_CLOUD_MULT = 1.25f;
	/** Osso de Dragão: +15% base + Velocidade I e descarga cinética no 3º golpe. */
	public static final float DRAGON_BONE_MULT = 1.15f;
	/** Katana Divisora de Almas: +30% de dano + Wither II (3 s) + Lentidão I (2 s). */
	public static final float SOUL_KATANA_MULT = 1.30f;
	/** Demônio Carniceiro: +10% dano + golpe veloz + Brilho no alvo. */
	public static final float SLAUGHTER_MULT = 1.10f;

	private static final String KILLS_TAG = "sorcerers_kills";
	private static final String REFINE_TAG = "sorcerers_refine";
	public static final int MAX_REFINE = 4;
	public static final float REFINE_STEP = 0.12f;
	private static final List<LivingEntity> SCRATCH = new ArrayList<>();

	private CursedTools() {}

	/** Índice da ferramenta na mão, ou -1. */
	public static int toolIndex(ItemStack stack) {
		return stack.getItem() instanceof CursedToolItem item ? item.tool() : -1;
	}

	public static boolean canUse(SorcererData d, int tool) {
		return d.race == Origins.RESTRICTED || d.sorcererClass == Origins.TOOL_MASTER || d.grade >= MIN_GRADE[tool];
	}

	/** Abates guardados no item (Lâmina Única). Leitura sem cópia do NBT. */
	@SuppressWarnings("deprecation")
	public static int kills(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? 0 : data.getUnsafe().getInt(KILLS_TAG);
	}

	public static void addKill(ItemStack stack) {
		int next = kills(stack) + 1;
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(KILLS_TAG, next));
	}

	/** Grau de reforja da ferramenta (0..4). Cada nível dá +12% de dano. */
	@SuppressWarnings("deprecation")
	public static int refineLevel(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return 0;
		}
		return Math.max(0, Math.min(MAX_REFINE, data.getUnsafe().getInt(REFINE_TAG)));
	}

	public static void setRefineLevel(ItemStack stack, int level) {
		int clamped = Math.max(0, Math.min(MAX_REFINE, level));
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(REFINE_TAG, clamped));
	}

	/**
	 * Multiplicador do golpe com uma ferramenta: Mestre de Ferramentas +25%, Arsenal (ferramentas
	 * diferentes em 10 s), Lâmina Única (abates com o item), Lança fura a armadura.
	 */
	public static float damageMultiplier(SorcererData d, ItemStack stack, int tool, long now) {
		if (tool < 0 || !canUse(d, tool)) {
			return 1f;
		}
		float baseToolMult = switch (tool) {
			case SPEAR -> SPEAR_PIERCE;
			case CLEAVER -> CLEAVER_BASE;
			case PLAYFUL_CLOUD -> PLAYFUL_CLOUD_MULT;
			case DRAGON_BONE -> DRAGON_BONE_MULT;
			case SOUL_KATANA -> SOUL_KATANA_MULT;
			case SLAUGHTER_DEMON -> SLAUGHTER_MULT;
			default -> 1f;
		};
		float m = baseToolMult * (1f + d.classBonus[com.sorcerersandcurses.logic.ClassTree.TOOL_DMG]);
		int refine = refineLevel(stack);
		if (refine > 0) {
			m *= 1f + refine * REFINE_STEP;
		}
		if (d.sorcererClass == Origins.TOOL_MASTER) {
			m *= Origins.TOOL_MASTER_DAMAGE;
			if (d.specialization == 1 && now < d.arsenalUntil) {
				m *= 1f + Origins.ARSENAL_STEP * Math.min(3, Integer.bitCount(d.arsenalMask));
			} else if (d.specialization == 2) {
				m *= 1f + Origins.singleBladeBonus(kills(stack));
			}
		}
		return m;
	}

	/** Efeito fixo da ferramenta no golpe (antes do dano). */
	public static void onHit(ServerPlayer p, SorcererData d, LivingEntity target, long now) {
		ItemStack stack = p.getMainHandItem();
		int tool = toolIndex(stack);
		if (tool < 0) {
			return;
		}
		if (!canUse(d, tool)) {
			if (now - d.toolWarnTick > 100) {
				d.toolWarnTick = now;
				p.displayClientMessage(Component.translatable("message.sorcerers.tool_grade",
						Component.translatable("item.sorcerers." + KEYS[tool]),
						Component.translatable("grade.sorcerers." + com.sorcerersandcurses.logic.Grade.KEYS[MIN_GRADE[tool]])), true);
			}
			return;
		}
		// Arsenal: conta a ferramenta usada.
		if (now >= d.arsenalUntil) {
			d.arsenalMask = 0;
		}
		d.arsenalMask |= 1 << tool;
		d.arsenalUntil = now + Origins.ARSENAL_WINDOW;

		switch (tool) {
			case KATANA -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, KATANA_BLEED_TICKS, 0, false, true));
			case CHAIN -> {
				Vec3 dir = p.position().subtract(target.position());
				double len = dir.length();
				if (len > 1.2) {
					target.setDeltaMovement(dir.x / len * CHAIN_PULL, 0.2, dir.z / len * CHAIN_PULL);
					target.hurtMarked = true;
				}
			}
			case WAR_FAN -> {
				float dmg = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) * FAN_SPLASH;
				List<LivingEntity> list = InnateTechniques.cone(SCRATCH, p, 3.5, 0.5);
				for (int i = 0; i < list.size(); i++) {
					LivingEntity e = list.get(i);
					if (e != target) {
						InnateTechniques.hurt(p, d, e, dmg, false);
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
					}
				}
				SCRATCH.clear();
			}
			case STAFF -> {
				target.push(0, STAFF_LAUNCH, 0);
				target.hurtMarked = true;
				InnateTechniques.stun(target, 20);
			}
			case SPEAR -> {
				// Só na hora do golpe: cópia pequena para remover os efeitos benéficos com segurança.
				for (MobEffectInstance inst : new ArrayList<>(target.getActiveEffects())) {
					if (inst.getEffect().value().isBeneficial()) {
						target.removeEffect(inst.getEffect());
					}
				}
			}
			case CLEAVER -> {
				if (p.getRandom().nextFloat() < 0.30f) {
					float extra = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.45f;
					InnateTechniques.hurt(p, d, target, extra, false);
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true));
					PlayerTechniques.fx(p.serverLevel(), FxPayload.IMPACT, target.getX(), target.getY(0.6), target.getZ());
				}
			}
			case PLAYFUL_CLOUD -> {
				Vec3 dir = target.position().subtract(p.position());
				double len = Math.max(0.2, Math.sqrt(dir.x * dir.x + dir.z * dir.z));
				target.push(dir.x / len * 0.85, 0.32, dir.z / len * 0.85);
				target.hurtMarked = true;
			}
			case DRAGON_BONE -> {
				p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, false, false));
				if (d.comboLen >= 2) {
					float burst = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.35f;
					List<LivingEntity> list = InnateTechniques.cone(SCRATCH, p, 3.0, 0.4);
					for (int i = 0; i < list.size(); i++) {
						InnateTechniques.hurt(p, d, list.get(i), burst, false);
					}
					SCRATCH.clear();
					PlayerTechniques.fx(p.serverLevel(), FxPayload.HEAVY_HIT, target.getX(), target.getY(0.5), target.getZ());
				}
			}
			case SOUL_KATANA -> {
				target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1, false, true));
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, true));
			}
			case SLAUGHTER_DEMON -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, true));
			default -> {
			}
		}
		PlayerTechniques.fx(p.serverLevel(), FxPayload.CURSED_TOOL, target.getX(), target.getY(0.6), target.getZ());
	}
}
