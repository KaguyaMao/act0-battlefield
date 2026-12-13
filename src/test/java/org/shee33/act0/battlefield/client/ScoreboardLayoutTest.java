package org.shee33.act0.battlefield.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The scoreboard must fit every auto-scaled GUI size, down to about 320×240. */
class ScoreboardLayoutTest {
   /** GUI sizes from common windows at the scale Minecraft picks automatically. */
   private static final int[][] SCREENS = {{320, 240}, {427, 240}, {480, 270}, {640, 360}, {683, 384}, {960, 540}};

   @Test
   void boardStaysOnScreenAndHoldsRows() {
      for (int[] screen : SCREENS) {
         ScoreboardLayout.Board b = ScoreboardLayout.board(screen[0], screen[1]);
         String at = screen[0] + "x" + screen[1];
         assertTrue(b.x() >= 0 && b.x() + b.width() <= screen[0], at);
         assertTrue(2 * b.columnW() + ScoreboardLayout.GAP <= b.width(), at);
         assertTrue(b.footerY() + ScoreboardLayout.FOOTER_H <= screen[1], at);
         assertTrue(b.rowsY() + b.maxRows() * ScoreboardLayout.ROW_H <= b.footerY(), at);
         // 10 rows per team at the smallest size: a 20-player match fits without cutting.
         assertTrue(b.maxRows() >= 10, at + " rows " + b.maxRows());
      }
   }

   @Test
   void columnsNeverOverlapAtAnyBoardWidth() {
      for (int[] screen : SCREENS) {
         int w = ScoreboardLayout.board(screen[0], screen[1]).columnW();
         ScoreboardLayout.Columns c = ScoreboardLayout.columns(w);
         String at = "column " + w;
         assertTrue(c.nameW() >= ScoreboardLayout.MIN_NAME_W, at);
         // The name ends before the kills column (20 px wide, right-aligned at killsRight).
         assertTrue(c.nameX() + c.nameW() <= c.killsRight() - 20, at);
         assertTrue(c.killsRight() < c.deathsRight() && c.deathsRight() < c.scoreRight(), at);
         assertTrue((c.showPing() ? c.pingRight() : c.scoreRight()) <= w, at);
      }
   }

   @Test
   void narrowColumnsDropRankAndPingFirst() {
      ScoreboardLayout.Columns narrow = ScoreboardLayout.columns(146);
      assertFalse(narrow.showRank());
      assertFalse(narrow.showPing());
      ScoreboardLayout.Columns wide = ScoreboardLayout.columns(316);
      assertTrue(wide.showRank());
      assertTrue(wide.showPing());
   }

   @Test
   void squadLetters() {
      assertEquals("A", ScoreboardLayout.squadLetter(1));
      assertEquals("Z", ScoreboardLayout.squadLetter(26));
      assertEquals("", ScoreboardLayout.squadLetter(0));
      assertEquals("", ScoreboardLayout.squadLetter(27));
   }
}
