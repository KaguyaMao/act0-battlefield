package org.shee33.act0.battlefield.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.shee33.act0.battlefield.network.BattleResultDto;
import org.shee33.act0.battlefield.network.TabEntryDto;

public final class BattleResultScreen extends Screen {
   private static final int PANEL_FILL = -871757302;
   private static final int PANEL_BORDER = 1715092026;
   private static final int DIVIDER = 1295661626;
   private static final int ALPHA_COLOR = -11040825;
   private static final int BRAVO_COLOR = -3713193;
   private static final int TEXT_PRIMARY = -2039584;
   private static final int TEXT_SECONDARY = -7303024;
   private static final int TEXT_HEADER = -1;
   private static final int TEXT_AWARD = -29696;
   private static final int PANEL_W = 360;
   private static final int PANEL_H = 280;
   private static final int PAD = 16;
   private static final int COL_W = 156;
   private static final int COL_RIGHT_X_OFFSET = 172;
   private final BattleResultDto result;
   private int left;
   private int top;

   public BattleResultScreen(BattleResultDto result) {
      super(Component.literal("战报"));
      this.result = result;
   }

   protected void init() {
      this.left = (this.width - 360) / 2;
      this.top = (this.height - 280) / 2;
      this.addRenderableWidget(Button.builder(Component.literal("关闭"), b -> this.onClose()).bounds(this.left + 180 - 40, this.top + 280 - 32, 80, 20).build());
   }

   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(gg);
      this.drawPanel(gg);
      this.drawTitle(gg);
      this.drawTickets(gg);
      this.drawDivider(gg, this.top + 72);
      this.drawColumns(gg);
      super.render(gg, mouseX, mouseY, partialTick);
   }

   private void drawPanel(GuiGraphics gg) {
      int x2 = this.left + 360;
      int y2 = this.top + 280;
      gg.fill(this.left, this.top, x2, y2, -871757302);
      gg.fill(this.left, this.top, x2, this.top + 1, 1715092026);
      gg.fill(this.left, y2 - 1, x2, y2, 1715092026);
      gg.fill(this.left, this.top, this.left + 1, y2, 1715092026);
      gg.fill(x2 - 1, this.top, x2, y2, 1715092026);
   }

   private void drawTitle(GuiGraphics gg) {
      int cx = this.left + 180;
      String label = "战 报";
      gg.drawString(this.font, label, cx - this.font.width(label) / 2, this.top + 16, -7303024, false);
      int winnerFaction = this.result.winnerFaction();
      String outcome;
      int outcomeColor;
      if (winnerFaction == 1) {
         outcome = this.result.myFaction() == 1 ? "胜利" : "失败";
         outcomeColor = this.result.myFaction() == 1 ? -11040825 : -3713193;
      } else if (winnerFaction == 2) {
         outcome = this.result.myFaction() == 2 ? "胜利" : "失败";
         outcomeColor = this.result.myFaction() == 2 ? -3713193 : -11040825;
      } else {
         outcome = "平局";
         outcomeColor = -7303024;
      }

      gg.drawString(this.font, outcome, cx - this.font.width(outcome) / 2, this.top + 32, outcomeColor, false);
      int barColor = winnerFaction == 1 ? -11040825 : (winnerFaction == 2 ? -3713193 : -7303024);
      int barW = 80;
      gg.fill(cx - barW / 2, this.top + 48, cx + barW / 2, this.top + 50, barColor);
   }

   private void drawTickets(GuiGraphics gg) {
      int y = this.top + 56;
      int cx = this.left + 180;
      String score = this.result.alphaTickets() + " - " + this.result.bravoTickets();
      int nameAvail = 164 - this.font.width(score) / 2 - 6;
      String alphaName = PixelTheme.fit(this.font, this.result.alphaName(), nameAvail);
      String bravoName = PixelTheme.fit(this.font, this.result.bravoName(), nameAvail);
      gg.drawString(this.font, alphaName, this.left + 16, y, -11040825, false);
      gg.drawString(this.font, score, cx - this.font.width(score) / 2, y, -1, false);
      gg.drawString(this.font, bravoName, this.left + 360 - 16 - this.font.width(bravoName), y, -3713193, false);
      int total = this.result.alphaTickets() + this.result.bravoTickets();
      if (total > 0) {
         int barY = y + 14;
         int barW = 328;
         int alphaW = Math.max(4, (int)((float)this.result.alphaTickets() / total * barW));
         int bravoW = barW - alphaW;
         gg.fill(this.left + 16, barY, this.left + 16 + alphaW, barY + 4, -11040825);
         gg.fill(this.left + 16 + alphaW, barY, this.left + 16 + barW, barY + 4, -3713193);
      }
   }

   private void drawColumns(GuiGraphics gg) {
      int colTop = this.top + 80;
      int lx = this.left + 16;
      int rx = lx + 172;
      this.drawPersonalColumn(gg, lx, colTop);
      this.drawAwardsColumn(gg, rx, colTop);
   }

   private void drawPersonalColumn(GuiGraphics gg, int x, int y) {
      gg.drawString(this.font, "个人战绩", x, y, -1, false);
      y += 16;
      gg.drawString(this.font, "击杀  " + this.result.myKills(), x, y, -2039584, false);
      gg.drawString(this.font, "阵亡  " + this.result.myDeaths(), x, y + 14, -2039584, false);
      String kd = this.result.myDeaths() > 0
         ? String.format("K/D  %.1f", (float)this.result.myKills() / this.result.myDeaths())
         : "K/D  " + this.result.myKills();
      gg.drawString(this.font, kd, x, y + 28, -29696, false);
      y += 48;
      this.drawDivider(gg, y);
      y += 8;
      gg.drawString(this.font, "击杀榜", x, y, -1, false);
      y += 16;
      gg.drawString(this.font, "K", x + 156 - 48, y, -7303024, false);
      gg.drawString(this.font, "D", x + 156 - 24, y, -7303024, false);
      y += 12;
      List<TabEntryDto> entries = this.result.leaderboard();
      int maxRows = Math.min(7, entries.size());

      for (int i = 0; i < maxRows; i++) {
         TabEntryDto e = entries.get(i);
         int nameColor = e.faction() == 1 ? -11040825 : -3713193;
         gg.drawString(this.font, i + 1 + ".", x, y, -7303024, false);
         String name = this.trim(e.name(), 84);
         gg.drawString(this.font, name, x + 20, y, nameColor, false);
         String k = Integer.toString(e.kills());
         gg.drawString(this.font, k, x + 156 - 48 - this.font.width(k), y, -2039584, false);
         String d = Integer.toString(e.deaths());
         gg.drawString(this.font, d, x + 156 - 24 - this.font.width(d), y, -2039584, false);
         y += 13;
      }
   }

   private void drawAwardsColumn(GuiGraphics gg, int x, int y) {
      gg.drawString(this.font, "最佳表现", x, y, -1, false);
      y += 20;
      gg.drawString(this.font, "对局时长", x, y, -29696, false);
      gg.drawString(this.font, formatDuration(this.result.matchSeconds()), x, y + 14, -2039584, false);
      y += 28;
      if (this.result.totalSectors() > 0) {
         gg.drawString(this.font, "推进扇区", x, y, -29696, false);
         gg.drawString(this.font, this.result.sectorsCaptured() + " / " + this.result.totalSectors(), x, y + 14, -2039584, false);
         y += 28;
      }

      if (!this.result.topCapturer().isBlank()) {
         gg.drawString(this.font, "占点王", x, y, -29696, false);
         String name = this.trim(this.result.topCapturer(), 156);
         gg.drawString(this.font, name, x, y + 14, -2039584, false);
         gg.drawString(this.font, this.result.topCapturerTime() + " 秒", x, y + 28, -7303024, false);
         y += 48;
      }

      if (!this.result.bestSquad().isBlank()) {
         gg.drawString(this.font, "最佳小队", x, y, -29696, false);
         String name = this.trim(this.result.bestSquad(), 156);
         gg.drawString(this.font, name, x, y + 14, -2039584, false);
         gg.drawString(this.font, this.result.bestSquadKills() + " 击杀", x, y + 28, -7303024, false);
      }
   }

   private void drawDivider(GuiGraphics gg, int y) {
      gg.fill(this.left + 16, y, this.left + 360 - 16, y + 1, 1295661626);
   }

   private static String formatDuration(int totalSeconds) {
      int s = Math.max(0, totalSeconds);
      return s / 60 + ":" + String.format("%02d", s % 60);
   }

   private String trim(String text, int maxW) {
      if (this.font.width(text) <= maxW) {
         return text;
      }

      String out = text;

      while (out.length() > 1 && this.font.width(out + "…") > maxW) {
         out = out.substring(0, out.length() - 1);
      }

      return out + "…";
   }

   public boolean isPauseScreen() {
      return false;
   }
}
