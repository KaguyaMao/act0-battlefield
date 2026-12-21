package org.shee33.act0.battlefield.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.core.BreakthroughRules;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.core.Sector;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.shee33.act0.battlefield.match.BreakthroughMatch;

public final class BreakthroughCommand {
   private BreakthroughCommand() {
   }

   public static LiteralArgumentBuilder<CommandSourceStack> tree() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "breakthrough"
                                       )
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("setup").requires(s -> s.hasPermission(2))).executes(BreakthroughCommand::setup)
                                       ))
                                    .then(buildSectorBranch()))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("base").requires(s -> s.hasPermission(2)))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("set")
                                                .then(Commands.literal("attacker").executes(c -> setBase(c, Faction.ALPHA))))
                                             .then(Commands.literal("defender").executes(c -> setBase(c, Faction.BRAVO)))
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                      "map"
                                                   )
                                                   .requires(s -> s.hasPermission(2)))
                                                .then(
                                                   Commands.literal("name")
                                                      .then(
                                                         Commands.argument("name", StringArgumentType.string())
                                                            .then(
                                                               Commands.argument("faction1", StringArgumentType.string())
                                                                  .suggests(BattlefieldCommand.FACTION_NAMES)
                                                                  .then(
                                                                     Commands.argument("faction2", StringArgumentType.string())
                                                                        .suggests(BattlefieldCommand.FACTION_NAMES)
                                                                        .executes(BreakthroughCommand::setMapName)
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("factions")
                                                   .then(
                                                      Commands.argument("faction1", StringArgumentType.string())
                                                         .suggests(BattlefieldCommand.FACTION_NAMES)
                                                         .then(
                                                            Commands.argument("faction2", StringArgumentType.string())
                                                               .suggests(BattlefieldCommand.FACTION_NAMES)
                                                               .executes(BreakthroughCommand::setFactions)
                                                         )
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("minplayers")
                                                .then(
                                                   Commands.argument("value", IntegerArgumentType.integer(0, 128)).executes(BreakthroughCommand::setMinPlayers)
                                                )
                                          ))
                                       .then(
                                          Commands.literal("maxplayers")
                                             .then(Commands.argument("value", IntegerArgumentType.integer(0, 128)).executes(BreakthroughCommand::setMaxPlayers))
                                       ))
                                    .then(Commands.literal("info").executes(BreakthroughCommand::mapInfo))
                              ))
                           .then(buildStartBranch()))
                        .then(((LiteralArgumentBuilder)Commands.literal("stop").requires(s -> s.hasPermission(2))).executes(BreakthroughCommand::stop)))
                     .then(
                        Commands.literal("join")
                           .executes(BreakthroughCommand::join)
                           .then(
                              Commands.argument("map", StringArgumentType.greedyString())
                                 .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                                 .executes(BreakthroughCommand::joinMap)
                           )
                     ))
                  .then(
                     Commands.literal("joinall")
                        .requires(s -> s.hasPermission(2))
                        .then(
                           Commands.argument("map", StringArgumentType.greedyString())
                              .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                              .executes(BreakthroughCommand::joinAllMap)
                        )
                  )
                  .then(
                     Commands.literal("quickjoin")
                        .then(Commands.argument("battle", StringArgumentType.greedyString()).executes(BreakthroughCommand::quickJoin))
                  ))
               .then(Commands.literal("leave").executes(BreakthroughCommand::leave)))
            .then(buildOrderBranch()))
         .then(Commands.literal("status").executes(BreakthroughCommand::status));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildOrderBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("order")
            .then(Commands.literal("attack").then(Commands.argument("pointId", IntegerArgumentType.integer(0)).executes(c -> setOrder(c, true)))))
         .then(Commands.literal("defend").then(Commands.argument("pointId", IntegerArgumentType.integer(0)).executes(c -> setOrder(c, false))));
   }

   private static int setOrder(CommandContext<CommandSourceStack> c, boolean attack) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      BreakthroughMatch match = Act0Battlefield.BREAKTHROUGH_MANAGER.activeContaining(player.getUUID());
      if (match == null || !match.contains(player.getUUID())) {
         feedback(c, "§7当前未加入任何对局。");
         return 0;
      } else if (!match.isSquadLeader(player.getUUID())) {
         feedback(c, "§c只有小队长可以下达命令。");
         return 0;
      } else {
         int pointId = IntegerArgumentType.getInteger(c, "pointId");
         String result = match.setSquadOrder(player.getUUID(), pointId, attack);
         feedback(c, result != null ? result : "§a命令已下达。");
         return result != null ? 0 : 1;
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildStartBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("start")
               .requires(s -> s.hasPermission(2)))
            .executes(c -> start(c, -1, null, null)))
         .then(
            ((RequiredArgumentBuilder)Commands.argument("tickets", IntegerArgumentType.integer(1, 100000))
                  .executes(c -> start(c, IntegerArgumentType.getInteger(c, "tickets"), null, null)))
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("name", StringArgumentType.string())
                        .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                        .executes(c -> start(c, IntegerArgumentType.getInteger(c, "tickets"), StringArgumentType.getString(c, "name"), null)))
                     .then(
                        Commands.argument("template", StringArgumentType.string())
                           .suggests(MapManageCommand.USABLE_MAP_FOLDERS)
                           .executes(
                              c -> start(
                                 c,
                                 IntegerArgumentType.getInteger(c, "tickets"),
                                 StringArgumentType.getString(c, "name"),
                                 StringArgumentType.getString(c, "template")
                              )
                           )
                     )
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> buildSectorBranch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("sector")
                  .requires(s -> s.hasPermission(2)))
               .then(
                  Commands.literal("add")
                     .then(
                        Commands.argument("id", IntegerArgumentType.integer(0))
                           .then(
                              Commands.argument("name", StringArgumentType.string())
                                 .then(Commands.argument("pointIds", StringArgumentType.greedyString()).executes(BreakthroughCommand::sectorAdd))
                           )
                     )
               ))
            .then(Commands.literal("list").executes(BreakthroughCommand::sectorList)))
         .then(Commands.literal("remove").then(Commands.argument("id", IntegerArgumentType.integer(0)).executes(BreakthroughCommand::sectorRemove)));
   }

   private static int setup(CommandContext<CommandSourceStack> c) {
      feedback(c, "§a突破模式已就绪。");
      return 1;
   }

   private static int setBase(CommandContext<CommandSourceStack> c, Faction faction) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ServerLevel level = player.serverLevel();
      BattlefieldData.get(level)
         .setBase(faction, new BattlefieldData.BaseSpawn(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
      feedback(c, "§a已把 " + BattlefieldCommand.namesOf(level).colored(faction) + " §a的基地设在你当前位置。");
      BattlefieldCommand.warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int setMapName(CommandContext<CommandSourceStack> c) {
      return BattlefieldCommand.setMapName(c, ((CommandSourceStack)c.getSource()).getLevel());
   }

   private static int setFactions(CommandContext<CommandSourceStack> c) {
      return BattlefieldCommand.setFactions(c, ((CommandSourceStack)c.getSource()).getLevel());
   }

   private static int sectorAdd(CommandContext<CommandSourceStack> c) {
      int id = IntegerArgumentType.getInteger(c, "id");
      String name = StringArgumentType.getString(c, "name");
      String rawPointIds = StringArgumentType.getString(c, "pointIds");

      List<Integer> pointIds;
      try {
         pointIds = Arrays.stream(rawPointIds.trim().split("\\s+")).map(Integer::parseInt).toList();
      } catch (NumberFormatException e) {
         feedback(c, "§c据点编号必须是以空格分隔的整数。");
         return 0;
      }

      ServerLevel level = ((CommandSourceStack)c.getSource()).getLevel();
      BattlefieldData.get(level).addSector(new Sector(id, pointIds, name));
      feedback(c, "§a已登记区域 §e#" + id + " " + name + " §a（据点 " + pointIds + "）。");
      BattlefieldCommand.warnIfEphemeralBattlefield(c, level);
      return 1;
   }

   private static int sectorList(CommandContext<CommandSourceStack> c) {
      List<Sector> sectors = BattlefieldData.get(((CommandSourceStack)c.getSource()).getLevel()).sectors();
      if (sectors.isEmpty()) {
         feedback(c, "§7当前世界没有突破模式区域。");
         return 1;
      }

      feedback(c, "§e突破模式区域（" + sectors.size() + "）：");

      for (Sector sector : sectors) {
         feedback(c, "§7- §f#" + sector.id() + " §e" + sector.displayName() + " §7据点 " + sector.pointIds());
      }

      return 1;
   }

   private static int sectorRemove(CommandContext<CommandSourceStack> c) {
      int id = IntegerArgumentType.getInteger(c, "id");
      BattlefieldData data = BattlefieldData.get(((CommandSourceStack)c.getSource()).getLevel());
      if (data.sectorById(id) == null) {
         feedback(c, "§c找不到编号为 " + id + " 的区域。");
         return 0;
      } else {
         data.removeSector(id);
         feedback(c, "§a已移除区域 §e#" + id + "§a。");
         return 1;
      }
   }

   private static int start(CommandContext<CommandSourceStack> c, int tickets, @Nullable String name, @Nullable String template) {
      CommandSourceStack src = (CommandSourceStack)c.getSource();
      BreakthroughRules rules = tickets < 0 ? BreakthroughRules.standard() : new BreakthroughRules.Builder().startingTickets(tickets).build();

      // 优先检查 template 或 name 是否指向已注册外部地图
      String candidateKey = (template != null && !template.isBlank()) ? template : name;
      if (candidateKey != null && !candidateKey.isBlank()) {
         Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(candidateKey.trim());
         if (managed.isPresent()) {
            String title = (name != null && !name.isBlank() && !name.equals(candidateKey)) ? name : managed.get().displayName;
            String error = Act0Battlefield.BREAKTHROUGH_MANAGER.startExternal(src.getServer(), managed.get(), rules, title);
            if (error != null) {
               feedback(c, error);
               return 0;
            }
            feedback(c, "§6正在切图并开启外部地图 §f" + managed.get().displayName + " §6突破对局（进攻方 " + rules.startingTickets() + " 票）...");
            return 1;
         }
      }

      String error = Act0Battlefield.BREAKTHROUGH_MANAGER.start(src.getLevel(), rules, name, template);
      if (error != null) {
         feedback(c, error);
         return 0;
      } else {
         feedback(
            c, "§6突破对局已开始（进攻方 " + rules.startingTickets() + " 票" + (name == null ? "" : "，战役 " + name) + (template == null ? "" : "，模板 " + template) + "）。"
         );
         return 1;
      }
   }

   private static int stop(CommandContext<CommandSourceStack> c) {
      CommandSourceStack src = (CommandSourceStack)c.getSource();
      boolean stopped = Act0Battlefield.BREAKTHROUGH_MANAGER.stop(src.getLevel());
      if (!stopped) {
         stopped = Act0Battlefield.BREAKTHROUGH_MANAGER.stopAny(src.getServer());
      }
      if (stopped) {
         Act0Battlefield.broadcastRoomList(src.getServer());
      }
      feedback(c, stopped ? "§7已停止当前突破对局并触发战场维度清理。" : "§7当前没有进行中的突破对局。");
      return stopped ? 1 : 0;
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
      Act0Battlefield.broadcastRoomList(((CommandSourceStack)c.getSource()).getServer());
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
      Act0Battlefield.broadcastRoomList(((CommandSourceStack)c.getSource()).getServer());
      return 1;
   }

   private static int mapInfo(CommandContext<CommandSourceStack> c) {
      ServerLevel level = ((CommandSourceStack)c.getSource()).getLevel();
      BattlefieldData data = BattlefieldData.get(level);
      int min = data.effectiveMinPlayers((Integer)BattlefieldConfig.MIN_PLAYERS_TO_START.get());
      int max = data.effectiveMaxPlayers((Integer)BattlefieldConfig.MAX_PLAYERS.get());
      feedback(c, "§7地图 §e" + (data.mapName().isBlank() ? level.dimension().location() : data.mapName()));
      BattlefieldCommand.reportFactions(c, data.factionNames());
      feedback(c, "§7自动开始人数：§e" + min + (data.minPlayersToStartRaw() > 0 ? " §7(本地图自定义)" : " §7(跟随全局)"));
      feedback(c, "§7人数上限：§e" + max + (data.maxPlayersRaw() > 0 ? " §7(本地图自定义)" : " §7(跟随全局)"));
      return 1;
   }

   private static int join(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      Faction faction = Act0Battlefield.BREAKTHROUGH_MANAGER.join(player.serverLevel(), player);
      if (faction == null) {
         return 0;
      } else {
         feedback(c, "§a已加入 " + BattlefieldCommand.namesOf(player.serverLevel()).colored(faction) + "§a，等待开局。");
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
      Faction faction = Act0Battlefield.BREAKTHROUGH_MANAGER.joinExternal(player, map.get());
      if (faction == null) {
         return 0;
      }
      feedback(c, "§a已加入外部地图 §f" + map.get().displayName + " §a突破阵营 " + map.get().copyData().factionNames().colored(faction) + "§a。");
      return 1;
   }

   private static int joinAllMap(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer operator = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String raw = StringArgumentType.getString(c, "map");
      Optional<ActiveMapConfig> map = ExternalMapBootstrap.resolveUsable(raw);
      if (map.isEmpty()) {
         feedback(c, "§c未找到可用外部地图：§f" + raw + "§c（可用 /aew1 maps 查看）");
         return 0;
      }
      return Act0Battlefield.BREAKTHROUGH_MANAGER.joinAllExternal(operator, map.get());
   }

   private static int quickJoin(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      Act0Battlefield.BREAKTHROUGH_MANAGER.quickJoin(player, StringArgumentType.getString(c, "battle"));
      return 1;
   }

   private static int leave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      if (Act0Battlefield.BREAKTHROUGH_MANAGER.leave(player)) {
         feedback(c, "§7已退出当前突破对局。");
         return 1;
      } else {
         Act0Battlefield.BREAKTHROUGH_MANAGER.leaveLobby(player.getUUID());
         Act0Battlefield.BREAKTHROUGH_MANAGER.broadcastStatus(player.getServer());
         Act0Battlefield.broadcastRoomList(player.getServer());
         feedback(c, "§7已退出突破模式候选名单。");
         return 1;
      }
   }

   private static int status(CommandContext<CommandSourceStack> c) {
      BreakthroughMatch active = Act0Battlefield.BREAKTHROUGH_MANAGER.activeFor(((CommandSourceStack)c.getSource()).getLevel());
      if (active != null) {
         feedback(
            c,
            "§a当前世界突破对局进行中 §8| §e"
               + active.attackerTickets()
               + " §7票 §8| §7区域 §f"
               + (active.currentSectorIndex() + 1)
               + "§7/§f"
               + active.totalSectors()
               + " §8| §7玩家 §f"
               + active.totalMembers()
         );
      } else if (Act0Battlefield.BREAKTHROUGH_MANAGER.hasActive()) {
         feedback(c, "§7当前世界空闲；其他世界有突破对局进行中。");
      } else {
         feedback(c, "§7当前没有进行中的突破对局。");
      }

      int attackers = 0;
      int defenders = 0;

      for (Faction faction : Act0Battlefield.BREAKTHROUGH_MANAGER.lobby().values()) {
         if (faction == Faction.ALPHA) {
            attackers++;
         } else {
            defenders++;
         }
      }

      feedback(c, "§7候选名单 §9进攻 §f" + attackers + " §8/ §c防守 §f" + defenders);
      return 1;
   }

   private static void feedback(CommandContext<CommandSourceStack> c, String msg) {
      ((CommandSourceStack)c.getSource()).sendSystemMessage(Component.literal(msg));
   }
}
