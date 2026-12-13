package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.ClassPresetsDto;
import org.shee33.act0.battlefield.network.DeployLoadoutDto;
import org.shee33.act0.battlefield.network.DeploySlotDto;
import org.shee33.act0.battlefield.network.FactionPresetsDto;
import org.shee33.act0.battlefield.network.LoadoutConfigDto;
import org.shee33.act0.battlefield.network.LoadoutPresetPreviewDto;
import org.shee33.act0.battlefield.network.LoadoutSelectClassPacket;
import org.shee33.act0.battlefield.network.LoadoutSelectPresetPacket;

/**
 * BF4 kit column on the deploy screen for maps without formations: the four classes, the current
 * one expanded into the map's presets for the player's side, and the current preset's items.
 * Same look and size as {@link FormationKitColumn}; it replaces the old class chip bar and preset
 * drop-down, and sends the same packets they did.
 */
public final class LegacyKitColumn {
   private static final int HEADER_H = 22;
   private static final int CLASS_ROW_H = 22;
   private static final int PRESET_ROW_H = 16;
   private static final int SLOT_ROW_H = 18;
   private static final int BUTTON_H = 18;
   private static final List<Hit> HITS = new ArrayList<>();

   private LegacyKitColumn() {
   }

   private enum Kind {
      CLASS,
      PRESET,
      MANAGE
   }

   private record Hit(int x, int y, int w, int h, Kind kind, String id) {
   }

   /** What a click asks the deploy screen to do. */
   public enum Click {
      NONE,
      CONSUMED,
      OPEN_LOADOUTS
   }

   public static void render(GuiGraphics gg, Font font, int x, int y, int w, int h, int mouseX, int mouseY) {
      HITS.clear();
      Bf4Style.panel(gg, x, y, w, h);
      gg.fill(x, y, x + 3, y + HEADER_H, Bf4Style.FRIENDLY);
      gg.drawString(font, "兵种与配装", x + 8, y + 7, Bf4Style.TEXT, false);
      DeployLoadoutDto loadout = ClientDeployLoadout.get();
      if (loadout == null) {
         gg.drawString(font, "正在同步配装…", x + 8, y + HEADER_H + 8, Bf4Style.TEXT_MUTED, false);
         return;
      }

      SoldierClass current = SoldierClass.byIdOrDefault(loadout.classId());
      ClassPresetsDto presets = presetsFor(current.id());
      int buttonY = y + h - BUTTON_H - 6;
      int bottom = buttonY - 4;
      int cursorY = y + HEADER_H + 4;
      for (SoldierClass c : SoldierClass.values()) {
         if (cursorY + CLASS_ROW_H > bottom) {
            break;
         }

         boolean selected = c == current;
         boolean hovered = inside(mouseX, mouseY, x + 4, cursorY, w - 8, CLASS_ROW_H);
         Bf4Style.RowState state = selected ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int textColor = Bf4Style.row(gg, x + 4, cursorY, w - 8, CLASS_ROW_H, state);
         if (selected) {
            Bf4Style.currentMarker(gg, x + 4, cursorY, CLASS_ROW_H);
         }

         FormationWidgets.classBadge(gg, font, x + 10, cursorY + 4, 14, "", c.id(), c.displayName());
         gg.drawString(font, PixelTheme.fit(font, c.displayName(), w - 44), x + 29, cursorY + 7, textColor, false);
         HITS.add(new Hit(x + 4, cursorY, w - 8, CLASS_ROW_H, Kind.CLASS, c.id()));
         cursorY += CLASS_ROW_H + 2;
         if (selected) {
            cursorY = renderPresets(gg, font, presets, loadout, x + 4, cursorY, w - 8, bottom, mouseX, mouseY);
         }
      }

      boolean buttonHovered = inside(mouseX, mouseY, x + 6, buttonY, w - 12, BUTTON_H);
      Bf4Style.button(gg, font, x + 6, buttonY, w - 12, BUTTON_H, "配装预设  [C]", buttonHovered, true, false);
      HITS.add(new Hit(x + 6, buttonY, w - 12, BUTTON_H, Kind.MANAGE, ""));
   }

   /** Presets of the current class; under the chosen one, its items. Stops at {@code bottom}. */
   private static int renderPresets(
      GuiGraphics gg, Font font, @Nullable ClassPresetsDto presets, DeployLoadoutDto loadout, int x, int y, int w, int bottom, int mouseX, int mouseY
   ) {
      int cursorY = y;
      if (presets == null || presets.presets().isEmpty()) {
         if (cursorY + PRESET_ROW_H <= bottom) {
            gg.drawString(font, "此地图未配置预设", x + 8, cursorY + 4, Bf4Style.TEXT_MUTED, false);
            cursorY += PRESET_ROW_H;
         }

         return renderSlots(gg, font, loadout, x, cursorY, w, bottom);
      }

      String chosen = loadout.presetId().isEmpty() ? presets.selectedPresetId() : loadout.presetId();
      for (LoadoutPresetPreviewDto preset : presets.presets()) {
         if (cursorY + PRESET_ROW_H > bottom) {
            break;
         }

         boolean isChosen = preset.id().equals(chosen);
         boolean hovered = inside(mouseX, mouseY, x + 8, cursorY, w - 8, PRESET_ROW_H);
         if (isChosen || hovered) {
            gg.fill(x + 8, cursorY, x + w, cursorY + PRESET_ROW_H, isChosen ? 0x40F0821E : Bf4Style.ROW_HOVER);
         }

         if (isChosen) {
            gg.fill(x + 8, cursorY, x + 10, cursorY + PRESET_ROW_H, Bf4Style.ACCENT);
         }

         String name = preset.displayName().isBlank() ? preset.id() : preset.displayName();
         gg.drawString(font, PixelTheme.fit(font, name, w - 22), x + 14, cursorY + 4, isChosen ? Bf4Style.TEXT : Bf4Style.TEXT_DIM, false);
         HITS.add(new Hit(x + 8, cursorY, w - 8, PRESET_ROW_H, Kind.PRESET, preset.id()));
         cursorY += PRESET_ROW_H;
         if (isChosen) {
            cursorY = renderSlots(gg, font, loadout, x + 8, cursorY, w - 8, bottom);
         }
      }

      gg.fill(x, cursorY + 2, x + w, cursorY + 3, Bf4Style.HAIRLINE);
      return cursorY + 6;
   }

   /** The items the server will hand out (current deploy loadout), one row per filled slot. */
   private static int renderSlots(GuiGraphics gg, Font font, DeployLoadoutDto loadout, int x, int y, int w, int bottom) {
      int cursorY = y + 1;
      for (DeploySlotDto slot : loadout.slots()) {
         if (slot.isEmpty() || cursorY + SLOT_ROW_H > bottom) {
            continue;
         }

         LoadoutSlot loadoutSlot = LoadoutSlot.byHotbarIndex(slot.slotIndex());
         String slotId = loadoutSlot == null ? "" : loadoutSlot.id();
         ClientItemIcons.draw(gg, ClientItemIcons.stack(slotId, slot.itemId(), ""), x + 6, cursorY + 1, 1.0F);
         String label = ClientItemIcons.label("", slotId, slot.itemId(), "");
         String ammo = slot.ammo() > 0 ? " · " + slot.ammo() : "";
         gg.drawString(font, PixelTheme.fit(font, label + ammo, w - 30), x + 26, cursorY + 5, Bf4Style.TEXT, false);
         cursorY += SLOT_ROW_H;
      }

      return cursorY + 1;
   }

   public static Click handleClick(double mouseX, double mouseY) {
      for (Hit hit : HITS) {
         if (!inside(mouseX, mouseY, hit.x, hit.y, hit.w, hit.h)) {
            continue;
         }

         switch (hit.kind) {
            case CLASS -> BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectClassPacket("", hit.id, true));
            case PRESET -> selectPreset(hit.id);
            case MANAGE -> {
               return Click.OPEN_LOADOUTS;
            }
         }

         return Click.CONSUMED;
      }

      return Click.NONE;
   }

   private static void selectPreset(String presetId) {
      DeployLoadoutDto loadout = ClientDeployLoadout.get();
      String factionId = ClientPlayerFaction.id();
      if (loadout != null && factionId != null) {
         BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectPresetPacket("", factionId, loadout.classId(), presetId));
      }
   }

   @Nullable
   private static ClassPresetsDto presetsFor(String classId) {
      LoadoutConfigDto config = ClientLoadoutConfig.get();
      String factionId = ClientPlayerFaction.id();
      if (config == null || factionId == null) {
         return null;
      }

      for (FactionPresetsDto faction : config.factions()) {
         if (faction.factionId().equals(factionId)) {
            for (ClassPresetsDto presets : faction.classes()) {
               if (presets.classId().equals(classId)) {
                  return presets;
               }
            }
         }
      }

      return null;
   }

   private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }
}
