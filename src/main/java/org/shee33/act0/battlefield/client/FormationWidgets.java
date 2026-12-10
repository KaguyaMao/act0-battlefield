package org.shee33.act0.battlefield.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.network.FormationCardDto;

/**
 * Drawing pieces shared by the formation screens: class badges, vote tiles and the large
 * formation card used while waiting and at the reveal.
 */
public final class FormationWidgets {
   /** Image ids already checked against the resource manager: id → exists. */
   private static final Map<String, Boolean> IMAGE_EXISTS = new HashMap<>();

   private FormationWidgets() {
   }

   /** Badge colour per base role, so the four roles read apart at a glance. */
   public static int roleColor(String roleOrIcon) {
      SoldierClass role = SoldierClass.byId(roleOrIcon);
      if (role == null) {
         return 0xFF6C7A86;
      }

      return switch (role) {
         case ASSAULT -> 0xFFD9653B;
         case RECON -> 0xFF5FA8D3;
         case MEDIC -> 0xFF6DBF67;
         case ENGINEER -> 0xFFE0B341;
      };
   }

   /**
    * Square class badge. A role id as icon shows the class name's first character on the role
    * colour; any other icon text (e.g. "★") is drawn as-is on a neutral tile.
    */
   public static void classBadge(GuiGraphics gg, Font font, int x, int y, int size, String icon, String role, String name) {
      boolean roleIcon = SoldierClass.byId(icon) != null;
      String glyph = roleIcon ? firstCodePoint(name) : firstCodePoint(icon);
      int color = roleColor(roleIcon ? icon : role);
      gg.fill(x, y, x + size, y + size, color);
      gg.fill(x, y + size - 2, x + size, y + size, 0x40000000);
      gg.drawString(font, glyph, x + (size - font.width(glyph)) / 2, y + (size - 8) / 2, 0xFFFFFFFF, false);
   }

   private static String firstCodePoint(String text) {
      if (text == null || text.isEmpty()) {
         return "?";
      }

      return new String(Character.toChars(text.codePointAt(0)));
   }

   /** Draws a formation's selection image stretched into the box; false when it has none. */
   public static boolean drawImage(GuiGraphics gg, String image, int x, int y, int w, int h) {
      if (image == null || image.isBlank()) {
         return false;
      }

      ResourceLocation id = ResourceLocation.tryParse(image);
      if (id == null) {
         return false;
      }

      boolean exists = IMAGE_EXISTS.computeIfAbsent(image, key -> Minecraft.getInstance().getResourceManager().getResource(id).isPresent());
      if (!exists) {
         return false;
      }

      gg.blit(id, x, y, 0.0F, 0.0F, w, h, w, h);
      return true;
   }

   /** Image area: the formation image, else a colour wash with the formation's icon / short name. */
   public static void imageArea(GuiGraphics gg, Font font, FormationCardDto card, int x, int y, int w, int h) {
      if (drawImage(gg, card.image(), x, y, w, h)) {
         return;
      }

      int color = Bf4Style.opaque(card.color());
      gg.fillGradient(x, y, x + w, y + h, Bf4Style.withAlpha(color, 0x70), Bf4Style.withAlpha(color, 0x10));
      String glyph = card.icon().isBlank() ? card.shortName() : card.icon();
      float scale = card.icon().isBlank() ? 2.0F : 3.0F;
      while (scale > 1.0F && Bf4Style.scaledWidth(font, glyph, scale) > w - 8) {
         scale -= 0.5F;
      }

      glyph = PixelTheme.fit(font, glyph, Math.round((w - 8) / scale));
      int textW = Bf4Style.scaledWidth(font, glyph, scale);
      int textH = Math.round(8 * scale);
      Bf4Style.scaledText(gg, font, glyph, x + (w - textW) / 2, y + (h - textH) / 2, scale, 0xE0FFFFFF);
   }

   public static List<FormattedCharSequence> wrap(Font font, String text, int width, int maxLines) {
      List<FormattedCharSequence> lines = font.split(Component.literal(text == null ? "" : text), Math.max(10, width));
      return lines.size() <= maxLines ? lines : lines.subList(0, maxLines);
   }

   /** "≤6/方 · ≤1/队", or "不限" when uncapped. */
   public static String capsText(int maxPlayers, int maxPerSquad) {
      if (maxPlayers <= 0 && maxPerSquad <= 0) {
         return "不限";
      }

      StringBuilder text = new StringBuilder();
      if (maxPlayers > 0) {
         text.append("≤").append(maxPlayers).append("/方");
      }

      if (maxPerSquad > 0) {
         if (!text.isEmpty()) {
            text.append(" · ");
         }

         text.append("≤").append(maxPerSquad).append("/队");
      }

      return text.toString();
   }

   /**
    * Vote tile in the candidate grid.
    *
    * @param index    0-based; tiles 1-9 show their number key
    * @param votes    votes this candidate has
    * @param maxVotes most votes any candidate has (bar scale)
    * @param mine     the viewer voted for this one
    * @param focused  hovered or keyboard-focused
    */
   public static void voteTile(
      GuiGraphics gg, Font font, FormationCardDto card, int x, int y, int w, int h, int index, int votes, int maxVotes, boolean mine, boolean focused
   ) {
      gg.fill(x, y, x + w, y + h, focused ? 0xD81A2026 : Bf4Style.PANEL);
      gg.fill(x, y, x + w, y + 3, Bf4Style.opaque(card.color()));
      int imageH = Math.max(28, Math.round(h * 0.36F));
      imageArea(gg, font, card, x, y + 3, w, imageH);
      if (index < 9) {
         Bf4Style.keyHint(gg, font, x + 4, y + 7, String.valueOf(index + 1), "");
      }

      int textX = x + 6;
      int textW = w - 12;
      int cursorY = y + 3 + imageH + 5;
      gg.drawString(font, PixelTheme.fit(font, card.name(), textW), textX, cursorY, Bf4Style.TEXT, false);
      cursorY += 11;
      gg.drawString(font, PixelTheme.fit(font, card.factionId(), textW), textX, cursorY, Bf4Style.TEXT_MUTED, false);
      cursorY += 12;
      int footerTop = y + h - 16;
      int descLines = Math.max(0, Math.min(3, (footerTop - 12 - cursorY) / 10));
      for (FormattedCharSequence line : wrap(font, card.description(), textW, descLines)) {
         gg.drawString(font, line, textX, cursorY, Bf4Style.TEXT_DIM, false);
         cursorY += 10;
      }

      if (cursorY + 10 <= footerTop) {
         String classes = card.classes().size() + " 兵种 · " + classNames(card);
         gg.drawString(font, PixelTheme.fit(font, classes, textW), textX, footerTop - 11, Bf4Style.TEXT_DIM, false);
      }

      float fraction = maxVotes <= 0 ? 0.0F : (float)votes / maxVotes;
      boolean leading = votes > 0 && votes == maxVotes;
      Bf4Style.progress(gg, x + 6, y + h - 4, w - 12, 2, fraction, leading ? Bf4Style.ACCENT : Bf4Style.TEXT_DIM);
      String voteText = votes + " 票";
      gg.drawString(font, voteText, x + w - 6 - font.width(voteText), footerTop, leading ? Bf4Style.ACCENT : Bf4Style.TEXT_DIM, false);
      if (mine) {
         gg.drawString(font, "✔ 你的选择", textX, footerTop, Bf4Style.ACCENT, false);
         Bf4Style.outline(gg, x, y, w, h, Bf4Style.ACCENT);
         Bf4Style.outline(gg, x + 1, y + 1, w - 2, h - 2, Bf4Style.ACCENT);
      } else if (focused) {
         Bf4Style.outline(gg, x, y, w, h, Bf4Style.ROW_SELECTED);
      }
   }

   private static String classNames(FormationCardDto card) {
      StringBuilder names = new StringBuilder();
      for (FormationCardDto.ClassBrief brief : card.classes()) {
         if (!names.isEmpty()) {
            names.append("、");
         }

         names.append(brief.name());
      }

      return names.toString();
   }

   /**
    * Large card for the waiting and reveal layouts.
    *
    * @param card      null draws the hidden "?" card (opponent still choosing)
    * @param sideLabel e.g. "本方 · 蓝军"
    * @param sideColor friendly or enemy colour
    * @param pulse     0..1 animation phase for the hidden card
    */
   public static void bigCard(GuiGraphics gg, Font font, FormationCardDto card, int x, int y, int w, int h, String sideLabel, int sideColor, float pulse) {
      gg.fill(x, y, x + w, y + h, Bf4Style.PANEL);
      gg.fill(x, y, x + w, y + 2, sideColor);
      gg.drawString(font, PixelTheme.fit(font, sideLabel, w - 12), x + 6, y + 6, sideColor, false);
      int bodyTop = y + 18;
      if (card == null) {
         int alpha = 0x60 + Math.round(0x60 * pulse);
         String mark = "?";
         float scale = 5.0F;
         int markW = Bf4Style.scaledWidth(font, mark, scale);
         Bf4Style.scaledText(gg, font, mark, x + (w - markW) / 2, bodyTop + (h - 18) / 2 - 30, scale, Bf4Style.withAlpha(0xFFFFFF, alpha));
         String waiting = "正在选择编制…";
         gg.drawString(font, waiting, x + (w - font.width(waiting)) / 2, bodyTop + (h - 18) / 2 + 16, Bf4Style.TEXT_DIM, false);
         return;
      }

      gg.fill(x, bodyTop, x + w, bodyTop + 2, Bf4Style.opaque(card.color()));
      int imageH = Math.max(34, Math.round(h * 0.32F));
      imageArea(gg, font, card, x, bodyTop + 2, w, imageH);
      int textX = x + 8;
      int textW = w - 16;
      int cursorY = bodyTop + 2 + imageH + 6;
      float nameScale = Bf4Style.scaledWidth(font, card.name(), 1.5F) <= textW ? 1.5F : 1.0F;
      Bf4Style.scaledText(gg, font, PixelTheme.fit(font, card.name(), Math.round(textW / nameScale)), textX, cursorY, nameScale, Bf4Style.TEXT);
      cursorY += Math.round(10 * nameScale) + 2;
      gg.drawString(font, PixelTheme.fit(font, card.factionId(), textW), textX, cursorY, Bf4Style.TEXT_MUTED, false);
      cursorY += 12;
      int bottom = y + h - 6;
      int descLines = Math.max(0, Math.min(4, (bottom - cursorY - 14 * Math.min(4, card.classes().size())) / 10));
      for (FormattedCharSequence line : wrap(font, card.description(), textW, descLines)) {
         gg.drawString(font, line, textX, cursorY, Bf4Style.TEXT_DIM, false);
         cursorY += 10;
      }

      cursorY += 4;
      gg.fill(textX, cursorY - 2, textX + textW, cursorY - 1, Bf4Style.HAIRLINE);
      for (FormationCardDto.ClassBrief brief : card.classes()) {
         if (cursorY + 12 > bottom) {
            break;
         }

         classBadge(gg, font, textX, cursorY, 12, brief.icon(), brief.icon(), brief.name());
         gg.drawString(font, PixelTheme.fit(font, brief.name(), textW / 2), textX + 16, cursorY + 2, Bf4Style.TEXT, false);
         String caps = capsText(brief.maxPlayers(), brief.maxPerSquad());
         gg.drawString(font, caps, textX + textW - font.width(caps), cursorY + 2, Bf4Style.TEXT_DIM, false);
         cursorY += 14;
      }
   }
}
