package com.sorcerersandcurses.gametest;

import com.sorcerersandcurses.item.CursedTools;
import com.sorcerersandcurses.item.SorcererItems;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.InnateKits;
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
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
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
		ServerPlayer p1 = player(helper, Origins.VESSEL, Origins.VESSEL_SUKUNA);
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
		check(l.race == Origins.VESSEL && l.clan == Origins.VESSEL_SUKUNA, "raça/origem de receptáculo");
		check(l.innate == Origins.SHRINE, "inata do Receptáculo do Sukuna: " + l.innate);
		check(l.sorcererClass == Origins.BARRIER && l.specialization == 1, "classe/especialização");
		check(java.util.Arrays.equals(l.slots, d.slots), "slots");
		remove(p1);
		remove(p2);
		helper.succeed();
	}

	// (a2) Árvore de classe: compra pelo pacote de ação (validada) e sobrevive a salvar e carregar.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void classTreeAction(GameTestHelper helper) {
		ServerPlayer p1 = player(helper, Origins.HUMAN, Origins.ZENIN);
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

	// (c) Receptáculo: reserva +25%, selo < 30% vida, e vantagens do Receptáculo do Sukuna.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void vesselRace(GameTestHelper helper) {
		ServerPlayer human = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		ServerPlayer p = player(helper, Origins.VESSEL, Origins.VESSEL_SPECIAL_CURSE);
		SorcererData d = SorcererAttachments.get(p);
		int humanMax = SorcererAttachments.get(human).maxEnergy;
		// Mesma RSV efetiva sem bônus fixo → reserva ×1,25 do Receptáculo por cima do escalonamento.
		int expected = Math.round((100f + 18f * d.effective[Attr.RSV]) * 100f * Origins.VESSEL_RESERVE);
		check(Math.abs(d.maxEnergy - expected) <= 1 && d.maxEnergy > humanMax * 1.25f,
				"reserva ×1,25: " + d.maxEnergy + " vs " + humanMax);
		check(d.innate != Origins.SHRINE, "Maldição Especial nunca sorteia Santuário");
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		check(OriginRules.outgoingMultiplier(p, d, zombie) == 1f, "vida cheia sem selo");
		p.setHealth(p.getMaxHealth() * 0.2f);
		check(Math.abs(OriginRules.outgoingMultiplier(p, d, zombie) - Origins.VESSEL_SEAL_DAMAGE) < 1e-5, "selo abaixo de 30%");

		ServerPlayer sukuna = player(helper, Origins.VESSEL, Origins.VESSEL_SUKUNA);
		SorcererData sd = SorcererAttachments.get(sukuna);
		check(sd.innate == Origins.SHRINE, "Receptáculo do Sukuna tem Santuário");
		sukuna.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 60, 0));
		check(!sukuna.hasEffect(MobEffects.POISON), "Receptáculo do Sukuna imune a Veneno");
		sukuna.setHealth(sukuna.getMaxHealth() * 0.2f);
		check(Math.abs(OriginRules.outgoingMultiplier(sukuna, sd, zombie) - Origins.SUKUNA_VESSEL_SEAL_DAMAGE) < 1e-5, "selo do Sukuna ×1,22");
		float noReinforceMelee = OriginRules.meleeMultiplier(sukuna, sd, zombie, PlayerSorcerer.now(sukuna));
		sd.reinforcing = true;
		float reinforceMelee = OriginRules.meleeMultiplier(sukuna, sd, zombie, PlayerSorcerer.now(sukuna));
		check(Math.abs(reinforceMelee - noReinforceMelee * Origins.SUKUNA_MELEE_BONUS) < 1e-5, "Sukuna +10% físico exige Reforço");
		sd.reinforcing = false;
		zombie.discard();
		remove(human);
		remove(p);
		remove(sukuna);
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
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.KAMO);
		SorcererData d = SorcererAttachments.get(p);
		int before = d.unspentPoints;
		com.sorcerersandcurses.logic.Progression.setLevel(d, 10);
		check(d.unspentPoints == before + 9 * com.sorcerersandcurses.logic.Progression.POINTS_PER_LEVEL + 1, "bônus no nível 10");
		remove(p);
		helper.succeed();
	}

	// (f) Habilidades base das técnicas canônicas contra um zumbi.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void innateBaseAbilities(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.INUMAKI);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		long now = PlayerSorcerer.now(p);

		// Fala Amaldiçoada
		use(p, d, Techniques.innateTech(Origins.CURSED_SPEECH, 0), zombie);
		check(use(p, d, Techniques.innateTech(Origins.CURSED_SPEECH, 2), zombie) > 0, "Fala Amaldiçoada fere");

		// Ilimitado
		d.innate = Origins.LIMITLESS;
		check(use(p, d, Techniques.innateTech(Origins.LIMITLESS, 0), zombie) > 0, "Azul fere");
		com.sorcerersandcurses.technique.LimitlessOrbs.discardOwnedBy(p);
		use(p, d, Techniques.innateTech(Origins.LIMITLESS, 1), zombie);
		check(d.reflectUntil > now, "Mugen ligado");

		// Manipulação de Sangue
		d.innate = Origins.BLOOD_MANIPULATION;
		use(p, d, Techniques.innateTech(Origins.BLOOD_MANIPULATION, 0), zombie);
		check(d.focusUntil > now, "Escala Vermelha ligada");
		check(use(p, d, Techniques.innateTech(Origins.BLOOD_MANIPULATION, 1), zombie) > 0, "Sangue Perfurante fere");

		// Boneco de Palha
		d.innate = Origins.STRAW_DOLL;
		check(use(p, d, Techniques.innateTech(Origins.STRAW_DOLL, 0), zombie) > 0, "Boneco de Palha fere");
		check(Marks.has(Marks.CANDLE, zombie, p), "Boneco de Palha marca");
		p.setYRot(180f);
		float det = use(p, d, Techniques.innateTech(Origins.STRAW_DOLL, 2), zombie);
		p.setYRot(0f);
		check(det > 0 && !Marks.has(Marks.CANDLE, zombie, p), "Ressonância detona a marca");

		// Santuário e Plantas da Calamidade
		d.innate = Origins.SHRINE;
		check(use(p, d, Techniques.innateTech(Origins.SHRINE, 0), zombie) > 0, "Desmantelar fere");
		d.innate = Origins.DISASTER_PLANTS;
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_PLANTS, 1), zombie) > 0, "Sementes ferem");
		check(Marks.has(Marks.SEED, zombie, p), "Sementes plantam a Semente Parasita");

		zombie.discard();
		remove(p);
		helper.succeed();
	}

	// (h) Fase 6A Etapa 3: identidade PvP de Fala Amaldiçoada, Boogie Woogie, Chamas e Plantas.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void innatePvpKits(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.INUMAKI);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		Vec3 home = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		Vec3 front = helper.absoluteVec(new Vec3(2.5, 2, 5.5));

		// Fala: parede bloqueia a voz; Eco empilha até 3 e Torça! consome.
		int halt = Techniques.innateTech(Origins.CURSED_SPEECH, 0);
		helper.setBlock(new BlockPos(2, 2, 4), Blocks.STONE);
		helper.setBlock(new BlockPos(2, 3, 4), Blocks.STONE);
		use(p, d, halt, zombie);
		check(!Marks.has(Marks.ECHO, zombie, p), "parede bloqueia a voz");
		helper.setBlock(new BlockPos(2, 2, 4), Blocks.AIR);
		helper.setBlock(new BlockPos(2, 3, 4), Blocks.AIR);
		for (int i = 0; i < 4; i++) {
			use(p, d, halt, zombie);
		}
		int echo = Marks.find(Marks.ECHO, zombie, p);
		check(echo >= 0 && Marks.stacks(echo) == InnateKits.ECHO_MAX, "Eco empilha até 3");
		check(use(p, d, Techniques.innateTech(Origins.CURSED_SPEECH, 3), zombie) > 0 && !Marks.has(Marks.ECHO, zombie, p),
				"Torça! fere e consome o Eco");
		long now = PlayerSorcerer.now(p);
		use(p, d, Techniques.innateTech(Origins.CURSED_SPEECH, 5), zombie);
		check(d.silencedUntil >= now + InnateKits.DIE_HOARSE_TICKS, "Morra! deixa a voz rouca");
		p.setHealth(p.getMaxHealth());

		// Durma!: jogador adormece e acorda ao sofrer dano.
		ServerPlayer victim = helper.makeMockServerPlayerInLevel();
		SorcererData vd = SorcererAttachments.get(victim);
		InnateTechniques.sleep(victim, InnateKits.SLEEP_TICKS, now);
		check(vd.sleepUntil > now && vd.silencedUntil > now && victim.hasEffect(MobEffects.BLINDNESS), "Durma! adormece");
		OriginRules.afterDamage(victim, victim.damageSources().magic(), 1f);
		check(vd.sleepUntil == 0 && vd.silencedUntil <= PlayerSorcerer.now(victim) && !victim.hasEffect(MobEffects.BLINDNESS),
				"acorda ao sofrer dano");
		InnateTechniques.sleep(victim, InnateKits.SLEEP_TICKS, PlayerSorcerer.now(victim));
		check(vd.sleepUntil == 0, "imune a novo sono logo depois de acordar");

		// Boogie Woogie: Ritmo pela finta e pela troca; Vibraslap consome.
		d.innate = Origins.BOOGIE_WOOGIE;
		d.bwRhythm = 0;
		d.bwRhythmUntil = 0;
		zombie.removeAllEffects();
		use(p, d, Techniques.innateTech(Origins.BOOGIE_WOOGIE, 2), zombie);
		check(d.bwRhythm == 1 && d.feintUntil > now, "Palma Finta dá Ritmo e prepara o crítico");
		Vec3 it = zombie.position();
		use(p, d, Techniques.innateTech(Origins.BOOGIE_WOOGIE, 3), zombie);
		check(p.position().distanceTo(it) < 0.01 && d.bwRhythm == 2, "Troca Cruzada troca e soma Ritmo");
		check(zombie.hasEffect(MobEffects.WEAKNESS), "Troca Cruzada atordoa mobs");
		check(use(p, d, Techniques.innateTech(Origins.BOOGIE_WOOGIE, 5), zombie) > 0 && d.bwRhythm == 0, "Vibraslap fere e gasta o Ritmo");
		p.moveTo(home.x, home.y, home.z, 0f, 0f);
		zombie.teleportTo(front.x, front.y, front.z);
		zombie.removeAllEffects();

		// Chamas: Calor e Pira; Erupção só depois do aviso.
		d.innate = Origins.DISASTER_FLAMES;
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_FLAMES, 0), zombie) > 0 && Marks.has(Marks.FEVER, zombie, p), "Brasa aplica Calor");
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_FLAMES, 4), zombie) > 0 && !Marks.has(Marks.FEVER, zombie, p), "Pira detona o Calor");
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_FLAMES, 4), zombie) == 0f, "sem Calor a Pira não fere");

		// Plantas: Semente Parasita; Raízes e Erupção chegam depois do aviso.
		d.innate = Origins.DISASTER_PLANTS;
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_PLANTS, 1), zombie) > 0 && Marks.has(Marks.SEED, zombie, p), "Sementes plantam");
		zombie.clearFire();
		use(p, d, Techniques.innateTech(Origins.DISASTER_PLANTS, 0), zombie);
		d.innate = Origins.DISASTER_FLAMES;
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_FLAMES, 1), zombie) == 0f, "Erupção ainda não explodiu");
		helper.runAfterDelay(InnateKits.ERUPTION_DELAY + 3, () -> {
			check(!zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth(), "Erupção fere depois do aviso");
			check(!zombie.isAlive() || zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Raízes brotam e prendem");
		});
		helper.runAfterDelay(InnateKits.SEED_BLOOM_TICKS + 8, () -> {
			check(!Marks.has(Marks.SEED, zombie, p), "Semente floresce");
			zombie.discard();
			remove(victim);
			remove(p);
			helper.succeed();
		});
	}

	// (i) Fase 6A Etapa 4: Projeção (Quadros), Ilimitado (Infinito/Azul/Vermelho) e Sangue (Sangramento).
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void clanPvpKits(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.ZENIN);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		Vec3 home = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		Vec3 front = helper.absoluteVec(new Vec3(2.5, 2, 5.5));
		long now = PlayerSorcerer.now(p);

		// Projeção: acertar gera Quadro; Congelar atordoa e gasta os Quadros.
		d.innate = Origins.PROJECTION;
		d.projFrames = 0;
		d.projFramesUntil = 0;
		check(use(p, d, Techniques.innateTech(Origins.PROJECTION, 0), zombie) > 0 && d.projFrames == 1, "Traçado acerta e gera Quadro");
		zombie.removeAllEffects();
		p.moveTo(home.x, home.y, home.z, 0f, 0f);
		use(p, d, Techniques.innateTech(Origins.PROJECTION, 1), zombie);
		check(zombie.hasEffect(MobEffects.WEAKNESS) && d.projFrames == 0, "Congelar atordoa e gasta Quadros");
		p.removeAllEffects();
		p.moveTo(home.x, home.y, home.z, 180f, 0f);
		use(p, d, Techniques.innateTech(Origins.PROJECTION, 0), zombie);
		check(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "errar o avanço trava o conjurador");
		p.removeAllEffects();
		p.moveTo(home.x, home.y, home.z, 0f, 0f);
		zombie.teleportTo(front.x, front.y, front.z);

		// Ilimitado: Azul marca (o Vermelho físico que consome a marca está em LimitlessGameTests); Infinito reduz dano e
		// cai sem EA.
		d.innate = Origins.LIMITLESS;
		zombie.removeAllEffects();
		check(use(p, d, Techniques.innateTech(Origins.LIMITLESS, 0), zombie) > 0 && Marks.has(Marks.LINK, zombie, p), "Azul fere e marca");
		com.sorcerersandcurses.technique.LimitlessOrbs.discardOwnedBy(p);
		zombie.teleportTo(front.x, front.y, front.z);
		d.reflectUntil = now + 200;
		d.energy = 0;
		float taken = OriginRules.damageTakenMultiplier(p, d, p.damageSources().mobAttack(zombie), 10f, now);
		check(d.reflectUntil == 0 && taken > 0.9f, "sem EA o Infinito cai e não reduz");
		d.energy = d.maxEnergy;
		d.reflectUntil = now + 200;
		taken = OriginRules.damageTakenMultiplier(p, d, p.damageSources().mobAttack(zombie), 10f, now);
		check(taken < 0.6f && d.energy < d.maxEnergy, "com EA o Infinito reduz à metade e drena EA");
		d.reflectUntil = 0;

		// Sangue: Perfurante aplica Sangramento; Convergência custa vida e comprime; Purificação limpa.
		d.innate = Origins.BLOOD_MANIPULATION;
		zombie.removeAllEffects();
		zombie.teleportTo(front.x, front.y, front.z);
		check(use(p, d, Techniques.innateTech(Origins.BLOOD_MANIPULATION, 1), zombie) > 0 && Marks.has(Marks.TOXIN, zombie, p), "Perfurante fere e faz sangrar");
		check(Marks.cleanse(zombie) && !Marks.has(Marks.TOXIN, zombie, p), "Purificação remove o Sangramento");
		p.setHealth(p.getMaxHealth());
		p.invulnerableTime = 0;
		p.setInvulnerable(false);
		float hp = p.getHealth();
		use(p, d, Techniques.innateTech(Origins.BLOOD_MANIPULATION, 0), zombie);
		check(d.bloodChargedUntil > 0 && d.focusUntil > now, "Convergência comprime o sangue e dá Foco: " + hp + "/" + p.getHealth());
		zombie.discard();
		remove(p);
		helper.succeed();
	}

	/**
	 * Regressão do crash da Convergência: as 66 habilidades inatas saem pelo caminho real da tecla
	 * (PlayerTechniques.useSlot: animação, VFX, modelo GeckoLib, custo de vida), duas vezes seguidas, num
	 * jogador em Sobrevivência; depois as entidades físicas rodam 40 ticks. Nenhuma pode lançar exceção.
	 */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void everyInnateAbilityCastsTwiceThroughTheKey(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		SorcererData d = SorcererAttachments.get(p);
		Vec3 front = helper.absoluteVec(new Vec3(2.5, 2, 6.5));
		Zombie zombie = dummy(helper, front.x, front.y, front.z);
		int before = com.sorcerersandcurses.player.Vfx.modelsSpawned;
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			d.innate = (byte) f;
			int root = Techniques.innateTech(f, 0);
			d.masteryXp[root] = com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL);
			d.grade = (byte) Math.max(d.grade, Grade.GRADE_2);
			d.techniqueTreeMask = com.sorcerersandcurses.logic.TechniqueTree.ALL_NODES_MASK;
			d.techniqueTreeMasks[f] = (short) d.techniqueTreeMask;
			d.markAttributesDirty();
			for (int a = 0; a < Techniques.ABILITIES_PER_INNATE; a++) {
				int tech = Techniques.innateTech(f, a);
				d.slots[(d.activeBar & 1) * Techniques.SLOT_COUNT] = (short) tech;
				for (int k = 0; k < 2; k++) {
					d.energy = d.maxEnergy;
					d.silencedUntil = 0;
					d.overloadUntil = 0;
					d.cooldownUntil[tech] = 0;
					p.setHealth(p.getMaxHealth());
					p.invulnerableTime = 0;
					zombie.setHealth(zombie.getMaxHealth());
					zombie.teleportTo(front.x, front.y, front.z);
					try {
						com.sorcerersandcurses.technique.PlayerTechniques.useSlot(p, d, 0, PlayerSorcerer.now(p));
					} catch (RuntimeException ex) {
						throw new GameTestAssertException(Techniques.KEYS[tech] + " lançou " + ex);
					}
				}
			}
		}
		check(com.sorcerersandcurses.player.Vfx.modelsSpawned > before, "as conjurações trazem o modelo GeckoLib");
		check(p.isAlive(), "o custo de vida da Convergência/Escala não mata com vida cheia");
		helper.runAfterDelay(40, () -> {
			zombie.discard();
			remove(p);
			helper.succeed();
		});
	}

	// (j) Fase 6A Etapa 5: Boneco de Palha, Santuário, Proporção e Construção.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void freeFamilyKits(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		SorcererData d = SorcererAttachments.get(p);
		d.techniqueTreeMask = com.sorcerersandcurses.logic.TechniqueTree.ALL_NODES_MASK;
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		Vec3 front = helper.absoluteVec(new Vec3(2.5, 2, 5.5));

		// Boneco de Palha: Pregos empilham; Ressonância (alvo mais próximo) gasta os Pregos.
		d.innate = Origins.STRAW_DOLL;
		use(p, d, Techniques.innateTech(Origins.STRAW_DOLL, 0), zombie);
		use(p, d, Techniques.innateTech(Origins.STRAW_DOLL, 0), zombie);
		int nail = Marks.find(Marks.CANDLE, zombie, p);
		check(nail >= 0 && Marks.stacks(nail) == 2, "2 Pregos");
		check(use(p, d, Techniques.innateTech(Origins.STRAW_DOLL, 4), zombie) > 0 && !Marks.has(Marks.CANDLE, zombie, p),
				"Ressonância fere e consome os Pregos");

		// Santuário: Clivar soma vida máxima do alvo; Fuga só depois do aviso.
		d.innate = Origins.SHRINE;
		check(use(p, d, Techniques.innateTech(Origins.SHRINE, 1), zombie) > 0, "Clivar fere");

		// Proporção: Ponto 7:3 marca (sem dano), Fenda é crítica ×1,5 e consome.
		d.innate = Origins.RATIO;
		zombie.removeAllEffects();
		check(use(p, d, Techniques.innateTech(Origins.RATIO, 1), zombie) == 0f && Marks.has(Marks.ROD, zombie, p), "Ponto 7:3 marca");
		float marked = use(p, d, Techniques.innateTech(Origins.RATIO, 0), zombie);
		check(!Marks.has(Marks.ROD, zombie, p), "golpe consome o Ponto 7:3");
		float plain = use(p, d, Techniques.innateTech(Origins.RATIO, 0), zombie);
		check(marked > plain * 1.3f, "crítico no ponto: " + marked + " vs " + plain);

		// Construção: Bala Oculta pune flanco; Barricada dura mais com a Passiva I.
		d.innate = Origins.CONSTRUCTION;
		zombie.teleportTo(front.x, front.y, front.z);
		zombie.setYRot(180f); // conjurador em -Z do alvo: 180 = olhando para o conjurador
		zombie.setYHeadRot(180f);
		float facing = use(p, d, Techniques.innateTech(Origins.CONSTRUCTION, 2), zombie);
		zombie.setYRot(0f);
		zombie.setYHeadRot(0f);
		float flank = use(p, d, Techniques.innateTech(Origins.CONSTRUCTION, 2), zombie);
		check(flank > facing * 1.3f, "Bala Oculta no flanco: " + flank + " vs " + facing);
		long now = PlayerSorcerer.now(p);
		use(p, d, Techniques.innateTech(Origins.CONSTRUCTION, 1), zombie);
		check(d.stoneSkinUntil >= now + InnateKits.BARRICADE_TICKS_PASSIVE - 1, "Barricada longa com a Passiva I");
		zombie.discard();
		remove(p);
		helper.succeed();
	}

	// (g) Árvore da Técnica por pontos, Grau 2 para Ultimate, Barra 1/2 e DR de controle em PvP.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void innateExtensions(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.KAMO);
		SorcererData d = SorcererAttachments.get(p);
		Zombie zombie = dummy(helper, 2.5, 2, 5.5);
		int blood0 = Techniques.innateTech(Origins.BLOOD_MANIPULATION, 0);
		int blood1 = Techniques.innateTech(Origins.BLOOD_MANIPULATION, 1);
		int blood3 = Techniques.innateTech(Origins.BLOOD_MANIPULATION, 3);
		int blood5 = Techniques.innateTech(Origins.BLOOD_MANIPULATION, 5);
		check(!Techniques.knows(d, blood1), "habilidade 2 começa travada");
		d.masteryXp[Techniques.masteryRoot(blood0)] = com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL);
		PlayerSorcerer.handleAction(p, ActionPayload.UNLOCK_TECH_NODE, (byte) 1);
		PlayerSorcerer.handleAction(p, ActionPayload.UNLOCK_TECH_NODE, (byte) 3);
		check(Techniques.knows(d, blood3), "nó 3 desbloqueado na Árvore da Técnica");
		PlayerSorcerer.handleAction(p, ActionPayload.UNLOCK_TECH_NODE, (byte) 5);
		check(!Techniques.knows(d, blood5), "técnica máxima precisa de Grau 2");
		d.grade = Grade.GRADE_2;
		PlayerSorcerer.handleAction(p, ActionPayload.UNLOCK_TECH_NODE, (byte) 5);
		check(Techniques.knows(d, blood5), "técnica máxima liberada via árvore");
		check(use(p, d, blood5, zombie) == 0f, "Supernova só explode depois da carga (SupernovaEntity)");

		// Barra 2: equipa blood1 no slot 4 e dispara com SWITCH_BAR + USE_SLOT(0)
		check(Techniques.setSlot(d, 4, blood1), "equipa na Barra 2");
		PlayerSorcerer.handleAction(p, ActionPayload.SWITCH_BAR, (byte) 2);
		check(d.activeBar == 1 && Techniques.slotAt(d, 0) == blood1, "Barra 2 ativa");
		float hpBefore = zombie.getHealth();
		PlayerSorcerer.handleAction(p, ActionPayload.USE_SLOT, (byte) 0);
		check(zombie.getHealth() < hpBefore, "habilidade da Barra 2 executou");

		// PvP: hostile() respeita canHarmPlayer e ignora Criativo/Espectador
		net.minecraft.world.entity.player.Player pvpSurvival = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		net.minecraft.world.entity.player.Player pvpCreative = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		net.minecraft.world.entity.player.Player pvpSpectator = helper.makeMockPlayer(net.minecraft.world.level.GameType.SPECTATOR);
		boolean prevPvp = p.server.isPvpAllowed();
		try {
			p.server.setPvpAllowed(true);
			check(InnateTechniques.hostile(p, pvpSurvival), "hostile() libera PvP em Survival");
			check(!InnateTechniques.hostile(p, p), "hostile() ignora o próprio lançador");
			check(!InnateTechniques.hostile(p, pvpCreative), "hostile() ignora jogador em Criativo");
			check(!InnateTechniques.hostile(p, pvpSpectator), "hostile() ignora jogador em Espectador");
			p.server.setPvpAllowed(false);
			check(!InnateTechniques.hostile(p, pvpSurvival), "hostile() respeita PvP desativado");
		} finally {
			p.server.setPvpAllowed(prevPvp);
		}
		ServerPlayer victim = player(helper, Origins.HUMAN, Origins.CLAN_NONE);
		long now = PlayerSorcerer.now(victim);
		InnateTechniques.stun(victim, 40);
		int dur1 = victim.getEffect(MobEffects.WEAKNESS).getDuration();
		victim.removeEffect(MobEffects.WEAKNESS);
		InnateTechniques.stun(victim, 40);
		int dur2 = victim.getEffect(MobEffects.WEAKNESS).getDuration();
		victim.removeEffect(MobEffects.WEAKNESS);
		InnateTechniques.stun(victim, 40);
		int dur3 = victim.getEffect(MobEffects.WEAKNESS).getDuration();
		victim.removeEffect(MobEffects.WEAKNESS);
		InnateTechniques.stun(victim, 40);
		check(dur1 > dur2 && dur2 > dur3 && !victim.hasEffect(MobEffects.WEAKNESS), "PvP CC DR reduz e dá imunidade no 4º stun");

		// Passiva I (Nó 6) ativa bônus real apenas quando desbloqueada na árvore
		d.innate = Origins.PROJECTION;
		d.techniqueTreeMask = 1;
		d.markAttributesDirty();
		PlayerSorcerer.flush(p, d, now);
		double baseSpd = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
		d.masteryXp[Techniques.innateTech(Origins.PROJECTION, 0)] = com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(5);
		PlayerSorcerer.handleAction(p, ActionPayload.UNLOCK_TECH_NODE, (byte) 6);
		PlayerSorcerer.flush(p, d, now);
		check(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > baseSpd, "Passiva I de Projeção dá +8% velocidade após nó 6");

		d.innate = Origins.LIMITLESS;
		d.techniqueTreeMask = com.sorcerersandcurses.logic.TechniqueTree.ALL_NODES_MASK;
		check(use(p, d, Techniques.innateTech(Origins.LIMITLESS, 5), zombie) == 0f, "Roxo só fere depois da carga");
		com.sorcerersandcurses.technique.LimitlessOrbs.discardOwnedBy(p); // não abre túnel pelos outros testes
		d.innate = Origins.SHRINE;
		check(use(p, d, Techniques.innateTech(Origins.SHRINE, 5), zombie) == 0f, "Fuga só cai depois do aviso");
		d.innate = Origins.DISASTER_FLAMES;
		check(use(p, d, Techniques.innateTech(Origins.DISASTER_FLAMES, 5), zombie) == 0f, "Meteoro só cai depois do aviso");
		helper.runAfterDelay(com.sorcerersandcurses.logic.InnateKits.METEOR_DELAY + 3, () -> {
			check(!zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth(), "Meteoro fere ao cair");
			zombie.discard();
			remove(victim);
			remove(p);
			helper.succeed();
		});
	}

	// (h) Silêncio, Sobrecarga e falta de EA travam a técnica inata.
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void innateRefusals(GameTestHelper helper) {
		ServerPlayer p = player(helper, Origins.HUMAN, Origins.INUMAKI);
		SorcererData d = SorcererAttachments.get(p);
		long now = PlayerSorcerer.now(p);
		int speech = Techniques.innateTech(Origins.CURSED_SPEECH, 2);
		d.silencedUntil = now + 40;
		int energy = d.energy;
		check(!InnateTechniques.use(p, d, speech, now), "silenciado");
		d.silencedUntil = 0;
		d.overloadUntil = now + 100;
		check(!InnateTechniques.use(p, d, speech, now), "sobrecarregado");
		check(d.energy == energy, "recusa não gasta EA");
		d.overloadUntil = 0;
		d.energy = 0;
		check(!InnateTechniques.use(p, d, speech, now), "sem EA não sai");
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
		ServerPlayer barrier = player(helper, Origins.HUMAN, Origins.KAMO);
		SorcererData bd = SorcererAttachments.get(barrier);
		int controlTech = Techniques.innateTech(Origins.BLOOD_MANIPULATION, 4);
		int fullCost = Techniques.cost(bd, controlTech);
		bd.sorcererClass = Origins.BARRIER;
		bd.specialization = 1;
		check(Techniques.cost(bd, controlTech) < fullCost, "controle mais barato");
		check(Origins.rootTicks(bd, 40) > Origins.controlTicks(bd, 40), "Selador");
		check(use(barrier, bd, controlTech, zombie) > 0, "Barreira usa controle de Sangue em combate");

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
