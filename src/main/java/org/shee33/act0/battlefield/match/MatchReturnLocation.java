package org.shee33.act0.battlefield.match;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.dimension.MapEditManager;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;

final class MatchReturnLocation {
   private MatchReturnLocation() {
   }

   static void returnToMainWorld(ServerPlayer player, @Nullable BattlefieldData mapData) {
      BattlefieldData.ReturnPoint rp = mapData == null ? null : mapData.returnPoint();
      if (rp != null) {
         ServerLevel target = resolveDimension(player, rp.dimension());
         if (target != null) {
            teleportAndSetRespawn(player, target, rp.x(), rp.y(), rp.z(), rp.yaw(), rp.pitch());
            return;
         }
      }

      ServerLevel overworld = player.server.overworld();
      if ((Boolean)BattlefieldConfig.MATCH_RETURN_USE_CUSTOM_COORDS.get()) {
         teleportAndSetRespawn(
            player,
            overworld,
            (Double)BattlefieldConfig.MATCH_RETURN_X.get(),
            (Double)BattlefieldConfig.MATCH_RETURN_Y.get(),
            (Double)BattlefieldConfig.MATCH_RETURN_Z.get(),
            ((Double)BattlefieldConfig.MATCH_RETURN_YAW.get()).floatValue(),
            ((Double)BattlefieldConfig.MATCH_RETURN_PITCH.get()).floatValue()
         );
      } else {
         BlockPos spawn = overworld.getSharedSpawnPos();
         teleportAndSetRespawn(player, overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, overworld.getSharedSpawnAngle(), 0.0F);
      }
   }

   private static void teleportAndSetRespawn(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
      player.teleportTo(level, x, y, z, yaw, pitch);
      player.setRespawnPosition(level.dimension(), BlockPos.containing(x, y, z), yaw, true, false);
   }

   @Nullable
   private static ServerLevel resolveDimension(ServerPlayer player, String location) {
      ResourceLocation loc = ResourceLocation.tryParse(location);
      if (loc == null) {
         return null;
      }
      ResourceKey<net.minecraft.world.level.Level> key = ResourceKey.create(Registries.DIMENSION, loc);
      if (MapEditManager.isEditDimension(key) || ExternalMapBootstrap.isManagedDimension(key)) {
         return null;
      }
      return player.server.getLevel(key);
   }
}
