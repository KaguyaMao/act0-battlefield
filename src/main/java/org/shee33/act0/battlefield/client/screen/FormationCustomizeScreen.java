package org.shee33.act0.battlefield.client.screen;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import org.shee33.act0.battlefield.client.ClientDeployStatus;
import org.shee33.act0.battlefield.client.ClientFormationLoadout;
import org.shee33.act0.battlefield.client.ClientItemIcons;
import org.shee33.act0.battlefield.client.FormationWidgets;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.formation.FormationPicks;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.DeployStatusDto;
import org.shee33.act0.battlefield.network.FormationCustomizePacket;
import org.shee33.act0.battlefield.network.FormationLoadoutDto;
import org.shee33.act0.battlefield.network.LoadoutSelectClassPacket;

/**
 * BF4 "customize" screen for the viewer's formation: class tabs on top, the class's slots on the
 * left, the slot's options in the middle and the focused option's details on the right.
 *
 * <p>Picks are saved per player × formation × class on the server and apply on the next deploy.
 * Each pick is shown at once (optimistic) and replaced by the server's answer when it arrives.
 *
 * <p>Keys: ↑↓ move, ←→ switch column, Enter equip, Q/E class, R reset class, Esc back.
 */
public final class FormationCustomizeScreen extends Screen {
   private static final int HEADER_H = 40;
   private static final int TABS_H = 20;
   private static final int FOOTER_H = 24;
   private static final int MARGIN = 10;
   private static final int SLOT_ROW_H = 30;
   private static final int OPTION_ROW_H = 22;
   /** Shown in place of an option id for "leave this optional slot empty". */
   private static final String EMPTY_LABEL = "（不携带）";

   @Nullable
   private final Screen parent;
   private String classId;
   private int slotIndex;
   private int optionCursor;
   /** 0 = slots column, 1 = options column. */
   private int column;
   private int optionScroll;
   /** Last pick sent and not yet confirmed: classId|slotId → optionId. */
   @Nullable
   private String pendingKey;
   @Nullable
   private String pendingOption;
   private final List<int[]> tabRects = new ArrayList<>();
   private final List<int[]> slotRects = new ArrayList<>();
   private final List<int[]> optionRects = new ArrayList<>();
   private int[] resetRect = new int[4];
   private int[] spawnRect = new int[4];
   private int[] backRect = new int[4];

   /**
    * @param parent  screen to return to (the deploy screen), or null
    * @param classId class to open on; null = the current deploy class
    * @param slotId  slot to focus; null = first
    */
   public FormationCustomizeScreen(@Nullable Screen parent, @Nullable String classId, @Nullable String slotId) {
      super(Component.literal("自定义配装"));
      this.parent = parent;
      FormationLoadoutDto loadout = ClientFormationLoadout.current();
      this.classId = classId != null ? classId : loadout == null ? "" : loadout.selectedClassId();
      FormationLoadoutDto.ClassView view = ClientFormationLoadout.classView(this.classId);
      if (view != null && slotId != null) {
         for (int i = 0; i < view.slots().size(); i++) {
            if (view.slots().get(i).slotId().equals(slotId)) {
               this.slotIndex = i;
               this.column = 1;
            }
         }
      }

      this.syncCursorToPicked();
   }

   /** New loadout snapshot from the server. */
   public void onLoadoutUpdated() {
      this.pendingKey = null;
      this.pendingOption = null;
      if (ClientFormationLoadout.classView(this.classId) == null) {
         FormationLoadoutDto loadout = ClientFormationLoadout.current();
         this.classId = loadout == null ? "" : loadout.selectedClassId();
         this.slotIndex = 0;
         this.syncCursorToPicked();
      }
   }

   // ---- model helpers --------------------------------------------------------------------

   @Nullable
   private FormationLoadoutDto.ClassView view() {
      return ClientFormationLoadout.classView(this.classId);
   }

   @Nullable
   private FormationLoadoutDto.SlotView slot() {
      FormationLoadoutDto.ClassView view = this.view();
      if (view == null || view.slots().isEmpty()) {
         return null;
      }

      this.slotIndex = Math.max(0, Math.min(this.slotIndex, view.slots().size() - 1));
      return view.slots().get(this.slotIndex);
   }

   /** Option ids as listed: optional slots start with the empty choice. */
   private List<String> optionIds(FormationLoadoutDto.SlotView slot) {
      List<String> ids = new ArrayList<>();
      if (slot.optional()) {
         ids.add(FormationPicks.EMPTY_PICK);
      }

      for (FormationLoadoutDto.OptionView option : slot.options()) {
         ids.add(option.id());
      }

      return ids;
   }

   /** Picked option id for a slot, counting an unconfirmed local pick. */
   private String pickedId(FormationLoadoutDto.SlotView slot) {
      if (this.pendingKey != null && this.pendingKey.equals(this.classId + "|" + slot.slotId())) {
         return this.pendingOption;
      }

      return slot.pickedId().isEmpty() ? FormationPicks.EMPTY_PICK : slot.pickedId();
   }

   @Nullable
   private static FormationLoadoutDto.OptionView option(FormationLoadoutDto.SlotView slot, String id) {
      for (FormationLoadoutDto.OptionView option : slot.options()) {
         if (option.id().equals(id)) {
            return option;
         }
      }

      return null;
   }

   private void syncCursorToPicked() {
      FormationLoadoutDto.SlotView slot = this.slot();
      if (slot == null) {
         this.optionCursor = 0;
         return;
      }

      this.optionCursor = Math.max(0, this.optionIds(slot).indexOf(this.pickedId(slot)));
      this.optionScroll = 0;
   }

   // ---- render ---------------------------------------------------------------------------

   @Override
   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      Bf4Style.scrim(gg, this.width, this.height);
      FormationLoadoutDto loadout = ClientFormationLoadout.current();
      FormationLoadoutDto.ClassView view = this.view();
      if (loadout == null || view == null) {
         String text = "本方没有编制配装";
         gg.drawString(this.font, text, (this.width - this.font.width(text)) / 2, this.height / 2, Bf4Style.TEXT_DIM, false);
         return;
      }

      this.renderHeader(gg, loadout);
      this.renderTabs(gg, loadout, mouseX, mouseY);
      int bodyTop = HEADER_H + TABS_H + 8;
      int bodyBottom = this.height - FOOTER_H - 6;
      int slotsW = Math.max(120, Math.round(this.width * 0.28F));
      int detailsW = Math.max(130, Math.round(this.width * 0.30F));
      int optionsX = MARGIN + slotsW + 8;
      int optionsW = this.width - 2 * MARGIN - slotsW - detailsW - 16;
      int detailsX = optionsX + optionsW + 8;
      this.renderSlots(gg, view, MARGIN, bodyTop, slotsW, bodyBottom - bodyTop, mouseX, mouseY);
      this.renderOptions(gg, optionsX, bodyTop, optionsW, bodyBottom - bodyTop, mouseX, mouseY);
      this.renderDetails(gg, view, detailsX, bodyTop, detailsW, bodyBottom - bodyTop);
      this.renderFooter(gg, loadout, view, mouseX, mouseY);
   }

   private void renderHeader(GuiGraphics gg, FormationLoadoutDto loadout) {
      gg.fill(0, 0, this.width, HEADER_H, Bf4Style.PANEL);
      gg.fill(0, 0, 3, HEADER_H, Bf4Style.opaque(loadout.color()));
      gg.drawString(this.font, "本方编制 · " + loadout.formationName(), MARGIN, 7, Bf4Style.TEXT_DIM, false);
      Bf4Style.scaledText(gg, this.font, "自定义配装", MARGIN, 19, 1.5F, Bf4Style.TEXT);
      String note = "修改在下次部署时生效";
      gg.drawString(this.font, note, this.width - MARGIN - this.font.width(note), 19, Bf4Style.TEXT_MUTED, false);
   }

   private void renderTabs(GuiGraphics gg, FormationLoadoutDto loadout, int mouseX, int mouseY) {
      this.tabRects.clear();
      int y = HEADER_H;
      gg.fill(0, y, this.width, y + TABS_H, 0x90000000);
      int x = MARGIN;
      x += Bf4Style.keyHint(gg, this.font, x, y + 4, "Q", "") + 4;
      for (FormationLoadoutDto.ClassView tab : loadout.classes()) {
         String label = tab.name() + (tab.id().equals(loadout.selectedClassId()) ? " ●" : "");
         int w = this.font.width(label) + 28;
         boolean selected = tab.id().equals(this.classId);
         boolean hovered = inside(mouseX, mouseY, x, y, w, TABS_H);
         Bf4Style.RowState state = selected ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int textColor = Bf4Style.row(gg, x, y + 1, w, TABS_H - 2, state);
         FormationWidgets.classBadge(gg, this.font, x + 4, y + 4, 12, tab.icon(), tab.role(), tab.name());
         gg.drawString(this.font, label, x + 20, y + 6, tab.id().equals(loadout.selectedClassId()) && !selected ? Bf4Style.ACCENT : textColor, false);
         if (selected) {
            gg.fill(x, y + TABS_H - 2, x + w, y + TABS_H, Bf4Style.ACCENT);
         }

         this.tabRects.add(new int[]{x, y, w, TABS_H});
         x += w + 2;
      }

      Bf4Style.keyHint(gg, this.font, x + 2, y + 4, "E", "");
   }

   private void renderSlots(GuiGraphics gg, FormationLoadoutDto.ClassView view, int x, int y, int w, int h, int mouseX, int mouseY) {
      this.slotRects.clear();
      Bf4Style.panel(gg, x, y, w, h);
      gg.drawString(this.font, "装备槽", x + 6, y + 5, Bf4Style.TEXT_MUTED, false);
      int cursorY = y + 17;
      int armorH = 34;
      for (int i = 0; i < view.slots().size(); i++) {
         if (cursorY + SLOT_ROW_H > y + h - armorH) {
            break;
         }

         FormationLoadoutDto.SlotView slot = view.slots().get(i);
         boolean selected = i == this.slotIndex;
         boolean hovered = inside(mouseX, mouseY, x + 3, cursorY, w - 6, SLOT_ROW_H);
         Bf4Style.RowState state = selected && this.column == 0 ? Bf4Style.RowState.SELECTED : selected || hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int textColor = Bf4Style.row(gg, x + 3, cursorY, w - 6, SLOT_ROW_H, state);
         if (selected) {
            Bf4Style.currentMarker(gg, x + 3, cursorY, SLOT_ROW_H);
         }

         LoadoutSlot loadoutSlot = LoadoutSlot.byId(slot.slotId());
         String slotName = loadoutSlot == null ? slot.slotId() : loadoutSlot.displayName();
         int dimColor = state == Bf4Style.RowState.SELECTED ? 0xFF4A535B : Bf4Style.TEXT_MUTED;
         gg.drawString(this.font, slotName + (slot.options().size() > 1 ? "  · " + slot.options().size() + " 项" : ""), x + 10, cursorY + 3, dimColor, false);
         String pickedId = this.pickedId(slot);
         FormationLoadoutDto.OptionView picked = option(slot, pickedId);
         if (picked == null) {
            gg.drawString(this.font, EMPTY_LABEL, x + 10, cursorY + 16, dimColor, false);
         } else {
            ClientItemIcons.draw(gg, ClientItemIcons.stack(slot.slotId(), picked.itemId(), picked.nbt()), x + 8, cursorY + 12, 1.0F);
            String label = ClientItemIcons.label(picked.label(), slot.slotId(), picked.itemId(), picked.nbt());
            gg.drawString(this.font, PixelTheme.fit(this.font, label, w - 40), x + 28, cursorY + 16, textColor, false);
         }

         this.slotRects.add(new int[]{x + 3, cursorY, w - 6, SLOT_ROW_H});
         cursorY += SLOT_ROW_H + 2;
      }

      int armorY = y + h - armorH + 2;
      gg.fill(x + 4, armorY - 3, x + w - 4, armorY - 2, Bf4Style.HAIRLINE);
      gg.drawString(this.font, "护甲（编制固定）", x + 6, armorY, Bf4Style.TEXT_MUTED, false);
      int iconX = x + 6;
      for (String armorId : view.armor()) {
         if (!armorId.isBlank()) {
            ClientItemIcons.draw(gg, ClientItemIcons.plain(armorId), iconX, armorY + 11, 1.0F);
            iconX += 20;
         }
      }

      if (iconX == x + 6) {
         gg.drawString(this.font, "无", iconX, armorY + 14, Bf4Style.TEXT_MUTED, false);
      }
   }

   private void renderOptions(GuiGraphics gg, int x, int y, int w, int h, int mouseX, int mouseY) {
      this.optionRects.clear();
      Bf4Style.panel(gg, x, y, w, h);
      FormationLoadoutDto.SlotView slot = this.slot();
      if (slot == null) {
         gg.drawString(this.font, "该兵种没有可配置的槽位", x + 6, y + 6, Bf4Style.TEXT_MUTED, false);
         return;
      }

      LoadoutSlot loadoutSlot = LoadoutSlot.byId(slot.slotId());
      gg.drawString(this.font, (loadoutSlot == null ? slot.slotId() : loadoutSlot.displayName()) + " · 可选装备", x + 6, y + 5, Bf4Style.TEXT_MUTED, false);
      List<String> ids = this.optionIds(slot);
      int listTop = y + 17;
      int visible = Math.max(1, (h - 20) / OPTION_ROW_H);
      this.optionCursor = Math.max(0, Math.min(this.optionCursor, ids.size() - 1));
      if (this.optionCursor < this.optionScroll) {
         this.optionScroll = this.optionCursor;
      } else if (this.optionCursor >= this.optionScroll + visible) {
         this.optionScroll = this.optionCursor - visible + 1;
      }

      this.optionScroll = Math.max(0, Math.min(this.optionScroll, Math.max(0, ids.size() - visible)));
      String picked = this.pickedId(slot);
      for (int i = this.optionScroll; i < ids.size() && i < this.optionScroll + visible; i++) {
         int rowY = listTop + (i - this.optionScroll) * OPTION_ROW_H;
         String id = ids.get(i);
         boolean cursor = i == this.optionCursor && this.column == 1;
         boolean hovered = inside(mouseX, mouseY, x + 3, rowY, w - 6, OPTION_ROW_H - 1);
         Bf4Style.RowState state = cursor ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int textColor = Bf4Style.row(gg, x + 3, rowY, w - 6, OPTION_ROW_H - 1, state);
         boolean equipped = id.equals(picked);
         if (equipped) {
            Bf4Style.currentMarker(gg, x + 3, rowY, OPTION_ROW_H - 1);
         }

         FormationLoadoutDto.OptionView option = option(slot, id);
         String tag = equipped ? "已装备" : "";
         int tagW = this.font.width(tag);
         if (option == null) {
            gg.drawString(this.font, EMPTY_LABEL, x + 28, rowY + 7, textColor, false);
         } else {
            ClientItemIcons.draw(gg, ClientItemIcons.stack(slot.slotId(), option.itemId(), option.nbt()), x + 8, rowY + 2, 1.0F);
            String label = ClientItemIcons.label(option.label(), slot.slotId(), option.itemId(), option.nbt());
            String suffix = option.count() > 1 ? " ×" + option.count() : "";
            gg.drawString(this.font, PixelTheme.fit(this.font, label + suffix, w - 44 - tagW), x + 28, rowY + 7, textColor, false);
         }

         if (equipped) {
            gg.drawString(this.font, tag, x + w - 8 - tagW, rowY + 7, cursor ? Bf4Style.ACCENT_DARK : Bf4Style.ACCENT, false);
         }

         this.optionRects.add(new int[]{x + 3, rowY, w - 6, OPTION_ROW_H - 1, i});
      }

      if (ids.size() > visible) {
         int trackH = h - 20;
         int thumbH = Math.max(8, trackH * visible / ids.size());
         int thumbY = listTop + (trackH - thumbH) * this.optionScroll / Math.max(1, ids.size() - visible);
         gg.fill(x + w - 3, listTop, x + w - 1, listTop + trackH, 0x30FFFFFF);
         gg.fill(x + w - 3, thumbY, x + w - 1, thumbY + thumbH, Bf4Style.TEXT_DIM);
      }
   }

   private void renderDetails(GuiGraphics gg, FormationLoadoutDto.ClassView view, int x, int y, int w, int h) {
      Bf4Style.panel(gg, x, y, w, h);
      FormationLoadoutDto.SlotView slot = this.slot();
      int cursorY = y + 8;
      if (slot != null) {
         List<String> ids = this.optionIds(slot);
         String focusedId = ids.isEmpty() ? FormationPicks.EMPTY_PICK : ids.get(Math.max(0, Math.min(this.optionCursor, ids.size() - 1)));
         FormationLoadoutDto.OptionView option = this.column == 1 ? option(slot, focusedId) : option(slot, this.pickedId(slot));
         if (option != null) {
            ItemStack stack = ClientItemIcons.stack(slot.slotId(), option.itemId(), option.nbt());
            gg.fill(x + 6, cursorY, x + w - 6, cursorY + 60, 0x50000000);
            ClientItemIcons.draw(gg, stack, x + (w - 48) / 2, cursorY + 6, 3.0F);
            cursorY += 66;
            String label = ClientItemIcons.label(option.label(), slot.slotId(), option.itemId(), option.nbt());
            float scale = Bf4Style.scaledWidth(this.font, label, 1.5F) <= w - 12 ? 1.5F : 1.0F;
            Bf4Style.scaledText(gg, this.font, PixelTheme.fit(this.font, label, Math.round((w - 12) / scale)), x + 6, cursorY, scale, Bf4Style.TEXT);
            cursorY += Math.round(10 * scale) + 3;
            gg.drawString(this.font, PixelTheme.fit(this.font, option.itemId(), w - 12), x + 6, cursorY, Bf4Style.TEXT_MUTED, false);
            cursorY += 12;
            LoadoutSlot loadoutSlot = LoadoutSlot.byId(slot.slotId());
            if (loadoutSlot != null && LoadoutPresetDef.isWeaponSlot(loadoutSlot)) {
               cursorY = statLine(gg, x, cursorY, w, "弹匣", option.ammo() > 0 ? option.ammo() + " 发" : "默认");
               cursorY = statLine(gg, x, cursorY, w, "改装", option.nbt().isBlank() ? "无" : "含配件 / 自定义数据");
            } else {
               cursorY = statLine(gg, x, cursorY, w, "数量", "×" + option.count());
            }
         } else {
            gg.drawString(this.font, EMPTY_LABEL, x + 6, cursorY, Bf4Style.TEXT_DIM, false);
            cursorY += 12;
            gg.drawString(this.font, "此槽位可不携带物品", x + 6, cursorY, Bf4Style.TEXT_MUTED, false);
            cursorY += 12;
         }
      }

      int classTop = Math.max(cursorY + 8, y + h - 72);
      gg.fill(x + 6, classTop - 4, x + w - 6, classTop - 3, Bf4Style.HAIRLINE);
      FormationWidgets.classBadge(gg, this.font, x + 6, classTop, 14, view.icon(), view.role(), view.name());
      SoldierClass role = SoldierClass.byId(view.role());
      String roleText = role == null ? "" : "  · " + role.displayName() + "能力";
      gg.drawString(this.font, PixelTheme.fit(this.font, view.name() + roleText, w - 30), x + 24, classTop + 3, Bf4Style.TEXT, false);
      int lineY = classTop + 18;
      gg.drawString(this.font, "人数上限：" + FormationWidgets.capsText(view.maxPlayers(), view.maxPerSquad()), x + 6, lineY, Bf4Style.TEXT_DIM, false);
      lineY += 11;
      for (FormattedCharSequence line : FormationWidgets.wrap(this.font, view.description(), w - 12, Math.max(0, (y + h - 4 - lineY) / 10))) {
         gg.drawString(this.font, line, x + 6, lineY, Bf4Style.TEXT_MUTED, false);
         lineY += 10;
      }
   }

   private int statLine(GuiGraphics gg, int x, int y, int w, String name, String value) {
      gg.drawString(this.font, name, x + 6, y, Bf4Style.TEXT_DIM, false);
      gg.drawString(this.font, PixelTheme.fit(this.font, value, w - 60), x + w - 6 - this.font.width(PixelTheme.fit(this.font, value, w - 60)), y, Bf4Style.TEXT, false);
      gg.fill(x + 6, y + 10, x + w - 6, y + 11, 0x20FFFFFF);
      return y + 13;
   }

   private void renderFooter(GuiGraphics gg, FormationLoadoutDto loadout, FormationLoadoutDto.ClassView view, int mouseX, int mouseY) {
      int top = this.height - FOOTER_H;
      gg.fill(0, top, this.width, this.height, Bf4Style.PANEL);
      gg.fill(0, top, this.width, top + 1, Bf4Style.HAIRLINE);
      int y = top + 7;
      int x = MARGIN;
      x += Bf4Style.keyHint(gg, this.font, x, y, "↑↓", "选择") + 10;
      x += Bf4Style.keyHint(gg, this.font, x, y, "←→", "切换栏") + 10;
      x += Bf4Style.keyHint(gg, this.font, x, y, "Enter", "装备") + 10;
      if (x + 120 < this.width / 2) {
         Bf4Style.keyHint(gg, this.font, x, y, "Q/E", "兵种");
      }

      int buttonH = 16;
      int buttonY = top + 4;
      int backW = 62;
      int resetW = 84;
      int spawnW = 96;
      int right = this.width - MARGIN;
      this.backRect = new int[]{right - backW, buttonY, backW, buttonH};
      Bf4Style.button(gg, this.font, right - backW, buttonY, backW, buttonH, "返回 Esc", inside(mouseX, mouseY, this.backRect), true, false);
      right -= backW + 6;
      this.resetRect = new int[]{right - resetW, buttonY, resetW, buttonH};
      Bf4Style.button(gg, this.font, right - resetW, buttonY, resetW, buttonH, "恢复默认 R", inside(mouseX, mouseY, this.resetRect), true, false);
      right -= resetW + 6;
      boolean isCurrent = view.id().equals(loadout.selectedClassId());
      boolean canSpawnAs = !isCurrent && view.selectable() && this.deployOpen();
      this.spawnRect = new int[]{right - spawnW, buttonY, spawnW, buttonH};
      String spawnLabel = isCurrent ? "当前出生兵种" : view.selectable() ? "设为出生兵种" : PixelTheme.fit(this.font, view.reason(), spawnW - 8);
      Bf4Style.button(gg, this.font, right - spawnW, buttonY, spawnW, buttonH, spawnLabel, inside(mouseX, mouseY, this.spawnRect), canSpawnAs, true);
   }

   /** The class can only be switched while on the deploy screen (server rule). */
   private boolean deployOpen() {
      DeployStatusDto status = ClientDeployStatus.status();
      return status != null && status.active();
   }

   // ---- actions --------------------------------------------------------------------------

   private void equip(String optionId) {
      FormationLoadoutDto.SlotView slot = this.slot();
      if (slot == null || optionId.equals(this.pickedId(slot))) {
         return;
      }

      this.pendingKey = this.classId + "|" + slot.slotId();
      this.pendingOption = optionId;
      BattlefieldNetwork.CHANNEL.sendToServer(new FormationCustomizePacket(FormationCustomizePacket.Action.PICK, this.classId, slot.slotId(), optionId));
      click();
   }

   private void reset() {
      this.pendingKey = null;
      BattlefieldNetwork.CHANNEL.sendToServer(new FormationCustomizePacket(FormationCustomizePacket.Action.RESET, this.classId, "", ""));
      click();
   }

   private void switchClass(int delta) {
      FormationLoadoutDto loadout = ClientFormationLoadout.current();
      if (loadout == null || loadout.classes().isEmpty()) {
         return;
      }

      int index = 0;
      for (int i = 0; i < loadout.classes().size(); i++) {
         if (loadout.classes().get(i).id().equals(this.classId)) {
            index = i;
         }
      }

      this.classId = loadout.classes().get(Math.floorMod(index + delta, loadout.classes().size())).id();
      this.slotIndex = 0;
      this.column = 0;
      this.syncCursorToPicked();
      click();
   }

   private static void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   // ---- input ----------------------------------------------------------------------------

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return super.mouseClicked(mouseX, mouseY, button);
      }

      FormationLoadoutDto loadout = ClientFormationLoadout.current();
      for (int i = 0; i < this.tabRects.size(); i++) {
         if (inside(mouseX, mouseY, this.tabRects.get(i)) && loadout != null && i < loadout.classes().size()) {
            this.classId = loadout.classes().get(i).id();
            this.slotIndex = 0;
            this.column = 0;
            this.syncCursorToPicked();
            click();
            return true;
         }
      }

      for (int i = 0; i < this.slotRects.size(); i++) {
         if (inside(mouseX, mouseY, this.slotRects.get(i))) {
            this.slotIndex = i;
            this.column = 1;
            this.syncCursorToPicked();
            return true;
         }
      }

      FormationLoadoutDto.SlotView slot = this.slot();
      for (int[] rect : this.optionRects) {
         if (inside(mouseX, mouseY, rect) && slot != null) {
            this.column = 1;
            this.optionCursor = rect[4];
            this.equip(this.optionIds(slot).get(rect[4]));
            return true;
         }
      }

      if (inside(mouseX, mouseY, this.resetRect)) {
         this.reset();
         return true;
      }

      if (inside(mouseX, mouseY, this.backRect)) {
         this.onClose();
         return true;
      }

      if (inside(mouseX, mouseY, this.spawnRect)) {
         FormationLoadoutDto.ClassView view = this.view();
         if (view != null && loadout != null && !view.id().equals(loadout.selectedClassId()) && view.selectable() && this.deployOpen()) {
            BattlefieldNetwork.CHANNEL.sendToServer(new LoadoutSelectClassPacket("", view.id(), true));
            click();
         }

         return true;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      FormationLoadoutDto.SlotView slot = this.slot();
      if (slot != null && this.column == 1) {
         this.optionCursor = Math.max(0, Math.min(this.optionIds(slot).size() - 1, this.optionCursor - (int)Math.signum(delta)));
      } else {
         this.optionScroll = Math.max(0, this.optionScroll - (int)Math.signum(delta));
      }

      return true;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      FormationLoadoutDto.ClassView view = this.view();
      FormationLoadoutDto.SlotView slot = this.slot();
      switch (keyCode) {
         case GLFW.GLFW_KEY_Q:
            this.switchClass(-1);
            return true;
         case GLFW.GLFW_KEY_E:
            this.switchClass(1);
            return true;
         case GLFW.GLFW_KEY_R:
            this.reset();
            return true;
         case GLFW.GLFW_KEY_LEFT:
         case GLFW.GLFW_KEY_A:
            this.column = 0;
            return true;
         case GLFW.GLFW_KEY_RIGHT:
         case GLFW.GLFW_KEY_D:
            this.column = 1;
            this.syncCursorToPicked();
            return true;
         case GLFW.GLFW_KEY_UP:
         case GLFW.GLFW_KEY_W:
            this.move(view, slot, -1);
            return true;
         case GLFW.GLFW_KEY_DOWN:
         case GLFW.GLFW_KEY_S:
            this.move(view, slot, 1);
            return true;
         case GLFW.GLFW_KEY_ENTER:
         case GLFW.GLFW_KEY_KP_ENTER:
         case GLFW.GLFW_KEY_SPACE:
            if (this.column == 0) {
               this.column = 1;
               this.syncCursorToPicked();
            } else if (slot != null) {
               List<String> ids = this.optionIds(slot);
               if (!ids.isEmpty()) {
                  this.equip(ids.get(Math.max(0, Math.min(this.optionCursor, ids.size() - 1))));
               }
            }

            return true;
         default:
            return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   private void move(@Nullable FormationLoadoutDto.ClassView view, @Nullable FormationLoadoutDto.SlotView slot, int delta) {
      if (view == null) {
         return;
      }

      if (this.column == 0) {
         this.slotIndex = Math.floorMod(this.slotIndex + delta, Math.max(1, view.slots().size()));
         this.syncCursorToPicked();
      } else if (slot != null) {
         this.optionCursor = Math.floorMod(this.optionCursor + delta, Math.max(1, this.optionIds(slot).size()));
      }
   }

   @Override
   public void onClose() {
      Minecraft mc = Minecraft.getInstance();
      if (this.parent instanceof BattlefieldDeployScreen && this.deployOpen()) {
         mc.setScreen(this.parent);
      } else {
         mc.setScreen(null);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private static boolean inside(double mouseX, double mouseY, int[] rect) {
      return rect.length >= 4 && mouseX >= rect[0] && mouseX < rect[0] + rect[2] && mouseY >= rect[1] && mouseY < rect[1] + rect[3];
   }

   private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }
}
