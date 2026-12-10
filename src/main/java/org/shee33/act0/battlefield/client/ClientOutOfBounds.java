package org.shee33.act0.battlefield.client;

public final class ClientOutOfBounds {
   private static final float INTENSITY_FLOOR = 0.35F;
   private static final float FADE_IN_MS = 250.0F;
   private static final float FADE_OUT_MS = 320.0F;
   private static boolean active;
   private static int remainingSeconds;
   private static int totalSeconds;
   private static long changedAtMs;
   private static float lastIntensity;

   private ClientOutOfBounds() {
   }

   public static void update(boolean active, int remainingSeconds, int totalSeconds) {
      if (active != ClientOutOfBounds.active) {
         changedAtMs = System.currentTimeMillis();
      }

      ClientOutOfBounds.active = active;
      ClientOutOfBounds.remainingSeconds = Math.max(0, remainingSeconds);
      ClientOutOfBounds.totalSeconds = Math.max(0, totalSeconds);
      if (active) {
         lastIntensity = targetIntensity();
      }
   }

   public static boolean isActive() {
      return active;
   }

   public static int remainingSeconds() {
      return remainingSeconds;
   }

   public static void clear() {
      active = false;
      remainingSeconds = 0;
      totalSeconds = 0;
      changedAtMs = 0L;
      lastIntensity = 0.0F;
   }

   public static float visibility() {
      float t = elapsedRatio(active ? 250.0F : 320.0F);
      float eased = 1.0F - (float)Math.pow(1.0F - t, 3.0);
      return active ? eased : 1.0F - eased;
   }

   public static float intensity() {
      if (active) {
         return targetIntensity() * visibility();
      } else {
         return lastIntensity <= 0.0F ? 0.0F : lastIntensity * visibility();
      }
   }

   private static float targetIntensity() {
      int total = Math.max(1, totalSeconds);
      float elapsed = 1.0F - (float)Math.min(total, remainingSeconds) / total;
      return 0.35F + 0.65F * elapsed;
   }

   private static float elapsedRatio(float durationMs) {
      return changedAtMs <= 0L ? 1.0F : Math.min(1.0F, (float)(System.currentTimeMillis() - changedAtMs) / durationMs);
   }
}
