package org.shee33.act0.battlefield.client.screen.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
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
 * Graphical editor for one formation (operators). Two pages: formation basics, and classes with
 * their slot pools. Every field is validated live with the same rules the server applies on save
 * ({@link FormationJson#validate}); saving uploads the whole formation and shows the server's
 * verdict.
 *
 * <p>Widgets are rebuilt whenever the page or the selected class/slot/option changes; text
 * fields write straight into the {@link FormationDraft}.
 */
public final class FormationEditorScreen extends Screen {
   static final int HEADER_H = 40;
   static final int FOOTER_H = 26;
   static final int MARGIN = 10;
   static final int ROW_H = 20;
   static final int FIELD_H = 16;

   enum Page {
      BASICS,
      CLASSES
   }

   private final Screen parent;
   final FormationDraft draft;
   private boolean createNew;
   private Page page = Page.BASICS;
   private final EditorBasicsPage basics = new EditorBasicsPage(this);
   private final EditorClassesPage classes = new EditorClassesPage(this);
   private final List<Label> labels = new ArrayList<>();
   private boolean dirty;
   private boolean problemsStale = true;
   private List<String> problems = List.of();
   /** Problems the server reported for the last refused save. */
   private List<String> serverProblems = List.of();
   private boolean showProblems;
   private boolean leaveArmed;
   private boolean saving;
   private String status = "";
   private boolean statusOk = true;

   /** Static text; a non-blank {@code tooltip} shows when the mouse is over the text. */
   private record Label(int x, int y, String text, int color, String tooltip) {
   }

   /**
    * @param createNew true for a formation that does not exist on the server yet (new or copy)
    */
   public FormationEditorScreen(Screen parent, FormationDraft draft, boolean createNew) {
      super(Component.literal("编辑编制"));
      this.parent = parent;
      this.draft = draft;
      this.createNew = createNew;
      this.dirty = createNew;
   }

   // ---- widget helpers for the pages -----------------------------------------------------

   void label(int x, int y, String text) {
      this.labels.add(new Label(x, y, text, Bf4Style.TEXT_DIM, ""));
   }

   /** Label with an explanation on hover (marked with a trailing "?"). */
   void label(int x, int y, String text, String tooltip) {
      this.labels.add(new Label(x, y, text + " §8?", Bf4Style.TEXT_DIM, tooltip));
   }

   void note(int x, int y, String text) {
      this.labels.add(new Label(x, y, text, Bf4Style.TEXT_MUTED, ""));
   }

   /** Labelled text field; {@code setter} runs on every edit. */
   EditBox field(int x, int y, int labelW, int w, String label, String value, int maxLength, Consumer<String> setter) {
      return this.field(x, y, labelW, w, label, "", value, maxLength, setter);
   }

   /** Labelled text field with a hover explanation on the label. */
   EditBox field(int x, int y, int labelW, int w, String label, String tooltip, String value, int maxLength, Consumer<String> setter) {
      if (tooltip.isBlank()) {
         this.label(x, y + 4, label);
      } else {
         this.label(x, y + 4, label, tooltip);
      }

      EditBox box = new EditBox(this.font, x + labelW, y, w - labelW, FIELD_H, Component.literal(label));
      box.setMaxLength(maxLength);
      box.setValue(value == null ? "" : value);
      box.setResponder(text -> {
         setter.accept(text);
         this.markEdited();
      });
      this.addRenderableWidget(box);
      return box;
   }

   /** Labelled non-negative integer field; empty reads as 0. */
   EditBox intField(int x, int y, int labelW, int w, String label, int value, int max, IntConsumer setter) {
      EditBox box = this.field(x, y, labelW, w, label, String.valueOf(value), String.valueOf(max).length(), text -> {
         int parsed = text.isEmpty() ? 0 : Integer.parseInt(text);
         setter.accept(Math.min(max, parsed));
      });
      box.setFilter(text -> text.chars().allMatch(Character::isDigit));
      return box;
   }

   MultiLineEditBox area(int x, int y, int w, int h, String value, int limit, Consumer<String> setter) {
      MultiLineEditBox box = new MultiLineEditBox(this.font, x, y, w, h, Component.literal(""), Component.literal("说明"));
      box.setCharacterLimit(limit);
      box.setValue(value == null ? "" : value);
      box.setValueListener(text -> {
         setter.accept(text);
         this.markEdited();
      });
      this.addRenderableWidget(box);
      return box;
   }

   Bf4Button button(int x, int y, int w, String text, Bf4Button.Kind kind, Runnable action) {
      return this.addRenderableWidget(Bf4Button.of(x, y, w, FIELD_H, text, kind, action));
   }

   Bf4Button toggle(int x, int y, int w, String text, java.util.function.BooleanSupplier on, Runnable action) {
      return this.addRenderableWidget(Bf4Button.toggle(x, y, w, FIELD_H, text, on, action));
   }

   /** Secondary button whose label is re-read every frame (cycling values, counters). */
   Bf4Button dynamicButton(int x, int y, int w, java.util.function.Supplier<String> text, Runnable action) {
      return this.addRenderableWidget(new Bf4Button(x, y, w, FIELD_H, text, Bf4Button.Kind.SECONDARY, () -> false, action));
   }

   Bf4Button swatch(int x, int y, int size, int rgb, java.util.function.BooleanSupplier on, Runnable action) {
      return this.addRenderableWidget(Bf4Button.swatch(x, y, size, rgb, on, action));
   }

   /** Records an edit: unsaved, needs revalidation. */
   void markEdited() {
      this.dirty = true;
      this.problemsStale = true;
      this.leaveArmed = false;
   }

   void setStatus(String text, boolean ok) {
      this.status = text;
      this.statusOk = ok;
   }

   /** Rebuild after a structural change (selection, list edits). */
   void rebuild() {
      this.rebuildWidgets();
   }

   boolean isCreateNew() {
      return this.createNew;
   }

   List<String> problems() {
      if (this.problemsStale) {
         this.problems = FormationJson.validate(this.draft.toDef());
         this.problemsStale = false;
      }

      return this.problems;
   }

   // ---- lifecycle ------------------------------------------------------------------------

   @Override
   protected void init() {
      this.labels.clear();
      int tabX = this.width / 2 - 100;
      this.addRenderableWidget(Bf4Button.toggle(tabX, HEADER_H - 18, 96, 16, "基本信息", () -> this.page == Page.BASICS, () -> this.switchPage(Page.BASICS)));
      this.addRenderableWidget(Bf4Button.toggle(tabX + 100, HEADER_H - 18, 96, 16, "兵种与配装", () -> this.page == Page.CLASSES, () -> this.switchPage(Page.CLASSES)));

      int footerY = this.height - FOOTER_H + 5;
      this.addRenderableWidget(new Bf4Button(MARGIN, footerY, 70, FIELD_H, () -> "问题 " + this.problems().size(), Bf4Button.Kind.TOGGLE, () -> this.showProblems, () -> this.showProblems = !this.showProblems));
      this.addRenderableWidget(Bf4Button.of(this.width - MARGIN - 64, footerY, 64, FIELD_H, "返回", Bf4Button.Kind.SECONDARY, this::onClose));
      this.addRenderableWidget(new Bf4Button(this.width - MARGIN - 152, footerY, 84, FIELD_H, () -> this.saving ? "保存中…" : "保存", Bf4Button.Kind.PRIMARY, () -> false, this::save));

      int top = HEADER_H + 8;
      int bottom = this.height - FOOTER_H - 4;
      if (this.page == Page.BASICS) {
         this.basics.build(MARGIN, top, this.width - 2 * MARGIN, bottom - top);
      } else {
         this.classes.build(MARGIN, top, this.width - 2 * MARGIN, bottom - top);
      }
   }

   private void switchPage(Page next) {
      if (this.page != next) {
         this.page = next;
         this.rebuildWidgets();
      }
   }

   @Override
   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      Bf4Style.scrim(gg, this.width, this.height);
      gg.fill(0, 0, this.width, HEADER_H, Bf4Style.PANEL);
      gg.fill(0, 0, 3, HEADER_H, Bf4Style.opaque(this.draft.color));
      String sub = (this.createNew ? "新建 · " : "编辑 · ") + this.draft.id + (this.dirty ? " · 未保存" : "");
      gg.drawString(this.font, sub, MARGIN, 7, this.dirty ? Bf4Style.ACCENT : Bf4Style.TEXT_MUTED, false);
      // The title must end before the page tabs that start at width / 2 - 100.
      int titleRoom = Math.max(30, Math.round((this.width / 2 - 100 - MARGIN - 8) / 1.5F));
      Bf4Style.scaledText(gg, this.font, PixelTheme.fit(this.font, this.draft.name.isBlank() ? "（未命名）" : this.draft.name, titleRoom), MARGIN, 19, 1.5F, Bf4Style.TEXT);

      int top = HEADER_H + 8;
      int bottom = this.height - FOOTER_H - 4;
      Bf4Style.panel(gg, MARGIN - 4, top - 4, this.width - 2 * MARGIN + 8, bottom - top + 8);
      if (this.page == Page.CLASSES) {
         this.classes.renderBackground(gg, mouseX, mouseY);
      } else {
         this.basics.renderBackground(gg);
      }

      Label hoveredLabel = null;
      for (Label label : this.labels) {
         gg.drawString(this.font, label.text, label.x, label.y, label.color, false);
         boolean over = mouseX >= label.x && mouseX < label.x + this.font.width(label.text) && mouseY >= label.y - 2 && mouseY < label.y + 10;
         if (over && !label.tooltip.isBlank()) {
            hoveredLabel = label;
         }
      }

      int footerTop = this.height - FOOTER_H;
      gg.fill(0, footerTop, this.width, this.height, Bf4Style.PANEL);
      gg.fill(0, footerTop, this.width, footerTop + 1, Bf4Style.HAIRLINE);
      String shown = !this.status.isBlank() ? this.status : this.problems().isEmpty() ? "校验通过，可以保存" : "修正问题后才能保存";
      int statusColor = !this.status.isBlank() ? (this.statusOk ? Bf4Style.POSITIVE : Bf4Style.ENEMY) : this.problems().isEmpty() ? Bf4Style.POSITIVE : Bf4Style.TEXT_DIM;
      gg.drawString(this.font, PixelTheme.fit(this.font, shown, this.width - 2 * MARGIN - 240), MARGIN + 78, footerTop + 9, statusColor, false);

      super.render(gg, mouseX, mouseY, partialTick);
      if (this.page == Page.CLASSES) {
         this.classes.renderForeground(gg, mouseX, mouseY);
      }

      if (this.showProblems) {
         this.renderProblems(gg);
      } else if (hoveredLabel != null) {
         gg.renderTooltip(this.font, this.font.split(Component.literal(hoveredLabel.tooltip), 220), mouseX, mouseY);
      }
   }

   private void renderProblems(GuiGraphics gg) {
      List<String> shown = new ArrayList<>(this.serverProblems);
      for (String problem : this.problems()) {
         if (!shown.contains(problem)) {
            shown.add(problem);
         }
      }

      int w = Math.min(420, this.width - 40);
      int h = Math.min(this.height - HEADER_H - FOOTER_H - 20, 40 + shown.size() * 20);
      int x = (this.width - w) / 2;
      int y = this.height - FOOTER_H - 6 - h;
      gg.pose().pushPose();
      gg.pose().translate(0.0F, 0.0F, 400.0F);
      gg.fill(x, y, x + w, y + h, 0xF0101418);
      Bf4Style.outline(gg, x, y, w, h, Bf4Style.HAIRLINE_STRONG);
      gg.drawString(this.font, shown.isEmpty() ? "没有问题" : "问题（" + shown.size() + "）", x + 8, y + 7, shown.isEmpty() ? Bf4Style.POSITIVE : Bf4Style.ENEMY, false);
      int lineY = y + 22;
      for (String problem : shown) {
         for (FormattedCharSequence line : FormationWidgets.wrap(this.font, "• " + problem, w - 16, 3)) {
            if (lineY > y + h - 12) {
               gg.pose().popPose();
               return;
            }

            gg.drawString(this.font, line, x + 8, lineY, Bf4Style.TEXT, false);
            lineY += 10;
         }
      }

      gg.pose().popPose();
   }

   // ---- save / leave ---------------------------------------------------------------------

   private void save() {
      if (this.saving) {
         return;
      }

      List<String> current = this.problems();
      if (!current.isEmpty()) {
         this.showProblems = true;
         this.setStatus("有 " + current.size() + " 个问题，修正后再保存", false);
         return;
      }

      this.saving = true;
      this.serverProblems = List.of();
      this.setStatus("正在保存…", true);
      ClientFormationEditor.upload(this.draft, this.createNew);
   }

   /** Server answer after a save (or another action). */
   public void onServerState(FormationEditorStateDto state) {
      if (!this.saving) {
         return;
      }

      this.saving = false;
      this.setStatus(state.resultMessage(), state.resultOk());
      if (state.resultOk()) {
         this.dirty = false;
         this.createNew = false;
         this.serverProblems = List.of();
      } else {
         this.serverProblems = state.problems();
         this.showProblems = !state.problems().isEmpty();
      }
   }

   @Override
   public void onClose() {
      if (this.dirty && !this.leaveArmed) {
         this.leaveArmed = true;
         this.setStatus("有未保存的修改：再按一次返回将放弃", false);
         return;
      }

      ClientFormationEditor.request(FormationEditorActionPacket.Action.LIST, "", "");
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (this.page == Page.CLASSES && this.classes.mouseClicked(mouseX, mouseY, button)) {
         return true;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      if (this.page == Page.CLASSES && this.classes.mouseScrolled(mouseX, mouseY, delta)) {
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, delta);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
