package org.shee33.act0.battlefield.mapconfig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

/**
 * 启动期一次性加载器：读取游戏/服务端根目录的 {@code Act0Dimensions.json} 与 {@code Act0World/} 只读地图模板库。
 * 维度列表在进程生命周期内冻结（与 Espetro ExternalConfigBootstrap 一致），修改维度注册表后需重启。
 */
public final class ExternalMapBootstrap {
   public static final String DIMENSIONS_FILE = "Act0Dimensions.json";
   public static final String WORLD_DIR = "Act0World";
   private static final Logger LOGGER = LogUtils.getLogger();

   private static volatile boolean bootstrapped = false;
   private static Path resolvedGameDir;
   private static List<ActiveMapConfig> allMaps = List.of();
   private static List<ActiveMapConfig> usableMaps = List.of();
   private static final List<String> bootstrapErrors = new ArrayList<>();
   private static final List<String> bootstrapWarnings = new ArrayList<>();

   private ExternalMapBootstrap() {
   }

   public static synchronized void bootstrapIfNeeded() {
      if (bootstrapped) {
         return;
      }

      Path gameDir = FMLPaths.GAMEDIR.get();
      bootstrap(gameDir);
      bootstrapped = true;
   }

   /** 包内及单元测试入口。 */
   public static synchronized void bootstrap(Path gameDir) {
      resolvedGameDir = gameDir.toAbsolutePath().normalize();
      bootstrapErrors.clear();
      bootstrapWarnings.clear();
      List<ActiveMapConfig> maps = new ArrayList<>();
      List<ActiveMapConfig> usable = new ArrayList<>();

      try {
         ensureDirectoryLayout(resolvedGameDir);
      } catch (IOException e) {
         bootstrapErrors.add("创建外部地图目录失败: " + e.getMessage());
         allMaps = List.of();
         usableMaps = List.of();
         bootstrapped = true;
         return;
      }

      Path dimensionsPath = resolvedGameDir.resolve(DIMENSIONS_FILE);
      Path worldRoot = resolvedGameDir.resolve(WORLD_DIR);

      try {
         if (!Files.isRegularFile(dimensionsPath)) {
            writeDefaultDimensions(dimensionsPath);
            bootstrapWarnings.add("已创建默认 " + DIMENSIONS_FILE + "（无地图条目）");
         }

         String text = Files.readString(dimensionsPath, StandardCharsets.UTF_8);
         JsonObject root = JsonParser.parseString(text).getAsJsonObject();
         Set<String> usedIds = new LinkedHashSet<>();
         Set<String> usedMapFolders = new LinkedHashSet<>();

         if (root.has("dimensions") && root.get("dimensions").isJsonArray()) {
            JsonArray arr = root.getAsJsonArray("dimensions");
            for (JsonElement el : arr) {
               if (!el.isJsonObject()) {
                  bootstrapErrors.add("dimensions 元素必须是对象");
                  continue;
               }

               JsonObject o = el.getAsJsonObject();
               String name = o.has("name") && o.get("name").isJsonPrimitive() ? o.get("name").getAsString() : null;
               String map = o.has("map") && o.get("map").isJsonPrimitive() ? o.get("map").getAsString() : null;
               String manualId = o.has("dimension_id") && o.get("dimension_id").isJsonPrimitive() ? o.get("dimension_id").getAsString() : null;
               if (name == null || name.isBlank()) {
                  bootstrapErrors.add("维度条目缺少 name");
                  continue;
               }

               Optional<String> mapErr = PathSafety.validateMapFolderName(map);
               if (mapErr.isPresent()) {
                  bootstrapErrors.add(name + ": " + mapErr.get());
                  maps.add(ActiveMapConfig.rejected(name, map == null ? "" : map, DimensionIdUtil.generate(map == null ? name : map), mapErr.get()));
                  continue;
               }

               if ("_template".equals(map)) {
                  String msg = "不能使用 _template 作为作战地图";
                  bootstrapErrors.add(name + ": " + msg);
                  maps.add(ActiveMapConfig.rejected(name, map, DimensionIdUtil.generate(map), msg));
                  continue;
               }

               if (!usedMapFolders.add(map)) {
                  String msg = "map 文件夹重复注册: " + map;
                  bootstrapErrors.add(name + ": " + msg);
                  maps.add(ActiveMapConfig.rejected(name, map, DimensionIdUtil.generate(map), msg));
                  continue;
               }

               ResourceLocation dimId;
               if (manualId != null && !manualId.isBlank()) {
                  Optional<String> idErr = DimensionIdUtil.validateManualId(manualId, usedIds);
                  if (idErr.isPresent()) {
                     bootstrapErrors.add(name + ": " + idErr.get());
                     maps.add(ActiveMapConfig.rejected(name, map, DimensionIdUtil.generate(map), idErr.get()));
                     continue;
                  }
                  dimId = DimensionIdUtil.parseOrNull(manualId);
               } else {
                  dimId = DimensionIdUtil.generate(map);
                  if (usedIds.contains(dimId.toString())) {
                     String msg = "自动生成的 dimension_id 冲突: " + dimId;
                     bootstrapErrors.add(name + ": " + msg);
                     maps.add(ActiveMapConfig.rejected(name, map, dimId, msg));
                     continue;
                  }
               }

               usedIds.add(dimId.toString());
               Path template;
               try {
                  template = PathSafety.resolveChildDir(worldRoot, map);
               } catch (IOException e) {
                  bootstrapErrors.add(name + ": " + e.getMessage());
                  maps.add(ActiveMapConfig.rejected(name, map, dimId, e.getMessage()));
                  continue;
               }

               ActiveMapConfig cfg = ActiveMapConfig.loadFromTemplate(name, map, dimId, template);
               maps.add(cfg);
               if (cfg.usable) {
                  usable.add(cfg);
                  LOGGER.info("[ACT0 地图] 已注册外部地图: {} -> {} ({})", name, dimId, map);
               } else {
                  bootstrapErrors.add(name + " 拒绝注册: " + String.join("; ", cfg.rejectionReasons));
                  LOGGER.error("[ACT0 地图] 地图拒绝注册: {} — {}", name, cfg.rejectionReasons);
               }
            }
         } else {
            bootstrapWarnings.add(DIMENSIONS_FILE + " 无 dimensions 数组");
         }
      } catch (Exception e) {
         bootstrapErrors.add("解析 " + DIMENSIONS_FILE + " 失败: " + e.getMessage());
         LOGGER.error("[ACT0 地图] 解析 {} 失败", DIMENSIONS_FILE, e);
      }

      allMaps = List.copyOf(maps);
      usableMaps = List.copyOf(usable);
      bootstrapped = true;
      LOGGER.info("[ACT0 地图] 外部地图库冻结完成: 总数={}, 可用={}", allMaps.size(), usableMaps.size());
      for (String err : bootstrapErrors) {
         LOGGER.error("[Act0Dimensions] {}", err);
      }
      for (String warn : bootstrapWarnings) {
         LOGGER.warn("[Act0Dimensions] {}", warn);
      }
   }

   private static void ensureDirectoryLayout(Path gameDir) throws IOException {
      Path worldRoot = gameDir.resolve(WORLD_DIR);
      Path templateConfigDir = worldRoot.resolve("_template").resolve(MapConfigJson.CONFIG_DIR);
      Files.createDirectories(templateConfigDir);

      Path dimensionsPath = gameDir.resolve(DIMENSIONS_FILE);
      if (!Files.exists(dimensionsPath)) {
         writeDefaultDimensions(dimensionsPath);
      }

      Path sampleMapJson = templateConfigDir.resolve(MapConfigJson.MAP_FILE);
      if (!Files.exists(sampleMapJson)) {
         Files.writeString(sampleMapJson, MapConfigJson.defaultTemplateJson(), StandardCharsets.UTF_8);
      }
   }

   private static void writeDefaultDimensions(Path path) throws IOException {
      String json = """
         {
           "_comment": "ACT0 外部地图维度注册表（对齐 Espetro EsDimensions.json）：把完整 MC 世界存档（含 level.dat 与 region/）放到 Act0World/<map>/，并在此登记。dimension_id 建议省略，由系统稳定生成；修改后重启生效。",
           "dimensions": []
         }
         """;
      Files.writeString(path, json, StandardCharsets.UTF_8);
   }

   public static Path worldRoot() {
      bootstrapIfNeeded();
      return resolvedGameDir.resolve(WORLD_DIR);
   }

   public static Path dimensionsFile() {
      bootstrapIfNeeded();
      return resolvedGameDir.resolve(DIMENSIONS_FILE);
   }

   public static boolean isBootstrapped() {
      return bootstrapped;
   }

   public static List<ActiveMapConfig> getAllMaps() {
      bootstrapIfNeeded();
      return allMaps;
   }

   public static List<ActiveMapConfig> getUsableMaps() {
      bootstrapIfNeeded();
      return usableMaps;
   }

   public static Optional<ActiveMapConfig> findByDimensionId(@Nullable ResourceLocation id) {
      if (id == null) {
         return Optional.empty();
      }
      bootstrapIfNeeded();
      for (ActiveMapConfig m : allMaps) {
         if (m.dimensionId.equals(id)) {
            return Optional.of(m);
         }
      }
      return Optional.empty();
   }

   public static Optional<ActiveMapConfig> findByDimensionKey(@Nullable ResourceKey<Level> key) {
      return key == null ? Optional.empty() : findByDimensionId(key.location());
   }

   public static Optional<ActiveMapConfig> findByMapFolder(@Nullable String mapFolder) {
      if (mapFolder == null || mapFolder.isBlank()) {
         return Optional.empty();
      }
      bootstrapIfNeeded();
      String trimmed = mapFolder.trim();
      for (ActiveMapConfig m : usableMaps) {
         if (m.mapFolder.equals(trimmed)) {
            return Optional.of(m);
         }
      }
      for (ActiveMapConfig m : usableMaps) {
         if (m.mapFolder.equalsIgnoreCase(trimmed)) {
            return Optional.of(m);
         }
      }
      return Optional.empty();
   }

   /** 按 mapFolder、dimensionId、displayName 或 arenaKey 解析可用地图（用于 /aew1 join、quickjoin、start）。 */
   public static Optional<ActiveMapConfig> resolveUsable(@Nullable String query) {
      if (query == null || query.isBlank()) {
         return Optional.empty();
      }
      bootstrapIfNeeded();
      String raw = query.trim();
      if (raw.startsWith("bf@")) {
         raw = raw.substring(3).trim();
      } else if (raw.startsWith("bt@")) {
         raw = raw.substring(3).trim();
      }
      for (ActiveMapConfig m : usableMaps) {
         if (m.mapFolder.equals(raw) || m.dimensionId.toString().equals(raw) || m.arenaKey().equals(raw) || m.displayName.equals(raw)) {
            return Optional.of(m);
         }
      }
      for (ActiveMapConfig m : usableMaps) {
         if (m.mapFolder.equalsIgnoreCase(raw) || m.dimensionId.toString().equalsIgnoreCase(raw) || m.arenaKey().equalsIgnoreCase(raw) || m.displayName.equalsIgnoreCase(raw)) {
            return Optional.of(m);
         }
      }
      return Optional.empty();
   }

   public static boolean isManagedDimension(@Nullable ResourceKey<Level> key) {
      return findByDimensionKey(key).isPresent();
   }

   public static List<String> getBootstrapErrors() {
      bootstrapIfNeeded();
      return List.copyOf(bootstrapErrors);
   }

   public static List<String> getBootstrapWarnings() {
      bootstrapIfNeeded();
      return List.copyOf(bootstrapWarnings);
   }

   public static synchronized void resetForTests() {
      bootstrapped = false;
      resolvedGameDir = null;
      allMaps = List.of();
      usableMaps = List.of();
      bootstrapErrors.clear();
      bootstrapWarnings.clear();
   }
}
