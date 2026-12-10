package org.shee33.act0.battlefield.match;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

public final class MatchDimensionHelper {
   public static final ResourceKey<Level> MATCH_DIMENSION = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("act0_battlefield:battlefield"));

   public static void prepareMatchDimension(MinecraftServer server, Path templateRegionDir) throws IOException {
      Path matchRegion = resolveRegionPath(server);
      Files.createDirectories(matchRegion);
      deleteRegionFiles(matchRegion);
      if (Files.exists(templateRegionDir)) {
         try (DirectoryStream<Path> stream = Files.newDirectoryStream(templateRegionDir, "*.mca")) {
            for (Path file : stream) {
               Files.copy(file, matchRegion.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            }
         }
      }
   }

   @Nullable
   public static ServerLevel getMatchLevel(MinecraftServer server) {
      return server.getLevel(MATCH_DIMENSION);
   }

   public static void configureMatchLevel(ServerLevel level) {
      level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
   }

   public static void cleanupMatchDimension(MinecraftServer server) throws IOException {
      Path matchRegion = resolveRegionPath(server);
      if (Files.exists(matchRegion)) {
         deleteRegionFiles(matchRegion);
      }
   }

   private static Path resolveRegionPath(MinecraftServer server) {
      return server.getWorldPath(new LevelResource("dimensions/act0_battlefield/battlefield/region"));
   }

   private static void deleteRegionFiles(Path regionDir) throws IOException {
      if (Files.exists(regionDir)) {
         try (DirectoryStream<Path> stream = Files.newDirectoryStream(regionDir, "*.mca")) {
            for (Path file : stream) {
               Files.delete(file);
            }
         }
      }
   }

   private MatchDimensionHelper() {
   }
}
