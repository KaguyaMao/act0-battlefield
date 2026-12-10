package org.shee33.act0.battlefield.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

final class KillPromptRenderer {
   private KillPromptRenderer() {
   }

   static void render(GuiGraphics gg, Font font, long now) {
      if (KillPromptAnimator.visible()) {
         float alpha = KillPromptAnimator.alpha(now);
         if (!(alpha <= 0.02F)) {
            int cx = Math.round(gg.m_280182_() * 0.39F);
            int cy = Math.round(gg.m_280206_() * 0.57F) - Math.round(KillPromptAnimator.exitLiftPx(now));
            int tier = KillPromptAnimator.tier();
            int color = CombatHudMath.tierColor(tier);
            float amp = 0.0F;
            float jitter = 0.0F;
            if (KillPromptAnimator.glitchActive(now)) {
               amp = CombatHudMath.glitchAmplitude(tier);
               long frame = now / 16L;
               boolean flash = Math.floorMod(frame * 2654435761L, 100L) < 45L;
               if (!flash) {
                  amp = 0.0F;
               } else {
                  jitter = ((float)Math.floorMod(frame * 40503L, 200L) / 100.0F - 1.0F) * amp;
               }
            }

            float scale = KillPromptAnimator.scale(now);
            gg.m_280168_().m_85836_();
            gg.m_280168_().m_252880_(cx + jitter, cy, 0.0F);
            gg.m_280168_().m_85841_(scale, scale, 1.0F);
            int y = 0;
            if (KillPromptAnimator.streak() >= 2) {
               String streakText = "连杀 ×" + KillPromptAnimator.streak();
               float ts = KillPromptAnimator.streakTagScale(now);
               gg.m_280168_().m_85836_();
               gg.m_280168_().m_85841_(ts, ts, 1.0F);
               drawCentered(gg, font, streakText, 0, Math.round(y / Math.max(0.01F, ts)), color, alpha, 0.0F);
               gg.m_280168_().m_85849_();
               y += 11;
            }

            String head = "☠ " + KillPromptAnimator.displayScore(now);
            drawCentered(gg, font, head, 0, y, color, alpha, amp);
            y += 12;
            String name = KillPromptAnimator.displayName(now, now / 40L);
            drawCentered(gg, font, name, 0, y, -30080, alpha, amp);
            y += 11;
            StringBuilder tags = new StringBuilder();
            tags.append("击杀");
            if (KillPromptAnimator.streak() >= 3) {
               tags.append("  压制敌人");
            }

            drawCentered(gg, font, tags.toString(), 0, y, -1, alpha * 0.85F, 0.0F);
            gg.m_280168_().m_85849_();
         }
      }
   }

   private static void drawCentered(GuiGraphics gg, Font font, String text, int cx, int y, int color, float alpha, float amp) {
      int half = font.m_92895_(text) / 2;
      if (amp > 0.0F) {
         gg.m_280056_(font, text, cx - half + Math.round(amp), y, withAlpha(-50086, alpha * 0.75F), false);
         gg.m_280056_(font, text, cx - half - Math.round(amp), y, withAlpha(-12788481, alpha * 0.75F), false);
      }

      gg.m_280056_(font, text, cx - half, y, withAlpha(color, alpha), false);
   }

   private static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha)))));
      return color & 16777215 | a << 24;
   }
}
