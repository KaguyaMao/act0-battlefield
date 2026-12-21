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
import java.util.Optional;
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
import org.shee33.act0.battlefield.dimension.MapEditManager;
import org.shee33.act0.battlefield.hologram.BattlefieldEntranceHolograms;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.shee33.act0.battlefield.match.ConquestManager;
import org.shee33.act0.battlefield.match.ConquestMatch;
import org.shee33.act0.battlefield.match.MapTemplateManager;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.reg.BattlefieldRegistry;

public final class BattlefieldCommand {
   static final SuggestionProvider<CommandSourceStack> FACTION_NAMES = (c, b) -> {
      FactionNames names = BattlefieldData.get(((CommandSourceStack)c.getSource()).getLevel()).factionNames();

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
                                                                                             .then(Commands.literal("ui").executes(BattlefieldCommand::openUi)))
                                                                                          .then(
                                                                                             Commands.literal("browse").executes(BattlefieldCommand::openUi)
                                                                                          ))
                                                                                       .then(Commands.literal("browser").executes(BattlefieldCommand::openUi)))
                                                                                     .then(
                                                                                       Commands.literal("join")
                                                                                          .executes(BattlefieldCommand::join)
                                                                                          .then(
                                                                                             Commands.argument("map", StringArgumentType.greedyString())
                                                                                                .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                                                                                                .executes(BattlefieldCommand::joinMap)
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    ((LiteralArgumentBuilder)Commands.literal("joinall")
                                                                                          .requires(s -> s.hasPermission(2)))
                                                                                       .executes(BattlefieldCommand::joinAll)
                                                                                       .then(
                                                                                          Commands.argument("map", StringArgumentType.greedyString())
                                                                                             .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                                                                                             .executes(BattlefieldCommand::joinAllMap)
                                                                                       )
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)Commands.literal("join_all")
                                                                                       .requires(s -> s.hasPermission(2)))
                                                                                    .executes(BattlefieldCommand::joinAll)
                                                                                    .then(
                                                                                       Commands.argument("map", StringArgumentType.greedyString())
                                                                                          .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                                                                                          .executes(BattlefieldCommand::joinAllMap)
                                                                                    )
                                                                              ))
                                                                           .then(
                                                                              Commands.literal("quickjoin")
                                                                                 .then(
                                                                                    Commands.argument("battle", StringArgumentType.greedyString())
                                                                                       .executes(BattlefieldCommand::quickJoin)
                                                                                 )
                                                                           ))
                                                                        .then(
                                                                           Commands.literal("quick_join")
                                                                              .then(
                                                                                 Commands.argument("battle", StringArgumentType.greedyString())
                                                                                    .executes(BattlefieldCommand::quickJoin)
                                                                              )
                                                                        ))
                                                                     .then(Commands.literal("leave").executes(BattlefieldCommand::leave)))
                                                                  .then(Commands.literal("squad").executes(BattlefieldCommand::squadInfo)))
                                                               .then(buildBotBranch()))
                                                            .then(buildOrderBranch()))
                                                         .then(Commands.literal("status").executes(BattlefieldCommand::status)))
                                                      .then(buildHologramBranch()))
                                                   .then(
                                                      ((LiteralArgumentBuilder)Commands.literal("base").requires(s -> s.hasPermission(2)))
                                                         .then(
                                                            ((LiteralArgumentBuilder)Commands.literal("set")
                                                                  .then(Commands.literal("alpha").executes(c -> setBase(c, Faction.ALPHA))))
                                                               .then(Commands.literal("bravo").executes(c -> setBase(c, Faction.BRAVO)))
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                              "map"
                                                                           )
                                                                           .requires(s -> s.hasPermission(2)))
                                                                        .then(
                                                                           Commands.literal("name")
                                                                              .then(
                                                                                 Commands.argument("name", StringArgumentType.string())
                                                                                    .then(
                                                                                       Commands.argument("faction1", StringArgumentType.string())
                                                                                          .suggests(FACTION_NAMES)
                                                                                          .then(
                                                                                             Commands.argument("faction2", StringArgumentType.string())
                                                                                                .suggests(FACTION_NAMES)
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "tickets", IntegerArgumentType.integer(1, 100000)
                                                                                                      )
                                                                                                      .executes(BattlefieldCommand::setMapName)
                                                                                                )
                                                                                          )
                                                                                    )
                                                                              )
                                                                        ))
                                                                     .then(
                                                                        Commands.literal("tickets")
                                                                           .then(
                                                                              Commands.argument("value", IntegerArgumentType.integer(1, 100000))
                                                                                 .executes(BattlefieldCommand::setTicketsCmd)
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     ((LiteralArgumentBuilder)Commands.literal("returnpoint")
                                                                           .executes(BattlefieldCommand::setReturnPoint))
                                                                        .then(Commands.literal("clear").executes(BattlefieldCommand::clearReturnPoint))
                                                                  ))
                                                               .then(
                                                                  Commands.literal("factions")
                                                                     .then(
                                                                        Commands.argument("faction1", StringArgumentType.string())
                                                                           .suggests(FACTION_NAMES)
                                                                           .then(
                                                                              Commands.argument("faction2", StringArgumentType.string())
                                                                                 .suggests(FACTION_NAMES)
                                                                                 .executes(BattlefieldCommand::setFactions)
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("minplayers")
                                                                  .then(
                                                                     Commands.argument("value", IntegerArgumentType.integer(0, 128))
                                                                        .executes(BattlefieldCommand::setMinPlayers)
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("maxplayers")
                                                               .then(
                                                                  Commands.argument("value", IntegerArgumentType.integer(0, 128))
                                                                     .executes(BattlefieldCommand::setMaxPlayers)
                                                               )
                                                         ))
                                                      .then(Commands.literal("info").executes(BattlefieldCommand::mapInfo))
                                                      .then(
                                                         Commands.literal("switch")
                                                            .then(
                                                               Commands.argument("map", StringArgumentType.word())
                                                                  .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                                                                  .executes(c -> switchMap(c, StringArgumentType.getString(c, "map"), null, null))
                                                                  .then(
                                                                     Commands.literal("conquest")
                                                                        .executes(c -> switchMap(c, StringArgumentType.getString(c, "map"), "conquest", null))
                                                                        .then(
                                                                           Commands.argument("tickets", IntegerArgumentType.integer(1, 100000))
                                                                              .executes(
                                                                                 c -> switchMap(
                                                                                    c,
                                                                                    StringArgumentType.getString(c, "map"),
                                                                                    "conquest",
                                                                                    IntegerArgumentType.getInteger(c, "tickets")
                                                                                 )
                                                                              )
                                                                        )
                                                                  )
                                                                  .then(
                                                                     Commands.literal("breakthrough")
                                                                        .executes(c -> switchMap(c, StringArgumentType.getString(c, "map"), "breakthrough", null))
                                                                        .then(
                                                                           Commands.argument("tickets", IntegerArgumentType.integer(1, 100000))
                                                                              .executes(
                                                                                 c -> switchMap(
                                                                                    c,
                                                                                    StringArgumentType.getString(c, "map"),
                                                                                    "breakthrough",
                                                                                    IntegerArgumentType.getInteger(c, "tickets")
                                                                                 )
                                                                              )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("hud").requires(s -> s.hasPermission(2)))
                                                      .then(
                                                         Commands.literal("vanilla")
                                                            .then(
                                                               Commands.argument("enabled", BoolArgumentType.bool())
                                                                  .executes(BattlefieldCommand::setHudVanilla)
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("pointzone")
                                                         .then(
                                                            Commands.argument("enabled", BoolArgumentType.bool()).executes(BattlefieldCommand::setHudPointZone)
                                                         )
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                        "point"
                                                                     )
                                                                     .requires(s -> s.hasPermission(2)))
                                                                  .then(
                                                                     Commands.literal("add")
                                                                        .then(
                                                                           Commands.argument("pos", BlockPosArgument.blockPos())
                                                                              .executes(BattlefieldCommand::addPointAt)
                                                                        )
                                                                  ))
                                                               .then(Commands.literal("list").executes(BattlefieldCommand::listPoints)))
                                                            .then(
                                                               ((LiteralArgumentBuilder)Commands.literal("boundary")
                                                                     .then(
                                                                        Commands.literal("edit")
                                                                           .then(
                                                                              Commands.argument("id", IntegerArgumentType.integer(0))
                                                                                 .executes(BattlefieldCommand::editBoundary)
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("clear")
                                                                        .then(
                                                                           Commands.argument("id", IntegerArgumentType.integer(0))
                                                                              .executes(BattlefieldCommand::clearBoundary)
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("radius")
                                                               .then(
                                                                  Commands.argument("id", IntegerArgumentType.integer(0))
                                                                     .then(
                                                                        Commands.argument("value", IntegerArgumentType.integer(1, 64))
                                                                           .executes(BattlefieldCommand::setRadius)
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("height")
                                                            .then(
                                                               Commands.argument("id", IntegerArgumentType.integer(0))
                                                                  .then(
                                                                     Commands.argument("value", IntegerArgumentType.integer(1, 64))
                                                                        .executes(BattlefieldCommand::setHeight)
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("name")
                                                         .then(
                                                            Commands.argument("id", IntegerArgumentType.integer(0))
                                                               .then(
                                                                  Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::setName)
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("marker")
                                                            .then(
                                                               Commands.literal("size")
                                                                  .then(
                                                                     Commands.argument("id", IntegerArgumentType.integer(0))
                                                                        .then(
                                                                           Commands.argument("value", DoubleArgumentType.doubleArg(0.4, 5.0))
                                                                              .executes(BattlefieldCommand::setMarkerSize)
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("distance")
                                                               .then(
                                                                  Commands.argument("id", IntegerArgumentType.integer(0))
                                                                     .then(
                                                                        Commands.argument("blocks", IntegerArgumentType.integer(32, 1000))
                                                                           .executes(BattlefieldCommand::setMarkerDistance)
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("offset")
                                                            .then(
                                                               Commands.argument("id", IntegerArgumentType.integer(0))
                                                                  .then(
                                                                     Commands.argument("x", DoubleArgumentType.doubleArg(-64.0, 64.0))
                                                                        .then(
                                                                           Commands.argument("y", DoubleArgumentType.doubleArg(-64.0, 64.0))
                                                                              .then(
                                                                                 Commands.argument("z", DoubleArgumentType.doubleArg(-64.0, 64.0))
                                                                                    .executes(BattlefieldCommand::setMarkerOffset)
                                                                              )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("start").requires(s -> s.hasPermission(2)))
                                             .then(
                                                ((RequiredArgumentBuilder)Commands.argument("tickets", IntegerArgumentType.integer(1, 100000))
                                                      .executes(c -> start(c, IntegerArgumentType.getInteger(c, "tickets"))))
                                                   .then(
                                                      Commands.argument("name", StringArgumentType.greedyString())
                                                         .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                                                         .executes(
                                                            c -> start(c, IntegerArgumentType.getInteger(c, "tickets"), StringArgumentType.getString(c, "name"))
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(buildAreaBranch()))
                                 .then(buildTemplateBranch()))
                              .then(buildPresetBranch()))
                           .then(((LiteralArgumentBuilder)Commands.literal("stop").requires(s -> s.hasPermission(2))).executes(BattlefieldCommand::stop)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("kick").requires(s -> s.hasPermission(2)))
                              .then(Commands.argument("target", EntityArgument.player()).executes(BattlefieldCommand::kick))
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("force").requires(s -> s.hasPermission(2)))
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("target", EntityArgument.player())
                                    .then(Commands.literal("alpha").executes(c -> force(c, Faction.ALPHA))))
                                 .then(Commands.literal("bravo").executes(c -> force(c, Faction.BRAVO)))
                           )
                     ))
                  .then(((LiteralArgumentBuilder)Commands.literal("pause").requires(s -> s.hasPermission(2))).executes(BattlefieldCommand::pauseCmd)))
               .then(((LiteralArgumentBuilder)Commands.literal("resume").requires(s -> s.hasPermission(2))).executes(BattlefieldCommand::resumeCmd)))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("tickets").requires(s -> s.hasPermission(2)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("set")
                                 .then(
                                    Commands.literal("alpha")
                                       .then(
                                          Commands.argument("amount", IntegerArgumentType.integer(0, 100000)).executes(c -> ticketsOp(c, "set", Faction.ALPHA))
                                       )
                                 ))
                              .then(
                                 Commands.literal("bravo")
                                    .then(Commands.argument("amount", IntegerArgumentType.integer(0, 100000)).executes(c -> ticketsOp(c, "set", Faction.BRAVO)))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("add")
                              .then(
                                 Commands.literal("alpha")
                                    .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "add", Faction.ALPHA)))
                              ))
                           .then(
                              Commands.literal("bravo")
                                 .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "add", Faction.BRAVO)))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("sub")
                           .then(
                              Commands.literal("alpha")
                                 .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "sub", Faction.ALPHA)))
                           ))
                        .then(
                           Commands.literal("bravo")
                              .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000)).executes(c -> ticketsOp(c, "sub", Faction.BRAVO)))
                        )
                  )
            ))
         .then(Commands.literal("suicide").executes(BattlefieldCommand::suicide));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildHologramBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                     "hologram"
                  )
                  .requires(src -> src.hasPermission(2)))
               .then(Commands.literal("battlefield").executes(ctx -> createHologram(ctx, BattlefieldEntranceHolograms.EntryType.BATTLEFIELD))))
            .then(Commands.literal("all").executes(BattlefieldCommand::createAllHolograms)))
         .then(
            ((LiteralArgumentBuilder)Commands.literal("clear").executes(ctx -> clearHolograms(ctx, 6.0)))
               .then(
                  Commands.argument("radius", DoubleArgumentType.doubleArg(1.0, 64.0))
                     .executes(ctx -> clearHolograms(ctx, DoubleArgumentType.getDouble(ctx, "radius")))
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildOrderBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("order")
            .then(Commands.literal("attack").then(Commands.argument("pointId", IntegerArgumentType.integer(0)).executes(c -> setOrder(c, true)))))
         .then(Commands.literal("defend").then(Commands.argument("pointId", IntegerArgumentType.integer(0)).executes(c -> setOrder(c, false))));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildAreaBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        "area"
                     )
                     .then(Commands.literal("info").executes(BattlefieldCommand::areaInfo)))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("set").requires(s -> s.hasPermission(2)))
                        .then(
                           Commands.argument("minX", IntegerArgumentType.integer())
                              .then(
                                 Commands.argument("minY", IntegerArgumentType.integer())
                                    .then(
                                       Commands.argument("minZ", IntegerArgumentType.integer())
                                          .then(
                                             Commands.argument("maxX", IntegerArgumentType.integer())
                                                .then(
                                                   Commands.argument("maxY", IntegerArgumentType.integer())
                                                      .then(Commands.argument("maxZ", IntegerArgumentType.integer()).executes(BattlefieldCommand::areaSet))
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(((LiteralArgumentBuilder)Commands.literal("clear").requires(s -> s.hasPermission(2))).executes(BattlefieldCommand::areaClear)))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("here").requires(s -> s.hasPermission(2)))
                  .then(Commands.argument("radius", IntegerArgumentType.integer(8, 4096)).executes(BattlefieldCommand::areaHere))
            ))
         .then(
            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("polygon").requires(s -> s.hasPermission(2)))
                  .then(Commands.literal("edit").executes(BattlefieldCommand::areaPolygonEdit)))
               .then(Commands.literal("clear").executes(BattlefieldCommand::areaPolygonClear))
         );
   }

   private static int createHologram(CommandContext<CommandSourceStack> ctx, BattlefieldEntranceHolograms.EntryType type) throws CommandSyntaxException {
      return BattlefieldEntranceHolograms.create(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), type);
   }

   private static int createAllHolograms(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      return BattlefieldEntranceHolograms.createAll(((CommandSourceStack)ctx.getSource()).getPlayerOrException());
   }

   private static int clearHolograms(CommandContext<CommandSourceStack> ctx, double radius) throws CommandSyntaxException {
      return BattlefieldEntranceHolograms.clear(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), radius);
   }

   private static int suicide(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ((CommandSourceStack)c.getSource()).getPlayerOrException().kill();
      return 1;
   }

   private static int joinAll(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      return Act0Battlefield.manager().joinAllInWorld(((CommandSourceStack)c.getSource()).getPlayerOrException());
   }

   private static int joinAllMap(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer operator = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String raw = StringArgumentType.getString(c, "map");
      Optional<ActiveMapConfig> map = ExternalMapBootstrap.resolveUsable(raw);
      if (map.isEmpty()) {
         feedback(c, "§c未找到可用外部地图：§f" + raw + "§c（可用 /aew1 maps 查看）");
         return 0;
      }
      return Act0Battlefield.manager().joinAllExternal(operator, map.get());
   }

   private static int openUi(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      Act0Battlefield.manager().openFor(player);
      return 1;
   }

   private static int join(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      Faction faction = Act0Battlefield.manager().join(player);
      if (faction == null) {
         return 0;
      } else {
         feedback(c, "§a已加入 " + namesOf(player.serverLevel()).colored(faction) + "§a，等待开局。");
         return 1;
      }
   }

   private static int joinMap(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String raw = StringArgumentType.getString(c, "map");
      Optional<ActiveMapConfig> map = ExternalMapBootstrap.resolveUsable(raw);
      if (map.isEmpty()) {
         feedback(c, "§c未找到可用外部地图：§f" + raw + "§c（可用 /aew1 maps 查看）");
         return 0;
      }
      Faction faction = Act0Battlefield.manager().joinExternal(player, map.get());
      if (faction == null) {
         return 0;
      }
      feedback(c, "§a已加入外部地图 §f" + map.get().displayName + " §a征服阵营 " + map.get().copyData().factionNames().colored(faction) + "§a。");
      return 1;
   }

   private static int switchMap(CommandContext<CommandSourceStack> c, String rawMap, @Nullable String mode, @Nullable Integer tickets) throws CommandSyntaxException {
      ServerPlayer operator = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      Optional<ActiveMapConfig> found = ExternalMapBootstrap.resolveUsable(rawMap);
      if (found.isEmpty()) {
         feedback(c, "§c未找到可用外部地图：§f" + rawMap + "§c（可用 /aew1 maps 查看）");
         return 0;
      }
      ActiveMapConfig map = found.get();
      String resolvedMode = mode;
      if (resolvedMode == null) {
         resolvedMode = map.isConquestReady() ? "conquest" : (map.isBreakthroughReady() ? "breakthrough" : "conquest");
      }

      String err;
      if ("breakthrough".equalsIgnoreCase(resolvedMode)) {
         err = Act0Battlefield.BREAKTHROUGH_MANAGER.switchAndStartExternal(operator, map, tickets);
      } else {
         err = Act0Battlefield.manager().switchAndStartExternal(operator, map, tickets);
      }

      if (err != null) {
         feedback(c, err);
         return 0;
      }
      feedback(c, "§a已发起切图开局：§f" + map.displayName + " §7(" + ("breakthrough".equalsIgnoreCase(resolvedMode) ? "突破模式" : "征服模式") + ")§a，维度就绪后自动拉入玩家。");
      return 1;
   }

   private static int leave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      if (Act0Battlefield.manager().leaveMatch(player)) {
         return 1;
      }

      Act0Battlefield.manager().leaveLobby(player.getUUID());
      Act0Battlefield.broadcastRoomList(player.getServer());
      feedback(c, "§7已退出候选名单。");
      return 1;
   }

   private static int quickJoin(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      Act0Battlefield.manager().quickJoin(player, StringArgumentType.getString(c, "battle"));
      return 1;
   }

   private static int squadInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ConquestMatch match = Act0Battlefield.manager().activeContaining(player.getUUID());
      if (match != null && match.contains(player.getUUID())) {
         int squadId = match.squadIdOf(player.getUUID());
         int size = match.squadSizeOf(player.getUUID());
         Faction faction = match.factionOf(player.getUUID());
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
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ConquestMatch match = Act0Battlefield.manager().activeContaining(player.getUUID());
      if (match == null || !match.contains(player.getUUID())) {
         feedback(c, "§7当前未加入任何对局。");
         return 0;
      } else if (!match.isSquadLeader(player.getUUID())) {
         feedback(c, "§c只有小队长可以下达命令。");
         return 0;
      } else {
         int pointId = IntegerArgumentType.getInteger(c, "pointId");
         ConquestMatch mgr = match;
         String result = mgr.setSquadOrder(player.getUUID(), pointId, attack);
         feedback(c, result != null ? result : "§a命令已下达。");
         return result != null ? 0 : 1;
      }
   }

   private static int displaySquadNumber(int squadId) {
      return squadId >= 101 ? squadId - 100 : Math.max(0, squadId);
   }

   static void warnIfEphemeralBattlefield(CommandContext<CommandSourceStack> c, ServerLevel level) {
      if (!MapEditManager.isEditDimension(level.dimension()) && ExternalMapBootstrap.isManagedDimension(level.dimension())) {
         feedback(c, "§e[提示] 当前位于一次性战场副本，对局结束后将销毁；若需永久修改地图请使用 §f/aew1 edit <地图>§e 并 §f/aew1 editsave§e。");
      }
   }

   private static int setBase(CommandContext<CommandSourceStack> c, Faction faction) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ServerLevel level = player.serverLevel();
      BattlefieldData.get(level)
         .setBase(faction, new BattlefieldData.BaseSpawn(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
      feedback(c, "§a已把 " + namesOf(level).colored(faction) + " §a的基地设在你当前位置。");
      warnIfEphemeralBattlefield(c, level);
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

      ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(switch (problem) {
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
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setFactions(CommandContext<CommandSourceStack> c) {
      return setFactions(c, ((CommandSourceStack)c.getSource()).getLevel());
   }

   private static int setMapName(CommandContext<CommandSourceStack> c) {
      return setMapName(c, ((CommandSourceStack)c.getSource()).getLevel(), IntegerArgumentType.getInteger(c, "tickets"));
   }

   static int setMapName(CommandContext<CommandSourceStack> c, ServerLevel level) {
      return setMapName(c, level, null);
   }

   static int setMapName(CommandContext<CommandSourceStack> c, ServerLevel level, @Nullable Integer ticketsArg) {
      String name = StringArgumentType.getString(c, "name");
      FactionNames names = parseFactions(c);
      if (names == null) {
         return 0;
      }

      BattlefieldData data = BattlefieldData.get(level);
      int tickets = ticketsArg != null ? ticketsArg : (data.ticketsRaw() > 0 ? data.ticketsRaw() : 300);
      data.setMapName(name);
      data.setFactionNames(names);
      data.setTickets(tickets);
      feedback(c, "§a已将当前世界地图命名为 §e" + name + "§a，每方 §f" + tickets + "§a 票");
      reportFactions(c, names);
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setTicketsCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      int tickets = IntegerArgumentType.getInteger(c, "value");
      BattlefieldData.get(level).setTickets(tickets);
      feedback(c, "§a已设置本地图每方起始票数为 §f" + tickets);
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setReturnPoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ServerLevel level = player.serverLevel();
      BattlefieldData.get(level)
         .setReturnPoint(
            new BattlefieldData.ReturnPoint(
               level.dimension().location().toString(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()
            )
         );
      feedback(
         c,
         "§a已将当前位置设为对局结束返回点（"
            + level.dimension().location()
            + " "
            + Math.round(player.getX())
            + "/"
            + Math.round(player.getY())
            + "/"
            + Math.round(player.getZ())
            + "）。"
      );
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int clearReturnPoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      BattlefieldData.get(level).setReturnPoint(null);
      feedback(c, "§a已清除返回点，对局结束回主世界出生点。");
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setMinPlayers(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
      warnIfEphemeralBattlefield(c, level);
      Act0Battlefield.broadcastRoomList(((CommandSourceStack)c.getSource()).getServer());
      return 1;
   }

   private static int setHudVanilla(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      boolean vanilla = BoolArgumentType.getBool(c, "enabled");
      BattlefieldData data = BattlefieldData.get(level);
      data.setVanillaHudMode(vanilla);

      for (ServerPlayer p : level.players()) {
         BattlefieldNetwork.sendVanillaHudMode(p, vanilla, data.pointZoneHud());
      }

      feedback(c, vanilla ? "§a本图对局 HUD 已切换为原版快捷栏（右下角）模式。" : "§a本图对局 HUD 已恢复自绘武器栏。");
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setHudPointZone(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      boolean enabled = BoolArgumentType.getBool(c, "enabled");
      BattlefieldData data = BattlefieldData.get(level);
      data.setPointZoneHud(enabled);

      for (ServerPlayer p : level.players()) {
         BattlefieldNetwork.sendVanillaHudMode(p, data.vanillaHudMode(), enabled);
      }

      feedback(c, enabled ? "§a据点地面边界高亮已开启。" : "§7据点地面边界高亮已关闭。");
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setMaxPlayers(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
      warnIfEphemeralBattlefield(c, level);
      Act0Battlefield.broadcastRoomList(((CommandSourceStack)c.getSource()).getServer());
      return 1;
   }

   private static int mapInfo(CommandContext<CommandSourceStack> c) {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getLevel();
      BattlefieldData data = BattlefieldData.get(level);
      int min = data.effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get());
      int max = data.effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get());
      feedback(c, "§7地图 §e" + (data.mapName().isBlank() ? level.dimension().location() : data.mapName()));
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
      ServerLevel level = ((CommandSourceStack)c.getSource()).getLevel();
      BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
      level.setBlockAndUpdate(pos, ((Block)BattlefieldRegistry.CONTROL_POINT.get()).defaultBlockState());
      ControlPointDef def = BattlefieldData.get(level).addPoint(pos);
      ((CommandSourceStack)c.getSource())
         .sendSuccess(
            () -> Component.literal(
               "§a已登记据点 §e"
                  + def.name()
                  + " §7("
                  + pos.getX()
                  + ", "
                  + pos.getY()
                  + ", "
                  + pos.getZ()
                  + " · 半径 "
                  + def.radius()
                  + " · 高度 "
                  + def.height()
                  + ")"
            ),
            true
         );
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int listPoints(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
               + def.pos().getX()
               + ","
               + def.pos().getY()
               + ","
               + def.pos().getZ()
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
      BattlefieldData.get(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel()).setDirty();
      feedback(c, "§a据点 §e" + def.name() + " §a半径已设为 " + def.radius() + "。");
      return 1;
   }

   private static int setHeight(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setHeight(IntegerArgumentType.getInteger(c, "value"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel()).setDirty();
      feedback(c, "§a据点 §e" + def.name() + " §a高度已设为 " + def.height() + "。");
      return 1;
   }

   private static int setName(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setName(StringArgumentType.getString(c, "name"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel()).setDirty();
      feedback(c, "§a据点已重命名为 §e" + def.name() + "§a。");
      return 1;
   }

   private static int setMarkerSize(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setMarkerScale(DoubleArgumentType.getDouble(c, "value"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel()).setDirty();
      feedback(c, "§a据点 §e" + def.name() + " §a浮标大小已设为 §e" + def.markerScale() + "§a。");
      return 1;
   }

   private static int setMarkerDistance(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      def.setMarkerDistance(IntegerArgumentType.getInteger(c, "blocks"));
      BattlefieldData.get(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel()).setDirty();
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
      BattlefieldData.get(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel()).setDirty();
      feedback(c, "§a据点 §e" + def.name() + " §a浮标偏移已设为 §e" + def.markerOffsetX() + ", " + def.markerOffsetY() + ", " + def.markerOffsetZ() + "§a。");
      return 1;
   }

   private static ControlPointDef requirePoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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

      PointBoundaryWandHandler.beginEditing(((CommandSourceStack)c.getSource()).getPlayerOrException(), def);
      return 1;
   }

   private static int clearBoundary(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ControlPointDef def = requirePoint(c);
      if (def == null) {
         return 0;
      }

      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      def.clearBoundary();
      BattlefieldData.get(level).setDirty();
      feedback(c, "§a据点 §e" + def.name() + "§a 的多边形边界已清除，恢复方形半径判定。");
      return 1;
   }

   private static int start(CommandContext<CommandSourceStack> c, int tickets) throws CommandSyntaxException {
      return start(c, tickets, null);
   }

   private static int start(CommandContext<CommandSourceStack> c, int tickets, @Nullable String name) throws CommandSyntaxException {
      CommandSourceStack src = (CommandSourceStack)c.getSource();
      ConquestRules rules = ConquestRules.builder().startingTickets(tickets).build();

      if (name != null && !name.isBlank()) {
         Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(name.trim());
         if (managed.isPresent()) {
            String err = Act0Battlefield.manager().startExternal(src.getServer(), managed.get(), rules, managed.get().displayName);
            if (err != null) {
               feedback(c, err);
               return 0;
            }
            feedback(c, "§6正在切图并开启外部地图 §f" + managed.get().displayName + " §6大战场（每方 " + tickets + " 票）...");
            return 1;
         }
      }

      ServerLevel level = src.getLevel();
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
      CommandSourceStack src = (CommandSourceStack)c.getSource();
      boolean stopped = Act0Battlefield.manager().stop(src.getLevel());
      if (!stopped) {
         stopped = Act0Battlefield.manager().stopAny(src.getServer());
      }

      if (stopped) {
         Act0Battlefield.broadcastRoomList(src.getServer());
      }
      feedback(c, stopped ? "§7已停止当前大战场对局并触发战场维度清理。" : "§7当前没有进行中的对局。");
      return stopped ? 1 : 0;
   }

   private static int areaInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
            warnIfEphemeralBattlefield(c, level);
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
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      BattlefieldData data = BattlefieldData.get(level);
      data.setArea(BattleArea.EMPTY);
      data.clearAreaBoundary();
      feedback(c, "§7已清除显式战斗区域，恢复为据点/基地推导。");
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int areaHere(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      int r = IntegerArgumentType.getInteger(c, "radius");
      BattleArea area = new BattleArea(p.getX() - r, p.getY() - 32.0, p.getZ() - r, p.getX() + r, p.getY() + 96.0, p.getZ() + r);
      BattlefieldData.get(p.serverLevel()).setArea(area);
      feedback(c, "§a战斗区域已设为以你为中心、半径 §e" + r + " §a格（高度自动 32~96）。");
      warnIfEphemeralBattlefield(c, p.serverLevel());
      return 1;
   }

   private static int areaPolygonEdit(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      AreaBoundaryWandHandler.beginEditing(((CommandSourceStack)c.getSource()).getPlayerOrException());
      return 1;
   }

   private static int areaPolygonClear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      BattlefieldData.get(level).clearAreaBoundary();
      feedback(c, "§7已清除战斗区域的不规则多边形边界，恢复为矩形判定。");
      warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildTemplateBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        "template"
                     )
                     .requires(s -> s.hasPermission(2)))
                  .then(Commands.literal("save").then(Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::templateSave))))
               .then(Commands.literal("list").executes(BattlefieldCommand::templateList)))
            .then(Commands.literal("delete").then(Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::templateDelete))))
         .then(Commands.literal("info").then(Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::templateInfo)));
   }

   private static int templateSave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        "preset"
                     )
                     .requires(s -> s.hasPermission(2)))
                  .then(Commands.literal("save").then(Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::presetSave))))
               .then(Commands.literal("load").then(Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::presetLoad))))
            .then(Commands.literal("list").executes(BattlefieldCommand::presetList)))
         .then(Commands.literal("delete").then(Commands.argument("name", StringArgumentType.string()).executes(BattlefieldCommand::presetDelete)));
   }

   private static int presetSave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      BattlefieldData data = BattlefieldData.get(level);
      String name = StringArgumentType.getString(c, "name");
      CompoundTag tag = data.loadPreset(name);
      if (tag == null) {
         feedback(c, "§c未找到预设 §e" + name + "§c。");
         return 0;
      }

      data.clearAll();
      ListTag pointsList = tag.getList("points", 10);

      for (int i = 0; i < pointsList.size(); i++) {
         data.importPoint(ControlPointDef.load(pointsList.getCompound(i)));
      }

      if (tag.contains("alphaBase")) {
         data.setBase(Faction.ALPHA, BattlefieldData.BaseSpawn.load(tag.getCompound("alphaBase")));
      }

      if (tag.contains("bravoBase")) {
         data.setBase(Faction.BRAVO, BattlefieldData.BaseSpawn.load(tag.getCompound("bravoBase")));
      }

      if (tag.contains("area")) {
         CompoundTag a = tag.getCompound("area");
         data.setArea(
            new BattleArea(a.getDouble("minX"), a.getDouble("minY"), a.getDouble("minZ"), a.getDouble("maxX"), a.getDouble("maxY"), a.getDouble("maxZ"))
         );
      }

      feedback(c, "§a预设 §e" + name + " §a已加载（" + pointsList.size() + " 个据点）。");
      return 1;
   }

   private static int presetList(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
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

      tag.put("points", pointsList);
      BattlefieldData.BaseSpawn alpha = data.base(Faction.ALPHA);
      if (alpha != null) {
         tag.put("alphaBase", alpha.save());
      }

      BattlefieldData.BaseSpawn bravo = data.base(Faction.BRAVO);
      if (bravo != null) {
         tag.put("bravoBase", bravo.save());
      }

      BattleArea area = data.areaOverride();
      if (area.isSet()) {
         CompoundTag a = new CompoundTag();
         a.putDouble("minX", area.minX());
         a.putDouble("minY", area.minY());
         a.putDouble("minZ", area.minZ());
         a.putDouble("maxX", area.maxX());
         a.putDouble("maxY", area.maxY());
         a.putDouble("maxZ", area.maxZ());
         tag.put("area", a);
      }

      return tag;
   }

   private static String fmt(double v) {
      return v == Math.floor(v) ? Integer.toString((int)v) : String.format("%.2f", v);
   }

   private static int status(CommandContext<CommandSourceStack> c) {
      ConquestManager mgr = Act0Battlefield.manager();
      MapEditManager editMgr = MapEditManager.getInstance();
      if (editMgr.isBusyOrActive() && editMgr.currentMap() != null) {
         feedback(c, "§e[编辑模式进行中] §f" + editMgr.currentMap().displayName + " §7(使用 /aew1 edit in 进入，/aew1 editsave 保存)");
      }

      ConquestMatch active = mgr.active();
      if (active != null) {
         feedback(c, "§a大战场进行中：§f" + active.arenaKey() + " §7(" + active.level().dimension().location() + " · " + active.totalMembers() + " 人)");
      } else if (mgr.hasActive()) {
         feedback(c, "§e大战场维度正在切换加载中...");
      } else {
         feedback(c, "§7当前空闲中。总候选名单：" + mgr.lobby().size() + " 人，可用外部地图：" + ExternalMapBootstrap.getUsableMaps().size() + " 张。");
      }

      return 1;
   }

   static void feedback(CommandContext<CommandSourceStack> c, String msg) {
      CommandSourceStack source = (CommandSourceStack)c.getSource();
      source.sendSuccess(() -> Component.literal(msg), false);
      if (!source.getServer().getGameRules().getBoolean(GameRules.RULE_SENDCOMMANDFEEDBACK) && source.getEntity() instanceof ServerPlayer player) {
         player.sendSystemMessage(Component.literal(msg));
      }
   }

   private static int kick(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.getPlayer(c, "target");
      ConquestMatch match = Act0Battlefield.manager().activeContaining(target.getUUID());
      if (match == null) {
         feedback(c, "§c该玩家不在任何进行中的对局中。");
         return 0;
      } else {
         match.quitPlayer(target);
         feedback(c, "§a已将 " + target.getGameProfile().getName() + " 移出对局。");
         return 1;
      }
   }

   private static int force(CommandContext<CommandSourceStack> c, Faction faction) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.getPlayer(c, "target");
      ServerLevel level = ((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel();
      ConquestMatch match = Act0Battlefield.manager().activeFor(level);
      if (match == null) {
         feedback(c, "§c当前世界没有进行中的对局。");
         return 0;
      }

      if (match.contains(target.getUUID())) {
         match.quitPlayer(target);
      } else {
         Act0Battlefield.manager().leaveMatch(target);
      }

      if (!match.addLatecomer(target, faction)) {
         feedback(c, "§c无法将 " + target.getGameProfile().getName() + " 分配到 " + namesOf(match.level()).colored(faction) + "。");
         return 0;
      } else {
         feedback(c, "§a已将 " + target.getGameProfile().getName() + " 强制分配至 " + namesOf(match.level()).colored(faction) + "。");
         return 1;
      }
   }

   private static int pauseCmd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ConquestMatch match = Act0Battlefield.manager().activeFor(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel());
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
      ConquestMatch match = Act0Battlefield.manager().activeFor(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel());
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
      ConquestMatch match = Act0Battlefield.manager().activeFor(((CommandSourceStack)c.getSource()).getPlayerOrException().serverLevel());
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
      LiteralArgumentBuilder<CommandSourceStack> difficulty = Commands.literal("difficulty");

      for (AimModel.Difficulty tier : AimModel.Difficulty.values()) {
         String key = tier.name().toLowerCase(Locale.ROOT);
         difficulty.then(
            ((LiteralArgumentBuilder)Commands.literal(key).executes(c -> botDifficultyAll(c, tier)))
               .then(Commands.argument("name", StringArgumentType.word()).executes(c -> botDifficultyOne(c, tier)))
         );
      }

      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "bot"
                           )
                           .requires(s -> s.hasPermission(2)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("add").executes(c -> botAdd(c, 1, null)))
                              .then(
                                 ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("count", IntegerArgumentType.integer(1, 32))
                                          .executes(c -> botAdd(c, IntegerArgumentType.getInteger(c, "count"), null)))
                                       .then(Commands.literal("alpha").executes(c -> botAdd(c, IntegerArgumentType.getInteger(c, "count"), Faction.ALPHA))))
                                    .then(Commands.literal("bravo").executes(c -> botAdd(c, IntegerArgumentType.getInteger(c, "count"), Faction.BRAVO)))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("spawn").executes(c -> botSpawnBare(c, 1)))
                           .then(
                              Commands.argument("count", IntegerArgumentType.integer(1, 32))
                                 .executes(c -> botSpawnBare(c, IntegerArgumentType.getInteger(c, "count")))
                           )
                     ))
                  .then(Commands.literal("remove").then(Commands.argument("name", StringArgumentType.word()).executes(BattlefieldCommand::botRemove))))
               .then(Commands.literal("clear").executes(BattlefieldCommand::botClear)))
            .then(Commands.literal("list").executes(BattlefieldCommand::botList)))
         .then(difficulty);
   }

   @Nullable
   private static ConquestMatch resolveMatch(CommandContext<CommandSourceStack> ctx) {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayer();
      if (player != null) {
         ConquestMatch mine = Act0Battlefield.manager().activeContaining(player.getUUID());
         if (mine != null) {
            return mine;
         }
      }

      return Act0Battlefield.manager().active();
   }

   private static int botAdd(CommandContext<CommandSourceStack> ctx, int count, @Nullable Faction faction) {
      ConquestMatch match = resolveMatch(ctx);
      if (match == null) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("§c当前没有进行中的对局。"));
         return 0;
      } else {
         Faction target = faction != null ? faction : (match.memberCount(Faction.ALPHA) <= match.memberCount(Faction.BRAVO) ? Faction.ALPHA : Faction.BRAVO);
         List<String> added = BotManager.INSTANCE.addToMatch(((CommandSourceStack)ctx.getSource()).getServer(), match, target, count);
         if (added.isEmpty()) {
            ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("§c未能加入任何 AI 士兵（该方基地未设置、名字用尽或对局已满）。"));
            return 0;
         } else {
            ((CommandSourceStack)ctx.getSource())
               .sendSuccess(
                  () -> Component.literal(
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
      Vec3 pos = src.getPosition();
      List<String> added = BotManager.INSTANCE.spawnBare(src.getServer(), src.getLevel(), pos.x, pos.y, pos.z, count);
      if (added.isEmpty()) {
         src.sendFailure(Component.literal("§c未能生成任何 AI 士兵。"));
         return 0;
      } else {
         src.sendSuccess(() -> Component.literal("§a已生成 §e" + added.size() + " §a名 AI 士兵：§7" + String.join(", ", added)), true);
         return added.size();
      }
   }

   private static int botRemove(CommandContext<CommandSourceStack> ctx) {
      String name = StringArgumentType.getString(ctx, "name");
      if (!BotManager.INSTANCE.despawn(((CommandSourceStack)ctx.getSource()).getServer(), name)) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("§c没有名为 " + name + " 的 AI 士兵。"));
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("§a已撤走 AI 士兵 §e" + name), true);
         return 1;
      }
   }

   private static int botClear(CommandContext<CommandSourceStack> ctx) {
      int removed = BotManager.INSTANCE.despawnAll(((CommandSourceStack)ctx.getSource()).getServer());
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("§a已撤走 §e" + removed + " §a名 AI 士兵。"), true);
      return removed;
   }

   private static int botList(CommandContext<CommandSourceStack> ctx) {
      List<String> names = BotManager.INSTANCE.activeNames();
      if (names.isEmpty()) {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("§7当前没有 AI 士兵。"), false);
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("§eAI 士兵（" + names.size() + "）：§f" + String.join(", ", names)), false);
         return names.size();
      }
   }

   private static int botDifficultyAll(CommandContext<CommandSourceStack> ctx, AimModel.Difficulty tier) {
      int n = BotManager.INSTANCE.setDifficultyForAll(tier);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("§a已将 §e" + n + " §a名 AI 士兵的难度设为 §e" + tier.displayName()), true);
      return n;
   }

   private static int botDifficultyOne(CommandContext<CommandSourceStack> ctx, AimModel.Difficulty tier) {
      String name = StringArgumentType.getString(ctx, "name");
      if (!BotManager.INSTANCE.setDifficulty(name, tier)) {
         ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("§c没有名为 " + name + " 的 AI 士兵。"));
         return 0;
      } else {
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("§a" + name + " §a难度 → §e" + tier.displayName()), true);
         return 1;
      }
   }
}
