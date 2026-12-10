package org.shee33.act0.battlefield.client;

public final class ClientMatchStartFx {
   private static final long FADE_IN_MS = 350L;
   private static final long HOLD_MS = 300L;
   private static final long FADE_OUT_MS = 350L;
   private static final long HOLD_END_MS = 650L;
   private static final long TOTAL_MS = 1000L;
   private static long startedMs;

   private ClientMatchStartFx() {
   }

   public static void trigger() {
      startedMs = System.currentTimeMillis();
   }

   static void reset() {
      startedMs = 0L;
   }

   public static int fadeAlpha() {
      return startedMs <= 0L ? 0 : computeAlpha(System.currentTimeMillis() - startedMs);
   }

   static int computeAlpha(long elapsedMs) {
      if (elapsedMs < 0L) {
         return 0;
      }

      if (elapsedMs < 350L) {
         float t = (float)elapsedMs / 350.0F;
         float eased = t * t * t;
         return Math.round(255.0F * eased);
      }

      if (elapsedMs < 650L) {
         return 255;
      }

      if (elapsedMs >= 1000L) {
         return 0;
      }

      float t = (float)(elapsedMs - 650L) / 350.0F;
      float eased = 1.0F - (float)Math.pow(1.0 - t, 3.0);
      return Math.round(255.0F * (1.0F - eased));
   }
}
