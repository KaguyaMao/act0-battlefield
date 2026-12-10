package org.shee33.act0.battlefield.client;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.ClassPresetsDto;
import org.shee33.act0.battlefield.network.DeployLoadoutDto;
import org.shee33.act0.battlefield.network.DeploySlotDto;
import org.shee33.act0.battlefield.network.FactionPresetsDto;
import org.shee33.act0.battlefield.network.LoadoutConfigDto;
import org.shee33.act0.battlefield.network.LoadoutPresetPreviewDto;
import org.shee33.act0.battlefield.network.LoadoutSelectPresetPacket;

public final class DeployPresetDropdown {
   private static final int BTN_H = 22;
   private static final int ITEM_H = 22;
   private static final int MAX_POPUP_H = 168;
   private static final int SCROLLBAR_W = 4;
   private static final int HORIZ_PAD = 12;
   private static final int CHEVRON_GAP = 6;
   private static final int BORDER_THICKNESS = 1;
   private static final int BG_BTN = -871756270;
   private static final int BG_POPUP = -301330926;
   private static final int BORDER_BTN = 872415231;
   private static final int BORDER_POPUP = 1442840575;
   private static final int HOVER_BG = 872415231;
   private static final int SELECTED_BG = 1431283967;
   private static final int TEXT_MAIN = -1511950;
   private static final int TEXT_DIM = -7696231;
   private static final int TEXT_SELECTED = -10390;
   private static final long FADE_MS = 150L;
   private static final int CARD_ROW_H = 11;
   private static final int CARD_PAD = 8;
   private static final String[] ARMOR_LABELS = new String[]{"头盔", "胸甲", "护腿", "靴子"};
   private static boolean open;
   private static long animStartedAt;
   private static boolean animOpening;
   private static float alpha;
   private static int scrollOffset;
   private static int lastBtnX;
   private static int lastBtnY;
   private static int lastBtnW;

   private DeployPresetDropdown() {
   }

   public static int barHeight() {
      return 22;
   }

   public static void onOpened() {
      open = false;
      animStartedAt = 0L;
      animOpening = false;
      alpha = 0.0F;
      scrollOffset = 0;
   }

   public static void onClosed() {
      open = false;
      animStartedAt = 0L;
      alpha = 0.0F;
      scrollOffset = 0;
   }

   public static boolean handleClick(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      }

      if (open) {
         if (inRect(mouseX, mouseY, lastBtnX, lastBtnY, lastBtnW, 22)) {
            toggleOpen();
            return true;
         }

         int popupH = currentPopupHeight();
         int px = lastBtnX;
         int py = lastBtnY - popupH - 2;
         if (inRect(mouseX, mouseY, px, py, lastBtnW, popupH)) {
            int idx = pickIndex((int)mouseY - py);
            List<LoadoutPresetPreviewDto> presets = currentPresets();
            if (idx >= 0 && idx < presets.size()) {
               selectPreset(presets.get(idx));
            }

            toggleOpen();
            return true;
         } else {
            open = false;
            animStartedAt = System.currentTimeMillis();
            animOpening = false;
            return true;
         }
      } else if (inRect(mouseX, mouseY, lastBtnX, lastBtnY, lastBtnW, 22)) {
         toggleOpen();
         return true;
      } else {
         return false;
      }
   }

   public static boolean handleScroll(double scrollDelta) {
      if (open && scrollDelta != 0.0) {
         List<LoadoutPresetPreviewDto> presets = currentPresets();
         int rows = presets.size();
         int popupH = currentPopupHeight();
         int visibleItems = popupH / 22;
         if (rows <= visibleItems) {
            return true;
         }

         int dir = scrollDelta > 0.0 ? -1 : 1;
         int newOffset = Math.max(0, Math.min(rows - visibleItems, scrollOffset + dir));
         if (newOffset != scrollOffset) {
            scrollOffset = newOffset;
         }

         return true;
      } else {
         return false;
      }
   }

   public static void close() {
      if (open) {
         open = false;
         animStartedAt = System.currentTimeMillis();
         animOpening = false;
      }
   }

   public static boolean handleEscape() {
      if (open) {
         open = false;
         animStartedAt = System.currentTimeMillis();
         animOpening = false;
         return true;
      } else {
         return false;
      }
   }

   public static void render(GuiGraphics gg, Font font, int screenW, int bottomY, int mouseX, int mouseY) {
      advanceAnim();
      DeployLoadoutDto loadout = ClientDeployLoadout.get();
      boolean hasSelection = loadout != null && !loadout.presetId().isEmpty();
      String name = hasSelection && !loadout.presetName().isBlank() ? loadout.presetName() : "未命名配装";
      int textW = font.m_92895_(name);
      int chevronW = font.m_92895_("▼");
      int btnW = 12 + textW + 6 + chevronW + 12;
      int btnX = screenW / 2 - btnW / 2;
      int btnY = bottomY - 22;
      lastBtnX = btnX;
      lastBtnY = btnY;
      lastBtnW = btnW;
      List<LoadoutPresetPreviewDto> presets = currentPresets();
      int popupH = Math.round(currentPopupHeight() * Math.max(0.35F, alpha));
      if (alpha > 0.01F && !presets.isEmpty()) {
         int popX = btnX;
         int popY = btnY - popupH - 2;
         int popW = btnW;
         int a = (int)(alpha * 255.0F);
         int bg = a << 24 | 658962;
         int border = (int)(alpha * 85.0F) << 24 | 16777215;
         gg.m_280509_(popX, popY, popX + popW, popY + popupH, bg);
         gg.m_280509_(popX, popY, popX + popW, popY + 1, border);
         gg.m_280509_(popX, popY + popupH - 1, popX + popW, popY + popupH, border);
         gg.m_280509_(popX, popY, popX + 1, popY + popupH, border);
         gg.m_280509_(popX + popW - 1, popY, popX + popW, popY + popupH, border);
         int visibleItems = popupH / 22;
         int endIdx = Math.min(presets.size(), scrollOffset + visibleItems);
         String selectedId = hasSelection ? loadout.presetId() : "";

         for (int i = scrollOffset; i < endIdx; i++) {
            LoadoutPresetPreviewDto p = presets.get(i);
            int rowY = popY + (i - scrollOffset) * 22;
            boolean selected = p.id().equals(selectedId);
            boolean hovered = !selected && inRect(mouseX, mouseY, popX, rowY, popW, 22);
            if (selected) {
               gg.m_280509_(popX + 1, rowY, popX + popW - 1, rowY + 22, (int)(alpha * 85.0F) << 24 | 5220607);
            } else if (hovered) {
               gg.m_280509_(popX + 1, rowY, popX + popW - 1, rowY + 22, (int)(alpha * 51.0F) << 24 | 16777215);
            }

            String label = p.displayName().isBlank() ? "未命名配装" : p.displayName();
            int fg = selected ? -10390 : -1511950;
            gg.m_280056_(font, label, popX + 12, rowY + 7 + 1, a << 24 | fg & 16777215, false);
         }

         if (presets.size() > visibleItems) {
            int trackX = popX + popW - 4 - 1;
            int trackY = popY + 1;
            int trackH = popupH - 2;
            gg.m_280509_(trackX, trackY, trackX + 4, trackY + trackH, (int)(alpha * 51.0F) << 24 | 16777215);
            int thumbH = Math.max(8, trackH * visibleItems / presets.size());
            int thumbY = trackY + (int)((long)scrollOffset * (trackH - thumbH) / Math.max(1, presets.size() - visibleItems));
            gg.m_280509_(trackX, thumbY, trackX + 4, thumbY + thumbH, (int)(alpha * 136.0F) << 24 | 16777215);
         }

         drawDetailCard(gg, font, presets, popX, popY, popW, popupH, mouseX, mouseY, alpha, screenW, selectedId);
      }

      int btnAlpha = Math.max(176, (int)(alpha * 204.0F + 51.0F));
      int btnBg = Math.min(255, btnAlpha) << 24 | 658962;
      int btnBorder = (int)((0.4F + alpha * 0.6F) * 68.0F) << 24 | 16777215;
      gg.m_280509_(btnX, btnY, btnX + btnW, btnY + 22, btnBg);
      gg.m_280509_(btnX, btnY, btnX + btnW, btnY + 1, btnBorder);
      gg.m_280509_(btnX, btnY + 22 - 1, btnX + btnW, btnY + 22, btnBorder);
      gg.m_280509_(btnX, btnY, btnX + 1, btnY + 22, btnBorder);
      gg.m_280509_(btnX + btnW - 1, btnY, btnX + btnW, btnY + 22, btnBorder);
      int textColor = hasSelection ? -1511950 : -7696231;
      float textA = Math.min(1.0F, 0.6F + alpha * 0.4F);
      gg.m_280056_(font, name, btnX + 12, btnY + 7 + 1, (int)(textA * 255.0F) << 24 | textColor & 16777215, false);
      int chevronColor = open ? -10390 : -7696231;
      gg.m_280056_(font, "▼", btnX + btnW - 12 - chevronW, btnY + 7 + 1, (int)(textA * 255.0F) << 24 | chevronColor & 16777215, false);
   }

   private static void drawDetailCard(
      GuiGraphics gg,
      Font font,
      List<LoadoutPresetPreviewDto> presets,
      int popX,
      int popY,
      int popW,
      int popupH,
      int mouseX,
      int mouseY,
      float alpha,
      int screenW,
      String selectedId
   ) {
      LoadoutPresetPreviewDto target = null;
      if (inRect(mouseX, mouseY, popX, popY, popW, popupH)) {
         int idx = pickIndex(mouseY - popY);
         if (idx >= 0 && idx < presets.size()) {
            target = presets.get(idx);
         }
      }

      if (target == null) {
         for (LoadoutPresetPreviewDto p : presets) {
            if (p.id().equals(selectedId)) {
               target = p;
               break;
            }
         }
      }

      if (target != null) {
         List<LoadoutSlot> slots = LoadoutPresetDef.PRESET_SLOTS;
         List<String> armor = target.armor();
         int rows = slots.size() + ARMOR_LABELS.length;
         String[] labels = new String[rows];
         String[] values = new String[rows];
         int labelW = 0;
         int valueW = 0;

         for (int i = 0; i < slots.size(); i++) {
            labels[i] = slots.get(i).displayName();
            values[i] = slotItemName(target, slots.get(i));
         }

         for (int i = 0; i < ARMOR_LABELS.length; i++) {
            labels[slots.size() + i] = ARMOR_LABELS[i];
            values[slots.size() + i] = i < armor.size() ? ClientNames.itemName(armor.get(i)) : "";
         }

         for (int i = 0; i < rows; i++) {
            labelW = Math.max(labelW, font.m_92895_(labels[i]));
            valueW = Math.max(valueW, font.m_92895_(values[i]));
         }

         int labelColW = labelW + 8;
         String title = target.displayName().isBlank() ? "未命名配装" : target.displayName();
         int cardW = Math.max(labelColW + valueW, font.m_92895_(title)) + 16;
         int sepGap = 3;
         int cardH = 31 + slots.size() * 11 + sepGap * 2 + ARMOR_LABELS.length * 11;
         int cardX = popX + popW + 6;
         if (cardX + cardW > screenW - 4) {
            cardX = popX - cardW - 6;
         }

         if (cardX < 4) {
            cardX = 4;
         }

         int cardY = popY + popupH - cardH;
         int a = (int)(alpha * 255.0F);
         int dimA = (int)(alpha * 176.0F);
         gg.m_280509_(cardX, cardY, cardX + cardW, cardY + cardH, a << 24 | 658962);
         int border = (int)(alpha * 85.0F) << 24 | 16777215;
         gg.m_280509_(cardX, cardY, cardX + cardW, cardY + 1, border);
         gg.m_280509_(cardX, cardY + cardH - 1, cardX + cardW, cardY + cardH, border);
         gg.m_280509_(cardX, cardY, cardX + 1, cardY + cardH, border);
         gg.m_280509_(cardX + cardW - 1, cardY, cardX + cardW, cardY + cardH, border);
         int textX = cardX + 8;
         int y = cardY + 8;
         gg.m_280056_(font, title, textX, y, a << 24 | 15265266, false);
         y += 15;
         int sep = (int)(alpha * 102.0F) << 24 | 3815994;
         int sepW = Math.max(40, cardW - 16);

         for (int i = 0; i < rows; i++) {
            if (i == slots.size()) {
               gg.m_280509_(textX, y + 1, textX + sepW, y + 2, sep);
               y += sepGap * 2;
            }

            gg.m_280056_(font, labels[i], textX, y, dimA << 24 | 9080985, false);
            String value = values[i];
            if (value.isEmpty()) {
               gg.m_280056_(font, "—", textX + labelColW, y, (int)(alpha * 136.0F) << 24 | 9080985, false);
            } else {
               gg.m_280056_(font, value, textX + labelColW, y, a << 24 | 15265266, false);
            }

            y += 11;
         }
      }
   }

   private static String slotItemName(LoadoutPresetPreviewDto preset, LoadoutSlot slot) {
      for (DeploySlotDto dto : preset.slots()) {
         if (dto.slotIndex() == slot.hotbarIndex() && !dto.itemId().isEmpty()) {
            return ClientNames.itemName(dto.itemId(), dto.displayKey());
         }
      }

      return "";
   }

   private static void advanceAnim() {
      long now = System.currentTimeMillis();
      if (animStartedAt == 0L) {
         alpha = open ? 1.0F : 0.0F;
      } else {
         long elapsed = now - animStartedAt;
         float t = Math.min(1.0F, (float)elapsed / 150.0F);
         alpha = animOpening ? t : 1.0F - t;
         if (t >= 1.0F) {
            animStartedAt = 0L;
            alpha = open ? 1.0F : 0.0F;
         }
      }
   }

   private static void toggleOpen() {
      open = !open;
      animStartedAt = System.currentTimeMillis();
      animOpening = open;
      if (open) {
         scrollOffset = 0;
      }
   }

   private static int currentPopupHeight() {
      int rows = currentPresets().size();
      return rows == 0 ? 0 : Math.min(168, rows * 22);
   }

   private static int pickIndex(int relY) {
      int row = relY / 22;
      int idx = scrollOffset + row;
      List<LoadoutPresetPreviewDto> presets = currentPresets();
      return idx >= 0 && idx < presets.size() ? idx : -1;
   }

   private static List<LoadoutPresetPreviewDto> currentPresets() {
      LoadoutConfigDto config = ClientLoadoutConfig.get();
      DeployLoadoutDto loadout = ClientDeployLoadout.get();
      if (config != null && loadout != null) {
         String factionId = playerFactionId();
         if (factionId == null) {
            return Collections.emptyList();
         }

         String classId = loadout.classId();

         for (FactionPresetsDto fp : config.factions()) {
            if (fp.factionId().equals(factionId)) {
               for (ClassPresetsDto cp : fp.classes()) {
                  if (cp.classId().equals(classId)) {
                     return cp.presets();
                  }
               }
            }
         }

         return Collections.emptyList();
      } else {
         return Collections.emptyList();
      }
   }

   private static String playerFactionId() {
      BattleHudDto hud = ClientBattleHud.hud();
      if (hud == null) {
         return null;
      } else {
         int myFaction = hud.myFaction();
         if (myFaction == 1) {
            return "ALPHA";
         } else {
            return myFaction == 2 ? "BRAVO" : null;
         }
      }
   }

   private static void selectPreset(LoadoutPresetPreviewDto preset) {
      DeployLoadoutDto loadout = ClientDeployLoadout.get();
      String factionId = playerFactionId();
      if (loadout != null && factionId != null) {
         BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectPresetPacket("", factionId, loadout.classId(), preset.id()));
      }
   }

   private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }
}
