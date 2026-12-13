package org.shee33.act0.battlefield.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.shee33.act0.battlefield.client.BattlefieldTabOverlay;
import org.shee33.act0.battlefield.network.BattleResultDto;
import org.shee33.act0.battlefield.network.BattleTabDto;
import org.shee33.act0.battlefield.network.TabEntryDto;

/**
 * BF4 end-of-round screen with two pages under a top bar.
 * <ul>
 *   <li>总结: VICTORY/DEFEAT banner, mode/map/duration, both teams' tickets, then three cards:
 *       your round (score, rank, K/D/assists), round awards (MVP, ace squad, top capturer,
 *       sectors) and the top five players.</li>
 *   <li>计分板: the full final scoreboard, drawn by the Tab scoreboard itself.</li>
 * </ul>
 * Q/E or Tab switch pages; Esc closes. The viewer's team is always on the left.
 */
public final class BattleResultScreen extends Screen {
   private enum Page {
      SUMMARY,
      SCOREBOARD
   }

   private static final int TOP_BAR_H = 22;
   private static final int MARGIN = 10;
   private static final int CARD_GAP = 8;
   private static final int LINE_H = 11;
   private static final int TOP_PLAYERS = 5;

   private final BattleResultDto result;
   private final BattleTabDto finalBoard;
   private Page page = Page.SUMMARY;

   public BattleResultScreen(BattleResultDto result) {
      super(Component.literal("战报"));
      this.result = result;
      this.finalBoard = toBoard(result);
   }

   /** The final scoreboard in the Tab scoreboard's form, split by side. */
   private static BattleTabDto toBoard(BattleResultDto result) {
      List<TabEntryDto> alpha = new ArrayList<>();
      List<TabEntryDto> bravo = new ArrayList<>();
      for (TabEntryDto e : result.leaderboard()) {
         (e.faction() == 2 ? bravo : alpha).add(e);
      }

      alpha.sort(TabEntryDto.BY_SCORE);
      bravo.sort(TabEntryDto.BY_SCORE);
      // Breakthrough defenders have no tickets.
      int bravoTickets = result.totalSectors() > 0 ? -1 : result.bravoTickets();
      return new BattleTabDto(
         result.myFaction(), result.alphaTickets(), bravoTickets, result.alphaName(), result.bravoName(), alpha, bravo, result.modeLabel(), result.mapLabel()
      );
   }

   @Override
   protected void init() {
      int toggleW = 56;
      int centerX = this.width / 2;
      this.addRenderableWidget(Bf4Button.toggle(centerX - toggleW - 2, 3, toggleW, 16, "总结", () -> this.page == Page.SUMMARY, () -> this.page = Page.SUMMARY));
      this.addRenderableWidget(
         Bf4Button.toggle(centerX + 2, 3, toggleW, 16, "计分板", () -> this.page == Page.SCOREBOARD, () -> this.page = Page.SCOREBOARD)
      );
      this.addRenderableWidget(Bf4Button.of(this.width - MARGIN - 60, 3, 60, 16, "关闭", Bf4Button.Kind.SECONDARY, this::onClose));
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == GLFW.GLFW_KEY_Q || keyCode == GLFW.GLFW_KEY_E || keyCode == GLFW.GLFW_KEY_TAB) {
         this.page = this.page == Page.SUMMARY ? Page.SCOREBOARD : Page.SUMMARY;
         return true;
      }

      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   @Override
   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      Bf4Style.scrim(gg, this.width, this.height);
      Bf4Style.panel(gg, 0, 0, this.width, TOP_BAR_H);
      gg.fill(0, TOP_BAR_H - 1, this.width, TOP_BAR_H, Bf4Style.HAIRLINE);
      Outcome outcome = this.outcome();
      gg.drawString(this.font, outcome.label + "  ·  战报", MARGIN, 7, outcome.color, false);
      Bf4Style.keyHint(gg, this.font, this.width / 2 + 64, 7, "Q/E", "切换");
      if (this.page == Page.SUMMARY) {
         this.renderSummary(gg, outcome);
      } else {
         BattlefieldTabOverlay.render(gg, this.font, this.finalBoard, this.selfName());
      }

      super.render(gg, mouseX, mouseY, partialTick);
   }

   private record Outcome(String label, int color) {
   }

   private Outcome outcome() {
      int winner = this.result.winnerFaction();
      if (winner == 0) {
         return new Outcome("平局", Bf4Style.TEXT_DIM);
      }

      return winner == this.result.myFaction() ? new Outcome("胜利", Bf4Style.FRIENDLY) : new Outcome("失败", Bf4Style.ENEMY);
   }

   private void renderSummary(GuiGraphics gg, Outcome outcome) {
      int centerX = this.width / 2;
      int y = TOP_BAR_H + 8;
      // BF4's banner: the outcome in large type with a coloured rule under it.
      float bannerScale = this.height >= 300 ? 3.0F : 2.2F;
      int bannerW = Bf4Style.scaledWidth(this.font, outcome.label, bannerScale);
      Bf4Style.scaledText(gg, this.font, outcome.label, centerX - bannerW / 2, y, bannerScale, outcome.color);
      y += Math.round(9 * bannerScale) + 3;
      gg.fill(centerX - 40, y, centerX + 40, y + 2, outcome.color);
      y += 6;
      String subtitle = this.subtitle();
      gg.drawString(this.font, subtitle, centerX - this.font.width(subtitle) / 2, y, Bf4Style.TEXT_DIM, false);
      y += 14;
      y = this.renderTickets(gg, y);
      this.renderCards(gg, y + 6);
   }

   private String subtitle() {
      List<String> parts = new ArrayList<>();
      if (!this.result.modeLabel().isEmpty()) {
         parts.add(this.result.modeLabel());
      }

      if (!this.result.mapLabel().isEmpty()) {
         parts.add(this.result.mapLabel());
      }

      parts.add("时长 " + duration(this.result.matchSeconds()));
      return String.join("  ·  ", parts);
   }

   /** Both sides' tickets, ours left. Returns the y below the row. */
   private int renderTickets(GuiGraphics gg, int y) {
      boolean bravoIsMine = this.result.myFaction() == 2;
      String ourName = bravoIsMine ? this.result.bravoName() : this.result.alphaName();
      String theirName = bravoIsMine ? this.result.alphaName() : this.result.bravoName();
      int ours = bravoIsMine ? this.finalBoard.bravoTickets() : this.finalBoard.alphaTickets();
      int theirs = bravoIsMine ? this.finalBoard.alphaTickets() : this.finalBoard.bravoTickets();
      int w = Math.min(420, this.width - 2 * MARGIN);
      int x = (this.width - w) / 2;
      String ourText = ours >= 0 ? String.valueOf(ours) : "防守";
      String theirText = theirs >= 0 ? String.valueOf(theirs) : "防守";
      int half = w / 2 - 8;
      gg.drawString(this.font, PixelTheme.fit(this.font, ourName, half - this.font.width(ourText) - 6), x, y, Bf4Style.FRIENDLY, false);
      gg.drawString(this.font, ourText, x + half - this.font.width(ourText), y, Bf4Style.TEXT, false);
      gg.drawString(this.font, theirText, x + w - half, y, Bf4Style.TEXT, false);
      String theirFit = PixelTheme.fit(this.font, theirName, half - this.font.width(theirText) - 6);
      gg.drawString(this.font, theirFit, x + w - this.font.width(theirFit), y, Bf4Style.ENEMY, false);
      int barY = y + 11;
      int total = Math.max(0, ours) + Math.max(0, theirs);
      if (total > 0) {
         int ourW = Math.round((float)Math.max(0, ours) / total * w);
         gg.fill(x, barY, x + ourW, barY + 3, Bf4Style.FRIENDLY);
         gg.fill(x + ourW, barY, x + w, barY + 3, Bf4Style.ENEMY);
      } else {
         gg.fill(x, barY, x + w, barY + 3, Bf4Style.HAIRLINE);
      }

      return barY + 3;
   }

   private void renderCards(GuiGraphics gg, int y) {
      int w = Math.min(720, this.width - 2 * MARGIN);
      int x = (this.width - w) / 2;
      int cardW = (w - 2 * CARD_GAP) / 3;
      int cardH = Math.max(60, this.height - MARGIN - y);
      this.renderSelfCard(gg, x, y, cardW, cardH);
      this.renderAwardsCard(gg, x + cardW + CARD_GAP, y, cardW, cardH);
      this.renderTopCard(gg, x + 2 * (cardW + CARD_GAP), y, cardW, cardH);
   }

   private int cardHeader(GuiGraphics gg, int x, int y, int w, int h, String title) {
      Bf4Style.panel(gg, x, y, w, h);
      gg.fill(x, y, x + w, y + 2, Bf4Style.ACCENT);
      gg.drawString(this.font, title, x + 6, y + 6, Bf4Style.TEXT, false);
      gg.fill(x + 6, y + 17, x + w - 6, y + 18, Bf4Style.HAIRLINE);
      return y + 22;
   }

   private void renderSelfCard(GuiGraphics gg, int x, int y, int w, int h) {
      int row = this.cardHeader(gg, x, y, w, h, "你的表现");
      List<TabEntryDto> all = this.result.leaderboard();
      int rank = indexOf(all, this.selfName());
      TabEntryDto self = rank >= 0 ? all.get(rank) : null;
      int score = self == null ? 0 : self.score();
      Bf4Style.scaledText(gg, this.font, String.valueOf(score), x + 6, row, 2.0F, Bf4Style.ACCENT);
      gg.drawString(this.font, "得分", x + 8 + Bf4Style.scaledWidth(this.font, String.valueOf(score), 2.0F), row + 8, Bf4Style.TEXT_DIM, false);
      row += 22;
      String rankText = rank >= 0 ? "第 " + (rank + 1) + " / " + all.size() + " 名" : "-";
      row = this.statLine(gg, x, row, w, "名次", rankText);
      row = this.statLine(gg, x, row, w, "击杀", String.valueOf(this.result.myKills()));
      row = this.statLine(gg, x, row, w, "阵亡", String.valueOf(this.result.myDeaths()));
      row = this.statLine(gg, x, row, w, "助攻", self == null ? "0" : String.valueOf(self.assists()));
      String kd = this.result.myDeaths() > 0
         ? String.format(java.util.Locale.ROOT, "%.2f", (float)this.result.myKills() / this.result.myDeaths())
         : String.valueOf(this.result.myKills());
      this.statLine(gg, x, row, w, "K/D", kd);
   }

   private void renderAwardsCard(GuiGraphics gg, int x, int y, int w, int h) {
      int row = this.cardHeader(gg, x, y, w, h, "本局最佳");
      List<TabEntryDto> all = this.result.leaderboard();
      if (!all.isEmpty() && all.get(0).score() > 0) {
         TabEntryDto mvp = all.get(0);
         row = this.award(gg, x, row, w, "MVP", mvp.name(), mvp.score() + " 分", teamColor(mvp.faction()));
      }

      if (!this.result.bestSquad().isBlank()) {
         row = this.award(gg, x, row, w, "最佳小队", this.result.bestSquad(), this.result.bestSquadScore() + " 分", Bf4Style.TEXT);
      }

      if (!this.result.topCapturer().isBlank()) {
         row = this.award(gg, x, row, w, "占点王", this.result.topCapturer(), this.result.topCapturerTime() + " 秒", Bf4Style.TEXT);
      }

      if (this.result.totalSectors() > 0) {
         row = this.award(gg, x, row, w, "推进扇区", this.result.sectorsCaptured() + " / " + this.result.totalSectors(), "", Bf4Style.TEXT);
      }

      if (row == y + 22) {
         gg.drawString(this.font, "本局暂无评选", x + 6, row, Bf4Style.TEXT_MUTED, false);
      }
   }

   private void renderTopCard(GuiGraphics gg, int x, int y, int w, int h) {
      int row = this.cardHeader(gg, x, y, w, h, "前 " + TOP_PLAYERS + " 名");
      List<TabEntryDto> all = this.result.leaderboard();
      String self = this.selfName();
      int shown = Math.min(TOP_PLAYERS, all.size());
      for (int i = 0; i < shown && row + LINE_H <= y + h; i++) {
         TabEntryDto e = all.get(i);
         boolean mine = e.name().equals(self);
         if (mine) {
            gg.fill(x + 2, row - 1, x + w - 2, row + LINE_H - 2, Bf4Style.ROW_SELECTED);
         }

         int textColor = mine ? Bf4Style.TEXT_ON_LIGHT : teamColor(e.faction());
         String score = String.valueOf(e.score());
         gg.drawString(this.font, (i + 1) + ".", x + 6, row, mine ? Bf4Style.TEXT_ON_LIGHT : Bf4Style.TEXT_DIM, false);
         int nameW = w - 26 - this.font.width(score) - 6;
         gg.drawString(this.font, PixelTheme.fit(this.font, e.name(), nameW), x + 20, row, textColor, false);
         gg.drawString(this.font, score, x + w - 6 - this.font.width(score), row, mine ? Bf4Style.TEXT_ON_LIGHT : Bf4Style.TEXT, false);
         row += LINE_H;
      }

      if (shown == 0) {
         gg.drawString(this.font, "暂无玩家", x + 6, row, Bf4Style.TEXT_MUTED, false);
      }
   }

   private int statLine(GuiGraphics gg, int x, int y, int w, String label, String value) {
      gg.drawString(this.font, label, x + 6, y, Bf4Style.TEXT_DIM, false);
      gg.drawString(this.font, value, x + w - 6 - this.font.width(value), y, Bf4Style.TEXT, false);
      return y + LINE_H;
   }

   /** One award: label, then the winner and the figure on the next line. */
   private int award(GuiGraphics gg, int x, int y, int w, String label, String who, String figure, int whoColor) {
      gg.drawString(this.font, label, x + 6, y, Bf4Style.ACCENT, false);
      int figureW = figure.isEmpty() ? 0 : this.font.width(figure) + 6;
      gg.drawString(this.font, PixelTheme.fit(this.font, who, w - 12 - figureW), x + 6, y + 10, whoColor, false);
      if (!figure.isEmpty()) {
         gg.drawString(this.font, figure, x + w - 6 - this.font.width(figure), y + 10, Bf4Style.TEXT_DIM, false);
      }

      return y + 24;
   }

   /** Our side blue, theirs red, from the viewer's point of view. */
   private int teamColor(int faction) {
      return faction == this.result.myFaction() ? Bf4Style.FRIENDLY : Bf4Style.ENEMY;
   }

   private String selfName() {
      return this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getGameProfile().getName() : "";
   }

   private static int indexOf(List<TabEntryDto> entries, String name) {
      for (int i = 0; i < entries.size(); i++) {
         if (!name.isEmpty() && entries.get(i).name().equals(name)) {
            return i;
         }
      }

      return -1;
   }

   private static String duration(int totalSeconds) {
      int s = Math.max(0, totalSeconds);
      return s / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", s % 60);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
