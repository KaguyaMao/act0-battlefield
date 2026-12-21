package org.shee33.act0.battlefield.dimension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BattlefieldNamespaceResetTest {
   @Test
   void isolatesAndDeletesOnlyAct0NamespaceLeavingOtherDimensionsUntouched(@TempDir Path worldRoot) throws IOException {
      Path dims = Files.createDirectories(worldRoot.resolve("dimensions"));
      Path act0Map = Files.createDirectories(dims.resolve(BattlefieldNamespaceReset.NAMESPACE).resolve("city_01").resolve("region"));
      Files.writeString(act0Map.resolve("r.0.0.mca"), "ephemeral");

      Path otherModDim = Files.createDirectories(dims.resolve("other_mod").resolve("keep_me"));
      Files.writeString(otherModDim.resolve("important.dat"), "keep");

      BattlefieldNamespaceReset.ResetResult result = BattlefieldNamespaceReset.reset(worldRoot, 1L);

      assertTrue(result.isolated(), () -> "重置失败: " + result.error());
      assertNotNull(result.tombstone());
      assertFalse(Files.exists(dims.resolve(BattlefieldNamespaceReset.NAMESPACE)));
      assertFalse(Files.exists(result.tombstone()));
      assertTrue(Files.exists(otherModDim.resolve("important.dat")));
   }

   @Test
   void succeedsWhenNamespaceDoesNotExistAndCleansOldTombstones(@TempDir Path worldRoot) throws IOException {
      Path trash = Files.createDirectories(worldRoot.resolve(BattlefieldNamespaceReset.TRASH));
      Path oldTomb = Files.createDirectories(trash.resolve(BattlefieldNamespaceReset.TOMBSTONE_PREFIX + "0-old"));
      Files.writeString(oldTomb.resolve("stale.tmp"), "stale");
      Path unrelated = Files.writeString(trash.resolve("keep.txt"), "do-not-touch");

      BattlefieldNamespaceReset.ResetResult result = BattlefieldNamespaceReset.reset(worldRoot, 2L);

      assertTrue(result.isolated());
      assertFalse(Files.exists(oldTomb));
      assertTrue(Files.exists(unrelated));
   }

   @Test
   void failsClosedWhenDimensionsDirIsSymlink(@TempDir Path temp) throws IOException {
      Path worldRoot = Files.createDirectories(temp.resolve("world"));
      Path outside = Files.createDirectories(temp.resolve("outside"));
      Files.createSymbolicLink(worldRoot.resolve("dimensions"), outside);

      BattlefieldNamespaceReset.ResetResult result = BattlefieldNamespaceReset.reset(worldRoot, 3L);

      assertFalse(result.isolated());
      assertNotNull(result.error());
   }
}
