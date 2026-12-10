package org.shee33.act0.battlefield.core;

import java.util.ArrayList;
import java.util.List;

public final class PointSpawnRing {
   public static final int MIN_GAP = 1;
   public static final int MAX_GAP = 3;
   public static final int SAMPLES_PER_RING = 12;

   private PointSpawnRing() {
   }

   public static List<PointSpawnRing.Offset> candidates(int zoneRadius) {
      int radius = Math.max(0, zoneRadius);
      List<PointSpawnRing.Offset> out = new ArrayList<>(36);

      for (int gap = 1; gap <= 3; gap++) {
         double r = radius + gap;

         for (int i = 0; i < 12; i++) {
            double angle = (Math.PI * 2) * i / 12.0;
            out.add(new PointSpawnRing.Offset(Math.cos(angle) * r, Math.sin(angle) * r));
         }
      }

      return out;
   }

   public static List<PointSpawnRing.Offset> rankByEnemyDistance(List<PointSpawnRing.Offset> candidates, double centerX, double centerZ, List<double[]> enemyXz) {
      if (!candidates.isEmpty() && enemyXz != null && !enemyXz.isEmpty()) {
         List<PointSpawnRing.Offset> sorted = new ArrayList<>(candidates);
         sorted.sort((a, b) -> Double.compare(nearestEnemyDistanceSqr(b, centerX, centerZ, enemyXz), nearestEnemyDistanceSqr(a, centerX, centerZ, enemyXz)));
         return sorted;
      } else {
         return candidates;
      }
   }

   public static double nearestEnemyDistanceSqr(PointSpawnRing.Offset offset, double centerX, double centerZ, List<double[]> enemyXz) {
      double best = Double.MAX_VALUE;

      for (double[] enemy : enemyXz) {
         if (enemy != null && enemy.length >= 2) {
            best = Math.min(best, offset.distanceSqrTo(centerX, centerZ, enemy[0], enemy[1]));
         }
      }

      return best;
   }

   public record Offset(double dx, double dz) {
      public double distanceSqrTo(double centerX, double centerZ, double x, double z) {
         double ox = centerX + this.dx - x;
         double oz = centerZ + this.dz - z;
         return ox * ox + oz * oz;
      }
   }
}
