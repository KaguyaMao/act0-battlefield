package org.shee33.act0.battlefield.client;

import net.minecraft.Util;
import net.minecraft.util.Mth;

final class Tween {
   private Tween() {
   }

   static long now() {
      return Util.m_137550_();
   }

   static float chase(float shown, float real, float factor) {
      return shown + (real - shown) * factor;
   }

   static final class Anim {
      private long startAtMs = -1L;
      private long durationMs = 1L;
      private long delayMs;
      private Tween.Ease ease = Tween.Ease.LINEAR;

      void start(long nowMs, long durationMs, Tween.Ease ease) {
         this.start(nowMs, durationMs, ease, 0L);
      }

      void start(long nowMs, long durationMs, Tween.Ease ease, long delayMs) {
         this.startAtMs = nowMs;
         this.durationMs = Math.max(1L, durationMs);
         this.ease = ease;
         this.delayMs = Math.max(0L, delayMs);
      }

      boolean isRunning() {
         return this.startAtMs >= 0L;
      }

      float rawT(long nowMs) {
         if (this.startAtMs < 0L) {
            return 1.0F;
         }

         long elapsed = nowMs - this.startAtMs - this.delayMs;
         return elapsed <= 0L ? 0.0F : Mth.m_14036_((float)elapsed / (float)this.durationMs, 0.0F, 1.0F);
      }

      float easedT(long nowMs) {
         return this.ease.apply(this.rawT(nowMs));
      }

      boolean isDone(long nowMs) {
         return this.startAtMs >= 0L && this.rawT(nowMs) >= 1.0F;
      }

      long elapsedMs(long nowMs) {
         return this.startAtMs < 0L ? 0L : Math.max(0L, nowMs - this.startAtMs - this.delayMs);
      }

      void reset() {
         this.startAtMs = -1L;
      }
   }

   enum Ease {
      LINEAR,
      OUT_EXPO,
      OUT_BACK,
      OUT_CUBIC,
      IN_OUT_CUBIC,
      IN_CUBIC;

      float apply(float tRaw) {
         float t = Mth.m_14036_(tRaw, 0.0F, 1.0F);

         return switch (this) {
            case LINEAR -> t;
            case OUT_EXPO -> t >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0F * t);
            case OUT_BACK -> {
               float c = 1.70158F;
               float d = c + 1.0F;
               float x = t - 1.0F;
               yield 1.0F + d * x * x * x + c * x * x;
            }
            case OUT_CUBIC -> 1.0F - (float)Math.pow(1.0F - t, 3.0);
            case IN_OUT_CUBIC -> t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
            case IN_CUBIC -> t * t * t;
         };
      }
   }
}
