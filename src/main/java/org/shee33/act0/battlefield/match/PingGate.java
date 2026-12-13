package org.shee33.act0.battlefield.match;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Accepts or drops map pings (squad markers) before they are forwarded to the squad.
 *
 * <p>A ping is forwarded to every squad mate, so each accepted packet costs several sends: the
 * cooldown bounds that. Coordinates are world blocks; times are server ticks.
 */
final class PingGate {
   /** Farthest marker from the player, horizontally. Matches the client's 250-block pick ray. */
   static final double MAX_HORIZONTAL_DISTANCE = 256.0;
   /** Minimum ticks between two forwarded pings by the same player (0.5 s). */
   static final long COOLDOWN_TICKS = 10L;

   private final Map<UUID, Long> lastPingTick = new HashMap<>();

   /** True if the ping may be forwarded; records it as the player's latest. */
   boolean allow(ServerPlayer from, double x, double z, long now) {
      // NaN would pass a "> limit" test, so reject non-finite values explicitly.
      if (!Double.isFinite(x) || !Double.isFinite(z)) {
         return false;
      }

      double dx = x - from.getX();
      double dz = z - from.getZ();
      if (dx * dx + dz * dz > MAX_HORIZONTAL_DISTANCE * MAX_HORIZONTAL_DISTANCE) {
         return false;
      }

      Long last = this.lastPingTick.get(from.getUUID());
      if (last != null && now - last < COOLDOWN_TICKS) {
         return false;
      }

      this.lastPingTick.put(from.getUUID(), now);
      return true;
   }
}
