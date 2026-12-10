package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.DeployLoadoutDto;
import org.shee33.act0.battlefield.network.LoadoutSelectClassPacket;

public final class DeployClassBar {
   private static final int CHIP_H = 18;
   private static final int CHIP_GAP = 6;
   private static final int CHIP_PAD = 12;
   private static final int BRIEF_ROW_H = 12;
   private static final int GAP_BELOW = 6;
   private static final int SELECTED_BG = -14012360;
   private static final int SELECTED_LINE = -10390;
   private static final int IDLE_BG = -2146166756;
   private static final int HOVER_BG = -1340201942;
   private static final int TEXT = -2039584;
   private static final int TEXT_DIM = -1064661112;
   private static final List<DeployClassBar.ChipRect> LAST_CHIPS = new ArrayList<>();

   private DeployClassBar() {
   }

   public static int barHeight() {
      return 36;
   }

   public static void render(GuiGraphics gg, Font font, int screenW, int topY, int mouseX, int mouseY) {
      LAST_CHIPS.clear();
      DeployLoadoutDto loadout = ClientDeployLoadout.get();
      if (loadout != null) {
         SoldierClass selected = SoldierClass.byIdOrDefault(loadout.classId());
         SoldierClass[] all = SoldierClass.values();
         int[] widths = new int[all.length];
         int total = 0;

         for (int i = 0; i < all.length; i++) {
            widths[i] = font.m_92895_(all[i].displayName()) + 24;
            total += widths[i];
         }

         total += 6 * (all.length - 1);
         int[] xs = new int[all.length];
         int cursor = screenW / 2 - total / 2;

         for (int i = 0; i < all.length; i++) {
            xs[i] = cursor;
            cursor += widths[i] + 6;
         }

         for (int i = 0; i < all.length; i++) {
            SoldierClass c = all[i];
            boolean isSelected = c == selected;
            boolean hovered = inRect(mouseX, mouseY, xs[i], topY, widths[i], 18);
            gg.m_280509_(xs[i], topY, xs[i] + widths[i], topY + 18, isSelected ? -14012360 : (hovered ? -1340201942 : -2146166756));
            if (isSelected) {
               gg.m_280509_(xs[i], topY + 18 - 2, xs[i] + widths[i], topY + 18, -10390);
            }

            gg.m_280056_(font, c.displayName(), xs[i] + 12, topY + 5, isSelected ? -2039584 : -1064661112, false);
            LAST_CHIPS.add(new DeployClassBar.ChipRect(c.id(), xs[i], topY, widths[i], 18));
         }
      }
   }

   public static boolean handleClick(double mouseX, double mouseY) {
      for (DeployClassBar.ChipRect chip : LAST_CHIPS) {
         if (inRect(mouseX, mouseY, chip.x, chip.y, chip.w, chip.h)) {
            BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectClassPacket("", chip.classId, true));
            return true;
         }
      }

      return false;
   }

   private static boolean inRect(double mouseX, double mouseY, int x, int y, int w, int h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }

   private record ChipRect(String classId, int x, int y, int w, int h) {
   }
}
