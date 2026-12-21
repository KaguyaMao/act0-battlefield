package org.shee33.act0.battlefield.data;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.shee33.act0.battlefield.dimension.MapEditManager;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;

public final class ArenaKey {
   private ArenaKey() {
   }

   public static String of(ServerLevel level) {
      if (MapEditManager.isEditDimension(level.dimension())) {
         ActiveMapConfig editing = MapEditManager.getInstance().currentMap();
         if (editing != null) {
            String editName = BattlefieldData.get(level).mapName().trim();
            return editName.isEmpty() ? editing.arenaKey() : editName;
         }
      }

      Optional<ActiveMapConfig> managed = ExternalMapBootstrap.findByDimensionKey(level.dimension());
      if (managed.isPresent()) {
         String liveName = BattlefieldData.get(level).mapName().trim();
         return liveName.isEmpty() ? managed.get().arenaKey() : liveName;
      }

      String name = BattlefieldData.get(level).mapName().trim();
      return name.isEmpty() ? level.dimension().location().toString() : name;
   }

   public static List<String> knownNames(MinecraftServer server) {
      Set<String> out = new LinkedHashSet<>();
      for (ActiveMapConfig map : ExternalMapBootstrap.getUsableMaps()) {
         out.add(map.arenaKey());
      }

      for (ServerLevel level : server.getAllLevels()) {
         if (MapEditManager.isEditDimension(level.dimension()) || ExternalMapBootstrap.isManagedDimension(level.dimension())) {
            continue;
         }
         out.add(of(level));
      }

      return new ArrayList<>(out);
   }

   @Nullable
   public static ServerLevel levelFor(MinecraftServer server, @Nullable String arenaKey) {
      if (arenaKey == null || arenaKey.isBlank()) {
         return null;
      }

      Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(arenaKey);
      if (managed.isPresent()) {
         ServerLevel mounted = server.getLevel(managed.get().dimensionKey());
         if (mounted != null) {
            return mounted;
         }
      }

      for (ServerLevel level : server.getAllLevels()) {
         if (of(level).equals(arenaKey)) {
            return level;
         }
      }

      return null;
   }

   /**
    * 按地图键解析对应的 {@link BattlefieldData}：即使外部地图维度尚未挂载，也能直接返回其冻结配置快照。
    */
   @Nullable
   public static BattlefieldData dataFor(MinecraftServer server, @Nullable String arenaKey, @Nullable ServerLevel fallback) {
      if (arenaKey != null && !arenaKey.isBlank()) {
         Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(arenaKey);
         if (managed.isPresent()) {
            ServerLevel mounted = server.getLevel(managed.get().dimensionKey());
            return mounted != null ? BattlefieldData.get(mounted) : managed.get().copyData();
         }

         ServerLevel level = levelFor(server, arenaKey);
         if (level != null) {
            return BattlefieldData.get(level);
         }
      }

      return fallback != null ? BattlefieldData.get(fallback) : null;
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

      Optional<ActiveMapConfig> managed = ExternalMapBootstrap.resolveUsable(trimmed);
      return managed.map(ActiveMapConfig::arenaKey).orElse(null);
   }
}
