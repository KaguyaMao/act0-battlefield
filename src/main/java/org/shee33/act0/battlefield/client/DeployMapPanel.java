package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.network.DeployActionPacket;
import org.shee33.act0.battlefield.network.DeployAllyDto;
import org.shee33.act0.battlefield.network.DeployPointDto;
import org.shee33.act0.battlefield.network.DeploySquadMateDto;
import org.shee33.act0.battlefield.network.DeployStatusDto;

public final class DeployMapPanel {
   static final int SQUAD_COLOR = -9510274;
   private static final float ALLY_R = 2.2F;
   private static final float SQUAD_R = 3.2F;
   private static final float POINT_R = 8.0F;
   private static final float BASE_R = 7.5F;
   private static final long MARKERS_BASE_MS = 60L;
   private static final long ALLY_STEP_MS = 40L;
   private static final long SQUAD_BASE_MS = 220L;
   private static final long SQUAD_STEP_MS = 90L;
   private static final long POINT_BASE_MS = 380L;
   private static final long POP_DURATION_MS = 340L;
   private static long openedAtMs = -1L;
   private static final Map<String, DeployMapPanel.HoverState> hoverStates = new LinkedHashMap<>();
   private static String selectedKey = "";
   private static boolean dismissed = false;
   private static boolean xhSession = false;
   private static boolean xhGrowMode = true;
   private static boolean xhFading = false;
   private static float xhX;
   private static float xhY;
   private static float xhFromX;
   private static float xhFromY;
   private static float xhToX;
   private static float xhToY;
   private static int xhColor = -11556609;
   private static final Tween.Anim XH_GROW = new Tween.Anim();
   private static final Tween.Anim XH_SLIDE = new Tween.Anim();
   private static final Tween.Anim XH_FADE = new Tween.Anim();
   private static boolean cardVisible = false;
   private static boolean cardFadingOut = false;
   private static boolean cardSwapPending = false;
   private static String cardTitle = "";
   private static String cardDesc1 = "";
   private static String cardDesc2 = "";
   private static int cardColor = -11556609;
   private static String pendingTitle = "";
   private static String pendingDesc1 = "";
   private static String pendingDesc2 = "";
   private static int pendingColor = -11556609;
   private static final Tween.Anim CARD_IN = new Tween.Anim();
   private static final Tween.Anim CARD_DIM = new Tween.Anim();
   private static final Tween.Anim CARD_BRIGHTEN = new Tween.Anim();
   private static final Tween.Anim CARD_OUT = new Tween.Anim();
   private static final List<DeployMapPanel.ClickTarget> lastTargets = new ArrayList<>();
   private static float lastMapX;
   private static float lastMapY;
   private static float lastMapW;
   private static float lastMapH;

   private DeployMapPanel() {
   }

   public static void onOpened() {
      openedAtMs = Tween.now();
      hoverStates.clear();
      selectedKey = "";
      dismissed = false;
      xhSession = false;
      xhFading = false;
      cardVisible = false;
      cardFadingOut = false;
      cardSwapPending = false;
      lastTargets.clear();
   }

   public static void onClosed() {
      lastTargets.clear();
   }

   public static void render(GuiGraphics gg, Font font, DeployStatusDto st, int mapX, int mapY, int mapW, int mapH, int mouseX, int mouseY) {
      if (openedAtMs < 0L) {
         onOpened();
      }

      long now = Tween.now();
      lastMapX = mapX;
      lastMapY = mapY;
      lastMapW = mapW;
      lastMapH = mapH;
      lastTargets.clear();
      gg.m_280509_(mapX, mapY, mapX + mapW, mapY + mapH, 1711671048);
      if (st != null && st.hasArea()) {
         float[] rect = DeployMapMath.fittedRect(st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), mapX, mapY, mapW, mapH);
         float rx = rect[0];
         float ry = rect[1];
         float rw = rect[2];
         float rh = rect[3];
         String key = selectionKey(st);
         if (!key.equals(selectedKey)) {
            selectedKey = key;
            dismissed = false;
         }

         boolean showSelection = !selectedKey.isEmpty() && !dismissed;
         DeployMapPanel.TargetInfo selInfo = showSelection ? findTargetInfo(st, st.selectedKind(), st.selectedTarget()) : null;
         if (selInfo != null) {
            float[] sp = DeployMapMath.project(selInfo.worldX(), selInfo.worldZ(), st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), rx, ry, rw, rh);
            crosshairShow(now, sp[0], sp[1], selInfo.color());
            cardShow(now, selInfo.title(), selInfo.desc1(), selInfo.desc2(), selInfo.color());
         } else {
            crosshairHide(now);
            cardHide(now);
         }

         renderAreaFrame(gg, rx, ry, rw, rh);
         renderNorth(gg, font, rx, ry, rw);
         renderCrosshair(gg, now, rx, ry, rw, rh);
         gg.m_280588_(mapX, mapY, mapX + mapW, mapY + mapH);
         renderViewpoint(gg, st, rx, ry, rw, rh);
         renderAllies(gg, st, now, rx, ry, rw, rh);
         renderSquadMates(gg, font, st, now, rx, ry, rw, rh, mouseX, mouseY);
         renderPoints(gg, font, st, now, rx, ry, rw, rh, mouseX, mouseY);
         renderBase(gg, font, st, now, rx, ry, rw, rh, mouseX, mouseY);
         gg.m_280618_();
      }
   }

   public static void renderCard(GuiGraphics gg, Font font, int cardX, int cardY, int cardW) {
      if (cardVisible) {
         long now = Tween.now();
         float[] os = cardOpacityAndSlide(now);
         float opacity = os[0];
         float translateX = os[1];
         if (!(opacity <= 0.01F)) {
            int x = cardX + Math.round(translateX);
            int titleH = 14;
            gg.m_280509_(x, cardY, x + cardW, cardY + titleH, withAlpha(cardColor, opacity));
            gg.m_280056_(font, cardTitle, x + 6, cardY + 4, withAlpha(-15789546, opacity), false);
            int bodyY = cardY + titleH;
            int bodyH = 40;
            gg.m_280509_(x, bodyY, x + cardW, bodyY + bodyH, withAlpha(-435153896, opacity));
            gg.m_280056_(font, cardDesc1, x + 6, bodyY + 8, withAlpha(-3551532, opacity), false);
            gg.m_280056_(font, cardDesc2, x + 6, bodyY + 20, withAlpha(-3551532, opacity), false);
         }
      }
   }

   public static DeployMapPanel.ClickOutcome handleClick(double mouseX, double mouseY) {
      for (DeployMapPanel.ClickTarget t : lastTargets) {
         float dx = (float)mouseX - t.cx();
         float dy = (float)mouseY - t.cy();
         if (dx * dx + dy * dy <= t.r() * t.r()) {
            return new DeployMapPanel.ClickOutcome(true, new DeployMapPanel.Selection(t.kind(), t.targetId()));
         }
      }

      boolean inside = mouseX >= lastMapX && mouseX <= lastMapX + lastMapW && mouseY >= lastMapY && mouseY <= lastMapY + lastMapH;
      if (inside) {
         dismissed = true;
      }

      return new DeployMapPanel.ClickOutcome(inside, null);
   }

   private static void renderAllies(GuiGraphics gg, DeployStatusDto st, long now, float rx, float ry, float rw, float rh) {
      List<DeployAllyDto> allies = st.allies();

      for (int i = 0; i < allies.size(); i++) {
         DeployAllyDto a = allies.get(i);
         float pop = popScale(now, 60L + i * 40L);
         if (!(pop <= 0.0F)) {
            float[] p = DeployMapMath.project(a.x(), a.z(), st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), rx, ry, rw, rh);
            float cx = p[0];
            float cy = p[1];
            float r = 2.2F * pop;
            gg.m_280509_((int)(cx - r), (int)(cy - r), (int)(cx + r), (int)(cy + r), withAlpha(-11556609, 0.85F));
         }
      }
   }

   private static void renderSquadMates(GuiGraphics gg, Font font, DeployStatusDto st, long now, float rx, float ry, float rw, float rh, int mouseX, int mouseY) {
      List<DeploySquadMateDto> mates = st.squadMates();

      for (int i = 0; i < mates.size(); i++) {
         DeploySquadMateDto m = mates.get(i);
         float pop = popScale(now, 220L + i * 90L);
         if (!(pop <= 0.0F)) {
            String key = "squad:" + m.id();
            float[] p = DeployMapMath.project(m.x(), m.z(), st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), rx, ry, rw, rh);
            float cx = p[0];
            float cy = p[1];
            boolean selected = m.deployable() && key.equals(selectedKey) && !dismissed;
            boolean hoveredNow = m.deployable() && !selected && isNear(mouseX, mouseY, cx, cy, 10.0F);
            float hoverV = selected ? 1.0F : (m.deployable() ? updateHover(key, hoveredNow, now) : 0.0F);
            float scale = pop * (1.0F + 0.2F * hoverV);
            int color = m.deployable() ? -9510274 : -38306;
            float alphaMul = m.deployable() ? 1.0F : 0.5F;
            float r = 3.2F * scale;
            gg.m_280509_((int)(cx - r), (int)(cy - r), (int)(cx + r), (int)(cy + r), withAlpha(color, alphaMul));
            float ir = 1.1F * scale;
            gg.m_280509_((int)(cx - ir), (int)(cy - ir), (int)(cx + ir), (int)(cy + ir), withAlpha(-15789546, alphaMul));
            if (selected) {
               renderPulseRing(gg, now, cx, cy, color);
            } else if (hoverV > 0.02F) {
               renderHoverRing(gg, cx, cy, 6.5F, hoverV, color);
            }

            if (m.deployable() && (hoverV > 0.02F || selected)) {
               drawLabelAbove(gg, font, cx, cy - 12.0F, "小队 · " + safe(m.name()), Math.max(hoverV, selected ? 1.0F : 0.0F));
            }

            if (m.deployable() && DeployMapMath.insideRect(cx, cy, rx, ry, rw, rh)) {
               lastTargets.add(new DeployMapPanel.ClickTarget(DeployActionPacket.DeployKind.SQUAD, m.id(), cx, cy, Math.max(8.0F, r + 4.0F)));
            }
         }
      }
   }

   private static void renderPoints(GuiGraphics gg, Font font, DeployStatusDto st, long now, float rx, float ry, float rw, float rh, int mouseX, int mouseY) {
      for (DeployPointDto pt : st.points()) {
         float pop = popScale(now, 380L);
         if (!(pop <= 0.0F)) {
            String key = "point:" + pt.id();
            float[] p = DeployMapMath.project(pt.x(), pt.z(), st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), rx, ry, rw, rh);
            float cx = p[0];
            float cy = p[1];
            boolean interactive = pt.deployable();
            boolean selected = interactive && key.equals(selectedKey) && !dismissed;
            boolean hoveredNow = interactive && !selected && isNear(mouseX, mouseY, cx, cy, 10.0F);
            float hoverV = selected ? 1.0F : (interactive ? updateHover(key, hoveredNow, now) : 0.0F);
            float scale = pop * (1.0F + 0.2F * hoverV);
            int color = pt.deployable() ? -11556609 : (pt.owner() == 0 ? -3551532 : -38306);
            float alphaMul = interactive ? 1.0F : 0.55F;
            float r = 8.0F * scale;
            if (selected) {
               HudShapes.fillHex(gg, cx, cy, r, color, 1.0F);
            } else {
               HudShapes.fillHex(gg, cx, cy, r, -16118254, 0.85F * alphaMul);
            }

            HudShapes.strokeHex(gg, cx, cy, r, 1.5F, color, alphaMul);
            if (!interactive) {
               gg.m_280509_((int)(cx - r * 0.55F), (int)(cy - 0.5F), (int)(cx + r * 0.55F), (int)(cy + 0.5F), withAlpha(color, 0.55F));
            }

            drawCenteredSmall(gg, font, shortLetter(pt.name()), cx, cy, selected ? -15789546 : color);
            if (selected) {
               renderPulseRing(gg, now, cx, cy, color);
            } else if (hoverV > 0.02F) {
               renderHoverRing(gg, cx, cy, r + 3.0F, hoverV, color);
            }

            if (interactive && (hoverV > 0.02F || selected)) {
               drawLabelAbove(gg, font, cx, cy - r - 4.0F, "目标 · " + safe(pt.name()), Math.max(hoverV, selected ? 1.0F : 0.0F));
            }

            if (interactive && DeployMapMath.insideRect(cx, cy, rx, ry, rw, rh)) {
               lastTargets.add(new DeployMapPanel.ClickTarget(DeployActionPacket.DeployKind.POINT, pt.id(), cx, cy, r + 4.0F));
            }
         }
      }
   }

   private static void renderBase(GuiGraphics gg, Font font, DeployStatusDto st, long now, float rx, float ry, float rw, float rh, int mouseX, int mouseY) {
      if (st.canBase()) {
         float pop = popScale(now, 380L);
         if (!(pop <= 0.0F)) {
            String key = "base:";
            float[] p = DeployMapMath.project(st.baseX(), st.baseZ(), st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), rx, ry, rw, rh);
            float cx = p[0];
            float cy = p[1];
            boolean selected = key.equals(selectedKey) && !dismissed;
            boolean hoveredNow = !selected && isNear(mouseX, mouseY, cx, cy, 10.5F);
            float hoverV = selected ? 1.0F : updateHover(key, hoveredNow, now);
            float scale = pop * (1.0F + 0.2F * hoverV);
            float r = 7.5F * scale;
            int color = -11556609;
            PoseStack pose = gg.m_280168_();
            pose.m_85836_();
            pose.m_252880_(cx, cy, 0.0F);
            pose.m_252781_(Axis.f_252403_.m_252977_(45.0F));
            int fill = selected ? withAlpha(color, 1.0F) : withAlpha(-16118254, 0.85F);
            gg.m_280509_((int)(-r), (int)(-r), (int)r, (int)r, fill);
            int border = withAlpha(color, 1.0F);
            gg.m_280509_((int)(-r), (int)(-r), (int)r, (int)(-r) + 1, border);
            gg.m_280509_((int)(-r), (int)r - 1, (int)r, (int)r, border);
            gg.m_280509_((int)(-r), (int)(-r), (int)(-r) + 1, (int)r, border);
            gg.m_280509_((int)r - 1, (int)(-r), (int)r, (int)r, border);
            pose.m_85849_();
            drawCenteredSmall(gg, font, "HQ", cx, cy, selected ? -15789546 : color);
            if (selected) {
               renderPulseRing(gg, now, cx, cy, color);
            } else if (hoverV > 0.02F) {
               renderHoverRing(gg, cx, cy, r + 3.0F, hoverV, color);
            }

            if (hoverV > 0.02F || selected) {
               drawLabelAbove(gg, font, cx, cy - r - 4.0F, "友方总部", Math.max(hoverV, selected ? 1.0F : 0.0F));
            }

            if (DeployMapMath.insideRect(cx, cy, rx, ry, rw, rh)) {
               lastTargets.add(new DeployMapPanel.ClickTarget(DeployActionPacket.DeployKind.BASE, "", cx, cy, r + 4.0F));
            }
         }
      }
   }

   private static void renderViewpoint(GuiGraphics gg, DeployStatusDto st, float rx, float ry, float rw, float rh) {
      Camera camera = Minecraft.m_91087_().f_91063_.m_109153_();
      if (camera.m_90593_()) {
         Vec3 eye = camera.m_90583_();
         float[] p = DeployMapMath.project(eye.f_82479_, eye.f_82481_, st.areaMinX(), st.areaMinZ(), st.areaMaxX(), st.areaMaxZ(), rx, ry, rw, rh);
         if (DeployMapMath.insideRect(p[0], p[1], rx, ry, rw, rh)) {
            PoseStack pose = gg.m_280168_();
            pose.m_85836_();
            pose.m_252880_(p[0], p[1], 0.0F);
            pose.m_252781_(Axis.f_252403_.m_252977_(DeployMapMath.facingScreenDegrees(camera.m_90590_())));
            int body = -1511950;

            for (int i = 0; i < 8; i++) {
               int halfW = Math.round(i * 3.0F / 7.0F);
               gg.m_280509_(-halfW, -4 + i, halfW + 1, -3 + i, body);
            }

            gg.m_280509_(0, -9, 1, -5, withAlpha(body, 0.55F));
            pose.m_85849_();
         }
      }
   }

   private static void renderNorth(GuiGraphics gg, Font font, float rx, float ry, float rw) {
      int cx = Math.round(rx + rw / 2.0F);
      int top = Math.round(ry);
      int color = withAlpha(-3551532, 0.55F);
      gg.m_280509_(cx, top + 2, cx + 1, top + 8, color);
      drawCenteredSmall(gg, font, "北", cx + 0.5F, top + 13.0F, color);
   }

   private static boolean isNear(int mouseX, int mouseY, float cx, float cy, float r) {
      float dx = mouseX - cx;
      float dy = mouseY - cy;
      return dx * dx + dy * dy <= r * r;
   }

   private static float popScale(long now, long delayMs) {
      if (openedAtMs < 0L) {
         return 0.0F;
      }

      float raw = (float)(now - openedAtMs - delayMs) / 340.0F;
      return Math.max(0.0F, Tween.Ease.OUT_BACK.apply(raw));
   }

   private static float updateHover(String key, boolean hoveredNow, long now) {
      DeployMapPanel.HoverState hs = hoverStates.computeIfAbsent(key, k -> new DeployMapPanel.HoverState());
      if (hoveredNow != hs.hovering) {
         hs.hovering = hoveredNow;
         hs.anim.start(now, 160L, Tween.Ease.OUT_CUBIC);
      }

      float t = hs.anim.easedT(now);
      return hs.hovering ? t : 1.0F - t;
   }

   private static void renderHoverRing(GuiGraphics gg, float cx, float cy, float r, float alphaMul, int color) {
      int c = withAlpha(color, 0.7F * alphaMul);
      int x1 = (int)(cx - r);
      int x2 = (int)(cx + r);
      int y1 = (int)(cy - r);
      int y2 = (int)(cy + r);
      gg.m_280509_(x1, y1, x2, y1 + 1, c);
      gg.m_280509_(x1, y2 - 1, x2, y2, c);
      gg.m_280509_(x1, y1, x1 + 1, y2, c);
      gg.m_280509_(x2 - 1, y1, x2, y2, c);
   }

   private static void renderPulseRing(GuiGraphics gg, long now, float cx, float cy, int color) {
      float phase = DeployMapMath.pulsePhase(now);
      float r = 6.0F + 3.0F * phase;
      float alpha = 0.7F - 0.5F * phase;
      int c = withAlpha(color, alpha);
      int x1 = (int)(cx - r);
      int x2 = (int)(cx + r);
      int y1 = (int)(cy - r);
      int y2 = (int)(cy + r);
      gg.m_280509_(x1, y1, x2, y1 + 1, c);
      gg.m_280509_(x1, y2 - 1, x2, y2, c);
      gg.m_280509_(x1, y1, x1 + 1, y2, c);
      gg.m_280509_(x2 - 1, y1, x2, y2, c);
   }

   private static void drawLabelAbove(GuiGraphics gg, Font font, float cx, float bottomY, String text, float alpha) {
      if (!(alpha <= 0.02F)) {
         int w = font.m_92895_(text);
         int x = (int)(cx - w / 2.0F);
         int y = (int)bottomY - 9;
         gg.m_280509_(x - 2, y - 1, x + w + 2, y + 9, withAlpha(-1442840576, alpha));
         gg.m_280056_(font, text, x, y, withAlpha(-1, alpha), false);
      }
   }

   private static void drawCenteredSmall(GuiGraphics gg, Font font, String text, float cx, float cy, int color) {
      int w = font.m_92895_(text);
      gg.m_280056_(font, text, (int)(cx - w / 2.0F), (int)(cy - 9.0F / 2.0F), color, false);
   }

   private static String shortLetter(String name) {
      if (name != null && !name.isBlank()) {
         return name.length() > 1 ? name.substring(0, 1) : name;
      } else {
         return "?";
      }
   }

   private static String safe(String s) {
      return s != null && !s.isBlank() ? s : "?";
   }

   private static int withAlpha(int argb, float alphaMul) {
      int baseA = argb >>> 24 & 0xFF;
      int a = Math.round(baseA * Mth.m_14036_(alphaMul, 0.0F, 1.0F));
      return argb & 16777215 | a << 24;
   }

   private static String selectionKey(DeployStatusDto st) {
      return st != null && st.selectedKind() != null && !st.selectedKind().isBlank() ? st.selectedKind() + ":" + st.selectedTarget() : "";
   }

   private static DeployMapPanel.TargetInfo findTargetInfo(DeployStatusDto st, String kind, String targetId) {
      if ("point".equals(kind)) {
         for (DeployPointDto p : st.points()) {
            if (p.id().equals(targetId)) {
               int color = p.deployable() ? -11556609 : (p.owner() == 0 ? -3551532 : -38306);
               return new DeployMapPanel.TargetInfo(
                  (float)p.x(), (float)p.y(), (float)p.z(), "目标 · " + safe(p.name()), "据点部署点", p.deployable() ? "可部署" : "尚未占领,不可部署", color
               );
            }
         }

         return null;
      } else if ("squad".equals(kind)) {
         for (DeploySquadMateDto m : st.squadMates()) {
            if (m.id().equals(targetId)) {
               return new DeployMapPanel.TargetInfo((float)m.x(), (float)m.y(), (float)m.z(), "小队成员 · " + safe(m.name()), "跟随小队部署", "周边可能有交火", -9510274);
            }
         }

         return null;
      } else if ("base".equals(kind)) {
         return !st.canBase()
            ? null
            : new DeployMapPanel.TargetInfo((float)st.baseX(), (float)st.baseY(), (float)st.baseZ(), "友方总部", "安全区域", "距前线较远", -11556609);
      } else {
         return null;
      }
   }

   private static void crosshairShow(long now, float targetX, float targetY, int color) {
      xhColor = color;
      if (!xhSession) {
         xhSession = true;
         xhFading = false;
         xhGrowMode = true;
         xhX = targetX;
         xhY = targetY;
         xhToX = targetX;
         xhToY = targetY;
         XH_GROW.start(now, 320L, Tween.Ease.OUT_CUBIC);
      } else {
         if (Math.abs(xhToX - targetX) > 0.01F || Math.abs(xhToY - targetY) > 0.01F) {
            xhFading = false;
            xhGrowMode = false;
            xhFromX = xhX;
            xhFromY = xhY;
            xhToX = targetX;
            xhToY = targetY;
            XH_SLIDE.start(now, 260L, Tween.Ease.OUT_CUBIC);
         }
      }
   }

   private static void crosshairHide(long now) {
      if (xhSession && !xhFading) {
         xhFading = true;
         XH_FADE.start(now, 200L, Tween.Ease.IN_CUBIC);
      }
   }

   private static void updateCrosshairPosition(long now) {
      if (xhGrowMode) {
         xhX = xhToX;
         xhY = xhToY;
      } else {
         float t = XH_SLIDE.easedT(now);
         xhX = Mth.m_14179_(t, xhFromX, xhToX);
         xhY = Mth.m_14179_(t, xhFromY, xhToY);
      }
   }

   private static void renderAreaFrame(GuiGraphics gg, float rx, float ry, float rw, float rh) {
      int x0 = Math.round(rx);
      int y0 = Math.round(ry);
      int x1 = Math.round(rx + rw);
      int y1 = Math.round(ry + rh);
      int frame = 1496989768;
      gg.m_280509_(x0, y0, x1, y0 + 1, frame);
      gg.m_280509_(x0, y1 - 1, x1, y1, frame);
      gg.m_280509_(x0, y0, x0 + 1, y1, frame);
      gg.m_280509_(x1 - 1, y0, x1, y1, frame);
      int grid = 641351752;

      for (int i = 1; i < 4; i++) {
         int gx = Math.round(rx + rw * i / 4.0F);
         int gy = Math.round(ry + rh * i / 4.0F);
         gg.m_280509_(gx, y0 + 1, gx + 1, y1 - 1, grid);
         gg.m_280509_(x0 + 1, gy, x1 - 1, gy + 1, grid);
      }
   }

   private static void renderCrosshair(GuiGraphics gg, long now, float rx, float ry, float rw, float rh) {
      if (xhSession) {
         updateCrosshairPosition(now);
         float fadeMul = 1.0F;
         if (xhFading) {
            fadeMul = 1.0F - XH_FADE.easedT(now);
            if (XH_FADE.isDone(now)) {
               xhSession = false;
               return;
            }
         }

         float v = xhGrowMode ? XH_GROW.easedT(now) : 1.0F;
         float overall = v * fadeMul;
         if (!(overall <= 0.005F)) {
            float x1 = xhX - (xhX - rx) * v;
            float x2 = xhX + (rx + rw - xhX) * v;
            float y1 = xhY - (xhY - ry) * v;
            float y2 = xhY + (ry + rh - xhY) * v;
            int segs = 14;

            for (int i = 0; i < segs; i++) {
               float t0 = (float)i / segs;
               float t1 = (float)(i + 1) / segs;
               float mid = (t0 + t1) * 0.5F;
               float a = DeployMapMath.edgeFadeAlpha(mid) * overall;
               if (a > 0.003F) {
                  float sx0 = Mth.m_14179_(t0, x1, x2);
                  float sx1 = Mth.m_14179_(t1, x1, x2);
                  gg.m_280509_((int)sx0, (int)xhY, (int)Math.ceil(sx1), (int)xhY + 1, withAlpha(xhColor, a));
               }
            }

            for (int i = 0; i < segs; i++) {
               float t0 = (float)i / segs;
               float t1 = (float)(i + 1) / segs;
               float mid = (t0 + t1) * 0.5F;
               float a = DeployMapMath.edgeFadeAlpha(mid) * overall;
               if (a > 0.003F) {
                  float sy0 = Mth.m_14179_(t0, y1, y2);
                  float sy1 = Mth.m_14179_(t1, y1, y2);
                  gg.m_280509_((int)xhX, (int)sy0, (int)xhX + 1, (int)Math.ceil(sy1), withAlpha(xhColor, a));
               }
            }
         }
      }
   }

   private static void cardShow(long now, String title, String desc1, String desc2, int color) {
      if (!cardVisible) {
         cardVisible = true;
         cardFadingOut = false;
         cardSwapPending = false;
         cardTitle = title;
         cardDesc1 = desc1;
         cardDesc2 = desc2;
         cardColor = color;
         CARD_IN.start(now, 300L, Tween.Ease.OUT_CUBIC);
      } else if (!title.equals(cardTitle) || !desc1.equals(cardDesc1) || !desc2.equals(cardDesc2)) {
         cardFadingOut = false;
         pendingTitle = title;
         pendingDesc1 = desc1;
         pendingDesc2 = desc2;
         pendingColor = color;
         cardSwapPending = true;
         CARD_DIM.start(now, 120L, Tween.Ease.IN_CUBIC);
      }
   }

   private static void cardHide(long now) {
      if (cardVisible && !cardFadingOut) {
         cardFadingOut = true;
         CARD_OUT.start(now, 220L, Tween.Ease.IN_CUBIC);
      }
   }

   private static float[] cardOpacityAndSlide(long now) {
      if (cardFadingOut) {
         float t = CARD_OUT.easedT(now);
         if (CARD_OUT.isDone(now)) {
            cardVisible = false;
         }

         return new float[]{1.0F - t, 24.0F * t};
      } else {
         if (cardSwapPending && CARD_DIM.isDone(now)) {
            cardTitle = pendingTitle;
            cardDesc1 = pendingDesc1;
            cardDesc2 = pendingDesc2;
            cardColor = pendingColor;
            cardSwapPending = false;
            CARD_BRIGHTEN.start(now, 150L, Tween.Ease.OUT_CUBIC);
         }

         if (CARD_BRIGHTEN.isRunning() && !CARD_BRIGHTEN.isDone(now)) {
            return new float[]{0.4F + 0.6F * CARD_BRIGHTEN.easedT(now), 0.0F};
         } else if (cardSwapPending) {
            return new float[]{1.0F - 0.6F * CARD_DIM.easedT(now), 0.0F};
         } else if (CARD_IN.isRunning() && !CARD_IN.isDone(now)) {
            float t = CARD_IN.easedT(now);
            return new float[]{t, 24.0F * (1.0F - t)};
         } else {
            return new float[]{1.0F, 0.0F};
         }
      }
   }

   public record ClickOutcome(boolean insideMap, DeployMapPanel.Selection selection) {
   }

   record ClickTarget(DeployActionPacket.DeployKind kind, String targetId, float cx, float cy, float r) {
   }

   private static final class HoverState {
      boolean hovering;
      final Tween.Anim anim = new Tween.Anim();
   }

   public record Selection(DeployActionPacket.DeployKind kind, String targetId) {
   }

   private record TargetInfo(float worldX, float worldY, float worldZ, String title, String desc1, String desc2, int color) {
   }
}
