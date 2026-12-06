package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.Summons;
import com.sorcerersandcurses.technique.DiseaseTechniques;
import com.sorcerersandcurses.technique.ElementTechniques;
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
		ElementTechniques.forget(p);
		p.server.getPlayerList().remove(p);
	}

	private static void master(SorcererData d) {
		d.masteryXp[Techniques.masteryRoot(Techniques.innateTech(d.innate, 0))] = Techniques.xpForLevel(5);
		d.grade = Grade.GRADE_2;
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
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.HIBANA);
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
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.HIBANA);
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
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.DISEASE_TYPE);
		SorcererData d = SorcererAttachments.get(p);
		d.innate = Origins.VENOM_MIASMA;
		master(d);
		TrainingDummyEntity dummy = dummy(helper);
		int root = Techniques.masteryRoot(DiseaseTechniques.TOXIC_SPIT);
		int mastery = d.masteryXp[root];
		use(helper, p, d, DiseaseTechniques.TOXIC_SPIT, dummy);
		check(dummy.totalDamage() > 0f, "Cuspe Tóxico fere o boneco");
		check(Marks.has(Marks.TOXIN, dummy, p), "e deixa toxina");
		check(dummy.isAlive(), "boneco segue vivo");
		check(d.masteryXp[root] == mastery, "boneco não dá maestria");
		dummy.discard();
		remove(p);
		helper.succeed();
	}

	// (e) As 10 habilidades de doença saem; as de golpe direto ferem; marcas e estouro funcionam.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void diseaseFamilies(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.DISEASE_TYPE);
		SorcererData d = SorcererAttachments.get(p);
		Zombie z = zombie(helper);
		int[] direct = {DiseaseTechniques.TOXIC_SPIT, DiseaseTechniques.FEVER_TOUCH, DiseaseTechniques.CONTAGION,
				DiseaseTechniques.DELIRIUM, DiseaseTechniques.ROT, DiseaseTechniques.EPIDEMIC};
		for (int f = Origins.VENOM_MIASMA; f <= Origins.CONTAGIOUS_FEVER; f++) {
			d.innate = (byte) f;
			master(d);
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				int tech = Techniques.innateTech(f, a);
				float dealt = use(helper, p, d, tech, z);
				for (int t : direct) {
					if (t == tech) {
						check(dealt > 0f, Techniques.KEYS[tech] + " deveria ferir");
					}
				}
				z.removeAllEffects();
			}
		}
		check(Marks.has(Marks.FEVER, z, p), "febre aplicada");
		// Toxina acumulada e estourada.
		d.innate = Origins.VENOM_MIASMA;
		use(helper, p, d, DiseaseTechniques.TOXIC_SPIT, z);
		use(helper, p, d, DiseaseTechniques.TOXIC_SPIT, z);
		check(Marks.has(Marks.TOXIN, z, p), "toxina acumulada");
		float burst = use(helper, p, d, DiseaseTechniques.VENOM_BURST, z);
		check(burst > 0f && !Marks.has(Marks.TOXIN, z, p), "Estouro de Veneno consome a toxina");
		z.discard();
		remove(p);
		helper.succeed();
	}
}
