package org.shee33.act0.battlefield.client;

public final class ClientDownedFeedback {
   private static final long VIGNETTE_IN_MS = 250L;
   private static final long REVIVE_OUT_MS = 300L;
   private static final long TOAST_HOLD_MS = 2000L;
   private static final long TOAST_TOTAL_MS = 2300L;
   private static boolean downed;
   private static long downedStartedMs;
   private static long revivedStartedMs;
   private static String reviverName = "";

   private ClientDownedFeedback() {
   }

   public static void triggerDowned() {
      downed = true;
      downedStartedMs = System.currentTimeMillis();
      revivedStartedMs = 0L;
   }

   public static void triggerRevived(String reviver) {
      downed = false;
      reviverName = reviver != null ? reviver : "";
      revivedStartedMs = System.currentTimeMillis();
   }

   public static void clear() {
      downed = false;
      downedStartedMs = 0L;
      revivedStartedMs = 0L;
   }

   public static boolean isDowned() {
      return downed;
   }

   public static String reviverName() {
      return reviverName;
   }

   public static float vignetteAlpha() {
      if (downed) {
         long dt = System.currentTimeMillis() - downedStartedMs;
         if (dt >= 250L) {
            return 1.0F;
         }

         float t = (float)dt / 250.0F;
         return 1.0F - (float)Math.pow(1.0 - t, 3.0);
      } else if (revivedStartedMs > 0L) {
         long dt = System.currentTimeMillis() - revivedStartedMs;
         if (dt >= 300L) {
            return 0.0F;
         }

         float t = (float)dt / 300.0F;
         float eased = 1.0F - (float)Math.pow(1.0 - t, 3.0);
         return 1.0F - eased;
      } else {
         return 0.0F;
      }
   }

   public static float revivedToastAlpha() {
      if (revivedStartedMs <= 0L) {
         return 0.0F;
      } else {
         long dt = System.currentTimeMillis() - revivedStartedMs;
         if (dt >= 2300L) {
            return 0.0F;
         } else {
            return dt < 2000L ? 1.0F : 1.0F - (float)(dt - 2000L) / 300.0F;
         }
      }
   }
}
