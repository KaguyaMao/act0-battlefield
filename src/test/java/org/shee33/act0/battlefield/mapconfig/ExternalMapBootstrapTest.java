package org.shee33.act0.battlefield.mapconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.shee33.act0.battlefield.data.BattlefieldData;

class ExternalMapBootstrapTest {
   @AfterEach
   void cleanupStaticState() {
      ExternalMapBootstrap.resetForTests();
   }

   @Test
   void createsDefaultLayoutWhenEmpty(@TempDir Path gameDir) {
      ExternalMapBootstrap.bootstrap(gameDir);

      assertTrue(Files.isRegularFile(gameDir.resolve(ExternalMapBootstrap.DIMENSIONS_FILE)));
      assertTrue(Files.isRegularFile(gameDir.resolve(ExternalMapBootstrap.WORLD_DIR).resolve("_template").resolve("Act0Config").resolve("map.json")));
      assertTrue(ExternalMapBootstrap.getAllMaps().isEmpty());
      assertTrue(ExternalMapBootstrap.getUsableMaps().isEmpty());
   }

   @Test
   void loadsValidMapsAndRejectsBrokenOrForbiddenEntries(@TempDir Path gameDir) throws IOException {
      Path worldRoot = Files.createDirectories(gameDir.resolve(ExternalMapBootstrap.WORLD_DIR));

      // 1. 合法地图：含 level.dat + region/ + 完整 Act0Config/map.json
      Path validMap = Files.createDirectories(worldRoot.resolve("city_alpha"));
      Files.createDirectories(validMap.resolve("region"));
      writeMinimalOverworldLevelDat(validMap.resolve("level.dat"));
      Files.createDirectories(validMap.resolve("Act0Config"));
      Files.writeString(validMap.resolve("Act0Config/map.json"), MapConfigJson.defaultTemplateJson(), StandardCharsets.UTF_8);

      // 2. 合法空白新图：无 Act0Config/map.json（允许注册以进入 /aew1 edit 布置）
      Path blankMap = Files.createDirectories(worldRoot.resolve("fresh_world"));
      Files.createDirectories(blankMap.resolve("region"));
      writeMinimalOverworldLevelDat(blankMap.resolve("level.dat"));

      // 3. 缺 region/ 的损坏地图
      Path brokenMap = Files.createDirectories(worldRoot.resolve("broken_world"));
      writeMinimalOverworldLevelDat(brokenMap.resolve("level.dat"));

      String dimsJson = """
         {
           "dimensions": [
             { "name": "阿尔法城区", "map": "city_alpha" },
             { "name": "新建空白图", "map": "fresh_world" },
             { "name": "损坏图", "map": "broken_world" },
             { "name": "禁止模板", "map": "_template" },
             { "name": "重复目录", "map": "city_alpha" },
             { "name": "禁用编辑维", "map": "fresh_world2", "dimension_id": "act0_battlefield:edit" }
           ]
         }
         """;
      Files.writeString(gameDir.resolve(ExternalMapBootstrap.DIMENSIONS_FILE), dimsJson, StandardCharsets.UTF_8);

      ExternalMapBootstrap.bootstrap(gameDir);

      assertEquals(6, ExternalMapBootstrap.getAllMaps().size());
      assertEquals(2, ExternalMapBootstrap.getUsableMaps().size());

      ActiveMapConfig city = ExternalMapBootstrap.findByMapFolder("city_alpha").orElseThrow();
      assertTrue(city.usable);
      assertEquals("act0_battlefield:city_alpha", city.dimensionId.toString());
      assertTrue(city.isConquestReady());
      assertTrue(city.isBreakthroughReady());
      assertTrue(city.dimensionJson != null && city.dimensionJson.contains("minecraft:overworld"));

      // 按文件夹名、维度 ID、显示名、带 bf@ 前缀均能解析
      assertTrue(ExternalMapBootstrap.resolveUsable("bf@act0_battlefield:city_alpha").isPresent());
      assertTrue(ExternalMapBootstrap.resolveUsable("阿尔法城区").isPresent());

      // 新图可注册进维度但尚未配置点位
      ActiveMapConfig fresh = ExternalMapBootstrap.findByMapFolder("fresh_world").orElseThrow();
      assertTrue(fresh.usable);
      assertFalse(fresh.isConquestReady());

      // 编辑后更新内存快照立刻生效
      BattlefieldData updated = city.copyData();
      updated.setTickets(999);
      city.updateDataSnapshot(updated);
      assertEquals(999, city.copyData().ticketsRaw());
   }

   private static void writeMinimalOverworldLevelDat(Path levelDat) throws IOException {
      CompoundTag generator = new CompoundTag();
      generator.putString("type", "minecraft:flat");
      CompoundTag settings = new CompoundTag();
      settings.putString("biome", "minecraft:plains");
      generator.put("settings", settings);

      CompoundTag overworld = new CompoundTag();
      overworld.putString("type", "minecraft:overworld");
      overworld.put("generator", generator);

      CompoundTag dimensions = new CompoundTag();
      dimensions.put("minecraft:overworld", overworld);

      CompoundTag worldGenSettings = new CompoundTag();
      worldGenSettings.put("dimensions", dimensions);

      CompoundTag data = new CompoundTag();
      data.put("WorldGenSettings", worldGenSettings);

      CompoundTag root = new CompoundTag();
      root.put("Data", data);

      NbtIo.writeCompressed(root, levelDat.toFile());
   }
}
