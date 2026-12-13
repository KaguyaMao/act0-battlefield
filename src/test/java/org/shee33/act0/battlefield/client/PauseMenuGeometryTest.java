package org.shee33.act0.battlefield.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Every pause-menu item must be on screen and clickable at every auto-scaled GUI height. */
class PauseMenuGeometryTest {
   private static final int ITEM_H = 24;

   @Test
   void allItemsFitFromTheSmallestGuiUp() {
      for (int height : new int[]{240, 256, 270, 300, 360, 540}) {
         for (int items = 4; items <= 6; items++) {
            int[] g = BattlefieldPauseAnimator.menuGeometry(height, items);
            String at = height + "px, " + items + " items";
            assertTrue(g[0] >= 72, at + ": overlaps the match tag");
            assertTrue(g[1] >= ITEM_H + 2, at + ": items touch");
            assertTrue(g[0] + (items - 1) * g[1] + ITEM_H <= height - 12, at + ": last item off screen");
         }
      }
   }

   @Test
   void tallScreensKeepTheOriginalSpacing() {
      assertArrayEquals(new int[]{130, 32}, BattlefieldPauseAnimator.menuGeometry(540, 6));
      assertArrayEquals(new int[]{130, 32}, BattlefieldPauseAnimator.menuGeometry(360, 6));
   }
}
