package org.shee33.act0.battlefield.core;

public final class PauseMenuAnim {
   public static final int OVERLAY_IN_MS = 220;
   public static final int TAG_DELAY_MS = 80;
   public static final int TAG_IN_MS = 280;
   public static final int ITEM_DELAY_MS = 140;
   public static final int ITEM_STAGGER_MS = 55;
   public static final int ITEM_IN_MS = 260;
   public static final int PANEL_DELAY_MS = 260;
   public static final int PANEL_IN_MS = 300;
   public static final int INDICATOR_DELAY_MS = 400;
   public static final int INDICATOR_IN_MS = 200;
   public static final int CLOSE_ITEM_STAGGER_MS = 22;
   public static final int CLOSE_ITEM_MS = 150;
   public static final int CLOSE_FADE_MS = 180;
   public static final int CLOSE_OVERLAY_DELAY_MS = 120;
   public static final int CLOSE_OVERLAY_MS = 220;
   public static final int ITEM_SLIDE_PX = -24;
   public static final int CLOSE_ITEM_SLIDE_PX = -14;
   public static final int TAG_SLIDE_PX = -10;
   public static final int PANEL_SLIDE_PX = 20;
   public static final int INDICATOR_SLIDE_MS = 220;
   public static final float INDICATOR_STRETCH = 0.6F;
   public static final int HOLD_CONFIRM_MS = 800;
   public static final int HOLD_RELEASE_MS = 180;
   public static final int SUB_IN_MS = 300;
   public static final int SUB_OUT_MS = 240;
   public static final float SUB_PANEL_DIM = 0.25F;
   public static final int SUB_PANEL_SHIFT_PX = -14;
   public static final int SUB_ROW_STAGGER_MS = 45;
   public static final int SUB_ROW_IN_MS = 240;
   public static final int TOAST_IN_MS = 220;
   public static final int TOAST_HOLD_MS = 1400;
   public static final int TOAST_OUT_MS = 300;

   private PauseMenuAnim() {
   }

   public static float outCubic(float t) {
      float c = clamp01(t);
      float inv = 1.0F - c;
      return 1.0F - inv * inv * inv;
   }

   public static float inCubic(float t) {
      float c = clamp01(t);
      return c * c * c;
   }

   public static float outExpo(float t) {
      float c = clamp01(t);
      return c >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0 * c);
   }

   public static float outBack(float t) {
      float c = clamp01(t);
      float k = 1.70158F;
      float d = k + 1.0F;
      float p = c - 1.0F;
      return 1.0F + d * p * p * p + k * p * p;
   }

   public static float clamp01(float t) {
      return t < 0.0F ? 0.0F : Math.min(1.0F, t);
   }

   public static float progress(long elapsedMs, int delayMs, int durationMs) {
      if (durationMs <= 0) {
         return elapsedMs >= delayMs ? 1.0F : 0.0F;
      } else {
         long local = elapsedMs - delayMs;
         if (local <= 0L) {
            return 0.0F;
         } else {
            return local >= durationMs ? 1.0F : (float)local / durationMs;
         }
      }
   }

   public static float itemOpenProgress(long elapsedMs, int index) {
      return outCubic(progress(elapsedMs, 140 + index * 55, 260));
   }

   public static float itemCloseProgress(long elapsedMs, int index) {
      return inCubic(progress(elapsedMs, index * 22, 150));
   }

   public static int closeTotalMs(int itemCount) {
      int items = Math.max(0, itemCount - 1) * 22 + 150;
      int overlay = 340;
      return Math.max(items, overlay);
   }

   public static float indicatorStretch(float slideProgress) {
      return 1.0F + 0.6F * (float)Math.sin(clamp01(slideProgress) * Math.PI);
   }

   public static float holdFill(long heldMs, float releasedAt, long sinceRelease) {
      if (releasedAt < 0.0F) {
         return clamp01((float)heldMs / 800.0F);
      }

      float back = clamp01((float)sinceRelease / 180.0F);
      return releasedAt * (1.0F - outCubic(back));
   }

   public static boolean holdCompleted(long heldMs) {
      return heldMs >= 800L;
   }

   public static float toastAlpha(long elapsedMs) {
      if (elapsedMs < 0L) {
         return 0.0F;
      } else if (elapsedMs < 220L) {
         return outCubic((float)elapsedMs / 220.0F);
      } else {
         long afterHold = elapsedMs - 220L - 1400L;
         if (afterHold <= 0L) {
            return 1.0F;
         } else {
            return afterHold >= 300L ? 0.0F : 1.0F - inCubic((float)afterHold / 300.0F);
         }
      }
   }

   public static float overlayAlphaAt(float xRatio) {
      float x = clamp01(xRatio);
      return x <= 0.45F ? 0.92F + -0.100000024F * (x / 0.45F) : 0.82F + -0.26999998F * ((x - 0.45F) / 0.55F);
   }
}
