package org.shee33.act0.battlefield.core;

public final class OverheadViewMath {
   public static final float NORTH_UP_YAW = 180.0F;
   public static final float STRAIGHT_DOWN_PITCH = 90.0F;

   private OverheadViewMath() {
   }

   public static double[] screenUpDirection(float yawDeg) {
      double yaw = Math.toRadians(yawDeg);
      return new double[]{-Math.sin(yaw), Math.cos(yaw)};
   }

   public static double[] screenRightDirection(float yawDeg) {
      double yaw = Math.toRadians(yawDeg);
      return new double[]{-Math.cos(yaw), -Math.sin(yaw)};
   }

   public static boolean matchesNorthUpEastRight(float yawDeg) {
      double[] up = screenUpDirection(yawDeg);
      double[] right = screenRightDirection(yawDeg);
      return up[1] < -0.999 && Math.abs(up[0]) < 1.0E-6 && right[0] > 0.999 && Math.abs(right[1]) < 1.0E-6;
   }
}
