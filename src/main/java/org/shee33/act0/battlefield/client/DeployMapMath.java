package org.shee33.act0.battlefield.client;

import net.minecraft.util.Mth;

final class DeployMapMath {
   private static final double MIN_SPAN = 0.001;

   private DeployMapMath() {
   }

   static float[] fittedRect(double areaMinX, double areaMinZ, double areaMaxX, double areaMaxZ, float boxX, float boxY, float boxW, float boxH) {
      double spanX = Math.max(0.001, areaMaxX - areaMinX);
      double spanZ = Math.max(0.001, areaMaxZ - areaMinZ);
      float scale = (float)Math.min(boxW / spanX, boxH / spanZ);
      if (!(scale > 0.0F) || Float.isInfinite(scale)) {
         scale = 0.0F;
      }

      float drawW = (float)(spanX * scale);
      float drawH = (float)(spanZ * scale);
      float drawX = boxX + (boxW - drawW) / 2.0F;
      float drawY = boxY + (boxH - drawH) / 2.0F;
      return new float[]{drawX, drawY, drawW, drawH};
   }

   static float[] project(
      double worldX, double worldZ, double areaMinX, double areaMinZ, double areaMaxX, double areaMaxZ, float boxX, float boxY, float boxW, float boxH
   ) {
      double spanX = Math.max(0.001, areaMaxX - areaMinX);
      double spanZ = Math.max(0.001, areaMaxZ - areaMinZ);
      float scale = (float)Math.min(boxW / spanX, boxH / spanZ);
      if (!(scale > 0.0F) || Float.isInfinite(scale)) {
         scale = 0.0F;
      }

      float drawW = (float)(spanX * scale);
      float drawH = (float)(spanZ * scale);
      float originX = boxX + (boxW - drawW) / 2.0F;
      float originY = boxY + (boxH - drawH) / 2.0F;
      float sx = originX + (float)((worldX - areaMinX) * scale);
      float sy = originY + (float)((worldZ - areaMinZ) * scale);
      return new float[]{sx, sy};
   }

   static boolean insideRect(float px, float py, float rx, float ry, float rw, float rh) {
      return px >= rx && px <= rx + rw && py >= ry && py <= ry + rh;
   }

   static float facingScreenDegrees(float yawDegrees) {
      float deg = (yawDegrees + 180.0F) % 360.0F;
      return deg < 0.0F ? deg + 360.0F : deg;
   }

   static float pulsePhase(long nowMs) {
      return 0.5F + 0.5F * (float)Math.sin(nowMs / 280.0);
   }

   static float edgeFadeAlpha(float t) {
      float c = Mth.m_14036_(t, 0.0F, 1.0F);
      return c <= 0.5F ? 0.65F * (c / 0.5F) : 0.65F * (1.0F - (c - 0.5F) / 0.5F);
   }
}
