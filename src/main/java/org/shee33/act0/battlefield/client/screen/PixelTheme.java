package org.shee33.act0.battlefield.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class PixelTheme {
   public static final int PANEL_BG = -267645422;
   public static final int BORDER_DARK = -15065564;
   public static final int BEVEL_LIGHT = -11906468;
   public static final int BEVEL_SHADOW = -14144462;
   public static final int TEXT = -1644832;
   public static final int TEXT_DIM = -7696504;
   public static final int ALPHA_COLOR = -11890471;
   public static final int BRAVO_COLOR = -2536886;

   private PixelTheme() {
   }

   public static void panel(GuiGraphics gg, int x, int y, int w, int h) {
      int x2 = x + w;
      int y2 = y + h;
      gg.m_280509_(x, y, x2, y2, -15065564);
      gg.m_280509_(x + 1, y + 1, x2 - 1, y2 - 1, -267645422);
      gg.m_280509_(x + 1, y + 1, x2 - 1, y + 2, -11906468);
      gg.m_280509_(x + 1, y + 1, x + 2, y2 - 1, -11906468);
      gg.m_280509_(x + 1, y2 - 2, x2 - 1, y2 - 1, -14144462);
      gg.m_280509_(x2 - 2, y + 1, x2 - 1, y2 - 1, -14144462);
   }

   public static void factionPanel(GuiGraphics gg, int x, int y, int w, int h, int accent, boolean selected, boolean hovered) {
      int x2 = x + w;
      int y2 = y + h;
      gg.m_280509_(x, y, x2, y2, -15065564);
      gg.m_280509_(x + 1, y + 1, x2 - 1, y + 5, accent);
      int body = selected ? blend(-267645422, accent, 0.28F) : (hovered ? blend(-267645422, accent, 0.14F) : -267645422);
      gg.m_280509_(x + 1, y + 5, x2 - 1, y2 - 1, body);
      if (selected) {
         gg.m_280509_(x, y, x2, y + 1, accent);
         gg.m_280509_(x, y2 - 1, x2, y2, accent);
         gg.m_280509_(x, y, x + 1, y2, accent);
         gg.m_280509_(x2 - 1, y, x2, y2, accent);
      }
   }

   public static void button(GuiGraphics gg, int x, int y, int w, int h, boolean hovered, boolean enabled) {
      int x2 = x + w;
      int y2 = y + h;
      gg.m_280509_(x, y, x2, y2, -15065564);
      int face = !enabled ? -14012880 : (hovered ? -11906468 : -12959672);
      gg.m_280509_(x + 1, y + 1, x2 - 1, y2 - 1, face);
      gg.m_280509_(x + 1, y + 1, x2 - 1, y + 2, blend(face, -1, 0.18F));
      gg.m_280509_(x + 1, y2 - 2, x2 - 1, y2 - 1, -14144462);
   }

   public static String fit(Font font, String text, int maxW) {
      String s = text == null ? "" : text;
      if (font.m_92895_(s) <= maxW) {
         return s;
      }

      int dots = font.m_92895_("..");
      return font.m_92834_(s, Math.max(0, maxW - dots)) + "..";
   }

   public static int blend(int base, int over, float t) {
      int br = base >> 16 & 0xFF;
      int bg = base >> 8 & 0xFF;
      int bb = base & 0xFF;
      int or = over >> 16 & 0xFF;
      int og = over >> 8 & 0xFF;
      int ob = over & 0xFF;
      int r = (int)(br + (or - br) * t);
      int g = (int)(bg + (og - bg) * t);
      int b = (int)(bb + (ob - bb) * t);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }
}
