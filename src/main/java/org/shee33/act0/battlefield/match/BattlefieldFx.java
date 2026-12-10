package org.shee33.act0.battlefield.match;

import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;
import org.shee33.act0.battlefield.core.Faction;

public final class BattlefieldFx {
   private static final Vector3f ALPHA_COLOR = rgbOf(-11890471);
   private static final Vector3f BRAVO_COLOR = rgbOf(-2536886);
   private static final Vector3f NEUTRAL_COLOR = rgbOf(-7564906);
   private static final Vector3f DANGER_COLOR = rgbOf(-29696);
   private static final Vector3f DOWNED_COLOR = new Vector3f(BRAVO_COLOR.x() * 0.55F, BRAVO_COLOR.y() * 0.35F, BRAVO_COLOR.z() * 0.35F);

   private BattlefieldFx() {
   }

   public static void captureBurst(ServerLevel level, double x, double y, double z, @Nullable Faction owner) {
      spawnBurst(level, x, y + 0.3, z, factionColor(owner), 1.1F, 12, 0.5, 0.3, 0.5, 0.02);
   }

   public static void contestStart(ServerLevel level, double x, double y, double z) {
      spawnBurst(level, x, y + 0.3, z, NEUTRAL_COLOR, 0.9F, 8, 0.5, 0.3, 0.5, 0.015);
   }

   public static void lost(ServerLevel level, double x, double y, double z) {
      spawnBurst(level, x, y + 0.3, z, DANGER_COLOR, 1.1F, 12, 0.5, 0.3, 0.5, 0.02);
   }

   public static void deployLanding(ServerLevel level, double x, double y, double z, @Nullable Faction faction) {
      spawnBurst(level, x, y + 0.05, z, factionColor(faction), 0.85F, 10, 0.3, 0.05, 0.3, 0.06);
   }

   public static void downed(ServerLevel level, double x, double y, double z) {
      spawnBurst(level, x, y + 0.2, z, DOWNED_COLOR, 1.0F, 10, 0.4, 0.25, 0.4, 0.01);
   }

   private static Vector3f factionColor(@Nullable Faction faction) {
      if (faction == Faction.ALPHA) {
         return ALPHA_COLOR;
      } else {
         return faction == Faction.BRAVO ? BRAVO_COLOR : NEUTRAL_COLOR;
      }
   }

   private static void spawnBurst(
      ServerLevel level, double x, double y, double z, Vector3f color, float scale, int count, double dx, double dy, double dz, double speed
   ) {
      DustParticleOptions options = new DustParticleOptions(color, scale);
      level.sendParticles(options, x, y, z, count, dx, dy, dz, speed);
   }

   private static Vector3f rgbOf(int argb) {
      float r = (argb >> 16 & 0xFF) / 255.0F;
      float g = (argb >> 8 & 0xFF) / 255.0F;
      float b = (argb & 0xFF) / 255.0F;
      return new Vector3f(r, g, b);
   }
}
