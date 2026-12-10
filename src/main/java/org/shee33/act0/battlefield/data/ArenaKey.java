package org.shee33.act0.battlefield.data;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class ArenaKey {
   private ArenaKey() {
   }

   public static String of(ServerLevel level) {
      String name = BattlefieldData.get(level).mapName().trim();
      return name.isEmpty() ? level.dimension().location().toString() : name;
   }

   public static List<String> knownNames(MinecraftServer server) {
      List<String> out = new ArrayList<>();

      for (ServerLevel level : server.getAllLevels()) {
         out.add(of(level));
      }

      return out;
   }

   @Nullable
   public static ServerLevel levelFor(MinecraftServer server, @Nullable String arenaKey) {
      if (arenaKey != null && !arenaKey.isBlank()) {
         for (ServerLevel level : server.getAllLevels()) {
            if (of(level).equals(arenaKey)) {
               return level;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @Nullable
   public static String resolve(MinecraftServer server, @Nullable String input) {
      if (input == null) {
         return null;
      }

      String trimmed = input.trim();
      if (trimmed.isEmpty()) {
         return null;
      }

      List<String> known = knownNames(server);

      for (String name : known) {
         if (name.equals(trimmed)) {
            return name;
         }
      }

      for (String name : known) {
         if (name.equalsIgnoreCase(trimmed)) {
            return name;
         }
      }

      return null;
   }
}
