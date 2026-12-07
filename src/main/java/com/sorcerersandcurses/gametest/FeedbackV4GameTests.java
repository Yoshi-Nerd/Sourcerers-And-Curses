package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.Summons;
import com.sorcerersandcurses.technique.InnateTechniques;
import com.sorcerersandcurses.technique.Marks;
import com.sorcerersandcurses.technique.SorcererEntities;
import com.sorcerersandcurses.technique.TrainingDummyEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

/**
 * Testes em jogo do Feedback v4: maldição começa desbloqueada, XP por abate de hostil, Boneco de Treino
 * (não morre, acumula o painel, recebe técnicas sem dar maestria) e as duas famílias de doença.
 */
public final class FeedbackV4GameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	private static ServerPlayer player(GameTestHelper helper, int race, int clan) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		home(helper, p);
		SorcererData d = SorcererAttachments.get(p);
		d.attributes[Attr.RSV] = 60;
		check(Origins.createOrigin(d, race, clan, 0f, 0f, 1f), "createOrigin " + race + "/" + clan);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
		d.energy = d.maxEnergy;
		return p;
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

	private static void master(SorcererData d) {
		d.masteryXp[Techniques.masteryRoot(Techniques.innateTech(d.innate, 0))] = com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL);
		d.grade = Grade.GRADE_2;
		d.techniqueTreeMask = com.sorcerersandcurses.logic.TechniqueTree.ALL_NODES_MASK;
	}

	private static Zombie zombie(GameTestHelper helper) {
		Zombie z = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 5.5));
		com.sorcerersandcurses.player.MobGradeEvents.assign(z, Grade.GRADE_4, true);
		z.setNoAi(true);
		z.setNoGravity(true);
		return z;
	}

	private static TrainingDummyEntity dummy(GameTestHelper helper) {
		return helper.spawn(SorcererEntities.TRAINING_DUMMY, new Vec3(2.5, 2, 5.5));
	}

	/** Usa a técnica de volta para casa, com energia cheia, mirando o alvo a 3 blocos. */
	private static float use(GameTestHelper helper, ServerPlayer p, SorcererData d, int tech, LivingEntity target) {
		home(helper, p);
		d.energy = d.maxEnergy;
		d.silencedUntil = 0;
		d.overloadUntil = 0;
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 5.5));
		target.teleportTo(at.x, at.y, at.z);
		target.setHealth(target.getMaxHealth());
		target.invulnerableTime = 0;
		float before = target.getHealth();
		check(InnateTechniques.use(p, d, tech, PlayerSorcerer.now(p)), Techniques.KEYS[tech] + " deveria sair");
		return before - target.getHealth();
	}

	// (a) Maldição já nasce com a energia desbloqueada e cheia; humano espera a história.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void curseStartsUnlocked(GameTestHelper helper) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		SorcererData d = SorcererAttachments.get(p);
		check(Origins.createOrigin(d, Origins.AWAKENED_CURSE, Origins.CURSE_TYPE_NONE, 0.5f, 0.5f, 1f), "cria maldição");
		check(d.hasFlag(StoryFlags.CE_UNLOCKED), "energia desbloqueada desde o começo");
		check(d.energy == d.maxEnergy && d.energy > 0, "reserva cheia");
		check(!Origins.canDoStory(d), "maldição sem missões de história (por enquanto)");
		ServerPlayer h = helper.makeMockServerPlayerInLevel();
		SorcererData hd = SorcererAttachments.get(h);
		check(Origins.createOrigin(hd, Origins.HUMAN, Origins.CLAN_NONE, 0.5f, 0.5f, 1f), "cria humano");
		check(!hd.hasFlag(StoryFlags.CE_UNLOCKED), "humano espera a história");
		check(Origins.canDoStory(hd), "humano faz a história");
		remove(p);
		remove(h);
		helper.succeed();
	}

	// (b) Eliminar um zumbi dá XP de personagem (vida/4); uma vaca não.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void zombieKillGivesXp(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.GOJO);
		SorcererData d = SorcererAttachments.get(p);
		d.xp = 0;
		Zombie z = zombie(helper);
		int expected = Progression.killXp(z.getMaxHealth(), false);
		z.hurt(p.damageSources().playerAttack(p), 1000f);
		check(!z.isAlive(), "zumbi eliminado");
		check(d.xp == expected, "XP do abate: " + d.xp + " (esperado " + expected + ")");
		Cow cow = helper.spawn(EntityType.COW, new Vec3(4.5, 2, 4.5));
		cow.hurt(p.damageSources().playerAttack(p), 1000f);
		check(d.xp == expected, "vaca (não hostil) não dá XP");
		remove(p);
		helper.succeed();
	}

	// (c) Boneco de Treino: nunca morre, acumula o painel e zera.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void dummySurvivesAndRecords(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.GOJO);
		SorcererData d = SorcererAttachments.get(p);
		int xp = d.xp;
		TrainingDummyEntity dummy = dummy(helper);
		Vec3 spot = dummy.position();
		for (int i = 0; i < 3; i++) {
			dummy.invulnerableTime = 0;
			dummy.hurt(p.damageSources().playerAttack(p), 50f);
		}
		check(dummy.isAlive() && dummy.getHealth() == dummy.getMaxHealth(), "o boneco não morre");
		// Outros testes rodando ao lado podem acertar o boneco (técnicas em área): só limites por baixo.
		check(dummy.totalDamage() >= 149.5f, "total acumulado: " + dummy.totalDamage());
		check(dummy.maxHit() >= 49.5f && dummy.lastHit() > 0f, "último e maior golpe");
		check(dummy.dps() > 0f, "DPS dos últimos 5 s");
		check(dummy.position().distanceTo(spot) < 0.01, "não é empurrado");
		check(d.xp == xp, "boneco não dá XP");
		dummy.resetStats();
		check(dummy.totalDamage() == 0f && dummy.maxHit() == 0f && dummy.dps() == 0f, "clique zera o painel");
		dummy.discard();
		remove(p);
		helper.succeed();
	}

	// (d) Técnicas atingem o boneco (com efeitos), sem maestria.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void techniquesHitDummy(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.DISASTER);
		SorcererData d = SorcererAttachments.get(p);
		d.innate = Origins.STRAW_DOLL;
		master(d);
		TrainingDummyEntity dummy = dummy(helper);
		int doll0 = Techniques.innateTech(Origins.STRAW_DOLL, 0);
		int root = Techniques.masteryRoot(doll0);
		int mastery = d.masteryXp[root];
		use(helper, p, d, doll0, dummy);
		check(dummy.totalDamage() > 0f, "Boneco de Palha fere o boneco");
		check(Marks.has(Marks.CANDLE, dummy, p), "e deixa marca");
		check(dummy.isAlive(), "boneco segue vivo");
		check(d.masteryXp[root] == mastery, "boneco não dá maestria");
		dummy.discard();
		remove(p);
		helper.succeed();
	}

	// (e) Calamidades (Chamas e Plantas) e acúmulo/estouro de marca de Boneco de Palha.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void diseaseFamilies(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.DISEASE_TYPE);
		SorcererData d = SorcererAttachments.get(p);
		Zombie z = zombie(helper);
		for (int f = Origins.DISASTER_FLAMES; f <= Origins.DISASTER_PLANTS; f++) {
			d.innate = (byte) f;
			master(d);
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				int tech = Techniques.innateTech(f, a);
				use(helper, p, d, tech, z);
				z.removeAllEffects();
			}
		}
		// Marca acumulada e estourada com Boneco de Palha.
		d.innate = Origins.STRAW_DOLL;
		master(d);
		int doll0 = Techniques.innateTech(Origins.STRAW_DOLL, 0);
		int doll2 = Techniques.innateTech(Origins.STRAW_DOLL, 2);
		use(helper, p, d, doll0, z);
		use(helper, p, d, doll0, z);
		check(Marks.has(Marks.CANDLE, z, p), "marca acumulada");
		p.setYRot(180f);
		d.energy = d.maxEnergy;
		z.invulnerableTime = 0;
		float before = z.getHealth();
		check(InnateTechniques.use(p, d, doll2, PlayerSorcerer.now(p)), "Ressonância deveria sair");
		float burst = before - z.getHealth();
		p.setYRot(0f);
		check(burst > 0f && !Marks.has(Marks.CANDLE, z, p), "Ressonância consome a marca acumulada");
		z.discard();
		remove(p);
		helper.succeed();
	}

	// Fase 6B: Treino guiado só paga TP perto de um Boneco que acabou de levar golpe, e só na primeira vez.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void trainingRewardNeedsDummyAndPaysOnce(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.GOJO);
		SorcererData d = SorcererAttachments.get(p);
		int tp0 = d.trainingPoints;
		com.sorcerersandcurses.player.CombatSync.handleAction(p, d, com.sorcerersandcurses.net.ActionPayload.TRAINING_DONE, (byte) 0, 1);
		check(d.trainingPoints == tp0, "sem Boneco golpeado não paga");
		TrainingDummyEntity dummy = dummy(helper);
		dummy.record(5f);
		com.sorcerersandcurses.player.CombatSync.handleAction(p, d, com.sorcerersandcurses.net.ActionPayload.TRAINING_DONE, (byte) 0, 1);
		check(d.trainingPoints == tp0 + com.sorcerersandcurses.logic.TrainingRewards.REWARD_TP[0], "primeira conclusão paga TP");
		com.sorcerersandcurses.player.CombatSync.handleAction(p, d, com.sorcerersandcurses.net.ActionPayload.TRAINING_DONE, (byte) 0, 0);
		check(d.trainingPoints == tp0 + com.sorcerersandcurses.logic.TrainingRewards.REWARD_TP[0], "segunda vez não paga");
		dummy.discard();
		remove(p);
		helper.succeed();
	}

	// Fase 6B Etapa 3: animação de corpo limitada a 1 a cada 5 ticks (Domínio passa) e aura sincronizada no flush.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void bodyAnimRateLimitAndAuraSync(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.GOJO);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		com.sorcerersandcurses.player.PlayerAnims.play(p, d, com.sorcerersandcurses.net.AnimPayload.CAST, now);
		check(d.lastAnimTick == now, "primeira animação registrada");
		com.sorcerersandcurses.player.PlayerAnims.play(p, d, com.sorcerersandcurses.net.AnimPayload.SEAL, now + 2);
		check(d.lastAnimTick == now, "segunda dentro de 5 ticks é ignorada");
		com.sorcerersandcurses.player.PlayerAnims.play(p, d, com.sorcerersandcurses.net.AnimPayload.DOMAIN, now + 3);
		check(d.lastAnimTick == now + 3, "Domínio sempre passa");
		check(d.lastAuraKey >= 0, "aura enviada no flush");
		d.energy = d.maxEnergy;
		PlayerSorcerer.flush(p, d, now + 4);
		int before = d.lastAuraKey;
		d.energy = 0;
		PlayerSorcerer.flush(p, d, now + 5);
		check(d.lastAuraKey != before, "aura reenviada quando a EA muda de faixa");
		remove(p);
		helper.succeed();
	}

	// Padrão de VFX: a esquiva toca animação e manda o VfxPayload; concentração e Reversa viram flags visuais.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void dodgeSendsVfxAndStateFlags(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.GOJO);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p) + 20;
		d.stamina = d.maxStamina;
		d.lastAnimTick = Long.MIN_VALUE / 2;
		int before = com.sorcerersandcurses.player.Vfx.sent;
		com.sorcerersandcurses.technique.PlayerTechniques.dodge(p, d, now);
		check(com.sorcerersandcurses.player.Vfx.sent > before, "esquiva envia VfxPayload");
		check(d.lastAnimTick == now, "esquiva toca a animação");
		d.concentrating = true;
		d.rctChanneling = true;
		int f = PlayerSorcerer.entityFlags(d, now);
		check((f & com.sorcerersandcurses.net.EntityFlagsPayload.CONCENTRATE) != 0, "flag de concentração");
		check((f & (com.sorcerersandcurses.net.EntityFlagsPayload.RCT & 0xFF)) != 0, "flag da Técnica Reversa");
		check(com.sorcerersandcurses.logic.AnimTiming.valid(com.sorcerersandcurses.logic.AnimTiming.sealFor(d.innate)), "selo da família existe");
		d.concentrating = false;
		d.rctChanneling = false;
		remove(p);
		helper.succeed();
	}

	// Etapa 4: técnica inata manda o golpe em camadas da família (TECH_HIT) e traz o modelo GeckoLib da habilidade.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void innateTechniqueSendsFamilyVfxAndModel(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.GOJO);
		SorcererData d = SorcererAttachments.get(p);
		d.energy = d.maxEnergy;
		long now = PlayerSorcerer.now(p);
		int sent = com.sorcerersandcurses.player.Vfx.sent;
		int models = com.sorcerersandcurses.player.Vfx.modelsSpawned;
		// O Ilimitado virou entidades físicas com visual próprio; o caminho genérico segue no Santuário.
		d.innate = Origins.SHRINE;
		int blue = com.sorcerersandcurses.logic.Techniques.innateTech(Origins.SHRINE, 0);
		check(com.sorcerersandcurses.technique.InnateTechniques.use(p, d, blue, now), "Corte conjurado");
		check(com.sorcerersandcurses.player.Vfx.sent > sent, "VFX da família enviado");
		check(com.sorcerersandcurses.player.Vfx.modelsSpawned == models + 1, "um modelo GeckoLib por conjuração");
		// Fora de técnica inata, um FxPayload genérico não vira TECH_HIT.
		int sent2 = com.sorcerersandcurses.player.Vfx.sent;
		com.sorcerersandcurses.technique.PlayerTechniques.fx(helper.getLevel(), com.sorcerersandcurses.net.FxPayload.IMPACT,
				p.getX(), p.getY(), p.getZ());
		check(com.sorcerersandcurses.player.Vfx.sent == sent2, "sem contexto, sem VFX extra");
		remove(p);
		helper.succeed();
	}
}
