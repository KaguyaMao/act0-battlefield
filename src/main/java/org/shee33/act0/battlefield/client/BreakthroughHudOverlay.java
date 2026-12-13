package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.shee33.act0.battlefield.network.BreakthroughHudDto;
import org.shee33.act0.battlefield.network.BreakthroughPointDto;

@EventBusSubscriber(modid = "act0_battlefield", value = Dist.CLIENT)
public final class BreakthroughHudOverlay {
   private static final int NEUTRAL_GREY = -7564906;
   private static final int BG_DARK = -1441786856;
   private static final int WHITE = -1118482;
   private static final int TEXT_DIM = -6248272;
   private static final int ATTACKER_BLUE = -11040825;
   private static final int DEFENDER_RED = -3713193;
   private static final float SMALL_DIAMETER = 18.0F;
   private static final float FOCUS_DIAMETER_MAX = 30.0F;
   private static final int TOP_BAR_Y = 7;
   private static final int TOP_BAR_H = 22;
   private static final int REGION_LABEL_Y = 33;
   private static final int PIPS_Y = 43;
   private static final int POINT_ROW_Y = 59;

   private BreakthroughHudOverlay() {
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         BreakthroughHudDto hud = BreakthroughSectorAnimator.effectiveHud(ClientBreakthroughHud.hud());
         if (hud != null) {
            GuiGraphics gg = event.getGuiGraphics();
            Font font = mc.font;
            long now = Tween.now();
            renderTopBar(gg, font, hud);
            renderSectorLabelAndPips(gg, font, hud, now);
            renderPointRow(gg, font, hud, now);
            renderCaptureFocus(gg, font, hud);
            renderSectorBreakBanner(gg, font, now);
            renderFrontSweep(gg, now);
            renderFinalBanner(gg, font, now);
            renderCapturePointBanner(gg, font, hud);
            // The server sends the kill feed in Breakthrough too, but only the Conquest HUD drew it.
            BattlefieldHudOverlay.renderKillFeed(gg, font, ClientPlayerFaction.code());
            BattlefieldHudOverlay.renderDeployConfirmFx(gg, font);
            BattlefieldHudOverlay.renderDeploySpawnFx(gg, font);
            BattlefieldHudOverlay.renderMatchStartFx(gg);
            BattlefieldHudOverlay.renderDownedSelfFeedback(gg, font);
            BattlefieldHudOverlay.renderBeingRevivedProgress(gg, font, hud.beingRevivedByName(), hud.beingRevivedProgress());
            BattlefieldHudOverlay.renderOutOfBoundsBanner(gg, font);
         }
      }
   }

   private static void renderTopBar(GuiGraphics gg, Font font, BreakthroughHudDto hud) {
      int screenW = gg.guiWidth();
      int leftX = 8;
      String label = "进攻方";
      int labelW = font.width(label);
      gg.drawString(font, label, leftX, 11, -11040825, false);
      int barX = leftX + labelW + 8;
      int barW = 160;
      int barY = 12;
      String ticketText = hud.attackerTickets() + "/" + hud.maxTickets();
      drawFlatProgressBar(gg, barX, barY, barW, 8, hud.attackerTickets(), hud.maxTickets(), -11040825);
      gg.drawString(font, ticketText, barX + barW + 6, 11, -1118482, false);
      if (hud.phase() == 0) {
         drawTextCentered(gg, font, "准备阶段", screenW / 2, 11, -1118482);
      } else if (hud.phase() == 2) {
         String result;
         int resultColor;
         if (hud.winner() == 1) {
            result = "进攻方胜利";
            resultColor = -11040825;
         } else if (hud.winner() == 2) {
            result = "防守方胜利";
            resultColor = -3713193;
         } else {
            result = "平局";
            resultColor = -6248272;
         }

         drawTextCentered(gg, font, result, screenW / 2, 11, resultColor);
      }
   }

   private static void renderSectorLabelAndPips(GuiGraphics gg, Font font, BreakthroughHudDto hud, long now) {
      int centerX = gg.guiWidth() / 2;
      String label = BreakthroughSectorAnimator.labelText(hud, now);
      float offsetFrac = BreakthroughSectorAnimator.labelOffsetFrac(now);
      int labelH = 9;
      gg.enableScissor(centerX - 90, 33, centerX + 90, 33 + labelH);
      int ty = 33 + Math.round(offsetFrac * labelH);
      gg.drawString(font, label, centerX - font.width(label) / 2, ty, -6248272, false);
      gg.disableScissor();
      int totalSectors = hud.totalSectors();
      if (totalSectors > 0) {
         int pipW = 22;
         int pipH = 4;
         int gap = 8;
         int totalW = totalSectors * pipW + (totalSectors - 1) * gap;
         int x = centerX - totalW / 2;
         int breakingIdx = BreakthroughSectorAnimator.breakingPipIndex();

         for (int i = 0; i < totalSectors; i++) {
            int color;
            if (i < hud.currentSectorId()) {
               color = -11556609;
            } else if (i == hud.currentSectorId()) {
               color = -10390;
            } else {
               color = -7564906;
            }

            float scaleY = i == breakingIdx ? BreakthroughSectorAnimator.pipBounceScaleY(now) : 1.0F;
            if (i == breakingIdx) {
               color = -11556609;
            }

            int cx = x + pipW / 2;
            int cy = 43 + pipH / 2;
            gg.pose().pushPose();
            if (scaleY != 1.0F) {
               gg.pose().translate(cx, cy, 0.0F);
               gg.pose().scale(1.0F, scaleY, 1.0F);
               gg.pose().translate(-cx, -cy, 0.0F);
            }

            gg.fill(x, 43, x + pipW, 43 + pipH, color);
            gg.pose().popPose();
            x += pipW + gap;
         }
      }
   }

   private static void renderPointRow(GuiGraphics gg, Font font, BreakthroughHudDto hud, long now) {
      Minecraft mc = Minecraft.getInstance();
      List<BreakthroughSectorAnimator.RowIcon> icons = BreakthroughSectorAnimator.isBreakSequenceActive()
         ? BreakthroughSectorAnimator.exitIcons(now)
         : BreakthroughSectorAnimator.currentRowIcons(hud, now);
      if (!icons.isEmpty()) {
         float hexR = 9.0F;
         int diameter = Math.round(18.0F);
         int gap = 10;
         int totalW = icons.size() * diameter + (icons.size() - 1) * gap;
         int centerX = gg.guiWidth() / 2;
         int x = centerX - totalW / 2;
         int y = 59;
         int ghostId = BreakthroughFocusAnimator.ghostPointId();

         for (BreakthroughSectorAnimator.RowIcon icon : icons) {
            float cx = x + hexR;
            float cy = y + hexR + icon.offsetY();
            boolean isGhost = ghostId == icon.pointId();
            boolean dimOthers = ghostId != -1 && !isGhost;
            float alphaMul = icon.alpha() * (isGhost ? 0.18F : (dimOthers ? 0.45F : 1.0F));
            int ownerColor = icon.owner() == 1 ? -11556609 : -38306;
            float bounce = BreakthroughFocusAnimator.accountBounceScale(icon.pointId(), now);
            gg.pose().pushPose();
            if (bounce != 1.0F) {
               gg.pose().translate(cx, cy, 0.0F);
               gg.pose().scale(bounce, bounce, 1.0F);
               gg.pose().translate(-cx, -cy, 0.0F);
            }

            HudShapes.fillHex(gg, cx, cy, hexR, -1207300590, alphaMul);
            HudShapes.strokeHex(gg, cx, cy, hexR, 1.5F, ownerColor, alphaMul);
            String label = icon.name().isBlank() ? "?" : icon.name().substring(0, 1);
            gg.drawString(font, label, Math.round(cx - font.width(label) / 2.0F), Math.round(cy - 4.0F), withAlpha(ownerColor, alphaMul), false);
            gg.pose().popPose();
            float ringR = hexR + 3.0F;
            int ringColor;
            float frac;
            if (icon.owner() == 1) {
               ringColor = -11556609;
               frac = 1.0F;
            } else if (icon.progress() > 0 && isRepelled(hud, icon.pointId())) {
               ringColor = -38306;
               frac = Math.max(0.0F, Math.min(1.0F, icon.progress() / 100.0F));
            } else {
               ringColor = -10390;
               frac = Math.max(0.0F, Math.min(1.0F, icon.progress() / 100.0F));
            }

            HudShapes.ringTrack(gg, cx, cy, ringR, 1.5F, 620756991, alphaMul);
            if (frac > 0.0F) {
               HudShapes.ringArc(gg, cx, cy, ringR, 1.5F, frac, ringColor, alphaMul);
            }

            if (mc.player != null) {
               double dist = Math.sqrt(mc.player.distanceToSqr(icon.x(), icon.y(), icon.z()));
               String distText = Math.round(dist) + "m";
               gg.drawString(
                  font, distText, Math.round(cx - font.width(distText) / 2.0F), Math.round(y - 9 + icon.offsetY()), withAlpha(-6248272, alphaMul), false
               );
            }

            BreakthroughFocusAnimator.reportSlot(icon.pointId(), cx, cy, diameter);
            x += diameter + gap;
         }
      }
   }

   private static boolean isRepelled(BreakthroughHudDto hud, int pointId) {
      for (BreakthroughPointDto p : hud.points()) {
         if (p.pointId() == pointId) {
            return p.pressure() == 2;
         }
      }

      return false;
   }

   private static void renderCaptureFocus(GuiGraphics gg, Font font, BreakthroughHudDto hud) {
      float targetX = gg.guiWidth() / 2.0F;
      float targetY = Math.min(gg.guiHeight() * 0.34F, 140.0F);
      float focusDiameter = Math.min(30.0F, gg.guiHeight() * 0.23F);
      BreakthroughFocusAnimator.configureGeometry(targetX, targetY, 18.0F, focusDiameter);
      BreakthroughFocusAnimator.Snapshot snap = BreakthroughFocusAnimator.update(hud);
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
            String pctText = snap.percent() + "%";
            gg.drawString(font, pctText, Math.round(cx - font.width(pctText) / 2.0F), Math.round(textY), withAlpha(-1118482, subAlpha), false);
            textY += 10.0F;
            String statusText = snap.statusText();
            gg.drawString(font, statusText, Math.round(cx - font.width(statusText) / 2.0F), Math.round(textY), withAlpha(snap.textColor(), subAlpha), false);
         }
      }
   }

   private static void renderSectorBreakBanner(GuiGraphics gg, Font font, long now) {
      if (BreakthroughSectorAnimator.bannerVisible(now)) {
         int centerX = gg.guiWidth() / 2;
         int barY = Math.round(gg.guiHeight() * 0.4F);
         int barWpx = Math.min(140, Math.round(gg.guiWidth() * 0.35F));
         float barScaleX = BreakthroughSectorAnimator.bannerBarScaleX(now);
         if (barScaleX > 0.001F) {
            int w = Math.max(1, Math.round(barWpx * barScaleX));
            gg.fill(centerX - w / 2, barY, centerX + w / 2, barY + 2, -1118482);
         }

         int titleY = barY + 10;
         int titleH = 12;
         String title = BreakthroughSectorAnimator.bannerTitle();
         float titleOffset = BreakthroughSectorAnimator.bannerTitleOffsetFrac(now);
         gg.enableScissor(centerX - 160, titleY, centerX + 160, titleY + titleH);
         int ty = titleY + Math.round(titleOffset * titleH);
         drawScaledCentered(gg, font, title, centerX, ty, -1118482, 1.25F);
         gg.disableScissor();
         int subY = titleY + titleH + 4;
         int subH = 9;
         String sub = BreakthroughSectorAnimator.bannerSubtitle();
         float subOffset = BreakthroughSectorAnimator.bannerSubtitleOffsetFrac(now);
         gg.enableScissor(centerX - 160, subY, centerX + 160, subY + subH);
         int sy = subY + Math.round(subOffset * subH);
         gg.drawString(font, sub, centerX - font.width(sub) / 2, sy, -11556609, false);
         gg.disableScissor();
      }
   }

   private static void renderFrontSweep(GuiGraphics gg, long now) {
      float alpha = BreakthroughSectorAnimator.sweepAlpha(now);
      if (!(alpha <= 0.001F)) {
         float frac = BreakthroughSectorAnimator.sweepXFrac(now);
         int w = gg.guiWidth();
         int h = gg.guiHeight();
         int lineX = Math.round(w * frac);
         gg.fill(0, 0, Math.max(0, lineX), h, withAlpha(-11556609, 0.05F * alpha));
         gg.fill(Math.max(0, lineX - 6), 0, Math.max(0, lineX - 3), h, withAlpha(-11556609, 0.12F * alpha));
         gg.fill(Math.max(0, lineX - 3), 0, Math.max(0, lineX - 1), h, withAlpha(-11556609, 0.35F * alpha));
         gg.fill(Math.max(0, lineX - 1), 0, Math.min(w, lineX + 1), h, withAlpha(-11556609, 0.9F * alpha));
         gg.fill(Math.min(w, lineX + 1), 0, Math.min(w, lineX + 3), h, withAlpha(-11556609, 0.35F * alpha));
         gg.fill(Math.min(w, lineX + 3), 0, Math.min(w, lineX + 6), h, withAlpha(-11556609, 0.12F * alpha));
      }
   }

   private static void renderFinalBanner(GuiGraphics gg, Font font, long now) {
      if (BreakthroughSectorAnimator.isFinalActive()) {
         int centerX = gg.guiWidth() / 2;
         int centerY = Math.round(gg.guiHeight() * 0.46F);
         float alpha = BreakthroughSectorAnimator.finalBannerAlpha(now);
         float scale = BreakthroughSectorAnimator.finalBannerScale(now);
         if (alpha > 0.001F) {
            gg.pose().pushPose();
            gg.pose().translate(centerX, centerY, 400.0F);
            gg.pose().scale(scale, scale, 1.0F);
            String title = "全 线 突 破";
            drawScaledCentered(gg, font, title, 0, -10, withAlpha(-11556609, alpha), 1.4F);
            String sub = "进攻方胜利";
            gg.drawString(font, sub, -font.width(sub) / 2, 6, withAlpha(-6248272, alpha), false);
            gg.pose().popPose();
         }

         for (float[] shard : BreakthroughSectorAnimator.shardOffsets(now)) {
            int sx = Math.round(centerX + shard[0]);
            int sy = Math.round(centerY + shard[1]);
            gg.fill(sx - 2, sy - 2, sx + 3, sy + 3, withAlpha(-11556609, shard[2]));
         }
      }
   }

   private static void renderCapturePointBanner(GuiGraphics gg, Font font, BreakthroughHudDto hud) {
      ClientCapturePointEvent.Active active = ClientCapturePointEvent.poll();
      if (active != null) {
         String text = pointNameFor(hud, active.pointId()) + " · " + BattlefieldHudOverlay.capturePointVerb(active.kind());
         int color = bannerFactionColor(active.factionCode());
         BattlefieldHudOverlay.renderCapturePointBannerCore(gg, font, active, text, color);
      }
   }

   private static String pointNameFor(BreakthroughHudDto hud, int pointId) {
      for (BreakthroughPointDto p : hud.points()) {
         if (p.pointId() == pointId) {
            return p.name();
         }
      }

      return "";
   }

   private static int bannerFactionColor(int factionCode) {
      if (factionCode == 1) {
         return -11040825;
      } else {
         return factionCode == 2 ? -3713193 : -7564906;
      }
   }

   private static void drawFlatProgressBar(GuiGraphics gg, int x, int y, int w, int h, int value, int max, int color) {
      gg.fill(x, y, x + w, y + h, -1441786856);
      int fill = Math.max(0, Math.min(w - 2, Math.round((w - 2) * ((float)value / Math.max(1, max)))));
      if (fill > 0) {
         gg.fill(x + 1, y + 1, x + 1 + fill, y + h - 1, color);
      }
   }

   private static void drawTextCentered(GuiGraphics gg, Font font, String text, int centerX, int y, int color) {
      gg.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
   }

   private static void drawScaledCentered(GuiGraphics gg, Font font, String text, int centerX, int y, int color, float scale) {
      gg.pose().pushPose();
      gg.pose().translate(centerX, y, 0.0F);
      gg.pose().scale(scale, scale, 1.0F);
      gg.drawString(font, text, -font.width(text) / 2, 0, color, false);
      gg.pose().popPose();
   }

   private static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(255.0F * alpha)));
      return color & 16777215 | a << 24;
   }
}
