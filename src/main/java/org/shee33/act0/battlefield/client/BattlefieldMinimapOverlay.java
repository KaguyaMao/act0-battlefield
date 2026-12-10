package org.shee33.act0.battlefield.client;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.BattlefieldConfig;
import org.shee33.act0.battlefield.network.BattleHudDto;
import org.shee33.act0.battlefield.network.BreakthroughHudDto;
import org.shee33.act0.battlefield.network.BreakthroughPointDto;
import org.shee33.act0.battlefield.network.ControlPointHudDto;
import org.shee33.act0.battlefield.network.DownedMateDto;
import org.shee33.act0.battlefield.network.SquadMateHudDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldMinimapOverlay {
   private static final int SIZE = CombatHudOverlay.minimapSize();
   private static final int MARGIN = CombatHudOverlay.margin();
   private static final int GRID_BLOCKS = 12;
   private static final int RIM_INSET = 13;
   private static final int COMPASS_INSET = 9;
   private static boolean chatRaised;

   private BattlefieldMinimapOverlay() {
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      Minecraft mc = Minecraft.m_91087_();
      Player player = mc.f_91074_;
      boolean chatWasRaised = chatRaised;
      chatRaised = false;
      if (player != null && !mc.f_91066_.f_92062_) {
         BattleHudDto conquest = ClientBattleHud.hud();
         BreakthroughHudDto breakthrough = ClientBreakthroughHud.hud();
         List<BattlefieldMinimapOverlay.Marker> markers;
         List<SquadMateHudDto> squad;
         List<DownedMateDto> downed;
         if (ClientBattleHud.isShown() && conquest != null) {
            markers = conquestMarkers(conquest);
            squad = conquest.squad();
            downed = conquest.downedMates();
         } else {
            if (!ClientBreakthroughHud.isShown() || breakthrough == null || !breakthrough.show()) {
               return;
            }

            markers = breakthroughMarkers(breakthrough);
            squad = breakthrough.squad();
            downed = List.of();
         }

         long now = Tween.now();
         GuiGraphics gg = event.getGuiGraphics();
         int mapX = MARGIN;
         int mapY = gg.m_280206_() - SIZE - MARGIN;
         renderMinimap(gg, mc.f_91062_, mapX, mapY, player, markers, squad, downed, now);
         if (chatWasRaised) {
            renderRaisedChat(gg, mc);
         }
      }
   }

   @SubscribeEvent
   public static void onRenderOverlayPre(Pre event) {
      if (event.getOverlay() == VanillaGuiOverlay.CHAT_PANEL.type() && shouldRaiseChat()) {
         chatRaised = true;
         event.setCanceled(true);
      }
   }

   private static boolean shouldRaiseChat() {
      Minecraft mc = Minecraft.m_91087_();
      return mc.f_91074_ != null && !mc.f_91066_.f_92062_ && (ClientBattleHud.isShown() || ClientBreakthroughHud.isShown());
   }

   private static void renderRaisedChat(GuiGraphics gg, Minecraft mc) {
      int offset = SIZE + MARGIN;
      gg.m_280168_().m_85836_();
      gg.m_280168_().m_252880_(0.0F, -offset, 0.0F);
      double scale = (double)mc.m_91268_().m_85445_() / mc.m_91268_().m_85443_();
      int mouseX = (int)(mc.f_91067_.m_91589_() * scale);
      int mouseY = (int)(mc.f_91067_.m_91594_() * scale);
      mc.f_91065_.m_93076_().m_280165_(gg, Mth.m_14143_(mc.m_91296_()), mouseX, mouseY);
      gg.m_280168_().m_85849_();
   }

   private static List<BattlefieldMinimapOverlay.Marker> conquestMarkers(BattleHudDto hud) {
      List<BattlefieldMinimapOverlay.Marker> markers = new ArrayList<>();

      for (ControlPointHudDto p : hud.points()) {
         markers.add(
            new BattlefieldMinimapOverlay.Marker(
               p.pointId(), p.name(), p.x(), p.z(), MinimapMath.conquestPointColor(p.owner(), p.pressure(), hud.myFaction()), p.pressure() != 0, p.progress()
            )
         );
      }

      return markers;
   }

   private static List<BattlefieldMinimapOverlay.Marker> breakthroughMarkers(BreakthroughHudDto hud) {
      List<BattlefieldMinimapOverlay.Marker> markers = new ArrayList<>();

      for (BreakthroughPointDto p : hud.points()) {
         if (p.sectorIndex() == hud.currentSectorId()) {
            markers.add(
               new BattlefieldMinimapOverlay.Marker(
                  p.pointId(), p.name(), p.x(), p.z(), MinimapMath.breakthroughPointColor(p.owner(), p.pressure()), p.pressure() != 0, p.progress()
               )
            );
         }
      }

      return markers;
   }

   private static void renderMinimap(
      GuiGraphics gg,
      Font font,
      int mapX,
      int mapY,
      Player player,
      List<BattlefieldMinimapOverlay.Marker> markers,
      List<SquadMateHudDto> squad,
      List<DownedMateDto> downed,
      long now
   ) {
      float intro = MinimapAnimator.introPanel(now);
      if (!(intro <= 0.01F)) {
         float cx = mapX + SIZE / 2.0F;
         float cy = mapY + SIZE / 2.0F;
         boolean northUp = (Boolean)BattlefieldConfig.MINIMAP_NORTH_UP.get();
         float mapRotDeg = MinimapMath.mapRotationFor(MinimapAnimator.smoothYaw(player.m_146908_(), now), northUp);
         double mapRotRad = Math.toRadians(mapRotDeg);
         double s = MinimapMath.pixelsPerBlock(SIZE);
         double px = player.m_20185_();
         double pz = player.m_20189_();
         gg.m_280168_().m_85836_();
         if (intro < 1.0F) {
            float scale = 0.9F + 0.1F * intro;
            gg.m_280168_().m_252880_(mapX, mapY + SIZE, 0.0F);
            gg.m_280168_().m_85841_(scale, scale, 1.0F);
            gg.m_280168_().m_252880_(-mapX, -(mapY + SIZE), 0.0F);
         }

         gg.m_280509_(mapX, mapY, mapX + SIZE, mapY + SIZE, withAlpha(-1726999528, intro));
         gg.m_280588_(mapX, mapY, mapX + SIZE, mapY + SIZE);
         renderWorldGrid(gg, cx, cy, px, pz, mapRotDeg, s, intro);
         renderPoints(gg, font, markers, cx, cy, px, pz, mapRotRad, s, mapX, mapY, intro, now);
         renderMates(gg, squad, downed, cx, cy, px, pz, mapRotRad, s, intro, now);
         renderPings(gg, cx, cy, px, pz, mapRotRad, s, intro, now);
         renderDamageArcs(gg, cx, cy, mapRotRad, intro, now);
         renderEdgeIndicators(gg, font, markers, squad, downed, cx, cy, px, pz, mapRotRad, intro, now);
         renderViewCone(gg, cx, cy, mapRotDeg, player.m_146908_(), northUp, intro);
         renderIntroSweep(gg, cx, cy, intro, now);
         gg.m_280618_();
         renderBorder(gg, mapX, mapY, intro);
         renderCompass(gg, font, cx, cy, mapRotDeg, intro);
         gg.m_280168_().m_85849_();
      }
   }

   private static void renderWorldGrid(GuiGraphics gg, float cx, float cy, double px, double pz, float mapRotDeg, double s, float intro) {
      int color = withAlpha(-1, 0.06F * intro);
      double reach = 75.0;
      gg.m_280168_().m_85836_();
      gg.m_280168_().m_252880_(cx, cy, 0.0F);
      gg.m_280168_().m_252781_(Axis.f_252403_.m_252977_(mapRotDeg));
      gg.m_280168_().m_85837_(-px * s, -pz * s, 0.0);
      int kMinX = (int)Math.floor((px - reach) / 12.0);
      int kMaxX = (int)Math.ceil((px + reach) / 12.0);
      int kMinZ = (int)Math.floor((pz - reach) / 12.0);
      int kMaxZ = (int)Math.ceil((pz + reach) / 12.0);
      float z0 = (float)(kMinZ * 12 * s);
      float z1 = (float)(kMaxZ * 12 * s);
      float x0 = (float)(kMinX * 12 * s);
      float x1 = (float)(kMaxX * 12 * s);

      for (int k = kMinX; k <= kMaxX; k++) {
         float gx = (float)(k * 12 * s);
         gg.m_280509_(Math.round(gx), Math.round(z0), Math.round(gx) + 1, Math.round(z1), color);
      }

      for (int k = kMinZ; k <= kMaxZ; k++) {
         float gz = (float)(k * 12 * s);
         gg.m_280509_(Math.round(x0), Math.round(gz), Math.round(x1), Math.round(gz) + 1, color);
      }

      gg.m_280168_().m_85849_();
   }

   private static void renderPoints(
      GuiGraphics gg,
      Font font,
      List<BattlefieldMinimapOverlay.Marker> markers,
      float cx,
      float cy,
      double px,
      double pz,
      double mapRotRad,
      double s,
      int mapX,
      int mapY,
      float intro,
      long now
   ) {
      for (BattlefieldMinimapOverlay.Marker marker : markers) {
         double dist = Math.hypot(marker.x() - px, marker.z() - pz);
         float fade = MinimapMath.edgeFade(dist, 50.0, 6.0) * intro;
         if (!(fade <= 0.01F)) {
            double[] p = MinimapMath.project(marker.x(), marker.z(), px, pz, mapRotRad, s, cx, cy);
            int sx = (int)Math.round(p[0]);
            int sy = (int)Math.round(p[1]);
            renderEventRings(gg, sx, sy, marker, fade, now);
            drawDiamond(gg, sx, sy, withAlpha(marker.color(), fade));
            if (marker.contested()) {
               double shown = MinimapAnimator.pointProgress(marker.pointId(), marker.progress());
               float breathe = 0.55F + 0.3F * (float)Math.sin(now / 300.0);
               HudShapes.ringArc(gg, sx, sy, 10.0F, 1.5F, (float)(shown / 100.0), -29696, fade * breathe);
            }

            String label = marker.name().length() > 1 ? marker.name().substring(0, 1) : marker.name();
            int labelW = font.m_92895_(label);
            int labelX = sx + 4;
            int labelY = sy - 9 / 2;
            gg.m_280509_(labelX - 1, labelY - 1, labelX + labelW + 1, labelY + 9 + 1, withAlpha(-1442840576, fade));
            gg.m_280056_(font, label, labelX, labelY, withAlpha(-1, fade), false);
         }
      }
   }

   private static void renderEventRings(GuiGraphics gg, int sx, int sy, BattlefieldMinimapOverlay.Marker marker, float fade, long now) {
      long age = ClientCapturePointEvent.minimapEventAgeMs(marker.pointId());
      if (age >= 0L) {
         for (int wave = 0; wave < 2; wave++) {
            long waveAge = age - wave * 250L;
            if (waveAge >= 0L && waveAge < 600L) {
               float v = Tween.Ease.OUT_CUBIC.apply((float)waveAge / 600.0F);
               HudShapes.ringSegment(gg, sx, sy, 5.0F + 13.0F * v, 2.0F, 0.0F, 360.0F, marker.color(), fade * 0.9F * (1.0F - v));
            }
         }
      }
   }

   private static void renderMates(
      GuiGraphics gg,
      List<SquadMateHudDto> squad,
      List<DownedMateDto> downed,
      float cx,
      float cy,
      double px,
      double pz,
      double mapRotRad,
      double s,
      float intro,
      long now
   ) {
      Map<String, Integer> bleedByName = new HashMap<>();

      for (DownedMateDto d : downed) {
         bleedByName.put(d.name(), d.remainingSeconds());
      }

      Set<String> present = new HashSet<>();

      for (SquadMateHudDto mate : squad) {
         if (!mate.self() && mate.alive()) {
            present.add(mate.name());
            double[] render = MinimapAnimator.mateRenderPos(mate.name(), mate.x(), mate.z());
            double dist = Math.hypot(render[0] - px, render[1] - pz);
            float fade = MinimapMath.edgeFade(dist, 50.0, 6.0) * intro;
            if (!(fade <= 0.01F)) {
               double[] p = MinimapMath.project(render[0], render[1], px, pz, mapRotRad, s, cx, cy);
               int sx = (int)Math.round(p[0]);
               int sy = (int)Math.round(p[1]);
               if (mate.downed()) {
                  float breathe = 0.55F + 0.45F * (float)Math.sin(now / 260.0);
                  Integer remaining = bleedByName.get(mate.name());
                  if (remaining != null) {
                     float left = Math.max(0.0F, Math.min(1.0F, remaining.intValue() / 15.0F));
                     HudShapes.ringArc(gg, sx, sy, 7.0F, 1.5F, left, -29696, fade);
                  }

                  drawSquadPip(gg, sx, sy, withAlpha(-29696, fade * breathe));
               } else {
                  drawSquadPip(gg, sx, sy, withAlpha(-10040218, fade));
               }
            }
         }
      }

      MinimapAnimator.retainMates(present);
   }

   private static void renderPings(GuiGraphics gg, float cx, float cy, double px, double pz, double mapRotRad, double s, float intro, long now) {
      for (MinimapAnimator.Ping ping : MinimapAnimator.pings(now)) {
         double dist = Math.hypot(ping.x() - px, ping.z() - pz);
         float fade = MinimapMath.edgeFade(dist, 50.0, 6.0) * intro * MinimapAnimator.pingAlpha(ping, now);
         if (!(fade <= 0.01F)) {
            double[] p = MinimapMath.project(ping.x(), ping.z(), px, pz, mapRotRad, s, cx, cy);
            int sx = (int)Math.round(p[0]);
            int sy = (int)Math.round(p[1]);
            float ring = MinimapAnimator.pingRingProgress(ping, now);
            if (ring < 1.0F) {
               float v = Tween.Ease.OUT_CUBIC.apply(ring);
               HudShapes.ringSegment(gg, sx, sy, 5.0F + 16.0F * v, 1.5F, 0.0F, 360.0F, -10390, fade * 0.9F * (1.0F - v));
            }

            drawDiamondSmall(gg, sx, sy, withAlpha(-10390, fade));
         }
      }
   }

   private static void renderDamageArcs(GuiGraphics gg, float cx, float cy, double mapRotRad, float intro, long now) {
      float r = SIZE / 2.0F - 4.0F;

      for (float[] arc : MinimapAnimator.activeDamageArcs(now)) {
         double bearing = MinimapMath.screenBearing(arc[0], mapRotRad);
         float centerDeg = (float)Math.toDegrees(bearing);
         HudShapes.ringSegment(gg, cx, cy, r, 3.5F, centerDeg - 28.6F, 57.2F, -45760, arc[1] * intro);
      }
   }

   private static void renderEdgeIndicators(
      GuiGraphics gg,
      Font font,
      List<BattlefieldMinimapOverlay.Marker> markers,
      List<SquadMateHudDto> squad,
      List<DownedMateDto> downed,
      float cx,
      float cy,
      double px,
      double pz,
      double mapRotRad,
      float intro,
      long now
   ) {
      float rr = SIZE / 2.0F - 13.0F;

      for (BattlefieldMinimapOverlay.Marker marker : markers) {
         double dx = marker.x() - px;
         double dz = marker.z() - pz;
         if (!(Math.hypot(dx, dz) <= 50.0)) {
            double bearing = MinimapMath.screenBearing(MinimapMath.worldBearing(dx, dz), mapRotRad);
            double[] at = MinimapMath.polar(bearing, rr, cx, cy);
            float deg = (float)Math.toDegrees(bearing);
            HudShapes.triangle(gg, (float)at[0], (float)at[1], 5.0F, deg, marker.color(), 0.75F * intro);
            String label = marker.name().isEmpty() ? "?" : marker.name().substring(0, 1);
            gg.m_280056_(
               font, label, (int)Math.round(at[0] - font.m_92895_(label) / 2.0F), (int)Math.round(at[1] + 6.0), withAlpha(marker.color(), 0.75F * intro), false
            );
         }
      }

      Set<String> downedNames = new HashSet<>();

      for (DownedMateDto d : downed) {
         downedNames.add(d.name());
      }

      float breathe = 0.55F + 0.45F * (float)Math.sin(now / 260.0);

      for (SquadMateHudDto mate : squad) {
         if (!mate.self() && mate.downed() && downedNames.contains(mate.name())) {
            double[] render = MinimapAnimator.mateRenderPos(mate.name(), mate.x(), mate.z());
            double dx = render[0] - px;
            double dz = render[1] - pz;
            if (!(Math.hypot(dx, dz) <= 50.0)) {
               double bearing = MinimapMath.screenBearing(MinimapMath.worldBearing(dx, dz), mapRotRad);
               double[] at = MinimapMath.polar(bearing, rr, cx, cy);
               HudShapes.triangle(gg, (float)at[0], (float)at[1], 5.0F, (float)Math.toDegrees(bearing), -29696, breathe * intro);
            }
         }
      }
   }

   private static void renderViewCone(GuiGraphics gg, float cx, float cy, float mapRotDeg, float rawYaw, boolean northUp, float intro) {
      float facing = northUp ? MinimapMath.screenAngleFor(rawYaw) : 0.0F;
      HudShapes.sector(gg, cx, cy, SIZE / 3.0F, facing, 60.0F, -1, 0.1F * intro);
      gg.m_280168_().m_85836_();
      gg.m_280168_().m_252880_(cx, cy, 0.0F);
      gg.m_280168_().m_252781_(Axis.f_252403_.m_252977_(facing));
      int white = withAlpha(-1, intro);
      gg.m_280509_(-1, -3, 2, 3, white);
      gg.m_280509_(-2, -5, 3, -3, white);
      gg.m_280509_(-1, -4, 2, -3, white);
      gg.m_280168_().m_85849_();
   }

   private static void renderIntroSweep(GuiGraphics gg, float cx, float cy, float intro, long now) {
      float sweep = MinimapAnimator.introSweep(now);
      if (!(sweep < 0.0F)) {
         HudShapes.sector(gg, cx, cy, SIZE / 2.0F * 1.45F, 360.0F * sweep, 70.0F, -11556609, 0.35F * intro);
      }
   }

   private static void renderBorder(GuiGraphics gg, int mapX, int mapY, float intro) {
      int border = withAlpha(-12961222, intro);
      gg.m_280509_(mapX, mapY, mapX + SIZE, mapY + 1, border);
      gg.m_280509_(mapX, mapY + SIZE - 1, mapX + SIZE, mapY + SIZE, border);
      gg.m_280509_(mapX, mapY, mapX + 1, mapY + SIZE, border);
      gg.m_280509_(mapX + SIZE - 1, mapY, mapX + SIZE, mapY + SIZE, border);
   }

   private static void renderCompass(GuiGraphics gg, Font font, float cx, float cy, float mapRotDeg, float intro) {
      float rr = SIZE / 2.0F - 9.0F;
      String[] letters = new String[]{"N", "E", "S", "W"};

      for (int i = 0; i < letters.length; i++) {
         double bearing = Math.toRadians(i * 90.0F + mapRotDeg);
         double[] at = MinimapMath.polar(bearing, rr, cx, cy);
         int color = i == 0 ? -10390 : -1511950;
         float alpha = (i == 0 ? 1.0F : 0.45F) * intro;
         gg.m_280056_(
            font, letters[i], (int)Math.round(at[0] - font.m_92895_(letters[i]) / 2.0F), (int)Math.round(at[1] - 9.0F / 2.0F), withAlpha(color, alpha), false
         );
      }
   }

   private static void drawDiamond(GuiGraphics gg, int cx, int cy, int color) {
      gg.m_280509_(cx - 2, cy, cx + 3, cy + 1, color);
      gg.m_280509_(cx - 1, cy - 1, cx + 2, cy + 2, color);
      gg.m_280509_(cx, cy - 2, cx + 1, cy + 3, color);
   }

   private static void drawDiamondSmall(GuiGraphics gg, int cx, int cy, int color) {
      gg.m_280509_(cx - 1, cy, cx + 2, cy + 1, color);
      gg.m_280509_(cx, cy - 1, cx + 1, cy + 2, color);
   }

   private static void drawSquadPip(GuiGraphics gg, int cx, int cy, int color) {
      gg.m_280509_(cx - 1, cy, cx + 2, cy + 1, color);
      gg.m_280509_(cx, cy - 1, cx + 1, cy + 2, color);
   }

   private static int withAlpha(int color, float alpha) {
      float a = Math.max(0.0F, Math.min(1.0F, alpha));
      int out = Math.round((color >>> 24 & 0xFF) * a);
      return color & 16777215 | out << 24;
   }

   private record Marker(int pointId, String name, double x, double z, int color, boolean contested, int progress) {
   }
}
