package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.SorcerersMod;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.AttrFormulas;
import com.sorcerersandcurses.logic.Combos;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Stamina;
import net.minecraft.world.effect.MobEffects;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.technique.PlayerTechniques;
import com.sorcerersandcurses.technique.PulseEntity;
import com.sorcerersandcurses.technique.SorcererEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Testes em jogo (servidor real, jogador simulado) das Fases 0, 1 e 2.
 * Rodam com {@code gradlew runGametest}; só são carregados com -Dfabric-api.gametest.
 */
public final class SorcererGameTests implements FabricGameTest {
	private static final ResourceLocation REINFORCE_DAMAGE = SorcerersMod.id("reinforce_damage");
	private static final ResourceLocation CONCENTRATE_ROOT = SorcerersMod.id("concentrate_root");

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	private static void checkNear(double expected, double actual, double eps, String what) {
		check(Math.abs(expected - actual) <= eps, what + ": esperado " + expected + ", obtido " + actual);
	}

	/** Jogador simulado com Energia Amaldiçoada liberada e reserva cheia. */
	private static ServerPlayer unlockedPlayer(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		d.energy = d.maxEnergy;
		p.setHealth(p.getMaxHealth());
		return p;
	}

	private static void remove(ServerPlayer p) {
		p.server.getPlayerList().remove(p);
	}

	// (a) Persistência: salvar e carregar o jogador (equivalente a sair e entrar no mundo).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void persistence(GameTestHelper helper) {
		ServerPlayer p1 = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p1);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.level = 12;
		d.xp = 345;
		d.unspentPoints = 7;
		d.trainingPoints = 500;
		d.purchasedPoints = 2;
		d.attributes[Attr.RES] = 20;
		d.attributes[Attr.RSV] = 10;
		d.attributes[Attr.FOR] = 5;
		d.grade = 1;
		d.momentum = 250;
		Techniques.learn(d, Techniques.DIVERGENT_FIST, true);
		d.masteryXp[Techniques.PULSE] = 321;
		d.slots[2] = Techniques.PULSE;
		d.markAttributesDirty();
		PlayerSorcerer.flush(p1, d, PlayerSorcerer.now(p1));
		d.energy = 15000;
		p1.setHealth(p1.getMaxHealth());

		check(d.maxEnergy == 28000, "maxEnergy com RSV=10 deveria ser 28000, obtido " + d.maxEnergy);
		checkNear(20.0 + 20 * AttrFormulas.RES_HEALTH, p1.getMaxHealth(), 1e-4, "vida máxima com RES=20 antes de salvar");

		CompoundTag tag = p1.saveWithoutId(new CompoundTag());
		tag.remove("UUID"); // o segundo jogador simulado mantém o próprio UUID no mundo

		ServerPlayer p2 = helper.makeMockServerPlayerInLevel();
		p2.load(tag);
		SorcererData l = SorcererAttachments.get(p2);

		check(l != d, "o segundo jogador deveria ter outro objeto SorcererData");
		check(l.level == 12, "level: " + l.level);
		check(l.xp == 345, "xp: " + l.xp);
		check(l.unspentPoints == 7, "unspentPoints: " + l.unspentPoints);
		check(l.trainingPoints == 500, "trainingPoints: " + l.trainingPoints);
		check(l.purchasedPoints == 2, "purchasedPoints: " + l.purchasedPoints);
		check(Arrays.equals(l.attributes, d.attributes),
				"attributes: " + Arrays.toString(l.attributes) + " != " + Arrays.toString(d.attributes));
		check(l.grade == 1, "grade: " + l.grade);
		check(l.storyFlags == d.storyFlags && l.hasFlag(StoryFlags.CE_UNLOCKED), "storyFlags: " + l.storyFlags);
		check(l.energy == 15000, "energy: " + l.energy);
		check(l.momentum == 250, "momentum: " + l.momentum);
		check(l.race == d.race && l.clan == d.clan && l.sorcererClass == d.sorcererClass
				&& l.specialization == d.specialization, "origem (raça/clã/classe/especialização)");
		check(!l.reinforcing && !l.concentrating, "estado de execução não deveria ser salvo");
		check(Techniques.knows(l, Techniques.DIVERGENT_FIST), "Punho Divergente aprendido deveria persistir");
		check(l.masteryXp[Techniques.PULSE] == 321, "maestria do Pulso: " + l.masteryXp[Techniques.PULSE]);
		check(Arrays.equals(l.slots, d.slots), "slots: " + Arrays.toString(l.slots));

		// Vida extra do RES: modificador permanente salvo com o jogador e carregado antes da vida.
		check(p2.getMaxHealth() > 20f, "vida máxima após carregar deveria ser > 20, obtido " + p2.getMaxHealth());
		checkNear(20.0 + 20 * AttrFormulas.RES_HEALTH, p2.getMaxHealth(), 1e-4, "vida máxima após carregar");
		checkNear(20.0 + 20 * AttrFormulas.RES_HEALTH, p2.getHealth(), 1e-4, "vida atual após carregar (não pode ser cortada para 20)");

		// Login real: onSpawn reaplica tudo sem duplicar os modificadores.
		PlayerSorcerer.onSpawn(p2, false);
		checkNear(20.0 + 20 * AttrFormulas.RES_HEALTH, p2.getMaxHealth(), 1e-4, "vida máxima após onSpawn");
		check(l.maxEnergy == 28000, "maxEnergy após onSpawn: " + l.maxEnergy);

		remove(p1);
		remove(p2);
		helper.succeed();
	}

	// (b) Reforço corporal: +dano de ataque e -10% de dano recebido.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void reinforcement(GameTestHelper helper) {
		ServerPlayer on = unlockedPlayer(helper);
		ServerPlayer off = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(on);

		AttributeInstance attack = on.getAttribute(Attributes.ATTACK_DAMAGE);
		double baseAttack = on.getAttributeValue(Attributes.ATTACK_DAMAGE);
		PlayerSorcerer.setReinforcing(on, d, true);
		check(d.reinforcing, "reforço deveria ligar com EA liberada e energia > 0");
		check(attack.hasModifier(REINFORCE_DAMAGE), "modificador de ATTACK_DAMAGE do reforço ausente");
		// Reforço I com CTL 0: +2 pontos em FOR, RES e AGI, e +15% no dano total.
		int bonus = Techniques.reinforceAttrBonus(1, 0f);
		check(d.reinforceAttrBonus == bonus, "pontos do reforço: " + d.reinforceAttrBonus);
		checkNear((baseAttack + bonus * AttrFormulas.FOR_ATTACK_DAMAGE) * (1 + EnergyLogic.REINFORCE_DAMAGE_BONUS),
				on.getAttributeValue(Attributes.ATTACK_DAMAGE), 1e-4, "dano de ataque com reforço");
		checkNear(20.0, on.getMaxHealth(), 1e-4, "o reforço não pode aumentar a vida máxima");

		// generic_kill ignora a invulnerabilidade de spawn do jogador recém-criado e a armadura,
		// então a única redução é a do reforço (aplicada no mixin em actuallyHurt).
		float hOn = on.getHealth();
		float hOff = off.getHealth();
		on.hurt(on.damageSources().genericKill(), 10f);
		off.hurt(off.damageSources().genericKill(), 10f);
		float lostOn = hOn - on.getHealth();
		float lostOff = hOff - off.getHealth();
		checkNear(10.0, lostOff, 1e-3, "dano sem reforço");
		checkNear(10.0 * EnergyLogic.REINFORCE_DAMAGE_TAKEN, lostOn, 1e-3, "dano com reforço");

		PlayerSorcerer.setReinforcing(on, d, false);
		check(!d.reinforcing, "reforço deveria desligar");
		check(!attack.hasModifier(REINFORCE_DAMAGE), "modificador do reforço deveria ser removido");
		checkNear(baseAttack, on.getAttributeValue(Attributes.ATTACK_DAMAGE), 1e-4, "dano de ataque sem reforço");
		checkNear(20.0, on.getMaxHealth(), 1e-4, "vida máxima volta ao desligar");
		check(d.reinforceAttrBonus == 0, "pontos do reforço deveriam sair ao desligar");

		// Sem EA liberada o reforço não liga.
		ServerPlayer locked = helper.makeMockServerPlayerInLevel();
		SorcererData dl = SorcererAttachments.get(locked);
		dl.energy = 5000;
		PlayerSorcerer.setReinforcing(locked, dl, true);
		check(!dl.reinforcing, "reforço não deveria ligar sem ce_unlocked");

		remove(on);
		remove(off);
		remove(locked);
		helper.succeed();
	}

	// (c) Concentração: trava o movimento; receber dano interrompe.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void concentration(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
		double baseSpeed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
		check(baseSpeed > 0, "velocidade base deveria ser > 0");

		PlayerSorcerer.setConcentrating(p, d, true);
		check(d.concentrating, "concentração deveria ligar");
		check(speed.hasModifier(CONCENTRATE_ROOT), "modificador de MOVEMENT_SPEED ausente");
		checkNear(0.0, p.getAttributeValue(Attributes.MOVEMENT_SPEED), 1e-9, "velocidade concentrando");

		p.hurt(p.damageSources().genericKill(), 1f);
		check(!d.concentrating, "receber dano deveria interromper a concentração");
		check(!speed.hasModifier(CONCENTRATE_ROOT), "modificador de concentração deveria sair após o dano");
		checkNear(baseSpeed, p.getAttributeValue(Attributes.MOVEMENT_SPEED), 1e-9, "velocidade após interromper");
		check(d.inCombat(PlayerSorcerer.now(p)), "dano deveria colocar em combate");

		remove(p);
		helper.succeed();
	}

	// (d) Sobrecarga: gastar mais de 80% da reserva em 10 s.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void overload(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		check(d.maxEnergy == 10000, "maxEnergy base: " + d.maxEnergy);

		check(EnergyLogic.trySpend(d, 4500, now), "primeiro gasto (45%) deveria passar");
		check(!d.overloaded(now), "45% não deveria sobrecarregar");
		check(EnergyLogic.trySpend(d, 4000, now), "segundo gasto (40%) deveria passar");
		check(d.overloaded(now), "85% em sequência deveria sobrecarregar");
		check(now < d.regenPenaltyUntil, "sobrecarga deveria penalizar a regeneração");
		int state = EnergyLogic.stateBits(d, now);
		check((state & EnergyLogic.STATE_OVERLOADED) != 0, "bit de estado SOBRECARGA ausente");
		check(!EnergyLogic.trySpend(d, 99999, now), "gasto maior que a energia deveria falhar");

		// Equivalente a /sc energy spend 90 num jogador cheio.
		ServerPlayer p2 = unlockedPlayer(helper);
		SorcererData d2 = SorcererAttachments.get(p2);
		check(EnergyLogic.trySpend(d2, 9000, now), "gasto de 90% deveria passar");
		check(d2.overloaded(now), "90% de uma vez deveria sobrecarregar");

		remove(p);
		remove(p2);
		helper.succeed();
	}

	// (e) Ações do cliente (botões da Ficha), validadas no servidor.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void clientActions(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.trainingPoints = 500;
		int unspent = d.unspentPoints;
		check(unspent == 3, "pontos iniciais: " + unspent);

		PlayerSorcerer.handleAction(p, ActionPayload.ALLOCATE_POINT, (byte) Attr.RES);
		check(d.unspentPoints == unspent - 1, "ALLOCATE deveria gastar 1 ponto livre");
		check(d.attributes[Attr.RES] == 1, "RES após ALLOCATE: " + d.attributes[Attr.RES]);
		checkNear(20.0 + AttrFormulas.RES_HEALTH, p.getMaxHealth(), 1e-4, "vida máxima após 1 ponto em RES");

		PlayerSorcerer.handleAction(p, ActionPayload.ALLOCATE_POINT, (byte) 99);
		check(d.unspentPoints == unspent - 1, "ALLOCATE com atributo inválido deveria ser ignorado");

		PlayerSorcerer.handleAction(p, ActionPayload.ALLOCATE_POINT, (byte) Attr.RSV);
		PlayerSorcerer.handleAction(p, ActionPayload.ALLOCATE_POINT, (byte) Attr.RSV);
		check(d.unspentPoints == 0, "pontos livres deveriam acabar");
		check(d.maxEnergy == 10000 + 2 * 1800, "maxEnergy com RSV=2: " + d.maxEnergy);
		PlayerSorcerer.handleAction(p, ActionPayload.ALLOCATE_POINT, (byte) Attr.FOR);
		check(d.attributes[Attr.FOR] == 0, "ALLOCATE sem pontos livres deveria ser ignorado");

		PlayerSorcerer.handleAction(p, ActionPayload.BUY_POINT_TP, (byte) Attr.FOR);
		check(d.trainingPoints == 400 && d.purchasedPoints == 1 && d.attributes[Attr.FOR] == 1,
				"1ª compra (100 TP): tp=" + d.trainingPoints + " comprados=" + d.purchasedPoints);
		PlayerSorcerer.handleAction(p, ActionPayload.BUY_POINT_TP, (byte) Attr.FOR);
		check(d.trainingPoints == 280 && d.purchasedPoints == 2 && d.attributes[Attr.FOR] == 2,
				"2ª compra (120 TP): tp=" + d.trainingPoints);
		checkNear(1.0 + 2 * AttrFormulas.FOR_ATTACK_DAMAGE, p.getAttributeValue(Attributes.ATTACK_DAMAGE), 1e-4, "dano de ataque com FOR=2");
		PlayerSorcerer.handleAction(p, ActionPayload.BUY_POINT_TP, (byte) Attr.FOR);
		check(d.trainingPoints == 140 && d.purchasedPoints == 3, "3ª compra (140 TP): tp=" + d.trainingPoints);
		PlayerSorcerer.handleAction(p, ActionPayload.BUY_POINT_TP, (byte) Attr.FOR);
		check(d.trainingPoints == 140 && d.purchasedPoints == 3 && d.attributes[Attr.FOR] == 3,
				"compra sem TP suficiente (160) deveria ser ignorada");

		// Teclas R e G pelo mesmo caminho do pacote.
		PlayerSorcerer.handleAction(p, ActionPayload.TOGGLE_REINFORCE, (byte) 0);
		check(d.reinforcing, "TOGGLE_REINFORCE deveria ligar");
		PlayerSorcerer.handleAction(p, ActionPayload.TOGGLE_REINFORCE, (byte) 0);
		check(!d.reinforcing, "TOGGLE_REINFORCE deveria desligar");
		PlayerSorcerer.handleAction(p, ActionPayload.CONCENTRATE_START, (byte) 0);
		check(d.concentrating, "CONCENTRATE_START deveria ligar");
		PlayerSorcerer.handleAction(p, ActionPayload.CONCENTRATE_STOP, (byte) 0);
		check(!d.concentrating, "CONCENTRATE_STOP deveria desligar");

		remove(p);
		helper.succeed();
	}

	private static Zombie dummy(GameTestHelper helper, double x, double y, double z) {
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(x, y, z));
		com.sorcerersandcurses.player.MobGradeEvents.assign(zombie, com.sorcerersandcurses.logic.Grade.GRADE_4, true);
		zombie.setNoAi(true);
		zombie.setNoGravity(true);
		zombie.setHealth(zombie.getMaxHealth());
		return zombie;
	}

	// (f) Pulso: custo, recarga, projétil acerta e dá maestria.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void pulse(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		int before = d.energy;
		PlayerSorcerer.handleAction(p, ActionPayload.USE_SLOT, (byte) 0);
		check(d.energy == before - Techniques.cost(d, Techniques.PULSE), "Pulso deveria custar " + Techniques.cost(d, Techniques.PULSE));
		check(d.cooldownUntil[Techniques.PULSE] > now, "Pulso deveria entrar em recarga");
		int afterFirst = d.energy;
		PlayerSorcerer.handleAction(p, ActionPayload.USE_SLOT, (byte) 0);
		check(d.energy == afterFirst, "Pulso em recarga não deveria gastar");

		// Projétil manual em direção a um zumbi parado.
		Zombie zombie = dummy(helper, 1.5, 2, 6.5);
		float max = zombie.getHealth();
		PulseEntity pulse = new PulseEntity(SorcererEntities.PULSE, helper.getLevel());
		pulse.setOwner(p);
		pulse.setDamage(6f);
		Vec3 start = helper.absoluteVec(new Vec3(1.5, 2.5, 1.5));
		pulse.setPos(start.x, start.y, start.z);
		pulse.setDeltaMovement(0, 0, Techniques.PULSE_SPEED);
		helper.getLevel().addFreshEntity(pulse);
		int xpBefore = d.masteryXp[Techniques.PULSE];
		helper.succeedWhen(() -> {
			check(zombie.getHealth() < max, "Pulso deveria ferir o zumbi");
			check(d.masteryXp[Techniques.PULSE] > xpBefore, "acerto em hostil deveria dar maestria");
			remove(p);
		});
	}

	// (g) Esquiva: i-frames anulam o golpe, dão maestria e respeitam a recarga.
	// O jogador simulado tem invulnerabilidade de spawn, então o filtro de dano é chamado direto.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void dodge(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 1.5, 2, 1.5);
		long now = PlayerSorcerer.now(p);

		PlayerSorcerer.handleAction(p, ActionPayload.DODGE, (byte) 0);
		check(d.dodgeInvulnUntil == now + Techniques.DODGE_IFRAMES, "esquiva deveria dar i-frames");
		check(PlayerTechniques.dodged(p, d, p.damageSources().mobAttack(zombie), now), "golpe nos i-frames deveria ser anulado");
		check(d.masteryXp[Techniques.DODGE] == Techniques.xpPerHit(Techniques.DODGE), "esquiva perfeita deveria dar maestria");
		PlayerTechniques.dodged(p, d, p.damageSources().mobAttack(zombie), now);
		check(d.masteryXp[Techniques.DODGE] == Techniques.xpPerHit(Techniques.DODGE), "maestria só uma vez por esquiva");
		check(!PlayerTechniques.dodged(p, d, p.damageSources().genericKill(), now), "/kill ignora a esquiva");
		check(!PlayerTechniques.dodged(p, d, p.damageSources().mobAttack(zombie), now + Techniques.DODGE_IFRAMES),
				"depois dos i-frames o golpe passa");

		long cd = d.cooldownUntil[Techniques.DODGE];
		d.dodgeInvulnUntil = 0;
		PlayerSorcerer.handleAction(p, ActionPayload.DODGE, (byte) 0);
		check(d.dodgeInvulnUntil == 0 && d.cooldownUntil[Techniques.DODGE] == cd, "esquiva em recarga deveria ser recusada");
		remove(p);
		helper.succeed();
	}

	// (h) Impacto Ressonante: golpe logo após ligar o reforço = 2,5× e devolve 10% de EA.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void resonantImpact(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		Zombie a = dummy(helper, 1.5, 2, 1.5);
		Zombie b = dummy(helper, 3.5, 2, 1.5);
		d.critChance = 0f;
		d.energy = d.maxEnergy / 2;

		PlayerSorcerer.setReinforcing(p, d, true);
		long now = PlayerSorcerer.now(p);
		PlayerTechniques.onMeleeAttack(p, d, a, now);
		check(d.energy == d.maxEnergy / 2 + d.maxEnergy / 10, "Impacto deveria devolver 10% da EA: " + d.energy);
		float ha = a.getHealth();
		// 4 de dano: a armadura do zumbi (2) reduz proporcionalmente, então a razão fica exata.
		a.hurt(p.damageSources().playerAttack(p), 4f);
		float lostA = ha - a.getHealth();

		// Mesmo golpe sem Impacto (janela já usada).
		PlayerTechniques.onMeleeAttack(p, d, b, now);
		float hb = b.getHealth();
		b.hurt(p.damageSources().playerAttack(p), 4f);
		float lostB = hb - b.getHealth();
		check(lostB > 0f, "golpe normal deveria ferir");
		checkNear(lostB * Techniques.IMPACT_MULTIPLIER, lostA, 0.05, "dano do Impacto");
		remove(p);
		helper.succeed();
	}

	// (i) Punho Divergente: o segundo impacto chega alguns ticks depois do golpe.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void divergentFist(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 1.5, 2, 1.5);
		d.critChance = 0f;

		PlayerSorcerer.handleAction(p, ActionPayload.USE_SLOT, (byte) 1);
		check(d.fistPrimedUntil == 0, "Punho Divergente não aprendido não deveria preparar");
		Techniques.learn(d, Techniques.DIVERGENT_FIST, true);
		int before = d.energy;
		PlayerSorcerer.handleAction(p, ActionPayload.USE_SLOT, (byte) 1);
		long now = PlayerSorcerer.now(p);
		check(d.fistPrimedUntil > now, "Punho Divergente deveria ficar preparado");
		check(d.energy == before - Techniques.cost(d, Techniques.DIVERGENT_FIST), "custo do Punho Divergente");

		PlayerTechniques.onMeleeAttack(p, d, zombie, now);
		check(d.fistPrimedUntil == 0, "o golpe deveria soltar o Punho Divergente");
		float max = zombie.getMaxHealth();
		helper.succeedWhen(() -> {
			check(zombie.getHealth() < max, "segundo impacto deveria ferir o zumbi");
			check(d.masteryXp[Techniques.DIVERGENT_FIST] > 0, "segundo impacto em hostil deveria dar maestria");
			remove(p);
		});
	}

	// (j) Bloqueio: reduz golpes de frente conforme a RES, não bloqueia pelas costas e custa EA.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void block(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.attributes[Attr.RES] = 20;
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		p.moveTo(at.x, at.y, at.z, 0f, 0f); // olhando para +Z
		Zombie front = dummy(helper, 2.5, 2, 5.5);
		Zombie back = dummy(helper, 2.5, 2, 0.5);

		check(PlayerTechniques.blockMultiplier(p, d, p.damageSources().mobAttack(front)) == 1f, "sem segurar não bloqueia");
		double baseSpeed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
		PlayerSorcerer.handleAction(p, ActionPayload.BLOCK_START, (byte) 0);
		check(d.blocking, "BLOCK_START deveria ligar o bloqueio");
		check(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < baseSpeed, "bloqueando deveria ficar mais lento");

		int energy = d.energy;
		float expected = 1f - Techniques.blockReduction(d.effective[Attr.RES]);
		checkNear(0.42, Techniques.blockReduction(20f), 1e-6, "redução com RES 20");
		checkNear(expected, PlayerTechniques.blockMultiplier(p, d, p.damageSources().mobAttack(front)), 1e-5, "golpe de frente");
		check(d.energy == energy - Techniques.BLOCK_HIT_COST, "bloquear deveria custar EA: " + d.energy);
		check(PlayerTechniques.blockMultiplier(p, d, p.damageSources().mobAttack(back)) == 1f, "pelas costas não bloqueia");
		check(PlayerTechniques.blockMultiplier(p, d, p.damageSources().genericKill()) == 1f, "/kill não é bloqueado");

		d.energy = 0;
		checkNear(1f - (1f - expected) * 0.5f, PlayerTechniques.blockMultiplier(p, d, p.damageSources().mobAttack(front)), 1e-5,
				"sem EA bloqueia metade");

		PlayerSorcerer.handleAction(p, ActionPayload.BLOCK_STOP, (byte) 0);
		check(!d.blocking, "BLOCK_STOP deveria desligar");
		checkNear(baseSpeed, p.getAttributeValue(Attributes.MOVEMENT_SPEED), 1e-9, "velocidade volta ao soltar");
		remove(p);
		helper.succeed();
	}

	// (k) Foco cai quando a janela do Impacto passa sem acerto.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void focusLost(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		d.focusUntil = now + Techniques.FOCUS_TICKS;
		d.impactStreak = 2;
		PlayerSorcerer.setReinforcing(p, d, true);
		PlayerSorcerer.update(p, d, now + 20);
		check(d.focusUntil == 0, "Foco deveria cair sem acerto na janela");
		check(d.impactStreak == 0, "sequência deveria zerar");
		remove(p);
		helper.succeed();
	}

	// (l) Investida: esquiva para frente + golpe = ×1,75.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void dashStrike(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		Zombie a = dummy(helper, 1.5, 2, 1.5);
		Zombie b = dummy(helper, 3.5, 2, 1.5);
		d.critChance = 0f;
		long now = PlayerSorcerer.now(p);

		PlayerSorcerer.handleAction(p, ActionPayload.DODGE, (byte) 1);
		check(d.dashStrikeUntil == now + Techniques.DASH_STRIKE_WINDOW, "esquiva para frente deveria abrir a janela");
		PlayerTechniques.onMeleeAttack(p, d, a, now);
		float ha = a.getHealth();
		a.hurt(p.damageSources().playerAttack(p), 4f);
		float lostA = ha - a.getHealth();

		PlayerTechniques.onMeleeAttack(p, d, b, now);
		float hb = b.getHealth();
		b.hurt(p.damageSources().playerAttack(p), 4f);
		float lostB = hb - b.getHealth();
		check(lostB > 0f, "golpe normal deveria ferir");
		checkNear(lostB * Techniques.DASH_STRIKE_MULTIPLIER, lostA, 0.05, "dano da investida");

		// Esquiva para trás não abre a janela.
		d.cooldownUntil[Techniques.DODGE] = 0;
		d.dashStrikeUntil = 0;
		PlayerSorcerer.handleAction(p, ActionPayload.DODGE, (byte) 0);
		check(d.dashStrikeUntil == 0, "esquiva para trás não é investida");
		remove(p);
		helper.succeed();
	}

	/** Jogador parado olhando para +Z (yaw 0) no ponto (x, 2, z) da estrutura de teste. */
	private static void place(GameTestHelper helper, ServerPlayer p, double x, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, 2, z));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
	}

	// (m) Estamina: soco gasta proporcional ao dano; sem estamina o golpe sai fraco.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void stamina(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.critChance = 0f;
		Zombie a = dummy(helper, 1.5, 2, 1.5);
		Zombie b = dummy(helper, 3.5, 2, 1.5);
		int max = d.maxStamina;
		check(d.stamina == max, "estamina cheia: " + d.stamina);

		float ha = a.getHealth();
		a.hurt(p.damageSources().playerAttack(p), 4f);
		float normal = ha - a.getHealth();
		check(d.stamina == max - Stamina.meleeCost(4f, false), "soco de 4 deveria custar " + Stamina.meleeCost(4f, false)
				+ ", estamina " + d.stamina);

		d.stamina = 100;
		float hb = b.getHealth();
		b.hurt(p.damageSources().playerAttack(p), 4f);
		float weak = hb - b.getHealth();
		check(d.stamina == 0, "golpe exausto zera a estamina");
		checkNear(normal * Stamina.EXHAUSTED_MULTIPLIER, weak, 0.05, "golpe sem estamina");

		// Esquiva também custa; sem estamina é recusada.
		d.stamina = Stamina.DODGE_COST - 1;
		PlayerSorcerer.handleAction(p, ActionPayload.DODGE, (byte) 0);
		check(d.dodgeInvulnUntil == 0, "esquiva sem estamina deveria ser recusada");
		d.stamina = max;
		PlayerSorcerer.handleAction(p, ActionPayload.DODGE, (byte) 0);
		check(d.stamina == max - Stamina.DODGE_COST, "esquiva deveria custar " + Stamina.DODGE_COST);
		remove(p);
		helper.succeed();
	}

	// (n) Quebra de guarda: a estamina zera bloqueando, o bloqueio desliga e só volta com a barra cheia.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void guardBreak(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		place(helper, p, 2.5, 2.5);
		Zombie front = dummy(helper, 2.5, 2, 5.5);
		PlayerSorcerer.setBlocking(p, d, true);
		d.stamina = 500;
		PlayerTechniques.blockMultiplier(p, d, p.damageSources().mobAttack(front), 10f);
		check(d.guardBroken, "estamina zerada bloqueando deveria quebrar a guarda");
		check(!d.blocking, "guarda quebrada desliga o bloqueio");
		PlayerSorcerer.handleAction(p, ActionPayload.BLOCK_START, (byte) 0);
		check(!d.blocking, "não bloqueia com a guarda quebrada");
		check((EnergyLogic.stateBits(d, PlayerSorcerer.now(p)) & EnergyLogic.STATE_GUARD_BROKEN) != 0, "bit GUARDA QUEBRADA");

		d.stamina = d.maxStamina;
		Stamina.update(d, PlayerSorcerer.now(p) + 100);
		check(!d.guardBroken, "barra cheia devolve a guarda");
		PlayerSorcerer.handleAction(p, ActionPayload.BLOCK_START, (byte) 0);
		check(d.blocking, "volta a bloquear com a barra cheia");
		remove(p);
		helper.succeed();
	}

	// (o) Aparada: corpo a corpo logo no começo do bloqueio anula o dano e o próximo golpe pune (×1,5).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void parry(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.critChance = 0f;
		place(helper, p, 2.5, 2.5);
		Zombie front = dummy(helper, 2.5, 2, 4.5);
		Zombie other = dummy(helper, 4.5, 2, 4.5);
		long now = PlayerSorcerer.now(p);

		PlayerSorcerer.setBlocking(p, d, true);
		// Projétil não é aparado (só corpo a corpo).
		PulseEntity pulse = new PulseEntity(SorcererEntities.PULSE, helper.getLevel());
		pulse.setOwner(front);
		pulse.setPos(front.getX(), front.getY(), front.getZ());
		check(!PlayerTechniques.tryParry(p, d, p.damageSources().mobProjectile(pulse, front), now), "projétil não é aparado");
		check(PlayerTechniques.tryParry(p, d, p.damageSources().mobAttack(front), now), "golpe corpo a corpo deveria ser aparado");
		check(front.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "atacante deveria perder a guarda (lentidão)");
		check(!PlayerTechniques.tryParry(p, d, p.damageSources().mobAttack(front), now), "uma aparada por bloqueio");

		// Punição: próximo golpe no atacante ×1,5, comparado ao mesmo golpe em outro alvo.
		PlayerSorcerer.setBlocking(p, d, false);
		float hf = front.getHealth();
		front.hurt(p.damageSources().playerAttack(p), 4f);
		float punished = hf - front.getHealth();
		float ho = other.getHealth();
		other.hurt(p.damageSources().playerAttack(p), 4f);
		float normal = ho - other.getHealth();
		checkNear(normal * Techniques.PARRY_PUNISH_MULTIPLIER, punished, 0.05, "golpe de punição");

		// Fora da janela não apara.
		d.lastBlockEndTick = now - 100;
		PlayerSorcerer.setBlocking(p, d, true);
		check(!PlayerTechniques.tryParry(p, d, p.damageSources().mobAttack(front), now + Techniques.PARRY_WINDOW + 1),
				"depois da janela é bloqueio comum");
		remove(p);
		helper.succeed();
	}

	// (p) Ataque forte: prepara, bate mais forte, gasta mais estamina e conta como F no combo.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void heavyAttack(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.critChance = 0f;
		place(helper, p, 2.5, 2.5);
		Zombie target = dummy(helper, 2.5, 2, 4.5);
		long now = PlayerSorcerer.now(p);

		PlayerSorcerer.handleAction(p, ActionPayload.HEAVY_ATTACK, (byte) 0);
		check(d.heavyCharging() && d.heavyDueTick == now + Techniques.HEAVY_WINDUP, "ataque forte deveria preparar");
		PlayerSorcerer.handleAction(p, ActionPayload.BLOCK_START, (byte) 0);
		check(!d.blocking, "não bloqueia preparando o ataque forte");
		int stamina = d.stamina;
		float h = target.getHealth();
		PlayerTechniques.resolveHeavy(p, d, now + Techniques.HEAVY_WINDUP);
		check(!d.heavyCharging(), "preparação deveria terminar");
		check(target.getHealth() < h, "ataque forte deveria acertar o alvo à frente");
		check(stamina - d.stamina >= Stamina.HEAVY_EXTRA, "ataque forte gasta mais estamina: " + (stamina - d.stamina));
		check(d.comboLen == 1 && Combos.hitAt(d.comboSeq, 0) == Combos.HEAVY, "deveria contar F no combo");
		remove(p);
		helper.succeed();
	}

	// (q) Combo L L F: o golpe que fecha ganha ×1,3.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void combo(GameTestHelper helper) {
		ServerPlayer p = unlockedPlayer(helper);
		SorcererData d = SorcererAttachments.get(p);
		d.critChance = 0f;
		Zombie a = dummy(helper, 1.5, 2, 1.5);
		Zombie b = dummy(helper, 3.5, 2, 1.5);
		long now = PlayerSorcerer.now(p);
		PlayerTechniques.onMeleeAttack(p, d, a, now);
		PlayerTechniques.onMeleeAttack(p, d, a, now);
		d.resolvingHeavy = true;
		PlayerTechniques.onMeleeAttack(p, d, a, now);
		check(d.pendingCombo == Combos.RUPTURE && d.pendingComboTick == now, "L L F deveria fechar a Sequência Ruptura");
		float ha = a.getHealth();
		a.hurt(p.damageSources().playerAttack(p), 4f);
		float combo = ha - a.getHealth();
		float hb = b.getHealth();
		b.hurt(p.damageSources().playerAttack(p), 4f);
		float plain = hb - b.getHealth();
		d.resolvingHeavy = false;
		checkNear(plain * Combos.multiplier(Combos.RUPTURE), combo, 0.05, "dano do golpe que fecha o combo");
		remove(p);
		helper.succeed();
	}
}
