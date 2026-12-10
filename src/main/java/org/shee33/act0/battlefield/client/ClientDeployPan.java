package org.shee33.act0.battlefield.client;

import net.minecraft.util.Mth;

public final class ClientDeployPan {
   private static boolean active;
   private static long startAtMs;
   private static long durationMs = 1L;
   private static double startX;
   private static double startY;
   private static double startZ;
   private static float startYaw;
   private static float startPitch;
   private static double endX;
   private static double endY;
   private static double endZ;
   private static float endYaw;
   private static float endPitch;

   private ClientDeployPan() {
   }

   public static void begin(
      double startX,
      double startY,
      double startZ,
      float startYaw,
      float startPitch,
      double endX,
      double endY,
      double endZ,
      float endYaw,
      float endPitch,
      int durationTicks
   ) {
      ClientDeployPan.startX = startX;
      ClientDeployPan.startY = startY;
      ClientDeployPan.startZ = startZ;
      ClientDeployPan.startYaw = startYaw;
      ClientDeployPan.startPitch = startPitch;
      ClientDeployPan.endX = endX;
      ClientDeployPan.endY = endY;
      ClientDeployPan.endZ = endZ;
      ClientDeployPan.endYaw = endYaw;
      ClientDeployPan.endPitch = endPitch;
      durationMs = Math.max(1L, durationTicks * 50L);
      startAtMs = Tween.now();
      active = true;
   }

   public static boolean isActive() {
      if (!active) {
         return false;
      } else if (Tween.now() - startAtMs >= durationMs) {
         active = false;
         return false;
      } else {
         return true;
      }
   }

   static ClientDeployPan.Pose currentPose() {
      float t = Tween.Ease.OUT_CUBIC.apply(Mth.m_14036_((float)(Tween.now() - startAtMs) / (float)durationMs, 0.0F, 1.0F));
      double x = Mth.m_14139_(t, startX, endX);
      double y = Mth.m_14139_(t, startY, endY);
      double z = Mth.m_14139_(t, startZ, endZ);
      float yaw = startYaw + Mth.m_14177_(endYaw - startYaw) * t;
      float pitch = Mth.m_14179_(t, startPitch, endPitch);
      return new ClientDeployPan.Pose(x, y, z, yaw, pitch);
   }

   record Pose(double x, double y, double z, float yaw, float pitch) {
   }
}
