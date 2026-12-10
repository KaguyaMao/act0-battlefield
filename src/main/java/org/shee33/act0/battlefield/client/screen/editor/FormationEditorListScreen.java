package org.shee33.act0.battlefield.client.screen.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.shee33.act0.battlefield.client.ClientFormationEditor;
import org.shee33.act0.battlefield.client.FormationWidgets;
import org.shee33.act0.battlefield.client.screen.Bf4Button;
import org.shee33.act0.battlefield.client.screen.Bf4Style;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.formation.FormationDraft;
import org.shee33.act0.battlefield.formation.FormationJson;
import org.shee33.act0.battlefield.network.FormationEditorActionPacket;
import org.shee33.act0.battlefield.network.FormationEditorStateDto;

/**
 * Formation library (operators): every loaded formation and every rejected file, with actions
 * to edit, copy, delete, create, reload the directory and import a map's legacy presets.
 * Every action is re-checked by the server.
 */
public final class FormationEditorListScreen extends Screen {
   private static final int HEADER_H = 40;
   private static final int FOOTER_H = 50;
   private static final int ROW_H = 24;
   private static final int MARGIN = 10;

   /** Selected row: index into formations, then rejected files after them. */
   private int selected;
   private int scroll;
   /** Delete needs a second click on the same entry. */
   @Nullable
   private String deleteArmedFor;
   private EditBox newIdBox;
   private String newIdText = "";
   private final List<int[]> rowRects = new ArrayList<>();

   public FormationEditorListScreen() {
      super(Component.literal("编制编辑器"));
   }

   public void onServerState(FormationEditorStateDto state) {
      this.deleteArmedFor = null;
      this.selected = Math.max(0, Math.min(this.selected, this.rowCount(state) - 1));
   }

   private static int rowCount(FormationEditorStateDto state) {
      return state == null ? 0 : state.formations().size() + state.rejected().size();
   }

   @Override
   protected void init() {
      int listW = Math.max(180, this.width * 45 / 100);
      int rightX = MARGIN + listW + 10;
      int rightW = this.width - rightX - MARGIN;
      int buttonsY = HEADER_H + 64;
      int buttonW = Math.min(110, (rightW - 16 - 8) / 3);
      int buttonX = rightX + 8;
      this.addRenderableWidget(Bf4Button.of(buttonX, buttonsY, buttonW, 18, "编辑", Bf4Button.Kind.PRIMARY, this::editSelected));
      this.addRenderableWidget(Bf4Button.of(buttonX + buttonW + 4, buttonsY, buttonW, 18, "复制为新编制", Bf4Button.Kind.SECONDARY, this::copySelected));
      this.addRenderableWidget(new Bf4Button(
         buttonX + 2 * (buttonW + 4), buttonsY, buttonW, 18, () -> this.isDeleteArmed() ? "再点确认删除" : "删除", Bf4Button.Kind.SECONDARY, () -> false, this::deleteSelected
      ));

      // Footer row 1: new id + create; row 2: legacy import on the left, reload/close on the right.
      int row1 = this.height - FOOTER_H + 6;
      int row2 = this.height - FOOTER_H + 28;
      this.newIdBox = new EditBox(this.font, MARGIN + 56, row1, 120, 16, Component.literal("新编制 ID"));
      this.newIdBox.setMaxLength(48);
      this.newIdBox.setValue(this.newIdText);
      this.newIdBox.setFilter(text -> text.equals(text.toLowerCase(Locale.ROOT)));
      this.newIdBox.setResponder(text -> this.newIdText = text);
      this.addRenderableWidget(this.newIdBox);
      this.addRenderableWidget(Bf4Button.of(MARGIN + 180, row1 - 1, 70, 18, "新建编制", Bf4Button.Kind.PRIMARY, this::createNew));
      this.addRenderableWidget(Bf4Button.of(MARGIN, row2, 120, 16, "导入本图甲方旧配装", Bf4Button.Kind.SECONDARY, () -> this.importLegacy("ALPHA")));
      this.addRenderableWidget(Bf4Button.of(MARGIN + 124, row2, 120, 16, "导入本图乙方旧配装", Bf4Button.Kind.SECONDARY, () -> this.importLegacy("BRAVO")));
      this.addRenderableWidget(Bf4Button.of(this.width - MARGIN - 60, row2, 60, 16, "关闭", Bf4Button.Kind.SECONDARY, this::onClose));
      this.addRenderableWidget(Bf4Button.of(this.width - MARGIN - 144, row2, 80, 16, "重载目录", Bf4Button.Kind.SECONDARY,
         () -> ClientFormationEditor.request(FormationEditorActionPacket.Action.RELOAD, "", "")));
   }

   @Override
   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      Bf4Style.scrim(gg, this.width, this.height);
      FormationEditorStateDto state = ClientFormationEditor.state();
      gg.fill(0, 0, this.width, HEADER_H, Bf4Style.PANEL);
      gg.drawString(this.font, state == null ? "" : PixelTheme.fit(this.font, "目录：" + state.directory(), this.width / 2), MARGIN, 7, Bf4Style.TEXT_MUTED, false);
      Bf4Style.scaledText(gg, this.font, "编制编辑器", MARGIN, 19, 1.5F, Bf4Style.TEXT);
      if (state != null && !state.resultMessage().isBlank()) {
         String message = PixelTheme.fit(this.font, state.resultMessage(), this.width / 2 - 20);
         int color = state.resultOk() ? Bf4Style.POSITIVE : Bf4Style.ENEMY;
         gg.drawString(this.font, message, this.width - MARGIN - this.font.width(message), 19, color, false);
      }

      int listW = Math.max(180, this.width * 45 / 100);
      int listTop = HEADER_H + 8;
      int listBottom = this.height - FOOTER_H - 4;
      Bf4Style.panel(gg, MARGIN, listTop, listW, listBottom - listTop);
      this.renderRows(gg, state, MARGIN, listTop + 4, listW, listBottom - listTop - 8, mouseX, mouseY);
      int rightX = MARGIN + listW + 10;
      int rightW = this.width - rightX - MARGIN;
      Bf4Style.panel(gg, rightX, listTop, rightW, listBottom - listTop);
      this.renderDetails(gg, state, rightX, listTop, rightW, listBottom - listTop);

      int footerTop = this.height - FOOTER_H;
      gg.fill(0, footerTop, this.width, this.height, Bf4Style.PANEL);
      gg.fill(0, footerTop, this.width, footerTop + 1, Bf4Style.HAIRLINE);
      gg.drawString(this.font, "新编制 ID", MARGIN, footerTop + 10, Bf4Style.TEXT_DIM, false);
      String idProblem = this.newIdProblem(state);
      int noteX = MARGIN + 258;
      int noteW = this.width - noteX - MARGIN;
      if (idProblem != null && !this.newIdText.isEmpty()) {
         gg.drawString(this.font, PixelTheme.fit(this.font, idProblem, noteW), noteX, footerTop + 10, Bf4Style.ENEMY, false);
      } else {
         gg.drawString(this.font, PixelTheme.fit(this.font, "新建/复制/导入都用这个 ID（也是文件名）", noteW), noteX, footerTop + 10, Bf4Style.TEXT_MUTED, false);
      }

      super.render(gg, mouseX, mouseY, partialTick);
   }

   private void renderRows(GuiGraphics gg, FormationEditorStateDto state, int x, int y, int w, int h, int mouseX, int mouseY) {
      this.rowRects.clear();
      if (state == null) {
         gg.drawString(this.font, "正在读取…", x + 8, y + 4, Bf4Style.TEXT_DIM, false);
         return;
      }

      int visible = Math.max(1, h / ROW_H);
      int total = rowCount(state);
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, total - visible)));
      for (int i = this.scroll; i < total && i < this.scroll + visible; i++) {
         int rowY = y + (i - this.scroll) * ROW_H;
         boolean hovered = mouseX >= x + 4 && mouseX < x + w - 4 && mouseY >= rowY && mouseY < rowY + ROW_H - 2;
         Bf4Style.RowState rowState = i == this.selected ? Bf4Style.RowState.SELECTED : hovered ? Bf4Style.RowState.HOVER : Bf4Style.RowState.IDLE;
         int textColor = Bf4Style.row(gg, x + 4, rowY, w - 8, ROW_H - 2, rowState);
         int dim = rowState == Bf4Style.RowState.SELECTED ? 0xFF4A535B : Bf4Style.TEXT_MUTED;
         if (i < state.formations().size()) {
            FormationEditorStateDto.Entry entry = state.formations().get(i);
            gg.fill(x + 4, rowY, x + 7, rowY + ROW_H - 2, Bf4Style.opaque(entry.color()));
            gg.drawString(this.font, PixelTheme.fit(this.font, entry.name(), w / 2), x + 12, rowY + 3, textColor, false);
            String meta = entry.id() + " · " + entry.factionId() + " · " + entry.classCount() + " 兵种";
            gg.drawString(this.font, PixelTheme.fit(this.font, meta, w - 24), x + 12, rowY + 13, dim, false);
         } else {
            FormationEditorStateDto.Rejected rejected = state.rejected().get(i - state.formations().size());
            gg.fill(x + 4, rowY, x + 7, rowY + ROW_H - 2, Bf4Style.ENEMY);
            gg.drawString(this.font, rejected.id() + "  §c[拒载]", x + 12, rowY + 3, textColor, false);
            String first = rejected.problems().isEmpty() ? "" : rejected.problems().get(0);
            gg.drawString(this.font, PixelTheme.fit(this.font, first, w - 24), x + 12, rowY + 13, dim, false);
         }

         this.rowRects.add(new int[]{x + 4, rowY, w - 8, ROW_H - 2, i});
      }

      if (total == 0) {
         gg.drawString(this.font, "还没有编制，在下方输入 ID 新建，或导入本图旧配装", x + 8, y + 4, Bf4Style.TEXT_DIM, false);
      }
   }

   private void renderDetails(GuiGraphics gg, FormationEditorStateDto state, int x, int y, int w, int h) {
      if (state == null || rowCount(state) == 0) {
         return;
      }

      int textX = x + 8;
      int textW = w - 16;
      if (this.selected < state.formations().size()) {
         FormationEditorStateDto.Entry entry = state.formations().get(this.selected);
         gg.fill(x, y, x + w, y + 3, Bf4Style.opaque(entry.color()));
         Bf4Style.scaledText(gg, this.font, PixelTheme.fit(this.font, entry.name(), textW * 2 / 3), textX, y + 10, 1.5F, Bf4Style.TEXT);
         gg.drawString(this.font, "ID " + entry.id() + " · 阵营编号 " + entry.factionId(), textX, y + 28, Bf4Style.TEXT_DIM, false);
         String maps = entry.maps().isEmpty() ? "全部地图" : String.join("、", entry.maps());
         String sides = entry.sides().isEmpty() || entry.sides().size() == 2 ? "双方" : entry.sides().get(0);
         gg.drawString(this.font, PixelTheme.fit(this.font, "地图：" + maps + " · 阵营方：" + sides, textW), textX, y + 40, Bf4Style.TEXT_DIM, false);
         int lineY = y + 90;
         List<FormattedCharSequence> help = FormationWidgets.wrap(this.font, "编辑会把整份编制发给服务器校验后保存；进行中的对局沿用开局时的编制，下一局起生效。", textW, 4);
         for (FormattedCharSequence line : help) {
            gg.drawString(this.font, line, textX, lineY, Bf4Style.TEXT_MUTED, false);
            lineY += 10;
         }

         return;
      }

      FormationEditorStateDto.Rejected rejected = state.rejected().get(this.selected - state.formations().size());
      gg.fill(x, y, x + w, y + 3, Bf4Style.ENEMY);
      Bf4Style.scaledText(gg, this.font, rejected.id() + ".json", textX, y + 10, 1.5F, Bf4Style.TEXT);
      gg.drawString(this.font, "未加载：修正文件后重载目录，或删除", textX, y + 28, Bf4Style.ENEMY, false);
      int lineY = y + 90;
      for (String problem : rejected.problems()) {
         for (FormattedCharSequence line : FormationWidgets.wrap(this.font, "• " + problem, textW, 3)) {
            if (lineY > y + h - 12) {
               return;
            }

            gg.drawString(this.font, line, textX, lineY, Bf4Style.TEXT_DIM, false);
            lineY += 10;
         }
      }
   }

   // ---- actions --------------------------------------------------------------------------

   @Nullable
   private String selectedFormationId() {
      FormationEditorStateDto state = ClientFormationEditor.state();
      if (state == null || this.selected >= state.formations().size()) {
         return null;
      }

      return state.formations().get(this.selected).id();
   }

   @Nullable
   private String selectedAnyId() {
      FormationEditorStateDto state = ClientFormationEditor.state();
      if (state == null || this.selected >= rowCount(state)) {
         return null;
      }

      if (this.selected < state.formations().size()) {
         return state.formations().get(this.selected).id();
      }

      return state.rejected().get(this.selected - state.formations().size()).id();
   }

   private void editSelected() {
      String id = this.selectedFormationId();
      if (id != null) {
         ClientFormationEditor.request(FormationEditorActionPacket.Action.LOAD, id, "");
      }
   }

   /** Copy: loads the formation, then the editor opens it as a new one under the typed id. */
   private void copySelected() {
      String id = this.selectedFormationId();
      if (id != null && this.newIdProblem(ClientFormationEditor.state()) == null) {
         ClientFormationEditor.requestCopy(id, this.newIdText);
      }
   }

   private boolean isDeleteArmed() {
      String id = this.selectedAnyId();
      return id != null && id.equals(this.deleteArmedFor);
   }

   private void deleteSelected() {
      String id = this.selectedAnyId();
      if (id == null) {
         return;
      }

      if (!id.equals(this.deleteArmedFor)) {
         this.deleteArmedFor = id;
         return;
      }

      this.deleteArmedFor = null;
      ClientFormationEditor.request(FormationEditorActionPacket.Action.DELETE, id, "");
   }

   private void createNew() {
      if (this.newIdProblem(ClientFormationEditor.state()) == null) {
         this.minecraft.setScreen(new FormationEditorScreen(this, FormationDraft.blank(this.newIdText), true));
      }
   }

   private void importLegacy(String side) {
      if (this.newIdProblem(ClientFormationEditor.state()) == null) {
         ClientFormationEditor.request(FormationEditorActionPacket.Action.IMPORT_LEGACY, this.newIdText, side);
      }
   }

   /** Why the typed id cannot be used for a new formation, or null when it can. */
   @Nullable
   private String newIdProblem(@Nullable FormationEditorStateDto state) {
      if (this.newIdText.isEmpty()) {
         return "先在左下输入新编制 ID";
      }

      if (!FormationJson.FORMATION_ID.matcher(this.newIdText).matches()) {
         return "ID 只能用小写字母、数字、_、-（1-48 位）";
      }

      if (state != null) {
         for (FormationEditorStateDto.Entry entry : state.formations()) {
            if (entry.id().equals(this.newIdText)) {
               return "已有同 ID 的编制";
            }
         }

         for (FormationEditorStateDto.Rejected rejected : state.rejected()) {
            if (rejected.id().equals(this.newIdText)) {
               return "已有同名的拒载文件";
            }
         }
      }

      return null;
   }

   // ---- input ----------------------------------------------------------------------------

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      for (int[] rect : this.rowRects) {
         if (mouseX >= rect[0] && mouseX < rect[0] + rect[2] && mouseY >= rect[1] && mouseY < rect[1] + rect[3]) {
            if (this.selected == rect[4] && button == 0) {
               this.editSelected();
            }

            this.selected = rect[4];
            this.deleteArmedFor = null;
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(delta));
      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
