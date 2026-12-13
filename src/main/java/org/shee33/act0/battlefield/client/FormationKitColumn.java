package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.FormationLoadoutDto;
import org.shee33.act0.battlefield.network.LoadoutSelectClassPacket;

/**
 * BF4 deploy-screen kit list for formation matches: one row per class with live head-counts, the
 * current class expanded into its slot loadout, and a customize button. Replaces the legacy class
 * chips and preset bar while the viewer's side fields a formation.
 *
 * <p>Static, like {@link LegacyKitColumn}: the deploy screen renders it, then forwards clicks.
 */
public final class FormationKitColumn {
   public static final int MIN_WIDTH = 150;
   public static final int MAX_WIDTH = 196;
   private static final int HEADER_H = 22;
   private static final int CLASS_ROW_H = 22;
   private static final int SLOT_ROW_H = 20;
   private static final int BUTTON_H = 18;
   private static final List<Hit> HITS = new ArrayList<>();
   @Nullable
   private static FormationLoadoutDto.ClassView hoveredClass;

   private FormationKitColumn() {
   }

   /** What a click on the column asks the deploy screen to do. */
   public record Click(boolean consumed, @Nullable String customizeClassId, @Nullable String customizeSlotId) {
      static final Click NONE = new Click(false, null, null);
      static final Click CONSUMED = new Click(true, null, null);
   }

   private record Hit(int x, int y, int w, int h, String classId, @Nullable String slotId, boolean customize) {
   }

   public static boolean isActive() {
      return ClientFormationLoadout.current() != null;
   }

   /** Column width for a screen width: about a quarter, clamped. */
   public static int widthFor(int screenWidth) {
      return Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, screenWidth / 4));
   }

   public static void render(GuiGraphics gg, Font font, int x, int y, int w, int h, int mouseX, int mouseY) {
      HITS.clear();
      hoveredClass = null;
      FormationLoadoutDto loadout = ClientFormationLoadout.current();
      if (loadout == null) {
         return;
      }

      Bf4Style.panel(gg, x, y, w, h);
      gg.fill(x, y, x + 3, y + HEADER_H, Bf4Style.opaque(loadout.color()));
      gg.drawString(font, "本方编制", x + 8, y + 3, Bf4Style.TEXT_MUTED, false);
      gg.drawString(font, PixelTheme.fit(font, loadout.formationName(), w - 14), x + 8, y + 12, Bf4Style.TEXT, false);

      int buttonY = y + h - BUTTON_H - 6;
      int cursorY = y + HEADER_H + 4;
      int classRowsH = loadout.classes().size() * (CLASS_ROW_H + 2);
      FormationLoadoutDto.ClassView current = ClientFormationLoadout.classView(loadout.selectedClassId());
      int slotsH = current == null ? 0 : current.slots().size() * SLOT_ROW_H + 6;
      // Expanded loadout only when everything fits; otherwise the class list wins.
      boolean expand = cursorY + classRowsH + slotsH <= buttonY - 4;

      for (FormationLoadoutDto.ClassView view : loadout.classes()) {
         if (cursorY + CLASS_ROW_H > buttonY - 4) {
            break;
         }

         boolean selected = view.id().equals(loadout.selectedClassId());
         boolean hovered = inside(mouseX, mouseY, x + 4, cursorY, w - 8, CLASS_ROW_H);
         Bf4Style.RowState state = selected ? Bf4Style.RowState.SELECTED : !view.selectable() ? Bf4Style.RowState.DISABLED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int textColor = Bf4Style.row(gg, x + 4, cursorY, w - 8, CLASS_ROW_H, state);
         if (selected) {
            Bf4Style.currentMarker(gg, x + 4, cursorY, CLASS_ROW_H);
         }

         FormationWidgets.classBadge(gg, font, x + 10, cursorY + 4, 14, view.icon(), view.role(), view.name());
         String count = countText(view);
         int countW = font.width(count);
         gg.drawString(font, PixelTheme.fit(font, view.name(), w - 44 - countW), x + 29, cursorY + 7, textColor, false);
         int countColor = selected ? Bf4Style.TEXT_ON_LIGHT : !view.selectable() ? Bf4Style.ENEMY : Bf4Style.TEXT_DIM;
         gg.drawString(font, count, x + w - 10 - countW, cursorY + 7, countColor, false);
         HITS.add(new Hit(x + 4, cursorY, w - 8, CLASS_ROW_H, view.id(), null, false));
         if (hovered) {
            hoveredClass = view;
         }

         cursorY += CLASS_ROW_H + 2;
         if (selected && expand) {
            cursorY = renderSlots(gg, font, view, x + 4, cursorY, w - 8, mouseX, mouseY);
         }
      }

      boolean buttonHovered = inside(mouseX, mouseY, x + 6, buttonY, w - 12, BUTTON_H);
      Bf4Style.button(gg, font, x + 6, buttonY, w - 12, BUTTON_H, "自定义配装  [C]", buttonHovered, current != null, false);
      if (current != null) {
         HITS.add(new Hit(x + 6, buttonY, w - 12, BUTTON_H, current.id(), null, true));
      }
   }

   private static int renderSlots(GuiGraphics gg, Font font, FormationLoadoutDto.ClassView view, int x, int y, int w, int mouseX, int mouseY) {
      int cursorY = y + 2;
      for (FormationLoadoutDto.SlotView slot : view.slots()) {
         boolean hovered = inside(mouseX, mouseY, x, cursorY, w, SLOT_ROW_H);
         if (hovered) {
            gg.fill(x, cursorY, x + w, cursorY + SLOT_ROW_H, Bf4Style.ROW_HOVER);
         }

         FormationLoadoutDto.OptionView picked = pickedOption(slot);
         LoadoutSlot loadoutSlot = LoadoutSlot.byId(slot.slotId());
         String slotName = loadoutSlot == null ? slot.slotId() : loadoutSlot.displayName();
         if (picked == null) {
            gg.drawString(font, slotName, x + 24, cursorY + 6, Bf4Style.TEXT_MUTED, false);
            gg.drawString(font, "空", x + w - 6 - font.width("空"), cursorY + 6, Bf4Style.TEXT_MUTED, false);
         } else {
            ClientItemIcons.draw(gg, ClientItemIcons.stack(slot.slotId(), picked.itemId(), picked.nbt()), x + 4, cursorY + 2, 1.0F);
            String label = ClientItemIcons.label(picked.label(), slot.slotId(), picked.itemId(), picked.nbt());
            String suffix = picked.count() > 1 ? " ×" + picked.count() : "";
            int slotNameW = font.width(slotName);
            gg.drawString(font, slotName, x + 24, cursorY + 6, Bf4Style.TEXT_MUTED, false);
            gg.drawString(font, PixelTheme.fit(font, label + suffix, w - 32 - slotNameW), x + 30 + slotNameW, cursorY + 6, Bf4Style.TEXT, false);
         }

         HITS.add(new Hit(x, cursorY, w, SLOT_ROW_H, view.id(), slot.slotId(), true));
         cursorY += SLOT_ROW_H;
      }

      gg.fill(x, cursorY + 2, x + w, cursorY + 3, Bf4Style.HAIRLINE);
      return cursorY + 6;
   }

   /** Called last in the deploy screen's render so the tooltip draws above the map. */
   public static void renderTooltip(GuiGraphics gg, Font font, int mouseX, int mouseY) {
      FormationLoadoutDto.ClassView view = hoveredClass;
      if (view == null) {
         return;
      }

      List<Component> lines = new ArrayList<>();
      lines.add(Component.literal(view.name()));
      if (!view.description().isBlank()) {
         lines.add(Component.literal("§7" + view.description()));
      }

      lines.add(Component.literal("§8人数上限：" + FormationWidgets.capsText(view.maxPlayers(), view.maxPerSquad())));
      if (!view.selectable() && !view.reason().isBlank()) {
         lines.add(Component.literal("§c" + view.reason()));
      }

      gg.renderComponentTooltip(font, lines, mouseX, mouseY);
   }

   /** Handles a left click; selecting a class goes through the deploy-screen class packet. */
   public static Click handleClick(double mouseX, double mouseY) {
      for (Hit hit : HITS) {
         if (!inside(mouseX, mouseY, hit.x, hit.y, hit.w, hit.h)) {
            continue;
         }

         if (hit.customize) {
            return new Click(true, hit.classId, hit.slotId);
         }

         FormationLoadoutDto.ClassView view = ClientFormationLoadout.classView(hit.classId);
         if (view != null && view.selectable()) {
            BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectClassPacket("", hit.classId, true));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         }

         return Click.CONSUMED;
      }

      return Click.NONE;
   }

   /** "3/6" with a per-side cap, else the plain count. */
   private static String countText(FormationLoadoutDto.ClassView view) {
      return view.maxPlayers() > 0 ? view.sideCount() + "/" + view.maxPlayers() : String.valueOf(view.sideCount());
   }

   @Nullable
   static FormationLoadoutDto.OptionView pickedOption(FormationLoadoutDto.SlotView slot) {
      for (FormationLoadoutDto.OptionView option : slot.options()) {
         if (option.id().equals(slot.pickedId())) {
            return option;
         }
      }

      return null;
   }

   private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }
}
