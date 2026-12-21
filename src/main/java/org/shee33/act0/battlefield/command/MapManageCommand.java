package org.shee33.act0.battlefield.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.shee33.act0.battlefield.dimension.BattlefieldWorldManager;
import org.shee33.act0.battlefield.dimension.MapEditManager;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.shee33.act0.battlefield.mapconfig.WorldFolderTools;

/**
 * 对齐 Espetro 的外部地图库与编辑模式命令子树（挂载在 {@code /aew1} 下，OP 2 级）：
 * <ul>
 *   <li>{@code /aew1 edit <map>} / {@code /aew1 edit in} / {@code /aew1 edit status} / {@code /aew1 edit preview|show} / {@code /aew1 edit configsave}</li>
 *   <li>{@code /aew1 editsave} / {@code /aew1 editabandon}</li>
 *   <li>{@code /aew1 maps} —— 查看 {@code Act0Dimensions.json} 注册状态、模式就绪与拒载原因</li>
 *   <li>{@code /aew1 mapfolders} / {@code /aew1 mapfolders rename <序号> <新名称>}</li>
 * </ul>
 */
public final class MapManageCommand {
   public static final SuggestionProvider<CommandSourceStack> USABLE_MAP_FOLDERS = (ctx, builder) -> {
      for (ActiveMapConfig candidate : ExternalMapBootstrap.getUsableMaps()) {
         builder.suggest(candidate.mapFolder, Component.literal(candidate.displayName));
      }
      return builder.buildFuture();
   };

   private MapManageCommand() {
   }

   public static void attachTo(LiteralArgumentBuilder<CommandSourceStack> root) {
      root.then(
         Commands.literal("edit")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("in").executes(ctx -> MapEditManager.getInstance().enter(ctx.getSource())))
            .then(Commands.literal("status").executes(ctx -> MapEditManager.getInstance().status(ctx.getSource())))
            .then(Commands.literal("preview").executes(ctx -> MapEditManager.getInstance().preview(ctx.getSource())))
            .then(Commands.literal("show").executes(ctx -> MapEditManager.getInstance().preview(ctx.getSource())))
            .then(Commands.literal("configsave").executes(ctx -> MapEditManager.getInstance().configSave(ctx.getSource())))
            .then(
               Commands.argument("map", StringArgumentType.word())
                  .suggests(USABLE_MAP_FOLDERS)
                  .executes(ctx -> MapEditManager.getInstance().create(ctx.getSource(), StringArgumentType.getString(ctx, "map")))
            )
      );

      root.then(
         Commands.literal("editsave")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> MapEditManager.getInstance().save(ctx.getSource()))
      );

      root.then(
         Commands.literal("editabandon")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> MapEditManager.getInstance().abandon(ctx.getSource()))
      );

      root.then(
         Commands.literal("maps")
            .requires(s -> s.hasPermission(2))
            .executes(MapManageCommand::listMaps)
      );

      root.then(
         Commands.literal("mapfolders")
            .requires(s -> s.hasPermission(2))
            .executes(MapManageCommand::listFolders)
            .then(
               Commands.literal("rename")
                  .then(
                     Commands.argument("index", IntegerArgumentType.integer(0))
                        .then(
                           Commands.argument("newName", StringArgumentType.word())
                              .executes(MapManageCommand::renameFolder)
                        )
                  )
            )
      );
   }

   private static int listMaps(CommandContext<CommandSourceStack> ctx) {
      CommandSourceStack src = ctx.getSource();
      List<ActiveMapConfig> maps = ExternalMapBootstrap.getAllMaps();
      BattlefieldWorldManager worldMgr = BattlefieldWorldManager.getInstance();
      BattlefieldWorldManager.StartupPreparationResult startup = worldMgr.getStartupPreparation();

      src.sendSystemMessage(Component.literal("§6========== ACT0 外部地图注册状态 =========="));
      src.sendSystemMessage(
         Component.literal(
            "§7目录：§f"
               + ExternalMapBootstrap.worldRoot()
               + " §8| §7启动状态：§f"
               + startup.status()
               + " §7(已备好 "
               + startup.preparedCount()
               + ") §8| §7当前切换态：§f"
               + worldMgr.getState()
         )
      );
      if (MapEditManager.getInstance().hasSession()) {
         src.sendSystemMessage(Component.literal("§e编辑会话进行中：§f" + MapEditManager.getInstance().describeSession()));
      }
      if (maps.isEmpty()) {
         src.sendSystemMessage(Component.literal("§7Act0Dimensions.json 中尚未注册任何外部地图。"));
      }
      for (ActiveMapConfig map : maps) {
         if (!map.usable) {
            src.sendSystemMessage(
               Component.literal(
                  "§c[拒绝] §f" + map.displayName + " §7(" + map.mapFolder + " -> " + map.dimensionId + ") - " + String.join("; ", map.rejectionReasons)
               )
            );
         } else {
            String cq = map.isConquestReady() ? "§a征服✓" : "§7征服✗";
            String bt = map.isBreakthroughReady() ? "§a突破✓" : "§7突破✗";
            src.sendSystemMessage(
               Component.literal(
                  "§a[已注册] §f"
                     + map.displayName
                     + " §7("
                     + map.mapFolder
                     + " -> "
                     + map.dimensionId
                     + ") "
                     + cq
                     + " "
                     + bt
               )
            );
         }
      }
      for (String err : ExternalMapBootstrap.getBootstrapErrors()) {
         src.sendSystemMessage(Component.literal("§c[启动错误] " + err));
      }
      if (startup.error() != null) {
         src.sendSystemMessage(Component.literal("§c[维度重置错误] " + startup.error()));
      }
      return maps.size();
   }

   private static int listFolders(CommandContext<CommandSourceStack> ctx) {
      CommandSourceStack src = ctx.getSource();
      Path root = ExternalMapBootstrap.worldRoot();
      List<WorldFolderTools.Entry> entries;
      try {
         entries = WorldFolderTools.list(root);
      } catch (IOException ex) {
         src.sendSystemMessage(Component.literal("§c[ACT0] 读取 Act0World 失败：" + ex.getMessage()));
         return 0;
      }

      src.sendSystemMessage(Component.literal("§6========== Act0World 目录 =========="));
      for (WorldFolderTools.Entry entry : entries) {
         src.sendSystemMessage(
            Component.literal("§7[" + entry.index() + "] §f" + entry.display() + (entry.nameValid() ? "" : " §c（名称损坏，需改名）"))
         );
      }
      src.sendSystemMessage(Component.literal("§7改名：/aew1 mapfolders rename <序号> <新名称>（仅限字母/数字/下划线/短横线）"));
      return entries.size();
   }

   private static int renameFolder(CommandContext<CommandSourceStack> ctx) {
      CommandSourceStack src = ctx.getSource();
      int index = IntegerArgumentType.getInteger(ctx, "index");
      String newName = StringArgumentType.getString(ctx, "newName");
      try {
         Path moved = WorldFolderTools.rename(ExternalMapBootstrap.worldRoot(), index, newName);
         src.sendSystemMessage(Component.literal("§a已改名为：§f" + moved.getFileName() + " §7（如已在 Act0Dimensions.json 中登记，请同步更新并重启）"));
         return 1;
      } catch (Exception ex) {
         src.sendSystemMessage(Component.literal("§c改名失败：" + ex.getMessage()));
         return 0;
      }
   }
}
