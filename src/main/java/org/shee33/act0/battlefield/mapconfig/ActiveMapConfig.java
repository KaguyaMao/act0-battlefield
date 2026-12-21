package org.shee33.act0.battlefield.mapconfig;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.shee33.act0.battlefield.data.BattlefieldData;

/**
 * 一张已注册外部战场地图（位于 {@code Act0World/<mapFolder>}）的配置快照。
 * 设计对齐 Espetro ActiveMapConfig：维度结构在启动时冻结，地图级点位配置允许通过编辑模式保存后刷新快照。
 */
public final class ActiveMapConfig {
   public final String displayName;
   public final String mapFolder;
   public final ResourceLocation dimensionId;
   @Nullable
   private volatile ResourceKey<Level> cachedDimensionKey;
   @Nullable
   public final Path templateWorldDir;
   @Nullable
   public final Path configDir;
   @Nullable
   public final Path configFile;
   @Nullable
   public final String dimensionJson;
   public final List<String> rejectionReasons;
   public final boolean usable;

   private volatile BattlefieldData snapshotData;

   private ActiveMapConfig(
      String displayName,
      String mapFolder,
      ResourceLocation dimensionId,
      @Nullable Path templateWorldDir,
      @Nullable Path configDir,
      @Nullable Path configFile,
      @Nullable String dimensionJson,
      BattlefieldData snapshotData,
      List<String> rejectionReasons
   ) {
      this.displayName = displayName;
      this.mapFolder = mapFolder;
      this.dimensionId = dimensionId;
      this.templateWorldDir = templateWorldDir;
      this.configDir = configDir;
      this.configFile = configFile;
      this.dimensionJson = dimensionJson;
      this.snapshotData = snapshotData;
      this.rejectionReasons = List.copyOf(rejectionReasons);
      this.usable = rejectionReasons.isEmpty();
   }

   public static ActiveMapConfig rejected(String displayName, String mapFolder, ResourceLocation dimensionId, String reason) {
      BattlefieldData empty = new BattlefieldData();
      if (displayName != null && !displayName.isBlank()) {
         empty.setMapName(displayName.trim());
      }
      return new ActiveMapConfig(displayName, mapFolder, dimensionId, null, null, null, null, empty, List.of(reason));
   }

   public static ActiveMapConfig loadFromTemplate(String displayName, String mapFolder, ResourceLocation dimensionId, Path templateWorldDir) {
      List<String> errors = new ArrayList<>();
      if (templateWorldDir == null || !Files.isDirectory(templateWorldDir)) {
         return rejected(displayName, mapFolder, dimensionId, "地图目录不存在: " + mapFolder);
      }

      Path levelDat = templateWorldDir.resolve("level.dat");
      if (!Files.isRegularFile(levelDat)) {
         errors.add("地图缺少 level.dat（必须提供完整原版世界存档）: " + mapFolder);
      }

      Path region = templateWorldDir.resolve("region");
      if (!Files.isDirectory(region)) {
         errors.add("地图缺少 region/ 目录（不是完整世界）: " + mapFolder);
      }

      if (!errors.isEmpty()) {
         return rejected(displayName, mapFolder, dimensionId, String.join("; ", errors));
      }

      Path configDir = templateWorldDir.resolve(MapConfigJson.CONFIG_DIR);
      Path configFile = configDir.resolve(MapConfigJson.MAP_FILE);
      try {
         String dimensionJson = new Gson().toJson(LevelDatDimensionReader.readDimensionJson(levelDat));
         BattlefieldData data;
         if (Files.isRegularFile(configFile)) {
            String raw = Files.readString(configFile, StandardCharsets.UTF_8);
            MapConfigJson.ParseResult parsed = MapConfigJson.parse(raw, displayName);
            if (!parsed.ok()) {
               return rejected(displayName, mapFolder, dimensionId, "Act0Config/map.json 校验失败: " + String.join("; ", parsed.errors()));
            }
            data = parsed.data();
         } else {
            // 新导入的空白原版存档尚未写 Act0Config/map.json 时，允许注册维度并通过 /aew1 edit <map> 进入布置
            data = new BattlefieldData();
            data.setMapName(displayName);
         }

         return new ActiveMapConfig(displayName, mapFolder, dimensionId, templateWorldDir, configDir, configFile, dimensionJson, data, List.of());
      } catch (Exception e) {
         return rejected(displayName, mapFolder, dimensionId, "加载地图模板失败: " + e.getMessage());
      }
   }

   /** 延迟创建维度键，避免启动极早期或纯离线单测提前触发 MC BuiltInRegistries 初始化。 */
   public ResourceKey<Level> dimensionKey() {
      ResourceKey<Level> key = this.cachedDimensionKey;
      if (key == null) {
         key = ResourceKey.create(Registries.DIMENSION, this.dimensionId);
         this.cachedDimensionKey = key;
      }
      return key;
   }

   /** 返回当前地图配置的防御性副本，防止外部修改污染冻结快照。 */
   public BattlefieldData copyData() {
      return this.snapshotData.copy();
   }

   /** 编辑模式保存配置后刷新内存快照，使下一局及房间列表立即看到新点位与票数。 */
   public void updateDataSnapshot(BattlefieldData updated) {
      this.snapshotData = updated.copy();
   }

   /** 供编制系统 maps 字段及传统配装使用的地图键（优先 map_name，否则 displayName，再兜底 dimensionId）。 */
   public String arenaKey() {
      String configured = this.snapshotData.mapName();
      if (configured != null && !configured.isBlank()) {
         return configured.trim();
      }
      if (this.displayName != null && !this.displayName.isBlank()) {
         return this.displayName.trim();
      }
      return this.dimensionId.toString();
   }

   public boolean isConquestReady() {
      return this.usable && this.snapshotData.isConquestReady();
   }

   public boolean isBreakthroughReady() {
      return this.usable && this.snapshotData.isBreakthroughReady();
   }
}
