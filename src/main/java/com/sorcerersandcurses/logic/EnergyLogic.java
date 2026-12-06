package com.sorcerersandcurses.logic;

/**
 * Regras de energia amaldiçoada, reforço, concentração, Ímpeto e Sobrecarga.
 *
 * Tudo estático e sem alocação. O servidor chama {@link #update} a cada 5 ticks por jogador
 * (deslocado pelo id do jogador), então as taxas por segundo são divididas por 4.
 */
public final class EnergyLogic {
	public static final int UPDATE_INTERVAL = 5;
	public static final int UPDATES_PER_SECOND = 20 / UPDATE_INTERVAL;

	/** Combate termina 6 s após o último dano dado ou recebido. */
	public static final int COMBAT_TICKS = 120;

	/** Regeneração em pontos-base da energia máxima por segundo. */
	public static final int REGEN_OUT_OF_COMBAT_BP = 200; // 2%/s
	public static final int REGEN_IN_COMBAT_BP = 50; // 0,5%/s
	public static final int CONCENTRATION_MULTIPLIER = 4;
	/** Multiplicador de regeneração de vida e EA descansando dentro da zona segura do Instituto. */
	public static final float INSTITUTE_REGEN_MULT = 2.0f;

	/** Reforço drena 1% da máxima por segundo. */
	public static final int REINFORCE_DRAIN_BP = 100;
	public static final float REINFORCE_DAMAGE_BONUS = 0.15f;
	public static final float REINFORCE_DAMAGE_TAKEN = 0.90f;

	/** Dano recebido com o reforço ligado: −10% × força do reforço (maldições −6%). */
	public static float reinforceDamageTaken(SorcererData d) {
		return 1f - (1f - REINFORCE_DAMAGE_TAKEN) * Origins.reinforceStrength(d);
	}

	/** Ímpeto em décimos. */
	public static final int MOMENTUM_ON_HIT_DEALT = 40;
	public static final int MOMENTUM_ON_HIT_TAKEN = 30;
	public static final int MOMENTUM_DECAY_PER_UPDATE = 6; // ~2,4 por segundo fora de combate

	/** Sobrecarga: gastar mais de 80% da reserva em 10 s. */
	public static final int OVERLOAD_THRESHOLD_PERCENT = 80;
	public static final int OVERLOAD_TECHNIQUE_LOCK_TICKS = 300; // 15 s
	public static final int OVERLOAD_REGEN_PENALTY_TICKS = 200; // 10 s

	// Bits de estado enviados ao cliente.
	public static final int STATE_REINFORCING = 1;
	public static final int STATE_CONCENTRATING = 1 << 1;
	public static final int STATE_OVERLOADED = 1 << 2;
	public static final int STATE_REGEN_PENALTY = 1 << 3;
	public static final int STATE_IN_COMBAT = 1 << 4;
	public static final int STATE_FOCUS = 1 << 5;
	public static final int STATE_FIST_PRIMED = 1 << 6;
	public static final int STATE_BLOCKING = 1 << 7;
	public static final int STATE_GUARD_BROKEN = 1 << 8;
	public static final int STATE_HEAVY_CHARGING = 1 << 9;
	public static final int STATE_RCT = 1 << 10;
	public static final int STATE_SIMPLE_DOMAIN = 1 << 11;
	public static final int STATE_DOMAIN = 1 << 12;
	public static final int STATE_RCT_BURNOUT = 1 << 13;
	public static final int STATE_IMPACT_WINDOW = 1 << 14;

	private EnergyLogic() {}

	/** Recalcula os valores derivados dos atributos. Só roda quando {@code derivedDirty}. */
	public static void recomputeDerived(SorcererData d) {
		ClassTree.computeBonus(d, d.classBonus);
		SkillTree.computeBonus(d, d.skillBonus);
		// O reforço soma pontos a FOR/RES/AGI antes do retorno decrescente; o bônus depende do CTL sem reforço.
		float baseCtl = Progression.effective(d.attributes[Attr.CTL]);
		d.reinforceAttrBonus = d.reinforcing
				? Math.round((Techniques.reinforceAttrBonus(Techniques.masteryLevel(d, Techniques.REINFORCE), baseCtl)
						+ d.skillBonus[SkillTree.REINFORCE_ATTRS]) * Origins.reinforceStrength(d))
				: 0;
		// Escalonamento da raça e +40% físico do Corpo Restringido (depois do retorno decrescente).
		boolean chosen = d.hasFlag(StoryFlags.ORIGIN_CHOSEN);
		for (int i = 0; i < Attr.COUNT; i++) {
			int bonus = Techniques.reinforcedAttr(i) ? d.reinforceAttrBonus : 0;
			d.effective[i] = Progression.effective(d.attributes[i] + bonus) * Origins.attrMultiplier(d.race, chosen, i);
		}
		d.baseEffectiveRes = Progression.effective(d.attributes[Attr.RES]) * Origins.attrMultiplier(d.race, chosen, Attr.RES);
		// Receptáculo +25% de reserva; Corpo Restringido não tem energia; Controle soma +MAX_ENERGY_MULT.
		d.maxEnergy = Math.round((100f + 18f * d.effective[Attr.RSV]) * 100f * Origins.reserveMultiplier(d.race)
				* (1f + d.skillBonus[SkillTree.MAX_ENERGY_MULT]));
		d.maxStamina = Math.round(Stamina.max(d.effective[Attr.AGI], d.effective[Attr.RES])
				* (1f + d.skillBonus[SkillTree.STAMINA_MAX]) * UniformBonus.staminaMaxMult(d.uniformPieces));
		if (d.stamina > d.maxStamina) {
			d.stamina = d.maxStamina;
		}
		// Redução de custo vem da árvore de classe e do galho Controle de Fluxo.
		d.costReductionBp = Math.min(6000, Math.round((d.classBonus[ClassTree.TECH_COST] + d.skillBonus[SkillTree.TECH_COST_CUT]) * 10000f));
		d.regenMultiplier = (1f + d.effective[Attr.CTL] * 0.005f) * Karma.ceRegenMult(d) * UniformBonus.ceRegenMult(d.uniformPieces);
		d.critChance = Math.min(0.65f, d.effective[Attr.PER] * 0.002f + d.classBonus[ClassTree.CRIT] + d.skillBonus[SkillTree.CRIT_CHANCE]);
		if (d.energy > d.maxEnergy) {
			d.energy = d.maxEnergy;
		}
		d.derivedDirty = false;
		d.modifiersDirty = true;
		d.sheetDirty = true;
	}

	/** Custo real de uma técnica, em centésimos, aplicando a redução do Controle. */
	public static int realCost(SorcererData d, int baseCost) {
		return (int) ((long) baseCost * (10000 - d.costReductionBp) / 10000);
	}

	/**
	 * Passo periódico (a cada {@link #UPDATE_INTERVAL} ticks).
	 * Pode desligar o reforço se faltar energia; o chamador compara {@code reinforcing}
	 * antes e depois para remover o modificador.
	 */
	public static void update(SorcererData d, long now) {
		if (d.derivedDirty) {
			recomputeDerived(d);
		}
		Stamina.update(d, now);
		if (!d.hasFlag(StoryFlags.CE_UNLOCKED)) {
			return;
		}
		int max = d.maxEnergy;
		boolean inCombat = d.inCombat(now);

		int rateBp = inCombat ? REGEN_IN_COMBAT_BP : REGEN_OUT_OF_COMBAT_BP;
		if (d.concentrating) {
			rateBp = Math.round(rateBp * CONCENTRATION_MULTIPLIER * (1f + d.skillBonus[SkillTree.CONCENTRATE_SPEED]));
		}
		float mult = d.regenMultiplier;
		if (inCombat) {
			mult *= 1f + d.skillBonus[SkillTree.COMBAT_REGEN];
		} else {
			mult *= 1f + d.skillBonus[SkillTree.OUT_COMBAT_REGEN];
			if (d.lastRegion == 1) {
				mult *= INSTITUTE_REGEN_MULT;
			}
		}
		if (now < d.regenPenaltyUntil) {
			mult *= 0.5f;
		}
		// Fração que sobra da divisão fica guardada para o próximo passo, sem perder regeneração.
		float exact = max * (rateBp / 10000f) * mult / UPDATES_PER_SECOND + d.regenCarry;
		int regen = (int) exact;
		d.regenCarry = exact - regen;

		if (d.reinforcing) {
			// Reforço consome a reserva: a regeneração fica pausada enquanto ele estiver ligado,
			// senão a regeneração fora de combate (2%/s) anularia o dreno (1%/s).
			int drainBp = Origins.reinforceDrain(d, Techniques.reinforceDrainBp(Techniques.masteryLevel(d, Techniques.REINFORCE)));
			// Maldições: reforço sem custo (dreno 0) e sem pausar a regeneração.
			if (drainBp > 0) {
				int drain = (int) ((long) max * drainBp / 10000L / UPDATES_PER_SECOND);
				if (d.energy < drain) {
					d.reinforcing = false;
					d.markAttributesDirty(); // tira os pontos do reforço
				} else {
					spend(d, drain, now);
				}
				regen = 0;
				d.regenCarry = 0f;
			}
		}
		if (ApexLogic.isConstantFlowActive(d)) {
			// Enquanto Fluxo Constante estiver ativado, a regeneração de EA fica totalmente desativada.
			regen = 0;
			d.regenCarry = 0f;
		}
		if (regen > 0 && d.energy < max) {
			d.energy = Math.min(max, d.energy + regen);
		}

		if (d.energy > max) {
			d.energy = max;
		}

		if (!inCombat && d.momentum > 0) {
			d.momentum = Math.max(0, d.momentum - MOMENTUM_DECAY_PER_UPDATE);
		}
	}

	/** Tenta gastar energia (técnicas, comandos). Conta para a Sobrecarga. */
	public static boolean trySpend(SorcererData d, int amount, long now) {
		if (amount < 0 || d.energy < amount) {
			return false;
		}
		spend(d, amount, now);
		return true;
	}

	private static void spend(SorcererData d, int amount, long now) {
		d.energy -= amount;
		long second = now / 20;
		rollBuckets(d, second);
		int[] buckets = d.spendBuckets;
		buckets[(int) (second % buckets.length)] += amount;
		int sum = 0;
		for (int i = 0; i < buckets.length; i++) {
			sum += buckets[i];
		}
		if (now >= d.overloadUntil && (long) sum * 100 > (long) d.maxEnergy * OVERLOAD_THRESHOLD_PERCENT) {
			triggerOverload(d, now);
		}
	}

	private static void rollBuckets(SorcererData d, long second) {
		long last = d.bucketSecond;
		if (second == last) {
			return;
		}
		int[] buckets = d.spendBuckets;
		long gap = second - last;
		if (gap < 0 || gap >= buckets.length) {
			for (int i = 0; i < buckets.length; i++) {
				buckets[i] = 0;
			}
		} else {
			for (long s = last + 1; s <= second; s++) {
				buckets[(int) (s % buckets.length)] = 0;
			}
		}
		d.bucketSecond = second;
	}

	public static void triggerOverload(SorcererData d, long now) {
		triggerOverload(d, now, 0f);
	}

	/** Dispara Sobrecarga aplicando corte adicional (ex.: pós-domínio) e corte de Restauração Plena (RCT). */
	public static void triggerOverload(SorcererData d, long now, float extraCut) {
		float cut = Math.min(0.75f, ApexLogic.overloadCut(d) + Math.max(0f, extraCut));
		int lockTicks = Math.max(20, Math.round(Origins.overloadTicks(d.race, OVERLOAD_TECHNIQUE_LOCK_TICKS) * (1f - cut)));
		int regenTicks = Math.max(20, Math.round(Origins.overloadTicks(d.race, OVERLOAD_REGEN_PENALTY_TICKS) * (1f - cut)));
		d.overloadUntil = now + lockTicks;
		d.regenPenaltyUntil = now + regenTicks;
		int[] buckets = d.spendBuckets;
		for (int i = 0; i < buckets.length; i++) {
			buckets[i] = 0;
		}
	}

	/** Gasto total na janela atual de 10 s (para HUD/debug). */
	public static int spentInWindow(SorcererData d, long now) {
		rollBuckets(d, now / 20);
		int sum = 0;
		for (int b : d.spendBuckets) {
			sum += b;
		}
		return sum;
	}

	/** Dano dado ou recebido: entra em combate e ganha Ímpeto. */
	public static void onCombatHit(SorcererData d, long now, boolean dealt) {
		d.combatUntil = now + COMBAT_TICKS;
		if (!d.hasFlag(StoryFlags.CE_UNLOCKED)) {
			return;
		}
		int gain = dealt ? MOMENTUM_ON_HIT_DEALT : MOMENTUM_ON_HIT_TAKEN;
		float mBonus = d.skillBonus[SkillTree.MOMENTUM_GAIN];
		if (mBonus > 0f) {
			gain = Math.round(gain * (1f + mBonus));
		}
		d.momentum = Math.min(SorcererData.MOMENTUM_MAX, d.momentum + gain);
	}

	/** Consome o Ímpeto cheio. Retorna o multiplicador da próxima técnica (1,3+ ou 1,0). */
	public static float consumeMomentum(SorcererData d) {
		if (d.momentum >= SorcererData.MOMENTUM_MAX) {
			d.momentum = 0;
			return 1.3f + d.skillBonus[SkillTree.MOMENTUM_POTENCY];
		}
		return 1f;
	}

	public static int stateBits(SorcererData d, long now) {
		int s = 0;
		if (d.reinforcing) s |= STATE_REINFORCING;
		if (d.concentrating) s |= STATE_CONCENTRATING;
		if (now < d.overloadUntil) s |= STATE_OVERLOADED;
		if (now < d.regenPenaltyUntil) s |= STATE_REGEN_PENALTY;
		if (now < d.combatUntil) s |= STATE_IN_COMBAT;
		if (now < d.focusUntil) s |= STATE_FOCUS;
		if (now < d.fistPrimedUntil) s |= STATE_FIST_PRIMED;
		if (d.blocking) s |= STATE_BLOCKING;
		if (d.guardBroken) s |= STATE_GUARD_BROKEN;
		if (d.heavyCharging()) s |= STATE_HEAVY_CHARGING;
		if (d.rctChanneling) s |= STATE_RCT;
		if (now < d.simpleDomainUntil) s |= STATE_SIMPLE_DOMAIN;
		if (now < d.domainUntil) s |= STATE_DOMAIN;
		if (ApexLogic.isConstantFlowActive(d) && d.domainBurnout
				&& (now < d.overloadUntil || now < d.cooldownUntil[Techniques.DOMAIN_EXPANSION])) {
			s |= STATE_RCT_BURNOUT;
		}
		if (d.reinforcing && !d.impactUsed && now - d.reinforceActivatedTick <= Techniques.impactWindow(d, now)) {
			s |= STATE_IMPACT_WINDOW;
		}
		return s;
	}

	/**
	 * Decide se a energia deve ser enviada: estado mudou, máxima mudou, energia mudou mais de 1%,
	 * Ímpeto mudou 5 pontos, ou mudou pouco mas já se passaram 20 ticks.
	 */
	public static boolean shouldSync(SorcererData d, long now, int state) {
		if (state != d.lastSentState || d.maxEnergy != d.lastSentMax || d.maxStamina != d.lastSentMaxStamina) {
			return true;
		}
		int sDiff = Math.abs(d.stamina - d.lastSentStamina);
		if ((long) sDiff * 100 > d.maxStamina || (d.stamina == d.maxStamina && sDiff > 0)) {
			return true;
		}
		int diff = Math.abs(d.energy - d.lastSentEnergy);
		if ((long) diff * 100 > d.maxEnergy) {
			return true;
		}
		int mDiff = Math.abs(d.momentum - d.lastSentMomentum);
		if (mDiff >= 50 || (d.momentum == SorcererData.MOMENTUM_MAX && mDiff > 0)) {
			return true;
		}
		return (diff != 0 || mDiff != 0 || sDiff != 0) && now - d.lastSentTick >= 20;
	}

	public static void markSent(SorcererData d, long now, int state) {
		d.lastSentEnergy = d.energy;
		d.lastSentMax = d.maxEnergy;
		d.lastSentMomentum = d.momentum;
		d.lastSentStamina = d.stamina;
		d.lastSentMaxStamina = d.maxStamina;
		d.lastSentState = state;
		d.lastSentTick = now;
	}
}
