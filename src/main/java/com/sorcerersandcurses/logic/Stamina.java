package com.sorcerersandcurses.logic;

/**
 * Estamina: recurso físico (não precisa da EA desperta). Gasta ao bater (proporcional ao dano),
 * esquivar, bloquear golpes e no ataque forte; regenera quando o jogador fica um tempo sem gastar.
 *
 * Em centésimos (int), como a energia: 100 de estamina = 10000. Tudo estático e sem alocação.
 * O servidor chama {@link #update} no mesmo passo de 5 ticks da energia.
 */
public final class Stamina {
	/** Máxima: 100 + 1 por AGI efetiva + 0,5 por RES efetiva. */
	public static final int BASE_MAX = 10000;
	public static final int PER_AGI = 100;
	public static final int PER_RES = 50;

	/** Regenera depois de 15 ticks (0,75 s) sem gastar: 25/s fora de combate, 18/s em combate. */
	public static final int REGEN_DELAY = 15;
	public static final int REGEN_OUT_OF_COMBAT = 2500;
	public static final int REGEN_IN_COMBAT = 1800;

	/** Soco: 4 + 0,6 por ponto de dano causado, até 20. */
	public static final int LIGHT_BASE = 400;
	public static final int LIGHT_PER_DAMAGE = 60;
	public static final int LIGHT_CAP = 2000;
	/** Ataque forte: o custo do soco + 8. */
	public static final int HEAVY_EXTRA = 800;
	public static final int DODGE_COST = 1800;
	/** Bloqueio: 6 + 1,5 por ponto de dano recebido (antes da redução). */
	public static final int BLOCK_BASE = 600;
	public static final int BLOCK_PER_DAMAGE = 150;
	/** Golpe sem estamina suficiente: sai fraco (×0,6) e zera a barra. */
	public static final float EXHAUSTED_MULTIPLIER = 0.6f;

	private Stamina() {}

	public static int max(float effectiveAgi, float effectiveRes) {
		return BASE_MAX + Math.round(effectiveAgi * PER_AGI + effectiveRes * PER_RES);
	}

	/** Passo periódico: regenera e devolve a guarda quando a barra enche. */
	public static void update(SorcererData d, long now) {
		if (d.stamina > d.maxStamina) {
			d.stamina = d.maxStamina;
		}
		if (!d.blocking && !d.heavyCharging() && now - d.staminaUsedTick >= REGEN_DELAY && d.stamina < d.maxStamina) {
			int perSecond = d.inCombat(now) ? REGEN_IN_COMBAT : REGEN_OUT_OF_COMBAT;
			d.stamina = Math.min(d.maxStamina, d.stamina + perSecond / EnergyLogic.UPDATES_PER_SECOND);
		}
		if (d.guardBroken && d.stamina >= d.maxStamina) {
			d.guardBroken = false;
		}
	}

	public static boolean trySpend(SorcererData d, int amount, long now) {
		if (d.stamina < amount) {
			return false;
		}
		d.stamina -= amount;
		d.staminaUsedTick = now;
		return true;
	}

	/** Custo de um golpe corpo a corpo com {@code damage} de dano (já com os multiplicadores). */
	public static int meleeCost(float damage, boolean heavy) {
		int cost = Math.min(LIGHT_CAP, LIGHT_BASE + Math.round(damage * LIGHT_PER_DAMAGE));
		return heavy ? cost + HEAVY_EXTRA : cost;
	}

	/**
	 * Paga um golpe. Sem estamina suficiente, a barra zera e o golpe sai enfraquecido.
	 * @return multiplicador do dano (1 ou {@link #EXHAUSTED_MULTIPLIER})
	 */
	public static float payMelee(SorcererData d, float damage, boolean heavy, long now) {
		int cost = meleeCost(damage, heavy);
		if (trySpend(d, cost, now)) {
			return 1f;
		}
		d.stamina = 0;
		d.staminaUsedTick = now;
		return EXHAUSTED_MULTIPLIER;
	}

	public static int blockCost(float incomingDamage) {
		return BLOCK_BASE + Math.round(incomingDamage * BLOCK_PER_DAMAGE);
	}

	/**
	 * Golpe bloqueado: gasta estamina. Se a barra zerar, a guarda quebra: o bloqueio desliga e só volta
	 * quando a estamina encher de novo.
	 * @return true se a guarda quebrou neste golpe
	 */
	public static boolean blockHit(SorcererData d, float incomingDamage, long now) {
		if (trySpend(d, blockCost(incomingDamage), now) && d.stamina > 0) {
			return false;
		}
		d.stamina = 0;
		d.staminaUsedTick = now;
		d.guardBroken = true;
		d.blocking = false;
		return true;
	}

	/** Pode começar a bloquear? (guarda inteira) */
	public static boolean canBlock(SorcererData d) {
		return !d.guardBroken;
	}
}
