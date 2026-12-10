package org.shee33.act0.battlefield.client.screen;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;
import org.shee33.act0.battlefield.client.ClientFormationFlow;
import org.shee33.act0.battlefield.client.FormationFlowLine;
import org.shee33.act0.battlefield.client.FormationWidgets;
import org.shee33.act0.battlefield.formation.FlowStep;
import org.shee33.act0.battlefield.formation.FormationFlow;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.FormationCardDto;
import org.shee33.act0.battlefield.network.FormationFlowDto;
import org.shee33.act0.battlefield.network.FormationVotePacket;

/**
 * Pre-match formation screen, BF4 style. One screen for the whole selection so it never flickers
 * between rounds:
 * <ul>
 *   <li>own side voting: grid of candidate tiles with live vote bars;</li>
 *   <li>other side voting: own decision (if any) vs a hidden card;</li>
 *   <li>reveal: both formations side by side, sliding in.</li>
 * </ul>
 * Mouse: click a tile to vote. Keys: arrows move, Enter/Space vote, 1-9 vote directly.
 * The server re-checks every vote; this screen only shows what the server sent.
 */
public final class FormationVoteScreen extends Screen {
   private static final int HEADER_H = 40;
   private static final int FOOTER_H = 22;
   private static final int MARGIN = 12;
   private static final int GAP = 8;
   private static final int MIN_TILE_W = 112;
   private static final int MAX_TILE_W = 168;
   private static final int MIN_TILE_H = 120;
   private static final int MAX_TILE_H = 210;
   /** Reveal slide-in duration in milliseconds. */
   private static final long REVEAL_SLIDE_MS = 450L;

   private int focusIndex;
   private int lastStage = -1;
   private long stageStartedAtMs = System.currentTimeMillis();
   /** Tile rectangles from the last frame, in candidate order, for hit-testing. */
   private int[][] tileRects = new int[0][];
   private int scrollY;
   private int contentHeight;

   public FormationVoteScreen() {
      super(Component.literal("编制选择"));
   }

   /** Called by {@code FormationScreens} when a new flow snapshot arrived. */
   public void onFlowUpdated() {
      FormationFlowDto flow = ClientFormationFlow.current();
      if (flow != null && flow.stage() != this.lastStage) {
         this.lastStage = flow.stage();
         this.stageStartedAtMs = System.currentTimeMillis();
         this.focusIndex = Math.max(0, flow.candidates().indexOf(this.candidateById(flow, flow.myVote())));
         this.scrollY = 0;
      }
   }

   @Override
   protected void init() {
      this.onFlowUpdated();
   }

   @Override
   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      Bf4Style.scrim(gg, this.width, this.height);
      FormationFlowDto flow = ClientFormationFlow.current();
      if (flow == null) {
         return;
      }

      if (flow.stage() != this.lastStage) {
         this.onFlowUpdated();
      }

      this.renderHeader(gg, flow);
      int bodyTop = HEADER_H + 22;
      int bodyBottom = this.height - FOOTER_H - 6;
      if (this.isMyVote(flow)) {
         this.renderVoteGrid(gg, flow, bodyTop, bodyBottom, mouseX, mouseY);
      } else {
         this.tileRects = new int[0][];
         this.renderVersus(gg, flow, bodyTop, bodyBottom);
      }

      this.renderFooter(gg, flow);
   }

   // ---- header / footer -----------------------------------------------------------------

   private void renderHeader(GuiGraphics gg, FormationFlowDto flow) {
      gg.fill(0, 0, this.width, HEADER_H, Bf4Style.PANEL);
      gg.fill(0, HEADER_H, this.width, HEADER_H + 1, Bf4Style.HAIRLINE);
      String mode = flow.modeLabel().isBlank() ? "" : flow.modeLabel() + " · ";
      String side = this.sideName(flow, flow.mySide());
      gg.drawString(this.font, mode + "本方：" + side, MARGIN, 7, Bf4Style.TEXT_DIM, false);
      Bf4Style.scaledText(gg, this.font, this.title(flow), MARGIN, 19, 1.5F, Bf4Style.TEXT);

      int remaining = ClientFormationFlow.remainingTicksNow();
      String clock = Bf4Style.clock(remaining);
      boolean urgent = remaining <= 5 * 20 && flow.stage() != FormationFlow.Stage.REVEAL.ordinal();
      int clockW = Bf4Style.scaledWidth(this.font, clock, 2.0F);
      Bf4Style.scaledText(gg, this.font, clock, this.width - MARGIN - clockW, 13, 2.0F, urgent ? Bf4Style.ACCENT : Bf4Style.TEXT);
      String clockLabel = flow.stage() == FormationFlow.Stage.REVEAL.ordinal() ? "部署倒计时" : "剩余时间";
      gg.drawString(this.font, clockLabel, this.width - MARGIN - clockW - 6 - this.font.width(clockLabel), 19, Bf4Style.TEXT_DIM, false);

      float fraction = flow.stageTicks() <= 0 ? 0.0F : (float)remaining / flow.stageTicks();
      int barColor = this.isMyVote(flow) ? Bf4Style.ACCENT : Bf4Style.TEXT_DIM;
      Bf4Style.progress(gg, 0, HEADER_H - 2, this.width, 2, fraction, barColor);
      FormationFlowLine.renderCentered(gg, this.font, this.width / 2, HEADER_H + 7, FlowStep.byOrdinal(flow.flowStep()));
   }

   private String title(FormationFlowDto flow) {
      if (flow.stage() == FormationFlow.Stage.REVEAL.ordinal()) {
         return "编制揭示";
      }

      if (this.isMyVote(flow)) {
         return "选择本方编制";
      }

      return flow.votingSide().isBlank() ? "编制已确定" : "对方正在选择编制";
   }

   private void renderFooter(GuiGraphics gg, FormationFlowDto flow) {
      int top = this.height - FOOTER_H;
      gg.fill(0, top, this.width, this.height, Bf4Style.PANEL);
      gg.fill(0, top, this.width, top + 1, Bf4Style.HAIRLINE);
      int y = top + 6;
      int x = MARGIN;
      if (this.isMyVote(flow)) {
         x += Bf4Style.keyHint(gg, this.font, x, y, "1-9", "投票") + 12;
         x += Bf4Style.keyHint(gg, this.font, x, y, "←→", "选择") + 12;
         Bf4Style.keyHint(gg, this.font, x, y, "Enter", "确认");
         String voters = "本方已投票 " + flow.votersVoted() + "/" + flow.votersTotal() + " · 全员投票后提前结束";
         gg.drawString(this.font, voters, this.width - MARGIN - this.font.width(voters), y + 2, Bf4Style.TEXT_DIM, false);
      } else {
         String note = flow.stage() == FormationFlow.Stage.REVEAL.ordinal() ? "揭示结束后进入部署界面，选择兵种与配装" : "同一阵营编号的编制不会同时出现在双方";
         gg.drawString(this.font, note, MARGIN, y + 2, Bf4Style.TEXT_DIM, false);
      }
   }

   // ---- own vote -------------------------------------------------------------------------

   private void renderVoteGrid(GuiGraphics gg, FormationFlowDto flow, int top, int bottom, int mouseX, int mouseY) {
      List<FormationCardDto> cards = flow.candidates();
      int count = cards.size();
      if (count == 0) {
         String empty = "本方没有可选编制，将沿用地图默认配装";
         gg.drawString(this.font, empty, (this.width - this.font.width(empty)) / 2, (top + bottom) / 2, Bf4Style.TEXT_DIM, false);
         this.tileRects = new int[0][];
         return;
      }

      int available = this.width - 2 * MARGIN;
      int columns = Math.max(1, Math.min(count, (available + GAP) / (MIN_TILE_W + GAP)));
      int tileW = Math.min(MAX_TILE_W, (available - GAP * (columns - 1)) / columns);
      int rows = (count + columns - 1) / columns;
      int tileH = Math.max(MIN_TILE_H, Math.min(MAX_TILE_H, (bottom - top - GAP * (rows - 1)) / rows));
      this.contentHeight = rows * tileH + (rows - 1) * GAP;
      this.scrollY = Math.max(0, Math.min(this.scrollY, Math.max(0, this.contentHeight - (bottom - top))));
      int gridW = columns * tileW + (columns - 1) * GAP;
      int left = (this.width - gridW) / 2;
      int maxVotes = 0;
      for (int votes : flow.voteCounts()) {
         maxVotes = Math.max(maxVotes, votes);
      }

      this.tileRects = new int[count][];
      gg.enableScissor(0, top, this.width, bottom);
      for (int i = 0; i < count; i++) {
         int x = left + i % columns * (tileW + GAP);
         int y = top + i / columns * (tileH + GAP) - this.scrollY;
         this.tileRects[i] = new int[]{x, y, tileW, tileH};
         boolean hovered = mouseY >= top && mouseY < bottom && inside(mouseX, mouseY, this.tileRects[i]);
         if (hovered) {
            this.focusIndex = i;
         }

         FormationCardDto card = cards.get(i);
         int votes = i < flow.voteCounts().size() ? flow.voteCounts().get(i) : 0;
         boolean mine = card.id().equals(flow.myVote());
         FormationWidgets.voteTile(gg, this.font, card, x, y, tileW, tileH, i, votes, maxVotes, mine, i == this.focusIndex);
      }

      gg.disableScissor();
      if (this.focusIndex >= 0 && this.focusIndex < count && inside(mouseX, mouseY, this.tileRects[this.focusIndex])) {
         this.renderClassTooltip(gg, cards.get(this.focusIndex), mouseX, mouseY);
      }
   }

   /** Hover detail: every class with its caps, like BF4's kit tooltip. */
   private void renderClassTooltip(GuiGraphics gg, FormationCardDto card, int mouseX, int mouseY) {
      List<Component> lines = new java.util.ArrayList<>();
      lines.add(Component.literal(card.name()));
      for (FormationCardDto.ClassBrief brief : card.classes()) {
         lines.add(Component.literal("§7" + brief.name() + "  §8" + FormationWidgets.capsText(brief.maxPlayers(), brief.maxPerSquad())));
      }

      gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
   }

   // ---- waiting / reveal -----------------------------------------------------------------

   private void renderVersus(GuiGraphics gg, FormationFlowDto flow, int top, int bottom) {
      boolean reveal = flow.stage() == FormationFlow.Stage.REVEAL.ordinal() || flow.stage() == FormationFlow.Stage.DONE.ordinal();
      boolean alphaMine = !"BRAVO".equals(flow.mySide());
      FormationCardDto mine = alphaMine ? flow.alphaDecision() : flow.bravoDecision();
      FormationCardDto theirs = alphaMine ? flow.bravoDecision() : flow.alphaDecision();
      String mySideKey = alphaMine ? "ALPHA" : "BRAVO";
      String theirSideKey = alphaMine ? "BRAVO" : "ALPHA";

      int cardW = Math.min(260, (this.width - 2 * MARGIN - 60) / 2);
      int cardH = Math.max(120, bottom - top - 4);
      int centerX = this.width / 2;
      float slide = reveal ? easeOutCubic(Math.min(1.0F, (System.currentTimeMillis() - this.stageStartedAtMs) / (float)REVEAL_SLIDE_MS)) : 1.0F;
      int offset = Math.round((1.0F - slide) * 48.0F);
      float pulse = (float)(0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 300.0));

      int leftX = centerX - 30 - cardW - offset;
      int rightX = centerX + 30 + offset;
      FormationWidgets.bigCard(
         gg, this.font, mine, leftX, top, cardW, cardH, "本方 · " + this.sideName(flow, mySideKey) + this.undecided(flow, mine), Bf4Style.FRIENDLY, pulse
      );
      FormationWidgets.bigCard(
         gg, this.font, theirs, rightX, top, cardW, cardH, "敌方 · " + this.sideName(flow, theirSideKey) + this.undecided(flow, theirs), Bf4Style.ENEMY, pulse
      );

      String versus = "VS";
      int versusW = Bf4Style.scaledWidth(this.font, versus, 3.0F);
      Bf4Style.scaledText(gg, this.font, versus, centerX - versusW / 2, top + cardH / 2 - 12, 3.0F, Bf4Style.withAlpha(0xFFFFFF, Math.round(0xFF * slide)));
      if (!reveal && mine == null && !flow.votingSide().isBlank()) {
         List<FormattedCharSequence> hint = FormationWidgets.wrap(this.font, "对方先选；同一阵营编号的编制不会出现在本方候选中", cardW, 2);
         int y = top + cardH - 26;
         for (FormattedCharSequence line : hint) {
            gg.drawString(this.font, line, leftX + 8, y, Bf4Style.TEXT_MUTED, false);
            y += 10;
         }
      }
   }

   /** Marks a side that ended the vote without any formation (uses map presets). */
   private String undecided(FormationFlowDto flow, FormationCardDto decision) {
      boolean past = flow.stage() == FormationFlow.Stage.REVEAL.ordinal() || flow.stage() == FormationFlow.Stage.DONE.ordinal();
      return decision == null && past ? "（无可用编制，沿用地图配装）" : "";
   }

   private static float easeOutCubic(float t) {
      float inverse = 1.0F - t;
      return 1.0F - inverse * inverse * inverse;
   }

   // ---- input ----------------------------------------------------------------------------

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      FormationFlowDto flow = ClientFormationFlow.current();
      if (button == 0 && flow != null && this.isMyVote(flow)) {
         for (int i = 0; i < this.tileRects.length; i++) {
            if (inside(mouseX, mouseY, this.tileRects[i])) {
               this.vote(flow, i);
               return true;
            }
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      this.scrollY -= (int)Math.round(delta * 24.0);
      return true;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      FormationFlowDto flow = ClientFormationFlow.current();
      if (flow == null || !this.isMyVote(flow) || flow.candidates().isEmpty()) {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }

      int count = flow.candidates().size();
      int columns = this.columnsFromRects();
      if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
         int index = keyCode - GLFW.GLFW_KEY_1;
         if (index < count) {
            this.focusIndex = index;
            this.vote(flow, index);
         }

         return true;
      }

      switch (keyCode) {
         case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> this.focusIndex = Math.floorMod(this.focusIndex - 1, count);
         case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> this.focusIndex = Math.floorMod(this.focusIndex + 1, count);
         case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> this.focusIndex = Math.max(0, this.focusIndex - columns);
         case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> this.focusIndex = Math.min(count - 1, this.focusIndex + columns);
         case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> this.vote(flow, this.focusIndex);
         default -> {
            return super.keyPressed(keyCode, scanCode, modifiers);
         }
      }

      return true;
   }

   private int columnsFromRects() {
      if (this.tileRects.length == 0) {
         return 1;
      }

      int firstY = this.tileRects[0][1];
      int columns = 0;
      for (int[] rect : this.tileRects) {
         if (rect[1] != firstY) {
            break;
         }

         columns++;
      }

      return Math.max(1, columns);
   }

   private void vote(FormationFlowDto flow, int index) {
      if (index < 0 || index >= flow.candidates().size()) {
         return;
      }

      BattlefieldNetwork.CHANNEL.sendToServer(new FormationVotePacket(flow.candidates().get(index).id()));
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   // ---- helpers --------------------------------------------------------------------------

   private boolean isMyVote(FormationFlowDto flow) {
      return !flow.votingSide().isBlank() && flow.votingSide().equals(flow.mySide());
   }

   private String sideName(FormationFlowDto flow, String side) {
      return "BRAVO".equals(side) ? flow.bravoName() : flow.alphaName();
   }

   private FormationCardDto candidateById(FormationFlowDto flow, String id) {
      for (FormationCardDto card : flow.candidates()) {
         if (card.id().equals(id)) {
            return card;
         }
      }

      return null;
   }

   private static boolean inside(double mouseX, double mouseY, int[] rect) {
      return mouseX >= rect[0] && mouseX < rect[0] + rect[2] && mouseY >= rect[1] && mouseY < rect[1] + rect[3];
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
