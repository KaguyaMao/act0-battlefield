package org.shee33.act0.battlefield.core;

public final class HoldFade {
   public static final int DURATION_MS = 180;

   private HoldFade() {
   }

   public static float eased(float from, float target, long elapsedMs, int durationMs) {
      if (durationMs <= 0 || elapsedMs >= durationMs) {
         return target;
      } else {
         return elapsedMs <= 0L ? from : from + (target - from) * easeOutCubic((float)elapsedMs / durationMs);
      }
   }

   public static float easeOutCubic(float t) {
      float c = t < 0.0F ? 0.0F : Math.min(1.0F, t);
      float inv = 1.0F - c;
      return 1.0F - inv * inv * inv;
   }
}
