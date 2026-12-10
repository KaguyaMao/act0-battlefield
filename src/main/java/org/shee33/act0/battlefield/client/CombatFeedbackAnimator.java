package org.shee33.act0.battlefield.client;

final class CombatFeedbackAnimator {
   private static final long HITMARK_MS = 310L;
   private static final long VIGNETTE_MS = 420L;
   private static final long SHAKE_MS = 200L;
   private static long hitmarkStartMs = -1L;
   private static boolean hitmarkKill;
   private static long hurtStartMs = -1L;
   private static float shakeSeedX;
   private static float shakeSeedY;
   private static long lastHitmarkSourceMs;
   private static final float[] NO_SHAKE = new float[]{0.0F, 0.0F};

   private CombatFeedbackAnimator() {
   }

   static void clear() {
      hitmarkStartMs = -1L;
      hurtStartMs = -1L;
      lastHitmarkSourceMs = 0L;
   }

   static void onSelfHurt(long now) {
      hurtStartMs = now;
      shakeSeedX = (float)(Math.random() * 4.0 - 2.0);
      shakeSeedY = (float)(Math.random() * 3.0 - 1.5);
   }

   static void pollHitFeedback(long now) {
      long src = ClientHitFeedback.startedMs();
      if (src > 0L && src != lastHitmarkSourceMs && ClientHitFeedback.active()) {
         lastHitmarkSourceMs = src;
         hitmarkStartMs = now;
         hitmarkKill = ClientHitFeedback.isKill();
      }
   }

   static float hitmarkAlpha(long now) {
      if (hitmarkStartMs < 0L) {
         return 0.0F;
      }

      float t = clamp01((float)(now - hitmarkStartMs) / 310.0F);
      return 1.0F - Tween.Ease.IN_CUBIC.apply(t);
   }

   static float hitmarkScale(long now) {
      if (hitmarkStartMs < 0L) {
         return 1.0F;
      }

      float t = clamp01((float)(now - hitmarkStartMs) / 90.0F);
      return 1.0F + 0.25F * Tween.Ease.OUT_CUBIC.apply(t);
   }

   static boolean hitmarkIsKill() {
      return hitmarkKill;
   }

   static float vignetteAlpha(long now, int selfHpPct, boolean downed) {
      float base = CombatHudMath.vignetteBase(selfHpPct, downed);
      if (hurtStartMs < 0L) {
         return base;
      }

      float t = clamp01((float)(now - hurtStartMs) / 420.0F);
      return Math.max(base, 0.4F * (1.0F - Tween.Ease.OUT_CUBIC.apply(t)));
   }

   static float[] shakeOffset(long now) {
      if (hurtStartMs < 0L) {
         return NO_SHAKE;
      }

      float t = clamp01((float)(now - hurtStartMs) / 200.0F);
      if (t >= 1.0F) {
         return NO_SHAKE;
      }

      float decay = 1.0F - Tween.Ease.OUT_CUBIC.apply(t);
      return new float[]{shakeSeedX * decay, shakeSeedY * decay};
   }

   private static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }
}
