package org.shee33.act0.battlefield.client.screen.editor;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.shee33.act0.battlefield.client.ClientItemIcons;
import org.shee33.act0.battlefield.client.FormationWidgets;
import org.shee33.act0.battlefield.client.screen.Bf4Button;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.formation.FormationDraft;
import org.shee33.act0.battlefield.formation.FormationJson;
import org.shee33.act0.battlefield.formation.SlotOption;
import org.shee33.act0.battlefield.loadout.LoadoutCapture;

/**
 * "兵种与配装" page: the class list on the left; on the right the selected class's fields, role,
 * caps and armor, tabs for the six slots, and the slot's option pool with add-from-hand/hotbar.
 *
 * <p>Items are captured with {@link LoadoutCapture}, the same code {@code /aew1 loadout} uses, so
 * a gun keeps its attachments and other items keep their full NBT.
 */
final class EditorClassesPage {
   private static final int LIST_W = 132;
   private static final int CLASS_ROW_H = 20;
   private static final int OPTION_ROW_H = 18;
   private static final int STEP = 20;
   /** Pool-side rows are tighter so all six fit at a 270 px tall GUI (1080p, GUI scale 4). */
   private static final int POOL_STEP = 18;

   private final FormationEditorScreen screen;
   private int classIndex;
   private LoadoutSlot slot = LoadoutSlot.PRIMARY;
   private int optionIndex = -1;
   private int classScroll;
   private int optionScroll;
   private int[] classListRect = new int[4];
   private int[] optionListRect = new int[4];
   private final List<int[]> classRows = new ArrayList<>();
   private final List<int[]> optionRows = new ArrayList<>();
   private int armorX;
   private int armorY;

   EditorClassesPage(FormationEditorScreen screen) {
      this.screen = screen;
   }

   @Nullable
   private FormationDraft.ClassDraft currentClass() {
      List<FormationDraft.ClassDraft> classes = this.screen.draft.classes;
      if (classes.isEmpty()) {
         return null;
      }

      this.classIndex = Math.max(0, Math.min(this.classIndex, classes.size() - 1));
      return classes.get(this.classIndex);
   }

   // ---- widgets --------------------------------------------------------------------------

   void build(int x, int y, int w, int h) {
      FormationDraft draft = this.screen.draft;
      int listBottom = y + h - 2 * STEP - 2;
      this.classListRect = new int[]{x, y, LIST_W, listBottom - y};
      int by = listBottom + 4;
      this.screen.button(x, by, 64, "新增兵种", Bf4Button.Kind.SECONDARY, () -> this.select(draft.addClass()));
      this.screen.button(x + 68, by, 64, "复制", Bf4Button.Kind.SECONDARY, () -> {
         if (this.currentClass() != null) {
            this.select(draft.duplicateClass(this.classIndex));
         }
      });
      by += STEP;
      this.screen.button(x, by, 64, "删除", Bf4Button.Kind.SECONDARY, () -> {
         if (this.currentClass() != null) {
            draft.removeClass(this.classIndex);
            this.select(Math.max(0, this.classIndex - 1));
         }
      });
      this.screen.button(x + 68, by, 30, "↑", Bf4Button.Kind.SECONDARY, () -> this.select(draft.moveClass(this.classIndex, -1)));
      this.screen.button(x + 102, by, 30, "↓", Bf4Button.Kind.SECONDARY, () -> this.select(draft.moveClass(this.classIndex, 1)));

      FormationDraft.ClassDraft classDraft = this.currentClass();
      int rx = x + LIST_W + 10;
      int rw = w - LIST_W - 10;
      if (classDraft == null) {
         this.screen.note(rx, y + 4, "还没有兵种：点左下“新增兵种”");
         return;
      }

      this.buildClassFields(classDraft, rx, y, rw);
      int poolTop = y + 4 * STEP + 4;
      this.buildPool(classDraft, rx, poolTop, rw, y + h - poolTop);
   }

   private void buildClassFields(FormationDraft.ClassDraft classDraft, int x, int y, int w) {
      int column = (w - 8) / 3;
      this.screen.field(x, y, 28, column, "ID", classDraft.id, 32, value -> classDraft.id = value);
      this.screen.field(x + column + 4, y, 30, column, "名称", classDraft.name, FormationJson.MAX_CLASS_NAME_LENGTH, value -> classDraft.name = value);
      this.screen.field(x + 2 * (column + 4), y, 30, column, "图标", classDraft.icon, 8, value -> classDraft.icon = value);

      int row = y + STEP;
      this.screen.intField(x, row, 52, 52 + 34, "全方上限", classDraft.maxPlayers, FormationJson.MAX_SIDE_LIMIT, value -> classDraft.maxPlayers = value);
      this.screen.intField(x + 92, row, 52, 52 + 28, "小队上限", classDraft.maxPerSquad, FormationJson.MAX_SQUAD_LIMIT, value -> classDraft.maxPerSquad = value);
      // Base role (bots, revive, ammo boxes, default badge): one button cycling the four roles.
      int roleW = Math.min(90, x + w - (x + 180));
      this.screen.dynamicButton(x + 180, row, roleW, () -> "能力：" + classDraft.role.displayName(), () -> {
         SoldierClass[] roles = SoldierClass.values();
         classDraft.role = roles[(classDraft.role.ordinal() + 1) % roles.length];
         this.screen.markEdited();
      });

      row += STEP;
      // Armor needs: label 26 + four 17 px icons + two buttons (at least 2 × 28).
      int armorNeeds = 26 + 4 * 17 + 4 + 60;
      int descW = Math.max(100, Math.min(w * 3 / 5, w - 6 - armorNeeds));
      this.screen.field(x, row, 28, descW, "说明", classDraft.description, FormationJson.MAX_DESCRIPTION_LENGTH, value -> classDraft.description = value);
      this.armorX = x + descW + 32;
      this.armorY = row;
      this.screen.label(x + descW + 6, row + 4, "护甲");
      int armorButtons = this.armorX + 4 * 17 + 4;
      int remaining = x + w - armorButtons;
      boolean roomy = remaining >= 100;
      int captureW = roomy ? 64 : 28;
      int clearW = roomy ? 32 : 28;
      if (remaining >= captureW + clearW + 4) {
         this.screen.button(armorButtons, row, captureW, roomy ? "取当前穿戴" : "取", Bf4Button.Kind.SECONDARY, () -> this.captureArmor(classDraft));
         this.screen.button(armorButtons + captureW + 4, row, clearW, roomy ? "清除" : "清", Bf4Button.Kind.SECONDARY, () -> {
            java.util.Arrays.fill(classDraft.armor, "");
            this.screen.markEdited();
         });
      }

      row += STEP;
      int tabW = (w - 5 * 2) / 6;
      int tabX = x;
      for (LoadoutSlot each : LoadoutPresetDef.PRESET_SLOTS) {
         int count = classDraft.slots.containsKey(each) ? classDraft.slots.get(each).options.size() : 0;
         this.screen.toggle(tabX, row, tabW, each.displayName() + (count > 0 ? " " + count : ""), () -> this.slot == each, () -> {
            this.slot = each;
            this.optionIndex = -1;
            this.optionScroll = 0;
            this.screen.rebuild();
         });
         tabX += tabW + 2;
      }
   }

   private void buildPool(FormationDraft.ClassDraft classDraft, int x, int y, int w, int h) {
      FormationDraft.PoolDraft pool = classDraft.pool(this.slot);
      int listW = w * 58 / 100;
      this.optionListRect = new int[]{x, y, listW, h};
      int px = x + listW + 8;
      int pw = w - listW - 8;
      int half = (pw - 4) / 2;
      int row = y;
      this.screen.toggle(px, row, half, "可不携带", () -> pool.optional, () -> {
         pool.optional = !pool.optional;
         this.screen.markEdited();
      });
      this.screen.button(px + half + 4, row, half, "设为默认", Bf4Button.Kind.SECONDARY, () -> {
         if (this.optionIndex >= 0 && this.optionIndex < pool.options.size()) {
            pool.defaultId = pool.options.get(this.optionIndex).id();
            this.screen.markEdited();
         }
      });
      row += POOL_STEP;
      this.screen.button(px, row, half, "加入手持", Bf4Button.Kind.PRIMARY, () -> this.addFromHand(pool));
      this.screen.button(px + half + 4, row, half, "加入快捷栏", Bf4Button.Kind.SECONDARY, () -> this.addFromHotbar(pool));
      row += POOL_STEP;
      int third = (pw - 8) / 3;
      this.screen.button(px, row, third, "删除", Bf4Button.Kind.SECONDARY, () -> {
         if (this.optionIndex >= 0 && this.optionIndex < pool.options.size()) {
            pool.remove(this.optionIndex);
            this.optionIndex = Math.min(this.optionIndex, pool.options.size() - 1);
            this.screen.markEdited();
            this.screen.rebuild();
         }
      });
      this.screen.button(px + third + 4, row, third, "上移", Bf4Button.Kind.SECONDARY, () -> this.moveOption(pool, -1));
      this.screen.button(px + 2 * (third + 4), row, third, "下移", Bf4Button.Kind.SECONDARY, () -> this.moveOption(pool, 1));
      row += POOL_STEP;
      if (this.optionIndex < 0 || this.optionIndex >= pool.options.size()) {
         this.screen.note(px, row + 4, pool.options.isEmpty() ? "手持物品后点“加入手持”" : "点左侧选项以编辑");
         return;
      }

      int index = this.optionIndex;
      SlotOption option = pool.options.get(index);
      if (row + FormationEditorScreen.FIELD_H <= y + h) {
         this.screen.field(px, row, 30, pw, "ID", option.id(), 64, value -> pool.replace(index, pool.options.get(index).withId(value)));
         row += POOL_STEP;
      }

      if (row + FormationEditorScreen.FIELD_H <= y + h) {
         this.screen.field(px, row, 30, pw, "名称", option.label(), FormationJson.MAX_OPTION_LABEL_LENGTH, value -> pool.replace(index, pool.options.get(index).withLabel(value)));
         row += POOL_STEP;
      }

      if (row + FormationEditorScreen.FIELD_H <= y + h) {
         if (LoadoutPresetDef.isWeaponSlot(this.slot)) {
            this.screen.intField(px, row, 30, pw, "弹药", option.ammo(), SlotOption.MAX_AMMO, value -> pool.replace(index, pool.options.get(index).withAmmo(value)));
         } else {
            this.screen.intField(px, row, 30, pw, "数量", option.count(), SlotOption.MAX_COUNT, value -> pool.replace(index, pool.options.get(index).withCount(value)));
         }
      }
   }

   // ---- actions --------------------------------------------------------------------------

   private void select(int index) {
      this.classIndex = index;
      this.optionIndex = -1;
      this.optionScroll = 0;
      this.screen.markEdited();
      this.screen.rebuild();
   }

   private void moveOption(FormationDraft.PoolDraft pool, int delta) {
      if (this.optionIndex >= 0 && this.optionIndex < pool.options.size()) {
         this.optionIndex = pool.move(this.optionIndex, delta);
         this.screen.markEdited();
         this.screen.rebuild();
      }
   }

   private void addFromHand(FormationDraft.PoolDraft pool) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return;
      }

      ItemStack held = player.getMainHandItem();
      if (held.isEmpty()) {
         this.screen.setStatus("主手是空的：先拿着要加入的物品", false);
         return;
      }

      String error = this.add(pool, held);
      if (error != null) {
         this.screen.setStatus(error, false);
         return;
      }

      this.optionIndex = pool.options.size() - 1;
      this.screen.setStatus("已加入 " + held.getHoverName().getString(), true);
      this.screen.markEdited();
      this.screen.rebuild();
   }

   private void addFromHotbar(FormationDraft.PoolDraft pool) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return;
      }

      int added = 0;
      int skipped = 0;
      for (int i = 0; i < 9; i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (stack.isEmpty()) {
            continue;
         }

         if (this.add(pool, stack) == null) {
            added++;
         } else {
            skipped++;
         }
      }

      String skippedText = skipped > 0 ? "，跳过 " + skipped + " 个不适合此槽的物品" : "";
      this.screen.setStatus("从快捷栏加入 " + added + " 项" + skippedText, added > 0);
      if (added > 0) {
         this.optionIndex = pool.options.size() - 1;
         this.screen.markEdited();
         this.screen.rebuild();
      }
   }

   /** Adds a stack to the pool; returns why it was refused, or null. */
   @Nullable
   private String add(FormationDraft.PoolDraft pool, ItemStack stack) {
      if (pool.options.size() >= FormationJson.MAX_OPTIONS_PER_SLOT) {
         return "此槽最多 " + FormationJson.MAX_OPTIONS_PER_SLOT + " 项";
      }

      LoadoutCapture.Result result = LoadoutCapture.capture(this.slot, stack);
      if (result.error() != null) {
         return switch (result.error()) {
            case NOT_A_GUN -> "武器槽只能加入 TaCZ 枪械";
            case NO_GUN_ID -> "读不到这把枪的 ID";
            case NO_ITEM_ID -> "这个物品没有注册 ID";
         };
      }

      LoadoutCapture.Captured captured = result.captured();
      String snbt = captured.snbt() == null ? "" : captured.snbt();
      if (snbt.length() > FormationJson.MAX_OPTION_NBT_CHARS) {
         return "物品数据过大（超过 " + FormationJson.MAX_OPTION_NBT_CHARS + " 字符）";
      }

      int count = Math.max(1, Math.min(SlotOption.MAX_COUNT, captured.count()));
      pool.add(captured.itemId(), "", 0, count, snbt);
      return null;
   }

   private void captureArmor(FormationDraft.ClassDraft classDraft) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return;
      }

      // Inventory armor order is feet, legs, chest, head; the draft stores head first.
      for (int piece = 0; piece < 4; piece++) {
         ItemStack stack = player.getInventory().armor.get(3 - piece);
         ResourceLocation key = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
         classDraft.armor[piece] = key == null ? "" : key.toString();
      }

      this.screen.setStatus("已记录当前穿戴的护甲", true);
      this.screen.markEdited();
   }

   // ---- drawing --------------------------------------------------------------------------

   void renderBackground(GuiGraphics gg, int mouseX, int mouseY) {
      Font font = Minecraft.getInstance().font;
      this.renderClassList(gg, font, mouseX, mouseY);
      FormationDraft.ClassDraft classDraft = this.currentClass();
      if (classDraft == null) {
         return;
      }

      for (int piece = 0; piece < 4; piece++) {
         int iconX = this.armorX + piece * 17;
         gg.fill(iconX, this.armorY, iconX + 16, this.armorY + 16, 0x50000000);
         String armorId = classDraft.armor[piece];
         if (!armorId.isBlank()) {
            ClientItemIcons.draw(gg, ClientItemIcons.plain(armorId), iconX, this.armorY, 1.0F);
         }
      }

      this.renderOptionList(gg, font, classDraft.pool(this.slot), mouseX, mouseY);
   }

   void renderForeground(GuiGraphics gg, int mouseX, int mouseY) {
   }

   private void renderClassList(GuiGraphics gg, Font font, int mouseX, int mouseY) {
      this.classRows.clear();
      int[] r = this.classListRect;
      gg.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x50000000);
      List<FormationDraft.ClassDraft> classes = this.screen.draft.classes;
      int visible = Math.max(1, r[3] / CLASS_ROW_H);
      this.classScroll = Math.max(0, Math.min(this.classScroll, Math.max(0, classes.size() - visible)));
      for (int i = this.classScroll; i < classes.size() && i < this.classScroll + visible; i++) {
         FormationDraft.ClassDraft each = classes.get(i);
         int rowY = r[1] + (i - this.classScroll) * CLASS_ROW_H;
         boolean hovered = inside(mouseX, mouseY, r[0], rowY, r[2], CLASS_ROW_H - 1);
         Bf4Style.RowState state = i == this.classIndex ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int color = Bf4Style.row(gg, r[0], rowY, r[2], CLASS_ROW_H - 1, state);
         FormationWidgets.classBadge(gg, font, r[0] + 3, rowY + 3, 13, each.icon.isBlank() ? each.role.id() : each.icon, each.role.id(), each.name);
         String caps = FormationWidgets.capsText(each.maxPlayers, each.maxPerSquad);
         int capsW = font.width(caps);
         gg.drawString(font, PixelTheme.fit(font, each.name.isBlank() ? each.id : each.name, r[2] - 26 - capsW), r[0] + 20, rowY + 6, color, false);
         gg.drawString(font, caps, r[0] + r[2] - 4 - capsW, rowY + 6, state == Bf4Style.RowState.SELECTED ? 0xFF4A535B : Bf4Style.TEXT_MUTED, false);
         this.classRows.add(new int[]{r[0], rowY, r[2], CLASS_ROW_H - 1, i});
      }
   }

   private void renderOptionList(GuiGraphics gg, Font font, FormationDraft.PoolDraft pool, int mouseX, int mouseY) {
      this.optionRows.clear();
      int[] r = this.optionListRect;
      gg.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x50000000);
      if (pool.options.isEmpty()) {
         String empty = pool.optional ? "空槽：玩家不携带物品" : "不可留空，但还没有选项";
         gg.drawString(font, empty, r[0] + 6, r[1] + 6, pool.optional ? Bf4Style.TEXT_MUTED : Bf4Style.ENEMY, false);
         return;
      }

      String defaultId = pool.toPool().defaultOption() == null ? "" : pool.toPool().defaultOption().id();
      int visible = Math.max(1, r[3] / OPTION_ROW_H);
      this.optionScroll = Math.max(0, Math.min(this.optionScroll, Math.max(0, pool.options.size() - visible)));
      for (int i = this.optionScroll; i < pool.options.size() && i < this.optionScroll + visible; i++) {
         SlotOption option = pool.options.get(i);
         int rowY = r[1] + (i - this.optionScroll) * OPTION_ROW_H;
         boolean hovered = inside(mouseX, mouseY, r[0], rowY, r[2], OPTION_ROW_H - 1);
         Bf4Style.RowState state = i == this.optionIndex ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int color = Bf4Style.row(gg, r[0], rowY, r[2], OPTION_ROW_H - 1, state);
         if (option.id().equals(defaultId)) {
            Bf4Style.currentMarker(gg, r[0], rowY, OPTION_ROW_H - 1);
         }

         ClientItemIcons.draw(gg, ClientItemIcons.stack(this.slot.id(), option.itemId(), option.nbt()), r[0] + 4, rowY + 1, 1.0F);
         String label = ClientItemIcons.label(option.label(), this.slot.id(), option.itemId(), option.nbt());
         String suffix = LoadoutPresetDef.isWeaponSlot(this.slot) ? (option.ammo() > 0 ? " · " + option.ammo() + "发" : "") : " ×" + option.count();
         String tail = option.id().equals(defaultId) ? "默认" : "";
         int tailW = font.width(tail);
         gg.drawString(font, PixelTheme.fit(font, label + suffix, r[2] - 30 - tailW), r[0] + 24, rowY + 5, color, false);
         if (!tail.isEmpty()) {
            gg.drawString(font, tail, r[0] + r[2] - 4 - tailW, rowY + 5, state == Bf4Style.RowState.SELECTED ? Bf4Style.ACCENT_DARK : Bf4Style.ACCENT, false);
         }

         this.optionRows.add(new int[]{r[0], rowY, r[2], OPTION_ROW_H - 1, i});
      }
   }

   // ---- input ----------------------------------------------------------------------------

   boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      }

      for (int[] row : this.classRows) {
         if (inside(mouseX, mouseY, row[0], row[1], row[2], row[3])) {
            if (row[4] != this.classIndex) {
               this.classIndex = row[4];
               this.optionIndex = -1;
               this.optionScroll = 0;
               this.screen.rebuild();
            }

            return true;
         }
      }

      for (int[] row : this.optionRows) {
         if (inside(mouseX, mouseY, row[0], row[1], row[2], row[3])) {
            if (row[4] != this.optionIndex) {
               this.optionIndex = row[4];
               this.screen.rebuild();
            }

            return true;
         }
      }

      return false;
   }

   boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      int step = (int)Math.signum(delta);
      if (inside(mouseX, mouseY, this.classListRect[0], this.classListRect[1], this.classListRect[2], this.classListRect[3])) {
         this.classScroll = Math.max(0, this.classScroll - step);
         return true;
      }

      if (inside(mouseX, mouseY, this.optionListRect[0], this.optionListRect[1], this.optionListRect[2], this.optionListRect[3])) {
         this.optionScroll = Math.max(0, this.optionScroll - step);
         return true;
      }

      return false;
   }

   private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
      return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
   }
}
