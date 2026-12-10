package org.shee33.act0.battlefield.client;

public final class MinimapMath {
   public static final int BG = -1726999528;
   public static final int BORDER = -12961222;
   public static final int PLAYER = -1;
   public static final int BLUE = -11890471;
   public static final int RED = -2536886;
   public static final int GREY = -7564906;
   public static final int YELLOW = -29696;
   public static final int LABEL_BG = -1442840576;
   public static final int SQUAD_ALIVE = -10040218;
   public static final int SQUAD_DOWNED = -29696;
   public static final double VIEW_R = 50.0;
   public static final double FADE_R = 6.0;

   private MinimapMath() {
   }

   public static double pixelsPerBlock(int panelSize) {
      return panelSize / 100.0;
   }

   public static float shortestArcStep(float current, float target, float factor) {
      float delta = (target - current + 540.0F) % 360.0F - 180.0F;
      return delta * factor;
   }

   public static double chase(double shown, double real, double factor) {
      return shown + (real - shown) * factor;
   }

   public static float edgeFade(double dist, double viewR, double fadeR) {
      if (dist >= viewR) {
         return 0.0F;
      } else {
         return fadeR <= 0.0 ? 1.0F : (float)Math.min(1.0, Math.max(0.0, (viewR - dist) / fadeR));
      }
   }

   public static double screenBearing(double worldBearingRad, double mapRotRad) {
      return worldBearingRad + mapRotRad;
   }

   public static double worldBearing(double dx, double dz) {
      return Math.atan2(dx, -dz);
   }

   public static double[] project(
      double worldX, double worldZ, double playerX, double playerZ, double mapRotRad, double pixelsPerBlock, double centerX, double centerY
   ) {
      double dx = (worldX - playerX) * pixelsPerBlock;
      double dz = (worldZ - playerZ) * pixelsPerBlock;
      double cos = Math.cos(mapRotRad);
      double sin = Math.sin(mapRotRad);
      return new double[]{centerX + dx * cos - dz * sin, centerY + dx * sin + dz * cos};
   }

   public static float mapRotationFor(float yaw, boolean northUp) {
      return northUp ? 0.0F : -screenAngleFor(yaw);
   }

   public static double[] polar(double bearingRad, double r, double centerX, double centerY) {
      return new double[]{centerX + Math.sin(bearingRad) * r, centerY - Math.cos(bearingRad) * r};
   }

   public static float screenAngleFor(float yaw) {
      float angle = (yaw + 180.0F) % 360.0F;
      return angle < 0.0F ? angle + 360.0F : angle;
   }

   public static int offsetX(double worldDx, double scale) {
      return (int)Math.round(worldDx * scale);
   }

   public static int offsetY(double worldDz, double scale) {
      return -((int)Math.round(worldDz * scale));
   }

   public static boolean withinBounds(int sx, int sy, int mapX, int mapY, int size, int inset) {
      int min = mapX + inset;
      int maxX = mapX + size - inset;
      int minY = mapY + inset;
      int maxY = mapY + size - inset;
      return sx >= min && sx <= maxX && sy >= minY && sy <= maxY;
   }

   public static int conquestPointColor(int owner, int pressure, int myFaction) {
      if (pressure != 0) {
         return -29696;
      } else if (owner == 0) {
         return -7564906;
      } else if (myFaction != 0) {
         return owner == myFaction ? -11890471 : -2536886;
      } else {
         return owner == 1 ? -11890471 : -2536886;
      }
   }

   public static int breakthroughPointColor(int owner, int pressure) {
      if (pressure != 0) {
         return -29696;
      } else if (owner == 0) {
         return -7564906;
      } else {
         return owner == 1 ? -11890471 : -2536886;
      }
   }

   public static int squadMateColor(boolean downed) {
      return downed ? -29696 : -10040218;
   }

   public static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(255.0F * alpha)));
      return color & 16777215 | a << 24;
   }
}
