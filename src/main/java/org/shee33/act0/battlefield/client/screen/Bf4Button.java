package org.shee33.act0.battlefield.client.screen;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * Vanilla button (focus, keyboard activation, narration) drawn in the {@link Bf4Style} look.
 * Labels and the "selected" state are suppliers so toggles and counters stay current without
 * rebuilding widgets.
 */
public final class Bf4Button extends AbstractButton {
   public enum Kind {
      /** Orange call to action (save, deploy). */
      PRIMARY,
      /** Outlined button. */
      SECONDARY,
      /** Toggle chip: white when selected. */
      TOGGLE,
      /** Colour swatch: filled with {@code swatchColor}, outlined white when selected. */
      SWATCH
   }

   private final Supplier<String> label;
   private final Runnable onPress;
   private final Kind kind;
   private final BooleanSupplier selected;
   private int swatchColor;

   public Bf4Button(int x, int y, int w, int h, Supplier<String> label, Kind kind, BooleanSupplier selected, Runnable onPress) {
      super(x, y, w, h, Component.literal(label.get()));
      this.label = label;
      this.kind = kind;
      this.selected = selected;
      this.onPress = onPress;
   }

   public static Bf4Button of(int x, int y, int w, int h, String label, Kind kind, Runnable onPress) {
      return new Bf4Button(x, y, w, h, () -> label, kind, () -> false, onPress);
   }

   public static Bf4Button toggle(int x, int y, int w, int h, String label, BooleanSupplier selected, Runnable onPress) {
      return new Bf4Button(x, y, w, h, () -> label, Kind.TOGGLE, selected, onPress);
   }

   /** @param rgb 0xRRGGBB */
   public static Bf4Button swatch(int x, int y, int size, int rgb, BooleanSupplier selected, Runnable onPress) {
      Bf4Button button = new Bf4Button(x, y, size, size, () -> String.format("#%06X", rgb & 0xFFFFFF), Kind.SWATCH, selected, onPress);
      button.swatchColor = Bf4Style.opaque(rgb);
      return button;
   }

   @Override
   public void onPress() {
      this.onPress.run();
   }

   @Override
   protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      String text = this.label.get();
      this.setMessage(Component.literal(text));
      boolean hovered = this.isHoveredOrFocused();
      var font = Minecraft.getInstance().font;
      if (this.kind == Kind.SWATCH) {
         boolean on = this.selected.getAsBoolean();
         gg.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, this.swatchColor);
         Bf4Style.outline(gg, this.getX(), this.getY(), this.width, this.height, on ? Bf4Style.ROW_SELECTED : hovered ? Bf4Style.HAIRLINE_STRONG : 0x60000000);
         if (on) {
            Bf4Style.outline(gg, this.getX() + 1, this.getY() + 1, this.width - 2, this.height - 2, Bf4Style.ROW_SELECTED);
         }

         return;
      }

      if (this.kind == Kind.TOGGLE) {
         boolean on = this.selected.getAsBoolean();
         Bf4Style.RowState state = on ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int color = Bf4Style.row(gg, this.getX(), this.getY(), this.width, this.height, state);
         Bf4Style.outline(gg, this.getX(), this.getY(), this.width, this.height, on ? Bf4Style.ROW_SELECTED : Bf4Style.HAIRLINE);
         String fitted = PixelTheme.fit(font, text, this.width - 6);
         gg.drawString(font, fitted, this.getX() + (this.width - font.width(fitted)) / 2, this.getY() + (this.height - 8) / 2, this.active ? color : Bf4Style.TEXT_MUTED, false);
         return;
      }

      Bf4Style.button(gg, font, this.getX(), this.getY(), this.width, this.height, text, hovered, this.active, this.kind == Kind.PRIMARY);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }
}
