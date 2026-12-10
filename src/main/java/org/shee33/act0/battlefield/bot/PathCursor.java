package org.shee33.act0.battlefield.bot;

public final class PathCursor {
   public static final double PROGRESS_EPSILON = 1.0E-4;
   public static final double VERTICAL_TOLERANCE = 1.5;
   private final double[] xs;
   private final double[] ys;
   private final double[] zs;
   private final double arriveRadius;
   private final boolean reachesGoal;
   private int index;
   private int ticksWithoutProgress;
   private double lastDistanceSq = Double.MAX_VALUE;

   public PathCursor(double[] xs, double[] ys, double[] zs, double arriveRadius, boolean reachesGoal) {
      if (xs.length != ys.length || ys.length != zs.length) {
         throw new IllegalArgumentException("节点三轴数组长度必须一致");
      }

      if (arriveRadius <= 0.0) {
         throw new IllegalArgumentException("arriveRadius must be > 0, got " + arriveRadius);
      }

      this.xs = (double[])xs.clone();
      this.ys = (double[])ys.clone();
      this.zs = (double[])zs.clone();
      this.arriveRadius = arriveRadius;
      this.reachesGoal = reachesGoal;
   }

   public boolean advance(double x, double y, double z) {
      if (this.isFinished()) {
         return true;
      }

      int reached = -1;

      for (int i = this.index; i < this.xs.length; i++) {
         if (this.withinArrival(i, x, y, z)) {
            reached = i;
         }
      }

      if (reached >= 0) {
         this.index = reached + 1;
         this.resetProgress();
         return this.isFinished();
      }

      double distSq = this.horizontalDistanceSq(this.index, x, z);
      if (distSq < this.lastDistanceSq - 1.0E-4) {
         this.lastDistanceSq = distSq;
         this.ticksWithoutProgress = 0;
      } else {
         this.ticksWithoutProgress++;
      }

      return false;
   }

   public int ticksWithoutProgress() {
      return this.ticksWithoutProgress;
   }

   public void resetProgress() {
      this.ticksWithoutProgress = 0;
      this.lastDistanceSq = Double.MAX_VALUE;
   }

   public void stepBack() {
      if (this.index > 0) {
         this.index--;
      }

      this.resetProgress();
   }

   public boolean isFinished() {
      return this.index >= this.xs.length;
   }

   public double targetX() {
      return this.xs[this.clampedIndex()];
   }

   public double targetY() {
      return this.ys[this.clampedIndex()];
   }

   public double targetZ() {
      return this.zs[this.clampedIndex()];
   }

   public int index() {
      return this.index;
   }

   public int nodeCount() {
      return this.xs.length;
   }

   public boolean reachesGoal() {
      return this.reachesGoal;
   }

   private int clampedIndex() {
      return Math.min(this.index, this.xs.length - 1);
   }

   private boolean withinArrival(int i, double x, double y, double z) {
      return Math.abs(this.ys[i] - y) <= 1.5 && this.horizontalDistanceSq(i, x, z) <= this.arriveRadius * this.arriveRadius;
   }

   private double horizontalDistanceSq(int i, double x, double z) {
      double dx = this.xs[i] - x;
      double dz = this.zs[i] - z;
      return dx * dx + dz * dz;
   }
}
