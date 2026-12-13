package org.shee33.act0.battlefield.client;

import org.shee33.act0.battlefield.client.screen.Bf4Style;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.CapturePointEventPacket;
import org.shee33.act0.battlefield.network.ControlPointHudDto;
import org.shee33.act0.battlefield.network.DownedMateDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldHudOverlay {
   private static final int BLUE = -11890471;
   private static final int RED = -2536886;
   private static final int RED_DIM = -1999025590;
   private static final int GREY = -7564906;
   private static final int BG = -2012212200;
   private static final int BG_DARK = -1441786856;
   private static final int WHITE = -1118482;
   private static final int TEXT_DIM = -6248272;
   private static final int GREEN = -10040218;
   private static final int DANGER = -29696;
   private static final float SMALL_DIAMETER = 18.0F;
   private static final float FOCUS_DIAMETER_MAX = 30.0F;

   private BattlefieldHudOverlay() {
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         GuiGraphics gg = event.getGuiGraphics();
         Font font = mc.font;
         BattleHudDto hud = ClientBattleHud.hud();
         if (ClientBattleHud.isShown() && hud != null) {
            renderTopHudGroup(gg, font, hud);
            renderKillFeed(gg, font, hud.myFaction());
            renderReviveProgress(gg, font, hud);
            renderDownedMates(gg, font, hud);
            renderDeployConfirmFx(gg, font);
            renderDeploySpawnFx(gg, font);
            renderMatchStartFx(gg);
            renderDownedSelfFeedback(gg, font);
            renderBeingRevivedProgress(gg, font, hud.beingRevivedByName(), hud.beingRevivedProgress());
            renderOutOfBoundsBanner(gg, font);
         }
      }
   }

   static void renderDeployConfirmFx(GuiGraphics gg, Font font) {
      DeployConfirmFx.render(gg, font);
   }

   static void renderDeploySpawnFx(GuiGraphics gg, Font font) {
      int fadeAlpha = ClientDeployFx.fadeAlpha();
      if (fadeAlpha > 0) {
         gg.fill(0, 0, gg.guiWidth(), gg.guiHeight(), fadeAlpha << 24);
      }

      float toast = ClientDeployFx.toastAlpha();
      if (!(toast <= 0.0F)) {
         String text = "已部署 · " + ClientDeployFx.label();
         int textW = font.width(text);
         int panelW = textW + 24;
         int panelH = 16;
         int centerX = gg.guiWidth() / 2;
         int x = centerX - panelW / 2;
         int y = gg.guiHeight() - 64;
         gg.fill(x, y, x + panelW, y + panelH, withAlpha(-15723496, toast * 0.72F));
         gg.fill(x, y, x + panelW, y + 1, withAlpha(-1118482, toast * 0.9F));
         gg.drawString(font, text, centerX - textW / 2, y + 5, withAlpha(-1118482, toast), false);
      }
   }

   static void renderMatchStartFx(GuiGraphics gg) {
      int fadeAlpha = ClientMatchStartFx.fadeAlpha();
      if (fadeAlpha > 0) {
         gg.fill(0, 0, gg.guiWidth(), gg.guiHeight(), fadeAlpha << 24);
      }
   }

   static void renderDownedSelfFeedback(GuiGraphics gg, Font font) {
      float vignette = ClientDownedFeedback.vignetteAlpha();
      if (vignette > 0.0F) {
         int w = gg.guiWidth();
         int h = gg.guiHeight();
         int cw = Math.min(96, w / 5);
         int ch = Math.min(64, h / 6);
         int color = withAlpha(-29696, vignette * 0.35F);
         gg.fill(0, 0, cw, ch, color);
         gg.fill(w - cw, 0, w, ch, color);
         gg.fill(0, h - ch, cw, h, color);
         gg.fill(w - cw, h - ch, w, h, color);
      }

      if (ClientDownedFeedback.isDowned()) {
         String text = "倒地 · 等待救援";
         int textW = font.width(text);
         int panelW = textW + 24;
         int panelH = 16;
         int centerX = gg.guiWidth() / 2;
         int x = centerX - panelW / 2;
         int y = 120;
         gg.fill(x, y, x + panelW, y + panelH, withAlpha(-15723496, 0.72F));
         gg.fill(x, y, x + panelW, y + 1, -29696);
         gg.drawString(font, text, centerX - textW / 2, y + 5, -1118482, false);
      }

      float revivedToast = ClientDownedFeedback.revivedToastAlpha();
      if (revivedToast > 0.0F) {
         String text = "已被 " + ClientDownedFeedback.reviverName() + " 救起";
         int textW = font.width(text);
         int panelW = textW + 24;
         int panelH = 16;
         int centerX = gg.guiWidth() / 2;
         int x = centerX - panelW / 2;
         int y = 120;
         gg.fill(x, y, x + panelW, y + panelH, withAlpha(-15723496, revivedToast * 0.72F));
         gg.fill(x, y, x + panelW, y + 1, withAlpha(-10040218, revivedToast * 0.9F));
         gg.drawString(font, text, centerX - textW / 2, y + 5, withAlpha(-1118482, revivedToast), false);
      }
   }

   static void renderBeingRevivedProgress(GuiGraphics gg, Font font, String reviverName, int progress) {
      if (reviverName != null && !reviverName.isBlank()) {
         int centerX = gg.guiWidth() / 2;
         int y = 152;
         String text = "§b" + reviverName + " §f正在救援你 " + progress + "%";
         int textW = font.width(text);
         int barW = Math.max(textW + 20, 140);
         int barH = 16;
         int x = centerX - barW / 2;
         gg.fill(x, y, x + barW, y + barH, -872415232);
         gg.fill(x + 1, y + 1, x + 1 + Math.round((barW - 2) * (progress / 100.0F)), y + barH - 1, -865678234);
         gg.drawCenteredString(font, text, centerX, y + 4, -1);
      }
   }

   static void renderOutOfBoundsBanner(GuiGraphics gg, Font font) {
      float vis = ClientOutOfBounds.visibility();
      if (!(vis <= 0.01F)) {
         String text = "⚠ 离开作战区域 · " + ClientOutOfBounds.remainingSeconds() + " 秒后阵亡";
         int textW = font.width(text);
         int panelW = textW + 32;
         int panelH = 20;
         int centerX = gg.guiWidth() / 2;
         int x = centerX - panelW / 2;
         int y = gg.guiHeight() - 108;
         gg.fill(x, y, x + panelW, y + panelH, withAlpha(-15723496, vis * 0.82F));
         gg.fill(x, y, x + panelW, y + 2, withAlpha(-29696, vis));
         gg.drawString(font, text, centerX - textW / 2, y + 6, withAlpha(-1118482, vis), false);
      }
   }

   private static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(255.0F * alpha)));
      return color & 16777215 | a << 24;
   }

   private static void renderTopHudGroup(GuiGraphics gg, Font font, BattleHudDto hud) {
      float dim = ClientTabFocus.dim();
      if (!(dim >= 0.999F)) {
         boolean fading = dim > 0.001F;
         if (fading) {
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F - dim);
         }

         renderTopHud(gg, font, hud);
         renderCaptureFocus(gg, font, hud);
         renderCapturePointBanner(gg, font, hud);
         if (fading) {
            gg.flush();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   /**
    * BF4 objective block above the minimap (bottom-left): both sides' tickets, ours left in blue,
    * theirs right in red, with mirrored bars; under them the capture points with distance labels.
    * Laid out upward from the minimap top; at least as wide as the minimap, wider when there are
    * many points (the space above the health panel is free).
    */
   private static void renderTopHud(GuiGraphics gg, Font font, BattleHudDto hud) {
      int mapSize = CombatHudOverlay.minimapSize();
      int left = CombatHudOverlay.margin();
      int mapTop = gg.guiHeight() - mapSize - CombatHudOverlay.margin();
      int pointCount = hud.points().size();
      int pointsW = pointCount == 0 ? 0 : pointCount * POINT_DIAMETER + (pointCount - 1) * POINT_GAP;
      int width = Math.min(Math.max(mapSize, pointsW), Math.max(mapSize, gg.guiWidth() / 2 - left));
      int max = Math.max(1, hud.maxTickets());
      int mine = hud.myFaction();
      boolean bravoIsMine = mine == 2;
      int ours = bravoIsMine ? hud.bravoTickets() : hud.alphaTickets();
      int theirs = bravoIsMine ? hud.alphaTickets() : hud.bravoTickets();
      int ourColor = factionColor(bravoIsMine ? 2 : 1, mine);
      int theirColor = factionColor(bravoIsMine ? 1 : 2, mine);

      int barY = mapTop - 50;
      int numbersY = barY - 11;
      Bf4Style.panel(gg, left - 2, numbersY - 3, width + 4, 17);
      drawScaledText(gg, font, String.valueOf(ours), left + 1, numbersY, ourColor, 1.0F);
      String theirText = String.valueOf(theirs);
      drawScaledText(gg, font, theirText, left + width - 1 - font.width(theirText), numbersY, theirColor, 1.0F);
      int half = (width - 4) / 2;
      gg.fill(left, barY, left + half, barY + 3, 0x80000000);
      gg.fill(left + width - half, barY, left + width, barY + 3, 0x80000000);
      int ourFill = Math.round(half * Math.min(1.0F, (float)ours / max));
      int theirFill = Math.round(half * Math.min(1.0F, (float)theirs / max));
      gg.fill(left, barY, left + ourFill, barY + 3, ourColor);
      gg.fill(left + width - theirFill, barY, left + width, barY + 3, theirColor);

      int pointsLeft = left + Math.max(0, (width - pointsW) / 2);
      renderPointRow(gg, font, hud.points(), mine, pointsLeft, mapTop - 27, hud.squadOrderPointId(), hud.squadOrderAttack());
   }

   private static void drawScaledText(GuiGraphics gg, Font font, String text, int x, int y, int color, float scale) {
      gg.pose().pushPose();
      gg.pose().translate(x, y, 0.0F);
      gg.pose().scale(scale, scale, 1.0F);
      gg.drawString(font, text, 0, 0, color, false);
      gg.pose().popPose();
   }

   private static void drawFlatScoreBar(GuiGraphics gg, int x, int y, int value, int max, int color) {
      int w = 74;
      int h = 10;
      gg.fill(x, y, x + w, y + h, -1441786856);
      int fill = Math.max(0, Math.min(w - 2, Math.round((w - 2) * ((float)value / Math.max(1, max)))));
      if (fill > 0) {
         gg.fill(x + 1, y + 1, x + 1 + fill, y + h - 1, color);
      }
   }

   /** Capture point hexes left to right from {@code left}; {@code y} is the top of the hexes. */
   private static void renderPointRow(
      GuiGraphics gg, Font font, List<ControlPointHudDto> points, int myFaction, int left, int y, int orderPointId, boolean orderAttack
   ) {
      if (!points.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         long now = Tween.now();
         float hexR = POINT_DIAMETER / 2.0F;
         int diameter = POINT_DIAMETER;
         int gap = POINT_GAP;
         int x = left;
         int ghostId = CaptureFocusAnimator.ghostPointId();

         for (ControlPointHudDto p : points) {
            float cx = x + hexR;
            float cy = y + hexR;
            boolean isGhost = ghostId == p.pointId();
            boolean dimOthers = ghostId != -1 && !isGhost;
            float alphaMul = isGhost ? 0.18F : (dimOthers ? 0.45F : 1.0F);
            boolean ordered = p.pointId() == orderPointId;
            float bounce = CaptureFocusAnimator.accountBounceScale(p.pointId(), now);
            gg.pose().pushPose();
            if (bounce != 1.0F) {
               gg.pose().translate(cx, cy, 0.0F);
               gg.pose().scale(bounce, bounce, 1.0F);
               gg.pose().translate(-cx, -cy, 0.0F);
            }

            int ownerColor = DocPalette.relative(p.owner(), myFaction);
            HudShapes.fillHex(gg, cx, cy, hexR, -1207300590, alphaMul);
            HudShapes.strokeHex(gg, cx, cy, hexR, 1.5F, ownerColor, alphaMul);
            String label = p.name().isBlank() ? "?" : p.name().substring(0, 1);
            gg.drawString(font, label, Math.round(cx - font.width(label) / 2.0F), Math.round(cy - 4.0F), withAlpha(ownerColor, alphaMul), false);
            gg.pose().popPose();
            if (mc.player != null) {
               double dist = Math.sqrt(mc.player.distanceToSqr(p.x(), p.y(), p.z()));
               String distText = Math.round(dist) + "m";
               gg.drawString(font, distText, Math.round(cx - font.width(distText) / 2.0F), y - 9, withAlpha(-6248272, alphaMul), false);
            }

            if (ordered) {
               int orderColor = orderAttack ? -10040218 : -11890471;
               String marker = "◆";
               gg.drawString(font, marker, Math.round(cx - font.width(marker) / 2.0F), y - 20, withAlpha(orderColor, alphaMul), false);
            }

            int pressureColor = DocPalette.relative(p.pressure(), myFaction);
            int fillW = p.pressure() != 0 ? Math.max(0, Math.min(diameter, Math.round(diameter * (p.progress() / 100.0F)))) : 0;
            HudShapes.flatBar(gg, x, Math.round(cy + hexR + 3.0F), diameter, 2, fillW, -1441786856, pressureColor, alphaMul);
            CaptureFocusAnimator.reportSlot(p.pointId(), cx, cy, diameter);
            x += diameter + gap;
         }
      }
   }

   /** Top edge of the objective block (tickets and points) above the minimap. */
   static int objectiveTop(int screenH) {
      int mapTop = screenH - CombatHudOverlay.minimapSize() - CombatHudOverlay.margin();
      return mapTop - 64;
   }

   /** Capture point hex size and spacing in the objective block. */
   private static final int POINT_DIAMETER = 18;
   private static final int POINT_GAP = 8;

   /** Kill feed, top-right (BF4); also drawn by the Breakthrough HUD. */
   static void renderKillFeed(GuiGraphics gg, Font font, int myFaction) {
      int xRight = gg.guiWidth() - 12;
      int y = 34;

      for (ClientKillFeed.Entry e : ClientKillFeed.entries()) {
         int killerColor = factionColor(e.killerFaction(), myFaction);
         int victimColor = factionColor(e.victimFaction(), myFaction);
         String weapon = e.weapon() != null && !e.weapon().isBlank() ? " §7[" + e.weapon() + "]" : "";
         String mid = " 击杀 ";
         int w = font.width(e.killer()) + font.width(weapon) + font.width(mid) + font.width(e.victim()) + 10;
         int x = xRight - w;
         gg.fill(x - 2, y - 2, xRight + 2, y + 10, 1711276032);
         int cx = x + 3;
         gg.drawString(font, e.killer(), cx, y, killerColor, false);
         cx += font.width(e.killer());
         gg.drawString(font, weapon, cx, y, -6248272, false);
         cx += font.width(weapon);
         gg.drawString(font, mid, cx, y, -6248272, false);
         cx += font.width(mid);
         gg.drawString(font, e.victim(), cx, y, victimColor, false);
         y += 12;
      }
   }

   private static void renderCaptureFocus(GuiGraphics gg, Font font, BattleHudDto hud) {
      float targetX = gg.guiWidth() / 2.0F;
      float targetY = Math.min(gg.guiHeight() * 0.3F, 118.0F);
      float focusDiameter = Math.min(30.0F, gg.guiHeight() * 0.23F);
      CaptureFocusAnimator.configureGeometry(targetX, targetY, 18.0F, focusDiameter);
      CaptureFocusAnimator.Snapshot snap = CaptureFocusAnimator.update(hud);
      if (snap != null) {
         float cx = snap.x();
         float cy = snap.y();
         float r = focusDiameter / 2.0F * snap.scale();
         HudShapes.fillHex(gg, cx, cy, r, -1207300590, 1.0F);
         HudShapes.strokeHex(gg, cx, cy, r, 1.5F, withAlpha(-1, 0.3F), 1.0F);
         float ringR = r * 0.78F;
         float ringThickness = Math.max(2.0F, r * 0.09F);
         HudShapes.ringTrack(gg, cx, cy, ringR, ringThickness, 620756991, 1.0F);
         HudShapes.ringArc(gg, cx, cy, ringR, ringThickness, snap.percent() / 100.0F, snap.ringColor(), 1.0F);
         String letter = snap.letter();
         float letterScale = Math.max(0.6F, r / 30.0F);
         gg.pose().pushPose();
         gg.pose().translate(cx - font.width(letter) * letterScale / 2.0F, cy - 4.0F * letterScale, 300.0F);
         gg.pose().scale(letterScale, letterScale, 1.0F);
         gg.drawString(font, letter, 0, 0, snap.letterColor(), true);
         gg.pose().popPose();
         float subAlpha = snap.subordinateAlpha();
         if (!(subAlpha <= 0.01F)) {
            float textY = cy + r + 4.0F;
            if (!snap.roundText().isEmpty()) {
               String rt = snap.roundText();
               gg.pose().pushPose();
               gg.pose().translate(cx, textY, 0.0F);
               gg.pose().scale(snap.roundPulseScale(), snap.roundPulseScale(), 1.0F);
               gg.drawString(font, rt, -font.width(rt) / 2.0F, 0.0F, withAlpha(-6248272, subAlpha), false);
               gg.pose().popPose();
               textY += 10.0F;
            }

            String pctText = snap.percent() + "%";
            gg.drawString(font, pctText, Math.round(cx - font.width(pctText) / 2.0F), Math.round(textY), withAlpha(-1118482, subAlpha), false);
            textY += 10.0F;
            String statusText = snap.statusText();
            gg.drawString(font, statusText, Math.round(cx - font.width(statusText) / 2.0F), Math.round(textY), withAlpha(snap.textColor(), subAlpha), false);
         }
      }
   }

   private static void renderCapturePointBanner(GuiGraphics gg, Font font, BattleHudDto hud) {
      ClientCapturePointEvent.Active active = ClientCapturePointEvent.poll();
      if (active != null) {
         String text = pointNameFor(hud, active.pointId()) + " · " + capturePointVerb(active.kind());
         int color = capturePointBannerColor(active.kind(), active.factionCode(), hud.myFaction());
         renderCapturePointBannerCore(gg, font, active, text, color);
      }
   }

   static void renderCapturePointBannerCore(GuiGraphics gg, Font font, ClientCapturePointEvent.Active active, String text, int color) {
      long age = active.age();
      long holdMs = active.holdMs();
      float in = easeOut(Math.min(1.0F, (float)age / 220.0F));
      long inOutBoundary = 220L + holdMs;
      float out = age < inOutBoundary ? 1.0F : 1.0F - Math.min(1.0F, (float)(age - inOutBoundary) / 280.0F);
      float alpha = Math.max(0.0F, Math.min(1.0F, in * out));
      if (!(alpha <= 0.0F)) {
         int aColor = withAlpha(color, alpha);
         int textW = font.width(text);
         int panelW = textW + 24;
         int panelH = 16;
         int centerX = gg.guiWidth() / 2;
         int x = centerX - panelW / 2;
         int baseY = 112;
         int y = baseY + Math.round(4.0F * (1.0F - in));
         gg.fill(x, y, x + panelW, y + panelH, withAlpha(-15723496, alpha * 0.72F));
         int borderH = active.kind() == CapturePointEventPacket.Kind.CAPTURED_RECOVERED ? 2 : 1;
         gg.fill(x, y, x + panelW, y + borderH, aColor);
         gg.drawString(font, text, centerX - textW / 2, y + 5, aColor, false);
      }
   }

   static String capturePointVerb(CapturePointEventPacket.Kind kind) {
      return switch (kind) {
         case STARTED -> "争夺中";
         case CAPTURED_NEW -> "已占领";
         case CAPTURED_RECOVERED -> "已夺回";
         case LOST -> "已失守";
      };
   }

   private static int capturePointBannerColor(CapturePointEventPacket.Kind kind, int factionCode, int myFaction) {
      if (kind == CapturePointEventPacket.Kind.LOST && myFaction != 0) {
         if (factionCode == myFaction) {
            return -29696;
         }

         if (factionCode != 0) {
            return -10040218;
         }
      }

      return factionColor(factionCode, myFaction);
   }

   private static String pointNameFor(BattleHudDto hud, int pointId) {
      for (ControlPointHudDto p : hud.points()) {
         if (p.pointId() == pointId) {
            return p.name();
         }
      }

      return "";
   }

   private static float easeOut(float t) {
      return 1.0F - (float)Math.pow(1.0F - t, 3.0);
   }

   private static int factionColor(int faction, int mine) {
      if (faction == 0) {
         return -7564906;
      } else if (mine != 0) {
         return faction == mine ? -11890471 : -2536886;
      } else {
         return faction == 1 ? -11890471 : -2536886;
      }
   }

   private static void renderReviveProgress(GuiGraphics gg, Font font, BattleHudDto hud) {
      if (!hud.revivingName().isBlank()) {
         int centerX = gg.guiWidth() / 2;
         int y = gg.guiHeight() - 80;
         String text = "§a救援 " + hud.revivingName() + " §f" + hud.revivingProgress() + "%";
         int textW = font.width(text);
         int barW = Math.max(textW + 20, 140);
         int barH = 16;
         int x = centerX - barW / 2;
         gg.fill(x, y, x + barW, y + barH, -872415232);
         gg.fill(x + 1, y + 1, x + 1 + Math.round((barW - 2) * (hud.revivingProgress() / 100.0F)), y + barH - 1, -867528487);
         gg.drawCenteredString(font, text, centerX, y + 4, -1);
      }
   }

   private static void renderDownedMates(GuiGraphics gg, Font font, BattleHudDto hud) {
      if (!hud.downedMates().isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            // Stacked upward above the objective block; it used to cover the minimap.
            int x = 8;
            int y = objectiveTop(gg.guiHeight()) - 4 - hud.downedMates().size() * 16;
            gg.fill(x - 2, y - 2, x + 160, y + hud.downedMates().size() * 16 + 2, -1728053248);
            gg.fill(x - 2, y - 2, x + 160, y - 1, -2536886);

            for (DownedMateDto d : hud.downedMates()) {
               double dist = Math.sqrt(mc.player.distanceToSqr(d.x(), d.y(), d.z()));
               String text = "§4✚ " + d.name() + " §7" + Math.round(dist) + "m §c" + d.remainingSeconds() + "s";
               gg.drawString(font, text, x + 4, y + 2, -1, false);
               y += 16;
            }
         }
      }
   }
}
