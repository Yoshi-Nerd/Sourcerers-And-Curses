package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.item.CursedTools;
import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.net.ActionPayload;
import com.sorcerersandcurses.player.OriginRules;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.SorcererAttachments;
import com.sorcerersandcurses.player.Summons;
import com.sorcerersandcurses.technique.DecoyEntity;
import com.sorcerersandcurses.technique.InnateTechniques;
import com.sorcerersandcurses.technique.Marks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Testes em jogo da Fase 3 (origens, classes, técnicas inatas). Critério da fase: as 4 raças e as
 * 6 classes funcionam em combate contra mobs vanilla. Rodam com {@code gradlew runGametest}.
 */
public final class OriginGameTests implements FabricGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new GameTestAssertException(message);
		}
	}

	/** Jogador com origem criada, EA liberada, reserva grande (sem Sobrecarga nos testes) e olhando para +Z. */
	private static ServerPlayer player(GameTestHelper helper, int race, int clan) {
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		SorcererData d = SorcererAttachments.get(p);
		d.setFlag(StoryFlags.CE_UNLOCKED, true);
		d.attributes[Attr.RSV] = 60;
		check(Origins.createOrigin(d, race, clan, 0f, 0f), "createOrigin deveria aceitar " + race + "/" + clan);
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

	private static void remove(ServerPlayer p) {
		Summons.releaseAll(p);
		p.server.getPlayerList().remove(p);
	}

	/** Usa uma habilidade inata com energia cheia e sem silêncio; devolve o dano causado no zumbi. */
	private static float use(ServerPlayer p, SorcererData d, int tech, Zombie zombie) {
		d.energy = d.maxEnergy;
		d.silencedUntil = 0;
		d.overloadUntil = 0;
		zombie.setHealth(zombie.getMaxHealth());
		zombie.invulnerableTime = 0;
		float before = zombie.getHealth();
		check(InnateTechniques.use(p, d, tech, PlayerSorcerer.now(p)), Techniques.KEYS[tech] + " deveria sair");
		return before - zombie.getHealth();
	}

	// (a) Origem, inata e classe sobrevivem a salvar e carregar.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void originPersistence(GameTestHelper helper) {
		ServerPlayer p1 = player(helper, Origins.VESSEL, Origins.NARUKAMI);
		SorcererData d = SorcererAttachments.get(p1);
		d.level = Origins.SPEC_MIN_LEVEL;
		check(Origins.chooseClass(d, Origins.BARRIER), "Barreira no nível 40");
		check(Origins.chooseSpec(d, 1), "Selador");
		CompoundTag tag = p1.saveWithoutId(new CompoundTag());
		tag.remove("UUID");
		ServerPlayer p2 = helper.makeMockServerPlayerInLevel();
		p2.load(tag);
		SorcererData l = SorcererAttachments.get(p2);
		check(l.hasFlag(StoryFlags.ORIGIN_CHOSEN), "flag de origem");
		check(l.race == Origins.VESSEL && l.clan == Origins.NARUKAMI, "raça/clã");
		check(l.innate == Origins.FUNERAL_BELL, "inata do Narukami: " + l.innate);
		check(l.sorcererClass == Origins.BARRIER && l.specialization == 1, "classe/especialização");
		check(java.util.Arrays.equals(l.slots, d.slots), "slots");
		remove(p1);
		remove(p2);
		helper.succeed();
	}

	// (a2) Árvore de classe: compra pelo pacote de ação (validada) e sobrevive a salvar e carregar.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void classTreeAction(GameTestHelper helper) {
		ServerPlayer p1 = player(helper, Origins.HUMAN, Origins.KUROGANE);
		SorcererData d = SorcererAttachments.get(p1);
		d.level = Origins.CLASS_MIN_LEVEL;
		check(Origins.chooseClass(d, Origins.COMBAT), "Combate no nível 10");
		PlayerSorcerer.handleAction(p1, ActionPayload.SPEND_CLASS_NODE, (byte) 0);
		check(d.treeRanks[0] == 0, "sem pontos de classe ainda");
		d.level = Origins.CLASS_MIN_LEVEL + 10;
		PlayerSorcerer.handleAction(p1, ActionPayload.SPEND_CLASS_NODE, (byte) 2);
		check(d.treeRanks[2] == 0, "ramo exige o tronco");
		PlayerSorcerer.handleAction(p1, ActionPayload.SPEND_CLASS_NODE, (byte) 0);
		PlayerSorcerer.handleAction(p1, ActionPayload.SPEND_CLASS_NODE, (byte) 0);
		PlayerSorcerer.handleAction(p1, ActionPayload.SPEND_CLASS_NODE, (byte) 0);
		check(d.treeRanks[0] == 2, "2 pontos em 10 níveis: " + d.treeRanks[0]);
		PlayerSorcerer.flush(p1, d, PlayerSorcerer.now(p1));
		check(Math.abs(d.classBonus[com.sorcerersandcurses.logic.ClassTree.MELEE_DMG] - 0.08f) < 1e-5, "bônus +8% corpo a corpo");
		CompoundTag tag = p1.saveWithoutId(new CompoundTag());
		tag.remove("UUID");
		ServerPlayer p2 = helper.makeMockServerPlayerInLevel();
		p2.load(tag);
		SorcererData l = SorcererAttachments.get(p2);
		check(l.classLevel == Origins.CLASS_MIN_LEVEL && l.treeRanks[0] == 2, "classLevel e árvore salvos");
		remove(p1);
		remove(p2);
		helper.succeed();
	}

	// (b) Corpo Restringido: sem EA e sem técnicas, físico ×1,4, qualquer ferramenta.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void restrictedRace(GameTestHelper helper) {
		ServerPlayer human = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		ServerPlayer p = player(helper, Origins.RESTRICTED, Origins.CLAN_NONE);
		SorcererData hd = SorcererAttachments.get(human);
		SorcererData d = SorcererAttachments.get(p);
		hd.attributes[Attr.FOR] = 30;
		d.attributes[Attr.FOR] = 30;
		hd.markAttributesDirty();
		d.markAttributesDirty();
		long now = PlayerSorcerer.now(p);
		PlayerSorcerer.flush(human, hd, now);
		PlayerSorcerer.flush(p, d, now);
		check(d.maxEnergy == 0, "Corpo Restringido sem reserva: " + d.maxEnergy);
		float ratio = Origins.attrMultiplier(Origins.RESTRICTED, true, Attr.FOR) / Origins.attrMultiplier(Origins.HUMAN, true, Attr.FOR);
		check(Math.abs(d.effective[Attr.FOR] - hd.effective[Attr.FOR] * ratio) < 1e-3, "FOR efetiva ×1,4 × escalonamento");
		check(p.getAttributeValue(Attributes.ATTACK_DAMAGE) > human.getAttributeValue(Attributes.ATTACK_DAMAGE),
				"Corpo Restringido bate mais forte");
		d.slots[0] = Techniques.PULSE;
		PlayerSorcerer.handleAction(p, ActionPayload.USE_SLOT, (byte) 0);
		check(d.cooldownUntil[Techniques.PULSE] <= now, "Pulso não deveria sair");
		check(CursedTools.canUse(d, CursedTools.SPEAR), "usa a Lança sem grau");
		check(!CursedTools.canUse(hd, CursedTools.SPEAR), "humano Grau 4 não desperta a Lança");
		remove(human);
		remove(p);
		helper.succeed();
	}

	// (c) Receptáculo: reserva +25% e selo abaixo de 30% de vida.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void vesselRace(GameTestHelper helper) {
		ServerPlayer human = player(helper, Origins.HUMAN, Origins.HIBANA);
		ServerPlayer p = player(helper, Origins.VESSEL, Origins.HIBANA);
		SorcererData d = SorcererAttachments.get(p);
		int humanMax = SorcererAttachments.get(human).maxEnergy;
		// Mesma RSV efetiva sem raça → reserva ×1,25 do Receptáculo por cima do escalonamento.
		int expected = Math.round((100f + 18f * d.effective[Attr.RSV]) * 100f * Origins.VESSEL_RESERVE);
		check(Math.abs(d.maxEnergy - expected) <= 1 && d.maxEnergy > humanMax * 1.25f,
				"reserva ×1,25: " + d.maxEnergy + " vs " + humanMax);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		check(OriginRules.outgoingMultiplier(p, d, zombie) == 1f, "vida cheia sem selo");
		p.setHealth(p.getMaxHealth() * 0.2f);
		check(Math.abs(OriginRules.outgoingMultiplier(p, d, zombie) - Origins.VESSEL_SEAL_DAMAGE) < 1e-5, "selo abaixo de 30%");
		remove(human);
		remove(p);
		helper.succeed();
	}

	// (d) Maldição Desperta: cura gastando EA e recupera EA ao abater.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void awakenedCurseRace(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.AWAKENED_CURSE, Origins.CLAN_NONE);
		SorcererData d = SorcererAttachments.get(p);
		p.setHealth(10f);
		int energy = d.energy;
		OriginRules.update(p, d, PlayerSorcerer.now(p));
		check(p.getHealth() > 10f, "deveria se curar");
		check(d.energy == energy - Origins.CURSE_HEAL_COST, "cura custa EA");
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		d.energy = 0;
		OriginRules.onKill(p, zombie);
		check(d.energy > 0, "abater uma maldição devolve EA");
		check(!Origins.classAllowed(d.race, Origins.HEALER), "não pode ser Curandeiro");
		remove(p);
		helper.succeed();
	}

	// (e) Humano: +1 ponto a cada 10 níveis.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void humanRace(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.SHIRAITO);
		SorcererData d = SorcererAttachments.get(p);
		int before = d.unspentPoints;
		com.sorcerersandcurses.logic.Progression.setLevel(d, 10);
		check(d.unspentPoints == before + 9 * com.sorcerersandcurses.logic.Progression.POINTS_PER_LEVEL + 1, "bônus no nível 10");
		remove(p);
		helper.succeed();
	}

	// (f) As 3 habilidades base de cada família contra um zumbi.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void innateBaseAbilities(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.SHIRAITO);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		long now = PlayerSorcerer.now(p);

		// Fios Cinzentos
		check(use(p, d, InnateTechniques.THREAD_BIND, zombie) > 0, "Fio Atador fere");
		check(Marks.has(Marks.LINK, zombie, p), "Fio Atador liga");
		check(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Fio Atador prende");
		use(p, d, InnateTechniques.THREAD_PULL, zombie);
		use(p, d, InnateTechniques.THREAD_TRAP, zombie);

		// Chama Votiva
		d.innate = Origins.VOTIVE_FLAME;
		use(p, d, InnateTechniques.VOTIVE_CANDLE, zombie);
		check(Marks.has(Marks.CANDLE, zombie, p), "Vela acesa");
		check(use(p, d, InnateTechniques.VOTIVE_BREATH, zombie) > 0, "Sopro fere");
		check(!Marks.has(Marks.CANDLE, zombie, p), "Sopro detona a vela");
		use(p, d, InnateTechniques.FLAME_CIRCLE, zombie);

		// Sementes de Ferro
		d.innate = Origins.IRON_SEEDS;
		use(p, d, InnateTechniques.IRON_SEED, zombie);
		OriginRules.onMeleeAttack(p, d, zombie, now);
		check(Marks.has(Marks.SEED, zombie, p), "soco planta a semente");
		check(use(p, d, InnateTechniques.IRON_BLOOM, zombie) > 0, "Florescer fere");
		use(p, d, InnateTechniques.IRON_FIST, zombie);
		check(d.ironFistUntil > now, "Punho de Ferro ligado");

		// Sino Fúnebre
		d.innate = Origins.FUNERAL_BELL;
		check(use(p, d, InnateTechniques.FUNERAL_TOLL, zombie) > 0, "Badalada fere");
		use(p, d, InnateTechniques.ECHO, zombie);
		check(Marks.has(Marks.ECHO, zombie, p), "Eco marcado");
		use(p, d, InnateTechniques.DIRGE, zombie);

		// Espelho Partido
		d.innate = Origins.BROKEN_MIRROR;
		use(p, d, InnateTechniques.MIRROR_REFLECT, zombie);
		check(d.reflectUntil > now, "Reflexo ligado");
		use(p, d, InnateTechniques.MIRROR_CLONE, zombie);
		AABB box = p.getBoundingBox().inflate(4);
		check(!helper.getLevel().getEntitiesOfClass(DecoyEntity.class, box).isEmpty(), "Clone criado");
		use(p, d, InnateTechniques.MIRROR_COUNTER, zombie);
		check(d.counterUntil > now, "Contra-Espelho ligado");
		check(OriginRules.onPlayerHurt(p, d, p.damageSources().mobAttack(zombie), 4f, now), "Contra-Espelho anula o golpe");

		// Maré de Cinzas
		d.innate = Origins.ASH_TIDE;
		check(use(p, d, InnateTechniques.ASH_BLADES, zombie) > 0, "Cinzas Cortantes ferem");
		check(zombie.hasEffect(MobEffects.BLINDNESS), "Cinzas Cortantes cegam");
		use(p, d, InnateTechniques.ASH_CLOUD, zombie);
		use(p, d, InnateTechniques.ASH_STEP, zombie);

		// O eco estoura 30 ticks depois (de volta ao lugar: o Passo de Cinzas empurra o jogador).
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		p.moveTo(at.x, at.y, at.z, 0f, 0f);
		float hp = zombie.getMaxHealth();
		zombie.setHealth(hp);
		d.innate = Origins.FUNERAL_BELL;
		use(p, d, InnateTechniques.ECHO, zombie);
		helper.succeedWhen(() -> {
			check(zombie.getHealth() < hp, "Eco deveria estourar");
			remove(p);
		});
	}

	// (g) Extensões: travadas sem maestria, saem com maestria V e Grau 2.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void innateExtensions(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.SHIRAITO);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		check(!Techniques.knows(d, InnateTechniques.THREAD_SHARE), "extensão IV travada");
		d.masteryXp[Techniques.masteryRoot(InnateTechniques.THREAD_BIND)] = Techniques.xpForLevel(5);
		check(Techniques.knows(d, InnateTechniques.THREAD_SHARE), "extensão IV com maestria IV");
		check(!Techniques.knows(d, InnateTechniques.THREAD_COCOON), "extensão V precisa de Grau 2");
		d.grade = Grade.GRADE_2;
		check(Techniques.knows(d, InnateTechniques.THREAD_COCOON), "extensão V liberada");
		check(use(p, d, InnateTechniques.THREAD_COCOON, zombie) > 0, "Casulo fere");
		d.innate = Origins.FUNERAL_BELL;
		check(use(p, d, InnateTechniques.DOUBLE_TOLL, zombie) > 0, "Dobre Duplo fere");
		d.innate = Origins.IRON_SEEDS;
		check(use(p, d, InnateTechniques.IRON_FOREST, zombie) > 0, "Floresta de Ferro fere");
		d.innate = Origins.BROKEN_MIRROR;
		check(use(p, d, InnateTechniques.MIRROR_SHATTER, zombie) > 0, "Estilhaçar fere");
		d.innate = Origins.VOTIVE_FLAME;
		use(p, d, InnateTechniques.PROCESSION, zombie);
		check(Marks.has(Marks.CANDLE, zombie, p), "Procissão acende velas");
		check(use(p, d, InnateTechniques.PYRE, zombie) > 0, "Pira detona");
		remove(p);
		helper.succeed();
	}

	// (h) Silêncio e Sobrecarga travam a técnica inata.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void innateRefusals(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.NARUKAMI);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		d.silencedUntil = now + 40;
		int energy = d.energy;
		check(!InnateTechniques.use(p, d, InnateTechniques.FUNERAL_TOLL, now), "silenciado");
		d.silencedUntil = 0;
		d.overloadUntil = now + 100;
		check(!InnateTechniques.use(p, d, InnateTechniques.FUNERAL_TOLL, now), "sobrecarregado");
		check(d.energy == energy, "recusa não gasta EA");
		d.overloadUntil = 0;
		check(!InnateTechniques.use(p, d, InnateTechniques.ECHO, now), "Eco sem alvo não sai");
		remove(p);
		helper.succeed();
	}

	// (i) As 6 classes em combate.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void classesInCombat(GameTestHelper helper) {
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);

		// Combate: janela do Impacto +1, reforço drena menos; Punho Ressonante encadeia.
		ServerPlayer combat = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		SorcererData cd = SorcererAttachments.get(combat);
		long now = PlayerSorcerer.now(combat);
		int window = Techniques.impactWindow(cd, now);
		cd.sorcererClass = Origins.COMBAT;
		check(Techniques.impactWindow(cd, now) == window + 1, "janela do Impacto +1");
		check(Origins.reinforceDrain(cd, 100) == 75, "dreno −25%");

		// Atirador: Pulso +25%; Caçador marca e aumenta o dano.
		ServerPlayer marksman = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		SorcererData md = SorcererAttachments.get(marksman);
		md.sorcererClass = Origins.MARKSMAN;
		md.specialization = 1;
		check(OriginRules.pulseMultiplier(md) == Origins.MARKSMAN_PULSE, "Pulso +25%");
		OriginRules.onPulseHit(marksman, zombie, 4f);
		check(Math.abs(OriginRules.outgoingMultiplier(marksman, md, zombie) - Origins.HUNTER_MARK_DAMAGE) < 1e-5, "marca do Caçador");

		// Barreira: controle mais barato; Selador prende por mais tempo.
		ServerPlayer barrier = player(helper, Origins.HUMAN, Origins.SHIRAITO);
		SorcererData bd = SorcererAttachments.get(barrier);
		int fullCost = Techniques.cost(bd, InnateTechniques.THREAD_BIND);
		bd.sorcererClass = Origins.BARRIER;
		bd.specialization = 1;
		check(Techniques.cost(bd, InnateTechniques.THREAD_BIND) < fullCost, "controle mais barato");
		check(Origins.rootTicks(bd, 40) > Origins.controlTicks(bd, 40), "Selador");
		check(use(barrier, bd, InnateTechniques.THREAD_BIND, zombie) > 0, "Barreira usa o Fio em combate");

		// Curandeiro: regeneração ×2 e aura em aliado por perto durante o combate.
		ServerPlayer healer = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		SorcererData hd = SorcererAttachments.get(healer);
		hd.sorcererClass = Origins.HEALER;
		check(OriginRules.healthRegenMultiplier(hd) == Origins.HEALER_REGEN, "regeneração ×2");
		hd.combatUntil = now + 200;
		for (long t = now; t < now + 20; t += 5) {
			OriginRules.update(healer, hd, t);
		}
		check(combat.hasEffect(MobEffects.REGENERATION), "aura do Curandeiro no aliado");

		// Invocador: doma, a invocação não toma dano do dono.
		ServerPlayer summoner = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		SorcererData sd = SorcererAttachments.get(summoner);
		sd.sorcererClass = Origins.SUMMONER;
		Zombie wild = dummy(helper, 4.5, 2, 4.5);
		Mob tamed = Summons.spawnTamed(summoner, sd, wild);
		wild.discard();
		check(tamed != null && Summons.isTamed(tamed), "domada");
		check(Summons.ownerOf(tamed) == summoner && Summons.countOf(summoner) == 1, "dono e contagem");
		check(OriginRules.onAnyDamage(tamed, summoner.damageSources().playerAttack(summoner)), "dono não fere a invocação");
		check(!InnateTechniques.hostile(summoner, tamed), "técnicas não miram a invocação");

		// Mestre de Ferramentas: +25% e qualquer ferramenta.
		ServerPlayer tools = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		SorcererData td = SorcererAttachments.get(tools);
		ItemStack katana = new ItemStack(SorcererItems.TOOLS[CursedTools.KATANA]);
		float plain = CursedTools.damageMultiplier(td, katana, CursedTools.KATANA, now);
		td.sorcererClass = Origins.TOOL_MASTER;
		check(Math.abs(CursedTools.damageMultiplier(td, katana, CursedTools.KATANA, now) - plain * Origins.TOOL_MASTER_DAMAGE) < 1e-5,
				"ferramentas +25%");
		check(CursedTools.canUse(td, CursedTools.SPEAR), "qualquer ferramenta");
		tools.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, katana);
		CursedTools.onHit(tools, td, zombie, now);
		check(zombie.hasEffect(MobEffects.WITHER), "Katana faz sangrar");

		remove(combat);
		remove(marksman);
		remove(barrier);
		remove(healer);
		remove(summoner);
		remove(tools);
		helper.succeed();
	}
}
