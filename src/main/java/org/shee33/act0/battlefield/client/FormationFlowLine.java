package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.formation.FlowStep;

/**
 * The match flow line: 编制投票 › 编制揭示 › 部署 › 战斗 › 结算. Past steps are dim, the current one
 * is orange and underlined, later ones are muted. The two vote rounds share one step, labelled
 * with the round ("编制投票 1/2").
 */
public final class FormationFlowLine {
   private static final String SEPARATOR = "  ›  ";
   /** Display steps; index 0 covers both vote rounds. */
   private static final List<FlowStep> SHOWN = List.of(FlowStep.FIRST_VOTE, FlowStep.REVEAL, FlowStep.DEPLOY, FlowStep.BATTLE, FlowStep.RESULT);

   private FormationFlowLine() {
   }

   public static int width(Font font, FlowStep current) {
      int total = 0;
      for (int i = 0; i < SHOWN.size(); i++) {
         if (i > 0) {
            total += font.width(SEPARATOR);
         }

         total += font.width(label(SHOWN.get(i), current));
      }

      return total;
   }

   /** Draws the line centred on {@code centerX}; {@code y} is the text top. */
   public static void renderCentered(GuiGraphics gg, Font font, int centerX, int y, FlowStep current) {
      int x = centerX - width(font, current) / 2;
      int currentIndex = shownIndex(current);
      for (int i = 0; i < SHOWN.size(); i++) {
         if (i > 0) {
            gg.drawString(font, SEPARATOR, x, y, Bf4Style.TEXT_MUTED, false);
            x += font.width(SEPARATOR);
         }

         String text = label(SHOWN.get(i), current);
         int color;
         if (i < currentIndex) {
            color = Bf4Style.TEXT_DIM;
         } else if (i == currentIndex) {
            color = Bf4Style.ACCENT;
            gg.fill(x, y + 10, x + font.width(text), y + 11, Bf4Style.ACCENT);
         } else {
            color = Bf4Style.TEXT_MUTED;
         }

         gg.drawString(font, text, x, y, color, false);
         x += font.width(text);
      }
   }

   private static int shownIndex(FlowStep step) {
      return step == FlowStep.SECOND_VOTE ? 0 : SHOWN.indexOf(step);
   }

   private static String label(FlowStep shown, FlowStep current) {
      if (shown != FlowStep.FIRST_VOTE) {
         return shown.label();
      }

      if (current == FlowStep.FIRST_VOTE) {
         return shown.label() + " 1/2";
      }

      return current == FlowStep.SECOND_VOTE ? shown.label() + " 2/2" : shown.label();
   }
}
