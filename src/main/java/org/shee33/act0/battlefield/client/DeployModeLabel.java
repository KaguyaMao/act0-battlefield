package org.shee33.act0.battlefield.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.shee33.act0.battlefield.network.DeployStatusDto;

public final class DeployModeLabel {
   private static final long MODE_DURATION_MS = 280L;
   private static final long MAP_DELAY_MS = 80L;
   private static final long MAP_DURATION_MS = 280L;
   private static final int MASK_WIDTH = 140;
   private static final int MODE_COLOR = -1;
   private static final int MAP_COLOR = -1712787982;
   private static long openedAtMs = -1L;

   private DeployModeLabel() {
   }

   public static void onOpened() {
      openedAtMs = Tween.now();
   }

   public static void onClosed() {
      openedAtMs = -1L;
   }

   public static void render(GuiGraphics gg, Font font, DeployStatusDto st, int x, int y) {
      if (st != null) {
         String mode = st.modeName();
         if (!mode.isBlank()) {
            long now = Tween.now();
            int lineH = 9 + 2;
            float modeT = openedAtMs < 0L ? 1.0F : slideInProgress(now, openedAtMs, 0L, 280L);
            drawMaskedLine(gg, font, mode, x, y, lineH, modeT, -1);
            String map = st.mapName();
            if (!map.isBlank()) {
               float mapT = openedAtMs < 0L ? 1.0F : slideInProgress(now, openedAtMs, 80L, 280L);
               drawMaskedLine(gg, font, map, x, y + lineH, lineH, mapT, -1712787982);
            }
         }
      }
   }

   static float slideInProgress(long nowMs, long openedAtMs, long delayMs, long durationMs) {
      float raw = (float)(nowMs - openedAtMs - delayMs) / (float)durationMs;
      return Tween.Ease.OUT_EXPO.apply(Mth.clamp(raw, 0.0F, 1.0F));
   }

   private static void drawMaskedLine(GuiGraphics gg, Font font, String text, int x, int y, int lineH, float t, int color) {
      if (!(t <= 0.0F)) {
         gg.enableScissor(x, y, x + 140, y + lineH);
         int ty = y + Math.round(lineH * (1.0F - t));
         gg.drawString(font, text, x, ty, withAlpha(color, t), false);
         gg.disableScissor();
      }
   }

   private static int withAlpha(int argb, float alphaMul) {
      int baseA = argb >>> 24 & 0xFF;
      int a = Math.round(baseA * Mth.clamp(alphaMul, 0.0F, 1.0F));
      return argb & 16777215 | a << 24;
   }
}
