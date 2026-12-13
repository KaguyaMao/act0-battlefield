package org.shee33.act0.battlefield.client;

import org.shee33.act0.battlefield.client.screen.Bf4Style;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.core.PauseMenuAnim;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.DeployStatusDto;
import org.shee33.act0.battlefield.network.SquadMateHudDto;
import org.shee33.act0.battlefield.network.SquadRosterDto;

final class BattlefieldPauseAnimator {
   private static final int MARGIN_LEFT = 36;
   private static final int TAG_TOP = 26;
   private static final int MENU_TOP = 130;
   private static final int MENU_W = 230;
   private static final int ITEM_H = 24;
   private static final int ITEM_STRIDE = 32;
   private static final int IND_OUTSET = 14;
   private static final int IND_W = 3;
   private static final int IND_H = 22;
   private static final int PANEL_W = 280;
   private static final int PANEL_MARGIN_RIGHT = 26;
   private static final int PANEL_TOP = 26;
   private static final int CARD_PAD_X = 16;
   private static final int CARD1_H = 88;
   private static final int CARD2_H = 86;
   private static final int CARD_GAP = 10;
   private static final int TICKET_NUM_W = 34;
   private static final int TICKET_BAR_H = 5;
   private static final int MINI_ROW_STRIDE = 12;
   private static final int TOAST_BOTTOM = 26;
   private static final int TOAST_PAD_X = 18;
   private static final int TOAST_H = 20;
   private static final int WIDE_ENOUGH = 596;
   private static final int OVERLAY_STRIPS = 48;
   private static final int OVERLAY_RGB = 526862;
   private static final int CARD_BG = -653455082;
   private static final int CARD_BORDER = 452984831;
   private static final int CARD_DIVIDER = 318767103;
   private static final int BAR_TRACK = 352321535;
   private static final int TOAST_BG = -234024682;
   private static final int ALIVE = -9510274;
   private static final int DOWNED = -18865;
   private static final int OUTLINE = 1090519039;
   private static final int ROLL_MS = 190;
   private static final int BAR_CHASE_MS = 300;
   private static final float DOT_PERIOD_MS = 600.0F;
   private static final int SUB_DIM_MS = 220;
   private final BattlefieldPauseAnimator.Item[] items;
   private final PauseSquadPanel squadPanel = new PauseSquadPanel();
   private final BattlefieldPauseAnimator.Ticker alphaTicker = new BattlefieldPauseAnimator.Ticker();
   private final BattlefieldPauseAnimator.Ticker bravoTicker = new BattlefieldPauseAnimator.Ticker();
   private final long openedAtMs;
   private long closingAtMs = -1L;
   private int focus;
   private long indicatorStartMs;
   /** Menu geometry for the current screen height; see {@link #menuGeometry}. */
   private int menuTop = 130;
   private int itemStride = 32;
   private float indicatorFrom;
   private float indicatorTo;
   private int holdIndex = -1;
   private long holdStartMs;
   private int rewindIndex = -1;
   private float rewindFrom;
   private long rewindStartMs;
   private boolean subOpen;
   private boolean subClosing;
   private long subStartMs = -1L;
   private String toastText = "";
   private long toastStartMs = -1L;
   @Nullable
   private BattlefieldPauseAnimator.Item pendingItem;

   private static BattlefieldPauseAnimator.Item[] itemsFor(boolean inMatch) {
      List<BattlefieldPauseAnimator.Item> out = new ArrayList<>(BattlefieldPauseAnimator.Item.values().length);

      for (BattlefieldPauseAnimator.Item item : BattlefieldPauseAnimator.Item.values()) {
         if (inMatch || item != BattlefieldPauseAnimator.Item.SQUAD && item != BattlefieldPauseAnimator.Item.LEAVE_MATCH) {
            out.add(item);
         }
      }

      return out.toArray(new BattlefieldPauseAnimator.Item[0]);
   }

   BattlefieldPauseAnimator(long nowMs, boolean inMatch) {
      this.items = itemsFor(inMatch);
      this.openedAtMs = nowMs;
      this.indicatorStartMs = nowMs;
      this.indicatorFrom = indicatorTargetY(0);
      this.indicatorTo = this.indicatorFrom;
   }

   boolean isClosing() {
      return this.closingAtMs >= 0L;
   }

   boolean isSubOpen() {
      return this.subOpen && !this.subClosing;
   }

   boolean collapseSub(long now) {
      if (!this.isSubOpen()) {
         return false;
      }

      this.subClosing = true;
      this.subStartMs = now;
      return true;
   }

   void beginClose(long now) {
      if (this.closingAtMs < 0L) {
         this.collapseSub(now);
         this.cancelHold(now);
         this.closingAtMs = now;
      }
   }

   long closeDoneAt() {
      return this.closingAtMs < 0L ? Long.MAX_VALUE : this.closingAtMs + PauseMenuAnim.closeTotalMs(this.items.length);
   }

   @Nullable
   BattlefieldPauseAnimator.Item pollPendingItem() {
      BattlefieldPauseAnimator.Item item = this.pendingItem;
      this.pendingItem = null;
      return item;
   }

   void toast(String text, long now) {
      this.toastText = text;
      this.toastStartMs = now;
   }

   int focusIndex() {
      return this.focus;
   }

   BattlefieldPauseAnimator.Item focusedItem() {
      return this.items[this.focus];
   }

   BattlefieldPauseAnimator.Item itemOf(int index) {
      return this.items[Math.floorMod(index, this.items.length)];
   }

   void setFocus(int index, long now) {
      int clamped = Math.floorMod(index, this.items.length);
      if (clamped != this.focus) {
         this.indicatorFrom = this.indicatorY(now);
         this.focus = clamped;
         this.indicatorTo = indicatorTargetY(clamped);
         this.indicatorStartMs = now;
         this.cancelHold(now);
      }
   }

   void onMouseMoved(double mx, double my, long now) {
      int hovered = this.itemAt(mx, my);
      if (hovered >= 0) {
         this.setFocus(hovered, now);
      } else if (this.holdIndex >= 0) {
         this.cancelHold(now);
      }
   }

   int itemAt(double mx, double my) {
      if (!(mx < 36.0) && !(mx >= 266.0)) {
         for (int i = 0; i < this.items.length; i++) {
            int top = this.menuTop + i * this.itemStride;
            if (my >= top && my < top + 24) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   void beginHold(int index, long now) {
      if (index >= 0 && index < this.items.length && this.items[index].hold) {
         this.holdIndex = index;
         this.holdStartMs = now;
         this.rewindIndex = -1;
      }
   }

   void cancelHold(long now) {
      if (this.holdIndex >= 0) {
         this.rewindFrom = PauseMenuAnim.holdFill(now - this.holdStartMs, -1.0F, 0L);
         this.rewindIndex = this.holdIndex;
         this.rewindStartMs = now;
         this.holdIndex = -1;
      }
   }

   boolean isHolding() {
      return this.holdIndex >= 0;
   }

   int holdingIndex() {
      return this.holdIndex;
   }

   void activate(BattlefieldPauseAnimator.Item item, long now) {
      if (item == BattlefieldPauseAnimator.Item.SQUAD) {
         this.openSub(now);
      } else {
         this.pendingItem = item;
      }
   }

   private void openSub(long now) {
      if (!this.subOpen || this.subClosing) {
         this.subOpen = true;
         this.subClosing = false;
         this.subStartMs = now;
      }
   }

   @Nullable
   PauseSquadPanel.Request clickSub(double mx, double my, long now) {
      if (!this.isSubOpen()) {
         return null;
      } else if (this.squadPanel.clickedBack(mx, my)) {
         this.collapseSub(now);
         return null;
      } else {
         return this.squadPanel.click(mx, my);
      }
   }

   boolean insideSub(double mx, int screenW) {
      return this.isSubOpen() && mx >= screenW - 340;
   }

   /**
    * Top and stride of the menu items for a screen height: 130/32 when it fits, otherwise the
    * stride shrinks to 26 (items are 24 tall) and the menu moves up, at most to y=72 just under the
    * match tag (which ends near y=70).
    * The old fixed 130/32 put the last two items off a 270-pixel GUI (1080p at GUI scale 4).
    *
    * @return {top, stride}
    */
   static int[] menuGeometry(int screenH, int itemCount) {
      int bottom = screenH - 12;
      int top = 130;
      int stride = 32;
      if (top + (itemCount - 1) * stride + 24 > bottom) {
         stride = Math.max(26, (bottom - top - 24) / Math.max(1, itemCount - 1));
         top = Math.max(72, Math.min(top, bottom - 24 - (itemCount - 1) * stride));
      }

      return new int[]{top, stride};
   }

   void render(GuiGraphics gg, Font font, int screenW, int screenH, int mouseX, int mouseY, long now) {
      int[] geometry = menuGeometry(screenH, this.items.length);
      if (geometry[0] != this.menuTop || geometry[1] != this.itemStride) {
         this.menuTop = geometry[0];
         this.itemStride = geometry[1];
         this.indicatorFrom = this.indicatorTargetY(Math.max(0, this.focus));
         this.indicatorTo = this.indicatorFrom;
      }

      BattlefieldPauseAnimator.Frame f = this.frame(now);
      drawOverlay(gg, screenW, screenH, f.overlay);
      this.checkHoldCompletion(now);
      this.drawTag(gg, font, f.tag, now);
      this.drawMenu(gg, font, f, now, mouseX, mouseY);
      this.drawIndicator(gg, f, now);
      boolean wide = screenW >= 596;
      if (wide) {
         this.drawStatusPanel(gg, font, screenW, f, now);
      }

      if (this.subOpen) {
         float off = this.subOffset(now);
         if (this.subClosing && off >= 340.0F) {
            this.subOpen = false;
            this.subClosing = false;
         } else {
            this.squadPanel.render(gg, font, screenW, screenH, mouseX, mouseY, off, this.subStartMs < 0L ? 0L : now - this.subStartMs);
         }
      }

      this.drawToast(gg, font, screenW, screenH, now);
   }

   private void checkHoldCompletion(long now) {
      if (this.holdIndex >= 0 && PauseMenuAnim.holdCompleted(now - this.holdStartMs)) {
         BattlefieldPauseAnimator.Item item = this.items[this.holdIndex];
         this.holdIndex = -1;
         this.rewindIndex = -1;
         this.pendingItem = item;
         this.toast(item.doneToast, now);
      }
   }

   private BattlefieldPauseAnimator.Frame frame(long now) {
      if (this.closingAtMs >= 0L) {
         long e = now - this.closingAtMs;
         float fade = 1.0F - PauseMenuAnim.inCubic(PauseMenuAnim.progress(e, 0, 180));
         float ov = 1.0F - PauseMenuAnim.inCubic(PauseMenuAnim.progress(e, 120, 220));
         float[] itemA = new float[this.items.length];
         float[] itemX = new float[this.items.length];

         for (int i = 0; i < this.items.length; i++) {
            float v = PauseMenuAnim.itemCloseProgress(e, i);
            itemA[i] = 1.0F - v;
            itemX[i] = -14.0F * v;
         }

         return new BattlefieldPauseAnimator.Frame(ov, fade, itemA, itemX, fade, fade);
      } else {
         long e = now - this.openedAtMs;
         float ov = PauseMenuAnim.outCubic(PauseMenuAnim.progress(e, 0, 220));
         float tag = PauseMenuAnim.outCubic(PauseMenuAnim.progress(e, 80, 280));
         float panel = PauseMenuAnim.outCubic(PauseMenuAnim.progress(e, 260, 300));
         float ind = PauseMenuAnim.outCubic(PauseMenuAnim.progress(e, 400, 200));
         float[] itemA = new float[this.items.length];
         float[] itemX = new float[this.items.length];

         for (int i = 0; i < this.items.length; i++) {
            float v = PauseMenuAnim.itemOpenProgress(e, i);
            itemA[i] = v;
            itemX[i] = -24.0F * (1.0F - v);
         }

         return new BattlefieldPauseAnimator.Frame(ov, tag, itemA, itemX, panel, ind);
      }
   }

   private static void drawOverlay(GuiGraphics gg, int screenW, int screenH, float alpha) {
      if (!(alpha <= 0.002F)) {
         for (int i = 0; i < 48; i++) {
            int x1 = screenW * i / 48;
            int x2 = screenW * (i + 1) / 48;
            if (x2 > x1) {
               float ratio = (i + 0.5F) / 48.0F;
               int a = Math.round(255.0F * PauseMenuAnim.overlayAlphaAt(ratio) * alpha);
               gg.fill(x1, 0, x2, screenH, a << 24 | 526862);
            }
         }
      }
   }

   private void drawTag(GuiGraphics gg, Font font, float alpha, long now) {
      if (!(alpha <= 0.002F)) {
         int dy = Math.round(-10.0F * (1.0F - alpha));
         int y = 26 + dy;
         float pulse = 0.45F + 0.55F * Math.abs((float)Math.sin((float)now / 600.0F));
         gg.fill(36, y + 1, 43, y + 8, withAlpha(-38306, pulse * alpha));
         gg.drawString(font, "对局仍在进行", 51, y, withAlpha(-1511950, 0.6F * alpha), false);
         String mode = modeName();
         drawScaled(gg, 36, y + 16, 1.5F, () -> gg.drawString(font, mode, 36, y + 16, withAlpha(-1, alpha), false));
         String map = mapName();
         if (!map.isBlank()) {
            gg.drawString(font, map, 36, y + 34, withAlpha(-1511950, 0.4F * alpha), false);
         }
      }
   }

   private void drawMenu(GuiGraphics gg, Font font, BattlefieldPauseAnimator.Frame f, long now, int mouseX, int mouseY) {
      for (int i = 0; i < this.items.length; i++) {
         float a = f.itemAlpha[i];
         if (!(a <= 0.002F)) {
            BattlefieldPauseAnimator.Item item = this.items[i];
            int top = this.menuTop + i * this.itemStride;
            int x = 36 + Math.round(f.itemShiftX[i]);
            boolean lit = i == this.focus;
            // BF4: the focused entry is a solid white bar with dark text; others sit on a faint bar.
            if (lit) {
               gg.fill(x, top, x + 230, top + 24, withAlpha(Bf4Style.ROW_SELECTED, a));
            } else {
               gg.fill(x, top, x + 230, top + 24, withAlpha(Bf4Style.ROW_IDLE, a));
            }

            float fill = this.holdFillOf(i, now);
            if (fill > 0.001F) {
               int w = Math.round(230.0F * fill);
               gg.fill(x, top, x + w, top + 24, withAlpha(item.holdColor, (lit ? 0.55F : 0.3F) * a));
            }

            int color = lit ? withAlpha(Bf4Style.TEXT_ON_LIGHT, a) : withAlpha(Bf4Style.TEXT, 0.8F * a);
            Bf4Style.scaledText(gg, font, item.label, x + 10, top + 7, 1.2F, color);
         }
      }
   }

   private float holdFillOf(int index, long now) {
      if (index == this.holdIndex) {
         return PauseMenuAnim.holdFill(now - this.holdStartMs, -1.0F, 0L);
      }

      if (index == this.rewindIndex) {
         float v = PauseMenuAnim.holdFill(0L, this.rewindFrom, now - this.rewindStartMs);
         if (v <= 0.001F) {
            this.rewindIndex = -1;
         }

         return v;
      } else {
         return 0.0F;
      }
   }

   private void drawIndicator(GuiGraphics gg, BattlefieldPauseAnimator.Frame f, long now) {
      if (!(f.indicator <= 0.002F)) {
         float y = this.indicatorY(now);
         float v = PauseMenuAnim.outCubic(PauseMenuAnim.progress(now - this.indicatorStartMs, 0, 220));
         float stretch = PauseMenuAnim.indicatorStretch(v);
         int x = 22;
         int top = Math.round(y);
         int cy = top + 11;
         PoseStack pose = gg.pose();
         pose.pushPose();
         pose.translate(0.0F, cy, 0.0F);
         pose.scale(1.0F, stretch, 1.0F);
         pose.translate(0.0F, -cy, 0.0F);
         gg.fill(x, top, x + 3, top + 22, withAlpha(Bf4Style.ACCENT, f.indicator));
         gg.fill(x - 1, top, x, top + 22, withAlpha(Bf4Style.ACCENT, 0.25F * f.indicator));
         gg.fill(x + 3, top, x + 3 + 1, top + 22, withAlpha(Bf4Style.ACCENT, 0.25F * f.indicator));
         pose.popPose();
      }
   }

   private float indicatorY(long now) {
      float v = PauseMenuAnim.outCubic(PauseMenuAnim.progress(now - this.indicatorStartMs, 0, 220));
      return this.indicatorFrom + (this.indicatorTo - this.indicatorFrom) * v;
   }

   private float indicatorTargetY(int index) {
      return this.menuTop + index * this.itemStride + 1.0F;
   }

   private void drawStatusPanel(GuiGraphics gg, Font font, int screenW, BattlefieldPauseAnimator.Frame f, long now) {
      BattleHudDto hud = ClientBattleHud.hud();
      if (hud != null && !(f.panel <= 0.002F)) {
         float dim = 1.0F;
         float shift = 0.0F;
         if (this.subOpen) {
            float t = this.subDimProgress(now);
            dim = this.subClosing ? 0.25F + 0.75F * t : 1.0F - 0.75F * t;
            shift = this.subClosing ? -14.0F * (1.0F - t) : -14.0F * t;
         }

         float a = f.panel * dim;
         int x = screenW - 26 - 280 + Math.round(20.0F * (1.0F - f.panel) + shift);
         this.drawMatchCard(gg, font, hud, x, 26, a, now);
         this.drawSquadCard(gg, font, hud, x, 124, a);
      }
   }

   private void drawMatchCard(GuiGraphics gg, Font font, BattleHudDto hud, int x, int y, float a, long now) {
      card(gg, x, y, 280, 88, a);
      gg.drawString(font, "对局状态", x + 16, y + 14, withAlpha(-1511950, 0.35F * a), false);
      int contentX = x + 16;
      int contentW = 248;
      int nameY = y + 29;
      gg.drawString(font, "ALPHA", contentX, nameY, withAlpha(-11556609, a), false);
      String bravo = "BRAVO";
      int bravoX = contentX + contentW - font.width(bravo);
      gg.drawString(font, bravo, bravoX, nameY, withAlpha(-38306, a), false);
      if (hud.myFaction() == 1) {
         gg.fill(contentX, nameY + 10, contentX + font.width("ALPHA"), nameY + 11, withAlpha(-10390, 0.8F * a));
      } else if (hud.myFaction() == 2) {
         gg.fill(bravoX, nameY + 10, bravoX + font.width(bravo), nameY + 11, withAlpha(-10390, 0.8F * a));
      }

      int max = Math.max(1, hud.maxTickets());
      this.alphaTicker.accept(hud.alphaTickets(), (float)hud.alphaTickets() / max * 0.5F, now);
      this.bravoTicker.accept(hud.bravoTickets(), (float)hud.bravoTickets() / max * 0.5F, now);
      int mainY = y + 43;
      drawRoll(gg, font, this.alphaTicker, contentX, mainY, 34, -11556609, a, false, now);
      int rightNumX = contentX + contentW - 34;
      drawRoll(gg, font, this.bravoTicker, rightNumX, mainY, 34, -38306, a, true, now);
      int barX = contentX + 34 + 8;
      int barRight = rightNumX - 8;
      int barW = Math.max(16, barRight - barX);
      int barY = mainY + 3;
      gg.fill(barX, barY, barX + barW, barY + 5, withAlpha(352321535, a));
      int w1 = Math.round(barW * this.alphaTicker.bar(now));
      int w2 = Math.round(barW * this.bravoTicker.bar(now));
      if (w1 > 0) {
         gg.fill(barX, barY, barX + w1, barY + 5, withAlpha(-11556609, a));
      }

      if (w2 > 0) {
         gg.fill(barX + barW - w2, barY, barX + barW, barY + 5, withAlpha(-38306, a));
      }

      int mid = barX + barW / 2;
      gg.fill(mid, barY - 2, mid + 1, barY + 5 + 2, withAlpha(-1, 0.3F * a));
      gg.fill(contentX, y + 60, contentX + contentW, y + 61, withAlpha(318767103, a));
      gg.drawString(font, "当前区域", contentX, y + 68, withAlpha(-1511950, 0.45F * a), false);
      String focusText = focusText(hud);
      gg.drawString(font, focusText, contentX + contentW - font.width(focusText), y + 68, withAlpha(-10390, a), false);
   }

   private void drawSquadCard(GuiGraphics gg, Font font, BattleHudDto hud, int x, int y, float a) {
      card(gg, x, y, 280, 86, a);
      SquadRosterDto roster = ClientSquadRoster.get();
      String tag = roster.mySquadId() > 0 ? PauseSquadPanel.squadName(roster.mySquadId()) : "未加入";
      gg.drawString(font, "我的小队 · " + tag, x + 16, y + 14, withAlpha(-1511950, 0.35F * a), false);
      List<SquadMateHudDto> mates = hud.squad();
      int contentX = x + 16;

      for (int i = 0; i < 4; i++) {
         int rowY = y + 30 + i * 12;
         if (i >= mates.size()) {
            drawHollowDot(gg, contentX, rowY + 1, a);
            gg.drawString(font, "空位", contentX + 14, rowY, withAlpha(-1511950, 0.3F * a), false);
         } else {
            SquadMateHudDto mate = mates.get(i);
            boolean downed = mate.downed();
            gg.fill(contentX, rowY + 1, contentX + 7, rowY + 8, withAlpha(downed ? -18865 : -9510274, a));
            String name = mate.name() + (mate.self() ? " (你)" : "");
            gg.drawString(font, name, contentX + 14, rowY, withAlpha(-1511950, (mate.self() ? 0.95F : 0.7F) * a), false);
            int right = x + 280 - 16;
            if (downed) {
               String s = "倒地";
               right -= font.width(s);
               gg.drawString(font, s, right, rowY, withAlpha(-18865, a), false);
               right -= 6;
            }

            if (mate.isSquadLeader()) {
               gg.drawString(font, "★", right - font.width("★"), rowY, withAlpha(-10390, a), false);
            }
         }
      }
   }

   private void drawToast(GuiGraphics gg, Font font, int screenW, int screenH, long now) {
      if (this.toastStartMs >= 0L && !this.toastText.isEmpty()) {
         float a = PauseMenuAnim.toastAlpha(now - this.toastStartMs);
         if (a <= 0.002F) {
            this.toastStartMs = -1L;
         } else {
            int w = font.width(this.toastText) + 36;
            int x = (screenW - w) / 2;
            int y = screenH - 26 - 20;
            gg.fill(x, y, x + w, y + 20, withAlpha(-234024682, a));
            int border = withAlpha(-10390, 0.5F * a);
            gg.fill(x, y, x + w, y + 1, border);
            gg.fill(x, y + 20 - 1, x + w, y + 20, border);
            gg.fill(x, y, x + 1, y + 20, border);
            gg.fill(x + w - 1, y, x + w, y + 20, border);
            gg.drawString(font, this.toastText, x + 18, y + 6, withAlpha(-10390, a), false);
         }
      }
   }

   private float subOffset(long now) {
      long e = this.subStartMs < 0L ? 2305843009213693951L : now - this.subStartMs;
      return this.subClosing
         ? 340.0F * PauseMenuAnim.inCubic(PauseMenuAnim.progress(e, 0, 240))
         : 340.0F * (1.0F - PauseMenuAnim.outExpo(PauseMenuAnim.progress(e, 0, 300)));
   }

   private float subDimProgress(long now) {
      long e = this.subStartMs < 0L ? 2305843009213693951L : now - this.subStartMs;
      int dur = this.subClosing ? 240 : 220;
      return PauseMenuAnim.outCubic(PauseMenuAnim.progress(e, 0, dur));
   }

   private static String modeName() {
      DeployStatusDto deploy = ClientDeployStatus.status();
      if (deploy != null && !deploy.modeName().isBlank()) {
         return deploy.modeName();
      } else {
         return ClientBreakthroughHud.isShown() ? "突破模式" : "征服模式";
      }
   }

   private static String mapName() {
      DeployStatusDto deploy = ClientDeployStatus.status();
      return deploy == null ? "" : deploy.mapName();
   }

   private static String focusText(BattleHudDto hud) {
      if (hud.focusState() != 0 && !hud.focusName().isBlank()) {
         String state = switch (hud.focusState()) {
            case 1 -> "正在占领";
            case 2 -> "正在防守";
            default -> "争夺中";
         };
         return hud.focusName() + " · " + state;
      } else {
         return "未在据点内";
      }
   }

   private static void card(GuiGraphics gg, int x, int y, int w, int h, float a) {
      gg.fill(x, y, x + w, y + h, withAlpha(-653455082, a));
      int border = withAlpha(452984831, a);
      gg.fill(x, y, x + w, y + 1, border);
      gg.fill(x, y + h - 1, x + w, y + h, border);
      gg.fill(x, y, x + 1, y + h, border);
      gg.fill(x + w - 1, y, x + w, y + h, border);
   }

   private static void drawHollowDot(GuiGraphics gg, int x, int y, float a) {
      int c = withAlpha(1090519039, a);
      gg.fill(x, y, x + 7, y + 1, c);
      gg.fill(x, y + 6, x + 7, y + 7, c);
      gg.fill(x, y, x + 1, y + 7, c);
      gg.fill(x + 6, y, x + 7, y + 7, c);
   }

   private static void drawRoll(
      GuiGraphics gg, Font font, BattlefieldPauseAnimator.Ticker t, int x, int y, int w, int color, float a, boolean rightAligned, long now
   ) {
      int h = 11;
      gg.enableScissor(x, y - 1, x + w, y - 1 + h);
      float e = t.rollEased(now);
      String cur = String.valueOf(t.cur);
      if (e < 1.0F) {
         String prev = String.valueOf(t.prev);
         int oy = y + Math.round(-t.dir * h * e);
         gg.drawString(font, prev, rightAligned ? x + w - font.width(prev) : x, oy, withAlpha(color, a), false);
      }

      int ny = y + Math.round(t.dir * h * (1.0F - e));
      gg.drawString(font, cur, rightAligned ? x + w - font.width(cur) : x, ny, withAlpha(color, a), false);
      gg.disableScissor();
   }

   private static void drawScaled(GuiGraphics gg, int ax, int ay, float scale, Runnable draw) {
      PoseStack pose = gg.pose();
      pose.pushPose();
      pose.translate(ax, ay, 0.0F);
      pose.scale(scale, scale, 1.0F);
      pose.translate(-ax, -ay, 0.0F);
      draw.run();
      pose.popPose();
   }

   private static int withAlpha(int argb, float mul) {
      int base = argb >>> 24 & 0xFF;
      int a = Math.round(base * PauseMenuAnim.clamp01(mul));
      return argb & 16777215 | a << 24;
   }

   private record Frame(float overlay, float tag, float[] itemAlpha, float[] itemShiftX, float panel, float indicator) {
   }

   enum Item {
      RESUME("回到游戏", false, 0, ""),
      SQUAD("小队管理", false, 0, ""),
      SETTINGS("设置", false, 0, ""),
      LOADOUT("配装", false, 0, ""),
      LEAVE_MATCH("退出战局", true, -10390, "已退出战局"),
      QUIT_GAME("退出游戏", true, -38306, "正在退出游戏");

      final String label;
      final boolean hold;
      final int holdColor;
      final String doneToast;

      Item(String label, boolean hold, int holdColor, String doneToast) {
         this.label = label;
         this.hold = hold;
         this.holdColor = holdColor;
         this.doneToast = doneToast;
      }
   }

   private static final class Ticker {
      private static final int UNSET = Integer.MIN_VALUE;
      int cur = Integer.MIN_VALUE;
      int prev;
      int dir = -1;
      private long rollStartMs = -1L;
      private float barFrom;
      private float barTo;
      private long barStartMs = -1L;

      void accept(int value, float targetFrac, long now) {
         if (this.cur == Integer.MIN_VALUE) {
            this.cur = value;
            this.prev = value;
            this.barFrom = targetFrac;
            this.barTo = targetFrac;
         } else {
            if (value != this.cur) {
               this.prev = this.cur;
               this.cur = value;
               this.dir = value < this.prev ? -1 : 1;
               this.rollStartMs = now;
            }

            if (Math.abs(targetFrac - this.barTo) > 5.0E-4F) {
               this.barFrom = this.bar(now);
               this.barTo = targetFrac;
               this.barStartMs = now;
            }
         }
      }

      float rollEased(long now) {
         return this.rollStartMs < 0L ? 1.0F : PauseMenuAnim.outCubic(PauseMenuAnim.progress(now - this.rollStartMs, 0, 190));
      }

      float bar(long now) {
         if (this.barStartMs < 0L) {
            return this.barTo;
         }

         float v = PauseMenuAnim.outCubic(PauseMenuAnim.progress(now - this.barStartMs, 0, 300));
         return this.barFrom + (this.barTo - this.barFrom) * v;
      }
   }
}
