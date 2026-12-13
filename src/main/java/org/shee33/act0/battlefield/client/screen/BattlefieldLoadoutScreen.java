package org.shee33.act0.battlefield.client.screen;

import org.shee33.act0.battlefield.network.DeployStatusDto;
import org.shee33.act0.battlefield.client.ClientDeployStatus;
import org.shee33.act0.battlefield.client.ClientPlayerFaction;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.shee33.act0.battlefield.client.ClientLoadoutConfig;
import org.shee33.act0.battlefield.client.ClientNames;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.ClassPresetsDto;
import org.shee33.act0.battlefield.network.DeploySlotDto;
import org.shee33.act0.battlefield.network.FactionPresetsDto;
import org.shee33.act0.battlefield.network.LoadoutConfigDto;
import org.shee33.act0.battlefield.network.LoadoutPresetPreviewDto;
import org.shee33.act0.battlefield.network.LoadoutSelectClassPacket;
import org.shee33.act0.battlefield.network.LoadoutSelectPresetPacket;
import org.shee33.act0.battlefield.network.RequestLoadoutConfigPacket;

public final class BattlefieldLoadoutScreen extends Screen {
   private static final int PAD = 16;
   private static final int TITLE_Y = 12;
   private static final int MAP_TAB_Y = 32;
   private static final int TAB_H = 12;
   private static final int MAP_RULE_Y = 44;
   private static final int ROW_H = 18;
   private static final int SECTION_GAP = 8;
   private static final int TAB_PAD_X = 6;
   private static final int TAB_GAP = 4;
   private static final int TAB_MAX_TEXT_W = 64;
   private static final int ARROW_W = 8;
   private static final int ARROW_GAP = 4;
   private static final long FADE_MS = 220L;
   private static final int HOVER_TINT = 419430399;
   private static final int RULE_COLOR = 1715092026;
   private static final int ACCENT_BAR_W = 2;
   private final long openedAtMs = System.currentTimeMillis();
   private final List<BattlefieldLoadoutScreen.Hit> hits = new ArrayList<>();
   private int mapTabFirst;
   private String factionTab = "ALPHA";
   /** Screen to return to (the deploy screen), or null to return to the game. */
   @Nullable
   private final Screen parent;

   public BattlefieldLoadoutScreen() {
      this(null);
   }

   public BattlefieldLoadoutScreen(@Nullable Screen parent) {
      super(Component.literal("配装"));
      this.parent = parent;
      // Open on the player's own side; it used to always open on ALPHA.
      String mine = ClientPlayerFaction.id();
      if (mine != null) {
         this.factionTab = mine;
      }
   }

   protected void init() {
      BattlefieldNetwork.CHANNEL.sendToServer(new RequestLoadoutConfigPacket(""));
   }

   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(gg);
      this.hits.clear();
      long elapsed = System.currentTimeMillis() - this.openedAtMs;
      float chromeA = BattlefieldLoadoutLayout.fadeIn(elapsed, 220L);
      int contentX = 16;
      int contentW = Math.max(88, this.width - 32);
      PixelTheme.panel(gg, contentX - 8, 4, contentW + 16, this.height - 12);
      gg.drawString(this.font, "配 装", contentX, 12, BattlefieldLoadoutLayout.withAlpha(-1644832, chromeA), false);
      String hint = "选择配装 · 内容由管理员预设";
      gg.drawString(this.font, hint, contentX + contentW - this.font.width(hint), 12, BattlefieldLoadoutLayout.withAlpha(-7696504, chromeA), false);
      LoadoutConfigDto dto = ClientLoadoutConfig.get();
      if (dto == null) {
         this.drawNotice(gg, contentX, contentW, "正在读取配装数据…", "");
      } else if (dto.isEmpty()) {
         this.drawNotice(gg, contentX, contentW, "服务器尚未配置任何地图", "管理员需先执行 /aew1 map <名称> 建图");
      } else {
         this.drawMapTabs(gg, dto, contentX, contentW, mouseX, mouseY, chromeA);
         FactionPresetsDto faction = factionOf(dto, this.factionTab);
         if (faction != null) {
            this.drawFactionTabs(gg, dto, faction, contentX, mouseX, mouseY, chromeA);
            SoldierClass selectedClass = SoldierClass.byIdOrDefault(dto.selectedClassId());
            this.drawClassTabs(gg, dto, faction, selectedClass, contentX, contentW, mouseX, mouseY, chromeA);
            this.drawPresetList(gg, faction, selectedClass, contentX, contentW, mouseX, mouseY, chromeA);
         }
      }
   }

   private void drawNotice(GuiGraphics gg, int contentX, int contentW, String title, String detail) {
      int y = 56;
      int h = detail.isEmpty() ? 28 : 40;
      gg.fill(contentX, y, contentX + contentW, y + h, BattlefieldLoadoutLayout.withAlpha(-14144462, 0.6F));
      gg.fill(contentX, y, contentX + 2, y + h, BattlefieldLoadoutLayout.withAlpha(-11890471, 1.0F));
      gg.drawString(this.font, title, contentX + 2 + 6, y + 8, -1644832, false);
      if (!detail.isEmpty()) {
         gg.drawString(this.font, detail, contentX + 2 + 6, y + 22, BattlefieldLoadoutLayout.withAlpha(-7696504, 1.0F), false);
      }
   }

   private void drawMapTabs(GuiGraphics gg, LoadoutConfigDto dto, int contentX, int contentW, int mouseX, int mouseY, float alpha) {
      List<String> maps = dto.mapNames();
      int[] widths = this.tabWidths(maps);
      boolean overflow = BattlefieldLoadoutLayout.visibleTabCount(widths, 4, contentW, 0) < maps.size();
      int gutter = overflow ? 12 : 0;
      int stripX = contentX + gutter;
      int stripW = contentW - gutter * 2;
      int selected = BattlefieldLoadoutLayout.indexOfOrFirst(maps, dto.mapName());
      this.mapTabFirst = BattlefieldLoadoutLayout.ensureTabVisible(this.mapTabFirst, selected, widths, 4, stripW);
      int count = BattlefieldLoadoutLayout.visibleTabCount(widths, 4, stripW, this.mapTabFirst);
      gg.fill(contentX, 44, contentX + contentW, 45, BattlefieldLoadoutLayout.withAlpha(1715092026, alpha));

      for (int i = this.mapTabFirst; i < Math.min(maps.size(), this.mapTabFirst + count); i++) {
         int x = BattlefieldLoadoutLayout.tabX(widths, 4, stripX, this.mapTabFirst, i);
         this.drawTab(gg, maps.get(i), x, 32, widths[i], i == selected, mouseX, mouseY, alpha);
         this.hits.add(new BattlefieldLoadoutScreen.Hit(x, 30, widths[i], 14, BattlefieldLoadoutScreen.Kind.MAP, i, maps.get(i)));
      }

      if (overflow) {
         drawArrow(gg, contentX, 32, false, this.mapTabFirst > 0, alpha);
         this.hits.add(new BattlefieldLoadoutScreen.Hit(contentX, 30, 8, 14, BattlefieldLoadoutScreen.Kind.MAP, -1, ""));
         int rx = contentX + contentW - 8;
         boolean more = this.mapTabFirst < BattlefieldLoadoutLayout.maxTabScroll(widths, 4, stripW);
         drawArrow(gg, rx, 32, true, more, alpha);
         this.hits.add(new BattlefieldLoadoutScreen.Hit(rx, 30, 8, 14, BattlefieldLoadoutScreen.Kind.MAP, 1, ""));
      }
   }

   private void drawFactionTabs(GuiGraphics gg, LoadoutConfigDto dto, FactionPresetsDto current, int contentX, int mouseX, int mouseY, float alpha) {
      int y = 50;
      int x = contentX;
      gg.drawString(this.font, "阵营", x, y, BattlefieldLoadoutLayout.withAlpha(-7696504, alpha), false);
      x += this.font.width("阵营") + 10;

      for (FactionPresetsDto f : dto.factions()) {
         String label = f.factionId().equals("ALPHA") ? "阵营 1" : "阵营 2";
         int w = Math.min(64, this.font.width(label)) + 12;
         this.drawTab(gg, label, x, y, w, f == current, mouseX, mouseY, alpha);
         this.hits.add(new BattlefieldLoadoutScreen.Hit(x, y - 2, w, 14, BattlefieldLoadoutScreen.Kind.FACTION, 0, f.factionId()));
         x += w + 4;
      }
   }

   private void drawClassTabs(
      GuiGraphics gg, LoadoutConfigDto dto, FactionPresetsDto faction, SoldierClass selected, int contentX, int contentW, int mouseX, int mouseY, float alpha
   ) {
      int y = 68;
      gg.fill(contentX, y + 12, contentX + contentW, y + 12 + 1, BattlefieldLoadoutLayout.withAlpha(1715092026, alpha));
      int x = contentX;

      for (SoldierClass c : SoldierClass.values()) {
         int w = Math.min(64, this.font.width(c.displayName())) + 12;
         this.drawTab(gg, c.displayName(), x, y, w, c == selected, mouseX, mouseY, alpha);
         this.hits.add(new BattlefieldLoadoutScreen.Hit(x, y - 2, w, 14, BattlefieldLoadoutScreen.Kind.CLASS, c.ordinal(), c.id()));
         x += w + 4;
      }
   }

   private void drawPresetList(
      GuiGraphics gg, FactionPresetsDto faction, SoldierClass soldierClass, int contentX, int contentW, int mouseX, int mouseY, float alpha
   ) {
      ClassPresetsDto cls = classOf(faction, soldierClass);
      int y = 88;
      if (cls != null && !cls.presets().isEmpty()) {
         for (LoadoutPresetPreviewDto preset : cls.presets()) {
            boolean selected = preset.id().equals(cls.selectedPresetId());
            boolean hovered = !selected && BattlefieldLoadoutLayout.inRect(mouseX, mouseY, contentX, y, contentW, 18);
            if (selected) {
               gg.fill(contentX, y, contentX + contentW, y + 18, BattlefieldLoadoutLayout.withAlpha(PixelTheme.blend(-267645422, -11890471, 0.24F), alpha));
               gg.fill(contentX, y, contentX + 2, y + 18, BattlefieldLoadoutLayout.withAlpha(-11890471, alpha));
            } else if (hovered) {
               gg.fill(contentX, y, contentX + contentW, y + 18, BattlefieldLoadoutLayout.withAlpha(419430399, alpha));
            }

            int tx = contentX + 2 + 6;
            gg.drawString(
               this.font,
               (selected ? "▶ " : "  ") + presetName(preset),
               tx,
               y + 4,
               BattlefieldLoadoutLayout.withAlpha(selected ? -1644832 : -7696504, alpha),
               false
            );
            int slotsStart = tx + 110;
            int slotsAvail = Math.max(120, contentX + contentW - 8 - slotsStart);
            int stride = Math.max(56, slotsAvail / Math.max(1, LoadoutPresetDef.PRESET_SLOTS.size()));
            int slotX = slotsStart;

            for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
               String itemName = presetItemName(preset, slot);
               gg.drawString(
                  this.font, PixelTheme.fit(this.font, itemName, stride - 8), slotX, y + 4, BattlefieldLoadoutLayout.withAlpha(-7696504, alpha), false
               );
               slotX += stride;
            }

            this.hits.add(new BattlefieldLoadoutScreen.Hit(contentX, y, contentW, 18, BattlefieldLoadoutScreen.Kind.PRESET, 0, preset.id()));
            y += 18;
         }

         y += 6;
         gg.drawString(this.font, "点击某行即选用该配装（内容由管理员预设）", contentX, y, BattlefieldLoadoutLayout.withAlpha(-7696504, alpha * 0.8F), false);
      } else {
         gg.drawString(this.font, "该阵营该兵种还没有配装预设（管理员用 /aew1 loadout 配置）", contentX, y + 4, BattlefieldLoadoutLayout.withAlpha(-7696504, alpha), false);
      }
   }

   private static String presetName(LoadoutPresetPreviewDto preset) {
      return preset.displayName().isBlank() ? "未命名配装" : preset.displayName();
   }

   private static String presetItemName(LoadoutPresetPreviewDto preset, LoadoutSlot slot) {
      for (DeploySlotDto dto : preset.slots()) {
         if (dto.slotIndex() == slot.hotbarIndex() && !dto.itemId().isEmpty()) {
            return slot.displayName() + " " + ClientNames.itemName(dto.itemId(), dto.displayKey());
         }
      }

      return slot.displayName() + " 空";
   }

   private void drawTab(GuiGraphics gg, String label, int x, int y, int w, boolean selected, int mouseX, int mouseY, float alpha) {
      boolean hovered = BattlefieldLoadoutLayout.inRect(mouseX, mouseY, x, y - 2, w, 14);
      if (selected) {
         gg.fill(x, y - 2, x + w, y + 12, BattlefieldLoadoutLayout.withAlpha(PixelTheme.blend(-267645422, -11890471, 0.22F), alpha));
         gg.fill(x, y + 12, x + w, y + 12 + 2, BattlefieldLoadoutLayout.withAlpha(-11890471, alpha));
      } else if (hovered) {
         gg.fill(x, y - 2, x + w, y + 12, BattlefieldLoadoutLayout.withAlpha(419430399, alpha));
      }

      gg.drawString(
         this.font,
         PixelTheme.fit(this.font, label, w - 12),
         x + 6,
         y + 2,
         BattlefieldLoadoutLayout.withAlpha(selected ? -1644832 : -7696504, alpha),
         false
      );
   }

   private static void drawArrow(GuiGraphics gg, int x, int y, boolean right, boolean enabled, float alpha) {
      int color = BattlefieldLoadoutLayout.withAlpha(enabled ? -1644832 : -14144462, alpha);
      int base = x + 2;

      for (int i = 0; i < 4; i++) {
         int col = right ? base + i : base + 3 - i;
         gg.fill(col, y + 2 + i, col + 1, y + 9 - i, color);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      LoadoutConfigDto dto = ClientLoadoutConfig.get();
      if (button == 0 && dto != null) {
         for (BattlefieldLoadoutScreen.Hit hit : this.hits) {
            if (BattlefieldLoadoutLayout.inRect(mouseX, mouseY, hit.x(), hit.y(), hit.w(), hit.h())) {
               this.activate(hit, dto);
               return true;
            }
         }

         return super.mouseClicked(mouseX, mouseY, button);
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   private void activate(BattlefieldLoadoutScreen.Hit hit, LoadoutConfigDto dto) {
      switch (hit.kind()) {
         case MAP:
            if (hit.index() < 0) {
               this.mapTabFirst = Math.max(0, this.mapTabFirst + hit.index());
            } else {
               BattlefieldNetwork.CHANNEL.sendToServer(new RequestLoadoutConfigPacket(hit.id()));
            }
            break;
         case FACTION:
            this.factionTab = hit.id();
            break;
         case CLASS:
            BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectClassPacket(dto.mapName(), hit.id(), false));
            break;
         case PRESET:
            BattlefieldNetwork.CHANNEL
               .sendToServer(new LoadoutSelectPresetPacket(dto.mapName(), this.factionTab, SoldierClass.byIdOrDefault(dto.selectedClassId()).id(), hit.id()));
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      LoadoutConfigDto dto = ClientLoadoutConfig.get();
      if (dto != null && !dto.isEmpty() && (keyCode == 263 || keyCode == 262)) {
         SoldierClass[] all = SoldierClass.values();
         int cur = SoldierClass.byIdOrDefault(dto.selectedClassId()).ordinal();
         int next = BattlefieldLoadoutLayout.wrapIndex(cur + (keyCode == 262 ? 1 : -1), all.length);
         BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectClassPacket(dto.mapName(), all[next].id(), false));
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public void onClose() {
      DeployStatusDto status = ClientDeployStatus.status();
      boolean deployOpen = status != null && status.active();
      Minecraft.getInstance().setScreen(this.parent instanceof BattlefieldDeployScreen && deployOpen ? this.parent : null);
   }

   public boolean isPauseScreen() {
      return false;
   }

   @Nullable
   private static FactionPresetsDto factionOf(LoadoutConfigDto dto, String factionId) {
      for (FactionPresetsDto f : dto.factions()) {
         if (f.factionId().equals(factionId)) {
            return f;
         }
      }

      return dto.factions().isEmpty() ? null : dto.factions().get(0);
   }

   @Nullable
   private static ClassPresetsDto classOf(FactionPresetsDto faction, SoldierClass soldierClass) {
      for (ClassPresetsDto c : faction.classes()) {
         if (c.classId().equals(soldierClass.id())) {
            return c;
         }
      }

      return null;
   }

   private int[] tabWidths(List<String> labels) {
      int[] out = new int[labels.size()];

      for (int i = 0; i < out.length; i++) {
         out[i] = Math.min(64, this.font.width(labels.get(i))) + 12;
      }

      return out;
   }

   private record Hit(int x, int y, int w, int h, BattlefieldLoadoutScreen.Kind kind, int index, String id) {
   }

   private enum Kind {
      MAP,
      FACTION,
      CLASS,
      PRESET;
   }
}
