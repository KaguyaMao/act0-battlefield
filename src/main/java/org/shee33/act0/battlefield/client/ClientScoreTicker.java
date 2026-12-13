package org.shee33.act0.battlefield.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.client.screen.Bf4Style;

/**
 * BF4-style score popups beside the crosshair: one line per award ("击杀 +100"), newest on top,
 * and the running sum of the current streak of awards above them. Times are wall-clock ms.
 */
public final class ClientScoreTicker {
   /** A line stays fully visible this long, then fades out over {@link #FADE_MS}. */
   private static final long HOLD_MS = 2600L;
   private static final long FADE_MS = 500L;
   /** Lines shown at once; older ones are dropped. */
   private static final int MAX_LINES = 5;
   private static final int LINE_H = 10;
   /** Vanilla draws text with alpha below ~4/255 fully opaque, so nearly faded lines are skipped. */
   private static final float MIN_VISIBLE_ALPHA = 0.05F;

   private record Line(String label, int points, long bornMs) {
   }

   private static final Deque<Line> LINES = new ArrayDeque<>();
   /** Sum of the awards since the ticker was last empty. */
   private static int streakSum;
   private static int roundTotal;

   private ClientScoreTicker() {
   }

   public static void add(String label, int points, int total) {
      long now = System.currentTimeMillis();
      prune(now);
      if (LINES.isEmpty()) {
         streakSum = 0;
      }

      LINES.addFirst(new Line(label, points, now));
      while (LINES.size() > MAX_LINES) {
         LINES.removeLast();
      }

      streakSum += points;
      roundTotal = total;
   }

   public static void clear() {
      LINES.clear();
      streakSum = 0;
      roundTotal = 0;
   }

   public static int roundTotal() {
      return roundTotal;
   }

   /** Draws the popups right of and below the screen centre. */
   public static void render(GuiGraphics gg, Font font) {
      long now = System.currentTimeMillis();
      prune(now);
      if (LINES.isEmpty()) {
         return;
      }

      int x = gg.guiWidth() / 2 + 22;
      int y = gg.guiHeight() / 2 + 14;
      float newest = alpha(LINES.peekFirst(), now);
      String sum = "+" + streakSum;
      if (newest > MIN_VISIBLE_ALPHA) {
         Bf4Style.scaledText(gg, font, sum, x, y, 1.4F, Bf4Style.withAlpha(Bf4Style.ACCENT, Math.round(newest * 255.0F)));
      }

      y += 15;
      for (Line line : LINES) {
         float a = alpha(line, now);
         if (a > MIN_VISIBLE_ALPHA) {
            String text = line.label + "  +" + line.points;
            gg.drawString(font, text, x, y, Bf4Style.withAlpha(Bf4Style.TEXT, Math.round(a * 255.0F)), true);
         }

         y += LINE_H;
      }
   }

   private static float alpha(Line line, long now) {
      long age = now - line.bornMs;
      if (age <= HOLD_MS) {
         return 1.0F;
      }

      return Math.max(0.0F, 1.0F - (float)(age - HOLD_MS) / FADE_MS);
   }

   private static void prune(long now) {
      Iterator<Line> it = LINES.iterator();
      while (it.hasNext()) {
         if (now - it.next().bornMs > HOLD_MS + FADE_MS) {
            it.remove();
         }
      }
   }
}
