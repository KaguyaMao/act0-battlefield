package org.shee33.act0.battlefield.match;

import net.minecraft.server.level.ServerPlayer;

final class ConnectionSafeTeleport {
   private ConnectionSafeTeleport() {
   }

   static void teleport(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
      if (player.f_8906_ != null) {
         player.f_8906_.m_9774_(x, y, z, yaw, pitch);
      } else {
         player.m_7678_(x, y, z, yaw, pitch);
      }
   }
}
