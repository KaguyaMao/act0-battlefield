package org.shee33.act0.battlefield.dimension;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.shee33.act0.battlefield.mapconfig.MapConfigJson;
import org.slf4j.Logger;

/**
 * 一次性战场维度副本管理器（完全对齐 Espetro BattlefieldWorldManager）：
 * <ul>
 *   <li>启动期（{@code ServerAboutToStartEvent}）先把 {@code <save>/dimensions/act0_battlefield} 隔离清理，并校验 {@code Act0World} 模板（不提前拷贝大区块）；</li>
 *   <li>开局时把只读模板按需在后台 I/O 线程拷贝（Linux Btrfs/XFS 优先写时复制 reflink，失败回退安全 NIO 复制）到存档维度目录，主线程动态挂载新 {@link ServerLevel} 并分批预载关键区块；</li>
 *   <li>局后/停止时先撤离玩家、以 {@code noSave = true} 摘除维度并直接关闭存储句柄（不保存战损），后台删掉存档副本，{@code Act0World} 原件永不污染。</li>
 * </ul>
 */
public final class BattlefieldWorldManager {
   public enum StartupResetStatus {
      NOT_RUN,
      RESETTING,
      READY,
      FAILED
   }

   public enum ImportState {
      IDLE,
      UNLOADING,
      COPYING,
      LOADING,
      READY,
      FAILED,
      CLEANING
   }

   private static final Logger LOGGER = LogUtils.getLogger();
   private static final BattlefieldWorldManager INSTANCE = new BattlefieldWorldManager();
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "ACT0-Battlefield-IO");
      thread.setDaemon(true);
      return thread;
   });
   private static final List<String> TEMPLATE_SUBDIRS = List.of("region", "entities", "poi", "data", MapConfigJson.CONFIG_DIR);
   private static final int ACTIVATION_CHUNKS_STARTED_PER_TICK = 2;
   private static final int ACTIVATION_MAX_IN_FLIGHT = 8;

   private final AtomicBoolean busy = new AtomicBoolean(false);
   private final AtomicLong sessionGeneration = new AtomicLong();
   private final Set<ResourceLocation> availableDimensions = new LinkedHashSet<>();
   private volatile ImportState state = ImportState.IDLE;
   @Nullable
   private volatile String lastError = null;
   @Nullable
   private volatile ActiveMapConfig lastLoaded = null;
   private volatile StartupPreparationResult startupPreparation = new StartupPreparationResult(StartupResetStatus.NOT_RUN, 0, List.of(), null);

   private final Object pendingCleanupLock = new Object();
   private final ArrayDeque<PendingCleanup> pendingCleanups = new ArrayDeque<>();

   private final ArrayDeque<ChunkPos> pendingActivationChunks = new ArrayDeque<>();
   private final Set<ChunkPos> activationChunks = new HashSet<>();
   private int activationChunksInFlight;
   private int activationChunksTotal;
   @Nullable
   private String activationChunkFailure;
   @Nullable
   private ServerLevel activationLevel;
   @Nullable
   private ActiveMapConfig activationMap;
   @Nullable
   private Consumer<LoadResult> activationCallback;
   private long activationGeneration;
   private long activationSessionGeneration;

   private BattlefieldWorldManager() {
   }

   public static BattlefieldWorldManager getInstance() {
      return INSTANCE;
   }

   public ImportState getState() {
      return this.state;
   }

   @Nullable
   public String getLastError() {
      return this.lastError;
   }

   public boolean isBusy() {
      return this.busy.get();
   }

   public StartupPreparationResult getStartupPreparation() {
      return this.startupPreparation;
   }

   public boolean isStartupReady() {
      return this.startupPreparation.status() == StartupResetStatus.READY;
   }

   private boolean isCurrent(MinecraftServer server, long generation) {
      MinecraftServer active = Act0Battlefield.currentServer();
      return this.sessionGeneration.get() == generation && (active == null || active == server);
   }

   public void onServerTick() {
      ServerLevel level = this.activationLevel;
      if (level == null) {
         return;
      }

      int started = 0;
      while (started < ACTIVATION_CHUNKS_STARTED_PER_TICK
         && this.activationChunksInFlight < ACTIVATION_MAX_IN_FLIGHT
         && !this.pendingActivationChunks.isEmpty()) {
         ChunkPos chunk = this.pendingActivationChunks.poll();
         this.activationChunksInFlight++;
         started++;
         long generation = this.activationGeneration;
         level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 1, chunk.getWorldPosition());
         level.getChunkSource().getChunkFuture(chunk.x, chunk.z, ChunkStatus.FULL, true).whenComplete((loaded, error) -> level.getServer().execute(() -> {
            if (generation != this.activationGeneration || this.activationSessionGeneration != this.sessionGeneration.get()) {
               return;
            }
            this.activationChunksInFlight--;
            if (error != null || loaded == null || loaded.left().isEmpty()) {
               this.activationChunkFailure = "无法预载区块 " + chunk + (error == null ? "" : ": " + error.getMessage());
            }
            this.finishActivationPreparationIfReady();
         }));
      }
      this.finishActivationPreparationIfReady();
   }

   /**
    * 启动期隔离旧 {@code dimensions/act0_battlefield} 并校验 {@code Act0World} 模板（不提前复制大区块）。
    */
   public StartupPreparationResult prepareAtStartup(MinecraftServer server) {
      long generation = this.sessionGeneration.incrementAndGet();
      this.busy.set(true);
      this.availableDimensions.clear();
      this.lastError = null;
      this.lastLoaded = null;
      this.state = ImportState.IDLE;
      this.startupPreparation = new StartupPreparationResult(StartupResetStatus.RESETTING, 0, List.of(), null);
      List<String> warnings = new ArrayList<>();
      try {
         Path worldRoot = server.storageSource.getLevelPath(LevelResource.ROOT);
         Future<BattlefieldNamespaceReset.ResetResult> barrier = IO.submit(() -> BattlefieldNamespaceReset.reset(worldRoot, generation));
         BattlefieldNamespaceReset.ResetResult reset = barrier.get();
         warnings.addAll(reset.warnings());
         if (generation != this.sessionGeneration.get()) {
            return this.failStartup("启动 generation 已失效", warnings);
         }
         if (!reset.isolated()) {
            return this.failStartup("战场启动重置失败: " + reset.error(), warnings);
         }

         ExternalMapBootstrap.bootstrapIfNeeded();
         for (ActiveMapConfig map : ExternalMapBootstrap.getUsableMaps()) {
            Path template = map.templateWorldDir == null ? null : map.templateWorldDir.toAbsolutePath().normalize();
            if (template != null && Files.isDirectory(template) && Files.isDirectory(template.resolve("region"))) {
               this.availableDimensions.add(map.dimensionId);
               LOGGER.info("[ACT0 维度] 启动已验证地图模板: {} -> {}", map.displayName, template);
            } else {
               this.lastError = "缺少 region 目录: " + template;
               LOGGER.error("[ACT0 维度] 地图 {} 启动验证失败: {}", map.displayName, this.lastError);
            }
         }

         this.startupPreparation = new StartupPreparationResult(StartupResetStatus.READY, this.availableDimensions.size(), List.copyOf(warnings), null);
         return this.startupPreparation;
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
         return this.failStartup("等待战场 I/O barrier 时被中断", warnings);
      } catch (Exception e) {
         return this.failStartup("战场启动准备异常: " + e.getMessage(), warnings);
      } finally {
         this.busy.set(false);
      }
   }

   private StartupPreparationResult failStartup(String error, List<String> warnings) {
      this.availableDimensions.clear();
      this.lastError = error;
      this.state = ImportState.FAILED;
      this.startupPreparation = new StartupPreparationResult(StartupResetStatus.FAILED, 0, List.copyOf(warnings), error);
      LOGGER.error("[ACT0 维度] {}；主世界继续运行，但本次会话外部战场切换已禁用", error);
      return this.startupPreparation;
   }

   public boolean isPrepared(@Nullable ActiveMapConfig map) {
      return this.isStartupReady() && map != null && this.availableDimensions.contains(map.dimensionId);
   }

   /**
    * 将选中的 {@code Act0World} 只读地图模板异步复制到独立维度目录、挂载全新 {@link ServerLevel}、
    * 灌入该图 {@link BattlefieldData} 快照并分批预载关键区块。回调始终在服务端主线程执行。
    */
   public void importAndLoad(MinecraftServer server, ActiveMapConfig map, Consumer<LoadResult> onComplete) {
      if (!this.isStartupReady()) {
         safeAccept(onComplete, LoadResult.fail("战场启动重置失败，本次会话外部地图已禁用: " + this.startupPreparation.error()));
         return;
      }
      if (!this.busy.compareAndSet(false, true)) {
         safeAccept(onComplete, LoadResult.fail("战场正在切换或地图编辑任务进行中，请稍候重试"));
         return;
      }
      this.lastError = null;
      this.state = ImportState.LOADING;
      long generation = this.sessionGeneration.get();
      server.execute(() -> {
         if (!this.isCurrent(server, generation)) {
            this.busy.set(false);
            return;
         }
         try {
            if (!this.isPrepared(map)) {
               this.failLoad(server, "地图模板在启动阶段准备失败: " + map.displayName, onComplete);
               return;
            }
            ServerLevel existing = server.getLevel(map.dimensionKey());
            this.rebuildSelectedMap(server, map, existing, onComplete);
         } catch (Exception e) {
            LOGGER.error("[ACT0 维度] 战场导入启动失败", e);
            this.failLoad(server, e.getMessage(), onComplete);
         }
      });
   }

   /**
    * 局后/强制停止时摘除可丢弃战场维度（不保存战损），后台关闭存储句柄并彻底删除存档副本。
    * {@code Act0World} 只读模板永不写入。
    */
   public void cleanupBattlefield(MinecraftServer server, @Nullable ActiveMapConfig map, @Nullable Consumer<Result> onComplete) {
      long generation = this.sessionGeneration.get();
      if (!this.busy.compareAndSet(false, true)) {
         synchronized (this.pendingCleanupLock) {
            this.pendingCleanups.addLast(new PendingCleanup(map, onComplete));
         }
         LOGGER.warn("[ACT0 维度] 战场正忙，清理请求已排队: {}", map == null ? "(last)" : map.dimensionId);
         return;
      }

      this.state = ImportState.CLEANING;
      server.execute(() -> {
         if (!this.isCurrent(server, generation)) {
            this.busy.set(false);
            return;
         }
         ActiveMapConfig target = map != null ? map : this.lastLoaded;
         try {
            if (target != null && target == this.lastLoaded) {
               this.lastLoaded = null;
            }
            if (target == null) {
               this.finishCleanup(server, Result.ok(), onComplete);
               return;
            }

            ServerLevel discarded = this.detachForDiscard(server, target.dimensionKey());
            Path dimPath = this.dimensionDirectory(server, target.dimensionKey());
            Path tempPath = importingPath(dimPath);
            CompletableFuture.supplyAsync(() -> this.discardAndDelete(discarded, dimPath, tempPath), IO).whenComplete((result, error) -> server.execute(() -> {
               if (!this.isCurrent(server, generation)) {
                  this.busy.set(false);
                  return;
               }
               Result completed = error == null ? result : Result.fail("删除战场存档副本失败: " + error.getMessage());
               this.finishCleanup(server, completed, onComplete);
            }));
         } catch (Exception e) {
            LOGGER.error("[ACT0 维度] 战场清理失败", e);
            this.finishCleanup(server, Result.fail(e.getMessage()), onComplete);
         }
      });
   }

   private void rebuildSelectedMap(MinecraftServer server, ActiveMapConfig map, @Nullable ServerLevel existing, Consumer<LoadResult> onComplete) {
      long generation = this.sessionGeneration.get();
      this.state = existing == null ? ImportState.COPYING : ImportState.UNLOADING;
      ServerLevel discarded = existing == null ? null : this.detachForDiscard(server, map.dimensionKey());
      Path dimPath = this.dimensionDirectory(server, map.dimensionKey());
      Path tempPath = importingPath(dimPath);

      CompletableFuture.supplyAsync(() -> {
         Result closed = this.closeDiscardedLevel(discarded);
         if (!closed.success()) {
            return closed;
         }
         if (!this.isCurrent(server, generation)) {
            return Result.fail("过期 generation 已丢弃");
         }
         this.state = ImportState.COPYING;
         return this.copyTemplate(map, dimPath, tempPath);
      }, IO).whenComplete((result, error) -> server.execute(() -> {
         if (!this.isCurrent(server, generation)) {
            this.busy.set(false);
            return;
         }
         if (error != null) {
            this.failLoad(server, "复制地图失败: " + error.getMessage(), onComplete);
            return;
         }
         if (result == null || !result.success()) {
            this.failLoad(server, result == null ? "复制地图失败" : result.error(), onComplete);
            return;
         }
         this.state = ImportState.LOADING;
         ServerLevel created = this.createServerLevel(server, map.dimensionKey());
         if (created == null) {
            this.failLoad(server, "创建战场维度失败: " + map.dimensionId, onComplete);
            return;
         }
         // 将外部 Act0Config/map.json 快照灌入新维度的内存 BattlefieldData，保证全部现有对局/Bot/发装逻辑读取一致
         BattlefieldData.get(created).copyFrom(map.copyData());
         this.beginActivationPreparation(created, map, onComplete);
      }));
   }

   private void beginActivationPreparation(ServerLevel level, ActiveMapConfig map, Consumer<LoadResult> onComplete) {
      this.clearActivationPreparation();
      this.activationLevel = level;
      this.activationMap = map;
      this.activationCallback = onComplete;
      this.activationSessionGeneration = this.sessionGeneration.get();
      collectCriticalChunks(map.copyData(), this.activationChunks);
      this.pendingActivationChunks.addAll(this.activationChunks);
      this.activationChunksTotal = this.activationChunks.size();
      LOGGER.info("[ACT0 维度] 战场 {} 关键区块开始分批预载: {} 个", map.dimensionId, this.activationChunksTotal);
      if (this.pendingActivationChunks.isEmpty()) {
         this.finishActivationPreparationIfReady();
      }
   }

   private static void collectCriticalChunks(BattlefieldData data, Set<ChunkPos> output) {
      addSpawnArea(data.base(Faction.ALPHA), output);
      addSpawnArea(data.base(Faction.BRAVO), output);
      for (ControlPointDef def : data.points()) {
         output.add(new ChunkPos(def.pos()));
      }
   }

   private static void addSpawnArea(@Nullable BattlefieldData.BaseSpawn base, Set<ChunkPos> output) {
      if (base == null) {
         return;
      }
      ChunkPos center = new ChunkPos(BlockPos.containing(base.x(), base.y(), base.z()));
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            output.add(new ChunkPos(center.x + dx, center.z + dz));
         }
      }
   }

   private void finishActivationPreparationIfReady() {
      if (this.activationLevel == null
         || this.activationSessionGeneration != this.sessionGeneration.get()
         || !this.pendingActivationChunks.isEmpty()
         || this.activationChunksInFlight > 0) {
         return;
      }

      ServerLevel level = this.activationLevel;
      ActiveMapConfig map = this.activationMap;
      Consumer<LoadResult> onComplete = this.activationCallback;
      String failure = this.activationChunkFailure;
      int total = this.activationChunksTotal;
      this.clearActivationPreparation();
      if (failure != null) {
         this.failLoad(level.getServer(), failure, onComplete);
         return;
      }

      this.lastLoaded = map;
      this.state = ImportState.READY;
      this.busy.set(false);
      LOGGER.info("[ACT0 维度] 战场维度已从只读模板就绪: {}（预载 {} 个关键区块）", map == null ? "?" : map.dimensionId, total);
      safeAccept(onComplete, LoadResult.ok(level));
      this.drainPendingCleanup(level.getServer());
   }

   private void clearActivationPreparation() {
      if (this.activationLevel != null) {
         for (ChunkPos chunk : this.activationChunks) {
            this.activationLevel.getChunkSource().removeRegionTicket(TicketType.PORTAL, chunk, 1, chunk.getWorldPosition());
         }
      }
      this.activationGeneration++;
      this.pendingActivationChunks.clear();
      this.activationChunks.clear();
      this.activationChunksInFlight = 0;
      this.activationChunksTotal = 0;
      this.activationChunkFailure = null;
      this.activationLevel = null;
      this.activationMap = null;
      this.activationCallback = null;
   }

   private void finishCleanup(MinecraftServer server, Result result, @Nullable Consumer<Result> onComplete) {
      if (result.success()) {
         this.state = ImportState.IDLE;
         this.lastError = null;
         LOGGER.info("[ACT0 维度] 战场存档维度副本已删除，等待下一局重新导入");
      } else {
         this.state = ImportState.FAILED;
         this.lastError = result.error();
         LOGGER.error("[ACT0 维度] 战场存档维度副本删除失败: {}", result.error());
      }
      this.busy.set(false);
      safeAcceptResult(onComplete, result);
      this.drainPendingCleanup(server);
   }

   private void failLoad(MinecraftServer server, @Nullable String error, Consumer<LoadResult> onComplete) {
      String msg = error == null ? "未知错误" : error;
      this.lastError = msg;
      this.state = ImportState.FAILED;
      this.busy.set(false);
      safeAccept(onComplete, LoadResult.fail(msg));
      this.drainPendingCleanup(server);
   }

   private void drainPendingCleanup(MinecraftServer server) {
      PendingCleanup next;
      synchronized (this.pendingCleanupLock) {
         next = this.pendingCleanups.pollFirst();
      }
      if (next != null) {
         this.cleanupBattlefield(server, next.map(), next.callback());
      }
   }

   public void resetAfterServerStop() {
      this.sessionGeneration.incrementAndGet();
      this.busy.set(false);
      this.clearActivationPreparation();
      this.availableDimensions.clear();
      this.state = ImportState.IDLE;
      this.lastError = null;
      this.lastLoaded = null;
      this.startupPreparation = new StartupPreparationResult(StartupResetStatus.NOT_RUN, 0, List.of(), null);
      synchronized (this.pendingCleanupLock) {
         this.pendingCleanups.clear();
      }
   }

   private static Path importingPath(Path dimPath) {
      return dimPath.resolveSibling(dimPath.getFileName().toString() + ".importing");
   }

   @Nullable
   private ServerLevel detachForDiscard(MinecraftServer server, ResourceKey<Level> key) {
      ServerLevel level = server.getLevel(key);
      if (level == null) {
         return null;
      }
      evacuateToHub(server, level);
      return this.unregisterLevel(server, level, key);
   }

   static void evacuateToHub(MinecraftServer server, ServerLevel level) {
      org.shee33.act0.battlefield.bot.mc.BotManager.INSTANCE.despawnInLevel(server, level.dimension());
      BlockPos hubSpawn = server.overworld().getSharedSpawnPos();
      for (ServerPlayer player : new ArrayList<>(level.players())) {
         if (player instanceof org.shee33.act0.battlefield.bot.mc.BotPlayer) {
            continue;
         }
         player.setRespawnPosition(Level.OVERWORLD, hubSpawn, 0.0F, true, false);
         player.teleportTo(server.overworld(), hubSpawn.getX() + 0.5, hubSpawn.getY(), hubSpawn.getZ() + 0.5, 0.0F, 0.0F);
      }
   }

   private ServerLevel unregisterLevel(MinecraftServer server, ServerLevel level, ResourceKey<Level> key) {
      MinecraftForge.EVENT_BUS.post(new LevelEvent.Unload(level));
      Map<ResourceKey<Level>, ServerLevel> levels = server.forgeGetWorldMap();
      if (levels.get(key) == level) {
         levels.remove(key);
         server.markWorldsDirty();
      }
      removeBorderDelegate(server, level);
      level.noSave = true;
      level.invalidateCaps();
      LOGGER.info("[ACT0 维度] 已从服务器 Tick 列表摘除可丢弃战场维度: {}", key.location());
      return level;
   }

   // ===================== 地图编辑模式复用接口（与 Espetro 一致） =====================

   public boolean acquireEditorLock() {
      return this.busy.compareAndSet(false, true);
   }

   public void releaseEditorLock() {
      this.busy.set(false);
   }

   static ExecutorService ioExecutor() {
      return IO;
   }

   @Nullable
   ServerLevel mountEditorDimension(MinecraftServer server, ResourceKey<Level> key) {
      return this.createServerLevel(server, key);
   }

   Path editorDimensionDirectory(MinecraftServer server, ResourceKey<Level> key) {
      return this.dimensionDirectory(server, key);
   }

   Result copyTemplateForEditor(ActiveMapConfig map, Path dimPath, Path tempPath) {
      return this.copyTemplate(map, dimPath, tempPath);
   }

   @Nullable
   ServerLevel detachEditorForSave(MinecraftServer server, ResourceKey<Level> key) {
      ServerLevel level = server.getLevel(key);
      if (level == null) {
         return null;
      }
      evacuateToHub(server, level);
      try {
         level.save(null, true, false);
         LOGGER.info("[ACT0 编辑] 编辑维度已刷盘: {}", key.location());
      } catch (Exception e) {
         LOGGER.error("[ACT0 编辑] 编辑维度刷盘失败: {}", key.location(), e);
      }
      return this.unregisterLevel(server, level, key);
   }

   @Nullable
   ServerLevel detachEditorWithoutSave(MinecraftServer server, ResourceKey<Level> key) {
      ServerLevel level = server.getLevel(key);
      if (level == null) {
         return null;
      }
      evacuateToHub(server, level);
      return this.unregisterLevel(server, level, key);
   }

   Result closeEditorLevel(@Nullable ServerLevel level) {
      return this.closeDiscardedLevel(level);
   }

   Result deleteEditorDirectory(@Nullable ServerLevel level, Path dimPath) {
      return this.discardAndDelete(level, dimPath, importingPath(dimPath));
   }

   static Path importingPathFor(Path dimPath) {
      return importingPath(dimPath);
   }

   static void copyEditorTree(Path source, Path target) throws IOException {
      copyDirectory(source, target);
   }

   static void deleteEditorTree(Path path) throws IOException {
      deleteRecursively(path);
   }

   // ===================== 底层维度挂载与文件复制 =====================

   private static void removeBorderDelegate(MinecraftServer server, ServerLevel level) {
      var mainBorder = server.overworld().getWorldBorder();
      var discardedBorder = level.getWorldBorder();
      mainBorder.listeners.removeIf(
         listener -> listener instanceof BorderChangeListener.DelegateBorderChangeListener delegate && delegate.worldBorder == discardedBorder
      );
   }

   private Result closeDiscardedLevel(@Nullable ServerLevel level) {
      if (level == null) {
         return Result.ok();
      }
      Exception failure = null;
      try {
         level.entityManager.permanentStorage.close();
      } catch (Exception e) {
         failure = appendFailure(failure, e);
      }
      ServerChunkCache chunks = level.getChunkSource();
      try {
         chunks.getLightEngine().close();
      } catch (Exception e) {
         failure = appendFailure(failure, e);
      }
      try {
         chunks.chunkMap.close();
      } catch (Exception e) {
         failure = appendFailure(failure, e);
      }
      return failure == null ? Result.ok() : Result.fail("关闭旧战场存储失败: " + failure.getMessage());
   }

   private Result discardAndDelete(@Nullable ServerLevel discarded, Path dimPath, Path tempPath) {
      Result closed = this.closeDiscardedLevel(discarded);
      Exception failure = closed.success() ? null : new IOException(closed.error());
      try {
         deleteRecursively(tempPath);
         deleteRecursively(dimPath);
      } catch (Exception e) {
         failure = appendFailure(failure, e);
      }
      return failure == null ? Result.ok() : Result.fail("删除存档战场维度失败: " + failure.getMessage());
   }

   private static Exception appendFailure(@Nullable Exception current, Exception next) {
      if (current == null) {
         return next;
      }
      current.addSuppressed(next);
      return current;
   }

   @Nullable
   private ServerLevel createServerLevel(MinecraftServer server, ResourceKey<Level> key) {
      ServerLevel level = null;
      try {
         WorldData worldData = server.getWorldData();
         ServerLevelData overworldData = worldData.overworldData();
         ResourceKey<LevelStem> stemKey = ResourceKey.create(Registries.LEVEL_STEM, key.location());
         LevelStem stem = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(stemKey);
         if (stem == null) {
            LOGGER.error("[ACT0 维度] 无法解析战场 LevelStem: {}", key.location());
            return null;
         }

         DerivedLevelData derived = new DerivedLevelData(worldData, overworldData);
         ChunkProgressListener progress = new LoggerChunkProgressListener(11);
         level = new ServerLevel(
            server,
            Util.backgroundExecutor(),
            server.storageSource,
            derived,
            key,
            stem,
            progress,
            worldData.isDebugWorld(),
            BiomeManager.obfuscateSeed(worldData.worldGenOptions().seed()),
            List.of(),
            false,
            server.overworld().getRandomSequences()
         );
         level.setDefaultSpawnPos(new BlockPos(0, 64, 0), 0.0F);
         level.getChunkSource().setSpawnSettings(server.isSpawningMonsters(), server.isSpawningAnimals());

         BorderChangeListener delegate = new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder());
         server.overworld().getWorldBorder().addListener(delegate);
         server.forgeGetWorldMap().put(key, level);
         server.markWorldsDirty();
         MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
         LOGGER.info("[ACT0 维度] 已挂载从 Act0World 重新复制的维度: {}", key.location());
         return level;
      } catch (Exception e) {
         LOGGER.error("[ACT0 维度] 创建战场 ServerLevel 失败: {}", key.location(), e);
         if (level != null) {
            ServerLevel failedLevel = level;
            server.forgeGetWorldMap().remove(key, level);
            server.markWorldsDirty();
            removeBorderDelegate(server, failedLevel);
            IO.execute(() -> this.closeDiscardedLevel(failedLevel));
         }
         return null;
      }
   }

   private Result copyTemplate(ActiveMapConfig map, Path dimPath, Path tempPath) {
      if (map.templateWorldDir == null) {
         return Result.fail("地图模板路径为空");
      }
      return replaceSaveCopyFast(map.templateWorldDir, dimPath, tempPath);
   }

   static Result replaceSaveCopyFast(Path template, Path dimPath, Path tempPath) {
      Result reflink = replaceSaveCopyUsingReflink(template, dimPath, tempPath);
      if (reflink.success()) {
         LOGGER.info("[ACT0 维度] 战场地图使用写时复制（reflink）完成: {}", template.getFileName());
         return reflink;
      }
      LOGGER.debug("[ACT0 维度] 写时复制不可用，回退到 Java NIO 复制: {}", reflink.error());
      return replaceSaveCopy(template, dimPath, tempPath);
   }

   private static Result replaceSaveCopyUsingReflink(Path template, Path dimPath, Path tempPath) {
      try {
         deleteRecursively(tempPath);
         Files.createDirectories(tempPath);
         for (String child : TEMPLATE_SUBDIRS) {
            Path source = template.resolve(child);
            if (!Files.exists(source)) {
               continue;
            }
            Path target = tempPath.resolve(child);
            if (Files.isDirectory(source, LinkOption.NOFOLLOW_LINKS)) {
               Files.createDirectories(target);
               Result copied = runReflinkCopy(source.resolve("."), target);
               if (!copied.success()) {
                  deleteRecursively(tempPath);
                  return copied;
               }
            } else {
               Result copied = runReflinkCopy(source, target);
               if (!copied.success()) {
                  deleteRecursively(tempPath);
                  return copied;
               }
            }
         }
         deleteRecursively(dimPath);
         Files.createDirectories(dimPath.getParent());
         moveDirectory(tempPath, dimPath);
         return Result.ok();
      } catch (Exception e) {
         try {
            deleteRecursively(tempPath);
         } catch (Exception ignored) {
         }
         return Result.fail("reflink 复制失败: " + e.getMessage());
      }
   }

   private static Result runReflinkCopy(Path source, Path target) {
      try {
         Process process = new ProcessBuilder("cp", "--archive", "--reflink=always", "--", source.toString(), target.toString())
            .redirectErrorStream(true)
            .start();
         byte[] output = process.getInputStream().readAllBytes();
         int exit = process.waitFor();
         return exit == 0 ? Result.ok() : Result.fail("cp --reflink 退出码 " + exit + ": " + new String(output, StandardCharsets.UTF_8).trim());
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
         return Result.fail("reflink 复制被中断");
      } catch (Exception e) {
         return Result.fail(e.getMessage());
      }
   }

   static Result replaceSaveCopy(Path template, Path dimPath, Path tempPath) {
      try {
         deleteRecursively(tempPath);
         Files.createDirectories(tempPath);
         for (String child : TEMPLATE_SUBDIRS) {
            Path src = template.resolve(child);
            if (Files.exists(src)) {
               copyDirectory(src, tempPath.resolve(child));
            }
         }
         deleteRecursively(dimPath);
         Files.createDirectories(dimPath.getParent());
         moveDirectory(tempPath, dimPath);
         return Result.ok();
      } catch (Exception e) {
         try {
            deleteRecursively(tempPath);
         } catch (Exception ignored) {
         }
         return Result.fail("复制模板失败: " + e.getMessage());
      }
   }

   private static void moveDirectory(Path source, Path target) throws IOException {
      try {
         Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException ignored) {
         Files.move(source, target);
      }
   }

   private Path dimensionDirectory(MinecraftServer server, ResourceKey<Level> key) {
      Path worldRoot = server.storageSource.getLevelPath(LevelResource.ROOT);
      return validateDimensionDirectory(worldRoot, server.storageSource.getDimensionPath(key));
   }

   static Path validateDimensionDirectory(Path worldRoot, Path dimensionPath) {
      Path normalizedWorldRoot = worldRoot.toAbsolutePath().normalize();
      Path normalizedDimension = dimensionPath.toAbsolutePath().normalize();
      Path allowedRoot = normalizedWorldRoot.resolve("dimensions").normalize();
      if (!normalizedDimension.startsWith(allowedRoot) || normalizedDimension.equals(allowedRoot)) {
         throw rejectedDimensionPath(normalizedDimension);
      }

      try {
         Path realAllowedRoot = resolveExistingAncestors(allowedRoot);
         Path realDimension = resolveExistingAncestors(normalizedDimension);
         if (!realDimension.startsWith(realAllowedRoot) || realDimension.equals(realAllowedRoot)) {
            throw rejectedDimensionPath(normalizedDimension);
         }
      } catch (IOException e) {
         throw new IllegalStateException("无法安全校验存档维度目录: " + normalizedDimension, e);
      }
      return normalizedDimension;
   }

   private static Path resolveExistingAncestors(Path path) throws IOException {
      Path normalized = path.toAbsolutePath().normalize();
      Path existing = normalized;
      List<Path> missingSegments = new ArrayList<>();
      while (existing != null && !Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
         Path name = existing.getFileName();
         if (name != null) {
            missingSegments.add(name);
         }
         existing = existing.getParent();
      }
      if (existing == null) {
         throw new IOException("路径没有可解析的现存父目录: " + normalized);
      }

      Path resolved = existing.toRealPath();
      for (int i = missingSegments.size() - 1; i >= 0; i--) {
         resolved = resolved.resolve(missingSegments.get(i));
      }
      return resolved.normalize();
   }

   private static IllegalStateException rejectedDimensionPath(Path dimensionPath) {
      return new IllegalStateException("拒绝访问存档维度目录之外的路径: " + dimensionPath);
   }

   private static void copyDirectory(Path source, Path target) throws IOException {
      Path sourceRoot = source.toRealPath();
      Files.walkFileTree(source, new SimpleFileVisitor<>() {
         @Override
         public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
            if (Files.isSymbolicLink(dir) || !dir.toRealPath().startsWith(sourceRoot)) {
               throw new IOException("地图模板包含越界符号链接目录: " + dir);
            }
            Path rel = source.relativize(dir);
            Path dest = target.resolve(rel.toString());
            Files.createDirectories(dest);
            return FileVisitResult.CONTINUE;
         }

         @Override
         public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            if (Files.isSymbolicLink(file) || !file.toRealPath().startsWith(sourceRoot)) {
               throw new IOException("地图模板包含符号链接或越界文件: " + file);
            }
            Path rel = source.relativize(file);
            Path dest = target.resolve(rel.toString());
            Files.createDirectories(dest.getParent());
            Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            return FileVisitResult.CONTINUE;
         }
      });
   }

   private static void deleteRecursively(@Nullable Path path) throws IOException {
      if (path == null || !Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
         return;
      }
      Files.walkFileTree(path, new SimpleFileVisitor<>() {
         @Override
         public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            Files.deleteIfExists(file);
            return FileVisitResult.CONTINUE;
         }

         @Override
         public FileVisitResult postVisitDirectory(Path dir, @Nullable IOException exc) throws IOException {
            if (exc != null) {
               throw exc;
            }
            Files.deleteIfExists(dir);
            return FileVisitResult.CONTINUE;
         }
      });
   }

   private static void safeAccept(@Nullable Consumer<LoadResult> callback, LoadResult result) {
      if (callback == null) {
         return;
      }
      try {
         callback.accept(result);
      } catch (Exception e) {
         LOGGER.error("[ACT0 维度] 战场切图回调执行失败", e);
      }
   }

   private static void safeAcceptResult(@Nullable Consumer<Result> callback, Result result) {
      if (callback == null) {
         return;
      }
      try {
         callback.accept(result);
      } catch (Exception e) {
         LOGGER.error("[ACT0 维度] 战场清理回调执行失败", e);
      }
   }

   private record PendingCleanup(@Nullable ActiveMapConfig map, @Nullable Consumer<Result> callback) {
   }

   public record Result(boolean success, @Nullable String error) {
      public static Result ok() {
         return new Result(true, null);
      }

      public static Result fail(String error) {
         return new Result(false, error);
      }
   }

   public record LoadResult(boolean success, @Nullable ServerLevel level, @Nullable String error) {
      public static LoadResult ok(ServerLevel level) {
         return new LoadResult(true, level, null);
      }

      public static LoadResult fail(String error) {
         return new LoadResult(false, null, error);
      }
   }

   public record StartupPreparationResult(StartupResetStatus status, int preparedCount, List<String> warnings, @Nullable String error) {
      public StartupPreparationResult {
         warnings = warnings == null ? List.of() : List.copyOf(warnings);
      }
   }
}
