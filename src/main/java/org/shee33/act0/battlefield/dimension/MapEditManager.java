package org.shee33.act0.battlefield.dimension;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.shee33.act0.battlefield.mapconfig.MapConfigJson;
import org.slf4j.Logger;

/**
 * 地图安全编辑模式（完全对齐 Espetro MapEditManager）：
 * <ul>
 *   <li>把 {@code Act0World/<map>} 拷贝到固定的编辑维度 {@code act0_battlefield:edit} 供管理员安全修改方块和点位；</li>
 *   <li>每 5 秒自动将点位/基地/扇区/区域草稿落盘到 {@code <save>/act0-edit-draft/<map>.json} 防崩服丢配置；</li>
 *   <li>{@code /aew1 editsave} 先备份原模板与配置到 {@code <save>/act0-map-backups/}（滚动保留 5 份），
 *       再把 {@code Act0Config/map.json} 与 {@code region/entities/poi/data} 原子回写到 {@code Act0World/<map>} 并刷新内存快照；</li>
 *   <li>{@code /aew1 editabandon} 直接丢弃编辑维度与草稿，原模板丝毫不动。</li>
 * </ul>
 */
public final class MapEditManager {
   public static final ResourceKey<Level> EDIT_DIMENSION = ResourceKey.create(
      Registries.DIMENSION, new ResourceLocation(Act0Battlefield.MODID, "edit")
   );

   private static final List<String> SAVED_DIRS = List.of("region", "entities", "poi", "data");
   private static final int BACKUP_KEEP = 5;
   private static final int AUTO_SAVE_INTERVAL_TICKS = 100;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final MapEditManager INSTANCE = new MapEditManager();

   private enum State {
      NONE,
      WORKING,
      READY
   }

   private final AtomicReference<State> state = new AtomicReference<>(State.NONE);
   @Nullable
   private volatile ActiveMapConfig map;
   @Nullable
   private volatile String createdBy;
   private int autoSaveCooldown;

   private MapEditManager() {
   }

   public static MapEditManager getInstance() {
      return INSTANCE;
   }

   public boolean hasSession() {
      return this.state.get() == State.READY;
   }

   public boolean isWorking() {
      return this.state.get() == State.WORKING;
   }

   public boolean isBusyOrActive() {
      return this.state.get() != State.NONE;
   }

   public static boolean isEditDimension(@Nullable ResourceKey<Level> key) {
      return EDIT_DIMENSION.equals(key);
   }

   @Nullable
   public ActiveMapConfig currentMap() {
      return this.map;
   }

   public String describeSession() {
      ActiveMapConfig current = this.map;
      if (current == null) {
         return "无";
      }
      return current.displayName + "（" + current.mapFolder + "）" + (this.createdBy == null ? "" : "，由 " + this.createdBy + " 创建");
   }

   public void onServerTick(MinecraftServer server) {
      if (++this.autoSaveCooldown < AUTO_SAVE_INTERVAL_TICKS) {
         return;
      }
      this.autoSaveCooldown = 0;
      if (this.state.get() != State.READY || this.map == null) {
         return;
      }
      this.persistDraft(server);
   }

   public void resetAfterServerStop() {
      this.state.set(State.NONE);
      this.map = null;
      this.createdBy = null;
      this.autoSaveCooldown = 0;
   }

   // ------------------------------------------------------------------
   // /aew1 edit <map>
   // ------------------------------------------------------------------

   public int create(CommandSourceStack source, String rawName) {
      MinecraftServer server = source.getServer();
      if (Act0Battlefield.manager().hasActive() || Act0Battlefield.BREAKTHROUGH_MANAGER.hasActive()) {
         source.sendSystemMessage(Component.literal("§c当前存在进行中的对局，无法进入地图编辑模式；请先结束全部对局。"));
         return 0;
      }
      if (this.state.get() != State.NONE) {
         source.sendSystemMessage(Component.literal("§e已存在编辑会话：" + this.describeSession() + "。请先 /aew1 editsave 或 /aew1 editabandon。"));
         return 0;
      }

      ActiveMapConfig target = ExternalMapBootstrap.findByMapFolder(rawName)
         .or(() -> ExternalMapBootstrap.resolveUsable(rawName))
         .orElse(null);
      if (target == null) {
         source.sendSystemMessage(Component.literal("§c未找到可用外部地图 " + rawName + "。当前已注册地图："));
         for (ActiveMapConfig candidate : ExternalMapBootstrap.getUsableMaps()) {
            source.sendSystemMessage(Component.literal("§7 - §f" + candidate.mapFolder + " §7(" + candidate.displayName + ")"));
         }
         return 0;
      }

      BattlefieldWorldManager battlefield = BattlefieldWorldManager.getInstance();
      if (!battlefield.isPrepared(target)) {
         source.sendSystemMessage(Component.literal("§c地图 " + target.mapFolder + " 未通过启动准备，无法编辑（请用 /aew1 maps 查看详情）。"));
         return 0;
      }
      if (!battlefield.acquireEditorLock()) {
         source.sendSystemMessage(Component.literal("§c战场正在切换或编辑任务进行中，请稍后再试。"));
         return 0;
      }

      this.state.set(State.WORKING);
      String operator = source.getTextName();
      Path dimPath = battlefield.editorDimensionDirectory(server, EDIT_DIMENSION);
      Path tempPath = BattlefieldWorldManager.importingPathFor(dimPath);
      // 先摘除旧编辑维度句柄（例如原版启动时挂载的空占位维度），防止删除目录时句柄冲突
      ServerLevel previousEdit = battlefield.detachEditorWithoutSave(server, EDIT_DIMENSION);
      source.sendSystemMessage(Component.literal("§7开始把地图 §f" + target.displayName + " §7(" + target.mapFolder + ") 拷贝进编辑维度……"));

      CompletableFuture.supplyAsync(() -> {
         BattlefieldWorldManager.Result closed = battlefield.closeEditorLevel(previousEdit);
         if (!closed.success()) {
            return closed;
         }
         try {
            BattlefieldWorldManager.deleteEditorTree(tempPath);
            BattlefieldWorldManager.deleteEditorTree(dimPath);
         } catch (Exception e) {
            return BattlefieldWorldManager.Result.fail("清理旧编辑维度失败: " + e.getMessage());
         }
         return battlefield.copyTemplateForEditor(target, dimPath, tempPath);
      }, BattlefieldWorldManager.ioExecutor()).whenComplete((result, error) -> server.execute(() -> {
         if (error != null) {
            this.finishFailure(server, "复制地图失败: " + error.getMessage());
            return;
         }
         if (result == null || !result.success()) {
            this.finishFailure(server, result == null ? "复制地图失败" : result.error());
            return;
         }
         ServerLevel mounted = battlefield.mountEditorDimension(server, EDIT_DIMENSION);
         if (mounted == null) {
            this.finishFailure(server, "挂载编辑维度失败: " + EDIT_DIMENSION.location());
            return;
         }

         BattlefieldData editData = BattlefieldData.get(mounted);
         boolean restoredDraft = this.loadInitialDataInto(server, target, editData);
         this.map = target;
         this.createdBy = operator;
         this.state.set(State.READY);
         battlefield.releaseEditorLock();
         LOGGER.info("[ACT0 编辑] 地图编辑维度已就绪: {}（操作者 {}，恢复草稿={}）", target.mapFolder, operator, restoredDraft);
         source.sendSystemMessage(Component.literal("§a编辑维度已就绪：§f" + target.displayName + " §7(" + target.mapFolder + ")。"));
         if (restoredDraft) {
            source.sendSystemMessage(Component.literal("§e已自动恢复上次未保存的配置草稿！"));
         }
         source.sendSystemMessage(
            Component.literal("§7使用 §f/aew1 edit in §7进入改图；在维度内可直接使用所有 §f/aew1 map|base|point|area|breakthrough|loadout §7命令。")
         );
         source.sendSystemMessage(
            Component.literal("§7改完执行 §f/aew1 editsave §7保存回写模板，或 §f/aew1 editabandon §7放弃本次改动。")
         );
      }));
      return 1;
   }

   // ------------------------------------------------------------------
   // /aew1 edit in
   // ------------------------------------------------------------------

   public int enter(CommandSourceStack source) {
      ServerPlayer player;
      try {
         player = source.getPlayerOrException();
      } catch (Exception e) {
         source.sendSystemMessage(Component.literal("§c该命令必须由玩家执行。"));
         return 0;
      }

      MinecraftServer server = source.getServer();
      if (this.state.get() != State.READY) {
         source.sendSystemMessage(Component.literal("§c编辑维度未创建，请先 /aew1 edit <map>。"));
         return 0;
      }
      ServerLevel level = server.getLevel(EDIT_DIMENSION);
      if (level == null) {
         source.sendSystemMessage(Component.literal("§c编辑维度未挂载。"));
         return 0;
      }

      BattlefieldData data = BattlefieldData.get(level);
      double x = 0.5;
      double y = 128.0;
      double z = 0.5;
      float yaw = 0.0F;
      BattlefieldData.BaseSpawn spawn = data.base(Faction.BRAVO) != null ? data.base(Faction.BRAVO) : data.base(Faction.ALPHA);
      if (spawn != null) {
         x = spawn.x();
         y = spawn.y() + 1.0;
         z = spawn.z();
         yaw = spawn.yaw();
      } else if (!data.points().isEmpty()) {
         ControlPointDef first = data.points().get(0);
         x = first.pos().getX() + 0.5;
         y = first.pos().getY() + 2.0;
         z = first.pos().getZ() + 0.5;
      }

      player.teleportTo(level, x, y, z, yaw, 0.0F);
      ActiveMapConfig current = this.map;
      player.sendSystemMessage(
         Component.literal(
            "§a已进入编辑维度：§f"
               + (current == null ? "未知地图" : current.displayName + " (" + current.mapFolder + ")")
               + " §7(/aew1 edit preview 预览 · /aew1 editsave 保存 · /aew1 editabandon 放弃)"
         )
      );
      return 1;
   }

   // ------------------------------------------------------------------
   // /aew1 edit status & preview
   // ------------------------------------------------------------------

   public int status(CommandSourceStack source) {
      if (this.state.get() != State.READY || this.map == null) {
         source.sendSystemMessage(Component.literal("§7当前没有进行中的地图编辑会话。用 §f/aew1 edit <map> §7开启。"));
         return 1;
      }
      ServerLevel level = source.getServer().getLevel(EDIT_DIMENSION);
      if (level == null) {
         source.sendSystemMessage(Component.literal("§c编辑会话状态异常：维度未挂载。"));
         return 0;
      }
      BattlefieldData data = BattlefieldData.get(level);
      source.sendSystemMessage(Component.literal("§6========== 地图编辑会话 =========="));
      source.sendSystemMessage(Component.literal("§7目标地图：§f" + this.describeSession()));
      source.sendSystemMessage(Component.literal("§7地图名 / ArenaKey：§e" + (data.mapName().isBlank() ? this.map.displayName : data.mapName())));
      source.sendSystemMessage(Component.literal("§7票数：§f" + data.ticketsRaw() + " §8| §7基地：甲方 " + (data.base(Faction.ALPHA) != null ? "§a✓" : "§c✗") + " §7/ 乙方 " + (data.base(Faction.BRAVO) != null ? "§a✓" : "§c✗")));
      source.sendSystemMessage(Component.literal("§7据点：§f" + data.points().size() + " §7个 §8| §7突破扇区：§f" + data.sectors().size() + " §7个"));
      source.sendSystemMessage(
         Component.literal(
            "§7就绪检查：征服 " + (data.isConquestReady() ? "§a就绪" : "§c未就绪") + " §8| §7突破 " + (data.isBreakthroughReady() ? "§a就绪" : "§c未就绪")
         )
      );
      return 1;
   }

   public int preview(CommandSourceStack source) {
      if (this.state.get() != State.READY) {
         source.sendSystemMessage(Component.literal("§c编辑维度未创建，请先 /aew1 edit <map>。"));
         return 0;
      }
      ServerLevel level = source.getServer().getLevel(EDIT_DIMENSION);
      if (level == null) {
         source.sendSystemMessage(Component.literal("§c编辑维度未挂载。"));
         return 0;
      }
      BattlefieldData data = BattlefieldData.get(level);
      MapEditPreview.previewAll(level, data);
      source.sendSystemMessage(
         Component.literal("§a已在编辑维度绘制可视化预览（白=据点 · 蓝=甲方基地 · 橙=乙方基地 · 电火花=战斗边界）。")
      );
      return 1;
   }

   // ------------------------------------------------------------------
   // /aew1 edit configsave（只写回 Act0Config/map.json，不关闭维度）
   // ------------------------------------------------------------------

   public int configSave(CommandSourceStack source) {
      MinecraftServer server = source.getServer();
      ActiveMapConfig current = this.map;
      if (this.state.get() != State.READY || current == null) {
         source.sendSystemMessage(Component.literal("§c没有可保存的编辑会话。"));
         return 0;
      }
      ServerLevel level = server.getLevel(EDIT_DIMENSION);
      if (level == null) {
         source.sendSystemMessage(Component.literal("§c编辑维度未挂载。"));
         return 0;
      }

      BattlefieldData editData = BattlefieldData.get(level);
      if (editData.mapName().isBlank()) {
         editData.setMapName(current.displayName);
      }

      try {
         Path backup = this.writeConfigToTemplate(server, current, editData);
         current.updateDataSnapshot(editData);
         this.persistDraft(server);
         Act0Battlefield.broadcastRoomList(server);
         source.sendSystemMessage(Component.literal("§a已将当前点位与地图配置写回 §fAct0World/" + current.mapFolder + "/Act0Config/map.json§a。"));
         if (backup != null) {
            source.sendSystemMessage(Component.literal("§7旧配置已备份：§f" + backup.getFileName()));
         }
         return 1;
      } catch (Exception e) {
         this.persistDraft(server);
         source.sendSystemMessage(Component.literal("§c写入 Act0Config/map.json 失败：" + e.getMessage()));
         return 0;
      }
   }

   // ------------------------------------------------------------------
   // /aew1 editsave（配置 + 地形全部回写到 Act0World/<map>，并关闭编辑维度）
   // ------------------------------------------------------------------

   public int save(CommandSourceStack source) {
      MinecraftServer server = source.getServer();
      ActiveMapConfig current = this.map;
      if (this.state.get() != State.READY || current == null) {
         source.sendSystemMessage(Component.literal("§c没有可保存的编辑会话。"));
         return 0;
      }
      BattlefieldWorldManager battlefield = BattlefieldWorldManager.getInstance();
      if (!battlefield.acquireEditorLock()) {
         source.sendSystemMessage(Component.literal("§c战场正在切换或保存任务进行中，请稍后再试。"));
         return 0;
      }
      this.state.set(State.WORKING);

      ServerLevel editLevel = server.getLevel(EDIT_DIMENSION);
      BattlefieldData snapshotToSave = null;
      if (editLevel != null) {
         BattlefieldData editData = BattlefieldData.get(editLevel);
         if (editData.mapName().isBlank()) {
            editData.setMapName(current.displayName);
         }
         snapshotToSave = editData.copy();
         try {
            Path configBackup = this.writeConfigToTemplate(server, current, snapshotToSave);
            if (configBackup != null) {
               source.sendSystemMessage(Component.literal("§7配置备份：§f" + configBackup.getFileName()));
            }
         } catch (Exception e) {
            this.persistDraft(server);
            this.state.set(State.READY);
            battlefield.releaseEditorLock();
            source.sendSystemMessage(Component.literal("§c写入 Act0Config/map.json 失败（编辑维度未关闭）：" + e.getMessage()));
            return 0;
         }
      }

      source.sendSystemMessage(Component.literal("§7正在保存地图 §f" + current.displayName + " §7并把所有人送回主世界……"));
      Path dimPath = battlefield.editorDimensionDirectory(server, EDIT_DIMENSION);
      ServerLevel detached = battlefield.detachEditorForSave(server, EDIT_DIMENSION);
      BattlefieldData finalSnapshot = snapshotToSave;

      CompletableFuture.supplyAsync(() -> this.writeBack(server, current, dimPath, detached), BattlefieldWorldManager.ioExecutor())
         .whenComplete((result, error) -> server.execute(() -> {
            if (error != null) {
               this.finishFailure(server, "保存地图失败: " + error.getMessage());
               return;
            }
            if (result == null || !result.success()) {
               this.finishFailure(server, result == null ? "保存地图失败" : result.error());
               return;
            }
            if (finalSnapshot != null) {
               current.updateDataSnapshot(finalSnapshot);
            }
            this.deleteDraft(server, current.mapFolder);
            this.finishSession(server, "§a[ACT0] 地图 " + current.displayName + " (" + current.mapFolder + ") 已保存并回写模板，编辑维度已关闭。");
            Act0Battlefield.broadcastRoomList(server);
         }));
      return 1;
   }

   // ------------------------------------------------------------------
   // /aew1 editabandon
   // ------------------------------------------------------------------

   public int abandon(CommandSourceStack source) {
      MinecraftServer server = source.getServer();
      ActiveMapConfig current = this.map;
      if (this.state.get() != State.READY) {
         source.sendSystemMessage(Component.literal("§c没有可放弃的编辑会话。"));
         return 0;
      }
      BattlefieldWorldManager battlefield = BattlefieldWorldManager.getInstance();
      if (!battlefield.acquireEditorLock()) {
         source.sendSystemMessage(Component.literal("§c战场正在切换或任务进行中，请稍后再试。"));
         return 0;
      }
      this.state.set(State.WORKING);

      Path dimPath = battlefield.editorDimensionDirectory(server, EDIT_DIMENSION);
      ServerLevel detached = battlefield.detachEditorWithoutSave(server, EDIT_DIMENSION);

      CompletableFuture.supplyAsync(() -> battlefield.deleteEditorDirectory(detached, dimPath), BattlefieldWorldManager.ioExecutor())
         .whenComplete((result, error) -> server.execute(() -> {
            if (error != null) {
               this.finishFailure(server, "放弃编辑失败: " + error.getMessage());
               return;
            }
            if (result == null || !result.success()) {
               this.finishFailure(server, result == null ? "放弃编辑失败" : result.error());
               return;
            }
            if (current != null) {
               this.deleteDraft(server, current.mapFolder);
            }
            this.finishSession(server, "§e[ACT0] 已放弃地图编辑，模板未改动，编辑维度已关闭。");
         }));
      return 1;
   }

   // ------------------------------------------------------------------
   // 内部写回、备份与草稿持久化
   // ------------------------------------------------------------------

   private BattlefieldWorldManager.Result writeBack(
      MinecraftServer server, ActiveMapConfig current, Path dimPath, @Nullable ServerLevel detached
   ) {
      BattlefieldWorldManager battlefield = BattlefieldWorldManager.getInstance();
      try {
         BattlefieldWorldManager.Result closed = battlefield.closeEditorLevel(detached);
         if (!closed.success()) {
            LOGGER.warn("[ACT0 编辑] 关闭编辑维度存储时出错（继续保存）: {}", closed.error());
         }
         Path template = current.templateWorldDir;
         if (template == null || !Files.isDirectory(template)) {
            return BattlefieldWorldManager.Result.fail("地图模板目录不存在: " + template);
         }

         Path backup = this.backupTemplate(server, current, template);
         for (String dir : SAVED_DIRS) {
            Path source = dimPath.resolve(dir);
            if (!Files.isDirectory(source)) {
               continue;
            }
            Path incoming = template.resolve(dir + ".incoming");
            Path destination = template.resolve(dir);
            if (Files.exists(incoming)) {
               BattlefieldWorldManager.deleteEditorTree(incoming);
            }
            BattlefieldWorldManager.copyEditorTree(source, incoming);
            if (Files.exists(destination)) {
               BattlefieldWorldManager.deleteEditorTree(destination);
            }
            moveDirectory(incoming, destination);
         }

         BattlefieldWorldManager.deleteEditorTree(dimPath);
         LOGGER.info("[ACT0 编辑] 地图 {} 编辑结果已写回模板: {}（备份 {}）", current.mapFolder, template, backup);
         return BattlefieldWorldManager.Result.ok();
      } catch (Exception e) {
         LOGGER.error("[ACT0 编辑] 写回地图模板失败: {}", current.mapFolder, e);
         return BattlefieldWorldManager.Result.fail("写回地图模板失败: " + e.getMessage());
      }
   }

   @Nullable
   private Path writeConfigToTemplate(MinecraftServer server, ActiveMapConfig current, BattlefieldData data) throws IOException {
      Path configDir = current.configDir;
      Path configFile = current.configFile;
      if (configDir == null || configFile == null) {
         throw new IOException("地图 " + current.mapFolder + " 的 Act0Config 路径不可用");
      }
      Files.createDirectories(configDir);

      Path backup = null;
      if (Files.isRegularFile(configFile)) {
         Path backupRoot = server.storageSource.getLevelPath(LevelResource.ROOT).resolve("act0-map-backups");
         Files.createDirectories(backupRoot);
         String stamp = LocalDateTime.now().format(STAMP);
         backup = backupRoot.resolve(current.mapFolder + "-config-" + stamp + ".json");
         Files.copy(configFile, backup, StandardCopyOption.REPLACE_EXISTING);
      }

      String json = MapConfigJson.write(data);
      Path tmp = configDir.resolve("." + MapConfigJson.MAP_FILE + ".tmp");
      Files.writeString(tmp, json, StandardCharsets.UTF_8);
      moveFile(tmp, configFile);
      return backup;
   }

   private Path backupTemplate(MinecraftServer server, ActiveMapConfig current, Path template) throws IOException {
      Path root = server.storageSource.getLevelPath(LevelResource.ROOT).resolve("act0-map-backups");
      Files.createDirectories(root);
      String stamp = LocalDateTime.now().format(STAMP);
      Path backup = root.resolve(current.mapFolder + "-" + stamp);
      Files.createDirectories(backup);
      for (String dir : SAVED_DIRS) {
         Path source = template.resolve(dir);
         if (Files.isDirectory(source)) {
            BattlefieldWorldManager.copyEditorTree(source, backup.resolve(dir));
         }
      }
      pruneBackups(root);
      return backup;
   }

   private static void pruneBackups(Path root) throws IOException {
      try (Stream<Path> entries = Files.list(root)) {
         List<Path> backups = entries
            .filter(Files::isDirectory)
            .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
            .toList();
         for (int i = BACKUP_KEEP; i < backups.size(); i++) {
            BattlefieldWorldManager.deleteEditorTree(backups.get(i));
         }
      }
   }

   private Path draftFile(MinecraftServer server, String mapFolder) {
      return server.storageSource.getLevelPath(LevelResource.ROOT).resolve("act0-edit-draft").resolve(mapFolder + ".json");
   }

   private boolean loadInitialDataInto(MinecraftServer server, ActiveMapConfig target, BattlefieldData editData) {
      Path draftPath = this.draftFile(server, target.mapFolder);
      if (Files.isRegularFile(draftPath)) {
         try {
            String raw = Files.readString(draftPath, StandardCharsets.UTF_8);
            MapConfigJson.ParseResult parsed = MapConfigJson.parse(raw, target.displayName);
            if (parsed.ok()) {
               editData.copyFrom(parsed.data());
               return true;
            }
         } catch (Exception e) {
            LOGGER.warn("[ACT0 编辑] 读取旧草稿失败，改用模板配置: {}", e.getMessage());
         }
      }
      editData.copyFrom(target.copyData());
      return false;
   }

   public boolean persistDraft(MinecraftServer server) {
      ActiveMapConfig current = this.map;
      if (current == null || this.state.get() != State.READY) {
         return false;
      }
      ServerLevel level = server.getLevel(EDIT_DIMENSION);
      if (level == null) {
         return false;
      }
      try {
         Path file = this.draftFile(server, current.mapFolder);
         Files.createDirectories(file.getParent());
         Path tmp = file.resolveSibling("." + file.getFileName() + ".tmp");
         Files.writeString(tmp, MapConfigJson.write(BattlefieldData.get(level)), StandardCharsets.UTF_8);
         moveFile(tmp, file);
         return true;
      } catch (IOException e) {
         LOGGER.warn("[ACT0 编辑] 自动保存草稿失败: {}", e.getMessage());
         return false;
      }
   }

   private void deleteDraft(MinecraftServer server, String mapFolder) {
      try {
         Files.deleteIfExists(this.draftFile(server, mapFolder));
      } catch (IOException e) {
         LOGGER.warn("[ACT0 编辑] 清理草稿失败: {}", e.getMessage());
      }
   }

   private static void moveDirectory(Path source, Path destination) throws IOException {
      try {
         Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static void moveFile(Path source, Path destination) throws IOException {
      try {
         Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private void finishFailure(MinecraftServer server, @Nullable String message) {
      BattlefieldWorldManager.getInstance().releaseEditorLock();
      this.state.set(State.NONE);
      this.map = null;
      this.createdBy = null;
      String safe = message == null ? "未知错误" : message;
      LOGGER.error("[ACT0 编辑] 地图编辑失败: {}", safe);
      server.getPlayerList().broadcastSystemMessage(Component.literal("§c[ACT0] 地图编辑失败：" + safe), false);
   }

   private void finishSession(MinecraftServer server, String message) {
      BattlefieldWorldManager.getInstance().releaseEditorLock();
      this.state.set(State.NONE);
      this.map = null;
      this.createdBy = null;
      server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
   }
}
