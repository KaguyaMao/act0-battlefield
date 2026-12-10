package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.shee33.act0.battlefield.core.MatchCapacity;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.BattlefieldRoomDto;
import org.shee33.act0.battlefield.network.RequestBattlefieldRoomListPacket;

public final class BattlefieldRoomBrowserAnimator {
   private static final int STAGE_BG = -15789546;
   private static final int STAGE_BG_DEEP = -16118254;
   private static final int GRID_LINE = 117440511;
   private static final int ACCENT = -11556609;
   private static final int BRAVO = -2536886;
   private static final int GREEN = -9510274;
   private static final int WARN = -29696;
   private static final int TEXT = -1511950;
   private static final int TEXT_STRONG = -1;
   private static final int DIVIDER = 1715092026;
   private static final int OVERLAY_BG = -536344051;
   private static final int ACC_BG = 150994943;
   private static final int BAR_TRACK = 352321535;
   private static final int MINI_TRACK = 452984831;
   private static final int OVERLAY_TRACK = 536870911;
   private static final int PAD = 16;
   private static final int TITLE_Y = 8;
   private static final int SUBTITLE_Y = 20;
   private static final int TOPRIGHT_Y = 10;
   private static final int REFRESH_SIZE = 14;
   private static final int REFRESH_GAP = 8;
   private static final int TABS_Y = 40;
   private static final int TAB_GAP = 16;
   private static final int UNDERLINE_Y = 52;
   private static final int UNDERLINE_H = 2;
   private static final int HEADER_Y = 58;
   private static final int DIVIDER_Y = 70;
   private static final int LIST_Y = 76;
   private static final int LIST_BOTTOM_PAD = 12;
   private static final int ROW_H = 28;
   private static final int ACC_H = 64;
   private static final int ROW_PAD_X = 8;
   private static final int HOVER_INDENT = 5;
   private static final int STAR_W = 14;
   private static final int THUMB_W = 24;
   private static final int THUMB_H = 16;
   private static final int MINI_BAR_W = 36;
   private static final int MINI_BAR_H = 3;
   private static final int JOIN_BTN_W = 52;
   private static final int JOIN_BTN_H = 18;
   private static final int TICKET_BAR_H = 6;
   private static final int TICKET_NUM_W = 26;
   private static final int OVERLAY_BAR_W = 120;
   private static final long CH_MS = 260L;
   private static final long CH_STEP_MS = 70L;
   private static final long UNDERLINE_OPEN_MS = 320L;
   private static final long UNDERLINE_OPEN_DELAY_MS = 280L;
   private static final long UNDERLINE_SLIDE_MS = 220L;
   private static final long ROW_ENTER_MS = 260L;
   private static final long ROW_STEP_MS = 50L;
   private static final float ROW_ENTER_DY = 14.0F;
   private static final long ROW_EXIT_MS = 140L;
   private static final long ROW_EXIT_STEP_MS = 18L;
   private static final float ROW_EXIT_DY = 8.0F;
   private static final long REFRESH_EXIT_MS = 130L;
   private static final long REFRESH_EXIT_STEP_MS = 15L;
   private static final long REFRESH_SPIN_MS = 500L;
   private static final long SCAN_MS = 450L;
   private static final long HOVER_MS = 140L;
   private static final long ACCENT_IN_MS = 200L;
   private static final long ACCENT_OUT_MS = 140L;
   private static final long ACC_OPEN_MS = 240L;
   private static final long ACC_CLOSE_MS = 200L;
   private static final long BAR_REVEAL_MS = 420L;
   private static final long BAR1_DELAY_MS = 120L;
   private static final long BAR2_DELAY_MS = 220L;
   private static final long ROLL_MS = 190L;
   private static final long HIGHLIGHT_MS = 600L;
   private static final float HIGHLIGHT_ALPHA = 0.06F;
   private static final float JOINED_TINT_ALPHA = 0.05F;
   private static final long STAR_MS = 320L;
   private static final float STAR_ROTATE_DEG = 72.0F;
   private static final long REMOVE_MS = 240L;
   private static final long REMOVE_DELAY_MS = 180L;
   private static final long MINI_CHASE_MS = 250L;
   private static final long TICKET_CHASE_MS = 300L;
   private static final long FLIP_MS = 320L;
   private static final long FLIP_STEP_MS = 25L;
   private static final long PRESS_MS = 220L;
   private static final long SWEEP_MS = 350L;
   private static final long EMPTY_MS = 300L;
   private static final long EMPTY_DELAY_MS = 150L;
   private static final long JOIN_PRESS_LEAD_MS = 200L;
   private static final long JOIN_FADE_IN_MS = 250L;
   private static final long JOIN_S1_END_MS = 850L;
   private static final long JOIN_S2_END_MS = 1550L;
   private static final long JOIN_S3_END_MS = 1750L;
   private static final long JOIN_HOLD_END_MS = 2450L;
   private static final long JOIN_TOTAL_MS = 2750L;
   private static final String[] TABS = new String[]{"全部", "征服", "突破", "收藏"};
   private final long openedAtMs;
   private final List<BattlefieldRoomBrowserAnimator.Row> rows = new ArrayList<>();
   private int curTab;
   private boolean sortActive;
   private boolean sortDesc = true;
   private BattlefieldRoomBrowserAnimator.ListPhase listPhase = BattlefieldRoomBrowserAnimator.ListPhase.IDLE;
   private long phaseEndMs;
   private boolean listBuilt;
   private final Tween.Anim refreshSpin = new Tween.Anim();
   private final Tween.Anim scan = new Tween.Anim();
   private final Tween.Anim underline = new Tween.Anim();
   private boolean underlineOpening = true;
   private float underlineFromX;
   private float underlineFromW;
   private float underlineToX;
   private float underlineToW;
   private final Tween.Anim emptyFade = new Tween.Anim();
   private boolean emptyShown;
   private String expandedKey = "";
   private boolean flipPending;
   private long sortBusyUntilMs = -1L;
   private int scrollRow;
   private boolean joinActive;
   private long joinOverlayStartMs;
   private String joinKey = "";
   private String joinMapName = "";
   private boolean joinBreakthrough;
   private long leaveFireAtMs = -1L;
   private String leaveKey = "";
   private boolean leaveBreakthrough;
   private BattlefieldRoomBrowserAnimator.RoomActionRequest pendingAction;
   private final List<BattlefieldRoomBrowserAnimator.Hit> hits = new ArrayList<>();
   private final int[] tabX = new int[TABS.length];
   private final int[] tabW = new int[TABS.length];
   private int refreshX;
   private int sortX;
   private int sortW;
   private int listTop;
   private int listBottom;
   private int contentX;
   private int contentW;
   private int colStarX;
   private int colNameX;
   private int colNameW;
   private int colModeX;
   private int colModeW;
   private int colMapX;
   private int colMapW;
   private int colPlayersX;
   private int colPlayersW;

   public BattlefieldRoomBrowserAnimator() {
      this.openedAtMs = Tween.now();
   }

   public void onRoomsUpdated() {
      if (this.listPhase == BattlefieldRoomBrowserAnimator.ListPhase.IDLE && this.listBuilt) {
         long now = Tween.now();
         List<BattlefieldRoomDto> data = this.filteredSorted();
         Set<String> liveKeys = new LinkedHashSet<>();

         for (BattlefieldRoomBrowserAnimator.Row r : this.rows) {
            if (!r.removing) {
               liveKeys.add(r.key);
            }
         }

         Set<String> newKeys = new LinkedHashSet<>();
         Map<String, BattlefieldRoomDto> byKey = new LinkedHashMap<>();

         for (BattlefieldRoomDto d : data) {
            newKeys.add(d.roomKey());
            byKey.put(d.roomKey(), d);
         }

         if (!liveKeys.equals(newKeys)) {
            this.rebuildList(now);
         } else {
            for (BattlefieldRoomBrowserAnimator.Row r : this.rows) {
               BattlefieldRoomDto nd = byKey.get(r.key);
               if (nd != null) {
                  this.applyUpdate(r, nd, now);
               }
            }
         }
      }
   }

   public boolean isBusy() {
      return this.joinActive || this.leaveFireAtMs >= 0L || Tween.now() < this.sortBusyUntilMs;
   }

   public BattlefieldRoomBrowserAnimator.RoomActionRequest pollPendingAction() {
      BattlefieldRoomBrowserAnimator.RoomActionRequest out = this.pendingAction;
      this.pendingAction = null;
      return out;
   }

   public boolean handleClick(double mx, double my) {
      long now = Tween.now();
      if (this.isBusy()) {
         return true;
      }

      if (inRect(mx, my, this.refreshX, 10, 14, 14)) {
         this.startRefresh(now);
         return true;
      }

      for (int i = 0; i < TABS.length; i++) {
         if (inRect(mx, my, this.tabX[i], 38, this.tabW[i], 13)) {
            this.setTab(i, now);
            return true;
         }
      }

      if (inRect(mx, my, this.sortX, 56, this.sortW, 13)) {
         this.doSort(now);
         return true;
      }

      if (this.isInListRegion(mx, my)) {
         for (BattlefieldRoomBrowserAnimator.Hit h : this.hits) {
            if (inRect(mx, my, h.sx, h.sy, h.sw, h.sh)) {
               this.toggleStar(h.key, now);
               return true;
            }

            if (h.hasJoin && inRect(mx, my, h.jx, h.jy, h.jw, h.jh)) {
               this.startRoomAction(h.key, now);
               return true;
            }

            if (inRect(mx, my, h.mx, h.my, h.mw, h.mh)) {
               this.toggleAccordion(h.key, now);
               return true;
            }
         }
      }

      this.collapseExpanded(now);
      return true;
   }

   public boolean isInListRegion(double mx, double my) {
      return mx >= this.contentX && mx < this.contentX + this.contentW && my >= this.listTop && my < this.listBottom;
   }

   public boolean handleScroll(double delta) {
      if (this.isBusy()) {
         return false;
      }

      int next = scrollStep(this.scrollRow, delta, this.rows.size(), this.visibleRows(), this.currentExtraRows());
      if (next == this.scrollRow) {
         return false;
      }

      this.scrollRow = next;
      return true;
   }

   public void render(GuiGraphics gg, Font font, int screenW, int screenH, int mouseX, int mouseY) {
      long now = Tween.now();
      this.layout(font, screenW, screenH);
      this.advancePhases(now);
      if (!this.listBuilt) {
         this.rebuildList(now);
      }

      this.dropRemovedRows();
      this.drawStage(gg, screenW, screenH);
      this.drawChrome(gg, font, now);
      this.drawList(gg, font, now, mouseX, mouseY);
      this.drawEmptyState(gg, font, now, screenW, screenH);
      this.drawScanLine(gg, now, screenW);
      this.drawJoinOverlay(gg, font, now, screenW, screenH);
   }

   private void layout(Font font, int screenW, int screenH) {
      this.contentX = 16;
      this.contentW = Math.max(120, screenW - 32);
      this.listTop = 76;
      this.listBottom = Math.max(this.listTop + 28, screenH - 12);
      int x = this.contentX;

      for (int i = 0; i < TABS.length; i++) {
         this.tabX[i] = x;
         this.tabW[i] = font.m_92895_(TABS[i]);
         x += this.tabW[i] + 16;
      }

      int innerX = this.contentX + 8;
      int innerW = this.contentW - 16;
      int rest = Math.max(60, innerW - 14);
      this.colStarX = innerX;
      this.colNameW = Math.round(rest * 0.38F);
      this.colModeW = Math.round(rest * 0.14F);
      this.colMapW = Math.round(rest * 0.18F);
      this.colPlayersW = rest - this.colNameW - this.colModeW - this.colMapW;
      this.colNameX = this.colStarX + 14;
      this.colModeX = this.colNameX + this.colNameW;
      this.colMapX = this.colModeX + this.colModeW;
      this.colPlayersX = this.colMapX + this.colMapW;
      this.sortX = this.colPlayersX;
      this.sortW = font.m_92895_("人数") + 8;
      this.refreshX = this.contentX + this.contentW - 14;
   }

   private void advancePhases(long now) {
      if (this.listPhase != BattlefieldRoomBrowserAnimator.ListPhase.IDLE && now >= this.phaseEndMs) {
         this.listPhase = BattlefieldRoomBrowserAnimator.ListPhase.IDLE;
         this.scan.reset();
         this.rebuildList(now);
      }

      if (this.joinActive && now - this.joinOverlayStartMs >= 2750L) {
         this.joinActive = false;
         this.pendingAction = new BattlefieldRoomBrowserAnimator.RoomActionRequest(
            this.joinKey, this.joinBreakthrough, BattlefieldRoomBrowserAnimator.RoomAction.JOIN
         );
         this.collapseExpanded(now);
      }

      if (this.leaveFireAtMs >= 0L && now >= this.leaveFireAtMs) {
         this.leaveFireAtMs = -1L;
         this.pendingAction = new BattlefieldRoomBrowserAnimator.RoomActionRequest(
            this.leaveKey, this.leaveBreakthrough, BattlefieldRoomBrowserAnimator.RoomAction.LEAVE
         );
      }
   }

   private void dropRemovedRows() {
      long now = Tween.now();
      this.rows.removeIf(r -> r.removing && r.remove.isDone(now));
   }

   private void drawStage(GuiGraphics gg, int screenW, int screenH) {
      gg.m_280509_(0, 0, screenW, screenH, -15789546);

      for (int gx = 0; gx <= screenW; gx += 16) {
         gg.m_280509_(gx, 0, gx + 1, screenH, 117440511);
      }

      for (int gy = 0; gy <= screenH; gy += 16) {
         gg.m_280509_(0, gy, screenW, gy + 1, 117440511);
      }
   }

   private void drawChrome(GuiGraphics gg, Font font, long now) {
      float a0 = this.chunkAlpha(now, 0);
      if (a0 > 0.01F) {
         gg.m_280056_(font, "加入战场", this.contentX, 8, withAlpha(-1, a0), false);
         gg.m_280056_(font, "战地模式 · 对局浏览器", this.contentX, 20, withAlpha(-1511950, a0 * 0.4F), false);
      }

      float a1 = this.chunkAlpha(now, 1);
      if (a1 > 0.01F) {
         String count = this.visibleRowCount() + " 场对局";
         int cw = font.m_92895_(count);
         gg.m_280056_(font, count, this.refreshX - 8 - cw, 13, withAlpha(-1511950, a1 * 0.45F), false);
         this.drawRefreshButton(gg, now, a1);
      }

      float a2 = this.chunkAlpha(now, 2);
      if (a2 > 0.01F) {
         for (int i = 0; i < TABS.length; i++) {
            int color = i == this.curTab ? withAlpha(-1, a2) : withAlpha(-1511950, a2 * 0.45F);
            gg.m_280056_(font, TABS[i], this.tabX[i], 40, color, false);
         }
      }

      this.drawUnderline(gg, now);
      float a3 = this.chunkAlpha(now, 3);
      if (a3 > 0.01F) {
         int dim = withAlpha(-1511950, a3 * 0.35F);
         gg.m_280056_(font, "对局", this.colNameX, 58, dim, false);
         gg.m_280056_(font, "模式", this.colModeX, 58, dim, false);
         gg.m_280056_(font, "地图", this.colMapX, 58, dim, false);
         int sortColor = this.sortActive ? withAlpha(-1, a3) : dim;
         gg.m_280056_(font, "人数", this.colPlayersX, 58, sortColor, false);
         if (this.sortActive) {
            drawSortArrow(gg, this.colPlayersX + font.m_92895_("人数") + 3, 61, this.sortDesc, withAlpha(-1, a3));
         }
      }

      float a4 = this.chunkAlpha(now, 4);
      if (a4 > 0.01F) {
         gg.m_280509_(this.contentX, 70, this.contentX + this.contentW, 71, withAlpha(1715092026, a4));
      }

      gg.m_280509_(this.contentX, 71, this.contentX + this.contentW, this.listTop, withAlpha(-16118254, 0.5F));
   }

   private void drawRefreshButton(GuiGraphics gg, long now, float alpha) {
      int x = this.refreshX;
      int y = 10;
      int c = withAlpha(-1511950, alpha * 0.7F);
      gg.m_280509_(x, y, x + 14, y + 1, withAlpha(-1, alpha * 0.15F));
      gg.m_280509_(x, y + 14 - 1, x + 14, y + 14, withAlpha(-1, alpha * 0.15F));
      gg.m_280509_(x, y, x + 1, y + 14, withAlpha(-1, alpha * 0.15F));
      gg.m_280509_(x + 14 - 1, y, x + 14, y + 14, withAlpha(-1, alpha * 0.15F));
      float deg = this.refreshSpin.isRunning() && !this.refreshSpin.isDone(now) ? 360.0F * this.refreshSpin.easedT(now) : 0.0F;
      PoseStack pose = gg.m_280168_();
      pose.m_85836_();
      pose.m_252880_(x + 7.0F, y + 7.0F, 0.0F);
      pose.m_252781_(Axis.f_252403_.m_252977_(deg));
      gg.m_280509_(-4, -4, 3, -3, c);
      gg.m_280509_(-4, -4, -3, 4, c);
      gg.m_280509_(-4, 3, 2, 4, c);
      gg.m_280509_(2, -4, 4, -2, c);
      pose.m_85849_();
   }

   private static void drawSortArrow(GuiGraphics gg, int x, int y, boolean desc, int color) {
      for (int i = 0; i < 3; i++) {
         int row = desc ? y + i : y + 2 - i;
         gg.m_280509_(x + i, row, x + 5 - i, row + 1, color);
      }
   }

   private void drawUnderline(GuiGraphics gg, long now) {
      float[] xw = this.underlineNow(now);
      if (!(xw[1] < 0.5F)) {
         gg.m_280509_(Math.round(xw[0]), 52, Math.round(xw[0] + xw[1]), 54, -11556609);
      }
   }

   private float[] underlineNow(long now) {
      if (this.underlineOpening) {
         float raw = (float)(now - this.openedAtMs - 280L) / 320.0F;
         float t = Tween.Ease.OUT_EXPO.apply(Mth.m_14036_(raw, 0.0F, 1.0F));
         return new float[]{this.tabX[this.curTab], this.tabW[this.curTab] * t};
      } else {
         float t = this.underline.easedT(now);
         return new float[]{Mth.m_14179_(t, this.underlineFromX, this.underlineToX), Mth.m_14179_(t, this.underlineFromW, this.underlineToW)};
      }
   }

   private float chunkAlpha(long now, int index) {
      float raw = (float)(now - this.openedAtMs - chunkDelayMs(index)) / 260.0F;
      return Tween.Ease.OUT_CUBIC.apply(Mth.m_14036_(raw, 0.0F, 1.0F));
   }

   private void drawList(GuiGraphics gg, Font font, long now, int mouseX, int mouseY) {
      this.hits.clear();
      this.scrollRow = clampScrollRow(this.scrollRow, this.rows.size(), this.visibleRows(), this.currentExtraRows());
      int y = 0;
      boolean applyFlip = this.flipPending;

      for (int i = 0; i < this.rows.size(); i++) {
         BattlefieldRoomBrowserAnimator.Row r = this.rows.get(i);
         if (applyFlip) {
            r.flipFrom = flipOffset(r.layoutY, y);
            r.flip.start(now, 320L, Tween.Ease.OUT_CUBIC, flipDelayMs(staggerSlot(i, this.scrollRow)));
         }

         r.layoutY = y;
         y += 28 + Math.round(this.accordionHeight(r, now));
      }

      this.flipPending = false;
      int scrollPx = this.rows.isEmpty() ? 0 : this.rows.get(this.scrollRow).layoutY;
      boolean mouseInList = this.isInListRegion(mouseX, mouseY);
      gg.m_280588_(this.contentX, this.listTop, this.contentX + this.contentW, this.listBottom);
      int end = Math.min(this.rows.size(), this.scrollRow + this.visibleRows());

      for (int i = this.scrollRow; i < end; i++) {
         this.drawRow(gg, font, now, this.rows.get(i), scrollPx, mouseInList, mouseX, mouseY);
      }

      gg.m_280618_();
      this.drawScrollbar(gg, now);
   }

   private void drawScrollbar(GuiGraphics gg, long now) {
      int total = this.rows.size();
      int visible = this.visibleRows();
      int max = maxScrollRow(total, visible, this.currentExtraRows());
      if (max > 0) {
         float alpha = this.rows.get(Math.min(total, this.scrollRow + visible) - 1).enter.easedT(now);
         if (!(alpha <= 0.01F)) {
            int trackX = this.contentX + this.contentW - 2;
            int trackH = this.listBottom - this.listTop;
            gg.m_280509_(trackX, this.listTop, trackX + 2, this.listBottom, withAlpha(-1511950, alpha * 0.1F));
            int thumbH = Mth.m_14045_(trackH * visible / total, 8, trackH);
            int thumbY = this.listTop + (trackH - thumbH) * this.scrollRow / max;
            gg.m_280509_(trackX, thumbY, trackX + 2, thumbY + thumbH, withAlpha(-11556609, alpha * 0.8F));
         }
      }
   }

   private void drawRow(GuiGraphics gg, Font font, long now, BattlefieldRoomBrowserAnimator.Row r, int scrollPx, boolean mouseInList, int mouseX, int mouseY) {
      float enterT = r.enter.easedT(now);
      float alpha = enterT;
      float dy = 14.0F * (1.0F - enterT);
      if (r.exiting) {
         float t = r.exit.easedT(now);
         alpha = 1.0F - t;
         dy = (this.listPhase == BattlefieldRoomBrowserAnimator.ListPhase.EXIT_TAB ? 8.0F : 0.0F) * t;
      }

      if (r.removing) {
         alpha = Math.min(alpha, 1.0F - r.remove.easedT(now));
      }

      if (!(alpha <= 0.01F)) {
         float flipDy = r.flip.isRunning() && !r.flip.isDone(now) ? r.flipFrom * (1.0F - r.flip.easedT(now)) : 0.0F;
         int rowY = Math.round(this.listTop + r.layoutY - scrollPx + dy + flipDy);
         float accH = this.accordionHeight(r, now);
         if (rowY <= this.listBottom && !(rowY + 28 + accH < this.listTop)) {
            boolean expanded = r.key.equals(this.expandedKey);
            boolean hoverable = !expanded && !r.exiting && !r.removing && !this.isBusy();
            boolean hoveredNow = hoverable && mouseInList && mouseY >= rowY && mouseY < rowY + 28;
            if (hoveredNow != r.hovering) {
               r.hovering = hoveredNow;
               r.hover.start(now, 140L, Tween.Ease.OUT_CUBIC);
            }

            float hoverV = r.hovering ? r.hover.easedT(now) : 1.0F - r.hover.easedT(now);
            int indent = 8 + Math.round(5.0F * (expanded ? 1.0F : hoverV));
            boolean joined = r.dto.viewerIn();
            if (joined) {
               gg.m_280509_(this.contentX, rowY, this.contentX + this.contentW, rowY + 28, withAlpha(joinedMarkerColor(), 0.05F * alpha));
            }

            float bgA = expanded ? 0.06F : 0.04F * hoverV;
            if (bgA > 0.002F) {
               gg.m_280509_(this.contentX, rowY, this.contentX + this.contentW, rowY + 28, withAlpha(-1, bgA * alpha));
            }

            if (r.highlight.isRunning() && !r.highlight.isDone(now)) {
               float hv = 1.0F - r.highlight.easedT(now);
               gg.m_280509_(this.contentX, rowY, this.contentX + this.contentW, rowY + 28, withAlpha(-11556609, 0.06F * hv * alpha));
            }

            if (joined) {
               gg.m_280509_(this.contentX, rowY, this.contentX + 2, rowY + 28, withAlpha(joinedMarkerColor(), alpha));
            }

            float accentV = r.accentUp ? r.accent.easedT(now) : 1.0F - r.accent.easedT(now);
            if (accentV > 0.01F) {
               int barH = Math.round(28.0F * accentV);
               int barY = rowY + (28 - barH) / 2;
               gg.m_280509_(this.contentX, barY, this.contentX + 2, barY + barH, withAlpha(-11556609, alpha));
            }

            int shift = indent - 8;
            this.drawStar(gg, now, r, this.colStarX + shift, rowY + 10, alpha);
            this.drawMatchCell(gg, font, r, this.colNameX + shift, rowY, alpha);
            this.drawSimpleCell(gg, font, modeText(r.dto), this.colModeX + shift, rowY, this.colModeW, alpha);
            this.drawSimpleCell(gg, font, r.dto.mapName(), this.colMapX + shift, rowY, this.colMapW, alpha);
            this.drawPlayersCell(gg, font, now, r, this.colPlayersX + shift, rowY, alpha);
            BattlefieldRoomBrowserAnimator.Hit hit = new BattlefieldRoomBrowserAnimator.Hit();
            hit.key = r.key;
            hit.mx = this.contentX;
            hit.my = rowY;
            hit.mw = this.contentW;
            hit.mh = 28;
            hit.sx = this.colStarX + shift - 2;
            hit.sy = rowY + 4;
            hit.sw = 14;
            hit.sh = 20;
            if (accH > 1.0F) {
               this.drawAccordion(gg, font, now, r, rowY + 28, accH, alpha, hit);
            }

            if (!r.exiting && !r.removing) {
               this.hits.add(hit);
            }
         }
      }
   }

   private void drawStar(GuiGraphics gg, long now, BattlefieldRoomBrowserAnimator.Row r, int x, int y, float alpha) {
      float sc = 1.0F;
      float rot = 0.0F;
      if (r.star.isRunning() && !r.star.isDone(now)) {
         float v = r.star.easedT(now);
         if (r.starOn) {
            sc = 0.6F + 0.4F * v;
            rot = 72.0F * (1.0F - v);
         }
      }

      int color = r.starOn ? withAlpha(-11556609, alpha) : withAlpha(-1511950, alpha * 0.25F);
      PoseStack pose = gg.m_280168_();
      pose.m_85836_();
      pose.m_252880_(x + 4.0F, y + 4.0F, 0.0F);
      pose.m_252781_(Axis.f_252403_.m_252977_(45.0F + rot));
      pose.m_85841_(sc, sc, 1.0F);
      if (r.starOn) {
         gg.m_280509_(-3, -3, 3, 3, color);
      } else {
         gg.m_280509_(-3, -3, 3, -2, color);
         gg.m_280509_(-3, 2, 3, 3, color);
         gg.m_280509_(-3, -3, -2, 3, color);
         gg.m_280509_(2, -3, 3, 3, color);
      }

      pose.m_85849_();
   }

   private void drawMatchCell(GuiGraphics gg, Font font, BattlefieldRoomBrowserAnimator.Row r, int x, int rowY, float alpha) {
      int ty = rowY + 6;
      gg.m_280509_(x, ty, x + 24, ty + 16, withAlpha(thumbColor(r.dto.mapName()), alpha));
      int border = withAlpha(-1, alpha * 0.1F);
      gg.m_280509_(x, ty, x + 24, ty + 1, border);
      gg.m_280509_(x, ty + 16 - 1, x + 24, ty + 16, border);
      gg.m_280509_(x, ty, x + 1, ty + 16, border);
      gg.m_280509_(x + 24 - 1, ty, x + 24, ty + 16, border);
      int tx = x + 24 + 6;
      int avail = Math.max(16, this.colNameW - 24 - 6);
      gg.m_280056_(font, fit(font, r.dto.displayName(), avail), tx, rowY + 4, withAlpha(-1511950, alpha), false);
      boolean joined = r.dto.viewerIn();
      int tagColor = joined
         ? withAlpha(joinedMarkerColor(), alpha * 0.9F)
         : (r.dto.running() ? withAlpha(-1511950, alpha * 0.35F) : withAlpha(-9510274, alpha * 0.75F));
      gg.m_280056_(font, fit(font, rowTagText(r.dto), avail), tx, rowY + 15, tagColor, false);
   }

   private void drawSimpleCell(GuiGraphics gg, Font font, String text, int x, int rowY, int w, float alpha) {
      gg.m_280056_(font, fit(font, text, Math.max(8, w - 4)), x, rowY + 10, withAlpha(-1511950, alpha * 0.6F), false);
   }

   private void drawPlayersCell(GuiGraphics gg, Font font, long now, BattlefieldRoomBrowserAnimator.Row r, int x, int rowY, float alpha) {
      float pct = this.shownFill(r, now);
      int by = rowY + 12;
      gg.m_280509_(x, by, x + 36, by + 3, withAlpha(452984831, alpha));
      int fw = Math.round(36.0F * Mth.m_14036_(pct, 0.0F, 1.0F));
      if (fw > 0) {
         gg.m_280509_(x, by, x + fw, by + 3, withAlpha(playersFillColor(pct), alpha));
      }

      int textX = x + 36 + 6;
      int textW = Math.max(16, this.colPlayersW - 36 - 6);
      r.players.render(gg, font, now, textX, rowY + 10, textW, withAlpha(-1511950, alpha), false);
   }

   private float accordionHeight(BattlefieldRoomBrowserAnimator.Row r, long now) {
      if (r.expanding) {
         return 64.0F * r.accordion.easedT(now);
      } else {
         return !r.accordion.isRunning() ? 0.0F : 64.0F * (1.0F - r.accordion.easedT(now));
      }
   }

   private void drawAccordion(
      GuiGraphics gg, Font font, long now, BattlefieldRoomBrowserAnimator.Row r, int top, float h, float alpha, BattlefieldRoomBrowserAnimator.Hit hit
   ) {
      int hh = Math.round(h);
      int bottom = top + hh;
      gg.m_280509_(this.contentX, top, this.contentX + this.contentW, bottom, withAlpha(150994943, alpha));
      gg.m_280588_(this.contentX, Math.max(this.listTop, top), this.contentX + this.contentW, Math.min(this.listBottom, bottom));
      int x0 = this.contentX + 8 + 16;
      int x1 = this.contentX + this.contentW - 8;
      int btnX = x1 - 52;
      int btnY = top + 23;
      int areaRight = btnX - 12;
      long since = r.accordionOpenedAtMs < 0L ? 0L : now - r.accordionOpenedAtMs;
      if (r.dto.running()) {
         this.drawTicketDuel(gg, font, now, r, x0, top, areaRight, alpha, since);
      } else {
         this.drawWaitingDetail(gg, font, r, x0, top, alpha, since);
      }

      this.drawActionButton(gg, font, now, r, btnX, btnY, alpha);
      gg.m_280618_();
      hit.hasJoin = hh >= 58;
      hit.jx = btnX;
      hit.jy = btnY;
      hit.jw = 52;
      hit.jh = 18;
   }

   private void drawTicketDuel(
      GuiGraphics gg, Font font, long now, BattlefieldRoomBrowserAnimator.Row r, int x0, int top, int areaRight, float alpha, long since
   ) {
      int nameY = top + 8;
      int half = Math.max(20, (areaRight - x0) / 2 - 2);
      gg.m_280056_(font, fit(font, r.dto.faction1Name(), half), x0, nameY, withAlpha(-11556609, alpha), false);
      String f2 = fit(font, r.dto.faction2Name(), half);
      gg.m_280056_(font, f2, areaRight - font.m_92895_(f2), nameY, withAlpha(-2536886, alpha), false);
      int mainY = top + 24;
      this.drawBigNumber(gg, font, now, r.t1, x0, mainY, 26, -11556609, alpha, false);
      int t2X = areaRight - 26;
      this.drawBigNumber(gg, font, now, r.t2, t2X, mainY, 26, -2536886, alpha, true);
      int barX = x0 + 26 + 8;
      int barRight = t2X - 8;
      int barW = Math.max(16, barRight - barX);
      int barY = mainY + 5;
      gg.m_280509_(barX, barY, barX + barW, barY + 6, withAlpha(352321535, alpha));
      float f1Frac = this.shownTicketFrac(r, now, true);
      float f2Frac = this.shownTicketFrac(r, now, false);
      float reveal1 = revealProgress(since, 120L);
      float reveal2 = revealProgress(since, 220L);
      int w1 = Math.round(barW * f1Frac * reveal1);
      int w2 = Math.round(barW * f2Frac * reveal2);
      if (w1 > 0) {
         gg.m_280509_(barX, barY, barX + w1, barY + 6, withAlpha(-11556609, alpha));
      }

      if (w2 > 0) {
         gg.m_280509_(barX + barW - w2, barY, barX + barW, barY + 6, withAlpha(-2536886, alpha));
      }

      int mid = barX + barW / 2;
      gg.m_280509_(mid, barY - 2, mid + 1, barY + 6 + 2, withAlpha(-1, alpha * 0.3F));
   }

   private void drawWaitingDetail(GuiGraphics gg, Font font, BattlefieldRoomBrowserAnimator.Row r, int x0, int top, float alpha, long since) {
      float v = revealProgress(since, 120L);
      if (!(v <= 0.01F)) {
         gg.m_280056_(font, r.dto.faction1Name() + "  ‖  " + r.dto.faction2Name(), x0, top + 8, withAlpha(-1511950, alpha * v * 0.45F), false);
         String text = "等待中 · 还差 " + waitingShortfall(r.dto.cur(), r.dto.minToStart()) + " 人开局";
         gg.m_280056_(font, text, x0, top + 26, withAlpha(-9510274, alpha * v), false);
      }
   }

   private void drawActionButton(GuiGraphics gg, Font font, long now, BattlefieldRoomBrowserAnimator.Row r, int x, int y, float alpha) {
      float sc = 1.0F;
      if (r.press.isRunning() && !r.press.isDone(now)) {
         sc = 0.92F + 0.08F * r.press.easedT(now);
      }

      boolean joined = r.dto.viewerIn();
      PoseStack pose = gg.m_280168_();
      pose.m_85836_();
      pose.m_252880_(x + 26.0F, y + 9.0F, 0.0F);
      pose.m_85841_(sc, sc, 1.0F);
      int hw = 26;
      int hh = 9;
      gg.m_280509_(-hw, -hh, hw, hh, withAlpha(actionButtonColor(joined), alpha));
      String label = actionButtonLabel(joined);
      gg.m_280056_(font, label, -font.m_92895_(label) / 2, -4, withAlpha(-16118254, alpha), false);
      if (r.sweep.isRunning() && !r.sweep.isDone(now)) {
         drawSweep(gg, r.sweep.easedT(now), -hw, -hh, 52, 18, alpha);
      }

      pose.m_85849_();
   }

   private static void drawSweep(GuiGraphics gg, float v, int x, int y, int w, int h, float alpha) {
      float bandW = w * 0.3F;
      float left = x + (-0.4F + 1.8F * v) * w;
      int slices = 5;

      for (int i = 0; i < slices; i++) {
         float t0 = (float)i / slices;
         float t1 = (float)(i + 1) / slices;
         float mid = (t0 + t1) * 0.5F;
         float a = (1.0F - Math.abs(mid * 2.0F - 1.0F)) * 0.5F * alpha;
         int sx0 = Math.round(left + bandW * t0);
         int sx1 = Math.round(left + bandW * t1);
         if (sx1 > x && sx0 < x + w && a > 0.01F) {
            gg.m_280509_(Math.max(sx0, x), y, Math.min(sx1, x + w), y + h, withAlpha(-1, a));
         }
      }
   }

   private void drawBigNumber(
      GuiGraphics gg, Font font, long now, BattlefieldRoomBrowserAnimator.Roll roll, int x, int y, int w, int color, float alpha, boolean rightAlign
   ) {
      int clipH = Math.round((9 + 2) * 1.5F);
      gg.m_280588_(x, y - 1, x + w, y + clipH);
      PoseStack pose = gg.m_280168_();
      pose.m_85836_();
      pose.m_252880_(x, y, 0.0F);
      pose.m_85841_(1.5F, 1.5F, 1.0F);
      roll.drawUnclipped(gg, font, now, 0, 0, Math.round(w / 1.5F), withAlpha(color, alpha), rightAlign);
      pose.m_85849_();
      gg.m_280618_();
   }

   private static float revealProgress(long since, long delayMs) {
      float raw = (float)(since - delayMs) / 420.0F;
      return Tween.Ease.OUT_CUBIC.apply(Mth.m_14036_(raw, 0.0F, 1.0F));
   }

   private void drawEmptyState(GuiGraphics gg, Font font, long now, int screenW, int screenH) {
      if (this.emptyShown) {
         float a = this.emptyFade.easedT(now);
         if (!(a <= 0.01F)) {
            String text = "没有符合条件的对局";
            gg.m_280056_(font, text, (screenW - font.m_92895_(text)) / 2, Math.round(screenH * 0.46F), withAlpha(-1511950, a * 0.3F), false);
         }
      }
   }

   private void drawScanLine(GuiGraphics gg, long now, int screenW) {
      if (this.listPhase == BattlefieldRoomBrowserAnimator.ListPhase.EXIT_REFRESH && this.scan.isRunning()) {
         float t = this.scan.easedT(now);
         int y = Math.round(this.listTop + (this.listBottom - this.listTop) * t);
         int slices = 12;

         for (int i = 0; i < slices; i++) {
            float t0 = (float)i / slices;
            float t1 = (float)(i + 1) / slices;
            float mid = (t0 + t1) * 0.5F;
            float a = (1.0F - Math.abs(mid * 2.0F - 1.0F)) * 0.8F;
            if (a > 0.01F) {
               gg.m_280509_(Math.round(screenW * t0), y, Math.round(screenW * t1), y + 2, withAlpha(-11556609, a));
            }
         }
      }
   }

   private void drawJoinOverlay(GuiGraphics gg, Font font, long now, int screenW, int screenH) {
      if (this.joinActive) {
         long e = now - this.joinOverlayStartMs;
         if (e >= 0L) {
            float a = joinOverlayAlpha(e);
            if (!(a <= 0.01F)) {
               gg.m_280509_(0, 0, screenW, screenH, withAlpha(-536344051, a));
               int cy = Math.round(screenH * 0.38F);
               String spaced = spacedMapName(this.joinMapName);
               PoseStack pose = gg.m_280168_();
               pose.m_85836_();
               pose.m_252880_(screenW / 2.0F - font.m_92895_(spaced) * 1.5F / 2.0F, cy, 0.0F);
               pose.m_85841_(1.5F, 1.5F, 1.0F);
               gg.m_280056_(font, spaced, 0, 0, withAlpha(-1, a), false);
               pose.m_85849_();
               int stage = joinStage(e);

               String stageText = switch (stage) {
                  case 0 -> "正在连接";
                  case 1 -> "加载地图 · " + this.joinMapName;
                  default -> "已连接";
               };
               int stageY = cy + 20;
               gg.m_280056_(font, stageText, (screenW - font.m_92895_(stageText)) / 2, stageY, withAlpha(-1511950, a * 0.55F), false);
               int barX = (screenW - 120) / 2;
               int barY = stageY + 14;
               gg.m_280509_(barX, barY, barX + 120, barY + 2, withAlpha(536870911, a));
               int fw = Math.round(120.0F * joinBarPercent(e) / 100.0F);
               if (fw > 0) {
                  gg.m_280509_(barX, barY, barX + fw, barY + 2, withAlpha(stage >= 2 ? -9510274 : -11556609, a));
               }
            }
         }
      }
   }

   private void setTab(int index, long now) {
      if (index != this.curTab && this.listPhase == BattlefieldRoomBrowserAnimator.ListPhase.IDLE) {
         float[] xw = this.underlineNow(now);
         this.underlineFromX = xw[0];
         this.underlineFromW = xw[1];
         this.underlineOpening = false;
         this.underlineToX = this.tabX[index];
         this.underlineToW = this.tabW[index];
         this.underline.start(now, 220L, Tween.Ease.OUT_CUBIC);
         this.curTab = index;
         this.collapseExpanded(now);
         this.listPhase = BattlefieldRoomBrowserAnimator.ListPhase.EXIT_TAB;

         for (int i = 0; i < this.rows.size(); i++) {
            BattlefieldRoomBrowserAnimator.Row r = this.rows.get(i);
            r.exiting = true;
            r.exit.start(now, 140L, Tween.Ease.IN_CUBIC, exitDelayMs(staggerSlot(i, this.scrollRow)));
         }

         this.phaseEndMs = now + 140L + 18L * this.staggeredRowCount();
      }
   }

   private void startRefresh(long now) {
      if (this.listPhase == BattlefieldRoomBrowserAnimator.ListPhase.IDLE) {
         BattlefieldNetwork.CHANNEL.sendToServer(new RequestBattlefieldRoomListPacket());
         this.refreshSpin.start(now, 500L, Tween.Ease.OUT_CUBIC);
         this.collapseExpanded(now);
         this.listPhase = BattlefieldRoomBrowserAnimator.ListPhase.EXIT_REFRESH;

         for (int i = 0; i < this.rows.size(); i++) {
            BattlefieldRoomBrowserAnimator.Row r = this.rows.get(i);
            r.exiting = true;
            r.exit.start(now, 130L, Tween.Ease.IN_CUBIC, refreshExitDelayMs(staggerSlot(i, this.scrollRow)));
         }

         this.scan.start(now, 450L, Tween.Ease.OUT_CUBIC);
         this.phaseEndMs = now + 450L;
      }
   }

   private void doSort(long now) {
      if (!this.isBusy() && this.listPhase == BattlefieldRoomBrowserAnimator.ListPhase.IDLE) {
         this.collapseExpanded(now);
         if (this.sortActive) {
            this.sortDesc = !this.sortDesc;
         } else {
            this.sortActive = true;
            this.sortDesc = true;
         }

         this.rows.sort((a, b) -> compareByPlayers(a.dto, b.dto, this.sortDesc));
         this.flipPending = true;
         this.sortBusyUntilMs = now + 320L + flipDelayMs(Math.max(0, this.staggeredRowCount() - 1));
      }
   }

   private void toggleStar(String key, long now) {
      BattlefieldRoomBrowserAnimator.Row row = this.findRow(key);
      if (row != null) {
         ClientBattlefieldRoomList.toggleFavorite(key);
         row.starOn = ClientBattlefieldRoomList.isFavorite(key);
         row.star.start(now, 320L, Tween.Ease.OUT_BACK);
         if (this.curTab == 3 && !row.starOn) {
            this.collapseRow(row, now);
            row.removing = true;
            row.remove.start(now, 240L, Tween.Ease.IN_CUBIC, 180L);
            if (this.visibleRowCount() == 0) {
               this.showEmpty(now);
            }
         }
      }
   }

   private void toggleAccordion(String key, long now) {
      BattlefieldRoomBrowserAnimator.Row row = this.findRow(key);
      if (row != null && !row.removing) {
         if (key.equals(this.expandedKey)) {
            this.collapseExpanded(now);
         } else {
            this.collapseExpanded(now);
            this.expandedKey = key;
            this.ensureVisible(this.indexOfRow(key));
            row.expanding = true;
            row.accordionOpenedAtMs = now;
            row.accordion.start(now, 240L, Tween.Ease.OUT_CUBIC);
            row.accentUp = true;
            row.accent.start(now, 200L, Tween.Ease.OUT_CUBIC);
            row.hovering = false;
            row.hover.start(now, 140L, Tween.Ease.OUT_CUBIC);
         }
      }
   }

   private void collapseExpanded(long now) {
      if (!this.expandedKey.isEmpty()) {
         BattlefieldRoomBrowserAnimator.Row row = this.findRow(this.expandedKey);
         this.expandedKey = "";
         if (row != null) {
            this.collapseRow(row, now);
         }
      }
   }

   private void collapseRow(BattlefieldRoomBrowserAnimator.Row row, long now) {
      if (row.expanding) {
         row.expanding = false;
         row.accordion.start(now, 200L, Tween.Ease.IN_CUBIC);
      }

      if (row.accentUp) {
         row.accentUp = false;
         row.accent.start(now, 140L, Tween.Ease.IN_CUBIC);
      }

      row.accordionOpenedAtMs = -1L;
   }

   private void startRoomAction(String key, long now) {
      BattlefieldRoomBrowserAnimator.Row row = this.findRow(key);
      if (row != null && !this.joinActive && this.leaveFireAtMs < 0L) {
         row.press.start(now, 220L, Tween.Ease.OUT_BACK);
         row.sweep.start(now, 350L, Tween.Ease.OUT_CUBIC);
         if (row.dto.viewerIn()) {
            this.leaveKey = key;
            this.leaveBreakthrough = row.dto.breakthrough();
            this.leaveFireAtMs = now + 220L;
         } else {
            this.joinActive = true;
            this.joinKey = key;
            this.joinMapName = row.dto.mapName();
            this.joinBreakthrough = row.dto.breakthrough();
            this.joinOverlayStartMs = now + 200L;
         }
      }
   }

   private List<BattlefieldRoomDto> filteredSorted() {
      List<BattlefieldRoomDto> out = new ArrayList<>();

      for (BattlefieldRoomDto d : ClientBattlefieldRoomList.rooms()) {
         if (this.pass(d)) {
            out.add(d);
         }
      }

      if (this.sortActive) {
         out.sort((a, b) -> compareByPlayers(a, b, this.sortDesc));
      }

      return out;
   }

   private boolean pass(BattlefieldRoomDto d) {
      return switch (this.curTab) {
         case 1 -> !d.breakthrough();
         case 2 -> d.breakthrough();
         case 3 -> ClientBattlefieldRoomList.isFavorite(d.roomKey());
         default -> true;
      };
   }

   private void rebuildList(long now) {
      this.rows.clear();
      this.expandedKey = "";
      this.flipPending = false;
      this.listBuilt = true;
      this.scrollRow = 0;
      List<BattlefieldRoomDto> data = this.filteredSorted();

      for (int i = 0; i < data.size(); i++) {
         BattlefieldRoomDto d = data.get(i);
         BattlefieldRoomBrowserAnimator.Row r = new BattlefieldRoomBrowserAnimator.Row(d);
         r.starOn = ClientBattlefieldRoomList.isFavorite(r.key);
         r.enter.start(now, 260L, Tween.Ease.OUT_CUBIC, rowDelayMs(i));
         this.rows.add(r);
      }

      if (this.rows.isEmpty()) {
         this.showEmpty(now);
      } else {
         this.emptyShown = false;
         this.emptyFade.reset();
      }
   }

   private void showEmpty(long now) {
      if (!this.emptyShown) {
         this.emptyShown = true;
         this.emptyFade.start(now, 300L, Tween.Ease.OUT_CUBIC, 150L);
      }
   }

   private void applyUpdate(BattlefieldRoomBrowserAnimator.Row r, BattlefieldRoomDto nd, long now) {
      boolean changed = nd.viewerIn() != r.dto.viewerIn();
      if (nd.cur() != r.dto.cur() || nd.max() != r.dto.max() || nd.minToStart() != r.dto.minToStart()) {
         r.players.set(playersText(nd), rollDirection(r.dto.cur(), nd.cur()), now);
         r.miniFrom = this.shownFill(r, now);
         r.miniTo = fillPct(nd);
         r.mini.start(now, 250L, Tween.Ease.OUT_CUBIC);
         changed = true;
      }

      if (nd.running()) {
         boolean ticketsMoved = nd.tickets1() != r.dto.tickets1() || nd.tickets2() != r.dto.tickets2();
         if (nd.tickets1() != r.dto.tickets1()) {
            r.t1.set(String.valueOf(nd.tickets1()), rollDirection(r.dto.tickets1(), nd.tickets1()), now);
         }

         if (nd.tickets2() != r.dto.tickets2()) {
            r.t2.set(String.valueOf(nd.tickets2()), rollDirection(r.dto.tickets2(), nd.tickets2()), now);
         }

         if (ticketsMoved) {
            r.t1From = this.shownTicketFrac(r, now, true);
            r.t2From = this.shownTicketFrac(r, now, false);
            r.t1To = ticketBarFraction(nd.tickets1(), nd.ticketsMax());
            r.t2To = ticketBarFraction(nd.tickets2(), nd.ticketsMax());
            r.ticket.start(now, 300L, Tween.Ease.OUT_CUBIC);
            changed = true;
         }
      }

      r.dto = nd;
      r.starOn = ClientBattlefieldRoomList.isFavorite(r.key);
      if (changed) {
         r.highlight.start(now, 600L, Tween.Ease.OUT_CUBIC);
      }
   }

   private BattlefieldRoomBrowserAnimator.Row findRow(String key) {
      for (BattlefieldRoomBrowserAnimator.Row r : this.rows) {
         if (r.key.equals(key)) {
            return r;
         }
      }

      return null;
   }

   private int visibleRowCount() {
      int n = 0;

      for (BattlefieldRoomBrowserAnimator.Row r : this.rows) {
         if (!r.removing) {
            n++;
         }
      }

      return n;
   }

   private int visibleRows() {
      return visibleRowsFor(this.listBottom - this.listTop);
   }

   private int currentExtraRows() {
      return accordionExtraRows(!this.expandedKey.isEmpty());
   }

   private int staggeredRowCount() {
      return Math.min(this.rows.size(), this.visibleRows());
   }

   private int indexOfRow(String key) {
      for (int i = 0; i < this.rows.size(); i++) {
         if (this.rows.get(i).key.equals(key)) {
            return i;
         }
      }

      return -1;
   }

   private void ensureVisible(int index) {
      if (index >= 0) {
         int visible = this.visibleRows();
         int extra = accordionExtraRows(true);
         if (index < this.scrollRow) {
            this.scrollRow = index;
         } else if (index + 1 + extra > this.scrollRow + visible) {
            this.scrollRow = index + 1 + extra - visible;
         }

         this.scrollRow = clampScrollRow(this.scrollRow, this.rows.size(), visible, extra);
      }
   }

   private float shownFill(BattlefieldRoomBrowserAnimator.Row r, long now) {
      return r.mini.isRunning() && !r.mini.isDone(now) ? Mth.m_14179_(r.mini.easedT(now), r.miniFrom, r.miniTo) : r.miniTo;
   }

   private float shownTicketFrac(BattlefieldRoomBrowserAnimator.Row r, long now, boolean first) {
      if (r.ticket.isRunning() && !r.ticket.isDone(now)) {
         float t = r.ticket.easedT(now);
         return first ? Mth.m_14179_(t, r.t1From, r.t1To) : Mth.m_14179_(t, r.t2From, r.t2To);
      } else {
         return first ? r.t1To : r.t2To;
      }
   }

   static int visibleRowsFor(int listHeightPx) {
      return Math.max(1, listHeightPx / 28);
   }

   static int accordionExtraRows(boolean anyExpanded) {
      return anyExpanded ? 3 : 0;
   }

   static int maxScrollRow(int rowCount, int visibleRows, int extraRows) {
      return rowCount <= 0 ? 0 : Mth.m_14045_(rowCount + extraRows - visibleRows, 0, rowCount - 1);
   }

   static int clampScrollRow(int desired, int rowCount, int visibleRows, int extraRows) {
      return Mth.m_14045_(desired, 0, maxScrollRow(rowCount, visibleRows, extraRows));
   }

   static int scrollStep(int current, double delta, int rowCount, int visibleRows, int extraRows) {
      int desired = current - (int)Math.signum(delta);
      return clampScrollRow(desired, rowCount, visibleRows, extraRows);
   }

   static int staggerSlot(int index, int scrollRow) {
      return Math.max(0, index - scrollRow);
   }

   static long chunkDelayMs(int index) {
      return Math.max(0, index) * 70L;
   }

   static long rowDelayMs(int index) {
      return Math.max(0, index) * 50L;
   }

   static long exitDelayMs(int index) {
      return Math.max(0, index) * 18L;
   }

   static long refreshExitDelayMs(int index) {
      return Math.max(0, index) * 15L;
   }

   static long flipDelayMs(int index) {
      return Math.max(0, index) * 25L;
   }

   static int flipOffset(int oldY, int newY) {
      return oldY - newY;
   }

   static int waitingShortfall(int cur, int minToStart) {
      return MatchCapacity.shortfall(cur, minToStart);
   }

   static float ticketBarFraction(int tickets, int ticketsMax) {
      return ticketsMax <= 0 ? 0.0F : Mth.m_14036_((float)tickets / ticketsMax, 0.0F, 1.0F) * 0.5F;
   }

   static float fillPct(BattlefieldRoomDto d) {
      int denominator = d.running() ? d.max() : d.minToStart();
      return denominator <= 0 ? 0.0F : Mth.m_14036_((float)d.cur() / denominator, 0.0F, 1.0F);
   }

   static String actionButtonLabel(boolean viewerIn) {
      return viewerIn ? "退 出" : "加 入";
   }

   static int actionButtonColor(boolean viewerIn) {
      return viewerIn ? -2536886 : -11556609;
   }

   static int joinedMarkerColor() {
      return -9510274;
   }

   static int playersFillColor(float pct) {
      if (pct >= 1.0F) {
         return -2536886;
      } else {
         return pct > 0.75F ? -29696 : -11556609;
      }
   }

   static int rollDirection(int oldValue, int newValue) {
      return newValue >= oldValue ? 1 : -1;
   }

   static int compareByPlayers(BattlefieldRoomDto a, BattlefieldRoomDto b, boolean desc) {
      int c = Integer.compare(a.cur(), b.cur());
      return desc ? -c : c;
   }

   static String spacedMapName(String mapName) {
      if (mapName != null && !mapName.isEmpty()) {
         StringBuilder sb = new StringBuilder(mapName.length() * 2);

         for (int i = 0; i < mapName.length(); i++) {
            if (i > 0) {
               sb.append(' ');
            }

            sb.append(mapName.charAt(i));
         }

         return sb.toString();
      } else {
         return "";
      }
   }

   static int joinStage(long elapsedMs) {
      if (elapsedMs < 850L) {
         return 0;
      } else {
         return elapsedMs < 1550L ? 1 : 2;
      }
   }

   static float joinBarPercent(long elapsedMs) {
      if (elapsedMs < 250L) {
         return 0.0F;
      } else if (elapsedMs < 850L) {
         return 42.0F * Tween.Ease.OUT_CUBIC.apply((float)(elapsedMs - 250L) / 600.0F);
      } else if (elapsedMs < 1550L) {
         return 42.0F + 46.0F * Tween.Ease.OUT_CUBIC.apply((float)(elapsedMs - 850L) / 700.0F);
      } else {
         return elapsedMs < 1750L ? 88.0F + 12.0F * Tween.Ease.OUT_CUBIC.apply((float)(elapsedMs - 1550L) / 200.0F) : 100.0F;
      }
   }

   static float joinOverlayAlpha(long elapsedMs) {
      if (elapsedMs < 250L) {
         return Tween.Ease.OUT_CUBIC.apply((float)elapsedMs / 250.0F);
      } else if (elapsedMs < 2450L) {
         return 1.0F;
      } else {
         return elapsedMs < 2750L ? 1.0F - Tween.Ease.IN_CUBIC.apply((float)(elapsedMs - 2450L) / 300.0F) : 0.0F;
      }
   }

   static long joinTotalMs() {
      return 2750L;
   }

   static String modeText(BattlefieldRoomDto d) {
      return (d.breakthrough() ? "突破" : "征服") + " " + d.max();
   }

   static String playersText(BattlefieldRoomDto d) {
      return d.cur() + "/" + d.max();
   }

   static String rowTagText(BattlefieldRoomDto d) {
      String base = d.running() ? "运行中 · " + formatElapsed(d.elapsedSeconds()) : "等待中 · 还差 " + waitingShortfall(d.cur(), d.minToStart()) + " 人";
      return d.viewerIn() ? "已加入 · " + base : base;
   }

   static String formatElapsed(int seconds) {
      int s = Math.max(0, seconds);
      return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
   }

   private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static int withAlpha(int argb, float alphaMul) {
      int baseA = argb >>> 24 & 0xFF;
      int a = Math.round(baseA * Mth.m_14036_(alphaMul, 0.0F, 1.0F));
      return argb & 16777215 | a << 24;
   }

   private static String fit(Font font, String text, int maxW) {
      String s = text == null ? "" : text;
      if (font.m_92895_(s) <= maxW) {
         return s;
      }

      int dots = font.m_92895_("..");
      return font.m_92834_(s, Math.max(0, maxW - dots)) + "..";
   }

   private static int thumbColor(String mapName) {
      int h = (mapName == null ? 0 : mapName.hashCode()) & 2147483647;
      float t = h % 100 / 100.0F;
      return blend(-15063760, -11556609, 0.1F + 0.16F * t);
   }

   private static int blend(int base, int over, float t) {
      float k = Mth.m_14036_(t, 0.0F, 1.0F);
      int br = base >> 16 & 0xFF;
      int bg = base >> 8 & 0xFF;
      int bb = base & 0xFF;
      int or = over >> 16 & 0xFF;
      int og = over >> 8 & 0xFF;
      int ob = over & 0xFF;
      int r = Math.round(br + (or - br) * k);
      int g = Math.round(bg + (og - bg) * k);
      int b = Math.round(bb + (ob - bb) * k);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static final class Hit {
      private String key = "";
      private int mx;
      private int my;
      private int mw;
      private int mh;
      private int sx;
      private int sy;
      private int sw;
      private int sh;
      private boolean hasJoin;
      private int jx;
      private int jy;
      private int jw;
      private int jh;
   }

   private enum ListPhase {
      IDLE,
      EXIT_TAB,
      EXIT_REFRESH;
   }

   private static final class Roll {
      private String text = "";
      private String prev = "";
      private int dir = 1;
      private boolean active;
      private final Tween.Anim anim = new Tween.Anim();

      private void set(String next, int direction, long now) {
         String v = next == null ? "" : next;
         if (!v.equals(this.text)) {
            this.prev = this.text;
            this.text = v;
            this.dir = direction >= 0 ? 1 : -1;
            this.active = true;
            this.anim.start(now, 190L, Tween.Ease.OUT_CUBIC);
         }
      }

      private void render(GuiGraphics gg, Font font, long now, int x, int y, int w, int color, boolean rightAlign) {
         gg.m_280588_(x, y - 1, x + w, y + 9 + 2);
         this.drawUnclipped(gg, font, now, x, y, w, color, rightAlign);
         gg.m_280618_();
      }

      private void drawUnclipped(GuiGraphics gg, Font font, long now, int x, int y, int w, int color, boolean rightAlign) {
         if (this.active && !this.anim.isDone(now)) {
            int h = 9 + 2;
            float v = this.anim.easedT(now);
            int newY = y + Math.round(h * this.dir * (1.0F - v));
            int oldY = y - Math.round(h * this.dir * v);
            gg.m_280056_(font, this.prev, alignX(font, this.prev, x, w, rightAlign), oldY, color, false);
            gg.m_280056_(font, this.text, alignX(font, this.text, x, w, rightAlign), newY, color, false);
         } else {
            this.active = false;
            gg.m_280056_(font, this.text, alignX(font, this.text, x, w, rightAlign), y, color, false);
         }
      }

      private static int alignX(Font font, String s, int x, int w, boolean rightAlign) {
         return rightAlign ? x + w - font.m_92895_(s) : x;
      }
   }

   public enum RoomAction {
      JOIN,
      LEAVE;
   }

   public record RoomActionRequest(String roomKey, boolean breakthrough, BattlefieldRoomBrowserAnimator.RoomAction action) {
      public boolean closesBrowser() {
         return this.action == BattlefieldRoomBrowserAnimator.RoomAction.JOIN;
      }
   }

   private static final class Row {
      private final String key;
      private BattlefieldRoomDto dto;
      private final Tween.Anim enter = new Tween.Anim();
      private final Tween.Anim exit = new Tween.Anim();
      private final Tween.Anim remove = new Tween.Anim();
      private boolean exiting;
      private boolean removing;
      private boolean hovering;
      private final Tween.Anim hover = new Tween.Anim();
      private boolean expanding;
      private final Tween.Anim accordion = new Tween.Anim();
      private long accordionOpenedAtMs = -1L;
      private boolean accentUp;
      private final Tween.Anim accent = new Tween.Anim();
      private final Tween.Anim highlight = new Tween.Anim();
      private boolean starOn;
      private final Tween.Anim star = new Tween.Anim();
      private final Tween.Anim press = new Tween.Anim();
      private final Tween.Anim sweep = new Tween.Anim();
      private final BattlefieldRoomBrowserAnimator.Roll players = new BattlefieldRoomBrowserAnimator.Roll();
      private final BattlefieldRoomBrowserAnimator.Roll t1 = new BattlefieldRoomBrowserAnimator.Roll();
      private final BattlefieldRoomBrowserAnimator.Roll t2 = new BattlefieldRoomBrowserAnimator.Roll();
      private final Tween.Anim mini = new Tween.Anim();
      private float miniFrom;
      private float miniTo;
      private final Tween.Anim ticket = new Tween.Anim();
      private float t1From;
      private float t1To;
      private float t2From;
      private float t2To;
      private float flipFrom;
      private final Tween.Anim flip = new Tween.Anim();
      private int layoutY;

      private Row(BattlefieldRoomDto dto) {
         this.key = dto.roomKey();
         this.dto = dto;
         this.players.text = BattlefieldRoomBrowserAnimator.playersText(dto);
         this.t1.text = String.valueOf(dto.tickets1());
         this.t2.text = String.valueOf(dto.tickets2());
         this.miniTo = BattlefieldRoomBrowserAnimator.fillPct(dto);
         this.t1To = BattlefieldRoomBrowserAnimator.ticketBarFraction(dto.tickets1(), dto.ticketsMax());
         this.t2To = BattlefieldRoomBrowserAnimator.ticketBarFraction(dto.tickets2(), dto.ticketsMax());
      }
   }
}
