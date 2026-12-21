package org.shee33.act0.battlefield.mapconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PathSafetyAndDimIdTest {
   @Test
   void rejectsTraversalAndUnsafeFolderNames() {
      assertTrue(PathSafety.validateMapFolderName("").isPresent());
      assertTrue(PathSafety.validateMapFolderName("../escape").isPresent());
      assertTrue(PathSafety.validateMapFolderName("sub/dir").isPresent());
      assertTrue(PathSafety.validateMapFolderName("a\\b").isPresent());
      assertTrue(PathSafety.validateMapFolderName("C:drive").isPresent());
      assertTrue(PathSafety.validateMapFolderName(".hidden").isPresent());
      assertFalse(PathSafety.validateMapFolderName("_template").isPresent());
      assertFalse(PathSafety.validateMapFolderName("stalingrad_1942").isPresent());
      assertFalse(PathSafety.validateMapFolderName("巷战地图01").isPresent());
   }

   @Test
   void resolvesChildDirAndRejectsEscapingSymlink(@TempDir Path temp) throws IOException {
      Path worldRoot = Files.createDirectories(temp.resolve("Act0World"));
      Path outside = Files.createDirectories(temp.resolve("outside"));
      Path validDir = Files.createDirectories(worldRoot.resolve("city_01"));
      Path escapeLink = Files.createSymbolicLink(worldRoot.resolve("evil_link"), outside);

      assertEquals(validDir.toRealPath(), PathSafety.resolveChildDir(worldRoot, "city_01"));
      assertThrows(IOException.class, () -> PathSafety.resolveChildDir(worldRoot, escapeLink.getFileName().toString()));
      assertThrows(IOException.class, () -> PathSafety.resolveChildDir(worldRoot, "../outside"));
   }

   @Test
   void generatesDeterministicDimensionIdsAndProtectsReservedNames() {
      ResourceLocation generated = DimensionIdUtil.generate("Stalingrad 1942");
      assertEquals("act0_battlefield:stalingrad_1942", generated.toString());

      // 纯中文目录会稳定落到哈希后缀，且与输入确定性绑定
      ResourceLocation cn1 = DimensionIdUtil.generate("白杨镇");
      ResourceLocation cn2 = DimensionIdUtil.generate("白杨镇");
      assertEquals(cn1, cn2);
      assertTrue(cn1.getPath().startsWith("map_"));

      // 保留名 edit 自动规避
      ResourceLocation editGenerated = DimensionIdUtil.generate("edit");
      assertFalse("act0_battlefield:edit".equals(editGenerated.toString()));

      // 手动 ID 校验拒绝 minecraft/forge 命名空间、保留 edit 和重复冲突
      assertTrue(DimensionIdUtil.validateManualId("minecraft:overworld", Set.of()).isPresent());
      assertTrue(DimensionIdUtil.validateManualId("forge:custom", Set.of()).isPresent());
      assertTrue(DimensionIdUtil.validateManualId("act0_battlefield:edit", Set.of()).isPresent());
      assertTrue(DimensionIdUtil.validateManualId("act0_battlefield:city", Set.of("act0_battlefield:city")).isPresent());
      assertFalse(DimensionIdUtil.validateManualId("act0_battlefield:city_v2", Set.of("act0_battlefield:city")).isPresent());
   }

   @Test
   void listsAndRenamesFoldersSafely(@TempDir Path temp) throws IOException {
      Path root = Files.createDirectories(temp.resolve("Act0World"));
      Files.createDirectories(root.resolve("beta_map"));
      Files.createDirectories(root.resolve("alpha_map"));

      List<WorldFolderTools.Entry> entries = WorldFolderTools.list(root);
      assertEquals(2, entries.size());
      assertEquals("alpha_map", entries.get(0).display());
      assertTrue(entries.get(0).nameValid());

      Path renamed = WorldFolderTools.rename(root, 0, "city_renamed");
      assertTrue(Files.isDirectory(renamed));
      assertFalse(Files.exists(root.resolve("alpha_map")));
      assertThrows(IllegalArgumentException.class, () -> WorldFolderTools.rename(root, 0, "../bad"));
      assertThrows(IllegalArgumentException.class, () -> WorldFolderTools.rename(root, 99, "valid_name"));
   }
}
