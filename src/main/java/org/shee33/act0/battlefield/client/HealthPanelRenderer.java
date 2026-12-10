package org.shee33.act0.battlefield.client;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.network.SquadMateHudDto;

final class HealthPanelRenderer {
   private static final int ROW_H = 13;
   private static final int SELF_ROW_H = 17;
   private static final int ICON = 9;
   private static final int SELF_ICON = 11;
   private static final int MATE_BAR_H = 2;
   private static final int SELF_BAR_H = 4;
   private static final int BAR_INDENT = 13;
   private static final int MATE_BAR_W = 56;
   private static final int SELF_BAR_W = 84;
   private static final int MAX_MATE_ROWS = CombatHudMath.maxMateRows(84, 13, 17);

   private HealthPanelRenderer() {
   }

   static int render(GuiGraphics gg, Font font, List<SquadMateHudDto> squad, int selfHpPct, int leftX, int bottomY, int maxRightX, long now) {
      List<SquadMateHudDto> mates = new ArrayList<>();
      SquadMateHudDto self = null;

      for (SquadMateHudDto m : squad) {
         if (m.self()) {
            self = m;
         } else {
            mates.add(m);
         }
      }

      int mateBarW = CombatHudMath.squadBarWidth(leftX, maxRightX, 13, 56);
      int selfBarW = CombatHudMath.squadBarWidth(leftX, maxRightX, 13, 84);
      if (mates.size() > MAX_MATE_ROWS) {
         mates = mates.subList(0, MAX_MATE_ROWS);
      }

      Set<String> present = new HashSet<>();
      int totalH = mates.size() * 13 + (self != null ? 17 : 0);
      int y = bottomY - totalH;
      int row = 0;

      for (SquadMateHudDto m : mates) {
         present.add(m.name());
         HealthPanelAnimator.MemberState st = HealthPanelAnimator.feed(m.name(), m.healthPct(), m.downed(), now);
         drawRow(gg, font, m, st, leftX, y, mateBarW, 9, 2, false, now, row);
         y += 13;
         row++;
      }

      if (self != null) {
         present.add(self.name());
         HealthPanelAnimator.MemberState st = HealthPanelAnimator.feed(self.name(), selfHpPct, self.downed(), now);
         drawRow(gg, font, self, st, leftX, y, selfBarW, 11, 4, true, now, row);
      }

      HealthPanelAnimator.retainOnly(present);
      return leftX + 13 + Math.max(mateBarW, selfBarW);
   }

   private static void drawRow(
      GuiGraphics gg,
      Font font,
      SquadMateHudDto m,
      HealthPanelAnimator.MemberState st,
      int x,
      int y,
      int barW,
      int iconSize,
      int barH,
      boolean self,
      long now,
      int rowIndex
   ) {
      float intro = HealthPanelAnimator.rowIntroProgress(rowIndex, now);
      if (!(intro <= 0.01F)) {
         gg.pose().pushPose();
         gg.pose().translate(-14.0F * (1.0F - intro), 0.0F, 0.0F);
         boolean dead = !m.alive() && !m.downed();
         if (dead) {
            intro *= 0.38F;
         }

         int rowH = self ? 17 : 13;
         float hurt = HealthPanelAnimator.hurtFlashAlpha(st, now);
         float revive = HealthPanelAnimator.reviveFlashAlpha(st, now);
         if (hurt > 0.001F) {
            gg.fill(x - 2, y - 1, x + 13 + barW + 2, y + rowH - 2, withAlpha(-38306, hurt * intro));
         }

         if (revive > 0.001F) {
            gg.fill(x - 2, y - 1, x + 13 + barW + 2, y + rowH - 2, withAlpha(-9510274, revive * intro));
         }

         boolean downed = m.downed();
         float iconPulse = downed ? CombatHudMath.downedIconPulse(now) : 1.0F;
         int iconColor = downed ? -38306 : -9510274;
         String glyph = downed ? "✚" : (m.isSquadLeader() ? "★" : "●");
         float iconProgress = HealthPanelAnimator.downedIconProgress(st, now);
         gg.pose().pushPose();
         float icx = x + iconSize / 2.0F;
         float icy = y + iconSize / 2.0F;
         gg.pose().translate(icx, icy, 0.0F);
         if (downed && iconProgress < 1.0F) {
            gg.pose().mulPose(Axis.ZP.rotationDegrees(90.0F * (1.0F - iconProgress)));
         }

         gg.pose().translate(-icx, -icy, 0.0F);
         gg.drawString(font, glyph, Math.round(icx - font.width(glyph) / 2.0F), Math.round(icy - 4.0F), withAlpha(iconColor, intro * iconPulse), false);
         gg.pose().popPose();
         String name = self ? "你" : m.name();
         int nameColor = downed ? -1511950 : -1511950;
         float nameAlpha = (downed ? 0.45F : (self ? 0.95F : 0.85F)) * intro;
         gg.drawString(font, name, x + 13, y + 1, withAlpha(nameColor, nameAlpha), false);
         int textRight = x + 13 + font.width(name) + 4;
         if (self) {
            String hpText = String.valueOf(Math.round(HealthPanelAnimator.fillPct(st, now)));
            gg.drawString(font, hpText, textRight, y + 1, withAlpha(CombatHudMath.healthColor(st.shownPct), intro), false);
            textRight += font.width(hpText) + 4;
         }

         if (downed) {
            String tag = "倒地";
            gg.drawString(font, tag, textRight, y + 1, withAlpha(-38306, intro * CombatHudMath.downedTagPulse(now)), false);
         } else if (dead) {
            gg.drawString(font, "阵亡", textRight, y + 1, withAlpha(-38306, intro), false);
         }

         drawBar(gg, st, m, x + 13, y + (self ? 11 : 9), barW, barH, dead, intro, now);
         gg.pose().popPose();
      }
   }

   private static void drawBar(
      GuiGraphics gg, HealthPanelAnimator.MemberState st, SquadMateHudDto m, int x, int y, int w, int h, boolean dead, float intro, long now
   ) {
      if (dead) {
         gg.fill(x, y, x + w, y + h, withAlpha(654311423, intro));
      } else {
         boolean downed = m.downed();
         float pulse = HealthPanelAnimator.thresholdPulse(st, now);
         gg.pose().pushPose();
         if (pulse != 1.0F) {
            float cy = y + h / 2.0F;
            gg.pose().translate(0.0F, cy, 0.0F);
            gg.pose().scale(1.0F, pulse, 1.0F);
            gg.pose().translate(0.0F, -cy, 0.0F);
         }

         gg.fill(x, y, x + w, y + h, withAlpha(654311423, intro));
         float fillAlpha = intro;
         int color;
         float pct;
         if (downed) {
            pct = HealthPanelAnimator.bleedRemaining(st, now) * 100.0F;
            color = -38306;
         } else {
            pct = HealthPanelAnimator.fillPct(st, now);
            color = CombatHudMath.healthColor(st.shownPct);
            if (CombatHudMath.isCritical(st.shownPct)) {
               fillAlpha *= CombatHudMath.criticalPulseAlpha(now);
            }
         }

         int fillW = Math.round(w * Math.max(0.0F, Math.min(100.0F, pct)) / 100.0F);
         if (fillW > 0) {
            gg.fill(x, y, x + fillW, y + h, withAlpha(color, fillAlpha));
         }

         if (!downed) {
            float ghost = HealthPanelAnimator.ghostPct(st, now);
            if (ghost > 0.01F) {
               int gw = Math.round(w * ghost / 100.0F);
               gg.fill(x + fillW, y, Math.min(x + w, x + fillW + gw), y + h, withAlpha(-637534209, intro));
            }
         }

         gg.pose().popPose();
      }
   }

   private static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha)))));
      return color & 16777215 | a << 24;
   }
}
