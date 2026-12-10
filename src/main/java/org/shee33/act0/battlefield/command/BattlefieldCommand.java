package org.shee33.act0.battlefield.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.bot.AimModel;
import org.shee33.act0.battlefield.bot.mc.BotManager;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.ConquestRules;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.MapTemplate;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.hologram.BattlefieldEntranceHolograms;
import org.shee33.act0.battlefield.match.ConquestManager;
import org.shee33.act0.battlefield.match.ConquestMatch;
import org.shee33.act0.battlefield.match.MapTemplateManager;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.reg.BattlefieldRegistry;

public final class BattlefieldCommand {
   static final SuggestionProvider<CommandSourceStack> FACTION_NAMES = (c, b) -> {
      FactionNames names = BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81372_()).factionNames();

      for (String name : List.of(names.alpha(), names.bravo())) {
         b.suggest(StringArgumentType.escapeIfRequired(name));
      }

      return b.buildFuture();
   };

   private BattlefieldCommand() {
   }

   public static void attachTo(LiteralArgumentBuilder<CommandSourceStack> root) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)root.executes(
                                                                                                BattlefieldCommand::openUi
                                                                                             ))
                                                                                             .then(Commands.m_82127_("ui").executes(BattlefieldCommand::openUi)))
                                                                                          .then(
                                                                                             Commands.m_82127_("browse").executes(BattlefieldCommand::openUi)
                                                                                          ))
                                                                                       .then(Commands.m_82127_("browser").executes(BattlefieldCommand::openUi)))
                                                                                    .then(Commands.m_82127_("join").executes(BattlefieldCommand::join)))
                                                                                 .then(
                                                                                    ((LiteralArgumentBuilder)Commands.m_82127_("joinall")
                                                                                          .requires(s -> s.m_6761_(2)))
                                                                                       .executes(BattlefieldCommand::joinAll)
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)Commands.m_82127_("join_all")
                                                                                       .requires(s -> s.m_6761_(2)))
                                                                                    .executes(BattlefieldCommand::joinAll)
                                                                              ))
                                                                           .then(
                                                                              Commands.m_82127_("quickjoin")
                                                                                 .then(
                                                                                    Commands.m_82129_("battle", StringArgumentType.greedyString())
                                                                                       .executes(BattlefieldCommand::quickJoin)
                                                                                 )
                                                                           ))
                                                                        .then(
                                                                           Commands.m_82127_("quick_join")
                                                                              .then(
                                                                                 Commands.m_82129_("battle", StringArgumentType.greedyString())
                                                                                    .executes(BattlefieldCommand::quickJoin)
                                                                              )
                                                                        ))
                                                                     .then(Commands.m_82127_("leave").executes(BattlefieldCommand::leave)))
                                                                  .then(Commands.m_82127_("squad").executes(BattlefieldCommand::squadInfo)))
                                                               .then(buildBotBranch()))
                                                            .then(buildOrderBranch()))
                                                         .then(Commands.m_82127_("status").executes(BattlefieldCommand::status)))
                                                      .then(buildHologramBranch()))
                                                   .then(
                                                      ((LiteralArgumentBuilder)Commands.m_82127_("base").requires(s -> s.m_6761_(2)))
                                                         .then(
                                                            ((LiteralArgumentBuilder)Commands.m_82127_("set")
                                                                  .then(Commands.m_82127_("alpha").executes(c -> setBase(c, Faction.ALPHA))))
                                                               .then(Commands.m_82127_("bravo").executes(c -> setBase(c, Faction.BRAVO)))
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                                                                              "map"
                                                                           )
                                                                           .requires(s -> s.m_6761_(2)))
                                                                        .then(
                                                                           Commands.m_82127_("name")
                                                                              .then(
                                                                                 Commands.m_82129_("name", StringArgumentType.string())
                                                                                    .then(
                                                                                       Commands.m_82129_("faction1", StringArgumentType.string())
                                                                                          .suggests(FACTION_NAMES)
                                                                                          .then(
                                                                                             Commands.m_82129_("faction2", StringArgumentType.string())
                                                                                                .suggests(FACTION_NAMES)
                                                                                                .then(
                                                                                                   Commands.m_82129_(
                                                                                                         "tickets", IntegerArgumentType.integer(1, 100000)
                                                                                                      )
                                                                                                      .executes(BattlefieldCommand::setMapName)
                                                                                                )
                                                                                          )
                                                                                    )
                                                                              )
                                                                        ))
                                                                     .then(
                                                                        Commands.m_82127_("tickets")
                                                                           .then(
                                                                              Commands.m_82129_("value", IntegerArgumentType.integer(1, 100000))
                                                                                 .executes(BattlefieldCommand::setTicketsCmd)
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     ((LiteralArgumentBuilder)Commands.m_82127_("returnpoint")
                                                                           .executes(BattlefieldCommand::setReturnPoint))
                                                                        .then(Commands.m_82127_("clear").executes(BattlefieldCommand::clearReturnPoint))
                                                                  ))
                                                               .then(
                                                                  Commands.m_82127_("factions")
                                                                     .then(
                                                                        Commands.m_82129_("faction1", StringArgumentType.string())
                                                                           .suggests(FACTION_NAMES)
                                                                           .then(
                                                                              Commands.m_82129_("faction2", StringArgumentType.string())
                                                                                 .suggests(FACTION_NAMES)
                                                                                 .executes(BattlefieldCommand::setFactions)
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.m_82127_("minplayers")
                                                                  .then(
                                                                     Commands.m_82129_("value", IntegerArgumentType.integer(0, 128))
                                                                        .executes(BattlefieldCommand::setMinPlayers)
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.m_82127_("maxplayers")
                                                               .then(
                                                                  Commands.m_82129_("value", IntegerArgumentType.integer(0, 128))
                                                                     .executes(BattlefieldCommand::setMaxPlayers)
                                                               )
                                                         ))
                                                      .then(Commands.m_82127_("info").executes(BattlefieldCommand::mapInfo))
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("hud").requires(s -> s.m_6761_(2)))
                                                      .then(
                                                         Commands.m_82127_("vanilla")
                                                            .then(
                                                               Commands.m_82129_("enabled", BoolArgumentType.bool())
                                                                  .executes(BattlefieldCommand::setHudVanilla)
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.m_82127_("pointzone")
                                                         .then(
                                                            Commands.m_82129_("enabled", BoolArgumentType.bool()).executes(BattlefieldCommand::setHudPointZone)
                                                         )
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                                                                        "point"
                                                                     )
                                                                     .requires(s -> s.m_6761_(2)))
                                                                  .then(
                                                                     Commands.m_82127_("add")
                                                                        .then(
                                                                           Commands.m_82129_("pos", BlockPosArgument.m_118239_())
                                                                              .executes(BattlefieldCommand::addPointAt)
                                                                        )
                                                                  ))
                                                               .then(Commands.m_82127_("list").executes(BattlefieldCommand::listPoints)))
                                                            .then(
                                                               ((LiteralArgumentBuilder)Commands.m_82127_("boundary")
                                                                     .then(
                                                                        Commands.m_82127_("edit")
                                                                           .then(
                                                                              Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                                 .executes(BattlefieldCommand::editBoundary)
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.m_82127_("clear")
                                                                        .then(
                                                                           Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                              .executes(BattlefieldCommand::clearBoundary)
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.m_82127_("radius")
                                                               .then(
                                                                  Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                     .then(
                                                                        Commands.m_82129_("value", IntegerArgumentType.integer(1, 64))
                                                                           .executes(BattlefieldCommand::setRadius)
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.m_82127_("height")
                                                            .then(
                                                               Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                  .then(
                                                                     Commands.m_82129_("value", IntegerArgumentType.integer(1, 64))
                                                                        .executes(BattlefieldCommand::setHeight)
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.m_82127_("name")
                                                         .then(
                                                            Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                               .then(
                                                                  Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::setName)
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("marker")
                                                            .then(
                                                               Commands.m_82127_("size")
                                                                  .then(
                                                                     Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                        .then(
                                                                           Commands.m_82129_("value", DoubleArgumentType.doubleArg(0.4, 5.0))
                                                                              .executes(BattlefieldCommand::setMarkerSize)
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.m_82127_("distance")
                                                               .then(
                                                                  Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                     .then(
                                                                        Commands.m_82129_("blocks", IntegerArgumentType.integer(32, 1000))
                                                                           .executes(BattlefieldCommand::setMarkerDistance)
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.m_82127_("offset")
                                                            .then(
                                                               Commands.m_82129_("id", IntegerArgumentType.integer(0))
                                                                  .then(
                                                                     Commands.m_82129_("x", DoubleArgumentType.doubleArg(-64.0, 64.0))
                                                                        .then(
                                                                           Commands.m_82129_("y", DoubleArgumentType.doubleArg(-64.0, 64.0))
                                                                              .then(
                                                                                 Commands.m_82129_("z", DoubleArgumentType.doubleArg(-64.0, 64.0))
                                                                                    .executes(BattlefieldCommand::setMarkerOffset)
                                                                              )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.m_82127_("start").requires(s -> s.m_6761_(2)))
                                             .then(
                                                ((RequiredArgumentBuilder)Commands.m_82129_("tickets", IntegerArgumentType.integer(1, 100000))
                                                      .executes(c -> start(c, IntegerArgumentType.getInteger(c, "tickets"))))
                                                   .then(
                                                      Commands.m_82129_("name", StringArgumentType.greedyString())
                                                         .executes(
                                                            c -> start(c, IntegerArgumentType.getInteger(c, "tickets"), StringArgumentType.getString(c, "name"))
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(buildAreaBranch()))
                                 .then(buildTemplateBranch()))
                              .then(buildPresetBranch()))
                           .then(((LiteralArgumentBuilder)Commands.m_82127_("stop").requires(s -> s.m_6761_(2))).executes(BattlefieldCommand::stop)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.m_82127_("kick").requires(s -> s.m_6761_(2)))
                              .then(Commands.m_82129_("target", EntityArgument.m_91466_()).executes(BattlefieldCommand::kick))
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.m_82127_("force").requires(s -> s.m_6761_(2)))
                           .then(
                              ((RequiredArgumentBuilder)Commands.m_82129_("target", EntityArgument.m_91466_())
                                    .then(Commands.m_82127_("alpha").executes(c -> force(c, Faction.ALPHA))))
                                 .then(Commands.m_82127_("bravo").executes(c -> force(c, Faction.BRAVO)))
                           )
                     ))
                  .then(((LiteralArgumentBuilder)Commands.m_82127_("pause").requires(s -> s.m_6761_(2))).executes(BattlefieldCommand::pauseCmd)))
               .then(((LiteralArgumentBuilder)Commands.m_82127_("resume").requires(s -> s.m_6761_(2))).executes(BattlefieldCommand::resumeCmd)))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("tickets").requires(s -> s.m_6761_(2)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.m_82127_("set")
                                 .then(
                                    Commands.m_82127_("alpha")
                                       .then(
                                          Commands.m_82129_("amount", IntegerArgumentType.integer(0, 100000)).executes(c -> ticketsOp(c, "set", Faction.ALPHA))
                                       )
                                 ))
                              .then(
                                 Commands.m_82127_("bravo")
                                    .then(Commands.m_82129_("amount", IntegerArgumentType.integer(0, 100000)).executes(c -> ticketsOp(c, "set", Faction.BRAVO)))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.m_82127_("add")
                              .then(
                                 Commands.m_82127_("alpha")
                                    .then(Commands.m_82129_("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "add", Faction.ALPHA)))
                              ))
                           .then(
                              Commands.m_82127_("bravo")
                                 .then(Commands.m_82129_("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "add", Faction.BRAVO)))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.m_82127_("sub")
                           .then(
                              Commands.m_82127_("alpha")
                                 .then(Commands.m_82129_("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "sub", Faction.ALPHA)))
                           ))
                        .then(
                           Commands.m_82127_("bravo")
                              .then(Commands.m_82129_("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "sub", Faction.BRAVO)))
                        )
                  )
            ))
         .then(Commands.m_82127_("suicide").executes(BattlefieldCommand::suicide));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildHologramBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                     "hologram"
                  )
                  .requires(src -> src.m_6761_(2)))
               .then(Commands.m_82127_("battlefield").executes(ctx -> createHologram(ctx, BattlefieldEntranceHolograms.EntryType.BATTLEFIELD))))
            .then(Commands.m_82127_("all").executes(BattlefieldCommand::createAllHolograms)))
         .then(
            ((LiteralArgumentBuilder)Commands.m_82127_("clear").executes(ctx -> clearHolograms(ctx, 6.0)))
               .then(
                  Commands.m_82129_("radius", DoubleArgumentType.doubleArg(1.0, 64.0))
                     .executes(ctx -> clearHolograms(ctx, DoubleArgumentType.getDouble(ctx, "radius")))
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildOrderBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.m_82127_("order")
            .then(Commands.m_82127_("attack").then(Commands.m_82129_("pointId", IntegerArgumentType.integer(0)).executes(c -> setOrder(c, true)))))
         .then(Commands.m_82127_("defend").then(Commands.m_82129_("pointId", IntegerArgumentType.integer(0)).executes(c -> setOrder(c, false))));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildAreaBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                        "area"
                     )
                     .then(Commands.m_82127_("info").executes(BattlefieldCommand::areaInfo)))
                  .then(
                     ((LiteralArgumentBuilder)Commands.m_82127_("set").requires(s -> s.m_6761_(2)))
                        .then(
                           Commands.m_82129_("minX", IntegerArgumentType.integer())
                              .then(
                                 Commands.m_82129_("minY", IntegerArgumentType.integer())
                                    .then(
                                       Commands.m_82129_("minZ", IntegerArgumentType.integer())
                                          .then(
                                             Commands.m_82129_("maxX", IntegerArgumentType.integer())
                                                .then(
                                                   Commands.m_82129_("maxY", IntegerArgumentType.integer())
                                                      .then(Commands.m_82129_("maxZ", IntegerArgumentType.integer()).executes(BattlefieldCommand::areaSet))
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(((LiteralArgumentBuilder)Commands.m_82127_("clear").requires(s -> s.m_6761_(2))).executes(BattlefieldCommand::areaClear)))
            .then(
               ((LiteralArgumentBuilder)Commands.m_82127_("here").requires(s -> s.m_6761_(2)))
                  .then(Commands.m_82129_("radius", IntegerArgumentType.integer(8, 4096)).executes(BattlefieldCommand::areaHere))
            ))
         .then(
            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("polygon").requires(s -> s.m_6761_(2)))
                  .then(Commands.m_82127_("edit").executes(BattlefieldCommand::areaPolygonEdit)))
               .then(Commands.m_82127_("clear").executes(BattlefieldCommand::areaPolygonClear))
         );
   }

   private static int createHologram(CommandContext<CommandSourceStack> ctx, BattlefieldEntranceHolograms.EntryType type) throws CommandSyntaxException {
      return BattlefieldEntranceHolograms.create(((CommandSourceStack)ctx.getSource()).m_81375_(), type);
   }

   private static int createAllHolograms(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      return BattlefieldEntranceHolograms.createAll(((CommandSourceStack)ctx.getSource()).m_81375_());
   }

   private static int clearHolograms(CommandContext<CommandSourceStack> ctx, double radius) throws CommandSyntaxException {
      return BattlefieldEntranceHolograms.clear(((CommandSourceStack)ctx.getSource()).m_81375_(), radius);
   }

   private static int suicide(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ((CommandSourceStack)c.getSource()).m_81375_().m_6074_();
      return 1;
   }

   private static int joinAll(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      return Act0Battlefield.manager().joinAllInWorld(((CommandSourceStack)c.getSource()).m_81375_());
   }

   private static int openUi(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      Act0Battlefield.manager().openFor(player);
      return 1;
   }

   private static int join(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      Faction faction = Act0Battlefield.manager().join(player);
      if (faction == null) {
         feedback(c, "§c该大战场已满员，无法加入。");
         return 0;
      } else {
         feedback(c, "§a已加入 " + namesOf(player.m_284548_()).colored(faction) + "§a，等待开局。");
         return 1;
      }
   }

   private static int leave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      if (Act0Battlefield.manager().leaveMatch(player)) {
         return 1;
      }

      Act0Battlefield.manager().leaveLobby(player.m_20148_());
      Act0Battlefield.broadcastRoomList(player.m_20194_());
      feedback(c, "§7已退出候选名单。");
      return 1;
   }

   private static int quickJoin(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      Act0Battlefield.manager().quickJoin(player, StringArgumentType.getString(c, "battle"));
      return 1;
   }

   private static int squadInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      ConquestMatch match = Act0Battlefield.manager().activeContaining(player.m_20148_());
      if (match != null && match.contains(player.m_20148_())) {
         int squadId = match.squadIdOf(player.m_20148_());
         int size = match.squadSizeOf(player.m_20148_());
         Faction faction = match.factionOf(player.m_20148_());
         feedback(
            c,
            "§a你在 " + (faction != null ? namesOf(match.level()).colored(faction) : "§7未知") + " §a第 §e" + displaySquadNumber(squadId) + " §a小队（" + size + "/4）。"
         );
         return 1;
      } else {
         feedback(c, "§7当前未加入进行中的小队。");
         return 1;
      }
   }

   private static int setOrder(CommandContext<CommandSourceStack> c, boolean attack) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      ConquestMatch match = Act0Battlefield.manager().activeContaining(player.m_20148_());
      if (match == null || !match.contains(player.m_20148_())) {
         feedback(c, "§7当前未加入任何对局。");
         return 0;
      } else if (!match.isSquadLeader(player.m_20148_())) {
         feedback(c, "§c只有小队长可以下达命令。");
         return 0;
      } else {
         int pointId = IntegerArgumentType.getInteger(c, "pointId");
         ConquestMatch mgr = match;
         String result = mgr.setSquadOrder(player.m_20148_(), pointId, attack);
         feedback(c, result != null ? result : "§a命令已下达。");
         return result != null ? 0 : 1;
      }
   }

   private static int displaySquadNumber(int squadId) {
      return squadId >= 101 ? squadId - 100 : Math.max(0, squadId);
   }

   private static int setBase(CommandContext<CommandSourceStack> c, Faction faction) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      ServerLevel level = player.m_284548_();
      BattlefieldData.get(level)
         .setBase(faction, new BattlefieldData.BaseSpawn(player.m_20185_(), player.m_20186_(), player.m_20189_(), player.m_146908_(), player.m_146909_()));
      feedback(c, "§a已把 " + namesOf(level).colored(faction) + " §a的基地设在你当前位置。");
      return 1;
   }

   static FactionNames namesOf(ServerLevel level) {
      return BattlefieldData.get(level).factionNames();
   }

   @Nullable
   private static FactionNames parseFactions(CommandContext<CommandSourceStack> c) {
      String alpha = StringArgumentType.getString(c, "faction1");
      String bravo = StringArgumentType.getString(c, "faction2");
      FactionNames.Problem problem = FactionNames.check(alpha, bravo);
      if (problem == FactionNames.Problem.OK) {
         return new FactionNames(alpha, bravo);
      }

      ((CommandSourceStack)c.getSource()).m_81352_(Component.m_237113_(switch (problem) {
         case BLANK -> "§c阵营名不能为空。";
         case TOO_LONG -> "§c阵营名最多 16 个字符——TAB 面板与对局浏览器按这个宽度排版，更长的名字会被截断。";
         case ILLEGAL_CHAR -> "§c阵营名不能含 § 格式码或控制字符（会覆盖阵营配色、打乱 HUD 排版）。";
         case DUPLICATE -> "§c两个阵营不能同名，否则玩家分不清敌我。";
         case OK -> "";
      }));
      return null;
   }

   static void reportFactions(CommandContext<CommandSourceStack> c, FactionNames names) {
      feedback(c, "§7阵营 " + names.colored(Faction.ALPHA) + " §8vs " + names.colored(Faction.BRAVO));
   }

   static int setFactions(CommandContext<CommandSourceStack> c, ServerLevel level) {
      FactionNames names = parseFactions(c);
      if (names == null) {
         return 0;
      }

      BattlefieldData.get(level).setFactionNames(names);
      feedback(c, "§a已更新本图阵营名称。");
      reportFactions(c, names);
      return 1;
   }

   private static int setFactions(CommandContext<CommandSourceStack> c) {
      return setFactions(c, ((CommandSourceStack)c.getSource()).m_81372_());
   }

   private static int setMapName(CommandContext<CommandSourceStack> c) {
      return setMapName(c, ((CommandSourceStack)c.getSource()).m_81372_());
   }

   static int setMapName(CommandContext<CommandSourceStack> c, ServerLevel level) {
      String name = StringArgumentType.getString(c, "name");
      FactionNames names = parseFactions(c);
      int tickets = IntegerArgumentType.getInteger(c, "tickets");
      if (names == null) {
         return 0;
      }

      BattlefieldData data = BattlefieldData.get(level);
      data.setMapName(name);
      data.setFactionNames(names);
      data.setTickets(tickets);
      feedback(c, "§a已将当前世界地图命名为 §e" + name + "§a，每方 §f" + tickets + "§a 票");
      reportFactions(c, names);
      return 1;
   }

   private static int setTicketsCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      int tickets = IntegerArgumentType.getInteger(c, "value");
      BattlefieldData.get(level).setTickets(tickets);
      feedback(c, "§a已设置本地图每方起始票数为 §f" + tickets);
      return 1;
   }

   private static int setReturnPoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).m_81375_();
      ServerLevel level = player.m_284548_();
      BattlefieldData.get(level)
         .setReturnPoint(
            new BattlefieldData.ReturnPoint(
               level.m_46472_().m_135782_().toString(), player.m_20185_(), player.m_20186_(), player.m_20189_(), player.m_146908_(), player.m_146909_()
            )
         );
      feedback(
         c,
         "§a已将当前位置设为对局结束返回点（"
            + level.m_46472_().m_135782_()
            + " "
            + Math.round(player.m_20185_())
            + "/"
            + Math.round(player.m_20186_())
            + "/"
            + Math.round(player.m_20189_())
            + "）。"
      );
      return 1;
   }

   private static int clearReturnPoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData.get(level).setReturnPoint(null);
      feedback(c, "§a已清除返回点，对局结束回主世界出生点。");
      return 1;
   }

   private static int setMinPlayers(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      int value = IntegerArgumentType.getInteger(c, "value");
      BattlefieldData data = BattlefieldData.get(level);
      if (value > 0) {
         String error = MatchCapacity.validate(value, data.effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get()));
         if (error != null) {
            feedback(c, "§c" + error);
            return 0;
         }
      }

      data.setMinPlayersToStart(value);
      feedback(c, value > 0 ? "§a本地图自动开始人数已设为 §e" + value : "§7本地图自动开始人数已清除，跟随全局配置（当前 " + BattlefieldConfig.MIN_PLAYERS_TO_START.get() + "）");
      Act0Battlefield.broadcastRoomList(((CommandSourceStack)c.getSource()).m_81377_());
      return 1;
   }

   private static int setHudVanilla(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      boolean vanilla = BoolArgumentType.getBool(c, "enabled");
      BattlefieldData data = BattlefieldData.get(level);
      data.setVanillaHudMode(vanilla);

      for (ServerPlayer p : level.m_6907_()) {
         BattlefieldNetwork.sendVanillaHudMode(p, vanilla, data.pointZoneHud());
      }

      feedback(c, vanilla ? "§a本图对局 HUD 已切换为原版快捷栏（右下角）模式。" : "§a本图对局 HUD 已恢复自绘武器栏。");
      return 1;
   }

   private static int setHudPointZone(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      boolean enabled = BoolArgumentType.getBool(c, "enabled");
      BattlefieldData data = BattlefieldData.get(level);
      data.setPointZoneHud(enabled);

      for (ServerPlayer p : level.m_6907_()) {
         BattlefieldNetwork.sendVanillaHudMode(p, data.vanillaHudMode(), enabled);
      }

      feedback(c, enabled ? "§a据点地面边界高亮已开启。" : "§7据点地面边界高亮已关闭。");
      return 1;
   }

   private static int setMaxPlayers(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      int value = IntegerArgumentType.getInteger(c, "value");
      BattlefieldData data = BattlefieldData.get(level);
      if (value > 0) {
         String error = MatchCapacity.validate(data.effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get()), value);
         if (error != null) {
            feedback(c, "§c" + error);
            return 0;
         }
      }

      data.setMaxPlayers(value);
      feedback(c, value > 0 ? "§a本地图人数上限已设为 §e" + value : "§7本地图人数上限已清除，跟随全局配置（当前 " + BattlefieldConfig.MAX_PLAYERS.get() + "）");
      Act0Battlefield.broadcastRoomList(((CommandSourceStack)c.getSource()).m_81377_());
      return 1;
   }

   private static int mapInfo(CommandContext<CommandSourceStack> c) {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81372_();
      BattlefieldData data = BattlefieldData.get(level);
      int min = data.effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get());
      int max = data.effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get());
      feedback(c, "§7地图 §e" + (data.mapName().isBlank() ? level.m_46472_().m_135782_() : data.mapName()));
      reportFactions(c, data.factionNames());
      feedback(c, "§7自动开始人数：§e" + min + (data.minPlayersToStartRaw() > 0 ? " §7(本地图自定义)" : " §7(跟随全局)"));
      feedback(c, "§7人数上限：§e" + max + (data.maxPlayersRaw() > 0 ? " §7(本地图自定义)" : " §7(跟随全局)"));
      feedback(c, "§7每方起始票数：§e" + (data.hasTickets() ? String.valueOf(data.ticketsRaw()) : "§c未设置（建图必须设置）"));
      BattlefieldData.ReturnPoint rp = data.returnPoint();
      feedback(
         c,
         rp == null
            ? "§7对局结束返回点：§e主世界出生点（默认）"
            : "§7对局结束返回点：§e" + rp.dimension() + " §f" + Math.round(rp.x()) + "/" + Math.round(rp.y()) + "/" + Math.round(rp.z())
      );
      return 1;
   }

   private static int addPointAt(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81372_();
      BlockPos pos = BlockPosArgument.m_118242_(c, "pos");
      level.m_46597_(pos, ((Block)BattlefieldRegistry.CONTROL_POINT.get()).m_49966_());
      ControlPointDef def = BattlefieldData.get(level).addPoint(pos);
      ((CommandSourceStack)c.getSource())
         .m_288197_(
            () -> Component.m_237113_(
               "§a已登记据点 §e"
                  + def.name()
                  + " §7("
                  + pos.m_123341_()
                  + ", "
                  + pos.m_123342_()
                  + ", "
                  + pos.m_123343_()
                  + " · 半径 "
                  + def.radius()
                  + " · 高度 "
                  + def.height()
                  + ")"
            ),
            true
         );
      return 1;
   }

   private static int listPoints(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      List<ControlPointDef> defs = BattlefieldData.get(level).points();
      if (defs.isEmpty()) {
         feedback(c, "§7当前世界没有据点。放置“据点标记”方块即可登记。");
         return 1;
      }

      feedback(c, "§e据点列表（" + defs.size() + "）：");

      for (ControlPointDef def : defs) {
         feedback(
            c,
            "§7- §f#"
               + def.pointId()
               + " §e"
               + def.name()
               + " §7@ "
               + def.pos().m_123341_()
               + ","
               + def.pos().m_123342_()
               + ","
               + def.pos().m_123343_()
               + " §7半径 "
               + def.radius()
               + " 高度 "
               + def.height()
         );
      }

      return 1;
   }

   private static int setRadius(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setRadius(IntegerArgumentType.getInteger(c, "value"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()).m_77762_();
      feedback(c, "§a据点 §e" + def.name() + " §a半径已设为 " + def.radius() + "。");
      return 1;
   }

   private static int setHeight(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setHeight(IntegerArgumentType.getInteger(c, "value"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()).m_77762_();
      feedback(c, "§a据点 §e" + def.name() + " §a高度已设为 " + def.height() + "。");
      return 1;
   }

   private static int setName(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setName(StringArgumentType.getString(c, "name"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()).m_77762_();
      feedback(c, "§a据点已重命名为 §e" + def.name() + "§a。");
      return 1;
   }

   private static int setMarkerSize(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setMarkerScale(DoubleArgumentType.getDouble(c, "value"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()).m_77762_();
      feedback(c, "§a据点 §e" + def.name() + " §a浮标大小已设为 §e" + def.markerScale() + "§a。");
      return 1;
   }

   private static int setMarkerDistance(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setMarkerDistance(IntegerArgumentType.getInteger(c, "blocks"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()).m_77762_();
      feedback(c, "§a据点 §e" + def.name() + " §a浮标距离已设为 §e" + def.markerDistance() + " §a格。");
      return 1;
   }

   private static int setMarkerOffset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      double x = DoubleArgumentType.getDouble(c, "x");
      double y = DoubleArgumentType.getDouble(c, "y");
      double z = DoubleArgumentType.getDouble(c, "z");
      def.setMarkerOffset(x, y, z);
      BattlefieldData.get(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()).m_77762_();
      feedback(c, "§a据点 §e" + def.name() + " §a浮标偏移已设为 §e" + def.markerOffsetX() + ", " + def.markerOffsetY() + ", " + def.markerOffsetZ() + "§a。");
      return 1;
   }

   private static ControlPointDef requirePoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      int id = IntegerArgumentType.getInteger(c, "id");
      ControlPointDef def = BattlefieldData.get(level).pointById(id);
      if (def == null) {
         feedback(c, "§c找不到编号为 " + id + " 的据点。");
      }

      return def;
   }

   private static int editBoundary(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      PointBoundaryWandHandler.beginEditing(((CommandSourceStack)c.getSource()).m_81375_(), def);
      return 1;
   }

   private static int clearBoundary(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      def.clearBoundary();
      BattlefieldData.get(level).m_77762_();
      feedback(c, "§a据点 §e" + def.name() + "§a 的多边形边界已清除，恢复方形半径判定。");
      return 1;
   }

   private static int start(CommandContext<CommandSourceStack> c, int tickets) throws CommandSyntaxException {
      return start(c, tickets, null);
   }

   private static int start(CommandContext<CommandSourceStack> c, int tickets, String name) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      ConquestRules rules = ConquestRules.builder().startingTickets(tickets).build();
      String err = name == null ? Act0Battlefield.manager().start(level, rules) : Act0Battlefield.manager().start(level, rules, name);
      if (err != null) {
         feedback(c, err);
         return 0;
      } else {
         feedback(c, "§6大战场已开始（每方 " + tickets + " 票" + (name == null ? "" : "，战役 " + name) + "）。");
         return 1;
      }
   }

   private static int stop(CommandContext<CommandSourceStack> c) {
      boolean stopped;
      try {
         stopped = Act0Battlefield.manager().stop(((CommandSourceStack)c.getSource()).m_81375_().m_284548_());
      } catch (CommandSyntaxException e) {
         stopped = false;
      }

      feedback(c, stopped ? "§7已停止当前大战场对局。" : "§7当前没有进行中的对局。");
      return 1;
   }

   private static int areaInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData data = BattlefieldData.get(level);
      BattleArea override = data.areaOverride();
      BattleArea effective = data.effectiveArea();
      if (!effective.isSet()) {
         feedback(c, "§7当前世界尚未布置任何据点或基地，无法推导战斗区域。");
         return 1;
      }

      feedback(c, "§b战斗区域（" + (override.isSet() ? "显式录入" : "由据点/基地推导") + "）：");
      feedback(
         c,
         "§7  范围 §f"
            + fmt(effective.minX())
            + " ~ "
            + fmt(effective.maxX())
            + " §8/ §f"
            + fmt(effective.minY())
            + " ~ "
            + fmt(effective.maxY())
            + " §8/ §f"
            + fmt(effective.minZ())
            + " ~ "
            + fmt(effective.maxZ())
      );
      feedback(c, "§7  尺寸 §f" + fmt(effective.sizeX()) + " × " + fmt(effective.sizeY()) + " × " + fmt(effective.sizeZ()));
      if (data.hasAreaBoundary()) {
         feedback(c, "§7  不规则边界 §f" + data.areaBoundary().size() + " §7个顶点（判定按多边形）");
      }

      return 1;
   }

   private static int areaSet(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      int minX = IntegerArgumentType.getInteger(c, "minX");
      int minY = IntegerArgumentType.getInteger(c, "minY");
      int minZ = IntegerArgumentType.getInteger(c, "minZ");
      int maxX = IntegerArgumentType.getInteger(c, "maxX");
      int maxY = IntegerArgumentType.getInteger(c, "maxY");
      int maxZ = IntegerArgumentType.getInteger(c, "maxZ");
      if (maxX > minX && maxY > minY && maxZ > minZ) {
         if (maxX - minX <= 8192 && maxY - minY <= 1024 && maxZ - minZ <= 8192) {
            BattlefieldData.get(level).setArea(new BattleArea(minX, minY, minZ, maxX, maxY, maxZ));
            feedback(c, "§a战斗区域已设为 §f" + minX + "," + minY + "," + minZ + " §7~ §f" + maxX + "," + maxY + "," + maxZ + "§a。");
            return 1;
         } else {
            feedback(c, "§c区域过大：单边上限 8192/1024/8192。");
            return 0;
         }
      } else {
         feedback(c, "§c区域非法：最大值必须大于最小值。");
         return 0;
      }
   }

   private static int areaClear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData data = BattlefieldData.get(level);
      data.setArea(BattleArea.EMPTY);
      data.clearAreaBoundary();
      feedback(c, "§7已清除显式战斗区域，恢复为据点/基地推导。");
      return 1;
   }

   private static int areaHere(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).m_81375_();
      int r = IntegerArgumentType.getInteger(c, "radius");
      BattleArea area = new BattleArea(p.m_20185_() - r, p.m_20186_() - 32.0, p.m_20189_() - r, p.m_20185_() + r, p.m_20186_() + 96.0, p.m_20189_() + r);
      BattlefieldData.get(p.m_284548_()).setArea(area);
      feedback(c, "§a战斗区域已设为以你为中心、半径 §e" + r + " §a格（高度自动 32~96）。");
      return 1;
   }

   private static int areaPolygonEdit(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      AreaBoundaryWandHandler.beginEditing(((CommandSourceStack)c.getSource()).m_81375_());
      return 1;
   }

   private static int areaPolygonClear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData.get(level).clearAreaBoundary();
      feedback(c, "§7已清除战斗区域的不规则多边形边界，恢复为矩形判定。");
      return 1;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildTemplateBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                        "template"
                     )
                     .requires(s -> s.m_6761_(2)))
                  .then(Commands.m_82127_("save").then(Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::templateSave))))
               .then(Commands.m_82127_("list").executes(BattlefieldCommand::templateList)))
            .then(Commands.m_82127_("delete").then(Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::templateDelete))))
         .then(Commands.m_82127_("info").then(Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::templateInfo)));
   }

   private static int templateSave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData data = BattlefieldData.get(level);
      BattleArea area = data.effectiveArea();
      if (!area.isSet()) {
         feedback(c, "§c当前世界没有设置战斗区域，无法保存模板。请先使用 /aew1 area 设置区域。");
         return 0;
      }

      String name = StringArgumentType.getString(c, "name");

      try {
         MapTemplateManager.saveTemplate(name, level, area, MapTemplateManager.DEFAULT_BASE_PATH);
         feedback(c, "§a模板 §e" + name + " §a已保存。");
         return 1;
      } catch (IOException e) {
         feedback(c, "§c保存模板失败: " + e.getMessage());
         return 0;
      } catch (IllegalArgumentException e) {
         feedback(c, "§c参数无效: " + e.getMessage());
         return 0;
      }
   }

   private static int templateList(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      try {
         List<MapTemplate> templates = MapTemplateManager.listTemplates(MapTemplateManager.DEFAULT_BASE_PATH);
         if (templates.isEmpty()) {
            feedback(c, "§7没有已保存的模板。");
            return 1;
         }

         feedback(c, "§e已保存的模板（" + templates.size() + "）：");

         for (MapTemplate t : templates) {
            feedback(c, "§7- §f" + t.name() + " §7创建于 " + t.createdAt());
         }

         return 1;
      } catch (IOException e) {
         feedback(c, "§c读取模板列表失败: " + e.getMessage());
         return 0;
      }
   }

   private static int templateDelete(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      String name = StringArgumentType.getString(c, "name");

      try {
         MapTemplateManager.deleteTemplate(name, MapTemplateManager.DEFAULT_BASE_PATH);
         feedback(c, "§a模板 §e" + name + " §a已删除。");
         return 1;
      } catch (IOException e) {
         feedback(c, "§c删除模板失败: " + e.getMessage());
         return 0;
      }
   }

   private static int templateInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      String name = StringArgumentType.getString(c, "name");

      try {
         List<MapTemplate> templates = MapTemplateManager.listTemplates(MapTemplateManager.DEFAULT_BASE_PATH);
         MapTemplate found = null;

         for (MapTemplate t : templates) {
            if (t.name().equals(name)) {
               found = t;
               break;
            }
         }

         if (found == null) {
            feedback(c, "§c未找到模板 §e" + name + "§c。");
            return 0;
         } else {
            feedback(c, "§b模板信息：");
            feedback(c, "§7名称: §f" + found.name());
            feedback(c, "§7创建时间: §f" + found.createdAt());
            feedback(c, "§7路径: §f" + found.regionPath());
            return 1;
         }
      } catch (IOException e) {
         feedback(c, "§c读取模板信息失败: " + e.getMessage());
         return 0;
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildPresetBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                        "preset"
                     )
                     .requires(s -> s.m_6761_(2)))
                  .then(Commands.m_82127_("save").then(Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::presetSave))))
               .then(Commands.m_82127_("load").then(Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::presetLoad))))
            .then(Commands.m_82127_("list").executes(BattlefieldCommand::presetList)))
         .then(Commands.m_82127_("delete").then(Commands.m_82129_("name", StringArgumentType.string()).executes(BattlefieldCommand::presetDelete)));
   }

   private static int presetSave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData data = BattlefieldData.get(level);
      String name = StringArgumentType.getString(c, "name");
      if (name.isBlank()) {
         feedback(c, "§c预设名不能为空。");
         return 0;
      } else {
         data.savePreset(name, buildCurrentSetupTag(data));
         feedback(c, "§a预设 §e" + name + " §a已保存。");
         return 1;
      }
   }

   private static int presetLoad(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData data = BattlefieldData.get(level);
      String name = StringArgumentType.getString(c, "name");
      CompoundTag tag = data.loadPreset(name);
      if (tag == null) {
         feedback(c, "§c未找到预设 §e" + name + "§c。");
         return 0;
      }

      data.clearAll();
      ListTag pointsList = tag.m_128437_("points", 10);

      for (int i = 0; i < pointsList.size(); i++) {
         data.importPoint(ControlPointDef.load(pointsList.m_128728_(i)));
      }

      if (tag.m_128441_("alphaBase")) {
         data.setBase(Faction.ALPHA, BattlefieldData.BaseSpawn.load(tag.m_128469_("alphaBase")));
      }

      if (tag.m_128441_("bravoBase")) {
         data.setBase(Faction.BRAVO, BattlefieldData.BaseSpawn.load(tag.m_128469_("bravoBase")));
      }

      if (tag.m_128441_("area")) {
         CompoundTag a = tag.m_128469_("area");
         data.setArea(
            new BattleArea(a.m_128459_("minX"), a.m_128459_("minY"), a.m_128459_("minZ"), a.m_128459_("maxX"), a.m_128459_("maxY"), a.m_128459_("maxZ"))
         );
      }

      feedback(c, "§a预设 §e" + name + " §a已加载（" + pointsList.size() + " 个据点）。");
      return 1;
   }

   private static int presetList(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      List<String> names = BattlefieldData.get(level).listPresets();
      if (names.isEmpty()) {
         feedback(c, "§7没有已保存的预设。");
         return 1;
      }

      feedback(c, "§e已保存的预设（" + names.size() + "）：");

      for (String n : names) {
         feedback(c, "§7- §f" + n);
      }

      return 1;
   }

   private static int presetDelete(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      BattlefieldData data = BattlefieldData.get(level);
      String name = StringArgumentType.getString(c, "name");
      if (!data.listPresets().contains(name)) {
         feedback(c, "§c未找到预设 §e" + name + "§c。");
         return 0;
      } else {
         data.deletePreset(name);
         feedback(c, "§a预设 §e" + name + " §a已删除。");
         return 1;
      }
   }

   private static CompoundTag buildCurrentSetupTag(BattlefieldData data) {
      CompoundTag tag = new CompoundTag();
      ListTag pointsList = new ListTag();

      for (ControlPointDef def : data.points()) {
         pointsList.add(def.save());
      }

      tag.m_128365_("points", pointsList);
      BattlefieldData.BaseSpawn alpha = data.base(Faction.ALPHA);
      if (alpha != null) {
         tag.m_128365_("alphaBase", alpha.save());
      }

      BattlefieldData.BaseSpawn bravo = data.base(Faction.BRAVO);
      if (bravo != null) {
         tag.m_128365_("bravoBase", bravo.save());
      }

      BattleArea area = data.areaOverride();
      if (area.isSet()) {
         CompoundTag a = new CompoundTag();
         a.m_128347_("minX", area.minX());
         a.m_128347_("minY", area.minY());
         a.m_128347_("minZ", area.minZ());
         a.m_128347_("maxX", area.maxX());
         a.m_128347_("maxY", area.maxY());
         a.m_128347_("maxZ", area.maxZ());
         tag.m_128365_("area", a);
      }

      return tag;
   }

   private static String fmt(double v) {
      return v == Math.floor(v) ? Integer.toString((int)v) : String.format("%.2f", v);
   }

   private static int status(CommandContext<CommandSourceStack> c) {
      ConquestManager mgr = Act0Battlefield.manager();

      try {
         if (mgr.activeFor(((CommandSourceStack)c.getSource()).m_81375_().m_284548_()) != null) {
            feedback(c, "§a当前世界大战场进行中。");
         } else {
            feedback(c, "§7当前世界空闲中。候选名单：" + mgr.lobby().size() + " 人。 ");
         }
      } catch (CommandSyntaxException e) {
         if (mgr.hasActive()) {
            feedback(c, "§a大战场进行中。");
         } else {
            feedback(c, "§7空闲中。候选名单：" + mgr.lobby().size() + " 人。");
         }
      }

      return 1;
   }

   static void feedback(CommandContext<CommandSourceStack> c, String msg) {
      CommandSourceStack source = (CommandSourceStack)c.getSource();
      source.m_288197_(() -> Component.m_237113_(msg), false);
      if (!source.m_81377_().m_129900_().m_46207_(GameRules.f_46144_) && source.m_81373_() instanceof ServerPlayer player) {
         player.m_213846_(Component.m_237113_(msg));
      }
   }

   private static int kick(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.m_91474_(c, "target");
      ConquestMatch match = Act0Battlefield.manager().activeContaining(target.m_20148_());
      if (match == null) {
         feedback(c, "§c该玩家不在任何进行中的对局中。");
         return 0;
      } else {
         match.quitPlayer(target);
         feedback(c, "§a已将 " + target.m_36316_().getName() + " 移出对局。");
         return 1;
      }
   }

   private static int force(CommandContext<CommandSourceStack> c, Faction faction) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.m_91474_(c, "target");
      ServerLevel level = ((CommandSourceStack)c.getSource()).m_81375_().m_284548_();
      ConquestMatch match = Act0Battlefield.manager().activeFor(level);
      if (match == null) {
         feedback(c, "§c当前世界没有进行中的对局。");
         return 0;
      }

      if (match.contains(target.m_20148_())) {
         match.quitPlayer(target);
      } else {
         Act0Battlefield.manager().leaveMatch(target);
      }

      if (!match.addLatecomer(target, faction)) {
         feedback(c, "§c无法将 " + target.m_36316_().getName() + " 分配到 " + namesOf(match.level()).colored(faction) + "。");
         return 0;
      } else {
         feedback(c, "§a已将 " + target.m_36316_().getName() + " 强制分配至 " + namesOf(match.level()).colored(faction) + "。");
         return 1;
      }
   }

   private static int pauseCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ConquestMatch match = Act0Battlefield.manager().activeFor(((CommandSourceStack)c.getSource()).m_81375_().m_284548_());
      if (match == null) {
         feedback(c, "§c当前世界没有进行中的对局。");
         return 0;
      } else if (match.isPaused()) {
         feedback(c, "§7对局已经处于暂停状态。");
         return 1;
      } else {
         match.pause();
         feedback(c, "§e大战场对局已暂停。");
         return 1;
      }
   }

   private static int resumeCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ConquestMatch match = Act0Battlefield.manager().activeFor(((CommandSourceStack)c.getSource()).m_81375_().m_284548_());
      if (match == null) {
         feedback(c, "§c当前世界没有进行中的对局。");
         return 0;
      } else if (!match.isPaused()) {
         feedback(c, "§7对局未处于暂停状态。");
         return 1;
      } else {
         match.resume();
         feedback(c, "§a大战场对局已恢复。");
         return 1;
      }
   }

   private static int ticketsOp(CommandContext<CommandSourceStack> c, String op, Faction faction) throws CommandSyntaxException {
      ConquestMatch match = Act0Battlefield.manager().activeFor(((CommandSourceStack)c.getSource()).m_81375_().m_284548_());
      if (match == null) {
         feedback(c, "§c当前世界没有进行中的对局。");
         return 0;
      }

      int amount = IntegerArgumentType.getInteger(c, "amount");
      switch (op) {
         case "set":
            match.setTickets(faction, amount);
            break;
         case "add":
            match.addTickets(faction, amount);
            break;
         case "sub":
            match.subTickets(faction, amount);
      }

      feedback(c, "§a已修改 " + namesOf(match.level()).colored(faction) + " §a票数（当前：" + match.displayTickets(faction) + "）。");
      return 1;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildBotBranch() {
      LiteralArgumentBuilder<CommandSourceStack> difficulty = Commands.m_82127_("difficulty");

      for (AimModel.Difficulty tier : AimModel.Difficulty.values()) {
         String key = tier.name().toLowerCase(Locale.ROOT);
         difficulty.then(
            ((LiteralArgumentBuilder)Commands.m_82127_(key).executes(c -> botDifficultyAll(c, tier)))
               .then(Commands.m_82129_("name", StringArgumentType.word()).executes(c -> botDifficultyOne(c, tier)))
         );
      }

      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_(
                              "bot"
                           )
                           .requires(s -> s.m_6761_(2)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.m_82127_("add").executes(c -> botAdd(c, 1, null)))
                              .then(
                                 ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.m_82129_("count", IntegerArgumentType.integer(1, 32))
                                          .executes(c -> botAdd(c, IntegerArgumentType.getInteger(c, "count"), null)))
                                       .then(Commands.m_82127_("alpha").executes(c -> botAdd(c, IntegerArgumentType.getInteger(c, "count"), Faction.ALPHA))))
                                    .then(Commands.m_82127_("bravo").executes(c -> botAdd(c, IntegerArgumentType.getInteger(c, "count"), Faction.BRAVO)))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.m_82127_("spawn").executes(c -> botSpawnBare(c, 1)))
                           .then(
                              Commands.m_82129_("count", IntegerArgumentType.integer(1, 32))
                                 .executes(c -> botSpawnBare(c, IntegerArgumentType.getInteger(c, "count")))
                           )
                     ))
                  .then(Commands.m_82127_("remove").then(Commands.m_82129_("name", StringArgumentType.word()).executes(BattlefieldCommand::botRemove))))
               .then(Commands.m_82127_("clear").executes(BattlefieldCommand::botClear)))
            .then(Commands.m_82127_("list").executes(BattlefieldCommand::botList)))
         .then(difficulty);
   }

   @Nullable
   private static ConquestMatch resolveMatch(CommandContext<CommandSourceStack> ctx) {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).m_230896_();
      if (player != null) {
         ConquestMatch mine = Act0Battlefield.manager().activeContaining(player.m_20148_());
         if (mine != null) {
            return mine;
         }
      }

      return Act0Battlefield.manager().active();
   }

   private static int botAdd(CommandContext<CommandSourceStack> ctx, int count, @Nullable Faction faction) {
      ConquestMatch match = resolveMatch(ctx);
      if (match == null) {
         ((CommandSourceStack)ctx.getSource()).m_81352_(Component.m_237113_("§c当前没有进行中的对局。"));
         return 0;
      } else {
         Faction target = faction != null ? faction : (match.memberCount(Faction.ALPHA) <= match.memberCount(Faction.BRAVO) ? Faction.ALPHA : Faction.BRAVO);
         List<String> added = BotManager.INSTANCE.addToMatch(((CommandSourceStack)ctx.getSource()).m_81377_(), match, target, count);
         if (added.isEmpty()) {
            ((CommandSourceStack)ctx.getSource()).m_81352_(Component.m_237113_("§c未能加入任何 AI 士兵（该方基地未设置、名字用尽或对局已满）。"));
            return 0;
         } else {
            ((CommandSourceStack)ctx.getSource())
               .m_288197_(
                  () -> Component.m_237113_(
                     "§a已向 " + namesOf(match.level()).colored(target) + " §a补入 §e" + added.size() + " §a名 AI 士兵：§7" + String.join(", ", added)
                  ),
                  true
               );
            return added.size();
         }
      }
   }

   private static int botSpawnBare(CommandContext<CommandSourceStack> ctx, int count) {
      CommandSourceStack src = (CommandSourceStack)ctx.getSource();
      Vec3 pos = src.m_81371_();
      List<String> added = BotManager.INSTANCE.spawnBare(src.m_81377_(), src.m_81372_(), pos.f_82479_, pos.f_82480_, pos.f_82481_, count);
      if (added.isEmpty()) {
         src.m_81352_(Component.m_237113_("§c未能生成任何 AI 士兵。"));
         return 0;
      } else {
         src.m_288197_(() -> Component.m_237113_("§a已生成 §e" + added.size() + " §a名 AI 士兵：§7" + String.join(", ", added)), true);
         return added.size();
      }
   }

   private static int botRemove(CommandContext<CommandSourceStack> ctx) {
      String name = StringArgumentType.getString(ctx, "name");
      if (!BotManager.INSTANCE.despawn(((CommandSourceStack)ctx.getSource()).m_81377_(), name)) {
         ((CommandSourceStack)ctx.getSource()).m_81352_(Component.m_237113_("§c没有名为 " + name + " 的 AI 士兵。"));
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).m_288197_(() -> Component.m_237113_("§a已撤走 AI 士兵 §e" + name), true);
         return 1;
      }
   }

   private static int botClear(CommandContext<CommandSourceStack> ctx) {
      int removed = BotManager.INSTANCE.despawnAll(((CommandSourceStack)ctx.getSource()).m_81377_());
      ((CommandSourceStack)ctx.getSource()).m_288197_(() -> Component.m_237113_("§a已撤走 §e" + removed + " §a名 AI 士兵。"), true);
      return removed;
   }

   private static int botList(CommandContext<CommandSourceStack> ctx) {
      List<String> names = BotManager.INSTANCE.activeNames();
      if (names.isEmpty()) {
         ((CommandSourceStack)ctx.getSource()).m_288197_(() -> Component.m_237113_("§7当前没有 AI 士兵。"), false);
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).m_288197_(() -> Component.m_237113_("§eAI 士兵（" + names.size() + "）：§f" + String.join(", ", names)), false);
         return names.size();
      }
   }

   private static int botDifficultyAll(CommandContext<CommandSourceStack> ctx, AimModel.Difficulty tier) {
      int n = BotManager.INSTANCE.setDifficultyForAll(tier);
      ((CommandSourceStack)ctx.getSource()).m_288197_(() -> Component.m_237113_("§a已将 §e" + n + " §a名 AI 士兵的难度设为 §e" + tier.displayName()), true);
      return n;
   }

   private static int botDifficultyOne(CommandContext<CommandSourceStack> ctx, AimModel.Difficulty tier) {
      String name = StringArgumentType.getString(ctx, "name");
      if (!BotManager.INSTANCE.setDifficulty(name, tier)) {
         ((CommandSourceStack)ctx.getSource()).m_81352_(Component.m_237113_("§c没有名为 " + name + " 的 AI 士兵。"));
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).m_288197_(() -> Component.m_237113_("§a" + name + " §a难度 → §e" + tier.displayName()), true);
         return 1;
      }
   }
}
