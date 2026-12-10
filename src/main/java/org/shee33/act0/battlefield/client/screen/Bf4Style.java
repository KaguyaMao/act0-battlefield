package org.shee33.act0.battlefield.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Battlefield 4 menu look shared by the formation, deploy and customize screens: dark translucent
 * flat panels, hairlines instead of bevels, white inverted rows for focus, an orange accent for the
 * current choice and primary actions, friendly blue / enemy red-orange for sides.
 *
 * <p>All sizes are GUI pixels (after Minecraft's GUI scale). Colours are ARGB.
 */
public final class Bf4Style {
   /** Full-screen dim over the world behind menus. */
   public static final int SCRIM = 0xA0050709;
   public static final int PANEL = 0xC80E1216;
   public static final int PANEL_SOFT = 0x9010151A;
   public static final int HAIRLINE = 0x40FFFFFF;
   public static final int HAIRLINE_STRONG = 0x80FFFFFF;
   public static final int TEXT = 0xFFF2F4F5;
   public static final int TEXT_DIM = 0xFF9AA4AC;
   public static final int TEXT_MUTED = 0xFF5F6870;
   /** Text on an inverted (white) row. */
   public static final int TEXT_ON_LIGHT = 0xFF0E1216;
   public static final int ACCENT = 0xFFF0821E;
   public static final int ACCENT_DARK = 0xFFB85E12;
   public static final int FRIENDLY = 0xFF4FB4E6;
   public static final int ENEMY = 0xFFE6533C;
   public static final int POSITIVE = 0xFF7BC74D;
   public static final int ROW_IDLE = 0x60000000;
   public static final int ROW_HOVER = 0x30FFFFFF;
   public static final int ROW_SELECTED = 0xF0EDEFF0;
   public static final int ROW_DISABLED = 0x40000000;

   private Bf4Style() {
   }

   /** Visual state of a list row or tile. */
   public enum RowState {
      IDLE,
      HOVER,
      SELECTED,
      DISABLED
   }

   public static void scrim(GuiGraphics gg, int width, int height) {
      gg.fill(0, 0, width, height, SCRIM);
   }

   /** Flat panel with a hairline on top, the BF4 container. */
   public static void panel(GuiGraphics gg, int x, int y, int w, int h) {
      gg.fill(x, y, x + w, y + h, PANEL);
      gg.fill(x, y, x + w, y + 1, HAIRLINE);
   }

   /** One-pixel outline. */
   public static void outline(GuiGraphics gg, int x, int y, int w, int h, int color) {
      gg.fill(x, y, x + w, y + 1, color);
      gg.fill(x, y + h - 1, x + w, y + h, color);
      gg.fill(x, y + 1, x + 1, y + h - 1, color);
      gg.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
   }

   /** Row background for a state; returns the text colour to use on it. */
   public static int row(GuiGraphics gg, int x, int y, int w, int h, RowState state) {
      switch (state) {
         case SELECTED:
            gg.fill(x, y, x + w, y + h, ROW_SELECTED);
            return TEXT_ON_LIGHT;
         case HOVER:
            gg.fill(x, y, x + w, y + h, ROW_IDLE);
            gg.fill(x, y, x + w, y + h, ROW_HOVER);
            return TEXT;
         case DISABLED:
            gg.fill(x, y, x + w, y + h, ROW_DISABLED);
            return TEXT_MUTED;
         case IDLE:
         default:
            gg.fill(x, y, x + w, y + h, ROW_IDLE);
            return TEXT;
      }
   }

   /** The orange bar BF4 puts on the left of the equipped / current entry. */
   public static void currentMarker(GuiGraphics gg, int x, int y, int h) {
      gg.fill(x, y, x + 3, y + h, ACCENT);
   }

   /**
    * Button. Primary buttons (deploy, confirm) are orange with dark text; secondary ones are
    * outlined. Disabled buttons are muted and ignore hover.
    */
   public static void button(GuiGraphics gg, Font font, int x, int y, int w, int h, String label, boolean hovered, boolean enabled, boolean primary) {
      int textColor;
      if (!enabled) {
         gg.fill(x, y, x + w, y + h, 0x80202428);
         outline(gg, x, y, w, h, 0x40FFFFFF);
         textColor = TEXT_MUTED;
      } else if (primary) {
         gg.fill(x, y, x + w, y + h, hovered ? 0xFFFF9A3C : ACCENT);
         gg.fill(x, y + h - 2, x + w, y + h, ACCENT_DARK);
         textColor = TEXT_ON_LIGHT;
      } else {
         gg.fill(x, y, x + w, y + h, hovered ? ROW_SELECTED : 0x90000000);
         outline(gg, x, y, w, h, hovered ? ROW_SELECTED : HAIRLINE_STRONG);
         textColor = hovered ? TEXT_ON_LIGHT : TEXT;
      }

      String fitted = PixelTheme.fit(font, label, w - 8);
      gg.drawString(font, fitted, x + (w - font.width(fitted)) / 2, y + (h - 8) / 2, textColor, false);
   }

   /** Key prompt like "[C] 自定义"; returns the width used so hints can be laid out in a row. */
   public static int keyHint(GuiGraphics gg, Font font, int x, int y, String key, String label) {
      int keyW = Math.max(11, font.width(key) + 6);
      gg.fill(x, y, x + keyW, y + 11, 0xD0EDEFF0);
      gg.drawString(font, key, x + (keyW - font.width(key)) / 2, y + 2, TEXT_ON_LIGHT, false);
      gg.drawString(font, label, x + keyW + 4, y + 2, TEXT_DIM, false);
      return keyW + 4 + font.width(label);
   }

   /** Width {@link #keyHint} will use. */
   public static int keyHintWidth(Font font, String key, String label) {
      return Math.max(11, font.width(key) + 6) + 4 + font.width(label);
   }

   /** Horizontal bar; {@code fraction} is clamped to [0, 1]. */
   public static void progress(GuiGraphics gg, int x, int y, int w, int h, float fraction, int color) {
      float clamped = Math.max(0.0F, Math.min(1.0F, fraction));
      gg.fill(x, y, x + w, y + h, 0x50000000);
      gg.fill(x, y, x + Math.round(w * clamped), y + h, color);
   }

   /** Text drawn at an integer-friendly scale (1.5, 2, 3) with its top-left at (x, y). */
   public static void scaledText(GuiGraphics gg, Font font, String text, int x, int y, float scale, int color) {
      gg.pose().pushPose();
      gg.pose().translate(x, y, 0.0F);
      gg.pose().scale(scale, scale, 1.0F);
      gg.drawString(font, text, 0, 0, color, false);
      gg.pose().popPose();
   }

   public static int scaledWidth(Font font, String text, float scale) {
      return Math.round(font.width(text) * scale);
   }

   /** "m:ss" for a tick count (20 ticks per second), rounding up so 0:00 means time is up. */
   public static String clock(int ticks) {
      int seconds = (Math.max(0, ticks) + 19) / 20;
      return seconds / 60 + ":" + String.format("%02d", seconds % 60);
   }

   /** Opaque ARGB from a 0xRRGGBB value. */
   public static int opaque(int rgb) {
      return 0xFF000000 | rgb & 0xFFFFFF;
   }

   /** Same colour with a new alpha (0-255). */
   public static int withAlpha(int argb, int alpha) {
      return (Math.max(0, Math.min(255, alpha)) << 24) | argb & 0xFFFFFF;
   }
}
