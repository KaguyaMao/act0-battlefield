package org.shee33.act0.battlefield.client.screen.editor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.shee33.act0.battlefield.client.ClientFormationEditor;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.formation.FormationDef;
import org.shee33.act0.battlefield.formation.FormationDraft;
import org.shee33.act0.battlefield.formation.FormationJson;
import org.shee33.act0.battlefield.network.FormationEditorStateDto;

/**
 * "基本信息" page: names, faction id, icon and image, description on the left; colour, sides and
 * maps on the right.
 */
final class EditorBasicsPage {
   /** BF4-like team and accent colours offered as one-click swatches. */
   private static final int[] PALETTE = {0x5B8BD9, 0x4FB4E6, 0x6DBF67, 0xA3B86C, 0xE0B341, 0xF0821E, 0xE6533C, 0x9C6ADE};
   private static final int LABEL_W = 64;

   private final FormationEditorScreen screen;
   private int swatchX;
   private int swatchY;
   private EditBox colorBox;

   EditorBasicsPage(FormationEditorScreen screen) {
      this.screen = screen;
   }

   void build(int x, int y, int w, int h) {
      FormationDraft draft = this.screen.draft;
      int columnW = (w - 12) / 2;
      int left = x;
      int right = x + columnW + 12;
      int row = y;
      this.screen.note(left, row + 4, "ID：" + draft.id + (this.screen.isCreateNew() ? "（新建，保存后创建文件）" : "（文件名，不可修改）"));
      row += FormationEditorScreen.ROW_H;
      this.screen.field(left, row, LABEL_W, columnW, "名称", draft.name, FormationDef.MAX_NAME_LENGTH, value -> draft.name = value);
      row += FormationEditorScreen.ROW_H;
      String shortTip = "对局中作为阵营名显示；留空取名称前 " + FactionNames.MAX_LENGTH + " 字";
      this.screen.field(left, row, LABEL_W, columnW, "简称", shortTip, draft.shortName, FactionNames.MAX_LENGTH, value -> draft.shortName = value);
      row += FormationEditorScreen.ROW_H;
      String factionTip = "阵营编号相同的编制不会同时出现在双方（后手方的候选会排除先手方选中的编号）";
      this.screen.field(left, row, LABEL_W, columnW, "阵营编号", factionTip, draft.factionId, 64, value -> draft.factionId = value);
      row += FormationEditorScreen.ROW_H;
      this.screen.field(left, row, LABEL_W, columnW, "图标文字", "投票卡片上的徽记，1-2 个字或符号，如 ★", draft.icon, 8, value -> draft.icon = value);
      row += FormationEditorScreen.ROW_H;
      String imageTip = "投票卡片图片的资源位置，如 act0_battlefield:textures/gui/formations/x.png；留空用颜色与图标";
      this.screen.field(left, row, LABEL_W, columnW, "卡片图片", imageTip, draft.image, 128, value -> draft.image = value);
      row += FormationEditorScreen.ROW_H + 2;
      this.screen.label(left, row, "说明（最多 " + FormationJson.MAX_DESCRIPTION_LENGTH + " 字）");
      int areaH = Math.max(32, Math.min(72, y + h - row - 12));
      this.screen.area(left, row + 11, columnW, areaH, draft.description, FormationJson.MAX_DESCRIPTION_LENGTH, value -> draft.description = value);

      int rightRow = y;
      this.colorBox = this.screen.field(right, rightRow, LABEL_W, LABEL_W + 70, "颜色 #", hex(draft.color), 6, value -> {
         if (value.length() == 6) {
            draft.color = Integer.parseInt(value, 16);
         }
      });
      this.colorBox.setFilter(text -> text.chars().allMatch(c -> Character.digit(c, 16) >= 0));
      this.swatchX = right + LABEL_W + 76;
      this.swatchY = rightRow;
      rightRow += FormationEditorScreen.ROW_H;
      for (int i = 0; i < PALETTE.length; i++) {
         int color = PALETTE[i];
         this.screen.swatch(right + LABEL_W + i * 20, rightRow, 16, color, () -> (draft.color & 0xFFFFFF) == color, () -> {
            draft.color = color;
            this.colorBox.setValue(hex(color));
         });
      }

      rightRow += FormationEditorScreen.ROW_H + 4;
      this.screen.label(right, rightRow + 4, "阵营方", "都不选 = 双方都可抽到。突破模式中甲方为进攻方。");
      this.screen.toggle(right + LABEL_W, rightRow, 60, "甲方", () -> draft.sides.contains(Faction.ALPHA), () -> this.toggleSide(Faction.ALPHA));
      this.screen.toggle(right + LABEL_W + 64, rightRow, 60, "乙方", () -> draft.sides.contains(Faction.BRAVO), () -> this.toggleSide(Faction.BRAVO));
      rightRow += FormationEditorScreen.ROW_H + 4;
      this.screen.label(right, rightRow, "地图", "都不选 = 全部地图都可抽到此编制");
      rightRow += 12;
      this.buildMapToggles(right, rightRow, columnW, y + h - rightRow);
   }

   private void buildMapToggles(int x, int y, int w, int h) {
      FormationDraft draft = this.screen.draft;
      Set<String> keys = new LinkedHashSet<>();
      FormationEditorStateDto state = ClientFormationEditor.state();
      if (state != null) {
         keys.addAll(state.arenaKeys());
      }

      // Maps already in the formation but unknown to the server stay visible so they can be removed.
      keys.addAll(draft.maps);
      List<String> sorted = new ArrayList<>(keys);
      int chipX = x;
      int chipY = y;
      for (String key : sorted) {
         int chipW = Math.min(w, this.screen.getMinecraft().font.width(key) + 14);
         if (chipX + chipW > x + w) {
            chipX = x;
            chipY += FormationEditorScreen.FIELD_H + 4;
         }

         if (chipY + FormationEditorScreen.FIELD_H > y + h) {
            this.screen.note(x, chipY, "……地图过多，其余请在 JSON 中编辑");
            return;
         }

         this.screen.toggle(chipX, chipY, chipW, key, () -> draft.maps.contains(key), () -> this.toggleMap(key));
         chipX += chipW + 4;
      }

      if (sorted.isEmpty()) {
         this.screen.note(x, chipY + 4, "服务器没有已知地图");
      }
   }

   private void toggleSide(Faction side) {
      FormationDraft draft = this.screen.draft;
      if (!draft.sides.remove(side)) {
         draft.sides.add(side);
      }

      this.screen.markEdited();
   }

   private void toggleMap(String key) {
      FormationDraft draft = this.screen.draft;
      if (!draft.maps.remove(key)) {
         draft.maps.add(key);
      }

      this.screen.markEdited();
   }

   void renderBackground(GuiGraphics gg) {
      int color = Bf4Style.opaque(this.screen.draft.color);
      gg.fill(this.swatchX, this.swatchY, this.swatchX + 16, this.swatchY + 16, color);
      Bf4Style.outline(gg, this.swatchX, this.swatchY, 16, 16, Bf4Style.HAIRLINE_STRONG);
   }

   private static String hex(int color) {
      return String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
   }
}
