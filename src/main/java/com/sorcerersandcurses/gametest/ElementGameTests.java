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
		OriginRules.onDisconnect(p);
		p.server.getPlayerList().remove(p);
	}

	/** Libera as 6 habilidades da família inata via Árvore da Técnica e Grau 2. */
	private static void master(SorcererData d) {
		d.masteryXp[Techniques.masteryRoot(Techniques.innateTech(d.innate, 0))] = com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL);
		d.grade = Grade.GRADE_2;
		d.techniqueTreeMask = com.sorcerersandcurses.logic.TechniqueTree.ALL_NODES_MASK;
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

		ServerPlayer human = player(helper, Origins.HUMAN, Origins.GOJO, 1f);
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

	// (b) Reforço da maldição: liga sem energia, não gasta e rende 60%.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curseReinforcement(GameTestHelper helper) {
		ServerPlayer curse = player(helper, Origins.AWAKENED_CURSE, Origins.DISASTER, 1f);
		ServerPlayer human = player(helper, Origins.HUMAN, Origins.GOJO, 1f);
		SorcererData c = SorcererAttachments.get(curse);
		SorcererData h = SorcererAttachments.get(human);
		for (SorcererData d : new SorcererData[] {c, h}) {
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
		check(h.reinforceAttrBonus > 0, "humano ganha pontos do reforço");
		check(Math.abs(c.reinforceAttrBonus - Math.round(h.reinforceAttrBonus * Origins.CURSE_REINFORCE_STRENGTH)) <= 1,
				"maldição: 60% dos pontos (" + c.reinforceAttrBonus + " vs " + h.reinforceAttrBonus + ")");
		remove(curse);
		remove(human);
		helper.succeed();
	}

	// (c) Tipos de maldição: pool canônico e passivos elementais (Vulcão / Floresta).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curseTypes(GameTestHelper helper) {
		ServerPlayer disease = fresh(helper);
		SorcererData f = SorcererAttachments.get(disease);
		f.setFlag(StoryFlags.CE_UNLOCKED, false);
		f.energy = 0;
		check(OriginRules.handleAction(disease, f, ActionPayload.CREATE_ORIGIN, Origins.AWAKENED_CURSE, (int) Origins.DISEASE_TYPE),
				"ação tratada");
		check(f.clan == Origins.DISEASE_TYPE && Origins.isDisease(f.innate), "Doença → Plantas da Calamidade");
		check(f.hasFlag(StoryFlags.CE_UNLOCKED), "maldição começa com a energia desbloqueada");
		check(f.maxEnergy > 0 && f.energy == f.maxEnergy, "e com a reserva cheia: " + f.energy + "/" + f.maxEnergy);
		check(!Origins.canDoStory(f), "maldição não faz missões de história");

		ServerPlayer disaster = player(helper, Origins.AWAKENED_CURSE, Origins.DISASTER, 1f);
		check(Origins.isElemental(SorcererAttachments.get(disaster).innate), "Desastre → Chamas ou Plantas");
		ServerPlayer plain = player(helper, Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_NONE, 1f);
		SorcererData plainData = SorcererAttachments.get(plain);
		check(Origins.rollable(plainData.innate, Origins.POOL_CURSE) && plainData.innate != Origins.BOOGIE_WOOGIE
				&& Origins.curseAspect(plainData) == 0,
				"Sem tipo: pool da maldição sem aspecto elemental");
		// Desastre com Chamas da Calamidade: fogo não fere nos primeiros 10 s.
		ServerPlayer volcano = element(helper, Origins.DISASTER_FLAMES);
		SorcererData v = SorcererAttachments.get(volcano);
		volcano.igniteForSeconds(5);
		OriginRules.update(volcano, v, PlayerSorcerer.now(volcano));
		check(OriginRules.onPlayerHurt(volcano, v, volcano.damageSources().onFire(), 1f, PlayerSorcerer.now(volcano)),
				"Desastre de fogo ignora o fogo no começo");
		remove(disease);
		remove(disaster);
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

	// (d) Boogie Woogie: troca de lugar com o alvo e Fuga Instintiva (< 25% HP, recarga de 60 s).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void exchangeSwapAndEscape(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE, 1f);
		SorcererData d = SorcererAttachments.get(p);
		d.innate = Origins.BOOGIE_WOOGIE;
		master(d);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		home(helper, p);
		Vec3 me = p.position();
		Vec3 it = zombie.position();
		check(InnateTechniques.use(p, d, Techniques.innateTech(Origins.BOOGIE_WOOGIE, 0), PlayerSorcerer.now(p)), "Troca sai");
		check(p.position().distanceTo(it) < 0.01 && zombie.position().distanceTo(me) < 0.01, "trocaram de lugar");

		home(helper, p);
		Vec3 start = p.position();
		long now = PlayerSorcerer.now(p);
		p.setHealth(p.getMaxHealth());
		check(!InnateTechniques.tryEscape(p, d, now), "vida cheia não foge");
		p.setHealth(p.getMaxHealth() * 0.2f);
		check(InnateTechniques.tryEscape(p, d, now), "abaixo de 25% foge");
		check(p.position().distanceTo(start) > 3.0, "Fuga Instintiva recua");
		check(d.escapeReadyAt == now + OriginRules.ESCAPE_COOLDOWN, "recarga de 60 s");
		home(helper, p);
		check(!InnateTechniques.tryEscape(p, d, now + 100), "em recarga não foge");
		check(InnateTechniques.tryEscape(p, d, now + OriginRules.ESCAPE_COOLDOWN), "depois da recarga foge de novo");
		zombie.discard();
		remove(p);
		helper.succeed();
	}

	// (e) Todas as 66 habilidades das 11 técnicas canônicas executam; golpes diretos ferem; controles aplicam.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void newFamiliesAbilities(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE, 1f);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		int[] direct = {
				Techniques.innateTech(Origins.CURSED_SPEECH, 2),
				Techniques.innateTech(Origins.LIMITLESS, 0),
				Techniques.innateTech(Origins.BLOOD_MANIPULATION, 1),
				Techniques.innateTech(Origins.STRAW_DOLL, 0),
				Techniques.innateTech(Origins.SHRINE, 0),
				Techniques.innateTech(Origins.RATIO, 0),
				Techniques.innateTech(Origins.CONSTRUCTION, 0),
				Techniques.innateTech(Origins.BOOGIE_WOOGIE, 3),
				Techniques.innateTech(Origins.DISASTER_FLAMES, 0),
				Techniques.innateTech(Origins.DISASTER_PLANTS, 1)
		};
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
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
				zombie.removeAllEffects();
				zombie.setTicksFrozen(0);
			}
		}
		// Controles: Projeção atordoa e Raízes prendem.
		d.innate = Origins.PROJECTION;
		use(helper, p, d, Techniques.innateTech(Origins.PROJECTION, 1), zombie);
		MobEffectInstance weak = zombie.getEffect(MobEffects.WEAKNESS);
		check(weak != null && weak.getAmplifier() >= 5, "Projeção atordoa");
		// Raízes (Etapa 3): brotam depois do aviso no chão. Zonas e marcas pendentes do laço acima não podem matar o alvo.
		com.sorcerersandcurses.technique.Zones.clearOwner(p);
		com.sorcerersandcurses.technique.LimitlessOrbs.discardOwnedBy(p);
		Marks.clearOwner(p);
		d.innate = Origins.DISASTER_PLANTS;
		zombie.removeAllEffects();
		zombie.setHealth(zombie.getMaxHealth());
		use(helper, p, d, Techniques.innateTech(Origins.DISASTER_PLANTS, 0), zombie);
		check(!zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Raízes ainda não brotaram (aviso)");
		helper.runAfterDelay(com.sorcerersandcurses.logic.InnateKits.ROOT_DELAY + 3, () -> {
			MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
			check(slow != null && slow.getAmplifier() >= 9, "Raízes prendem depois do aviso");
			remove(p);
			zombie.discard();
			helper.succeed();
		});
	}

	// (f) Passivos distintos de clãs e defesa: Kamo (−50% veneno) e Pele Rochosa (−30% dano).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void distinctPassives(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.KAMO, 1f);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
		float kamoPoison = OriginRules.damageTakenMultiplier(p, d, p.damageSources().magic(), 4f, now);
		check(Math.abs(kamoPoison - Origins.KAMO_POISON_SCALE) < 1e-4f, "Kamo −50% dano de veneno");
		p.removeEffect(MobEffects.POISON);

		d.stoneSkinUntil = now + 40;
		float stone = OriginRules.damageTakenMultiplier(p, d, p.damageSources().generic(), 4f, now);
		check(Math.abs(stone - 0.70f) < 1e-4f, "Pele Rochosa −30% dano");
		remove(p);
		helper.succeed();
	}
}
