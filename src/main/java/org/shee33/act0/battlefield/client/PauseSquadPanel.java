package org.shee33.act0.battlefield.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.shee33.act0.battlefield.core.PauseMenuAnim;
import org.shee33.act0.battlefield.core.SquadJoinRules;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.SquadRosterDto;

final class PauseSquadPanel {
   static final int WIDTH = 340;
   private static final int PAD_X = 20;
   private static final int HEADER_TITLE_Y = 18;
   private static final int DIVIDER_Y = 42;
   private static final int BODY_TOP = 56;
   private static final int BACK_W = 14;
   private static final int BACK_H = 14;
   private static final int MEMBER_ROW_H = 20;
   private static final int MEMBER_ROW_STRIDE = 25;
   private static final int OTHER_ROW_H = 22;
   private static final int OTHER_ROW_STRIDE = 27;
   private static final int LEAVE_BTN_H = 18;
   private static final int JOIN_BTN_W = 56;
   private static final int JOIN_BTN_H = 14;
   private static final int TOGGLE_W = 26;
   private static final int TOGGLE_H = 13;
   private static final int KNOB = 9;
   private static final int KNOB_TRAVEL = 12;
   private static final int SUB_BG = -183824877;
   private static final int SUB_BORDER = 536870911;
   private static final int ROW_BG = 150994943;
   private static final int LABEL = 1508437490;
   private static final int DIVIDER = 452984831;
   private static final int OUTLINE = 1090519039;
   private static final int ALIVE = -9510274;
   private static final int DOWNED = -18865;
   private static final int FULL_BG = 352321535;
   private static final int KNOB_SLIDE_MS = 200;
   @Nullable
   private Boolean lockShown;
   private long lockChangedAtMs = -1L;
   @Nullable
   private PauseSquadPanel.Layout layout;

   void render(GuiGraphics gg, Font font, int screenW, int screenH, int mouseX, int mouseY, float xOffset, long sinceOpenedMs) {
      int baseX = screenW - 340;
      int x = baseX + Math.round(xOffset);
      PauseSquadPanel.Layout lay = this.buildLayout(baseX);
      this.layout = lay;
      gg.m_280588_(Math.max(0, x), 0, screenW, screenH);
      gg.m_280509_(x, 0, x + 340, screenH, -183824877);
      gg.m_280509_(x, 0, x + 1, screenH, 536870911);
      int dx = x - baseX;
      this.drawHeader(gg, font, lay, dx, mouseX, mouseY);
      gg.m_280509_(lay.dividerX1 + dx, 42, lay.dividerX2 + dx, 43, 452984831);
      this.drawBody(gg, font, lay, dx, mouseX, mouseY, sinceOpenedMs);
      gg.m_280618_();
   }

   @Nullable
   PauseSquadPanel.Request click(double mx, double my) {
      PauseSquadPanel.Layout lay = this.layout;
      if (lay == null) {
         return null;
      }

      if (lay.hasLock && lay.lockEnabled && hit(mx, my, lay.lockX, lay.lockY, 26, 13)) {
         return new PauseSquadPanel.Request(0, 0, lay.locked ? "已解锁小队" : "已锁定小队");
      }

      if (lay.hasLeave && hit(mx, my, lay.leaveX, lay.leaveY, lay.bodyW, 18)) {
         return new PauseSquadPanel.Request(1, 0, "已离开小队");
      }

      for (PauseSquadPanel.OtherRow row : lay.others) {
         if (row.joinable && hit(mx, my, row.btnX, row.btnY, 56, 14)) {
            return new PauseSquadPanel.Request(2, row.squadId(), "已加入 " + squadName(row.squadId()));
         }
      }

      return null;
   }

   boolean clickedBack(double mx, double my) {
      PauseSquadPanel.Layout lay = this.layout;
      return lay != null && hit(mx, my, lay.backX, lay.backY, 14, 14);
   }

   private PauseSquadPanel.Layout buildLayout(int baseX) {
      SquadRosterDto roster = ClientSquadRoster.get();
      BattleHudDto hud = ClientBattleHud.hud();
      boolean leader = hud != null && hud.isSquadLeader();
      int mine = roster.mySquadId();
      int bodyX = baseX + 20;
      int bodyW = 300;
      PauseSquadPanel.Layout lay = new PauseSquadPanel.Layout();
      lay.bodyX = bodyX;
      lay.bodyW = bodyW;
      lay.mySquadId = mine;
      lay.backX = baseX + 20 - 4;
      lay.backY = 15;
      lay.titleX = baseX + 20 + 16;
      lay.dividerX1 = baseX + 20;
      lay.dividerX2 = baseX + 340 - 20;
      SquadRosterDto.Squad mySquad = findSquad(roster, mine);
      lay.mineHeaderY = 56;
      lay.hasLock = mySquad != null;
      lay.lockEnabled = SquadJoinRules.canToggleLock(leader, mine);
      lay.locked = mySquad != null && mySquad.locked();
      lay.lockX = bodyX + bodyW - 26;
      lay.lockY = 54;
      int y = 76;
      if (mySquad != null) {
         List<SquadRosterDto.Member> members = mySquad.members();

         for (int i = 0; i < 4; i++) {
            lay.members.add(new PauseSquadPanel.MemberRow(y + i * 25, i < members.size() ? members.get(i) : null));
         }

         y += 100;
         lay.hasLeave = true;
         lay.leaveX = bodyX;
         lay.leaveY = y;
         y += 26;
      } else {
         lay.hintY = y;
         y += 18;
      }

      lay.otherLabelY = y;
      y += 16;
      int idx = 0;

      for (SquadRosterDto.Squad squad : roster.squads()) {
         if (squad.squadId() != mine) {
            SquadJoinRules.Result result = SquadJoinRules.canJoin(mine, squad.squadId(), squad.size(), squad.locked(), true);
            int rowY = y + idx * 27;
            lay.others.add(new PauseSquadPanel.OtherRow(rowY, squad, result == SquadJoinRules.Result.OK, result, bodyX + bodyW - 56, rowY + 4));
            idx++;
         }
      }

      return lay;
   }

   private void drawHeader(GuiGraphics gg, Font font, PauseSquadPanel.Layout lay, int dx, int mouseX, int mouseY) {
      boolean backHot = hit(mouseX, mouseY, lay.backX, lay.backY, 14, 14);
      gg.m_280056_(font, "‹", lay.backX + dx + 4, lay.backY + 3, backHot ? -1 : -1712787982, false);
      gg.m_280056_(font, "小队管理", lay.titleX + dx, 18, -1, false);
   }

   private void drawBody(GuiGraphics gg, Font font, PauseSquadPanel.Layout lay, int dx, int mouseX, int mouseY, long sinceOpenedMs) {
      String tag = lay.mySquadId > 0 ? squadName(lay.mySquadId) : "未加入";
      gg.m_280056_(font, "我的小队 · " + tag, lay.bodyX + dx, lay.mineHeaderY, 1508437490, false);
      if (lay.hasLock) {
         this.drawLockToggle(gg, font, lay, dx, mouseX, mouseY);
      }

      int rowIndex = 0;

      for (PauseSquadPanel.MemberRow row : lay.members) {
         float v = rowProgress(sinceOpenedMs, rowIndex++);
         if (v > 0.0F) {
            this.drawMemberRow(gg, font, lay, row, dx, v);
         }
      }

      if (lay.mySquadId <= 0) {
         gg.m_280056_(font, "你当前未加入任何小队", lay.bodyX + dx, lay.hintY, 1508437490, false);
      }

      if (lay.hasLeave) {
         this.drawLeaveButton(gg, font, lay, dx, mouseX, mouseY);
      }

      gg.m_280056_(font, "其他小队", lay.bodyX + dx, lay.otherLabelY, 1508437490, false);

      for (PauseSquadPanel.OtherRow row : lay.others) {
         float v = rowProgress(sinceOpenedMs, rowIndex++);
         if (v > 0.0F) {
            this.drawOtherRow(gg, font, lay, row, dx, mouseX, mouseY, v);
         }
      }
   }

   private static float rowProgress(long sinceOpenedMs, int index) {
      return PauseMenuAnim.outCubic(PauseMenuAnim.progress(sinceOpenedMs, index * 45, 240));
   }

   private void drawLockToggle(GuiGraphics gg, Font font, PauseSquadPanel.Layout lay, int dx, int mouseX, int mouseY) {
      boolean hot = lay.lockEnabled && hit(mouseX, mouseY, lay.lockX, lay.lockY, 26, 13);
      float labelAlpha = lay.lockEnabled ? 0.5F : 0.25F;
      String label = "锁定小队";
      gg.m_280056_(font, label, lay.lockX + dx - font.m_92895_(label) - 7, lay.lockY + 3, withAlpha(-1511950, hot ? 0.8F : labelAlpha), false);
      int x = lay.lockX + dx;
      int y = lay.lockY;
      int frame = withAlpha(-1, lay.lockEnabled ? 0.3F : 0.15F);
      gg.m_280509_(x, y, x + 26, y + 1, frame);
      gg.m_280509_(x, y + 13 - 1, x + 26, y + 13, frame);
      gg.m_280509_(x, y, x + 1, y + 13, frame);
      gg.m_280509_(x + 26 - 1, y, x + 26, y + 13, frame);
      if (this.lockShown == null) {
         this.lockShown = lay.locked;
      } else if (this.lockShown != lay.locked) {
         this.lockShown = lay.locked;
         this.lockChangedAtMs = Tween.now();
      }

      boolean target = lay.locked;
      float v = this.lockChangedAtMs < 0L ? 1.0F : PauseMenuAnim.outBack(PauseMenuAnim.progress(Tween.now() - this.lockChangedAtMs, 0, 200));
      float from = target ? 2.0F : 14.0F;
      float to = target ? 14.0F : 2.0F;
      int kx = x + Math.round(from + (to - from) * v);
      int ky = y + 2;
      gg.m_280509_(kx, ky, kx + 9, ky + 9, target ? -10390 : 1728053247);
   }

   private void drawMemberRow(GuiGraphics gg, Font font, PauseSquadPanel.Layout lay, PauseSquadPanel.MemberRow row, int dx, float v) {
      int slide = Math.round(12.0F * (1.0F - v));
      int x = lay.bodyX + dx + slide;
      int y = row.y;
      gg.m_280509_(x, y, x + lay.bodyW, y + 20, withAlpha(150994943, v));
      int dotY = y + 6;
      SquadRosterDto.Member m = row.member;
      if (m == null) {
         drawHollowDot(gg, x + 10, dotY, v);
         gg.m_280056_(font, "空位", x + 24, y + 6, withAlpha(-1511950, 0.3F * v), false);
      } else {
         gg.m_280509_(x + 10, dotY, x + 18, dotY + 8, withAlpha(m.downed() ? -18865 : -9510274, v));
         String name = m.name() + (m.self() ? " (你)" : "");
         gg.m_280056_(font, name, x + 24, y + 6, withAlpha(-1511950, (m.self() ? 0.95F : 0.72F) * v), false);
         int right = x + lay.bodyW - 8;
         if (m.downed()) {
            String s = "倒地";
            right -= font.m_92895_(s);
            gg.m_280056_(font, s, right, y + 6, withAlpha(-18865, v), false);
            right -= 6;
         }

         if (m.leader()) {
            String s = "★ 队长";
            gg.m_280056_(font, s, right - font.m_92895_(s), y + 6, withAlpha(-10390, v), false);
         }
      }
   }

   private void drawLeaveButton(GuiGraphics gg, Font font, PauseSquadPanel.Layout lay, int dx, int mouseX, int mouseY) {
      int x = lay.leaveX + dx;
      int y = lay.leaveY;
      boolean hot = hit(mouseX, mouseY, lay.leaveX, y, lay.bodyW, 18);
      int border = withAlpha(-38306, hot ? 0.85F : 0.5F);
      gg.m_280509_(x, y, x + lay.bodyW, y + 1, border);
      gg.m_280509_(x, y + 18 - 1, x + lay.bodyW, y + 18, border);
      gg.m_280509_(x, y, x + 1, y + 18, border);
      gg.m_280509_(x + lay.bodyW - 1, y, x + lay.bodyW, y + 18, border);
      String s = "离开小队";
      gg.m_280056_(font, s, x + (lay.bodyW - font.m_92895_(s)) / 2, y + 5, -38306, false);
   }

   private void drawOtherRow(GuiGraphics gg, Font font, PauseSquadPanel.Layout lay, PauseSquadPanel.OtherRow row, int dx, int mouseX, int mouseY, float v) {
      int slide = Math.round(12.0F * (1.0F - v));
      int x = lay.bodyX + dx + slide;
      int y = row.y;
      gg.m_280509_(x, y, x + lay.bodyW, y + 22, withAlpha(150994943, v));
      gg.m_280056_(font, squadName(row.squadId()), x + 10, y + 7, withAlpha(-1511950, 0.8F * v), false);
      String count = row.squad.size() + " / 4" + (row.squad.locked() ? " · 已锁定" : "");
      gg.m_280056_(font, count, x + lay.bodyW - 56 - 12 - font.m_92895_(count), y + 7, withAlpha(-1511950, 0.4F * v), false);
      int bx = row.btnX + dx + slide;
      int by = row.btnY;

      String label = switch (row.reason) {
         case OK -> "加入";
         case LOCKED -> "已锁定";
         default -> "已满";
      };
      boolean hot = row.joinable && hit(mouseX, mouseY, row.btnX, by, 56, 14);
      if (row.joinable) {
         gg.m_280509_(bx, by, bx + 56, by + 14, withAlpha(-10390, v));
         if (hot) {
            gg.m_280509_(bx, by, bx + 56, by + 1, withAlpha(-1, 0.5F * v));
         }

         gg.m_280056_(font, label, bx + (56 - font.m_92895_(label)) / 2, by + 3, withAlpha(-15460323, v), false);
      } else {
         gg.m_280509_(bx, by, bx + 56, by + 14, withAlpha(352321535, v));
         gg.m_280056_(font, label, bx + (56 - font.m_92895_(label)) / 2, by + 3, withAlpha(-1511950, 0.35F * v), false);
      }
   }

   private static void drawHollowDot(GuiGraphics gg, int x, int y, float v) {
      int c = withAlpha(1090519039, v);
      gg.m_280509_(x, y, x + 8, y + 1, c);
      gg.m_280509_(x, y + 7, x + 8, y + 8, c);
      gg.m_280509_(x, y, x + 1, y + 8, c);
      gg.m_280509_(x + 7, y, x + 8, y + 8, c);
   }

   static String squadName(int squadId) {
      return "小队 " + squadId;
   }

   @Nullable
   private static SquadRosterDto.Squad findSquad(SquadRosterDto roster, int squadId) {
      if (squadId <= 0) {
         return null;
      }

      for (SquadRosterDto.Squad s : roster.squads()) {
         if (s.squadId() == squadId) {
            return s;
         }
      }

      return null;
   }

   private static boolean hit(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static int withAlpha(int argb, float mul) {
      int base = argb >>> 24 & 0xFF;
      int a = Math.round(base * PauseMenuAnim.clamp01(mul));
      return argb & 16777215 | a << 24;
   }

   private static final class Layout {
      int bodyX;
      int bodyW;
      int mySquadId;
      int backX;
      int backY;
      int titleX;
      int dividerX1;
      int dividerX2;
      int mineHeaderY;
      boolean hasLock;
      boolean lockEnabled;
      boolean locked;
      int lockX;
      int lockY;
      boolean hasLeave;
      int leaveX;
      int leaveY;
      int hintY;
      int otherLabelY;
      final List<PauseSquadPanel.MemberRow> members = new ArrayList<>();
      final List<PauseSquadPanel.OtherRow> others = new ArrayList<>();
   }

   private record MemberRow(int y, @Nullable SquadRosterDto.Member member) {
   }

   private record OtherRow(int y, SquadRosterDto.Squad squad, boolean joinable, SquadJoinRules.Result reason, int btnX, int btnY) {
      int squadId() {
         return this.squad.squadId();
      }
   }

   record Request(int kind, int targetSquadId, String toast) {
   }
}
