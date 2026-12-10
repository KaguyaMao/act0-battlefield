package org.shee33.act0.battlefield.match;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.MapTemplate;

public final class MapTemplateManager {
   public static final Path DEFAULT_BASE_PATH = Path.of("config", "act0_battlefield", "templates");

   private MapTemplateManager() {
   }

   public static void saveTemplate(String name, ServerLevel level, BattleArea area, Path basePath) throws IOException {
      Objects.requireNonNull(name, "name must not be null");
      Objects.requireNonNull(level, "level must not be null");
      Objects.requireNonNull(area, "area must not be null");
      Objects.requireNonNull(basePath, "basePath must not be null");
      if (!area.isSet()) {
         throw new IllegalArgumentException("BattleArea must be set (non-empty)");
      }

      Path targetRegion = templateRegionPath(name, basePath);
      Files.createDirectories(targetRegion);
      Path sourceRegion = resolveLevelRegionPath(level);
      if (Files.isDirectory(sourceRegion)) {
         int minRegionX = blockToRegion(area.minX());
         int minRegionZ = blockToRegion(area.minZ());
         int maxRegionX = blockToRegion(area.maxX());
         int maxRegionZ = blockToRegion(area.maxZ());

         try (DirectoryStream<Path> stream = Files.newDirectoryStream(sourceRegion, "r.*.*.mca")) {
            for (Path file : stream) {
               String fileName = file.getFileName().toString();
               int[] coords = parseRegionCoords(fileName);
               if (coords != null) {
                  int rx = coords[0];
                  int rz = coords[1];
                  if (rx >= minRegionX && rx <= maxRegionX && rz >= minRegionZ && rz <= maxRegionZ) {
                     Files.copy(file, targetRegion.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
                  }
               }
            }
         }
      }
   }

   public static List<MapTemplate> listTemplates(Path basePath) throws IOException {
      Objects.requireNonNull(basePath, "basePath must not be null");
      List<MapTemplate> templates = new ArrayList<>();
      if (!Files.isDirectory(basePath)) {
         return templates;
      }

      try (DirectoryStream<Path> stream = Files.newDirectoryStream(basePath, x$0 -> Files.isDirectory(x$0))) {
         for (Path dir : stream) {
            Path regionDir = dir.resolve("region");
            if (Files.isDirectory(regionDir)) {
               String name = dir.getFileName().toString();
               Instant createdAt = readModificationTime(regionDir);
               templates.add(new MapTemplate(name, regionDir, createdAt));
            }
         }
      }

      templates.sort(Comparator.comparing(MapTemplate::name));
      return templates;
   }

   public static void deleteTemplate(String name, Path basePath) throws IOException {
      Objects.requireNonNull(name, "name must not be null");
      Objects.requireNonNull(basePath, "basePath must not be null");
      Path templateDir = basePath.resolve(name);
      if (Files.exists(templateDir)) {
         deleteRecursively(templateDir);
      }
   }

   public static Path templateRegionPath(String name, Path basePath) {
      Objects.requireNonNull(name, "name must not be null");
      Objects.requireNonNull(basePath, "basePath must not be null");
      return basePath.resolve(name).resolve("region");
   }

   private static int blockToRegion(double blockCoord) {
      return Math.floorDiv((int)Math.floor(blockCoord), 512);
   }

   @Nullable
   private static int[] parseRegionCoords(String fileName) {
      if (fileName.startsWith("r.") && fileName.endsWith(".mca")) {
         String core = fileName.substring(2, fileName.length() - 4);
         int dotIdx = core.indexOf(46);
         if (dotIdx < 0) {
            return null;
         }

         try {
            int rx = Integer.parseInt(core.substring(0, dotIdx));
            int rz = Integer.parseInt(core.substring(dotIdx + 1));
            return new int[]{rx, rz};
         } catch (NumberFormatException e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Path resolveLevelRegionPath(ServerLevel level) {
      ResourceLocation dimLoc = level.m_46472_().m_135782_();
      String dimPath;
      if (dimLoc.equals(Level.f_46428_.m_135782_())) {
         dimPath = "region";
      } else if (dimLoc.equals(Level.f_46429_.m_135782_())) {
         dimPath = "DIM-1/region";
      } else if (dimLoc.equals(Level.f_46430_.m_135782_())) {
         dimPath = "DIM1/region";
      } else {
         dimPath = "dimensions/" + dimLoc.m_135827_() + "/" + dimLoc.m_135815_() + "/region";
      }

      return level.m_7654_().m_129843_(new LevelResource(dimPath));
   }

   private static Instant readModificationTime(Path dir) {
      try {
         FileTime fileTime = Files.getLastModifiedTime(dir);
         return fileTime.toInstant();
      } catch (IOException e) {
         return Instant.EPOCH;
      }
   }

   private static void deleteRecursively(Path dir) throws IOException {
      try (Stream<Path> stream = Files.walk(dir)) {
         stream.sorted(Comparator.reverseOrder()).forEach(path -> {
            try {
               Files.delete(path);
            } catch (IOException e) {
               throw new UncheckedIOException(ex);
            }
         });
      } catch (UncheckedIOException e) {
         throw e.getCause();
      }
   }
}
