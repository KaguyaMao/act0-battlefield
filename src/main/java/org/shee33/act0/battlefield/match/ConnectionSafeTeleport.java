package org.shee33.act0.battlefield.match;

import net.minecraft.server.level.ServerPlayer;

final class ConnectionSafeTeleport {
   private ConnectionSafeTeleport() {
   }

   static void teleport(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
      if (player.connection != null) {
         player.connection.teleport(x, y, z, yaw, pitch);
      } else {
         player.moveTo(x, y, z, yaw, pitch);
      }
   }
}
