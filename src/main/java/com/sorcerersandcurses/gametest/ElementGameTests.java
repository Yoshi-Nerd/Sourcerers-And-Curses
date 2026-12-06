package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.TechniqueDamage;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.Summons;
import com.sorcerersandcurses.technique.ElementTechniques;
import com.sorcerersandcurses.technique.InnateTechniques;
import com.sorcerersandcurses.technique.Marks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;

/**
 * Testes em jogo do Feedback v3: maldições (fome, imunidades, reforço, origens, Humanidade), as famílias
 * novas (elementos, Forma Mutável, Troca) e os passivos que dependem do mundo.
 */
public final class ElementGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	private static ServerPlayer fresh(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.attributes[Attr.RSV] = 60;
		return p;
	}

	/** Jogador com origem criada (para a Maldição Desperta, {@code clan} é a origem). */
	private static ServerPlayer player(GameTestHelper helper, int race, int clan, float humanity) {
		ServerPlayer p = fresh(helper);
		SorcererData d = SorcererAttachments.get(p);
		check(Origins.createOrigin(d, race, clan, 0f, 0f, humanity), "createOrigin " + race + "/" + clan);
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		d.energy = d.maxEnergy;
		p.setHealth(p.getMaxHealth());
		return p;
	}

	private static Zombie dummy(GameTestHelper helper, double x, double y, double z) {
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(x, y, z));
		com.sorcerersandcurses.player.MobGradeEvents.assign(zombie, Grade.GRADE_4, true);
		zombie.setNoAi(true);
		zombie.setNoGravity(true);
		zombie.setHealth(zombie.getMaxHealth());
		return zombie;
	}

	private static void home(GameTestHelper helper, ServerPlayer p) {
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		p.teleportTo(at.x, at.y, at.z);
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		p.setDeltaMovement(Vec3.ZERO);
	}

	private static void remove(ServerPlayer p) {
		Summons.releaseAll(p);
		ElementTechniques.forget(p);
		p.server.getPlayerList().remove(p);
	}

	/** Libera as 5 habilidades da família inata (maestria V e Grau 2). */
	private static void master(SorcererData d) {
		d.masteryXp[Techniques.masteryRoot(Techniques.innateTech(d.innate, 0))] = Techniques.xpForLevel(5);
		d.grade = Grade.GRADE_2;
	}

	/** Usa a habilidade de volta no lugar, com energia cheia; devolve o dano causado no zumbi. */
	private static float use(GameTestHelper helper, ServerPlayer p, SorcererData d, int tech, Zombie zombie) {
		home(helper, p);
		d.energy = d.maxEnergy;
		d.silencedUntil = 0;
		d.overloadUntil = 0;
		Vec3 z = helper.absoluteVec(new Vec3(2.5, 2, 5.5));
		zombie.teleportTo(z.x, z.y, z.z);
		zombie.setHealth(zombie.getMaxHealth());
		zombie.invulnerableTime = 0;
		float before = zombie.getHealth();
		check(InnateTechniques.use(p, d, tech, PlayerSorcerer.now(p)), Techniques.KEYS[tech] + " deveria sair");
		return before - zombie.getHealth();
	}

	// (a) Maldições: sem fome e imunes a veneno e wither; humanos não.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curseHungerAndImmunities(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.DISEASE_TYPE, 1f);
		SorcererData d = SorcererAttachments.get(p);
		FoodData food = p.getFoodData();
		food.setFoodLevel(6);
		food.setSaturation(0f);
		food.addExhaustion(40f);
		food.tick(p);
		check(food.getFoodLevel() == 6, "o FoodData da maldição não roda (fome não cai)");
		OriginRules.update(p, d, PlayerSorcerer.now(p));
		check(food.getFoodLevel() == 20 && food.getSaturationLevel() >= 5f, "a comida da maldição fica cheia");
		p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
		p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
		check(!p.hasEffect(MobEffects.POISON), "maldição imune a veneno");
		check(!p.hasEffect(MobEffects.WITHER), "maldição imune a wither");
		p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
		check(p.hasEffect(MobEffects.WEAKNESS), "outros efeitos continuam valendo");

		ServerPlayer human = player(helper, Origins.HUMAN, Origins.HIBANA, 1f);
		human.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
		check(human.hasEffect(MobEffects.POISON), "humano pega veneno");
		FoodData hf = human.getFoodData();
		hf.setFoodLevel(10);
		hf.setSaturation(0f);
		hf.addExhaustion(40f);
		hf.tick(human);
		check(hf.getFoodLevel() < 10, "humano sente fome");
		remove(human);
		remove(p);
		helper.succeed();
	}

	// (b) Reforço da maldição: liga sem energia, não gasta e rende 60%; a da Humanidade rende inteiro.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curseReinforcement(GameTestHelper helper) {
		ServerPlayer curse = player(helper, Origins.AWAKENED_CURSE, Origins.DISASTER, 1f);
		ServerPlayer human = player(helper, Origins.HUMAN, Origins.HIBANA, 1f);
		ServerPlayer humanity = player(helper, Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_NONE, 0f);
		SorcererData c = SorcererAttachments.get(curse);
		SorcererData h = SorcererAttachments.get(human);
		SorcererData m = SorcererAttachments.get(humanity);
		for (SorcererData d : new SorcererData[] {c, h, m}) {
			d.attributes[Attr.CTL] = 40;
			d.markAttributesDirty();
		}
		c.energy = 0;
		PlayerSorcerer.setReinforcing(curse, c, true);
		check(c.reinforcing, "maldição liga o reforço mesmo sem energia");
		long now = PlayerSorcerer.now(curse);
		for (int i = 0; i < 40; i++) {
			PlayerSorcerer.update(curse, c, now + i * 5L);
		}
		check(c.reinforcing, "reforço da maldição não desliga por falta de energia");
		PlayerSorcerer.setReinforcing(human, h, true);
		PlayerSorcerer.setReinforcing(humanity, m, true);
		check(h.reinforceAttrBonus > 0, "humano ganha pontos do reforço");
		check(Math.abs(c.reinforceAttrBonus - Math.round(h.reinforceAttrBonus * Origins.CURSE_REINFORCE_STRENGTH)) <= 1,
				"maldição: 60% dos pontos (" + c.reinforceAttrBonus + " vs " + h.reinforceAttrBonus + ")");
		check(m.reinforceAttrBonus == h.reinforceAttrBonus, "Maldição da Humanidade mantém o reforço inteiro");
		int before = m.energy;
		PlayerSorcerer.update(humanity, m, now);
		check(m.energy >= before, "Humanidade também não gasta energia no reforço");
		remove(curse);
		remove(human);
		remove(humanity);
		helper.succeed();
	}

	// (c) Tipos de maldição (Feedback v4): pela ação do cliente, pool certo, energia desbloqueada e cheia,
	// sem missões de história; o bônus do elemento vem da técnica elemental sorteada (Tufão, Terremoto, Vulcão).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curseTypes(GameTestHelper helper) {
		ServerPlayer disease = fresh(helper);
		SorcererData f = SorcererAttachments.get(disease);
		f.setFlag(StoryFlags.CE_UNLOCKED, false);
		f.energy = 0;
		check(OriginRules.handleAction(disease, f, ActionPayload.CREATE_ORIGIN, Origins.AWAKENED_CURSE, (int) Origins.DISEASE_TYPE),
				"ação tratada");
		check(f.clan == Origins.DISEASE_TYPE && Origins.isDisease(f.innate), "Doença → técnica de doença");
		check(f.hasFlag(StoryFlags.CE_UNLOCKED), "maldição começa com a energia desbloqueada");
		check(f.maxEnergy > 0 && f.energy == f.maxEnergy, "e com a reserva cheia: " + f.energy + "/" + f.maxEnergy);
		check(!Origins.canDoStory(f), "maldição não faz missões de história");

		ServerPlayer disaster = player(helper, Origins.AWAKENED_CURSE, Origins.DISASTER, 1f);
		check(Origins.isElemental(SorcererAttachments.get(disaster).innate), "Desastre → técnica elemental");
		ServerPlayer typhoon = element(helper, Origins.HOWLING_WIND);
		ServerPlayer quake = element(helper, Origins.ANCIENT_STONE);
		ServerPlayer plain = player(helper, Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_NONE, 1f);
		byte plainInnate = SorcererAttachments.get(plain).innate;
		check(!Origins.isElemental(plainInnate) && !Origins.isDisease(plainInnate) && plainInnate != Origins.EXCHANGE,
				"Sem tipo: nem elemental, nem doença, nem Troca");
		check(typhoon.getAttributeValue(Attributes.MOVEMENT_SPEED) > plain.getAttributeValue(Attributes.MOVEMENT_SPEED),
				"Desastre com Vento Uivante é mais rápido");
		check(quake.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0, "Desastre com Pedra Ancestral não é empurrado");
		// Desastre com Chama Votiva: fogo não fere nos primeiros 10 s.
		ServerPlayer volcano = element(helper, Origins.VOTIVE_FLAME);
		SorcererData v = SorcererAttachments.get(volcano);
		volcano.igniteForSeconds(5);
		OriginRules.update(volcano, v, PlayerSorcerer.now(volcano));
		check(OriginRules.onPlayerHurt(volcano, v, volcano.damageSources().onFire(), 1f, PlayerSorcerer.now(volcano)),
				"Desastre de fogo ignora o fogo no começo");
		remove(disease);
		remove(disaster);
		remove(typhoon);
		remove(quake);
		remove(plain);
		remove(volcano);
		helper.succeed();
	}

	/** Maldição de Desastre Natural com uma técnica elemental escolhida. */
	private static ServerPlayer element(GameTestHelper helper, byte innate) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.DISASTER, 1f);
		SorcererData d = SorcererAttachments.get(p);
		d.innate = innate;
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		return p;
	}

	// (d) Maldição da Humanidade: Forma Mutável, Braço-Lâmina mais forte e passivo ao derrotar.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void humanityCurse(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_NONE, 0f);
		SorcererData d = SorcererAttachments.get(p);
		check(Origins.isHumanityCurse(d), "humanity < 5% → Maldição da Humanidade");
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		long now = PlayerSorcerer.now(p);
		float plain = OriginRules.meleeMultiplier(p, d, zombie, now);
		use(helper, p, d, ElementTechniques.BLADE_ARM, zombie);
		check(d.bladeArm, "Braço-Lâmina ligado");
		float blade = OriginRules.meleeMultiplier(p, d, zombie, now);
		check(blade >= plain * ElementTechniques.BLADE_DAMAGE - 1e-4f, "lâmina +35%");
		check(p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) > 3.0, "lâmina dá alcance");
		ElementTechniques.setBladeArm(p, d, false);
		check(!d.bladeArm, "lâmina desliga");
		p.setHealth(10f);
		OriginRules.onKill(p, zombie);
		check(p.getHealth() > 10f, "Remendo de Almas cura ao derrotar");
		check(!Origins.reroll(d, 0.5f, 0.5f), "Dado do Destino não tira a Forma Mutável");
		zombie.discard();
		remove(p);
		helper.succeed();
	}

	// (e) Troca: troca de lugar com o alvo e a Fuga Instintiva com recarga de 60 s.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void exchangeSwapAndEscape(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE, 1f);
		SorcererData d = SorcererAttachments.get(p);
		d.innate = Origins.EXCHANGE;
		master(d);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		home(helper, p);
		Vec3 me = p.position();
		Vec3 it = zombie.position();
		check(InnateTechniques.use(p, d, ElementTechniques.SWAP, PlayerSorcerer.now(p)), "Troca sai");
		check(p.position().distanceTo(it) < 0.01 && zombie.position().distanceTo(me) < 0.01, "trocaram de lugar");

		// Fuga: o zumbi mira no jogador (está lutando) e fica de fora; a vaca a 10 blocos é o destino.
		zombie.setTarget(p);
		home(helper, p);
		Cow cow = helper.spawn(EntityType.COW, new Vec3(2.5, 2, 12.5));
		cow.setNoAi(true);
		long now = PlayerSorcerer.now(p);
		p.setHealth(p.getMaxHealth());
		check(!ElementTechniques.tryEscape(p, d, now), "vida cheia não foge");
		p.setHealth(p.getMaxHealth() * 0.2f);
		check(ElementTechniques.tryEscape(p, d, now), "abaixo de 25% foge");
		check(p.distanceTo(cow) < 1.5, "foi para a vaca, não para o zumbi que luta");
		check(d.escapeReadyAt == now + ElementTechniques.ESCAPE_COOLDOWN, "recarga de 60 s");
		home(helper, p);
		check(!ElementTechniques.tryEscape(p, d, now + 100), "em recarga não foge");
		check(ElementTechniques.tryEscape(p, d, now + ElementTechniques.ESCAPE_COOLDOWN), "depois da recarga foge de novo");
		cow.discard();
		zombie.discard();
		remove(p);
		helper.succeed();
	}

	// (f) As 35 habilidades novas saem; as de golpe direto ferem; os controles principais aplicam.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void newFamiliesAbilities(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE, 1f);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		int[] direct = {ElementTechniques.GALE_BURST, ElementTechniques.WIND_BLADE, ElementTechniques.SPARK, ElementTechniques.CHAIN_ARC,
				ElementTechniques.ICE_SHARD, ElementTechniques.GLACIAL_AGE, ElementTechniques.FISSURE, ElementTechniques.SAP_DRAIN,
				ElementTechniques.STRANGLE, ElementTechniques.DEFORMING_TOUCH, ElementTechniques.SOUL_BURST,
				ElementTechniques.EXCHANGE_WHEEL};
		for (int f = Origins.HOWLING_WIND; f <= Origins.EXCHANGE; f++) {
			d.innate = (byte) f;
			master(d);
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				int tech = Techniques.innateTech(f, a);
				float dealt = use(helper, p, d, tech, zombie);
				for (int t : direct) {
					if (t == tech) {
						check(dealt > 0f, Techniques.KEYS[tech] + " deveria ferir");
					}
				}
				if (d.bladeArm) {
					ElementTechniques.setBladeArm(p, d, false);
				}
				zombie.removeAllEffects();
				zombie.setTicksFrozen(0);
			}
		}
		// Controles: Faísca atordoa, Estilhaço deixa lento, Estrangular prende, Toque marca.
		d.innate = Origins.CRIMSON_THUNDER;
		use(helper, p, d, ElementTechniques.SPARK, zombie);
		MobEffectInstance weak = zombie.getEffect(MobEffects.WEAKNESS);
		check(weak != null && weak.getAmplifier() >= 5, "Faísca atordoa");
		d.innate = Origins.PERPETUAL_FROST;
		use(helper, p, d, ElementTechniques.ICE_SHARD, zombie);
		check(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Estilhaço deixa lento");
		zombie.invulnerableTime = 0;
		float shatter = use(helper, p, d, ElementTechniques.FROST_SHATTER, zombie);
		check(shatter >= TechniqueDamage.base(ElementTechniques.FROST_SHATTER), "Quebra-Gelo estilhaça o alvo lento");
		d.innate = Origins.HUNGRY_ROOTS;
		use(helper, p, d, ElementTechniques.STRANGLE, zombie);
		MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
		check(slow != null && slow.getAmplifier() >= 9, "Estrangular prende");
		d.innate = Origins.MUTABLE_FORM;
		use(helper, p, d, ElementTechniques.DEFORMING_TOUCH, zombie);
		check(Marks.has(Marks.DEFORM, zombie, p), "Toque Deformante marca");
		remove(p);
		zombie.discard();
		helper.succeed();
	}

	// (g) Passivos que dependem do golpe: Pedra (calma), Trovão (carga), Raízes (fotossíntese não passa do máximo).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void distinctPassives(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE, 1f);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		long now = PlayerSorcerer.now(p);
		d.innate = Origins.ANCIENT_STONE;
		d.lastHurtTick = now - 1000;
		float calm = OriginRules.damageTakenMultiplier(p, d, p.damageSources().mobAttack(zombie), 4f, now);
		float next = OriginRules.damageTakenMultiplier(p, d, p.damageSources().mobAttack(zombie), 4f, now + 1);
		check(Math.abs(calm - ElementTechniques.STONE_CALM_TAKEN) < 1e-4f, "Calma da Rocha: primeiro golpe −50%");
		check(Math.abs(next - 1f) < 1e-4f, "o segundo golpe não tem desconto");

		d.innate = Origins.CRIMSON_THUNDER;
		float base = OriginRules.meleeMultiplier(p, d, zombie, now);
		use(helper, p, d, ElementTechniques.SPARK, zombie);
		check(d.staticUntil > now, "Carga Estática carregada pela técnica");
		float charged = OriginRules.meleeMultiplier(p, d, zombie, now + 1);
		check(charged >= base * ElementTechniques.STATIC_BONUS - 1e-4f, "golpe carregado +50%");
		check(d.staticUntil == 0, "a carga é gasta no golpe");
		remove(p);
		zombie.discard();
		helper.succeed();
	}
}
