package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.network.BattleTabDto;
import org.shee33.act0.battlefield.network.TabEntryDto;

/**
 * BF4 scoreboard while Tab is held: the viewer's team always on the left in blue, the enemy on
 * the right in red; each with its tickets and ticket bar, then players by score with rank, squad
 * letter, K, D, 得分 and ping. The viewer's row is inverted white, squad mates are green.
 * Geometry comes from {@link ScoreboardLayout}.
 */
@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldTabOverlay {
   /** BF4 shows squad mates in green. */
   private static final int SQUAD_GREEN = 0xFF7BC74D;
   private static final int DOWNED = 0xFFE6533C;

   private BattlefieldTabOverlay() {
   }

   @SubscribeEvent
   public static void onRenderOverlayPre(Pre event) {
      if (ClientBattleTab.isShown() && event.getOverlay() == VanillaGuiOverlay.PLAYER_LIST.type()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      BattleTabDto tab = ClientBattleTab.tab();
      Minecraft mc = Minecraft.getInstance();
      if (!ClientBattleTab.isShown() || tab == null || mc.player == null || !mc.options.keyPlayerList.isDown()) {
         return;
      }

      GuiGraphics gg = event.getGuiGraphics();
      Font font = mc.font;
      int scrimAlpha = (int)(ClientTabFocus.dim() * 150.0F);
      if (scrimAlpha > 0) {
         gg.fill(0, 0, gg.guiWidth(), gg.guiHeight(), scrimAlpha << 24 | 0x050709);
      }

      render(gg, font, tab, mc.player.getGameProfile().getName());
   }

   public static void render(GuiGraphics gg, Font font, BattleTabDto tab, String selfName) {
      ScoreboardLayout.Board board = ScoreboardLayout.board(gg.guiWidth(), gg.guiHeight());
      boolean bravoIsMine = tab.myFaction() == 2;
      // The viewer's side is always on the left, as in BF4.
      Team left = bravoIsMine
         ? new Team(tab.bravoName(), tab.bravoTickets(), tab.bravo(), Bf4Style.FRIENDLY)
         : new Team(tab.alphaName(), tab.alphaTickets(), tab.alpha(), Bf4Style.FRIENDLY);
      Team right = bravoIsMine
         ? new Team(tab.alphaName(), tab.alphaTickets(), tab.alpha(), Bf4Style.ENEMY)
         : new Team(tab.bravoName(), tab.bravoTickets(), tab.bravo(), Bf4Style.ENEMY);
      int maxTickets = Math.max(1, Math.max(left.tickets, right.tickets));

      String title = joinTitle(tab.modeLabel(), tab.mapLabel());
      Bf4Style.panel(gg, board.x(), board.y(), board.width(), ScoreboardLayout.TITLE_H);
      gg.drawString(font, title, board.x() + 6, board.y() + 3, Bf4Style.TEXT_DIM, false);
      String hint = "计分板";
      gg.drawString(font, hint, board.x() + board.width() - 6 - font.width(hint), board.y() + 3, Bf4Style.TEXT_MUTED, false);

      int teamY = board.y() + ScoreboardLayout.TITLE_H + 2;
      int leftX = board.x();
      int rightX = board.x() + board.columnW() + ScoreboardLayout.GAP;
      int selfSquad = squadOf(left.entries, selfName);
      renderTeam(gg, font, leftX, teamY, board, left, maxTickets, selfName, selfSquad);
      renderTeam(gg, font, rightX, teamY, board, right, maxTickets, "", 0);
      renderFooter(gg, font, board, left.entries, selfName);
   }

   private record Team(String name, int tickets, List<TabEntryDto> entries, int color) {
   }

   private static void renderTeam(
      GuiGraphics gg, Font font, int x, int y, ScoreboardLayout.Board board, Team team, int maxTickets, String selfName, int selfSquad
   ) {
      int w = board.columnW();
      int rowsShown = Math.min(team.entries.size(), board.maxRows());
      int bodyBottom = board.rowsY() + Math.max(1, rowsShown) * ScoreboardLayout.ROW_H + 2;
      Bf4Style.panel(gg, x, y, w, bodyBottom - y);
      gg.fill(x, y, x + w, y + 2, team.color);

      // Team header: name and player count left, tickets right, ticket bar under them.
      String count = team.entries.size() + " 人";
      String tickets = team.tickets >= 0 ? String.valueOf(team.tickets) : "防守";
      int ticketsW = Bf4Style.scaledWidth(font, tickets, 1.5F);
      int nameRoom = Math.max(20, w - 16 - ticketsW - font.width(count) - 6);
      String teamName = PixelTheme.fit(font, team.name, nameRoom);
      gg.drawString(font, teamName, x + 6, y + 7, team.color, false);
      gg.drawString(font, count, x + 6 + font.width(teamName) + 6, y + 7, Bf4Style.TEXT_MUTED, false);
      Bf4Style.scaledText(gg, font, tickets, x + w - 6 - ticketsW, y + 5, 1.5F, team.tickets >= 0 ? Bf4Style.TEXT : Bf4Style.TEXT_DIM);
      if (team.tickets >= 0) {
         Bf4Style.progress(gg, x + 6, y + 21, w - 12, 3, (float)team.tickets / maxTickets, team.color);
      }

      ScoreboardLayout.Columns c = ScoreboardLayout.columns(w);
      int headerY = y + ScoreboardLayout.TEAM_HEADER_H;
      gg.fill(x + 4, headerY + ScoreboardLayout.COLUMN_HEADER_H - 2, x + w - 4, headerY + ScoreboardLayout.COLUMN_HEADER_H - 1, Bf4Style.HAIRLINE);
      if (c.showRank()) {
         gg.drawString(font, "#", x + c.rankX(), headerY + 1, Bf4Style.TEXT_MUTED, false);
      }

      gg.drawString(font, "队", x + c.squadX(), headerY + 1, Bf4Style.TEXT_MUTED, false);
      gg.drawString(font, "玩家", x + c.nameX(), headerY + 1, Bf4Style.TEXT_MUTED, false);
      drawRight(gg, font, "K", x + c.killsRight(), headerY + 1, Bf4Style.TEXT_MUTED);
      drawRight(gg, font, "D", x + c.deathsRight(), headerY + 1, Bf4Style.TEXT_MUTED);
      drawRight(gg, font, "得分", x + c.scoreRight(), headerY + 1, Bf4Style.TEXT_MUTED);
      if (c.showPing()) {
         drawRight(gg, font, "ms", x + c.pingRight(), headerY + 1, Bf4Style.TEXT_MUTED);
      }

      if (team.entries.isEmpty()) {
         gg.drawString(font, "暂无玩家", x + c.nameX(), board.rowsY() + 2, Bf4Style.TEXT_MUTED, false);
         return;
      }

      // Keep the viewer visible: when the list is cut, the last visible row becomes the viewer's.
      int selfIndex = indexOf(team.entries, selfName);
      for (int i = 0; i < rowsShown; i++) {
         int index = i;
         if (i == rowsShown - 1 && selfIndex >= rowsShown) {
            index = selfIndex;
         }

         TabEntryDto e = team.entries.get(index);
         int rowY = board.rowsY() + i * ScoreboardLayout.ROW_H;
         boolean self = !selfName.isEmpty() && e.name().equals(selfName);
         renderRow(gg, font, x, rowY, w, c, index + 1, e, self, selfSquad > 0 && e.squad() == selfSquad);
      }

      int hidden = team.entries.size() - rowsShown;
      if (hidden > 0) {
         String more = "+" + hidden;
         gg.drawString(font, more, x + w - 4 - font.width(more), bodyBottom + 2, Bf4Style.TEXT_MUTED, false);
      }
   }

   private static void renderRow(
      GuiGraphics gg, Font font, int x, int y, int w, ScoreboardLayout.Columns c, int rank, TabEntryDto e, boolean self, boolean squadMate
   ) {
      int h = ScoreboardLayout.ROW_H - 1;
      int textColor;
      if (self) {
         gg.fill(x + 2, y, x + w - 2, y + h, Bf4Style.ROW_SELECTED);
         textColor = Bf4Style.TEXT_ON_LIGHT;
      } else {
         if (rank % 2 == 0) {
            gg.fill(x + 2, y, x + w - 2, y + h, 0x18FFFFFF);
         }

         textColor = e.state() == 0 ? (squadMate ? SQUAD_GREEN : Bf4Style.TEXT) : Bf4Style.TEXT_DIM;
      }

      int numberColor = self ? Bf4Style.TEXT_ON_LIGHT : Bf4Style.TEXT_DIM;
      int textY = y + 1;
      if (c.showRank()) {
         gg.drawString(font, String.valueOf(rank), x + c.rankX(), textY, numberColor, false);
      }

      gg.drawString(font, ScoreboardLayout.squadLetter(e.squad()), x + c.squadX(), textY, self ? Bf4Style.TEXT_ON_LIGHT : SQUAD_GREEN, false);
      String tag = stateTag(e.state());
      int tagW = tag.isEmpty() ? 0 : font.width(tag) + 3;
      String name = PixelTheme.fit(font, e.name(), c.nameW() - tagW);
      gg.drawString(font, name, x + c.nameX(), textY, textColor, false);
      if (!tag.isEmpty()) {
         int tagColor = e.state() == 3 ? DOWNED : (self ? Bf4Style.TEXT_ON_LIGHT : Bf4Style.TEXT_MUTED);
         gg.drawString(font, tag, x + c.nameX() + font.width(name) + 3, textY, tagColor, false);
      }

      drawRight(gg, font, String.valueOf(e.kills()), x + c.killsRight(), textY, textColor);
      drawRight(gg, font, String.valueOf(e.deaths()), x + c.deathsRight(), textY, textColor);
      drawRight(gg, font, String.valueOf(e.score()), x + c.scoreRight(), textY, self ? Bf4Style.TEXT_ON_LIGHT : Bf4Style.TEXT);
      if (c.showPing()) {
         String ping = e.ping() < 0 ? "-" : String.valueOf(e.ping());
         drawRight(gg, font, ping, x + c.pingRight(), textY, self ? Bf4Style.TEXT_ON_LIGHT : pingColor(e.ping()));
      }
   }

   /** The viewer's own line: score, K/D, assists and squad, BF4's bottom bar. */
   private static void renderFooter(GuiGraphics gg, Font font, ScoreboardLayout.Board board, List<TabEntryDto> mine, String selfName) {
      int index = indexOf(mine, selfName);
      if (index < 0) {
         return;
      }

      TabEntryDto self = mine.get(index);
      int y = board.footerY();
      Bf4Style.panel(gg, board.x(), y, board.width(), ScoreboardLayout.FOOTER_H);
      String squad = ScoreboardLayout.squadLetter(self.squad());
      String text = "第 " + (index + 1) + " 名   得分 " + self.score() + "   击杀 " + self.kills() + "   死亡 " + self.deaths() + "   助攻 " + self.assists()
         + (squad.isEmpty() ? "   未入小队" : "   小队 " + squad);
      gg.drawString(font, PixelTheme.fit(font, text, board.width() - 12), board.x() + 6, y + 4, Bf4Style.TEXT, false);
   }

   private static String stateTag(int state) {
      return switch (state) {
         case 1 -> "部署中";
         case 2 -> "离线";
         case 3 -> "倒地";
         default -> "";
      };
   }

   private static int pingColor(int ping) {
      if (ping < 0) {
         return Bf4Style.TEXT_MUTED;
      }

      if (ping < 80) {
         return Bf4Style.POSITIVE;
      }

      return ping < 150 ? 0xFFE0B341 : Bf4Style.ENEMY;
   }

   private static int indexOf(List<TabEntryDto> entries, String name) {
      if (name.isEmpty()) {
         return -1;
      }

      for (int i = 0; i < entries.size(); i++) {
         if (entries.get(i).name().equals(name)) {
            return i;
         }
      }

      return -1;
   }

   private static int squadOf(List<TabEntryDto> entries, String name) {
      int index = indexOf(entries, name);
      return index < 0 ? 0 : entries.get(index).squad();
   }

   private static String joinTitle(String mode, String map) {
      if (mode.isEmpty()) {
         return map.isEmpty() ? "大战场" : map;
      }

      return map.isEmpty() ? mode : mode + " · " + map;
   }

   private static void drawRight(GuiGraphics gg, Font font, String text, int right, int y, int color) {
      gg.drawString(font, text, right - font.width(text), y, color, false);
   }
}
