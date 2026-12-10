package org.shee33.act0.battlefield.client;

public final class ClientDeployFx {
   private static final long FADE_MS = 300L;
   private static final long TOAST_IN_MS = 150L;
   private static final long TOAST_HOLD_MS = 900L;
   private static final long TOAST_OUT_MS = 300L;
   private static final long TOAST_TOTAL_MS = 1350L;
   private static long startedMs;
   private static String label = "";

   private ClientDeployFx() {
   }

   public static void trigger(String pointLabel) {
      ClientMinimapEvents.playIntro();
      startedMs = System.currentTimeMillis();
      label = pointLabel != null ? pointLabel : "";
   }

   static void reset() {
      startedMs = 0L;
      label = "";
   }

   public static String label() {
      return label;
   }

   public static int fadeAlpha() {
      if (startedMs <= 0L) {
         return 0;
      }

      long dt = System.currentTimeMillis() - startedMs;
      if (dt >= 300L) {
         return 0;
      }

      float t = (float)dt / 300.0F;
      float eased = 1.0F - (float)Math.pow(1.0 - t, 3.0);
      return Math.round(255.0F * (1.0F - eased));
   }

   public static float toastAlpha() {
      if (startedMs <= 0L) {
         return 0.0F;
      } else {
         long dt = System.currentTimeMillis() - startedMs;
         if (dt >= 1350L) {
            return 0.0F;
         } else if (dt < 150L) {
            return (float)dt / 150.0F;
         } else {
            return dt < 1050L ? 1.0F : 1.0F - (float)(dt - 150L - 900L) / 300.0F;
         }
      }
   }
}
