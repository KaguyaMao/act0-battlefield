package org.shee33.act0.battlefield.client;

import java.util.function.LongToDoubleFunction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class DeployConfirmFx {
   private static final int FLASH_COLOR = -1510657;
   private static final int TEXT_COLOR = -15460323;
   private static final long FLASH_IN_DELAY_MS = 600L;
   private static final long FLASH_IN_DURATION_MS = 400L;
   private static final float FLASH_MAX_ALPHA = 0.95F;
   private static final long TEXT_DELAY_MS = 1000L;
   private static final long TEXT_FADE_IN_MS = 120L;
   private static final long FADE_OUT_MS = 220L;
   private static final long MAX_WAIT_FOR_LANDING_MS = 1600L;
   private static long triggeredAtMs = -1L;
   private static long landedAtMs = -1L;

   private DeployConfirmFx() {
   }

   public static void trigger() {
      triggeredAtMs = Tween.now();
      landedAtMs = -1L;
   }

   static void reset() {
      triggeredAtMs = -1L;
      landedAtMs = -1L;
   }

   public static void onLanded() {
      if (triggeredAtMs >= 0L && landedAtMs < 0L) {
         landedAtMs = Tween.now();
      }
   }

   public static boolean isActive() {
      if (triggeredAtMs < 0L) {
         return false;
      } else {
         long now = Tween.now();
         long sinceLanded = effectiveSinceLandedMs(now);
         if (sinceLanded >= 220L) {
            triggeredAtMs = -1L;
            landedAtMs = -1L;
            return false;
         } else {
            return true;
         }
      }
   }

   public static void render(GuiGraphics gg, Font font) {
      if (isActive()) {
         long now = Tween.now();
         long sinceTrigger = now - triggeredAtMs;
         long sinceLanded = effectiveSinceLandedMs(now);
         float flash = flashAlpha(sinceTrigger, sinceLanded);
         if (flash > 0.003F) {
            gg.m_280509_(0, 0, gg.m_280182_(), gg.m_280206_(), withAlpha(-1510657, flash));
         }

         float text = textAlpha(sinceTrigger, sinceLanded);
         if (text > 0.01F) {
            drawSpacedCentered(gg, font, "正在部署", gg.m_280182_() / 2, gg.m_280206_() / 2 - 4, withAlpha(-15460323, text), 1.6F, 6);
         }
      }
   }

   private static long effectiveSinceLandedMs(long now) {
      if (landedAtMs >= 0L) {
         return now - landedAtMs;
      }

      long sinceTrigger = now - triggeredAtMs;
      return sinceTrigger >= 1600L ? sinceTrigger - 1600L : -1L;
   }

   static float flashAlpha(long sinceTriggerMs, long sinceLandedMs) {
      return fadeCombine(sinceTriggerMs, sinceLandedMs, DeployConfirmFx::rawFlashAlpha);
   }

   static float textAlpha(long sinceTriggerMs, long sinceLandedMs) {
      return fadeCombine(sinceTriggerMs, sinceLandedMs, DeployConfirmFx::rawTextAlpha);
   }

   private static float fadeCombine(long sinceTriggerMs, long sinceLandedMs, LongToDoubleFunction rawFn) {
      if (sinceLandedMs < 0L) {
         return (float)rawFn.applyAsDouble(sinceTriggerMs);
      }

      if (sinceLandedMs >= 220L) {
         return 0.0F;
      }

      float alphaAtLanding = (float)rawFn.applyAsDouble(sinceTriggerMs - sinceLandedMs);
      float outT = Tween.Ease.IN_CUBIC.apply((float)sinceLandedMs / 220.0F);
      return alphaAtLanding * (1.0F - outT);
   }

   private static double rawFlashAlpha(long elapsedMs) {
      if (elapsedMs < 600L) {
         return 0.0;
      }

      float t = Math.min(1.0F, (float)(elapsedMs - 600L) / 400.0F);
      return Tween.Ease.OUT_CUBIC.apply(t) * 0.95F;
   }

   private static double rawTextAlpha(long elapsedMs) {
      if (elapsedMs < 1000L) {
         return 0.0;
      }

      float t = Math.min(1.0F, (float)(elapsedMs - 1000L) / 120.0F);
      return Tween.Ease.OUT_CUBIC.apply(t);
   }

   private static void drawSpacedCentered(GuiGraphics gg, Font font, String text, int centerX, int y, int color, float scale, int spacingPx) {
      float totalW = 0.0F;

      for (int i = 0; i < text.length(); i++) {
         totalW += font.m_92895_(String.valueOf(text.charAt(i))) * scale;
         if (i < text.length() - 1) {
            totalW += spacingPx * scale;
         }
      }

      gg.m_280168_().m_85836_();
      gg.m_280168_().m_252880_(centerX - totalW / 2.0F, y, 0.0F);
      gg.m_280168_().m_85841_(scale, scale, 1.0F);
      float cx = 0.0F;

      for (int i = 0; i < text.length(); i++) {
         String s = String.valueOf(text.charAt(i));
         gg.m_280056_(font, s, Math.round(cx), 0, color, false);
         cx += font.m_92895_(s) + spacingPx;
      }

      gg.m_280168_().m_85849_();
   }

   private static int withAlpha(int argb, float alphaMul) {
      int baseA = argb >>> 24 & 0xFF;
      int a = Math.round(baseA * Mth.m_14036_(alphaMul, 0.0F, 1.0F));
      return argb & 16777215 | a << 24;
   }
}
