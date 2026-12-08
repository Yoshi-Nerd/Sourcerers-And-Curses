package com.sorcerersandcurses.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.sorcerersandcurses.logic.Attr;
import com.sorcerersandcurses.logic.EnergyLogic;
import com.sorcerersandcurses.logic.Fame;
import com.sorcerersandcurses.logic.Grade;
import com.sorcerersandcurses.logic.Karma;
import com.sorcerersandcurses.logic.Origins;
import com.sorcerersandcurses.player.Summons;
import com.sorcerersandcurses.logic.Progression;
import com.sorcerersandcurses.logic.MissionBoard;
import com.sorcerersandcurses.logic.Quests;
import com.sorcerersandcurses.quest.BoardEvents;
import com.sorcerersandcurses.quest.QuestEvents;
import com.sorcerersandcurses.quest.QuestWorld;
import com.sorcerersandcurses.logic.SorcererData;
import com.sorcerersandcurses.logic.StoryFlags;
import com.sorcerersandcurses.logic.Techniques;
import com.sorcerersandcurses.player.EnergyBench;
import com.sorcerersandcurses.player.PlayerSorcerer;
import com.sorcerersandcurses.player.ServerEvents;
import com.sorcerersandcurses.player.SorcererAttachments;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Comandos de debug (/sc), só para operadores. Todos agem sobre quem executa,
 * exceto /sc info, que aceita um alvo.
 */
public final class SorcererCommands {
	private SorcererCommands() {}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private interface DataEdit {
		void apply(SorcererData d, CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException;
	}

	private static int edit(CommandContext<CommandSourceStack> ctx, DataEdit edit) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		SorcererData d = SorcererAttachments.get(player);
		edit.apply(d, ctx);
		PlayerSorcerer.flush(player, d, PlayerSorcerer.now(player));
		return info(ctx.getSource(), player);
	}

	private interface QuestAction {
		boolean apply(ServerPlayer p, SorcererData d);
	}

	private static int quest(CommandContext<CommandSourceStack> ctx, QuestAction action) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		SorcererData d = SorcererAttachments.get(player);
		boolean ok = action.apply(player, d);
		PlayerSorcerer.flush(player, d, PlayerSorcerer.now(player));
		if (!ok) {
			ctx.getSource().sendFailure(Component.translatable("command.sorcerers.quest.fail"));
			return 0;
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.quest.ok"), false);
		return 1;
	}

	private static int board(CommandContext<CommandSourceStack> ctx, QuestAction action) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		SorcererData d = SorcererAttachments.get(player);
		boolean ok = action.apply(player, d);
		PlayerSorcerer.flush(player, d, PlayerSorcerer.now(player));
		if (!ok) {
			ctx.getSource().sendFailure(Component.translatable("command.sorcerers.board.fail"));
			return 0;
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.board.ok"), false);
		return 1;
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("sc").requires(s -> s.hasPermission(2));

		root.then(Commands.literal("info")
				.executes(ctx -> info(ctx.getSource(), ctx.getSource().getPlayerOrException()))
				.then(Commands.argument("target", EntityArgument.player())
						.executes(ctx -> info(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))));

		root.then(Commands.literal("xp").then(Commands.literal("add")
				.then(Commands.argument("amount", IntegerArgumentType.integer(1))
						.executes(ctx -> edit(ctx, (d, c) -> Progression.addXp(d, IntegerArgumentType.getInteger(c, "amount")))))));

		root.then(Commands.literal("level").then(Commands.literal("set")
				.then(Commands.argument("level", IntegerArgumentType.integer(1, Progression.MAX_LEVEL))
						.executes(ctx -> edit(ctx, (d, c) -> Progression.setLevel(d, IntegerArgumentType.getInteger(c, "level")))))));

		root.then(Commands.literal("yen").then(Commands.literal("add")
				.then(Commands.argument("amount", IntegerArgumentType.integer(1))
						.executes(ctx -> edit(ctx, (d, c) -> d.addYen(IntegerArgumentType.getInteger(c, "amount")))))));

		LiteralArgumentBuilder<CommandSourceStack> tp = Commands.literal("tp")
				.then(Commands.literal("add")
						.then(Commands.argument("amount", IntegerArgumentType.integer(1))
								.executes(ctx -> edit(ctx, (d, c) -> {
									d.trainingPoints += IntegerArgumentType.getInteger(c, "amount");
									d.markSheetDirty();
								}))))
				.then(Commands.literal("institute").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					com.sorcerersandcurses.world.WorldSites.teleportToInstitute(p);
					ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.tp.institute"), false);
					return 1;
				}))
				.then(Commands.literal("city").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					com.sorcerersandcurses.world.WorldSites.teleportToCity(p);
					ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.tp.city"), false);
					return 1;
				}));
		root.then(tp);

		root.then(Commands.literal("site")
				.then(Commands.literal("info").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					ctx.getSource().sendSuccess(() -> com.sorcerersandcurses.world.WorldSites.infoComponent(p), false);
					return 1;
				}))
				.then(Commands.literal("rebuild").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					com.sorcerersandcurses.world.WorldSites.rebuildInstitute(p.server.overworld());
					ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.rebuild.institute"), false);
					return 1;
				})));

		root.then(Commands.literal("rebuild").then(Commands.literal("institute").executes(ctx -> {
			ServerPlayer p = ctx.getSource().getPlayerOrException();
			com.sorcerersandcurses.world.WorldSites.rebuildInstitute(p.server.overworld());
			ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.rebuild.institute"), false);
			return 1;
		})).then(Commands.literal("city").executes(ctx -> {
			com.sorcerersandcurses.world.WorldSites.rebuildCity(ctx.getSource().getServer().overworld());
			ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.rebuild.city"), false);
			return 1;
		})));

		root.then(Commands.literal("curtain")
				.then(Commands.literal("start").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					com.sorcerersandcurses.quest.CurtainEvents.startAt(p);
					ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.curtain.started"), false);
					return 1;
				}))
				.then(Commands.literal("clear").executes(ctx -> {
					com.sorcerersandcurses.quest.CurtainEvents.clear(ctx.getSource().getServer());
					ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.curtain.cleared"), false);
					return 1;
				})));

		root.then(Commands.literal("difficulty").then(Commands.argument("value",
				IntegerArgumentType.integer(0, com.sorcerersandcurses.logic.Difficulty.COUNT - 1)).executes(ctx -> {
			byte v = (byte) IntegerArgumentType.getInteger(ctx, "value");
			com.sorcerersandcurses.player.DifficultyRules.set(ctx.getSource().getServer(), v);
			ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.difficulty.set",
					Component.translatable("difficulty.sorcerers." + com.sorcerersandcurses.logic.Difficulty.KEYS[v])), true);
			return 1;
		})));

		root.then(Commands.literal("shrine").executes(ctx -> {
			ServerPlayer p = ctx.getSource().getPlayerOrException();
			int sx = p.getBlockX() + 3;
			int sz = p.getBlockZ();
			int sy = p.getBlockY();
			com.sorcerersandcurses.world.SealedShrineBlock.buildAltar(p.serverLevel(), sx, sy, sz);
			ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.shrine.spawned", sx, sy, sz), false);
			return 1;
		}));

		root.then(Commands.literal("points").then(Commands.literal("add")
				.then(Commands.argument("amount", IntegerArgumentType.integer(1))
						.executes(ctx -> edit(ctx, (d, c) -> {
							d.unspentPoints += IntegerArgumentType.getInteger(c, "amount");
							d.markSheetDirty();
						})))));

		LiteralArgumentBuilder<CommandSourceStack> attr = Commands.literal("attr");
		for (int i = 0; i < Attr.COUNT; i++) {
			final int index = i;
			attr.then(Commands.literal(Attr.KEYS[i])
					.then(Commands.argument("value", IntegerArgumentType.integer(0, 1000))
							.executes(ctx -> edit(ctx, (d, c) -> {
								d.attributes[index] = IntegerArgumentType.getInteger(c, "value");
								d.markAttributesDirty();
							}))));
		}
		root.then(attr);

		root.then(Commands.literal("grade")
				.then(Commands.argument("grade", IntegerArgumentType.integer(0, Grade.COUNT - 1))
						.executes(ctx -> edit(ctx, (d, c) -> Progression.setGrade(d, IntegerArgumentType.getInteger(c, "grade"))))));

		LiteralArgumentBuilder<CommandSourceStack> flag = Commands.literal("flag");
		for (int i = 0; i < StoryFlags.NAMES.length; i++) {
			final long bit = StoryFlags.bit(i);
			flag.then(Commands.literal(StoryFlags.NAMES[i])
					.then(Commands.argument("value", BoolArgumentType.bool())
							.executes(ctx -> edit(ctx, (d, c) -> d.setFlag(bit, BoolArgumentType.getBool(c, "value"))))));
		}
		root.then(flag);

		// Missões (Fase 4): começar qualquer uma (ignora pré-requisito), pular a ativa, zerar e chamar NPC.
		LiteralArgumentBuilder<CommandSourceStack> questStart = Commands.literal("start");
		for (int i = 0; i < Quests.COUNT; i++) {
			final int q = i;
			questStart.then(Commands.literal(Quests.get(q).key).executes(ctx -> quest(ctx, (p, d) -> QuestEvents.start(p, d, q, true))));
		}
		LiteralArgumentBuilder<CommandSourceStack> questNpc = Commands.literal("npc");
		for (int i = 0; i < Quests.NPC_KEYS.length; i++) {
			final int role = i;
			questNpc.then(Commands.literal(Quests.NPC_KEYS[role]).executes(ctx -> quest(ctx,
					(p, d) -> QuestWorld.spawnNpc(p.serverLevel(), role, p.getX(), p.getY(), p.getZ()) != null)));
		}
		root.then(Commands.literal("quest")
				.then(questStart)
				.then(Commands.literal("skip").executes(ctx -> quest(ctx, (p, d) -> QuestEvents.skip(p))))
				.then(Commands.literal("reset").executes(ctx -> quest(ctx, (p, d) -> {
					Quests.reset(d);
					return true;
				})))
				.then(questNpc));

		// Quadro de Missões (Fase 4.5): reroll [slot], day, grade <0..5>, complete.
		root.then(Commands.literal("board")
				.then(Commands.literal("reroll")
						.executes(ctx -> board(ctx, (p, d) -> BoardEvents.rerollAllFree(p, d)))
						.then(Commands.argument("slot", IntegerArgumentType.integer(0, MissionBoard.OFFERS - 1))
								.executes(ctx -> board(ctx, (p, d) -> BoardEvents.reroll(p, d, IntegerArgumentType.getInteger(ctx, "slot"), true)))))
				.then(Commands.literal("day").executes(ctx -> board(ctx, (p, d) -> BoardEvents.forceDay(p, d))))
				.then(Commands.literal("grade").then(Commands.argument("value", IntegerArgumentType.integer(0, Grade.COUNT - 1))
						.executes(ctx -> board(ctx, (p, d) -> BoardEvents.forceGrade(p, d, IntegerArgumentType.getInteger(ctx, "value"))))))
				.then(Commands.literal("complete").executes(ctx -> board(ctx, (p, d) -> BoardEvents.forceComplete(p, d)))));

		// Karma (0..100) e Fama/Reconhecimento.
		root.then(Commands.literal("karma")
				.then(Commands.literal("set").then(Commands.argument("value", IntegerArgumentType.integer(Karma.MIN, Karma.MAX))
						.executes(ctx -> edit(ctx, (d, c) -> Karma.set(d, IntegerArgumentType.getInteger(c, "value"))))))
				.then(Commands.literal("add").then(Commands.argument("value", IntegerArgumentType.integer(-Karma.MAX, Karma.MAX))
						.executes(ctx -> edit(ctx, (d, c) -> Karma.set(d, d.karma + IntegerArgumentType.getInteger(c, "value")))))));

		root.then(Commands.literal("fame")
				.then(Commands.literal("set").then(Commands.argument("value", IntegerArgumentType.integer(0, Fame.MAX))
						.executes(ctx -> edit(ctx, (d, c) -> Fame.set(d, IntegerArgumentType.getInteger(c, "value"))))))
				.then(Commands.literal("add").then(Commands.argument("value", IntegerArgumentType.integer(1, Fame.MAX))
						.executes(ctx -> edit(ctx, (d, c) -> Fame.add(d, IntegerArgumentType.getInteger(c, "value")))))));

		// Atalho de teste: libera a energia e enche a barra.
		root.then(Commands.literal("unlock").executes(ctx -> edit(ctx, (d, c) -> {
			d.setFlag(StoryFlags.CE_UNLOCKED, true);
			EnergyLogic.recomputeDerived(d);
			d.energy = d.maxEnergy;
		})));

		root.then(Commands.literal("energy")
				.then(Commands.literal("fill").executes(ctx -> edit(ctx, (d, c) -> d.energy = d.maxEnergy)))
				.then(Commands.literal("set").then(Commands.argument("value", IntegerArgumentType.integer(0))
						.executes(ctx -> edit(ctx, (d, c) -> d.energy = Math.min(d.maxEnergy,
								IntegerArgumentType.getInteger(c, "value") * 100)))))
				.then(Commands.literal("spend").then(Commands.argument("value", IntegerArgumentType.integer(1))
						.executes(ctx -> edit(ctx, (d, c) -> EnergyLogic.trySpend(d,
								IntegerArgumentType.getInteger(c, "value") * 100, PlayerSorcerer.now(c.getSource().getPlayerOrException())))))));

		root.then(Commands.literal("momentum").then(Commands.literal("fill")
				.executes(ctx -> edit(ctx, (d, c) -> d.momentum = SorcererData.MOMENTUM_MAX))));

		// Técnicas: aprender/esquecer e definir maestria (I a V).
		LiteralArgumentBuilder<CommandSourceStack> learn = Commands.literal("learn");
		LiteralArgumentBuilder<CommandSourceStack> forget = Commands.literal("forget");
		LiteralArgumentBuilder<CommandSourceStack> mastery = Commands.literal("mastery");
		for (int i = 0; i < Techniques.COUNT; i++) {
			final int tech = i;
			if (i < Techniques.INNATE_BASE) {
				learn.then(Commands.literal(Techniques.KEYS[i]).executes(ctx -> edit(ctx, (d, c) -> Techniques.learn(d, tech, true))));
				forget.then(Commands.literal(Techniques.KEYS[i]).executes(ctx -> edit(ctx, (d, c) -> Techniques.learn(d, tech, false))));
			}
			if (i >= Techniques.INNATE_BASE && Techniques.masteryRoot(i) != i) {
				continue; // a maestria inata é da família: um comando por técnica inata
			}
			boolean innateRoot = Techniques.isInnate(i);
			int maxLvl = innateRoot ? com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL : Techniques.MAX_MASTERY;
			mastery.then(Commands.literal(Techniques.KEYS[i])
					.then(Commands.argument("level", IntegerArgumentType.integer(1, maxLvl))
							.executes(ctx -> edit(ctx, (d, c) -> {
								int lvl = IntegerArgumentType.getInteger(c, "level");
								d.masteryXp[Techniques.masteryRoot(tech)] = innateRoot
										? com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(lvl)
										: Techniques.xpForLevel(lvl);
								d.techDirty = true;
							}))));
		}
		root.then(learn);
		root.then(forget);
		root.then(mastery);

		root.then(Commands.literal("techtree")
				.then(Commands.literal("unlockall").executes(ctx -> edit(ctx, (d, c) -> {
					if (Origins.hasInnate(d.innate)) {
						int r = Techniques.innateTech(d.innate, 0);
						d.masteryXp[r] = Math.max(d.masteryXp[r], com.sorcerersandcurses.logic.TechniqueTree.xpForLevel(com.sorcerersandcurses.logic.TechniqueTree.MAX_LEVEL));
						d.grade = (byte) Math.max(d.grade, Grade.GRADE_2);
						d.techniqueTreeMask = com.sorcerersandcurses.logic.TechniqueTree.ALL_NODES_MASK;
						d.techniqueTreeMasks[d.innate] = (short) d.techniqueTreeMask;
						Techniques.replaceInnateSlots(d, d.innate);
						d.markAttributesDirty();
						d.techDirty = true;
					}
				})))
				.then(Commands.literal("reset").executes(ctx -> edit(ctx, (d, c) -> com.sorcerersandcurses.logic.TechniqueTree.respec(d, true)))));

		registerOrigins(root);

		LiteralArgumentBuilder<CommandSourceStack> vowCmd = Commands.literal("vow");
		vowCmd.then(Commands.literal("list").executes(ctx -> {
			ServerPlayer p = ctx.getSource().getPlayerOrException();
			SorcererData d = SorcererAttachments.get(p);
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < com.sorcerersandcurses.logic.BindingVows.COUNT; i++) {
				if (i > 0) sb.append(" | ");
				sb.append(com.sorcerersandcurses.logic.BindingVows.KEYS[i]).append(':')
						.append(com.sorcerersandcurses.logic.BindingVows.isActive(d, i) ? "ON" : "off");
			}
			String out = sb.toString();
			ctx.getSource().sendSuccess(() -> Component.literal("Vows (" + com.sorcerersandcurses.logic.BindingVows.activeCount(d)
					+ "/" + com.sorcerersandcurses.logic.BindingVows.MAX_ACTIVE + "): " + out), false);
			return 1;
		}));
		LiteralArgumentBuilder<CommandSourceStack> vowToggle = Commands.literal("toggle");
		for (int v = 0; v < com.sorcerersandcurses.logic.BindingVows.COUNT; v++) {
			final int vowId = v;
			vowToggle.then(Commands.literal(com.sorcerersandcurses.logic.BindingVows.KEYS[v]).executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				SorcererData d = SorcererAttachments.get(p);
				com.sorcerersandcurses.technique.ApexTechniques.toggleVow(p, d, vowId, PlayerSorcerer.now(p));
				PlayerSorcerer.flush(p, d, PlayerSorcerer.now(p));
				return 1;
			}));
		}
		vowCmd.then(vowToggle);
		root.then(vowCmd);

		LiteralArgumentBuilder<CommandSourceStack> domainCmd = Commands.literal("domain");
		domainCmd.then(Commands.literal("clear").executes(ctx -> {
			com.sorcerersandcurses.technique.ActiveDomains.clear();
			ctx.getSource().sendSuccess(() -> Component.literal("[SC] Todos os Domínios ativos removidos."), false);
			return 1;
		}));
		LiteralArgumentBuilder<CommandSourceStack> domainTest = Commands.literal("test");
		for (int f = 0; f < Origins.INNATE_COUNT; f++) {
			final byte family = (byte) f;
			domainTest.then(Commands.literal(Origins.INNATE_KEYS[f]).executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				long now = PlayerSorcerer.now(p);
				com.sorcerersandcurses.technique.ActiveDomains.expandEntityOrTest(p.serverLevel(), null, family,
						p.getX(), p.getY(), p.getZ(), com.sorcerersandcurses.logic.DomainLogic.BASE_RADIUS, 240, 3.0f, 5.0f, now);
				ctx.getSource().sendSuccess(() -> Component.literal("[SC] Domínio rival de teste expandido: " + Origins.INNATE_KEYS[family]), false);
				return 1;
			}));
		}
		domainCmd.then(domainTest);
		root.then(domainCmd);

		root.then(Commands.literal("reset").executes(ctx -> edit(ctx, (d, c) -> d.copyPersistentFrom(new SorcererData()))));

		root.then(Commands.literal("perf").executes(ctx -> {
			ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.perf",
					ctx.getSource().getServer().getPlayerList().getPlayerCount(),
					String.format("%.2f", ServerEvents.PERF.averageMicros()),
					String.format("%.2f", ServerEvents.PERF.maxMicros()),
					ServerEvents.PERF.samples()), false);
			return 1;
		}));

		root.then(Commands.literal("bench")
				.then(Commands.argument("players", IntegerArgumentType.integer(1, 10000))
						.then(Commands.argument("seconds", IntegerArgumentType.integer(1, 120))
								.executes(ctx -> {
									if (EnergyBench.running()) {
										ctx.getSource().sendFailure(Component.translatable("command.sorcerers.bench.busy"));
										return 0;
									}
									int players = IntegerArgumentType.getInteger(ctx, "players");
									int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
									EnergyBench.start(ctx.getSource(), players, seconds);
									ctx.getSource().sendSuccess(() -> Component.translatable("command.sorcerers.bench.start", players, seconds), false);
									return 1;
								}))));

		dispatcher.register(root);
	}

	/**
	 * Origem, classe e técnica inata (Fase 3), sem as travas de nível e de escolha única:
	 * /sc origin &lt;raça&gt; [clã] | origin reset | class &lt;classe&gt; | spec &lt;1-2&gt; | innate &lt;técnica&gt; | tame
	 */
	private static void registerOrigins(LiteralArgumentBuilder<CommandSourceStack> root) {
		LiteralArgumentBuilder<CommandSourceStack> origin = Commands.literal("origin");
		origin.then(Commands.literal("reset").executes(ctx -> edit(ctx, (d, c) -> Origins.resetOrigin(d))));
		for (int r = 0; r < Origins.RACE_COUNT; r++) {
			final int race = r;
			LiteralArgumentBuilder<CommandSourceStack> raceNode = Commands.literal(Origins.RACE_KEYS[r])
					.executes(ctx -> edit(ctx, (d, c) -> forceOrigin(c, d, race, Origins.CLAN_NONE, 1f)));
			// Humanos: clãs; Receptáculo: origens de receptáculo; Maldição Desperta: origens de maldição.
			String[] keys = race == Origins.AWAKENED_CURSE ? Origins.CURSE_TYPE_KEYS
					: race == Origins.VESSEL ? Origins.VESSEL_ORIGIN_KEYS : Origins.CLAN_KEYS;
			int count = Origins.canHaveClan(race) || race == Origins.VESSEL || race == Origins.AWAKENED_CURSE ? keys.length : 0;
			for (int k = 0; k < count; k++) {
				final int clan = k;
				raceNode.then(Commands.literal(keys[k]).executes(ctx -> edit(ctx, (d, c) -> forceOrigin(c, d, race, clan, 1f))));
			}
			if (race == Origins.AWAKENED_CURSE) {
				raceNode.then(Commands.literal("humanity").executes(ctx -> edit(ctx,
						(d, c) -> forceOrigin(c, d, race, Origins.CURSE_TYPE_NONE, 0f))));
			}
			origin.then(raceNode);
		}
		root.then(origin);

		LiteralArgumentBuilder<CommandSourceStack> cls = Commands.literal("class");
		for (int k = 0; k < Origins.CLASS_COUNT; k++) {
			final int value = k;
			cls.then(Commands.literal(Origins.CLASS_KEYS[k]).executes(ctx -> edit(ctx, (d, c) -> {
				d.sorcererClass = (byte) value;
				d.specialization = Origins.SPEC_NONE;
				d.markAttributesDirty();
				d.techDirty = true;
			})));
		}
		root.then(cls);

		root.then(Commands.literal("spec").then(Commands.argument("spec", IntegerArgumentType.integer(0, 2))
				.executes(ctx -> edit(ctx, (d, c) -> {
					d.specialization = (byte) IntegerArgumentType.getInteger(c, "spec");
					d.markAttributesDirty();
				}))));

		LiteralArgumentBuilder<CommandSourceStack> innate = Commands.literal("innate");
		for (int k = 0; k < Origins.INNATE_COUNT; k++) {
			final int value = k;
			innate.then(Commands.literal(Origins.INNATE_KEYS[k]).executes(ctx -> edit(ctx, (d, c) -> {
				byte before = d.innate;
				d.innate = (byte) value;
				Techniques.replaceInnateSlots(d, before);
				d.markSheetDirty();
			})));
		}
		root.then(innate);

		// Doma o monstro mais perto (teste do Invocador sem depender da sorte).
		root.then(Commands.literal("tame").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayerOrException();
			SorcererData d = SorcererAttachments.get(player);
			java.util.List<net.minecraft.world.entity.monster.Monster> near = player.level().getEntitiesOfClass(
					net.minecraft.world.entity.monster.Monster.class, player.getBoundingBox().inflate(8), m -> !Summons.isTamed(m));
			if (near.isEmpty()) {
				ctx.getSource().sendFailure(Component.literal("[SC] Nenhum monstro a 8 blocos"));
				return 0;
			}
			net.minecraft.world.entity.monster.Monster m = near.get(0);
			if (Summons.spawnTamed(player, d, m) != null) {
				m.discard();
			}
			return 1;
		}));

		// Boneco de Treino no ponto mirado (até 20 blocos), virado para o jogador.
		root.then(Commands.literal("dummy").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayerOrException();
			net.minecraft.world.phys.HitResult hit = player.pick(20, 1f, false);
			net.minecraft.world.phys.Vec3 at = hit.getLocation();
			if (hit instanceof net.minecraft.world.phys.BlockHitResult block && hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
				net.minecraft.core.BlockPos pos = block.getBlockPos().relative(block.getDirection());
				at = new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			}
			com.sorcerersandcurses.technique.TrainingDummyEntity.spawn(player.serverLevel(), at.x, at.y, at.z, player.getYRot() + 180f);
			ctx.getSource().sendSuccess(() -> Component.translatable("message.sorcerers.dummy_spawned"), false);
			return 1;
		}));

		// Árvore de Habilidades Completa (Fase 10): pontos, reset e desbloqueio de mentores para teste.
		root.then(Commands.literal("tree")
				.then(Commands.literal("info").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					SorcererData d = SorcererAttachments.get(p);
					ctx.getSource().sendSuccess(() -> Component.literal(
							"[SC] Pontos de Habilidade: " + com.sorcerersandcurses.logic.SkillTree.availablePoints(d)
									+ " livres / " + com.sorcerersandcurses.logic.SkillTree.earnedPoints(d)
									+ " ganhos (Controle=" + com.sorcerersandcurses.logic.SkillTree.treePoints(d, 0)
									+ ", Foco=" + com.sorcerersandcurses.logic.SkillTree.treePoints(d, 1)
									+ ", Auras=" + com.sorcerersandcurses.logic.SkillTree.treePoints(d, 2)
									+ ", Reversa=" + com.sorcerersandcurses.logic.SkillTree.treePoints(d, 3)
									+ ", Domínio=" + com.sorcerersandcurses.logic.SkillTree.treePoints(d, 4) + ")"), false);
					return 1;
				}))
				.then(Commands.literal("points").then(Commands.argument("n", IntegerArgumentType.integer(1, 100))
						.executes(ctx -> edit(ctx, (d, c) -> {
							d.bonusSkillPoints += IntegerArgumentType.getInteger(c, "n");
							d.skillDirty = true;
							d.markSheetDirty();
						}))))
				.then(Commands.literal("reset").executes(ctx -> edit(ctx, (d, c) -> com.sorcerersandcurses.logic.SkillTree.reset(d))))
				.then(Commands.literal("unlock_mentors").executes(ctx -> edit(ctx, (d, c) -> {
					d.setFlag(StoryFlags.SIMPLE_DOMAIN_LEARNED, true);
					d.setFlag(StoryFlags.RCT_LEARNED, true);
					d.setFlag(StoryFlags.DOMAIN_LEARNED, true);
				}))));

		// Missões de história: maldições ainda não fazem (questline própria no roadmap).
		root.then(Commands.literal("story").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayerOrException();
			if (!Origins.canDoStory(SorcererAttachments.get(player))) {
				ctx.getSource().sendFailure(Component.translatable("message.sorcerers.story_blocked_curse"));
				return 0;
			}
			ctx.getSource().sendSuccess(() -> Component.translatable("message.sorcerers.story_available"), false);
			return 1;
		}));
	}

	/** Refaz a origem do zero (comando de teste). */
	private static void forceOrigin(CommandContext<CommandSourceStack> ctx, SorcererData d, int race, int clan,
			float humanity) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		byte cls = d.sorcererClass;
		byte spec = d.specialization;
		Origins.resetOrigin(d);
		Origins.createOrigin(d, race, clan, player.getRandom().nextFloat(), player.getRandom().nextFloat(), humanity);
		if (Origins.classAllowed(race, cls)) {
			d.sorcererClass = cls;
			d.specialization = spec;
		}
	}

	private static int info(CommandSourceStack source, ServerPlayer player) {
		SorcererData d = SorcererAttachments.get(player);
		long now = PlayerSorcerer.now(player);
		StringBuilder attrs = new StringBuilder();
		for (int i = 0; i < Attr.COUNT; i++) {
			if (i > 0) {
				attrs.append(' ');
			}
			attrs.append(Attr.KEYS[i].toUpperCase()).append('=').append(d.attributes[i]);
		}
		StringBuilder flags = new StringBuilder();
		for (int i = 0; i < StoryFlags.NAMES.length; i++) {
			if (d.hasFlag(StoryFlags.bit(i))) {
				flags.append(flags.isEmpty() ? "" : ",").append(StoryFlags.NAMES[i]);
			}
		}
		StringBuilder techs = new StringBuilder();
		for (int i = 0; i < Techniques.COUNT; i++) {
			if (Techniques.knows(d, i)) {
				String lvl = Techniques.isInnate(i)
						? "Nv " + com.sorcerersandcurses.logic.TechniqueTree.level(d.masteryXp[Techniques.masteryRoot(i)])
						: Techniques.ROMAN[Techniques.masteryLevel(d, i) - 1];
				techs.append(techs.isEmpty() ? "" : ",").append(Techniques.KEYS[i]).append(' ')
						.append(lvl).append(" (").append(d.masteryXp[Techniques.masteryRoot(i)]).append(')');
			}
		}
		String originKey = d.race == Origins.AWAKENED_CURSE ? Origins.key(Origins.CURSE_TYPE_KEYS, d.clan)
				: d.race == Origins.VESSEL ? Origins.key(Origins.VESSEL_ORIGIN_KEYS, d.clan)
				: Origins.key(Origins.CLAN_KEYS, d.clan);
		String text = String.format(
				"[SC] %s | %s/%s/%s(%s) inata=%s | Nv %d (%d/%d XP) | Grau %s | Pontos %d | TP %d (comprados %d) | %s | EA %d/%d | Ímpeto %d | reforço=%s concentração=%s sobrecarga=%s | flags: %s | técnicas: %s",
				player.getGameProfile().getName(), Origins.key(Origins.RACE_KEYS, d.race), originKey,
				Origins.key(Origins.CLASS_KEYS, d.sorcererClass), Origins.specKey(d.sorcererClass, d.specialization),
				Origins.innateKey(d.innate), d.level, d.xp, Progression.xpToNext(d.level), Grade.KEYS[d.grade],
				d.unspentPoints, d.trainingPoints, d.purchasedPoints, attrs, d.energy / 100, d.maxEnergy / 100,
				d.momentum / 10, d.reinforcing, d.concentrating, d.overloaded(now), flags.isEmpty() ? "-" : flags, techs);
		source.sendSuccess(() -> Component.literal(text), false);
		return 1;
	}
}
