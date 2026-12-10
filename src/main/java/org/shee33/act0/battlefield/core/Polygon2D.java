package org.shee33.act0.battlefield.core;

import java.util.ArrayList;
import java.util.List;

public final class Polygon2D {
   private final double[] xs;
   private final double[] zs;
   private final double minX;
   private final double maxX;
   private final double minZ;
   private final double maxZ;

   private Polygon2D(double[] xs, double[] zs) {
      this.xs = xs;
      this.zs = zs;
      double mnx = Double.MAX_VALUE;
      double mxx = -Double.MAX_VALUE;
      double mnz = Double.MAX_VALUE;
      double mxz = -Double.MAX_VALUE;

      for (int i = 0; i < xs.length; i++) {
         mnx = Math.min(mnx, xs[i]);
         mxx = Math.max(mxx, xs[i]);
         mnz = Math.min(mnz, zs[i]);
         mxz = Math.max(mxz, zs[i]);
      }

      this.minX = mnx;
      this.maxX = mxx;
      this.minZ = mnz;
      this.maxZ = mxz;
   }

   public static Polygon2D of(List<double[]> vertices) {
      if (vertices != null && vertices.size() >= 3) {
         double[] xs = new double[vertices.size()];
         double[] zs = new double[vertices.size()];

         for (int i = 0; i < vertices.size(); i++) {
            double[] v = vertices.get(i);
            xs[i] = v[0];
            zs[i] = v[1];
         }

         return new Polygon2D(xs, zs);
      } else {
         return null;
      }
   }

   public int size() {
      return this.xs.length;
   }

   public double x(int i) {
      return this.xs[i];
   }

   public double z(int i) {
      return this.zs[i];
   }

   public double minX() {
      return this.minX;
   }

   public double maxX() {
      return this.maxX;
   }

   public double minZ() {
      return this.minZ;
   }

   public double maxZ() {
      return this.maxZ;
   }

   public boolean contains(double px, double pz) {
      if (!(px < this.minX) && !(px > this.maxX) && !(pz < this.minZ) && !(pz > this.maxZ)) {
         boolean inside = false;
         int i = 0;

         for (int j = this.xs.length - 1; i < this.xs.length; j = i++) {
            double xi = this.xs[i];
            double zi = this.zs[i];
            double xj = this.xs[j];
            double zj = this.zs[j];
            boolean straddle = zi > pz != zj > pz;
            if (straddle && px < (xj - xi) * (pz - zi) / (zj - zi) + xi) {
               inside = !inside;
            }
         }

         return inside;
      } else {
         return false;
      }
   }

   public int[] triangulate() {
      int n = this.xs.length;
      if (n < 3) {
         return new int[0];
      }

      if (n == 3) {
         return new int[]{0, 1, 2};
      }

      int[] idx = new int[n];
      int i = 0;

      while (i < n) {
         idx[i] = i++;
      }

      if (this.signedArea2x() < 0.0) {
         for (int ix = 0; ix < n / 2; ix++) {
            int t = idx[ix];
            idx[ix] = idx[n - 1 - ix];
            idx[n - 1 - ix] = t;
         }
      }

      List<Integer> out = new ArrayList<>(n * 3);
      int count = n;
      int guard = 0;

      label57:
      while (count > 3 && guard++ <= n * n) {
         boolean clipped = false;
         int ix = 0;

         while (true) {
            if (ix < count) {
               int ip = idx[(ix - 1 + count) % count];
               int ic = idx[ix];
               int in = idx[(ix + 1) % count];
               if (!this.isEar(ip, ic, in, idx, count)) {
                  ix++;
                  continue;
               }

               out.add(ip);
               out.add(ic);
               out.add(in);
               System.arraycopy(idx, ix + 1, idx, ix, count - ix - 1);
               count--;
               clipped = true;
            }

            if (!clipped) {
               break label57;
            }
            break;
         }
      }

      if (count == 3) {
         out.add(idx[0]);
         out.add(idx[1]);
         out.add(idx[2]);
      }

      int[] result = new int[out.size()];

      for (int ix = 0; ix < result.length; ix++) {
         result[ix] = out.get(ix);
      }

      return result;
   }

   private double signedArea2x() {
      double sum = 0.0;
      int i = 0;

      for (int j = this.xs.length - 1; i < this.xs.length; j = i++) {
         sum += this.xs[j] * this.zs[i] - this.xs[i] * this.zs[j];
      }

      return sum;
   }

   private boolean isEar(int ip, int ic, int in, int[] idx, int count) {
      double ax = this.xs[ip];
      double az = this.zs[ip];
      double bx = this.xs[ic];
      double bz = this.zs[ic];
      double cx = this.xs[in];
      double cz = this.zs[in];
      double cross = (bx - ax) * (cz - az) - (bz - az) * (cx - ax);
      if (cross <= 0.0) {
         return false;
      }

      for (int k = 0; k < count; k++) {
         int iv = idx[k];
         if (iv != ip && iv != ic && iv != in && pointInTriangle(this.xs[iv], this.zs[iv], ax, az, bx, bz, cx, cz)) {
            return false;
         }
      }

      return true;
   }

   private static boolean pointInTriangle(double px, double pz, double ax, double az, double bx, double bz, double cx, double cz) {
      double d1 = sign(px, pz, ax, az, bx, bz);
      double d2 = sign(px, pz, bx, bz, cx, cz);
      double d3 = sign(px, pz, cx, cz, ax, az);
      boolean hasNeg = d1 < 0.0 || d2 < 0.0 || d3 < 0.0;
      boolean hasPos = d1 > 0.0 || d2 > 0.0 || d3 > 0.0;
      return !hasNeg || !hasPos;
   }

   private static double sign(double px, double pz, double ax, double az, double bx, double bz) {
      return (px - bx) * (az - bz) - (ax - bx) * (pz - bz);
   }
}
