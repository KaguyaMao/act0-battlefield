package org.shee33.act0.battlefield.core;

import java.util.List;
import javax.annotation.Nullable;

public record BattleArea(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
   public static final BattleArea EMPTY = new BattleArea(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

   public BattleArea(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
      if (!Double.isNaN(minX) && !Double.isNaN(minY) && !Double.isNaN(minZ) && !Double.isNaN(maxX) && !Double.isNaN(maxY) && !Double.isNaN(maxZ)) {
         this.minX = minX;
         this.minY = minY;
         this.minZ = minZ;
         this.maxX = maxX;
         this.maxY = maxY;
         this.maxZ = maxZ;
      } else {
         throw new IllegalArgumentException("BattleArea bounds must be finite");
      }
   }

   public boolean isSet() {
      return this.maxX > this.minX && this.maxY > this.minY && this.maxZ > this.minZ;
   }

   public boolean isEmpty() {
      return !this.isSet();
   }

   public double centerX() {
      return (this.minX + this.maxX) * 0.5;
   }

   public double centerY() {
      return (this.minY + this.maxY) * 0.5;
   }

   public double centerZ() {
      return (this.minZ + this.maxZ) * 0.5;
   }

   public double sizeX() {
      return this.maxX - this.minX;
   }

   public double sizeY() {
      return this.maxY - this.minY;
   }

   public double sizeZ() {
      return this.maxZ - this.minZ;
   }

   public BattleArea union(BattleArea other) {
      if (other == null || other.isEmpty()) {
         return this;
      } else {
         return this.isEmpty()
            ? other
            : new BattleArea(
               Math.min(this.minX, other.minX),
               Math.min(this.minY, other.minY),
               Math.min(this.minZ, other.minZ),
               Math.max(this.maxX, other.maxX),
               Math.max(this.maxY, other.maxY),
               Math.max(this.maxZ, other.maxZ)
            );
      }
   }

   public boolean contains(double x, double y, double z) {
      return x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
   }

   public boolean contains(double x, double y, double z, @Nullable Polygon2D boundary) {
      return boundary != null
         ? y >= this.minY && y <= this.maxY && boundary.contains(x, z)
         : x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
   }

   public static BattleArea derive(List<double[]> points, double padding) {
      return derive(points, padding, -64.0, 320.0);
   }

   public static BattleArea derive(List<double[]> points, double padding, double fallbackMinY, double fallbackMaxY) {
      if (points != null && !points.isEmpty()) {
         double minX = Double.POSITIVE_INFINITY;
         double minY = Double.POSITIVE_INFINITY;
         double minZ = Double.POSITIVE_INFINITY;
         double maxX = Double.NEGATIVE_INFINITY;
         double maxY = Double.NEGATIVE_INFINITY;
         double maxZ = Double.NEGATIVE_INFINITY;

         for (double[] p : points) {
            if (p != null && p.length >= 3) {
               minX = Math.min(minX, p[0]);
               minY = Math.min(minY, p[1]);
               minZ = Math.min(minZ, p[2]);
               maxX = Math.max(maxX, p[0]);
               maxY = Math.max(maxY, p[1]);
               maxZ = Math.max(maxZ, p[2]);
            }
         }

         if (minX == Double.POSITIVE_INFINITY) {
            return EMPTY;
         }

         double pad = Math.max(0.0, padding);
         return new BattleArea(minX - pad, minY - pad, minZ - pad, maxX + pad, maxY + pad, maxZ + pad);
      } else {
         return EMPTY;
      }
   }
}
