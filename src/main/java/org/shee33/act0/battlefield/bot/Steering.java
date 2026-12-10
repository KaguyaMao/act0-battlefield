package org.shee33.act0.battlefield.bot;

public final class Steering {
   private Steering() {
   }

   public static float wrapDegrees(float degrees) {
      float d = degrees % 360.0F;
      if (d >= 180.0F) {
         d -= 360.0F;
      }

      if (d < -180.0F) {
         d += 360.0F;
      }

      return d;
   }

   public static float yawToward(double dx, double dz) {
      return wrapDegrees((float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
   }

   public static float pitchToward(double dy, double horizontalDist) {
      if (horizontalDist <= 0.0) {
         return dy > 0.0 ? -90.0F : (dy < 0.0 ? 90.0F : 0.0F);
      }

      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDist)));
      return Math.max(-90.0F, Math.min(90.0F, pitch));
   }

   public static float turnToward(float current, float target, float maxDelta) {
      if (maxDelta <= 0.0F) {
         return wrapDegrees(current);
      }

      float diff = wrapDegrees(target - current);
      float step = Math.max(-maxDelta, Math.min(maxDelta, diff));
      return wrapDegrees(current + step);
   }

   public static float angleBetween(float from, float to) {
      return Math.abs(wrapDegrees(to - from));
   }

   public static Steering.MoveInput moveInput(double dirX, double dirZ, float bodyYaw) {
      double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
      if (length <= 1.0E-6) {
         return Steering.MoveInput.ZERO;
      }

      double nx = dirX / length;
      double nz = dirZ / length;
      double rad = Math.toRadians(bodyYaw);
      double sin = Math.sin(rad);
      double cos = Math.cos(rad);
      float strafe = (float)(cos * nx + sin * nz);
      float forward = (float)(-sin * nx + cos * nz);
      return new Steering.MoveInput(forward, strafe);
   }

   public record MoveInput(float forward, float strafe) {
      public static final Steering.MoveInput ZERO = new Steering.MoveInput(0.0F, 0.0F);
   }
}
