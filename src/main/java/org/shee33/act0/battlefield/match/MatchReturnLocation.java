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

      ServerLevel overworld = player.f_8924_.m_129783_();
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
         BlockPos spawn = overworld.m_220360_();
         teleportAndSetRespawn(player, overworld, spawn.m_123341_() + 0.5, spawn.m_123342_(), spawn.m_123343_() + 0.5, overworld.m_220361_(), 0.0F);
      }
   }

   private static void teleportAndSetRespawn(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
      player.m_8999_(level, x, y, z, yaw, pitch);
      player.m_9158_(level.m_46472_(), BlockPos.m_274561_(x, y, z), yaw, true, false);
   }

   @Nullable
   private static ServerLevel resolveDimension(ServerPlayer player, String location) {
      ResourceLocation loc = ResourceLocation.m_135820_(location);
      return loc == null ? null : player.f_8924_.m_129880_(ResourceKey.m_135785_(Registries.f_256858_, loc));
   }
}
