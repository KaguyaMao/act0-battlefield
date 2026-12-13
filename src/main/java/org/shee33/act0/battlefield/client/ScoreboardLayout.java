package org.shee33.act0.battlefield.client;

/**
 * Geometry of the BF4 scoreboard (Tab), in GUI pixels. Pure, so the fit at small GUI sizes is
 * unit-tested: the smallest auto-scaled GUI is about 320×240.
 *
 * <p>Each team column holds, left to right: rank #, squad letter, name, then right-aligned K, D,
 * 得分 (score) and ms (ping). Rank and ping are dropped when the column is narrow.
 */
public final class ScoreboardLayout {
   public static final int MARGIN = 10;
   public static final int MAX_WIDTH = 640;
   public static final int GAP = 8;
   /** Mode/map strip above the teams. */
   public static final int TITLE_H = 14;
   /** Team name, tickets and ticket bar. */
   public static final int TEAM_HEADER_H = 30;
   public static final int COLUMN_HEADER_H = 12;
   public static final int ROW_H = 11;
   /** The viewer's own line at the bottom. */
   public static final int FOOTER_H = 16;
   /** The name column never gets narrower than this. */
   public static final int MIN_NAME_W = 36;

   private static final int RANK_W = 14;
   private static final int SQUAD_W = 12;
   private static final int KILLS_W = 20;
   private static final int DEATHS_W = 20;
   private static final int SCORE_W = 32;
   private static final int PING_W = 24;
   private static final int PAD = 4;

   private ScoreboardLayout() {
   }

   /** Horizontal positions inside one team column; numeric columns are given by their right edge. */
   public record Columns(
      boolean showRank, int rankX, int squadX, int nameX, int nameW, int killsRight, int deathsRight, int scoreRight, boolean showPing, int pingRight
   ) {
   }

   /** Whole-board rectangle and how many player rows fit per team. */
   public record Board(int x, int y, int width, int columnW, int rowsY, int maxRows, int footerY) {
   }

   public static Columns columns(int columnW) {
      boolean showPing = columnW >= 190;
      boolean showRank = columnW >= 170;
      int right = columnW - PAD;
      int pingRight = right;
      if (showPing) {
         right -= PING_W;
      }

      int scoreRight = right;
      right -= SCORE_W;
      int deathsRight = right;
      right -= DEATHS_W;
      int killsRight = right;
      right -= KILLS_W;
      int rankX = PAD;
      int squadX = showRank ? rankX + RANK_W : PAD;
      int nameX = squadX + SQUAD_W;
      int nameW = Math.max(MIN_NAME_W, right - nameX - PAD);
      return new Columns(showRank, rankX, squadX, nameX, nameW, killsRight, deathsRight, scoreRight, showPing, pingRight);
   }

   public static Board board(int screenW, int screenH) {
      int width = Math.min(MAX_WIDTH, screenW - 2 * MARGIN);
      int x = (screenW - width) / 2;
      // BF4 keeps the board in the upper part of the screen; on short screens it starts at the margin.
      int y = Math.max(MARGIN, Math.min(screenH / 8, 48));
      int columnW = (width - GAP) / 2;
      int rowsY = y + TITLE_H + TEAM_HEADER_H + COLUMN_HEADER_H;
      int footerY = screenH - MARGIN - FOOTER_H;
      int maxRows = Math.max(1, (footerY - 4 - rowsY) / ROW_H);
      return new Board(x, y, width, columnW, rowsY, maxRows, footerY);
   }

   /** Squad number (1-based) as BF4's letter: 1 → A; 0 or out of range → empty. */
   public static String squadLetter(int squad) {
      return squad >= 1 && squad <= 26 ? String.valueOf((char)('A' + squad - 1)) : "";
   }
}
