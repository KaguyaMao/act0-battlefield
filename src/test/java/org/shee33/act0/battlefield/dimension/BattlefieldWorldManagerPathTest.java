package org.shee33.act0.battlefield.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BattlefieldWorldManagerPathTest {
   @Test
   void validatesDimensionDirectoryStrictlyInsideSaveDimensions(@TempDir Path temp) throws IOException {
      Path worldRoot = Files.createDirectories(temp.resolve("world"));
      Path allowed = worldRoot.resolve("dimensions/act0_battlefield/city_01");
      assertEquals(allowed.toAbsolutePath().normalize(), BattlefieldWorldManager.validateDimensionDirectory(worldRoot, allowed));

      assertThrows(IllegalStateException.class, () -> BattlefieldWorldManager.validateDimensionDirectory(worldRoot, worldRoot));
      assertThrows(IllegalStateException.class, () -> BattlefieldWorldManager.validateDimensionDirectory(worldRoot, worldRoot.resolve("dimensions")));
      assertThrows(IllegalStateException.class, () -> BattlefieldWorldManager.validateDimensionDirectory(worldRoot, temp.resolve("other")));

      Path outside = Files.createDirectories(temp.resolve("outside"));
      Path dims = Files.createDirectories(worldRoot.resolve("dimensions"));
      Path evil = Files.createSymbolicLink(dims.resolve("evil"), outside);
      assertThrows(IllegalStateException.class, () -> BattlefieldWorldManager.validateDimensionDirectory(worldRoot, evil.resolve("map")));
   }

   @Test
   void replaceSaveCopyCopiesOnlyAllowedSubdirsAndNeverTouchesLevelDat(@TempDir Path temp) throws IOException {
      Path template = Files.createDirectories(temp.resolve("Act0World/city"));
      Files.createDirectories(template.resolve("region"));
      Files.writeString(template.resolve("region/r.0.0.mca"), "fresh-region");
      Files.createDirectories(template.resolve("Act0Config"));
      Files.writeString(template.resolve("Act0Config/map.json"), "{\"map_name\":\"City\"}");
      Files.writeString(template.resolve("level.dat"), "should-not-copy");

      Path dimDir = temp.resolve("world/dimensions/act0_battlefield/city");
      Files.createDirectories(dimDir.resolve("region"));
      Files.writeString(dimDir.resolve("region/stale.mca"), "stale-battle-damage");
      Path tempDir = BattlefieldWorldManager.importingPathFor(dimDir);

      BattlefieldWorldManager.Result result = BattlefieldWorldManager.replaceSaveCopy(template, dimDir, tempDir);

      assertTrue(result.success(), () -> "复制失败: " + result.error());
      assertEquals("fresh-region", Files.readString(dimDir.resolve("region/r.0.0.mca")));
      assertFalse(Files.exists(dimDir.resolve("region/stale.mca")));
      assertFalse(Files.exists(dimDir.resolve("level.dat")));
      assertTrue(Files.exists(dimDir.resolve("Act0Config/map.json")));
      assertFalse(Files.exists(tempDir));
   }
}
